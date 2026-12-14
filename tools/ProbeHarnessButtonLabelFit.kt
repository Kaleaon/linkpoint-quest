package app.linkpoint.quest.tools

import app.linkpoint.core.model.ObjectPayPrice
import app.linkpoint.quest.xr.PAY_AMOUNT_MAX_LENGTH
import app.linkpoint.quest.xr.ObjectPayPanelState
import app.linkpoint.quest.xr.ScriptDialogEntry
import app.linkpoint.quest.xr.ScriptDialogPanelLayout
import app.linkpoint.quest.xr.ScriptDialogPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderObjectPayPanelPixels
import app.linkpoint.quest.xr.renderScriptDialogPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 393 (M6 step 339) lives in its
 * own file, like sections 332-392: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun buttonLabelFitChecks() {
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
    fun dialogPixels(label: String): ByteArray =
        renderScriptDialogPanelPixels(
            ScriptDialogPanelState(
                entry = ScriptDialogEntry(
                    objectId = UUID(0, 9),
                    objectName = "Vendor",
                    ownerName = "",
                    message = "Pick one",
                    channel = 1,
                    buttons = listOf(label),
                    seq = 1,
                ),
            ),
            1024, 512,
        )
    // --- 393. M6, button labels fit whole, step 339
    // (docs/M6-BUTTON-LABEL-FIT.md).
    // Survey: the script-dialog button grid clipped
    // each grid label to its cell's 25-char prefix at
    // line type — llDialog caps its own labels at 24
    // bytes, but the wire label is a Variable 1 string
    // the queue never truncates, so a longer label lost
    // its tail and two buttons sharing the prefix read
    // identical. The object-pay preset buttons drew
    // bare at value type, where a positive-Int amount
    // ("L$ " + ten digits, 13 chars) ran past the
    // 12-char cell. Both now step down via
    // centredTextScale, clipping only at the scale-1
    // floor (dialog) / standing whole (preset).
    // Dropped with proof: the object-pay CUSTOM label
    // (draft capped at PAY_AMOUNT_MAX_LENGTH = 9, so
    // 20 chars inside the 51-char row) and SEND label
    // ("PAY L$ " + Int, 17 chars, full-width row);
    // fixed band/footer labels. No wire/trunk/SEAM.
    // Button cell 0: x 48, y 232, w 301, h 48.
    // BUTTON_TEXT 13,17,23.
    check("button label fit: dialog tail stands whole") {
        // 40 chars: scale 1, glyphs y 252..258, tail
        // reaching x ~318; nothing at line type's rows.
        val pixels = dialogPixels("A".repeat(39) + "Z")
        centredTextScale("A".repeat(40), 301, 512, 2) == 1 &&
            countPx(pixels, 1024, 300, 252, 40, 7, 13, 17, 23) > 0 &&
            countPx(pixels, 1024, 60, 240, 280, 11, 13, 17, 23) == 0
    }
    check("button label fit: a short dialog label is unchanged") {
        // "YES" at line type, glyphs y 239..252.
        val pixels = dialogPixels("YES")
        centredTextScale("YES", 301, 512, 2) == 2 &&
            countPx(pixels, 1024, 160, 246, 80, 7, 13, 17, 23) > 0
    }
    check("button label fit: llDialog-sized label unchanged") {
        // llDialog's own 24-byte cap stays at line type.
        centredTextScale("A".repeat(24), 301, 512, 2) == 2 &&
            centredTitleMaxChars(301, 2) == 25
    }
    check("button label fit: the 25/26 dialog boundary") {
        centredTextScale("A".repeat(25), 301, 512, 2) == 2 &&
            centredTextScale("A".repeat(26), 301, 512, 2) == 1 &&
            centredTitleMaxChars(301, 1) == 50
    }
    check("button label fit: dialog floor clips only past 50") {
        centredTextScale("A".repeat(50), 301, 512, 2) == 1 &&
            centredTextScale("A".repeat(255), 301, 512, 2) == 1 &&
            "A".repeat(255).take(centredTitleMaxChars(301, 1)).length == 50
    }
    check("button label fit: two long labels stay distinct") {
        // Same 25-char prefix, different tails: both
        // tails now draw (scale 1, x past the prefix).
        val a = dialogPixels("A".repeat(25) + "LEFT")
        val b = dialogPixels("A".repeat(25) + "RIGHT")
        countPx(a, 1024, 240, 252, 90, 7, 13, 17, 23) > 0 &&
            countPx(b, 1024, 240, 252, 90, 7, 13, 17, 23) > 0 &&
            !a.contentEquals(b)
    }
    check("button label fit: preset max amount steps down") {
        // "L$ 2147483647", 13 chars, cell w 214: value
        // type holds 12, scale 2 holds 18.
        val label = "L$ ${Int.MAX_VALUE}"
        label.length == 13 &&
            centredTitleMaxChars(214, 3) == 12 &&
            centredTextScale(label, 214, 512, 3) == 2 &&
            label.length <= centredTitleMaxChars(214, 2)
    }
    check("button label fit: a short preset is unchanged") {
        centredTextScale("L$ 100", 214, 512, 3) == 3 &&
            centredTextScale("L$ 999999999", 214, 512, 3) == 3 &&
            centredTextScale("L$ 9999999999", 214, 512, 3) == 2
    }
    check("button label fit: preset tail stands whole") {
        // Preset cell 0: x 48, y 116, w 214, h 32;
        // fitted scale 2 glyphs y 125..138, tail x
        // past 200; nothing at value type's top rows.
        val pixels = renderObjectPayPanelPixels(
            ObjectPayPanelState(
                payPrice = ObjectPayPrice(
                    UUID(0, 7), 50, listOf(Int.MAX_VALUE),
                ),
                objectName = "Vendor",
            ),
            1024, 512,
        )
        countPx(pixels, 1024, 200, 125, 50, 14, 13, 17, 23) > 0 &&
            countPx(pixels, 1024, 60, 118, 190, 6, 13, 17, 23) == 0
    }
    check("button label fit: custom and send labels bounded") {
        // Dropped: CUSTOM draft caps at 9 (20-char label
        // in the 928px row, 51 at value type); SEND is
        // "PAY L$ " + Int (17) on the full-width band.
        PAY_AMOUNT_MAX_LENGTH == 9 &&
            ("CUSTOM: L$ " + "9".repeat(PAY_AMOUNT_MAX_LENGTH)).length == 20 &&
            20 <= centredTitleMaxChars(928, 3) &&
            "PAY L$ ${Int.MAX_VALUE}".length == 17 &&
            17 <= centredTitleMaxChars(928, 3) &&
            ScriptDialogPanelLayout.buttonRect(0) != null
    }
}
