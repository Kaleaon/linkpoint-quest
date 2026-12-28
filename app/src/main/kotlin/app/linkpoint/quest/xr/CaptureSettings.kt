package app.linkpoint.quest.xr

import app.linkpoint.core.tracking.CapabilityState
import app.linkpoint.core.tracking.CaptureToggles
import app.linkpoint.core.tracking.PoseCalibration
import kotlin.math.max

/**
 * M5 step 4 — the capture-settings view (docs/M5-CAPTURE-TOGGLE.md).
 *
 * Pure Kotlin, no Android imports: the in-viewer toggle for eye
 * tracking and face tracking. The login panel's CAPTURE button
 * switches the panel to this view — the same quad swapchain, the
 * same panel geometry, the same laser + trigger-click pointer
 * (PanelPointer), so no native change rides this step — and DONE
 * returns to the form. The pattern is the VR keyboard's (M4 step
 * 5): one more view on the same panel.
 *
 * The layout is the single source of truth for both the pixels
 * and the hit test, the same discipline as the form and the
 * keyboard: [CaptureSettingsLayout] owns the row rects in panel
 * fractions, the rasterizer draws them, and
 * [CaptureSettingsLayout.itemAt] maps a click's UV to the item —
 * so the drawn view and the clickable view can never drift. The
 * rows share the panel palette + the 5×7 font with the form
 * (PanelPixels.kt).
 *
 * Three rows, one per toggle in [CaptureToggles]: eye bones (my
 * eyes move my avatar), LookAt (others see where I look), face
 * (my face moves my avatar). A row whose capability is not
 * PRESENT cannot be turned on — the press is ignored and the row
 * says why (NO HEADSET / NO PERMISSION) — so the viewer never
 * presents a capture source it does not have, and a toggle
 * flipped on a Quest 2/3/3S stays off with the reason visible.
 * The stored toggle is the wearer's preference; the frame loop
 * consumes the effective value ([CaptureToggles.effective]).
 *
 * A fourth row, CALIBRATE, is not a toggle: it takes the pose
 * calibration (docs/M3-CALIBRATION.md) — the wearer faces their
 * chosen forward and taps it, and the grid-facing body yaw is
 * re-based onto that facing. It needs a live head pose, not a
 * capability, so it is always tappable; with no solved frame
 * yet the press reports NO HEAD TRACKING YET on the status line
 * instead of calibrating. The row shows the calibration's state
 * (NOT SET, or SET with the offset in degrees).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One clickable item of the capture view — a toggle row, the calibrate row, or DONE. */
enum class CaptureSettingsItem {
    EYE_BONES,
    EYE_LOOK_AT,
    FACE,
    HAND,
    BODY,
    CALIBRATE,
    DONE,
}

/**
 * The capture view's layout in panel fractions — the one definition
 * the rasterizer draws and [itemAt] hit-tests. The panel is
 * 1024×512 by default (VrPanelGeometry.DEFAULT); the fractions
 * are the 1024×512 pixel layout (title at y 20, hint at y 64,
 * three toggle rows at y 123 / 193 / 263, the calibrate row at
 * y 333, DONE at y 398..442, the status line at y 477), so the
 * layout survives any panel size. A row is the full panel width,
 * so the whole row — box, label, state — is clickable, not just
 * the box.
 */
object CaptureSettingsLayout {
    // M6 step 914: five toggle rows + calibrate share the
    // band — rows compress again (40px at 512, 4px gaps)
    // so calibrate/DONE/status never move.
    val eyeBonesRow = PanelRect(0.0469f, 0.1953f, 0.9062f, 0.0781f)
    val eyeLookAtRow = PanelRect(0.0469f, 0.2813f, 0.9062f, 0.0781f)
    val faceRow = PanelRect(0.0469f, 0.3672f, 0.9062f, 0.0781f)
    val handRow = PanelRect(0.0469f, 0.4531f, 0.9062f, 0.0781f)
    val bodyRow = PanelRect(0.0469f, 0.5391f, 0.9062f, 0.0781f)
    val calibrateRow = PanelRect(0.0469f, 0.6250f, 0.9062f, 0.1074f)
    val doneButton = PanelRect(0.3828f, 0.7773f, 0.2344f, 0.0859f)

    /** The checkbox box drawn inside a row (40×40 at 1024×512). */
    fun boxRect(row: PanelRect): PanelRect =
        PanelRect(row.x, row.y + (row.h - 0.0781f) / 2f, 0.0391f, 0.0781f)

    /** The label drawn next to a row's box. */
    fun label(item: CaptureSettingsItem): String = when (item) {
        CaptureSettingsItem.EYE_BONES -> "EYE BONES"
        CaptureSettingsItem.EYE_LOOK_AT -> "LOOKAT"
        CaptureSettingsItem.FACE -> "FACE"
        CaptureSettingsItem.HAND -> "HANDS"
        CaptureSettingsItem.BODY -> "BODY"
        CaptureSettingsItem.CALIBRATE -> "CALIBRATE"
        CaptureSettingsItem.DONE -> ""
    }

    /** The description drawn under a row's label. */
    fun description(item: CaptureSettingsItem): String = when (item) {
        CaptureSettingsItem.EYE_BONES -> "MY EYES MOVE MY AVATAR"
        CaptureSettingsItem.EYE_LOOK_AT -> "OTHERS SEE WHERE I LOOK"
        CaptureSettingsItem.FACE -> "MY FACE MOVES MY AVATAR"
        CaptureSettingsItem.HAND -> "MY HANDS MOVE MY AVATAR"
        CaptureSettingsItem.BODY -> "MY BODY MOVES MY AVATAR"
        CaptureSettingsItem.CALIBRATE -> "FACE FORWARD, THEN TAP"
        CaptureSettingsItem.DONE -> ""
    }

    fun rect(item: CaptureSettingsItem): PanelRect = when (item) {
        CaptureSettingsItem.EYE_BONES -> eyeBonesRow
        CaptureSettingsItem.EYE_LOOK_AT -> eyeLookAtRow
        CaptureSettingsItem.FACE -> faceRow
        CaptureSettingsItem.HAND -> handRow
        CaptureSettingsItem.BODY -> bodyRow
        CaptureSettingsItem.CALIBRATE -> calibrateRow
        CaptureSettingsItem.DONE -> doneButton
    }

    /**
     * The item at a click's UV, or null when the click lands on
     * no item (title, hint, gaps, status line). The rects do not
     * overlap, so the first hit is the hit. A non-finite UV is
     * no item, never a crash.
     */
    fun itemAt(u: Float, v: Float): CaptureSettingsItem? {
        if (!u.isFinite() || !v.isFinite()) return null
        return CaptureSettingsItem.entries.firstOrNull { rect(it).contains(u, v) }
    }
}

/**
 * One snapshot of the capture view, as the panel draws it.
 * [toggles] is the wearer's stored preference (not the effective
 * value — the view shows what the wearer asked for, and the
 * capability next to it says whether it takes effect);
 * [eyeCapability] / [faceCapability] are the probed three-state
 * facts. [calibration] is the current pose calibration (NONE
 * until the wearer taps CALIBRATE). [hover] is the loop
 * thread's live hover. [status] is the one-line confirmation /
 * refusal shown at the bottom.
 */
data class CaptureSettingsState(
    val toggles: CaptureToggles = CaptureToggles.DEFAULT,
    val eyeCapability: CapabilityState = CapabilityState.ABSENT,
    val faceCapability: CapabilityState = CapabilityState.ABSENT,
    val handCapability: CapabilityState = CapabilityState.ABSENT,
    val bodyCapability: CapabilityState = CapabilityState.ABSENT,
    val calibration: PoseCalibration = PoseCalibration.NONE,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
) {
    // The calibration yaw, hover and status
    // never ride a toString (M6 step 518).
    override fun toString(): String =
        "CaptureSettingsState(toggles=$toggles, " +
            "eyeCapability=$eyeCapability, " +
            "faceCapability=$faceCapability, " +
            "handCapability=$handCapability, " +
            "bodyCapability=$bodyCapability, " +
            "calibration=<redacted>, " +
            "hover=<redacted:${hover != null}>, " +
            "status=<redacted>, " +
            "statusError=$statusError)"
}

/**
 * One toggle press becomes the wearer's new stored toggles — or
 * the unchanged toggles when the capability is not PRESENT, so a
 * press on a row the headset cannot do is a refusal, never a
 * silent on. The caller persists the result and reports the
 * refusal on the status line.
 */
fun toggleEyeBones(toggles: CaptureToggles, eyeCapability: CapabilityState): CaptureToggles =
    if (eyeCapability == CapabilityState.PRESENT) toggles.withEyeBones(!toggles.eyeBones) else toggles

fun toggleEyeLookAt(toggles: CaptureToggles, eyeCapability: CapabilityState): CaptureToggles =
    if (eyeCapability == CapabilityState.PRESENT) toggles.withEyeLookAt(!toggles.eyeLookAt) else toggles

fun toggleFace(toggles: CaptureToggles, faceCapability: CapabilityState): CaptureToggles =
    if (faceCapability == CapabilityState.PRESENT) toggles.withFace(!toggles.face) else toggles

fun toggleHand(toggles: CaptureToggles, handCapability: CapabilityState): CaptureToggles =
    if (handCapability == CapabilityState.PRESENT) toggles.withHand(!toggles.hand) else toggles

fun toggleBody(toggles: CaptureToggles, bodyCapability: CapabilityState): CaptureToggles =
    if (bodyCapability == CapabilityState.PRESENT) toggles.withBody(!toggles.body) else toggles

/** The short reason a row cannot be turned on, or null when it can. */
fun captureUnavailableReason(capability: CapabilityState): String? = when (capability) {
    CapabilityState.PRESENT -> null
    CapabilityState.ABSENT -> "NO HEADSET"
    CapabilityState.PERMISSION_DENIED -> "NO PERMISSION"
}

/**
 * Renders the capture view into RGBA8 pixels, top row first —
 * the same convention as the form and the keyboard, so the
 * upload swizzles R↔B for a BGRA runtime exactly like the copy
 * does. [width] / [height] must be positive (a programming error
 * throws); any size works — the layout is fractional, the font
 * scales with the height. A long status steps down a size
 * so it fits whole (step 334).
 */
fun renderCaptureSettingsPixels(
    state: CaptureSettingsState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val titleScale = pxScale(4, height)
    val labelScale = pxScale(2, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred, + the opt-in hint under it.
    drawTextCentred(
        pixels, width, height, "CAPTURE SETTINGS", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )
    drawTextCentred(
        pixels, width, height, "ALL OFF UNTIL YOU TURN THEM ON", labelScale,
        width / 2, (0.125f * height).toInt(), LABEL_TEXT,
    )

    // The three toggle rows: box + check + label + description +
    // the state at the right edge (ON / OFF / NO HEADSET /
    // NO PERMISSION).
    drawToggleRow(pixels, width, height, state, CaptureSettingsItem.EYE_BONES, state.toggles.eyeBones, state.eyeCapability, labelScale)
    drawToggleRow(pixels, width, height, state, CaptureSettingsItem.EYE_LOOK_AT, state.toggles.eyeLookAt, state.eyeCapability, labelScale)
    drawToggleRow(pixels, width, height, state, CaptureSettingsItem.FACE, state.toggles.face, state.faceCapability, labelScale)
    drawToggleRow(pixels, width, height, state, CaptureSettingsItem.HAND, state.toggles.hand, state.handCapability, labelScale)
    drawToggleRow(pixels, width, height, state, CaptureSettingsItem.BODY, state.toggles.body, state.bodyCapability, labelScale)

    // The CALIBRATE row: no box — a tap takes the calibration
    // from the live head pose, so the row shows the label +
    // description + the calibration's state at the right edge
    // (NOT SET, or SET with the offset in degrees).
    drawCalibrateRow(pixels, width, height, state, labelScale)

    // The DONE button.
    val (x0, y0, w, h) = rectPx(CaptureSettingsLayout.doneButton, width, height)
    val isHovered = state.hover?.let { CaptureSettingsLayout.doneButton.contains(it.u, it.v) } ?: false
    fillRect(pixels, width, height, x0, y0, w, h, if (isHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (isHovered) {
        drawRectOutline(pixels, width, height, x0, y0, w, h, pxScale(2, height), HOVER_OUTLINE)
    }
    val textY = y0 + (h - 7 * labelScale) / 2
    drawTextCentred(pixels, width, height, "DONE", labelScale, x0 + w / 2, textY, BUTTON_TEXT)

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

private fun rectPx(rect: PanelRect, width: Int, height: Int): IntArray {
    return intArrayOf(
        (rect.x * width).toInt(),
        (rect.y * height).toInt(),
        (rect.w * width).toInt(),
        (rect.h * height).toInt(),
    )
}

private fun drawToggleRow(
    pixels: ByteArray, width: Int, height: Int,
    state: CaptureSettingsState, item: CaptureSettingsItem,
    on: Boolean, capability: CapabilityState, labelScale: Int,
) {
    val row = CaptureSettingsLayout.rect(item)
    val box = CaptureSettingsLayout.boxRect(row)
    val (bx0, by0, bw, bh) = rectPx(box, width, height)
    val isHovered = state.hover?.let { row.contains(it.u, it.v) } ?: false
    val available = capability == CapabilityState.PRESENT
    // The box: hover lightens the fill; unavailable rows draw
    // the outline only, so an unflippable row reads as dead.
    if (available) {
        fillRect(pixels, width, height, bx0, by0, bw, bh, if (isHovered) BOX_FILL_HOVER else BOX_FILL)
    }
    drawRectOutline(pixels, width, height, bx0, by0, bw, bh, pxScale(1, height), BOX_BORDER)
    if (isHovered && available) {
        drawRectOutline(pixels, width, height, bx0, by0, bw, bh, pxScale(2, height), HOVER_OUTLINE)
    }
    if (on && available) {
        // A teal X inside the box (the form's checkbox mark).
        val inset = pxScale(5, height)
        val thick = pxScale(2, height)
        val inner = minOf(bw, bh) - 2 * inset
        for (i in 0 until inner) {
            fillRect(pixels, width, height, bx0 + inset + i, by0 + inset + i, thick, thick, BORDER)
            fillRect(pixels, width, height, bx0 + inset + inner - 1 - i, by0 + inset + i, thick, thick, BORDER)
        }
    }
    // The label + description, right of the box.
    val labelX = (0.1172f * width).toInt()
    val labelY = by0 + (bh - 7 * labelScale) / 2 - pxScale(8, height)
    drawText(pixels, width, height, CaptureSettingsLayout.label(item), labelScale, labelX, labelY, LABEL_TEXT)
    drawText(pixels, width, height, CaptureSettingsLayout.description(item), labelScale, labelX, labelY + pxScale(14, height), LABEL_TEXT)
    // The state at the right edge: ON in teal, OFF plain, and
    // the refusal reason when the row cannot be turned on.
    val reason = captureUnavailableReason(capability)
    val stateText = reason ?: if (on) "ON" else "OFF"
    val stateColor = when {
        reason == null && on -> BORDER
        reason != null && capability == CapabilityState.PERMISSION_DENIED -> STATUS_ERROR
        else -> LABEL_TEXT
    }
    val stateW = textWidth(stateText, labelScale)
    val stateX = (0.9531f * width).toInt() - stateW
    val stateY = by0 + (bh - 7 * labelScale) / 2
    drawText(pixels, width, height, stateText, labelScale, stateX, stateY, stateColor)
}

/**
 * The CALIBRATE row: no checkbox — a tap takes the calibration
 * from the live head pose. The row reads as a button (hover
 * fill + outline), with the label + description on the left and
 * the calibration's state at the right edge: NOT SET, or SET
 * with the offset in degrees (teal when set, like a toggle ON).
 */
private fun drawCalibrateRow(
    pixels: ByteArray, width: Int, height: Int,
    state: CaptureSettingsState, labelScale: Int,
) {
    val row = CaptureSettingsLayout.calibrateRow
    val (x0, y0, w, h) = rectPx(row, width, height)
    val isHovered = state.hover?.let { row.contains(it.u, it.v) } ?: false
    if (isHovered) {
        fillRect(pixels, width, height, x0, y0, w, h, BOX_FILL_HOVER)
        drawRectOutline(pixels, width, height, x0, y0, w, h, pxScale(2, height), HOVER_OUTLINE)
    }
    val labelX = x0 + pxScale(2, height)
    val labelY = y0 + (h - 7 * labelScale) / 2 - pxScale(8, height)
    drawText(pixels, width, height, CaptureSettingsLayout.label(CaptureSettingsItem.CALIBRATE), labelScale, labelX, labelY, LABEL_TEXT)
    drawText(pixels, width, height, CaptureSettingsLayout.description(CaptureSettingsItem.CALIBRATE), labelScale, labelX, labelY + pxScale(14, height), LABEL_TEXT)
    val calibration = state.calibration
    val stateText = if (calibration.isSet) "SET ${calibration.degrees()} DEG" else "NOT SET"
    val stateColor = if (calibration.isSet) BORDER else LABEL_TEXT
    val stateW = textWidth(stateText, labelScale)
    val stateX = (0.9531f * width).toInt() - stateW
    val stateY = y0 + (h - 7 * labelScale) / 2
    drawText(pixels, width, height, stateText, labelScale, stateX, stateY, stateColor)
}
