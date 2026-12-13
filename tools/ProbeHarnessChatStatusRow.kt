package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ChatPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderChatPanelPixels

/**
 * ProbeHarness section 365 (M6 step 311) lives in its
 * own file, like sections 332-364: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun chatStatusRowFitChecks() {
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
    // --- 365. M6, chat status / typing lines fit whole,
    // step 311 (docs/M6-CHAT-STATUS-ROW-FIT.md). Survey:
    // steps 263-310 fitted titles, some statuses, the
    // notice ATTACHED label, the list rows and the
    // detail lines through the profile NAME / PARTNER;
    // the shared chat renderer's status and typing
    // lines still clipped at 85 chars (full 1024 px
    // width at status type 2), while both embed
    // grid-supplied uncapped names (the leave arm's
    // group, the filter query, the typing peer), so
    // their tails clipped in the chat, IM thread and
    // group session views alike. Group powers /
    // script-question pick passed over, Asset Blacklist
    // waits on Joe. No new state, no wire/trunk/SEAM.
    // Status row y 478, type 2 glyphs 14 tall, stepped
    // down y 481 glyphs 7 tall. STATUS 203,213,225,
    // error 248,113,113, teal 45,212,191.
    val longStatus = "A".repeat(120)
    fun chatRender(
        status: String = "",
        statusError: Boolean = false,
        typingLine: String = "",
        w: Int = 1024, h: Int = 512,
    ) = renderChatPanelPixels(
        ChatPanelState(
            status = status,
            statusError = statusError,
            typingLine = typingLine,
        ),
        w, h,
    )
    check("chat draws a long status tail whole at the stepped-down scale") {
        val pixels = chatRender(status = longStatus)
        countPx(pixels, 1024, 820, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 100, 478, 824, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 100, 488, 824, 4, 203, 213, 225) == 0
    }
    check("a stepped-down status stays centred inside the panel") {
        val pixels = chatRender(status = longStatus)
        countPx(pixels, 1024, 152, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 0, 481, 140, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 884, 481, 140, 7, 203, 213, 225) == 0
    }
    check("the short status is unchanged at status type") {
        val pixels = chatRender(status = "NOT CONNECTED")
        countPx(pixels, 1024, 400, 478, 224, 3, 203, 213, 225) > 0
    }
    check("a long error status fits whole in the error colour") {
        val pixels = chatRender(status = longStatus, statusError = true)
        countPx(pixels, 1024, 820, 481, 50, 7, 248, 113, 113) > 0 &&
            countPx(pixels, 1024, 100, 481, 824, 7, 203, 213, 225) == 0
    }
    check("chat draws a long typing tail whole in teal") {
        val pixels = chatRender(typingLine = longStatus)
        countPx(pixels, 1024, 820, 481, 50, 7, 45, 212, 191) > 0 &&
            countPx(pixels, 1024, 100, 478, 824, 3, 45, 212, 191) == 0
    }
    check("the short typing line is unchanged at status type") {
        val pixels = chatRender(typingLine = "Pyn is typing...")
        countPx(pixels, 1024, 400, 478, 224, 3, 45, 212, 191) > 0
    }
    check("a standing status still hides the typing line") {
        val pixels = chatRender(status = "SENT", typingLine = longStatus)
        countPx(pixels, 1024, 100, 478, 824, 14, 45, 212, 191) == 0 &&
            countPx(pixels, 1024, 400, 478, 224, 3, 203, 213, 225) > 0
    }
    check("an empty status and typing line draw nothing on the row") {
        val pixels = chatRender()
        countPx(pixels, 1024, 100, 478, 824, 14, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 100, 478, 824, 14, 248, 113, 113) == 0
    }
    check("status clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray = chatRender(
            status = "A".repeat(n), w = 512, h = 256,
        )
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 10, 239, 492, 7, 203, 213, 225) > 0
    }
    check("a 160-char status fits whole at scale 1, 85 stays, 86 steps") {
        val text = "A".repeat(160)
        centredTextScale(text, 1024, 512, 2) == 1 &&
            centredTitleMaxChars(1024, 1) >= text.length &&
            centredTextScale("V".repeat(85), 1024, 512, 2) == 2 &&
            centredTextScale("V".repeat(86), 1024, 512, 2) == 1
    }
}
