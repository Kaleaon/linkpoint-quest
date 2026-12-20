package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 9 — the offer view + ACCEPT / DECLINE
 * buttons (docs/M6-CHAT.md, step 9).
 *
 * Pure Kotlin, no Android imports: the offer log step 8 built
 * ([VrOfferLog]) becomes something the wearer can read and
 * answer while in-world. The chat view (step 2) gains an
 * OFFERS button that opens the offer list; a row opens that
 * offer — its sender, item, type and answer state, with
 * ACCEPT and DECLINE side by side and BACK under them — and
 * the answer rides the region connect's
 * [RegionConnect.answerInventoryOffer] path step 8 built. The
 * panel is the same quad swapchain, the same panel geometry,
 * the same laser + trigger-click pointer as the form, the
 * keyboard, the capture view, the chat view, the IM view and
 * the group view — no native change rides this step.
 *
 * The list view reuses the IM thread list's layout
 * ([ImPanelLayout]: the offer rows at y 48..300, BACK at y
 * 392..436) and its row shape — one list shape, drawn three
 * times now, so the views can never drift. The offer view is
 * its own layout ([OfferDetailLayout]): the details in the
 * log's area, ACCEPT and DECLINE on the composer row, BACK on
 * the form's button rect.
 *
 * Answer state: opening an offer marks nothing — the offer
 * is only answered by tapping ACCEPT or DECLINE, and the
 * unanswered count ([VrOfferLog.totalUnanswered]) clears
 * offer by offer as the answers land. An answered offer
 * still opens — the wearer can see what they answered — but
 * its buttons draw dimmed and are inert: the model refuses a
 * second answer ([VrOfferLog.markAnswered] is a no-op on an
 * answered session) and the activity never sends one, so
 * answering twice can never give the item twice. The flat
 * status line keeps naming the latest offer + the unanswered
 * count; the count clears as the wearer answers, and the
 * chat view's OFFERS badge is the same count, so the wearer
 * sees it before opening the panel.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many offers the list shows — the newest ones, latest first. */
const val OFFER_PANEL_VISIBLE_OFFERS: Int = 9

/**
 * The longest offer-list-filter query the keyboard takes
 * (step 212 — docs/M6-OFFER-FILTER.md): the longest entry
 * name, the group-list filter's cap — a query longer than
 * any sender or item name could still match nothing the
 * row shows, but the cap keeps the draft one name long
 * like every other filter, so it is trimmed to it as it
 * is typed.
 */
const val OFFER_LIST_FILTER_MAX_LENGTH: Int = 63

/**
 * The offers narrowed to [query] (step 212): the log
 * caps at twenty ([OFFER_MAX_ENTRIES]) but until this
 * step only the first nine showed at all, so offer ten
 * onward could not be opened from VR. A blank query is
 * the identity — the whole list, [listedOffers]' order
 * untouched. Otherwise the query is trimmed and matched
 * case-insensitively as a substring of the sender's
 * display name OR the item's name (the row's own text —
 * [InventoryOfferEntry.displayText], so a nameless offer
 * matches the asset-type label the row shows in its
 * place) OR the asset-type label ("Texture", "Object",
 * ... — find every texture whoever sent it, named or
 * not) OR the answer-state word (PENDING / ACCEPTED /
 * DECLINED, the detail's STATUS word). Each haystack is
 * checked alone, never concatenated, so a query cannot
 * match across a boundary. The state words are safe as
 * substrings — none of PENDING / ACCEPTED / DECLINED
 * sits inside another, unlike the IM/group lists'
 * read/unread pair (steps 210/211), so "pending" can
 * never match an answered row nor "accepted" a declined
 * one; a sender or item literally carrying one of those
 * words matches on its own text, the same honesty every
 * substring filter here carries. Order preserved.
 * Purely local: no wire, no re-fetch, and an offer
 * arriving under a standing query is narrowed the same
 * way.
 */
fun offerFilter(offers: List<InventoryOfferEntry>, query: String): List<InventoryOfferEntry> {
    val needle = query.trim()
    if (needle.isEmpty()) return offers
    return offers.filter { offer ->
        offer.fromName.contains(needle, ignoreCase = true) ||
            offer.displayText().contains(needle, ignoreCase = true) ||
            offer.assetTypeLabel.contains(needle, ignoreCase = true) ||
            offer.answer.name.contains(needle, ignoreCase = true)
    }
}

/** What a tap on the FILTER button means (step 212). */
sealed interface OfferFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : OfferFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : OfferFilterTap
}

/**
 * One FILTER tap, gated (step 212): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole list
 * returns — the arms' toggle, so clearing never means
 * backspacing a query away. DONE on the keyboard with
 * a blank draft clears the same way
 * ([offerFilterApply]).
 */
fun offerFilterTap(query: String): OfferFilterTap =
    if (query.isBlank()) OfferFilterTap.OpenKeyboard else OfferFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 212): the
 * draft trimmed, capped at [OFFER_LIST_FILTER_MAX_LENGTH]
 * — a blank draft applies blank, which is the clear.
 * The applied query is what the panel carries and the
 * status names, never the raw draft's padding.
 */
fun offerFilterApply(draft: String): String =
    draft.trim().take(OFFER_LIST_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 212) —
 * the query and the match count against the whole
 * list, so a narrowed list never reads as the whole
 * offer log; a blank query (the clear) reads empty,
 * the arms' disarm shape. The title carries the
 * standing count pair while the query stands.
 */
fun offerFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a (filtered) offer list runs to
 * (step 212) — nine rows a page, at least one page
 * even when the list holds nobody, the group list's
 * shape. The list pages now, filtered or not: until
 * this step only the first nine offers showed at all,
 * though the log keeps twenty.
 */
fun offerPageCount(offers: List<InventoryOfferEntry>): Int {
    val count = (offers.size + OFFER_PANEL_VISIBLE_OFFERS - 1) / OFFER_PANEL_VISIBLE_OFFERS
    return maxOf(count, 1)
}

/**
 * The offers on one page (step 212) — the page clamped
 * into range, so a stale page (a filter that narrowed
 * the list, an answer that dropped a row out of a
 * "pending" match) never reads past the end. The order
 * is [listedOffers]' own: latest first, then
 * newest-created first.
 */
fun offerPageRows(offers: List<InventoryOfferEntry>, page: Int): List<InventoryOfferEntry> {
    val count = offerPageCount(offers)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * OFFER_PANEL_VISIBLE_OFFERS
    val to = minOf(from + OFFER_PANEL_VISIBLE_OFFERS, offers.size)
    if (from >= offers.size) return emptyList()
    return offers.subList(from, to)
}

/** One page back (step 212) — a no-op on the first page. */
fun offerPageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/** One page forward (step 212) — a no-op on the last page. */
fun offerPageDown(page: Int, offerCount: Int): Int {
    val count = maxOf(
        1,
        (offerCount + OFFER_PANEL_VISIBLE_OFFERS - 1) / OFFER_PANEL_VISIBLE_OFFERS,
    )
    return (page + 1).coerceAtMost(count - 1)
}

/**
 * The offer list's title (step 212): "OFFERS", with
 * the count and the page when there is more than one,
 * so a long list never reads as one page. Filtered,
 * the count is matches against the whole list —
 * "OFFERS (3/20)" — even at zero matches, so the title
 * never lets a narrowed list read as the whole set.
 */
fun offerTitle(
    listedCount: Int,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    totalCount: Int = listedCount,
): String {
    val count = when {
        filterQuery.isNotBlank() -> " ($listedCount/$totalCount)"
        listedCount > 0 -> " ($listedCount)"
        else -> ""
    }
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "OFFERS$count$paging"
}

/**
 * The offer detail's four lines, unwrapped (step
 * 255): FROM, ITEM, TYPE (the asset-type label,
 * with " — TASK" for an object offer), STATUS —
 * the lines the detail used to clip one by one.
 * The session / sender / item ids are not lines,
 * never haystacks.
 */
fun offerDetailTextLines(offer: InventoryOfferEntry): List<String> = listOf(
    "FROM: ${offer.fromName}",
    "ITEM: ${offer.displayText()}",
    "TYPE: ${offer.assetTypeLabel}" + if (offer.isTaskOffer) " — TASK" else "",
    "STATUS: ${offer.answer}",
)

/**
 * How many wrapped detail lines one detail page
 * shows (step 255 — docs/M6-OFFER-DETAIL-
 * FILTER.md): eight lines at the detail area's
 * 28 px pitch fill y 48..272 at the default
 * panel size, clear of the FILTER / PREV / NEXT
 * band below them and the ACCEPT / DECLINE row
 * under that — the free height the four clipped
 * lines never used.
 */
const val OFFER_DETAIL_MAX_LINES: Int = 8

/**
 * The offer detail's lines wrapped whole (step
 * 255): each of [offerDetailTextLines]' four
 * lines word-wrapped ([wrapDialogMessage] — the
 * dialog view's wrapper, so the views wrap
 * alike), no clip — the panel pages them
 * [OFFER_DETAIL_MAX_LINES] at a time, so a long
 * sender or item name is readable to its end.
 * Explicit breaks in a field wrap as breaks.
 */
fun offerDetailLines(offer: InventoryOfferEntry, maxChars: Int): List<String> =
    offerDetailTextLines(offer).flatMap { wrapDialogMessage(it, maxChars) }

/**
 * How many characters one detail line holds at
 * this panel size (step 255) — the one definition
 * the renderer draws with and the activity clamps
 * / counts with, so the counted lines are the
 * drawn lines. The lines keep the detail area's
 * full width.
 */
fun offerDetailMaxChars(width: Int, height: Int): Int {
    val lineScale = pxScale(2, height)
    val lw = (OfferDetailLayout.detailArea.w * width).toInt()
    return maxOf(1, lw / (6 * lineScale))
}

/**
 * The longest offer-detail-filter query the
 * keyboard takes (step 255 — docs/M6-OFFER-
 * DETAIL-FILTER.md): the readers' cap.
 */
const val OFFER_DETAIL_FILTER_MAX_LENGTH: Int = 63

/**
 * The wrapped detail lines narrowed to [query]
 * (step 255): the member-detail filter (step
 * 254) over the offer detail. A blank query is
 * the identity — every wrapped line, order
 * untouched. Otherwise the query is trimmed and
 * matched case-insensitively as a substring of
 * each displayed wrapped line alone, never
 * concatenated, so a phrase split across a wrap
 * boundary does not match. The ids are not
 * detail lines, never haystacks; the wrap never
 * changes under a query. Purely local: no wire,
 * no re-ask of the grid.
 */
fun offerDetailFilter(lines: List<String>, query: String): List<String> {
    val needle = query.trim()
    if (needle.isEmpty()) return lines
    return lines.filter { it.contains(needle, ignoreCase = true) }
}

/** What a tap on the detail's FILTER button means (step 255). */
sealed interface OfferDetailFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : OfferDetailFilterTap
    /** A query stands — the tap clears it, the readers' toggle shape. */
    object Clear : OfferDetailFilterTap
}

/** One FILTER tap, gated (step 255) — blank DONE clears the same way ([offerDetailFilterApply]). */
fun offerDetailFilterTap(query: String): OfferDetailFilterTap =
    if (query.isBlank()) OfferDetailFilterTap.OpenKeyboard
    else OfferDetailFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 255):
 * the draft trimmed, capped at
 * [OFFER_DETAIL_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun offerDetailFilterApply(draft: String): String =
    draft.trim().take(OFFER_DETAIL_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 255) — the query and the match count against
 * the whole wrapped detail; a blank query reads
 * empty.
 */
fun offerDetailFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a wrapped detail runs to, at
 * [OFFER_DETAIL_MAX_LINES] lines a page — at
 * least one, so a short detail is one page.
 */
fun offerDetailPageCount(lines: List<String>): Int =
    maxOf(1, (lines.size + OFFER_DETAIL_MAX_LINES - 1) / OFFER_DETAIL_MAX_LINES)

/** The detail lines one page shows — clamped to the first / last page. */
fun offerDetailPageLines(lines: List<String>, page: Int): List<String> {
    val pages = offerDetailPageCount(lines)
    val p = page.coerceIn(0, pages - 1)
    return lines.drop(p * OFFER_DETAIL_MAX_LINES).take(OFFER_DETAIL_MAX_LINES)
}

/**
 * The DETAIL label (step 255): "DETAIL:" with
 * the match counts "(m/t)" first while a query
 * stands, then the detail page "(p/n)" when the
 * text pages — the readers' title shape, on the
 * button band, the space the band leaves left
 * of the FILTER button.
 */
fun offerDetailLabel(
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

/** Which offer view the panel shows — the offer list, or one offer. */
enum class OfferPanelMode {
    LIST,
    OFFER,
}

/**
 * One snapshot of the offer view, as the panel draws it.
 * [mode] picks the view: LIST draws [offers] (the visible
 * slice of the log, latest first — [VrOfferLog
 * .listedOffers]); OFFER draws [offer] (the open offer, or
 * null when the log cleared under it — the activity falls
 * back to the list) with its ACCEPT / DECLINE buttons.
 * [hover] is the loop thread's live hover. [status] is the
 * one-line confirmation / refusal shown at the bottom.
 */
data class OfferPanelState(
    val mode: OfferPanelMode,
    val offers: List<InventoryOfferEntry> = emptyList(),
    val offer: InventoryOfferEntry? = null,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /**
     * The offer-list filter query standing (step 212 —
     * docs/M6-OFFER-FILTER.md): blank is no filter — the
     * whole list, FILTER unlit. Non-blank, [offers] /
     * [listedCount] are the matches, the FILTER button
     * draws lit, the title carries matches against
     * [totalCount], and an empty match reads "NO
     * MATCHES", never "NO OFFERS YET" — the list is not
     * empty, the query just found nothing. List-only:
     * the detail never passes it.
     */
    val filterQuery: String = "",
    /** The matches' count (step 212) — [offers] is one page of them; the whole list's count unfiltered. */
    val listedCount: Int = offers.size,
    /** The whole offer list's count (step 212) — equal to [listedCount] unfiltered; SAVE dims on this, never on the page. */
    val totalCount: Int = listedCount,
    /** The list page shown (step 212) — the list pages nine rows at a time, filtered or not. */
    val listPage: Int = 0,
    /** How many pages the (filtered) list runs to (step 212) — at least one. */
    val listPageCount: Int = 1,
    /** The standing detail-filter query (step 255) — blank is no filter; lit FILTER while it stands. Detail-only: the list never passes it. */
    val detailFilterQuery: String = "",
    /** The detail page showing (step 255) — clamped against the matched lines when drawn. */
    val detailPage: Int = 0,
) {
    // The status can embed an offer's text and both filter
    // queries are text the wearer typed: none of them ride
    // a toString (M6 step 506). The listed offers stand as
    // a count; the open offer redacts through its own
    // override.
    override fun toString(): String =
        "OfferPanelState(mode=$mode, " +
            "offers=<redacted:${offers.size}>, " +
            "offer=$offer, hover=$hover, " +
            "status=<redacted>, " +
            "statusError=$statusError, " +
            "filterQuery=<redacted>, " +
            "listedCount=$listedCount, " +
            "totalCount=$totalCount, " +
            "listPage=$listPage, " +
            "listPageCount=$listPageCount, " +
            "detailFilterQuery=<redacted>, " +
            "detailPage=$detailPage)"
}

/**
 * The offers in list order: the offer that arrived last
 * first, then the rest newest-created first. The log carries
 * the arrival time on each entry ([InventoryOfferEntry.
 * atEpochMs], M6 step 174), but the list still orders by the
 * map's insertion order reversed — an offer is created by
 * its first arrival, so insertion order is first-arrival
 * order, and a re-offer refreshes the entry in place. An
 * empty log lists nothing.
 */
fun VrOfferLog.listedOffers(): List<InventoryOfferEntry> {
    val ordered = entries.values.toList()
    if (ordered.isEmpty()) return ordered
    val latest = latestSessionId?.let { entries[it] }
    val rest = ordered.filter { it.sessionId != latestSessionId }.asReversed()
    return if (latest != null) listOf(latest) + rest else rest
}

/** One hit of the offer list — an offer row (by visible index) or BACK. */
sealed interface OfferPanelHit {
    /** A tap on the [index]-th visible offer row — opens that offer. */
    data class OfferRow(val index: Int) : OfferPanelHit
    /** BACK — returns to the chat view. */
    object Back : OfferPanelHit
}

/**
 * The offer list's hit test — the IM thread list's layout
 * ([ImPanelLayout]), shared by design: the same 1024×512
 * panel, the same nine rows at 28 px pitch, the same BACK
 * rect, so the three lists can never drift. The hit type is
 * the offer's own ([OfferPanelHit]) so the activity's `when`
 * reads as offers, not threads.
 */
object OfferPanelLayout {
    /**
     * FILTER / PREV / NEXT — the free band between the
     * rows (ending y 0.586) and the footer (y 0.7656),
     * in thirds (step 212): the list's footer holds SAVE
     * (step 174, bottom-left of BACK) and BACK, and its
     * title row is free, but the band thirds keep the
     * one geometry the group list's filter already uses
     * (y 0.625, h 0.1016, x 0.0469 / 0.3594 / 0.6719, w
     * 0.2812) — clear of the rows above and of SAVE /
     * BACK below, and the title keeps its centre for
     * its count and page. The hit test does NOT cover
     * them ([hitAt] rides the shared [ImPanelLayout.
     * hitAt], whose other panels would need new arms)
     * — the activity checks these rects first, before
     * [hitAt], on the offer list only, the saveButton
     * discipline.
     */
    val filterButton = PanelRect(0.0469f, 0.625f, 0.2812f, 0.1016f)
    val prevButton = PanelRect(0.3594f, 0.625f, 0.2812f, 0.1016f)
    val nextButton = PanelRect(0.6719f, 0.625f, 0.2812f, 0.1016f)

    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). BACK wins
     * over a row — the rects do not overlap, so the order is
     * only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): OfferPanelHit? {
        return when (val hit = ImPanelLayout.hitAt(u, v)) {
            null -> null
            ImPanelHit.Back -> OfferPanelHit.Back
            is ImPanelHit.ThreadRow -> OfferPanelHit.OfferRow(hit.index)
        }
    }
}

/** One hit of the offer detail — ACCEPT, DECLINE, BACK, or the detail FILTER / PREV / NEXT band (step 255). */
sealed interface OfferDetailHit {
    /** ACCEPT — answers the open offer yes (inert once answered). */
    object Accept : OfferDetailHit
    /** DECLINE — answers the open offer no (inert once answered). */
    object Decline : OfferDetailHit
    /** Detail FILTER — keyboard for a detail-line query, or clear the standing one (step 255). */
    object DetailFilter : OfferDetailHit
    /** Detail PREV — one detail page back (a no-op on the first page, step 255). */
    object DetailPrev : OfferDetailHit
    /** Detail NEXT — one detail page forward (a no-op on the last page, step 255). */
    object DetailNext : OfferDetailHit
    /** BACK — returns to the offer list. */
    object Back : OfferDetailHit
}

/**
 * The offer detail's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (the details at y
 * 48..300 — the chat log's area, four lines at 28 px pitch —
 * ACCEPT / DECLINE at y 320..372, the composer's row, BACK at
 * y 392..436, the form's button rect, the status line at y
 * 478), so the layout survives any panel size.
 */
object OfferDetailLayout {
    /** The offer details' area — eight wrapped lines at 28 px pitch page in its free height (step 255). */
    val detailArea = PanelRect(0.0469f, 0.0938f, 0.9062f, 0.4922f)
    /**
     * FILTER / PREV / NEXT — the detail paging
     * band (step 255 — docs/M6-OFFER-DETAIL-
     * FILTER.md): y 280..312 at the default panel
     * size, between the eight detail lines' end
     * (y 272) and the ACCEPT / DECLINE row's start
     * (y 320), so no button covers a line, the
     * answer row or BACK. FILTER x 404..524, PREV
     * x 548..668, NEXT x 692..812 — the member
     * detail band's x geometry (step 254); the
     * DETAIL label with its counts keeps x 48..380
     * left of FILTER. They draw only while an
     * offer stands; FILTER lit while a query
     * stands, PREV / NEXT dimmed past either end.
     */
    val detailFilterButton = PanelRect(0.3945f, 0.5469f, 0.1172f, 0.0625f)
    /** PREV — one detail page back (step 255), the band's middle button. */
    val detailPrevButton = PanelRect(0.5352f, 0.5469f, 0.1172f, 0.0625f)
    /** NEXT — one detail page forward (step 255), the band's right button. */
    val detailNextButton = PanelRect(0.6758f, 0.5469f, 0.1172f, 0.0625f)
    /** ACCEPT — left half of the composer row. */
    val acceptButton = PanelRect(0.0469f, 0.625f, 0.4297f, 0.1016f)
    /** DECLINE — right half of the composer row. */
    val declineButton = PanelRect(0.5234f, 0.625f, 0.4297f, 0.1016f)
    /** BACK — centred under the answer row, the form's button rect. */
    val backButton = PanelRect(0.3828f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * The detail hit at a click's UV, or null when the click
     * lands on no hit (title, details, gaps, status line).
     * BACK wins over an answer — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit,
     * never a crash.
     */
    fun hitAt(u: Float, v: Float): OfferDetailHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (detailFilterButton.contains(u, v)) return OfferDetailHit.DetailFilter
        if (detailPrevButton.contains(u, v)) return OfferDetailHit.DetailPrev
        if (detailNextButton.contains(u, v)) return OfferDetailHit.DetailNext
        if (backButton.contains(u, v)) return OfferDetailHit.Back
        if (acceptButton.contains(u, v)) return OfferDetailHit.Accept
        if (declineButton.contains(u, v)) return OfferDetailHit.Decline
        return null
    }
}

/**
 * Renders the offer view into RGBA8 pixels, top row first —
 * the same convention as the form, the keyboard, the capture
 * view, the chat view, the IM view and the group view, so the
 * upload swizzles R↔B for a BGRA runtime exactly like the copy
 * does. [width] / [height] must be positive (a programming
 * error throws); any size works — the layout is fractional,
 * the font scales with the height.
 *
 * LIST: one row per offer — the sender plus the item
 * ([InventoryOfferEntry.describe]), with the answer state
 * while answered (" (ACCEPTED)" / " (DECLINED)") — unanswered
 * rows bright, answered rows dim, so the eye finds the
 * unanswered first; or the empty hint when no offer exists
 * yet, so an empty log reads as empty, never as a broken
 * panel. OFFER: the offer's details — FROM, ITEM, TYPE (the
 * asset-type label, with " — TASK" for an object offer), and
 * STATUS (PENDING / ACCEPTED / DECLINED) — with ACCEPT and
 * DECLINE side by side and BACK under them; the answer
 * buttons draw teal while the offer is unanswered and dimmed
 * once it is answered, so a answered offer never reads as
 * answerable. A long row fits whole at a stepped-down scale
 * (step 286), clipping only at the scale-1 floor; a long
 * status fits whole at a stepped-down scale (step 313),
 * clipping only at the scale-1 floor.
 */
fun renderOfferPanelPixels(
    state: OfferPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val titleScale = pxScale(4, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    if (state.mode == OfferPanelMode.OFFER) {
        val offer = state.offer
        // Title, centred.
        drawTextCentred(
            pixels, width, height, "OFFER", titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )
        if (offer != null) {
            // The details: FROM, ITEM, TYPE, STATUS —
            // wrapped whole, paged and filtered (step
            // 255 — docs/M6-OFFER-DETAIL-FILTER.md;
            // the four lines used to clip to the
            // area's width and a long sender or item
            // name lost its tail). The item name is
            // the grid's own text (or the asset-type
            // label when the grid sent none); a task
            // offer says so, so the wearer knows an
            // object, not a resident, is asking. NO
            // MATCHES only while a query stands with
            // no matching line.
            val (lx, ly) = intArrayOf(
                (OfferDetailLayout.detailArea.x * width).toInt(),
                (OfferDetailLayout.detailArea.y * height).toInt(),
            )
            val linePitch = pxScale(14, height) * 2
            val maxChars = offerDetailMaxChars(width, height)
            val wrapped = offerDetailLines(offer, maxChars)
            val matched = offerDetailFilter(wrapped, state.detailFilterQuery)
            val detailPages = offerDetailPageCount(matched)
            val clampedDetailPage = state.detailPage.coerceIn(0, detailPages - 1)
            val lines = if (
                state.detailFilterQuery.isNotBlank() && matched.isEmpty()
            ) {
                listOf("NO MATCHES")
            } else {
                offerDetailPageLines(matched, state.detailPage)
            }
            lines.forEachIndexed { i, line ->
                val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
                drawText(
                    pixels, width, height, line.take(maxChars),
                    lineScale, lx, y, VALUE_TEXT,
                )
            }
            // The DETAIL label with its counts, left
            // of FILTER on the button band, capped so
            // the counts never run under the button.
            val detailLabel = offerDetailLabel(
                state.detailFilterQuery, matched.size, wrapped.size,
                state.detailPage, detailPages,
            )
            // The label fits whole (step 335): the space
            // left of FILTER holds only 29 chars at line
            // type at the default panel, while the counts
            // and page on the label's tail run past that
            // on a long filtered text, so the page tail
            // clipped. It steps down via centredTextScale
            // from base type 2 over that span, capped at
            // that scale's span, vertically centred in
            // the band; 29 or fewer draws exactly as
            // before, longer fits whole to the 59-char
            // scale-1 floor.
            val detailLabelSpanPx =
                (OfferDetailLayout.detailFilterButton.x * width).toInt() - lx
            val detailLabelScale =
                centredTextScale(detailLabel, detailLabelSpanPx, height, 2)
            val detailBandY = (OfferDetailLayout.detailFilterButton.y * height).toInt()
            val detailBandH = (OfferDetailLayout.detailFilterButton.h * height).toInt()
            drawText(
                pixels, width, height,
                detailLabel.take(
                    centredTitleMaxChars(detailLabelSpanPx, detailLabelScale),
                ),
                detailLabelScale, lx,
                detailBandY + (detailBandH - 7 * detailLabelScale) / 2, VALUE_TEXT,
            )
            // FILTER / PREV / NEXT — the detail
            // band's buttons (step 255), drawn while
            // an offer stands: FILTER lit while a
            // query stands, PREV / NEXT dimmed past
            // either end of the matched pages.
            fun drawDetailBandButton(rect: PanelRect, label: String, lit: Boolean, dimmed: Boolean) {
                val (tx, ty, tw, th) = intArrayOf(
                    (rect.x * width).toInt(),
                    (rect.y * height).toInt(),
                    (rect.w * width).toInt(),
                    (rect.h * height).toInt(),
                )
                val hovered = !dimmed && state.hover?.let { rect.contains(it.u, it.v) } ?: false
                val fill = when {
                    dimmed -> BUTTON_FILL_BUSY
                    lit || hovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                }
                fillRect(pixels, width, height, tx, ty, tw, th, fill)
                if (hovered) {
                    drawRectOutline(pixels, width, height, tx, ty, tw, th, pxScale(2, height), HOVER_OUTLINE)
                }
                val labelY = ty + (th - 7 * valueScale) / 2
                drawTextCentred(pixels, width, height, label, valueScale, tx + tw / 2, labelY, BUTTON_TEXT)
            }
            drawDetailBandButton(
                OfferDetailLayout.detailFilterButton, "FILTER",
                lit = state.detailFilterQuery.isNotBlank(), dimmed = false,
            )
            drawDetailBandButton(
                OfferDetailLayout.detailPrevButton, "PREV",
                lit = false, dimmed = clampedDetailPage <= 0,
            )
            drawDetailBandButton(
                OfferDetailLayout.detailNextButton, "NEXT",
                lit = false, dimmed = clampedDetailPage >= detailPages - 1,
            )
            // ACCEPT / DECLINE: teal while the offer waits for
            // an answer, dimmed once it is answered — an
            // answered offer never reads as answerable, and the
            // dim is the same fill the chat view's SEND wears
            // while its draft is blank.
            val answered = offer.isAnswered
            val (ax, ay, aw, ah) = intArrayOf(
                (OfferDetailLayout.acceptButton.x * width).toInt(),
                (OfferDetailLayout.acceptButton.y * height).toInt(),
                (OfferDetailLayout.acceptButton.w * width).toInt(),
                (OfferDetailLayout.acceptButton.h * height).toInt(),
            )
            val acceptHovered = !answered &&
                (state.hover?.let { OfferDetailLayout.acceptButton.contains(it.u, it.v) } ?: false)
            fillRect(
                pixels, width, height, ax, ay, aw, ah,
                when {
                    answered -> BUTTON_FILL_BUSY
                    acceptHovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                },
            )
            if (acceptHovered) {
                drawRectOutline(pixels, width, height, ax, ay, aw, ah, pxScale(2, height), HOVER_OUTLINE)
            }
            val acceptY = ay + (ah - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, "ACCEPT", valueScale, ax + aw / 2, acceptY, BUTTON_TEXT)

            val (dx, dy, dw, dh) = intArrayOf(
                (OfferDetailLayout.declineButton.x * width).toInt(),
                (OfferDetailLayout.declineButton.y * height).toInt(),
                (OfferDetailLayout.declineButton.w * width).toInt(),
                (OfferDetailLayout.declineButton.h * height).toInt(),
            )
            val declineHovered = !answered &&
                (state.hover?.let { OfferDetailLayout.declineButton.contains(it.u, it.v) } ?: false)
            fillRect(
                pixels, width, height, dx, dy, dw, dh,
                when {
                    answered -> BUTTON_FILL_BUSY
                    declineHovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                },
            )
            if (declineHovered) {
                drawRectOutline(pixels, width, height, dx, dy, dw, dh, pxScale(2, height), HOVER_OUTLINE)
            }
            val declineY = dy + (dh - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, "DECLINE", valueScale, dx + dw / 2, declineY, BUTTON_TEXT)
        }
        // BACK: teal, centred under the answer row.
        val (bx, by, bw, bh) = intArrayOf(
            (OfferDetailLayout.backButton.x * width).toInt(),
            (OfferDetailLayout.backButton.y * height).toInt(),
            (OfferDetailLayout.backButton.w * width).toInt(),
            (OfferDetailLayout.backButton.h * height).toInt(),
        )
        val backHovered = state.hover?.let { OfferDetailLayout.backButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (backHovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val backY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)
    } else {
        // Title, centred — the count and page ride it
        // (step 212), matches against total while
        // filtered.
        drawTextCentred(
            pixels, width, height,
            offerTitle(
                state.listedCount, state.listPage, state.listPageCount,
                state.filterQuery, state.totalCount,
            ),
            titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )

        // The offers: one row each, latest first — or the empty
        // hint when nobody has offered yet.
        val (lx, ly, lw, lh) = intArrayOf(
            (ImPanelLayout.threadArea.x * width).toInt(),
            (ImPanelLayout.threadArea.y * height).toInt(),
            (ImPanelLayout.threadArea.w * width).toInt(),
            (ImPanelLayout.threadArea.h * height).toInt(),
        )
        val linePitch = pxScale(14, height) * 2
        if (state.offers.isEmpty()) {
            // An empty match is not an empty list (step
            // 212): "NO MATCHES" while a query stands
            // over a non-empty list, "NO OFFERS YET"
            // only when the list holds nobody at all.
            drawTextCentred(
                pixels, width, height,
                if (state.filterQuery.isNotBlank() && state.totalCount > 0) "NO MATCHES"
                else "NO OFFERS YET",
                lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else {
            val shown = state.offers.take(OFFER_PANEL_VISIBLE_OFFERS)
            shown.forEachIndexed { i, offer ->
                val row = buildString {
                    append(offer.describe())
                    when (offer.answer) {
                        OfferAnswerState.ACCEPTED -> append(" (ACCEPTED)")
                        OfferAnswerState.DECLINED -> append(" (DECLINED)")
                        OfferAnswerState.PENDING -> {}
                    }
                }
                // A long offer row fits whole (step 286):
                // the list holds only 77 chars at line type
                // at the default panel, while a 20-char
                // sender + ": " + a 50-char item name +
                // " (ACCEPTED)" runs to 83 and a 70-char
                // item name alone past a short sender to
                // 75, so the item tail and the ACCEPTED /
                // DECLINED mark clipped off the end. Item
                // names are the grid's own uncapped text.
                // The row steps down via centredTextScale
                // from base type 2, capped at that scale's
                // span, vertically centred in its pitch; a
                // row of 77 or fewer draws exactly as
                // before, and a longer row clips only at
                // the scale-1 floor (154 held).
                val rowScale = centredTextScale(row, lw, height, 2)
                val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
                // Unanswered rows draw bright, answered rows dim
                // — the eye finds the unanswered first, and an
                // answered row never shouts.
                drawText(
                    pixels, width, height,
                    row.take(centredTitleMaxChars(lw, rowScale)),
                    rowScale, lx, y,
                    if (offer.isAnswered) LABEL_TEXT else VALUE_TEXT,
                )
            }
        }

        // BACK: teal, centred under the rows.
        val (bx, by, bw, bh) = intArrayOf(
            (ImPanelLayout.backButton.x * width).toInt(),
            (ImPanelLayout.backButton.y * height).toInt(),
            (ImPanelLayout.backButton.w * width).toInt(),
            (ImPanelLayout.backButton.h * height).toInt(),
        )
        val backHovered = state.hover?.let { ImPanelLayout.backButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (backHovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val backY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)

        // SAVE (M6 step 174 — docs/M6-OFFER-EXPORT.md):
        // bottom-left of BACK, the chat view's SAVE fill rule —
        // dimmed (BUTTON_FILL_BUSY) while the log is empty, the
        // button's own guard, teal while there is a log to save.
        // The guard reads the whole log's count (step 212),
        // never the page: a filter with no matches still has a
        // log to save, and SAVE exports the whole log, not the
        // matches.
        val (sx, sy, sw, sh) = intArrayOf(
            (ImPanelLayout.saveButton.x * width).toInt(),
            (ImPanelLayout.saveButton.y * height).toInt(),
            (ImPanelLayout.saveButton.w * width).toInt(),
            (ImPanelLayout.saveButton.h * height).toInt(),
        )
        val saveHovered = state.hover?.let { ImPanelLayout.saveButton.contains(it.u, it.v) } ?: false
        val saveFill = when {
            state.totalCount == 0 -> BUTTON_FILL_BUSY
            saveHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, sx, sy, sw, sh, saveFill)
        if (saveHovered) {
            drawRectOutline(pixels, width, height, sx, sy, sw, sh, pxScale(2, height), HOVER_OUTLINE)
        }
        val saveY = sy + (sh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "SAVE", valueScale, sx + sw / 2, saveY, BUTTON_TEXT)

        // FILTER / PREV / NEXT (step 212) — the free
        // band's thirds, between the rows and the SAVE /
        // BACK footer, the group list's geometry. FILTER
        // draws lit while a query stands — the arms' lit
        // shape, so the wearer sees the list is narrowed
        // before paging it; a tap then clears the query.
        // PREV / NEXT page the (filtered) rows and draw
        // dimmed past their end, the group list's idiom.
        fun drawBandButton(rect: PanelRect, label: String, lit: Boolean, dimmed: Boolean) {
            val (tx, ty, tw, th) = intArrayOf(
                (rect.x * width).toInt(),
                (rect.y * height).toInt(),
                (rect.w * width).toInt(),
                (rect.h * height).toInt(),
            )
            val hovered = !dimmed && state.hover?.let { rect.contains(it.u, it.v) } ?: false
            val fill = when {
                dimmed -> BUTTON_FILL_BUSY
                lit || hovered -> BUTTON_FILL_HOVER
                else -> BUTTON_FILL
            }
            fillRect(pixels, width, height, tx, ty, tw, th, fill)
            if (hovered) {
                drawRectOutline(pixels, width, height, tx, ty, tw, th, pxScale(2, height), HOVER_OUTLINE)
            }
            val labelY = ty + (th - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, label, valueScale, tx + tw / 2, labelY, BUTTON_TEXT)
        }
        drawBandButton(
            OfferPanelLayout.filterButton, "FILTER",
            lit = state.filterQuery.isNotBlank(), dimmed = false,
        )
        drawBandButton(OfferPanelLayout.prevButton, "PREV", lit = false, dimmed = state.listPage <= 0)
        drawBandButton(
            OfferPanelLayout.nextButton, "NEXT",
            lit = false, dimmed = state.listPage >= state.listPageCount - 1,
        )
    }

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 313): the status embeds
    // grid-supplied names (the filter status names the
    // query, SAVED names the export file), uncapped,
    // while status type holds only 85 chars at the
    // default panel, so the tail clipped. The line steps
    // down via centredTextScale from base type 2 over
    // the full panel width, capped at that scale's span,
    // vertically centred on the status row; a line of 85
    // or fewer draws exactly as before, and a longer
    // line clips only at the scale-1 floor (170 held),
    // as the list status already does (step 312).
    if (state.status.isNotEmpty()) {
        val status = state.status.uppercase()
        val fittedScale = centredTextScale(status, width, height, 2)
        val shown = status.take(centredTitleMaxChars(width, fittedScale))
        drawTextCentred(
            pixels, width, height, shown, fittedScale,
            width / 2,
            (0.935f * height).toInt() + (7 * statusScale - 7 * fittedScale) / 2,
            if (state.statusError) STATUS_ERROR else STATUS_TEXT,
        )
    }
    return pixels
}
