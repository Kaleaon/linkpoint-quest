package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.MembershipPanelMode
import app.linkpoint.quest.xr.MembershipPanelState
import app.linkpoint.quest.xr.MembershipRow
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderMembershipPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 384 (M6 step 330) lives in its
 * own file, like sections 332-383: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun membershipRowFitChecks() {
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
    // --- 384. M6, membership rows fit whole, step 330
    // (docs/M6-MEMBERSHIP-ROW-FIT.md). Survey: the
    // membership list row still clipped at 77 chars
    // -- the list area is 928 px at the default
    // panel -- losing a long grid-supplied group
    // name's tail and the (CHAT) / (ACTIVE) marks
    // after it. The empty hint is a short fixed
    // line. Group powers / script-question pick
    // passed over, Asset Blacklist waits on Joe.
    // No new state, no wire/trunk/SEAM. List x 48,
    // row 0 y 48, type 2 glyphs at row+7, stepped
    // down at row+10 glyphs 7 tall, pitch 28.
    // VALUE 235,240,245; LABEL 203,213,225.
    fun renderMembership(
        name: String = "Pyn",
        hasSession: Boolean = false,
        isActive: Boolean = false,
        secondName: String? = null,
        w: Int = 1024, h: Int = 512,
    ): ByteArray {
        val rows = mutableListOf(
            MembershipRow(UUID(0, 1), name, hasSession, isActive),
        )
        if (secondName != null) {
            rows += MembershipRow(UUID(0, 2), secondName)
        }
        return renderMembershipPanelPixels(
            MembershipPanelState(MembershipPanelMode.LIST, rows = rows), w, h,
        )
    }
    check("membership draws a long row tail whole at the stepped-down scale") {
        val pixels = renderMembership(name = "A".repeat(100))
        countPx(pixels, 1024, 600, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 200, 54, 400, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 200, 66, 400, 3, 235, 240, 245) == 0
    }
    check("a stepped-down membership row stays inside the list area") {
        val pixels = renderMembership(name = "A".repeat(100))
        countPx(pixels, 1024, 48, 58, 40, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 976, 58, 10, 7, 235, 240, 245) == 0
    }
    check("the short membership row is unchanged at line type") {
        val pixels = renderMembership()
        countPx(pixels, 1024, 48, 55, 36, 7, 235, 240, 245) > 0
    }
    check("a long membership row keeps its marks stepped down") {
        val pixels = renderMembership(
            name = "A".repeat(90), hasSession = true, isActive = true,
        )
        countPx(pixels, 1024, 640, 58, 44, 7, 235, 240, 245) > 0
    }
    check("a second long membership row steps down in its own pitch") {
        val pixels = renderMembership(secondName = "A".repeat(100))
        countPx(pixels, 1024, 600, 86, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 36, 7, 235, 240, 245) > 0
    }
    check("a real long membership row fits whole at scale 1") {
        val line = "A".repeat(154)
        centredTextScale(line, 928, 512, 2) == 1 &&
            centredTitleMaxChars(928, 1) >= line.length &&
            countPx(renderMembership(name = line), 1024, 924, 58, 48, 7, 235, 240, 245) > 0
    }
    check("the membership empty hint keeps line type") {
        val pixels = renderMembershipPanelPixels(
            MembershipPanelState(MembershipPanelMode.LIST), 1024, 512,
        )
        countPx(pixels, 1024, 450, 167, 124, 14, 203, 213, 225) > 0
    }
    check("membership rows clip only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray = renderMembership(
            name = "A".repeat(n), w = 512, h = 256,
        )
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 &&
            clipped.contentEquals(half(77)) &&
            !clipped.contentEquals(half(3))
    }
    check("154-char membership rows fit whole at scale 1, boundaries stay then step") {
        centredTextScale("A".repeat(77), 928, 512, 2) == 2 &&
            centredTextScale("A".repeat(78), 928, 512, 2) == 1 &&
            centredTextScale("A".repeat(154), 928, 512, 2) == 1 &&
            renderMembership().size == 1024 * 512 * 4
    }
    check("a membership row past the floor clips to the same prefix") {
        renderMembership(name = "A".repeat(200))
            .contentEquals(renderMembership(name = "A".repeat(154))) &&
            !renderMembership(name = "A".repeat(200))
                .contentEquals(renderMembership(name = "A".repeat(100)))
    }
}
