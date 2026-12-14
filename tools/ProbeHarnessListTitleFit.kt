package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.LandmarkPanelState
import app.linkpoint.quest.xr.TeleportHistoryPanelState
import app.linkpoint.quest.xr.areaSearchTitle
import app.linkpoint.quest.xr.contentsTitle
import app.linkpoint.quest.xr.eventSearchTitle
import app.linkpoint.quest.xr.giveRecipientTitle
import app.linkpoint.quest.xr.groupNoticesTitle
import app.linkpoint.quest.xr.groupSearchTitle
import app.linkpoint.quest.xr.landmarkTitle
import app.linkpoint.quest.xr.membersTitle
import app.linkpoint.quest.xr.membershipTitle
import app.linkpoint.quest.xr.moveFolderTitle
import app.linkpoint.quest.xr.objectsTitle
import app.linkpoint.quest.xr.panelTitleMaxChars
import app.linkpoint.quest.xr.panelTitleScale
import app.linkpoint.quest.xr.peopleSearchTitle
import app.linkpoint.quest.xr.placeSearchTitle
import app.linkpoint.quest.xr.renderLandmarkPanelPixels
import app.linkpoint.quest.xr.renderTeleportHistoryPanelPixels
import app.linkpoint.quest.xr.rolesTitle
import app.linkpoint.quest.xr.savedAccountsTitle
import app.linkpoint.quest.xr.teleportHistoryTitle
import app.linkpoint.quest.xr.transactionsTitle

/**
 * ProbeHarness section 390 (M6 step 336) lives in its
 * own file, like sections 332-389: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun listTitleFitChecks() {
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
    // --- 390. M6, list titles fit whole, step 336
    // (docs/M6-LIST-TITLE-FIT.md). Survey: sixteen
    // list-panel titles (landmarks, move/copy and
    // give pickers, membership, notices, teleport
    // history, members, roles, event / place /
    // people / group search, objects, area search,
    // transactions, task contents) still drew at
    // fixed title type clipped to 42 chars at the
    // default panel. The query itself is not in
    // these titles — the counts and page on the
    // tail are, and both are unbounded, so a large
    // enough list clipped its own page tail. All
    // sixteen now panelTitleScale (steps 263-265),
    // whole to the 170-char scale-1 floor. Saved
    // accounts dropped: its title tops out at 38
    // chars even at Int.MAX_VALUE counts, inside
    // the row already. Group powers / script-
    // question pick passed over, Asset Blacklist
    // waits on Joe. No wire/trunk/SEAM.
    // Title y 19; TITLE 235,240,245.
    check("list title fit: teleport-history tail stands whole") {
        // "TELEPORT HISTORY (123456/234567)
        // (1235/5678)", 44 chars: past the 42 row,
        // scale 3, x 118..907, glyphs y 19..39.
        val title = teleportHistoryTitle(
            123456, 1234, 5678, "A", 234567,
        )
        val pixels = renderTeleportHistoryPanelPixels(
            TeleportHistoryPanelState(
                page = 1234, pageCount = 5678,
                filterQuery = "A",
                listedCount = 123456, totalCount = 234567,
            ),
            1024, 512,
        )
        title.length == 44 &&
            panelTitleScale(title, 1024, 512) == 3 &&
            countPx(pixels, 1024, 850, 19, 57, 21, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 400, 41, 224, 6, 235, 240, 245) == 0
    }
    check("list title fit: a short title is unchanged") {
        // "TELEPORT HISTORY" at title type, glyphs
        // y 19..46 — the bottom rows still draw.
        val pixels = renderTeleportHistoryPanelPixels(
            TeleportHistoryPanelState(), 1024, 512,
        )
        panelTitleScale("TELEPORT HISTORY", 1024, 512) == 4 &&
            countPx(pixels, 1024, 400, 41, 224, 6, 235, 240, 245) > 0
    }
    check("list title fit: landmark tail stands whole") {
        // "LANDMARKS (12345678/23456789)
        // (123457/234567)", 45 chars, scale 3,
        // x 109..916.
        val title = landmarkTitle(
            12345678, 123456, 234567, "A", 23456789,
        )
        val pixels = renderLandmarkPanelPixels(
            LandmarkPanelState(
                page = 123456, pageCount = 234567,
                filterQuery = "A",
                listedCount = 12345678, totalCount = 23456789,
            ),
            1024, 512,
        )
        title.length == 45 &&
            panelTitleScale(title, 1024, 512) == 3 &&
            countPx(pixels, 1024, 860, 19, 56, 21, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 400, 41, 224, 6, 235, 240, 245) == 0
    }
    check("list title fit: members and roles titles step down") {
        val members = membersTitle(
            123456, 234567, 1234, 5678, "A", 123456,
        )
        val roles = rolesTitle(
            123456, 234567, 1234, 5678, "A", 123456,
        )
        members.length == 45 && roles.length == 43 &&
            panelTitleScale(members, 1024, 512) == 3 &&
            panelTitleScale(roles, 1024, 512) == 3 &&
            panelTitleMaxChars(1024, 3) >= members.length
    }
    check("list title fit: search titles step down") {
        val titles = listOf(
            eventSearchTitle(false, 12345, 23456, "A", 123456, 234567),
            placeSearchTitle(false, 12345, 23456, "A", 123456, 234567),
            peopleSearchTitle(12345, 23456, "A", 123456, 234567),
            groupSearchTitle(12345, 23456, "A", 123456, 234567),
        )
        titles.all { it.length == 43 } &&
            titles.all { panelTitleScale(it, 1024, 512) == 3 }
    }
    check("list title fit: picker and list titles step down") {
        val titles = listOf(
            moveFolderTitle(
                "MOVE TO", 123456, 234567, "A", 12345678, 23456789,
            ),
            giveRecipientTitle(123456, 234567, "A", 12345678, 23456789),
            membershipTitle(1234567, 123456, 234567, "A", 2345678),
            groupNoticesTitle(12345678, 123456, 234567, "A", 23456789),
            objectsTitle(12345678, 123456, 234567, "A", 12345678),
            areaSearchTitle(2345678, 123456, 234567, "A", 1234567),
            transactionsTitle(12345, 23456, "A", 1234567, 2345678),
            contentsTitle(12345678, 123456, 234567, "A", 23456789),
        )
        titles.all { it.length > 42 } &&
            titles.all { panelTitleScale(it, 1024, 512) == 3 } &&
            titles.all {
                it.length <= panelTitleMaxChars(1024, 3)
            }
    }
    check("list title fit: the 42/43 boundary and the floors") {
        panelTitleScale("A".repeat(42), 1024, 512) == 4 &&
            panelTitleScale("A".repeat(43), 1024, 512) == 3 &&
            panelTitleMaxChars(1024, 4) == 42 &&
            panelTitleMaxChars(1024, 3) == 56 &&
            panelTitleMaxChars(1024, 2) == 85 &&
            panelTitleMaxChars(1024, 1) == 170
    }
    check("list title fit: saved accounts never clips") {
        // Dropped from this step: no page part, so
        // even Int.MAX_VALUE counts stay in the row.
        savedAccountsTitle(
            Int.MAX_VALUE, Int.MAX_VALUE, "A",
        ).length == 38 &&
            panelTitleScale(
                savedAccountsTitle(
                    Int.MAX_VALUE, Int.MAX_VALUE, "A",
                ),
                1024, 512,
            ) == 4
    }
    check("list title fit: huge counts still stand whole") {
        // Even Int.MAX_VALUE counts keep a members
        // title inside the 85-char scale-2 row.
        val huge = membersTitle(
            Int.MAX_VALUE - 1, Int.MAX_VALUE,
            Int.MAX_VALUE - 1, Int.MAX_VALUE,
            "A", Int.MAX_VALUE - 1,
        )
        huge.length == 69 &&
            panelTitleScale(huge, 1024, 512) == 2 &&
            huge.length <= panelTitleMaxChars(1024, 2)
    }
    check("list title fit: short list titles keep title type") {
        panelTitleScale(
            landmarkTitle(3, 0, 1), 1024, 512,
        ) == 4 &&
            panelTitleScale(
                membersTitle(3, 3, 0, 1), 1024, 512,
            ) == 4 &&
            panelTitleScale(
                eventSearchTitle(false, 0, 1), 1024, 512,
            ) == 4 &&
            panelTitleScale(
                contentsTitle(3, 0, 1), 1024, 512,
            ) == 4 &&
            panelTitleScale("A".repeat(171), 1024, 512) == 1 &&
            panelTitleMaxChars(1024, 1) == 170
    }
}
