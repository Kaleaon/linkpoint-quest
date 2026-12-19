package app.linkpoint.quest.xr

import app.linkpoint.core.model.DirGroupResult
import java.util.UUID

/**
 * M6 parity, step 117 — search for a group by name from VR
 * (docs/M6-GROUP-SEARCH.md).
 *
 * Pure Kotlin, no Android imports: the named later chunk
 * the step-104 doc owed — "Group / places / events
 * directory search from VR (the builder rides the same
 * DirFindQuery with different flags, but no view exposes
 * them yet)". Groups are the first of the three: the
 * membership list is the wearer's groups hub (step 55),
 * so the search lives there, and a result joins from its
 * own row.
 *
 * The search rides the same DirFindQuery the people
 * search rides (Low 31, the trunk's `dirFindQuery`,
 * field-for-field with linkpoint-base's) with flags
 * GROUPS = 16 — base `DirFindFlags.GROUPS` — and the
 * answer is the already-vendored `Incoming.DirGroupsReply`
 * (Low 38, `DirGroupResult`: the group id, its name, its
 * member count, the grid's search order). The shell takes
 * the reply's rows as the grid ordered them — the grid's
 * order is the search's answer, never re-sorted here —
 * and pages them nine to a view, the list layout's nine
 * rows.
 *
 * The join rides the base's `ViewerSession.joinGroup`:
 * a reliable JoinGroupRequest (Low 343, AgentData +
 * GroupData/GroupID — ported field-for-field from
 * linkpoint-base this step, docs/SEAM.md) and the grid
 * answers JoinGroupReply (Low 344, AgentID + GroupID +
 * success). The membership gains the group only when the
 * grid's next list arrives — the base's `ViewerSession`
 * answers a successful join with a system line and
 * nothing else, and the list refreshes from the next
 * AgentGroupDataUpdate, so the shell never invents a
 * membership the grid has not sent. Joining is a
 * membership change, so a row never joins on a single
 * tap: the first tap arms the row (" (JOIN?)"), the
 * second sends, the [GroupSearchJoin] arm's shape — the
 * leave / eject / delete arms' two-tap rule, on the row
 * itself (there is no separate JOIN button: the row is
 * the affordance, and a tap on a different row
 * re-targets instead of joining the first one).
 *
 * Honesty rules, all harness-checked:
 * - A blank name searches nothing — the base's
 *   `searchPeople` requires non-empty after trim, and
 *   the same rule rides the group search — and the
 *   keyboard caps the draft at the longest group name
 *   (35, the SL wiki's Limits page: "Maximum Group
 *   Name: 35 single-byte characters"), so the text the
 *   wearer sees is the text the grid gets.
 * - A search that never answers names the miss ("NO
 *   ANSWER") past the base's 15 s, and the pending
 *   search clears — a reply landing late for a cleared
 *   search is dropped by its query id, never joined on.
 * - A group the wearer is already in refuses "ALREADY
 *   A MEMBER" and never arms: the membership list is
 *   the authority, and a join the grid would refuse is
 *   refused before the wire. A send with nowhere to go
 *   says "NOT CONNECTED" and never reads as joined.
 * - A search already in flight makes the SEARCH tap
 *   inert (the button stays lit while it runs).
 *   Closing the search view — BACK, the chat panel
 *   closing, a fresh login — disarms the arm and clears
 *   the draft, the search, the results and the reply, so
 *   a standing name can never fire later by surprise.
 * - A join already in flight makes the row inert: one
 *   join at a time, so a reply for another group never
 *   completes this join, and a refused join ("CANNOT
 *   JOIN - <name>") leaves the row standing to retry.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The longest name the VR keyboard types for a group search — the longest group name (SL wiki Limits: 35). */
const val GROUP_SEARCH_NAME_MAX_LENGTH: Int = 35

/**
 * How long a group search may go unanswered before the
 * line names the miss — the base's `searchPeople` timeout
 * (15 s), the family's slow-grid bound for a search.
 */
const val GROUP_SEARCH_TIMEOUT_MS: Long = 15_000L

/** The directory-search flags for a group search — linkpoint-base's `DirFindFlags.GROUPS`. */
const val DIR_FIND_FLAGS_GROUPS: Int = 16

/** The status line while a group search is in flight. */
const val GROUP_SEARCH_STATUS_SEARCHING: String = "SEARCHING..."

/** The status line when a group search's reply never came — an error, the reply-failure name beside "NOT CONNECTED"'s send-failure name. */
const val GROUP_SEARCH_STATUS_NO_ANSWER: String = "NO ANSWER"

/**
 * A typed name is searchable when it is not blank — the
 * base's `searchPeople` requires non-empty after trim, so
 * a blank draft never sends a query the grid would refuse.
 */
fun groupSearchNameValid(name: String): Boolean = name.trim().isNotBlank()

/**
 * One group search in flight: the query id the grid
 * answers under, the typed name it carries, and when it
 * went out. Immutable value — the activity holds it in
 * one @Volatile var across the region scope (which clears
 * it when the reply lands) and the loop thread (which
 * writes it when the search goes out and reads it on the
 * frame tick).
 */
data class GroupSearchSearch(
    val queryId: UUID,
    val name: String,
    val sentAtMs: Long,
) {
    // The name is what the wearer typed to search:
    // it never rides a toString (M6 step 509).
    override fun toString(): String =
        "GroupSearchSearch(queryId=$queryId, " +
            "name=<redacted>, sentAtMs=$sentAtMs)"
}

/**
 * One group-search reply, as the grid sent it: the query
 * id it answers under and the result rows, in the grid's
 * order. The region scope stashes it in one @Volatile var
 * when the reply lands, and the loop thread's frame tick
 * applies it — the results and the status line stay
 * loop-thread work, the way the friend-add tick owns its
 * offer. A reply for a search that is no longer pending
 * is dropped by its query id before it is stashed, never
 * applied.
 */
data class GroupSearchReply(
    val queryId: UUID,
    val results: List<DirGroupResult>,
) {
    // The results hold trunk rows whose generated
    // word prints each group name the search
    // matched: they stand as a count (M6 step
    // 509).
    override fun toString(): String =
        "GroupSearchReply(queryId=$queryId, " +
            "results=<redacted:${results.size}>)"
}

/**
 * True once a search has gone unanswered past the
 * timeout: the frame loop's per-frame tick ages the
 * pending search out at 15 s (the base's `searchPeople`
 * timeout), so a reply that never comes names the miss
 * instead of claiming the search is still running. A
 * search still inside its window keeps narrating, and no
 * search never times out.
 */
fun groupSearchTimedOut(search: GroupSearchSearch?, nowMs: Long): Boolean =
    search != null && nowMs - search.sentAtMs >= GROUP_SEARCH_TIMEOUT_MS

/** What a tap on a search-result row means while the join arm is considered. */
sealed interface GroupSearchJoinTap {
    /** First tap on this group — it is now pending; a second tap on the same row confirms. */
    data class FirstTap(val groupId: UUID) : GroupSearchJoinTap
    /** Second tap on the pending group — the activity sends the join. */
    data class Confirm(val groupId: UUID) : GroupSearchJoinTap
}

/**
 * The join arm: which group id — if any — is waiting
 * for its confirming second tap. An immutable value;
 * [EMPTY] is disarmed with nothing pending, the
 * fresh-login state. The arm holds no "latched" flag:
 * the row is the affordance, so a tap on a row always
 * arms or confirms — a tap on a different row
 * re-targets, never joins the first one.
 */
data class GroupSearchJoin(
    val pendingId: UUID? = null,
) {
    companion object {
        val EMPTY: GroupSearchJoin = GroupSearchJoin()
    }

    /** Drop the arm outright — closing the view, a fresh login. */
    fun disarm(): GroupSearchJoin = EMPTY

    /** Clear only the pending mark — BACK, or leaving the view. */
    fun clearPending(): GroupSearchJoin = copy(pendingId = null)

    /**
     * One tap on a result row for [groupId]: the pending
     * group confirms on its second tap; any other group
     * becomes the pending one.
     */
    fun tap(groupId: UUID): Pair<GroupSearchJoin, GroupSearchJoinTap> =
        if (pendingId == groupId) {
            this to GroupSearchJoinTap.Confirm(groupId)
        } else {
            copy(pendingId = groupId) to GroupSearchJoinTap.FirstTap(groupId)
        }
}

/**
 * M6 step 132 (docs/M6-GROUP-BLANK-NAMES.md): the name a
 * search-result row draws under — the grid's own name, or
 * "UNNAMED" when the grid sent none (blank or
 * whitespace-only). "UNNAMED" is a label that says the
 * group has no name, never an invented one: the profile
 * view's "Resident" for a blank sender and the place
 * search's "UNNAMED" are the same idiom. A real name
 * reads verbatim, surrounding spaces kept — the shell
 * never trims a name the grid gave it.
 */
fun groupSearchDisplayName(name: String): String =
    if (name.isBlank()) "UNNAMED" else name

/** The status line when a join refuses for want of a group id — the grid answered a hit with no id to join. */
const val GROUP_JOIN_STATUS_NO_GROUP_ID: String = "NO GROUP ID"

/**
 * M6 step 132 (docs/M6-GROUP-BLANK-NAMES.md): the join
 * refusal for a carried hit with no id — the zero UUID
 * refuses with "NO GROUP ID" and nothing else, the pay /
 * buy / place-teleport refusal idiom, and any real id
 * never refuses here. A JoinGroupRequest for the zero
 * UUID would be an ask about nothing, so the activity
 * names the refusal on the view's status line in red and
 * sends nothing. A null-id group still lists and still
 * arms — the row is the affordance, and a tap still
 * dispatches, so the wearer learns why instead of
 * tapping a dead button (the place detail's dimmed
 * TELEPORT idiom, without a button to dim: the row is
 * the button).
 */
fun groupJoinRefusal(groupId: UUID): String? =
    if (groupId == UUID(0, 0)) GROUP_JOIN_STATUS_NO_GROUP_ID else null

/**
 * One search-result row, as the panel draws it: the
 * group's name with its member count — "Builders (42
 * members)", "Builders (1 member)" — and the mark the
 * row stands in: " (MEMBER)" for a group the wearer is
 * already in (the row is inert then, never armed),
 * " (JOIN?)" while the join arm is live for this group,
 * " (JOINING)" while the grid's answer is in flight. The
 * count is the grid's own member count, from the reply.
 */
fun groupSearchRowText(
    displayName: String,
    memberCount: Int,
    isMember: Boolean,
    joinPending: Boolean,
    joining: Boolean,
): String = buildString {
    append(displayName)
    append(" ($memberCount member")
    if (memberCount != 1) append("s")
    append(")")
    if (isMember) append(" (MEMBER)")
    if (joinPending) append(" (JOIN?)")
    if (joining) append(" (JOINING)")
}

/** How many pages the search results need — the list paged at nine rows, the list layout's nine. */
fun groupSearchPageCount(results: List<DirGroupResult>): Int {
    val count = (results.size + GROUP_SEARCH_PANEL_VISIBLE_ROWS - 1) / GROUP_SEARCH_PANEL_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The results on one page — the page clamped into range,
 * so a stale page (a view left open across a reply that
 * shrank the list, or a tap racing a page turn) never
 * reads past the list. A negative page reads as the
 * first, one past the end as the last.
 */
fun groupSearchPageRows(results: List<DirGroupResult>, page: Int): List<DirGroupResult> {
    val count = groupSearchPageCount(results)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * GROUP_SEARCH_PANEL_VISIBLE_ROWS
    val to = minOf(from + GROUP_SEARCH_PANEL_VISIBLE_ROWS, results.size)
    if (from >= results.size) return emptyList()
    return results.subList(from, to)
}

/**
 * The group-search list title (step 236): "SEARCH
 * GROUPS", with the page when there is more than one —
 * the panel's standing idiom. Filtered, the count is
 * matches against the results the grid answered —
 * "(3/40)", even at zero matches — before the page, so
 * a filtered list never reads as the whole answer.
 */
fun groupSearchTitle(
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String {
    val count = if (filterQuery.isNotBlank()) " ($matchedCount/$listedCount)" else ""
    val pagePart = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "SEARCH GROUPS$count$pagePart"
}

/** The longest group-filter query the keyboard takes (step 236 — docs/M6-GROUP-SEARCH-FILTER.md): the event filter's cap. */
const val GROUP_SEARCH_FILTER_MAX_LENGTH: Int = 63

/**
 * The results narrowed to [query] (step 236): a blank
 * query is the identity — the grid's whole answer,
 * order untouched. Otherwise the query is trimmed and
 * matched case-insensitively as a substring of the
 * row's standing text ([groupSearchRowText] over the
 * display name — the name or "UNNAMED" — and the
 * member count), so a name narrows and "42 members"
 * narrows too. The transient marks (" (MEMBER)" /
 * " (JOIN?)" / " (JOINING)") are never haystacks: they
 * come and go with the wearer's own state, not the
 * grid's answer. The group id is never a haystack.
 * Order preserved. Purely local: no wire, no re-ask of
 * the grid — a directory answer pages nine at a time,
 * and this is how the wearer narrows that answer
 * without a new search.
 */
fun groupSearchFilter(results: List<DirGroupResult>, query: String): List<DirGroupResult> {
    val needle = query.trim()
    if (needle.isEmpty()) return results
    return results.filter { result ->
        groupSearchRowText(
            groupSearchDisplayName(result.groupName), result.members,
            isMember = false, joinPending = false, joining = false,
        ).contains(needle, ignoreCase = true)
    }
}

/** What a tap on the FILTER button means (step 236). */
sealed interface GroupSearchFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : GroupSearchFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : GroupSearchFilterTap
}

/**
 * One FILTER tap, gated (step 236): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole answer
 * returns. DONE on the keyboard with a blank draft
 * clears the same way ([groupSearchFilterApply]).
 */
fun groupSearchFilterTap(query: String): GroupSearchFilterTap =
    if (query.isBlank()) GroupSearchFilterTap.OpenKeyboard
    else GroupSearchFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 236): the
 * draft trimmed, capped at
 * [GROUP_SEARCH_FILTER_MAX_LENGTH] — a blank draft
 * applies blank, which is the clear.
 */
fun groupSearchFilterApply(draft: String): String =
    draft.trim().take(GROUP_SEARCH_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 236) —
 * the query and the match count against the results
 * the grid answered; a blank query (the clear) reads
 * empty.
 */
fun groupSearchFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"
