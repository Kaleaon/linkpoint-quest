package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 31 — the sit view (docs/M6-SIT.md).
 *
 * Pure Kotlin, no Android imports: the sit controls become
 * something the wearer can see and tap while in-world. It is
 * reached from the teleport view's SIT button (the action row
 * is quarters now — TELEPORT / HOME / LANDMARKS / SIT) and
 * BACK returns there; the panel is the same quad swapchain,
 * the same panel geometry, the same laser + trigger-click
 * pointer (PanelPointer) as the form, the keyboard and the
 * other chat views — no native change rides this step.
 *
 * The view: the requested pose as a state line, the grid's
 * confirmation under it (step 32 — "WAITING FOR THE GRID"
 * while the request is unconfirmed, "CONFIRMED BY THE GRID"
 * once the AvatarAnimation echo agrees, "GRID SAYS ..."
 * when the echo disagrees), the main button (SIT ON GROUND
 * while standing, STAND UP while sitting — one button, a
 * toggle, so the wearer never hunts for the opposite action),
 * the SIT ON OBJECT button (the last grabbed object's local
 * id in its label; dimmed while nothing is touched, and a tap
 * then says TOUCH AN OBJECT FIRST instead of sending), BACK.
 * Tapping a button sends first and records the pose only
 * after the send succeeds, so a failed send never reads as
 * sitting — the same discipline as the offer / friend
 * answers. The layout is the single source of truth for both
 * the pixels and the hit test, the same discipline as the
 * form, the keyboard and the other views: [SitPanelLayout]
 * owns the rects in panel fractions, the rasterizer draws
 * them, and [SitPanelLayout.itemAt] maps a click's UV to the
 * item — so the drawn view and the clickable view can never
 * drift. The view shares the panel palette + the 5×7 font
 * with the form (PanelPixels.kt).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One clickable item of the sit view — the toggle, sit-on-object, always-run, or BACK. */
sealed interface SitPanelHit {
    /** SIT ON GROUND / STAND UP — the toggle: sits while standing, stands while sitting. */
    data object Toggle : SitPanelHit
    /** SIT ON OBJECT — sits on the last grabbed object (dimmed while nothing is touched). */
    data object SitObject : SitPanelHit
    /** ALWAYS RUN: ON/OFF — flips the grid-side always-run flag (step 352). */
    data object AlwaysRun : SitPanelHit
    /** Closes the sit view and returns to the teleport view. */
    data object Back : SitPanelHit
}

/**
 * The sit view's layout in panel fractions — the one
 * definition the rasterizer draws and [itemAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (title at y 20, the
 * state line at y 64, the confirmation line at y 100, the
 * toggle at y 144..196, SIT ON OBJECT at y 216..268, the touch
 * ALWAYS RUN toggle at y 288..340 (step 352 — the movement
 * toggle lives with the sit controls, the panel's other
 * locomotion-adjacent actions), the touch hint at y 356
 * when nothing is touched, BACK at y 392..436 — the
 * chat DONE's spot, so the close button sits in the same place
 * across views — and the status line at y 478), so the layout
 * survives any panel size.
 */
object SitPanelLayout {
    /** The toggle — SIT ON GROUND / STAND UP — wide and centred, the two buttons' width. */
    val sitButton = PanelRect(0.2656f, 0.2812f, 0.4688f, 0.1016f)
    /** SIT ON OBJECT — the same width, under the toggle. */
    val objectButton = PanelRect(0.2656f, 0.4219f, 0.4688f, 0.1016f)
    /** ALWAYS RUN — the two buttons' width, under SIT ON OBJECT (step 352). */
    val alwaysRunButton = PanelRect(0.2656f, 0.5625f, 0.4688f, 0.1016f)
    /** BACK — centred, the chat DONE's spot. */
    val backButton = PanelRect(0.3828f, 0.7656f, 0.2344f, 0.0859f)

    fun rect(hit: SitPanelHit): PanelRect = when (hit) {
        SitPanelHit.Toggle -> sitButton
        SitPanelHit.SitObject -> objectButton
        SitPanelHit.AlwaysRun -> alwaysRunButton
        SitPanelHit.Back -> backButton
    }

    /**
     * The item at a click's UV, or null when the click lands on
     * no item (title, state line, hint, gaps, status line). The
     * rects do not overlap, so the first hit is the hit. A
     * non-finite UV is no item, never a crash.
     */
    fun itemAt(u: Float, v: Float): SitPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (sitButton.contains(u, v)) return SitPanelHit.Toggle
        if (objectButton.contains(u, v)) return SitPanelHit.SitObject
        if (alwaysRunButton.contains(u, v)) return SitPanelHit.AlwaysRun
        if (backButton.contains(u, v)) return SitPanelHit.Back
        return null
    }
}

/**
 * One snapshot of the sit view, as the panel draws it.
 * [sit] is the requested pose + the touched target;
 * [alwaysRun] is this login's always-run choice (step
 * 352); [hover]
 * is the loop thread's live hover; [status] is the one-line
 * confirmation / refusal shown at the bottom.
 */
data class SitPanelState(
    val sit: VrSitState = VrSitState.EMPTY,
    /** The walk-to-sit standing for the touched object (step 369), or null — its button reads STOP WALK. */
    val walkToSit: WalkToSitState? = null,
    val alwaysRun: VrAlwaysRun = VrAlwaysRun.EMPTY,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
) {
    // The hover and status never ride a
    // toString (M6 step 523); the sit and
    // walk words stand redacted in place.
    override fun toString(): String =
        "SitPanelState(sit=$sit, " +
            "walkToSit=$walkToSit, " +
            "alwaysRun=$alwaysRun, " +
            "hover=<redacted:${hover != null}>, " +
            "status=<redacted>, " +
            "statusError=$statusError)"
}

/**
 * Renders the sit view into RGBA8 pixels, top row first —
 * the same convention as the form, the keyboard and the chat
 * view, so the upload swizzles R↔B for a BGRA runtime exactly
 * like the copy does. [width] / [height] must be positive (a
 * programming error throws); any size works — the layout is
 * fractional, the font scales with the height. A long status
 * steps down a size so it fits whole (step 334). The font has no
 * lowercase, so values render uppercased.
 */
fun renderSitPanelPixels(
    state: SitPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val titleScale = pxScale(4, height)
    val labelScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred.
    drawTextCentred(
        pixels, width, height, "SIT", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The requested pose, centred under the title — the
    // wearer reads what the avatar is doing without tapping.
    drawTextCentred(
        pixels, width, height, state.sit.stateLine, valueScale,
        width / 2, (0.125f * height).toInt(), VALUE_TEXT,
    )

    // The grid's confirmation, centred under the state line
    // (step 32): "WAITING FOR THE GRID" while the request is
    // unconfirmed, "CONFIRMED BY THE GRID" once the echo
    // agrees, "GRID SAYS ..." when it disagrees. Blank while
    // standing with nothing to confirm, so the view stays
    // quiet there — and the line sits between the state line
    // and the toggle, clear of both.
    if (state.sit.confirmationLine.isNotEmpty()) {
        drawTextCentred(
            pixels, width, height, state.sit.confirmationLine, labelScale,
            width / 2, (0.1953f * height).toInt(), LABEL_TEXT,
        )
    }

    // The toggle: teal, always live — sitting sends the
    // STAND_UP pulse, standing the SIT_ON_GROUND pulse, and a
    // tap while the pulse is in flight re-sends it (the base's
    // retry rule: a lost unreliable packet means the sit did
    // not happen).
    drawSitButton(
        pixels, width, height, state,
        SitPanelLayout.sitButton, state.sit.sitButtonLabel, valueScale, enabled = true,
    )

    // SIT ON OBJECT: teal while an object is touched, dimmed
    // while nothing is — a tap on the dimmed button says
    // TOUCH AN OBJECT FIRST instead of sending (the activity's
    // refusal; the hit still lands here, so the wearer gets
    // the reason, not silence).
    drawSitButton(
        pixels, width, height, state,
        SitPanelLayout.objectButton,
        walkToSitButtonLabel(state.walkToSit, state.sit.touchedObjectLocalId)
            ?: state.sit.objectButtonLabel,
        valueScale,
        enabled = state.sit.touchedObjectLocalId != null,
    )

    // ALWAYS RUN (step 352): teal, always live — the label
    // names the state the grid was last successfully told
    // this login, and a tap sends the opposite first,
    // recording it only after the send succeeds (the sit
    // toggle's discipline), so a failed send never reads
    // as running.
    drawSitButton(
        pixels, width, height, state,
        SitPanelLayout.alwaysRunButton, state.alwaysRun.buttonLabel, valueScale, enabled = true,
    )

    // The touch hint, centred between the buttons and BACK:
    // only while nothing is touched — with a target the
    // button's own label names it, so no hint is owed.
    // The sit-camera line (step 353) shares the hint band:
    // once the grid's approval carries camera offsets the
    // band names them (fitted whole like the status line);
    // before that, the touch hint stands while nothing is
    // touched. The two never compete — a confirmed seat
    // has a touched target, so the hint is already gone.
    if (state.sit.cameraLine.isNotEmpty()) {
        val fittedScale = centredTextScale(state.sit.cameraLine, width, height, 2)
        val shown = state.sit.cameraLine.take(centredTitleMaxChars(width, fittedScale))
        drawTextCentred(
            pixels, width, height, shown, fittedScale,
            width / 2,
            (0.6953f * height).toInt() + (7 * labelScale - 7 * fittedScale) / 2,
            LABEL_TEXT,
        )
    } else if (state.sit.touchedObjectLocalId == null) {
        drawTextCentred(
            pixels, width, height,
            "TOUCH AN OBJECT FIRST",
            labelScale, width / 2, (0.6953f * height).toInt(), LABEL_TEXT,
        )
    }

    // BACK: teal, centred — the chat DONE's spot.
    drawSitButton(
        pixels, width, height, state,
        SitPanelLayout.backButton, "BACK", valueScale, enabled = true,
    )

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 334): these were the last
    // seven panels still clipping the status to its
    // 85-char prefix at the default panel, while every
    // other panel's status steps down (steps 311-325);
    // a status naming grid text (the pay line names the
    // object, the people filter names the query) lost
    // its tail. The line steps down via
    // centredTextScale from base type 2 over the full
    // panel width, capped at that scale's span,
    // vertically centred on the status row; a line of
    // 85 or fewer draws exactly as before, and a longer
    // line clips only at the scale-1 floor (170 held).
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

/** One button of the sit view (the toggle, SIT ON OBJECT, BACK) — dimmed while disabled, teal otherwise. */
private fun drawSitButton(
    pixels: ByteArray,
    width: Int,
    height: Int,
    state: SitPanelState,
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
