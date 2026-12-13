package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ScriptPanelState
import app.linkpoint.quest.xr.TaskInventoryPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderScriptPanelPixels
import app.linkpoint.quest.xr.renderTaskInventoryPanelPixels
import app.linkpoint.quest.xr.scriptFilterStatus
import app.linkpoint.quest.xr.taskContentsFilterStatus

/**
 * ProbeHarness section 378 (M6 step 324) lives in its
 * own file, like sections 332-377: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun scriptTaskStatusRowFitChecks() {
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
    // --- 378. M6, script / task-contents status
    // lines fit whole, step 324
    // (docs/M6-SCRIPT-TASK-STATUS-ROW-FIT.md).
    // Survey: step 323 fitted the give / notecard
    // statuses and named script / task-contents
    // statuses next. Both still clipped at 85 chars,
    // losing a long filter query's (63 chars) counts
    // tail. Group powers / script-question pick
    // passed over, Asset Blacklist waits on Joe.
    // No new state, no wire/trunk/SEAM. Status row
    // y 478 type 2, stepped down y 481 glyphs 7
    // tall, centre x 512. STATUS 203,213,225.
    fun renderScript(
        status: String = "",
        w: Int = 1024, h: Int = 512,
    ) = renderScriptPanelPixels(
        ScriptPanelState(status = status), w, h,
    )
    fun renderTask(
        status: String = "",
        w: Int = 1024, h: Int = 512,
    ) = renderTaskInventoryPanelPixels(
        TaskInventoryPanelState(status = status), w, h,
    )
    check("script draws a long status tail whole at the stepped-down scale") {
        val pixels = renderScript(status = "A".repeat(100))
        countPx(pixels, 1024, 760, 481, 45, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 300, 478, 400, 2, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 300, 489, 400, 3, 203, 213, 225) == 0
    }
    check("a stepped-down script status stays centred inside the panel") {
        val pixels = renderScript(status = "A".repeat(100))
        countPx(pixels, 1024, 220, 481, 40, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 10, 481, 180, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 830, 481, 180, 7, 203, 213, 225) == 0
    }
    check("the short script status is unchanged at status type") {
        val pixels = renderScript(status = "NOT CONNECTED")
        countPx(pixels, 1024, 470, 478, 80, 3, 203, 213, 225) > 0
    }
    check("a real long-query script filter status fits whole") {
        val status = scriptFilterStatus("A".repeat(63), 1234, 5678)
        val pixels = renderScript(status = status)
        status.length > 85 &&
            centredTextScale(status.uppercase(), 1024, 512, 2) == 1 &&
            countPx(pixels, 1024, 720, 481, 45, 7, 203, 213, 225) > 0
    }
    check("task-contents draws a long status tail whole at the stepped-down scale") {
        val pixels = renderTask(status = "A".repeat(100))
        countPx(pixels, 1024, 760, 481, 45, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 300, 478, 400, 2, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 300, 489, 400, 3, 203, 213, 225) == 0
    }
    check("a stepped-down task-contents status stays centred inside the panel") {
        val pixels = renderTask(status = "A".repeat(100))
        countPx(pixels, 1024, 220, 481, 40, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 10, 481, 180, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 830, 481, 180, 7, 203, 213, 225) == 0
    }
    check("the short task-contents status is unchanged at status type") {
        val pixels = renderTask(status = "NOT CONNECTED")
        countPx(pixels, 1024, 470, 478, 80, 3, 203, 213, 225) > 0
    }
    check("a real long-query task-contents filter status fits whole") {
        val status = taskContentsFilterStatus("A".repeat(63), 1234, 5678)
        val pixels = renderTask(status = status)
        status.length > 85 &&
            centredTextScale(status.uppercase(), 1024, 512, 2) == 1 &&
            countPx(pixels, 1024, 720, 481, 45, 7, 203, 213, 225) > 0
    }
    check("script / task-contents statuses clip only at the scale-1 floor at the half panel") {
        fun halfScript(n: Int): ByteArray = renderScript(
            status = "A".repeat(n), w = 512, h = 256,
        )
        fun halfTask(n: Int): ByteArray = renderTask(
            status = "A".repeat(n), w = 512, h = 256,
        )
        val clippedScript = halfScript(120)
        val clippedTask = halfTask(120)
        clippedScript.size == 512 * 256 * 4 &&
            clippedScript.contentEquals(halfScript(100)) &&
            !clippedScript.contentEquals(halfScript(10)) &&
            clippedTask.contentEquals(halfTask(100)) &&
            !clippedTask.contentEquals(halfTask(10)) &&
            countPx(clippedScript, 512, 60, 240, 390, 7, 203, 213, 225) > 0 &&
            countPx(clippedTask, 512, 60, 240, 390, 7, 203, 213, 225) > 0
    }
    check("100-char script / task-contents statuses fit whole at scale 1, boundaries stay then step") {
        val text = "A".repeat(100)
        centredTextScale(text, 1024, 512, 2) == 1 &&
            centredTitleMaxChars(1024, 1) >= text.length &&
            centredTextScale("V".repeat(85), 1024, 512, 2) == 2 &&
            centredTextScale("V".repeat(86), 1024, 512, 2) == 1 &&
            renderScript().size == 1024 * 512 * 4 &&
            renderTask().size == 1024 * 512 * 4
    }
}
