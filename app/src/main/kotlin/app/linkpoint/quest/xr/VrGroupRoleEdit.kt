package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 73 — rename + delete group roles from
 * VR (docs/M6-GROUP-ROLE-EDIT.md).
 *
 * Pure Kotlin, no Android imports: the delete arm and the
 * rename validation for the role detail view, over the
 * vendored trunk's `Messages.groupRoleUpdate`
 * (GroupRoleUpdate, Low 378 — the `GroupRoleUpdate` model
 * + builder, ported this step from the message template +
 * the SL viewer source + Lumiya; neither the android trunk
 * nor linkpoint-base carries a 378 id or a builder, so
 * docs/SEAM.md records the divergence).
 *
 * The wire is the template's layout field-for-field
 * (AgentData + GroupData / GroupID + a u8 count + one
 * RoleData block per update: RoleID + Name + Description +
 * Title as Variable 1 strings + Powers as a u64 +
 * UpdateType as a u8), and the codes are the viewer
 * source's `LLRoleChangeType` (`roles_constants.h`): 0
 * none, 1 data, 2 powers, 3 all, 4 create, 5 delete —
 * proven against Lumiya's `SetRoleProperties` (3 for an
 * existing role, 4 for a new one with a fresh random id)
 * and `DeleteRole` (5, empty strings, zero powers), and
 * the viewer's `sendRoleChanges`. A rename sends
 * RC_UPDATE_ALL (3) carrying the role's current title,
 * description and powers beside the new name — the viewer
 * sends the whole record with its change type, never a
 * name alone. A delete sends RC_DELETE (5) with empty
 * strings and zero powers.
 *
 * The honesty rules, all harness-checked:
 * - The grid sends no reply to GroupRoleUpdate, so the
 *   local record follows the send (the step-38 delete
 *   rule): a rename takes the new name — and a delete
 *   drops the role — only when the send returns true, and
 *   a failed send changes nothing. The grid's next role
 *   reply re-states the list wholesale (the step-70 rule),
 *   so any drift corrects itself the next time the list
 *   is asked for — the shell invents no re-request here.
 * - The Everyone role is the zero UUID — the viewer
 *   source's own rule (`LLGroupRoleData::getMembersInRole`:
 *   "if (mRoleID.isNull()) { // This is the everyone role")
 *   — so rename and delete are refused for it by id, never
 *   by name: a group that renamed its Everyone role (the
 *   grid would not allow it, but the check must not depend
 *   on the name either way) still refuses by the id.
 * - A rename draft is validated before it is sent: blank
 *   and unchanged are refused like an inventory rename
 *   (step 41), and a name longer than the wire's own
 *   Variable 1 field can carry is refused too — the
 *   field holds 255 bytes including its NUL, so the text
 *   caps at 254 bytes; the VR keyboard types ASCII only,
 *   so characters and bytes are the same here. No shorter
 *   cap is enforced: the template and the viewer name no
 *   shorter limit, so the grid enforces its own.
 * - Deleting is destructive — the grid drops the role and
 *   every membership in it outright — so the view never
 *   deletes on a single tap. DELETE arms the view; a
 *   second tap on DELETE confirms, and the activity sends.
 *   The arm is per role: a tap while armed for a different
 *   role re-targets the pending mark instead of deleting
 *   the first one, and BACK clears the pending mark, so
 *   navigation never carries a live confirm into another
 *   view. DELETE again disarms, and closing the view or a
 *   fresh login disarms outright.
 * - The model only arms and confirms. The send lives on
 *   the region connect (`RegionConnect.renameGroupRole` /
 *   `deleteGroupRole`), and the record follows the send.
 * - No powers gating: the shell does not check whether
 *   the wearer holds the "Change Role Names, Titles, and
 *   Descriptions" or "Delete roles" power before sending
 *   — the grid enforces it, silently, since no reply
 *   exists to carry the refusal (the step-72 rule).
 * - No role creation here: creating needs a powers
 *   decision the rename never faces (a new role's mask),
 *   so it is the next chunk with its own picker — the
 *   step-72 doc's named candidate, split on the wire's
 *   own seam.
 *
 * Step 75 (docs/M6-GROUP-ROLE-DESC-TITLE.md) edits a
 * role's description and title from the same detail, over
 * the same wire: each sends RC_UPDATE_ALL (3) carrying
 * the role's whole record with the one changed field —
 * the rename's rule, since the grid sends no reply and
 * the viewer sends the whole record with its change
 * type, never a field alone. The viewer's
 * `llgroupmgr.cpp` would compute RC_UPDATE_DATA (1) for
 * a data-only change; the shell follows Lumiya's
 * `SetRoleProperties` (3 for an existing role) and the
 * step-73 rename instead, so one code path covers the
 * name, the description and the title — the grid accepts
 * RC_UPDATE_ALL for any existing-role edit. A blank
 * description or title is a real value here, not a
 * refusal: it clears the field, where a blank name is
 * refused — the name is the role's identity, the
 * description and title are optional text.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * How long a role name may be, in characters: the wire's
 * own Variable 1 field holds 255 bytes including its NUL
 * terminator, so the text caps at 254 bytes — and the VR
 * keyboard types ASCII only, so characters and bytes are
 * the same. The draft is trimmed to this as it is typed,
 * like the inventory rename's 63-character trim (step 41).
 */
const val ROLE_NAME_MAX_LENGTH: Int = 254

/**
 * How long a role description may be, in characters
 * (M6 step 75): the wire's own Variable 1 field holds
 * 255 bytes including its NUL terminator, so the text
 * caps at 254 bytes — the same rule as the name, since
 * the description rides the same RoleData block. The
 * keyboard types ASCII only, so characters and bytes are
 * the same here.
 */
const val ROLE_DESCRIPTION_MAX_LENGTH: Int = 254

/**
 * How long a role title may be, in characters (M6 step
 * 75): the same Variable 1 rule as the name and the
 * description — the title rides the same RoleData block.
 */
const val ROLE_TITLE_MAX_LENGTH: Int = 254

/** The Everyone role's id: the zero UUID, the viewer source's own rule. */
val EVERYONE_ROLE_ID: UUID = UUID(0, 0)

/** True when [roleId] is the Everyone role — the zero UUID, never a name match. */
fun isEveryoneRole(roleId: UUID): Boolean = roleId == EVERYONE_ROLE_ID

/**
 * The refusal for a rename draft that cannot be sent, or
 * null when it can: the Everyone role is refused outright,
 * a blank name is refused, and a name equal to the role's
 * current name is a no-op write the grid would ignore —
 * all three say why on the status line instead of sending
 * a packet that does nothing. A name longer than the
 * wire's Variable 1 field can carry is refused too.
 */
fun validateRoleRename(role: GroupRoleRow, newName: String): String? = when {
    isEveryoneRole(role.id) -> "CANNOT RENAME EVERYONE"
    newName.isBlank() -> "NAME CANNOT BE BLANK"
    newName == role.name -> "NAME UNCHANGED"
    newName.toByteArray(Charsets.UTF_8).size > ROLE_NAME_MAX_LENGTH -> "NAME TOO LONG"
    else -> null
}

/**
 * The refusal for a delete that cannot be sent, or null
 * when it can: the Everyone role is refused outright — the
 * grid holds every member in it, and no delete of it can
 * ever land.
 */
fun validateRoleDelete(roleId: UUID): String? = when {
    isEveryoneRole(roleId) -> "CANNOT DELETE EVERYONE"
    else -> null
}

/**
 * The refusal for a description draft that cannot be
 * sent, or null when it can (M6 step 75): the Everyone
 * role is refused outright, a description equal to the
 * role's current one is a no-op write the grid would
 * ignore, and a description longer than the wire's
 * Variable 1 field can carry is refused too. A blank
 * description is NOT refused — it clears the field,
 * which is a real edit: a role may carry no description,
 * where a role may not carry no name.
 */
fun validateRoleDescription(role: GroupRoleRow, newDescription: String): String? = when {
    isEveryoneRole(role.id) -> "CANNOT EDIT EVERYONE"
    newDescription == role.description -> "DESCRIPTION UNCHANGED"
    newDescription.toByteArray(Charsets.UTF_8).size > ROLE_DESCRIPTION_MAX_LENGTH -> "DESCRIPTION TOO LONG"
    else -> null
}

/**
 * The refusal for a title draft that cannot be sent, or
 * null when it can (M6 step 75): the Everyone role is
 * refused outright, a title equal to the role's current
 * one is a no-op write the grid would ignore, and a
 * title longer than the wire's Variable 1 field can
 * carry is refused too. A blank title is NOT refused —
 * it clears the field, which is a real edit: a role may
 * carry no title, where a role may not carry no name.
 */
fun validateRoleTitle(role: GroupRoleRow, newTitle: String): String? = when {
    isEveryoneRole(role.id) -> "CANNOT EDIT EVERYONE"
    newTitle == role.title -> "TITLE UNCHANGED"
    newTitle.toByteArray(Charsets.UTF_8).size > ROLE_TITLE_MAX_LENGTH -> "TITLE TOO LONG"
    else -> null
}

/** What a tap on DELETE means while the delete arm is considered. */
sealed interface RoleDeleteTap {
    /** The arm is off — the tap is not a delete tap; the activity does nothing with it. */
    object NotArmed : RoleDeleteTap
    /** First tap on this role — it is now pending; a second tap on DELETE confirms. */
    data class FirstTap(val groupId: UUID, val roleId: UUID) : RoleDeleteTap
    /** Second tap on the pending role — the activity sends the delete. */
    data class Confirm(val groupId: UUID, val roleId: UUID) : RoleDeleteTap
}

/**
 * The delete arm: whether DELETE is latched, and which
 * group id + role id — if any — wait for their confirming
 * second tap. An immutable value; [EMPTY] is disarmed with
 * nothing pending, the fresh-login state. The
 * [MemberEject] shape, keyed by role instead of member.
 */
data class RoleDelete(
    val armed: Boolean = false,
    val pendingGroupId: UUID? = null,
    val pendingRoleId: UUID? = null,
) {
    companion object {
        val EMPTY: RoleDelete = RoleDelete()
    }

    /**
     * The DELETE button: latch the arm, or drop it — and
     * the pending mark goes with the arm either way, so a
     * re-arm never carries a stale confirm.
     */
    fun toggleArmed(): RoleDelete =
        RoleDelete(armed = !armed)

    /** Drop the arm outright — closing the view, a fresh login. */
    fun disarm(): RoleDelete = EMPTY

    /** Clear only the pending mark — BACK, or leaving the view. */
    fun clearPending(): RoleDelete = copy(pendingGroupId = null, pendingRoleId = null)

    /**
     * One tap on DELETE for [groupId] + [roleId]:
     * disarmed is not a delete tap; the pending role
     * confirms on its second tap; any other role becomes
     * the pending one.
     */
    fun tap(groupId: UUID, roleId: UUID): Pair<RoleDelete, RoleDeleteTap> =
        when {
            !armed -> this to RoleDeleteTap.NotArmed
            pendingGroupId == groupId && pendingRoleId == roleId ->
                this to RoleDeleteTap.Confirm(groupId, roleId)
            else -> copy(pendingGroupId = groupId, pendingRoleId = roleId) to
                RoleDeleteTap.FirstTap(groupId, roleId)
        }
}
