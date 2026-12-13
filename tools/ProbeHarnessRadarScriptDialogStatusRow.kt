package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.RadarPanelState
import app.linkpoint.quest.xr.ScriptDialogPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderRadarPanelPixels
import app.linkpoint.quest.xr.renderScriptDialogPanelPixels

/**
 * ProbeHarness section 372 (M6 step 318) lives in its
 * own file, like sections 332-371: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun radarScriptDialogStatusRowFitChecks() {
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
    // --- 372. M6, radar / script-dialog
    // status lines fit whole, step 318
    // (docs/M6-RADAR-SCRIPT-DIALOG-STATUS-ROW-FIT.md).
    // Survey: step 317 fitted the keyboard /
    // attachment-picker status lines and named the
    // other panels' status lines next; capture
    // settings was checked and passed over (its
    // status is only short fixed strings), while
    // the radar and script-dialog panels still
    // clipped at 85 chars (full 1024 px width at
    // status type 2) embedding uncapped text
    // (radar FILTER quotes the query, lure /
    // request confirmations name the resident and
    // quote the message; dialog FILTER quotes the
    // query, ANSWERED names the button, MUTED
    // names the object), so their tails clipped.
    // Group powers / script-question pick passed
    // over, Asset Blacklist waits on Joe.
    // No new state, no wire/trunk/SEAM. Status row
    // y 478, type 2 glyphs 14 tall, stepped down
    // y 481 glyphs 7 tall.
    // STATUS 203,213,225, error 248,113,113.
    val longStatus = "A".repeat(120)
    fun radarRender(
        status: String = "",
        statusError: Boolean = false,
        w: Int = 1024, h: Int = 512,
    ) = renderRadarPanelPixels(
        RadarPanelState(status = status, statusError = statusError),
        w, h,
    )
    fun dialogRender(
        status: String = "",
        statusError: Boolean = false,
        w: Int = 1024, h: Int = 512,
    ) = renderScriptDialogPanelPixels(
        ScriptDialogPanelState(status = status, statusError = statusError),
        w, h,
    )
    check("radar draws a long status tail whole at the stepped-down scale") {
        val pixels = radarRender(status = longStatus)
        countPx(pixels, 1024, 820, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 100, 478, 824, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 100, 488, 824, 4, 203, 213, 225) == 0
    }
    check("a stepped-down radar status stays centred inside the panel") {
        val pixels = radarRender(status = longStatus)
        countPx(pixels, 1024, 152, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 0, 481, 140, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 884, 481, 140, 7, 203, 213, 225) == 0
    }
    check("the short radar status is unchanged at status type") {
        val pixels = radarRender(status = "NOT CONNECTED")
        countPx(pixels, 1024, 400, 478, 224, 3, 203, 213, 225) > 0
    }
    check("a long radar error status fits whole in the error colour") {
        val pixels = radarRender(status = longStatus, statusError = true)
        countPx(pixels, 1024, 820, 481, 50, 7, 248, 113, 113) > 0 &&
            countPx(pixels, 1024, 100, 481, 824, 7, 203, 213, 225) == 0
    }
    check("script dialog draws a long status tail whole at the stepped-down scale") {
        val pixels = dialogRender(status = longStatus)
        countPx(pixels, 1024, 820, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 100, 478, 824, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 100, 488, 824, 4, 203, 213, 225) == 0
    }
    check("a stepped-down script-dialog status stays centred inside the panel") {
        val pixels = dialogRender(status = longStatus)
        countPx(pixels, 1024, 152, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 0, 481, 140, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 884, 481, 140, 7, 203, 213, 225) == 0
    }
    check("the short script-dialog status is unchanged at status type") {
        val pixels = dialogRender(status = "NOT CONNECTED")
        countPx(pixels, 1024, 400, 478, 224, 3, 203, 213, 225) > 0
    }
    check("a long script-dialog error status fits whole in the error colour") {
        val pixels = dialogRender(status = longStatus, statusError = true)
        countPx(pixels, 1024, 820, 481, 50, 7, 248, 113, 113) > 0 &&
            countPx(pixels, 1024, 100, 481, 824, 7, 203, 213, 225) == 0
    }
    check("radar / script-dialog status clips only at the scale-1 floor at the half panel") {
        fun halfRadar(n: Int): ByteArray = radarRender(
            status = "A".repeat(n), w = 512, h = 256,
        )
        fun halfDialog(n: Int): ByteArray = dialogRender(
            status = "A".repeat(n), w = 512, h = 256,
        )
        val clippedRadar = halfRadar(100)
        val clippedDialog = halfDialog(100)
        clippedRadar.size == 512 * 256 * 4 &&
            clippedRadar.contentEquals(halfRadar(90)) &&
            !clippedRadar.contentEquals(halfRadar(10)) &&
            clippedDialog.contentEquals(halfDialog(90)) &&
            !clippedDialog.contentEquals(halfDialog(10)) &&
            countPx(clippedRadar, 512, 10, 239, 492, 7, 203, 213, 225) > 0 &&
            countPx(clippedDialog, 512, 10, 239, 492, 7, 203, 213, 225) > 0
    }
    check("a 160-char radar / script-dialog status fits whole at scale 1, 85 stays, 86 steps") {
        val text = "A".repeat(160)
        centredTextScale(text, 1024, 512, 2) == 1 &&
            centredTitleMaxChars(1024, 1) >= text.length &&
            centredTextScale("V".repeat(85), 1024, 512, 2) == 2 &&
            centredTextScale("V".repeat(86), 1024, 512, 2) == 1 &&
            radarRender(status = "").size == 1024 * 512 * 4 &&
            dialogRender(status = "").size == 1024 * 512 * 4
    }
}
