package app.linkpoint.quest.xr

import app.linkpoint.core.model.ScriptRunStatus

/**
 * M6 parity, step 177 — read an LSL script from the
 * inventory view (docs/M6-SCRIPT.md).
 *
 * Pure Kotlin, no Android imports: the script reader view
 * — the same quad panel, the same list layout, the same
 * laser + trigger-click pointer as the teleport-history
 * picker and the notecard reader — and the wearer reads a
 * script they already own: a tap on a script row in the
 * inventory view opens its source here; BACK returns to
 * the folder. The source pages front-to-back, nine wrapped
 * lines a page ([VrScript]), so PREV / NEXT walk it; a
 * page past either end clamps, never reads past the text,
 * and a disabled PREV / NEXT draws dimmed
 * ([BUTTON_FILL_BUSY], the offer view's dimmed-button
 * idiom) so the wearer sees it does nothing before tapping
 * it. The title carries the page ("<NAME> (2/3)") because
 * the status line belongs to the fetch result, not the
 * paging. The text itself is never a hit — a tap on a line
 * reads nothing, so the view has no row hits, only the
 * footer.
 *
 * The fetch states read in the text area, the profile
 * view's idiom: "LOADING..." while the ViewerAsset GET is
 * in flight, "COULD NOT LOAD" when it fails (the status
 * line names the miss — "NOT CONNECTED", "NO ASSET ID",
 * "NO VIEWERASSET CAPABILITY", or the HTTP status), and
 * "EMPTY SCRIPT" for a script whose source is blank. A
 * failed fetch retries on reopen — a tap on the row
 * re-opens the view and re-asks, the profile's
 * retry-on-reopen rule — so no RETRY button rides this
 * view.
 *
 * Step 190 (docs/M6-SCRIPT-RUNNING.md) adds the badge: a
 * script opened from an object's contents carries the
 * grid's running answer for it, and the panel draws it as
 * one centred line between the text rows and the run
 * band — since step 239 the clear gap above the band
 * (rows end y 300, band starts y 328 at 512), so the
 * badge never shares the band with FILTER — bright while
 * the script runs, dim while it is stopped. A script from
 * our inventory carries no object, so no answer is ever
 * asked for and no badge draws: unknown is never shown as
 * stopped. The badge line itself is read-only: tapping it
 * does nothing, the text's rule.
 *
 * Step 191 (docs/M6-SCRIPT-TOGGLE.md) adds the toggle:
 * the START / STOP button at the right end of the band
 * below the badge, riding the same answer — the editor
 * chunk's first piece. It draws only once the grid has
 * answered; with no answer there is no button to tap,
 * never a guess at which way to flip.
 *
 * Step 192 (docs/M6-SCRIPT-RESET.md) adds the reset:
 * the RESET button at the left end of the same band,
 * mirroring the toggle at the right — the editor chunk's
 * second piece. It draws as soon as the script's object
 * stands, before the running answer lands: a reset needs
 * no known state, so there is nothing to guess at.
 *
 * Step 239 (docs/M6-SCRIPT-FILTER.md) adds the filter:
 * FILTER centred in the same band between RESET and the
 * toggle, narrowing the wrapped lines by their displayed
 * text, the notecard filter's shape (step 238) — and
 * the badge moved up into the gap above the band, so
 * badge, FILTER and the run buttons never overlap.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One snapshot of the script reader, as the panel draws
 * it. [title] is the script's name, uppercased by the
 * activity; [text] is the script's source text, or null
 * while the GET is in flight or failed — the renderer
 * wraps it ([scriptLines]) and pages it ([scriptPageRows])
 * from the panel's own geometry, the profile view's idiom,
 * so the wrap never drifts from the draw; [page] is the
 * open page, page 0 the script's first; [loading] says the
 * ViewerAsset GET is in flight; [failed] says it failed;
 * [hover] is the loop thread's live hover; [status] is the
 * one-line confirmation / refusal shown at the bottom.
 * [runStatus] is the grid's running answer for the open
 * script (M6 step 190), or null while no answer stands —
 * the script came from our inventory, or the reply has
 * not landed yet — and the panel draws no badge for it.
 * [hasObject] is whether the script lives in an object
 * (M6 step 192), or false for a script from our inventory
 * — the panel draws the RESET button only while it stands,
 * since no object runs an inventory script.
 */
data class ScriptPanelState(
    val title: String = "SCRIPT",
    val text: String? = null,
    val page: Int = 0,
    val loading: Boolean = false,
    val failed: Boolean = false,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    val runStatus: ScriptRunStatus? = null,
    val hasObject: Boolean = false,
    /** The standing filter query (step 239) — blank is no filter; lit FILTER while it stands. The renderer derives the match counts from the wrap it owns. */
    val filterQuery: String = "",
) {
    // The title, text, hover, status, run
    // status and filter query never ride a
    // toString (M6 step 523); page and flags
    // stay.
    override fun toString(): String =
        "ScriptPanelState(title=<redacted>, " +
            "text=<redacted:${text != null}>, " +
            "page=$page, loading=$loading, " +
            "failed=$failed, " +
            "hover=<redacted:${hover != null}>, " +
            "status=<redacted>, " +
            "statusError=$statusError, " +
            "runStatus=<redacted:${runStatus != null}>, " +
            "hasObject=$hasObject, " +
            "filterQuery=<redacted>)"
}

/** One hit of the script reader — PREV, NEXT, BACK, the run toggle, or the reset. The text itself is never a hit. */
sealed interface ScriptPanelHit {
    /** PREV — one page back (a no-op on the first page). */
    object Prev : ScriptPanelHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : ScriptPanelHit
    /** BACK — closes the reader back to the inventory view. */
    object Back : ScriptPanelHit
    /**
     * The run toggle — START / STOP (M6 step 191). Live
     * only once the grid has answered whether the script
     * runs; with no answer there is no toggle to hit.
     */
    object RunToggle : ScriptPanelHit
    /**
     * The reset — RESET (M6 step 192). Live exactly
     * while the script lives in an object; an inventory
     * script has nothing to reset, so there is no button
     * to hit. Unlike the toggle it needs no running
     * answer: a reset restarts the script whatever state
     * it is in, so the button is live before the answer
     * lands too.
     */
    object RunReset : ScriptPanelHit
    /** FILTER — keyboard for a line-text query, or clear the standing one (step 239). */
    object Filter : ScriptPanelHit
}

/**
 * The reader's hit test — the teleport-history picker's
 * layout, shared by design: the same 1024×512 panel, the
 * same nine rows at 28 px pitch, the same BACK rect, so
 * the lists can never drift. PREV and NEXT flank BACK in
 * the same footer band. The hit type is the reader's own
 * ([ScriptPanelHit]) so the activity's `when` reads as
 * script, not history. [runStatus] is the grid's running
 * answer for the open script (M6 step 191): the run
 * toggle is a hit only while an answer stands — with no
 * answer the button is not drawn, so it cannot be hit.
 * [hasObject] is whether the script lives in an object
 * (M6 step 192): the reset is a hit only while it stands
 * — an inventory script has no RESET button to hit, and
 * unlike the toggle it needs no answer, so it is a hit
 * before the answer lands too.
 */
object ScriptPanelLayout {
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * The run toggle — START / STOP (M6 step 191): the
     * NEXT rect's width, in the run band at the right
     * end (y 0.6406, 32 px at 512) — clear of FILTER
     * beside it (step 239), of the badge line above the
     * band, of the last text row, and of the footer
     * below it.
     */
    val runToggleButton = PanelRect(0.7188f, 0.6406f, 0.2344f, 0.0625f)
    /**
     * The reset — RESET (M6 step 192): the PREV rect's
     * width, in the run band at the left end (y 0.6406,
     * 32 px at 512), mirroring the toggle at the right —
     * clear of FILTER beside it (step 239), of the badge
     * line above the band, of the last text row, and of
     * the footer below it.
     */
    val runResetButton = PanelRect(0.0469f, 0.6406f, 0.2344f, 0.0625f)
    /**
     * FILTER — the reader's filter (step 239), centred
     * in the run band between RESET (ending x 288 at
     * 1024) and the toggle (starting x 736), 8 px gaps
     * each side, same y/h as the run buttons. The badge
     * text moved up into the clear gap between the last
     * text row (ending y 300 at 512) and the band
     * (starting y 328), so badge and FILTER never
     * overlap — the band's centre was the badge's, and
     * the gap above holds its one line exactly.
     */
    val filterButton = PanelRect(0.2891f, 0.6406f, 0.4219f, 0.0625f)

    /**
     * The reader hit at a click's UV, or null when the click
     * lands on no hit (title, text, gaps, status line). The
     * footer buttons win over the text — the rects do not
     * overlap, so the order is only a guard. A non-finite
     * UV is no hit, never a crash.
     */
    fun hitAt(
        u: Float,
        v: Float,
        runStatus: ScriptRunStatus? = null,
        hasObject: Boolean = false,
    ): ScriptPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return ScriptPanelHit.Back
        if (prevButton.contains(u, v)) return ScriptPanelHit.Prev
        if (nextButton.contains(u, v)) return ScriptPanelHit.Next
        if (runStatus != null && runToggleButton.contains(u, v)) return ScriptPanelHit.RunToggle
        if (hasObject && runResetButton.contains(u, v)) return ScriptPanelHit.RunReset
        if (filterButton.contains(u, v)) return ScriptPanelHit.Filter
        return null
    }
}

/**
 * Renders the script reader into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view, the inventory
 * view, the point picker, the landmark picker, the history
 * picker and the notecard reader, so the upload swizzles
 * R↔B for a BGRA runtime exactly like the copy does.
 * [width] / [height] must be positive (a programming error
 * throws); any size works — the layout is fractional, the
 * font scales with the height.
 *
 * One row per wrapped line — the script's source, bright,
 * because it is read, not tapped. The footer carries PREV
 * / BACK / NEXT: PREV draws dimmed on the first page and
 * NEXT on the last, so a button that does nothing says so
 * before it is tapped. A line longer than the list area
 * clips to its prefix; a status longer than the panel clips
 * to its centred prefix.
 */
fun renderScriptPanelPixels(
    state: ScriptPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val lineScale = pxScale(2, height)
    val labelScale = pxScale(2, height)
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
    val maxChars = scriptMaxChars(width, height)
    val wrapped = state.text?.let { scriptLines(it, maxChars) } ?: emptyList()
    // Filtered (step 239), the page count, the rows and
    // the title counts slice the matches; the wrap the
    // renderer owns is the haystack, so the counts can
    // never drift from the lines drawn.
    val matched = scriptFilter(wrapped, state.filterQuery)
    val pageCount = scriptPageCount(matched.size)
    val rows = scriptPageRows(matched, state.page)

    // Title, centred — the script's name, with the page
    // when there is more than one. A long name steps
    // the title down a size so it fits whole (step
    // 263 — it used to clip to its 42-char prefix and
    // the page / match counts on its tail were lost);
    // a short title draws exactly as before.
    val title = scriptTitle(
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

    // The text rows: one row each, all bright — the script
    // is read, never tapped. The fetch states read here, the
    // profile view's idiom: "LOADING..." while the GET is
    // in flight, "COULD NOT LOAD" when it failed, and
    // "EMPTY SCRIPT" for a script whose source is blank.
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
            // 239), never the script's EMPTY SCRIPT:
            // the script has lines, the filter
            // narrowed them to nothing.
            val empty = if (state.filterQuery.isNotBlank() && wrapped.isNotEmpty()) {
                "NO MATCHES"
            } else {
                "EMPTY SCRIPT"
            }
            drawText(
                pixels, width, height, empty, lineScale,
                lx, ly + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
            )
        }
        else -> {
            rows.take(SCRIPT_PAGE_LINES).forEachIndexed { i, line ->
                val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
                drawText(
                    pixels, width, height, line.take(maxChars),
                    lineScale, lx, y, VALUE_TEXT,
                )
            }
        }
    }

    // The running-state badge (M6 step 190): one centred
    // line in the clear gap between the last text row
    // (ending y 300 at 512) and the run band (starting
    // y 328) — moved up from the band's centre at step
    // 239, where FILTER now stands, so badge and FILTER
    // never overlap — bright while the script runs, dim
    // while it is stopped. It draws whatever the fetch
    // state is: the running answer is independent of the
    // source, so a script that failed to load still says
    // whether it runs. No badge while no answer stands —
    // the line is simply absent, never a guess. The
    // badge line itself is never a hit — only the
    // buttons in the band below it are.
    val badge = scriptRunBadge(state.runStatus)
    if (badge != null) {
        drawTextCentred(
            pixels, width, height, badge, labelScale,
            width / 2, (0.60f * height).toInt(),
            if (state.runStatus?.running == true) VALUE_TEXT else LABEL_TEXT,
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
    drawFooterButton(ScriptPanelLayout.prevButton, "PREV", state.page <= 0)
    drawFooterButton(ScriptPanelLayout.backButton, "BACK", false)
    drawFooterButton(ScriptPanelLayout.nextButton, "NEXT", state.page >= pageCount - 1)

    // FILTER centred in the run band (step 239), lit
    // while a query stands — the hover fill held on,
    // the other filters' idiom. It draws whatever the
    // fetch state is: a filter typed while LOADING
    // applies to the script when it lands.
    drawFooterButton(
        ScriptPanelLayout.filterButton, "FILTER", false,
        lit = state.filterQuery.isNotBlank(),
    )

    // The run toggle (M6 step 191): START / STOP at the
    // band's right end — the footer's button
    // shape, so it reads as a button, not as text. It
    // draws only once the grid has answered; with no
    // answer there is no button, never a guess at which way
    // to flip. The label is the opposite of the answer, so
    // it flips the frame the reply lands.
    val toggleLabel = scriptRunToggleLabel(state.runStatus)
    if (toggleLabel != null) {
        drawFooterButton(ScriptPanelLayout.runToggleButton, toggleLabel, false)
    }

    // The reset (M6 step 192): RESET at the left end of
    // the same band, mirroring the toggle at the right —
    // the footer's button shape, so it reads as a button.
    // It draws as soon as the script's object stands,
    // before the running answer lands: a reset needs no
    // known state, so there is nothing to guess at. An
    // inventory script draws no button at all — no object
    // runs it, so there is nothing to reset.
    if (state.hasObject) {
        drawFooterButton(ScriptPanelLayout.runResetButton, "RESET", false)
    }

    // The status line, centred at the bottom — red
    // when it is an error. It fits whole (step 324):
    // the filter status quotes the typed query (up to 63 chars) with the matched / listed counts,
    // while status type holds only 85 chars at the
    // default panel, so a long query's counts tail
    // clipped. The line steps down via
    // centredTextScale from base type 2 over the full
    // panel width, capped at that scale's span,
    // vertically centred on the status row; a line of
    // 85 or fewer draws exactly as before, and a
    // longer line clips only at the scale-1 floor
    // (170 held), as the give-recipient status already
    // does (step 323).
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
