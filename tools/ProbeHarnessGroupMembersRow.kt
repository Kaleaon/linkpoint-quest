package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.GroupMemberRow
import app.linkpoint.quest.xr.GroupMembersPanelMode
import app.linkpoint.quest.xr.GroupMembersPanelState
import app.linkpoint.quest.xr.GroupRoleRow
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderGroupMembersPanelPixels
import app.linkpoint.quest.xr.roleAssignLine
import java.util.UUID

/**
 * ProbeHarness section 337 (M6 step 283) lives in its
 * own file, like sections 332-336: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun groupMembersRowFitChecks() {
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
    // --- 337. M6, group-members rows fit whole, step
    // 283 (docs/M6-GROUP-MEMBERS-ROW-FIT.md). Survey:
    // steps 263-282 fitted titles, statuses, the
    // notice ATTACHED label and the inventory /
    // friend / transactions / group-notices /
    // objects rows; the group-members list and its
    // role picker still clipped at 77 chars (928 px
    // list at line type 2), while a 20-char display
    // name + " - " + a 40-char group title + " (last
    // seen 2026-01-01)" runs to 86, so the online /
    // last-seen mark clipped, and a 30-char role
    // name + " - " + a 40-char title + " (12) (IN
    // ROLE)" runs to 88, so the count and the IN
    // ROLE mark clipped. Names and titles are the
    // grid's own uncapped text. Group powers /
    // script-question pick passed over, Asset
    // Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM. Row 0 x 48 y 48 pitch 28,
    // VALUE 235,240,245.
    val longMember = GroupMemberRow(
        UUID(0, 1), "A".repeat(20), online = false,
        title = "T".repeat(40), lastLogin = "2026-01-01",
    )
    fun membersRender(
        members: List<GroupMemberRow>, w: Int = 1024, h: Int = 512,
    ) = renderGroupMembersPanelPixels(
        GroupMembersPanelState(
            mode = GroupMembersPanelMode.LIST, members = members,
            listedCount = members.size, hasList = true,
        ),
        w, h,
    )
    val longRole = GroupRoleRow(
        UUID(0, 2), "R".repeat(30), title = "T".repeat(40),
        memberCount = 12,
    )
    fun rolesRender(mode: GroupMembersPanelMode) =
        renderGroupMembersPanelPixels(
            GroupMembersPanelState(
                mode = mode, roles = listOf(longRole),
                assignedRoleIds = setOf(longRole.id),
                listedCount = 1, rolesHasList = true,
            ),
            1024, 512,
        )
    check("members draw a long row's last-seen tail whole") {
        val pixels = membersRender(listOf(longMember))
        longMember.rowLine().length == 86 &&
            countPx(pixels, 1024, 426, 58, 138, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 928, 4, 235, 240, 245) == 0
    }
    check("a stepped-down member row stays left-aligned inside the list") {
        val pixels = membersRender(listOf(longMember))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 276, 7, 235, 240, 245) == 0
    }
    check("the short member row is unchanged at line type") {
        val pixels = membersRender(
            listOf(GroupMemberRow(UUID(0, 3), "Bob", online = true)),
        )
        countPx(pixels, 1024, 48, 55, 928, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 235, 240, 245) > 0
    }
    check("the last-seen mark draws whole, not as a statusless twin") {
        val withStatus = membersRender(listOf(longMember))
        val shorter = membersRender(
            listOf(longMember.copy(lastLogin = "", online = true)),
        )
        !withStatus.contentEquals(shorter) &&
            countPx(withStatus, 1024, 426, 58, 138, 7, 235, 240, 245) > 0
    }
    check("a short member row under a long row keeps line type") {
        val pixels = membersRender(
            listOf(longMember, GroupMemberRow(UUID(0, 3), "Bob", online = true)),
        )
        countPx(pixels, 1024, 48, 58, 928, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 928, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 928, 3, 235, 240, 245) > 0
    }
    check("roles draw a long row's IN ROLE tail whole") {
        val pixels = rolesRender(GroupMembersPanelMode.ROLES)
        roleAssignLine(longRole, assigned = true).length == 88 &&
            countPx(pixels, 1024, 516, 58, 60, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 928, 4, 235, 240, 245) == 0
    }
    check("invite roles draw a long row's count tail whole, no mark") {
        val pixels = rolesRender(GroupMembersPanelMode.INVITE_ROLES)
        longRole.rowLine().length == 78 &&
            countPx(pixels, 1024, 492, 58, 30, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 600, 58, 376, 7, 235, 240, 245) == 0
    }
    check("members row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int) = membersRender(
            listOf(longMember.copy(title = "T".repeat(n))), w = 512, h = 256,
        )
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 464, 7, 235, 240, 245) > 0
    }
    check("a 139-char member row fits whole at scale 1") {
        val text = longMember.copy(title = "T".repeat(93)).rowLine()
        text.length == 139 && centredTextScale(text, 928, 512, 2) == 1 &&
            centredTitleMaxChars(928, 1) >= text.length
    }
    check("a 77-char member row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 928, 512, 2) == 2 &&
            centredTextScale(steps, 928, 512, 2) == 1
    }
}
