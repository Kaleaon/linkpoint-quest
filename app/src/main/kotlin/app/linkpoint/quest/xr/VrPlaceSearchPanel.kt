package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 119 — the places directory search view
 * (docs/M6-PLACE-SEARCH.md).
 *
 * Pure Kotlin, no Android imports: the search view the
 * teleport view's PLACES button opens — a sub-view of the
 * teleport view (the teleport view stays open underneath
 * it, like the lure view over the teleport view). The view
 * shows the grid's answer to a places-directory search
 * (DirPlacesQuery, Low 33, flags DWELL_SORT = 1024 plus all
 * maturities): one row per result — the place's name with
 * its dwell — paged at nine rows, the list layout's nine,
 * with PREV / BACK / NEXT in the footer band, the membership
 * list's footer shape. A row tap opens the place's detail —
 * NAME / FOR SALE / AUCTION / DWELL — in the same panel, with
 * TELEPORT in the free band between the detail and the footer
 * (M6, step 120 — docs/M6-PLACE-TELEPORT.md): the tap asks the
 * dataserver for the parcel's position (ParcelInfoRequest, Low
 * 54) and teleports to it when the reply lands; BACK returns
 * to the list, and BACK from the list returns to the teleport
 * view.
 *
 * The panel is the same quad swapchain, the same panel
 * geometry, the same laser + trigger-click pointer as the
 * form, the keyboard, the capture view, the chat view, the
 * IM view, the group view, the offer view, the friend view
 * and the inventory view — no native change rides this step.
 *
 * Honesty rules: the list is the grid's last answer, read
 * each frame — a reply landing while the view is open
 * replaces the rows at once, and a detail whose place left
 * the answer falls back to the list, never a dead detail.
 * The empty states are the search's own: "SEARCHING..."
 * while the reply is out ("BROWSING..." for a browse,
 * whose title reads "BROWSE PLACES"), "NO PLACES FOUND"
 * when the grid answered with none. A place the grid
 * answered without a name lists as "UNNAMED" (M6 step 130),
 * and its TELEPORT draws dimmed and refuses "NO PLACE ID"
 * — a ParcelInfoRequest for the zero UUID is an ask about
 * nothing. The list filters locally (step 234 —
 * docs/M6-PLACE-FILTER.md): FILTER takes the free band
 * the detail's TELEPORT uses, narrows the grid's answer
 * by the displayed row, and never re-asks the grid —
 * a browse answers unfiltered, and the filter is how
 * that answer narrows. The detail's lines wrap
 * whole, page and filter (step 253 —
 * docs/M6-PLACE-DETAIL-FILTER.md): they used to
 * clip to the detail area's width, so a long
 * place name lost its tail.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many search results one page of the list shows — the list layout's nine rows. */
const val PLACE_SEARCH_PANEL_VISIBLE_ROWS: Int = 9

/** One search-result row, as the panel draws it: the parcel id, its name, and its dwell. */
data class PlaceSearchRow(
    val parcelId: java.util.UUID,
    val displayName: String,
    val dwell: Float,
) {
    // The place name never rides a
    // toString (M6 step 525); id and
    // dwell stay.
    override fun toString(): String =
        "PlaceSearchRow(parcelId=$parcelId, " +
            "displayName=<redacted>, dwell=$dwell)"
}

/** One place's detail, as the panel draws it: the name, for sale / auction, and the dwell. */
data class PlaceSearchDetail(
    val name: String,
    val forSale: Boolean,
    val auction: Boolean,
    val dwell: Float,
) {
    // The place name never rides a
    // toString (M6 step 525); flags and
    // dwell stay.
    override fun toString(): String =
        "PlaceSearchDetail(name=<redacted>, " +
            "forSale=$forSale, auction=$auction, " +
            "dwell=$dwell)"
}

/** One snapshot of the place-search view, as the panel draws it. */
data class PlaceSearchPanelState(
    val rows: List<PlaceSearchRow> = emptyList(),
    val page: Int = 0,
    val pageCount: Int = 1,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /** True while the grid's answer to the search is out — the rows area reads "SEARCHING...". */
    val searching: Boolean = false,
    /**
     * True while the in-flight ask is a browse (M6 step
     * 129) — the title reads "BROWSE PLACES" and the rows
     * area reads "BROWSING..." instead of the search's
     * words, so the wearer sees which ask is running.
     */
    val browsing: Boolean = false,
    /** The open place's detail, or null while the list is showing. */
    val detail: PlaceSearchDetail? = null,
    /** True while the parcel-info ask for the open detail's teleport is out — the TELEPORT button draws dimmed. */
    val findingPlace: Boolean = false,
    /**
     * True when the open detail's place has a parcel id to
     * ask about (M6 step 130) — false for a null-id place,
     * whose TELEPORT draws dimmed and refuses "NO PLACE ID"
     * instead of asking the dataserver about the zero UUID.
     * True while no detail is open: the button draws only
     * with a detail, so the flag is meaningless there.
     */
    val teleportAvailable: Boolean = true,
    /** The standing filter query (step 234) — blank is no filter; lit FILTER while it stands. */
    val filterQuery: String = "",
    /** How many results the filter matched (step 234) — the title's count numerator. */
    val matchedCount: Int = 0,
    /** How many results the grid answered (step 234) — the title's count denominator. */
    val listedCount: Int = 0,
    /** The standing detail-filter query (step 253) — blank is no filter; lit FILTER while it stands. */
    val detailFilterQuery: String = "",
    /** The detail page showing (step 253) — clamped against the matched lines when drawn. */
    val detailPage: Int = 0,
) {
    // The status and typed filter queries
    // never ride a toString (M6 step
    // 510); rows stand as a count and the
    // open detail as presence.
    override fun toString(): String =
        "PlaceSearchPanelState(" +
            "rows=<redacted:${rows.size}>, " +
            "page=$page, pageCount=$pageCount, " +
            "hover=$hover, status=<redacted>, " +
            "statusError=$statusError, " +
            "searching=$searching, " +
            "browsing=$browsing, " +
            "detail=" +
            (if (detail == null) "null" else "<redacted>") +
            ", findingPlace=$findingPlace, " +
            "teleportAvailable=$teleportAvailable, " +
            "filterQuery=<redacted>, " +
            "matchedCount=$matchedCount, " +
            "listedCount=$listedCount, " +
            "detailFilterQuery=<redacted>, " +
            "detailPage=$detailPage)"
}

/** One hit of the place-search list — a result row (by visible index) or a footer button. */
sealed interface PlaceSearchPanelHit {
    /** A tap on the [index]-th visible row — opens that place's detail. */
    data class Row(val index: Int) : PlaceSearchPanelHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : PlaceSearchPanelHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : PlaceSearchPanelHit
    /** BACK — returns to the list from a detail, or to the teleport view from the list. */
    object Back : PlaceSearchPanelHit
    /** TELEPORT — asks the dataserver for the open detail's parcel position and teleports to it. */
    object Teleport : PlaceSearchPanelHit
    /** FILTER — keyboard for a row-text query, or clear the standing one (step 234). */
    object Filter : PlaceSearchPanelHit
    /** Detail FILTER — keyboard for a detail-line query, or clear the standing one (step 253). */
    object DetailFilter : PlaceSearchPanelHit
    /** Detail PREV — one detail page back (a no-op on the first page, step 253). */
    object DetailPrev : PlaceSearchPanelHit
    /** Detail NEXT — one detail page forward (a no-op on the last page, step 253). */
    object DetailNext : PlaceSearchPanelHit
}

/**
 * The place-search list's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests.
 * The panel is 1024×512 by default (VrPanelGeometry.DEFAULT);
 * the fractions are the 1024×512 pixel layout (the rows at y
 * 48..300 — the IM thread list's area, nine rows at 28 px
 * pitch — PREV / BACK / NEXT at y 392..436, the form's
 * button rect, the status line at y 478; the detail at y
 * 48..300 — the member detail's area, four lines at 28 px
 * pitch — BACK at y 392..436, the form's button rect), so the
 * layout survives any panel size.
 */
object PlaceSearchPanelLayout {
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * TELEPORT — full width, in the free band between the
     * detail and the footer (M6, step 120): the teleport
     * view's HISTORY geometry (y 340..384), so the button
     * never covers anything the detail draws — the detail
     * area ends at y 300 and BACK starts at y 392.
     */
    val teleportButton = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)
    /**
     * FILTER — the list's filter (step 234), in the
     * same free band the detail's TELEPORT takes: the
     * rows end at y 300 and the footer starts at
     * y 392, so the band is free while the list shows
     * and TELEPORT's while a detail is open — the two
     * never draw together.
     */
    val filterButton = teleportButton
    /** The place details' area — the member detail's area; eight wrapped lines at 28 px pitch page in its free height (step 253). */
    val detailArea = PanelRect(0.0469f, 0.0938f, 0.9062f, 0.4922f)
    /**
     * FILTER / PREV / NEXT — the detail paging
     * band (step 253 — docs/M6-PLACE-DETAIL-
     * FILTER.md): y 280..312 at the default panel
     * size, between the eight detail lines' end
     * (y 272) and the TELEPORT band's start (y
     * 340), so no button covers a line, the
     * teleport or BACK. FILTER x 404..524, PREV x
     * 548..668, NEXT x 692..812 — the label
     * bands' x geometry (step 245); the DETAIL
     * label with its counts keeps x 48..380 left
     * of FILTER. They draw only while a detail
     * stands; FILTER lit while a query stands,
     * PREV / NEXT dimmed past either end.
     */
    val detailFilterButton = PanelRect(0.3945f, 0.5469f, 0.1172f, 0.0625f)
    /** PREV — one detail page back (step 253), the band's middle button. */
    val detailPrevButton = PanelRect(0.5352f, 0.5469f, 0.1172f, 0.0625f)
    /** NEXT — one detail page forward (step 253), the band's right button. */
    val detailNextButton = PanelRect(0.6758f, 0.5469f, 0.1172f, 0.0625f)

    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). While a
     * detail is open BACK and TELEPORT are the hits — the
     * rows and the paging belong to the list, and a tap on
     * them while the detail is up does nothing. The footer
     * buttons win over a row — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit,
     * never a crash.
     */
    fun hitAt(u: Float, v: Float, detailOpen: Boolean = false): PlaceSearchPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return PlaceSearchPanelHit.Back
        if (detailOpen) {
            if (detailFilterButton.contains(u, v)) return PlaceSearchPanelHit.DetailFilter
            if (detailPrevButton.contains(u, v)) return PlaceSearchPanelHit.DetailPrev
            if (detailNextButton.contains(u, v)) return PlaceSearchPanelHit.DetailNext
            if (teleportButton.contains(u, v)) return PlaceSearchPanelHit.Teleport
            return null
        }
        if (filterButton.contains(u, v)) return PlaceSearchPanelHit.Filter
        if (prevButton.contains(u, v)) return PlaceSearchPanelHit.Prev
        if (nextButton.contains(u, v)) return PlaceSearchPanelHit.Next
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        return PlaceSearchPanelHit.Row(row)
    }
}

/**
 * Renders the place-search view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view and the inventory
 * view, so the upload swizzles R↔B for a BGRA runtime
 * exactly like the copy does. [width] / [height] must be
 * positive (a programming error throws); any size works —
 * the layout is fractional, the font scales with the height.
 *
 * The list: one row per result — its name with its dwell —
 * or the empty hint when the grid answered with none ("NO
 * PLACES FOUND"), or "SEARCHING..." while the reply is out
 * ("BROWSING..." for a browse, whose title reads "BROWSE
 * PLACES"). The title carries the page ("SEARCH PLACES
 * (2/3)") when there is more than one. A row longer than
 * the list area clips to its prefix; a status longer than
 * the panel clips to its centred prefix.
 *
 * The detail: the place's NAME / FOR SALE / AUCTION / DWELL,
 * wrapped whole and paged eight lines at a time in the
 * detail area, filtered by the standing detail query
 * (step 253), with FILTER / PREV / NEXT on the band
 * under the lines, TELEPORT in the free band between
 * the detail and the footer (dimmed while the
 * parcel-info ask is out) and BACK in the footer.
 */
fun renderPlaceSearchPanelPixels(
    state: PlaceSearchPanelState,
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

    val detail = state.detail
    if (detail != null) {
        // Title, centred — the detail's own title, no page.
        val maxTitleChars = max(1, width / (6 * titleScale))
        drawTextCentred(
            pixels, width, height, "PLACE".take(maxTitleChars), titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )

        // The details: NAME, FOR SALE, AUCTION,
        // DWELL — wrapped whole, paged and
        // filtered (step 253 — docs/M6-PLACE-
        // DETAIL-FILTER.md; the four lines used to
        // clip to the area's width and a long name
        // lost its tail). NO MATCHES only while a
        // query stands with no matching line.
        val (lx, ly, lw) = intArrayOf(
            (PlaceSearchPanelLayout.detailArea.x * width).toInt(),
            (PlaceSearchPanelLayout.detailArea.y * height).toInt(),
            (PlaceSearchPanelLayout.detailArea.w * width).toInt(),
        )
        val linePitch = pxScale(14, height) * 2
        val maxChars = placeDetailMaxChars(width, height)
        val wrapped = placeDetailLines(
            detail.name, detail.forSale, detail.auction, detail.dwell, maxChars,
        )
        val matched = placeDetailFilter(wrapped, state.detailFilterQuery)
        val detailPages = placeDetailPageCount(matched)
        val clampedDetailPage = state.detailPage.coerceIn(0, detailPages - 1)
        val lines = if (
            state.detailFilterQuery.isNotBlank() && matched.isEmpty()
        ) {
            listOf("NO MATCHES")
        } else {
            placeDetailPageLines(matched, state.detailPage)
        }
        lines.forEachIndexed { i, line ->
            val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
            drawText(
                pixels, width, height, line.take(maxChars),
                lineScale, lx, y, VALUE_TEXT,
            )
        }
        // The DETAIL label with its counts, left of
        // FILTER on the button band, fitted (step 335) so the
        // counts never run under the button.
        val detailLabel = placeDetailLabel(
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
            (PlaceSearchPanelLayout.detailFilterButton.x * width).toInt() - lx
        val detailLabelScale =
            centredTextScale(detailLabel, detailLabelSpanPx, height, 2)
        val detailBandY = (PlaceSearchPanelLayout.detailFilterButton.y * height).toInt()
        val detailBandH = (PlaceSearchPanelLayout.detailFilterButton.h * height).toInt()
        drawText(
            pixels, width, height,
            detailLabel.take(
                centredTitleMaxChars(detailLabelSpanPx, detailLabelScale),
            ),
            detailLabelScale, lx,
            detailBandY + (detailBandH - 7 * detailLabelScale) / 2, VALUE_TEXT,
        )
        // FILTER / PREV / NEXT — the detail band's
        // buttons (step 253), drawn while a detail
        // stands: FILTER lit while a query stands,
        // PREV / NEXT dimmed past either end of
        // the matched pages, the list footer's
        // idiom.
        drawFooterButton(
            state, pixels, width, height, PlaceSearchPanelLayout.detailFilterButton,
            "FILTER", false, lit = state.detailFilterQuery.isNotBlank(),
        )
        drawFooterButton(
            state, pixels, width, height, PlaceSearchPanelLayout.detailPrevButton,
            "PREV", clampedDetailPage <= 0,
        )
        drawFooterButton(
            state, pixels, width, height, PlaceSearchPanelLayout.detailNextButton,
            "NEXT", clampedDetailPage >= detailPages - 1,
        )

        // TELEPORT in the free band between the detail and
        // the footer — full width, the teleport view's
        // HISTORY geometry — dimmed while the parcel-info
        // ask is out, so a tap then is inert, and dimmed
        // while the open detail's place has no parcel id
        // (M6 step 130), so a tap then refuses "NO PLACE ID"
        // instead of asking about nothing.
        drawFooterButton(state, pixels, width, height, PlaceSearchPanelLayout.teleportButton, "TELEPORT", state.findingPlace || !state.teleportAvailable)

        // BACK in the footer, centred — the form's
        // button rect, the chat DONE's spot.
        drawFooterButton(state, pixels, width, height, PlaceSearchPanelLayout.backButton, "BACK", false)
    } else {
        // Title, centred — with the page when there is more
        // than one, because the status line belongs to the
        // search result, not the paging. A browse titles
        // itself "BROWSE PLACES" (M6 step 129), so the
        // wearer sees which ask the list answers.
        val title = placeSearchTitle(
            state.browsing, state.page, state.pageCount,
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
                pixels, width, height, if (state.browsing) "BROWSING..." else "SEARCHING...", lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else if (state.rows.isEmpty()) {
            // An empty match reads NO MATCHES (step
            // 234), never the grid's NO PLACES FOUND:
            // the grid answered, the filter narrowed
            // it to nothing.
            val empty = if (state.filterQuery.isNotBlank() && state.listedCount > 0) {
                "NO MATCHES"
            } else {
                "NO PLACES FOUND"
            }
            drawTextCentred(
                pixels, width, height, empty, lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else {
            val shown = state.rows.take(PLACE_SEARCH_PANEL_VISIBLE_ROWS)
            shown.forEachIndexed { i, row ->
                val text = placeSearchRowText(row.displayName, row.dwell)
                // A long place-search row fits whole (step
                // 294): the list holds only 77 chars at line
                // type at the default panel, while a 70-char
                // place name + " (DWELL 1234)" runs to 83, so
                // the name tail and the dwell clipped off the
                // end. The name is the grid's own uncapped
                // text. The row steps down via
                // centredTextScale from base type 2, capped
                // at that scale's span, vertically centred in
                // its pitch; a row of 77 or fewer draws
                // exactly as before, and a longer row clips
                // only at the scale-1 floor (154 held).
                val rowScale = centredTextScale(text, lw, height, 2)
                val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
                drawText(
                    pixels, width, height,
                    text.take(centredTitleMaxChars(lw, rowScale)),
                    rowScale, lx, y, VALUE_TEXT,
                )
            }
        }

        // The footer: PREV / BACK / NEXT. A button past its
        // end draws dimmed ([BUTTON_FILL_BUSY], the offer
        // view's dimmed-button idiom); a hovered live button
        // wears the hover fill + outline.
        // FILTER in the free band (step 234), lit
        // while a query stands — the hover fill held
        // on, the other filters' idiom.
        drawFooterButton(
            state, pixels, width, height, PlaceSearchPanelLayout.filterButton, "FILTER",
            false, lit = state.filterQuery.isNotBlank(),
        )
        drawFooterButton(state, pixels, width, height, PlaceSearchPanelLayout.prevButton, "PREV", state.page <= 0)
        drawFooterButton(state, pixels, width, height, PlaceSearchPanelLayout.backButton, "BACK", false)
        drawFooterButton(state, pixels, width, height, PlaceSearchPanelLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)
    }

    // The status line, centred at the bottom — red when it is an error.
    // A long status steps down a size so it fits whole
    // (step 275, the teleport view's step-274 fit on its
    // sub-views): this is the same status the teleport
    // view shows — the grid's TeleportProgress message
    // and TeleportFailed reason ride it unbounded, and
    // the landmark send line is 108 chars, far past the
    // 85 chars status type holds at the default panel,
    // so clipping to the centred prefix lost the tail
    // here too. No free row under the status to wrap
    // onto, so smaller glyphs centre vertically in the
    // old line height; a short status draws exactly as
    // before. Longer than scale 1 holds (170) still
    // clips to its prefix at the draw.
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

/** One teal footer button of the place-search view (PREV / BACK / NEXT). */
private fun drawFooterButton(
    state: PlaceSearchPanelState,
    pixels: ByteArray,
    width: Int,
    height: Int,
    rect: PanelRect,
    label: String,
    dimmed: Boolean,
    lit: Boolean = false,
) {
    val valueScale = pxScale(3, height)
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
