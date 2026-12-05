package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M4 step 4 — the live login form's pixels (View → texture,
 * docs/M4-TOUCH-LOCOMOTION.md, step 4).
 *
 * Pure Kotlin, no Android imports: the login form the activity
 * shows as platform Views is also the VR panel's content — the
 * wearer cannot see the flat activity, so the panel's quad
 * swapchain image is filled with these pixels instead of the M2
 * placeholder. The activity snapshots the form into a
 * [LoginFormState] on the UI thread (text watchers + checkbox
 * listeners + login state); the panel controller renders that
 * snapshot once per frame (cached while unchanged — see
 * QuestVrActivity.formPixelsForFrame) and hands the RGBA8 bytes
 * to the native quad fill.
 *
 * The layout is the single source of truth for both the pixels
 * and the hit test: [LoginFormLayout] owns the field rects in
 * panel fractions, the rasterizer draws them, and
 * [LoginFormLayout.fieldAt] maps a click's UV to the field —
 * so the drawn form and the clickable form can never drift.
 *
 * The font is the shared 5×7 bitmap font, ported verbatim from
 * the native placeholder (`xr_quad.cpp` kFont — A–Z, 0–9, space;
 * anything else renders as a space), so the panel keeps the
 * placeholder's look and the two fonts never disagree. It has
 * no lowercase, so values render uppercased — the flat form
 * still shows the true case. The password is never drawn as
 * text: each character is a filled square, so the pixel buffer
 * contains no password glyphs.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest
 * runs it. There is no VR keyboard in this chunk: clicking a
 * field focuses the real EditText (the system keyboard is the
 * on-device typing route, unverified); typing on the flat form
 * still works, and the panel follows the snapshot.
 */

/** A clickable region of the form — one per field, button, and checkbox. */
enum class LoginFormField {
    USERNAME,
    PASSWORD,
    GRID,
    START,
    MFA,
    TOS,
    CRITICAL,
    LOGIN,
}

/** A hover in panel UV (u left → right, v top → bottom), or null when no hand hovers. */
data class LoginFormHover(val u: Float, val v: Float)

/**
 * One snapshot of the live login form, as the panel draws it.
 * [password] is the real password — the rasterizer draws only
 * one filled square per character, never the text, and the
 * state is never logged. [hover] is the loop thread's live
 * hover (the snapshot's own hover is stale — the provider
 * overwrites it per frame).
 */
data class LoginFormState(
    val username: String = "",
    val password: String = "",
    val grid: String = "agni",
    val start: String = "last",
    val mfa: String = "",
    val tosAccepted: Boolean = false,
    val criticalRead: Boolean = false,
    val focused: LoginFormField? = null,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    val loggingIn: Boolean = false,
)

/** One rect in panel fractions (x / y / w / h in [0, 1], y top → bottom). */
data class PanelRect(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
) {
    fun contains(u: Float, v: Float): Boolean =
        u >= x && u < x + w && v >= y && v < y + h
}

/**
 * The form's layout in panel fractions — the one definition the
 * rasterizer draws and [fieldAt] hit-tests. The panel is
 * 1024×512 by default (VrPanelGeometry.DEFAULT); the fractions
 * are the 1024×512 pixel layout (title at y 20, five field rows
 * at y 90 / 142 / 194 / 246 / 298, checkboxes at y 354, the
 * button at y 398..442, the status line at y 454), so the
 * layout survives any panel size.
 */
object LoginFormLayout {
    val usernameBox = PanelRect(0.3125f, 0.1758f, 0.6406f, 0.0781f)
    val passwordBox = PanelRect(0.3125f, 0.2773f, 0.6406f, 0.0781f)
    val gridBox = PanelRect(0.3125f, 0.3789f, 0.6406f, 0.0781f)
    val startBox = PanelRect(0.3125f, 0.4805f, 0.6406f, 0.0781f)
    val mfaBox = PanelRect(0.3125f, 0.5820f, 0.6406f, 0.0781f)
    val tosBox = PanelRect(0.0469f, 0.6914f, 0.0234f, 0.0469f)
    val criticalBox = PanelRect(0.5078f, 0.6914f, 0.0234f, 0.0469f)
    val loginButton = PanelRect(0.3828f, 0.7773f, 0.2344f, 0.0859f)

    /** The label drawn next to a field ("" for the button — it carries its own text). */
    fun label(field: LoginFormField): String = when (field) {
        LoginFormField.USERNAME -> "USERNAME"
        LoginFormField.PASSWORD -> "PASSWORD"
        LoginFormField.GRID -> "GRID"
        LoginFormField.START -> "START"
        LoginFormField.MFA -> "MFA"
        LoginFormField.TOS -> "I ACCEPT THE TERMS OF SERVICE"
        LoginFormField.CRITICAL -> "I HAVE READ THE CRITICAL MESSAGE"
        LoginFormField.LOGIN -> ""
    }

    fun rect(field: LoginFormField): PanelRect = when (field) {
        LoginFormField.USERNAME -> usernameBox
        LoginFormField.PASSWORD -> passwordBox
        LoginFormField.GRID -> gridBox
        LoginFormField.START -> startBox
        LoginFormField.MFA -> mfaBox
        LoginFormField.TOS -> tosBox
        LoginFormField.CRITICAL -> criticalBox
        LoginFormField.LOGIN -> loginButton
    }

    /**
     * The field at a click's UV, or null when the click lands on
     * no field (title, gaps, status line). The rects are checked
     * in field order; they do not overlap, so the first hit is
     * the hit. A non-finite UV is no field, never a crash.
     */
    fun fieldAt(u: Float, v: Float): LoginFormField? {
        if (!u.isFinite() || !v.isFinite()) return null
        return LoginFormField.entries.firstOrNull { rect(it).contains(u, v) }
    }
}

private data class Rgb(val r: Int, val g: Int, val b: Int)

// The panel palette — the placeholder's (xr_quad.cpp), so the
// live form keeps the panel's look.
private val GRADIENT_TOP = Rgb(26, 34, 51)
private val GRADIENT_BOTTOM = Rgb(13, 17, 23)
private val BORDER = Rgb(45, 212, 191)
private val TITLE_TEXT = Rgb(235, 240, 245)
private val LABEL_TEXT = Rgb(203, 213, 225)
private val VALUE_TEXT = Rgb(235, 240, 245)
private val BOX_FILL = Rgb(30, 41, 59)
private val BOX_FILL_HOVER = Rgb(44, 58, 84)
private val BOX_BORDER = Rgb(71, 85, 105)
private val HOVER_OUTLINE = Rgb(148, 163, 184)
private val BUTTON_FILL = Rgb(45, 212, 191)
private val BUTTON_FILL_HOVER = Rgb(94, 234, 212)
private val BUTTON_FILL_BUSY = Rgb(24, 90, 84)
private val BUTTON_TEXT = Rgb(13, 17, 23)
private val STATUS_TEXT = Rgb(203, 213, 225)
private val STATUS_ERROR = Rgb(248, 113, 113)

// A 5x7 bitmap font, row-major: 7 rows per glyph, each row's low
// 5 bits are the row's pixels, bit 4 the leftmost column. Index 0
// is the space (all clear); 1-26 are 'A'-'Z'; 27-36 are '0'-'9'.
// Ported verbatim from xr_quad.cpp kFont — keep the two in sync.
// Anything else maps to the space.
private val FONT: Array<IntArray> = arrayOf(
    intArrayOf(0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00),  // space
    intArrayOf(0x0E, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11),  // A
    intArrayOf(0x1E, 0x11, 0x11, 0x1E, 0x11, 0x11, 0x1E),  // B
    intArrayOf(0x0E, 0x11, 0x10, 0x10, 0x10, 0x11, 0x0E),  // C
    intArrayOf(0x1E, 0x11, 0x11, 0x11, 0x11, 0x11, 0x1E),  // D
    intArrayOf(0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x1F),  // E
    intArrayOf(0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x10),  // F
    intArrayOf(0x0E, 0x11, 0x10, 0x17, 0x11, 0x11, 0x0F),  // G
    intArrayOf(0x11, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11),  // H
    intArrayOf(0x0E, 0x04, 0x04, 0x04, 0x04, 0x04, 0x0E),  // I
    intArrayOf(0x07, 0x02, 0x02, 0x02, 0x02, 0x12, 0x0C),  // J
    intArrayOf(0x11, 0x12, 0x14, 0x18, 0x14, 0x12, 0x11),  // K
    intArrayOf(0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x1F),  // L
    intArrayOf(0x11, 0x1B, 0x15, 0x15, 0x11, 0x11, 0x11),  // M
    intArrayOf(0x11, 0x19, 0x15, 0x13, 0x11, 0x11, 0x11),  // N
    intArrayOf(0x0E, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E),  // O
    intArrayOf(0x1E, 0x11, 0x11, 0x1E, 0x10, 0x10, 0x10),  // P
    intArrayOf(0x0E, 0x11, 0x11, 0x11, 0x15, 0x12, 0x0D),  // Q
    intArrayOf(0x1E, 0x11, 0x11, 0x1E, 0x14, 0x12, 0x11),  // R
    intArrayOf(0x0F, 0x10, 0x10, 0x0E, 0x01, 0x01, 0x1E),  // S
    intArrayOf(0x1F, 0x04, 0x04, 0x04, 0x04, 0x04, 0x04),  // T
    intArrayOf(0x11, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E),  // U
    intArrayOf(0x11, 0x11, 0x11, 0x11, 0x11, 0x0A, 0x04),  // V
    intArrayOf(0x11, 0x11, 0x11, 0x15, 0x15, 0x1B, 0x11),  // W
    intArrayOf(0x11, 0x11, 0x0A, 0x04, 0x0A, 0x11, 0x11),  // X
    intArrayOf(0x11, 0x11, 0x0A, 0x04, 0x04, 0x04, 0x04),  // Y
    intArrayOf(0x1F, 0x01, 0x02, 0x04, 0x08, 0x10, 0x1F),  // Z
    intArrayOf(0x0E, 0x11, 0x13, 0x15, 0x19, 0x11, 0x0E),  // 0
    intArrayOf(0x04, 0x0C, 0x04, 0x04, 0x04, 0x04, 0x0E),  // 1
    intArrayOf(0x0E, 0x11, 0x01, 0x06, 0x08, 0x10, 0x1F),  // 2
    intArrayOf(0x1F, 0x02, 0x04, 0x02, 0x01, 0x11, 0x0E),  // 3
    intArrayOf(0x02, 0x06, 0x0A, 0x12, 0x1F, 0x02, 0x02),  // 4
    intArrayOf(0x1F, 0x10, 0x1E, 0x01, 0x01, 0x11, 0x0E),  // 5
    intArrayOf(0x06, 0x08, 0x10, 0x1E, 0x11, 0x11, 0x0E),  // 6
    intArrayOf(0x1F, 0x01, 0x02, 0x04, 0x08, 0x08, 0x08),  // 7
    intArrayOf(0x0E, 0x11, 0x11, 0x0E, 0x11, 0x11, 0x0E),  // 8
    intArrayOf(0x0E, 0x11, 0x11, 0x0F, 0x01, 0x02, 0x0C),  // 9
)

private fun glyphRows(c: Char): IntArray {
    if (c in 'A'..'Z') return FONT[1 + (c - 'A')]
    if (c in '0'..'9') return FONT[27 + (c - '0')]
    return FONT[0]
}

/**
 * Renders the live login form into RGBA8 pixels, top row first —
 * the same convention as the native placeholder pixels, so the
 * upload swizzles R↔B for a BGRA runtime exactly like the copy
 * does. [width] / [height] must be positive (a programming error
 * throws); any size works — the layout is fractional, the font
 * scales with the height. Values longer than their box clip at
 * the box edge (no spill, no scroll); a status longer than the
 * panel clips to its centred prefix.
 */
fun renderLoginFormPixels(
    state: LoginFormState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = ByteArray(width * height * 4)
    val border = pxScale(4, height)
    val titleScale = pxScale(4, height)
    val labelScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // Vertical gradient, top row first (the native formula).
    for (y in 0 until height) {
        val t = if (height > 1) (y * 256) / (height - 1) else 0
        val r = GRADIENT_TOP.r + (GRADIENT_BOTTOM.r - GRADIENT_TOP.r) * t / 256
        val g = GRADIENT_TOP.g + (GRADIENT_BOTTOM.g - GRADIENT_TOP.g) * t / 256
        val b = GRADIENT_TOP.b + (GRADIENT_BOTTOM.b - GRADIENT_TOP.b) * t / 256
        for (x in 0 until width) {
            setPixel(pixels, width, x, y, r, g, b)
        }
    }
    // Accent border on every edge.
    fillRect(pixels, width, height, 0, 0, width, border, BORDER)
    fillRect(pixels, width, height, 0, height - border, width, border, BORDER)
    fillRect(pixels, width, height, 0, 0, border, height, BORDER)
    fillRect(pixels, width, height, width - border, 0, border, height, BORDER)

    // Title, centred.
    drawTextCentred(
        pixels, width, height, "LINKPOINT", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The five text fields: label + box + value (or password squares).
    drawTextField(pixels, width, height, state, LoginFormField.USERNAME, state.username, labelScale, valueScale)
    drawTextField(pixels, width, height, state, LoginFormField.PASSWORD, null, labelScale, valueScale)
    drawTextField(pixels, width, height, state, LoginFormField.GRID, state.grid, labelScale, valueScale)
    drawTextField(pixels, width, height, state, LoginFormField.START, state.start, labelScale, valueScale)
    drawTextField(pixels, width, height, state, LoginFormField.MFA, state.mfa, labelScale, valueScale)

    // The two checkboxes: box + check + label.
    drawCheckbox(pixels, width, height, state, LoginFormField.TOS, state.tosAccepted, labelScale)
    drawCheckbox(pixels, width, height, state, LoginFormField.CRITICAL, state.criticalRead, labelScale)

    // The LOG IN button (LOGGING IN while a login is in flight).
    drawButton(pixels, width, height, state, valueScale)

    // The status line, centred at the bottom — red when it is an error.
    if (state.status.isNotEmpty()) {
        val maxChars = max(1, width / (6 * statusScale))
        val shown = state.status.uppercase().take(maxChars)
        drawTextCentred(
            pixels, width, height, shown, statusScale,
            width / 2, (0.8867f * height).toInt(),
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

private fun hovered(state: LoginFormState, field: LoginFormField): Boolean {
    val hover = state.hover ?: return false
    return LoginFormLayout.rect(field).contains(hover.u, hover.v)
}

private fun drawTextField(
    pixels: ByteArray, width: Int, height: Int,
    state: LoginFormState, field: LoginFormField,
    value: String?, labelScale: Int, valueScale: Int,
) {
    val rect = LoginFormLayout.rect(field)
    val (x0, y0, w, h) = rectPx(rect, width, height)
    val isHovered = hovered(state, field)
    val isFocused = state.focused == field
    // The box: hover lightens the fill; focus is the teal ring.
    fillRect(pixels, width, height, x0, y0, w, h, if (isHovered) BOX_FILL_HOVER else BOX_FILL)
    drawRectOutline(pixels, width, height, x0, y0, w, h, pxScale(1, height), BOX_BORDER)
    if (isHovered) {
        drawRectOutline(pixels, width, height, x0, y0, w, h, pxScale(2, height), HOVER_OUTLINE)
    }
    if (isFocused) {
        val ring = pxScale(3, height)
        drawRectOutline(pixels, width, height, x0 - ring, y0 - ring, w + 2 * ring, h + 2 * ring, ring, BORDER)
    }
    // The label, vertically centred on the box, left of it.
    val labelY = y0 + (h - 7 * labelScale) / 2
    drawText(pixels, width, height, LoginFormLayout.label(field), labelScale, (0.0469f * width).toInt(), labelY, LABEL_TEXT)
    // The value, clipped to the box — or the password squares.
    // The padding is width-proportional (8 px at 1024 wide).
    val padding = max(2, (8 * width + 512) / 1024)
    val valueY = y0 + (h - 7 * valueScale) / 2
    val maxChars = max(0, (w - 2 * padding) / (6 * valueScale))
    if (field == LoginFormField.PASSWORD) {
        val count = minOf(state.password.length, maxChars)
        drawPasswordMask(pixels, width, height, count, valueScale, x0 + padding, valueY, VALUE_TEXT)
    } else if (value != null && value.isNotEmpty()) {
        drawText(pixels, width, height, value.uppercase().take(maxChars), valueScale, x0 + padding, valueY, VALUE_TEXT)
    }
}

private fun drawCheckbox(
    pixels: ByteArray, width: Int, height: Int,
    state: LoginFormState, field: LoginFormField, checked: Boolean, labelScale: Int,
) {
    val rect = LoginFormLayout.rect(field)
    val (x0, y0, w, h) = rectPx(rect, width, height)
    val isHovered = hovered(state, field)
    val isFocused = state.focused == field
    fillRect(pixels, width, height, x0, y0, w, h, if (isHovered) BOX_FILL_HOVER else BOX_FILL)
    drawRectOutline(pixels, width, height, x0, y0, w, h, pxScale(1, height), BOX_BORDER)
    if (isHovered) {
        drawRectOutline(pixels, width, height, x0, y0, w, h, pxScale(2, height), HOVER_OUTLINE)
    }
    if (isFocused) {
        val ring = pxScale(3, height)
        drawRectOutline(pixels, width, height, x0 - ring, y0 - ring, w + 2 * ring, h + 2 * ring, ring, BORDER)
    }
    if (checked) {
        // A teal X inside the box.
        val inset = pxScale(5, height)
        val thick = pxScale(2, height)
        val inner = minOf(w, h) - 2 * inset
        for (i in 0 until inner) {
            fillRect(pixels, width, height, x0 + inset + i, y0 + inset + i, thick, thick, BORDER)
            fillRect(pixels, width, height, x0 + inset + inner - 1 - i, y0 + inset + i, thick, thick, BORDER)
        }
    }
    val labelX = if (field == LoginFormField.TOS) (0.0859f * width).toInt() else (0.5469f * width).toInt()
    val labelY = y0 + (h - 7 * labelScale) / 2
    drawText(pixels, width, height, LoginFormLayout.label(field), labelScale, labelX, labelY, LABEL_TEXT)
}

private fun drawButton(
    pixels: ByteArray, width: Int, height: Int,
    state: LoginFormState, textScale: Int,
) {
    val rect = LoginFormLayout.loginButton
    val (x0, y0, w, h) = rectPx(rect, width, height)
    val isHovered = hovered(state, LoginFormField.LOGIN)
    val isFocused = state.focused == LoginFormField.LOGIN
    val fill = when {
        state.loggingIn -> BUTTON_FILL_BUSY
        isHovered -> BUTTON_FILL_HOVER
        else -> BUTTON_FILL
    }
    fillRect(pixels, width, height, x0, y0, w, h, fill)
    if (isFocused) {
        val ring = pxScale(3, height)
        drawRectOutline(pixels, width, height, x0 - ring, y0 - ring, w + 2 * ring, h + 2 * ring, ring, TITLE_TEXT)
    }
    val text = if (state.loggingIn) "LOGGING IN" else "LOG IN"
    val textY = y0 + (h - 7 * textScale) / 2
    drawTextCentred(pixels, width, height, text, textScale, x0 + w / 2, textY, BUTTON_TEXT)
}

/** A base glyph scale (at 512 px tall) scaled to this height, at least 1. */
private fun pxScale(base: Int, height: Int): Int =
    max(1, (base * height + 256) / 512)

private fun setPixel(pixels: ByteArray, width: Int, x: Int, y: Int, r: Int, g: Int, b: Int) {
    val offset = (y * width + x) * 4
    pixels[offset] = r.toByte()
    pixels[offset + 1] = g.toByte()
    pixels[offset + 2] = b.toByte()
    pixels[offset + 3] = 255.toByte()
}

private fun fillRect(pixels: ByteArray, width: Int, height: Int, x0: Int, y0: Int, w: Int, h: Int, color: Rgb) {
    val xStart = max(0, x0)
    val yStart = max(0, y0)
    val xEnd = minOf(width, x0 + w)
    val yEnd = minOf(height, y0 + h)
    for (y in yStart until yEnd) {
        for (x in xStart until xEnd) {
            setPixel(pixels, width, x, y, color.r, color.g, color.b)
        }
    }
}

/** An outline of [thickness] px around (x0, y0, w, h) — clipped at the image edge, never out of bounds. */
private fun drawRectOutline(pixels: ByteArray, width: Int, height: Int, x0: Int, y0: Int, w: Int, h: Int, thickness: Int, color: Rgb) {
    if (thickness <= 0 || w <= 0 || h <= 0) return
    fillRect(pixels, width, height, x0, y0, w, thickness, color)
    fillRect(pixels, width, height, x0, y0 + h - thickness, w, thickness, color)
    fillRect(pixels, width, height, x0, y0, thickness, h, color)
    fillRect(pixels, width, height, x0 + w - thickness, y0, thickness, h, color)
}

private fun textWidth(text: String, scale: Int): Int =
    if (text.isEmpty()) 0 else text.length * 6 * scale - scale

private fun drawText(pixels: ByteArray, width: Int, height: Int, text: String, scale: Int, x0: Int, y0: Int, color: Rgb) {
    val upper = text.uppercase()
    val advance = 6 * scale
    for (i in upper.indices) {
        val rows = glyphRows(upper[i])
        for (row in 0 until 7) {
            for (col in 0 until 5) {
                if (rows[row] and (0x10 shr col) == 0) continue
                for (dy in 0 until scale) {
                    for (dx in 0 until scale) {
                        val x = x0 + i * advance + col * scale + dx
                        val y = y0 + row * scale + dy
                        if (x in 0 until width && y in 0 until height) {
                            setPixel(pixels, width, x, y, color.r, color.g, color.b)
                        }
                    }
                }
            }
        }
    }
}

private fun drawTextCentred(pixels: ByteArray, width: Int, height: Int, text: String, scale: Int, centerX: Int, y0: Int, color: Rgb) {
    val x0 = centerX - textWidth(text.uppercase(), scale) / 2
    drawText(pixels, width, height, text, scale, x0, y0, color)
}

/** One filled square per password character — never the glyph, never the text. */
private fun drawPasswordMask(pixels: ByteArray, width: Int, height: Int, count: Int, scale: Int, x0: Int, y0: Int, color: Rgb) {
    val side = 2 * scale
    val advance = 6 * scale
    val textH = 7 * scale
    for (i in 0 until count) {
        fillRect(pixels, width, height, x0 + i * advance, y0 + (textH - side) / 2, side, side, color)
    }
}
