package app.linkpoint.quest.xr

import app.linkpoint.core.model.DirClassifiedResult
import java.util.UUID

/**
 * M6 parity, step 358 — search the classifieds
 * directory from VR (docs/M6-CLASSIFIEDS-SEARCH.md).
 *
 * Pure Kotlin, no Android imports: the last directory
 * search the shell lacked. `Messages.dirClassifiedQuery`
 * (DirClassifiedQuery, Low 39), the
 * `Incoming.DirClassifiedReply` decode (Low 41) and the
 * `DirClassifiedResult` model were vendored, but nothing
 * in the Quest shell called or dispatched them — no
 * classifieds search surface at all. This mirrors the
 * group/event/place searches: the teleport view's
 * CLASSIFIEDS button arms the VR keyboard for the text,
 * a second tap sends, the reply lists nine rows a page
 * in the grid's order (never re-sorted here), and the
 * list filters locally without re-asking the grid.
 *
 * A row tap opens that classified's detail since
 * step 359 (VrClassifiedDetail) — step 358 left rows
 * read-only and dim until that surface existed.
 *
 * Honesty rules, all harness-checked:
 * - A blank text searches nothing (the group search's
 *   rule; no browse is claimed for classifieds) and
 *   the keyboard caps the draft at 64, the event/place
 *   search text cap, so the text the wearer sees is
 *   the text the grid gets.
 * - A search that never answers names the miss ("NO
 *   ANSWER") past the family's 15 s, and the pending
 *   search clears — a reply landing late for a cleared
 *   search is dropped by its query id.
 * - The row names only what the reply carried: the
 *   classified's name (or "UNNAMED"), its listing
 *   price as sent, and its expiry date in UTC — "-"
 *   when the grid sent no expiry, never an invented
 *   date.
 * - Closing the view — BACK, the chat panel closing, a
 *   fresh login — clears the draft, the search, the
 *   results, the reply and the filter, so a standing
 *   text can never fire later by surprise.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The longest text the VR keyboard types for a classifieds search — the event/place search text cap (64). */
const val CLASSIFIED_SEARCH_TEXT_MAX_LENGTH: Int = 64

/** How long a classifieds search may go unanswered before the line names the miss — the family's 15 s. */
const val CLASSIFIED_SEARCH_TIMEOUT_MS: Long = 15_000L

/**
 * The DirClassifiedQuery flags this shell sends — the
 * vendored builder's default (0xE), named here so the
 * send site reads as a choice, not a magic default
 * riding silently.
 */
const val DIR_CLASSIFIED_QUERY_FLAGS: Long = 0x0000000EL

/** The DirClassifiedQuery category this shell sends — 0, every category, the builder's default named. */
const val DIR_CLASSIFIED_QUERY_CATEGORY: Long = 0L

/** The status line while a classifieds search is in flight. */
const val CLASSIFIED_SEARCH_STATUS_SEARCHING: String = "SEARCHING..."

/** The status line when a classifieds search's reply never came. */
const val CLASSIFIED_SEARCH_STATUS_NO_ANSWER: String = "NO ANSWER"

/** A typed text is searchable when it is not blank — a blank draft never sends a query. */
fun classifiedSearchTextValid(text: String): Boolean = text.trim().isNotBlank()

/** One classifieds search in flight: the query id the grid answers under, the typed text, and when it went out. */
data class ClassifiedSearchSearch(
    val queryId: UUID,
    val text: String,
    val sentAtMs: Long,
) {
    // The text is what the wearer typed to search:
    // it never rides a toString (M6 step 508).
    override fun toString(): String =
        "ClassifiedSearchSearch(queryId=$queryId, " +
            "text=<redacted>, sentAtMs=$sentAtMs)"
}

/** One classifieds-search reply, as the grid sent it: the query id it answers under and the rows, in the grid's order. */
data class ClassifiedSearchReply(
    val queryId: UUID,
    val results: List<DirClassifiedResult>,
) {
    // The results hold trunk rows whose generated
    // word prints each ad's name: they stand as a
    // count (M6 step 508).
    override fun toString(): String =
        "ClassifiedSearchReply(queryId=$queryId, " +
            "results=<redacted:${results.size}>)"
}

/** True once a search has gone unanswered past the timeout; no search never times out. */
fun classifiedSearchTimedOut(search: ClassifiedSearchSearch?, nowMs: Long): Boolean =
    search != null && nowMs - search.sentAtMs >= CLASSIFIED_SEARCH_TIMEOUT_MS

/** The name a result row draws under — the grid's own, or "UNNAMED" when it sent none. */
fun classifiedSearchDisplayName(name: String): String =
    if (name.isBlank()) "UNNAMED" else name

/**
 * One search-result row, as the panel draws it: the
 * classified's name with its listing price and expiry
 * — "Sofa (L$50, expires 2027-01-01)". The price is
 * the grid's own `priceForListing`, shown as sent. An
 * expiry of 0 (or negative) reads "-", never a date
 * the grid did not send; a real expiry reads its UTC
 * calendar date, the covenant UPDATED line's rule.
 */
fun classifiedSearchRowText(
    displayName: String,
    priceForListing: Int,
    expirationDate: Long,
): String {
    val expiry = if (expirationDate > 0L) utcDateOf(expirationDate) else "-"
    return "$displayName (L\$$priceForListing, expires $expiry)"
}

/** How many pages the search results need — the list paged at nine rows, the list layout's nine. */
fun classifiedSearchPageCount(results: List<DirClassifiedResult>): Int {
    val count = (results.size + CLASSIFIED_SEARCH_PANEL_VISIBLE_ROWS - 1) /
        CLASSIFIED_SEARCH_PANEL_VISIBLE_ROWS
    return maxOf(count, 1)
}

/** The results on one page — the page clamped into range, so a stale page never reads past the list. */
fun classifiedSearchPageRows(
    results: List<DirClassifiedResult>,
    page: Int,
): List<DirClassifiedResult> {
    val count = classifiedSearchPageCount(results)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * CLASSIFIED_SEARCH_PANEL_VISIBLE_ROWS
    val to = minOf(from + CLASSIFIED_SEARCH_PANEL_VISIBLE_ROWS, results.size)
    if (from >= results.size) return emptyList()
    return results.subList(from, to)
}

/**
 * The classifieds-search list title: "SEARCH
 * CLASSIFIEDS", with the page when there is more than
 * one. Filtered, the count is matches against the
 * results the grid answered — "(3/40)", even at zero
 * matches — before the page, the group title's shape.
 */
fun classifiedSearchTitle(
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String {
    val count = if (filterQuery.isNotBlank()) " ($matchedCount/$listedCount)" else ""
    val pagePart = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "SEARCH CLASSIFIEDS$count$pagePart"
}

/** The longest classifieds-filter query the keyboard takes — the other search filters' cap (63). */
const val CLASSIFIED_SEARCH_FILTER_MAX_LENGTH: Int = 63

/**
 * The results narrowed to [query]: a blank query is
 * the identity — the grid's whole answer, order
 * untouched. Otherwise the query is trimmed and
 * matched case-insensitively as a substring of the
 * row's standing text ([classifiedSearchRowText]), so
 * a name narrows and "expires 2027" narrows too. The
 * classified id is never a haystack. Order preserved.
 * Purely local: no wire, no re-ask of the grid.
 */
fun classifiedSearchFilter(
    results: List<DirClassifiedResult>,
    query: String,
): List<DirClassifiedResult> {
    val needle = query.trim()
    if (needle.isEmpty()) return results
    return results.filter { result ->
        classifiedSearchRowText(
            classifiedSearchDisplayName(result.name),
            result.priceForListing, result.expirationDate,
        ).contains(needle, ignoreCase = true)
    }
}

/** What a tap on the FILTER button means. */
sealed interface ClassifiedSearchFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : ClassifiedSearchFilterTap
    /** A query stands — the tap clears it, the other filters' toggle shape. */
    object Clear : ClassifiedSearchFilterTap
}

/** One FILTER tap, gated: no query standing opens the keyboard; one standing clears. */
fun classifiedSearchFilterTap(query: String): ClassifiedSearchFilterTap =
    if (query.isBlank()) ClassifiedSearchFilterTap.OpenKeyboard
    else ClassifiedSearchFilterTap.Clear

/** The query a keyboard DONE applies: the draft trimmed, capped; a blank draft is the clear. */
fun classifiedSearchFilterApply(draft: String): String =
    draft.trim().take(CLASSIFIED_SEARCH_FILTER_MAX_LENGTH)

/** The status line when a filter applies — the query and the match count; a blank query reads empty. */
fun classifiedSearchFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"
