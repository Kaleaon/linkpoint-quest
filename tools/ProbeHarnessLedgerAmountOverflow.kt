package app.linkpoint.quest.tools

import app.linkpoint.core.net.Incoming
import app.linkpoint.quest.xr.TransactionLedger
import app.linkpoint.quest.xr.TransactionLedgerEntry
import app.linkpoint.quest.xr.TransactionTotals
import app.linkpoint.quest.xr.ledgerEntryFor
import app.linkpoint.quest.xr.ledgerRowText
import app.linkpoint.quest.xr.ledgerSummaryLine
import app.linkpoint.quest.xr.parseLedgerEntries
import app.linkpoint.quest.xr.serializeLedgerEntries
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 626 (M6 step 572)
 * lives in its own file, like sections
 * 332-625. UNVERIFIED-ON-DEVICE.
 *
 * Survey: shell Int negation / abs /
 * summation over wire money. Unsafe:
 * the Transactions ledger — an outgoing
 * wire amount of Int.MIN_VALUE negated
 * to itself, so the entry read as a
 * huge gain; abs(Int.MIN_VALUE) stayed
 * negative in the row text; and the
 * earned/spent totals (and net) summed
 * in Int, so two large settled entries
 * wrapped the summary negative. The
 * signed amount and totals are Long
 * now — exact for every wire amount
 * and every reachable sum. Safe, left:
 * balanceAfter (wire Int, displayed
 * only), pay validation (bounded by
 * the balance), sit tenths (step 571).
 * Shell-owned only, no SEAM entry.
 * Docs: docs/M6-LEDGER-AMOUNT-OVERFLOW.md.
 */
internal fun ledgerAmountOverflowChecks(
    seed: File,
) {
    // --- 626. M6, ledger amount overflow,
    // step 572 (docs/M6-LEDGER-AMOUNT-OVERFLOW.md).
    val self = UUID.fromString(
        "11111111-1111-1111-1111-111111111111",
    )
    val peer = UUID.fromString(
        "22222222-2222-2222-2222-222222222222",
    )
    fun reply(
        source: UUID,
        dest: UUID,
        amount: Int,
        success: Boolean = true,
    ) = Incoming.MoneyBalance(
        balance = 0, success = success,
        description = "", transactionType = 5001,
        sourceId = source, destId = dest,
        amount = amount,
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
    check("ledger ordinary amounts exact") {
        ledgerEntryFor(reply(peer, self, 50), self, 1L)
            ?.signedAmount == 50L &&
            ledgerEntryFor(reply(self, peer, 50), self, 1L)
                ?.signedAmount == -50L &&
            ledgerRowText(entry(50), "Sen") ==
            "+L\$ 50 GIFT Sen" &&
            ledgerRowText(entry(-250), "Pyn") ==
            "-L\$ 250 GIFT Pyn"
    }
    check("outgoing Int.MIN_VALUE negates exactly") {
        val e = ledgerEntryFor(
            reply(self, peer, Int.MIN_VALUE), self, 1L,
        )
        e?.signedAmount == 2147483648L &&
            e.incoming == false
    }
    check("incoming Int.MIN_VALUE row abs exact") {
        val e = ledgerEntryFor(
            reply(peer, self, Int.MIN_VALUE), self, 1L,
        )
        e?.signedAmount == -2147483648L &&
            ledgerRowText(e, "Sen") ==
            "-L\$ 2147483648 GIFT Sen" &&
            ledgerRowText(entry(2147483648L), "Sen") ==
            "+L\$ 2147483648 GIFT Sen"
    }
    check("earned total past Int range exact") {
        val ledger = TransactionLedger(
            listOf(
                entry(2_000_000_000L),
                entry(2_000_000_000L),
            ),
        )
        ledger.totals() == TransactionTotals(
            earned = 4_000_000_000L, spent = 0L, count = 2,
        ) && ledger.totals().net == 4_000_000_000L &&
            ledgerSummaryLine(ledger.totals()) ==
            "EARNED L\$ 4000000000 - SPENT L\$ 0 - " +
            "2 TRANSACTIONS"
    }
    check("spent total and net past Int range exact") {
        val ledger = TransactionLedger(
            listOf(
                entry(-2_000_000_000L),
                entry(-2_000_000_000L),
                entry(1L),
            ),
        )
        ledger.totals().spent == 4_000_000_000L &&
            ledger.totals().net == -3_999_999_999L &&
            ledger.totals(false).count == 2
    }
    check("failed huge entries never reach totals") {
        val ledger = TransactionLedger(
            listOf(
                entry(2_000_000_000L, success = false),
                entry(-2_000_000_000L, success = false),
                entry(7L),
            ),
        )
        ledger.totals() == TransactionTotals(7L, 0L, 1)
    }
    check("stored ledger round-trips past-Int amount") {
        val stored = serializeLedgerEntries(
            listOf(entry(2147483648L), entry(-2147483648L)),
        )
        val back = parseLedgerEntries(stored)
        back.size == 2 &&
            back.map { it.signedAmount }.toSet() ==
            setOf(2147483648L, -2147483648L) &&
            // A pre-572 stored Int amount still parses.
            parseLedgerEntries(
                stored.replace("2147483648", "50"),
            ).size == 2
    }
    check("ledger amount sources widen before negating") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        "-reply.amount.toLong()" in
            read(base + "VrTransactions.kt") &&
            "val signedAmount: Long" in
            read(base + "VrTransactions.kt") &&
            "parseStoredLongOrNull(fields[2])" in
            read(base + "VrLedgerExternal.kt")
    }
}
