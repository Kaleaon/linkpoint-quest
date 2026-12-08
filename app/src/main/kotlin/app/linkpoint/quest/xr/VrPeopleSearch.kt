package app.linkpoint.quest.xr

import app.linkpoint.core.model.DirPeopleResult
import java.util.UUID

/**
 * M6 parity, step 135 — search for a resident by name from VR
 * (docs/M6-PEOPLE-SEARCH.md).
 *
 * Pure Kotlin, no Android imports: the named later chunk
 * the step-134 doc owed — "the people directory search view
 * (places, events and groups have views, people only has the
 * by-name add)". The friends list is the wearer's people hub
 * (step 39), so the search lives there: a SEARCH button in
 * its title row, top-right (the membership list's SEARCH
 * geometry mirrored), and the answer opens over the friends
 * list as its own view — one row per resident, the name with
 * its online state, paged at nine — and a row tap opens that
 * resident's profile (step 46), which already carries OFFER
 * TELEPORT / MUTE / PAY / ADD FRIEND.
 *
 * The search rides the same DirFindQuery the friend-add
 * search rides (Low 31, the trunk's `dirFindQuery`,
 * field-for-field with linkpoint-base's) with flags PEOPLE =
 * 1 — base `DirFindFlags.PEOPLE` — through the region
 * connect's existing `searchPeopleByName`, so no new wire
 * rides this step and no SEAM entry is owed. The answer is
 * the already-vendored `Incoming.DirPeopleReply` (Low 36,
 * `DirPeopleResult`: the resident id, first + last name,
 * online flag). The shell takes the reply's rows as the grid
 * ordered them — the grid's order is the search's answer,
 * never re-sorted here — and pages them nine to a view, the
 * list layout's nine.
 *
 * The two people flows share one listener: the friend-add
 * search (step 104) and this view both ride
 * `onPeopleSearchResults`, and the activity's listener
 * dispatches by query id — a reply answering the view's
 * search stashes for the view's frame tick, a reply
 * answering the add's search stashes for the add's tick,
 * and a reply for neither drops. The two searches carry
 * distinct random query ids, so they never collide — a
 * friend-add search in flight does not block a directory
 * search, and the view's own status line is its own, never
 * the friends list's.
 *
 * A row tap opens the profile, not a two-tap arm: the
 * profile is the people detail (the places / events detail
 * idiom — a row tap opens the detail), and the profile
 * already holds every action the wearer might take on a
 * resident. The search view stays open underneath the
 * profile (the step-67 members-view idiom), so BACK from
 * the profile returns to the results with them intact. A
 * row for a resident already on the friends list reads
 * " (FRIEND)" and still opens the profile — the profile
 * view knows a friend already, and its ADD FRIEND answers
 * "ALREADY FRIENDS".
 *
 * Honesty rules, all harness-checked:
 * - A blank name searches nothing — the base's
 *   `searchPeople` requires non-empty after trim, and the
 *   same rule rides this search — and the keyboard caps the
 *   draft at the longest legacy full name (63, the friend-add
 *   cap — the text is the same shape), so the text the
 *   wearer sees is the text the grid gets.
 * - A search that never answers names the miss ("NO
 *   ANSWER") past the base's 15 s, and the pending search
 *   clears — a reply landing late for a cleared search is
 *   dropped by its query id, never listed on.
 * - A carried hit with no id refuses its profile: a profile
 *   for the zero UUID is a profile of nobody, so the status
 *   names "NO PERSON ID" and nothing opens — the row still
 *   lists, so the wearer learns why instead of tapping a
 *   dead row (the step-133 friend-add rule, on the row).
 * - A search already in flight makes the SEARCH tap inert
 *   (the button stays lit while it runs). Closing the
 *   friends list (BACK, a row tap opening a thread, the chat
 *   panel closing, a fresh login) closes the search view and
 *   clears the draft, the search, the reply and the results,
 *   so a standing name can never fire later by surprise.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The longest name the VR keyboard types for a people search — the longest legacy full name (31 + 1 + 31), the friend-add cap. */
const val PEOPLE_SEARCH_NAME_MAX_LENGTH: Int = 63

/**
 * How long a people search may go unanswered before the
 * line names the miss — the base's `searchPeople` timeout
 * (15 s), the family's slow-grid bound for a search.
 */
const val PEOPLE_SEARCH_TIMEOUT_MS: Long = 15_000L

/** The status line while a people search is in flight. */
const val PEOPLE_SEARCH_STATUS_SEARCHING: String = "SEARCHING..."

/** The status line when a people search's reply never came — an error, the reply-failure name beside "NOT CONNECTED"'s send-failure name. */
const val PEOPLE_SEARCH_STATUS_NO_ANSWER: String = "NO ANSWER"

/**
 * The status line when a search-result row carries no id
 * (M6 step 133 — docs/M6-PEOPLE-NULL-ID.md): the grid
 * answered the name, but with nobody to open a profile
 * for — an error, the friend-add "NO PERSON ID" idiom.
 */
const val PEOPLE_SEARCH_STATUS_NO_PERSON_ID: String = "NO PERSON ID"

/**
 * A typed name is searchable when it is not blank — the
 * base's `searchPeople` requires non-empty after trim, so
 * a blank draft never sends a query the grid would refuse.
 */
fun peopleSearchNameValid(name: String): Boolean = name.trim().isNotBlank()

/**
 * One people search in flight: the query id the grid
 * answers under, the typed name it carries, and when it
 * went out. Immutable value — the activity holds it in
 * one @Volatile var across the region scope (which clears
 * it when the reply lands) and the loop thread (which
 * writes it when the search goes out and reads it on the
 * frame tick).
 */
data class PeopleSearchSearch(
    val queryId: UUID,
    val name: String,
    val sentAtMs: Long,
)

/**
 * One people-search reply, as the grid sent it: the query
 * id it answers under and the result rows, in the grid's
 * order. The region scope stashes it in one @Volatile var
 * when the reply lands, and the loop thread's frame tick
 * applies it — the results and the status line stay
 * loop-thread work, the way the friend-add tick owns its
 * offer. A reply for a search that is no longer pending
 * is dropped by its query id before it is stashed, never
 * applied.
 */
data class PeopleSearchReply(
    val queryId: UUID,
    val results: List<DirPeopleResult>,
)

/**
 * True once a search has gone unanswered past the
 * timeout: the frame loop's per-frame tick ages the
 * pending search out at 15 s (the base's `searchPeople`
 * timeout), so a reply that never comes names the miss
 * instead of claiming the search is still running. A
 * search still inside its window keeps narrating, and no
 * search never times out.
 */
fun peopleSearchTimedOut(search: PeopleSearchSearch?, nowMs: Long): Boolean =
    search != null && nowMs - search.sentAtMs >= PEOPLE_SEARCH_TIMEOUT_MS

/**
 * M6 step 135 (docs/M6-PEOPLE-SEARCH.md): the name a
 * search-result row draws under — the grid's own full name,
 * or "UNNAMED" when the grid sent none (blank or
 * whitespace-only). "UNNAMED" is a label that says the
 * resident has no name, never an invented one: the place /
 * group / event "UNNAMED" is the same idiom. A real name
 * reads verbatim, surrounding spaces kept — the shell
 * never trims a name the grid gave it.
 */
fun peopleSearchDisplayName(name: String): String =
    if (name.isBlank()) "UNNAMED" else name

/**
 * The profile refusal for a carried hit with no id — the
 * zero UUID refuses with "NO PERSON ID" and nothing else,
 * the friend-add refusal idiom, and any real id never
 * refuses here. A profile for the zero UUID would be a
 * profile of nobody, so the activity names the refusal on
 * the view's status line in red and opens nothing. A
 * null-id resident still lists and still taps — the row is
 * the affordance, and a tap still dispatches, so the wearer
 * learns why instead of tapping a dead row.
 */
fun peopleSearchProfileRefusal(agentId: UUID): String? =
    if (agentId == UUID(0, 0)) PEOPLE_SEARCH_STATUS_NO_PERSON_ID else null

/**
 * One search-result row, as the panel draws it: the
 * resident's name with its online state — "Pyn Resident
 * (online)", "Pyn Resident (offline)" — and the mark the
 * row stands in: " (FRIEND)" for a resident already on the
 * friends list (the row still opens the profile — the
 * profile view knows a friend already). The online state
 * is the grid's own, from the reply.
 */
fun peopleSearchRowText(
    displayName: String,
    online: Boolean,
    isFriend: Boolean,
): String = buildString {
    append(displayName)
    append(if (online) " (online)" else " (offline)")
    if (isFriend) append(" (FRIEND)")
}

/** How many pages the search results need — the list paged at nine rows, the list layout's nine. */
fun peopleSearchPageCount(results: List<DirPeopleResult>): Int {
    val count = (results.size + PEOPLE_SEARCH_PANEL_VISIBLE_ROWS - 1) / PEOPLE_SEARCH_PANEL_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The results on one page — the page clamped into range,
 * so a stale page (a view left open across a reply that
 * shrank the list, or a tap racing a page turn) never
 * reads past the list. A negative page reads as the
 * first, one past the end as the last.
 */
fun peopleSearchPageRows(results: List<DirPeopleResult>, page: Int): List<DirPeopleResult> {
    val count = peopleSearchPageCount(results)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * PEOPLE_SEARCH_PANEL_VISIBLE_ROWS
    val to = minOf(from + PEOPLE_SEARCH_PANEL_VISIBLE_ROWS, results.size)
    if (from >= results.size) return emptyList()
    return results.subList(from, to)
}
