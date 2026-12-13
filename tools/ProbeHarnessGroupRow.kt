package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.GroupLine
import app.linkpoint.quest.xr.GroupPanelMode
import app.linkpoint.quest.xr.GroupPanelState
import app.linkpoint.quest.xr.GroupSession
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderGroupPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 343 (M6 step 289) lives in its
 * own file, like sections 332-342: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun groupRowFitChecks() {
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
    // --- 343. M6, group session rows fit whole, step
    // 289 (docs/M6-GROUP-ROW-FIT.md). Survey: steps
    // 263-288 fitted titles, statuses, the notice
    // ATTACHED label and the inventory / friend-list /
    // transactions / group-notices / objects /
    // group-members / area-search / task-contents /
    // offer / friend-request / IM rows; the group
    // session rows still clipped at 77 chars (927 px
    // list at line type 2), while a 35-char group
    // name + " (3)" + ": " + a 60-char preview runs
    // to 101, so the preview tail clipped. The
    // preview is the grid's own uncapped text. Group
    // powers / script-question pick passed over,
    // Asset Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM. Row 0 x 48 y 48 pitch 28,
    // VALUE 235,240,245, LABEL 203,213,225.
    fun session(preview: String, unread: Int = 3) = GroupSession(
        sessionId = UUID(0, 1), groupId = UUID(0, 2),
        groupName = "Titan Family",
        lines = listOf(GroupLine("Pyn", preview, own = false)),
        unread = unread,
    )
    val longSession = session("A".repeat(71))
    fun groupRender(
        state: GroupPanelState, w: Int = 1024, h: Int = 512,
    ) = renderGroupPanelPixels(state, w, h)
    fun groupState(sessions: List<GroupSession>) = GroupPanelState(
        mode = GroupPanelMode.LIST, sessions = sessions,
    )
    check("group list draws a long unread row's preview tail whole") {
        val pixels = groupRender(groupState(listOf(longSession)))
        ("Titan Family (3): " + "A".repeat(71)).length == 89 &&
            countPx(pixels, 1024, 546, 58, 36, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down group row stays left-aligned inside the list") {
        val pixels = groupRender(groupState(listOf(longSession)))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short group row is unchanged at line type") {
        val pixels = groupRender(groupState(listOf(session("hi there"))))
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0
    }
    check("the unread count draws with the tail, not as a read twin") {
        val unread = groupRender(groupState(listOf(longSession)))
        val read = groupRender(
            groupState(listOf(session("A".repeat(71), unread = 0))),
        )
        !unread.contentEquals(read) &&
            countPx(unread, 1024, 546, 58, 36, 7, 235, 240, 245) > 0
    }
    check("a short group row under a long row keeps line type") {
        val pixels = groupRender(
            groupState(
                listOf(
                    longSession,
                    session("hi there").copy(sessionId = UUID(0, 3)),
                ),
            ),
        )
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("group list draws a dim row's preview tail whole, dim") {
        val read = session("A".repeat(71), unread = 0)
        val pixels = groupRender(groupState(listOf(read)))
        ("Titan Family: " + "A".repeat(71)).length == 85 &&
            countPx(pixels, 1024, 522, 58, 36, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 48, 927, 28, 235, 240, 245) == 0
    }
    check("group list draws a bright unread tail whole, bright") {
        val unread = session("A".repeat(70), unread = 2)
        val pixels = groupRender(groupState(listOf(unread)))
        ("Titan Family (2): " + "A".repeat(70)).length == 88 &&
            countPx(pixels, 1024, 522, 58, 54, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("group row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray =
            groupRender(
                groupState(listOf(session("A".repeat(n)))),
                w = 512, h = 256,
            )
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char group row fits whole at scale 1") {
        val text = "Titan Family: " + "A".repeat(125)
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
