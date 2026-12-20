package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.TransactionLedger
import app.linkpoint.quest.xr.TransactionLedgerEntry
import app.linkpoint.quest.xr.TransactionTotals
import app.linkpoint.quest.xr.ledgerRowText
import app.linkpoint.quest.xr.ledgerSummaryLine
import app.linkpoint.quest.xr.parseLedgerEntries
import app.linkpoint.quest.xr.serializeLedgerEntries
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 628 (M6 step 574)
 * lives in its own file, like sections
 * 332-627. UNVERIFIED-ON-DEVICE.
 *
 * Survey: shell Long negation / abs /
 * summation over stored money, the
 * Long-width remainder of step 572.
 * Unsafe: the stored ledger parser
 * round-trips past-Int amounts at Long
 * width, so two large settled entries
 * wrapped the earned/spent Long sum to
 * the opposite sign, negating a stored
 * Long.MIN_VALUE wrapped to itself
 * (spent read negative), abs() of it
 * stayed negative in the row text, and
 * net (earned - spent) wrapped the
 * same way. Totals are exact or
 * absent now (null, summary "-"), the
 * row magnitude is exact text. Safe,
 * left: wire amounts (Int, widened
 * exactly, step 572), balanceAfter
 * (display only), pay validation
 * (balance-bounded). Shell-owned only,
 * no SEAM entry.
 * Docs: docs/M6-LEDGER-TOTAL-OVERFLOW.md.
 */
internal fun ledgerTotalOverflowChecks(
    seed: File,
) {
    // --- 628. M6, ledger total overflow,
    // step 574
    // (docs/M6-LEDGER-TOTAL-OVERFLOW.md).
    val peer = UUID.fromString(
        "22222222-2222-2222-2222-222222222222",
    )
    fun entry(amount: Long, success: Boolean = true) =
        TransactionLedgerEntry(
            typeCode = 5001, incoming = amount >= 0,
            counterpartId = peer,
            counterpartIsGroup = false,
            signedAmount = amount, balanceAfter = 0,
            atEpochMs = 1000L, success = success,
            description = "",
        )
    check("ledger ordinary totals exact") {
        val ledger = TransactionLedger(
            listOf(entry(50), entry(-250)),
        )
        ledger.totals() == TransactionTotals(50L, 250L, 2) &&
            ledger.totals().net == -200L &&
            ledgerSummaryLine(ledger.totals()) ==
            "EARNED L\$ 50 - SPENT L\$ 250 - " +
            "2 TRANSACTIONS" &&
            ledgerRowText(entry(-250), "Pyn") ==
            "-L\$ 250 GIFT Pyn"
    }
    check("earned sum past Long reads absent") {
        val ledger = TransactionLedger(
            listOf(
                entry(Long.MAX_VALUE),
                entry(1L),
                entry(-5L),
            ),
        )
        ledger.totals().earned == null &&
            ledger.totals().spent == 5L &&
            ledger.totals().count == 3 &&
            ledger.totals().net == null &&
            ledgerSummaryLine(ledger.totals()) ==
            "EARNED L\$ - - SPENT L\$ 5 - " +
            "3 TRANSACTIONS"
    }
    check("spent sum past Long reads absent") {
        val ledger = TransactionLedger(
            listOf(
                entry(-Long.MAX_VALUE),
                entry(-1L),
                entry(5L),
            ),
        )
        ledger.totals().spent == null &&
            ledger.totals().earned == 5L &&
            ledger.totals().count == 3 &&
            ledger.totals().net == null &&
            ledgerSummaryLine(ledger.totals()) ==
            "EARNED L\$ 5 - SPENT L\$ - - " +
            "3 TRANSACTIONS"
    }
    check("Long.MIN_VALUE spent absent, row exact") {
        val ledger = TransactionLedger(
            listOf(entry(Long.MIN_VALUE)),
        )
        ledger.totals().spent == null &&
            ledger.totals().earned == 0L &&
            ledgerRowText(entry(Long.MIN_VALUE), "Pyn") ==
            "-L\$ 9223372036854775808 GIFT Pyn" &&
            ledgerRowText(entry(Long.MAX_VALUE), "Sen") ==
            "+L\$ 9223372036854775807 GIFT Sen"
    }
    check("Long.MAX_VALUE boundary exact, net refuses") {
        val maxOnly = TransactionLedger(
            listOf(entry(Long.MAX_VALUE)),
        )
        val maxAndSpent = TransactionLedger(
            listOf(entry(Long.MAX_VALUE), entry(-1L)),
        )
        maxOnly.totals().earned == Long.MAX_VALUE &&
            maxOnly.totals().net == Long.MAX_VALUE &&
            maxAndSpent.totals().earned == Long.MAX_VALUE &&
            maxAndSpent.totals().spent == 1L &&
            maxAndSpent.totals().net ==
            Long.MAX_VALUE - 1 &&
            // A totals value no ledger mints
            // still refuses a wrapped net.
            TransactionTotals(Long.MAX_VALUE, -1L, 1)
                .net == null
    }
    check("stored Long-width amounts refuse totals") {
        val stored = serializeLedgerEntries(
            listOf(
                entry(Long.MAX_VALUE),
                entry(Long.MAX_VALUE),
            ),
        )
        val back = parseLedgerEntries(stored)
        back.size == 2 &&
            TransactionLedger(back).totals().earned == null &&
            TransactionLedger(back).totals().count == 2
    }
    check("failed Long-width entries never reach totals") {
        val ledger = TransactionLedger(
            listOf(
                entry(Long.MAX_VALUE, success = false),
                entry(Long.MIN_VALUE, success = false),
                entry(7L),
            ),
        )
        ledger.totals() == TransactionTotals(7L, 0L, 1)
    }
    check("ledger total sources add exact or absent") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        val src = read(base + "VrTransactions.kt")
        "Math.addExact" in src &&
            "Math.subtractExact" in src &&
            "removePrefix(\"-\")" in src &&
            "val earned: Long?" in src
    }
}
