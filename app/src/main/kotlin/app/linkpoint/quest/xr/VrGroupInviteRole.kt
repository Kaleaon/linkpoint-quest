package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 152 — pick a starting role for a group
 * invite from VR (docs/M6-GROUP-INVITE-ROLE.md).
 *
 * Pure Kotlin, no Android imports: the role picker for the
 * group invite step 151 left unnamed. The invite went out
 * with the base's default role (Everyone, the zero UUID)
 * because the shell had nowhere to pick one; now the name
 * resolves first and the wearer picks the role the invite
 * carries, on the step-72 role picker's shape — the group's
 * roles, nine a page, a tap sending the invite with that
 * role's id. The Everyone role rides the GroupRoleDataReply
 * like any other role, so the picker needs no synthetic
 * default row: tapping Everyone sends the zero UUID, the
 * old default, and the invite never carries a role the
 * grid did not list.
 *
 * The honesty rules, all harness-checked:
 * - The picker opens only after the name resolves to an
 *   id — the cache or the search, the step-151 shape — so
 *   a role is never picked for nobody, and the invite's
 *   group rides the pending value, so a reply landing
 *   after the wearer opened another group's members view
 *   can never invite into the wrong group.
 * - A resident already on the members list never reaches
 *   the picker ("ALREADY A MEMBER" at the open, the
 *   step-151 refusal) — and the send still refuses them,
 *   because the list can be partial past 255 members and
 *   the grid's answer is the authority for them.
 * - A row reads the role's own line, with no "(IN ROLE)"
 *   mark: nothing is assigned yet, the tap picks the role
 *   the invite carries — the step-72 mark would claim a
 *   membership this login never made.
 * - The send is the step-151 send with a role id: the
 *   InviteGroupRequest (Low 349) already carried the role,
 *   so no new wire rides this step, and the confirmation
 *   still waits on the grid's InviteGroupResponse (Low
 *   350), named only when it matches the invite in flight
 *   by group + invitee.
 * - BACK abandons the invite with no send: a standing
 *   pending invitee can never fire later by surprise, and
 *   a failed send keeps the picker open, so the wearer
 *   taps the role again to retry.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One group invite waiting on its starting role: the group
 * the invite is for, the invitee the name resolved to, and
 * the name the picker titles itself with (the display name
 * when the cache gave one, the typed name otherwise).
 * Immutable value — the activity holds it in one plain var
 * (loop-thread only, like the invite arm), so one write
 * swaps the whole value — no torn reads.
 */
data class GroupInviteRolePending(
    val groupId: UUID,
    val inviteeId: UUID,
    val inviteeName: String,
) {
    // The invitee name can be the typed name verbatim: it
    // never rides a toString (M6 step 507).
    override fun toString(): String =
        "GroupInviteRolePending(groupId=$groupId, " +
            "inviteeId=$inviteeId, " +
            "inviteeName=<redacted>)"
}

/**
 * One invite-picker row: the role's own row line
 * ([GroupRoleRow.rowLine] — name, title when the grid gave
 * one, member count), with no "(IN ROLE)" mark — the
 * step-72 mark would claim a membership this login never
 * made, and the tap picks the role the invite carries, it
 * does not assign anyone to it.
 */
fun inviteRoleLine(role: GroupRoleRow): String = role.rowLine()

/**
 * True when [roleId] is the base's default invite role —
 * Everyone, the zero UUID — so the picker can name the
 * default without inventing a row for it: the Everyone role
 * rides the grid's role list, and tapping it sends the
 * invite exactly the way step 151 sent it.
 */
fun inviteRoleIsDefault(roleId: UUID): Boolean = roleId == UUID(0, 0)
