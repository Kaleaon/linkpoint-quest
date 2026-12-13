package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.MoveFolderPanelState
import app.linkpoint.quest.xr.MoveFolderRow
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderMoveFolderPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 353 (M6 step 299) lives in its
 * own file, like sections 332-352: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun moveFolderRowFitChecks() {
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
    // --- 353. M6, move-folder rows fit whole,
    // step 299 (docs/M6-MOVE-FOLDER-ROW-FIT.md).
    // Survey: steps 263-298 fitted titles, statuses,
    // the notice ATTACHED label and the inventory /
    // friend-list / transactions / group-notices /
    // objects / group-members / area-search /
    // task-contents / offer / friend-request / IM /
    // group / lure / group-invite / event-search /
    // group-search / place-search / people-search /
    // landmark / mute-list / teleport-history rows;
    // the move-folder rows still clipped at 77 chars
    // (927 px list at line type 2), while a folder
    // name plus its parent disambiguation runs well
    // past that, so the parent clipped. The names are
    // the grid's own uncapped text. The attachment-
    // point rows were passed over: the trunk's fixed
    // point names never reach 77. Chat log lines
    // passed over: step 260 wraps them whole. Group
    // powers / script-question pick passed over,
    // Asset Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM.
    // Row 0 x 48 y 48 pitch 28, VALUE 235,240,245,
    // LABEL 203,213,225.
    val folderId = UUID.fromString("11111111-2222-3333-4444-555555555555")
    val longRow = MoveFolderRow(folderId, "A".repeat(84) + " - in Parent")
    fun moveRender(
        state: MoveFolderPanelState, w: Int = 1024, h: Int = 512,
    ) = renderMoveFolderPanelPixels(state, w, h)
    fun moveState(rows: List<MoveFolderRow>) =
        MoveFolderPanelState(rows = rows, listedCount = rows.size, matchedCount = rows.size)
    check("move folder draws a long row's tail whole") {
        val pixels = moveRender(moveState(listOf(longRow)))
        longRow.label.length == 96 &&
            countPx(pixels, 1024, 560, 58, 70, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down move-folder row stays left-aligned inside the list") {
        val pixels = moveRender(moveState(listOf(longRow)))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short move-folder row is unchanged at line type") {
        val pixels = moveRender(
            moveState(listOf(longRow.copy(label = "Objects"))),
        )
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0
    }
    check("the move-folder tail draws whole, not as a shorter twin") {
        val named = longRow.copy(label = "A".repeat(84) + " - in Parent")
        val first = moveRender(moveState(listOf(named)))
        val second = moveRender(
            moveState(listOf(named.copy(label = "A".repeat(74) + " - in Parent"))),
        )
        !first.contentEquals(second) &&
            countPx(first, 1024, 540, 58, 60, 7, 235, 240, 245) > 0
    }
    check("a short move-folder row under a long row keeps line type") {
        val pixels = moveRender(
            moveState(
                listOf(longRow, longRow.copy(label = "Objects")),
            ),
        )
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("move folder empty hint is unchanged") {
        val pixels = moveRender(moveState(emptyList()))
        countPx(pixels, 1024, 48, 48, 927, 252, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) == 0
    }
    check("move folder no-matches hint is unchanged") {
        val pixels = moveRender(
            MoveFolderPanelState(
                rows = emptyList(),
                showFilter = true,
                filterQuery = "zzz",
                listedCount = 3,
                matchedCount = 0,
            ),
        )
        countPx(pixels, 1024, 48, 48, 927, 252, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) == 0
    }
    check("move-folder row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray {
            val row = longRow.copy(label = "A".repeat(n))
            return moveRender(moveState(listOf(row)), w = 512, h = 256)
        }
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char move-folder row fits whole at scale 1") {
        val text = "A".repeat(139)
        centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char move-folder row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
