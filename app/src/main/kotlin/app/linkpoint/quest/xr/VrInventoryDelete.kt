package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryFolder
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
 * M6 parity, step 347 — delete inventory folders from VR
 * (docs/M6-INVENTORY.md): the same arm, the same button,
 * extended to folder rows, the rename/move arms' shape.
 * A tap on a folder row while DELETE is latched marks it
 * pending instead of opening it; a second tap on the same
 * row confirms, and the activity sends through the region
 * connect's `removeInventoryFolder` (reliable
 * `RemoveInventoryFolder`, Low 276 — the trunk builder,
 * unused until this step, the folder mirror of the item
 * delete's direct `RemoveInventoryItem`). A folder the
 * grid protects — a system folder (`typeDefault != -1`,
 * Trash included) or the inventory root — is refused with
 * the reason on the status line, never marked pending:
 * the grid would reject the write, and a confirm offered
 * for a folder that cannot go reads as broken. The pending
 * target is by id with its kind, so a re-target from an
 * item to a folder (or back) never deletes the first one,
 * and a folder id can never confirm an item delete (or
 * the reverse) even if the ids somehow matched.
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

/** What a tap on an item or folder row means while the delete arm is considered. */
sealed interface InventoryDeleteTap {
    /** The arm is off — the tap is not a delete tap; the activity wears / opens instead. */
    object NotArmed : InventoryDeleteTap
    /** First tap on this item or folder — it is now pending; a second tap on it confirms. */
    data class FirstTap(val itemId: UUID) : InventoryDeleteTap
    /** Second tap on the pending item or folder — the activity sends the delete. */
    data class Confirm(val itemId: UUID) : InventoryDeleteTap
    /** The arm is on but this folder cannot be deleted — the reason goes on the status line (M6, step 347). */
    data class Refused(val reason: String) : InventoryDeleteTap {
        // M6 step 521: the status reason never rides a toString.
        override fun toString(): String =
            "Refused(reason=<redacted>)"
    }
}

/** What the pending id names — an item row or a folder row (M6, step 347). */
enum class DeletePendingKind {
    ITEM,
    FOLDER,
}

/**
 * The delete arm: whether DELETE is latched, and which item
 * or folder id — if any — is waiting for its confirming
 * second tap, with its kind (M6, step 347). An immutable
 * value; [EMPTY] is disarmed with nothing pending, the
 * fresh-login state.
 */
data class InventoryDelete(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
    val pendingKind: DeletePendingKind = DeletePendingKind.ITEM,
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
    fun clearPending(): InventoryDelete =
        copy(pendingId = null, pendingKind = DeletePendingKind.ITEM)

    /**
     * One tap on an item row: disarmed is not a delete tap;
     * the pending item confirms on its second tap; any other
     * item becomes the pending one.
     */
    fun tap(itemId: UUID): Pair<InventoryDelete, InventoryDeleteTap> =
        when {
            !armed -> this to InventoryDeleteTap.NotArmed
            pendingKind == DeletePendingKind.ITEM && pendingId == itemId ->
                this to InventoryDeleteTap.Confirm(itemId)
            else -> copy(pendingId = itemId, pendingKind = DeletePendingKind.ITEM) to
                InventoryDeleteTap.FirstTap(itemId)
        }

    /**
     * One tap on a folder row (M6, step 347): disarmed is
     * not a delete tap — the folder opens instead; a
     * protected folder (a system folder, or the inventory
     * root) is refused with the reason, never marked
     * pending, and the refusal outranks a standing pending
     * mark on that same folder, so a folder a fetch has
     * since shown protected can never confirm; the pending
     * folder confirms on its second tap; any other folder
     * becomes the pending one, re-targeting like an item
     * tap.
     */
    fun tapFolder(folder: InventoryFolder, isRoot: Boolean): Pair<InventoryDelete, InventoryDeleteTap> =
        when {
            !armed -> this to InventoryDeleteTap.NotArmed
            folder.isProtectedDefault -> this to InventoryDeleteTap.Refused("PROTECTED FOLDER")
            isRoot -> this to InventoryDeleteTap.Refused("CANNOT DELETE ROOT")
            pendingKind == DeletePendingKind.FOLDER && pendingId == folder.id ->
                this to InventoryDeleteTap.Confirm(folder.id)
            else -> copy(pendingId = folder.id, pendingKind = DeletePendingKind.FOLDER) to
                InventoryDeleteTap.FirstTap(folder.id)
        }
}

/**
 * The refusal for a folder delete that cannot be sent
 * (M6, step 347), or null when it can: a protected folder
 * or the root is refused outright — the grid would reject
 * the write. Checked again at send time, because a fetch
 * landing between the two taps can change what is known
 * about the folder.
 */
fun validateFolderDelete(folder: InventoryFolder, isRoot: Boolean): String? = when {
    folder.isProtectedDefault -> "PROTECTED FOLDER"
    isRoot -> "CANNOT DELETE ROOT"
    else -> null
}
