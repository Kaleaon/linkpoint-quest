package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 60 — the teleport-history picker view
 * (docs/M6-TELEPORT-HISTORY.md).
 *
 * Pure Kotlin, no Android imports: the teleport view's
 * HISTORY button opens this picker — the same quad
 * panel, the same list layout, the same laser +
 * trigger-click pointer as the landmark picker — and the
 * wearer picks a destination they already arrived at:
 * tapping a row refills the teleport form with that
 * destination (region + coordinates) and returns to the
 * form view, where TELEPORT sends it again; BACK returns
 * to the form view without filling anything in. The row
 * never teleports by itself — the wearer sees the filled
 * form first and sends it, so a mistap costs a BACK, not
 * a teleport.
 *
 * The list is the login's arrivals ([TeleportHistory]),
 * newest first, over the list layout's nine rows a page,
 * so PREV / NEXT walk them; a page past either end
 * clamps, never reads past the list, and a disabled PREV
 * / NEXT draws dimmed ([BUTTON_FILL_BUSY], the offer
 * view's dimmed-button idiom) so the wearer sees it does
 * nothing before tapping it. The title carries the page
 * ("TELEPORT HISTORY (2/3)") because the status line
 * belongs to the teleport result, not the paging. An
 * empty history reads "NO TELEPORTS YET" — the wearer
 * has not arrived anywhere by teleport this login — which
 * is a different state from a list that exists, and the
 * wearer can tell which one they are in. The view's status
 * line carries the export result (M6 step 175 — "SAVED
 * <file>" / "NOTHING TO SAVE" / "EXPORT FAILED"); a row tap
 * closes the view, so the form view's status still carries
 * the "FILLED IN <region>" confirmation after one. FILTER
 * (M6 step 216, docs/M6-TELEPORT-HISTORY-FILTER.md) sits
 * full width in the gap between the rows and the footer —
 * PREV / BACK / NEXT / SAVE already hold the footer —
 * lit while a query stands; the filtered list drives the
 * rows, the page count and the title's "(m/t)", an empty
 * match reads "NO MATCHES", never "NO TELEPORTS YET", and
 * SAVE still exports the whole history while a filter
 * stands, so its dim guard reads the whole-log count.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One snapshot of the history picker, as the panel draws
 * it. [entries] is the visible slice of the history
 * ([teleportHistoryPageRows]); [page] / [pageCount] drive
 * the PREV / NEXT dimming; [hover] is the loop thread's
 * live hover; [status] is the one-line confirmation /
 * refusal shown at the bottom — always blank for this
 * view, kept so the renderer shares its shape with the
 * other list panels.
 */
data class TeleportHistoryPanelState(
    val entries: List<TeleportHistoryEntry> = emptyList(),
    val page: Int = 0,
    val pageCount: Int = 1,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /**
     * The history filter query standing (step 216 —
     * docs/M6-TELEPORT-HISTORY-FILTER.md): blank is no
     * filter. Non-blank, [entries] / [listedCount] are
     * the matches, FILTER draws lit, the title carries
     * matches against [totalCount], and an empty match
     * reads "NO MATCHES", never "NO TELEPORTS YET".
     */
    val filterQuery: String = "",
    /** The matches' count (step 216) — [entries] is one page of them. */
    val listedCount: Int = entries.size,
    /** The whole history's count (step 216) — SAVE's dim guard reads this, never the page slice. */
    val totalCount: Int = listedCount,
) {
    // The history entries, status and
    // typed filter query never ride a
    // toString (M6 step 511).
    override fun toString(): String =
        "TeleportHistoryPanelState(" +
            "entries=<redacted:${entries.size}>, " +
            "page=$page, pageCount=$pageCount, " +
            "hover=$hover, status=<redacted>, " +
            "statusError=$statusError, " +
            "filterQuery=<redacted>, " +
            "listedCount=$listedCount, " +
            "totalCount=$totalCount)"
}

/** One hit of the history picker — a history row (by visible index) or a footer button. */
sealed interface TeleportHistoryHit {
    /** A tap on the [index]-th visible history row — refills the form with that destination. */
    data class HistoryRow(val index: Int) : TeleportHistoryHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : TeleportHistoryHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : TeleportHistoryHit
    /** BACK — closes the picker back to the teleport view. */
    object Back : TeleportHistoryHit
    /** SAVE — exports the whole history as a plain-text file (M6 step 175). */
    object Save : TeleportHistoryHit
    /**
     * FILTER — opens the VR keyboard for a region /
     * coordinate query (M6 step 216), or clears the
     * standing query when one stands (the arms' toggle).
     */
    object Filter : TeleportHistoryHit
}

/**
 * The picker's hit test — the landmark picker's layout,
 * shared by design: the same 1024×512 panel, the same
 * nine rows at 28 px pitch, the same BACK rect, so the
 * lists can never drift. PREV and NEXT flank BACK in
 * the same footer band. The hit type is the picker's own
 * ([TeleportHistoryHit]) so the activity's `when` reads
 * as history, not landmark.
 *
 * CORRECTION (M6 step 175 — docs/M6-TELEPORT-HISTORY-EXPORT.md):
 * the picker carries a SAVE button for the history's plain-text
 * export. It sits in the footer gap right of BACK (0.6172, the
 * chat view's BALANCE rect) — the title row is not free, the
 * centred title draws over any title-row rect (the step-161
 * lesson: a five-character name already covers it, and
 * "TELEPORT HISTORY (2/3)" is longer still), and the gap left
 * of BACK is PREV's neighbour, not a button of its own — PREV
 * sits at the footer's left end, so the right-hand gap is the
 * free one. The button is the gap-button idiom (LEDGER /
 * BALANCE on the chat view): 0.1016 wide, the label at line
 * type, teal while the history holds an arrival, dimmed while
 * empty.
 */
object TeleportHistoryPanelLayout {
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * SAVE — in the footer gap right of BACK (M6 step 175),
     * the chat view's BALANCE rect: the gap is 0.1016 wide
     * (104 px at 1024) — the label ("SAVE", 4 characters)
     * fits at line type (4 × 6 × 2 px = 48 px at 512 tall)
     * with room, where it would not at value type (72 px).
     * It sits clear of BACK (which ends at 0.6172) and NEXT
     * (which starts at 0.7188); it abuts BACK at the shared
     * edge, the INVENTORY / LEDGER idiom, and BACK wins a
     * click exactly on that edge (it is earlier in the hit
     * test).
     */
    val saveButton = PanelRect(0.6172f, 0.7656f, 0.1016f, 0.0859f)
    /**
     * FILTER — full width in the gap between the rows
     * (the thread area ends y 0.586) and the footer
     * (y 0.7656) (M6 step 216): PREV / BACK / NEXT /
     * SAVE already hold the footer, so FILTER takes the
     * free strip at the landmark picker's rect and the
     * title-row FILTER height (h 0.0625), clear of the
     * rows above and of the footer below; the status
     * line at y 0.935 is nowhere near it. The hit test
     * is the picker's own, so FILTER rides [hitAt] like
     * SAVE does — no shared-layout arm.
     */
    val filterButton = PanelRect(0.0469f, 0.5938f, 0.9062f, 0.0625f)

    /**
     * The picker hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). The footer
     * buttons win over a row — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit,
     * never a crash.
     */
    fun hitAt(u: Float, v: Float): TeleportHistoryHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return TeleportHistoryHit.Back
        if (prevButton.contains(u, v)) return TeleportHistoryHit.Prev
        if (nextButton.contains(u, v)) return TeleportHistoryHit.Next
        if (saveButton.contains(u, v)) return TeleportHistoryHit.Save
        if (filterButton.contains(u, v)) return TeleportHistoryHit.Filter
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        return TeleportHistoryHit.HistoryRow(row)
    }
}

/**
 * Renders the history picker into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view, the inventory
 * view, the point picker and the landmark picker, so the
 * upload swizzles R↔B for a BGRA runtime exactly like the
 * copy does. [width] / [height] must be positive (a
 * programming error throws); any size works — the layout
 * is fractional, the font scales with the height.
 *
 * One row per arrival — the destination's label, bright,
 * because every row refills the form when tapped. The
 * footer carries PREV / BACK / NEXT: PREV draws dimmed
 * on the first page and NEXT on the last, so a button
 * that does nothing says so before it is tapped. A row
 * longer than the list area steps down a size so it fits
 * whole (step 298); a status longer than the panel clips
 * to its centred prefix.
 */
fun renderTeleportHistoryPanelPixels(
    state: TeleportHistoryPanelState,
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

    // Title, centred — "TELEPORT HISTORY", with the page
    // when there is more than one, fitted to the panel (step 336),
    // so a long title never draws
    // off the panel's edge.
    val title = teleportHistoryTitle(
        state.listedCount, state.page, state.pageCount,
        state.filterQuery, state.totalCount,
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

    // The history rows: one row each, all bright — every
    // row refills the form when tapped. An empty history
    // reads "NO TELEPORTS YET" — the wearer has not
    // arrived anywhere by teleport this login — which is
    // a different state from a list that exists, and the
    // wearer can tell which one they are in.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.entries.isEmpty()) {
        drawText(
            pixels, width, height,
            if (state.filterQuery.isNotBlank() && state.totalCount > 0) "NO MATCHES"
            else "NO TELEPORTS YET",
            lineScale,
            lx, ly + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        state.entries.take(TELEPORT_HISTORY_VISIBLE_ROWS).forEachIndexed { i, entry ->
            val text = entry.label
            // A long history row fits whole (step 298):
            // the list holds only 77 chars at line type
            // at the default panel, while a region name
            // plus its coordinates runs well past that,
            // so the coordinates clipped off the end.
            // The region is the grid's own uncapped
            // text. The row steps down via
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
                rowScale, lx, y, VALUE_TEXT,
            )
        }
    }

    // FILTER: teal, full width in the gap between the
    // rows and the footer (M6 step 216,
    // docs/M6-TELEPORT-HISTORY-FILTER.md); lit while a
    // query stands, so the wearer sees the list is
    // narrowed before tapping a row — and a second tap
    // clears.
    val (fx, fy, fw, fh) = intArrayOf(
        (TeleportHistoryPanelLayout.filterButton.x * width).toInt(),
        (TeleportHistoryPanelLayout.filterButton.y * height).toInt(),
        (TeleportHistoryPanelLayout.filterButton.w * width).toInt(),
        (TeleportHistoryPanelLayout.filterButton.h * height).toInt(),
    )
    val filterHovered = state.hover?.let { TeleportHistoryPanelLayout.filterButton.contains(it.u, it.v) } ?: false
    val filterFill = if (state.filterQuery.isNotBlank()) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, fx, fy, fw, fh, if (filterHovered) BUTTON_FILL_HOVER else filterFill)
    if (filterHovered) {
        drawRectOutline(pixels, width, height, fx, fy, fw, fh, pxScale(2, height), HOVER_OUTLINE)
    }
    val filterY = fy + (fh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "FILTER", valueScale, fx + fw / 2, filterY, BUTTON_TEXT)

    // The footer: PREV / BACK / NEXT. A button past its end
    // draws dimmed ([BUTTON_FILL_BUSY], the offer view's
    // dimmed-button idiom); a hovered live button wears the
    // hover fill + outline.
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
    drawFooterButton(TeleportHistoryPanelLayout.prevButton, "PREV", state.page <= 0)
    drawFooterButton(TeleportHistoryPanelLayout.backButton, "BACK", false)
    drawFooterButton(TeleportHistoryPanelLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)
    // SAVE (M6 step 175): teal while the history holds an
    // arrival, dimmed while empty — the empty history has
    // nothing to save, and the dimmed button says so before
    // it is tapped. The guard reads the whole-history count
    // (step 216), never the page slice: SAVE exports the
    // whole history while a filter stands, so an empty match
    // page must not dim it (the step-213 discipline).
    drawFooterButton(TeleportHistoryPanelLayout.saveButton, "SAVE", state.totalCount == 0)

    // The status line, centred at the bottom — red
    // when it is an error. It fits whole (step 326):
    // the filter status quotes the typed query (up to 63 chars) with the matched / total counts,
    // while status type holds only 85 chars at the
    // default panel, so a long query's counts tail
    // clipped. The line steps down via
    // centredTextScale from base type 2 over the full
    // panel width, capped at that scale's span,
    // vertically centred on the status row; a line of
    // 85 or fewer draws exactly as before, and a
    // longer line clips only at the scale-1 floor
    // (170 held), as the group-notice-send status
    // already does (step 325).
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
