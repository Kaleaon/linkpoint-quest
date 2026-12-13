package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.GroupInviteAnswerState
import app.linkpoint.quest.xr.GroupInviteEntry
import app.linkpoint.quest.xr.GroupInvitePanelMode
import app.linkpoint.quest.xr.GroupInvitePanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderGroupInvitePanelPixels
import java.util.UUID

/**
 * ProbeHarness section 345 (M6 step 291) lives in its
 * own file, like sections 332-344: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun groupInviteRowFitChecks() {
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
    // --- 345. M6, group-invite rows fit whole,
    // step 291 (docs/M6-GROUP-INVITE-ROW-FIT.md).
    // Survey: steps 263-290 fitted titles, statuses, the
    // notice ATTACHED label and the inventory /
    // friend-list / transactions / group-notices /
    // objects / group-members / area-search /
    // task-contents / offer / friend-request / IM /
    // group / invite rows; the group-invite rows still
    // clipped at 77 chars (927 px list at line type
    // 2), while a 35-char group + " - " + a 20-char
    // inviter + ": " + a 30-char message +
    // " (ACCEPTED)" runs to 101, so the
    // message tail and the ACCEPTED / DECLINED mark
    // clipped. The message is the grid's own
    // uncapped text. Chat log lines passed over:
    // step 260 wraps them whole. Group
    // powers / script-question pick passed over,
    // Asset Blacklist waits on Joe. No new state,
    // no wire/trunk/SEAM. Row 0 x 48 y 48 pitch 28,
    // VALUE 235,240,245, LABEL 203,213,225.
    val longInvite = GroupInviteEntry(
        UUID(0, 1), UUID(0, 2), "Pyn", "A".repeat(80),
        0, null, UUID(0, 1), false,
    )
    fun inviteRender(
        state: GroupInvitePanelState, w: Int = 1024, h: Int = 512,
    ) = renderGroupInvitePanelPixels(state, w, h)
    fun inviteState(invites: List<GroupInviteEntry>) =
        GroupInvitePanelState(mode = GroupInvitePanelMode.LIST, invites = invites)
    check("invite list draws a long pending row's message tail whole") {
        val pixels = inviteRender(inviteState(listOf(longInvite)))
        longInvite.describe().length == 85 &&
            countPx(pixels, 1024, 522, 58, 36, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down invite row stays left-aligned inside the list") {
        val pixels = inviteRender(inviteState(listOf(longInvite)))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short invite row is unchanged at line type") {
        val pixels = inviteRender(
            inviteState(listOf(longInvite.copy(text = "hi there"))),
        )
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0
    }
    check("the ACCEPTED tail draws whole, not as a pending twin") {
        val accepted = longInvite.copy(
            text = "A".repeat(70), answer = GroupInviteAnswerState.ACCEPTED,
        )
        val marked = inviteRender(inviteState(listOf(accepted)))
        val pending = inviteRender(
            inviteState(listOf(accepted.copy(answer = GroupInviteAnswerState.PENDING))),
        )
        !marked.contentEquals(pending) &&
            countPx(marked, 1024, 510, 58, 54, 7, 203, 213, 225) > 0
    }
    check("a short invite row under a long row keeps line type") {
        val pixels = inviteRender(
            inviteState(
                listOf(
                    longInvite,
                    longInvite.copy(sessionId = UUID(0, 3), text = "hi there"),
                ),
            ),
        )
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("invite list draws a dim row's ACCEPTED tail whole, dim") {
        val accepted = longInvite.copy(
            text = "A".repeat(70), answer = GroupInviteAnswerState.ACCEPTED,
        )
        val pixels = inviteRender(inviteState(listOf(accepted)))
        (accepted.describe() + " (ACCEPTED)").length == 86 &&
            countPx(pixels, 1024, 510, 58, 54, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 48, 927, 28, 235, 240, 245) == 0
    }
    check("invite list draws a dim row's DECLINED tail whole, dim") {
        val declined = longInvite.copy(
            text = "A".repeat(70), answer = GroupInviteAnswerState.DECLINED,
        )
        val pixels = inviteRender(inviteState(listOf(declined)))
        (declined.describe() + " (DECLINED)").length == 86 &&
            countPx(pixels, 1024, 510, 58, 54, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 203, 213, 225) == 0
    }
    check("invite row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray {
            val invite = longInvite.copy(text = "A".repeat(n))
            return inviteRender(inviteState(listOf(invite)), w = 512, h = 256)
        }
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char invite row fits whole at scale 1") {
        val accepted = longInvite.copy(
            text = "A".repeat(123), answer = GroupInviteAnswerState.ACCEPTED,
        )
        val text = accepted.describe() + " (ACCEPTED)"
        text.length == 139 && centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char invite row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
