package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 50 — remove a friend from VR
 * (docs/M6-FRIENDS-LIST.md).
 *
 * Pure Kotlin, no Android imports: the remove arm for the
 * friends list view. Removing is destructive — the grid ends
 * the friendship outright on `TerminateFriendship` (Low 300,
 * the base's `ViewerSession.removeFriend`, U-16: AgentData +
 * the single ExBlock carrying the ex-friend's id, reliable,
 * and the grid delivers the same message to the other viewer,
 * whose session drops us in turn) — so the view never
 * removes on a single tap. REMOVE arms the view; a tap on a
 * friend row then marks it pending ("TAP AGAIN TO REMOVE
 * <name>" on the status line, " (REMOVE?)" on the row
 * itself); a second tap on the same row confirms, and the
 * activity sends. A tap on a different row re-targets the
 * pending mark instead of removing the first one — a slip of
 * the hand can never remove the wrong friend — and BACK
 * clears the pending mark, so navigation never carries a
 * live confirm into another view. REMOVE again disarms
 * (pending goes with it), and closing the view or a fresh
 * login disarms outright.
 *
 * The model only arms and confirms. The send lives on the
 * region connect (`RegionConnect.removeFriend`), and the
 * local record drops only when that send returns true — the
 * step-38 delete rule, not the step-35 mute rule: a failed
 * send keeps the friend, because the grid would still hold
 * them and a row that silently returns reads as broken. The
 * base drops the friend with the send (its `removeFriend`
 * has no confirmation back — the protocol sends none to the
 * terminator), so the local drop is the immediate echo of
 * the send.
 *
 * Honesty rules, all harness-checked:
 * - A tap while disarmed is not a remove tap at all — the
 *   activity routes it to the IM thread, so the REMOVE
 *   button is the only way into the arm.
 * - The confirm is by friend id, never by name: two friends
 *   sharing a display name are distinct removes, and a name
 *   resolving between the two taps never removes the wrong
 *   one.
 * - Arming, pending and confirming are one immutable
 *   value: the loop thread holds it in one var, so one
 *   write swaps the whole arm — no torn reads.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** What a tap on a friend row means while the remove arm is considered. */
sealed interface FriendRemoveTap {
    /** The arm is off — the tap is not a remove tap; the activity opens the thread instead. */
    object NotArmed : FriendRemoveTap
    /** First tap on this friend — they are now pending; a second tap on them confirms. */
    data class FirstTap(val friendId: UUID) : FriendRemoveTap
    /** Second tap on the pending friend — the activity sends the removal. */
    data class Confirm(val friendId: UUID) : FriendRemoveTap
}

/**
 * The remove arm: whether REMOVE is latched, and which friend
 * id — if any — is waiting for its confirming second tap.
 * An immutable value; [EMPTY] is disarmed with nothing
 * pending, the fresh-login state.
 */
data class FriendRemove(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
) {
    companion object {
        val EMPTY: FriendRemove = FriendRemove()
    }

    /**
     * The REMOVE button: latch the arm, or drop it — and
     * the pending mark goes with the arm either way, so a
     * re-arm never carries a stale confirm.
     */
    fun toggleArmed(): FriendRemove =
        FriendRemove(armed = !armed, pendingId = null)

    /** Drop the arm outright — closing the view, a fresh login. */
    fun disarm(): FriendRemove = EMPTY

    /** Clear only the pending mark — BACK, or leaving the view. */
    fun clearPending(): FriendRemove = copy(pendingId = null)

    /**
     * One tap on a friend row: disarmed is not a remove tap;
     * the pending friend confirms on their second tap; any
     * other friend becomes the pending one.
     */
    fun tap(friendId: UUID): Pair<FriendRemove, FriendRemoveTap> =
        when {
            !armed -> this to FriendRemoveTap.NotArmed
            pendingId == friendId -> this to FriendRemoveTap.Confirm(friendId)
            else -> copy(pendingId = friendId) to FriendRemoveTap.FirstTap(friendId)
        }
}
