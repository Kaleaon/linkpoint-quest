package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.GroupRoleRow
import app.linkpoint.quest.xr.GroupRolesPanelMode
import app.linkpoint.quest.xr.GroupRolesPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderGroupRolesPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 359 (M6 step 305) lives in its
 * own file, like sections 332-358: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun groupRolesRowFitChecks() {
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
    // --- 359. M6, group-roles rows fit whole,
    // step 305 (docs/M6-GROUP-ROLES-ROW-FIT.md).
    // Survey: steps 263-304 fitted titles, statuses,
    // the notice ATTACHED label and the inventory /
    // friend-list / transactions / group-notices /
    // objects / group-members / area-search /
    // task-contents / offer / friend-request / IM /
    // group / teleport-lure / group-invite /
    // event-search / group-search / place-search /
    // people-search / landmark / mute-list /
    // teleport-history / move-folder / give-recipient /
    // group-title / friend-rights / teleport-request /
    // saved-accounts rows; the group-roles list rows
    // still clipped at 77 chars (927 px list at line
    // type 2), while the role name and title (both
    // grid-supplied, uncapped) plus " (<count>)" runs
    // well past that, so the title tail and the member
    // count clipped. Group powers / script-question
    // pick passed over, Asset Blacklist waits on Joe.
    // No new state, no wire/trunk/SEAM.
    // Row 0 x 48 y 48 pitch 28, VALUE 235,240,245,
    // LABEL 203,213,225.
    fun roleState(
        vararg roles: GroupRoleRow,
    ) = GroupRolesPanelState(
        mode = GroupRolesPanelMode.LIST,
        roles = roles.toList(),
        listedCount = roles.size,
        totalCount = roles.size,
        hasList = true,
    )
    fun role(
        name: String, title: String = "", count: Int = 12, id: Long = 1,
    ) = GroupRoleRow(UUID(0, id), name, title, "", count)
    fun roleRender(
        state: GroupRolesPanelState, w: Int = 1024, h: Int = 512,
    ) = renderGroupRolesPanelPixels(state, w, h)
    val longName = "A".repeat(84)
    check("group roles draws a long row's count tail whole") {
        val pixels = roleRender(roleState(role(longName)))
        longName.length == 84 &&
            countPx(pixels, 1024, 540, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down group-roles row stays left-aligned inside the list") {
        val pixels = roleRender(roleState(role(longName)))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short group-roles row is unchanged at line type") {
        val pixels = roleRender(roleState(role("Officers", "Officer", 5)))
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0
    }
    check("the group-roles tail draws whole, not as a shorter twin") {
        val first = roleRender(roleState(role(longName)))
        val second = roleRender(roleState(role("A".repeat(64))))
        !first.contentEquals(second) &&
            countPx(first, 1024, 540, 58, 48, 7, 235, 240, 245) > 0
    }
    check("a short row under a long group-roles row keeps line type") {
        val pixels = roleRender(
            roleState(role(longName), role("Officers", "Officer", 5, id = 2)),
        )
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("a titled long group-roles row keeps its title and count whole") {
        val titled = role("A".repeat(70), "Officer")
        val pixels = roleRender(roleState(titled))
        val plain = roleRender(roleState(role("A".repeat(70))))
        !pixels.contentEquals(plain) &&
            countPx(pixels, 1024, 530, 58, 40, 7, 235, 240, 245) > 0
    }
    check("a stepped-down group-roles row keeps its bright colour") {
        val pixels = roleRender(roleState(role(longName)))
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 48, 927, 28, 203, 213, 225) == 0
    }
    check("group-roles row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray =
            roleRender(roleState(role("A".repeat(n))), w = 512, h = 256)
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char group-roles row fits whole at scale 1") {
        val text = "A".repeat(139)
        centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char group-roles row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
