package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryFolder
import app.linkpoint.core.model.InventoryItem
import java.util.UUID

/**
 * M6 parity, step 41 — rename inventory items from VR
 * (docs/M6-INVENTORY.md).
 *
 * Pure Kotlin, no Android imports: the rename arm for the
 * inventory view. Renaming is not destructive — the grid
 * rewrites the item's name on `UpdateInventoryItem` (Low
 * 266, the trunk builder ported from linkpoint-base; the
 * flat viewer's `InventoryRepository` falls back to it
 * whenever the AIS capability is absent) — but the update
 * writes the item's WHOLE record, permissions and sale
 * info included, so the view still never renames on a
 * single tap. RENAME arms the view; a tap on an item row
 * then opens the VR keyboard prefilled with the item's
 * current name; DONE on the keyboard returns to the view
 * with the draft standing, and a tap on RENAME applies
 * it. A tap on a different row re-targets the keyboard to
 * that item's name instead of renaming the first one — a
 * slip of the hand can never rename the wrong item — and
 * a tap on a folder opens it and clears the draft, so
 * navigation never carries a live rename into another
 * folder. RENAME with nothing pending disarms; BACK
 * clears the draft, and closing the view or a fresh login
 * disarms outright.
 *
 * M6 parity, step 43 — rename inventory folders from VR
 * (docs/M6-INVENTORY.md): the same arm, the same button,
 * the same keyboard, extended to folder rows. A tap on a
 * folder row while RENAME is latched opens the keyboard
 * prefilled with the folder's name instead of opening the
 * folder; DONE returns with the draft standing, and a tap
 * on RENAME applies it through the region connect's
 * `renameInventoryFolder` (reliable `UpdateInventoryFolder`,
 * Low 274 — the flat viewer's own folder-rename route, the
 * trunk builder already in the vendored trunk, field-for-field
 * with linkpoint-base's). A folder the grid protects — a
 * system folder (`typeDefault != -1`) or the inventory root
 * — is refused with the reason on the status line, never
 * offered the keyboard: the grid would reject the write, and
 * a keyboard that opens for a name that cannot change reads
 * as broken. The pending target is by id with its kind, so a
 * re-target from an item to a folder (or back) never renames
 * the first one.
 *
 * The model only arms and validates. The send lives on the
 * region connect (`RegionConnect.renameInventoryItem` /
 * `renameInventoryFolder`), and
 * the local record takes the new name only when that send
 * returns true — the step-38 delete rule: a failed send
 * keeps the old name, because the grid would still hold it
 * and a row that silently returns reads as broken. A
 * re-fetch of the folder would rename it anyway (the
 * trunk's wholesale rule: a re-fetch replaces the folder's
 * contents), so the local rename is only the immediate echo
 * of a send. Arming RENAME disarms the delete and move arms
 * (and arming either disarms the rename arm) — the activity
 * enforces it — so a row tap is never both a rename and a
 * delete or a move.
 *
 * Honesty rules, all harness-checked:
 * - A tap while disarmed is not a rename tap at all — the
 *   activity routes it to the wear path, so the RENAME
 *   button is the only way into the arm.
 * - The pending item is by id, never by name: two items
 *   sharing a name are distinct renames, and the draft
 *   belongs to the id it was typed for.
 * - A blank draft cannot be sent, and a draft equal to the
 *   item's current name is a no-op write, never sent — both
 *   are refused with the reason on the status line instead
 *   of a packet the grid would reject or ignore.
 * - The draft never exceeds the viewer's 63-character name
 *   cap: the activity trims it as it is typed, so the name
 *   the wearer sees is the name the grid gets.
 * - Arming, pending and validating are one immutable value:
 *   the loop thread holds it in one var, so one write
 *   swaps the whole arm — no torn reads.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The viewer-side cap on an inventory item's name — the move builder takes 63, and the rename takes the same. */
const val RENAME_NAME_MAX_LENGTH: Int = 63

/** What a tap on an item or folder row means while the rename arm is considered. */
sealed interface InventoryRenameTap {
    /** The arm is off — the tap is not a rename tap; the activity wears / opens instead. */
    object NotArmed : InventoryRenameTap
    /** The arm is on — the keyboard opens, prefilled with this item's or folder's name. */
    data class OpenKeyboard(val itemId: UUID) : InventoryRenameTap
    /** The arm is on but this target cannot be renamed — the reason goes on the status line. */
    data class Refused(val reason: String) : InventoryRenameTap {
        // M6 step 521: the status reason never rides a toString.
        override fun toString(): String =
            "Refused(reason=<redacted>)"
    }
}

/** What the pending id names — an item row or a folder row (M6, step 43). */
enum class RenamePendingKind {
    ITEM,
    FOLDER,
}

/**
 * The rename arm: whether RENAME is latched, and which
 * item or folder id — if any — is waiting for its new
 * name, with its kind. An immutable value; [EMPTY] is
 * disarmed with nothing pending, the fresh-login state.
 * The draft itself lives on the activity with the keyboard
 * cursor (the chat draft's pattern), so the keyboard can
 * type it while the arm names the target.
 */
data class InventoryRename(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
    val pendingKind: RenamePendingKind = RenamePendingKind.ITEM,
) {
    companion object {
        val EMPTY: InventoryRename = InventoryRename()
    }

    /**
     * The RENAME button: latch the arm, or drop it — and
     * the pending mark goes with the arm either way, so a
     * re-arm never carries a stale rename.
     */
    fun toggleArmed(): InventoryRename =
        InventoryRename(armed = !armed, pendingId = null)

    /** Drop the arm outright — closing the view, a fresh login. */
    fun disarm(): InventoryRename = EMPTY

    /** Clear only the pending mark — BACK, or opening a folder. */
    fun clearPending(): InventoryRename = copy(pendingId = null, pendingKind = RenamePendingKind.ITEM)

    /**
     * One tap on an item row: disarmed is not a rename tap;
     * any item becomes the pending one (a tap on a different
     * row re-targets the keyboard instead of renaming the
     * first one — a slip of the hand can never rename the
     * wrong item).
     */
    fun tap(itemId: UUID): Pair<InventoryRename, InventoryRenameTap> =
        when {
            !armed -> this to InventoryRenameTap.NotArmed
            else -> copy(pendingId = itemId, pendingKind = RenamePendingKind.ITEM) to
                InventoryRenameTap.OpenKeyboard(itemId)
        }

    /**
     * One tap on a folder row (M6, step 43): disarmed is
     * not a rename tap — the folder opens instead; a
     * protected folder (a system folder, or the inventory
     * root) is refused with the reason, never offered the
     * keyboard; any other folder becomes the pending one,
     * re-targeting like an item tap.
     */
    fun tapFolder(folder: InventoryFolder, isRoot: Boolean): Pair<InventoryRename, InventoryRenameTap> =
        when {
            !armed -> this to InventoryRenameTap.NotArmed
            folder.isProtectedDefault -> this to InventoryRenameTap.Refused("PROTECTED FOLDER")
            isRoot -> this to InventoryRenameTap.Refused("CANNOT RENAME ROOT")
            else -> copy(pendingId = folder.id, pendingKind = RenamePendingKind.FOLDER) to
                InventoryRenameTap.OpenKeyboard(folder.id)
        }
}

/**
 * The refusal for a rename draft that cannot be sent, or
 * null when it can: a blank name is refused, and a name
 * equal to the item's current name is a no-op write the
 * grid would ignore — both say why on the status line
 * instead of sending a packet that does nothing.
 */
fun validateRename(item: InventoryItem, newName: String): String? = when {
    newName.isBlank() -> "NAME CANNOT BE BLANK"
    newName == item.name -> "NAME UNCHANGED"
    else -> null
}

/**
 * The refusal for a folder-rename draft that cannot be
 * sent (M6, step 43), or null when it can: a protected
 * folder or the root is refused outright — the grid would
 * reject the write — and a blank draft or one equal to the
 * folder's current name is refused like an item's, so no
 * packet goes out for a name that cannot change.
 */
fun validateFolderRename(folder: InventoryFolder, newName: String, isRoot: Boolean): String? = when {
    folder.isProtectedDefault -> "PROTECTED FOLDER"
    isRoot -> "CANNOT RENAME ROOT"
    newName.isBlank() -> "NAME CANNOT BE BLANK"
    newName == folder.name -> "NAME UNCHANGED"
    else -> null
}
