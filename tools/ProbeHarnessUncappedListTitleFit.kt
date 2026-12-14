package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.FRIEND_MAX_ENTRIES
import app.linkpoint.quest.xr.FriendListPanelState
import app.linkpoint.quest.xr.GROUP_INVITE_MAX_ENTRIES
import app.linkpoint.quest.xr.LURE_MAX_ENTRIES
import app.linkpoint.quest.xr.OFFER_MAX_ENTRIES
import app.linkpoint.quest.xr.SitPose
import app.linkpoint.quest.xr.TELEPORT_REQUEST_MAX_ENTRIES
import app.linkpoint.quest.xr.VrSitState
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.friendListTitle
import app.linkpoint.quest.xr.friendTitle
import app.linkpoint.quest.xr.groupInviteTitle
import app.linkpoint.quest.xr.groupSessionTitle
import app.linkpoint.quest.xr.imThreadTitle
import app.linkpoint.quest.xr.lureTitle
import app.linkpoint.quest.xr.muteListTitle
import app.linkpoint.quest.xr.offerTitle
import app.linkpoint.quest.xr.panelTitleMaxChars
import app.linkpoint.quest.xr.panelTitleScale
import app.linkpoint.quest.xr.renderFriendListPanelPixels
import app.linkpoint.quest.xr.teleportRequestTitle

/**
 * ProbeHarness section 392 (M6 step 338) lives in its
 * own file, like sections 332-391: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun uncappedListTitleFitChecks() {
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
    // --- 392. M6, uncapped list titles fit
    // whole, step 338
    // (docs/M6-UNCAPPED-LIST-TITLE-FIT.md).
    // Survey: steps 336-337 fitted the clipped
    // list titles and the bare detail titles, but
    // four list titles still drew bare at fixed
    // title type with no clip at all — friends
    // list, IM threads, group sessions, muted —
    // each over a collection with no cap (the
    // login buddy list, the live thread/session
    // maps, the grid-seeded mute set), so an
    // unbounded counts/page tail ran off both
    // panel edges. All four now step down via
    // panelTitleScale, clipping only at the
    // scale-1 floor. Dropped with proof: the
    // friend-request / group-invite / offer /
    // lure / teleport-request titles (their logs
    // cap at 20 entries, so the longest title
    // tops out at 31 chars, inside the 42-char
    // row) and the sit state/confirmation lines
    // (fixed words plus a Long local id, 37/47
    // chars inside their 56/85-char rows). No
    // wire/trunk/SEAM.
    // Title y 19; TITLE / VALUE 235,240,245.
    check("uncapped list title fit: friends tail stands whole") {
        // "FRIENDS (2147483646/2147483647)
        // (2147483647/2147483647)", 55 chars: past
        // the 42 row, scale 3, glyphs y 19..39.
        val title = friendListTitle(
            Int.MAX_VALUE - 1, Int.MAX_VALUE - 1,
            Int.MAX_VALUE, "A", Int.MAX_VALUE,
        )
        val pixels = renderFriendListPanelPixels(
            FriendListPanelState(
                filterQuery = "A",
                listedCount = Int.MAX_VALUE - 1,
                totalCount = Int.MAX_VALUE,
                page = Int.MAX_VALUE - 1,
                pageCount = Int.MAX_VALUE,
            ),
            1024, 512,
        )
        title.length == 55 &&
            panelTitleScale(title, 1024, 512) == 3 &&
            countPx(pixels, 1024, 900, 19, 100, 21, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 400, 41, 224, 6, 235, 240, 245) == 0
    }
    check("uncapped list title fit: a short friends title is unchanged") {
        // "FRIENDS" at title type, glyphs
        // y 19..46 — the bottom rows still draw.
        val pixels = renderFriendListPanelPixels(
            FriendListPanelState(), 1024, 512,
        )
        panelTitleScale(friendListTitle(0, 0, 1), 1024, 512) == 4 &&
            countPx(pixels, 1024, 470, 41, 84, 6, 235, 240, 245) > 0
    }
    check("uncapped list title fit: IM title steps down") {
        val title = imThreadTitle(
            Int.MAX_VALUE - 1, Int.MAX_VALUE - 1,
            Int.MAX_VALUE, "A", Int.MAX_VALUE,
        )
        title.length == 51 &&
            panelTitleScale(title, 1024, 512) == 3 &&
            title.length <= panelTitleMaxChars(1024, 3) &&
            panelTitleScale(imThreadTitle(0, 0, 1), 1024, 512) == 4
    }
    check("uncapped list title fit: group title steps down") {
        val title = groupSessionTitle(
            Int.MAX_VALUE - 1, Int.MAX_VALUE - 1,
            Int.MAX_VALUE, "A", Int.MAX_VALUE,
        )
        title.length == 54 &&
            panelTitleScale(title, 1024, 512) == 3 &&
            title.length <= panelTitleMaxChars(1024, 3) &&
            panelTitleScale(groupSessionTitle(0, 0, 1), 1024, 512) == 4
    }
    check("uncapped list title fit: muted title steps down") {
        val title = muteListTitle(
            Int.MAX_VALUE - 1, Int.MAX_VALUE - 1,
            Int.MAX_VALUE, "A", Int.MAX_VALUE,
        )
        title.length == 53 &&
            panelTitleScale(title, 1024, 512) == 3 &&
            title.length <= panelTitleMaxChars(1024, 3) &&
            panelTitleScale(muteListTitle(0, 0, 1), 1024, 512) == 4
    }
    check("uncapped list title fit: friends title steps down") {
        val title = friendListTitle(
            12345678, 123455, 123456, "A", 23456789,
        )
        title.length == 43 &&
            panelTitleScale(title, 1024, 512) == 3 &&
            panelTitleScale(friendListTitle(9, 0, 1), 1024, 512) == 4
    }
    check("uncapped list title fit: capped logs never overflow") {
        // Dropped from this step: each of these
        // logs caps at 20 entries (nine rows a
        // page, so at most three pages), and even
        // the longest name stays inside the row.
        val titles = listOf(
            friendTitle(20, 2, 3, "A", 20),
            groupInviteTitle(20, 2, 3, "A", 20),
            offerTitle(20, 2, 3, "A", 20),
            lureTitle(20, 2, 3, "A", 20),
            teleportRequestTitle(20, 2, 3, "A", 20),
        )
        listOf(
            FRIEND_MAX_ENTRIES, GROUP_INVITE_MAX_ENTRIES,
            OFFER_MAX_ENTRIES, LURE_MAX_ENTRIES,
            TELEPORT_REQUEST_MAX_ENTRIES,
        ).all { it == 20 } &&
            titles.map { it.length } == listOf(21, 27, 20, 28, 31) &&
            titles.all { panelTitleScale(it, 1024, 512) == 4 }
    }
    check("uncapped list title fit: sit lines never overflow") {
        // Dropped from this step: fixed words plus
        // a Long local id at most.
        val sit = VrSitState(
            pose = SitPose.SITTING_OBJECT,
            sittingObjectLocalId = Long.MAX_VALUE,
        )
        val disagreed = VrSitState(
            pose = SitPose.STANDING,
            sittingObjectLocalId = Long.MAX_VALUE,
            confirmedPose = SitPose.SITTING_OBJECT,
        )
        sit.stateLine.length == 37 &&
            disagreed.confirmationLine.length == 47 &&
            sit.stateLine.length <= centredTitleMaxChars(1024, 3) &&
            disagreed.confirmationLine.length <=
                centredTitleMaxChars(1024, 2)
    }
    check("uncapped list title fit: huge counts still stand whole") {
        // Even Int.MAX_VALUE counts keep all four
        // titles inside the 56-char scale-3 row.
        val titles = listOf(
            friendListTitle(
                Int.MAX_VALUE - 1, Int.MAX_VALUE - 1,
                Int.MAX_VALUE, "A", Int.MAX_VALUE,
            ),
            imThreadTitle(
                Int.MAX_VALUE - 1, Int.MAX_VALUE - 1,
                Int.MAX_VALUE, "A", Int.MAX_VALUE,
            ),
            groupSessionTitle(
                Int.MAX_VALUE - 1, Int.MAX_VALUE - 1,
                Int.MAX_VALUE, "A", Int.MAX_VALUE,
            ),
            muteListTitle(
                Int.MAX_VALUE - 1, Int.MAX_VALUE - 1,
                Int.MAX_VALUE, "A", Int.MAX_VALUE,
            ),
        )
        titles.map { it.length } == listOf(55, 51, 54, 53) &&
            titles.all {
                panelTitleScale(it, 1024, 512) == 3 &&
                    it.length <= panelTitleMaxChars(1024, 3)
            }
    }
    check("uncapped list title fit: the 42/43 boundary and the floors") {
        panelTitleScale("A".repeat(42), 1024, 512) == 4 &&
            panelTitleScale("A".repeat(43), 1024, 512) == 3 &&
            panelTitleMaxChars(1024, 4) == 42 &&
            panelTitleMaxChars(1024, 3) == 56 &&
            panelTitleMaxChars(1024, 2) == 85 &&
            panelTitleMaxChars(1024, 1) == 170 &&
            panelTitleScale("A".repeat(171), 1024, 512) == 1
    }
}
