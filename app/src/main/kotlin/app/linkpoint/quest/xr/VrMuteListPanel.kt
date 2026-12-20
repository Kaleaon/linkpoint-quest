package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 37 — the mute-list view + unmute
 * (docs/M6-MUTE-LIST.md).
 *
 * Pure Kotlin, no Android imports: the mute set step
 * 35 built ([VrMute]) and the seed step 36 fetched
 * ([MuteListFetch]) become something the wearer can
 * read and undo while in-world. The inventory view
 * (M6 step 14) gains a MUTED button — bottom-left of
 * BACK, badged with the muted count while any object
 * is muted — that opens the list; a row opens that
 * object's detail — its name, its id, and whether
 * the grid holds the mute — with UNMUTE on the
 * composer row and BACK under it, and the unmute
 * rides the region connect's
 * [RegionConnect.unmuteObject] path (reliable
 * `RemoveMuteListEntry`, Low 264). The panel is the
 * same quad swapchain, the same panel geometry, the
 * same laser + trigger-click pointer as the form, the
 * keyboard, the capture view, the chat view, the IM
 * view, the group view, the offer view, the friend
 * view and the inventory view — no native change
 * rides this step.
 *
 * The list view reuses the IM thread list's layout
 * ([ImPanelLayout]: the rows at y 48..300, BACK at y
 * 392..436) and its row shape — one list shape, drawn
 * five times now, so the views can never drift. The
 * detail view is its own layout
 * ([MuteListDetailLayout]): the details in the log's
 * area, UNMUTE on the composer row, BACK on the
 * form's button rect.
 *
 * The mute list is a sub-view of the inventory view,
 * not a chat-view button: the chat view is full (the
 * step-19 doc says so — the next view lives inside
 * another view), and the inventory view is already
 * the wearer's per-account-lists hub in VR — folders,
 * wearables, animations, gestures, the outfit — so
 * the mute list, another per-account list the grid
 * keeps, lives there. BACK from the list returns to
 * the inventory view; BACK from a detail returns to
 * the list.
 *
 * Honesty rules: the list is the live set, read each
 * frame — an unmute landing while the view is open
 * drops its row at once, and a detail whose object
 * left the set falls back to the list, never a dead
 * view. An unmute removes locally only when the grid
 * send succeeds — the opposite of a mute (step 35
 * mutes locally even when the send fails, because
 * the suppression is local and immediate): a failed
 * unmute keeps the mute, because the grid would
 * re-seed it on the next login anyway and a mute
 * that silently returns reads as broken. The status
 * names the refusal ("NOT CONNECTED"), never a
 * pretend unmute. A mute made in VR whose grid send
 * failed reads "MUTED — THIS VIEWER ONLY" on its
 * detail — the grid does not have it, and the list
 * says so.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many muted entries one page of the list shows (step 207 pages past the first nine). */
const val MUTE_LIST_PANEL_VISIBLE_ROWS: Int = 9

/**
 * The longest mute-list-filter query the keyboard takes
 * (step 207 — docs/M6-MUTE-FILTER.md): the longest entry
 * name, the inventory filter's cap — a query longer than
 * any name or kind label could never match, so the draft
 * is trimmed to it as it is typed.
 */
const val MUTE_LIST_FILTER_MAX_LENGTH: Int = 63

/** A mute row's kind label — the detail's TYPE line and the filter's type word (step 207). */
fun muteKindLabel(kind: MuteKind): String = when (kind) {
    MuteKind.RESIDENT -> "RESIDENT"
    MuteKind.GROUP -> "GROUP"
    MuteKind.OBJECT -> "OBJECT"
}

/**
 * The muted rows narrowed to [query] (step 207): the
 * mute list can run far past one page — until this step
 * only the first nine rows showed at all, so entry ten
 * onward could not be read or unmuted from VR. A blank
 * query is the identity — the whole list, the
 * by-name order untouched. Otherwise the query is
 * trimmed and matched case-insensitively as a substring
 * of the row's display name OR its kind label
 * ("resident" finds every muted resident whatever they
 * are called; a nameless row matches its fallback name
 * too, the text the wearer actually sees). Order
 * preserved. Purely local: no wire, no re-fetch — the
 * filter narrows the set already held, and a mute or
 * unmute landing under a standing query is narrowed
 * the same way.
 */
fun muteListFilter(rows: List<MutedObjectRow>, query: String): List<MutedObjectRow> {
    val needle = query.trim()
    if (needle.isEmpty()) return rows
    return rows.filter { row ->
        row.displayName.contains(needle, ignoreCase = true) ||
            muteKindLabel(row.kind).contains(needle, ignoreCase = true)
    }
}

/** What a tap on the FILTER button means (step 207). */
sealed interface MuteListFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : MuteListFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : MuteListFilterTap
}

/**
 * One FILTER tap, gated (step 207): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole list
 * returns — the arms' toggle, so clearing never means
 * backspacing a query away. DONE on the keyboard with
 * a blank draft clears the same way
 * ([muteListFilterApply]).
 */
fun muteListFilterTap(query: String): MuteListFilterTap =
    if (query.isBlank()) MuteListFilterTap.OpenKeyboard else MuteListFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 207): the
 * draft trimmed, capped at [MUTE_LIST_FILTER_MAX_LENGTH]
 * — a blank draft applies blank, which is the clear.
 * The applied query is what the panel carries and the
 * status names, never the raw draft's padding.
 */
fun muteListFilterApply(draft: String): String =
    draft.trim().take(MUTE_LIST_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 207) —
 * the query and the match count against the whole
 * list, so a narrowed list never reads as the whole
 * mute set; a blank query (the clear) reads empty, the
 * arms' disarm shape. The title carries the standing
 * count pair while the query stands.
 */
fun muteListFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a (filtered) mute list runs to (step
 * 207) — nine rows a page, at least one page even
 * when nothing is muted, the inventory list's shape.
 * The list pages now, filtered or not: until this
 * step only the first nine rows showed at all.
 */
fun muteListPageCount(rows: List<MutedObjectRow>): Int {
    val count = (rows.size + MUTE_LIST_PANEL_VISIBLE_ROWS - 1) / MUTE_LIST_PANEL_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The rows on one page (step 207) — the page clamped
 * into range, so a stale page (an unmute that shrank
 * the list, a filter that narrowed it) never reads
 * past the end. The order is [listedMuteRows]' own:
 * by display name, then id.
 */
fun muteListPageRows(rows: List<MutedObjectRow>, page: Int): List<MutedObjectRow> {
    val count = muteListPageCount(rows)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * MUTE_LIST_PANEL_VISIBLE_ROWS
    val to = minOf(from + MUTE_LIST_PANEL_VISIBLE_ROWS, rows.size)
    if (from >= rows.size) return emptyList()
    return rows.subList(from, to)
}

/** One page back (step 207) — a no-op on the first page. */
fun muteListPageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/** One page forward (step 207) — a no-op on the last page. */
fun muteListPageDown(page: Int, rowCount: Int): Int {
    val count = maxOf(
        1,
        (rowCount + MUTE_LIST_PANEL_VISIBLE_ROWS - 1) / MUTE_LIST_PANEL_VISIBLE_ROWS,
    )
    return (page + 1).coerceAtMost(count - 1)
}

/**
 * The mute list's title (step 207): "MUTED", with the
 * count and the page when there is more than one, so
 * a long list never reads as one page. Filtered, the
 * count is matches against the whole list —
 * "MUTED (3/40)" — even at zero matches, so the title
 * never lets a narrowed list read as the whole set.
 */
fun muteListTitle(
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
    return "MUTED$count$paging"
}

/**
 * The mute detail's four lines, unwrapped (step
 * 256): NAME, TYPE, ID (the full UUID), STATUS —
 * the lines the detail used to clip one by one.
 * The id line is displayed for telling same-named
 * entries apart, but never a filter haystack
 * ([muteDetailFilter]).
 */
fun muteDetailTextLines(row: MutedObjectRow): List<String> = listOf(
    "NAME: ${row.displayName}",
    "TYPE: ${muteKindLabel(row.kind)}",
    "ID: ${row.id}",
    if (row.synced) "STATUS: MUTED"
    else "STATUS: MUTED — THIS VIEWER ONLY",
)

/**
 * How many wrapped detail lines one detail page
 * shows (step 256 — docs/M6-MUTE-DETAIL-
 * FILTER.md): eight lines at the detail area's
 * 28 px pitch fill y 48..272 at the default
 * panel size, clear of the FILTER / PREV / NEXT
 * band below them and the UNMUTE row under
 * that — the free height the four clipped
 * lines never used.
 */
const val MUTE_DETAIL_MAX_LINES: Int = 8

/**
 * The mute detail's lines wrapped whole (step
 * 256): each of [muteDetailTextLines]' four
 * lines word-wrapped ([wrapDialogMessage] — the
 * dialog view's wrapper, so the views wrap
 * alike), no clip — the panel pages them
 * [MUTE_DETAIL_MAX_LINES] at a time, so a long
 * name is readable to its end. Explicit breaks
 * in a field wrap as breaks.
 */
fun muteDetailLines(row: MutedObjectRow, maxChars: Int): List<String> =
    muteDetailTextLines(row).flatMap { wrapDialogMessage(it, maxChars) }

/**
 * How many characters one detail line holds at
 * this panel size (step 256) — the one definition
 * the renderer draws with and the activity clamps
 * / counts with, so the counted lines are the
 * drawn lines. The lines keep the detail area's
 * full width.
 */
fun muteDetailMaxChars(width: Int, height: Int): Int {
    val lineScale = pxScale(2, height)
    val lw = (MuteListDetailLayout.detailArea.w * width).toInt()
    return maxOf(1, lw / (6 * lineScale))
}

/**
 * The longest mute-detail-filter query the
 * keyboard takes (step 256 — docs/M6-MUTE-
 * DETAIL-FILTER.md): the readers' cap.
 */
const val MUTE_DETAIL_FILTER_MAX_LENGTH: Int = 63

/**
 * The wrapped detail lines narrowed to [query]
 * (step 256): the offer-detail filter (step
 * 255) over the mute detail. A blank query is
 * the identity — every wrapped line, order
 * untouched. Otherwise the query is trimmed and
 * matched case-insensitively as a substring of
 * each displayed wrapped line alone, never
 * concatenated, so a phrase split across a wrap
 * boundary does not match. The ID line is never
 * a haystack — ids are not searched, even
 * displayed; the wrap never changes under a
 * query. Purely local: no wire, no re-ask.
 */
fun muteDetailFilter(lines: List<String>, query: String): List<String> {
    val needle = query.trim()
    if (needle.isEmpty()) return lines
    return lines.filter {
        !it.startsWith("ID: ") && it.contains(needle, ignoreCase = true)
    }
}

/** What a tap on the detail's FILTER button means (step 256). */
sealed interface MuteDetailFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : MuteDetailFilterTap
    /** A query stands — the tap clears it, the readers' toggle shape. */
    object Clear : MuteDetailFilterTap
}

/** One FILTER tap, gated (step 256) — blank DONE clears the same way ([muteDetailFilterApply]). */
fun muteDetailFilterTap(query: String): MuteDetailFilterTap =
    if (query.isBlank()) MuteDetailFilterTap.OpenKeyboard
    else MuteDetailFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 256):
 * the draft trimmed, capped at
 * [MUTE_DETAIL_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun muteDetailFilterApply(draft: String): String =
    draft.trim().take(MUTE_DETAIL_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 256) — the query and the match count against
 * the whole wrapped detail; a blank query reads
 * empty.
 */
fun muteDetailFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a wrapped detail runs to, at
 * [MUTE_DETAIL_MAX_LINES] lines a page — at
 * least one, so a short detail is one page.
 */
fun muteDetailPageCount(lines: List<String>): Int =
    maxOf(1, (lines.size + MUTE_DETAIL_MAX_LINES - 1) / MUTE_DETAIL_MAX_LINES)

/** The detail lines one page shows — clamped to the first / last page. */
fun muteDetailPageLines(lines: List<String>, page: Int): List<String> {
    val pages = muteDetailPageCount(lines)
    val p = page.coerceIn(0, pages - 1)
    return lines.drop(p * MUTE_DETAIL_MAX_LINES).take(MUTE_DETAIL_MAX_LINES)
}

/**
 * The DETAIL label (step 256): "DETAIL:" with
 * the match counts "(m/t)" first while a query
 * stands, then the detail page "(p/n)" when the
 * text pages — the readers' title shape, on the
 * button band, the space the band leaves left
 * of the FILTER button.
 */
fun muteDetailLabel(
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

/** Which mute-list view the panel shows — the muted list, or one entry's detail. */
enum class MuteListPanelMode {
    LIST,
    DETAIL,
}

/**
 * One snapshot of the mute-list view, as the panel draws
 * it. [mode] picks the view: LIST draws [rows] (the visible
 * slice of the muted set, by name — [listedMuteRows]);
 * DETAIL draws [row] (the open object, or null when it left
 * the set under the view — the activity falls back to the
 * list) with its UNMUTE button. [hover] is the loop
 * thread's live hover. [status] is the one-line
 * confirmation / refusal shown at the bottom.
 */
data class MuteListPanelState(
    val mode: MuteListPanelMode,
    val rows: List<MutedObjectRow> = emptyList(),
    val row: MutedObjectRow? = null,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /**
     * The mute-list filter query standing (step 207 —
     * docs/M6-MUTE-FILTER.md): blank is no filter — the
     * whole list, FILTER unlit. Non-blank, [rows] /
     * [listedCount] are the matches, the FILTER button
     * draws lit, the title carries matches against
     * [totalCount], and an empty match reads "NO
     * MATCHES", never "NOTHING MUTED" — the set is not
     * empty, the query just found nothing.
     */
    val filterQuery: String = "",
    /** The matches' count (step 207) — [rows] is one page of them; the whole list's count unfiltered. */
    val listedCount: Int = rows.size,
    /** The whole mute list's count (step 207) — equal to [listedCount] unfiltered. */
    val totalCount: Int = listedCount,
    /** The page shown (step 207) — the list pages nine rows at a time, filtered or not. */
    val page: Int = 0,
    /** How many pages the (filtered) list runs to (step 207) — at least one. */
    val pageCount: Int = 1,
    /** The standing detail-filter query (step 256) — blank is no filter; lit FILTER while it stands. Detail-only: the list never passes it. */
    val detailFilterQuery: String = "",
    /** The detail page showing (step 256) — clamped against the matched lines when drawn. */
    val detailPage: Int = 0,
) {
    // The muted names, status and typed filter
    // queries never ride a toString (M6 step 512).
    override fun toString(): String =
        "MuteListPanelState(mode=$mode, " +
            "rows=<redacted:${rows.size}>, " +
            "row=${if (row == null) null else "<redacted>"}, " +
            "hover=$hover, status=<redacted>, " +
            "statusError=$statusError, " +
            "filterQuery=<redacted>, " +
            "listedCount=$listedCount, " +
            "totalCount=$totalCount, page=$page, " +
            "pageCount=$pageCount, " +
            "detailFilterQuery=<redacted>, " +
            "detailPage=$detailPage)"
}

/** One hit of the mute list — a muted row (by visible index), FILTER, PREV, NEXT, or BACK. */
sealed interface MuteListPanelHit {
    /** A tap on the [index]-th visible row — opens that entry's detail. */
    data class Row(val index: Int) : MuteListPanelHit
    /** BACK — returns to the inventory view. */
    object Back : MuteListPanelHit
    /** FILTER — opens the keyboard for a name/kind query, or clears the standing one (step 207). */
    object Filter : MuteListPanelHit
    /** PREV — one page back through the (filtered) rows (step 207). */
    object Prev : MuteListPanelHit
    /** NEXT — one page forward through the (filtered) rows (step 207). */
    object Next : MuteListPanelHit
}

/**
 * The mute list's hit test — the IM thread list's layout
 * ([ImPanelLayout]), shared by design: the same 1024×512
 * panel, the same nine rows at 28 px pitch, the same BACK
 * rect, so the five lists can never drift. The hit type is
 * the mute list's own ([MuteListPanelHit]) so the
 * activity's `when` reads as mutes, not threads.
 */
object MuteListPanelLayout {
    /**
     * FILTER — title row, top-left, the inventory view's
     * FILTER geometry (step 207): opens the keyboard for
     * a name/kind query narrowing this list, or clears
     * the standing one. The title row was free, so the
     * button takes the free slot without moving anything.
     */
    val filterButton = PanelRect(0.0469f, 0.0312f, 0.1875f, 0.0625f)

    /**
     * PREV / NEXT — bottom row, either side of BACK, the
     * contents view's paging geometry (step 207): the
     * list pages nine rows at a time. The bottom corners
     * are free here (BACK sits centred, nothing else
     * shares its row), so paging rides the footer's free
     * slots, clear of the rows — and the title keeps the
     * row's centre for its count and page.
     */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). FILTER /
     * PREV / NEXT win over a row — the rects do not
     * overlap, so the order is only a guard. A non-finite
     * UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): MuteListPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (filterButton.contains(u, v)) return MuteListPanelHit.Filter
        if (prevButton.contains(u, v)) return MuteListPanelHit.Prev
        if (nextButton.contains(u, v)) return MuteListPanelHit.Next
        return when (val hit = ImPanelLayout.hitAt(u, v)) {
            null -> null
            ImPanelHit.Back -> MuteListPanelHit.Back
            is ImPanelHit.ThreadRow -> MuteListPanelHit.Row(hit.index)
        }
    }
}

/** One hit of the mute detail — UNMUTE, BACK, or the detail FILTER / PREV / NEXT band (step 256). */
sealed interface MuteListDetailHit {
    /** UNMUTE — removes the open object from the mute set (and the grid's list). */
    object Unmute : MuteListDetailHit
    /** Detail FILTER — keyboard for a detail-line query, or clear the standing one (step 256). */
    object DetailFilter : MuteListDetailHit
    /** Detail PREV — one detail page back (a no-op on the first page, step 256). */
    object DetailPrev : MuteListDetailHit
    /** Detail NEXT — one detail page forward (a no-op on the last page, step 256). */
    object DetailNext : MuteListDetailHit
    /** BACK — returns to the mute list. */
    object Back : MuteListDetailHit
}

/**
 * The mute detail's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (the details at y
 * 48..300 — the chat log's area, three lines at 28 px pitch —
 * UNMUTE at y 320..372, the composer's row, BACK at y
 * 392..436, the form's button rect, the status line at y
 * 478), so the layout survives any panel size.
 */
object MuteListDetailLayout {
    /** The mute details' area — eight wrapped lines at 28 px pitch page in its free height (step 256). */
    val detailArea = PanelRect(0.0469f, 0.0938f, 0.9062f, 0.4922f)
    /**
     * FILTER / PREV / NEXT — the detail paging
     * band (step 256 — docs/M6-MUTE-DETAIL-
     * FILTER.md): y 280..312 at the default panel
     * size, between the eight detail lines' end
     * (y 272) and the UNMUTE row's start (y 320),
     * so no button covers a line, UNMUTE or BACK.
     * FILTER x 404..524, PREV x 548..668, NEXT x
     * 692..812 — the offer detail band's x
     * geometry (step 255); the DETAIL label with
     * its counts keeps x 48..380 left of FILTER.
     * They draw only while an entry stands;
     * FILTER lit while a query stands, PREV /
     * NEXT dimmed past either end.
     */
    val detailFilterButton = PanelRect(0.3945f, 0.5469f, 0.1172f, 0.0625f)
    /** PREV — one detail page back (step 256), the band's middle button. */
    val detailPrevButton = PanelRect(0.5352f, 0.5469f, 0.1172f, 0.0625f)
    /** NEXT — one detail page forward (step 256), the band's right button. */
    val detailNextButton = PanelRect(0.6758f, 0.5469f, 0.1172f, 0.0625f)
    /** UNMUTE — centred on the composer row, the form's button rect. */
    val unmuteButton = PanelRect(0.3828f, 0.625f, 0.2344f, 0.1016f)
    /** BACK — centred under UNMUTE, the form's button rect. */
    val backButton = PanelRect(0.3828f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * The detail hit at a click's UV, or null when the click
     * lands on no hit (title, details, gaps, status line).
     * BACK wins over UNMUTE — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit,
     * never a crash.
     */
    fun hitAt(u: Float, v: Float): MuteListDetailHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (detailFilterButton.contains(u, v)) return MuteListDetailHit.DetailFilter
        if (detailPrevButton.contains(u, v)) return MuteListDetailHit.DetailPrev
        if (detailNextButton.contains(u, v)) return MuteListDetailHit.DetailNext
        if (backButton.contains(u, v)) return MuteListDetailHit.Back
        if (unmuteButton.contains(u, v)) return MuteListDetailHit.Unmute
        return null
    }
}

/**
 * Renders the mute-list view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard, the
 * capture view, the chat view, the IM view, the group view,
 * the offer view, the friend view and the inventory view, so
 * the upload swizzles R↔B for a BGRA runtime exactly like the
 * copy does. [width] / [height] must be positive (a
 * programming error throws); any size works — the layout is
 * fractional, the font scales with the height.
 *
 * LIST: one row per muted object — its display name — all
 * bright, because every row opens a detail; or the empty
 * hint when nothing is muted, so an empty set reads as
 * empty, never as a broken panel. DETAIL: the object's
 * details — NAME, ID (the full UUID, so the wearer can
 * tell two same-named objects apart), and STATUS (MUTED,
 * or MUTED — THIS VIEWER ONLY while the grid does not
 * hold the mute) — with UNMUTE teal on the composer row
 * and BACK under it. A row longer than the list area steps
 * down a size so it fits whole (step 297); a long
 * status fits whole at a stepped-down scale (step 315),
 * clipping only at the scale-1 floor.
 */
fun renderMuteListPanelPixels(
    state: MuteListPanelState,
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

    if (state.mode == MuteListPanelMode.DETAIL) {
        val row = state.row
        // Title, centred — the kind, so a resident's
        // detail never reads as an object's (M6 step 53)
        // and a group's never reads as either (M6 step 63).
        drawTextCentred(
            pixels, width, height,
            when (row?.kind) {
                MuteKind.RESIDENT -> "MUTED RESIDENT"
                MuteKind.GROUP -> "MUTED GROUP"
                else -> "MUTED OBJECT"
            },
            titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )
        if (row != null) {
            // The details: NAME, TYPE, ID, STATUS — one
            // line each in the log's area. The name is the
            // grid's own text (or the "Object <hex>" /
            // "Resident <hex>" / "Group <hex>" fallback when
            // the grid sent none); the id is the full UUID, so two
            // same-named entries stay distinct; the status
            // names a local-only mute, so a mute the grid does
            // not have never reads as held.
            val (lx, ly) = intArrayOf(
                (MuteListDetailLayout.detailArea.x * width).toInt(),
                (MuteListDetailLayout.detailArea.y * height).toInt(),
            )
            val linePitch = pxScale(14, height) * 2
            val maxChars = muteDetailMaxChars(width, height)
            val wrapped = muteDetailLines(row, maxChars)
            val matched = muteDetailFilter(wrapped, state.detailFilterQuery)
            val detailPages = muteDetailPageCount(matched)
            val clampedDetailPage = state.detailPage.coerceIn(0, detailPages - 1)
            val lines = if (
                state.detailFilterQuery.isNotBlank() && matched.isEmpty()
            ) {
                listOf("NO MATCHES")
            } else {
                muteDetailPageLines(matched, state.detailPage)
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
            val detailLabel = muteDetailLabel(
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
                (MuteListDetailLayout.detailFilterButton.x * width).toInt() - lx
            val detailLabelScale =
                centredTextScale(detailLabel, detailLabelSpanPx, height, 2)
            val detailBandY = (MuteListDetailLayout.detailFilterButton.y * height).toInt()
            val detailBandH = (MuteListDetailLayout.detailFilterButton.h * height).toInt()
            drawText(
                pixels, width, height,
                detailLabel.take(
                    centredTitleMaxChars(detailLabelSpanPx, detailLabelScale),
                ),
                detailLabelScale, lx,
                detailBandY + (detailBandH - 7 * detailLabelScale) / 2, VALUE_TEXT,
            )
            // FILTER / PREV / NEXT — the detail
            // band's buttons (step 256), drawn while
            // an entry stands: FILTER lit while a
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
                MuteListDetailLayout.detailFilterButton, "FILTER",
                lit = state.detailFilterQuery.isNotBlank(), dimmed = false,
            )
            drawDetailBandButton(
                MuteListDetailLayout.detailPrevButton, "PREV",
                lit = false, dimmed = clampedDetailPage <= 0,
            )
            drawDetailBandButton(
                MuteListDetailLayout.detailNextButton, "NEXT",
                lit = false, dimmed = clampedDetailPage >= detailPages - 1,
            )
            // UNMUTE: teal, centred on the composer row.
            val (ux, uy, uw, uh) = intArrayOf(
                (MuteListDetailLayout.unmuteButton.x * width).toInt(),
                (MuteListDetailLayout.unmuteButton.y * height).toInt(),
                (MuteListDetailLayout.unmuteButton.w * width).toInt(),
                (MuteListDetailLayout.unmuteButton.h * height).toInt(),
            )
            val unmuteHovered = state.hover?.let { MuteListDetailLayout.unmuteButton.contains(it.u, it.v) } ?: false
            fillRect(pixels, width, height, ux, uy, uw, uh, if (unmuteHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
            if (unmuteHovered) {
                drawRectOutline(pixels, width, height, ux, uy, uw, uh, pxScale(2, height), HOVER_OUTLINE)
            }
            val unmuteY = uy + (uh - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, "UNMUTE", valueScale, ux + uw / 2, unmuteY, BUTTON_TEXT)
        }
        // BACK: teal, centred under UNMUTE.
        val (bx, by, bw, bh) = intArrayOf(
            (MuteListDetailLayout.backButton.x * width).toInt(),
            (MuteListDetailLayout.backButton.y * height).toInt(),
            (MuteListDetailLayout.backButton.w * width).toInt(),
            (MuteListDetailLayout.backButton.h * height).toInt(),
        )
        val backHovered = state.hover?.let { MuteListDetailLayout.backButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (backHovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val backY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)
    } else {
        // Title, centred — the list holds objects and
        // residents both now (M6 step 53), so it is
        // "MUTED", never "MUTED OBJECTS"; the count and
        // page ride it (step 207), matches against total
        // while filtered.
        // The title fits whole (step 338): the
        // counts/page tail is unbounded, so a
        // large enough tail ran the bare title
        // off both panel edges at fixed title
        // type. It steps down via
        // panelTitleScale, clipping only at the
        // scale-1 floor; a short title draws
        // exactly as before.
        val listTitleText = muteListTitle(
            state.listedCount, state.page, state.pageCount,
            state.filterQuery, state.totalCount,
        )
        val fittedListTitleScale =
            panelTitleScale(listTitleText, width, height)
        drawTextCentred(
            pixels, width, height,
            listTitleText.take(
                panelTitleMaxChars(width, fittedListTitleScale),
            ),
            fittedListTitleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )

        // The muted entries: one row each, by name — or the
        // empty hint when nothing is muted.
        val (lx, ly, lw, lh) = intArrayOf(
            (ImPanelLayout.threadArea.x * width).toInt(),
            (ImPanelLayout.threadArea.y * height).toInt(),
            (ImPanelLayout.threadArea.w * width).toInt(),
            (ImPanelLayout.threadArea.h * height).toInt(),
        )
        val linePitch = pxScale(14, height) * 2
        if (state.rows.isEmpty()) {
            // An empty match is not an empty set (step
            // 207): "NO MATCHES" while a query stands over
            // a non-empty list, "NOTHING MUTED" only when
            // nothing is muted at all.
            drawTextCentred(
                pixels, width, height,
                if (state.filterQuery.isNotBlank() && state.totalCount > 0) "NO MATCHES"
                else "NOTHING MUTED",
                lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else {
            val shown = state.rows.take(MUTE_LIST_PANEL_VISIBLE_ROWS)
            shown.forEachIndexed { i, row ->
                val text = row.displayName
                // A long mute-list row fits whole (step
                // 297): the list holds only 77 chars at
                // line type at the default panel, while a
                // muted name runs well past that, so the
                // name's tail clipped off the end. The
                // name is the grid's own uncapped text.
                // The row steps down via centredTextScale
                // from base type 2, capped at that scale's
                // span, vertically centred in its pitch; a
                // row of 77 or fewer draws exactly as
                // before, and a longer row clips only at
                // the scale-1 floor (154 held).
                val rowScale = centredTextScale(text, lw, height, 2)
                val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
                // Every row draws bright: every row opens a
                // detail, so none of them is inert.
                drawText(
                    pixels, width, height,
                    text.take(centredTitleMaxChars(lw, rowScale)),
                    rowScale, lx, y, VALUE_TEXT,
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

        // FILTER / PREV / NEXT (step 207). FILTER draws
        // lit while a query stands — the arms' lit shape,
        // so the wearer sees the list is narrowed before
        // paging it; a tap then clears the query. PREV /
        // NEXT page the (filtered) rows and draw dimmed
        // past their end, the contents view's footer idiom.
        fun drawListButton(rect: PanelRect, label: String, lit: Boolean, dimmed: Boolean) {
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
        drawListButton(
            MuteListPanelLayout.filterButton, "FILTER",
            lit = state.filterQuery.isNotBlank(), dimmed = false,
        )
        drawListButton(MuteListPanelLayout.prevButton, "PREV", lit = false, dimmed = state.page <= 0)
        drawListButton(
            MuteListPanelLayout.nextButton, "NEXT",
            lit = false, dimmed = state.page >= state.pageCount - 1,
        )
    }

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 315): the status embeds
    // grid-supplied names (UNMUTED names
    // the muted entry), uncapped,
    // while status type holds only 85 chars at the
    // default panel, so the tail clipped. The line steps
    // down via centredTextScale from base type 2 over
    // the full panel width, capped at that scale's span,
    // vertically centred on the status row; a line of 85
    // or fewer draws exactly as before, and a longer
    // line clips only at the scale-1 floor (170 held),
    // as the teleport status already does (step 314).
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
