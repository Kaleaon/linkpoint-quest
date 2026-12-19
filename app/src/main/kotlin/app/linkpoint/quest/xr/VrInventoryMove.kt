package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryFolder
import java.util.UUID

/**
 * M6 parity, step 40 — move inventory items from VR
 * (docs/M6-INVENTORY.md).
 *
 * Pure Kotlin, no Android imports: the move arm for the
 * inventory view, and the destination-folder picker it
 * opens. Moving is not destructive — the grid reparents
 * the item on `MoveInventoryItem` (Low 268, the trunk
 * builder; the flat viewer's `InventoryRepository` falls
 * back to it whenever the AIS capability is absent) — so
 * the view still never moves on a single tap. MOVE arms
 * the view; a tap on an item row then picks it up ("PICK
 * THE DESTINATION FOLDER" on the status line, " (MOVE?)"
 * on the row itself) and opens the folder picker; a tap
 * on a folder there sends the move, and the activity
 * closes the picker. A tap on a folder in the inventory
 * view opens it and clears the picked mark, so navigation
 * never carries a live pick into another folder. MOVE
 * again disarms (the pick goes with it), BACK clears the
 * picked mark, and closing the view or a fresh login
 * disarms outright.
 *
 * The model only arms and picks. The send lives on the
 * region connect (`RegionConnect.moveInventoryItem`), and
 * the local record moves only when that send returns true
 * — the step-38 delete rule: a failed send keeps the item
 * where it was, because the grid would still hold it
 * there and a row that silently returns reads as broken.
 * A re-fetch of either folder would move it anyway (the
 * trunk's wholesale rule: a re-fetch replaces the folder's
 * contents), so the local move is only the immediate echo
 * of a send. Arming MOVE disarms the delete arm (and
 * arming DELETE disarms the move arm) — the activity
 * enforces it — so a row tap is never both a move and a
 * delete.
 *
 * M6 parity, step 346 — move inventory folders from VR
 * (docs/M6-INVENTORY.md): the same arm, the same button,
 * the same picker, extended to folder rows, the rename
 * arm's step-43 shape. A tap on a folder row while MOVE
 * is latched picks the folder up instead of opening it
 * and opens the destination picker; a tap on a folder
 * there sends the move through the region connect's
 * `moveInventoryFolder` (reliable `MoveInventoryFolder`,
 * Low 275 — the trunk builder, unused until this step).
 * A folder the grid protects — a system folder
 * (`typeDefault != -1`) or the inventory root — is
 * refused with the reason on the status line, never
 * offered the picker: the grid would reject the write,
 * and a picker that opens for a folder that cannot move
 * reads as broken. The picker never offers the folder
 * itself, its current parent (a move there is a no-op),
 * or a known descendant (a move there would cycle the
 * tree). Descendants are known exactly as far as the
 * shell's folder map reaches: the skeleton plus every
 * fetched folder, each carrying its parent, so a listed
 * destination's parent chain is walked whole — a chain
 * that breaks at a folder the shell has never seen
 * cannot be proven acyclic here, and the grid stays the
 * final arbiter for that case. The pending target is by
 * id with its kind, so a re-target from an item to a
 * folder (or back) never moves the first one. Folder
 * delete is a later step; this step moves only.
 *
 * Honesty rules, all harness-checked:
 * - A tap while disarmed is not a move tap at all — the
 *   activity routes it to the wear path, so the MOVE
 *   button is the only way into the arm.
 * - The pick is by item id, never by name: two items
 *   sharing a name are distinct moves, and a rename
 *   between the pick and the folder tap never moves the
 *   wrong one.
 * - The picker never offers the item's own folder: a tap
 *   there would send a move to where the item already
 *   is, so the model drops it from the list instead of
 *   offering a no-op the wearer cannot tell from a move.
 * - A folder name shared by two folders reads with its
 *   parent's name ("NAME — in PARENT"), so the wearer
 *   never picks between two identical rows blind; the
 *   root folder reads as "INVENTORY", never as a blank.
 * - Arming, picking and paging are one immutable value:
 *   the loop thread holds it in one var, so one write
 *   swaps the whole arm — no torn reads.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many folder rows the picker shows per page — the list layout's nine rows. */
const val MOVE_FOLDER_PICKER_VISIBLE_ROWS: Int = 9

/** What a tap on an item or folder row means while the move arm is considered. */
sealed interface InventoryMoveTap {
    /** The arm is off — the tap is not a move tap; the activity wears / opens instead. */
    object NotArmed : InventoryMoveTap
    /** First tap on this item or folder — it is now picked; the picker opens. */
    data class Picked(val itemId: UUID) : InventoryMoveTap
    /** The arm is on but this folder cannot move — the reason goes on the status line (M6, step 346). */
    data class Refused(val reason: String) : InventoryMoveTap {
        // M6 step 521: the status reason never rides a toString.
        override fun toString(): String =
            "Refused(reason=<redacted>)"
    }
}

/** What the pending id names — an item row or a folder row (M6, step 346). */
enum class MovePendingKind {
    ITEM,
    FOLDER,
}

/**
 * The move arm: whether MOVE is latched, and which item
 * or folder id — if any — is picked and waiting for its
 * destination folder, with its kind (M6, step 346). An
 * immutable value; [EMPTY] is disarmed with nothing
 * picked, the fresh-login state.
 */
data class InventoryMove(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
    val pendingKind: MovePendingKind = MovePendingKind.ITEM,
) {
    companion object {
        val EMPTY: InventoryMove = InventoryMove()
    }

    /**
     * The MOVE button: latch the arm, or drop it — and
     * the picked mark goes with the arm either way, so a
     * re-arm never carries a stale pick.
     */
    fun toggleArmed(): InventoryMove =
        InventoryMove(armed = !armed, pendingId = null)

    /** Drop the arm outright — closing the view, a fresh login. */
    fun disarm(): InventoryMove = EMPTY

    /** Clear only the picked mark — BACK, or opening a folder. */
    fun clearPending(): InventoryMove =
        copy(pendingId = null, pendingKind = MovePendingKind.ITEM)

    /**
     * One tap on an item row: disarmed is not a move tap;
     * any item becomes the picked one (a tap on a different
     * row re-targets the pick instead of moving the first
     * one — a slip of the hand can never move the wrong
     * item).
     */
    fun tap(itemId: UUID): Pair<InventoryMove, InventoryMoveTap> =
        when {
            !armed -> this to InventoryMoveTap.NotArmed
            else -> copy(pendingId = itemId, pendingKind = MovePendingKind.ITEM) to
                InventoryMoveTap.Picked(itemId)
        }

    /**
     * One tap on a folder row (M6, step 346): disarmed is
     * not a move tap — the folder opens instead; a
     * protected folder (a system folder, or the inventory
     * root) is refused with the reason, never offered the
     * picker; any other folder becomes the picked one,
     * re-targeting like an item tap.
     */
    fun tapFolder(folder: InventoryFolder, isRoot: Boolean): Pair<InventoryMove, InventoryMoveTap> =
        when {
            !armed -> this to InventoryMoveTap.NotArmed
            folder.isProtectedDefault -> this to InventoryMoveTap.Refused("PROTECTED FOLDER")
            isRoot -> this to InventoryMoveTap.Refused("CANNOT MOVE ROOT")
            else -> copy(pendingId = folder.id, pendingKind = MovePendingKind.FOLDER) to
                InventoryMoveTap.Picked(folder.id)
        }
}

/** One row of the move-folder picker — a destination folder. */
data class MoveFolderRow(
    /** The folder the move would send the item into. */
    val folderId: UUID,
    /** The row's text — the name, disambiguated (see [moveFolders]). */
    val label: String,
) {
    // The folder label never rides a
    // toString (M6 step 511).
    override fun toString(): String =
        "MoveFolderRow(folderId=$folderId, label=<redacted>)"
}

/**
 * The picker's folders, from the inventory: every folder
 * the shell knows — the skeleton's plus every fetched
 * one's — and the root, sorted by name case-insensitively
 * (then by id, so the order is stable across fetches).
 * The item's own folder is dropped (see the file doc), so
 * the list never offers a no-op; a folder the inventory
 * does not know is never listed, and an unknown item lists
 * every folder, because the model cannot tell which one
 * it already sits in. A blank folder name reads as
 * "Folder"; the root reads as "INVENTORY".
 */
fun moveFolders(inventory: VrInventory, itemId: UUID): List<MoveFolderRow> {
    val ownFolder = inventory.state.items.entries
        .firstOrNull { (_, items) -> items.any { it.id == itemId } }?.key
    return folderPickerRows(inventory, ownFolder)
}

/**
 * The folder-move picker's destinations (M6, step 346):
 * every folder the shell knows and the root, sorted like
 * [moveFolders], minus the folder itself, its current
 * parent (a move there is a no-op the wearer cannot tell
 * from a move), and every known descendant — a move into
 * its own subtree would cycle the tree. A descendant is
 * known when its parent chain, walked through the
 * shell's folder map, reaches the moving folder; a chain
 * that breaks at an unseen folder proves nothing either
 * way, so that destination stays listed and the grid
 * arbitrates. An unknown folder excludes only itself,
 * because the model cannot tell its parent or subtree.
 */
fun moveFolderTargets(inventory: VrInventory, folderId: UUID): List<MoveFolderRow> {
    val folder = inventory.state.folders[folderId]
        ?: return folderPickerRows(inventory, folderId)
    val excluded = HashSet<UUID>()
    excluded += folderId
    folder.parentId?.let { excluded += it }
    inventory.state.folders.values.forEach { candidate ->
        if (inventory.state.isInSubtree(candidate.id, folderId)) {
            excluded += candidate.id
        }
    }
    return folderPickerRows(inventory, excluded)
}

/**
 * The refusal for a folder move that cannot be sent
 * (M6, step 346), or null when it can: a protected
 * folder or the root is refused outright — the grid
 * would reject the write — and a destination that is
 * the folder itself, a known descendant, or its current
 * parent is refused with the reason instead of a packet
 * that cycles the tree or does nothing. Checked again
 * at send time, because a fetch landing while the
 * picker stands can change what is known.
 */
fun validateFolderMove(
    inventory: VrInventory,
    folder: InventoryFolder,
    destinationId: UUID,
): String? = when {
    folder.isProtectedDefault -> "PROTECTED FOLDER"
    folder.id == inventory.rootId -> "CANNOT MOVE ROOT"
    destinationId == folder.id -> "CANNOT MOVE INTO ITSELF"
    inventory.state.isInSubtree(destinationId, folder.id) ->
        "CANNOT MOVE INTO ITS OWN FOLDER"
    destinationId == folder.parentId -> "ALREADY THERE"
    else -> null
}

/**
 * The folder-picker rows shared by the move and copy
 * pickers ([moveFolders], [copyFolders]): every folder
 * the shell knows — the skeleton's plus every fetched
 * one's — and the root, sorted by name case-insensitively
 * (then by id, so the order is stable across fetches),
 * minus [excludeFolderId] when one is given. The move
 * picker excludes the item's own folder (a move there is
 * a no-op); the copy picker excludes nothing (a copy into
 * the same folder is a legitimate duplicate — the grid
 * assigns the copy a new id). A folder the inventory does
 * not know is never listed, and an unknown item lists
 * every folder, because the model cannot tell which one
 * it already sits in. A blank folder name reads as
 * "Folder"; the root reads as "INVENTORY".
 */
fun folderPickerRows(inventory: VrInventory, excludeFolderId: UUID?): List<MoveFolderRow> =
    folderPickerRows(inventory, setOfNotNull(excludeFolderId))

/**
 * The folder-picker rows minus a set of folders (M6,
 * step 346): the folder-move picker excludes the folder
 * itself, its parent and its known descendants at once
 * ([moveFolderTargets]); every other rule is
 * [folderPickerRows]'s, shared so the lists can never
 * drift.
 */
fun folderPickerRows(inventory: VrInventory, excludeFolderIds: Set<UUID>): List<MoveFolderRow> {
    val all = LinkedHashMap<UUID, InventoryFolder>()
    inventory.state.folders.values.forEach { all.putIfAbsent(it.id, it) }
    inventory.rootId?.let { root ->
        if (root !in all) {
            all[root] = InventoryFolder(root, null, "INVENTORY", -1, 1)
        }
    }
    val names = all.values.groupingBy { it.name.lowercase() }.eachCount()
    return all.values
        .filter { it.id !in excludeFolderIds }
        .sortedWith(compareBy({ it.name.lowercase() }, { it.id.toString() }))
        .map { folder ->
            val name = folder.name.ifBlank { "Folder" }
            val parentName = folder.parentId?.let { inventory.state.folders[it]?.name }
                ?.ifBlank { "Folder" }
            val label = when {
                folder.id == inventory.rootId -> "INVENTORY"
                names[folder.name.lowercase()] ?: 0 > 1 && parentName != null ->
                    "$name — in $parentName"
                else -> name
            }
            MoveFolderRow(folder.id, label)
        }
}

/** The picker's page count over the rows — 1 page for up to 9 folders. */
fun moveFolderPageCount(rows: List<MoveFolderRow>): Int {
    val count = (rows.size + MOVE_FOLDER_PICKER_VISIBLE_ROWS - 1) / MOVE_FOLDER_PICKER_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The rows on one page — the page clamped into range,
 * so a stale page (a picker left open across a fetch
 * that shrank the list, or a tap racing a page turn)
 * never reads past the list. A negative page reads as
 * the first, one past the end as the last.
 */
fun moveFolderPageRows(rows: List<MoveFolderRow>, page: Int): List<MoveFolderRow> {
    val count = moveFolderPageCount(rows)
    val safe = page.coerceIn(0, count - 1)
    val from = safe * MOVE_FOLDER_PICKER_VISIBLE_ROWS
    val to = minOf(from + MOVE_FOLDER_PICKER_VISIBLE_ROWS, rows.size)
    return rows.subList(from, to)
}
