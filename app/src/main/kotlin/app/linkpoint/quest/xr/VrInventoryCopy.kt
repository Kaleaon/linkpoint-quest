package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 44 — copy inventory items from VR
 * (docs/M6-INVENTORY.md).
 *
 * Pure Kotlin, no Android imports: the copy arm for the
 * inventory view, and the destination-folder picker it
 * opens. Copying is not destructive — the grid duplicates
 * the item on `CopyInventoryItem` (Low 269, the
 * linkpoint-base builder ported into the vendored trunk;
 * the flat viewer's `InventoryRepository` always copies
 * over UDP) — so the view still never copies on a single
 * tap. COPY arms the view; a tap on an item row then picks
 * it up ("PICK THE DESTINATION FOLDER" on the status line,
 * " (COPY?)" on the row itself) and opens the folder
 * picker; a tap on a folder there sends the copy, and the
 * activity closes the picker. A tap on a folder in the
 * inventory view opens it and clears the picked mark, so
 * navigation never carries a live pick into another folder.
 * COPY again disarms (the pick goes with it), BACK clears
 * the picked mark, and closing the view or a fresh login
 * disarms outright.
 *
 * The model only arms and picks. The send lives on the
 * region connect (`RegionConnect.copyInventoryItem`), and
 * the local record takes no echo: the copy's new id comes
 * from the grid — the shell never invents one — so after
 * a successful send the activity re-fetches the
 * destination folder and the merge lands the copy under
 * its real id. Arming COPY disarms the delete, move, give
 * (M6 step 45), rename and new-folder arms (and arming any
 * of those disarms the copy arm) — the activity enforces
 * it — so a row tap is never both a copy and something
 * else.
 *
 * The picker is the move picker's shape with a "COPY TO"
 * title ([MoveFolderPanelState] + `renderMoveFolderPanelPixels`,
 * the same layout and hit test, the same nine rows a page):
 * the band holds five arms now (M6 step 45), so the picker
 * reuses the one the wearer already knows instead of growing
 * a second. It differs from the move picker in one rule:
 * the item's own folder is listed — a copy into the same
 * folder is a legitimate duplicate, not a no-op — so
 * [copyFolders] excludes nothing.
 *
 * Honesty rules, all harness-checked:
 * - A tap while disarmed is not a copy tap at all — the
 *   activity routes it to the wear path, so the COPY
 *   button is the only way into the arm.
 * - The pick is by item id, never by name: two items
 *   sharing a name are distinct copies, and a rename
 *   between the pick and the folder tap never copies the
 *   wrong one.
 * - The copy keeps the item's name: no rename rides the
 *   message (the new name is empty), so a rename between
 *   the pick and the tap copies the right item under its
 *   current name.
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

/** What a tap on an item row means while the copy arm is considered. */
sealed interface InventoryCopyTap {
    /** The arm is off — the tap is not a copy tap; the activity tries the move arm next. */
    object NotArmed : InventoryCopyTap
    /** First tap on this item — it is now picked; the picker opens. */
    data class Picked(val itemId: UUID) : InventoryCopyTap
}

/**
 * The copy arm: whether COPY is latched, and which item
 * id — if any — is picked and waiting for its destination
 * folder. An immutable value; [EMPTY] is disarmed with
 * nothing picked, the fresh-login state.
 */
data class InventoryCopy(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
) {
    companion object {
        val EMPTY: InventoryCopy = InventoryCopy()
    }

    /**
     * The COPY button: latch the arm, or drop it — and
     * the picked mark goes with the arm either way, so a
     * re-arm never carries a stale pick.
     */
    fun toggleArmed(): InventoryCopy =
        InventoryCopy(armed = !armed, pendingId = null)

    /** Drop the arm outright — closing the view, a fresh login. */
    fun disarm(): InventoryCopy = EMPTY

    /** Clear only the picked mark — BACK, or opening a folder. */
    fun clearPending(): InventoryCopy = copy(pendingId = null)

    /**
     * One tap on an item row: disarmed is not a copy tap;
     * any item becomes the picked one (a tap on a different
     * row re-targets the pick instead of copying the first
     * one — a slip of the hand can never copy the wrong
     * item).
     */
    fun tap(itemId: UUID): Pair<InventoryCopy, InventoryCopyTap> =
        when {
            !armed -> this to InventoryCopyTap.NotArmed
            else -> copy(pendingId = itemId) to InventoryCopyTap.Picked(itemId)
        }
}

/**
 * The copy picker's folders, from the inventory: every
 * folder the shell knows — the skeleton's plus every
 * fetched one's — and the root, sorted by name
 * case-insensitively (then by id, so the order is stable
 * across fetches). Unlike [moveFolders], the item's own
 * folder is listed: a copy into the same folder is a
 * legitimate duplicate, so the list never hides a
 * destination the grid would accept — and the function
 * takes no item id, because no item is ever excluded. A
 * folder the inventory does not know is never listed.
 * A blank folder name reads as "Folder"; the root reads
 * as "INVENTORY".
 */
fun copyFolders(inventory: VrInventory): List<MoveFolderRow> =
    folderPickerRows(inventory, null)
