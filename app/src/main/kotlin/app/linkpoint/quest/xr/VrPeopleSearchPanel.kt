package app.linkpoint.quest.xr

import java.util.UUID
import kotlin.math.max

/**
 * M6 parity, step 135 — the people directory search view
 * (docs/M6-PEOPLE-SEARCH.md).
 *
 * Pure Kotlin, no Android imports: the search view the
 * friends list's SEARCH button opens — a sub-view of the
 * friends list (the friends list stays open underneath,
 * like the membership list under the group search). The
 * view shows the grid's answer to a people-directory
 * search (DirFindQuery, Low 31, flags PEOPLE = 1): one row
 * per result — the resident's name with its online state —
 * paged at nine rows, the list layout's nine, with PREV /
 * BACK / NEXT in the footer band, the friends list's
 * footer shape. A row tap opens that resident's profile
 * (step 46); a row for a friend reads " (FRIEND)" and
 * still opens it.
 *
 * The panel is the same quad swapchain, the same panel
 * geometry, the same laser + trigger-click pointer as the
 * form, the keyboard, the capture view, the chat view, the
 * IM view, the group view, the offer view, the friend view,
 * the inventory view and the group search view — no native
 * change rides this step.
 *
 * Honesty rules: the list is the grid's last answer, read
 * each frame — a reply landing while the view is open
 * replaces the rows at once, and a row whose resident left
 * the answer falls back to nothing, never a dead profile.
 * The empty states are the search's own: "SEARCHING..."
 * while the reply is out, "NO PEOPLE FOUND" when the grid
 * answered with none. The list filters locally (step
 * 237 — docs/M6-PEOPLE-SEARCH-FILTER.md): FILTER takes the free
 * band between the rows and the footer, narrows the
 * grid's answer by the displayed row, and never re-asks
 * the grid.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many search results one page of the list shows — the list layout's nine rows. */
const val PEOPLE_SEARCH_PANEL_VISIBLE_ROWS: Int = 9

/** One search-result row, as the panel draws it: the resident id, its name, its online state, and the mark the row stands in. */
data class PeopleSearchRow(
    val id: UUID,
    val displayName: String,
    val online: Boolean = false,
    /** True when the resident is already on the friends list — the row reads " (FRIEND)" and still opens the profile. */
    val isFriend: Boolean = false,
) {
    // The name beside the friend flag is
    // the wearer's standing with that
    // resident: it never rides a toString
    // (M6 step 510). Id and flags stay.
    override fun toString(): String =
        "PeopleSearchRow(id=$id, " +
            "displayName=<redacted>, " +
            "online=$online, isFriend=$isFriend)"
}

/** One snapshot of the people-search view, as the panel draws it. */
data class PeopleSearchPanelState(
    val rows: List<PeopleSearchRow> = emptyList(),
    val page: Int = 0,
    val pageCount: Int = 1,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /** True while the grid's answer to the search is out — the rows area reads "SEARCHING...". */
    val searching: Boolean = false,
    /** The standing filter query (step 237) — blank is no filter; lit FILTER while it stands. */
    val filterQuery: String = "",
    /** How many results the filter matched (step 237) — the title's count numerator. */
    val matchedCount: Int = 0,
    /** How many results the grid answered (step 237) — the title's count denominator. */
    val listedCount: Int = 0,
) {
    // The status and typed filter query
    // never ride a toString (M6 step
    // 510); rows stand as a count.
    override fun toString(): String =
        "PeopleSearchPanelState(" +
            "rows=<redacted:${rows.size}>, " +
            "page=$page, pageCount=$pageCount, " +
            "hover=$hover, status=<redacted>, " +
            "statusError=$statusError, " +
            "searching=$searching, " +
            "filterQuery=<redacted>, " +
            "matchedCount=$matchedCount, " +
            "listedCount=$listedCount)"
}

/** One hit of the people-search list — a result row (by visible index) or a footer button. */
sealed interface PeopleSearchPanelHit {
    /** A tap on the [index]-th visible row — opens that resident's profile. */
    data class Row(val index: Int) : PeopleSearchPanelHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : PeopleSearchPanelHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : PeopleSearchPanelHit
    /** BACK — returns to the friends list. */
    object Back : PeopleSearchPanelHit
    /** FILTER — keyboard for a row-text query, or clear the standing one (step 237). */
    object Filter : PeopleSearchPanelHit
}

/**
 * The people-search list's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests.
 * The panel is 1024×512 by default (VrPanelGeometry.DEFAULT);
 * the fractions are the 1024×512 pixel layout (the rows at y
 * 48..300 — the IM thread list's area, nine rows at 28 px
 * pitch — PREV / BACK / NEXT at y 392..436, the form's
 * button rect, the status line at y 478), so the layout
 * survives any panel size.
 */
object PeopleSearchPanelLayout {
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * FILTER — the list's filter (step 237), full width
     * in the free band between the rows (ending y 300)
     * and the footer (starting y 392): nothing else
     * draws there while the list shows.
     */
    val filterButton = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)

    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). The footer
     * buttons win over a row — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): PeopleSearchPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (filterButton.contains(u, v)) return PeopleSearchPanelHit.Filter
        if (backButton.contains(u, v)) return PeopleSearchPanelHit.Back
        if (prevButton.contains(u, v)) return PeopleSearchPanelHit.Prev
        if (nextButton.contains(u, v)) return PeopleSearchPanelHit.Next
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        return PeopleSearchPanelHit.Row(row)
    }
}

/**
 * Renders the people-search view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view, the inventory view
 * and the group search view, so the upload swizzles R↔B for
 * a BGRA runtime exactly like the copy does. [width] /
 * [height] must be positive (a programming error throws);
 * any size works — the layout is fractional, the font scales
 * with the height.
 *
 * One row per result — its name with its online state,
 * bright while online, dim while offline (the friends
 * list's idiom: the eye finds who is reachable first, and
 * the text names the state either way, so brightness is
 * never the only signal) — or the empty hint when the grid
 * answered with none ("NO PEOPLE FOUND"), or "SEARCHING..."
 * while the reply is out. The title carries the page
 * ("SEARCH PEOPLE (2/3)") when there is more than one. A
 * row longer than the list area steps down a size so it
 * fits whole; a long status does the same (step 334).
 */
fun renderPeopleSearchPanelPixels(
    state: PeopleSearchPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred — with the page when there is more
    // than one, because the status line belongs to the
    // profile result, not the paging.
    val title = peopleSearchTitle(
        state.page, state.pageCount,
        state.filterQuery, state.matchedCount, state.listedCount,
    )
    // Step 336: a long title steps down a size so
    // its counts / page tail fits whole; a short
    // title draws exactly as before.
    val fittedTitleScale = panelTitleScale(title, width, height)
    drawTextCentred(
        pixels, width, height,
        title.take(panelTitleMaxChars(width, fittedTitleScale)),
        fittedTitleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The results: one row each, by the grid's order — or
    // the empty hint when the grid answered with none, or
    // "SEARCHING..." while the reply is out.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.searching) {
        drawTextCentred(
            pixels, width, height, "SEARCHING...", lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else if (state.rows.isEmpty()) {
        // An empty match reads NO MATCHES (step
        // 237), never the grid's NO PEOPLE FOUND:
        // the grid answered, the filter narrowed
        // it to nothing.
        val empty = if (state.filterQuery.isNotBlank() && state.listedCount > 0) {
            "NO MATCHES"
        } else {
            "NO PEOPLE FOUND"
        }
        drawTextCentred(
            pixels, width, height, empty, lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        val shown = state.rows.take(PEOPLE_SEARCH_PANEL_VISIBLE_ROWS)
        shown.forEachIndexed { i, row ->
            val text = peopleSearchRowText(
                row.displayName, row.online, row.isFriend,
            )
            // A long people-search row fits whole (step
            // 295): the list holds only 77 chars at line
            // type at the default panel, while a 70-char
            // name + " (offline)" + " (FRIEND)" runs to
            // 89, so the name tail and the marks clipped
            // off the end. The name is the grid's own
            // uncapped text. The row steps down via
            // centredTextScale from base type 2, capped
            // at that scale's span, vertically centred in
            // its pitch; a row of 77 or fewer draws
            // exactly as before, and a longer row clips
            // only at the scale-1 floor (154 held).
            val rowScale = centredTextScale(text, lw, height, 2)
            val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
            // An online row draws bright, an offline row dim:
            // the eye finds the reachable first, and the text
            // names the state either way. A friend row draws
            // by its online state, not dimmed — it is not
            // inert, it opens the profile like any row.
            val colour = if (row.online) VALUE_TEXT else LABEL_TEXT
            drawText(
                pixels, width, height,
                text.take(centredTitleMaxChars(lw, rowScale)),
                rowScale, lx, y, colour,
            )
        }
    }

    // The footer: PREV / BACK / NEXT. A button past its
    // end draws dimmed ([BUTTON_FILL_BUSY], the offer
    // view's dimmed-button idiom); a hovered live button
    // wears the hover fill + outline.
    fun drawFooterButton(rect: PanelRect, label: String, dimmed: Boolean, lit: Boolean = false) {
        val (bx, by, bw, bh) = intArrayOf(
            (rect.x * width).toInt(),
            (rect.y * height).toInt(),
            (rect.w * width).toInt(),
            (rect.h * height).toInt(),
        )
        val hovered = !dimmed && state.hover?.let { rect.contains(it.u, it.v) } ?: false
        val fill = when {
            dimmed -> BUTTON_FILL_BUSY
            hovered || lit -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, bx, by, bw, bh, fill)
        if (hovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val labelY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, label, valueScale, bx + bw / 2, labelY, BUTTON_TEXT)
    }
    // FILTER in the free band (step 237), lit
    // while a query stands — the hover fill held
    // on, the other filters' idiom.
    drawFooterButton(
        PeopleSearchPanelLayout.filterButton, "FILTER", false,
        lit = state.filterQuery.isNotBlank(),
    )
    drawFooterButton(PeopleSearchPanelLayout.prevButton, "PREV", state.page <= 0)
    drawFooterButton(PeopleSearchPanelLayout.backButton, "BACK", false)
    drawFooterButton(PeopleSearchPanelLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 334): these were the last
    // seven panels still clipping the status to its
    // 85-char prefix at the default panel, while every
    // other panel's status steps down (steps 311-325);
    // a status naming grid text (the pay line names the
    // object, the people filter names the query) lost
    // its tail. The line steps down via
    // centredTextScale from base type 2 over the full
    // panel width, capped at that scale's span,
    // vertically centred on the status row; a line of
    // 85 or fewer draws exactly as before, and a longer
    // line clips only at the scale-1 floor (170 held).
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
