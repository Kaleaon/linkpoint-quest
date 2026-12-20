package app.linkpoint.quest.xr

/**
 * The nameplate rasterizer (M5 social, part 1 — docs/M5-SOCIAL.md):
 * one resident's plate text into RGBA8, top row first, drawn with
 * the shared 5×7 font ([PanelPixels.kt]) so a nameplate and a
 * login panel never disagree about a glyph. The text renders
 * UPPERCASE — the font has no lowercase, the same as every panel
 * (docs/M4-TOUCH-LOCOMOTION.md) — so "Test Resident" and "TEST
 * RESIDENT" plate identically.
 *
 * The image is the plate's background + centred text: a dark
 * panel-bottom background ([GRADIENT_BOTTOM]) with title-white
 * text ([TITLE_TEXT]). The plate is fullbright in-world (the
 * scene's [NAMEPLATE_APPEARANCE]), so it reads in the dark like
 * UI, not like a lit prim.
 *
 * Pure Kotlin, no Android imports. The size function is the
 * single source of truth for the plate's aspect: the presence
 * plan ([plateFor]) sizes the world plate from these same pixels,
 * so the world size and the raster can never disagree.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One glyph's scale on a plate (5×7 → 20×28 px per character). */
const val NAMEPLATE_PIXEL_SCALE: Int = 4

/** Blank pixels on each side of the text (top/bottom too). */
const val NAMEPLATE_PADDING_PX: Int = 8

/** Blank pixels between the name line and the group line on a two-line plate. */
const val NAMEPLATE_LINE_GAP_PX: Int = 4

/**
 * The plate's pixel size for [text] (+ [subText] on a
 * two-line plate, M6 step 142 — docs/M6-OWN-NAMEPLATE.md):
 * the wider line's width + padding by the glyph height +
 * padding — plus the gap + a second glyph row while a
 * second line stands. A one-line plate sizes exactly as
 * before: the second line never changes it.
 */
internal fun nameplatePixelSize(text: String, subText: String? = null): Pair<Int, Int> {
    val textWidthPx = textWidth(text, NAMEPLATE_PIXEL_SCALE)
    val subWidthPx = subText?.let { textWidth(it, NAMEPLATE_PIXEL_SCALE) } ?: 0
    val width = maxOf(textWidthPx, subWidthPx) + 2 * NAMEPLATE_PADDING_PX
    val height = 7 * NAMEPLATE_PIXEL_SCALE + 2 * NAMEPLATE_PADDING_PX +
        if (subText != null) NAMEPLATE_LINE_GAP_PX + 7 * NAMEPLATE_PIXEL_SCALE else 0
    return width to height
}

/**
 * The plate's world size in metres (M6 step 332,
 * docs/M6-NAMEPLATE-FIT.md): the raster's aspect at the
 * full [NAMEPLATE_HEIGHT_M] while the wider line fits
 * [NAMEPLATE_MAX_TEXT_CHARS] — exactly the size plates
 * always had — and past that the width holds at that
 * 15-character plate's width while the height shrinks in
 * proportion, so a whole 31-character name stands in
 * smaller text on a plate no wider than today's instead
 * of losing its tail. Aspect is preserved either way, so
 * the raster never stretches. The cap is per plate shape:
 * a two-line plate caps at its own 15-character width.
 */
internal fun nameplateWorldSize(text: String, subText: String? = null): Pair<Float, Float> {
    val (pixelWidth, pixelHeight) = nameplatePixelSize(text, subText)
    val capPixelWidth = textWidth(
        " ".repeat(NAMEPLATE_MAX_TEXT_CHARS), NAMEPLATE_PIXEL_SCALE,
    ) + 2 * NAMEPLATE_PADDING_PX
    val fittedPixelWidth = minOf(pixelWidth, capPixelWidth)
    val widthM = NAMEPLATE_HEIGHT_M * fittedPixelWidth / pixelHeight
    val heightM = widthM * pixelHeight / pixelWidth
    return widthM to heightM
}

/** One rasterized plate: RGBA8 pixels, top row first, plus its size. */
data class NameplatePixels(
    val pixels: ByteArray,
    val width: Int,
    val height: Int,
)

/**
 * Renders [text] into a plate image: the dark background
 * filled, the text centred in title white. An empty text still
 * renders a (narrow) plate — the caller never passes one (the
 * fallback "Resident" stands in), but the rasterizer does not
 * crash on it. A [subText] (M6 step 142) draws centred on a
 * second line below the first, in the same white — the own
 * plate's group label — and the image grows by the gap + one
 * glyph row to hold it.
 */
fun renderNameplatePixels(text: String, subText: String? = null): NameplatePixels {
    val (width, height) = nameplatePixelSize(text, subText)
    val pixels = panelPixelBuffer(width, height)
    fillRect(pixels, width, height, 0, 0, width, height, GRADIENT_BOTTOM)
    drawTextCentred(
        pixels, width, height, text,
        NAMEPLATE_PIXEL_SCALE, width / 2, NAMEPLATE_PADDING_PX, TITLE_TEXT,
    )
    if (subText != null) {
        drawTextCentred(
            pixels, width, height, subText,
            NAMEPLATE_PIXEL_SCALE, width / 2,
            NAMEPLATE_PADDING_PX + 7 * NAMEPLATE_PIXEL_SCALE + NAMEPLATE_LINE_GAP_PX,
            TITLE_TEXT,
        )
    }
    return NameplatePixels(pixels, width, height)
}
