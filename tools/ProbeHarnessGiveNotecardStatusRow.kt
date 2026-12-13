package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.GiveRecipientPanelState
import app.linkpoint.quest.xr.NotecardPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.giveRecipientFilterStatus
import app.linkpoint.quest.xr.notecardFilterStatus
import app.linkpoint.quest.xr.renderGiveRecipientPanelPixels
import app.linkpoint.quest.xr.renderNotecardPanelPixels

/**
 * ProbeHarness section 377 (M6 step 323) lives in its
 * own file, like sections 332-376: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun giveNotecardStatusRowFitChecks() {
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
    // --- 377. M6, give-recipient / notecard status
    // lines fit whole, step 323
    // (docs/M6-GIVE-NOTECARD-STATUS-ROW-FIT.md).
    // Survey: step 322 fitted the inspector / objects
    // statuses and named give / notecard / script /
    // task-contents statuses next. The give and
    // notecard statuses still clipped at 85 chars,
    // losing a long filter query's (63 chars) counts
    // tail. Group powers / script-question pick
    // passed over, Asset Blacklist waits on Joe.
    // No new state, no wire/trunk/SEAM. Status row
    // y 478 type 2, stepped down y 481 glyphs 7
    // tall, centre x 512. STATUS 203,213,225.
    fun renderGive(
        status: String = "",
        w: Int = 1024, h: Int = 512,
    ) = renderGiveRecipientPanelPixels(
        GiveRecipientPanelState(status = status), w, h,
    )
    fun renderNotecard(
        status: String = "",
        w: Int = 1024, h: Int = 512,
    ) = renderNotecardPanelPixels(
        NotecardPanelState(status = status), w, h,
    )
    check("give draws a long status tail whole at the stepped-down scale") {
        val pixels = renderGive(status = "A".repeat(100))
        countPx(pixels, 1024, 760, 481, 45, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 300, 478, 400, 2, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 300, 489, 400, 3, 203, 213, 225) == 0
    }
    check("a stepped-down give status stays centred inside the panel") {
        val pixels = renderGive(status = "A".repeat(100))
        countPx(pixels, 1024, 220, 481, 40, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 10, 481, 180, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 830, 481, 180, 7, 203, 213, 225) == 0
    }
    check("the short give status is unchanged at status type") {
        val pixels = renderGive(status = "NO RESIDENTS NEARBY")
        countPx(pixels, 1024, 470, 478, 80, 3, 203, 213, 225) > 0
    }
    check("a real long-query give filter status fits whole") {
        val status = giveRecipientFilterStatus("A".repeat(63), 1234, 5678)
        val pixels = renderGive(status = status)
        status.length > 85 &&
            centredTextScale(status.uppercase(), 1024, 512, 2) == 1 &&
            countPx(pixels, 1024, 720, 481, 45, 7, 203, 213, 225) > 0
    }
    check("notecard draws a long status tail whole at the stepped-down scale") {
        val pixels = renderNotecard(status = "A".repeat(100))
        countPx(pixels, 1024, 760, 481, 45, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 300, 478, 400, 2, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 300, 489, 400, 3, 203, 213, 225) == 0
    }
    check("a stepped-down notecard status stays centred inside the panel") {
        val pixels = renderNotecard(status = "A".repeat(100))
        countPx(pixels, 1024, 220, 481, 40, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 10, 481, 180, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 830, 481, 180, 7, 203, 213, 225) == 0
    }
    check("the short notecard status is unchanged at status type") {
        val pixels = renderNotecard(status = "NOT CONNECTED")
        countPx(pixels, 1024, 470, 478, 80, 3, 203, 213, 225) > 0
    }
    check("a real long-query notecard filter status fits whole") {
        val status = notecardFilterStatus("A".repeat(63), 1234, 5678)
        val pixels = renderNotecard(status = status)
        status.length > 85 &&
            centredTextScale(status.uppercase(), 1024, 512, 2) == 1 &&
            countPx(pixels, 1024, 720, 481, 45, 7, 203, 213, 225) > 0
    }
    check("give / notecard statuses clip only at the scale-1 floor at the half panel") {
        fun halfGive(n: Int): ByteArray = renderGive(
            status = "A".repeat(n), w = 512, h = 256,
        )
        fun halfNotecard(n: Int): ByteArray = renderNotecard(
            status = "A".repeat(n), w = 512, h = 256,
        )
        val clippedGive = halfGive(120)
        val clippedNotecard = halfNotecard(120)
        clippedGive.size == 512 * 256 * 4 &&
            clippedGive.contentEquals(halfGive(100)) &&
            !clippedGive.contentEquals(halfGive(10)) &&
            clippedNotecard.contentEquals(halfNotecard(100)) &&
            !clippedNotecard.contentEquals(halfNotecard(10)) &&
            countPx(clippedGive, 512, 60, 240, 390, 7, 203, 213, 225) > 0 &&
            countPx(clippedNotecard, 512, 60, 240, 390, 7, 203, 213, 225) > 0
    }
    check("100-char give / notecard statuses fit whole at scale 1, boundaries stay then step") {
        val text = "A".repeat(100)
        centredTextScale(text, 1024, 512, 2) == 1 &&
            centredTitleMaxChars(1024, 1) >= text.length &&
            centredTextScale("V".repeat(85), 1024, 512, 2) == 2 &&
            centredTextScale("V".repeat(86), 1024, 512, 2) == 1 &&
            renderGive().size == 1024 * 512 * 4 &&
            renderNotecard().size == 1024 * 512 * 4
    }
}
