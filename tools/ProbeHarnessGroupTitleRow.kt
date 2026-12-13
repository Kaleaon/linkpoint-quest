package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.GroupTitlePanelState
import app.linkpoint.quest.xr.GroupTitleRow
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderGroupTitlePanelPixels
import java.util.UUID

/**
 * ProbeHarness section 355 (M6 step 301) lives in its
 * own file, like sections 332-354: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun groupTitleRowFitChecks() {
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
    // --- 355. M6, group-title rows fit whole,
    // step 301 (docs/M6-GROUP-TITLE-ROW-FIT.md).
    // Survey: steps 263-300 fitted titles, statuses,
    // the notice ATTACHED label and the inventory /
    // friend-list / transactions / group-notices /
    // objects / group-members / area-search /
    // task-contents / offer / friend-request / IM /
    // group / lure / group-invite / event-search /
    // group-search / place-search / people-search /
    // landmark / mute-list / teleport-history /
    // move-folder / give-recipient rows;
    // the group-title rows still clipped at 77
    // chars (927 px list at line type 2), while a
    // group title plus the shown row's " (TITLE)"
    // mark runs well past that, so the mark clipped.
    // The title is the grid's own uncapped text.
    // Friend-rights rows still clip the same way and
    // are next. Group powers / script-question pick
    // passed over, Asset Blacklist waits on Joe. No
    // new state, no wire/trunk/SEAM.
    // Row 0 x 48 y 48 pitch 28, VALUE 235,240,245,
    // LABEL 203,213,225.
    val roleId = UUID.fromString("11111111-2222-3333-4444-555555555555")
    val longRow = GroupTitleRow("A".repeat(84), roleId, selected = true)
    fun titleRender(
        state: GroupTitlePanelState, w: Int = 1024, h: Int = 512,
    ) = renderGroupTitlePanelPixels(state, w, h)
    fun titleState(rows: List<GroupTitleRow>) = GroupTitlePanelState(
        groupName = "G", rows = rows, hasList = true,
        listedCount = rows.size, matchedCount = rows.size,
    )
    check("group title draws a long row's tail whole") {
        val pixels = titleRender(titleState(listOf(longRow)))
        longRow.rowLine().length == 92 &&
            countPx(pixels, 1024, 560, 58, 40, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 203, 213, 225) == 0
    }
    check("a stepped-down group-title row stays left-aligned inside the list") {
        val pixels = titleRender(titleState(listOf(longRow)))
        countPx(pixels, 1024, 48, 58, 48, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 203, 213, 225) == 0
    }
    check("the short group-title row is unchanged at line type") {
        val pixels = titleRender(
            titleState(listOf(longRow.copy(title = "Officer", selected = false))),
        )
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0
    }
    check("the group-title tail draws whole, not as a shorter twin") {
        val first = titleRender(titleState(listOf(longRow)))
        val second = titleRender(
            titleState(listOf(longRow.copy(title = "A".repeat(74)))),
        )
        !first.contentEquals(second) &&
            countPx(first, 1024, 560, 58, 40, 7, 203, 213, 225) > 0
    }
    check("a short group-title row under a long row keeps line type") {
        val pixels = titleRender(
            titleState(
                listOf(
                    longRow,
                    longRow.copy(title = "Officer", selected = false),
                ),
            ),
        )
        countPx(pixels, 1024, 48, 58, 927, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("group title loading and empty hints are unchanged") {
        val loading = titleRender(
            GroupTitlePanelState(groupName = "G", hasList = false),
        )
        val empty = titleRender(titleState(emptyList()))
        val noMatches = titleRender(
            GroupTitlePanelState(
                groupName = "G", hasList = true,
                filterQuery = "zzz", listedCount = 3, matchedCount = 0,
            ),
        )
        listOf(loading, empty, noMatches).all { pixels ->
            countPx(pixels, 1024, 48, 48, 927, 252, 203, 213, 225) > 0 &&
                countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) == 0
        }
    }
    check("a stepped-down shown group-title row keeps its dim colour") {
        val pixels = titleRender(titleState(listOf(longRow)))
        countPx(pixels, 1024, 48, 58, 927, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 48, 927, 28, 235, 240, 245) == 0
    }
    check("group-title row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray {
            val row = longRow.copy(title = "A".repeat(n), selected = false)
            return titleRender(titleState(listOf(row)), w = 512, h = 256)
        }
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char group-title row fits whole at scale 1") {
        val text = "A".repeat(139)
        centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char group-title row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
