package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.TeleportRequestAnswerState
import app.linkpoint.quest.xr.TeleportRequestEntry
import app.linkpoint.quest.xr.TeleportRequestPanelMode
import app.linkpoint.quest.xr.TeleportRequestPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderTeleportRequestPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 357 (M6 step 303) lives in its
 * own file, like sections 332-356: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun teleportRequestRowFitChecks() {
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
    // --- 357. M6, teleport-request rows fit whole,
    // step 303 (docs/M6-TELEPORT-REQUEST-ROW-FIT.md).
    // Survey: steps 263-302 fitted titles, statuses,
    // the notice ATTACHED label and the inventory /
    // friend-list / transactions / group-notices /
    // objects / group-members / area-search /
    // task-contents / offer / friend-request / IM /
    // group / teleport-lure / group-invite /
    // event-search / group-search / place-search /
    // people-search / landmark / mute-list /
    // teleport-history / move-folder / give-recipient /
    // group-title / friend-rights rows; the
    // teleport-request list rows still clipped at 77
    // chars (927 px list at line type 2), while the
    // sender's name plus their message (plus the
    // answer mark) runs well past that, so the tail
    // clipped. Name and message are grid-supplied
    // uncapped. Group powers / script-question pick
    // passed over, Asset Blacklist waits on Joe. No
    // new state, no wire/trunk/SEAM.
    // Row 0 x 48 y 48 pitch 28, VALUE 235,240,245,
    // LABEL 203,213,225.
    val fromId = UUID.fromString("11111111-2222-3333-4444-555555555555")
    fun requestState(
        vararg rows: TeleportRequestEntry,
    ) = TeleportRequestPanelState(
        mode = TeleportRequestPanelMode.LIST,
        requests = rows.toList(),
    )
    fun entry(
        name: String,
        text: String = "",
        answer: TeleportRequestAnswerState = TeleportRequestAnswerState.PENDING,
    ) = TeleportRequestEntry(fromId, name, text, answer)
    fun requestRender(
        state: TeleportRequestPanelState, w: Int = 1024, h: Int = 512,
    ) = renderTeleportRequestPanelPixels(state, w, h)
    val longName = "A".repeat(84)
    check("teleport request draws a long row's tail whole") {
        val pixels = requestRender(requestState(entry(longName)))
        longName.length == 84 &&
            countPx(pixels, 1024, 540, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down teleport-request row stays left-aligned inside the list") {
        val pixels = requestRender(requestState(entry(longName)))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short teleport-request row is unchanged at line type") {
        val pixels = requestRender(requestState(entry("Officer", "come here")))
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0
    }
    check("the teleport-request tail draws whole, not as a shorter twin") {
        val first = requestRender(requestState(entry(longName)))
        val second = requestRender(requestState(entry("A".repeat(64))))
        !first.contentEquals(second) &&
            countPx(first, 1024, 540, 58, 48, 7, 235, 240, 245) > 0
    }
    check("a short row under a long teleport-request row keeps line type") {
        val pixels = requestRender(
            requestState(entry(longName), entry("Officer", "come here")),
        )
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("an answered long teleport-request row keeps its dim colour whole") {
        val pixels = requestRender(
            requestState(
                entry(longName, answer = TeleportRequestAnswerState.OFFERED),
            ),
        )
        countPx(pixels, 1024, 540, 58, 48, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 48, 927, 28, 235, 240, 245) == 0
    }
    check("a stepped-down teleport-request row keeps its bright colour") {
        val pixels = requestRender(requestState(entry(longName)))
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 48, 927, 28, 203, 213, 225) == 0
    }
    check("teleport-request row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray =
            requestRender(requestState(entry("A".repeat(n))), w = 512, h = 256)
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char teleport-request row fits whole at scale 1") {
        val text = "A".repeat(139)
        centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char teleport-request row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
