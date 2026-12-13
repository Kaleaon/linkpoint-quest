package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.TransactionTotals
import app.linkpoint.quest.xr.TransactionsPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.ledgerSummaryLine
import app.linkpoint.quest.xr.renderTransactionsPanelPixels
import app.linkpoint.quest.xr.transactionsFilterStatus

/**
 * ProbeHarness section 375 (M6 step 321) lives in its
 * own file, like sections 332-374: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun transactionsSummaryStatusRowFitChecks() {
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
    // --- 375. M6, transactions summary / status lines
    // fit whole, step 321
    // (docs/M6-TRANSACTIONS-SUMMARY-STATUS-ROW-FIT.md).
    // Survey: step 320 fitted the area-search /
    // objects header lines; the people / group search
    // statuses were checked and passed over (short
    // fixed strings only), while the transactions
    // summary band beside FILTER still clipped at 52
    // chars (624 px band at line type 2) once the
    // earned / spent / count digits add up, and its
    // status line still clipped at 85 chars, losing
    // a long filter query's counts tail. Group
    // powers / script-question pick passed over,
    // Asset Blacklist waits on Joe.
    // No new state, no wire/trunk/SEAM. Summary band
    // x 352 y 340 w 624 h 44, centre x 664, type 2
    // glyphs y 355 tall 14, stepped down y 358
    // glyphs 7 tall. Status row y 478 type 2,
    // stepped down y 481 glyphs 7 tall, centre x 512.
    // LABEL / STATUS 203,213,225.
    fun render(
        summary: String = "",
        status: String = "",
        w: Int = 1024, h: Int = 512,
    ) = renderTransactionsPanelPixels(
        TransactionsPanelState(summary = summary, status = status), w, h,
    )
    check("transactions draw a long summary tail whole at the stepped-down scale") {
        val pixels = render(summary = "A".repeat(80))
        countPx(pixels, 1024, 850, 358, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 360, 352, 600, 5, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 360, 366, 600, 5, 203, 213, 225) == 0
    }
    check("a stepped-down transactions summary stays centred inside the band") {
        val pixels = render(summary = "A".repeat(80))
        countPx(pixels, 1024, 430, 358, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 352, 358, 60, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 916, 358, 60, 7, 203, 213, 225) == 0
    }
    check("the short transactions summary is unchanged at line type") {
        val pixels = render(summary = "EARNED L\$ 1200 - SPENT L\$ 350 - 3 TRANSACTIONS")
        countPx(pixels, 1024, 560, 355, 200, 3, 203, 213, 225) > 0
    }
    check("a real large-amount transactions summary fits whole") {
        val summary = ledgerSummaryLine(TransactionTotals(1234567, 765432, 123))
        val pixels = render(summary = summary)
        summary.length > 52 &&
            centredTextScale(summary, 624, 512, 2) == 1 &&
            countPx(pixels, 1024, 780, 358, 40, 7, 203, 213, 225) > 0
    }
    check("transactions draw a long status tail whole at the stepped-down scale") {
        val pixels = render(status = "A".repeat(100))
        countPx(pixels, 1024, 760, 481, 45, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 300, 478, 400, 2, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 300, 489, 400, 3, 203, 213, 225) == 0
    }
    check("a stepped-down transactions status stays centred inside the panel") {
        val pixels = render(status = "A".repeat(100))
        countPx(pixels, 1024, 220, 481, 40, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 10, 481, 180, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 830, 481, 180, 7, 203, 213, 225) == 0
    }
    check("the short transactions status is unchanged at status type") {
        val pixels = render(status = "TYPE NAME OR KIND")
        countPx(pixels, 1024, 470, 478, 80, 3, 203, 213, 225) > 0
    }
    check("a real long-query transactions filter status fits whole") {
        val status = transactionsFilterStatus("A".repeat(63), 1234, 5678)
        val pixels = render(status = status)
        status.length > 85 &&
            centredTextScale(status.uppercase(), 1024, 512, 2) == 1 &&
            countPx(pixels, 1024, 720, 481, 45, 7, 203, 213, 225) > 0
    }
    check("transactions summary / status clip only at the scale-1 floor at the half panel") {
        fun halfSummary(n: Int): ByteArray = render(
            summary = "A".repeat(n), w = 512, h = 256,
        )
        fun halfStatus(n: Int): ByteArray = render(
            status = "A".repeat(n), w = 512, h = 256,
        )
        val clippedSummary = halfSummary(80)
        val clippedStatus = halfStatus(120)
        clippedSummary.size == 512 * 256 * 4 &&
            clippedSummary.contentEquals(halfSummary(60)) &&
            !clippedSummary.contentEquals(halfSummary(10)) &&
            clippedStatus.contentEquals(halfStatus(100)) &&
            !clippedStatus.contentEquals(halfStatus(10)) &&
            countPx(clippedSummary, 512, 180, 175, 300, 7, 203, 213, 225) > 0 &&
            countPx(clippedStatus, 512, 60, 240, 390, 7, 203, 213, 225) > 0
    }
    check("100-char transactions lines fit whole at scale 1, boundaries stay then step") {
        val text = "A".repeat(100)
        centredTextScale(text, 624, 512, 2) == 1 &&
            centredTitleMaxChars(624, 1) >= text.length &&
            centredTextScale("V".repeat(52), 624, 512, 2) == 2 &&
            centredTextScale("V".repeat(53), 624, 512, 2) == 1 &&
            centredTextScale(text, 1024, 512, 2) == 1 &&
            centredTitleMaxChars(1024, 1) >= text.length &&
            centredTextScale("V".repeat(85), 1024, 512, 2) == 2 &&
            centredTextScale("V".repeat(86), 1024, 512, 2) == 1 &&
            render().size == 1024 * 512 * 4
    }
}
