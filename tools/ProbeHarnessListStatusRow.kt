package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.GroupPanelMode
import app.linkpoint.quest.xr.GroupPanelState
import app.linkpoint.quest.xr.ImPanelMode
import app.linkpoint.quest.xr.ImPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderGroupPanelPixels
import app.linkpoint.quest.xr.renderImPanelPixels

/**
 * ProbeHarness section 366 (M6 step 312) lives in its
 * own file, like sections 332-365: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun listStatusRowFitChecks() {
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
    // --- 366. M6, IM / group list status lines fit
    // whole, step 312 (docs/M6-LIST-STATUS-ROW-FIT.md).
    // Survey: step 311 fitted the shared chat renderer's
    // status + typing lines and named the IM / group
    // list status lines next; both still clipped at 85
    // chars (full 1024 px width at status type 2), while
    // both embed grid-supplied uncapped names (the filter
    // query, FOLLOWING / NO POSITION's peer, LEAVING /
    // MUTED's group, SAVED's export file), so their tails
    // clipped. Group powers / script-question pick
    // passed over, Asset Blacklist waits on Joe. No new
    // state, no wire/trunk/SEAM. Status row y 478, type 2
    // glyphs 14 tall, stepped down y 481 glyphs 7 tall.
    // STATUS 203,213,225, error 248,113,113.
    val longStatus = "A".repeat(120)
    fun imRender(
        status: String = "",
        statusError: Boolean = false,
        w: Int = 1024, h: Int = 512,
    ) = renderImPanelPixels(
        ImPanelState(
            mode = ImPanelMode.LIST,
            status = status,
            statusError = statusError,
        ),
        w, h,
    )
    fun groupRender(
        status: String = "",
        statusError: Boolean = false,
        w: Int = 1024, h: Int = 512,
    ) = renderGroupPanelPixels(
        GroupPanelState(
            mode = GroupPanelMode.LIST,
            status = status,
            statusError = statusError,
        ),
        w, h,
    )
    check("IM list draws a long status tail whole at the stepped-down scale") {
        val pixels = imRender(status = longStatus)
        countPx(pixels, 1024, 820, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 100, 478, 824, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 100, 488, 824, 4, 203, 213, 225) == 0
    }
    check("a stepped-down IM list status stays centred inside the panel") {
        val pixels = imRender(status = longStatus)
        countPx(pixels, 1024, 152, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 0, 481, 140, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 884, 481, 140, 7, 203, 213, 225) == 0
    }
    check("the short IM list status is unchanged at status type") {
        val pixels = imRender(status = "NOT CONNECTED")
        countPx(pixels, 1024, 400, 478, 224, 3, 203, 213, 225) > 0
    }
    check("a long IM list error status fits whole in the error colour") {
        val pixels = imRender(status = longStatus, statusError = true)
        countPx(pixels, 1024, 820, 481, 50, 7, 248, 113, 113) > 0 &&
            countPx(pixels, 1024, 100, 481, 824, 7, 203, 213, 225) == 0
    }
    check("group list draws a long status tail whole at the stepped-down scale") {
        val pixels = groupRender(status = longStatus)
        countPx(pixels, 1024, 820, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 100, 478, 824, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 100, 488, 824, 4, 203, 213, 225) == 0
    }
    check("a stepped-down group list status stays centred inside the panel") {
        val pixels = groupRender(status = longStatus)
        countPx(pixels, 1024, 152, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 0, 481, 140, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 884, 481, 140, 7, 203, 213, 225) == 0
    }
    check("the short group list status is unchanged at status type") {
        val pixels = groupRender(status = "NOT CONNECTED")
        countPx(pixels, 1024, 400, 478, 224, 3, 203, 213, 225) > 0
    }
    check("a long group list error status fits whole in the error colour") {
        val pixels = groupRender(status = longStatus, statusError = true)
        countPx(pixels, 1024, 820, 481, 50, 7, 248, 113, 113) > 0 &&
            countPx(pixels, 1024, 100, 481, 824, 7, 203, 213, 225) == 0
    }
    check("list status clips only at the scale-1 floor at the half panel") {
        fun halfIm(n: Int): ByteArray = imRender(
            status = "A".repeat(n), w = 512, h = 256,
        )
        fun halfGroup(n: Int): ByteArray = groupRender(
            status = "A".repeat(n), w = 512, h = 256,
        )
        val clippedIm = halfIm(100)
        val clippedGroup = halfGroup(100)
        clippedIm.size == 512 * 256 * 4 &&
            clippedIm.contentEquals(halfIm(90)) &&
            !clippedIm.contentEquals(halfIm(10)) &&
            clippedGroup.contentEquals(halfGroup(90)) &&
            !clippedGroup.contentEquals(halfGroup(10)) &&
            countPx(clippedIm, 512, 10, 239, 492, 7, 203, 213, 225) > 0 &&
            countPx(clippedGroup, 512, 10, 239, 492, 7, 203, 213, 225) > 0
    }
    check("a 160-char list status fits whole at scale 1, 85 stays, 86 steps") {
        val text = "A".repeat(160)
        centredTextScale(text, 1024, 512, 2) == 1 &&
            centredTitleMaxChars(1024, 1) >= text.length &&
            centredTextScale("V".repeat(85), 1024, 512, 2) == 2 &&
            centredTextScale("V".repeat(86), 1024, 512, 2) == 1 &&
            imRender(status = "").size == 1024 * 512 * 4 &&
            groupRender(status = "").size == 1024 * 512 * 4
    }
}
