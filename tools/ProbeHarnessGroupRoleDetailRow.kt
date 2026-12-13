package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.GroupRoleRow
import app.linkpoint.quest.xr.GroupRolesPanelMode
import app.linkpoint.quest.xr.GroupRolesPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderGroupRolesPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 360 (M6 step 306) lives in its
 * own file, like sections 332-359: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun groupRoleDetailRowFitChecks() {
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
    // --- 360. M6, role-detail NAME / TITLE lines fit
    // whole, step 306 (docs/M6-GROUP-ROLE-DETAIL-ROW-FIT.md).
    // Survey: steps 263-305 fitted titles, statuses,
    // the notice ATTACHED label and the list rows
    // through the group-roles list; the role detail's
    // NAME / TITLE lines still clipped at 77 chars
    // (927 px detail area at line type 2), while the
    // name and title are grid-supplied and uncapped,
    // so their tails clipped on the detail itself.
    // The description wraps whole; MEMBERS is short.
    // Group powers / script-question pick passed
    // over, Asset Blacklist waits on Joe.
    // No new state, no wire/trunk/SEAM.
    // NAME y 48 pitch 28, TITLE y 76, VALUE
    // 235,240,245, LABEL 203,213,225.
    fun detailState(role: GroupRoleRow) = GroupRolesPanelState(
        mode = GroupRolesPanelMode.ROLE,
        role = role,
    )
    fun role(
        name: String, title: String = "", count: Int = 12,
    ) = GroupRoleRow(UUID(0, 1), name, title, "", count)
    fun detailRender(
        role: GroupRoleRow, w: Int = 1024, h: Int = 512,
    ) = renderGroupRolesPanelPixels(detailState(role), w, h)
    val longName = "A".repeat(84)
    check("role detail draws a long NAME tail whole") {
        val pixels = detailRender(role(longName))
        longName.length == 84 &&
            countPx(pixels, 1024, 540, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down role-detail NAME stays left-aligned inside the detail") {
        val pixels = detailRender(role(longName))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short role-detail NAME and TITLE are unchanged at line type") {
        val pixels = detailRender(role("Officers", "Officer", 5))
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("the role-detail NAME tail draws whole, not as a shorter twin") {
        val first = detailRender(role(longName))
        val second = detailRender(role("A".repeat(64)))
        !first.contentEquals(second) &&
            countPx(first, 1024, 540, 58, 48, 7, 235, 240, 245) > 0
    }
    check("a long TITLE fits whole while a short NAME keeps line type") {
        val pixels = detailRender(role("Officers", "B".repeat(84)))
        countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 540, 86, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 93, 927, 4, 235, 240, 245) == 0
    }
    check("long NAME and TITLE both step down, DESCRIPTION and MEMBERS keep line type") {
        val pixels = detailRender(role(longName, "B".repeat(84)))
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 86, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 111, 600, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 195, 927, 3, 235, 240, 245) > 0
    }
    check("a stepped-down role-detail line keeps its bright colour") {
        val pixels = detailRender(role(longName))
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 48, 927, 28, 203, 213, 225) == 0
    }
    check("role-detail NAME clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray =
            detailRender(role("A".repeat(n)), w = 512, h = 256)
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char role-detail line fits whole at scale 1") {
        val text = "A".repeat(139)
        centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char role-detail line stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
