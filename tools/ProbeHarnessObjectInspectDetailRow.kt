package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ObjectInspectEntry
import app.linkpoint.quest.xr.ObjectInspectPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderObjectInspectPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 382 (M6 step 328) lives in its
 * own file, like sections 332-381: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun objectInspectDetailRowFitChecks() {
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
    // --- 382. M6, object-inspector detail lines fit
    // whole, step 328
    // (docs/M6-OBJECT-INSPECT-DETAIL-ROW-FIT.md).
    // Survey: step 327 named the inspector's NAME /
    // OWNER / GROUP lines next; they still clipped at
    // 77 chars, losing a long grid-supplied name's
    // tail on the detail the wearer opened to read.
    // PERMS / SALE / EVERYONE / NEXT OWNER / GROUP
    // PERMS / BASE PERMS are short fixed lines, and
    // the DESCRIPTION already wraps whole. Group
    // powers / script-question pick passed over, Asset
    // Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM. Detail x 48, NAME row y 52,
    // OWNER 164, GROUP 192, type 2 glyphs at row+7,
    // stepped down at row+10 glyphs 7 tall, pitch 28.
    // VALUE 235,240,245.
    fun renderInspect(
        name: String = "Chair",
        ownerName: String = "Pyn",
        groupName: String = "Builders",
        w: Int = 1024, h: Int = 512,
    ) = renderObjectInspectPanelPixels(
        ObjectInspectPanelState(
            entry = ObjectInspectEntry(
                UUID(0, 1), UUID(0, 2), UUID(0, 3),
                name, "",
            ),
            ownerName = ownerName,
            groupName = groupName,
        ), w, h,
    )
    check("inspector draws a long NAME tail whole at the stepped-down scale") {
        val pixels = renderInspect(name = "A".repeat(94))
        countPx(pixels, 1024, 600, 62, 45, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 100, 59, 400, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 100, 69, 400, 3, 235, 240, 245) == 0
    }
    check("a stepped-down inspector NAME stays inside the rows' area") {
        val pixels = renderInspect(name = "A".repeat(94))
        countPx(pixels, 1024, 48, 62, 40, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 660, 62, 310, 7, 235, 240, 245) == 0
    }
    check("inspector draws a long OWNER tail whole at the stepped-down scale") {
        val pixels = renderInspect(ownerName = "A".repeat(93))
        countPx(pixels, 1024, 600, 174, 45, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 100, 171, 400, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 100, 181, 400, 3, 235, 240, 245) == 0
    }
    check("inspector draws a long GROUP tail whole at the stepped-down scale") {
        val pixels = renderInspect(groupName = "A".repeat(93))
        // GROUP row y 214 since step 357's re-pitch.
        countPx(pixels, 1024, 600, 224, 45, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 100, 221, 400, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 100, 231, 400, 3, 235, 240, 245) == 0
    }
    check("the short inspector NAME / OWNER / GROUP are unchanged at line type") {
        val pixels = renderInspect()
        countPx(pixels, 1024, 48, 59, 120, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 171, 120, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 221, 160, 3, 235, 240, 245) > 0
    }
    check("a real long inspector NAME line fits whole at scale 1") {
        val line = "NAME: " + "A".repeat(94)
        val pixels = renderInspect(name = "A".repeat(94))
        line.length == 100 &&
            centredTextScale(line, 927, 512, 2) == 1 &&
            countPx(pixels, 1024, 600, 62, 45, 7, 235, 240, 245) > 0
    }
    check("real long inspector OWNER / GROUP lines fit whole at scale 1") {
        val ownerLine = "OWNER: " + "A".repeat(93)
        val groupLine = "GROUP: " + "A".repeat(93)
        ownerLine.length == 100 && groupLine.length == 100 &&
            centredTextScale(ownerLine, 927, 512, 2) == 1 &&
            centredTextScale(groupLine, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= 100
    }
    check("the fixed inspector lines below GROUP keep line type") {
        val pixels = renderInspect(name = "A".repeat(94))
        // PERMS row y 239, SALE row y 264 since step
        // 357: glyphs at row+7, 14 tall, even while
        // NAME steps down.
        countPx(pixels, 1024, 48, 246, 120, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 271, 160, 3, 235, 240, 245) > 0
    }
    check("inspector detail lines clip only at the scale-1 floor at the half panel") {
        fun halfName(n: Int): ByteArray = renderInspect(
            name = "A".repeat(n), w = 512, h = 256,
        )
        fun halfOwner(n: Int): ByteArray = renderInspect(
            ownerName = "A".repeat(n), w = 512, h = 256,
        )
        val clippedName = halfName(140)
        val clippedOwner = halfOwner(140)
        clippedName.size == 512 * 256 * 4 &&
            clippedName.contentEquals(halfName(120)) &&
            !clippedName.contentEquals(halfName(10)) &&
            clippedOwner.contentEquals(halfOwner(120)) &&
            !clippedOwner.contentEquals(halfOwner(10)) &&
            countPx(clippedName, 512, 24, 29, 400, 7, 235, 240, 245) > 0
    }
    check("100-char inspector lines fit whole at scale 1, boundaries stay then step") {
        val text = "A".repeat(100)
        centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length &&
            centredTextScale("V".repeat(77), 927, 512, 2) == 2 &&
            centredTextScale("V".repeat(78), 927, 512, 2) == 1 &&
            renderInspect().size == 1024 * 512 * 4
    }
}
