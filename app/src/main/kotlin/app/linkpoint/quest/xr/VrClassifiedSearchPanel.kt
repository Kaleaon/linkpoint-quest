package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 358 — the classifieds directory
 * search view (docs/M6-CLASSIFIEDS-SEARCH.md).
 *
 * Pure Kotlin, no Android imports: the search view the
 * teleport view's CLASSIFIEDS button opens — a sub-view
 * of the teleport view, the places/events searches'
 * shape. One row per result — the classified's name
 * with its listing price and expiry — paged at nine
 * rows, the list layout's nine, with FILTER in the
 * free band and PREV / BACK / NEXT in the footer.
 *
 * Rows are tappable since step 359: a row tap opens
 * that classified's detail (VrClassifiedDetail), so
 * rows draw bright, the tappable idiom — step 358
 * drew them dim while no detail surface existed.
 *
 * The empty states are the search's own: "SEARCHING..."
 * while the reply is out, "NO CLASSIFIEDS FOUND" when
 * the grid answered with none, "NO MATCHES" when the
 * filter narrowed a real answer to nothing.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many search results one page of the list shows — the list layout's nine rows. */
const val CLASSIFIED_SEARCH_PANEL_VISIBLE_ROWS: Int = 9

/** One search-result row, as the panel draws it: the classified id, its name, price and expiry. */
data class ClassifiedSearchRow(
    val id: UUID,
    val displayName: String,
    val priceForListing: Int,
    val expirationDate: Long,
) {
    // The listing name never rides a
    // toString (M6 step 525); id, price
    // and expiration stay.
    override fun toString(): String =
        "ClassifiedSearchRow(id=$id, " +
            "displayName=<redacted>, " +
            "priceForListing=$priceForListing, " +
            "expirationDate=$expirationDate)"
}

/** One snapshot of the classifieds-search view, as the panel draws it. */
data class ClassifiedSearchPanelState(
    val rows: List<ClassifiedSearchRow> = emptyList(),
    val page: Int = 0,
    val pageCount: Int = 1,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /** True while the grid's answer to the search is out — the rows area reads "SEARCHING...". */
    val searching: Boolean = false,
    /** The standing filter query — blank is no filter; lit FILTER while it stands. */
    val filterQuery: String = "",
    /** How many results the filter matched — the title's count numerator. */
    val matchedCount: Int = 0,
    /** How many results the grid answered — the title's count denominator. */
    val listedCount: Int = 0,
) {
    // The status can embed the typed filter query
    // and the query itself is wearer-typed text:
    // neither rides a toString (M6 step 508). The
    // rows stand as a count; pages and flags stay.
    override fun toString(): String =
        "ClassifiedSearchPanelState(" +
            "rows=<redacted:${rows.size}>, page=$page, " +
            "pageCount=$pageCount, hover=$hover, " +
            "status=<redacted>, " +
            "statusError=$statusError, " +
            "searching=$searching, " +
            "filterQuery=<redacted>, " +
            "matchedCount=$matchedCount, " +
            "listedCount=$listedCount)"
}

/** One hit of the classifieds-search list — a result row, a footer button or FILTER. */
sealed interface ClassifiedSearchPanelHit {
    /** PREV — one page back (a no-op on the first page). */
    object Prev : ClassifiedSearchPanelHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : ClassifiedSearchPanelHit
    /** BACK — returns to the teleport view. */
    object Back : ClassifiedSearchPanelHit
    /** FILTER — keyboard for a row-text query, or clear the standing one. */
    object Filter : ClassifiedSearchPanelHit
    /** A result row — opens that classified's detail (step 359). */
    data class Row(val index: Int) : ClassifiedSearchPanelHit
}

/**
 * The classifieds-search list's layout in panel
 * fractions — the group-search layout's geometry: rows
 * at y 48..300 (nine at 28 px pitch), FILTER full
 * width in the free band at y 340..384, PREV / BACK /
 * NEXT at y 392..436, status at y 478.
 */
object ClassifiedSearchPanelLayout {
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)
    /** FILTER — full width in the free band between the rows and the footer. */
    val filterButton = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)

    /** The list hit at a click's UV, or null. A non-finite UV is no hit, never a crash. */
    fun hitAt(u: Float, v: Float): ClassifiedSearchPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (filterButton.contains(u, v)) return ClassifiedSearchPanelHit.Filter
        if (backButton.contains(u, v)) return ClassifiedSearchPanelHit.Back
        if (prevButton.contains(u, v)) return ClassifiedSearchPanelHit.Prev
        if (nextButton.contains(u, v)) return ClassifiedSearchPanelHit.Next
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        return ClassifiedSearchPanelHit.Row(row)
    }
}

/**
 * Renders the classifieds-search view into RGBA8
 * pixels, top row first — the other panels'
 * convention. A row longer than the list area steps
 * down a size until it fits whole (the group row's
 * step-293 rule), clipping only at the scale-1 floor;
 * the title and status fit whole the same way.
 */
fun renderClassifiedSearchPanelPixels(
    state: ClassifiedSearchPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    drawPanelBackground(pixels, width, height)

    val title = classifiedSearchTitle(
        state.page, state.pageCount,
        state.filterQuery, state.matchedCount, state.listedCount,
    )
    val fittedTitleScale = panelTitleScale(title, width, height)
    drawTextCentred(
        pixels, width, height,
        title.take(panelTitleMaxChars(width, fittedTitleScale)),
        fittedTitleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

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
        val empty = if (state.filterQuery.isNotBlank() && state.listedCount > 0) {
            "NO MATCHES"
        } else {
            "NO CLASSIFIEDS FOUND"
        }
        drawTextCentred(
            pixels, width, height, empty, lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        val shown = state.rows.take(CLASSIFIED_SEARCH_PANEL_VISIBLE_ROWS)
        shown.forEachIndexed { i, row ->
            val text = classifiedSearchRowText(
                row.displayName, row.priceForListing, row.expirationDate,
            )
            val rowScale = centredTextScale(text, lw, height, 2)
            val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
            // Bright: the row opens the classified's
            // detail (step 359).
            drawText(
                pixels, width, height,
                text.take(centredTitleMaxChars(lw, rowScale)),
                rowScale, lx, y, VALUE_TEXT,
            )
        }
    }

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
    drawFooterButton(
        ClassifiedSearchPanelLayout.filterButton, "FILTER", false,
        lit = state.filterQuery.isNotBlank(),
    )
    drawFooterButton(ClassifiedSearchPanelLayout.prevButton, "PREV", state.page <= 0)
    drawFooterButton(ClassifiedSearchPanelLayout.backButton, "BACK", false)
    drawFooterButton(
        ClassifiedSearchPanelLayout.nextButton, "NEXT",
        state.page >= state.pageCount - 1,
    )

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
