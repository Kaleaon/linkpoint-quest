package app.linkpoint.quest.xr

/**
 * M6 parity, step 176 — read a notecard from the inventory
 * view (docs/M6-NOTECARD.md).
 *
 * Pure Kotlin, no Android imports: the notecard reader view
 * — the same quad panel, the same list layout, the same
 * laser + trigger-click pointer as the teleport-history
 * picker — and the wearer reads a card they already own:
 * a tap on a notecard row in the inventory view opens its
 * text here; BACK returns to the folder. The text pages
 * front-to-back, nine wrapped lines a page ([VrNotecard]),
 * so PREV / NEXT walk it; a page past either end clamps,
 * never reads past the text, and a disabled PREV / NEXT
 * draws dimmed ([BUTTON_FILL_BUSY], the offer view's
 * dimmed-button idiom) so the wearer sees it does nothing
 * before tapping it. The title carries the page
 * ("<NAME> (2/3)") because the status line belongs to the
 * fetch result, not the paging. The text itself is never a
 * hit — a tap on a line reads nothing, so the view has no
 * row hits, only the footer.
 *
 * The fetch states read in the text area, the profile
 * view's idiom: "LOADING..." while the ViewerAsset GET is
 * in flight, "COULD NOT LOAD" when it fails (the status
 * line names the miss — "NOT CONNECTED", "NO ASSET ID",
 * "NO VIEWERASSET CAPABILITY", or the HTTP status), and
 * "EMPTY NOTECARD" for a card whose body is blank. A
 * failed fetch retries on reopen — a tap on the row
 * re-opens the view and re-asks, the profile's
 * retry-on-reopen rule — so no RETRY button rides this
 * view. The lines filter locally (step 238 —
 * docs/M6-NOTECARD-FILTER.md): FILTER takes the free
 * band between the lines and the footer, narrows the
 * wrapped lines by their displayed text, and never
 * re-fetches the card.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One snapshot of the notecard reader, as the panel draws
 * it. [title] is the card's name, uppercased by the
 * activity; [text] is the card's body text, or null while
 * the GET is in flight or failed — the renderer wraps it
 * ([notecardLines]) and pages it ([notecardPageRows]) from
 * the panel's own geometry, the profile view's idiom, so
 * the wrap never drifts from the draw; [page] is the
 * open page, page 0 the card's first; [loading] says the
 * ViewerAsset GET is in flight; [failed] says it failed;
 * [hover] is the loop thread's live hover; [status] is the
 * one-line confirmation / refusal shown at the bottom.
 */
data class NotecardPanelState(
    val title: String = "NOTECARD",
    val text: String? = null,
    val page: Int = 0,
    val loading: Boolean = false,
    val failed: Boolean = false,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /** The standing filter query (step 238) — blank is no filter; lit FILTER while it stands. The renderer derives the match counts from the wrap it owns. */
    val filterQuery: String = "",
) {
    // The notecard's title and text, the
    // status and the typed filter query
    // never ride a toString (M6 step 510).
    override fun toString(): String =
        "NotecardPanelState(title=<redacted>, " +
            "text=<redacted>, page=$page, " +
            "loading=$loading, failed=$failed, " +
            "hover=$hover, status=<redacted>, " +
            "statusError=$statusError, " +
            "filterQuery=<redacted>)"
}

/** One hit of the notecard reader — PREV, NEXT, or BACK. The text itself is never a hit. */
sealed interface NotecardPanelHit {
    /** PREV — one page back (a no-op on the first page). */
    object Prev : NotecardPanelHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : NotecardPanelHit
    /** BACK — closes the reader back to the inventory view. */
    object Back : NotecardPanelHit
    /** FILTER — keyboard for a line-text query, or clear the standing one (step 238). */
    object Filter : NotecardPanelHit
}

/**
 * The reader's hit test — the teleport-history picker's
 * layout, shared by design: the same 1024×512 panel, the
 * same nine rows at 28 px pitch, the same BACK rect, so
 * the lists can never drift. PREV and NEXT flank BACK in
 * the same footer band. The hit type is the reader's own
 * ([NotecardPanelHit]) so the activity's `when` reads as
 * notecard, not history.
 */
object NotecardPanelLayout {
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * FILTER — the reader's filter (step 238), full width
     * in the free band between the lines (ending y 300)
     * and the footer (starting y 392): nothing else
     * draws there while the reader shows.
     */
    val filterButton = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)

    /**
     * The reader hit at a click's UV, or null when the click
     * lands on no hit (title, text, gaps, status line). The
     * footer buttons win over the text — the rects do not
     * overlap, so the order is only a guard. A non-finite
     * UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): NotecardPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (filterButton.contains(u, v)) return NotecardPanelHit.Filter
        if (backButton.contains(u, v)) return NotecardPanelHit.Back
        if (prevButton.contains(u, v)) return NotecardPanelHit.Prev
        if (nextButton.contains(u, v)) return NotecardPanelHit.Next
        return null
    }
}

/**
 * Renders the notecard reader into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view, the inventory
 * view, the point picker, the landmark picker and the
 * history picker, so the upload swizzles R↔B for a BGRA
 * runtime exactly like the copy does. [width] / [height]
 * must be positive (a programming error throws); any size
 * works — the layout is fractional, the font scales with
 * the height.
 *
 * One row per wrapped line — the card's text, bright, because
 * it is read, not tapped. The footer carries PREV / BACK /
 * NEXT: PREV draws dimmed on the first page and NEXT on the
 * last, so a button that does nothing says so before it is
 * tapped. A line longer than the list area clips to its
 * prefix; a status longer than the panel clips to its
 * centred prefix.
 */
fun renderNotecardPanelPixels(
    state: NotecardPanelState,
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

    // The text rows live in the list area: the wrapped
    // lines, paged front-to-back — the renderer wraps from
    // the panel's own geometry, the profile view's idiom,
    // so the wrap never drifts from the draw.
    val (lx, ly) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    val maxChars = notecardMaxChars(width, height)
    val wrapped = state.text?.let { notecardLines(it, maxChars) } ?: emptyList()
    // Filtered (step 238), the page count, the rows and
    // the title counts slice the matches; the wrap the
    // renderer owns is the haystack, so the counts can
    // never drift from the lines drawn.
    val matched = notecardFilter(wrapped, state.filterQuery)
    val pageCount = notecardPageCount(matched.size)
    val rows = notecardPageRows(matched, state.page)

    // Title, centred — the card's name, with the page
    // when there is more than one. A long name steps
    // the title down a size so it fits whole (step
    // 263 — it used to clip to its 42-char prefix and
    // the page / match counts on its tail were lost);
    // a short title draws exactly as before.
    val title = notecardTitle(
        state.title, state.page, pageCount,
        state.filterQuery, matched.size, wrapped.size,
    )
    val fittedTitleScale = panelTitleScale(title, width, height)
    drawTextCentred(
        pixels, width, height,
        title.take(panelTitleMaxChars(width, fittedTitleScale)),
        fittedTitleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The text rows: one row each, all bright — the card is
    // read, never tapped. The fetch states read here, the
    // profile view's idiom: "LOADING..." while the GET is
    // in flight, "COULD NOT LOAD" when it failed, and
    // "EMPTY NOTECARD" for a card whose body is blank.
    when {
        state.loading -> {
            drawText(
                pixels, width, height, "LOADING...", lineScale,
                lx, ly + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
            )
        }
        state.failed -> {
            drawText(
                pixels, width, height, "COULD NOT LOAD", lineScale,
                lx, ly + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
            )
        }
        rows.isEmpty() -> {
            // An empty match reads NO MATCHES (step
            // 238), never the card's EMPTY NOTECARD:
            // the card has lines, the filter narrowed
            // them to nothing.
            val empty = if (state.filterQuery.isNotBlank() && wrapped.isNotEmpty()) {
                "NO MATCHES"
            } else {
                "EMPTY NOTECARD"
            }
            drawText(
                pixels, width, height, empty, lineScale,
                lx, ly + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
            )
        }
        else -> {
            rows.take(NOTECARD_PAGE_LINES).forEachIndexed { i, line ->
                val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
                drawText(
                    pixels, width, height, line.take(maxChars),
                    lineScale, lx, y, VALUE_TEXT,
                )
            }
        }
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
    // FILTER in the free band (step 238), lit
    // while a query stands — the hover fill held
    // on, the other filters' idiom.
    drawFooterButton(
        NotecardPanelLayout.filterButton, "FILTER", false,
        lit = state.filterQuery.isNotBlank(),
    )
    drawFooterButton(NotecardPanelLayout.prevButton, "PREV", state.page <= 0)
    drawFooterButton(NotecardPanelLayout.backButton, "BACK", false)
    drawFooterButton(NotecardPanelLayout.nextButton, "NEXT", state.page >= pageCount - 1)

    // The status line, centred at the bottom — red
    // when it is an error. It fits whole (step 323):
    // the filter status quotes the typed query (up to 63 chars) with the matched / listed counts,
    // while status type holds only 85 chars at the
    // default panel, so a long query's counts tail
    // clipped. The line steps down via
    // centredTextScale from base type 2 over the full
    // panel width, capped at that scale's span,
    // vertically centred on the status row; a line of
    // 85 or fewer draws exactly as before, and a
    // longer line clips only at the scale-1 floor
    // (170 held), as the objects status already
    // does (step 322).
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
