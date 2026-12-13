package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.LandmarkEntry
import app.linkpoint.quest.xr.LandmarkPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderLandmarkPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 350 (M6 step 296) lives in its
 * own file, like sections 332-349: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun landmarkRowFitChecks() {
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
    // --- 350. M6, landmark rows fit whole,
    // step 296 (docs/M6-LANDMARK-ROW-FIT.md).
    // Survey: steps 263-295 fitted titles, statuses, the
    // notice ATTACHED label and the inventory /
    // friend-list / transactions / group-notices /
    // objects / group-members / area-search /
    // task-contents / offer / friend-request / IM /
    // group / lure / group-invite / event-search /
    // group-search / place-search / people-search
    // rows; the landmark picker rows still clipped at
    // 77 chars (927 px list at line type 2), while a
    // landmark name runs well past that, so the
    // name's tail clipped. The name is the grid's own
    // uncapped text. Chat log lines passed over: step
    // 260 wraps them whole. Group powers /
    // script-question pick passed over, Asset
    // Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM.
    // Row 0 x 48 y 48 pitch 28, VALUE 235,240,245,
    // LABEL 203,213,225.
    val longRow = LandmarkEntry(UUID(0, 1), "A".repeat(99))
    fun landmarkRender(
        state: LandmarkPanelState, w: Int = 1024, h: Int = 512,
    ) = renderLandmarkPanelPixels(state, w, h)
    fun landmarkState(rows: List<LandmarkEntry>) =
        LandmarkPanelState(entries = rows)
    check("landmark list draws a long row's tail whole") {
        val pixels = landmarkRender(landmarkState(listOf(longRow)))
        longRow.label.length == 99 &&
            countPx(pixels, 1024, 560, 58, 70, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down landmark row stays left-aligned inside the list") {
        val pixels = landmarkRender(landmarkState(listOf(longRow)))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short landmark row is unchanged at line type") {
        val pixels = landmarkRender(
            landmarkState(
                listOf(longRow.copy(name = "Jazz Club")),
            ),
        )
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0
    }
    check("the landmark tail draws whole, not as a shorter twin") {
        val named = longRow.copy(name = "A".repeat(90))
        val first = landmarkRender(landmarkState(listOf(named)))
        val second = landmarkRender(
            landmarkState(listOf(named.copy(name = "A".repeat(80)))),
        )
        !first.contentEquals(second) &&
            countPx(first, 1024, 540, 58, 60, 7, 235, 240, 245) > 0
    }
    check("a short landmark row under a long row keeps line type") {
        val pixels = landmarkRender(
            landmarkState(
                listOf(
                    longRow,
                    longRow.copy(
                        itemId = UUID(0, 2), name = "Jazz Club",
                    ),
                ),
            ),
        )
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("landmark list loading hint is unchanged") {
        val pixels = landmarkRender(LandmarkPanelState(loading = true))
        countPx(pixels, 1024, 48, 48, 927, 252, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) == 0
    }
    check("landmark list empty hint is unchanged") {
        val pixels = landmarkRender(landmarkState(emptyList()))
        countPx(pixels, 1024, 48, 48, 927, 252, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) == 0
    }
    check("landmark row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray {
            val row = longRow.copy(name = "A".repeat(n))
            return landmarkRender(landmarkState(listOf(row)), w = 512, h = 256)
        }
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char landmark row fits whole at scale 1") {
        val text = "A".repeat(139)
        text.length == 139 && centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char landmark row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
