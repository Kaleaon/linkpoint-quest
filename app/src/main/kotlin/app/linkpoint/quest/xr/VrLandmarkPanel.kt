package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 21 — the landmark picker view
 * (docs/M6-TELEPORT.md).
 *
 * Pure Kotlin, no Android imports: the teleport view's
 * LANDMARKS button opens this picker — the same quad
 * panel, the same list layout, the same laser +
 * trigger-click pointer as the inventory list and the
 * attachment-point picker — and the wearer picks a
 * landmark: tapping a row teleports to it through the
 * region connect's `teleportLandmark` (reliable
 * TeleportLandmarkRequest, Low 65, carrying the row's
 * inventory item id — the base's rule, see VrLandmarks.kt) and the view's status reports the
 * send + the arrival the same way the teleport view's
 * does (TeleportStart / Progress / Failed / Local, or
 * TeleportFinish over the event queue for the usual
 * cross-region landmark — a landmark is almost always
 * another region). BACK closes it back to the teleport
 * view without teleporting.
 *
 * The list is the wearer's landmarks ([landmarks]) over
 * the list layout's nine rows a page, so PREV / NEXT walk
 * them; a page past either end clamps, never reads past
 * the list, and a disabled PREV / NEXT draws dimmed
 * ([BUTTON_FILL_BUSY], the offer view's dimmed-button
 * idiom) so the wearer sees it does nothing before
 * tapping it. The title carries the page ("LANDMARKS
 * (2/3)") because the status line belongs to the teleport
 * result, not the paging. While the folder's contents are
 * still being fetched the rows read "LOADING..."; a
 * fetched-but-empty folder reads "NO LANDMARKS YET" —
 * the two states are different, and the wearer can tell
 * which one they are in. A folder the skeleton never knew
 * is a status-line refusal ("NO LANDMARKS FOLDER"), not
 * an empty list — an empty list would claim the wearer
 * has no landmarks when the shell simply does not know
 * where they live. NEW LANDMARK (M6 step 77,
 * docs/M6-LANDMARK-CREATE.md) sits full width in the free
 * band between the rows and the footer, lit while the
 * create arm is latched: it opens the VR keyboard for the
 * name, and a second tap applies the standing draft.
 * FILTER (M6 step 215, docs/M6-LANDMARK-FILTER.md)
 * sits full width in the gap between the rows and NEW
 * LANDMARK — the thirds band is NEW LANDMARK's and
 * PREV / NEXT already hold the footer — lit while a
 * name query stands; the filtered list drives the
 * rows, the page count and the title's "(m/t)", and
 * an empty match reads "NO MATCHES", never "NO
 * LANDMARKS YET".
 *
 * Honesty rules: the picker lists the Landmarks folder's
 * landmark items and nothing else — an item of another
 * asset type never appears as a row, and a tap sends the
 * tapped row's item id, never a guessed one; a send with
 * nowhere to go ("NOT CONNECTED") leaves the picker open
 * with the refusal on its status line, so the wearer
 * retries from the same row instead of losing it.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One snapshot of the landmark picker, as the panel draws
 * it. [entries] is the visible slice of the landmark list
 * ([landmarkPageRows]); [page] / [pageCount] drive the
 * PREV / NEXT dimming; [loading] is whether the folder's
 * contents are still being fetched; [hover] is the loop
 * thread's live hover; [status] is the one-line
 * confirmation / refusal shown at the bottom.
 */
data class LandmarkPanelState(
    val entries: List<LandmarkEntry> = emptyList(),
    val page: Int = 0,
    val pageCount: Int = 1,
    val loading: Boolean = false,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /** Whether NEW LANDMARK is latched (M6 step 77) — the button draws lit while the arm is live. */
    val createArmed: Boolean = false,
    /**
     * The landmark filter query standing (step 215 —
     * docs/M6-LANDMARK-FILTER.md): blank is no filter.
     * Non-blank, [entries] / [listedCount] are the
     * matches, FILTER draws lit, the title carries
     * matches against [totalCount], and an empty match
     * reads "NO MATCHES", never "NO LANDMARKS YET".
     */
    val filterQuery: String = "",
    /** The matches' count (step 215) — [entries] is one page of them. */
    val listedCount: Int = entries.size,
    /** The whole list's count (step 215). */
    val totalCount: Int = listedCount,
) {
    // The landmark entries, status and
    // typed filter query never ride a
    // toString (M6 step 511).
    override fun toString(): String =
        "LandmarkPanelState(" +
            "entries=<redacted:${entries.size}>, " +
            "page=$page, pageCount=$pageCount, " +
            "loading=$loading, hover=$hover, " +
            "status=<redacted>, statusError=$statusError, " +
            "createArmed=$createArmed, " +
            "filterQuery=<redacted>, " +
            "listedCount=$listedCount, " +
            "totalCount=$totalCount)"
}

/** One hit of the landmark picker — a landmark row (by visible index) or a footer button. */
sealed interface LandmarkHit {
    /** A tap on the [index]-th visible landmark row — teleports to that landmark. */
    data class LandmarkRow(val index: Int) : LandmarkHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : LandmarkHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : LandmarkHit
    /** BACK — closes the picker back to the teleport view. */
    object Back : LandmarkHit
    /**
     * NEW LANDMARK — arms the create (M6 step 77) and opens
     * the VR keyboard for the name, or applies the standing
     * draft when the arm is latched and the draft is valid.
     */
    object NewLandmark : LandmarkHit
    /**
     * FILTER — opens the VR keyboard for a name query
     * (M6 step 215), or clears the standing query when
     * one stands (the arms' toggle).
     */
    object Filter : LandmarkHit
}

/**
 * The picker's hit test — the attachment-point picker's
 * layout, shared by design: the same 1024×512 panel, the
 * same nine rows at 28 px pitch, the same BACK rect, so
 * the lists can never drift. PREV and NEXT flank BACK in
 * the same footer band. The hit type is the picker's own
 * ([LandmarkHit]) so the activity's `when` reads as
 * landmark, not inventory.
 */
object LandmarkPanelLayout {
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * NEW LANDMARK — full width in the free band between the
     * rows and the footer (M6 step 77): the list layout's
     * create rect, the same band the group-roles view's
     * CREATE / EDIT POWERS buttons use, so the lists can
     * never drift. The rows end above it and the footer
     * starts below it, so it overlaps neither.
     */
    val newLandmarkButton = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)
    /**
     * FILTER — full width in the gap between the rows
     * (ending y 0.586) and NEW LANDMARK (y 0.6641)
     * (M6 step 215): the band the other lists split in
     * thirds is already NEW LANDMARK's full width here
     * and PREV / NEXT already sit in the footer, so
     * FILTER takes the one free strip, at the title-row
     * FILTER height (h 0.0625, the inventory/mute
     * adaptation), clear of the rows above and of NEW
     * LANDMARK below. The hit test is the picker's own,
     * so FILTER rides [hitAt] like NEW LANDMARK does —
     * no shared-layout arm.
     */
    val filterButton = PanelRect(0.0469f, 0.5938f, 0.9062f, 0.0625f)

    /**
     * The picker hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). The footer
     * buttons win over a row — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit,
     * never a crash.
     */
    fun hitAt(u: Float, v: Float): LandmarkHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return LandmarkHit.Back
        if (prevButton.contains(u, v)) return LandmarkHit.Prev
        if (nextButton.contains(u, v)) return LandmarkHit.Next
        if (newLandmarkButton.contains(u, v)) return LandmarkHit.NewLandmark
        if (filterButton.contains(u, v)) return LandmarkHit.Filter
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        return LandmarkHit.LandmarkRow(row)
    }
}

/**
 * Renders the landmark picker into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view, the inventory
 * view and the point picker, so the upload swizzles R↔B
 * for a BGRA runtime exactly like the copy does. [width] /
 * [height] must be positive (a programming error throws);
 * any size works — the layout is fractional, the font
 * scales with the height.
 *
 * One row per landmark — the landmark's name, bright,
 * because every row teleports when tapped. The footer
 * carries PREV / BACK / NEXT: PREV draws dimmed on the
 * first page and NEXT on the last, so a button that does
 * nothing says so before it is tapped. A row longer than
 * the list area steps down a size so it fits whole
 * (step 296); a status longer than
 * the panel clips to its centred prefix.
 */
fun renderLandmarkPanelPixels(
    state: LandmarkPanelState,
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

    // Title, centred — "LANDMARKS", with the page when there
    // is more than one, fitted to the panel (step 336),
    // so a long title never draws off the panel's edge.
    val title = landmarkTitle(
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

    // The landmark rows: one row each, all bright — every row
    // teleports when tapped. While the folder is still being
    // fetched the rows read "LOADING..."; a fetched-but-empty
    // folder reads "NO LANDMARKS YET" — the two states are
    // different, and the wearer can tell which one they are in.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.loading) {
        drawText(
            pixels, width, height, "LOADING...", lineScale,
            lx, ly + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else if (state.entries.isEmpty()) {
        drawText(
            pixels, width, height,
            if (state.filterQuery.isNotBlank() && state.totalCount > 0) "NO MATCHES"
            else "NO LANDMARKS YET",
            lineScale,
            lx, ly + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        state.entries.take(LANDMARK_PICKER_VISIBLE_ROWS).forEachIndexed { i, entry ->
            val text = entry.label
            // A long landmark row fits whole (step 296):
            // the list holds only 77 chars at line type
            // at the default panel, while a landmark
            // name runs well past that, so the name's
            // tail clipped off the end. The name is the
            // grid's own uncapped text. The row steps
            // down via centredTextScale from base type
            // 2, capped at that scale's span, vertically
            // centred in its pitch; a row of 77 or fewer
            // draws exactly as before, and a longer row
            // clips only at the scale-1 floor (154 held).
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
    // rows and NEW LANDMARK (M6 step 215,
    // docs/M6-LANDMARK-FILTER.md); lit while a query
    // stands, so the wearer sees the list is narrowed
    // before tapping a row — and a second tap clears.
    val (fx, fy, fw, fh) = intArrayOf(
        (LandmarkPanelLayout.filterButton.x * width).toInt(),
        (LandmarkPanelLayout.filterButton.y * height).toInt(),
        (LandmarkPanelLayout.filterButton.w * width).toInt(),
        (LandmarkPanelLayout.filterButton.h * height).toInt(),
    )
    val filterHovered = state.hover?.let { LandmarkPanelLayout.filterButton.contains(it.u, it.v) } ?: false
    val filterFill = if (state.filterQuery.isNotBlank()) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, fx, fy, fw, fh, if (filterHovered) BUTTON_FILL_HOVER else filterFill)
    if (filterHovered) {
        drawRectOutline(pixels, width, height, fx, fy, fw, fh, pxScale(2, height), HOVER_OUTLINE)
    }
    val filterY = fy + (fh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "FILTER", valueScale, fx + fw / 2, filterY, BUTTON_TEXT)

    // NEW LANDMARK: teal, full width in the free band
    // between the rows and the footer (M6 step 77,
    // docs/M6-LANDMARK-CREATE.md); lit while armed, so the
    // wearer sees the arm is live before tapping a row. It
    // draws even when disarmed, so the wearer arms it to
    // create, not only to check the arm.
    val (nx, ny, nw, nh) = intArrayOf(
        (LandmarkPanelLayout.newLandmarkButton.x * width).toInt(),
        (LandmarkPanelLayout.newLandmarkButton.y * height).toInt(),
        (LandmarkPanelLayout.newLandmarkButton.w * width).toInt(),
        (LandmarkPanelLayout.newLandmarkButton.h * height).toInt(),
    )
    val newHovered = state.hover?.let { LandmarkPanelLayout.newLandmarkButton.contains(it.u, it.v) } ?: false
    val newFill = if (state.createArmed) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, nx, ny, nw, nh, if (newHovered) BUTTON_FILL_HOVER else newFill)
    if (newHovered) {
        drawRectOutline(pixels, width, height, nx, ny, nw, nh, pxScale(2, height), HOVER_OUTLINE)
    }
    val newY = ny + (nh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "NEW LANDMARK", valueScale, nx + nw / 2, newY, BUTTON_TEXT)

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
    drawFooterButton(LandmarkPanelLayout.prevButton, "PREV", state.page <= 0)
    drawFooterButton(LandmarkPanelLayout.backButton, "BACK", false)
    drawFooterButton(LandmarkPanelLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)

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
