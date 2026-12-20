package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * The shared panel-drawing helpers for the M2 VR panels — the
 * palette, the 5×7 bitmap font, and the pixel primitives the
 * login-form rasterizer ([renderLoginFormPixels]) and the VR
 * keyboard rasterizer ([renderKeyboardPixels]) both draw with
 * (M4 step 5, docs/M4-TOUCH-LOCOMOTION.md, step 5).
 *
 * Pure Kotlin, no Android imports. Extracted from
 * LoginFormPixels.kt (M4 step 4) so the form and the keyboard
 * share one font and one look: the font is ported verbatim from
 * the native placeholder (`xr_quad.cpp` kFont — A–Z, 0–9, the 32
 * ASCII punctuation marks (M4 step 6), space; anything else
 * renders as a space), and the two rasterizers
 * must never disagree about it. The panel pixels are RGBA8,
 * top row first — the same convention as the native
 * placeholder, so the upload swizzles R↔B for a BGRA runtime
 * exactly like the copy does.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

internal data class Rgb(val r: Int, val g: Int, val b: Int)

// The panel palette — the placeholder's (xr_quad.cpp), so the
// live panels keep the panel's look.
internal val GRADIENT_TOP = Rgb(26, 34, 51)
internal val GRADIENT_BOTTOM = Rgb(13, 17, 23)
internal val BORDER = Rgb(45, 212, 191)
internal val TITLE_TEXT = Rgb(235, 240, 245)
internal val LABEL_TEXT = Rgb(203, 213, 225)
internal val VALUE_TEXT = Rgb(235, 240, 245)
internal val BOX_FILL = Rgb(30, 41, 59)
internal val BOX_FILL_HOVER = Rgb(44, 58, 84)
internal val BOX_BORDER = Rgb(71, 85, 105)
internal val HOVER_OUTLINE = Rgb(148, 163, 184)
internal val BUTTON_FILL = Rgb(45, 212, 191)
internal val BUTTON_FILL_HOVER = Rgb(94, 234, 212)
internal val BUTTON_FILL_BUSY = Rgb(24, 90, 84)
internal val BUTTON_TEXT = Rgb(13, 17, 23)
internal val STATUS_TEXT = Rgb(203, 213, 225)
internal val STATUS_ERROR = Rgb(248, 113, 113)

// A 5x7 bitmap font, row-major: 7 rows per glyph, each row's low
// 5 bits are the row's pixels, bit 4 the leftmost column. Index 0
// is the space (all clear); 1-26 are 'A'-'Z'; 27-36 are '0'-'9';
// 37-68 are the ASCII punctuation in order (see PUNCTUATION).
// Ported verbatim from xr_quad.cpp kFont — keep the two in sync.
// Anything else maps to the space.
internal val FONT: Array<IntArray> = arrayOf(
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
    intArrayOf(0x04, 0x04, 0x04, 0x04, 0x04, 0x00, 0x04),  // !
    intArrayOf(0x0A, 0x0A, 0x0A, 0x00, 0x00, 0x00, 0x00),  // "
    intArrayOf(0x0A, 0x0A, 0x1F, 0x0A, 0x1F, 0x0A, 0x0A),  // #
    intArrayOf(0x04, 0x0F, 0x14, 0x0E, 0x05, 0x1E, 0x04),  // $
    intArrayOf(0x18, 0x19, 0x02, 0x04, 0x08, 0x13, 0x03),  // %
    intArrayOf(0x0C, 0x12, 0x14, 0x08, 0x15, 0x12, 0x0D),  // &
    intArrayOf(0x04, 0x04, 0x08, 0x00, 0x00, 0x00, 0x00),  // '
    intArrayOf(0x02, 0x04, 0x08, 0x08, 0x08, 0x04, 0x02),  // (
    intArrayOf(0x08, 0x04, 0x02, 0x02, 0x02, 0x04, 0x08),  // )
    intArrayOf(0x00, 0x04, 0x15, 0x0E, 0x15, 0x04, 0x00),  // *
    intArrayOf(0x00, 0x04, 0x04, 0x1F, 0x04, 0x04, 0x00),  // +
    intArrayOf(0x00, 0x00, 0x00, 0x00, 0x0C, 0x04, 0x08),  // ,
    intArrayOf(0x00, 0x00, 0x00, 0x1F, 0x00, 0x00, 0x00),  // -
    intArrayOf(0x00, 0x00, 0x00, 0x00, 0x00, 0x0C, 0x0C),  // .
    intArrayOf(0x01, 0x02, 0x02, 0x04, 0x08, 0x08, 0x10),  // /
    intArrayOf(0x00, 0x0C, 0x0C, 0x00, 0x0C, 0x0C, 0x00),  // :
    intArrayOf(0x00, 0x0C, 0x0C, 0x00, 0x0C, 0x04, 0x08),  // ;
    intArrayOf(0x02, 0x04, 0x08, 0x10, 0x08, 0x04, 0x02),  // <
    intArrayOf(0x00, 0x00, 0x1F, 0x00, 0x1F, 0x00, 0x00),  // =
    intArrayOf(0x08, 0x04, 0x02, 0x01, 0x02, 0x04, 0x08),  // >
    intArrayOf(0x0E, 0x11, 0x01, 0x02, 0x04, 0x00, 0x04),  // ?
    intArrayOf(0x0E, 0x11, 0x17, 0x15, 0x16, 0x10, 0x0E),  // @
    intArrayOf(0x0E, 0x08, 0x08, 0x08, 0x08, 0x08, 0x0E),  // [
    intArrayOf(0x10, 0x08, 0x08, 0x04, 0x02, 0x02, 0x01),  // \
    intArrayOf(0x0E, 0x02, 0x02, 0x02, 0x02, 0x02, 0x0E),  // ]
    intArrayOf(0x04, 0x0A, 0x11, 0x00, 0x00, 0x00, 0x00),  // ^
    intArrayOf(0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x1F),  // _
    intArrayOf(0x08, 0x04, 0x02, 0x00, 0x00, 0x00, 0x00),  // `
    intArrayOf(0x02, 0x04, 0x04, 0x0E, 0x04, 0x04, 0x02),  // {
    intArrayOf(0x04, 0x04, 0x04, 0x04, 0x04, 0x04, 0x04),  // |
    intArrayOf(0x08, 0x04, 0x04, 0x0E, 0x04, 0x04, 0x08),  // }
    intArrayOf(0x00, 0x00, 0x0E, 0x15, 0x08, 0x00, 0x00),  // ~
)

internal const val PUNCTUATION_COUNT = 32

/** The 32 ASCII punctuation characters, in FONT order (indices 37–68). */
internal const val PUNCTUATION = "!\"#$%&'()*+,-./:;<=>?@[\\]^_`{|}~"

internal fun glyphRows(c: Char): IntArray {
    if (c in 'A'..'Z') return FONT[1 + (c - 'A')]
    if (c in '0'..'9') return FONT[27 + (c - '0')]
    val p = PUNCTUATION.indexOf(c)
    if (p >= 0) return FONT[37 + p]
    return FONT[0]
}

/** A base glyph scale (at 512 px tall) scaled to this height, at least 1. */
internal fun pxScale(base: Int, height: Int): Int =
    max(1, (base * height + 256) / 512)

/**
 * How many title characters one line holds at [scale]
 * (step 263 — docs/M6-READER-TITLE-FIT.md): the title
 * row's own math, shared so the fit never breaks at a
 * different width than the draw (the login status's
 * shape, step 262).
 */
fun panelTitleMaxChars(width: Int, scale: Int): Int =
    max(1, width / (6 * max(1, scale)))

/**
 * The glyph scale a panel title draws at so it fits
 * whole (step 263; inventory titles step 264;
 * group/member-name titles step 265): the
 * panels' title scale, stepped down one size at a
 * time while the title is longer than the row holds
 * at that size, never below 1. The asset readers
 * (notecard, script, texture preview), the inventory
 * view, the attachment-point picker, the role picker,
 * the group-titles picker and the notice composer
 * title themselves with a user name — up to 63
 * characters for an asset, a group/member name
 * likewise past the row with its counts —
 * plus the panels' page / match counts —
 * but the title row holds only 42 at title type, so a
 * long name clipped to its prefix and the counts,
 * riding the tail, were the first thing lost. There
 * is no free row under the title to wrap onto (the
 * text area starts there), so the title steps down
 * instead: a short title draws exactly as before, a
 * long one whole at the smaller size. A title longer
 * than even scale 1 holds still clips to its prefix
 * at the draw.
 */
fun panelTitleScale(title: String, width: Int, height: Int): Int {
    var scale = pxScale(4, height)
    while (scale > 1 && title.length > panelTitleMaxChars(width, scale)) {
        scale--
    }
    return scale
}

/**
 * How many centred-title characters a free span of
 * [spanPx] pixels holds at [scale] (step 266 —
 * docs/M6-CONVERSATION-TITLE-FIT.md): the centred
 * draw's own width math (length * 6 * scale - scale),
 * shared so the fit never breaks at a different width
 * than the draw.
 */
fun centredTitleMaxChars(spanPx: Int, scale: Int): Int =
    max(1, (max(0, spanPx) + max(1, scale)) / (6 * max(1, scale)))

/**
 * The glyph scale a centred panel title draws at so it
 * fits whole inside the free span between the title
 * row's buttons (step 266): the panels' title scale,
 * stepped down one size at a time while the title is
 * longer than the span holds at that size, never below
 * 1. The conversation views title themselves with a
 * person's or group's name, centred — but the title
 * row's buttons (SAVE / FRIENDS / MUTE on the right,
 * OFFERS on the left in the chat view) leave a free
 * span far narrower than the panel, and the centred
 * draw clipped nothing: a long name ran off both
 * panel edges and under the buttons drawn after it,
 * so its middle and tail were lost. There is no free
 * row under the title to wrap onto (the log starts
 * there), so the title steps down instead: a short
 * title draws exactly as before, a long one whole at
 * the smaller size. A title longer than even scale 1
 * holds still clips to its prefix at the draw.
 */
fun centredTitleScale(title: String, spanPx: Int, height: Int): Int =
    centredTextScale(title, spanPx, height, 4)

/**
 * The glyph scale centred text draws at so it fits
 * whole inside a span of [spanPx] pixels, starting
 * from the [baseScale] type it would otherwise draw
 * at (step 267 — docs/M6-GROUP-TITLE-LABEL-FIT.md):
 * the title fit above, generalised to button labels.
 * The group detail's TITLE button names the title
 * currently shown — "TITLE: <title>", the title up
 * to 254 characters (step 75's ROLE_TITLE cap) —
 * centred unclipped at value type in a button 928 px
 * wide at the default panel, which holds 51: a long
 * title ran off both button edges and off the panel,
 * its middle and tail lost. There is no free row in
 * the button to wrap onto, so the label steps down
 * instead: a short label draws exactly as before, a
 * long one whole at the smaller size. A label longer
 * than even scale 1 holds (154 in that button) still
 * clips to its prefix at the draw.
 */
fun centredTextScale(text: String, spanPx: Int, height: Int, baseScale: Int): Int {
    var scale = pxScale(baseScale, height)
    while (scale > 1 && text.length > centredTitleMaxChars(spanPx, scale)) {
        scale--
    }
    return scale
}

/**
 * The one RGBA8 panel-buffer allocation (M6 step 562,
 * docs/M6-PANEL-PIXEL-ALLOCATION.md). Every panel rasterizer
 * sized its buffer as `panelPixelBuffer(width, height)` in Int
 * arithmetic: a 65536x65536 extent wrapped to a zero-length
 * array the drawing primitives then indexed past, and the
 * first extent past Int.MAX_VALUE bytes wrapped negative.
 * The byte count is Long here and refuses — on the same
 * require path the rasterizers already used for non-positive
 * extents — before any allocation; ordinary extents allocate
 * exactly what they did.
 */
internal fun panelPixelBuffer(width: Int, height: Int): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val bytes = width.toLong() * height.toLong() * 4L
    require(bytes <= Int.MAX_VALUE) {
        "panel pixel buffer too large: ${width}x$height needs $bytes bytes"
    }
    return ByteArray(bytes.toInt())
}

internal fun setPixel(pixels: ByteArray, width: Int, x: Int, y: Int, r: Int, g: Int, b: Int) {
    val offset = (y * width + x) * 4
    pixels[offset] = r.toByte()
    pixels[offset + 1] = g.toByte()
    pixels[offset + 2] = b.toByte()
    pixels[offset + 3] = 255.toByte()
}

internal fun fillRect(pixels: ByteArray, width: Int, height: Int, x0: Int, y0: Int, w: Int, h: Int, color: Rgb) {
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
internal fun drawRectOutline(pixels: ByteArray, width: Int, height: Int, x0: Int, y0: Int, w: Int, h: Int, thickness: Int, color: Rgb) {
    if (thickness <= 0 || w <= 0 || h <= 0) return
    fillRect(pixels, width, height, x0, y0, w, thickness, color)
    fillRect(pixels, width, height, x0, y0 + h - thickness, w, thickness, color)
    fillRect(pixels, width, height, x0, y0, thickness, h, color)
    fillRect(pixels, width, height, x0 + w - thickness, y0, thickness, h, color)
}

/**
 * A circle's outline, 1 px, centred on (cx, cy) — the
 * midpoint algorithm, clipped at the image edge (setPixel
 * does not clip, so every plotted point is checked first).
 * A radius of 0 or less draws nothing.
 */
internal fun drawCircleOutline(pixels: ByteArray, width: Int, height: Int, cx: Int, cy: Int, radius: Int, color: Rgb) {
    if (radius <= 0) return
    fun plot(x: Int, y: Int) {
        if (x in 0 until width && y in 0 until height) {
            setPixel(pixels, width, x, y, color.r, color.g, color.b)
        }
    }
    var x = 0
    var y = radius
    var d = 1 - radius
    while (x <= y) {
        plot(cx + x, cy + y)
        plot(cx - x, cy + y)
        plot(cx + x, cy - y)
        plot(cx - x, cy - y)
        plot(cx + y, cy + x)
        plot(cx - y, cy + x)
        plot(cx + y, cy - x)
        plot(cx - y, cy - x)
        if (d < 0) {
            d += 2 * x + 3
        } else {
            d += 2 * (x - y) + 5
            y--
        }
        x++
    }
}

/**
 * A filled circle centred on (cx, cy) — one horizontal span
 * per row, clipped by fillRect. A radius of 0 or less draws
 * nothing.
 */
internal fun fillCircle(pixels: ByteArray, width: Int, height: Int, cx: Int, cy: Int, radius: Int, color: Rgb) {
    if (radius <= 0) return
    for (dy in -radius..radius) {
        val dx = kotlin.math.sqrt((radius * radius - dy * dy).toDouble()).toInt()
        fillRect(pixels, width, height, cx - dx, cy + dy, 2 * dx + 1, 1, color)
    }
}

internal fun textWidth(text: String, scale: Int): Int =
    if (text.isEmpty()) 0 else text.length * 6 * scale - scale

internal fun drawText(pixels: ByteArray, width: Int, height: Int, text: String, scale: Int, x0: Int, y0: Int, color: Rgb) {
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

internal fun drawTextCentred(pixels: ByteArray, width: Int, height: Int, text: String, scale: Int, centerX: Int, y0: Int, color: Rgb) {
    val x0 = centerX - textWidth(text.uppercase(), scale) / 2
    drawText(pixels, width, height, text, scale, x0, y0, color)
}

/** One filled square per password character — never the glyph, never the text. */
internal fun drawPasswordMask(pixels: ByteArray, width: Int, height: Int, count: Int, scale: Int, x0: Int, y0: Int, color: Rgb) {
    val side = 2 * scale
    val advance = 6 * scale
    val textH = 7 * scale
    for (i in 0 until count) {
        fillRect(pixels, width, height, x0 + i * advance, y0 + (textH - side) / 2, side, side, color)
    }
}

/**
 * The panel background every live panel shares: the vertical
 * gradient (the native placeholder's formula, top row first)
 * plus the accent border on every edge.
 */
internal fun drawPanelBackground(pixels: ByteArray, width: Int, height: Int) {
    for (y in 0 until height) {
        val t = if (height > 1) (y * 256) / (height - 1) else 0
        val r = GRADIENT_TOP.r + (GRADIENT_BOTTOM.r - GRADIENT_TOP.r) * t / 256
        val g = GRADIENT_TOP.g + (GRADIENT_BOTTOM.g - GRADIENT_TOP.g) * t / 256
        val b = GRADIENT_TOP.b + (GRADIENT_BOTTOM.b - GRADIENT_TOP.b) * t / 256
        for (x in 0 until width) {
            setPixel(pixels, width, x, y, r, g, b)
        }
    }
    val border = pxScale(4, height)
    fillRect(pixels, width, height, 0, 0, width, border, BORDER)
    fillRect(pixels, width, height, 0, height - border, width, border, BORDER)
    fillRect(pixels, width, height, 0, 0, border, height, BORDER)
    fillRect(pixels, width, height, width - border, 0, border, height, BORDER)
}
