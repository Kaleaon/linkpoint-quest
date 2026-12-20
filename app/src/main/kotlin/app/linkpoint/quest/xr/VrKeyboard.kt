package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M4 step 5 — the VR keyboard (docs/M4-TOUCH-LOCOMOTION.md,
 * step 5).
 *
 * Pure Kotlin, no Android imports: the wearer types the login
 * form's text fields with the Touch controllers instead of the
 * system keyboard (unverified on-device) or the flat form.
 * Tapping a text field on the login panel switches the panel
 * to the keyboard view — the same quad swapchain, the same
 * panel geometry, the same laser + trigger-click pointer
 * (PanelPointer), so no native change rides this step — and
 * DONE returns to the form.
 *
 * The layout is the single source of truth for both the pixels
 * and the hit test, the same discipline as the form: [VrKeyboardLayout]
 * owns the key rects in panel fractions, the rasterizer draws
 * them, and [VrKeyboardLayout.keyAt] maps a click's UV to the
 * key — so the drawn keyboard and the clickable keyboard can
 * never drift. The keys share the panel palette + the 5×7 font
 * with the form (PanelPixels.kt).
 *
 * The keyboard covers the characters the login fields plausibly
 * need: letters (shift for one capital), digits, space, and —
 * since M4 step 6 — the full ASCII punctuation set: the letters
 * page carries ".", "-", "_", "@", and the symbols page (the SYM
 * key, bottom row) carries the other 28 marks — including "~" —
 * and the digits 1–9, so a password with symbols never needs the flat
 * form for characters. 0 stays on the letters page's digit row,
 * one tap away. The 5×7 font grew the 32 punctuation glyphs for
 * this step (PanelPixels.kt) — before it, the ".", "-", "_", "@"
 * keys drew blank labels: the keys worked, the wearer could not
 * see which was which. The keyboard edits at the cursor (M4 step
 * 7): the "<" / ">" keys on the bottom row move it, characters
 * insert there, DEL deletes the character before it, and the
 * value box draws a caret at the cursor — so a typo in the middle
 * of a password no longer means retyping the whole field.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** What a key does. */
enum class VrKeyboardKeyKind {
    /** A character key (a letter, a digit, ".", "-", "_", "@"). */
    CHAR,

    /** Deletes the character before the cursor (M4 step 7 — was: the last character). */
    BACKSPACE,

    /** One-shot shift: the next letter capitalises, then shift clears. */
    SHIFT,

    /** A space. */
    SPACE,

    /** Leaves the keyboard and returns to the form. */
    DONE,

    /** Flips the keyboard between the letters page and the symbols page. */
    MODE,

    /** Moves the cursor one character left (M4 step 7). */
    CURSOR_LEFT,

    /** Moves the cursor one character right (M4 step 7). */
    CURSOR_RIGHT,

    /**
     * Enter (M6 step 416): a real ENTER to a
     * media page's field; on panel drafts it
     * inserts nothing and submits nothing —
     * DONE + the panel's own button stay the
     * send path (docs/M6-ENTER-KEY.md).
     */
    ENTER,
}

/** One key: its kind, the label drawn on it, its character (CHAR keys only), its rect in panel fractions. */
data class VrKeyboardKey(
    val kind: VrKeyboardKeyKind,
    val label: String,
    val char: Char?,
    val rect: PanelRect,
)

/** One key press's edit — what the activity applies to the focused field. */
sealed interface VrKeyboardEdit {
    /** Insert this character at the cursor (M4 step 7 — was: append at the end). */
    data class Char(val ch: kotlin.Char) : VrKeyboardEdit {
        // M6 step 498: a typed character can be a password
        // character — it never rides a toString.
        override fun toString(): String = "Char(ch=<redacted>)"
    }

    /** Delete the character before the cursor (nothing at the start of the field). */
    data object Backspace : VrKeyboardEdit

    /** Leave the keyboard and return to the form. */
    data object Done : VrKeyboardEdit

    /** Move the cursor one character left (clamped at the start). */
    data object CursorLeft : VrKeyboardEdit

    /** Move the cursor one character right (clamped at the end). */
    data object CursorRight : VrKeyboardEdit

    /**
     * Enter (M6 step 416): no text change
     * anywhere — a media page receives the
     * real key, panel drafts receive
     * nothing (never a faked submit or an
     * invented newline).
     */
    data object Enter : VrKeyboardEdit
}

/** The result of applying a keyboard edit at a cursor: the new text and the new cursor. */
data class KeyboardEditResult(val text: String, val cursor: Int) {
    // M6 step 498: the edited text can be the password or MFA
    // code — it never rides a toString; the cursor stays.
    override fun toString(): String =
        "KeyboardEditResult(text=<redacted>, cursor=$cursor)"
}

/**
 * The keyboard's layout in panel fractions — the one definition
 * the rasterizer draws and [keyAt] hit-tests. The panel is
 * 1024×512 by default (VrPanelGeometry.DEFAULT); the fractions
 * are the 1024×512 pixel layout (title at y 20, the value box at
 * y 51..102, five key rows at y 123 / 193 / 263 / 333 / 404,
 * the status line at y 477), so the layout survives any panel
 * size. Ten columns; the bottom row is SPACE (cols 0–2), the
 * cursor keys "<" / ">" (cols 3–4, M4 step 7), the SYM / ABC
 * page toggle (col 5), "_" (col 6), "@" (col 7), ENTER (col 8,
 * M6 step 416), DONE (col 9 — one column since step 416, its
 * label still fits) — the same bottom row on both pages, so
 * the toggle never moves.
 *
 * Two pages share the grid: [keys] is the letters page (digits,
 * QWERTY letters, ".", "-"), [symbolKeys] is the symbols page
 * (the other 28 punctuation marks — "~" among them — and the
 * digits 1–9; 0 stays on the letters page). DEL sits at row 2 col 9 on both
 * pages; SHIFT is row 3 col 0 on the letters page only (symbols
 * do not shift — the symbols page's row 3 col 0 is "~").
 */
object VrKeyboardLayout {
    /** The value box: the field's current text, masked for the password. */
    val valueBox = PanelRect(0.0469f, 0.10f, 0.9062f, 0.10f)

    private const val COL_W = 0.092f
    private const val COL_GAP = 0.008f
    private const val COL_X0 = 0.004f
    private const val ROW_H = 0.125f
    private const val ROW_GAP = 0.0125f
    private const val ROW_Y0 = 0.24f

    private fun keyRect(row: Int, col: Int, span: Int = 1): PanelRect =
        PanelRect(
            COL_X0 + col * (COL_W + COL_GAP),
            ROW_Y0 + row * (ROW_H + ROW_GAP),
            span * COL_W + (span - 1) * COL_GAP,
            ROW_H,
        )

    private fun charKey(row: Int, col: Int, c: Char): VrKeyboardKey =
        VrKeyboardKey(VrKeyboardKeyKind.CHAR, c.toString(), c, keyRect(row, col))

    private fun bottomRow(toggleLabel: String): List<VrKeyboardKey> = listOf(
        VrKeyboardKey(
            VrKeyboardKeyKind.SPACE, "SPACE", null, keyRect(4, 0, 3),
        ),
        VrKeyboardKey(
            VrKeyboardKeyKind.CURSOR_LEFT, "<", null, keyRect(4, 3),
        ),
        VrKeyboardKey(
            VrKeyboardKeyKind.CURSOR_RIGHT, ">", null, keyRect(4, 4),
        ),
        VrKeyboardKey(
            VrKeyboardKeyKind.MODE, toggleLabel, null, keyRect(4, 5),
        ),
        charKey(4, 6, '_'),
        charKey(4, 7, '@'),
        VrKeyboardKey(
            VrKeyboardKeyKind.ENTER, "ENTER", null, keyRect(4, 8),
        ),
        VrKeyboardKey(
            VrKeyboardKeyKind.DONE, "DONE", null, keyRect(4, 9),
        ),
    )

    val keys: List<VrKeyboardKey> = buildList {
        // Row 0: the digits.
        "1234567890".forEachIndexed { i, c -> add(charKey(0, i, c)) }
        // Row 1: QWERTYUIOP.
        "QWERTYUIOP".forEachIndexed { i, c -> add(charKey(1, i, c.lowercaseChar())) }
        // Row 2: ASDFGHJKL + DEL.
        "ASDFGHJKL".forEachIndexed { i, c -> add(charKey(2, i, c.lowercaseChar())) }
        add(
            VrKeyboardKey(
                VrKeyboardKeyKind.BACKSPACE, "DEL", null, keyRect(2, 9),
            ),
        )
        // Row 3: SHIFT + ZXCVBNM + "." + "-".
        add(
            VrKeyboardKey(
                VrKeyboardKeyKind.SHIFT, "SHIFT", null, keyRect(3, 0),
            ),
        )
        "ZXCVBNM".forEachIndexed { i, c -> add(charKey(3, 1 + i, c.lowercaseChar())) }
        add(charKey(3, 8, '.'))
        add(charKey(3, 9, '-'))
        // Row 4: SPACE + SYM + "_" + "@" + DONE.
        addAll(bottomRow("SYM"))
    }

    val symbolKeys: List<VrKeyboardKey> = buildList {
        // Row 0: ! " # $ % & ' ( ) *
        "!\"#$%&'()*".forEachIndexed { i, c -> add(charKey(0, i, c)) }
        // Row 1: + , - . / : ; < = >
        "+,-./:;<=>".forEachIndexed { i, c -> add(charKey(1, i, c)) }
        // Row 2: ? [ \ ] ^ ` { | } + DEL.
        "?[\\]^`{|}".forEachIndexed { i, c -> add(charKey(2, i, c)) }
        add(
            VrKeyboardKey(
                VrKeyboardKeyKind.BACKSPACE, "DEL", null, keyRect(2, 9),
            ),
        )
        // Row 3: ~ + the digits 1-9 (0 stays on the letters page).
        add(charKey(3, 0, '~'))
        "123456789".forEachIndexed { i, c -> add(charKey(3, 1 + i, c)) }
        // Row 4: SPACE + ABC + "_" + "@" + DONE.
        addAll(bottomRow("ABC"))
    }

    /** The keys of one page — the rasterizer and the hit test both read this, never a bare list. */
    fun keysFor(symbols: Boolean): List<VrKeyboardKey> = if (symbols) symbolKeys else keys

    /**
     * The key at a click's UV on the given page, or null when the
     * click lands on no key (title, value box, gaps, status line).
     * The rects do not overlap, so the first hit is the hit. A
     * non-finite UV is no key, never a crash.
     */
    fun keyAt(u: Float, v: Float, symbols: Boolean = false): VrKeyboardKey? {
        if (!u.isFinite() || !v.isFinite()) return null
        return keysFor(symbols).firstOrNull { it.rect.contains(u, v) }
    }
}

/**
 * One snapshot of the keyboard view, as the panel draws it.
 * [field] is the field being typed; [value] is its current
 * text — the rasterizer draws only one filled square per
 * character when it is the password, never the text, and the
 * state is never logged. [cursor] is the caret position in
 * [value] (M4 step 7 — 0 is before the first character,
 * [value].length is after the last; out of range clamps in the
 * rasterizer). [hover] is the loop thread's live hover (the
 * pointer's hit, when a hand hovers a key).
 */
data class VrKeyboardState(
    val field: LoginFormField,
    val value: String = "",
    val cursor: Int = 0,
    val shift: Boolean = false,
    val symbols: Boolean = false,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /**
     * Mask the value like the password
     * (M6 step 415): a media page's
     * password field mirrors what was
     * typed, and the mirror must not
     * show it. The login password masks
     * by field as before.
     */
    val masked: Boolean = false,
) {
    // M6 step 498: [value] can be the password, MFA code or a
    // media page's password — the state doc says it is never
    // logged, so its word stands redacted; the rest stays.
    override fun toString(): String =
        "VrKeyboardState(field=$field, value=<redacted>, " +
            "cursor=$cursor, shift=$shift, symbols=$symbols, " +
            "hover=$hover, status=$status, " +
            "statusError=$statusError, masked=$masked)"
}

/** The field's current text, from the form snapshot. */
fun LoginFormState.valueOf(field: LoginFormField): String = when (field) {
    LoginFormField.USERNAME -> username
    LoginFormField.PASSWORD -> password
    LoginFormField.GRID -> grid
    LoginFormField.START -> start
    LoginFormField.MFA -> mfa
    else -> ""
}

/**
 * The keyboard's state machine. One instance per VR session
 * (owned by the activity); [press] is called once per panel
 * click with the key the click hit. Never throws for a bad key
 * — a CHAR key with no character is no edit, never a crash.
 *
 * Shift is one-shot, the mobile-keyboard rule: pressing SHIFT
 * arms it; the next letter capitalises and clears it; digits,
 * symbols, space, and backspace neither use it nor clear it,
 * so the wearer can arm shift, then delete, then type the
 * capital. Pressing SHIFT while armed disarms it. Flipping
 * pages (SYM / ABC) neither uses nor clears shift either — the
 * wearer can arm shift, flip to the symbols page for a mark,
 * flip back, and still type the capital. The cursor keys (M4
 * step 7) neither use nor clear shift either — moving the
 * caret is not typing.
 */
class VrKeyboard {
    /** Whether shift is armed for the next letter. */
    var shift: Boolean = false
        private set

    /** Whether the symbols page is showing instead of the letters page. */
    var symbols: Boolean = false
        private set

    /** Forget the shift state and return to the letters page — the harness / re-enter path. */
    fun reset() {
        shift = false
        symbols = false
    }

    /**
     * One key press becomes its edit, or null when the press
     * is state only (SHIFT toggles, MODE flips the page). DONE ends the keyboard;
     * the activity exits keyboard mode on it, and the edit
     * carries no text change.
     */
    fun press(key: VrKeyboardKey): VrKeyboardEdit? = when (key.kind) {
        VrKeyboardKeyKind.SHIFT -> {
            shift = !shift
            null
        }
        VrKeyboardKeyKind.MODE -> {
            symbols = !symbols
            null
        }
        VrKeyboardKeyKind.BACKSPACE -> VrKeyboardEdit.Backspace
        VrKeyboardKeyKind.SPACE -> VrKeyboardEdit.Char(' ')
        VrKeyboardKeyKind.DONE -> VrKeyboardEdit.Done
        VrKeyboardKeyKind.CURSOR_LEFT -> VrKeyboardEdit.CursorLeft
        VrKeyboardKeyKind.CURSOR_RIGHT -> VrKeyboardEdit.CursorRight
        VrKeyboardKeyKind.ENTER -> VrKeyboardEdit.Enter
        VrKeyboardKeyKind.CHAR -> {
            val c = key.char ?: return null
            val out = if (shift && c in 'a'..'z') c.uppercaseChar() else c
            if (c in 'a'..'z') shift = false
            VrKeyboardEdit.Char(out)
        }
    }
}

/**
 * Applies one keyboard edit to a field's text at its cursor —
 * the pure half of what the activity does on the UI thread (it
 * sets the EditText's text to the result and the selection to
 * the result's cursor). Returns null for DONE (no text change —
 * the activity exits keyboard mode instead). A character inserts
 * at the cursor and the cursor steps past it; backspace deletes
 * the character before the cursor (nothing at the start of the
 * field); the cursor keys move the cursor, clamped at the
 * field's ends; a cursor outside the text clamps into it first.
 * The text itself never changes for a cursor move.
 */
fun applyKeyboardEdit(text: String, cursor: Int, edit: VrKeyboardEdit): KeyboardEditResult? {
    val at = cursor.coerceIn(0, text.length)
    return when (edit) {
        is VrKeyboardEdit.Char ->
            KeyboardEditResult(text.substring(0, at) + edit.ch + text.substring(at), at + 1)
        VrKeyboardEdit.Backspace ->
            if (at == 0) KeyboardEditResult(text, 0)
            else KeyboardEditResult(text.removeRange(at - 1, at), at - 1)
        VrKeyboardEdit.CursorLeft -> KeyboardEditResult(text, (at - 1).coerceAtLeast(0))
        VrKeyboardEdit.CursorRight -> KeyboardEditResult(text, (at + 1).coerceAtMost(text.length))
        VrKeyboardEdit.Done -> null
        // Enter changes no panel text (M6
        // step 416): the media page gets the
        // real key from the activity, panel
        // drafts get nothing.
        VrKeyboardEdit.Enter -> null
    }
}

/**
 * Applies one keyboard edit at the end of the field — the
 * step-5 behaviour, kept for callers that type at the end (a
 * character appends, backspace drops the last character). A
 * cursor move returns the text unchanged.
 */
fun applyKeyboardEdit(text: String, edit: VrKeyboardEdit): String? =
    applyKeyboardEdit(text, text.length, edit)?.text

/**
 * Renders the keyboard view into RGBA8 pixels, top row first —
 * the same convention as the form, so the upload swizzles R↔B
 * for a BGRA runtime exactly like the copy does. [width] /
 * [height] must be positive (a programming error throws); any
 * size works — the layout is fractional, the font scales with
 * the height. A value longer than the box windows to the cursor
 * (the window follows the caret so it stays visible); a long
 * status fits whole at a stepped-down scale (step 317),
 * clipping only at the scale-1 floor. The font has
 * no lowercase, so the value renders uppercased — the flat form
 * still shows the true case. A small panel can spill a long key
 * label ("SHIFT") past its key — the real panel is 1024×512,
 * where every label fits.
 */
fun renderKeyboardPixels(
    state: VrKeyboardState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val titleScale = pxScale(4, height)
    val keyScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred: which field is being typed.
    drawTextCentred(
        pixels, width, height, "TYPE ${LoginFormLayout.label(state.field)}", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The value box: the field's current text — or the password
    // squares, never the text.
    val (vx, vy, vw, vh) = intArrayOf(
        (VrKeyboardLayout.valueBox.x * width).toInt(),
        (VrKeyboardLayout.valueBox.y * height).toInt(),
        (VrKeyboardLayout.valueBox.w * width).toInt(),
        (VrKeyboardLayout.valueBox.h * height).toInt(),
    )
    fillRect(pixels, width, height, vx, vy, vw, vh, BOX_FILL)
    drawRectOutline(pixels, width, height, vx, vy, vw, vh, pxScale(1, height), BOX_BORDER)
    val padding = max(2, (8 * width + 512) / 1024)
    val valueY = vy + (vh - 7 * valueScale) / 2
    val maxChars = max(0, (vw - 2 * padding) / (6 * valueScale))
    // The caret's window (M4 step 7): when the value is longer
    // than the box, the window follows the cursor so the caret
    // stays visible — it starts at the cursor's slot when the
    // cursor is past the last visible slot, and at 0 otherwise.
    // A cursor outside the value clamps into it first.
    val cursor = state.cursor.coerceIn(0, state.value.length)
    val windowStart = if (maxChars > 0) max(0, cursor - maxChars + 1) else 0
    val shown = state.value.substring(
        windowStart, minOf(state.value.length, windowStart + maxChars),
    )
    if (state.field == LoginFormField.PASSWORD || state.masked) {
        drawPasswordMask(pixels, width, height, shown.length, valueScale, vx + padding, valueY, VALUE_TEXT)
    } else if (shown.isNotEmpty()) {
        drawText(pixels, width, height, shown.uppercase(), valueScale, vx + padding, valueY, VALUE_TEXT)
    }
    // The caret: a vertical bar in the value colour at the
    // cursor's slot — after the (cursor - windowStart)-th shown
    // character, so it sits between characters (or at the start
    // / end). It draws even for an empty value, so the wearer
    // always sees where typing lands.
    val caretX = vx + padding + (cursor - windowStart) * 6 * valueScale
    fillRect(pixels, width, height, caretX, valueY, max(2, valueScale), 7 * valueScale, VALUE_TEXT)

    // The keys of the showing page: hover lightens the fill; the
    // armed SHIFT key, DONE, and the ABC toggle (while the symbols
    // page is up — so the wearer can see which page they are on)
    // wear the teal button fill.
    for (key in VrKeyboardLayout.keysFor(state.symbols)) {
        val (x0, y0, w, h) = intArrayOf(
            (key.rect.x * width).toInt(),
            (key.rect.y * height).toInt(),
            (key.rect.w * width).toInt(),
            (key.rect.h * height).toInt(),
        )
        val isHovered = state.hover?.let { key.rect.contains(it.u, it.v) } ?: false
        val fill = when {
            key.kind == VrKeyboardKeyKind.DONE -> BUTTON_FILL
            key.kind == VrKeyboardKeyKind.ENTER -> BUTTON_FILL
            key.kind == VrKeyboardKeyKind.SHIFT && state.shift -> BUTTON_FILL
            key.kind == VrKeyboardKeyKind.MODE && state.symbols -> BUTTON_FILL
            isHovered -> BOX_FILL_HOVER
            else -> BOX_FILL
        }
        val textColor = when {
            key.kind == VrKeyboardKeyKind.DONE -> BUTTON_TEXT
            key.kind == VrKeyboardKeyKind.ENTER -> BUTTON_TEXT
            key.kind == VrKeyboardKeyKind.SHIFT && state.shift -> BUTTON_TEXT
            key.kind == VrKeyboardKeyKind.MODE && state.symbols -> BUTTON_TEXT
            else -> VALUE_TEXT
        }
        fillRect(pixels, width, height, x0, y0, w, h, fill)
        drawRectOutline(pixels, width, height, x0, y0, w, h, pxScale(1, height), BOX_BORDER)
        if (isHovered) {
            drawRectOutline(pixels, width, height, x0, y0, w, h, pxScale(2, height), HOVER_OUTLINE)
        }
        val textY = y0 + (h - 7 * keyScale) / 2
        drawTextCentred(pixels, width, height, key.label, keyScale, x0 + w / 2, textY, textColor)
    }

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 317): the status is the
    // form/login status, embedding uncapped text
    // (the grid's login result, FILLED IN naming
    // the account), while status type holds only
    // 85 chars at the default panel, so the tail
    // clipped. The line steps down via
    // centredTextScale from base type 2 over the
    // full panel width, capped at that scale's span,
    // vertically centred on the status row; a line
    // of 85 or fewer draws exactly as before, and a
    // longer line clips only at the scale-1 floor
    // (170 held), as the group-invite status
    // already does (step 316).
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
