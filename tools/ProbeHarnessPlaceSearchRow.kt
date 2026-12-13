package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.PlaceSearchPanelState
import app.linkpoint.quest.xr.PlaceSearchRow
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.placeSearchRowText
import app.linkpoint.quest.xr.renderPlaceSearchPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 348 (M6 step 294) lives in its
 * own file, like sections 332-347: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun placeSearchRowFitChecks() {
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
    // --- 348. M6, place-search rows fit whole,
    // step 294 (docs/M6-PLACE-SEARCH-ROW-FIT.md).
    // Survey: steps 263-293 fitted titles, statuses, the
    // notice ATTACHED label and the inventory /
    // friend-list / transactions / group-notices /
    // objects / group-members / area-search /
    // task-contents / offer / friend-request / IM /
    // group / lure / group-invite / event-search /
    // group-search rows; the place-search rows still
    // clipped at 77 chars (927 px list at line type 2),
    // while a 70-char place name + " (DWELL 1234)" runs
    // to 83, so the name tail and dwell clipped. The
    // name is the grid's own uncapped text. Chat log
    // lines passed over: step 260 wraps them whole.
    // Group powers / script-question pick passed over,
    // Asset Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM.
    // Row 0 x 48 y 48 pitch 28, VALUE 235,240,245,
    // LABEL 203,213,225.
    val longRow = PlaceSearchRow(
        UUID(0, 1), "A".repeat(80), 1234f,
    )
    fun placeRender(
        state: PlaceSearchPanelState, w: Int = 1024, h: Int = 512,
    ) = renderPlaceSearchPanelPixels(state, w, h)
    fun placeState(rows: List<PlaceSearchRow>) =
        PlaceSearchPanelState(rows = rows)
    check("place list draws a long row's dwell tail whole") {
        val pixels = placeRender(placeState(listOf(longRow)))
        placeSearchRowText(
            longRow.displayName, longRow.dwell,
        ).length == 93 &&
            countPx(pixels, 1024, 560, 58, 70, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down place row stays left-aligned inside the list") {
        val pixels = placeRender(placeState(listOf(longRow)))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short place row is unchanged at line type") {
        val pixels = placeRender(
            placeState(listOf(longRow.copy(displayName = "Jazz Club"))),
        )
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0
    }
    check("the dwell tail draws whole, not as another dwell's twin") {
        val named = longRow.copy(displayName = "A".repeat(70))
        val first = placeRender(placeState(listOf(named)))
        val second = placeRender(
            placeState(listOf(named.copy(dwell = 5678f))),
        )
        !first.contentEquals(second) &&
            countPx(first, 1024, 510, 58, 60, 7, 235, 240, 245) > 0
    }
    check("a short place row under a long row keeps line type") {
        val pixels = placeRender(
            placeState(
                listOf(
                    longRow,
                    longRow.copy(
                        parcelId = UUID(0, 2), displayName = "Jazz Club",
                    ),
                ),
            ),
        )
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("place list searching hint is unchanged") {
        val pixels = placeRender(PlaceSearchPanelState(searching = true))
        countPx(pixels, 1024, 48, 48, 927, 252, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) == 0
    }
    check("place list empty hint is unchanged") {
        val pixels = placeRender(placeState(emptyList()))
        countPx(pixels, 1024, 48, 48, 927, 252, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) == 0
    }
    check("place row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray {
            val row = longRow.copy(displayName = "A".repeat(n))
            return placeRender(placeState(listOf(row)), w = 512, h = 256)
        }
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char place row fits whole at scale 1") {
        val text = placeSearchRowText("A".repeat(126), 1234f)
        text.length == 139 && centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char place row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
