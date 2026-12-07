package app.linkpoint.quest.xr

import app.linkpoint.core.model.GroupRole
import app.linkpoint.core.net.Incoming
import java.util.UUID
import kotlin.math.max

/**
 * M6 parity, step 70 — a group's roles from VR
 * (docs/M6-GROUP-ROLES.md).
 *
 * Pure Kotlin, no Android imports: a group's roles, as
 * the grid last gave them in GroupRoleDataReply (Low 372)
 * answering our GroupRoleDataRequest (Low 371). The wire is
 * the vendored trunk's (`Messages.groupRoleDataRequest` +
 * the `GroupRolesData` decode + the `GroupRole` model),
 * ported field-for-field from linkpoint-base — the android
 * trunk carries no builder for it and parses no inbound
 * GroupRoleDataReply, so docs/SEAM.md records the
 * divergence. The role list is the grid's latest list,
 * wholesale per group, the base's `groupStore.roles`
 * shape: each reply replaces that group's roles
 * outright.
 *
 * The reply carries the grid's total role count beside
 * the roles themselves, and the block holds at most 255
 * roles (the count is a u8) — a group larger than that
 * reads as a partial list, so the store keeps the total
 * beside the roles and the view says how many of how
 * many it shows, never inventing the rest. Roles are a
 * read this step: assigning members to roles
 * (GroupRoleChanges, Low 342) is a later chunk.
 *
 * Honesty rules, all harness-checked:
 * - The list is the grid's latest list, wholesale: each
 *   reply replaces the group's roles outright (the same
 *   shape as the member list), so a role the grid removed
 *   leaves the view when the next reply lands.
 * - The rows are sorted by name, case-insensitive, then
 *   by id (the membership list's idiom) — two roles
 *   sharing a name stay distinct and in a stable order,
 *   and a role is always found by id, never by name.
 * - A reply for a group nobody asked about replaces its
 *   list all the same (the grid only answers a request, so
 *   an unasked reply cannot arrive) — the notices
 *   listener's rule.
 * - The powers bitmask rides the model (the base's field,
 *   field-for-field) and the row (step 71): the detail
 *   names the powers through [VrGroupPowers]
 *   (docs/M6-GROUP-POWERS.md) instead of printing the raw
 *   hex — a raw hex is not a permission the wearer can
 *   read.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many roles one page of the list shows — the list layout's nine rows. */
const val GROUP_ROLES_PANEL_VISIBLE_ROWS: Int = 9

/** How many lines of a role's description the detail shows — the rest reads as a cut. */
const val GROUP_ROLE_DESCRIPTION_MAX_LINES: Int = 2

/**
 * One role row, as the panel draws it: the role id, its
 * name, its title (the text a member of the role shows
 * after their name), its description, and how many
 * members hold it — plus the role's powers bitmask (M6,
 * step 71), so the detail can name the powers without a
 * second lookup: the mask rides the row the list already
 * holds.
 */
data class GroupRoleRow(
    val id: UUID,
    val name: String,
    val title: String = "",
    val description: String = "",
    val memberCount: Int = 0,
    val powers: Long = 0L,
) {
    /**
     * One list row: the name, the title when the grid gave
     * one, and the member count — all ASCII, so the panel
     * font carries them.
     */
    fun rowLine(): String {
        val titled = if (title.isBlank()) name else "$name - $title"
        return "$titled ($memberCount)"
    }

    companion object {
        /** One row from a grid role — the name is the grid's own text, never invented. */
        fun fromRole(role: GroupRole): GroupRoleRow = GroupRoleRow(
            id = role.id,
            name = role.name,
            title = role.title,
            description = role.description,
            memberCount = role.memberCount,
            powers = role.powers,
        )
    }
}

/**
 * The description wrapped for the role detail: word-wrapped
 * ([wrapDialogMessage] — the dialog view's wrapper, so the
 * views wrap alike) and capped at
 * [GROUP_ROLE_DESCRIPTION_MAX_LINES] lines. A blank
 * description wraps to nothing — the panel draws
 * "DESCRIPTION: -" for it instead. When the text runs
 * longer than the cap, the last shown line ends with
 * "..." so the cut reads as a cut, never as the whole
 * text — three dots, ASCII, so the panel font carries
 * them. The profile view's [profileAboutLines] idiom, at
 * two lines instead of four.
 */
fun roleDescriptionLines(description: String, maxChars: Int): List<String> {
    if (description.isBlank()) return emptyList()
    val wrapped = wrapDialogMessage(description, maxChars)
    if (wrapped.size <= GROUP_ROLE_DESCRIPTION_MAX_LINES) return wrapped
    val shown = wrapped.take(GROUP_ROLE_DESCRIPTION_MAX_LINES).toMutableList()
    val last = shown.last()
    shown[shown.lastIndex] = when {
        last.length + 3 <= maxChars -> "$last..."
        maxChars > 3 -> last.dropLast(3) + "..."
        else -> last
    }
    return shown
}

/**
 * A group's roles: the role lists per group + the grid's
 * total count per group. Immutable value — every update
 * returns the new store, so the activity can hold it in
 * one @Volatile var across the region scope and the UI
 * thread. [counts] is the reply's role count per group:
 * the total the grid reports, which the list may only
 * partly hold (the reply carries at most 255 roles).
 */
data class VrGroupRoles(
    val roles: Map<UUID, List<GroupRole>> = emptyMap(),
    val counts: Map<UUID, Int> = emptyMap(),
) {
    /** True when this group has a list — the reply landed at least once. */
    fun hasList(groupId: UUID): Boolean = roles.containsKey(groupId)

    /** The grid's total role count for [groupId], or null when no reply ever landed. */
    fun roleCount(groupId: UUID): Int? = counts[groupId]

    /**
     * The roles for [groupId] as rows, sorted by name
     * case-insensitive, then by id — the membership list's
     * idiom, so two roles sharing a name stay distinct and
     * in a stable order. A group with no list lists
     * nothing.
     */
    fun listedRoles(groupId: UUID): List<GroupRoleRow> {
        val list = roles[groupId] ?: return emptyList()
        return list
            .map { GroupRoleRow.fromRole(it) }
            .sortedWith(compareBy({ it.name.lowercase() }, { it.id }))
    }

    /** One role by id, or null when this group holds no such role. */
    fun role(groupId: UUID, roleId: UUID): GroupRole? =
        roles[groupId]?.firstOrNull { it.id == roleId }

    /**
     * Record a role-list reply (the base's `applyRoles`
     * rule): the group's list is replaced outright, and the
     * grid's total count stands beside it. A group id the
     * reply never named keeps its old list.
     */
    fun withRoles(data: Incoming.GroupRolesData): VrGroupRoles =
        withRoles(data.groupId, data.roles, data.roleCount)

    /**
     * Record a role list: the group, its roles wholesale,
     * and the grid's total count beside them. A group id
     * the answer never named keeps its old list — so a role
     * the grid removed leaves the view when the next reply
     * lands.
     */
    fun withRoles(groupId: UUID, roles: List<GroupRole>, roleCount: Int): VrGroupRoles =
        copy(
            roles = this.roles + (groupId to roles),
            counts = counts + (groupId to roleCount),
        )

    /**
     * Record a rename (M6 step 73): the role in [groupId]
     * with [roleId] takes [name] — the other fields stand,
     * so the row re-sorts by name the next time the list is
     * read, the same way a reply re-sorts it. The record
     * follows the send (the step-38 delete rule): the caller
     * applies this only when the GroupRoleUpdate went out.
     * A group with no such role returns the same store.
     */
    fun withRenamed(groupId: UUID, roleId: UUID, name: String): VrGroupRoles {
        val list = roles[groupId] ?: return this
        if (list.none { it.id == roleId }) return this
        return copy(
            roles = roles + (groupId to list.map {
                if (it.id == roleId) it.copy(name = name) else it
            }),
        )
    }

    /**
     * Record a description edit (M6 step 75): the role in
     * [groupId] with [roleId] takes [description] — the
     * other fields stand, so the row does not re-sort (the
     * name never moves here). The record follows the send
     * (the step-38 delete rule): the caller applies this
     * only when the GroupRoleUpdate went out. A group with
     * no such role returns the same store.
     */
    fun withEditedDescription(groupId: UUID, roleId: UUID, description: String): VrGroupRoles {
        val list = roles[groupId] ?: return this
        if (list.none { it.id == roleId }) return this
        return copy(
            roles = roles + (groupId to list.map {
                if (it.id == roleId) it.copy(description = description) else it
            }),
        )
    }

    /**
     * Record a title edit (M6 step 75): the role in
     * [groupId] with [roleId] takes [title] — the other
     * fields stand, so the row does not re-sort (the name
     * never moves here). The record follows the send (the
     * step-38 delete rule): the caller applies this only
     * when the GroupRoleUpdate went out. A group with no
     * such role returns the same store.
     */
    fun withEditedTitle(groupId: UUID, roleId: UUID, title: String): VrGroupRoles {
        val list = roles[groupId] ?: return this
        if (list.none { it.id == roleId }) return this
        return copy(
            roles = roles + (groupId to list.map {
                if (it.id == roleId) it.copy(title = title) else it
            }),
        )
    }

    /**
     * Record a powers edit (M6 step 76): the role in
     * [groupId] with [roleId] takes [powers] — the other
     * fields stand, so the row does not re-sort (the name
     * never moves here). The record follows the send (the
     * step-38 delete rule): the caller applies this only
     * when the GroupRoleUpdate went out. A group with no
     * such role returns the same store.
     */
    fun withEditedPowers(groupId: UUID, roleId: UUID, powers: Long): VrGroupRoles {
        val list = roles[groupId] ?: return this
        if (list.none { it.id == roleId }) return this
        return copy(
            roles = roles + (groupId to list.map {
                if (it.id == roleId) it.copy(powers = powers) else it
            }),
        )
    }

    /**
     * Record a delete (M6 step 73): the role in [groupId]
     * with [roleId] leaves the list, and the grid's total
     * count comes down by one — the reply carries no new
     * count, so the next full reply re-states it (the
     * member list's idiom, step 69). The record follows the
     * send (the step-38 delete rule): the caller applies
     * this only when the GroupRoleUpdate went out. A group
     * with no such role returns the same store — the count
     * never moves for a role that was never there.
     */
    fun withoutRole(groupId: UUID, roleId: UUID): VrGroupRoles {
        val list = roles[groupId] ?: return this
        if (list.none { it.id == roleId }) return this
        val kept = list.filterNot { it.id == roleId }
        val count = counts[groupId]
        return copy(
            roles = roles + (groupId to kept),
            counts = if (count == null) counts else counts + (groupId to maxOf(count - 1, kept.size)),
        )
    }

    /**
     * Record a create (M6 step 74): the role in [groupId]
     * joins the list, and the grid's total count comes up
     * by one — the reply carries no new count, so the next
     * full reply re-states it (the member list's idiom,
     * step 69). The record follows the send (the step-38
     * delete rule): the caller applies this only when the
     * GroupRoleUpdate went out, carrying the fresh id the
     * send carried. A group with no list returns the same
     * store — the create validation refuses without a list,
     * so a create with nowhere to land never reaches here.
     */
    fun withCreated(groupId: UUID, role: GroupRole): VrGroupRoles {
        val list = roles[groupId] ?: return this
        val kept = list + role
        val count = counts[groupId]
        return copy(
            roles = roles + (groupId to kept),
            counts = if (count == null) counts else counts + (groupId to maxOf(count + 1, kept.size)),
        )
    }

    /**
     * Drop everything one group listed (M6 step 70): its
     * roles and its count. A group with nothing here
     * returns the same store — the drop is a no-op for a
     * group that never listed, never a fresh object. The
     * list is gone, not emptied: a group with no list lists
     * nothing either way, but a dropped list also forgets
     * the fetch, so reopening its roles asks the grid
     * again.
     */
    fun withoutGroup(groupId: UUID): VrGroupRoles {
        if (!roles.containsKey(groupId) && !counts.containsKey(groupId)) return this
        return copy(roles = roles - groupId, counts = counts - groupId)
    }

    /** The store emptied (a fresh login clears it — a new region is a new role store). */
    fun clear(): VrGroupRoles = EMPTY

    companion object {
        val EMPTY = VrGroupRoles()
    }
}

/**
 * How many pages the role list needs — the list paged at
 * [GROUP_ROLES_PANEL_VISIBLE_ROWS] rows, so a group with
 * more than nine roles still reaches every one (the
 * reply carries up to 255). At least one page, even for an
 * empty list — the empty list is a page, not a broken
 * panel.
 */
fun rolesPageCount(entries: List<GroupRoleRow>): Int {
    val count = (entries.size + GROUP_ROLES_PANEL_VISIBLE_ROWS - 1) / GROUP_ROLES_PANEL_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The entries on one page — the page clamped into range,
 * so a stale page (a view left open across a list reply
 * that shrank the list, or a tap racing a page turn) never
 * reads past the list. A negative page reads as the first,
 * one past the end as the last.
 */
fun rolesPageRows(entries: List<GroupRoleRow>, page: Int): List<GroupRoleRow> {
    val count = rolesPageCount(entries)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * GROUP_ROLES_PANEL_VISIBLE_ROWS
    val to = minOf(from + GROUP_ROLES_PANEL_VISIBLE_ROWS, entries.size)
    if (from >= entries.size) return emptyList()
    return entries.subList(from, to)
}
