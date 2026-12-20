package app.linkpoint.quest.xr

/**
 * M6 parity, step 134 — the group-title picker view
 * (docs/M6-GROUP-TITLE.md).
 *
 * Pure Kotlin, no Android imports: the titles picker the
 * membership detail's TITLE button opens — our titles in
 * that group, nine rows a page, the shown one marked
 * "(TITLE)" and dim, a tap on any other setting it
 * through GroupTitleUpdate (Low 377). The picker is the
 * role picker's shape (M6 step 72): the list layout's
 * rows + PREV / BACK / NEXT footer, the same quad
 * swapchain, the same panel geometry, the same laser +
 * trigger-click pointer as the form, the keyboard, the
 * capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view and the inventory
 * view — no native change rides this step.
 *
 * The picker opens over the membership detail, and BACK
 * returns to it — the membership view stays open
 * underneath, like the roles view. A group with no list
 * yet reads "LOADING..." while the request is out; a
 * reply that landed empty reads "NO TITLES YET" — a
 * group whose titles the grid never names is empty, never
 * broken. A tap on the already-shown title sends nothing:
 * the row is dim and the mark already says it is the
 * title, the offer detail's answered-button idiom.
 *
 * FILTER (M6, step 223 — docs/M6-GROUP-TITLES-
 * FILTER.md): the band between the rows and the
 * footer was wholly free, so FILTER holds it full
 * width, narrowing the picker by the displayed
 * title text or the shown mark, lit while a query
 * stands; the query stands across setting a
 * title, so a filtered picker is worked title by
 * title.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One snapshot of the title picker, as the panel draws
 * it. [rows] is the visible slice of the group's titles,
 * by title — [titlesPageRows] paged at
 * [GROUP_TITLES_PANEL_VISIBLE_ROWS]. [groupName] is the
 * group's display name, so the title says whose titles
 * these are. [hasList] is false while the reply is still
 * on its way — the picker reads "LOADING..." then, never
 * an empty list. [page] / [pageCount] drive the PREV /
 * NEXT dimming. [hover] is the loop thread's live hover.
 * [status] is the one-line confirmation / refusal shown
 * at the bottom.
 */
data class GroupTitlePanelState(
    val groupName: String,
    val rows: List<GroupTitleRow> = emptyList(),
    val page: Int = 0,
    val pageCount: Int = 1,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    val hasList: Boolean = false,
    /**
     * The group-titles filter query standing (step
     * 223 — docs/M6-GROUP-TITLES-FILTER.md): blank
     * is no filter. Non-blank, [rows] is one page
     * of the [matchedCount] matches against the
     * [listedCount]-row listed list, FILTER draws
     * lit, the title carries matches against the
     * listed count, and an empty match reads "NO
     * MATCHES", never "NO TITLES YET".
     */
    val filterQuery: String = "",
    /** The listed list's count (step 223) — the whole picker list before filtering. */
    val listedCount: Int = rows.size,
    /** The matches' count (step 223) — [rows] is one page of them; the whole listed list unfiltered. */
    val matchedCount: Int = listedCount,
) {
    // The status can name a title and the filter
    // query is text the wearer typed: neither
    // rides a toString (M6 step 509). The rows
    // stand as a count; group name, counts,
    // pages and flags stay.
    override fun toString(): String =
        "GroupTitlePanelState(" +
            "groupName=<redacted>, " +
            "rows=<redacted:${rows.size}>, " +
            "page=$page, pageCount=$pageCount, " +
            "hover=$hover, status=<redacted>, " +
            "statusError=$statusError, " +
            "hasList=$hasList, " +
            "filterQuery=<redacted>, " +
            "listedCount=$listedCount, " +
            "matchedCount=$matchedCount)"
}

/** One hit of the title picker — a title row (by visible index) or a footer button. */
sealed interface GroupTitlePanelHit {
    /** A tap on the [index]-th visible row — sets that title. */
    data class Row(val index: Int) : GroupTitlePanelHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : GroupTitlePanelHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : GroupTitlePanelHit
    /** BACK — returns to the membership detail. */
    object Back : GroupTitlePanelHit
    /** FILTER — opens the keyboard for a query, or clears the standing one (M6, step 223). */
    object Filter : GroupTitlePanelHit
}

/**
 * The title picker's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests.
 * The panel is 1024×512 by default
 * (VrPanelGeometry.DEFAULT); the fractions are the
 * 1024×512 pixel layout (the rows at y 48..300 — the IM
 * thread list's area, nine rows at 28 px pitch — PREV /
 * BACK / NEXT at y 392..436, the form's button rect, the
 * status line at y 478), so the layout survives any panel
 * size.
 */
object GroupTitlePanelLayout {
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * FILTER — full width in the free band between the
     * rows and the footer (M6, step 223): the rows end
     * at y 0.586 and the footer sits at y 0.7656, so
     * the band at y 0.6641..0.75 sits in the gap with
     * room either side, wholly free before this step.
     * This layout's hit test is the picker's own — no
     * other panel or mode shares it — so the Filter
     * arm changes nothing outside the picker.
     */
    val filterButton = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)

    /**
     * The picker hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). The footer
     * buttons win over a row — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): GroupTitlePanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return GroupTitlePanelHit.Back
        if (prevButton.contains(u, v)) return GroupTitlePanelHit.Prev
        if (nextButton.contains(u, v)) return GroupTitlePanelHit.Next
        if (filterButton.contains(u, v)) return GroupTitlePanelHit.Filter
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        return GroupTitlePanelHit.Row(row)
    }
}

/**
 * The picker's title: whose titles these are, with the
 * page when there is more than one — so a long list never
 * reads as one page. Filtered (step 223), the count is
 * matches against the listed list — "(3/12)", even at
 * zero matches — before the page, so a filtered list
 * never reads as the whole picker; the step-134 shape
 * is kept unfiltered. The counts' longest realistic
 * form, "(255/255) (29/29)", is 18 chars after the
 * group name, inside the title's 42-character clip at
 * 1024 wide for any group name that fit before.
 */
fun groupTitlesTitle(
    groupName: String,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String {
    val base = "TITLES FOR ${groupName.uppercase()}"
    val count = if (filterQuery.isNotBlank()) " ($matchedCount/$listedCount)" else ""
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "$base$count$paging"
}

/**
 * Renders the title picker into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view, the inventory
 * view and the mute-list view, so the upload swizzles R↔B
 * for a BGRA runtime exactly like the copy does. [width]
 * / [height] must be positive (a programming error throws);
 * any size works — the layout is fractional, the font scales
 * with the height.
 *
 * One row per title — the shown one marked " (TITLE)" and
 * dim (LABEL_TEXT), because tapping it sends nothing; the
 * rest bright (VALUE_TEXT), because every one of them sets
 * the title. "LOADING..." while the reply is still on its
 * way, "NO TITLES YET" when the reply landed empty. A row
 * longer than the list area steps down a size so it fits
 * whole (step 301); a status
 * longer than the panel steps down a size so it fits
 * whole (step 269 — "TITLE SET - <title>", the shown
 * title up to 254 chars, used to clip to its centred
 * prefix and lose the title's tail, exactly what the
 * status exists to confirm).
 */
fun renderGroupTitlePanelPixels(
    state: GroupTitlePanelState,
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
    // than one, so a long list never reads as one page.
    val title = groupTitlesTitle(
        state.groupName, state.page, state.pageCount,
        state.filterQuery, state.matchedCount, state.listedCount,
    )
    // Fitted whole (step 265): a long group name plus
    // counts steps the title down instead of clipping
    // the counts off its tail.
    val fittedTitleScale = panelTitleScale(title, width, height)
    drawTextCentred(
        pixels, width, height,
        title.take(panelTitleMaxChars(width, fittedTitleScale)), fittedTitleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The titles: one row each — or "LOADING..." while the
    // reply is still on its way, "NO TITLES YET" when the
    // reply landed empty.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (!state.hasList) {
        drawTextCentred(
            pixels, width, height, "LOADING...", lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else if (state.rows.isEmpty()) {
        drawTextCentred(
            pixels, width, height,
            if (state.filterQuery.isNotBlank() && state.listedCount > 0) "NO MATCHES"
            else "NO TITLES YET",
            lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        val shown = state.rows.take(GROUP_TITLES_PANEL_VISIBLE_ROWS)
        shown.forEachIndexed { i, row ->
            val text = row.rowLine()
            // A long title row fits whole (step 301):
            // the list holds only 77 chars at line type
            // at the default panel, while a group title
            // — the grid's own uncapped text — plus the
            // shown row's " (TITLE)" mark runs well past
            // that, so the mark, the part that says
            // which title is already shown, clipped off
            // the end. The row steps down via
            // centredTextScale from base type 2, capped
            // at that scale's span, vertically centred
            // in its pitch; a row of 77 or fewer draws
            // exactly as before, and a longer row clips
            // only at the scale-1 floor (154 held).
            val rowScale = centredTextScale(text, lw, height, 2)
            val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
            drawText(
                pixels, width, height,
                text.take(centredTitleMaxChars(lw, rowScale)),
                rowScale, lx, y, if (row.selected) LABEL_TEXT else VALUE_TEXT,
            )
        }
    }

    // The footer: PREV / BACK / NEXT. A button past its
    // end draws dimmed ([BUTTON_FILL_BUSY], the offer
    // view's dimmed-button idiom); a hovered live button
    // wears the hover fill + outline.
    fun drawFooterButton(rect: PanelRect, label: String, dimmed: Boolean) {
        val (bx, by, bw, bh) = intArrayOf(
            (rect.x * width).toInt(),
            (rect.y * height).toInt(),
            (rect.w * width).toInt(),
            (rect.h * height).toInt(),
        )
        val hovered = !dimmed && state.hover?.let { rect.contains(it.u, it.v) } ?: false
        val fill = when {
            dimmed -> BUTTON_FILL_BUSY
            hovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, bx, by, bw, bh, fill)
        if (hovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val labelY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, label, valueScale, bx + bw / 2, labelY, BUTTON_TEXT)
    }
    drawFooterButton(GroupTitlePanelLayout.prevButton, "PREV", state.page <= 0)
    drawFooterButton(GroupTitlePanelLayout.backButton, "BACK", false)
    drawFooterButton(GroupTitlePanelLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)

    // FILTER (M6, step 223): full width in the free
    // band, lit while a query stands, so the wearer
    // sees it without reading the status line; a
    // hovered button wears the hover fill + outline.
    val (fx, fy, fw, fh) = intArrayOf(
        (GroupTitlePanelLayout.filterButton.x * width).toInt(),
        (GroupTitlePanelLayout.filterButton.y * height).toInt(),
        (GroupTitlePanelLayout.filterButton.w * width).toInt(),
        (GroupTitlePanelLayout.filterButton.h * height).toInt(),
    )
    val filterHovered = state.hover?.let { GroupTitlePanelLayout.filterButton.contains(it.u, it.v) } ?: false
    fillRect(
        pixels, width, height, fx, fy, fw, fh,
        if (state.filterQuery.isNotBlank() || filterHovered) BUTTON_FILL_HOVER else BUTTON_FILL,
    )
    if (filterHovered) {
        drawRectOutline(pixels, width, height, fx, fy, fw, fh, pxScale(2, height), HOVER_OUTLINE)
    }
    val filterY = fy + (fh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "FILTER", valueScale, fx + fw / 2, filterY, BUTTON_TEXT)

    // The status line, centred at the bottom — red when it is an error.
    // A long status steps down a size so it fits whole
    // (step 269): "TITLE SET - <title>" carries the shown
    // title, up to 254 chars, far past the 85 chars status
    // type holds at the default panel, and clipping to the
    // centred prefix lost the title's tail. There is no
    // free row under the status to wrap onto, so the
    // smaller glyphs centre vertically in the old line
    // height; a short status draws exactly as before. A
    // status longer than even scale 1 holds (170 at the
    // default panel) still clips to its prefix at the draw.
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
