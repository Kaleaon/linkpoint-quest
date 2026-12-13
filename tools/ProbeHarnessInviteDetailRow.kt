package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.FriendPanelMode
import app.linkpoint.quest.xr.FriendPanelState
import app.linkpoint.quest.xr.FriendshipOfferEntry
import app.linkpoint.quest.xr.GroupInviteEntry
import app.linkpoint.quest.xr.GroupInvitePanelMode
import app.linkpoint.quest.xr.GroupInvitePanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderFriendPanelPixels
import app.linkpoint.quest.xr.renderGroupInvitePanelPixels
import java.util.UUID

/**
 * ProbeHarness section 361 (M6 step 307) lives in its
 * own file, like sections 332-360: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun inviteDetailRowFitChecks() {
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
    // --- 361. M6, friend-request detail FROM and
    // group-invite detail GROUP / FROM lines fit
    // whole, step 307 (docs/M6-INVITE-DETAIL-ROW-FIT.md).
    // Survey: steps 263-306 fitted titles, statuses,
    // the notice ATTACHED label, the list rows and
    // the role-detail NAME / TITLE lines; these three
    // detail lines still clipped at 77 chars (927 px
    // detail area at line type 2), while the sender
    // and group names are grid-supplied and uncapped,
    // so their tails clipped on the details
    // themselves. The messages wrap whole; STATUS /
    // FEE / RIGHTS are short. Teleport-lure and
    // teleport-request detail FROM lines clip the
    // same way and are next. Group powers /
    // script-question pick passed over, Asset
    // Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM. Detail y 48 pitch 28, VALUE
    // 235,240,245, LABEL 203,213,225.
    val longName = "A".repeat(84)
    fun friendRender(
        fromName: String, w: Int = 1024, h: Int = 512,
    ) = renderFriendPanelPixels(
        FriendPanelState(
            mode = FriendPanelMode.FRIEND,
            friend = FriendshipOfferEntry(
                UUID(0, 1), UUID(0, 2), fromName, "hi there",
            ),
        ),
        w, h,
    )
    fun inviteRender(
        groupName: String, fromName: String,
    ) = renderGroupInvitePanelPixels(
        GroupInvitePanelState(
            mode = GroupInvitePanelMode.INVITE,
            invite = GroupInviteEntry(
                UUID(0, 1), UUID(0, 2), fromName, "hi there",
                0, null, UUID(0, 1), false,
            ),
            groupNames = mapOf(UUID(0, 2) to groupName),
        ),
        1024, 512,
    )
    check("friend detail draws a long FROM tail whole") {
        val pixels = friendRender(longName)
        longName.length == 84 &&
            countPx(pixels, 1024, 540, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down friend-detail FROM stays left-aligned inside the detail") {
        val pixels = friendRender(longName)
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short friend-detail FROM and MESSAGE label are unchanged at line type") {
        val pixels = friendRender("Pyn")
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 600, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 600, 3, 235, 240, 245) > 0
    }
    check("invite detail draws a long GROUP tail whole, short FROM keeps line type") {
        val pixels = inviteRender(longName, "Pyn")
        countPx(pixels, 1024, 540, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("invite detail draws a long FROM tail whole, short GROUP keeps line type") {
        val pixels = inviteRender("Officers", "B".repeat(84))
        countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 540, 86, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 93, 927, 4, 235, 240, 245) == 0
    }
    check("long GROUP and FROM both step down, MESSAGE and FEE keep line type") {
        val pixels = inviteRender(longName, "B".repeat(84))
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 86, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 111, 600, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 251, 927, 3, 235, 240, 245) > 0
    }
    check("a stepped-down invite-detail line keeps its bright colour") {
        val pixels = friendRender(longName)
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 48, 927, 28, 203, 213, 225) == 0
    }
    check("friend-detail FROM clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray =
            friendRender("A".repeat(n), w = 512, h = 256)
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char invite-detail line fits whole at scale 1") {
        val text = "A".repeat(139)
        centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char invite-detail line stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
