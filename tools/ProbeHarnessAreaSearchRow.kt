package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.AreaSearchHit
import app.linkpoint.quest.xr.AreaSearchResultsState
import app.linkpoint.quest.xr.areaSearchRowText
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderAreaSearchResultsPixels
import java.util.UUID

/**
 * ProbeHarness section 338 (M6 step 284) lives in its
 * own file, like sections 332-337: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun areaSearchRowFitChecks() {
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
    // --- 338. M6, area-search rows fit whole, step
    // 284 (docs/M6-AREA-SEARCH-ROW-FIT.md). Survey:
    // steps 263-283 fitted titles, statuses, the
    // notice ATTACHED label and the inventory /
    // friend / transactions / group-notices /
    // objects / group-members rows; the area-search
    // result rows still clipped at 77 chars (928 px
    // list at line type 2), while a quoted 60-char
    // object name + " - Prim #1234 - 12 m" runs to
    // 82 and its hidden form to 91, so the distance
    // and the HIDDEN mark clipped, and an unnamed
    // hit's quoted 60-char hover text ran to 89 with
    // the same tail lost. Names and hover text are
    // the grid's own uncapped text. Group powers /
    // script-question pick passed over, Asset
    // Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM. Row 0 x 48 y 48 pitch 28,
    // VALUE 235,240,245, LABEL 203,213,225.
    val longHit = AreaSearchHit(
        1234, UUID(0, 1), "A".repeat(60), "Prim", null, 12f,
    )
    fun resultsRender(
        rows: List<AreaSearchHit>, w: Int = 1024, h: Int = 512,
    ) = renderAreaSearchResultsPixels(
        AreaSearchResultsState(rows = rows), w, h,
    )
    check("area search draws a long row's distance tail whole") {
        val pixels = resultsRender(listOf(longHit))
        areaSearchRowText(longHit).length == 82 &&
            countPx(pixels, 1024, 498, 58, 42, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 928, 4, 235, 240, 245) == 0
    }
    check("a stepped-down area-search row stays left-aligned inside the list") {
        val pixels = resultsRender(listOf(longHit))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 276, 7, 235, 240, 245) == 0
    }
    check("the short area-search row is unchanged at line type") {
        val pixels = resultsRender(
            listOf(AreaSearchHit(1, UUID(0, 2), "Red Chair", "Prim", null, 5f)),
        )
        countPx(pixels, 1024, 48, 55, 928, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 235, 240, 245) > 0
    }
    check("the distance tail draws whole, not as a distanceless twin") {
        val withDistance = resultsRender(listOf(longHit))
        val shorter = resultsRender(listOf(longHit.copy(distanceM = null)))
        !withDistance.contentEquals(shorter) &&
            countPx(withDistance, 1024, 498, 58, 42, 7, 235, 240, 245) > 0
    }
    check("a short area-search row under a long row keeps line type") {
        val pixels = resultsRender(
            listOf(
                longHit,
                AreaSearchHit(1, UUID(0, 2), "Red Chair", "Prim", null, 5f),
            ),
        )
        countPx(pixels, 1024, 48, 58, 928, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 928, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 928, 3, 235, 240, 245) > 0
    }
    check("area search draws a hidden row's HIDDEN tail whole, dim") {
        val hidden = longHit.copy(hidden = true)
        val pixels = resultsRender(listOf(hidden))
        areaSearchRowText(hidden).length == 91 &&
            countPx(pixels, 1024, 540, 58, 54, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 48, 928, 28, 235, 240, 245) == 0
    }
    check("area search draws an unnamed hit's HIDDEN tail whole") {
        val unnamed = AreaSearchHit(
            1234, UUID(0, 3), null, "Mesh", "H".repeat(60), 12f, hidden = true,
        )
        val pixels = resultsRender(listOf(unnamed))
        areaSearchRowText(unnamed).length == 89 &&
            countPx(pixels, 1024, 528, 58, 54, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 700, 58, 276, 7, 203, 213, 225) == 0
    }
    check("area-search row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int) = resultsRender(
            listOf(longHit.copy(name = "A".repeat(n))), w = 512, h = 256,
        )
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 464, 7, 235, 240, 245) > 0
    }
    check("a 139-char area-search row fits whole at scale 1") {
        val text = areaSearchRowText(longHit.copy(name = "A".repeat(117)))
        text.length == 139 && centredTextScale(text, 928, 512, 2) == 1 &&
            centredTitleMaxChars(928, 1) >= text.length
    }
    check("a 77-char area-search row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 928, 512, 2) == 2 &&
            centredTextScale(steps, 928, 512, 2) == 1
    }
}
