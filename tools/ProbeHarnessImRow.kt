package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ImLine
import app.linkpoint.quest.xr.ImPanelMode
import app.linkpoint.quest.xr.ImPanelState
import app.linkpoint.quest.xr.ImThread
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderImPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 342 (M6 step 288) lives in its
 * own file, like sections 332-341: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun imRowFitChecks() {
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
    // --- 342. M6, IM thread rows fit whole, step 288
    // (docs/M6-IM-ROW-FIT.md). Survey: steps 263-287
    // fitted titles, statuses, the notice ATTACHED
    // label and the inventory / friend-list /
    // transactions / group-notices / objects /
    // group-members / area-search / task-contents /
    // offer / friend-request rows; the IM thread rows
    // still clipped at 77 chars (927 px list at line
    // type 2), while a 20-char peer name + " (3)" +
    // ": " + a 60-char preview + " (typing)" runs to
    // 95, so the preview tail and the typing mark
    // clipped. The preview is the grid's own uncapped
    // text. Group powers / script-question pick passed
    // over, Asset Blacklist waits on Joe. No new
    // state, no wire/trunk/SEAM. Row 0 x 48 y 48
    // pitch 28, VALUE 235,240,245, LABEL
    // 203,213,225.
    val peer = UUID(0, 1)
    fun thread(preview: String, unread: Int = 3) = ImThread(
        peer, "Pyn",
        listOf(ImLine("Pyn", preview, own = false)),
        unread = unread,
    )
    val longThread = thread("A".repeat(80))
    fun imRender(
        state: ImPanelState, w: Int = 1024, h: Int = 512,
    ) = renderImPanelPixels(state, w, h)
    fun imState(
        threads: List<ImThread>,
        typing: Set<UUID> = emptySet(),
    ) = ImPanelState(
        mode = ImPanelMode.LIST, threads = threads,
        typingPeers = typing,
    )
    check("im list draws a long unread row's preview tail whole") {
        val pixels = imRender(imState(listOf(longThread)))
        ("Pyn (3): " + "A".repeat(80)).length == 89 &&
            countPx(pixels, 1024, 546, 58, 36, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down im row stays left-aligned inside the list") {
        val pixels = imRender(imState(listOf(longThread)))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short im row is unchanged at line type") {
        val pixels = imRender(imState(listOf(thread("hi there"))))
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0
    }
    check("the typing tail draws whole, not as a quiet twin") {
        val read = thread("A".repeat(70), unread = 0)
        val typing = imRender(imState(listOf(read), typing = setOf(peer)))
        val quiet = imRender(imState(listOf(read)))
        !typing.contentEquals(quiet) &&
            countPx(typing, 1024, 498, 58, 54, 7, 203, 213, 225) > 0
    }
    check("a short im row under a long row keeps line type") {
        val pixels = imRender(
            imState(
                listOf(
                    longThread,
                    thread("hi there").copy(peerId = UUID(0, 3)),
                ),
            ),
        )
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("im list draws a dim row's preview tail whole, dim") {
        val read = thread("A".repeat(80), unread = 0)
        val pixels = imRender(imState(listOf(read)))
        ("Pyn: " + "A".repeat(80)).length == 85 &&
            countPx(pixels, 1024, 522, 58, 36, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 48, 927, 28, 235, 240, 245) == 0
    }
    check("im list draws a bright typing tail whole, bright") {
        val unread = thread("A".repeat(70), unread = 2)
        val pixels = imRender(
            imState(listOf(unread), typing = setOf(peer)),
        )
        ("Pyn (2): " + "A".repeat(70) + " (typing)").length == 88 &&
            countPx(pixels, 1024, 522, 58, 54, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("im row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray =
            imRender(
                imState(listOf(thread("A".repeat(n)))),
                w = 512, h = 256,
            )
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char im row fits whole at scale 1") {
        val text = "Pyn: " + "A".repeat(134)
        text.length == 139 && centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char im row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
