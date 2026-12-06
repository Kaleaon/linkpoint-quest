package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 29 — the script dialog view
 * (docs/M6-SCRIPT-DIALOG.md).
 *
 * Pure Kotlin, no Android imports: the dialog queue step 29's
 * model built ([VrScriptDialogs]) becomes something the
 * wearer can read and answer while in-world. The panel is the
 * same quad swapchain, the same panel geometry, the same laser
 * + trigger-click pointer as the form, the keyboard, the
 * capture view, the chat view and the rest — no native change
 * rides this step.
 *
 * The view: the object the dialog comes from, its message,
 * and the answer — a three-column grid of the dialog's
 * buttons (twelve at most, llDialog's cap), or, for a textbox
 * dialog, the chat view's composer + SEND on the dialog's
 * channel. IGNORE (top-right) dismisses the dialog in both
 * shapes — dismissing sends nothing, the viewer's ignore
 * path — and the next queued dialog shows in its place, or
 * the panel falls back to whatever view was open before the
 * dialog arrived. The layout is the single source of truth
 * for both the pixels and the hit test, the same discipline
 * as the form, the keyboard and the capture view:
 * [ScriptDialogPanelLayout] owns the rects in panel
 * fractions, the rasterizer draws them, and
 * [ScriptDialogPanelLayout.hitAt] maps a click's UV to the
 * hit — so the drawn view and the clickable view can never
 * drift.
 *
 * The message wraps to the panel's width ([wrapDialogMessage])
 * instead of clipping to a prefix: a script's prompt is the
 * thing being answered, so its tail matters. A button dialog
 * shows the first five message lines (the grid below them
 * needs the room); a textbox dialog shows the first eight
 * (its composer is one row, not a grid). llDialog caps a
 * message at 512 bytes, so eight lines at the panel's width
 * covers it; a button dialog's longer tail clips after five
 * lines, and the doc says so — the flat viewer scrolls, this
 * panel does not (yet).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many message lines a button dialog shows — the grid below needs the room. */
const val SCRIPT_DIALOG_BUTTON_MESSAGE_LINES: Int = 5

/** How many message lines a textbox dialog shows — its composer is one row, not a grid. */
const val SCRIPT_DIALOG_TEXT_MESSAGE_LINES: Int = 8

/**
 * One snapshot of the script dialog view, as the panel draws
 * it. [entry] is the queued dialog the panel shows (the
 * queue's current, or null when the queue cleared under it —
 * the activity falls back, never a dead view). [draft] is the
 * textbox dialog's unsent text and [cursor] its caret (0 is
 * before the first character, [draft].length is after the
 * last; out of range clamps in the rasterizer) — ignored for
 * a button dialog, which has no composer. [hover] is the loop
 * thread's live hover. [status] is the one-line confirmation
 * / refusal shown at the bottom.
 */
data class ScriptDialogPanelState(
    val entry: ScriptDialogEntry? = null,
    val draft: String = "",
    val cursor: Int = 0,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
)

/** One hit of the script dialog view — a button, the textbox composer, SEND, or IGNORE. */
sealed interface ScriptDialogPanelHit {
    /** A tap on the [index]-th button, in wire order — answers the dialog with it. */
    data class Button(val index: Int) : ScriptDialogPanelHit
    /** A tap on the textbox composer — opens the VR keyboard on the dialog draft. */
    object Composer : ScriptDialogPanelHit
    /** Sends the textbox draft on the dialog's channel (a blank draft sends "true"). */
    object Send : ScriptDialogPanelHit
    /** Dismisses the dialog — sends nothing, shows the next queued dialog or falls back. */
    object Ignore : ScriptDialogPanelHit
    /**
     * Mutes the dialog's object (M6 step 35, docs/M6-MUTE.md):
     * the object joins this login's mute set, its queued
     * dialogs drop, and the grid records the mute — future
     * dialogs from it never enqueue.
     */
    object Mute : ScriptDialogPanelHit
}

/**
 * The script dialog view's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (title at y 20, the
 * FROM line at y 48, the message at y 76..300, the button grid
 * at y 232..448, the textbox composer + SEND at y 320..372,
 * IGNORE top-right at y 12..44, the status line at y 478), so
 * the layout survives any panel size. The composer + SEND are
 * the chat view's rects ([ChatPanelLayout.composerBox] /
 * [ChatPanelLayout.sendButton]) — one composer shape, so the
 * two can never drift.
 */
object ScriptDialogPanelLayout {
    /** The FROM line — one line at 14 px type, the object + owner. */
    val fromArea = PanelRect(0.0469f, 0.0938f, 0.9062f, 0.0547f)
    /** The message lines' area — eight lines at 28 px pitch, 14 px type. */
    val messageArea = PanelRect(0.0469f, 0.1484f, 0.9062f, 0.4375f)
    /** IGNORE — top-right, clear of the centred title; dismisses the dialog, sends nothing. */
    val ignoreButton = PanelRect(0.8594f, 0.0234f, 0.1172f, 0.0625f)
    /**
     * MUTE — top row, left of IGNORE, the same size; mutes
     * the dialog's object (M6 step 35, docs/M6-MUTE.md).
     * The question view wears the same rect, so the wearer's
     * hand finds the mute in the same place on both views.
     */
    val muteButton = PanelRect(0.7344f, 0.0234f, 0.1172f, 0.0625f)

    /** One button cell of the three-column grid — twelve cells, row-major. */
    fun buttonRect(index: Int): PanelRect? {
        if (index < 0 || index >= SCRIPT_DIALOG_MAX_BUTTONS) return null
        val col = index % 3
        val row = index / 3
        val x = 0.0469f + col * 0.3056f
        val y = 0.4531f + row * 0.1094f
        return PanelRect(x, y, 0.2940f, 0.0938f)
    }

    /**
     * The dialog hit at a click's UV, or null when the click
     * lands on no hit (title, message, gaps, status line).
     * IGNORE wins over everything — the rects do not overlap,
     * so the order is only a guard. A cell past the dialog's
     * buttons is no hit: an empty cell is not a button. A
     * non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float, entry: ScriptDialogEntry): ScriptDialogPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (muteButton.contains(u, v)) return ScriptDialogPanelHit.Mute
        if (ignoreButton.contains(u, v)) return ScriptDialogPanelHit.Ignore
        if (entry.isTextBox) {
            if (ChatPanelLayout.composerBox.contains(u, v)) return ScriptDialogPanelHit.Composer
            if (ChatPanelLayout.sendButton.contains(u, v)) return ScriptDialogPanelHit.Send
            return null
        }
        for (index in entry.buttons.indices) {
            val rect = buttonRect(index) ?: continue
            if (rect.contains(u, v)) return ScriptDialogPanelHit.Button(index)
        }
        return null
    }
}

/**
 * Renders the script dialog view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard, the
 * capture view, the chat view, the IM view, the group view
 * and the offer view, so the upload swizzles R↔B for a BGRA
 * runtime exactly like the copy does. [width] / [height] must
 * be positive (a programming error throws); any size works —
 * the layout is fractional, the font scales with the height.
 *
 * The title names the view ("SCRIPT DIALOG"); the FROM line
 * names the object (plus its owner when the grid sent one);
 * the message wraps to the panel's width — five lines for a
 * button dialog, eight for a textbox — and a blank message
 * reads "—", never an empty panel. A button dialog draws its
 * buttons in the three-column grid, teal with a hover outline,
 * the label as the script wrote it; an empty cell draws
 * nothing, so a one-button dialog shows one button. A textbox
 * dialog draws the chat view's composer (the draft windowed
 * to the cursor, with the caret, "TAP TO TYPE" while empty)
 * and SEND — teal even while the draft is blank, because a
 * blank draft sends "true" (a real answer, not nothing). A
 * status longer than the panel clips to its centred prefix.
 * With no dialog queued the view draws its empty hint, so an
 * empty queue reads as empty, never as a broken panel.
 */
fun renderScriptDialogPanelPixels(
    state: ScriptDialogPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = ByteArray(width * height * 4)
    val titleScale = pxScale(4, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred.
    drawTextCentred(
        pixels, width, height, "SCRIPT DIALOG", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // IGNORE: teal, top-right — dismisses the dialog, sends nothing.
    val (ix, iy, iw, ih) = intArrayOf(
        (ScriptDialogPanelLayout.ignoreButton.x * width).toInt(),
        (ScriptDialogPanelLayout.ignoreButton.y * height).toInt(),
        (ScriptDialogPanelLayout.ignoreButton.w * width).toInt(),
        (ScriptDialogPanelLayout.ignoreButton.h * height).toInt(),
    )
    val ignoreHovered = state.hover?.let { ScriptDialogPanelLayout.ignoreButton.contains(it.u, it.v) } ?: false
    fillRect(pixels, width, height, ix, iy, iw, ih, if (ignoreHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (ignoreHovered) {
        drawRectOutline(pixels, width, height, ix, iy, iw, ih, pxScale(2, height), HOVER_OUTLINE)
    }
    val ignoreY = iy + (ih - 7 * lineScale) / 2
    drawTextCentred(pixels, width, height, "IGNORE", lineScale, ix + iw / 2, ignoreY, BUTTON_TEXT)

    // MUTE: teal, top row left of IGNORE — mutes the
    // dialog's object (M6 step 35, docs/M6-MUTE.md).
    val (mx0, my0, mw0, mh0) = intArrayOf(
        (ScriptDialogPanelLayout.muteButton.x * width).toInt(),
        (ScriptDialogPanelLayout.muteButton.y * height).toInt(),
        (ScriptDialogPanelLayout.muteButton.w * width).toInt(),
        (ScriptDialogPanelLayout.muteButton.h * height).toInt(),
    )
    val muteHovered = state.hover?.let { ScriptDialogPanelLayout.muteButton.contains(it.u, it.v) } ?: false
    fillRect(pixels, width, height, mx0, my0, mw0, mh0, if (muteHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (muteHovered) {
        drawRectOutline(pixels, width, height, mx0, my0, mw0, mh0, pxScale(2, height), HOVER_OUTLINE)
    }
    val muteY = my0 + (mh0 - 7 * lineScale) / 2
    drawTextCentred(pixels, width, height, "MUTE", lineScale, mx0 + mw0 / 2, muteY, BUTTON_TEXT)

    val entry = state.entry
    if (entry == null) {
        drawTextCentred(
            pixels, width, height, "NO DIALOGS WAITING", lineScale,
            width / 2, (0.30f * height).toInt(), LABEL_TEXT,
        )
    } else {
        // FROM: the object, plus its owner when the grid sent
        // one — the grid's own words, never an invented name.
        val (fx, fy, fw) = intArrayOf(
            (ScriptDialogPanelLayout.fromArea.x * width).toInt(),
            (ScriptDialogPanelLayout.fromArea.y * height).toInt(),
            (ScriptDialogPanelLayout.fromArea.w * width).toInt(),
        )
        val fromMaxChars = max(1, fw / (6 * lineScale))
        val from = buildString {
            append("FROM: ${entry.objectName.ifBlank { "Object" }}")
            if (entry.ownerName.isNotBlank()) append(" — ${entry.ownerName}")
        }
        drawText(
            pixels, width, height, from.take(fromMaxChars),
            lineScale, fx, fy, VALUE_TEXT,
        )

        // The message, wrapped to the panel's width — five
        // lines under the grid, eight under the composer.
        val (mx, my, mw) = intArrayOf(
            (ScriptDialogPanelLayout.messageArea.x * width).toInt(),
            (ScriptDialogPanelLayout.messageArea.y * height).toInt(),
            (ScriptDialogPanelLayout.messageArea.w * width).toInt(),
        )
        val messageMaxChars = max(1, mw / (6 * lineScale))
        val maxLines = if (entry.isTextBox) SCRIPT_DIALOG_TEXT_MESSAGE_LINES else SCRIPT_DIALOG_BUTTON_MESSAGE_LINES
        val wrapped = wrapDialogMessage(entry.message, messageMaxChars).take(maxLines)
        val linePitch = pxScale(14, height) * 2
        val shown = if (wrapped.isEmpty() || wrapped.all { it.isEmpty() }) listOf("—") else wrapped
        shown.forEachIndexed { i, line ->
            val y = my + i * linePitch + (linePitch - 7 * lineScale) / 2
            drawText(pixels, width, height, line, lineScale, mx, y, VALUE_TEXT)
        }

        if (entry.isTextBox) {
            // The composer box: the draft, windowed to the
            // cursor, with the caret — the chat view's shape,
            // so the two can never drift. SEND is teal even
            // while the draft is blank: a blank draft sends
            // "true", a real answer, not nothing.
            val (cx, cy, cw, ch) = intArrayOf(
                (ChatPanelLayout.composerBox.x * width).toInt(),
                (ChatPanelLayout.composerBox.y * height).toInt(),
                (ChatPanelLayout.composerBox.w * width).toInt(),
                (ChatPanelLayout.composerBox.h * height).toInt(),
            )
            val composerHovered = state.hover?.let { ChatPanelLayout.composerBox.contains(it.u, it.v) } ?: false
            fillRect(pixels, width, height, cx, cy, cw, ch, if (composerHovered) BOX_FILL_HOVER else BOX_FILL)
            drawRectOutline(pixels, width, height, cx, cy, cw, ch, pxScale(1, height), BOX_BORDER)
            if (composerHovered) {
                drawRectOutline(pixels, width, height, cx, cy, cw, ch, pxScale(2, height), HOVER_OUTLINE)
            }
            val padding = max(2, (8 * width + 512) / 1024)
            val valueY = cy + (ch - 7 * valueScale) / 2
            val maxChars = max(0, (cw - 2 * padding) / (6 * valueScale))
            val cursor = state.cursor.coerceIn(0, state.draft.length)
            val windowStart = if (maxChars > 0) max(0, cursor - maxChars + 1) else 0
            val shownDraft = state.draft.substring(
                windowStart, minOf(state.draft.length, windowStart + maxChars),
            )
            if (shownDraft.isNotEmpty()) {
                drawText(pixels, width, height, shownDraft.uppercase(), valueScale, cx + padding, valueY, VALUE_TEXT)
            } else {
                drawText(pixels, width, height, "TAP TO TYPE", valueScale, cx + padding, valueY, LABEL_TEXT)
            }
            val caretX = cx + padding + (cursor - windowStart) * 6 * valueScale
            fillRect(pixels, width, height, caretX, valueY, max(2, valueScale), 7 * valueScale, VALUE_TEXT)

            val (sx, sy, sw, sh) = intArrayOf(
                (ChatPanelLayout.sendButton.x * width).toInt(),
                (ChatPanelLayout.sendButton.y * height).toInt(),
                (ChatPanelLayout.sendButton.w * width).toInt(),
                (ChatPanelLayout.sendButton.h * height).toInt(),
            )
            val sendHovered = state.hover?.let { ChatPanelLayout.sendButton.contains(it.u, it.v) } ?: false
            fillRect(pixels, width, height, sx, sy, sw, sh, if (sendHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
            if (sendHovered) {
                drawRectOutline(pixels, width, height, sx, sy, sw, sh, pxScale(2, height), HOVER_OUTLINE)
            }
            val sendY = sy + (sh - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, "SEND", valueScale, sx + sw / 2, sendY, BUTTON_TEXT)
        } else {
            // The button grid: one teal button per label, in
            // wire order, row-major — an empty cell draws
            // nothing, so a one-button dialog shows one
            // button. A label longer than its cell clips to
            // the cell's prefix; llDialog caps labels at 24
            // bytes, so at this type size they fit.
            entry.buttons.forEachIndexed { index, label ->
                val rect = ScriptDialogPanelLayout.buttonRect(index) ?: return@forEachIndexed
                val (bx, by, bw, bh) = intArrayOf(
                    (rect.x * width).toInt(),
                    (rect.y * height).toInt(),
                    (rect.w * width).toInt(),
                    (rect.h * height).toInt(),
                )
                val hovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
                fillRect(pixels, width, height, bx, by, bw, bh, if (hovered) BUTTON_FILL_HOVER else BUTTON_FILL)
                if (hovered) {
                    drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
                }
                val labelMaxChars = max(1, bw / (6 * lineScale))
                val labelY = by + (bh - 7 * lineScale) / 2
                drawTextCentred(
                    pixels, width, height, label.take(labelMaxChars),
                    lineScale, bx + bw / 2, labelY, BUTTON_TEXT,
                )
            }
        }
    }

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
