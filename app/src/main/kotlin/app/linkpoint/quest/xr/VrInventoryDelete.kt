package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 38 — delete inventory items from VR
 * (docs/M6-INVENTORY.md).
 *
 * Pure Kotlin, no Android imports: the delete arm for the
 * inventory view. Deleting is destructive — the grid drops
 * the item outright on `RemoveInventoryItem` (Low 270,
 * the flat viewer's own delete route: the base's
 * `UdpInventoryDataSource.deleteItem` sends exactly this
 * message, and the flat viewer's `InventoryRepository`
 * falls back to it whenever the AIS capability is absent)
 * — so the view never deletes on a single tap. DELETE arms
 * the view; a tap on an item row then marks it pending
 * (\"TAP AGAIN TO DELETE <name>\" on the status line, \"
 * (DELETE?)\" on the row itself); a second tap on the same
 * row confirms, and the activity sends. A tap on a
 * different row re-targets the pending mark instead of
 * deleting the first one — a slip of the hand can never
 * delete the wrong item — and a tap on a folder opens it
 * and clears the pending mark, so navigation never carries
 * a live confirm into another folder. DELETE again disarms
 * (pending goes with it), BACK clears the pending mark,
 * and closing the view or a fresh login disarms outright.
 *
 * The model only arms and confirms. The send lives on the
 * region connect (`RegionConnect.removeInventoryItem`), and
 * the local record drops only when that send returns true
 * — the step-37 unmute rule, not the step-35 mute rule:
 * a failed send keeps the item, because the grid would
 * still hold it and a row that silently returns reads as
 * broken. A re-fetch of the folder would drop it anyway
 * (the trunk's wholesale rule: a re-fetch replaces the
 * folder's contents), so the local drop is only the
 * immediate echo of the send.
 *
 * Honesty rules, all harness-checked:
 * - A tap while disarmed is not a delete tap at all — the
 *   activity routes it to the wear path, so the DELETE
 *   button is the only way into the arm.
 * - The confirm is by item id, never by name: two items
 *   sharing a name are distinct deletes, and a rename
 *   between the two taps never deletes the wrong one.
 * - Arming, pending and confirming are one immutable
 *   value: the loop thread holds it in one var, so one
 *   write swaps the whole arm — no torn reads.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** What a tap on an item row means while the delete arm is considered. */
sealed interface InventoryDeleteTap {
    /** The arm is off — the tap is not a delete tap; the activity wears instead. */
    object NotArmed : InventoryDeleteTap
    /** First tap on this item — it is now pending; a second tap on it confirms. */
    data class FirstTap(val itemId: UUID) : InventoryDeleteTap
    /** Second tap on the pending item — the activity sends the delete. */
    data class Confirm(val itemId: UUID) : InventoryDeleteTap
}

/**
 * The delete arm: whether DELETE is latched, and which item
 * id — if any — is waiting for its confirming second tap.
 * An immutable value; [EMPTY] is disarmed with nothing
 * pending, the fresh-login state.
 */
data class InventoryDelete(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
) {
    companion object {
        val EMPTY: InventoryDelete = InventoryDelete()
    }

    /**
     * The DELETE button: latch the arm, or drop it — and
     * the pending mark goes with the arm either way, so a
     * re-arm never carries a stale confirm.
     */
    fun toggleArmed(): InventoryDelete =
        InventoryDelete(armed = !armed, pendingId = null)

    /** Drop the arm outright — closing the view, a fresh login. */
    fun disarm(): InventoryDelete = EMPTY

    /** Clear only the pending mark — BACK, or opening a folder. */
    fun clearPending(): InventoryDelete = copy(pendingId = null)

    /**
     * One tap on an item row: disarmed is not a delete tap;
     * the pending item confirms on its second tap; any other
     * item becomes the pending one.
     */
    fun tap(itemId: UUID): Pair<InventoryDelete, InventoryDeleteTap> =
        when {
            !armed -> this to InventoryDeleteTap.NotArmed
            pendingId == itemId -> this to InventoryDeleteTap.Confirm(itemId)
            else -> copy(pendingId = itemId) to InventoryDeleteTap.FirstTap(itemId)
        }
}
