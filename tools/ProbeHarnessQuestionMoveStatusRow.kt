package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.MoveFolderPanelState
import app.linkpoint.quest.xr.ScriptQuestionPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderMoveFolderPanelPixels
import app.linkpoint.quest.xr.renderScriptQuestionPanelPixels

/**
 * ProbeHarness section 373 (M6 step 319) lives in its
 * own file, like sections 332-372: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun questionMoveStatusRowFitChecks() {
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
    // --- 373. M6, script-question / move-folder
    // status lines fit whole, step 319
    // (docs/M6-QUESTION-MOVE-STATUS-ROW-FIT.md).
    // Survey: step 318 fitted the radar /
    // script-dialog status lines and named the
    // other panels' status lines next; sit was
    // checked and passed over (its status is only
    // short fixed strings), while the
    // script-question and shared move-folder
    // picker panels still clipped at 85 chars
    // (full 1024 px width at status type 2)
    // embedding uncapped text (question MUTED
    // names the object; picker FILTER quotes the
    // query and confirmations name item / folder),
    // so their tails clipped.
    // Group powers / script-question pick passed
    // over, Asset Blacklist waits on Joe.
    // No new state, no wire/trunk/SEAM. Status row
    // y 478, type 2 glyphs 14 tall, stepped down
    // y 481 glyphs 7 tall.
    // STATUS 203,213,225, error 248,113,113.
    val longStatus = "A".repeat(120)
    fun questionRender(
        status: String = "",
        statusError: Boolean = false,
        w: Int = 1024, h: Int = 512,
    ) = renderScriptQuestionPanelPixels(
        ScriptQuestionPanelState(status = status, statusError = statusError),
        w, h,
    )
    fun moveRender(
        status: String = "",
        statusError: Boolean = false,
        w: Int = 1024, h: Int = 512,
    ) = renderMoveFolderPanelPixels(
        MoveFolderPanelState(status = status, statusError = statusError),
        w, h,
    )
    check("script question draws a long status tail whole at the stepped-down scale") {
        val pixels = questionRender(status = longStatus)
        countPx(pixels, 1024, 820, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 100, 478, 824, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 100, 488, 824, 4, 203, 213, 225) == 0
    }
    check("a stepped-down script-question status stays centred inside the panel") {
        val pixels = questionRender(status = longStatus)
        countPx(pixels, 1024, 152, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 0, 481, 140, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 884, 481, 140, 7, 203, 213, 225) == 0
    }
    check("the short script-question status is unchanged at status type") {
        val pixels = questionRender(status = "NOT CONNECTED")
        countPx(pixels, 1024, 400, 478, 224, 3, 203, 213, 225) > 0
    }
    check("a long script-question error status fits whole in the error colour") {
        val pixels = questionRender(status = longStatus, statusError = true)
        countPx(pixels, 1024, 820, 481, 50, 7, 248, 113, 113) > 0 &&
            countPx(pixels, 1024, 100, 481, 824, 7, 203, 213, 225) == 0
    }
    check("move folder draws a long status tail whole at the stepped-down scale") {
        val pixels = moveRender(status = longStatus)
        countPx(pixels, 1024, 820, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 100, 478, 824, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 100, 488, 824, 4, 203, 213, 225) == 0
    }
    check("a stepped-down move-folder status stays centred inside the panel") {
        val pixels = moveRender(status = longStatus)
        countPx(pixels, 1024, 152, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 0, 481, 140, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 884, 481, 140, 7, 203, 213, 225) == 0
    }
    check("the short move-folder status is unchanged at status type") {
        val pixels = moveRender(status = "NOT CONNECTED")
        countPx(pixels, 1024, 400, 478, 224, 3, 203, 213, 225) > 0
    }
    check("a long move-folder error status fits whole in the error colour") {
        val pixels = moveRender(status = longStatus, statusError = true)
        countPx(pixels, 1024, 820, 481, 50, 7, 248, 113, 113) > 0 &&
            countPx(pixels, 1024, 100, 481, 824, 7, 203, 213, 225) == 0
    }
    check("question / move status clips only at the scale-1 floor at the half panel") {
        fun halfQuestion(n: Int): ByteArray = questionRender(
            status = "A".repeat(n), w = 512, h = 256,
        )
        fun halfMove(n: Int): ByteArray = moveRender(
            status = "A".repeat(n), w = 512, h = 256,
        )
        val clippedQuestion = halfQuestion(100)
        val clippedMove = halfMove(100)
        clippedQuestion.size == 512 * 256 * 4 &&
            clippedQuestion.contentEquals(halfQuestion(90)) &&
            !clippedQuestion.contentEquals(halfQuestion(10)) &&
            clippedMove.contentEquals(halfMove(90)) &&
            !clippedMove.contentEquals(halfMove(10)) &&
            countPx(clippedQuestion, 512, 10, 239, 492, 7, 203, 213, 225) > 0 &&
            countPx(clippedMove, 512, 10, 239, 492, 7, 203, 213, 225) > 0
    }
    check("a 160-char question / move status fits whole at scale 1, 85 stays, 86 steps") {
        val text = "A".repeat(160)
        centredTextScale(text, 1024, 512, 2) == 1 &&
            centredTitleMaxChars(1024, 1) >= text.length &&
            centredTextScale("V".repeat(85), 1024, 512, 2) == 2 &&
            centredTextScale("V".repeat(86), 1024, 512, 2) == 1 &&
            questionRender(status = "").size == 1024 * 512 * 4 &&
            moveRender(status = "").size == 1024 * 512 * 4
    }
}
