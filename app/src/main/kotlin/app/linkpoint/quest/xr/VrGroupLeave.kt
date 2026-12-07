package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 54 — leave a group from VR
 * (docs/M6-GROUP-LEAVE.md).
 *
 * Pure Kotlin, no Android imports: the leave arm for the
 * group session view. Leaving is destructive — the grid
 * ends the membership outright on `LeaveGroupRequest`
 * (Low 347, the base's `ViewerSession.leaveGroup`) and the
 * session's lines go with it — so the view never leaves on
 * a single tap. LEAVE arms the view; a second tap on LEAVE
 * confirms, and the activity sends. The arm is per group:
 * a tap while armed for a different group re-targets the
 * pending mark instead of leaving the first one — a slip of
 * the hand can never leave the wrong group — and BACK
 * clears the pending mark, so navigation never carries a
 * live confirm into another view. LEAVE again disarms
 * (pending goes with it), and closing the view or a fresh
 * login disarms outright.
 *
 * The model only arms and confirms. The send lives on the
 * region connect (`RegionConnect.leaveGroup`), and the
 * session drops only when the grid's `LeaveGroupReply`
 * (Low 348) answers success — the step-38 delete rule
 * would drop on the send, but the protocol sends a
 * confirmation here and a refused leave (the grid refuses
 * a sole owner, per the wiki) must not silently lose the
 * session: the base drops at once and ignores the reply,
 * the shell waits for it. A failed send keeps the group,
 * because the grid would still hold us.
 *
 * Honesty rules, all harness-checked:
 * - A tap while disarmed is not a leave tap at all — the
 *   activity routes it nowhere (the LEAVE button is the
 *   only way into the arm), so an unarmed tap can never
 *   leave by accident.
 * - The confirm is by group id, never by name: two groups
 *   sharing a display name are distinct leaves, and a name
 *   resolving between the two taps never leaves the wrong
 *   one.
 * - Arming, pending and confirming are one immutable
 *   value: the loop thread holds it in one var, so one
 *   write swaps the whole arm — no torn reads.
 * - The leave in flight is not the arm: the activity holds
 *   the grid's answer separately (`leavingGroupId`), so a
 *   reply for another group never completes this leave.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** What a tap on LEAVE means while the leave arm is considered. */
sealed interface GroupLeaveTap {
    /** The arm is off — the tap is not a leave tap; the activity does nothing with it. */
    object NotArmed : GroupLeaveTap
    /** First tap on this group — it is now pending; a second tap on LEAVE confirms. */
    data class FirstTap(val groupId: UUID) : GroupLeaveTap
    /** Second tap on the pending group — the activity sends the leave. */
    data class Confirm(val groupId: UUID) : GroupLeaveTap
}

/**
 * The leave arm: whether LEAVE is latched, and which group
 * id — if any — is waiting for its confirming second tap.
 * An immutable value; [EMPTY] is disarmed with nothing
 * pending, the fresh-login state.
 */
data class GroupLeave(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
) {
    companion object {
        val EMPTY: GroupLeave = GroupLeave()
    }

    /**
     * The LEAVE button: latch the arm, or drop it — and
     * the pending mark goes with the arm either way, so a
     * re-arm never carries a stale confirm.
     */
    fun toggleArmed(): GroupLeave =
        GroupLeave(armed = !armed, pendingId = null)

    /** Drop the arm outright — closing the view, a fresh login. */
    fun disarm(): GroupLeave = EMPTY

    /** Clear only the pending mark — BACK, or leaving the view. */
    fun clearPending(): GroupLeave = copy(pendingId = null)

    /**
     * One tap on LEAVE for [groupId]: disarmed is not a
     * leave tap; the pending group confirms on its second
     * tap; any other group becomes the pending one.
     */
    fun tap(groupId: UUID): Pair<GroupLeave, GroupLeaveTap> =
        when {
            !armed -> this to GroupLeaveTap.NotArmed
            pendingId == groupId -> this to GroupLeaveTap.Confirm(groupId)
            else -> copy(pendingId = groupId) to GroupLeaveTap.FirstTap(groupId)
        }
}
