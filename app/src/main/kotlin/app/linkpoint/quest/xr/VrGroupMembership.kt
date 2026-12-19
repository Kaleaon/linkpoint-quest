package app.linkpoint.quest.xr

import app.linkpoint.core.model.GroupInfo
import java.util.UUID

/**
 * M6 parity, step 55 — the group membership list
 * (docs/M6-GROUP-MEMBERSHIP.md).
 *
 * Pure Kotlin, no Android imports: the wearer's group
 * memberships, as the grid last gave them in
 * AgentGroupDataUpdate (Low 389). The session log step 5
 * built ([VrGroupLog]) holds only the groups that have
 * spoken — a group with no session (no lines arrived) has
 * no entry there, and step 54 could only leave a group
 * from its session view. This is the list that covers the
 * rest: every group the wearer is in, whether or not it
 * has a conversation, so any of them can be left from VR.
 *
 * The list is the grid's latest list, wholesale: each
 * AgentGroupDataUpdate replaces it outright (the same
 * shape as the coarse-nearby whole-region list), so a
 * group the grid no longer lists leaves the view when the
 * next update lands. A leave confirmed by
 * LeaveGroupReply also drops the group locally at once
 * ([withoutGroup]) — the wearer does not wait for the
 * next update to see the leave land. If a later update
 * still lists the group (a stale list, or a membership
 * the grid re-sent), the row comes back — a re-appearing
 * row is honest about what the grid last said, and the
 * wearer leaves it again rather than the shell
 * pretending the grid agreed.
 *
 * Honesty rules, all harness-checked:
 * - The name is the grid's, never invented: a blank name
 *   keeps the membership (the membership is real; only
 *   the label is missing) and displays as
 *   [GROUP_FALLBACK_NAME], the same label the sessions
 *   use — a label, not a name claim.
 * - The list is sorted by display name, case-insensitive,
 *   then by id — two groups sharing a display name stay
 *   distinct and in a stable order, and a leave is always
 *   by id, never by name.
 * - A later entry for the same group id wins (like the
 *   session log's naming): the grid's latest word stands.
 * - The membership says nothing about conversations: a
 *   row's session mark comes from the session log, not
 *   from this list — this list never claims a group has
 *   spoken.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many memberships one page of the list shows — the list layout's nine rows. */
const val MEMBERSHIP_PANEL_VISIBLE_ROWS: Int = 9

/** One membership: the group id and the name as the grid gave it (blank until it does). */
data class MembershipEntry(
    val id: UUID,
    val name: String = "",
    /**
     * Whether this group's notices reach us (M6 step 64 —
     * docs/M6-GROUP-NOTICE-TOGGLE.md): the grid's
     * AgentGroupDataUpdate carries it per group, so the
     * membership holds the grid's word — true until the
     * grid says otherwise, the grid default for a group
     * whose update never arrived.
     */
    val acceptNotices: Boolean = true,
    /**
     * Whether the group shows in our profile (M6 step 65 —
     * docs/M6-GROUP-LISTING.md): the caps
     * AgentGroupDataUpdate event's parallel NewGroupData
     * block carries it per group, and the notices toggle
     * sends this flag back with the acceptance — so a
     * group the wearer opted out of their profile listing
     * on the flat viewer is not re-listed by toggling
     * notices here. Null while the event never carried
     * it: the toggle then sends true, the grid default,
     * exactly as step 64 did — "no listing info" is not
     * "unlisted".
     */
    val listInProfile: Boolean? = null,
) {
    // The name names a group the wearer is in,
    // listed in their profile or not: it never
    // rides a toString (M6 step 509). Id and
    // flags stay.
    override fun toString(): String =
        "MembershipEntry(id=$id, " +
            "name=<redacted>, " +
            "acceptNotices=$acceptNotices, " +
            "listInProfile=$listInProfile)"

    /** The label the wearer sees: the group's real name, or the "Group chat" fallback while unnamed. */
    fun displayName(): String = name.ifBlank { GROUP_FALLBACK_NAME }
}

/**
 * The wearer's memberships: one entry per group, keyed by
 * group id. Immutable value — every update returns the new
 * list, so the activity can hold it in one @Volatile var
 * across the region scope and the UI thread.
 */
data class VrMembership(
    val entries: Map<UUID, MembershipEntry> = emptyMap(),
) {
    // The entries are every group the wearer is
    // in: they stand as a count (M6 step 509).
    override fun toString(): String =
        "VrMembership(" +
            "entries=<redacted:${entries.size}>)"

    /** How many groups the wearer is in. */
    val count: Int get() = entries.size

    /** One membership, or null when the wearer is not in that group. */
    fun member(id: UUID): MembershipEntry? = entries[id]

    /**
     * The memberships in list order: by display name,
     * case-insensitive, then by id — so two groups sharing
     * a display name stay distinct and in a stable order.
     * An empty list lists nothing.
     */
    fun listedMemberships(): List<MembershipEntry> =
        entries.values.sortedWith(
            compareBy(
                { it.displayName().lowercase() },
                { it.id },
            ),
        )

    /**
     * One group dropped (M6 step 55 — leaving a group from
     * the membership view, docs/M6-GROUP-MEMBERSHIP.md): the
     * membership leaves the list outright when the grid's
     * LeaveGroupReply answers success. A group id the list
     * never held drops nothing: the list returns itself, so
     * a stale or foreign reply can never invent a drop.
     * Returns this list unchanged when the group is absent.
     */
    fun withoutGroup(groupId: UUID): VrMembership {
        if (!entries.containsKey(groupId)) return this
        return copy(entries = entries - groupId)
    }

    /**
     * One group's notice acceptance flipped (M6 step 64 —
     * docs/M6-GROUP-NOTICE-TOGGLE.md): the record follows
     * the send, like the tag — the grid's next
     * AgentGroupDataUpdate confirms it, and [fromGroupData]
     * rebuilds the value from the grid's word. A group the
     * list never held flips nothing; a flip to the value
     * already standing returns the same list, so a stale
     * tap can never invent a change.
     * Returns this list unchanged when the group is absent
     * or already holds that value.
     */
    fun withAcceptNotices(groupId: UUID, acceptNotices: Boolean): VrMembership {
        val entry = entries[groupId] ?: return this
        if (entry.acceptNotices == acceptNotices) return this
        return copy(entries = entries + (groupId to entry.copy(acceptNotices = acceptNotices)))
    }

    /**
     * The profile-listing flags merged in (M6 step 65 —
     * docs/M6-GROUP-LISTING.md): the caps
     * AgentGroupDataUpdate event's per-group flags, as
     * [groupListingFromEvent] reads them — only the
     * groups this membership already holds gain or
     * refresh a flag, so a flag for a group the wearer
     * is not in can never invent a membership, and a
     * group the event does not name keeps the flag it
     * had. An empty map returns the same list, so an
     * OpenSim event (no listing information at all)
     * changes nothing.
     * Returns this list unchanged when nothing gains or
     * changes a flag.
     */
    fun withListInProfile(listing: Map<UUID, Boolean>): VrMembership {
        if (listing.isEmpty()) return this
        var changed = false
        var updated = entries
        for ((id, flag) in listing) {
            val entry = updated[id] ?: continue
            if (entry.listInProfile == flag) continue
            updated = updated + (id to entry.copy(listInProfile = flag))
            changed = true
        }
        if (!changed) return this
        return copy(entries = updated)
    }

    /** The list emptied (a fresh login clears it — a new region is a new membership list). */
    fun clear(): VrMembership = EMPTY

    companion object {
        val EMPTY = VrMembership()

        /**
         * The wearer's group list, from AgentGroupDataUpdate:
         * one entry per [GroupInfo], in the grid's order — a
         * later entry for the same group id wins, like a
         * later update from the grid. A blank name keeps the
         * entry (the membership is real; only the label is
         * missing) — [MembershipEntry.displayName] falls
         * back, never a name invented here.
         *
         * The UDP form carries no profile-listing flag, so
         * a wholesale rebuild must not drop the one the
         * caps event already gave us: each group's flag
         * carries forward from [previous] (M6 step 65 —
         * docs/M6-GROUP-LISTING.md), the base's rule for
         * its own UDP feed ("keep the value the caps feed
         * gave us"). A group [previous] never held starts
         * unknown, and a group the new list drops loses
         * its flag with its membership.
         */
        fun fromGroupData(groups: List<GroupInfo>, previous: VrMembership = EMPTY): VrMembership {
            var entries = emptyMap<UUID, MembershipEntry>()
            for (group in groups) {
                entries = entries + (
                    group.id to MembershipEntry(
                        group.id, group.name, group.acceptNotices,
                        previous.member(group.id)?.listInProfile,
                    )
                )
            }
            return VrMembership(entries)
        }
    }
}

/**
 * How many pages the membership list needs — the list
 * paged at [MEMBERSHIP_PANEL_VISIBLE_ROWS] rows, so a
 * wearer in more than nine groups still reaches every
 * one (the grid allows up to 70). At least one page, even
 * for an empty list — the empty list is a page, not a
 * broken panel.
 */
fun membershipPageCount(entries: List<MembershipEntry>): Int {
    val count = (entries.size + MEMBERSHIP_PANEL_VISIBLE_ROWS - 1) / MEMBERSHIP_PANEL_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The entries on one page — the page clamped into range,
 * so a stale page (a view left open across an update that
 * shrank the list, or a tap racing a page turn) never
 * reads past the list. A negative page reads as the
 * first, one past the end as the last.
 */
fun membershipPageRows(entries: List<MembershipEntry>, page: Int): List<MembershipEntry> {
    val count = membershipPageCount(entries)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * MEMBERSHIP_PANEL_VISIBLE_ROWS
    val to = minOf(from + MEMBERSHIP_PANEL_VISIBLE_ROWS, entries.size)
    if (from >= entries.size) return emptyList()
    return entries.subList(from, to)
}
