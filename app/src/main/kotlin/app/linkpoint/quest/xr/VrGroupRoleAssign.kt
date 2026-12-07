package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 72 — assign roles to a group member
 * from VR (docs/M6-GROUP-ROLE-ASSIGN.md).
 *
 * Pure Kotlin, no Android imports: the record of the role
 * assignments this login made, over the vendored trunk's
 * `Messages.groupRoleChanges` (GroupRoleChanges, Low 342
 * — the `GroupRoleChange` model + builder, ported
 * field-for-field from linkpoint-base; the android trunk
 * carries neither, so docs/SEAM.md records the
 * divergence).
 *
 * The honesty rules, all harness-checked:
 * - The grid sends no reply to GroupRoleChanges and no
 *   wire reports which roles a member already holds —
 *   GroupRoleDataReply carries a count per role, never
 *   member ids — so the record is this login's own: a
 *   role reads "(IN ROLE)" only when this login assigned
 *   the member to it. A member who held the role before
 *   this login shows no mark until this login assigns
 *   them; tapping their row then sends a redundant add,
 *   which the grid accepts — the mark never claims to be
 *   the grid's record.
 * - The record follows the send (the step-38 delete
 *   rule): a failed send changes nothing, because the
 *   grid still holds the old membership. There is no
 *   echo to wait for — GroupRoleChanges has no reply —
 *   so the send itself is the confirmation, like the
 *   group tag (step 56).
 * - A tap toggles: a role this login assigned reads as
 *   assigned, and tapping it again sends a remove (the
 *   step-34 gesture idiom — the grid sends no
 *   gesture-active echo there either, so the mark follows
 *   this login's own record). A role this login removed
 *   reads as unassigned, and tapping it again sends an
 *   add back.
 * - The record survives a region crossing and a group
 *   leave (the mute set's rule, step 35) and clears on a
 *   fresh login — the assignments belong to the login,
 *   not the region.
 * - A role's member count on a picker row is the grid's
 *   last count from the role list, never updated by our
 *   send: the grid re-states the counts on the next role
 *   reply, and the shell invents none.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One role assignment this login made: the group, the role, the member. Found by id, never by name. */
data class RoleAssignment(
    val groupId: UUID,
    val roleId: UUID,
    val memberId: UUID,
)

/**
 * The role assignments this login made: the triples the
 * shell added, and the triples it removed again — one
 * value holds both sets, so one volatile swap carries an
 * assignment and its toggle together (the `VrMute` shape).
 * Immutable value — every update returns the new store,
 * so the activity can hold it in one @Volatile var.
 */
data class VrRoleAssignments(
    val assigned: Set<RoleAssignment> = emptySet(),
    val removed: Set<RoleAssignment> = emptySet(),
) {
    /** True when this login assigned [memberId] to [roleId] in [groupId] — the picker's "(IN ROLE)" mark. */
    fun isAssigned(groupId: UUID, roleId: UUID, memberId: UUID): Boolean =
        RoleAssignment(groupId, roleId, memberId) in assigned

    /** True when this login removed [memberId] from [roleId] in [groupId] after assigning them — the toggle's other side. */
    fun isRemoved(groupId: UUID, roleId: UUID, memberId: UUID): Boolean =
        RoleAssignment(groupId, roleId, memberId) in removed

    /**
     * The tap's send: true when the tap should add the
     * member to the role, false when it should remove
     * them — add unless this login already assigned them
     * (the gesture toggle's rule). A role this login
     * removed reads as unassigned, so tapping it again
     * adds it back.
     */
    fun assignOnTap(groupId: UUID, roleId: UUID, memberId: UUID): Boolean =
        !isAssigned(groupId, roleId, memberId)

    /**
     * Record an add (the send already went out): the
     * triple joins the assigned set and leaves the
     * removed set — an add after a remove is a fresh
     * assignment, not both at once.
     */
    fun withAssigned(groupId: UUID, roleId: UUID, memberId: UUID): VrRoleAssignments {
        val triple = RoleAssignment(groupId, roleId, memberId)
        if (triple in assigned) return this
        return copy(assigned = assigned + triple, removed = removed - triple)
    }

    /**
     * Record a remove (the send already went out): the
     * triple joins the removed set and leaves the
     * assigned set — a remove after an add undoes it, so
     * the same triple is never in both sets.
     */
    fun withRemoved(groupId: UUID, roleId: UUID, memberId: UUID): VrRoleAssignments {
        val triple = RoleAssignment(groupId, roleId, memberId)
        if (triple in removed && triple !in assigned) return this
        return copy(assigned = assigned - triple, removed = removed + triple)
    }

    /**
     * The roles this login assigned [memberId] in
     * [groupId], as ids — the picker's "(IN ROLE)" marks
     * for that member. A member with no assignments this
     * login marks nothing.
     */
    fun assignedRoleIds(groupId: UUID, memberId: UUID): Set<UUID> =
        assigned.filter { it.groupId == groupId && it.memberId == memberId }.map { it.roleId }.toSet()

    /** The store emptied (a fresh login clears it — the assignments belong to the login, not the region). */
    fun clear(): VrRoleAssignments = EMPTY

    companion object {
        val EMPTY = VrRoleAssignments()
    }
}

/**
 * One role-picker row: the role's own row line
 * ([GroupRoleRow.rowLine] — name, title when the grid
 * gave one, member count) plus " (IN ROLE)" when this
 * login assigned the member to it — the mark is the
 * login's record, never the grid's, so an unmarked row
 * may still hold the member from before this login.
 */
fun roleAssignLine(role: GroupRoleRow, assigned: Boolean): String =
    if (assigned) "${role.rowLine()} (IN ROLE)" else role.rowLine()
