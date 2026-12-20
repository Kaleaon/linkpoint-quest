package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 147 — the Transactions ledger view from
 * VR (docs/M6-TRANSACTIONS.md).
 *
 * Pure Kotlin, no Android imports: the chat view's LEDGER
 * button opens this list — the same quad panel, the same
 * nine-row list layout, the same laser + trigger-click
 * pointer as the objects list — and the wearer reads what
 * moved since login: the ledger's rows, newest first, over
 * the ALL / PAYMENTS / RECEIPTS tabs, with the earned /
 * spent / count strip under them. BACK closes it back to
 * the chat view.
 *
 * The list is the ledger, re-read every frame — a payment
 * landing moves the rows the frame the grid's confirmation
 * arrives, and a page that empties under the wearer clamps
 * (the activity clamps the page on every render, so a stale
 * page never reads past the list). A refused entry draws
 * dim (LABEL_TEXT, the unresolved resident's idiom) and
 * reads " FAILED" at the end of its line — it stays
 * visible with its status, the base's rule, but it never
 * reached the totals, so the strip and the rows can never
 * disagree about what moved. The rows are read, not
 * pressed — there is nothing to do with a past
 * transaction — so a row tap is no hit, the chat log's
 * idiom.
 *
 * FILTER (M6, step 231 —
 * docs/M6-TRANSACTIONS-FILTER.md): the band was not
 * free (the summary strip held it full width, TAB
 * holds the title row's right and PREV / BACK / NEXT
 * hold the footer), so the band splits the objects
 * list's way (step 221) — FILTER the left third, the
 * summary narrowed into the right two-thirds —
 * narrowing the current tab's rows by the displayed
 * row text, lit while a query stands; the query
 * stands across a TAB cycle and clears on open,
 * BACK, panel close and fresh login. The tab rides
 * the TAB button in the title row
 * (the Area Search SCOPE button's idiom): one button,
 * labelled with the tab it stands on, cycling ALL →
 * PAYMENTS → RECEIPTS.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One snapshot of the Transactions view, as the panel
 * draws it. [rows] is the visible page's slice
 * ([ledgerPageRows]); [page] / [pageCount] drive the
 * PREV / NEXT dimming; [tab] is the tab the list shows;
 * [summary] is the earned / spent / count strip;
 * [hover] is the loop thread's live hover.
 */
data class TransactionsPanelState(
    val rows: List<LedgerRow> = emptyList(),
    val page: Int = 0,
    val pageCount: Int = 1,
    val tab: TransactionTab = TransactionTab.ALL,
    val summary: String = "",
    val hover: LoginFormHover? = null,
    /** The one-line confirmation shown at the bottom (step 231 — the filter's apply line; the view had no status before). */
    val status: String = "",
    val statusError: Boolean = false,
    /**
     * The transactions filter query standing (step
     * 231): blank is no filter. Non-blank, [rows]
     * is one page of the [matchedCount] matches
     * against the [listedCount]-row current-tab
     * list, FILTER draws lit, the title carries
     * matches against the listed count, and an
     * empty match reads "NO MATCHES", never "NO
     * TRANSACTIONS YET".
     */
    val filterQuery: String = "",
    /** The current tab's listed rows' count (step 231) — the whole list the filter narrows; [rows] is one page of the matches. */
    val listedCount: Int = rows.size,
    /** The matches' count (step 231) — [rows] is one page of them; the whole listed list unfiltered. */
    val matchedCount: Int = listedCount,
) {
    // The ledger rows, summary, status and typed
    // filter query never ride a toString (M6 step
    // 512).
    override fun toString(): String =
        "TransactionsPanelState(rows=<redacted:${rows.size}>, " +
            "page=$page, pageCount=$pageCount, tab=$tab, " +
            "summary=<redacted>, hover=$hover, " +
            "status=<redacted>, statusError=$statusError, " +
            "filterQuery=<redacted>, " +
            "listedCount=$listedCount, " +
            "matchedCount=$matchedCount)"
}

/** One hit of the Transactions view — the tab cycler or a footer button. */
sealed interface TransactionsPanelHit {
    /** TAB — cycles the tab ALL → PAYMENTS → RECEIPTS. */
    object Tab : TransactionsPanelHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : TransactionsPanelHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : TransactionsPanelHit
    /** BACK — closes the list back to the chat view. */
    object Back : TransactionsPanelHit
    /** FILTER — opens the keyboard for a query, or clears the standing one (M6, step 231). */
    object Filter : TransactionsPanelHit
}

/**
 * The view's hit test — the objects list's layout,
 * shared by design: the same 1024×512 panel, the same
 * nine rows at 28 px pitch, the same BACK rect, so the
 * lists can never drift. PREV and NEXT flank BACK in
 * the same footer band. The rows are read, not pressed,
 * so a row tap is no hit — the click lands on empty
 * list space, never on a transaction. A non-finite UV
 * is no hit, never a crash.
 */
object TransactionsPanelLayout {
    /**
     * TAB — top-right in the title row, the objects list's
     * SEARCH geometry (M6 step 141: 192×32 px at x
     * 784..976, y 16..48): the footer is full (PREV / BACK /
     * NEXT), so the tab lives where the objects list's
     * SEARCH lives — beside the centred title, never over
     * it (the title, "TRANSACTIONS", ends well left of it)
     * — and the hit test checks it before the footer, which
     * starts below the title row.
     */
    val tabButton = PanelRect(0.7656f, 0.0312f, 0.1875f, 0.0625f)
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)

    /** The summary strip's band — the objects list's counts-line band, between the rows and the footer, narrowed beside FILTER (step 231) into the right two-thirds, centred text clipped to this width. */
    val summaryBand = PanelRect(0.3438f, 0.6641f, 0.6093f, 0.0859f)

    /**
     * FILTER — left third of the band between the
     * rows and the footer (M6, step 231): the band
     * was not free (the summary strip held it full
     * width since step 147, TAB holds the title
     * row's right and PREV / BACK / NEXT hold the
     * footer), so the band splits at its own y
     * 340..384 the objects list's way (step 221) —
     * FILTER the left third (the friend list's
     * FILTER width), the summary narrowed into the
     * right two-thirds ([summaryBand]), neither
     * broken: the summary is long text and keeps
     * the wider share.
     */
    val filterButton = PanelRect(0.0469f, 0.6641f, 0.2812f, 0.0859f)

    fun hitAt(u: Float, v: Float): TransactionsPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (tabButton.contains(u, v)) return TransactionsPanelHit.Tab
        if (backButton.contains(u, v)) return TransactionsPanelHit.Back
        if (prevButton.contains(u, v)) return TransactionsPanelHit.Prev
        if (nextButton.contains(u, v)) return TransactionsPanelHit.Next
        if (filterButton.contains(u, v)) return TransactionsPanelHit.Filter
        return null
    }
}

/**
 * Renders the Transactions view into RGBA8 pixels, top
 * row first — the same convention as the form, the
 * keyboard, the capture view, the chat view, the IM view,
 * the group view, the offer view, the friend view, the
 * inventory view, the point picker, the landmark picker
 * and the objects list, so the upload swizzles R↔B for a
 * BGRA runtime exactly like the copy does. [width] /
 * [height] must be positive (a programming error
 * throws); any size works — the layout is fractional,
 * the font scales with the height.
 *
 * One row per entry — the signed amount, the kind word,
 * the counterpart's name, the description when one
 * stands, " FAILED" when the grid refused it — bright
 * when settled, dim while refused. An empty list reads
 * "NO TRANSACTIONS YET" — the session has observed no
 * money yet, not the view broken. The footer carries
 * PREV / BACK / NEXT: PREV draws dimmed on the first
 * page and NEXT on the last, so a button that does
 * nothing says so before it is tapped. A long row fits
 * whole at a stepped-down scale (step 280), clipping
 * only at the scale-1 floor.
 */
fun renderTransactionsPanelPixels(
    state: TransactionsPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred — "TRANSACTIONS", with the page when there
    // is more than one, fitted to the panel (step 336),
    // so a long title never draws off the panel's edge.
    val title = transactionsTitle(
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

    // The ledger rows: one row each, bright when settled,
    // dim when the grid refused it — the hovered row wears
    // the outline, the way the objects list's rows do, even
    // though a row tap does nothing (the outline says where
    // the hand is, not that the row is a button). An empty
    // list reads "NO TRANSACTIONS YET": the session has
    // observed no money yet, not the view broken — a login
    // with no payments is a real session.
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
            else "NO TRANSACTIONS YET",
            lineScale,
            lx, ly + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        state.rows.take(TRANSACTIONS_LIST_ROWS).forEachIndexed { i, row ->
            val rowRect = PanelRect(
                ImPanelLayout.threadArea.x,
                ImPanelLayout.threadArea.y + i * (ImPanelLayout.threadArea.h / TRANSACTIONS_LIST_ROWS),
                ImPanelLayout.threadArea.w,
                ImPanelLayout.threadArea.h / TRANSACTIONS_LIST_ROWS,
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
            // A long row fits whole (step 280): the list
            // holds only 77 chars at line type at the
            // default panel, while even a modest refused
            // row — "+L$ 50 GIFT " (12) + a 20-char name +
            // " - " + a 40-char memo + " FAILED" — runs
            // to 82, so the FAILED mark the row exists
            // to show clipped off the end, and a longer
            // memo lost its own tail too. The row steps
            // down via centredTextScale from base type
            // 2, capped at that scale's span, vertically
            // centred in its pitch; a row of 77 or fewer
            // draws exactly as before, and a longer row
            // clips only at the scale-1 floor (154 held).
            val rowScale = centredTextScale(row.text, lw, height, 2)
            val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
            drawText(
                pixels, width, height,
                row.text.take(centredTitleMaxChars(lw, rowScale)),
                rowScale, lx, y, if (row.failed) LABEL_TEXT else VALUE_TEXT,
            )
        }
    }

    // The summary strip: centred in the free band between the
    // rows and the footer (the objects list's counts-line
    // band) — the earned / spent / count over the same slice
    // the list shows, so the numbers and the rows can never
    // disagree about what they cover.
    // It fits whole (step 321): the band beside FILTER
    // holds only 52 chars at line type at the default
    // panel, while the earned / spent amounts and the
    // count run past that once their digits add up, so
    // the count tail clipped. The line steps down via
    // centredTextScale from base type 2 over the band
    // width, capped at that scale's span, vertically
    // centred in the band; a line of 52 or fewer draws
    // exactly as before, and a longer line clips only
    // at the scale-1 floor (104 held), as the objects
    // header already does (step 320).
    if (state.summary.isNotEmpty()) {
        val (hx, hy, hw, hh) = intArrayOf(
            (TransactionsPanelLayout.summaryBand.x * width).toInt(),
            (TransactionsPanelLayout.summaryBand.y * height).toInt(),
            (TransactionsPanelLayout.summaryBand.w * width).toInt(),
            (TransactionsPanelLayout.summaryBand.h * height).toInt(),
        )
        val summary = state.summary.uppercase()
        val fittedScale = centredTextScale(summary, hw, height, 2)
        drawTextCentred(
            pixels, width, height,
            summary.take(centredTitleMaxChars(hw, fittedScale)), fittedScale,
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
    drawFooterButton(TransactionsPanelLayout.prevButton, "PREV", state.page <= 0)
    drawFooterButton(TransactionsPanelLayout.backButton, "BACK", false)
    drawFooterButton(TransactionsPanelLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)
    // TAB: teal, top-right in the title row — the objects
    // list's SEARCH geometry (M6 step 141); the footer
    // helper draws it, the title row only places it. The
    // label is the tab it stands on, at line type — the
    // longest tab ("PAYMENTS", 8 characters) fits the rect
    // with room, where it would not at value type.
    val (tabX, tabY, tabW, tabH) = intArrayOf(
        (TransactionsPanelLayout.tabButton.x * width).toInt(),
        (TransactionsPanelLayout.tabButton.y * height).toInt(),
        (TransactionsPanelLayout.tabButton.w * width).toInt(),
        (TransactionsPanelLayout.tabButton.h * height).toInt(),
    )
    val tabHovered = state.hover?.let { TransactionsPanelLayout.tabButton.contains(it.u, it.v) } ?: false
    fillRect(
        pixels, width, height, tabX, tabY, tabW, tabH,
        if (tabHovered) BUTTON_FILL_HOVER else BUTTON_FILL,
    )
    if (tabHovered) {
        drawRectOutline(pixels, width, height, tabX, tabY, tabW, tabH, pxScale(2, height), HOVER_OUTLINE)
    }
    val tabLabel = when (state.tab) {
        TransactionTab.ALL -> "ALL"
        TransactionTab.PAYMENTS -> "PAYMENTS"
        TransactionTab.RECEIPTS -> "RECEIPTS"
    }
    val tabLabelY = tabY + (tabH - 7 * lineScale) / 2
    drawTextCentred(pixels, width, height, tabLabel, lineScale, tabX + tabW / 2, tabLabelY, BUTTON_TEXT)
    // FILTER (M6, step 231): left third of the band
    // beside the narrowed summary strip, lit while
    // a query stands, so the wearer sees the narrow
    // without reading the status line.
    drawFooterButton(
        TransactionsPanelLayout.filterButton, "FILTER", false,
        lit = state.filterQuery.isNotBlank(),
    )

    // The status line, centred at the bottom — red
    // when it is an error (step 231: the filter's
    // apply line; the view had no status before).
    // It fits whole (step 321): the filter status
    // quotes the typed query (up to 63 chars) with
    // the matched / listed counts, while status
    // type holds only 85 chars at the default
    // panel, so a long query's counts tail clipped.
    // The line steps down via centredTextScale from
    // base type 2 over the full panel width, capped
    // at that scale's span, vertically centred on
    // the status row; a line of 85 or fewer draws
    // exactly as before, and a longer line clips
    // only at the scale-1 floor (170 held), as the
    // move-folder status already does (step 319).
    if (state.status.isNotEmpty()) {
        val statusScale = pxScale(2, height)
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
