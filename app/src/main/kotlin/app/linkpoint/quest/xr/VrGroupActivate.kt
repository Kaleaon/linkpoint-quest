package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 56 — activate a group from VR
 * (docs/M6-GROUP-ACTIVATE.md).
 *
 * Pure Kotlin, no Android imports: which group — if any —
 * is the wearer's active group, the group tag the grid
 * shows beside their name. Activation rides the reliable
 * `ActivateGroup` (Low 368, the trunk builder already
 * vendored byte-identical to linkpoint-base's, so no SEAM
 * entry is owed) through the region connect's
 * [RegionConnect.activateGroup]; deactivation is the same
 * message carrying the zero UUID — Lumiya's
 * `GroupMainProfileTab` deactivates exactly that way
 * (`ActivateGroup(UUIDPool.ZeroUUID)`), and the base's
 * `ViewerSession.activateGroup` sends whatever id it is
 * given. There is no reply: the grid never confirms an
 * activation, so the shell records the active group when
 * the send succeeds (the step-38 delete rule — the local
 * record follows the send, not a reply) and a failed send
 * changes nothing, because the grid still holds the old
 * tag. A leave confirmed by `LeaveGroupReply` drops the
 * active mark with the membership, so a left group is
 * never still the tag.
 *
 * Honesty rules, all harness-checked:
 * - The active group is by id, never by name: two groups
 *   sharing a display name are distinct tags, and a name
 *   resolving between taps never activates the wrong one.
 * - The record is one immutable value: the loop thread
 *   holds it in one var, so one write swaps the whole
 *   record — no torn reads.
 * - The grid is the only source of membership: a group
 *   that left the list can never be the active one — the
 *   activity clears the mark when the membership drops.
 * - The shell never claims the grid agreed: the tag is
 *   the last activation this login sent, and a fresh login
 *   clears it — the grid's own active group is not in
 *   AgentGroupDataUpdate, so nothing here replays it.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The zero UUID — the group id `ActivateGroup` carries to clear the tag. */
val GROUP_ACTIVATE_ZERO_UUID: UUID = UUID(0, 0)

/**
 * The active group: which group id — if any — is the
 * wearer's tag this login. An immutable value; [EMPTY]
 * is no active group, the fresh-login state.
 */
data class GroupActivate(
    val activeId: UUID? = null,
) {
    companion object {
        val EMPTY: GroupActivate = GroupActivate()
    }

    /** True when some group is the tag. */
    val isActive: Boolean get() = activeId != null

    /** True when [groupId] is the tag. */
    fun isActive(groupId: UUID): Boolean = activeId == groupId

    /** The label the ACTIVATE button wears for [groupId] — "ACTIVE" while it is the tag. */
    fun activateLabel(groupId: UUID): String = if (isActive(groupId)) "ACTIVE" else "ACTIVATE"

    /** [groupId] becomes the tag. */
    fun withActivated(groupId: UUID): GroupActivate = copy(activeId = groupId)

    /** The tag clears — the zero UUID goes out on the wire. */
    fun deactivated(): GroupActivate = copy(activeId = null)

    /** The record emptied — a fresh login, or the active group leaving. */
    fun clear(): GroupActivate = EMPTY
}

/**
 * M6 parity, step 136 — the active group on the flat status
 * line (docs/M6-ACTIVE-GROUP-STATUS.md).
 *
 * The flat status line's active-group part: " — Group: <name>"
 * while a tag stands, "" otherwise. The name is the
 * membership's — the grid's name for the group, or
 * [GROUP_FALLBACK_NAME] while the grid never gave one
 * ([MembershipEntry.displayName]) — so the line never
 * invents a name and never prints an id. A tag whose group
 * is not in the membership reads "" (a stale tag shows
 * nothing): the activity clears a stale tag when the
 * wholesale list drops its group, and a tag is only ever
 * set from the membership detail, so the gap is the one
 * update between the drop and the clear. The line is by id,
 * never by name: a group sharing the tag's name does not
 * stand in for it — two groups sharing a display name stay
 * distinct tags, the step-56 rule.
 */
fun activeGroupStatusLine(active: GroupActivate, membership: VrMembership): String {
    val id = active.activeId ?: return ""
    val name = membership.member(id)?.displayName() ?: return ""
    return " — Group: $name"
}
