package app.linkpoint.quest.xr

import app.linkpoint.core.model.DirEventResult
import java.util.UUID

/**
 * M6 parity, step 118 — search for an event by name from VR
 * (docs/M6-EVENT-SEARCH.md).
 *
 * Pure Kotlin, no Android imports: the second of the three
 * directory searches the step-104 doc owed — "Group / places /
 * events directory search from VR". Groups landed as step 117;
 * events land here; places stay the next run's piece (they ride
 * a different query message, DirPlacesQuery Low 33, not
 * DirFindQuery — the step-117 doc's "same builder" line was
 * true for events only, and this step corrects it).
 *
 * The search rides the same DirFindQuery the people and group
 * searches ride (Low 31, the trunk's `dirFindQuery`,
 * field-for-field with linkpoint-base's) with flags
 * DATE_EVENTS = 32 plus the maturity includes — base
 * `DirFindFlags.DATE_EVENTS or INCLUDE_ALL_MATURITIES` — and
 * the packed query text the base's `ViewerSession.searchEvents`
 * sends: "u|0|<text>" (day "u" for in-progress and upcoming
 * events, category ALL = 0). The answer is the already-vendored
 * `Incoming.DirEventsReply` (Low 37, `DirEventResult`: the
 * owner's id, the event's name and id, the grid's date string,
 * the start as a unix time, the maturity as one rating).
 * The shell takes the reply's rows as the grid ordered them —
 * the grid's order is the search's answer, never re-sorted here —
 * and pages them nine to a view, the list layout's nine.
 *
 * A row tap opens the event's detail — NAME / DATE / HOST /
 * MATURITY — on the same quad panel. The teleport from a row
 * landed as step 121 (docs/M6-EVENT-TELEPORT.md): the detail's
 * TELEPORT button asks the dataserver for the event's info
 * (EventInfoRequest, Low 179) and teleports to the reply's
 * global position when it lands. The host name resolves live
 * through the display-name cache ("Resident" while unresolved),
 * the way the nameplates do.
 *
 * Honesty rules, all harness-checked:
 * - A blank text is a deliberate browse, not a search —
 *   the base's `searchEvents` allows an empty text, and
 *   the wearer who arms the search, leaves the text
 *   blank, and taps EVENTS again asks to browse all
 *   upcoming events (the packed text is "u|0|"). A grid
 *   that requires a query answers EVENTS_NO_QUERY, which
 *   the shell surfaces as "NO QUERY" (M6 step 126) — so
 *   a browse the grid refuses is named, never silent.
 *   The keyboard caps the draft at 64 characters as it
 *   is typed, so the text the wearer sees is the text
 *   the grid gets. The 64 is the shell's cap, not the
 *   grid's: the packed text must fit the wire's str1
 *   (255), and 64 keeps the typed text readable on the
 *   panel; the events query has no wiki maximum the way
 *   a group name does (35).
 * - A search that never answers names the miss ("NO ANSWER")
 *   past the base's 15 s, and the pending search clears — a
 *   reply landing late for a cleared search is dropped by its
 *   query id, never applied.
 * - A search already in flight makes the EVENTS tap inert
 *   (the button stays lit while it runs). Closing the search
 *   view — BACK, the chat panel closing, a fresh login —
 *   disarms the arm and clears the draft, the search, the
 *   results and the reply, so a standing name can never fire
 *   later by surprise.
 * - A reply landing while the detail is open replaces the
 *   rows at once, and a detail whose event left the answer
 *   falls back to the list, never a dead detail — the same
 *   fallback the member detail rides.
 * - DETAIL FILTER (M6, step 252 — docs/M6-EVENT-
 *   DETAIL-FILTER.md): the detail's four lines each
 *   clipped to the detail area's width, so a long
 *   event name (the grid's own text, unbounded here)
 *   lost its tail with no way to read it. Now the
 *   lines wrap whole, page eight at a time in the
 *   detail area's free height and filter by their
 *   displayed wrapped lines.
 * - The vendored `DirEventsReply` decode carried the reply's
 *   StatusData block (the base reads it for BANNED_WORD and
 *   the rest) since M6 step 126 (docs/M6-EVENT-STATUS.md) —
 *   the shell reads the grid's status notes, not only its
 *   hits, and names a refusal on the view's status line.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The longest text the VR keyboard types for an event search — the shell's cap (see the file doc). */
const val EVENT_SEARCH_TEXT_MAX_LENGTH: Int = 64

/**
 * How long an event search may go unanswered before the
 * line names the miss — the base's `searchPeople` /
 * `searchEvents` timeout (15 s), the family's slow-grid
 * bound for a search.
 */
const val EVENT_SEARCH_TIMEOUT_MS: Long = 15_000L

/** The directory-search flag for an events query by date — linkpoint-base's `DirFindFlags.DATE_EVENTS`. */
const val DIR_FIND_FLAGS_DATE_EVENTS: Int = 32

/**
 * The reply's status bits — linkpoint-base's
 * `DirSearchStatus`, the events meanings (the base's
 * PLACES_ESTATE_EMPTY shares bit 16 with
 * EVENTS_NO_DATE_OFFSET; the two never meet, one reply
 * kind each). Bit 16 / 32 / 64 are events-only; the rest
 * are shared across the directory replies.
 */
object EventSearchStatus {
    /** The search text contained a banned word. */
    const val BANNED_WORD: Int = 1
    /** The search text was too short for the grid. */
    const val SHORT_STRING: Int = 2
    /** The grid answered with no hits. */
    const val FOUND_NONE: Int = 4
    /** The grid has directory search disabled. */
    const val SEARCH_DISABLED: Int = 8
    /** The query carried no recognisable day offset. */
    const val EVENTS_NO_DATE_OFFSET: Int = 16
    /** The query carried no category. */
    const val EVENTS_NO_CATEGORY: Int = 32
    /** The query text was empty where one was required. */
    const val EVENTS_NO_QUERY: Int = 64
}

/** Every status bit this shell names, so an unknown bit is visible as one. */
const val EVENT_SEARCH_STATUS_KNOWN_BITS: Int =
    EventSearchStatus.BANNED_WORD or
        EventSearchStatus.SHORT_STRING or
        EventSearchStatus.FOUND_NONE or
        EventSearchStatus.SEARCH_DISABLED or
        EventSearchStatus.EVENTS_NO_DATE_OFFSET or
        EventSearchStatus.EVENTS_NO_CATEGORY or
        EventSearchStatus.EVENTS_NO_QUERY

/**
 * The status line's words for a reply's [status], in bit
 * order — the grid's notes about the search, not its
 * hits. FOUND_NONE contributes no word: the empty answer
 * is already named by "NO EVENTS FOUND" where the line
 * falls back to it, so a bare FOUND_NONE reads as no
 * note at all. Bits the shell does not name collapse to
 * one "STATUS <bits>" word, so a grid note is never
 * silently dropped — the unknown bits ride as their raw
 * mask, the powers view's unknown-bits idiom.
 */
fun eventSearchStatusWords(status: Int): List<String> {
    val words = ArrayList<String>()
    if (status and EventSearchStatus.BANNED_WORD != 0) words += "BANNED WORD"
    if (status and EventSearchStatus.SHORT_STRING != 0) words += "QUERY TOO SHORT"
    if (status and EventSearchStatus.SEARCH_DISABLED != 0) words += "SEARCH DISABLED"
    if (status and EventSearchStatus.EVENTS_NO_DATE_OFFSET != 0) words += "NO DATE"
    if (status and EventSearchStatus.EVENTS_NO_CATEGORY != 0) words += "NO CATEGORY"
    if (status and EventSearchStatus.EVENTS_NO_QUERY != 0) words += "NO QUERY"
    val unknown = status and EVENT_SEARCH_STATUS_KNOWN_BITS.inv()
    if (unknown != 0) words += "STATUS $unknown"
    return words
}

/**
 * The status line for a reply's [status] — the words
 * joined, or null when the reply carries no note (0, or
 * FOUND_NONE alone, which the empty answer already
 * names). The tick falls back to "NO EVENTS FOUND" for
 * an empty answer and to blank for hits.
 */
fun eventSearchStatusLine(status: Int): String? {
    val words = eventSearchStatusWords(status)
    return if (words.isEmpty()) null else words.joinToString(" ")
}

/**
 * True when a reply's [status] names a refusal — an
 * error, drawn red on the status line. FOUND_NONE alone
 * is not one: the empty answer is an answer, not a
 * failure, and it already reads "NO EVENTS FOUND" in
 * the plain colour. Any other non-zero status — a
 * refusal bit, or a bit the shell does not name — is.
 */
fun eventSearchStatusIsError(status: Int): Boolean =
    status != 0 && status != EventSearchStatus.FOUND_NONE

/** The maturity-include bits — linkpoint-base's `DirFindFlags.INCLUDE_ALL_MATURITIES` (PG | MATURE | ADULT). */
const val DIR_FIND_FLAGS_INCLUDE_ALL_MATURITIES: Int = 117440512

/** The directory-search flags for an events search — DATE_EVENTS plus all maturities, the base's `searchEvents` default. */
const val DIR_FIND_FLAGS_EVENTS: Int = DIR_FIND_FLAGS_DATE_EVENTS or DIR_FIND_FLAGS_INCLUDE_ALL_MATURITIES

/** The events day the search asks about — "u" for in-progress and upcoming events, the base's `searchEvents` default. */
const val EVENT_SEARCH_DAY_UPCOMING: String = "u"

/** The events category the search asks about — ALL, the base's `EventCategory.ALL` and `searchEvents` default. */
const val EVENT_SEARCH_CATEGORY_ALL: Int = 0

/** The status line while an event search is in flight. */
const val EVENT_SEARCH_STATUS_SEARCHING: String = "SEARCHING..."

/** The status line while an event browse is in flight — the browse is a search with no text, so it names itself. */
const val EVENT_SEARCH_STATUS_BROWSING: String = "BROWSING..."

/** The status line when an event search's reply never came — an error, the reply-failure name beside "NOT CONNECTED"'s send-failure name. */
const val EVENT_SEARCH_STATUS_NO_ANSWER: String = "NO ANSWER"

/**
 * True when a typed [text] is a browse, not a search —
 * blank after trim. The wearer who arms the search,
 * leaves the text blank, and taps EVENTS again asks to
 * browse all upcoming events; the base allows an empty
 * text, and the grid answers either with rows or with
 * EVENTS_NO_QUERY (surfaced as "NO QUERY", M6 step 126).
 * A browse is deliberate — the second tap sends it — never
 * a silent default: the first tap still opens the keyboard
 * for a text, and DONE names the browse before the send.
 */
fun isEventSearchBrowse(text: String): Boolean = text.trim().isBlank()

/**
 * The query text the wire carries for an events search —
 * the base's `ViewerSession.searchEvents` packed form:
 * "<day>|<category>|<text>", with the text trimmed. The
 * defaults ask for in-progress and upcoming events of
 * every category, the events panel's browse. A blank text
 * packs as "u|0|" — the browse, the deliberate empty
 * query (M6 step 128, docs/M6-EVENT-BROWSE.md).
 */
fun packEventSearchText(
    text: String,
    day: String = EVENT_SEARCH_DAY_UPCOMING,
    category: Int = EVENT_SEARCH_CATEGORY_ALL,
): String = "$day|$category|${text.trim()}"

/**
 * One event search in flight: the query id the grid
 * answers under, the typed text it carries, and when it
 * went out. [browse] is true when the search went out
 * with a blank text — the deliberate browse (M6 step
 * 128): the view titles itself "BROWSE EVENTS" and the
 * rows area reads "BROWSING..." while it is out, so the
 * wearer sees which ask is running. Immutable value —
 * the activity holds it in one @Volatile var across the
 * region scope (which clears it when the reply lands)
 * and the loop thread (which writes it when the search
 * goes out and reads it on the frame tick).
 */
data class EventSearchSearch(
    val queryId: UUID,
    val text: String,
    val sentAtMs: Long,
    val browse: Boolean = false,
) {
    // The typed text is the wearer's own
    // search text: it never rides a
    // toString (M6 step 510).
    override fun toString(): String =
        "EventSearchSearch(queryId=$queryId, " +
            "text=<redacted>, sentAtMs=$sentAtMs, " +
            "browse=$browse)"
}

/**
 * One event-search reply, as the grid sent it: the query
 * id it answers under, the result rows, in the grid's
 * order, and the reply's [status] — the first StatusData
 * block's value (linkpoint-base's `DirSearchStatus` bit
 * set), 0 when the reply carried none. The region scope
 * stashes it in one @Volatile var when the reply lands,
 * and the loop thread's frame tick applies it — the
 * results and the status line stay loop-thread work, the
 * way the group-search tick owns its reply. A reply for a
 * search that is no longer pending is dropped by its
 * query id before it is stashed, never applied.
 */
data class EventSearchReply(
    val queryId: UUID,
    val results: List<DirEventResult>,
    val status: Int,
) {
    // The trunk results stand as a count
    // (M6 step 510); status stays.
    override fun toString(): String =
        "EventSearchReply(queryId=$queryId, " +
            "results=<redacted:${results.size}>, " +
            "status=$status)"
}

/**
 * True once a search has gone unanswered past the
 * timeout: the frame loop's per-frame tick ages the
 * pending search out at 15 s (the base's `searchEvents`
 * timeout), so a reply that never comes names the miss
 * instead of claiming the search is still running. A
 * search still inside its window keeps narrating, and no
 * search never times out.
 */
fun eventSearchTimedOut(search: EventSearchSearch?, nowMs: Long): Boolean =
    search != null && nowMs - search.sentAtMs >= EVENT_SEARCH_TIMEOUT_MS

/**
 * The maturity word for an event's flags — the base's
 * `DirEventFlags`: 0 PG, 1 MATURE, 2 ADULT. The flags are
 * a single rating, not a bit set, so anything else reads
 * as no word, never an invented rating.
 */
fun eventMaturityWord(flags: Long): String? = when (flags) {
    0L -> "PG"
    1L -> "MATURE"
    2L -> "ADULT"
    else -> null
}

/**
 * The name an event draws under — the grid's own name, or
 * "UNNAMED" when the grid sent none (M6 step 131,
 * docs/M6-EVENT-BLANK-NAMES.md). The decode carries every
 * hit the base's way, blank-named ones included, so an event
 * the grid never named still lists — under a label that
 * says it has no name, never an invented one. The profile
 * view's "Resident" for a blank sender and the places
 * search's "UNNAMED" are the same idiom. Whitespace-only
 * counts as blank: a name of spaces is no name.
 */
fun eventSearchDisplayName(name: String): String =
    if (name.isBlank()) "UNNAMED" else name

/**
 * One search-result row, as the panel draws it: the
 * event's name with the grid's date string — "Jazz Night
 * (Dec 8, 7:00 PM)" — the date verbatim, the way the
 * group row carries the grid's member count. The date is
 * the grid's own short date/time string; the viewer
 * displays it verbatim and never re-parses it.
 */
fun eventSearchRowText(displayName: String, date: String): String =
    "$displayName ($date)"

/**
 * The event detail's lines, as the panel draws them —
 * NAME / DATE / HOST / MATURITY, one line each in the
 * detail area, the member detail's shape. The host is the
 * display name the cache resolved ("Resident" while
 * unresolved); the maturity is the rating's word, "-"
 * when the grid sent a rating the viewer does not know.
 */
fun eventSearchDetailLines(
    name: String,
    date: String,
    hostName: String,
    maturity: String?,
): List<String> = listOf(
    "NAME: $name",
    "DATE: $date",
    "HOST: $hostName",
    "MATURITY: ${maturity ?: "-"}",
)

/**
 * How many wrapped detail lines one detail page
 * shows (step 252 — docs/M6-EVENT-DETAIL-
 * FILTER.md): eight lines at the detail area's
 * 28 px pitch fill y 48..272 at the default
 * panel size, clear of the FILTER / PREV / NEXT
 * band below them and the TELEPORT band under
 * that — the free height the four clipped lines
 * never used.
 */
const val EVENT_DETAIL_MAX_LINES: Int = 8

/**
 * The event detail's lines wrapped whole (step
 * 252): each of [eventSearchDetailLines]' four
 * lines word-wrapped ([wrapDialogMessage] — the
 * dialog view's wrapper, so the views wrap
 * alike), no clip — the panel pages them
 * [EVENT_DETAIL_MAX_LINES] at a time, so a long
 * event name is readable to its end. Explicit
 * breaks in a field wrap as breaks.
 */
fun eventDetailLines(
    name: String,
    date: String,
    hostName: String,
    maturity: String?,
    maxChars: Int,
): List<String> = eventSearchDetailLines(name, date, hostName, maturity)
    .flatMap { wrapDialogMessage(it, maxChars) }

/**
 * How many characters one detail line holds at
 * this panel size (step 252) — the one definition
 * the renderer draws with and the activity clamps
 * / counts with, so the counted lines are the
 * drawn lines. The lines keep the detail area's
 * full width.
 */
fun eventDetailMaxChars(width: Int, height: Int): Int {
    val lineScale = pxScale(2, height)
    val lw = (EventSearchPanelLayout.detailArea.w * width).toInt()
    return maxOf(1, lw / (6 * lineScale))
}

/**
 * The longest event-detail-filter query the
 * keyboard takes (step 252 — docs/M6-EVENT-
 * DETAIL-FILTER.md): the readers' cap.
 */
const val EVENT_DETAIL_FILTER_MAX_LENGTH: Int = 63

/**
 * The wrapped detail lines narrowed to [query]
 * (step 252): the notice-preview filter (step
 * 251) over the event detail. A blank query is
 * the identity — every wrapped line, order
 * untouched. Otherwise the query is trimmed and
 * matched case-insensitively as a substring of
 * each displayed wrapped line alone, never
 * concatenated, so a phrase split across a wrap
 * boundary does not match. The event id and the
 * owner id are not detail lines, never
 * haystacks; the wrap never changes under a
 * query. Purely local: no wire, no re-ask of
 * the grid.
 */
fun eventDetailFilter(lines: List<String>, query: String): List<String> {
    val needle = query.trim()
    if (needle.isEmpty()) return lines
    return lines.filter { it.contains(needle, ignoreCase = true) }
}

/** What a tap on the detail's FILTER button means (step 252). */
sealed interface EventDetailFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : EventDetailFilterTap
    /** A query stands — the tap clears it, the readers' toggle shape. */
    object Clear : EventDetailFilterTap
}

/** One FILTER tap, gated (step 252) — blank DONE clears the same way ([eventDetailFilterApply]). */
fun eventDetailFilterTap(query: String): EventDetailFilterTap =
    if (query.isBlank()) EventDetailFilterTap.OpenKeyboard
    else EventDetailFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 252):
 * the draft trimmed, capped at
 * [EVENT_DETAIL_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun eventDetailFilterApply(draft: String): String =
    draft.trim().take(EVENT_DETAIL_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 252) — the query and the match count against
 * the whole wrapped detail; a blank query reads
 * empty.
 */
fun eventDetailFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a wrapped detail runs to, at
 * [EVENT_DETAIL_MAX_LINES] lines a page — at
 * least one, so a short detail is one page.
 */
fun eventDetailPageCount(lines: List<String>): Int =
    maxOf(1, (lines.size + EVENT_DETAIL_MAX_LINES - 1) / EVENT_DETAIL_MAX_LINES)

/** The detail lines one page shows — clamped to the first / last page. */
fun eventDetailPageLines(lines: List<String>, page: Int): List<String> {
    val pages = eventDetailPageCount(lines)
    val p = page.coerceIn(0, pages - 1)
    return lines.drop(p * EVENT_DETAIL_MAX_LINES).take(EVENT_DETAIL_MAX_LINES)
}

/**
 * The DETAIL label (step 252): "DETAIL:" with
 * the match counts "(m/t)" first while a query
 * stands, then the detail page "(p/n)" when the
 * text pages — the readers' title shape, on the
 * button band, the space the band leaves left
 * of the FILTER button.
 */
fun eventDetailLabel(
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

/** How many pages the search results need — the list paged at nine rows, the list layout's nine. */
fun eventSearchPageCount(results: List<DirEventResult>): Int {
    val count = (results.size + EVENT_SEARCH_PANEL_VISIBLE_ROWS - 1) / EVENT_SEARCH_PANEL_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The results on one page — the page clamped into range,
 * so a stale page (a view left open across a reply that
 * shrank the list, or a tap racing a page turn) never
 * reads past the list. A negative page reads as the
 * first, one past the end as the last.
 */
fun eventSearchPageRows(results: List<DirEventResult>, page: Int): List<DirEventResult> {
    val count = eventSearchPageCount(results)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * EVENT_SEARCH_PANEL_VISIBLE_ROWS
    val to = minOf(from + EVENT_SEARCH_PANEL_VISIBLE_ROWS, results.size)
    if (from >= results.size) return emptyList()
    return results.subList(from, to)
}

/**
 * The event-search list title (step 235): "SEARCH
 * EVENTS" / "BROWSE EVENTS", with the page when there
 * is more than one — the panel's standing idiom.
 * Filtered, the count is matches against the results
 * the grid answered — "(3/40)", even at zero matches —
 * before the page, so a filtered list never reads as
 * the whole answer.
 */
fun eventSearchTitle(
    browsing: Boolean,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String {
    val verb = if (browsing) "BROWSE EVENTS" else "SEARCH EVENTS"
    val count = if (filterQuery.isNotBlank()) " ($matchedCount/$listedCount)" else ""
    val pagePart = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "$verb$count$pagePart"
}

/** The longest event-filter query the keyboard takes (step 235 — docs/M6-EVENT-FILTER.md): the place filter's cap. */
const val EVENT_SEARCH_FILTER_MAX_LENGTH: Int = 63

/**
 * The results narrowed to [query] (step 235): a blank
 * query is the identity — the grid's whole answer,
 * order untouched. Otherwise the query is trimmed and
 * matched case-insensitively as a substring of exactly
 * what the row displays ([eventSearchRowText] over the
 * display name — the name or "UNNAMED", and the grid's
 * date string), so a name narrows and "dec 8" narrows
 * too. The event id and the owner id are never
 * haystacks. Order preserved. Purely local: no wire,
 * no re-ask of the grid — a browse (step 128) answers
 * unfiltered, and this is how the wearer narrows that
 * answer without a new search.
 */
fun eventSearchFilter(results: List<DirEventResult>, query: String): List<DirEventResult> {
    val needle = query.trim()
    if (needle.isEmpty()) return results
    return results.filter { result ->
        eventSearchRowText(eventSearchDisplayName(result.name), result.date)
            .contains(needle, ignoreCase = true)
    }
}

/** What a tap on the FILTER button means (step 235). */
sealed interface EventSearchFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : EventSearchFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : EventSearchFilterTap
}

/**
 * One FILTER tap, gated (step 235): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole answer
 * returns. DONE on the keyboard with a blank draft
 * clears the same way ([eventSearchFilterApply]).
 */
fun eventSearchFilterTap(query: String): EventSearchFilterTap =
    if (query.isBlank()) EventSearchFilterTap.OpenKeyboard
    else EventSearchFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 235): the
 * draft trimmed, capped at
 * [EVENT_SEARCH_FILTER_MAX_LENGTH] — a blank draft
 * applies blank, which is the clear.
 */
fun eventSearchFilterApply(draft: String): String =
    draft.trim().take(EVENT_SEARCH_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 235) —
 * the query and the match count against the results
 * the grid answered; a blank query (the clear) reads
 * empty.
 */
fun eventSearchFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"
