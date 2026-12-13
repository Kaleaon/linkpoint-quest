package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.LurePanelMode
import app.linkpoint.quest.xr.LurePanelState
import app.linkpoint.quest.xr.TeleportRequestPanelMode
import app.linkpoint.quest.xr.TeleportRequestPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderTeleportLurePanelPixels
import app.linkpoint.quest.xr.renderTeleportRequestPanelPixels

/**
 * ProbeHarness section 368 (M6 step 314) lives in its
 * own file, like sections 332-367: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun teleportStatusRowFitChecks() {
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
    // --- 368. M6, teleport-lure / teleport-request
    // status lines fit whole, step 314
    // (docs/M6-TELEPORT-STATUS-ROW-FIT.md).
    // Survey: step 313 fitted the offer / friend
    // status lines and named the other panels' status
    // lines next; the teleport-lure and teleport-
    // request panels still clipped at 85 chars (full
    // 1024 px width at status type 2), while both
    // embed grid-supplied uncapped names (the filter
    // status names the query, SAVED names the export
    // file), so their tails clipped. Group powers /
    // script-question
    // pick passed over, Asset Blacklist waits on Joe.
    // No new state, no wire/trunk/SEAM. Status row
    // y 478, type 2 glyphs 14 tall, stepped down
    // y 481 glyphs 7 tall.
    // STATUS 203,213,225, error 248,113,113.
    val longStatus = "A".repeat(120)
    fun lureRender(
        status: String = "",
        statusError: Boolean = false,
        w: Int = 1024, h: Int = 512,
    ) = renderTeleportLurePanelPixels(
        LurePanelState(
            mode = LurePanelMode.LIST,
            status = status,
            statusError = statusError,
        ),
        w, h,
    )
    fun requestRender(
        status: String = "",
        statusError: Boolean = false,
        w: Int = 1024, h: Int = 512,
    ) = renderTeleportRequestPanelPixels(
        TeleportRequestPanelState(
            mode = TeleportRequestPanelMode.LIST,
            status = status,
            statusError = statusError,
        ),
        w, h,
    )
    check("lure panel draws a long status tail whole at the stepped-down scale") {
        val pixels = lureRender(status = longStatus)
        countPx(pixels, 1024, 820, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 100, 478, 824, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 100, 488, 824, 4, 203, 213, 225) == 0
    }
    check("a stepped-down lure status stays centred inside the panel") {
        val pixels = lureRender(status = longStatus)
        countPx(pixels, 1024, 152, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 0, 481, 140, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 884, 481, 140, 7, 203, 213, 225) == 0
    }
    check("the short lure status is unchanged at status type") {
        val pixels = lureRender(status = "NOT CONNECTED")
        countPx(pixels, 1024, 400, 478, 224, 3, 203, 213, 225) > 0
    }
    check("a long lure error status fits whole in the error colour") {
        val pixels = lureRender(status = longStatus, statusError = true)
        countPx(pixels, 1024, 820, 481, 50, 7, 248, 113, 113) > 0 &&
            countPx(pixels, 1024, 100, 481, 824, 7, 203, 213, 225) == 0
    }
    check("request panel draws a long status tail whole at the stepped-down scale") {
        val pixels = requestRender(status = longStatus)
        countPx(pixels, 1024, 820, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 100, 478, 824, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 100, 488, 824, 4, 203, 213, 225) == 0
    }
    check("a stepped-down request status stays centred inside the panel") {
        val pixels = requestRender(status = longStatus)
        countPx(pixels, 1024, 152, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 0, 481, 140, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 884, 481, 140, 7, 203, 213, 225) == 0
    }
    check("the short request status is unchanged at status type") {
        val pixels = requestRender(status = "NOT CONNECTED")
        countPx(pixels, 1024, 400, 478, 224, 3, 203, 213, 225) > 0
    }
    check("a long request error status fits whole in the error colour") {
        val pixels = requestRender(status = longStatus, statusError = true)
        countPx(pixels, 1024, 820, 481, 50, 7, 248, 113, 113) > 0 &&
            countPx(pixels, 1024, 100, 481, 824, 7, 203, 213, 225) == 0
    }
    check("lure / request status clips only at the scale-1 floor at the half panel") {
        fun halfLure(n: Int): ByteArray = lureRender(
            status = "A".repeat(n), w = 512, h = 256,
        )
        fun halfRequest(n: Int): ByteArray = requestRender(
            status = "A".repeat(n), w = 512, h = 256,
        )
        val clippedLure = halfLure(100)
        val clippedRequest = halfRequest(100)
        clippedLure.size == 512 * 256 * 4 &&
            clippedLure.contentEquals(halfLure(90)) &&
            !clippedLure.contentEquals(halfLure(10)) &&
            clippedRequest.contentEquals(halfRequest(90)) &&
            !clippedRequest.contentEquals(halfRequest(10)) &&
            countPx(clippedLure, 512, 10, 239, 492, 7, 203, 213, 225) > 0 &&
            countPx(clippedRequest, 512, 10, 239, 492, 7, 203, 213, 225) > 0
    }
    check("a 160-char lure / request status fits whole at scale 1, 85 stays, 86 steps") {
        val text = "A".repeat(160)
        centredTextScale(text, 1024, 512, 2) == 1 &&
            centredTitleMaxChars(1024, 1) >= text.length &&
            centredTextScale("V".repeat(85), 1024, 512, 2) == 2 &&
            centredTextScale("V".repeat(86), 1024, 512, 2) == 1 &&
            lureRender(status = "").size == 1024 * 512 * 4 &&
            requestRender(status = "").size == 1024 * 512 * 4
    }
}
