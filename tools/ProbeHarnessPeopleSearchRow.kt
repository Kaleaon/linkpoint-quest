package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.PeopleSearchPanelState
import app.linkpoint.quest.xr.PeopleSearchRow
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.peopleSearchRowText
import app.linkpoint.quest.xr.renderPeopleSearchPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 349 (M6 step 295) lives in its
 * own file, like sections 332-348: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun peopleSearchRowFitChecks() {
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
    // --- 349. M6, people-search rows fit whole,
    // step 295 (docs/M6-PEOPLE-SEARCH-ROW-FIT.md).
    // Survey: steps 263-294 fitted titles, statuses, the
    // notice ATTACHED label and the inventory /
    // friend-list / transactions / group-notices /
    // objects / group-members / area-search /
    // task-contents / offer / friend-request / IM /
    // group / lure / group-invite / event-search /
    // group-search / place-search rows; the
    // people-search rows still clipped at 77 chars
    // (927 px list at line type 2), while a 70-char
    // name + " (offline)" + " (FRIEND)" runs to 89, so
    // the name tail and marks clipped. The name is the
    // grid's own uncapped text. Chat log lines passed
    // over: step 260 wraps them whole. Group powers /
    // script-question pick passed over, Asset Blacklist
    // waits on Joe. No new state, no wire/trunk/SEAM.
    // Row 0 x 48 y 48 pitch 28, VALUE 235,240,245,
    // LABEL 203,213,225.
    val longRow = PeopleSearchRow(
        UUID(0, 1), "A".repeat(80), online = false, isFriend = true,
    )
    fun peopleRender(
        state: PeopleSearchPanelState, w: Int = 1024, h: Int = 512,
    ) = renderPeopleSearchPanelPixels(state, w, h)
    fun peopleState(rows: List<PeopleSearchRow>) =
        PeopleSearchPanelState(rows = rows)
    check("people list draws a long row's friend tail whole") {
        val pixels = peopleRender(peopleState(listOf(longRow)))
        peopleSearchRowText(
            longRow.displayName, longRow.online, longRow.isFriend,
        ).length == 99 &&
            countPx(pixels, 1024, 560, 58, 70, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 203, 213, 225) == 0
    }
    check("a stepped-down people row stays left-aligned inside the list") {
        val pixels = peopleRender(peopleState(listOf(longRow)))
        countPx(pixels, 1024, 48, 58, 48, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 203, 213, 225) == 0
    }
    check("the short people row is unchanged at line type") {
        val pixels = peopleRender(
            peopleState(
                listOf(longRow.copy(displayName = "Jazz Club", online = true)),
            ),
        )
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0
    }
    check("the friend tail draws whole, not as a non-friend's twin") {
        val named = longRow.copy(displayName = "A".repeat(70))
        val first = peopleRender(peopleState(listOf(named)))
        val second = peopleRender(
            peopleState(listOf(named.copy(isFriend = false))),
        )
        !first.contentEquals(second) &&
            countPx(first, 1024, 510, 58, 60, 7, 203, 213, 225) > 0
    }
    check("a short people row under a long row keeps line type") {
        val pixels = peopleRender(
            peopleState(
                listOf(
                    longRow,
                    longRow.copy(
                        id = UUID(0, 2), displayName = "Jazz Club",
                        online = true,
                    ),
                ),
            ),
        )
        countPx(pixels, 1024, 48, 58, 927, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("people list searching hint is unchanged") {
        val pixels = peopleRender(PeopleSearchPanelState(searching = true))
        countPx(pixels, 1024, 48, 48, 927, 252, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) == 0
    }
    check("people list empty hint is unchanged") {
        val pixels = peopleRender(peopleState(emptyList()))
        countPx(pixels, 1024, 48, 48, 927, 252, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) == 0
    }
    check("people row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray {
            val row = longRow.copy(displayName = "A".repeat(n))
            return peopleRender(peopleState(listOf(row)), w = 512, h = 256)
        }
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 203, 213, 225) > 0
    }
    check("a 139-char people row fits whole at scale 1") {
        val text = peopleSearchRowText("A".repeat(120), false, true)
        text.length == 139 && centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char people row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
