package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.GroupNoticeEntry
import app.linkpoint.quest.xr.GroupNoticesPanelMode
import app.linkpoint.quest.xr.GroupNoticesPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderGroupNoticesPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 335 (M6 step 281) lives in its
 * own file, like sections 332-334: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun groupNoticesRowFitChecks() {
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
    // --- 335. M6, group-notices row fits whole, step
    // 281 (docs/M6-GROUP-NOTICES-ROW-FIT.md). Survey:
    // steps 263-280 fitted titles, statuses, the
    // notice ATTACHED label and the inventory /
    // friend / transactions rows; group-notices rows
    // still clipped at 77 chars (928 px list at line
    // type 2), while a 50-char subject + " - " + a
    // 20-char sender + " (2026-01-01)" runs to 86,
    // so the date clipped off the end. Group powers /
    // script-question pick passed over, Asset
    // Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM. Row 0 x 48 y 48 pitch 28,
    // VALUE 235,240,245.
    fun entry(subject: String, from: String) = GroupNoticeEntry(
        UUID(0, 1), UUID(0, 2), 1767225600L, from, subject,
    )
    fun noticesRender(
        notices: List<GroupNoticeEntry>, w: Int = 1024, h: Int = 512,
    ) = renderGroupNoticesPanelPixels(
        GroupNoticesPanelState(GroupNoticesPanelMode.LIST, notices = notices), w, h,
    )
    val long = entry("S".repeat(50), "N".repeat(20))
    check("group notices draw a long row's date tail whole") {
        val pixels = noticesRender(listOf(long))
        long.rowLine().length == 86 &&
            countPx(pixels, 1024, 492, 58, 72, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 928, 4, 235, 240, 245) == 0
    }
    check("a stepped-down group-notices row stays left-aligned inside the list") {
        val pixels = noticesRender(listOf(long))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 276, 7, 235, 240, 245) == 0
    }
    check("the short group-notices row is unchanged at line type") {
        val pixels = noticesRender(listOf(entry("Dance night", "Pyn")))
        countPx(pixels, 1024, 48, 55, 928, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 235, 240, 245) > 0
    }
    check("a long subject's sender still fits on a group-notices row") {
        val e = entry("S".repeat(70), "Pyn")
        val pixels = noticesRender(listOf(e))
        e.rowLine().length == 89 &&
            countPx(pixels, 1024, 486, 58, 48, 7, 235, 240, 245) > 0
    }
    check("the date draws whole, not as a dateless twin") {
        val withDate = noticesRender(listOf(long))
        val shorter = noticesRender(listOf(entry("S".repeat(50), "N".repeat(7))))
        !withDate.contentEquals(shorter) &&
            countPx(withDate, 1024, 492, 58, 72, 7, 235, 240, 245) > 0
    }
    check("a short group-notices row under a long row keeps line type") {
        val pixels = noticesRender(listOf(long, entry("Dance night", "Pyn")))
        countPx(pixels, 1024, 48, 58, 928, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 928, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 928, 3, 235, 240, 245) > 0
    }
    check("a very long subject's tail still fits on a group-notices row") {
        val e = entry("S".repeat(110), "Pyn")
        val pixels = noticesRender(listOf(e))
        e.rowLine().length == 129 &&
            countPx(pixels, 1024, 750, 58, 72, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 235, 240, 245) == 0
    }
    check("group-notices row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int) = noticesRender(
            listOf(entry("S".repeat(n), "Pyn")), w = 512, h = 256,
        )
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(40)) &&
            countPx(clipped, 512, 24, 27, 464, 7, 235, 240, 245) > 0
    }
    check("a 129-char group-notices row fits whole at scale 1") {
        val text = entry("S".repeat(110), "Pyn").rowLine()
        text.length == 129 && centredTextScale(text, 928, 512, 2) == 1 &&
            centredTitleMaxChars(928, 1) >= text.length
    }
    check("a 77-char group-notices row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 928, 512, 2) == 2 &&
            centredTextScale(steps, 928, 512, 2) == 1
    }
}
