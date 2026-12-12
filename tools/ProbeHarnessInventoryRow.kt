package app.linkpoint.quest.tools

import app.linkpoint.core.model.InventoryFolder
import app.linkpoint.core.model.InventoryItem
import app.linkpoint.quest.xr.InventoryEntry
import app.linkpoint.quest.xr.InventoryPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderInventoryPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 332 (M6 step 278) lives in its
 * own file: ProbeHarness.kt's file class hit the JVM
 * class-size limit ("Class too large:
 * ProbeHarnessKt") when this section landed in it, so
 * new sections go in sibling files like this one and
 * verify.sh compiles them beside ProbeHarness.kt.
 * UNVERIFIED-ON-DEVICE, like the rest of the harness.
 */
internal fun inventoryRowFitChecks(
    invRoot: UUID, invItemZebra: UUID,
    invItemApple: UUID, invCards: UUID,
) {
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
    // --- 332. M6, inventory row fits whole, step 278
    // (docs/M6-INVENTORY-ROW-FIT.md). Survey: steps
    // 263-277 fitted titles, statuses and the notice
    // ATTACHED label; inventory rows still clipped at
    // 77 chars (928 px list at line type 2), so a
    // 63-char name plus " (Calling Card)" (78) lost
    // its tail and a pending mark (88) the part the
    // wearer confirms. Group powers/script-question
    // pick passed over, Asset Blacklist waits on Joe.
    // No new state, no wire/trunk/SEAM. Row 0 x 48
    // y 48 pitch 28, LABEL 203,213,225, VALUE
    // 235,240,245. Helpers keep the section small:
    // the harness class is at its size limit.
    fun invRowEntry(name: String, assetType: Int) = InventoryEntry.Item(
        InventoryItem(invItemZebra, invRoot, name, assetType, 20, "", null),
    )
    fun invRowRender(
        entries: List<InventoryEntry>, rename: Boolean = false,
        delete: Boolean = false, w: Int = 1024, h: Int = 512,
    ) = renderInventoryPanelPixels(
        InventoryPanelState(
            entries = entries, hasInventory = true,
            pendingRenameId = if (rename) invItemZebra else null,
            pendingDeleteId = if (delete) invItemZebra else null,
        ),
        w, h,
    )
    val invLongRow = invRowEntry("V".repeat(63), 2)
    check("inventory draws a long row's pending-mark tail whole") {
        val pending = invRowRender(listOf(invLongRow), rename = true)
        !pending.contentEquals(invRowRender(listOf(invLongRow))) &&
            countPx(pending, 1024, 522, 58, 53, 7, 203, 213, 225) > 0 &&
            countPx(pending, 1024, 48, 55, 928, 3, 203, 213, 225) == 0 &&
            countPx(pending, 1024, 48, 65, 928, 4, 203, 213, 225) == 0
    }
    check("a stepped-down inventory row stays left-aligned inside the list") {
        val pending = invRowRender(listOf(invLongRow), rename = true)
        countPx(pending, 1024, 48, 58, 48, 7, 203, 213, 225) > 0 &&
            countPx(pending, 1024, 576, 58, 400, 7, 203, 213, 225) == 0
    }
    check("the short inventory row is unchanged at line type") {
        val pixels = invRowRender(listOf(invRowEntry("Box", 6)))
        countPx(pixels, 1024, 48, 55, 928, 14, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 203, 213, 225) > 0
    }
    check("a long folder row fits whole, still bright") {
        val entry = InventoryEntry.Folder(InventoryFolder(invCards, invRoot, "V".repeat(80), -1, 1))
        val pixels = invRowRender(listOf(entry))
        countPx(pixels, 1024, 528, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 235, 240, 245) == 0
    }
    check("a pending-delete mark draws whole on a long row") {
        val deleting = invRowRender(listOf(invLongRow), delete = true)
        val renaming = invRowRender(listOf(invLongRow), rename = true)
        !deleting.contentEquals(renaming) &&
            countPx(deleting, 1024, 522, 58, 53, 7, 203, 213, 225) > 0
    }
    check("a short row under a long row keeps line type") {
        val short = InventoryEntry.Item(
            InventoryItem(invItemApple, invRoot, "Box", 6, 20, "", null),
        )
        val pixels = invRowRender(listOf(invLongRow, short))
        countPx(pixels, 1024, 48, 58, 928, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 83, 928, 14, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 83, 928, 3, 203, 213, 225) > 0
    }
    check("a blank item name still reads as its type at line type") {
        val pixels = invRowRender(listOf(invRowEntry("", 2)))
        countPx(pixels, 1024, 48, 55, 928, 14, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 203, 213, 225) > 0
    }
    check("inventory row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int) = invRowRender(
            listOf(invRowEntry("V".repeat(n), 6)), w = 512, h = 256,
        )
        val long = half(100)
        long.size == 512 * 256 * 4 && long.contentEquals(half(90)) &&
            !long.contentEquals(half(60)) &&
            countPx(long, 512, 24, 27, 464, 7, 203, 213, 225) > 0
    }
    check("an 88-char inventory row fits whole at scale 1") {
        val text = "V".repeat(63) + " (Calling Card) (RENAME?)"
        text.length == 88 && centredTextScale(text, 928, 512, 2) == 1 &&
            centredTitleMaxChars(928, 1) >= text.length
    }
    check("a 77-char inventory row stays at line type, 78 steps down") {
        val fits = invRowEntry("V".repeat(62), 2).describe()
        val steps = invLongRow.describe()
        fits.length == 77 && steps.length == 78 &&
            centredTextScale(fits, 928, 512, 2) == 2 &&
            centredTextScale(steps, 928, 512, 2) == 1
    }
}
