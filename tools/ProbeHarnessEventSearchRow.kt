package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.EventSearchPanelState
import app.linkpoint.quest.xr.EventSearchRow
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.eventSearchRowText
import app.linkpoint.quest.xr.renderEventSearchPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 346 (M6 step 292) lives in its
 * own file, like sections 332-345: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun eventSearchRowFitChecks() {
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
    // --- 346. M6, event-search rows fit whole,
    // step 292 (docs/M6-EVENT-SEARCH-ROW-FIT.md).
    // Survey: steps 263-291 fitted titles, statuses, the
    // notice ATTACHED label and the inventory /
    // friend-list / transactions / group-notices /
    // objects / group-members / area-search /
    // task-contents / offer / friend-request / IM /
    // group / lure / group-invite rows; the event-search
    // rows still clipped at 77 chars (927 px list at
    // line type 2), while a 70-char event name +
    // " (Dec 8, 7:00 PM)" runs to 87, so the name tail
    // and the date clipped. The name is the grid's own
    // uncapped text. Chat log lines passed over: step
    // 260 wraps them whole. Group powers /
    // script-question pick passed over, Asset Blacklist
    // waits on Joe. No new state, no wire/trunk/SEAM.
    // Row 0 x 48 y 48 pitch 28, VALUE 235,240,245,
    // LABEL 203,213,225.
    val longRow = EventSearchRow(
        1L, "A".repeat(80), "Dec 8, 7:00 PM", UUID(0, 1),
    )
    fun eventRender(
        state: EventSearchPanelState, w: Int = 1024, h: Int = 512,
    ) = renderEventSearchPanelPixels(state, w, h)
    fun eventState(rows: List<EventSearchRow>) =
        EventSearchPanelState(rows = rows)
    check("event list draws a long row's date tail whole") {
        val pixels = eventRender(eventState(listOf(longRow)))
        eventSearchRowText(longRow.displayName, longRow.date).length == 97 &&
            countPx(pixels, 1024, 560, 58, 70, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down event row stays left-aligned inside the list") {
        val pixels = eventRender(eventState(listOf(longRow)))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short event row is unchanged at line type") {
        val pixels = eventRender(
            eventState(listOf(longRow.copy(displayName = "Jazz Night"))),
        )
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0
    }
    check("the date tail draws whole, not as another date's twin") {
        val named = longRow.copy(displayName = "A".repeat(70))
        val first = eventRender(eventState(listOf(named)))
        val second = eventRender(
            eventState(listOf(named.copy(date = "Dec 9, 8:00 PM"))),
        )
        !first.contentEquals(second) &&
            countPx(first, 1024, 510, 58, 60, 7, 235, 240, 245) > 0
    }
    check("a short event row under a long row keeps line type") {
        val pixels = eventRender(
            eventState(
                listOf(
                    longRow,
                    longRow.copy(eventId = 2L, displayName = "Jazz Night"),
                ),
            ),
        )
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("event list searching hint is unchanged") {
        val pixels = eventRender(EventSearchPanelState(searching = true))
        countPx(pixels, 1024, 48, 48, 927, 252, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) == 0
    }
    check("event list empty hint is unchanged") {
        val pixels = eventRender(eventState(emptyList()))
        countPx(pixels, 1024, 48, 48, 927, 252, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) == 0
    }
    check("event row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray {
            val row = longRow.copy(displayName = "A".repeat(n))
            return eventRender(eventState(listOf(row)), w = 512, h = 256)
        }
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char event row fits whole at scale 1") {
        val text = eventSearchRowText("A".repeat(122), "Dec 8, 7:00 PM")
        text.length == 139 && centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char event row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
