package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 143 — the Area Search views from VR
 * (docs/M6-AREA-SEARCH.md).
 *
 * Pure Kotlin, no Android imports: the search form (three
 * typed filters — NAME / OWNER / DESCRIPTION — the
 * teleport form's field shape, one full-width box each with
 * its label above it) and the results list (the objects
 * list's layout, nine rows a page, PREV / BACK / NEXT, the
 * query line in the header band). The form lives over the
 * objects list — SEARCH opens it from the list's SEARCH
 * button (top-right in the title row, the friends-list
 * SEARCH geometry) — and the results live over the form:
 * BACK from the results returns to the form with the
 * drafts standing (the landmark picker's BACK idiom), BACK
 * from the form returns to the objects list.
 *
 * The results are the live snapshot joined to the
 * properties store, re-read every frame — a reply landing
 * while the view is open adds its rows the frame it lands,
 * and a page that empties under the wearer clamps (the
 * activity clamps the page on every render, so a stale page
 * never reads past the list). A row tap opens the inspector
 * for that hit's full id (the objects row's tap, same id) —
 * every hit carries one, so no result row ever refuses "NO
 * OBJECT ID". The empty states are the search's own:
 * "SEARCHING..." while the properties the SEARCH tap asked
 * for are still in flight, "NO OBJECTS FOUND" when the
 * search ran and nothing matched.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Which search-form field the VR keyboard is typing. */
enum class AreaSearchField {
    NAME,
    OWNER,
    DESCRIPTION,
}

/** One hit of the area-search views — a form field, SEARCH, BACK, a footer button, or a result row. */
sealed interface AreaSearchPanelHit {
    /** A tap on the NAME box — opens the keyboard on AREA_SEARCH_NAME. */
    object NameField : AreaSearchPanelHit
    /** A tap on the OWNER box — opens the keyboard on AREA_SEARCH_OWNER. */
    object OwnerField : AreaSearchPanelHit
    /** A tap on the DESCRIPTION box — opens the keyboard on AREA_SEARCH_DESCRIPTION. */
    object DescriptionField : AreaSearchPanelHit
    /** SEARCH — runs the search over the live snapshot + properties store. */
    object Search : AreaSearchPanelHit
    /** SCOPE — cycles the search's scope: ROOTS → PRIMS → ALL (the base's rootOnly / includeAttachments flags). */
    object Scope : AreaSearchPanelHit
    /** BACK — from the results back to the form, from the form back to the objects list. */
    object Back : AreaSearchPanelHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : AreaSearchPanelHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : AreaSearchPanelHit
    /** A tap on the [index]-th visible result row — opens that hit's inspector. */
    data class ResultRow(val index: Int) : AreaSearchPanelHit
    /** FILTER — opens the keyboard for a query, or clears the standing one (M6, step 242). */
    object Filter : AreaSearchPanelHit
}

/**
 * The views' layout — the teleport form's field pitch for
 * the form (three full-width boxes, labels above them,
 * SEARCH + BACK halving the action row, SCOPE full width in
 * the free band below it), the objects
 * list's footer + header band for the results (the list
 * layout, shared by design, so the two lists can never
 * drift). A field tap never lands on a button: the form's
 * boxes end at y 0.5391, the action row starts at y
 * 0.5938, the SCOPE button sits at y 0.75..0.8516 clear of
 * both the action row and the status line, and the results'
 * rows end where the header band starts.
 */
object AreaSearchPanelLayout {
    /** The NAME box — full width, the teleport region box. */
    val nameBox = PanelRect(0.0469f, 0.125f, 0.9062f, 0.1016f)
    /** The OWNER box — full width, the teleport coordinates row's y. */
    val ownerBox = PanelRect(0.0469f, 0.2812f, 0.9062f, 0.1016f)
    /** The DESCRIPTION box — full width, one pitch below OWNER. */
    val descriptionBox = PanelRect(0.0469f, 0.4375f, 0.9062f, 0.1016f)
    /** SEARCH — the left half of the form's action row. */
    val searchButton = PanelRect(0.0469f, 0.5938f, 0.4375f, 0.1016f)
    /** BACK — the right half of the form's action row. */
    val formBackButton = PanelRect(0.5157f, 0.5938f, 0.4375f, 0.1016f)
    /**
     * SCOPE — full width in the free band below the action
     * row (the step-61 COMPOSE geometry): the action row
     * ends at y 0.6954 and the status line sits at y 0.935,
     * so the band between them holds one full-width row
     * without touching either.
     */
    val scopeButton = PanelRect(0.0469f, 0.75f, 0.9062f, 0.1016f)

    /** PREV — the objects list's, left of BACK in the footer band. */
    val prevButton = ObjectsPanelLayout.prevButton
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ObjectsPanelLayout.backButton
    /** NEXT — the objects list's, right of BACK in the footer band. */
    val nextButton = ObjectsPanelLayout.nextButton
    /** The query line's band — the objects list's header band, between the rows and the footer. */
    val headerBand = ObjectsPanelLayout.headerBand
    /**
     * FILTER — the objects list's own filter geometry
     * (step 221), reused directly (step 242): left
     * third of the header band, the query line
     * narrowed into the right two-thirds
     * ([countsBand]), so the two lists' bands can
     * never drift.
     */
    val filterButton = ObjectsPanelLayout.filterButton
    /** The query line narrowed beside FILTER (step 242) — the objects list's counts band, centred text clipped to this width. */
    val countsBand = ObjectsPanelLayout.countsBand

    /** The form hit at a click's UV, or null when the click lands on no field or button. */
    fun formHitAt(u: Float, v: Float): AreaSearchPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (nameBox.contains(u, v)) return AreaSearchPanelHit.NameField
        if (ownerBox.contains(u, v)) return AreaSearchPanelHit.OwnerField
        if (descriptionBox.contains(u, v)) return AreaSearchPanelHit.DescriptionField
        if (searchButton.contains(u, v)) return AreaSearchPanelHit.Search
        if (formBackButton.contains(u, v)) return AreaSearchPanelHit.Back
        if (scopeButton.contains(u, v)) return AreaSearchPanelHit.Scope
        return null
    }

    /** The results hit at a click's UV, or null when the click lands on no row or button. */
    fun resultsHitAt(u: Float, v: Float, rowCount: Int): AreaSearchPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return AreaSearchPanelHit.Back
        if (prevButton.contains(u, v)) return AreaSearchPanelHit.Prev
        if (nextButton.contains(u, v)) return AreaSearchPanelHit.Next
        if (filterButton.contains(u, v)) return AreaSearchPanelHit.Filter
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        if (row >= minOf(rowCount, OBJECTS_LIST_ROWS)) return null
        return AreaSearchPanelHit.ResultRow(row)
    }
}

/**
 * One snapshot of the search form, as the panel draws it.
 * The three drafts with their carets ride here (the
 * teleport form's shape); [focused] is the field whose
 * box wears the hover outline, if any. The live activity
 * leaves it null — the keyboard panel replaces the form
 * while a field is being typed, so the form never shows
 * a focus of its own (the teleport form's rule); the
 * outline stays as a renderer capability, covered by the
 * harness.
 */
data class AreaSearchFormState(
    val name: String = "",
    val nameCursor: Int = 0,
    val owner: String = "",
    val ownerCursor: Int = 0,
    val description: String = "",
    val descriptionCursor: Int = 0,
    val focused: AreaSearchField? = null,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /** The search's scope — the SCOPE button's state, ROOTS until the wearer taps it. */
    val scope: AreaSearchScope = AreaSearchScope.ROOTS,
) {
    // The typed fields and status never
    // ride a toString (M6 step 510);
    // cursors, focus and scope stay.
    override fun toString(): String =
        "AreaSearchFormState(name=<redacted>, " +
            "nameCursor=$nameCursor, " +
            "owner=<redacted>, " +
            "ownerCursor=$ownerCursor, " +
            "description=<redacted>, " +
            "descriptionCursor=$descriptionCursor, " +
            "focused=$focused, hover=$hover, " +
            "status=<redacted>, " +
            "statusError=$statusError, scope=$scope)"
}

/**
 * One snapshot of the search results, as the panel draws
 * them. [rows] is the visible page's slice
 * ([areaSearchPageRows]); [page] / [pageCount] drive the
 * PREV / NEXT dimming; [header] is the query line
 * ([areaSearchHeaderLine]); [searching] reads "SEARCHING..."
 * in the rows area while the properties are still in
 * flight; [status] is the one-line confirmation / refusal
 * shown at the bottom.
 */
data class AreaSearchResultsState(
    val rows: List<AreaSearchHit> = emptyList(),
    val page: Int = 0,
    val pageCount: Int = 1,
    val header: String = "",
    val searching: Boolean = false,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /**
     * The results filter query standing (step 242 —
     * docs/M6-AREA-SEARCH-FILTER.md): blank is no
     * filter. Non-blank, [rows] is one page of the
     * [matchedCount] matches against the
     * [totalCount]-hit result, FILTER draws lit,
     * the title carries matches against the total,
     * and an empty match reads "NO MATCHES" (once
     * the search is no longer in flight), never
     * "NO OBJECTS FOUND".
     */
    val filterQuery: String = "",
    /** The result's hit count (step 242) — the whole result the filter narrows; [rows] is one page of the matches. */
    val totalCount: Int = rows.size,
    /** The matches' count (step 242) — [rows] is one page of them; the whole result unfiltered. */
    val matchedCount: Int = totalCount,
) {
    // The header, status and typed filter
    // query never ride a toString (M6
    // step 510); rows stand as a count.
    override fun toString(): String =
        "AreaSearchResultsState(" +
            "rows=<redacted:${rows.size}>, " +
            "page=$page, pageCount=$pageCount, " +
            "header=<redacted>, " +
            "searching=$searching, hover=$hover, " +
            "status=<redacted>, " +
            "statusError=$statusError, " +
            "filterQuery=<redacted>, " +
            "totalCount=$totalCount, " +
            "matchedCount=$matchedCount)"
}

/**
 * The results title (step 242): "AREA SEARCH", with
 * the page when there is more than one — the
 * step-143 shape unfiltered. Filtered, the count
 * is matches against the whole result — "AREA
 * SEARCH (3/20)", even at zero matches — with the
 * page after it when there is more than one. The
 * longest form, "AREA SEARCH (300/300) (34/34)",
 * is 29 chars, inside the 42-char title clip at
 * 1024 wide.
 */
fun areaSearchTitle(
    totalCount: Int,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = totalCount,
): String {
    val count = if (filterQuery.isNotBlank()) " ($matchedCount/$totalCount)" else ""
    val pagePart = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "AREA SEARCH$count$pagePart"
}

/**
 * Renders the search form into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard
 * and the chat view, so the upload swizzles R↔B for a BGRA
 * runtime exactly like the copy does. [width] / [height]
 * must be positive (a programming error throws); any size
 * works — the layout is fractional, the font scales with
 * the height. A value longer than its box windows to the
 * cursor (the window follows the caret so it stays
 * visible); a status longer than the panel steps down
 * a size to fit whole (step 276). The font has no lowercase, so values
 * render uppercased — the form still holds the true case,
 * and the filters match case-insensitively.
 */
fun renderAreaSearchFormPixels(
    state: AreaSearchFormState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val titleScale = pxScale(4, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred.
    drawTextCentred(
        pixels, width, height, "AREA SEARCH", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The three fields: label above the box, value + caret
    // inside — the teleport form's field shape, so a wearer
    // who typed a region name already knows how to type a
    // search.
    drawAreaSearchField(pixels, width, height, state, AreaSearchField.NAME, "NAME", state.name, state.nameCursor, valueScale)
    drawAreaSearchField(pixels, width, height, state, AreaSearchField.OWNER, "OWNER", state.owner, state.ownerCursor, valueScale)
    drawAreaSearchField(pixels, width, height, state, AreaSearchField.DESCRIPTION, "DESCRIPTION", state.description, state.descriptionCursor, valueScale)

    // The action row: SEARCH left, BACK right — halves, the
    // teleport lures / requests band's shape. A hovered
    // button wears the hover fill + outline.
    drawAreaSearchButton(pixels, width, height, state.hover, AreaSearchPanelLayout.searchButton, "SEARCH", valueScale, dimmed = false)
    drawAreaSearchButton(pixels, width, height, state.hover, AreaSearchPanelLayout.formBackButton, "BACK", valueScale, dimmed = false)

    // The scope row: SCOPE full width below the action row —
    // one tap cycles ROOTS → PRIMS → ALL, and the label names
    // the scope the next SEARCH will run.
    drawAreaSearchButton(pixels, width, height, state.hover, AreaSearchPanelLayout.scopeButton, "SCOPE: ${state.scope.label()}", valueScale, dimmed = false)

    // The status line, centred at the bottom — red when it is an error.
    // A long status steps down a size so it fits whole
    // (step 276): the done line carries the typed
    // description (capped at 127) inside SEARCH DESC
    // "..." plus the scope suffix — up to ~145 chars,
    // far past the 85 chars status type holds at the
    // default panel, so clipping to the centred prefix
    // lost the tail of what the wearer typed. No free
    // row under the status to wrap onto, so smaller
    // glyphs centre vertically in the old line height;
    // a short status draws exactly as before. Longer
    // than scale 1 holds (170) still clips to its
    // prefix at the draw.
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

/**
 * Renders the search results into RGBA8 pixels, top row
 * first — the objects list's render, so the two lists can
 * never drift: the same title-with-page, the same nine
 * rows at the list pitch, the same header band, the same
 * footer. One row per hit — the name first (that is what
 * the wearer searched for), then kind + local id +
 * distance — bright, a hidden hit dim (M6 step 171), every
 * hit carrying a full id. A long result row fits
 * whole at a stepped-down scale (step 284), clipping
 * only at the scale-1 floor. An
 * empty list reads "SEARCHING..." while the properties are
 * still in flight and "NO OBJECTS FOUND" once the search
 * ran and nothing matched (the people search's empty
 * states, same words, same place).
 */
fun renderAreaSearchResultsPixels(
    state: AreaSearchResultsState,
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

    // Title, centred — "AREA SEARCH", with the page when there
    // is more than one, fitted to the panel (step 336),
    // so a long title never draws off the panel's edge.
    val title = areaSearchTitle(
        state.totalCount, state.page, state.pageCount,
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

    // The result rows: one row each — a hidden hit draws
    // dim (LABEL_TEXT, the objects list's rule — M6 step
    // 171), a shown one bright (VALUE_TEXT) — every hit
    // carries a full id, so every row opens an inspector.
    // The hovered row wears the outline, the way the
    // objects list's rows do.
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
            when {
                // SEARCHING... takes precedence (step
                // 242): while properties are still in
                // flight more hits may land and match,
                // so an empty page is not yet a
                // no-match verdict.
                state.searching -> "SEARCHING..."
                state.filterQuery.isNotBlank() && state.totalCount > 0 -> "NO MATCHES"
                else -> "NO OBJECTS FOUND"
            },
            lineScale,
            lx, ly + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        state.rows.take(OBJECTS_LIST_ROWS).forEachIndexed { i, hit ->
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
            // A long result row fits whole (step 284):
            // the list holds only 77 chars at line
            // type at the default panel, while a
            // quoted 60-char object name + " - Prim
            // #1234 - 12 m" runs to 82 and the hidden
            // form to 91, so the distance and the
            // HIDDEN mark clipped off the end; an
            // unnamed hit's quoted 60-char hover text
            // clips the same tail. Names and hover
            // text are the grid's own uncapped text.
            // The row steps down via centredTextScale
            // from base type 2, capped at that
            // scale's span, vertically centred in its
            // pitch; a row of 77 or fewer draws
            // exactly as before, and a longer row
            // clips only at the scale-1 floor (154
            // held).
            val line = areaSearchRowText(hit)
            val rowScale = centredTextScale(line, lw, height, 2)
            val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
            drawText(
                pixels, width, height,
                line.take(centredTitleMaxChars(lw, rowScale)),
                rowScale, lx, y, if (hit.hidden) LABEL_TEXT else VALUE_TEXT,
            )
        }
    }

    // The query line: centred in the free band between the
    // rows and the footer (the objects list's header band) —
    // the query the wearer sent, so a results view left open
    // across a region change still names what it searched for.
    // It fits whole (step 320): the line joins the name /
    // owner / description filters the wearer typed with the
    // result count, while the band beside FILTER holds only
    // 52 chars at line type at the default panel, so the
    // tail — the later filters and the count — clipped.
    // The line steps down via centredTextScale from base
    // type 2 over the band width, capped at that scale's
    // span, vertically centred in the band; a line of 52
    // or fewer draws exactly as before, and a longer line
    // clips only at the scale-1 floor (104 held), as the
    // status line below already does.
    if (state.header.isNotEmpty()) {
        val (hx, hy, hw, hh) = intArrayOf(
            (AreaSearchPanelLayout.countsBand.x * width).toInt(),
            (AreaSearchPanelLayout.countsBand.y * height).toInt(),
            (AreaSearchPanelLayout.countsBand.w * width).toInt(),
            (AreaSearchPanelLayout.countsBand.h * height).toInt(),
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
    drawAreaSearchButton(pixels, width, height, state.hover, AreaSearchPanelLayout.prevButton, "PREV", valueScale, dimmed = state.page <= 0)
    drawAreaSearchButton(pixels, width, height, state.hover, AreaSearchPanelLayout.backButton, "BACK", valueScale, dimmed = false)
    drawAreaSearchButton(pixels, width, height, state.hover, AreaSearchPanelLayout.nextButton, "NEXT", valueScale, dimmed = state.page >= state.pageCount - 1)
    // FILTER (M6, step 242): left third of the header
    // band beside the narrowed query line, lit while
    // a query stands, so the wearer sees the narrow
    // without reading the status line.
    drawAreaSearchButton(
        pixels, width, height, state.hover, AreaSearchPanelLayout.filterButton, "FILTER", valueScale,
        dimmed = false, lit = state.filterQuery.isNotBlank(),
    )

    // The status line, centred at the bottom — red when it is an error.
    // A long status steps down a size so it fits whole
    // (step 276): the done line carries the typed
    // description (capped at 127) inside SEARCH DESC
    // "..." plus the scope suffix — up to ~145 chars,
    // far past the 85 chars status type holds at the
    // default panel, so clipping to the centred prefix
    // lost the tail of what the wearer typed. No free
    // row under the status to wrap onto, so smaller
    // glyphs centre vertically in the old line height;
    // a short status draws exactly as before. Longer
    // than scale 1 holds (170) still clips to its
    // prefix at the draw.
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

/** One field of the search form: its label, its box, its value + caret — the teleport field's shape. */
private fun drawAreaSearchField(
    pixels: ByteArray,
    width: Int,
    height: Int,
    state: AreaSearchFormState,
    field: AreaSearchField,
    label: String,
    value: String,
    cursor: Int,
    valueScale: Int,
) {
    val rect = when (field) {
        AreaSearchField.NAME -> AreaSearchPanelLayout.nameBox
        AreaSearchField.OWNER -> AreaSearchPanelLayout.ownerBox
        AreaSearchField.DESCRIPTION -> AreaSearchPanelLayout.descriptionBox
    }
    val (x, y, w, h) = intArrayOf(
        (rect.x * width).toInt(),
        (rect.y * height).toInt(),
        (rect.w * width).toInt(),
        (rect.h * height).toInt(),
    )
    // The label sits just above the box, left-aligned with it.
    val labelScale = pxScale(2, height)
    drawText(
        pixels, width, height, label, labelScale,
        x, y - 8 * labelScale, LABEL_TEXT,
    )
    val hovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
    val focused = state.focused == field
    fillRect(pixels, width, height, x, y, w, h, if (hovered) BOX_FILL_HOVER else BOX_FILL)
    drawRectOutline(pixels, width, height, x, y, w, h, pxScale(1, height), BOX_BORDER)
    if (hovered || focused) {
        drawRectOutline(pixels, width, height, x, y, w, h, pxScale(2, height), HOVER_OUTLINE)
    }
    val padding = max(2, (8 * width + 512) / 1024)
    val valueY = y + (h - 7 * valueScale) / 2
    val maxChars = max(0, (w - 2 * padding) / (6 * valueScale))
    val clampedCursor = cursor.coerceIn(0, value.length)
    val windowStart = if (maxChars > 0) max(0, clampedCursor - maxChars + 1) else 0
    val shown = value.substring(
        windowStart, minOf(value.length, windowStart + maxChars),
    )
    if (shown.isNotEmpty()) {
        drawText(pixels, width, height, shown.uppercase(), valueScale, x + padding, valueY, VALUE_TEXT)
    } else {
        drawText(pixels, width, height, "TAP TO TYPE", valueScale, x + padding, valueY, LABEL_TEXT)
    }
    // The caret: a vertical bar at the cursor's slot — after
    // the (cursor - windowStart)-th shown character, so it sits
    // between characters (or at the start / end). It draws even
    // for an empty value, so the wearer always sees where typing
    // lands.
    val caretX = x + padding + (clampedCursor - windowStart) * 6 * valueScale
    fillRect(pixels, width, height, caretX, valueY, max(2, valueScale), 7 * valueScale, VALUE_TEXT)
}

/** One teal button of the search views (SEARCH, BACK, PREV, NEXT) — the teleport button's shape. */
private fun drawAreaSearchButton(
    pixels: ByteArray,
    width: Int,
    height: Int,
    hover: LoginFormHover?,
    rect: PanelRect,
    label: String,
    valueScale: Int,
    dimmed: Boolean,
    lit: Boolean = false,
) {
    val (bx, by, bw, bh) = intArrayOf(
        (rect.x * width).toInt(),
        (rect.y * height).toInt(),
        (rect.w * width).toInt(),
        (rect.h * height).toInt(),
    )
    val hovered = !dimmed && hover?.let { rect.contains(it.u, it.v) } ?: false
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
