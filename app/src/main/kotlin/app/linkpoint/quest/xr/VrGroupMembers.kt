package app.linkpoint.quest.xr

import app.linkpoint.core.model.GroupMember
import app.linkpoint.core.net.Incoming
import java.util.UUID
import kotlin.math.max

/**
 * M6 parity, step 66 — a group's member list from VR
 * (docs/M6-GROUP-MEMBERS.md).
 *
 * Pure Kotlin, no Android imports: a group's members, as
 * the grid last gave them in GroupMembersReply (Low 367)
 * answering our GroupMembersRequest (Low 366). The wire is
 * the vendored trunk's (`Messages.groupMembersRequest` +
 * the `GroupMembersData` decode + the `GroupMember` model),
 * ported field-for-field from linkpoint-base — the android
 * trunk carries no builder for it and parses no inbound
 * GroupMembersReply, so docs/SEAM.md records the
 * divergence. The member list is the grid's latest list,
 * wholesale per group, the base's `groupStore.members`
 * shape: each reply replaces that group's members
 * outright.
 *
 * The reply carries the grid's total member count beside
 * the members themselves, and the block holds at most 255
 * members (the count is a u8) — a group larger than that
 * reads as a partial list, so the store keeps the total
 * beside the members and the view says how many of how
 * many it shows, never inventing the rest. The
 * GroupMemberData capability path (the base's large-group
 * path, an LLSD POST over the region's GroupMemberData
 * capability) is a named later chunk — the UDP request
 * answers every group the dataserver lists, and the
 * partial-list honesty is what this step owns.
 *
 * Honesty rules, all harness-checked:
 * - The list is the grid's latest list, wholesale: each
 *   reply replaces the group's members outright (the same
 *   shape as the notice list), so a member who left the
 *   group leaves the view when the next reply lands.
 * - The name is never invented: a member's display name
 *   comes from the region's GetDisplayNames lookup, and an
 *   unresolved member reads [CHAT_FALLBACK_SENDER]
 *   ("Resident") until it answers — never a UUID on a row.
 * - The rows are sorted by display name, case-insensitive,
 *   then by id (the membership list's idiom) — two members
 *   sharing a display name stay distinct and in a stable
 *   order, and a member is always found by id, never by
 *   name.
 * - Online is the grid's word, not ours: the reply's
 *   online-status string reads "Online" / "Offline" on the
 *   UDP path, and anything else reads as offline — a
 *   member the grid never named online is never shown
 *   online.
 * - A reply for a group nobody asked about replaces its
 *   list all the same (the grid only answers a request, so
 *   an unasked reply cannot arrive) — the notices
 *   listener's rule.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many members one page of the list shows — the list layout's nine rows. */
const val GROUP_MEMBERS_PANEL_VISIBLE_ROWS: Int = 9

/**
 * One member row, as the panel draws it: the member id,
 * the display name as the GetDisplayNames lookup gave it
 * (or [CHAT_FALLBACK_SENDER] while unresolved), whether
 * the grid says they are online, their group title, and
 * whether they own the group — plus the donated square
 * meters the detail names.
 */
data class GroupMemberRow(
    val id: UUID,
    val displayName: String,
    val online: Boolean,
    val title: String = "",
    val isOwner: Boolean = false,
    val contribution: Int = 0,
) {
    /**
     * One list row: the name, the title when the grid gave
     * one, and the online mark — all ASCII, so the panel
     * font carries them. An owner reads the same way on
     * the row; the detail names them.
     */
    fun rowLine(): String {
        val titled = if (title.isBlank()) displayName else "$displayName - $title"
        return "$titled (${if (online) "Online" else "Offline"})"
    }

    companion object {
        /**
         * One row from a grid member + the resolved names:
         * the name is the lookup's word, or
         * [CHAT_FALLBACK_SENDER] while it has not answered
         * — never the UUID. Online is the grid's "Online"
         * string, case-insensitive; anything else reads as
         * offline.
         */
        fun fromMember(member: GroupMember, names: Map<UUID, String>): GroupMemberRow {
            val name = names[member.id]?.ifBlank { CHAT_FALLBACK_SENDER } ?: CHAT_FALLBACK_SENDER
            return GroupMemberRow(
                id = member.id,
                displayName = name,
                online = member.onlineStatus.equals("Online", ignoreCase = true),
                title = member.title,
                isOwner = member.isOwner,
                contribution = member.contribution,
            )
        }
    }
}

/**
 * A group's members: the member lists per group + the
 * grid's total count per group. Immutable value — every
 * update returns the new store, so the activity can hold
 * it in one @Volatile var across the region scope and the
 * UI thread. [counts] is the reply's member count per
 * group: the total the grid reports, which the list may
 * only partly hold (the reply carries at most 255
 * members).
 */
data class VrGroupMembers(
    val members: Map<UUID, List<GroupMember>> = emptyMap(),
    val counts: Map<UUID, Int> = emptyMap(),
) {
    /** True when this group has a list — the reply landed at least once. */
    fun hasList(groupId: UUID): Boolean = members.containsKey(groupId)

    /** The grid's total member count for [groupId], or null when no reply ever landed. */
    fun memberCount(groupId: UUID): Int? = counts[groupId]

    /**
     * The members for [groupId] as rows, sorted by display
     * name case-insensitive, then by id — the membership
     * list's idiom, so two members sharing a display name
     * stay distinct and in a stable order. A group with no
     * list lists nothing.
     */
    fun listedMembers(groupId: UUID, names: Map<UUID, String> = emptyMap()): List<GroupMemberRow> {
        val list = members[groupId] ?: return emptyList()
        return list
            .map { GroupMemberRow.fromMember(it, names) }
            .sortedWith(compareBy({ it.displayName.lowercase() }, { it.id }))
    }

    /** One member by id, or null when this group holds no such member. */
    fun member(groupId: UUID, memberId: UUID): GroupMember? =
        members[groupId]?.firstOrNull { it.id == memberId }

    /**
     * Record a member-list reply (the base's `applyMembers`
     * rule): the group's list is replaced outright, and the
     * grid's total count stands beside it. A group id the
     * reply never named keeps its old list.
     */
    fun withMembers(data: Incoming.GroupMembersData): VrGroupMembers =
        copy(
            members = members + (data.groupId to data.members),
            counts = counts + (data.groupId to data.memberCount),
        )

    /**
     * Drop everything one group listed (M6 step 66): its
     * members and its count. A group with nothing here
     * returns the same store — the drop is a no-op for a
     * group that never listed, never a fresh object. The
     * list is gone, not emptied: a group with no list lists
     * nothing either way, but a dropped list also forgets
     * the fetch, so reopening its members asks the grid
     * again.
     */
    fun withoutGroup(groupId: UUID): VrGroupMembers {
        if (!members.containsKey(groupId) && !counts.containsKey(groupId)) return this
        return copy(members = members - groupId, counts = counts - groupId)
    }

    /** The store emptied (a fresh login clears it — a new region is a new member store). */
    fun clear(): VrGroupMembers = EMPTY

    companion object {
        val EMPTY = VrGroupMembers()
    }
}

/**
 * How many pages the member list needs — the list paged at
 * [GROUP_MEMBERS_PANEL_VISIBLE_ROWS] rows, so a group with
 * more than nine members still reaches every one (the
 * reply carries up to 255). At least one page, even for an
 * empty list — the empty list is a page, not a broken
 * panel.
 */
fun membersPageCount(entries: List<GroupMemberRow>): Int {
    val count = (entries.size + GROUP_MEMBERS_PANEL_VISIBLE_ROWS - 1) / GROUP_MEMBERS_PANEL_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The entries on one page — the page clamped into range,
 * so a stale page (a view left open across a list reply
 * that shrank the list, or a tap racing a page turn) never
 * reads past the list. A negative page reads as the first,
 * one past the end as the last.
 */
fun membersPageRows(entries: List<GroupMemberRow>, page: Int): List<GroupMemberRow> {
    val count = membersPageCount(entries)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * GROUP_MEMBERS_PANEL_VISIBLE_ROWS
    val to = minOf(from + GROUP_MEMBERS_PANEL_VISIBLE_ROWS, entries.size)
    if (from >= entries.size) return emptyList()
    return entries.subList(from, to)
}
