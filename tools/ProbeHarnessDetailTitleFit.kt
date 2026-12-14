package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ProfileEntry
import app.linkpoint.quest.xr.ProfilePanelState
import app.linkpoint.quest.xr.RadarPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.dialogFilterTitle
import app.linkpoint.quest.xr.dialogMessageTitle
import app.linkpoint.quest.xr.groupPowersTitle
import app.linkpoint.quest.xr.namedPowerCount
import app.linkpoint.quest.xr.noticeBodyFilterTitle
import app.linkpoint.quest.xr.noticeBodyTitle
import app.linkpoint.quest.xr.panelTitleMaxChars
import app.linkpoint.quest.xr.panelTitleScale
import app.linkpoint.quest.xr.pickedPermissionCount
import app.linkpoint.quest.xr.questionPickTitle
import app.linkpoint.quest.xr.radarTitle
import app.linkpoint.quest.xr.renderProfilePanelPixels
import app.linkpoint.quest.xr.renderRadarPanelPixels
import app.linkpoint.quest.xr.requestedPermissionCount
import java.util.UUID

/**
 * ProbeHarness section 391 (M6 step 337) lives in its
 * own file, like sections 332-390: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun detailTitleFitChecks() {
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
    // --- 391. M6, detail titles + BORN fit whole,
    // step 337 (docs/M6-DETAIL-TITLE-FIT.md).
    // Survey: step 336 fitted the sixteen clipped
    // list titles, but three count titles still
    // drew bare at fixed title type with no clip
    // at all — radar, script dialog, notice
    // detail — so an unbounded counts/page tail
    // ran off both panel edges; and the profile
    // BORN line still prefix-clipped a grid string
    // that is uncapped on the wire like the NAME /
    // PARTNER lines fitted in step 310. All four
    // now step down (panelTitleScale for the
    // titles, centredTextScale for BORN), clipping
    // only at the scale-1 floor. Dropped with
    // proof: group-powers titles (named count is
    // catalogue-bound at 48, title tops out at 17
    // chars), CREATE ROLE (fixed 11), the script-
    // question pick title (counts catalogue-bound
    // at 15, tops out at 33), attachment-picker
    // rows (fixed point names inside the 77-char
    // row). No wire/trunk/SEAM.
    // Title y 19; TITLE / VALUE 235,240,245.
    check("detail title fit: radar tail stands whole") {
        // "RADAR (2147483646/2147483647)
        // (2147483647/2147483647)", 53 chars: past
        // the 42 row, scale 3, x 36..987, glyphs
        // y 19..39.
        val title = radarTitle(
            Int.MAX_VALUE - 1, Int.MAX_VALUE, "A",
            Int.MAX_VALUE - 1, Int.MAX_VALUE,
        )
        val pixels = renderRadarPanelPixels(
            RadarPanelState(
                page = Int.MAX_VALUE - 1,
                pageCount = Int.MAX_VALUE,
                filterQuery = "A",
                matchedCount = Int.MAX_VALUE - 1,
                listedCount = Int.MAX_VALUE,
            ),
            1024, 512,
        )
        title.length == 53 &&
            panelTitleScale(title, 1024, 512) == 3 &&
            countPx(pixels, 1024, 900, 19, 87, 21, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 400, 41, 224, 6, 235, 240, 245) == 0
    }
    check("detail title fit: a short radar title is unchanged") {
        // "RADAR" at title type, glyphs y 19..46 —
        // the bottom rows still draw.
        val pixels = renderRadarPanelPixels(
            RadarPanelState(), 1024, 512,
        )
        panelTitleScale(radarTitle(0, 1), 1024, 512) == 4 &&
            countPx(pixels, 1024, 470, 41, 84, 6, 235, 240, 245) > 0
    }
    check("detail title fit: script-dialog title steps down") {
        val title = dialogFilterTitle(
            1234567, 2345678, 12344, 56789,
        )
        title.length == 45 &&
            panelTitleScale(title, 1024, 512) == 3 &&
            title.length <= panelTitleMaxChars(1024, 3) &&
            panelTitleScale(
                dialogMessageTitle(0, 1), 1024, 512,
            ) == 4
    }
    check("detail title fit: notice-detail title steps down") {
        val title = noticeBodyFilterTitle(
            123456789, 234567890, 1234566, 2345678,
        )
        title.length == 46 &&
            panelTitleScale(title, 1024, 512) == 3 &&
            title.length <= panelTitleMaxChars(1024, 3) &&
            panelTitleScale(
                noticeBodyTitle(0, 1), 1024, 512,
            ) == 4
    }
    check("detail title fit: a long BORN line stands whole") {
        // "BORN: " + 100 grid chars = 106, past the
        // 64-char field row beside the picture box:
        // scale 1 over the 768 px span, drawn from
        // x 48, glyphs y 94..100, tail past x 640.
        val bornLine = "BORN: " + "X".repeat(100)
        val pixels = renderProfilePanelPixels(
            ProfilePanelState(
                displayName = "Pyn",
                entry = ProfileEntry(
                    UUID(1, 2), "Builder.", "X".repeat(100),
                    UUID(0, 0), "", UUID(3, 4),
                ),
            ),
            1024, 512,
        )
        bornLine.length == 106 &&
            centredTextScale(bornLine, 768, 512, 2) == 1 &&
            countPx(pixels, 1024, 640, 94, 50, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 102, 636, 4, 235, 240, 245) == 0
    }
    check("detail title fit: a short BORN line is unchanged") {
        // "BORN: 2007-03-14" at line type, glyphs
        // y 91..104 — the bottom rows still draw.
        val pixels = renderProfilePanelPixels(
            ProfilePanelState(
                displayName = "Pyn",
                entry = ProfileEntry(
                    UUID(1, 2), "Builder.", "2007-03-14",
                    UUID(0, 0), "", UUID(3, 4),
                ),
            ),
            1024, 512,
        )
        centredTextScale("BORN: 2007-03-14", 768, 512, 2) == 2 &&
            countPx(pixels, 1024, 48, 102, 200, 4, 235, 240, 245) > 0
    }
    check("detail title fit: group powers never overflow") {
        // Dropped from this step: the named count is
        // bounded by the 47-power catalogue, so even
        // every power on the last page stays inside
        // the 42-char row; CREATE ROLE is fixed.
        namedPowerCount(-1L) == 47 &&
            groupPowersTitle(47, 6, 7).length == 17 &&
            panelTitleScale(
                groupPowersTitle(47, 6, 7), 1024, 512,
            ) == 4 &&
            "CREATE ROLE".length == 11
    }
    check("detail title fit: script-question pick never overflows") {
        // Dropped from this step: both counts are
        // bounded by the 15-bit permission table.
        requestedPermissionCount(-1) == 15 &&
            pickedPermissionCount(-1, -1) == 15 &&
            questionPickTitle(15, 15, 1, 2).length == 33 &&
            panelTitleScale(
                questionPickTitle(15, 15, 1, 2), 1024, 512,
            ) == 4
    }
    check("detail title fit: huge counts still stand whole") {
        // Even Int.MAX_VALUE counts keep all three
        // titles inside the 85-char scale-2 row.
        val titles = listOf(
            radarTitle(
                Int.MAX_VALUE - 1, Int.MAX_VALUE, "A",
                Int.MAX_VALUE - 1, Int.MAX_VALUE,
            ),
            dialogFilterTitle(
                Int.MAX_VALUE - 1, Int.MAX_VALUE,
                Int.MAX_VALUE - 1, Int.MAX_VALUE,
            ),
            noticeBodyFilterTitle(
                Int.MAX_VALUE - 1, Int.MAX_VALUE,
                Int.MAX_VALUE - 1, Int.MAX_VALUE,
            ),
        )
        titles.map { it.length } == listOf(53, 61, 54) &&
            titles.all {
                panelTitleScale(it, 1024, 512) >= 2 &&
                    it.length <= panelTitleMaxChars(1024, 2)
            }
    }
    check("detail title fit: the 42/43 boundary and the floors") {
        panelTitleScale("A".repeat(42), 1024, 512) == 4 &&
            panelTitleScale("A".repeat(43), 1024, 512) == 3 &&
            panelTitleMaxChars(1024, 4) == 42 &&
            panelTitleMaxChars(1024, 3) == 56 &&
            panelTitleMaxChars(1024, 2) == 85 &&
            panelTitleMaxChars(1024, 1) == 170 &&
            panelTitleScale("A".repeat(171), 1024, 512) == 1
    }
}
