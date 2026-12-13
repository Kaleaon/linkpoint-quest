package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.GroupNoticeSendPanelState
import app.linkpoint.quest.xr.GroupSearchPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.groupSearchFilterStatus
import app.linkpoint.quest.xr.noticePreviewFilterStatus
import app.linkpoint.quest.xr.renderGroupNoticeSendPanelPixels
import app.linkpoint.quest.xr.renderGroupSearchPanelPixels

/**
 * ProbeHarness section 379 (M6 step 325) lives in its
 * own file, like sections 332-378: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun groupSearchNoticeSendStatusRowFitChecks() {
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
    // --- 379. M6, group-search / group-notice-send
    // status lines fit whole, step 325
    // (docs/M6-GROUP-SEARCH-NOTICE-SEND-STATUS-ROW-FIT.md).
    // Survey: step 324 fitted the script /
    // task-contents statuses and named
    // texture-preview / group-search next.
    // Texture-preview passed over (short fixed
    // statuses only); group-search and
    // group-notice-send both still clipped at 85
    // chars, losing a long filter query's (63
    // chars) counts tail. Friend-rights likewise
    // short-fixed. Group powers / script-question
    // pick passed over, Asset Blacklist waits on Joe.
    // No new state, no wire/trunk/SEAM. Status row
    // y 478 type 2, stepped down y 481 glyphs 7
    // tall, centre x 512. STATUS 203,213,225.
    fun renderGroupSearch(
        status: String = "",
        w: Int = 1024, h: Int = 512,
    ) = renderGroupSearchPanelPixels(
        GroupSearchPanelState(status = status), w, h,
    )
    fun renderNoticeSend(
        status: String = "",
        w: Int = 1024, h: Int = 512,
    ) = renderGroupNoticeSendPanelPixels(
        GroupNoticeSendPanelState(status = status), w, h,
    )
    check("group-search draws a long status tail whole at the stepped-down scale") {
        val pixels = renderGroupSearch(status = "A".repeat(100))
        countPx(pixels, 1024, 760, 481, 45, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 300, 478, 400, 2, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 300, 489, 400, 3, 203, 213, 225) == 0
    }
    check("a stepped-down group-search status stays centred inside the panel") {
        val pixels = renderGroupSearch(status = "A".repeat(100))
        countPx(pixels, 1024, 220, 481, 40, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 10, 481, 180, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 830, 481, 180, 7, 203, 213, 225) == 0
    }
    check("the short group-search status is unchanged at status type") {
        val pixels = renderGroupSearch(status = "NOT CONNECTED")
        countPx(pixels, 1024, 470, 478, 80, 3, 203, 213, 225) > 0
    }
    check("a real long-query group-search filter status fits whole") {
        val status = groupSearchFilterStatus("A".repeat(63), 1234, 5678)
        val pixels = renderGroupSearch(status = status)
        status.length > 85 &&
            centredTextScale(status.uppercase(), 1024, 512, 2) == 1 &&
            countPx(pixels, 1024, 720, 481, 45, 7, 203, 213, 225) > 0
    }
    check("group-notice-send draws a long status tail whole at the stepped-down scale") {
        val pixels = renderNoticeSend(status = "A".repeat(100))
        countPx(pixels, 1024, 760, 481, 45, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 300, 478, 400, 2, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 300, 489, 400, 3, 203, 213, 225) == 0
    }
    check("a stepped-down group-notice-send status stays centred inside the panel") {
        val pixels = renderNoticeSend(status = "A".repeat(100))
        countPx(pixels, 1024, 220, 481, 40, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 10, 481, 180, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 830, 481, 180, 7, 203, 213, 225) == 0
    }
    check("the short group-notice-send status is unchanged at status type") {
        val pixels = renderNoticeSend(status = "NOT CONNECTED")
        countPx(pixels, 1024, 470, 478, 80, 3, 203, 213, 225) > 0
    }
    check("a real long-query group-notice-send filter status fits whole") {
        val status = noticePreviewFilterStatus("A".repeat(63), 1234, 5678)
        val pixels = renderNoticeSend(status = status)
        status.length > 85 &&
            centredTextScale(status.uppercase(), 1024, 512, 2) == 1 &&
            countPx(pixels, 1024, 720, 481, 45, 7, 203, 213, 225) > 0
    }
    check("group-search / group-notice-send statuses clip only at the scale-1 floor at the half panel") {
        fun halfGroupSearch(n: Int): ByteArray = renderGroupSearch(
            status = "A".repeat(n), w = 512, h = 256,
        )
        fun halfNoticeSend(n: Int): ByteArray = renderNoticeSend(
            status = "A".repeat(n), w = 512, h = 256,
        )
        val clippedGroupSearch = halfGroupSearch(120)
        val clippedNoticeSend = halfNoticeSend(120)
        clippedGroupSearch.size == 512 * 256 * 4 &&
            clippedGroupSearch.contentEquals(halfGroupSearch(100)) &&
            !clippedGroupSearch.contentEquals(halfGroupSearch(10)) &&
            clippedNoticeSend.contentEquals(halfNoticeSend(100)) &&
            !clippedNoticeSend.contentEquals(halfNoticeSend(10)) &&
            countPx(clippedGroupSearch, 512, 60, 240, 390, 7, 203, 213, 225) > 0 &&
            countPx(clippedNoticeSend, 512, 60, 240, 390, 7, 203, 213, 225) > 0
    }
    check("100-char group-search / group-notice-send statuses fit whole at scale 1, boundaries stay then step") {
        val text = "A".repeat(100)
        centredTextScale(text, 1024, 512, 2) == 1 &&
            centredTitleMaxChars(1024, 1) >= text.length &&
            centredTextScale("V".repeat(85), 1024, 512, 2) == 2 &&
            centredTextScale("V".repeat(86), 1024, 512, 2) == 1 &&
            renderGroupSearch().size == 1024 * 512 * 4 &&
            renderNoticeSend().size == 1024 * 512 * 4
    }
}
