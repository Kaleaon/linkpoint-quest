package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.GroupInvitePanelMode
import app.linkpoint.quest.xr.GroupInvitePanelState
import app.linkpoint.quest.xr.GroupMembersPanelMode
import app.linkpoint.quest.xr.GroupMembersPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderGroupInvitePanelPixels
import app.linkpoint.quest.xr.renderGroupMembersPanelPixels

/**
 * ProbeHarness section 370 (M6 step 316) lives in its
 * own file, like sections 332-369: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun groupInviteMembersStatusRowFitChecks() {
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
    // --- 370. M6, group-invite / group-members
    // status lines fit whole, step 316
    // (docs/M6-GROUP-INVITE-MEMBERS-STATUS-ROW-FIT.md).
    // Survey: step 315 fitted the mute-list /
    // friend-list status lines and named the other
    // panels' status lines next; the group-invite
    // and group-members panels still clipped at 85
    // chars (full 1024 px width at status type 2),
    // while both embed uncapped text (SAVED names
    // the export file and the filter line quotes
    // the query; TAP EJECT AGAIN TO EJECT and
    // EJECTING name the member), so their tails
    // clipped. Group powers / script-question pick
    // passed over, Asset Blacklist waits on Joe.
    // No new state, no wire/trunk/SEAM. Status row
    // y 478, type 2 glyphs 14 tall, stepped down
    // y 481 glyphs 7 tall.
    // STATUS 203,213,225, error 248,113,113.
    val longStatus = "A".repeat(120)
    fun inviteRender(
        status: String = "",
        statusError: Boolean = false,
        w: Int = 1024, h: Int = 512,
    ) = renderGroupInvitePanelPixels(
        GroupInvitePanelState(
            mode = GroupInvitePanelMode.LIST,
            status = status,
            statusError = statusError,
        ),
        w, h,
    )
    fun membersRender(
        status: String = "",
        statusError: Boolean = false,
        w: Int = 1024, h: Int = 512,
    ) = renderGroupMembersPanelPixels(
        GroupMembersPanelState(
            mode = GroupMembersPanelMode.LIST,
            status = status,
            statusError = statusError,
        ),
        w, h,
    )
    check("group-invite panel draws a long status tail whole at the stepped-down scale") {
        val pixels = inviteRender(status = longStatus)
        countPx(pixels, 1024, 820, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 100, 478, 824, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 100, 488, 824, 4, 203, 213, 225) == 0
    }
    check("a stepped-down group-invite status stays centred inside the panel") {
        val pixels = inviteRender(status = longStatus)
        countPx(pixels, 1024, 152, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 0, 481, 140, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 884, 481, 140, 7, 203, 213, 225) == 0
    }
    check("the short group-invite status is unchanged at status type") {
        val pixels = inviteRender(status = "NOT CONNECTED")
        countPx(pixels, 1024, 400, 478, 224, 3, 203, 213, 225) > 0
    }
    check("a long group-invite error status fits whole in the error colour") {
        val pixels = inviteRender(status = longStatus, statusError = true)
        countPx(pixels, 1024, 820, 481, 50, 7, 248, 113, 113) > 0 &&
            countPx(pixels, 1024, 100, 481, 824, 7, 203, 213, 225) == 0
    }
    check("group-members panel draws a long status tail whole at the stepped-down scale") {
        val pixels = membersRender(status = longStatus)
        countPx(pixels, 1024, 820, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 100, 478, 824, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 100, 488, 824, 4, 203, 213, 225) == 0
    }
    check("a stepped-down group-members status stays centred inside the panel") {
        val pixels = membersRender(status = longStatus)
        countPx(pixels, 1024, 152, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 0, 481, 140, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 884, 481, 140, 7, 203, 213, 225) == 0
    }
    check("the short group-members status is unchanged at status type") {
        val pixels = membersRender(status = "NOT CONNECTED")
        countPx(pixels, 1024, 400, 478, 224, 3, 203, 213, 225) > 0
    }
    check("a long group-members error status fits whole in the error colour") {
        val pixels = membersRender(status = longStatus, statusError = true)
        countPx(pixels, 1024, 820, 481, 50, 7, 248, 113, 113) > 0 &&
            countPx(pixels, 1024, 100, 481, 824, 7, 203, 213, 225) == 0
    }
    check("group-invite / group-members status clips only at the scale-1 floor at the half panel") {
        fun halfInvite(n: Int): ByteArray = inviteRender(
            status = "A".repeat(n), w = 512, h = 256,
        )
        fun halfMembers(n: Int): ByteArray = membersRender(
            status = "A".repeat(n), w = 512, h = 256,
        )
        val clippedInvite = halfInvite(100)
        val clippedMembers = halfMembers(100)
        clippedInvite.size == 512 * 256 * 4 &&
            clippedInvite.contentEquals(halfInvite(90)) &&
            !clippedInvite.contentEquals(halfInvite(10)) &&
            clippedMembers.contentEquals(halfMembers(90)) &&
            !clippedMembers.contentEquals(halfMembers(10)) &&
            countPx(clippedInvite, 512, 10, 239, 492, 7, 203, 213, 225) > 0 &&
            countPx(clippedMembers, 512, 10, 239, 492, 7, 203, 213, 225) > 0
    }
    check("a 160-char group-invite / group-members status fits whole at scale 1, 85 stays, 86 steps") {
        val text = "A".repeat(160)
        centredTextScale(text, 1024, 512, 2) == 1 &&
            centredTitleMaxChars(1024, 1) >= text.length &&
            centredTextScale("V".repeat(85), 1024, 512, 2) == 2 &&
            centredTextScale("V".repeat(86), 1024, 512, 2) == 1 &&
            inviteRender(status = "").size == 1024 * 512 * 4 &&
            membersRender(status = "").size == 1024 * 512 * 4
    }
}
