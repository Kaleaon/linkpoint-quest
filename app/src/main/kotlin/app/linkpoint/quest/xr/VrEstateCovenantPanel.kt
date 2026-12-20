package app.linkpoint.quest.xr

/**
 * M6 parity, step 354 — the estate covenant view
 * (docs/M6-ESTATE-COVENANT.md).
 *
 * Pure Kotlin, no Android imports: the covenant record
 * (VrEstateCovenant) becomes something the wearer can
 * read — ESTATE / OWNER / UPDATED / COVENANT rows, a
 * REFRESH that re-asks, BACK to the teleport view it
 * was reached from (the teleport view's HISTORY band
 * halves: HISTORY left, COVENANT right, the LURES /
 * REQUESTS geometry). The panel is the same quad
 * swapchain, the same panel geometry, the same laser +
 * trigger-click pointer as the other views — no native
 * change rides this step.
 *
 * The layout is the single source of truth for both the
 * pixels and the hit test, the other views' discipline:
 * [EstateCovenantPanelLayout] owns the rects in panel
 * fractions, the rasterizer draws them, and
 * [EstateCovenantPanelLayout.itemAt] maps a click's UV
 * to the item. The view shares the panel palette + the
 * 5x7 font with the form (PanelPixels.kt).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One clickable item of the covenant view — REFRESH or BACK. */
sealed interface EstateCovenantPanelHit {
    /** Re-asks the grid for the covenant (dimmed while an ask is out). */
    data object Refresh : EstateCovenantPanelHit
    /** Closes the covenant view and returns to the teleport view. */
    data object Back : EstateCovenantPanelHit
}

/**
 * The covenant view's layout in panel fractions. The
 * panel is 1024x512 by default (VrPanelGeometry.DEFAULT);
 * the fractions are the 1024x512 pixel layout (title at
 * y 20, the four record rows at y 128 / 176 / 224 / 272,
 * REFRESH at y 340..384 — the teleport HISTORY band's
 * row, full width — BACK at y 392..436, the chat DONE's
 * spot, and the status line at y 478), so the layout
 * survives any panel size.
 */
object EstateCovenantPanelLayout {
    /** REFRESH — full width in the band between the rows and BACK. */
    val refreshButton = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)
    /** BACK — centred, the chat DONE's spot. */
    val backButton = PanelRect(0.3828f, 0.7656f, 0.2344f, 0.0859f)

    fun rect(hit: EstateCovenantPanelHit): PanelRect = when (hit) {
        EstateCovenantPanelHit.Refresh -> refreshButton
        EstateCovenantPanelHit.Back -> backButton
    }

    /**
     * The item at a click's UV, or null when the click
     * lands on no item (title, rows, gaps, status line).
     * A non-finite UV is no item, never a crash.
     */
    fun itemAt(u: Float, v: Float): EstateCovenantPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (refreshButton.contains(u, v)) return EstateCovenantPanelHit.Refresh
        if (backButton.contains(u, v)) return EstateCovenantPanelHit.Back
        return null
    }
}

/**
 * One snapshot of the covenant view, as the panel draws
 * it. [covenant] is this login's record + ask state;
 * [ownerName] is the estate owner's resolved display
 * name (blank while unresolved — the panel reads
 * "Resident", never a UUID); [hover] is the loop
 * thread's live hover; [status] is the one-line
 * confirmation / refusal shown at the bottom.
 */
data class EstateCovenantPanelState(
    val covenant: VrEstateCovenant = VrEstateCovenant.EMPTY,
    val ownerName: String = "",
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
) {
    // The covenant, owner name and status never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "EstateCovenantPanelState(" +
            "covenant=<redacted>, " +
            "ownerName=<redacted>, hover=$hover, " +
            "status=<redacted>, " +
            "statusError=$statusError)"
}

/**
 * Renders the covenant view into RGBA8 pixels, top row
 * first — the other views' convention, so the upload
 * swizzles R<->B for a BGRA runtime exactly like the
 * copy does. [width] / [height] must be positive (a
 * programming error throws); any size works — the
 * layout is fractional, the font scales with the
 * height. A standing record wins over loading and
 * failed (a refresh in flight, or one that went
 * nowhere, keeps the record on show); LOADING... and
 * COULD NOT LOAD are first-ask states. The font has no
 * lowercase, so values render uppercased.
 */
fun renderEstateCovenantPanelPixels(
    state: EstateCovenantPanelState,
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

    // Title, centred.
    drawTextCentred(
        pixels, width, height, "COVENANT", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    val info = state.covenant.info
    if (info != null) {
        // The four record rows, left-aligned in the rows'
        // area, each fitted whole (the inspector rows'
        // discipline): a grid-supplied estate or owner
        // name is uncapped, so the line steps down via
        // centredTextScale from base type 2 over the
        // rows' span, clipping only at the scale-1 floor.
        val lx = (0.0469f * width).toInt()
        val spanPx = (0.9062f * width).toInt()
        val lines = listOf(
            estateNameLine(info),
            estateOwnerLine(state.ownerName),
            estateUpdatedLine(info),
            estateCovenantLine(info),
        )
        lines.forEachIndexed { i, line ->
            val shown = line.uppercase()
            val scale = centredTextScale(shown, spanPx, height, 2)
            val y = ((0.25f + 0.0938f * i) * height).toInt() +
                (7 * lineScale - 7 * scale) / 2
            drawText(
                pixels, width, height,
                shown.take(centredTitleMaxChars(spanPx, scale)),
                scale, lx, y, VALUE_TEXT,
            )
        }
    } else {
        // First ask: LOADING... while it is out, COULD
        // NOT LOAD once it failed — centred where the
        // rows will stand.
        drawTextCentred(
            pixels, width, height,
            if (state.covenant.failed) "COULD NOT LOAD" else "LOADING...",
            lineScale, width / 2, (0.3906f * height).toInt(), LABEL_TEXT,
        )
    }

    // REFRESH: teal, dimmed while an ask is out — a tap
    // then is inert (the activity's guard), so the wearer
    // waits for the grid, never queues a second ask.
    drawCovenantButton(
        pixels, width, height, state,
        EstateCovenantPanelLayout.refreshButton, "REFRESH",
        valueScale, enabled = !state.covenant.loading,
    )

    // BACK: teal, centred — the chat DONE's spot.
    drawCovenantButton(
        pixels, width, height, state,
        EstateCovenantPanelLayout.backButton, "BACK",
        valueScale, enabled = true,
    )

    // The status line, centred at the bottom — red when
    // it is an error, fitted whole like the sit view's.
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

/** One button of the covenant view — dimmed while disabled, teal otherwise. */
private fun drawCovenantButton(
    pixels: ByteArray,
    width: Int,
    height: Int,
    state: EstateCovenantPanelState,
    rect: PanelRect,
    label: String,
    valueScale: Int,
    enabled: Boolean,
) {
    val (x, y, w, h) = intArrayOf(
        (rect.x * width).toInt(),
        (rect.y * height).toInt(),
        (rect.w * width).toInt(),
        (rect.h * height).toInt(),
    )
    val hovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
    val fill = when {
        !enabled -> BUTTON_FILL_BUSY
        hovered -> BUTTON_FILL_HOVER
        else -> BUTTON_FILL
    }
    fillRect(pixels, width, height, x, y, w, h, fill)
    if (hovered && enabled) {
        drawRectOutline(pixels, width, height, x, y, w, h, pxScale(2, height), HOVER_OUTLINE)
    }
    val labelY = y + (h - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, label, valueScale, x + w / 2, labelY, BUTTON_TEXT)
}
