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
 * capability) landed as M6, step 68
 * (docs/M6-GROUP-MEMBER-DATA.md): when the region offers
 * the capability the list comes back whole, no 255 cap,
 * and the UDP reply is only the fallback.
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
 *   UDP path, and anything else reads as offline — except
 *   a caps-path last-login date, which is not an online
 *   word at all: it reads as a last-seen, so a member the
 *   grid never named online is never shown online, and a
 *   member the grid never called offline is never shown
 *   offline either.
 * - A reply for a group nobody asked about replaces its
 *   list all the same (the grid only answers a request, so
 *   an unasked reply cannot arrive) — the notices
 *   listener's rule.
 * - DETAIL FILTER (M6, step 254 — docs/M6-MEMBER-
 *   DETAIL-FILTER.md): the member detail's five lines
 *   each clipped to the detail area's width, so a long
 *   display name or group title (the grid's own text,
 *   unbounded here) lost its tail with no way to read
 *   it. Now the lines wrap whole, page eight at a time
 *   in the detail area's free height and filter by
 *   their displayed wrapped lines.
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
 * meters the detail names. A member from the caps path
 * (M6, step 68 — docs/M6-GROUP-MEMBER-DATA.md) carries no
 * live online flag: the grid reports their last login
 * instead, so [lastLogin] holds that date and [online]
 * stays false — the row reads "last seen <date>", never
 * "Offline" for a member the grid never called offline.
 */
data class GroupMemberRow(
    val id: UUID,
    val displayName: String,
    val online: Boolean,
    val title: String = "",
    val isOwner: Boolean = false,
    val contribution: Int = 0,
    val lastLogin: String = "",
) {
    // The title and last-login date are the member's
    // own standing in the group: neither rides a
    // toString into a log or bug report (M6 step
    // 508). Id, name and flags stay.
    override fun toString(): String =
        "GroupMemberRow(id=$id, " +
            "displayName=$displayName, online=$online, " +
            "title=<redacted>, isOwner=$isOwner, " +
            "contribution=$contribution, " +
            "lastLogin=<redacted>)"

    /**
     * The online mark: "Online" for a member the grid
     * named online, "last seen <date>" for a caps-path
     * member whose last login the grid reported, "Offline"
     * otherwise — a member is never shown offline on a
     * date.
     */
    fun statusMark(): String = when {
        online -> "Online"
        lastLogin.isNotBlank() -> "last seen $lastLogin"
        else -> "Offline"
    }

    /**
     * The detail's STATUS line, in the panel's capitals:
     * ONLINE, LAST SEEN <date>, or OFFLINE.
     */
    fun statusLine(): String = when {
        online -> "ONLINE"
        lastLogin.isNotBlank() -> "LAST SEEN $lastLogin"
        else -> "OFFLINE"
    }

    /**
     * One list row: the name, the title when the grid gave
     * one, and the online mark — all ASCII, so the panel
     * font carries them. An owner reads the same way on
     * the row; the detail names them.
     */
    fun rowLine(): String {
        val titled = if (title.isBlank()) displayName else "$displayName - $title"
        return "$titled (${statusMark()})"
    }

    companion object {
        /**
         * One row from a grid member + the resolved names:
         * the name is the lookup's word, or
         * [CHAT_FALLBACK_SENDER] while it has not answered
         * — never the UUID. Online is the grid's "Online"
         * string, case-insensitive; anything else reads as
         * offline — except a caps-path last-login date,
         * which is not an online word at all: any status
         * string that is neither "Online" nor "Offline"
         * is the date the caps path reported, carried as
         * [lastLogin] so the row can say when the member
         * was last seen instead of calling them offline.
         */
        fun fromMember(member: GroupMember, names: Map<UUID, String>): GroupMemberRow {
            val name = names[member.id]?.ifBlank { CHAT_FALLBACK_SENDER } ?: CHAT_FALLBACK_SENDER
            val online = member.onlineStatus.equals("Online", ignoreCase = true)
            val lastLogin = if (online || member.onlineStatus.equals("Offline", ignoreCase = true)) {
                ""
            } else {
                member.onlineStatus
            }
            return GroupMemberRow(
                id = member.id,
                displayName = name,
                online = online,
                title = member.title,
                isOwner = member.isOwner,
                contribution = member.contribution,
                lastLogin = lastLogin,
            )
        }
    }
}

/**
 * The member detail's five lines, unwrapped (step
 * 254): NAME, TITLE ("-" when the grid gave none),
 * CONTRIBUTION, OWNER, STATUS — the lines the
 * detail used to clip one by one. The member id is
 * not a line, never a haystack.
 */
fun memberDetailTextLines(member: GroupMemberRow): List<String> = listOf(
    "NAME: ${member.displayName}",
    "TITLE: ${member.title.ifBlank { "-" }}",
    "CONTRIBUTION: ${member.contribution}",
    "OWNER: ${if (member.isOwner) "YES" else "NO"}",
    "STATUS: ${member.statusLine()}",
)

/**
 * How many wrapped detail lines one detail page
 * shows (step 254 — docs/M6-MEMBER-DETAIL-
 * FILTER.md): eight lines at the detail area's
 * 28 px pitch fill y 48..272 at the default
 * panel size, clear of the FILTER / PREV / NEXT
 * band below them and the PROFILE / ROLES /
 * EJECT band under that — the free height the
 * five clipped lines never used.
 */
const val MEMBER_DETAIL_MAX_LINES: Int = 8

/**
 * The member detail's lines wrapped whole (step
 * 254): each of [memberDetailTextLines]' five
 * lines word-wrapped ([wrapDialogMessage] — the
 * dialog view's wrapper, so the views wrap
 * alike), no clip — the panel pages them
 * [MEMBER_DETAIL_MAX_LINES] at a time, so a long
 * name or title is readable to its end. Explicit
 * breaks in a field wrap as breaks.
 */
fun memberDetailLines(member: GroupMemberRow, maxChars: Int): List<String> =
    memberDetailTextLines(member).flatMap { wrapDialogMessage(it, maxChars) }

/**
 * How many characters one detail line holds at
 * this panel size (step 254) — the one definition
 * the renderer draws with and the activity clamps
 * / counts with, so the counted lines are the
 * drawn lines. The lines keep the detail area's
 * full width.
 */
fun memberDetailMaxChars(width: Int, height: Int): Int {
    val lineScale = pxScale(2, height)
    val lw = (GroupMembersDetailLayout.detailArea.w * width).toInt()
    return maxOf(1, lw / (6 * lineScale))
}

/**
 * The longest member-detail-filter query the
 * keyboard takes (step 254 — docs/M6-MEMBER-
 * DETAIL-FILTER.md): the readers' cap.
 */
const val MEMBER_DETAIL_FILTER_MAX_LENGTH: Int = 63

/**
 * The wrapped detail lines narrowed to [query]
 * (step 254): the place-detail filter (step
 * 253) over the member detail. A blank query is
 * the identity — every wrapped line, order
 * untouched. Otherwise the query is trimmed and
 * matched case-insensitively as a substring of
 * each displayed wrapped line alone, never
 * concatenated, so a phrase split across a wrap
 * boundary does not match. The member id is not
 * a detail line, never a haystack; the wrap
 * never changes under a query. Purely local: no
 * wire, no re-ask of the grid.
 */
fun memberDetailFilter(lines: List<String>, query: String): List<String> {
    val needle = query.trim()
    if (needle.isEmpty()) return lines
    return lines.filter { it.contains(needle, ignoreCase = true) }
}

/** What a tap on the detail's FILTER button means (step 254). */
sealed interface MemberDetailFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : MemberDetailFilterTap
    /** A query stands — the tap clears it, the readers' toggle shape. */
    object Clear : MemberDetailFilterTap
}

/** One FILTER tap, gated (step 254) — blank DONE clears the same way ([memberDetailFilterApply]). */
fun memberDetailFilterTap(query: String): MemberDetailFilterTap =
    if (query.isBlank()) MemberDetailFilterTap.OpenKeyboard
    else MemberDetailFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 254):
 * the draft trimmed, capped at
 * [MEMBER_DETAIL_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun memberDetailFilterApply(draft: String): String =
    draft.trim().take(MEMBER_DETAIL_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 254) — the query and the match count against
 * the whole wrapped detail; a blank query reads
 * empty.
 */
fun memberDetailFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a wrapped detail runs to, at
 * [MEMBER_DETAIL_MAX_LINES] lines a page — at
 * least one, so a short detail is one page.
 */
fun memberDetailPageCount(lines: List<String>): Int =
    maxOf(1, (lines.size + MEMBER_DETAIL_MAX_LINES - 1) / MEMBER_DETAIL_MAX_LINES)

/** The detail lines one page shows — clamped to the first / last page. */
fun memberDetailPageLines(lines: List<String>, page: Int): List<String> {
    val pages = memberDetailPageCount(lines)
    val p = page.coerceIn(0, pages - 1)
    return lines.drop(p * MEMBER_DETAIL_MAX_LINES).take(MEMBER_DETAIL_MAX_LINES)
}

/**
 * The DETAIL label (step 254): "DETAIL:" with
 * the match counts "(m/t)" first while a query
 * stands, then the detail page "(p/n)" when the
 * text pages — the readers' title shape, on the
 * button band, the space the band leaves left
 * of the FILTER button.
 */
fun memberDetailLabel(
    query: String,
    matched: Int,
    total: Int,
    page: Int,
    pageCount: Int,
): String {
    val pages = maxOf(1, pageCount)
    val counts = if (query.isNotBlank()) " ($matched/$total)" else ""
    val paging = if (pages > 1) " (${page.coerceIn(0, pages - 1) + 1}/$pages)" else ""
    return "DETAIL:$counts$paging"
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
    // The lists hold trunk members whose generated
    // word prints title and online status: they
    // stand as a count (M6 step 508). The counts
    // map is ids and totals only.
    override fun toString(): String =
        "VrGroupMembers(" +
            "members=<redacted:${members.values.sumOf { it.size }}>, " +
            "counts=$counts)"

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
     * reply never named keeps its old list. The UDP reply
     * (M6, step 66) carries its own count; the caps answer
     * (M6, step 68) rides the three-argument form below.
     */
    fun withMembers(data: Incoming.GroupMembersData): VrGroupMembers =
        withMembers(data.groupId, data.members, data.memberCount)

    /**
     * Record a member list from either path: the group, its
     * members wholesale, and the grid's total count beside
     * them. A group id the answer never named keeps its old
     * list — the caps answer and the UDP reply are the same
     * store update, so a member who left the group leaves
     * the view whichever path answered.
     */
    fun withMembers(groupId: UUID, members: List<GroupMember>, memberCount: Int): VrGroupMembers =
        copy(
            members = this.members + (groupId to members),
            counts = counts + (groupId to memberCount),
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

    /**
     * Drop one member from one group's list (M6 step 69 —
     * docs/M6-GROUP-MEMBER-EJECT.md): the grid's
     * `EjectGroupMemberReply` (Low 346) answered success,
     * so the member leaves the list — the step-54
     * confirm-by-reply rule, a refused eject never drops
     * the member. The grid's total count drops with the
     * member when one stands (the reply carries no new
     * count, so the store counts down the one it holds —
     * the next full reply re-states it). A group with no
     * list, or a member it never held, returns the same
     * store — the drop is a no-op, never a fresh object.
     */
    fun withoutMember(groupId: UUID, memberId: UUID): VrGroupMembers {
        val list = members[groupId] ?: return this
        if (list.none { it.id == memberId }) return this
        val kept = list.filterNot { it.id == memberId }
        val count = counts[groupId]?.let { (it - 1).coerceAtLeast(0) }
        return copy(
            members = members + (groupId to kept),
            counts = if (count == null) counts else counts + (groupId to count),
        )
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
