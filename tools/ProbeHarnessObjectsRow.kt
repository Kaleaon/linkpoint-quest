package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ObjectRow
import app.linkpoint.quest.xr.ObjectsPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.objectRowText
import app.linkpoint.quest.xr.renderObjectsPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 336 (M6 step 282) lives in its
 * own file, like sections 332-335: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun objectsRowFitChecks() {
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
    // --- 336. M6, objects row fits whole, step 282
    // (docs/M6-OBJECTS-ROW-FIT.md). Survey: steps
    // 263-281 fitted titles, statuses, the notice
    // ATTACHED label and the inventory / friend /
    // transactions / group-notices rows; objects
    // rows still clipped at 77 chars (928 px list
    // at line type 2), while "Mesh #1234" + a
    // 60-char hover text in quotes + " - 12 m" +
    // " (HIDDEN)" runs to 89, so the distance and
    // the HIDDEN mark clipped off the end. Hover
    // text is grid-supplied and uncapped. Group
    // powers / script-question pick passed over,
    // Asset Blacklist waits on Joe. No new state,
    // no wire/trunk/SEAM. Row 0 x 48 y 48 pitch 28,
    // VALUE 235,240,245, LABEL 203,213,225.
    fun row(hover: String, hidden: Boolean = false) = ObjectRow(
        1234L, UUID(0, 1), "Mesh", hover, 12f, hidden,
    )
    fun objectsRender(
        rows: List<ObjectRow>, w: Int = 1024, h: Int = 512,
    ) = renderObjectsPanelPixels(ObjectsPanelState(rows = rows), w, h)
    val long = row("S".repeat(60))
    check("objects draw a long row's distance tail whole") {
        val pixels = objectsRender(listOf(long))
        objectRowText(long).length == 80 &&
            countPx(pixels, 1024, 486, 58, 42, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 928, 4, 235, 240, 245) == 0
    }
    check("a stepped-down objects row stays left-aligned inside the list") {
        val pixels = objectsRender(listOf(long))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 276, 7, 235, 240, 245) == 0
    }
    check("the short objects row is unchanged at line type") {
        val pixels = objectsRender(listOf(row("Lamp")))
        countPx(pixels, 1024, 48, 55, 928, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 235, 240, 245) > 0
    }
    check("a long hidden row's HIDDEN mark still fits, dim") {
        val e = row("S".repeat(60), hidden = true)
        val pixels = objectsRender(listOf(e))
        objectRowText(e).length == 89 &&
            countPx(pixels, 1024, 528, 58, 54, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 58, 928, 7, 235, 240, 245) == 0
    }
    check("the distance draws whole, not as a distanceless twin") {
        val withDistance = objectsRender(listOf(long))
        val shorter = objectsRender(
            listOf(ObjectRow(1234L, UUID(0, 1), "Mesh", "S".repeat(60), null)),
        )
        !withDistance.contentEquals(shorter) &&
            countPx(withDistance, 1024, 486, 58, 42, 7, 235, 240, 245) > 0
    }
    check("a short objects row under a long row keeps line type") {
        val pixels = objectsRender(listOf(long, row("Lamp")))
        countPx(pixels, 1024, 48, 58, 928, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 928, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 928, 3, 235, 240, 245) > 0
    }
    check("a very long hover text's tail still fits on an objects row") {
        val e = row("S".repeat(110))
        val pixels = objectsRender(listOf(e))
        objectRowText(e).length == 130 &&
            countPx(pixels, 1024, 786, 58, 42, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 235, 240, 245) == 0
    }
    check("objects row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int) = objectsRender(
            listOf(row("S".repeat(n))), w = 512, h = 256,
        )
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(40)) &&
            countPx(clipped, 512, 24, 27, 464, 7, 235, 240, 245) > 0
    }
    check("a 139-char hidden objects row fits whole at scale 1") {
        val text = objectRowText(row("S".repeat(110), hidden = true))
        text.length == 139 && centredTextScale(text, 928, 512, 2) == 1 &&
            centredTitleMaxChars(928, 1) >= text.length
    }
    check("a 77-char objects row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 928, 512, 2) == 2 &&
            centredTextScale(steps, 928, 512, 2) == 1
    }
}
