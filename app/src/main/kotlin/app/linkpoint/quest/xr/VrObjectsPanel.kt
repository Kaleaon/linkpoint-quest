package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 141 — the objects list view from VR
 * (docs/M6-OBJECTS.md).
 *
 * Pure Kotlin, no Android imports: the radar view's
 * OBJECTS button opens this list — the same quad panel,
 * the same nine-row list layout, the same laser +
 * trigger-click pointer as the landmark picker — and the
 * wearer picks an object: tapping a row opens the
 * inspector for it through the activity's
 * `openObjectInspect` (the row's full id — the touch
 * path's open, same id). BACK closes it back to the
 * radar view without inspecting anything. SEARCH opens
 * the Area Search form over the list (M6 step 143,
 * docs/M6-AREA-SEARCH.md) — the name / owner /
 * description filters over this same snapshot, joined to
 * the properties store.
 *
 * The list is the live snapshot, re-read every frame —
 * an object rezzing or leaving moves the rows the frame
 * the feed says so, and a page that empties under the
 * wearer clamps (the activity clamps the page on every
 * render, so a stale page never reads past the list).
 * A row with no full id yet draws dim (LABEL_TEXT, the
 * unresolved resident's idiom) and its tap refuses
 * "NO OBJECT ID" on the status line instead of opening
 * an inspector for an id the shell does not have.
 * The counts line rides the band between the rows
 * and the footer (the landmark picker's NEW LANDMARK
 * band) — the flat screen's header, centred, so the
 * wearer reads how much world is around them without
 * opening a view for it.
 *
 * FILTER (M6, step 221 — docs/M6-OBJECTS-FILTER.md):
 * the band was not free (the counts header held it
 * full width, SEARCH holds the title row's right and
 * PREV / BACK / NEXT hold the footer), so the band
 * splits — FILTER the left third, the counts header
 * narrowed into the right two-thirds — narrowing the
 * list by kind, hover text, shown distance or the
 * HIDDEN mark, lit while a query stands; the query
 * stands across an inspector and an Area Search
 * visit, so a filtered list is worked object by
 * object.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One snapshot of the objects view, as the panel draws
 * it. [rows] is the visible page's slice
 * ([objectsPageRows]); [page] / [pageCount] drive the
 * PREV / NEXT dimming; [header] is the flat screen's
 * counts line; [hover] is the loop thread's live hover;
 * [status] is the one-line confirmation / refusal shown
 * at the bottom.
 */
data class ObjectsPanelState(
    val rows: List<ObjectRow> = emptyList(),
    val page: Int = 0,
    val pageCount: Int = 1,
    val header: String = "",
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /**
     * The objects filter query standing (step 221 —
     * docs/M6-OBJECTS-FILTER.md): blank is no filter.
     * Non-blank, [rows] is one page of the
     * [matchedCount] matches against the
     * [listedCount]-row listed list, FILTER draws
     * lit, the title carries matches against the
     * listed count, and an empty match reads "NO
     * MATCHES", never "NO OBJECTS YET".
     */
    val filterQuery: String = "",
    /** The listed rows' count (step 221) — the whole list the filter narrows; [rows] is one page of the matches. */
    val listedCount: Int = rows.size,
    /** The matches' count (step 221) — [rows] is one page of them; the whole listed list unfiltered. */
    val matchedCount: Int = listedCount,
) {
    // The object rows, header, status and filter query never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "ObjectsPanelState(" +
            "rows=<redacted:${rows.size}>, page=$page, " +
            "pageCount=$pageCount, header=<redacted>, " +
            "hover=$hover, status=<redacted>, " +
            "statusError=$statusError, " +
            "filterQuery=<redacted>, " +
            "listedCount=$listedCount, " +
            "matchedCount=$matchedCount)"
}

/** One hit of the objects view — an object row (by visible index), SEARCH, or a footer button. */
sealed interface ObjectsPanelHit {
    /** A tap on the [index]-th visible object row — opens that object's inspector. */
    data class ObjectRow(val index: Int) : ObjectsPanelHit
    /** SEARCH — opens the Area Search form over the list (M6 step 143). */
    object Search : ObjectsPanelHit
    /** FILTER — opens the keyboard for a query, or clears the standing one (M6, step 221). */
    object Filter : ObjectsPanelHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : ObjectsPanelHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : ObjectsPanelHit
    /** BACK — closes the list back to the radar view. */
    object Back : ObjectsPanelHit
}

/**
 * The view's hit test — the landmark picker's layout,
 * shared by design: the same 1024×512 panel, the same
 * nine rows at 28 px pitch, the same BACK rect, so the
 * lists can never drift. PREV and NEXT flank BACK in
 * the same footer band. A row past the listed rows is no
 * hit — the click lands on empty list space, never on an
 * object who is not there. A non-finite UV is no hit,
 * never a crash.
 */
object ObjectsPanelLayout {
    /**
     * SEARCH — top-right in the title row, the membership
     * list's SEARCH geometry (M6 step 117: 192×32 px at x
     * 784..976, y 16..48): the footer is full (PREV / BACK /
     * NEXT), so the search lives where the friends list's
     * SEARCH lives — beside the centred title, never over it
     * (the title, "OBJECTS", ends well left of it) — and the
     * hit test checks it before the rows, which start below
     * the title row.
     */
    val searchButton = PanelRect(0.7656f, 0.0312f, 0.1875f, 0.0625f)
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)

    /** The counts line's band — the landmark picker's NEW LANDMARK band, between the rows and the footer. The Area Search results' query line shares it full width (step 143); the objects list's own counts line narrows into [countsBand] beside FILTER (step 221), so the search's line never moves. */
    val headerBand = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)

    /**
     * FILTER — left third of the band between the rows
     * and the footer (M6, step 221): the band was not
     * free (the counts header held it full width since
     * step 141, SEARCH holds the title row's right and
     * PREV / BACK / NEXT hold the footer), so the band
     * splits at its own y 340..384 — FILTER the left
     * third (the friend list's FILTER width), the
     * counts header narrowed into the right
     * two-thirds ([countsBand]), neither broken: the
     * header is long text and keeps the wider share.
     */
    val filterButton = PanelRect(0.0469f, 0.6641f, 0.2812f, 0.0859f)
    /** The counts header narrowed beside FILTER (step 221) — the right two-thirds of the band, centred text clipped to this width. */
    val countsBand = PanelRect(0.3438f, 0.6641f, 0.6093f, 0.0859f)

    fun hitAt(u: Float, v: Float, rowCount: Int): ObjectsPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (searchButton.contains(u, v)) return ObjectsPanelHit.Search
        if (backButton.contains(u, v)) return ObjectsPanelHit.Back
        if (prevButton.contains(u, v)) return ObjectsPanelHit.Prev
        if (nextButton.contains(u, v)) return ObjectsPanelHit.Next
        if (filterButton.contains(u, v)) return ObjectsPanelHit.Filter
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        if (row >= minOf(rowCount, OBJECTS_LIST_ROWS)) return null
        return ObjectsPanelHit.ObjectRow(row)
    }
}

/**
 * The objects list's title (step 221): "OBJECTS",
 * with the page when there is more than one — the
 * step-141 shape unfiltered. Filtered, the count is
 * matches against the listed list — "OBJECTS
 * (3/20)", even at zero matches — with the page
 * after it when there is more than one. The longest
 * form, "OBJECTS (300/300) (34/34)", is 25 chars,
 * inside the 42-char title clip at 1024 wide.
 */
fun objectsTitle(
    listedCount: Int,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = listedCount,
): String {
    val count = if (filterQuery.isNotBlank()) " ($matchedCount/$listedCount)" else ""
    val pagePart = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "OBJECTS$count$pagePart"
}

/**
 * Renders the objects view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view, the inventory
 * view, the point picker and the landmark picker, so the
 * upload swizzles R↔B for a BGRA runtime exactly like the
 * copy does. [width] / [height] must be positive (a
 * programming error throws); any size works — the layout
 * is fractional, the font scales with the height.
 *
 * One row per object — the kind + local id + hover text +
 * distance, bright when the row opens an inspector, dim
 * while its full id has not arrived yet. An empty list
 * reads "NO OBJECTS YET" — the snapshot is empty, not
 * the view broken. The footer carries PREV / BACK /
 * NEXT: PREV draws dimmed on the first page and NEXT on
 * the last, so a button that does nothing says so before
 * it is tapped. A long row fits whole at a stepped-down
 * scale (step 282), clipping only at the scale-1 floor;
 * a status longer than the panel clips to its centred
 * prefix.
 */
fun renderObjectsPanelPixels(
    state: ObjectsPanelState,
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

    // Title, centred — "OBJECTS", with the page when there
    // is more than one, fitted to the panel (step 336),
    // so a long title never draws off the panel's edge.
    val title = objectsTitle(
        state.listedCount, state.page, state.pageCount,
        state.filterQuery, state.matchedCount,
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

    // The object rows: one row each, bright when the row
    // opens an inspector, dim while its full id has not
    // arrived yet — and dim while this session derendered
    // it (M6 step 150: a hidden row still opens the
    // inspector, whose HIDE button reads SHOW then, so the
    // dimming names the state, never a dead row — the
    // "(HIDDEN)" suffix on the line carries the reason).
    // The hovered row wears the outline, the way the
    // radar's rows do. An empty list reads "NO OBJECTS
    // YET": the snapshot is empty, not the view broken — a
    // region with nothing rezzed in it is a real place.
    val (lx, ly, lw, _) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.rows.isEmpty()) {
        drawText(
            pixels, width, height,
            if (state.filterQuery.isNotBlank() && state.listedCount > 0) "NO MATCHES"
            else "NO OBJECTS YET",
            lineScale,
            lx, ly + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        state.rows.take(OBJECTS_LIST_ROWS).forEachIndexed { i, row ->
            // A long row fits whole (step 282): the list
            // holds only 77 chars at line type at the
            // default panel, while "Mesh #1234" + a
            // 60-char hover text in quotes + " - 12 m"
            // + " (HIDDEN)" runs to 89, so the distance
            // and the HIDDEN mark clipped off the end —
            // the two facts that say how far the object
            // is and whether this session hid it. Hover
            // text is grid-supplied and uncapped. The
            // row steps down via centredTextScale from
            // base type 2, capped at that scale's span,
            // vertically centred in its pitch; a row of
            // 77 or fewer draws exactly as before, and
            // a longer row clips only at the scale-1
            // floor (154 held).
            val text = objectRowText(row)
            val rowScale = centredTextScale(text, lw, height, 2)
            val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
            val rowRect = PanelRect(
                ImPanelLayout.threadArea.x,
                ImPanelLayout.threadArea.y + i * (ImPanelLayout.threadArea.h / OBJECTS_LIST_ROWS),
                ImPanelLayout.threadArea.w,
                ImPanelLayout.threadArea.h / OBJECTS_LIST_ROWS,
            )
            val hovered = state.hover?.let { rowRect.contains(it.u, it.v) } ?: false
            if (hovered) {
                val (rx, ry, rw, rh) = intArrayOf(
                    (rowRect.x * width).toInt(),
                    (rowRect.y * height).toInt(),
                    (rowRect.w * width).toInt(),
                    (rowRect.h * height).toInt(),
                )
                drawRectOutline(pixels, width, height, rx, ry, rw, rh, pxScale(2, height), HOVER_OUTLINE)
            }
            drawText(
                pixels, width, height,
                text.take(centredTitleMaxChars(lw, rowScale)),
                rowScale, lx, y, if (row.inspectable && !row.hidden) VALUE_TEXT else LABEL_TEXT,
            )
        }
    }

    // The counts line: centred in the right two-thirds
    // of the band between the rows and the footer
    // (narrowed beside FILTER, step 221, so it never
    // draws over the button) — the flat screen's header,
    // so the wearer reads how much world is around them.
    // It fits whole (step 320): the five counts run past
    // the band's 52 chars at line type at the default
    // panel even at single digits, so the mesh / sculpt
    // tail clipped. The line steps down via
    // centredTextScale from base type 2 over the band
    // width, capped at that scale's span, vertically
    // centred in the band; a line of 52 or fewer draws
    // exactly as before, and a longer line clips only
    // at the scale-1 floor (104 held), as the status
    // line below already does.
    if (state.header.isNotEmpty()) {
        val (hx, hy, hw, hh) = intArrayOf(
            (ObjectsPanelLayout.countsBand.x * width).toInt(),
            (ObjectsPanelLayout.countsBand.y * height).toInt(),
            (ObjectsPanelLayout.countsBand.w * width).toInt(),
            (ObjectsPanelLayout.countsBand.h * height).toInt(),
        )
        val header = state.header.uppercase()
        val fittedScale = centredTextScale(header, hw, height, 2)
        drawTextCentred(
            pixels, width, height,
            header.take(centredTitleMaxChars(hw, fittedScale)), fittedScale,
            hx + hw / 2, hy + (hh - 7 * fittedScale) / 2, LABEL_TEXT,
        )
    }

    // The footer: PREV / BACK / NEXT. A button past its end
    // draws dimmed ([BUTTON_FILL_BUSY], the offer view's
    // dimmed-button idiom); a hovered live button wears the
    // hover fill + outline.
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
            lit || hovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, bx, by, bw, bh, fill)
        if (hovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val labelY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, label, valueScale, bx + bw / 2, labelY, BUTTON_TEXT)
    }
    drawFooterButton(ObjectsPanelLayout.prevButton, "PREV", state.page <= 0)
    drawFooterButton(ObjectsPanelLayout.backButton, "BACK", false)
    drawFooterButton(ObjectsPanelLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)
    // SEARCH: teal, top-right in the title row — the
    // friends-list SEARCH geometry (M6 step 143); the footer
    // helper draws it, the title row only places it.
    drawFooterButton(ObjectsPanelLayout.searchButton, "SEARCH", false)
    // FILTER (M6, step 221): left third of the band
    // beside the narrowed counts header, lit while a
    // query stands, so the wearer sees the narrow
    // without reading the status line.
    drawFooterButton(
        ObjectsPanelLayout.filterButton, "FILTER", false,
        lit = state.filterQuery.isNotBlank(),
    )

    // The status line, centred at the bottom — red
    // when it is an error. It fits whole (step 322):
    // the filter status quotes the typed query (up to 63 chars) with the matched / listed counts,
    // while status type holds only 85 chars at the
    // default panel, so a long query's counts tail
    // clipped. The line steps down via
    // centredTextScale from base type 2 over the full
    // panel width, capped at that scale's span,
    // vertically centred on the status row; a line of
    // 85 or fewer draws exactly as before, and a
    // longer line clips only at the scale-1 floor
    // (170 held), as the transactions status already
    // does (step 321).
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
