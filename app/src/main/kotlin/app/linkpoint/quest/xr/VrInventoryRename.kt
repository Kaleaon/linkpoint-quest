package app.linkpoint.quest.xr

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
 * The model only arms and validates. The send lives on the
 * region connect (`RegionConnect.renameInventoryItem`), and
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

/** What a tap on an item row means while the rename arm is considered. */
sealed interface InventoryRenameTap {
    /** The arm is off — the tap is not a rename tap; the activity wears instead. */
    object NotArmed : InventoryRenameTap
    /** The arm is on — the keyboard opens, prefilled with this item's name. */
    data class OpenKeyboard(val itemId: UUID) : InventoryRenameTap
}

/**
 * The rename arm: whether RENAME is latched, and which item
 * id — if any — is waiting for its new name. An immutable
 * value; [EMPTY] is disarmed with nothing pending, the
 * fresh-login state. The draft itself lives on the activity
 * with the keyboard cursor (the chat draft's pattern), so
 * the keyboard can type it while the arm names the item.
 */
data class InventoryRename(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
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
    fun clearPending(): InventoryRename = copy(pendingId = null)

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
            else -> copy(pendingId = itemId) to InventoryRenameTap.OpenKeyboard(itemId)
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
