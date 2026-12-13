package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.GroupSearchPanelState
import app.linkpoint.quest.xr.GroupSearchRow
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.groupSearchRowText
import app.linkpoint.quest.xr.renderGroupSearchPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 347 (M6 step 293) lives in its
 * own file, like sections 332-346: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun groupSearchRowFitChecks() {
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
    // --- 347. M6, group-search rows fit whole,
    // step 293 (docs/M6-GROUP-SEARCH-ROW-FIT.md).
    // Survey: steps 263-292 fitted titles, statuses, the
    // notice ATTACHED label and the inventory /
    // friend-list / transactions / group-notices /
    // objects / group-members / area-search /
    // task-contents / offer / friend-request / IM /
    // group / lure / group-invite / event-search rows;
    // the group-search rows still clipped at 77 chars
    // (927 px list at line type 2), while a 70-char
    // group name + " (1234 members)" runs to 85, so the
    // name tail and the member count clipped. The name
    // is the grid's own uncapped text. Chat log lines
    // passed over: step 260 wraps them whole. Group
    // powers / script-question pick passed over, Asset
    // Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM.
    // Row 0 x 48 y 48 pitch 28, VALUE 235,240,245,
    // LABEL 203,213,225.
    val longRow = GroupSearchRow(
        UUID(0, 1), "A".repeat(80), 1234,
    )
    fun groupRender(
        state: GroupSearchPanelState, w: Int = 1024, h: Int = 512,
    ) = renderGroupSearchPanelPixels(state, w, h)
    fun groupState(rows: List<GroupSearchRow>) =
        GroupSearchPanelState(rows = rows)
    check("group list draws a long row's member-count tail whole") {
        val pixels = groupRender(groupState(listOf(longRow)))
        groupSearchRowText(
            longRow.displayName, longRow.memberCount,
            false, false, false,
        ).length == 95 &&
            countPx(pixels, 1024, 560, 58, 70, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down group row stays left-aligned inside the list") {
        val pixels = groupRender(groupState(listOf(longRow)))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short group row is unchanged at line type") {
        val pixels = groupRender(
            groupState(listOf(longRow.copy(displayName = "Jazz Fans"))),
        )
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0
    }
    check("the count tail draws whole, not as another count's twin") {
        val named = longRow.copy(displayName = "A".repeat(70))
        val first = groupRender(groupState(listOf(named)))
        val second = groupRender(
            groupState(listOf(named.copy(memberCount = 5678))),
        )
        !first.contentEquals(second) &&
            countPx(first, 1024, 510, 58, 60, 7, 235, 240, 245) > 0
    }
    check("a short dim member row under a long row keeps line type") {
        val pixels = groupRender(
            groupState(
                listOf(
                    longRow,
                    longRow.copy(
                        id = UUID(0, 2), displayName = "Jazz Fans",
                        isMember = true,
                    ),
                ),
            ),
        )
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 203, 213, 225) > 0
    }
    check("group list searching hint is unchanged") {
        val pixels = groupRender(GroupSearchPanelState(searching = true))
        countPx(pixels, 1024, 48, 48, 927, 252, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) == 0
    }
    check("group list empty hint is unchanged") {
        val pixels = groupRender(groupState(emptyList()))
        countPx(pixels, 1024, 48, 48, 927, 252, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) == 0
    }
    check("group row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray {
            val row = longRow.copy(displayName = "A".repeat(n))
            return groupRender(groupState(listOf(row)), w = 512, h = 256)
        }
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char group row fits whole at scale 1") {
        val text = groupSearchRowText(
            "A".repeat(124), 1234, false, false, false,
        )
        text.length == 139 && centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char group row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
