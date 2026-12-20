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

/**
 * How many wrapped "TO: <name>" lines the pay view draws
 * (step 261 — docs/M6-OBJECT-PAY-NAME-WRAP.md): the name
 * row plus the free row under it, clear of the preset row.
 * Two lines at the row's width carry any grid object name
 * (63 chars + the label) whole.
 */
const val OBJECT_PAY_NAME_MAX_LINES: Int = 2

/**
 * The "TO: <name>" line wrapped whole (step 261): the
 * readers' wrapper ([wrapDialogMessage] — own line breaks
 * stand, a long word hard-splits) over the label + name,
 * a blank name reading "-" like the inspector's NAME row.
 * The view used to clip the line to a hardcoded 48-char
 * prefix — the only fixed-count clip in the quest
 * renderers — hiding a long vendor name's tail on the
 * very view that confirms who gets paid, though the row
 * fits far more.
 */
fun objectPayNameLines(objectName: String, maxChars: Int): List<String> =
    wrapDialogMessage("TO: ${objectName.ifBlank { "-" }}", maxChars)

/**
 * The name row's width in characters at this panel size
 * (step 261) — the renderer's own row math, shared so
 * the wrap never breaks at a different width than the
 * draw (the chat log's shape, step 260).
 */
fun objectPayNameMaxChars(width: Int, height: Int): Int {
    val lineScale = pxScale(2, height)
    val lw = (ObjectPayPanelLayout.nameRow.w * width).toInt()
    return max(1, lw / (6 * lineScale))
}

/** The pay view's state: the price, the object name, the selection, the draft, the hover, the status. */
data class ObjectPayPanelState(
    val payPrice: ObjectPayPrice,
    val objectName: String,
    val selected: Int? = null,
    val customDraft: String = "",
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
) {
    // The pay prices, object name, typed amount
    // draft and status never ride a toString (M6
    // step 512).
    override fun toString(): String =
        "ObjectPayPanelState(payPrice=<redacted>, " +
            "objectName=<redacted>, " +
            "selected=${if (selected == null) null else "<redacted>"}, " +
            "customDraft=<redacted>, hover=$hover, " +
            "status=<redacted>, statusError=$statusError)"
}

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
    val pixels = panelPixelBuffer(width, height)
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

    // "TO: <name>" wrapped whole on the inspector's name
    // row and the free row under it (step 261 — the view
    // used to clip it to a hardcoded 48-char prefix, so a
    // long vendor name's tail was unreachable on the view
    // that confirms who gets paid). At most
    // OBJECT_PAY_NAME_MAX_LINES lines draw, clear of the
    // preset row below; a short name draws exactly as
    // before, on the name row alone.
    val nameRow = ObjectPayPanelLayout.nameRow
    val nameY = (nameRow.y * height).toInt() + (linePitch - 7 * lineScale) / 2
    objectPayNameLines(state.objectName, objectPayNameMaxChars(width, height))
        .take(OBJECT_PAY_NAME_MAX_LINES)
        .forEachIndexed { i, line ->
            if (line.isEmpty()) return@forEachIndexed
            drawText(
                pixels, width, height, line, lineScale,
                (nameRow.x * width).toInt(), nameY + i * linePitch, LABEL_TEXT,
            )
        }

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
        // The preset label fits whole (step 339): the
        // cell holds only 12 chars at value type at the
        // default panel, while a grid preset amount is a
        // positive Int, so "L$ " plus ten digits ran a
        // character past both cell edges bare. It steps
        // down via centredTextScale from base type 3
        // over the cell width; 12 or fewer draws exactly
        // as before, longer whole at the smaller size.
        val presetLabel = "L$ $amount"
        val presetScale = centredTextScale(presetLabel, pw, height, 3)
        val labelY = py + (ph - 7 * presetScale) / 2
        drawTextCentred(
            pixels, width, height,
            presetLabel.take(centredTitleMaxChars(pw, presetScale)),
            presetScale, px + pw / 2, labelY, BUTTON_TEXT,
        )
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
