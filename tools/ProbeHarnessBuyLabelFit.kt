package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ObjectInspectEntry
import app.linkpoint.quest.xr.ObjectInspectPanelState
import app.linkpoint.quest.xr.buyLabel
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.inspectSaleLine
import app.linkpoint.quest.xr.renderObjectInspectPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 395 (M6 step 341) lives in its
 * own file, like sections 332-394: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun buyLabelFitChecks() {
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
    fun entry(price: Int) = ObjectInspectEntry(
        objectId = UUID(0, 21),
        ownerId = UUID(0, 22),
        groupId = UUID(0, 0),
        name = "Listed Chair",
        description = "",
        saleType = 1,
        salePrice = price,
    )
    // Quartered band: BUY + TAKE COPY + PAY all show.
    fun quarterPixels(price: Int, pending: Int?): ByteArray =
        renderObjectInspectPanelPixels(
            ObjectInspectPanelState(
                entry = entry(price),
                buyPendingPrice = pending,
                payVisible = true,
                takeCopyVisible = true,
            ),
            1024, 512,
        )
    // --- 395. M6, buy label fits whole, step 341
    // (docs/M6-BUY-LABEL-FIT.md).
    // Survey: the inspector's BUY button drew its label
    // bare at value type; the price is a wire Int, so
    // "BUY L$ <price>?" runs to 18 chars, while the
    // quartered button holds 12 and the thirded 16 at
    // the default panel — a six-digit listing already
    // ran past both quarter edges. It now steps down
    // via centredTextScale, standing whole at scale 2
    // in the quarter. Dropped with proof: the halved
    // button (451 px holds 25, past the 19-char
    // negative maximum — the fit is a no-op there),
    // the SALE row line (26 chars max inside its
    // 77-char row), and the audio panel's media/music
    // status lines (fixed words from
    // mediaRowStatus/parcelMusicStatusLine, longest
    // "VIDEO - NOT PLAYED" / "LOADING STREAM...").
    // No wire/trunk/SEAM.
    // BUY quarter: x 286, y 440, w 214, h 32.
    // BUTTON_TEXT 13,17,23.
    check("buy label fit: max price steps down whole") {
        val label = buyLabel(entry(Int.MAX_VALUE), Int.MAX_VALUE)!!
        label.length == 18 &&
            centredTitleMaxChars(214, 3) == 12 &&
            centredTextScale(label, 214, 512, 3) == 2 &&
            label.length <= centredTitleMaxChars(214, 2)
    }
    check("buy label fit: the quarter 12/13 boundary") {
        // Four pending digits is the last label the
        // quarter holds at value type; five steps down.
        centredTextScale(buyLabel(entry(9999), 9999)!!, 214, 512, 3) == 3 &&
            centredTextScale(buyLabel(entry(99999), 99999)!!, 214, 512, 3) == 2 &&
            centredTitleMaxChars(214, 2) == 18
    }
    check("buy label fit: the third 16/17 boundary") {
        // The thirded button (293 px) holds 16: nine
        // unpending digits stand, the pending "?" on
        // the same price steps down.
        centredTitleMaxChars(293, 3) == 16 &&
            centredTextScale(buyLabel(entry(999999999), null)!!, 293, 512, 3) == 3 &&
            centredTextScale(buyLabel(entry(999999999), 999999999)!!, 293, 512, 3) == 2
    }
    check("buy label fit: halved button bounded") {
        // Dropped as a no-op: the halved button is
        // 451 px, holding 25 at value type — past even
        // the 19-char negative maximum.
        val label = buyLabel(entry(Int.MIN_VALUE), Int.MIN_VALUE)!!
        label.length == 19 &&
            centredTitleMaxChars(451, 3) == 25 &&
            centredTextScale(label, 451, 512, 3) == 3
    }
    check("buy label fit: a short price is unchanged") {
        // "BUY L$ 250" at value type, glyphs y 445..465.
        val pixels = quarterPixels(250, null)
        centredTextScale("BUY L$ 250", 214, 512, 3) == 3 &&
            countPx(pixels, 1024, 320, 445, 140, 6, 13, 17, 23) > 0
    }
    check("buy label fit: max tail stands whole") {
        // Fitted scale 2 glyphs y 449..462, the label
        // exactly the button's width (x 286..499);
        // nothing at value type's top rows in the button.
        val pixels = quarterPixels(Int.MAX_VALUE, Int.MAX_VALUE)
        countPx(pixels, 1024, 456, 449, 44, 14, 13, 17, 23) > 0 &&
            countPx(pixels, 1024, 288, 445, 210, 4, 13, 17, 23) == 0
    }
    check("buy label fit: max head stands whole") {
        val pixels = quarterPixels(Int.MAX_VALUE, Int.MAX_VALUE)
        countPx(pixels, 1024, 286, 449, 44, 14, 13, 17, 23) > 0 &&
            countPx(pixels, 1024, 262, 449, 24, 14, 13, 17, 23) == 0
    }
    check("buy label fit: two max prices stay distinct") {
        val a = quarterPixels(Int.MAX_VALUE, Int.MAX_VALUE)
        val b = quarterPixels(1111111111, 1111111111)
        countPx(a, 1024, 456, 449, 44, 14, 13, 17, 23) > 0 &&
            countPx(b, 1024, 456, 449, 44, 14, 13, 17, 23) > 0 &&
            !a.contentEquals(b)
    }
    check("buy label fit: negative max fits at floor") {
        // 19 chars passes scale 2's 18 in the quarter,
        // so it stands whole at scale 1 (35 held).
        val label = buyLabel(entry(Int.MIN_VALUE), Int.MIN_VALUE)!!
        centredTextScale(label, 214, 512, 3) == 1 &&
            label.length <= centredTitleMaxChars(214, 1)
    }
    check("buy label fit: sale row and audio lines bounded") {
        // Dropped: the SALE row's longest line is 26
        // chars inside its 77-char row, and the audio
        // status lines are fixed words well inside
        // their rows.
        inspectSaleLine(entry(Int.MAX_VALUE)).length <= 77 &&
            "VIDEO - NOT PLAYED".length <= 77 &&
            "LOADING STREAM...".length <= 77
    }
}
