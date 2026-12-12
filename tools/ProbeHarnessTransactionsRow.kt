package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.LedgerRow
import app.linkpoint.quest.xr.TransactionsPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderTransactionsPanelPixels

/**
 * ProbeHarness section 334 (M6 step 280) lives in its
 * own file, like sections 332-333: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun transactionsRowFitChecks() {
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
    // --- 334. M6, transactions row fits whole, step
    // 280 (docs/M6-TRANSACTIONS-ROW-FIT.md). Survey:
    // steps 263-279 fitted titles, statuses, the
    // notice ATTACHED label and the inventory /
    // friend rows; transactions rows still clipped
    // at 77 chars (928 px list at line type 2),
    // while even a modest refused row — "+L$ 50
    // GIFT " (12) + a 20-char name + " - " + a
    // 40-char memo + " FAILED" — runs to 82, so
    // the FAILED mark clipped off the end. Group
    // powers / script-question pick passed over,
    // Asset Blacklist waits on Joe. No new state,
    // no wire/trunk/SEAM. Row 0 x 48 y 48 pitch 28,
    // LABEL 203,213,225, VALUE 235,240,245.
    fun txRender(
        rows: List<LedgerRow>, w: Int = 1024, h: Int = 512,
    ) = renderTransactionsPanelPixels(
        TransactionsPanelState(rows = rows), w, h,
    )
    val longRefused = "+L\$ 50 GIFT " + "N".repeat(20) +
        " - " + "D".repeat(40) + " FAILED"
    check("transactions draw a long refused row's FAILED tail whole") {
        val pixels = txRender(listOf(LedgerRow(longRefused, failed = true)))
        longRefused.length == 82 &&
            countPx(pixels, 1024, 498, 58, 42, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 48, 65, 928, 4, 203, 213, 225) == 0
    }
    check("a stepped-down transactions row stays left-aligned inside the list") {
        val pixels = txRender(listOf(LedgerRow(longRefused, failed = true)))
        countPx(pixels, 1024, 48, 58, 48, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 700, 58, 276, 7, 203, 213, 225) == 0
    }
    check("the short transactions row is unchanged at line type") {
        val pixels = txRender(listOf(LedgerRow("+L\$ 50 GIFT Box", failed = false)))
        countPx(pixels, 1024, 48, 55, 928, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 235, 240, 245) > 0
    }
    check("a long settled transactions row fits whole, still bright") {
        val text = "+L\$ 50 GIFT " + "N".repeat(20) + " - " + "D".repeat(50)
        val pixels = txRender(listOf(LedgerRow(text, failed = false)))
        text.length == 85 &&
            countPx(pixels, 1024, 516, 58, 42, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 516, 58, 42, 7, 203, 213, 225) == 0
    }
    check("the FAILED mark draws whole, not as its settled twin") {
        val refused = txRender(listOf(LedgerRow(longRefused, failed = true)))
        val without = txRender(
            listOf(LedgerRow(longRefused.removeSuffix(" FAILED"), failed = true)),
        )
        !refused.contentEquals(without) &&
            countPx(refused, 1024, 498, 58, 42, 7, 203, 213, 225) > 0
    }
    check("a short transactions row under a long row keeps line type") {
        val pixels = txRender(
            listOf(
                LedgerRow(longRefused, failed = true),
                LedgerRow("+L\$ 50 GIFT Box", failed = false),
            ),
        )
        countPx(pixels, 1024, 48, 58, 928, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 83, 928, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 928, 3, 235, 240, 245) > 0
    }
    check("a long memo's tail still fits on a transactions row") {
        val text = "+L\$ 5 GIFT Box - " + "D".repeat(80)
        val pixels = txRender(listOf(LedgerRow(text, failed = false)))
        text.length == 97 &&
            countPx(pixels, 1024, 588, 58, 30, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 235, 240, 245) == 0
    }
    check("transactions row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int) = txRender(
            listOf(LedgerRow("V".repeat(n), failed = false)), w = 512, h = 256,
        )
        val long = half(100)
        long.size == 512 * 256 * 4 && long.contentEquals(half(90)) &&
            !long.contentEquals(half(40)) &&
            countPx(long, 512, 24, 27, 464, 7, 235, 240, 245) > 0
    }
    check("a 124-char transactions row fits whole at scale 1") {
        val text = "-L\$ 1000000 PAYMENT " + "N".repeat(31) +
            " - " + "D".repeat(63) + " FAILED"
        text.length == 124 && centredTextScale(text, 928, 512, 2) == 1 &&
            centredTitleMaxChars(928, 1) >= text.length
    }
    check("a 77-char transactions row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 928, 512, 2) == 2 &&
            centredTextScale(steps, 928, 512, 2) == 1
    }
}
