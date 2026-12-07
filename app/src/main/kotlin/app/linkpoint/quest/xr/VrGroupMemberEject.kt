package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 69 — eject a group member from VR
 * (docs/M6-GROUP-MEMBER-EJECT.md).
 *
 * Pure Kotlin, no Android imports: the eject arm for the
 * member detail view. Ejecting is destructive — the grid
 * ends the membership outright on
 * `EjectGroupMemberRequest` (Low 345, the base's
 * `ViewerSession.ejectGroupMember`) and the member leaves
 * the list with it — so the view never ejects on a single
 * tap. EJECT arms the view; a second tap on EJECT
 * confirms, and the activity sends. The arm is per
 * member: a tap while armed for a different member
 * re-targets the pending mark instead of ejecting the
 * first one — a slip of the hand can never eject the wrong
 * member — and BACK clears the pending mark, so
 * navigation never carries a live confirm into another
 * view. EJECT again disarms (pending goes with it), and
 * closing the view or a fresh login disarms outright.
 *
 * The model only arms and confirms. The send lives on the
 * region connect (`RegionConnect.ejectGroupMember`), and
 * the member drops only when the grid's
 * `EjectGroupMemberReply` (Low 346) answers success — the
 * step-54 confirm-by-reply rule: a refused eject (the
 * wearer lacks the eject power, or the member owns the
 * group, per the wiki) must not silently lose the member
 * from the list. A failed send keeps the member, because
 * the grid still holds them. Ejecting ourselves is
 * refused before the wire (the connect returns false for
 * our own id — leaving is the way to remove ourselves,
 * not an eject).
 *
 * Honesty rules, all harness-checked:
 * - A tap while disarmed is not an eject tap at all — the
 *   activity routes it nowhere (the EJECT button is the
 *   only way into the arm), so an unarmed tap can never
 *   eject by accident.
 * - The confirm is by group id + member id, never by
 *   name: two members sharing a display name are distinct
 *   ejects, and a name resolving between the two taps
 *   never ejects the wrong one.
 * - Arming, pending and confirming are one immutable
 *   value: the loop thread holds it in one var, so one
 *   write swaps the whole arm — no torn reads.
 * - The eject in flight is not the arm: the activity holds
 *   the grid's answer separately (`ejectingMember`), so a
 *   reply for another group never completes this eject.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** What a tap on EJECT means while the eject arm is considered. */
sealed interface MemberEjectTap {
    /** The arm is off — the tap is not an eject tap; the activity does nothing with it. */
    object NotArmed : MemberEjectTap
    /** First tap on this member — it is now pending; a second tap on EJECT confirms. */
    data class FirstTap(val groupId: UUID, val memberId: UUID) : MemberEjectTap
    /** Second tap on the pending member — the activity sends the eject. */
    data class Confirm(val groupId: UUID, val memberId: UUID) : MemberEjectTap
}

/**
 * The eject arm: whether EJECT is latched, and which
 * group id + member id — if any — wait for their
 * confirming second tap. An immutable value; [EMPTY] is
 * disarmed with nothing pending, the fresh-login state.
 */
data class MemberEject(
    val armed: Boolean = false,
    val pendingGroupId: UUID? = null,
    val pendingMemberId: UUID? = null,
) {
    companion object {
        val EMPTY: MemberEject = MemberEject()
    }

    /**
     * The EJECT button: latch the arm, or drop it — and
     * the pending mark goes with the arm either way, so a
     * re-arm never carries a stale confirm.
     */
    fun toggleArmed(): MemberEject =
        MemberEject(armed = !armed)

    /** Drop the arm outright — closing the view, a fresh login. */
    fun disarm(): MemberEject = EMPTY

    /** Clear only the pending mark — BACK, or leaving the view. */
    fun clearPending(): MemberEject = copy(pendingGroupId = null, pendingMemberId = null)

    /**
     * One tap on EJECT for [groupId] + [memberId]:
     * disarmed is not an eject tap; the pending member
     * confirms on its second tap; any other member becomes
     * the pending one.
     */
    fun tap(groupId: UUID, memberId: UUID): Pair<MemberEject, MemberEjectTap> =
        when {
            !armed -> this to MemberEjectTap.NotArmed
            pendingGroupId == groupId && pendingMemberId == memberId ->
                this to MemberEjectTap.Confirm(groupId, memberId)
            else -> copy(pendingGroupId = groupId, pendingMemberId = memberId) to
                MemberEjectTap.FirstTap(groupId, memberId)
        }
}
