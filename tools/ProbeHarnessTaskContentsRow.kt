package app.linkpoint.quest.tools

import app.linkpoint.core.model.TaskInventoryItem
import app.linkpoint.quest.xr.TaskInventoryPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderTaskInventoryPanelPixels
import app.linkpoint.quest.xr.taskContentsRowLine
import java.util.UUID

/**
 * ProbeHarness section 339 (M6 step 285) lives in its
 * own file, like sections 332-338: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun taskContentsRowFitChecks() {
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
    // --- 339. M6, task-contents rows fit whole, step
    // 285 (docs/M6-TASK-CONTENTS-ROW-FIT.md). Survey:
    // steps 263-284 fitted titles, statuses, the
    // notice ATTACHED label and the inventory /
    // friend / transactions / group-notices /
    // objects / group-members / area-search rows;
    // the task-contents rows still clipped at 77
    // chars (928 px list at line type 2), while a
    // 60-char item name + " (LSL Script)" +
    // " (DELETE?)" runs to 83 and a 70-char name's
    // type label alone to 83, so the type and the
    // pending mark clipped. Item names are the
    // grid's own uncapped text. Group powers /
    // script-question pick passed over, Asset
    // Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM. Row 0 x 48 y 48 pitch 28,
    // VALUE 235,240,245, LABEL 203,213,225.
    val longScript = TaskInventoryItem(
        UUID(0, 1), UUID(0, 9), UUID(0, 2), "A".repeat(70),
        "", 10, 10,
    )
    fun contentsRender(
        state: TaskInventoryPanelState, w: Int = 1024, h: Int = 512,
    ) = renderTaskInventoryPanelPixels(state, w, h)
    fun contentsState(
        items: List<TaskInventoryItem>,
        pendingDeleteId: UUID? = null,
        playingAnimationIds: Set<UUID> = emptySet(),
    ) = TaskInventoryPanelState(
        items = items, listedCount = items.size, hasList = true,
        pendingDeleteId = pendingDeleteId,
        playingAnimationIds = playingAnimationIds,
    )
    check("task contents draws a long row's DELETE tail whole") {
        val pixels = contentsRender(
            contentsState(listOf(longScript), pendingDeleteId = longScript.itemId),
        )
        taskContentsRowLine(
            longScript, pendingDeleteId = longScript.itemId,
        ).length == 93 &&
            countPx(pixels, 1024, 546, 58, 60, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 928, 4, 235, 240, 245) == 0
    }
    check("a stepped-down task-contents row stays left-aligned inside the list") {
        val pixels = contentsRender(
            contentsState(listOf(longScript), pendingDeleteId = longScript.itemId),
        )
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 276, 7, 235, 240, 245) == 0
    }
    check("the short task-contents row is unchanged at line type") {
        val pixels = contentsRender(
            contentsState(listOf(longScript.copy(name = "Door Script"))),
        )
        countPx(pixels, 1024, 48, 55, 928, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 235, 240, 245) > 0
    }
    check("the DELETE tail draws whole, not as an unmarked twin") {
        val marked = contentsRender(
            contentsState(listOf(longScript), pendingDeleteId = longScript.itemId),
        )
        val unmarked = contentsRender(contentsState(listOf(longScript)))
        !marked.contentEquals(unmarked) &&
            countPx(marked, 1024, 546, 58, 60, 7, 235, 240, 245) > 0
    }
    check("a short task-contents row under a long row keeps line type") {
        val pixels = contentsRender(
            contentsState(
                listOf(longScript, longScript.copy(itemId = UUID(0, 3), name = "Door Script")),
                pendingDeleteId = longScript.itemId,
            ),
        )
        countPx(pixels, 1024, 48, 58, 928, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 928, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 928, 3, 235, 240, 245) > 0
    }
    check("task contents draws a dim row's DELETE tail whole, dim") {
        val dim = longScript.copy(assetType = 5, invType = 5)
        val pixels = contentsRender(
            contentsState(listOf(dim), pendingDeleteId = dim.itemId),
        )
        taskContentsRowLine(dim, pendingDeleteId = dim.itemId).length == 91 &&
            countPx(pixels, 1024, 534, 58, 60, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 48, 928, 28, 235, 240, 245) == 0
    }
    check("task contents draws a playing animation's PLAYING tail whole") {
        val anim = longScript.copy(
            name = "A".repeat(60), assetType = 20, invType = 20,
        )
        val pixels = contentsRender(
            contentsState(
                listOf(anim),
                playingAnimationIds = setOf(anim.assetId!!),
            ),
        )
        taskContentsRowLine(
            anim, playingAnimationIds = setOf(anim.assetId!!),
        ).length == 82 &&
            countPx(pixels, 1024, 480, 58, 72, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 276, 7, 235, 240, 245) == 0
    }
    check("task-contents row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray {
            val item = longScript.copy(name = "A".repeat(n))
            return contentsRender(
                contentsState(listOf(item), pendingDeleteId = item.itemId),
                w = 512, h = 256,
            )
        }
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 464, 7, 235, 240, 245) > 0
    }
    check("a 139-char task-contents row fits whole at scale 1") {
        val item = longScript.copy(name = "A".repeat(116))
        val text = taskContentsRowLine(item, pendingDeleteId = item.itemId)
        text.length == 139 && centredTextScale(text, 928, 512, 2) == 1 &&
            centredTitleMaxChars(928, 1) >= text.length
    }
    check("a 77-char task-contents row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 928, 512, 2) == 2 &&
            centredTextScale(steps, 928, 512, 2) == 1
    }
}
