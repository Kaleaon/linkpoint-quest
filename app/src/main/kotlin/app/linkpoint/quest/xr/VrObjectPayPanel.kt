package app.linkpoint.quest.xr

import app.linkpoint.core.model.ObjectPayPrice
import kotlin.math.max

/**
 * M6 step 109 — the pay view for an inspected object.
 *
 * A sub-view of the inspector, opened from the inspector's
 * PAY band button: the quick-pay presets the grid sent, a
 * CUSTOM row that opens the keyboard on PAY_OBJECT_AMOUNT,
 * and a SEND band button that confirms the payment. The
 * layout rides the inspector's rows (docs/M6-OBJECT-INSPECT.md):
 * the "TO: <name>" line on its name row, the preset row on
 * its description row, CUSTOM on its owner row, SEND on its
 * band, the status on its status line.
 *
 * The two-tap money discipline is the shell's own: a preset
 * tap selects (tapping the selected one again deselects),
 * CUSTOM opens the keyboard, SEND confirms — the same arm
 * as the object buy (docs/M6-OBJECT-BUY.md). The official
 * viewer's quick-pay buttons pay on one tap; this shell
 * does not.
 *
 * The preset row draws the grid's [ObjectPayPrice.visiblePresetButtons]
 * left to right, four at most: a hidden button (-1) is
 * skipped, a default button (-2) resolves to the trunk's
 * DEFAULT_BUTTONS entry (1 / 5 / 10 / 20), a positive
 * button is drawn as-is. The CUSTOM row is dimmed and inert
 * when the price hides custom amounts; the draft is
 * prefilled with the price's suggested custom amount when
 * the default price is positive, and stands while typed.
 */

/** The pay view's state: the price, the object name, the selection, the draft, the hover, the status. */
data class ObjectPayPanelState(
    val payPrice: ObjectPayPrice,
    val objectName: String,
    val selected: Int? = null,
    val customDraft: String = "",
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
)

/** What a tap on the pay view hit: the back button, a preset, the custom row, or the send button. */
sealed interface ObjectPayPanelHit {
    data object Back : ObjectPayPanelHit
    data class Preset(val index: Int, val amount: Int) : ObjectPayPanelHit
    data object Custom : ObjectPayPanelHit
    data object Send : ObjectPayPanelHit
}

object ObjectPayPanelLayout {
    /** The "TO: <name>" line, on the inspector's name row. */
    val nameRow: PanelRect = ObjectInspectPanelLayout.nameRow

    /** The preset row, on the inspector's description row. */
    private const val PRESET_Y: Float = 0.2266f
    private const val PRESET_HEIGHT: Float = 0.0625f
    private const val PRESET_WIDTH: Float = 0.2090f
    private const val PRESET_GAP: Float = 0.0234f

    /** The CUSTOM row, on the inspector's owner row. */
    val customRow: PanelRect = PanelRect(0.0469f, 0.3672f, 0.9062f, 0.0625f)

    /** The SEND button, full width on the inspector's band. */
    val sendButton: PanelRect = ObjectInspectPanelLayout.refreshButton

    /** The rect of the [index]-th drawn preset button (four at most, left to right). */
    fun presetButton(index: Int): PanelRect = PanelRect(
        0.0469f + index * (PRESET_WIDTH + PRESET_GAP),
        PRESET_Y,
        PRESET_WIDTH,
        PRESET_HEIGHT,
    )

    /**
     * Maps a tap to a hit. [presets] is the price's
     * [ObjectPayPrice.visiblePresetButtons]: a tap on an
     * undrawn slot — the fourth quarter when only two
     * presets are drawn — misses, like the gap between the
     * buttons.
     */
    fun hitAt(u: Float, v: Float, presets: List<Int>): ObjectPayPanelHit? {
        if (ImPanelLayout.backButton.contains(u, v)) return ObjectPayPanelHit.Back
        if (sendButton.contains(u, v)) return ObjectPayPanelHit.Send
        if (customRow.contains(u, v)) return ObjectPayPanelHit.Custom
        for ((index, amount) in presets.withIndex()) {
            if (presetButton(index).contains(u, v)) {
                return ObjectPayPanelHit.Preset(index, amount)
            }
        }
        return null
    }
}

/**
 * Renders the pay view into RGBA8 pixels, top row first —
 * the inspector renderer's convention (the same
 * drawPanelBackground / fillRect / drawText / drawTextCentred
 * helpers, the same scales), so the upload swizzles R↔B for
 * a BGRA runtime exactly like the copy does. [width] /
 * [height] must be positive (a programming error throws);
 * any size works — the layout is fractional, the font scales
 * with the height.
 */
fun renderObjectPayPanelPixels(state: ObjectPayPanelState, width: Int, height: Int): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = ByteArray(width * height * 4)
    val titleScale = pxScale(4, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)
    val linePitch = pxScale(14, height) * 2

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred.
    drawTextCentred(
        pixels, width, height, "PAY", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // "TO: <name>" on the inspector's name row.
    val nameRow = ObjectPayPanelLayout.nameRow
    val nameY = (nameRow.y * height).toInt() + (linePitch - 7 * lineScale) / 2
    drawText(
        pixels, width, height, "TO: ${state.objectName}".take(48), lineScale,
        (nameRow.x * width).toInt(), nameY, LABEL_TEXT,
    )

    // The preset row: the grid's quick-pay buttons, teal
    // while idle, lit while selected (the inventory arms'
    // rule — the wearer sees the selection before tapping
    // SEND) or hovered.
    val presets = state.payPrice.visiblePresetButtons
    for ((index, amount) in presets.withIndex()) {
        val rect = ObjectPayPanelLayout.presetButton(index)
        val (px, py, pw, ph) = intArrayOf(
            (rect.x * width).toInt(),
            (rect.y * height).toInt(),
            (rect.w * width).toInt(),
            (rect.h * height).toInt(),
        )
        val selected = state.selected == amount
        val hovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
        val fill = if (selected || hovered) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, px, py, pw, ph, fill)
        if (selected) {
            drawRectOutline(pixels, width, height, px, py, pw, ph, pxScale(2, height), HOVER_OUTLINE)
        }
        val labelY = py + (ph - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "L$ $amount", valueScale, px + pw / 2, labelY, BUTTON_TEXT)
    }

    // CUSTOM: the custom-amount row, teal while idle, lit
    // while hovered, dimmed while the price hides custom
    // amounts — the tap is inert then (the activity's
    // dispatch guards on the same rule), so the row never
    // promises a keyboard it will not open.
    val customRow = ObjectPayPanelLayout.customRow
    val (cx, cy, cw, ch) = intArrayOf(
        (customRow.x * width).toInt(),
        (customRow.y * height).toInt(),
        (customRow.w * width).toInt(),
        (customRow.h * height).toInt(),
    )
    val customAllowed = state.payPrice.allowCustomAmount
    val customLabel = if (state.customDraft.isBlank()) "CUSTOM: TYPE AMOUNT" else "CUSTOM: L$ ${state.customDraft}"
    val customHovered = state.hover?.let { customRow.contains(it.u, it.v) } ?: false
    val customFill = when {
        !customAllowed -> BUTTON_FILL_BUSY
        customHovered -> BUTTON_FILL_HOVER
        else -> BUTTON_FILL
    }
    fillRect(pixels, width, height, cx, cy, cw, ch, customFill)
    if (customHovered && customAllowed) {
        drawRectOutline(pixels, width, height, cx, cy, cw, ch, pxScale(2, height), HOVER_OUTLINE)
    }
    val customY = cy + (ch - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, customLabel, valueScale, cx + cw / 2, customY, BUTTON_TEXT)

    // BACK: teal, centred under the rows.
    val (bx, by, bw, bh) = intArrayOf(
        (ImPanelLayout.backButton.x * width).toInt(),
        (ImPanelLayout.backButton.y * height).toInt(),
        (ImPanelLayout.backButton.w * width).toInt(),
        (ImPanelLayout.backButton.h * height).toInt(),
    )
    val backHovered = state.hover?.let { ImPanelLayout.backButton.contains(it.u, it.v) } ?: false
    fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (backHovered) {
        drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
    }
    val backY = by + (bh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)

    // SEND: full width in the band. Teal while an amount is
    // sendable, dimmed while none is — the label reads "PAY"
    // then, so the button never promises a send it will not
    // make — and the label carries the amount while one is,
    // so the confirm's price is the price on the button.
    val amount = objectPayAmountToSend(state.selected, state.customDraft)
    val sendButton = ObjectPayPanelLayout.sendButton
    val (sx, sy, sw, sh) = intArrayOf(
        (sendButton.x * width).toInt(),
        (sendButton.y * height).toInt(),
        (sendButton.w * width).toInt(),
        (sendButton.h * height).toInt(),
    )
    val sendLabel = if (amount != null) "PAY L$ $amount" else "PAY"
    val sendHovered = state.hover?.let { sendButton.contains(it.u, it.v) } ?: false
    val sendFill = when {
        amount == null -> BUTTON_FILL_BUSY
        sendHovered -> BUTTON_FILL_HOVER
        else -> BUTTON_FILL
    }
    fillRect(pixels, width, height, sx, sy, sw, sh, sendFill)
    if (sendHovered && amount != null) {
        drawRectOutline(pixels, width, height, sx, sy, sw, sh, pxScale(2, height), HOVER_OUTLINE)
    }
    val sendY = sy + (sh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, sendLabel, valueScale, sx + sw / 2, sendY, BUTTON_TEXT)

    // The status line, centred at the bottom — red when it is an error.
    if (state.status.isNotEmpty()) {
        val maxStatusChars = max(1, width / (6 * statusScale))
        val shown = state.status.uppercase().take(maxStatusChars)
        drawTextCentred(
            pixels, width, height, shown, statusScale,
            width / 2, (0.935f * height).toInt(),
            if (state.statusError) STATUS_ERROR else STATUS_TEXT,
        )
    }
    return pixels
}
