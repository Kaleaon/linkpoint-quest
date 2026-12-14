package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ChatPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.chatScrollbackLabel
import app.linkpoint.quest.xr.renderChatPanelPixels
import app.linkpoint.quest.xr.savedAccountsTitle

/**
 * ProbeHarness section 396 (M6 step 342) lives in its
 * own file, like sections 332-395: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun scrollbackLabelFitChecks() {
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
    fun labelPixels(page: Int, pageCount: Int, matched: Int): ByteArray =
        renderChatPanelPixels(
            ChatPanelState(
                page = page,
                pageCount = pageCount,
                showScrollback = true,
                showLogFilter = true,
                filterQuery = "x",
                matchedCount = matched,
                totalCount = 50,
            ),
            1024, 512,
        )
    // --- 396. M6, scrollback label fits whole, step
    // 342 (docs/M6-SCROLLBACK-LABEL-FIT.md).
    // Survey: the conversation views' scrollback page
    // label drew bare at line type centred in the
    // band right of FILTER — 216 px at the default
    // panel, holding 18 chars — while the page count
    // runs over wrapped rows (step 260) of
    // grid-supplied lines the shell never caps, so
    // "(50/50) PAGE 100/100" (20 chars) ran under
    // FILTER and NEXT, drawTextCentred clipping
    // nothing. It now steps down via
    // centredTextScale, standing whole at scale 1.
    // Dropped with proof: the no-FILTER band (448 px
    // holds 37, past the Int-maximum PAGE label's
    // 26 — the fit is a no-op there), the
    // saved-accounts title (cap 5, longest 20 inside
    // the 42-char title row), and the teleport
    // LURES / REQUESTS / HISTORY badges (99+-capped,
    // longest 14 in a half holding 25) with the
    // group-invite FEE line (18 max inside its
    // 77-char row). No wire/trunk/SEAM.
    // Label band: x 512..728, row y 272..300.
    // LABEL_TEXT 203,213,225.
    check("scrollback label fit: 100 pages steps down whole") {
        val label = chatScrollbackLabel(99, 100, "x", 50, 50)
        label == "(50/50) PAGE 100/100" &&
            centredTitleMaxChars(216, 2) == 18 &&
            centredTextScale(label, 216, 512, 2) == 1 &&
            label.length <= centredTitleMaxChars(216, 1)
    }
    check("scrollback label fit: the 18/19 boundary") {
        // 99 pages is the last label the band holds at
        // line type; a 19-char label steps down.
        centredTextScale(chatScrollbackLabel(98, 99, "x", 50, 50), 216, 512, 2) == 2 &&
            chatScrollbackLabel(99, 100, "x", 5, 50).length == 19 &&
            centredTextScale(chatScrollbackLabel(99, 100, "x", 5, 50), 216, 512, 2) == 1 &&
            centredTitleMaxChars(216, 1) == 36
    }
    check("scrollback label fit: a short label is unchanged") {
        // "(50/50) PAGE 1/2" at line type, glyphs
        // y 279..292 centred on x 620.
        val pixels = labelPixels(0, 2, 50)
        centredTextScale("(50/50) PAGE 1/2", 216, 512, 2) == 2 &&
            countPx(pixels, 1024, 560, 279, 120, 6, 203, 213, 225) > 0
    }
    check("scrollback label fit: long tail stands whole") {
        // Fitted scale 1 glyphs y 282..288, the label
        // x 561..679; nothing at line type's top rows
        // in the band.
        val pixels = labelPixels(99, 100, 50)
        countPx(pixels, 1024, 640, 282, 40, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 512, 279, 216, 3, 203, 213, 225) == 0
    }
    check("scrollback label fit: long head stands whole") {
        val pixels = labelPixels(99, 100, 50)
        countPx(pixels, 1024, 561, 282, 40, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 512, 282, 49, 7, 203, 213, 225) == 0
    }
    check("scrollback label fit: two long labels stay distinct") {
        val a = labelPixels(99, 100, 50)
        val b = labelPixels(110, 111, 50)
        countPx(a, 1024, 640, 282, 40, 7, 203, 213, 225) > 0 &&
            countPx(b, 1024, 640, 282, 40, 7, 203, 213, 225) > 0 &&
            !a.contentEquals(b)
    }
    check("scrollback label fit: filtered maximum fits at floor") {
        // Counts cap at the 50-line log; even an
        // Int-maximum page count stands whole at
        // scale 1 (34 of 36 held).
        val label = chatScrollbackLabel(Int.MAX_VALUE - 1, Int.MAX_VALUE, "x", 50, 50)
        label.length == 34 &&
            centredTextScale(label, 216, 512, 2) == 1 &&
            label.length <= centredTitleMaxChars(216, 1)
    }
    check("scrollback label fit: no-filter band bounded") {
        // Dropped as a no-op: without FILTER the span
        // is 448 px holding 37 at line type — past
        // even the Int-maximum "PAGE" label's 26.
        val label = chatScrollbackLabel(Int.MAX_VALUE - 1, Int.MAX_VALUE)
        label.length == 26 &&
            centredTitleMaxChars(448, 2) == 37 &&
            centredTextScale(label, 448, 512, 2) == 2
    }
    check("scrollback label fit: saved-accounts title bounded") {
        // Dropped: the list caps at 5, so the longest
        // title is 20 chars inside the 42-char row.
        savedAccountsTitle(5, 5, "x").length == 20 &&
            savedAccountsTitle(5, 5, "x").length <= 42
    }
    check("scrollback label fit: teleport badges and fee bounded") {
        // Dropped: the badges cap at 99+ (longest
        // "REQUESTS (99+)", 14, in a 448 px half
        // holding 25 at value type) and the invite
        // FEE line tops out at 18 inside its 77-char
        // row.
        "REQUESTS (99+)".length <= centredTitleMaxChars(448, 3) &&
            "HISTORY (99+)".length <= centredTitleMaxChars(928, 3) &&
            "FEE: L$ ${Int.MAX_VALUE}".length <= 77
    }
}
