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

/** The plate's pixel size for [text]: text width + padding by glyph height + padding. */
internal fun nameplatePixelSize(text: String): Pair<Int, Int> {
    val width = textWidth(text, NAMEPLATE_PIXEL_SCALE) + 2 * NAMEPLATE_PADDING_PX
    val height = 7 * NAMEPLATE_PIXEL_SCALE + 2 * NAMEPLATE_PADDING_PX
    return width to height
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
 * crash on it.
 */
fun renderNameplatePixels(text: String): NameplatePixels {
    val (width, height) = nameplatePixelSize(text)
    val pixels = ByteArray(width * height * 4)
    fillRect(pixels, width, height, 0, 0, width, height, GRADIENT_BOTTOM)
    drawTextCentred(
        pixels, width, height, text,
        NAMEPLATE_PIXEL_SCALE, width / 2, NAMEPLATE_PADDING_PX, TITLE_TEXT,
    )
    return NameplatePixels(pixels, width, height)
}
