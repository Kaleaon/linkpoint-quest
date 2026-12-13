package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.RadarPanelState
import app.linkpoint.quest.xr.RadarRow
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderRadarPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 383 (M6 step 329) lives in its
 * own file, like sections 332-382: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun radarRowFitChecks() {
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
    // --- 383. M6, radar rows fit whole, step 329
    // (docs/M6-RADAR-ROW-FIT.md). Survey: the radar
    // row still clipped at 20 chars -- the name area
    // beside OFFER / REQUEST is only 240 px at the
    // default panel -- losing a long grid-supplied
    // resident name's tail and the distance with it.
    // The header / NO MATCHES are short fixed lines.
    // Group powers / script-question pick passed
    // over, Asset Blacklist waits on Joe. No new
    // state, no wire/trunk/SEAM. List x 488, header
    // y 60, row 0 y 88, type 2 glyphs at row+7,
    // stepped down at row+10 glyphs 7 tall, pitch 28.
    // VALUE 235,240,245; LABEL 203,213,225.
    fun renderRadar(
        name: String = "Pyn",
        resolved: Boolean = true,
        secondName: String? = null,
        w: Int = 1024, h: Int = 512,
    ): ByteArray {
        val rows = mutableListOf(
            RadarRow(UUID(0, 1), name, 12f, resolved),
        )
        if (secondName != null) {
            rows += RadarRow(UUID(0, 2), secondName, 12f, true)
        }
        return renderRadarPanelPixels(
            RadarPanelState(rows = rows, headKnown = true), w, h,
        )
    }
    check("radar draws a long row tail whole at the stepped-down scale") {
        val pixels = renderRadar(name = "A".repeat(30))
        countPx(pixels, 1024, 686, 98, 40, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 500, 95, 200, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 500, 105, 200, 3, 235, 240, 245) == 0
    }
    check("a stepped-down radar row stays inside the name area") {
        val pixels = renderRadar(name = "A".repeat(30))
        countPx(pixels, 1024, 488, 98, 40, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 728, 98, 10, 7, 235, 240, 245) == 0
    }
    check("the short radar row is unchanged at line type") {
        val pixels = renderRadar()
        countPx(pixels, 1024, 488, 95, 120, 3, 235, 240, 245) > 0
    }
    check("an unresolved long radar row keeps its dim colour stepped down") {
        val pixels = renderRadar(name = "A".repeat(30), resolved = false)
        countPx(pixels, 1024, 686, 98, 40, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 686, 98, 40, 7, 235, 240, 245) == 0
    }
    check("a second long radar row steps down in its own pitch") {
        val pixels = renderRadar(secondName = "A".repeat(30))
        countPx(pixels, 1024, 686, 126, 40, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 488, 95, 120, 3, 235, 240, 245) > 0
    }
    check("a real long radar row fits whole at scale 1") {
        val line = "A".repeat(33) + " - 12 M"
        line.length == 40 &&
            centredTextScale(line, 240, 512, 2) == 1 &&
            centredTitleMaxChars(240, 1) >= line.length &&
            countPx(renderRadar(name = "A".repeat(33)), 1024, 704, 98, 24, 7, 235, 240, 245) > 0
    }
    check("the radar header keeps line type while a row steps down") {
        val pixels = renderRadar(name = "A".repeat(30))
        countPx(pixels, 1024, 488, 60, 120, 3, 203, 213, 225) > 0
    }
    check("radar rows clip only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray = renderRadar(
            name = "A".repeat(n), w = 512, h = 256,
        )
        val clipped = half(40)
        clipped.size == 512 * 256 * 4 &&
            clipped.contentEquals(half(33)) &&
            !clipped.contentEquals(half(3))
    }
    check("40-char radar rows fit whole at scale 1, boundaries stay then step") {
        val text = "A".repeat(40)
        centredTextScale(text, 240, 512, 2) == 1 &&
            centredTitleMaxChars(240, 1) >= text.length &&
            centredTextScale("V".repeat(20), 240, 512, 2) == 2 &&
            centredTextScale("V".repeat(21), 240, 512, 2) == 1 &&
            renderRadar().size == 1024 * 512 * 4
    }
    check("a radar row past the floor clips to the same prefix") {
        renderRadar(name = "A".repeat(60))
            .contentEquals(renderRadar(name = "A".repeat(40))) &&
            !renderRadar(name = "A".repeat(60))
                .contentEquals(renderRadar(name = "A".repeat(30)))
    }
}
