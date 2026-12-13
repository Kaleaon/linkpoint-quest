package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.LurePanelMode
import app.linkpoint.quest.xr.LurePanelState
import app.linkpoint.quest.xr.TeleportLureEntry
import app.linkpoint.quest.xr.TeleportRequestEntry
import app.linkpoint.quest.xr.TeleportRequestPanelMode
import app.linkpoint.quest.xr.TeleportRequestPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderTeleportLurePanelPixels
import app.linkpoint.quest.xr.renderTeleportRequestPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 362 (M6 step 308) lives in its
 * own file, like sections 332-361: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun teleportDetailRowFitChecks() {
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
    // --- 362. M6, teleport-lure and teleport-request
    // detail FROM lines fit whole, step 308
    // (docs/M6-TELEPORT-DETAIL-ROW-FIT.md). Survey:
    // steps 263-307 fitted titles, statuses, the
    // notice ATTACHED label, the list rows and the
    // role / invite detail lines; these two detail
    // lines still clipped at 77 chars (927 px detail
    // area at line type 2), while the sender names
    // are grid-supplied and uncapped, so their tails
    // clipped on the details themselves. The messages
    // wrap whole; STATUS is short. Script-dialog and
    // script-question FROM lines and the profile URL
    // line clip the same way and are next. Group
    // powers / script-question pick passed over,
    // Asset Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM. Detail y 48 pitch 28, VALUE
    // 235,240,245, LABEL 203,213,225.
    val longName = "A".repeat(84)
    fun lureRender(
        fromName: String, w: Int = 1024, h: Int = 512,
    ) = renderTeleportLurePanelPixels(
        LurePanelState(
            mode = LurePanelMode.LURE,
            lure = TeleportLureEntry(
                UUID(0, 1), UUID(0, 2), fromName, "hi there",
            ),
        ),
        w, h,
    )
    fun requestRender(
        fromName: String,
    ) = renderTeleportRequestPanelPixels(
        TeleportRequestPanelState(
            mode = TeleportRequestPanelMode.REQUEST,
            request = TeleportRequestEntry(
                UUID(0, 2), fromName, "hi there",
            ),
        ),
        1024, 512,
    )
    check("lure detail draws a long FROM tail whole") {
        val pixels = lureRender(longName)
        longName.length == 84 &&
            countPx(pixels, 1024, 540, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down lure-detail FROM stays left-aligned inside the detail") {
        val pixels = lureRender(longName)
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short lure-detail FROM and MESSAGE label are unchanged at line type") {
        val pixels = lureRender("Pyn")
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 600, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 600, 3, 235, 240, 245) > 0
    }
    check("request detail draws a long FROM tail whole, MESSAGE keeps line type") {
        val pixels = requestRender(longName)
        countPx(pixels, 1024, 540, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 83, 600, 3, 235, 240, 245) > 0
    }
    check("the short request-detail FROM and MESSAGE label are unchanged at line type") {
        val pixels = requestRender("Pyn")
        countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 600, 3, 235, 240, 245) > 0
    }
    check("long lure and request FROM lines both step down, STATUS keeps line type") {
        val lure = lureRender(longName)
        val request = requestRender("B".repeat(84))
        countPx(lure, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(request, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(lure, 1024, 48, 223, 600, 3, 235, 240, 245) > 0 &&
            countPx(request, 1024, 48, 223, 600, 3, 235, 240, 245) > 0
    }
    check("a stepped-down teleport-detail line keeps its bright colour") {
        val pixels = lureRender(longName)
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 48, 927, 28, 203, 213, 225) == 0
    }
    check("lure-detail FROM clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray =
            lureRender("A".repeat(n), w = 512, h = 256)
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char teleport-detail line fits whole at scale 1") {
        val text = "A".repeat(139)
        centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char teleport-detail line stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
