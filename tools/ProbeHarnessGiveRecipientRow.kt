package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.GiveRecipientPanelState
import app.linkpoint.quest.xr.GiveRecipientRow
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderGiveRecipientPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 354 (M6 step 300) lives in its
 * own file, like sections 332-353: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun giveRecipientRowFitChecks() {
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
    // --- 354. M6, give-recipient rows fit whole,
    // step 300 (docs/M6-GIVE-RECIPIENT-ROW-FIT.md).
    // Survey: steps 263-299 fitted titles, statuses,
    // the notice ATTACHED label and the inventory /
    // friend-list / transactions / group-notices /
    // objects / group-members / area-search /
    // task-contents / offer / friend-request / IM /
    // group / lure / group-invite / event-search /
    // group-search / place-search / people-search /
    // landmark / mute-list / teleport-history /
    // move-folder rows;
    // the give-recipient rows still clipped at 77
    // chars (927 px list at line type 2), while a
    // display name plus its distance runs well past
    // that, so the distance clipped. The name is the
    // grid's own uncapped text. The attachment-
    // point rows were passed over: the trunk's fixed
    // point names never reach 77. Chat log lines
    // passed over: step 260 wraps them whole. Group
    // powers / script-question pick passed over,
    // Asset Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM.
    // Row 0 x 48 y 48 pitch 28, VALUE 235,240,245,
    // LABEL 203,213,225.
    val agentId = UUID.fromString("11111111-2222-3333-4444-555555555555")
    val longRow = GiveRecipientRow(agentId, "A".repeat(84) + " (12 m)")
    fun giveRender(
        state: GiveRecipientPanelState, w: Int = 1024, h: Int = 512,
    ) = renderGiveRecipientPanelPixels(state, w, h)
    fun giveState(rows: List<GiveRecipientRow>) =
        GiveRecipientPanelState(rows = rows, listedCount = rows.size, matchedCount = rows.size)
    check("give recipient draws a long row's tail whole") {
        val pixels = giveRender(giveState(listOf(longRow)))
        longRow.label.length == 91 &&
            countPx(pixels, 1024, 560, 58, 40, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down give-recipient row stays left-aligned inside the list") {
        val pixels = giveRender(giveState(listOf(longRow)))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short give-recipient row is unchanged at line type") {
        val pixels = giveRender(
            giveState(listOf(longRow.copy(label = "Resident (12 m)"))),
        )
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0
    }
    check("the give-recipient tail draws whole, not as a shorter twin") {
        val named = longRow.copy(label = "A".repeat(84) + " (12 m)")
        val first = giveRender(giveState(listOf(named)))
        val second = giveRender(
            giveState(listOf(named.copy(label = "A".repeat(74) + " (12 m)"))),
        )
        !first.contentEquals(second) &&
            countPx(first, 1024, 560, 58, 40, 7, 235, 240, 245) > 0
    }
    check("a short give-recipient row under a long row keeps line type") {
        val pixels = giveRender(
            giveState(
                listOf(longRow, longRow.copy(label = "Resident (12 m)")),
            ),
        )
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("give recipient empty hint is unchanged") {
        val pixels = giveRender(giveState(emptyList()))
        countPx(pixels, 1024, 48, 48, 927, 252, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) == 0
    }
    check("give recipient no-matches hint is unchanged") {
        val pixels = giveRender(
            GiveRecipientPanelState(
                rows = emptyList(),
                filterQuery = "zzz",
                listedCount = 3,
                matchedCount = 0,
            ),
        )
        countPx(pixels, 1024, 48, 48, 927, 252, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) == 0
    }
    check("give-recipient row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray {
            val row = longRow.copy(label = "A".repeat(n))
            return giveRender(giveState(listOf(row)), w = 512, h = 256)
        }
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char give-recipient row fits whole at scale 1") {
        val text = "A".repeat(139)
        centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char give-recipient row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
