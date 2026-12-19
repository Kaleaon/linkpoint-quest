package app.linkpoint.quest.xr

import app.linkpoint.core.model.DirPlaceResult
import java.util.UUID

/**
 * M6 parity, step 119 — search for a place by name from VR
 * (docs/M6-PLACE-SEARCH.md).
 *
 * Pure Kotlin, no Android imports: the last of the three
 * directory searches the step-104 doc owed — "Group / places /
 * events directory search from VR". Groups landed as step 117,
 * events as step 118; places land here, and the trio is done.
 *
 * Places do NOT ride DirFindQuery: they ride their own query
 * message, DirPlacesQuery (Low 33, with Category S8 + SimName),
 * and answer DirPlacesReply (Low 35) — the step-118 doc proved
 * the split, and the base's `ViewerSession.searchPlaces`
 * sends exactly this shape. The flags are the base's
 * `searchPlaces` defaults — DWELL_SORT (1024, the traffic
 * sort the viewer's queryCore always adds) plus all maturity
 * includes (117440512) = 117441536 — the category is
 * ParcelCategory.ANY (-1, parcels of every category), the
 * SimName is empty (queries by region name are no longer
 * supported in the official viewer, per the base's
 * `dirPlacesQuery` doc), and the query start is 0. The
 * answer is the already-vendored `Incoming.DirPlacesReply`
 * (Low 35, `DirPlaceResult`: the parcel id, its name, for
 * sale / auction, the dwell as a float). The shell takes the
 * reply's rows as the grid ordered them — the grid's order
 * is the search's answer, never re-sorted here — and pages
 * them nine to a view, the list layout's nine.
 *
 * A row tap opens the place's detail — NAME / FOR SALE /
 * AUCTION / DWELL — on the same quad panel. There is no
 * teleport from a row yet: the reply carries a parcel id,
 * not a region handle or a position, and the base carries
 * no parcel-id → position surface (no ParcelInfoRequest /
 * ParcelInfoReply in base-seed Wire.kt, Messages.kt or
 * ViewerSession.kt — only the ParcelInfo model the parcel
 * properties carry), so the teleport-from-place needs a
 * fresh template port as a later chunk, and this step never
 * invents a position. The dwell is the grid's traffic
 * figure, shown verbatim on the row and in the detail.
 *
 * Honesty rules, all harness-checked:
 * - A blank text is a deliberate browse, not a search —
 *   the wearer who arms the search, leaves the text
 *   blank, and taps PLACES again asks to browse all
 *   places; the base allows an empty text, and the grid
 *   answers either with rows or with a status the shell
 *   already surfaces (step 127) — SHORT_STRING reads
 *   "QUERY TOO SHORT" — so a browse the grid refuses is
 *   named, never silent. A browse is deliberate — the
 *   second tap sends it — never a silent default: the
 *   first tap still opens the keyboard for a text, and
 *   DONE names the browse before the send. The keyboard
 *   caps the draft at 64 characters as it is typed, so
 *   the text the wearer sees is the text the grid gets.
 *   The 64 is the shell's cap, not the grid's: the query
 *   text must fit the wire's str1 (255), and 64 keeps the
 *   typed text readable on the panel; the places query
 *   has no wiki maximum the way a group name does (35).
 * - A search that never answers names the miss ("NO
 *   ANSWER") past the base's 15 s, and the pending search
 *   clears — a reply landing late for a cleared search is
 *   dropped by its query id, never applied.
 * - A search already in flight makes the PLACES tap inert
 *   (the button stays lit while it runs). Closing the search
 *   view — BACK, the chat panel closing, a fresh login —
 *   disarms the arm and clears the draft, the search, the
 *   results and the reply, so a standing name can never fire
 *   later by surprise.
 * - A reply landing while the detail is open replaces the
 *   rows at once, and a detail whose place left the answer
 *   falls back to the list, never a dead detail — the same
 *   fallback the member detail rides.
 * - DETAIL FILTER (M6, step 253 — docs/M6-PLACE-
 *   DETAIL-FILTER.md): the detail's four lines each
 *   clipped to the detail area's width, so a long
 *   place name (the grid's own text, unbounded here)
 *   lost its tail with no way to read it. Now the
 *   lines wrap whole, page eight at a time in the
 *   detail area's free height and filter by their
 *   displayed wrapped lines.
 * - The vendored `DirPlacesReply` decode carried the reply's
 *   StatusData block (the base reads it for BANNED_WORD and
 *   the rest) since M6 step 127 (docs/M6-PLACE-STATUS.md) —
 *   the shell reads the grid's status notes, not only its
 *   hits, and names a refusal on the view's status line. It
 *   carries every hit the base's way since M6 step 130
 *   (docs/M6-PLACE-BLANK-NAMES.md) — a blank-named or
 *   null-id place lists under "UNNAMED", and its TELEPORT
 *   refuses "NO PLACE ID" instead of asking the dataserver
 *   about the zero UUID. The trunk's `dirPlacesQuery`
 *   default flags (0x401) are NOT the base's `searchPlaces`
 *   default (117441536) — the shell passes the base's flags
 *   explicitly, so the default never rides.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The longest text the VR keyboard types for a place search — the shell's cap (see the file doc). */
const val PLACE_SEARCH_TEXT_MAX_LENGTH: Int = 64

/**
 * How long a place search may go unanswered before the
 * line names the miss — the base's `searchPlaces` /
 * `searchEvents` timeout (15 s), the family's slow-grid
 * bound for a search.
 */
const val PLACE_SEARCH_TIMEOUT_MS: Long = 15_000L

/** The directory-search sort flag — linkpoint-base's `DirFindFlags.DWELL_SORT`, the traffic sort the places search always carries. */
const val DIR_FIND_FLAGS_DWELL_SORT: Int = 1024

/** The directory-search flags for a places search — DWELL_SORT plus all maturities, the base's `searchPlaces` default. */
const val DIR_FIND_FLAGS_PLACES: Int = DIR_FIND_FLAGS_DWELL_SORT or DIR_FIND_FLAGS_INCLUDE_ALL_MATURITIES

/** The places category the search asks about — linkpoint-base's `ParcelCategory.ANY`, parcels of every category. */
const val PLACE_SEARCH_CATEGORY_ANY: Int = -1

/**
 * The reply's status bits — linkpoint-base's
 * `DirSearchStatus`, the places meanings (the base's
 * PLACES_ESTATE_EMPTY shares bit 16 with
 * EVENTS_NO_DATE_OFFSET; the two never meet, one reply
 * kind each). Bit 16 is places-only; the rest are shared
 * across the directory replies.
 */
object PlaceSearchStatus {
    /** The search text contained a banned word. */
    const val BANNED_WORD: Int = 1
    /** The search text was too short for the grid. */
    const val SHORT_STRING: Int = 2
    /** The grid answered with no hits. */
    const val FOUND_NONE: Int = 4
    /** The grid has directory search disabled. */
    const val SEARCH_DISABLED: Int = 8
    /** The estate part of the query came back empty. */
    const val PLACES_ESTATE_EMPTY: Int = 16
}

/** Every status bit this shell names, so an unknown bit is visible as one. */
const val PLACE_SEARCH_STATUS_KNOWN_BITS: Int =
    PlaceSearchStatus.BANNED_WORD or
        PlaceSearchStatus.SHORT_STRING or
        PlaceSearchStatus.FOUND_NONE or
        PlaceSearchStatus.SEARCH_DISABLED or
        PlaceSearchStatus.PLACES_ESTATE_EMPTY

/**
 * The status line's words for a reply's [status], in bit
 * order — the grid's notes about the search, not its
 * hits. FOUND_NONE contributes no word: the empty answer
 * is already named by "NO PLACES FOUND" where the line
 * falls back to it, so a bare FOUND_NONE reads as no
 * note at all. Bits the shell does not name collapse to
 * one "STATUS <bits>" word, so a grid note is never
 * silently dropped — the unknown bits ride as their raw
 * mask, the powers view's unknown-bits idiom.
 */
fun placeSearchStatusWords(status: Int): List<String> {
    val words = ArrayList<String>()
    if (status and PlaceSearchStatus.BANNED_WORD != 0) words += "BANNED WORD"
    if (status and PlaceSearchStatus.SHORT_STRING != 0) words += "QUERY TOO SHORT"
    if (status and PlaceSearchStatus.SEARCH_DISABLED != 0) words += "SEARCH DISABLED"
    if (status and PlaceSearchStatus.PLACES_ESTATE_EMPTY != 0) words += "ESTATE EMPTY"
    val unknown = status and PLACE_SEARCH_STATUS_KNOWN_BITS.inv()
    if (unknown != 0) words += "STATUS $unknown"
    return words
}

/**
 * The status line for a reply's [status] — the words
 * joined, or null when the reply carries no note (0, or
 * FOUND_NONE alone, which the empty answer already
 * names). The tick falls back to "NO PLACES FOUND" for
 * an empty answer and to blank for hits.
 */
fun placeSearchStatusLine(status: Int): String? {
    val words = placeSearchStatusWords(status)
    return if (words.isEmpty()) null else words.joinToString(" ")
}

/**
 * True when a reply's [status] names a refusal — an
 * error, drawn red on the status line. FOUND_NONE alone
 * is not one: the empty answer is an answer, not a
 * failure, and it already reads "NO PLACES FOUND" in
 * the plain colour. Any other non-zero status — a
 * refusal bit, or a bit the shell does not name — is.
 */
fun placeSearchStatusIsError(status: Int): Boolean =
    status != 0 && status != PlaceSearchStatus.FOUND_NONE

/** The status line while a place search is in flight. */
const val PLACE_SEARCH_STATUS_SEARCHING: String = "SEARCHING..."

/** The status line while a place browse is in flight — the browse is a search with no text, so it names itself. */
const val PLACE_SEARCH_STATUS_BROWSING: String = "BROWSING..."

/** The status line when a place search's reply never came — an error, the reply-failure name beside "NOT CONNECTED"'s send-failure name. */
const val PLACE_SEARCH_STATUS_NO_ANSWER: String = "NO ANSWER"

/**
 * True when a typed [text] is a browse, not a search —
 * blank after trim. The wearer who arms the search,
 * leaves the text blank, and taps PLACES again asks to
 * browse all places; the base allows an empty text, and
 * the grid answers either with rows or with a status the
 * shell already surfaces (step 127). A browse is
 * deliberate — the second tap sends it — never a silent
 * default: the first tap still opens the keyboard for a
 * text, and DONE names the browse before the send.
 */
fun isPlaceSearchBrowse(text: String): Boolean = text.trim().isBlank()

/**
 * One place search in flight: the query id the grid
 * answers under, the typed text it carries, and when it
 * went out. [browse] is true when the search went out
 * with a blank text — the deliberate browse (M6 step
 * 129): the view titles itself "BROWSE PLACES" and the
 * rows area reads "BROWSING..." while it is out, so the
 * wearer sees which ask is running. Immutable value —
 * the activity holds it in one @Volatile var across the
 * region scope (which clears it when the reply lands)
 * and the loop thread (which writes it when the search
 * goes out and reads it on the frame tick).
 */
data class PlaceSearchSearch(
    val queryId: UUID,
    val text: String,
    val sentAtMs: Long,
    val browse: Boolean = false,
) {
    // The typed text is the wearer's own
    // search text: it never rides a
    // toString (M6 step 510).
    override fun toString(): String =
        "PlaceSearchSearch(queryId=$queryId, " +
            "text=<redacted>, sentAtMs=$sentAtMs, " +
            "browse=$browse)"
}

/**
 * One place-search reply, as the grid sent it: the query
 * id it answers under, the result rows, in the grid's
 * order, and the reply's [status] — the first StatusData
 * block's value (linkpoint-base's `DirSearchStatus` bit
 * set), 0 when the reply carried none. The region scope
 * stashes it in one @Volatile var when the reply lands,
 * and the loop thread's frame tick applies it — the
 * results and the status line stay loop-thread work, the
 * way the event-search tick owns its reply. A reply for a
 * search that is no longer pending is dropped by its query
 * id before it is stashed, never applied.
 */
data class PlaceSearchReply(
    val queryId: UUID,
    val results: List<DirPlaceResult>,
    val status: Int,
) {
    // The trunk results stand as a count
    // (M6 step 510); status stays.
    override fun toString(): String =
        "PlaceSearchReply(queryId=$queryId, " +
            "results=<redacted:${results.size}>, " +
            "status=$status)"
}

/**
 * True once a search has gone unanswered past the
 * timeout: the frame loop's per-frame tick ages the
 * pending search out at 15 s (the base's `searchPlaces`
 * timeout), so a reply that never comes names the miss
 * instead of claiming the search is still running. A
 * search still inside its window keeps narrating, and no
 * search never times out.
 */
fun placeSearchTimedOut(search: PlaceSearchSearch?, nowMs: Long): Boolean =
    search != null && nowMs - search.sentAtMs >= PLACE_SEARCH_TIMEOUT_MS

/**
 * The dwell as the panel draws it — the grid's traffic
 * figure, verbatim except that a whole number drops its
 * ".0" ("12" reads better than "12.0" on a row; "12.5"
 * stays "12.5"). The dwell is a float, so a value the
 * grid sent with more precision keeps it.
 */
fun formatDwell(dwell: Float): String {
    val text = dwell.toString()
    return if (text.endsWith(".0")) text.dropLast(2) else text
}

/**
 * The name a place draws under — the grid's own name, or
 * "UNNAMED" when the grid sent none (M6 step 130,
 * docs/M6-PLACE-BLANK-NAMES.md). The decode carries every
 * hit the base's way, blank-named ones included, so a place
 * the grid never named still lists — under a label that
 * says it has no name, never an invented one. The profile
 * view's "Resident" for a blank sender is the same idiom.
 * Whitespace-only counts as blank: a name of spaces is no
 * name.
 */
fun placeSearchDisplayName(name: String): String =
    if (name.isBlank()) "UNNAMED" else name

/**
 * One search-result row, as the panel draws it: the
 * place's name with its dwell — "Sunny Park (DWELL 12.5)"
 * — the dwell verbatim, the way the group row carries the
 * grid's member count and the event row its date string.
 * The dwell is the grid's traffic sort, the order the
 * answer already arrived in.
 */
fun placeSearchRowText(displayName: String, dwell: Float): String =
    "$displayName (DWELL ${formatDwell(dwell)})"

/**
 * The place detail's lines, as the panel draws them —
 * NAME / FOR SALE / AUCTION / DWELL, one line each in the
 * detail area, the member detail's shape. For sale and
 * auction are the reply's own booleans, YES or NO; the
 * dwell is the grid's traffic figure, formatted the row's
 * way.
 */
fun placeSearchDetailLines(
    name: String,
    forSale: Boolean,
    auction: Boolean,
    dwell: Float,
): List<String> = listOf(
    "NAME: $name",
    "FOR SALE: ${if (forSale) "YES" else "NO"}",
    "AUCTION: ${if (auction) "YES" else "NO"}",
    "DWELL: ${formatDwell(dwell)}",
)

/**
 * How many wrapped detail lines one detail page
 * shows (step 253 — docs/M6-PLACE-DETAIL-
 * FILTER.md): eight lines at the detail area's
 * 28 px pitch fill y 48..272 at the default
 * panel size, clear of the FILTER / PREV / NEXT
 * band below them and the TELEPORT band under
 * that — the free height the four clipped lines
 * never used.
 */
const val PLACE_DETAIL_MAX_LINES: Int = 8

/**
 * The place detail's lines wrapped whole (step
 * 253): each of [placeSearchDetailLines]' four
 * lines word-wrapped ([wrapDialogMessage] — the
 * dialog view's wrapper, so the views wrap
 * alike), no clip — the panel pages them
 * [PLACE_DETAIL_MAX_LINES] at a time, so a long
 * place name is readable to its end. Explicit
 * breaks in a field wrap as breaks.
 */
fun placeDetailLines(
    name: String,
    forSale: Boolean,
    auction: Boolean,
    dwell: Float,
    maxChars: Int,
): List<String> = placeSearchDetailLines(name, forSale, auction, dwell)
    .flatMap { wrapDialogMessage(it, maxChars) }

/**
 * How many characters one detail line holds at
 * this panel size (step 253) — the one definition
 * the renderer draws with and the activity clamps
 * / counts with, so the counted lines are the
 * drawn lines. The lines keep the detail area's
 * full width.
 */
fun placeDetailMaxChars(width: Int, height: Int): Int {
    val lineScale = pxScale(2, height)
    val lw = (PlaceSearchPanelLayout.detailArea.w * width).toInt()
    return maxOf(1, lw / (6 * lineScale))
}

/**
 * The longest place-detail-filter query the
 * keyboard takes (step 253 — docs/M6-PLACE-
 * DETAIL-FILTER.md): the readers' cap.
 */
const val PLACE_DETAIL_FILTER_MAX_LENGTH: Int = 63

/**
 * The wrapped detail lines narrowed to [query]
 * (step 253): the event-detail filter (step
 * 252) over the place detail. A blank query is
 * the identity — every wrapped line, order
 * untouched. Otherwise the query is trimmed and
 * matched case-insensitively as a substring of
 * each displayed wrapped line alone, never
 * concatenated, so a phrase split across a wrap
 * boundary does not match. The parcel id is not
 * a detail line, never a haystack; the wrap
 * never changes under a query. Purely local: no
 * wire, no re-ask of the grid.
 */
fun placeDetailFilter(lines: List<String>, query: String): List<String> {
    val needle = query.trim()
    if (needle.isEmpty()) return lines
    return lines.filter { it.contains(needle, ignoreCase = true) }
}

/** What a tap on the detail's FILTER button means (step 253). */
sealed interface PlaceDetailFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : PlaceDetailFilterTap
    /** A query stands — the tap clears it, the readers' toggle shape. */
    object Clear : PlaceDetailFilterTap
}

/** One FILTER tap, gated (step 253) — blank DONE clears the same way ([placeDetailFilterApply]). */
fun placeDetailFilterTap(query: String): PlaceDetailFilterTap =
    if (query.isBlank()) PlaceDetailFilterTap.OpenKeyboard
    else PlaceDetailFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 253):
 * the draft trimmed, capped at
 * [PLACE_DETAIL_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun placeDetailFilterApply(draft: String): String =
    draft.trim().take(PLACE_DETAIL_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 253) — the query and the match count against
 * the whole wrapped detail; a blank query reads
 * empty.
 */
fun placeDetailFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a wrapped detail runs to, at
 * [PLACE_DETAIL_MAX_LINES] lines a page — at
 * least one, so a short detail is one page.
 */
fun placeDetailPageCount(lines: List<String>): Int =
    maxOf(1, (lines.size + PLACE_DETAIL_MAX_LINES - 1) / PLACE_DETAIL_MAX_LINES)

/** The detail lines one page shows — clamped to the first / last page. */
fun placeDetailPageLines(lines: List<String>, page: Int): List<String> {
    val pages = placeDetailPageCount(lines)
    val p = page.coerceIn(0, pages - 1)
    return lines.drop(p * PLACE_DETAIL_MAX_LINES).take(PLACE_DETAIL_MAX_LINES)
}

/**
 * The DETAIL label (step 253): "DETAIL:" with
 * the match counts "(m/t)" first while a query
 * stands, then the detail page "(p/n)" when the
 * text pages — the readers' title shape, on the
 * button band, the space the band leaves left
 * of the FILTER button.
 */
fun placeDetailLabel(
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
fun placeSearchPageCount(results: List<DirPlaceResult>): Int {
    val count = (results.size + PLACE_SEARCH_PANEL_VISIBLE_ROWS - 1) / PLACE_SEARCH_PANEL_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The results on one page — the page clamped into range,
 * so a stale page (a view left open across a reply that
 * shrank the list, or a tap racing a page turn) never
 * reads past the list. A negative page reads as the
 * first, one past the end as the last.
 */
fun placeSearchPageRows(results: List<DirPlaceResult>, page: Int): List<DirPlaceResult> {
    val count = placeSearchPageCount(results)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * PLACE_SEARCH_PANEL_VISIBLE_ROWS
    val to = minOf(from + PLACE_SEARCH_PANEL_VISIBLE_ROWS, results.size)
    if (from >= results.size) return emptyList()
    return results.subList(from, to)
}

/**
 * The place-search list title (step 234): "SEARCH
 * PLACES" / "BROWSE PLACES", with the page when there
 * is more than one — the panel's standing idiom.
 * Filtered, the count is matches against the results
 * the grid answered — "(3/40)", even at zero matches —
 * before the page, so a filtered list never reads as
 * the whole answer.
 */
fun placeSearchTitle(
    browsing: Boolean,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String {
    val verb = if (browsing) "BROWSE PLACES" else "SEARCH PLACES"
    val count = if (filterQuery.isNotBlank()) " ($matchedCount/$listedCount)" else ""
    val pagePart = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "$verb$count$pagePart"
}

/** The longest place-filter query the keyboard takes (step 234 — docs/M6-PLACE-FILTER.md): the radar filter's cap. */
const val PLACE_SEARCH_FILTER_MAX_LENGTH: Int = 63

/**
 * The results narrowed to [query] (step 234): a blank
 * query is the identity — the grid's whole answer,
 * dwell order untouched. Otherwise the query is
 * trimmed and matched case-insensitively as a
 * substring of exactly what the row displays
 * ([placeSearchRowText] over the display name — the
 * name or "UNNAMED", and the dwell), so a name
 * narrows and "dwell 12" narrows too. The parcel id
 * is never a haystack. Order preserved. Purely
 * local: no wire, no re-ask of the grid — a browse
 * (step 129) answers unfiltered, and this is how the
 * wearer narrows that answer without a new search.
 */
fun placeSearchFilter(results: List<DirPlaceResult>, query: String): List<DirPlaceResult> {
    val needle = query.trim()
    if (needle.isEmpty()) return results
    return results.filter { result ->
        placeSearchRowText(placeSearchDisplayName(result.name), result.dwell)
            .contains(needle, ignoreCase = true)
    }
}

/** What a tap on the FILTER button means (step 234). */
sealed interface PlaceSearchFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : PlaceSearchFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : PlaceSearchFilterTap
}

/**
 * One FILTER tap, gated (step 234): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole answer
 * returns. DONE on the keyboard with a blank draft
 * clears the same way ([placeSearchFilterApply]).
 */
fun placeSearchFilterTap(query: String): PlaceSearchFilterTap =
    if (query.isBlank()) PlaceSearchFilterTap.OpenKeyboard
    else PlaceSearchFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 234): the
 * draft trimmed, capped at
 * [PLACE_SEARCH_FILTER_MAX_LENGTH] — a blank draft
 * applies blank, which is the clear.
 */
fun placeSearchFilterApply(draft: String): String =
    draft.trim().take(PLACE_SEARCH_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 234) —
 * the query and the match count against the results
 * the grid answered; a blank query (the clear) reads
 * empty.
 */
fun placeSearchFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"
