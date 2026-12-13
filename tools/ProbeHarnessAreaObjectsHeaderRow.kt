package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.AreaSearchQuery
import app.linkpoint.quest.xr.AreaSearchResultsState
import app.linkpoint.quest.xr.ObjectsCounts
import app.linkpoint.quest.xr.ObjectsPanelState
import app.linkpoint.quest.xr.areaSearchHeaderLine
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.objectsHeaderLine
import app.linkpoint.quest.xr.renderAreaSearchResultsPixels
import app.linkpoint.quest.xr.renderObjectsPanelPixels

/**
 * ProbeHarness section 374 (M6 step 320) lives in its
 * own file, like sections 332-373: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun areaObjectsHeaderRowFitChecks() {
    fun countPx(
        pixels: ByteArray, width: Int, x0: Int, y0: Int,
        w: Int, h: Int, r: Int, g: Int, b: Int,
    ): Int {
        var n = 0
        for (y in y0 until y0 + h) {
            for (x in x0 until x0 + w) {
                val o = (y * width + x) * 4
                if ((pixels[o].toInt() and 0xFF) == r &&
                    (pixels[o + 1].toInt() and 0xFF) == g &&
                    (pixels[o + 2].toInt() and 0xFF) == b
                ) {
                    n++
                }
            }
        }
        return n
    }
    // --- 374. M6, area-search / objects header lines
    // fit whole, step 320
    // (docs/M6-AREA-OBJECTS-HEADER-ROW-FIT.md).
    // Survey: step 319 fitted the script-question /
    // move-folder status lines; the offer / mute
    // DETAIL labels were checked and passed over
    // (counts and page only, past the 29-char span
    // only at ~100k wrapped detail lines), while
    // the shared counts band's two header lines
    // still clipped at 52 chars (624 px band beside
    // FILTER at line type 2): the area-search query
    // line joins the typed name / owner /
    // description filters with the result count,
    // and the objects counts line runs past 52 even
    // at single-digit counts, so both tails clipped.
    // Group powers / script-question pick passed
    // over, Asset Blacklist waits on Joe.
    // No new state, no wire/trunk/SEAM. Band
    // x 352 y 340 w 624 h 44, centre x 664, type 2
    // glyphs y 355 tall 14, stepped down y 358
    // glyphs 7 tall. LABEL 203,213,225.
    val longHeader = "A".repeat(80)
    fun areaRender(
        header: String = "",
        w: Int = 1024, h: Int = 512,
    ) = renderAreaSearchResultsPixels(
        AreaSearchResultsState(header = header), w, h,
    )
    fun objectsRender(
        header: String = "",
        w: Int = 1024, h: Int = 512,
    ) = renderObjectsPanelPixels(
        ObjectsPanelState(header = header), w, h,
    )
    check("area search draws a long header tail whole at the stepped-down scale") {
        val pixels = areaRender(header = longHeader)
        countPx(pixels, 1024, 850, 358, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 360, 352, 600, 5, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 360, 366, 600, 5, 203, 213, 225) == 0
    }
    check("a stepped-down area-search header stays centred inside the band") {
        val pixels = areaRender(header = longHeader)
        countPx(pixels, 1024, 430, 358, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 352, 358, 60, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 916, 358, 60, 7, 203, 213, 225) == 0
    }
    check("the short area-search header is unchanged at line type") {
        val pixels = areaRender(header = "BROWSE - 3 RESULTS")
        countPx(pixels, 1024, 560, 355, 200, 3, 203, 213, 225) > 0
    }
    check("a real three-filter area-search header fits whole") {
        val header = areaSearchHeaderLine(
            AreaSearchQuery(
                name = "armchair", ownerName = "pyn",
                description = "red",
            ),
            12,
        )
        val pixels = areaRender(header = header)
        header.length > 52 &&
            centredTextScale(header, 624, 512, 2) == 1 &&
            countPx(pixels, 1024, 800, 358, 60, 7, 203, 213, 225) > 0
    }
    check("objects draw a long header tail whole at the stepped-down scale") {
        val pixels = objectsRender(header = longHeader)
        countPx(pixels, 1024, 850, 358, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 360, 352, 600, 5, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 360, 366, 600, 5, 203, 213, 225) == 0
    }
    check("a stepped-down objects header stays centred inside the band") {
        val pixels = objectsRender(header = longHeader)
        countPx(pixels, 1024, 430, 358, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 352, 358, 60, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 916, 358, 60, 7, 203, 213, 225) == 0
    }
    check("the short objects header is unchanged at line type") {
        val pixels = objectsRender(header = "3 OBJECTS")
        countPx(pixels, 1024, 600, 355, 120, 3, 203, 213, 225) > 0
    }
    check("a real single-digit objects counts header fits whole") {
        val header = objectsHeaderLine(ObjectsCounts(1, 2, 3, 4, 5))
        val pixels = objectsRender(header = header)
        header.length > 52 &&
            centredTextScale(header.uppercase(), 624, 512, 2) == 1 &&
            countPx(pixels, 1024, 800, 358, 60, 7, 203, 213, 225) > 0
    }
    check("area / objects header clips only at the scale-1 floor at the half panel") {
        fun halfArea(n: Int): ByteArray = areaRender(
            header = "A".repeat(n), w = 512, h = 256,
        )
        fun halfObjects(n: Int): ByteArray = objectsRender(
            header = "A".repeat(n), w = 512, h = 256,
        )
        val clippedArea = halfArea(80)
        val clippedObjects = halfObjects(80)
        clippedArea.size == 512 * 256 * 4 &&
            clippedArea.contentEquals(halfArea(60)) &&
            !clippedArea.contentEquals(halfArea(10)) &&
            clippedObjects.contentEquals(halfObjects(60)) &&
            !clippedObjects.contentEquals(halfObjects(10)) &&
            countPx(clippedArea, 512, 180, 175, 300, 7, 203, 213, 225) > 0 &&
            countPx(clippedObjects, 512, 180, 175, 300, 7, 203, 213, 225) > 0
    }
    check("a 100-char area / objects header fits whole at scale 1, 52 stays, 53 steps") {
        val text = "A".repeat(100)
        centredTextScale(text, 624, 512, 2) == 1 &&
            centredTitleMaxChars(624, 1) >= text.length &&
            centredTextScale("V".repeat(52), 624, 512, 2) == 2 &&
            centredTextScale("V".repeat(53), 624, 512, 2) == 1 &&
            areaRender(header = "").size == 1024 * 512 * 4 &&
            objectsRender(header = "").size == 1024 * 512 * 4
    }
}
