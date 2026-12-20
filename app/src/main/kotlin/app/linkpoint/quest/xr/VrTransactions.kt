package app.linkpoint.quest.xr

import app.linkpoint.core.net.Incoming
import java.util.UUID
import kotlin.math.max

/**
 * M6 parity, step 147 — the Transactions ledger from VR
 * (docs/M6-TRANSACTIONS.md).
 *
 * Pure Kotlin, no Android imports: the pay steps (49, 145,
 * 146) surface the latest money notice on the flat status
 * line — "L$ 50 FROM Pyn", "PAID L$ 50 TO Pyn", "L$ 50
 * FROM THE GRID" — but the wearer had no way to see what
 * moved before that, and the grid keeps no history a
 * viewer can ask for (design §14 U-21: the viewer
 * protocol serves no grid history on any grid — no
 * message, no cap — and full history lives only on the
 * account website, behind a web login the viewer never
 * performs). This step closes the gap with the base's own
 * answer: the session ledger (`TransactionHistoryStore`,
 * design §14 U-21 — Firestorm's session money tracker
 * as a proper ledger) rebuilt for the shell — every
 * transaction this session's MoneyBalanceReply
 * confirmations report, recorded from our side of the
 * books (direction, signed amount, counterpart, settling
 * balance, observation time) behind the query / totals
 * surfaces the Transactions screen maps onto.
 *
 * Coverage, stated plainly (the base's rule, not a
 * backlog item): the ledger holds what this session has
 * observed since login — payments we made or received
 * and every other balance-affecting transaction the grid
 * confirmed to us (fees, stipends, sales) — and nothing
 * from before login. There is no request a viewer can
 * send that returns older rows. A fresh login clears it
 * (the base's `ViewerSession` clears its store on each
 * new login), so a new account never reads the old one's
 * books — and a returning account starts from its own
 * persisted entries instead of an empty ledger (M6 step
 * 148 — the external-ingest path, see
 * `VrLedgerExternal.kt`): the rows are still this
 * account's, only from its prior sessions.
 *
 * The record rule is the base's (`ViewerSession`'s
 * money-transactions flow): a reply carrying a real
 * transaction is recorded — a pure balance update (both
 * ids the zero UUID — the viewer's rule) is not a
 * transaction and is never recorded, and the session
 * filters it before it reaches the store. The direction
 * is from our id: incoming when the destination is us,
 * outgoing when the source is us (a transaction neither
 * to nor from us — not producible by our own balance
 * replies — records unsigned, from the destination's
 * side, the base's rule, rather than being dropped).
 * A refused transaction (success false) is recorded
 * too — the grid refused it, the balance never moved —
 * and it stays visible in the list with its status but
 * never reaches the totals: only settled entries move
 * money (the base's `TransactionHistoryTotals` rule).
 * The observation time is the arrival, never an
 * invented grid time — a MoneyBalanceReply carries no
 * transaction time of its own.
 *
 * The kind name is the transaction's own kind (the
 * base's `MoneyTransactionType`): the flat line names
 * the counterparty, not the kind, but the ledger row
 * carries both — a stipend and a Linden grant both read
 * "FROM THE GRID" on the line, and here they read
 * STIPEND and LINDEN GRANT. The six STIPEND_* codes
 * are one kind (the step-146 family — the grid paying
 * us); every other code reads its own name, underscores
 * to spaces; a code this build does not know reads
 * "TYPE <code>", never a guessed name.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many ledger rows the panel shows — the list idiom's nine. */
const val TRANSACTIONS_LIST_ROWS: Int = 9

/**
 * The ledger's tab — the Transactions screen's ALL /
 * PAYMENTS / RECEIPTS (design §7), the base's query
 * shape: ALL is [incoming] unset, PAYMENTS is false,
 * RECEIPTS is true. The tab cycles on the view's TAB
 * button (the Area Search SCOPE button's idiom — one
 * button, labelled with the tab it stands on).
 */
enum class TransactionTab {
    /** Every entry, newest first. */
    ALL,
    /** Money we paid out. */
    PAYMENTS,
    /** Money that came to us. */
    RECEIPTS;

    /** The query's [incoming] filter for this tab — null for ALL. */
    val incoming: Boolean?
        get() = when (this) {
            ALL -> null
            PAYMENTS -> false
            RECEIPTS -> true
        }

    /** The next tab in the cycle — ALL → PAYMENTS → RECEIPTS → ALL. */
    fun next(): TransactionTab = when (this) {
        ALL -> PAYMENTS
        PAYMENTS -> RECEIPTS
        RECEIPTS -> ALL
    }
}

/**
 * The kind word a transaction type code reads as on a
 * ledger row — the base's `MoneyTransactionType`
 * (`core/money/Money.kt`), the official viewer's
 * `lltransactiontypes.h` values, underscores to spaces.
 * The six STIPEND_* codes (10000–10005) are one kind:
 * the grid paying us is one kind of payment, whatever
 * the grid calls it this week (the step-146 family).
 * A code this build does not know reads "TYPE <code>":
 * the grid may add types, and the ledger never invents
 * a name for one.
 */
fun transactionKindName(code: Int): String = when (code) {
    0 -> "NONE"
    1 -> "SIM TIMEOUT"
    2 -> "DATASERVER TIMEOUT"
    1000 -> "OBJECT CLAIM"
    1001 -> "LAND CLAIM"
    1002 -> "GROUP CREATE"
    1003 -> "OBJECT PUBLIC CLAIM"
    1004 -> "GROUP JOIN"
    1100 -> "TELEPORT CHARGE"
    1101 -> "UPLOAD CHARGE"
    1102 -> "LAND AUCTION"
    1103 -> "CLASSIFIED CHARGE"
    2000 -> "OBJECT TAX"
    2001 -> "LAND TAX"
    2002 -> "LIGHT TAX"
    2003 -> "PARCEL DIR FEE"
    2004 -> "GROUP TAX"
    2005 -> "CLASSIFIED RENEW"
    3000 -> "GIVE INVENTORY"
    5000 -> "OBJECT SALE"
    5001 -> "GIFT"
    5002 -> "LAND SALE"
    5003 -> "REFER BONUS"
    5004 -> "INVENTORY SALE"
    5005 -> "REFUND PURCHASE"
    5006 -> "LAND PASS SALE"
    5007 -> "DWELL BONUS"
    5008 -> "PAY OBJECT"
    5009 -> "OBJECT PAYS"
    6001 -> "GROUP LAND DEED"
    6002 -> "GROUP OBJECT DEED"
    6003 -> "GROUP LIABILITY"
    6004 -> "GROUP DIVIDEND"
    6005 -> "GROUP MEMBERSHIP DUES"
    8000 -> "OBJECT RELEASE"
    8001 -> "LAND RELEASE"
    8002 -> "OBJECT DELETE"
    8003 -> "OBJECT PUBLIC DECAY"
    8004 -> "OBJECT PUBLIC DELETE"
    9000 -> "LINDEN ADJUSTMENT"
    9001 -> "LINDEN GRANT"
    9002 -> "LINDEN PENALTY"
    9003 -> "EVENT FEE"
    9004 -> "EVENT PRIZE"
    in 10000..10005 -> "STIPEND"
    else -> "TYPE $code"
}

/**
 * Where a ledger entry came from — the base's
 * `TransactionHistorySource`, rebuilt for the shell:
 * SESSION is what this session observed live, EXTERNAL
 * is what the shell obtained outside this session's
 * protocol (the step-148 store — the ledger's own prior
 * sessions, persisted on-device — merged through
 * [TransactionLedger.withExternal]).
 */
enum class TransactionLedgerSource {
    /** Observed live by this session, in a MoneyBalanceReply's TransactionInfo block. */
    SESSION,

    /**
     * Supplied from outside this session's protocol (see
     * [TransactionLedger.withExternal]) — a shell cannot
     * mint session observations, so a merged entry always
     * reads EXTERNAL, whatever its stored form said.
     */
    EXTERNAL,
}

/**
 * One row of the Transactions ledger (design §14 U-21):
 * a `MoneyTransaction` placed on our side of the books
 * — the base's `TransactionHistoryEntry`, rebuilt for
 * the shell. [incoming] is true when the money came to
 * us (we are the transaction's destination);
 * [signedAmount] is the amount from our point of view —
 * positive when we gained, negative when we paid.
 * [counterpartId] is the other party (the source when
 * incoming, the destination when outgoing) and
 * [counterpartIsGroup] its group flag from the
 * transaction's own flag bits. [balanceAfter] is the
 * balance the confirming reply carried — our balance
 * once this transaction settled, or the unchanged
 * balance when it was refused. [atEpochMs] is when the
 * entry was observed: a MoneyBalanceReply carries no
 * transaction time of its own, so a session entry is
 * stamped with its arrival, never with an invented grid
 * time. [description] is the transaction's description
 * (a payment memo, an object's name, a fee label).
 * [source] is SESSION for a live observation; an entry
 * merged from outside this session reads EXTERNAL (the
 * step-148 store) — the row text does not mark it, the
 * ledger reads the same either way.
 */
data class TransactionLedgerEntry(
    val typeCode: Int,
    val incoming: Boolean,
    val counterpartId: UUID,
    val counterpartIsGroup: Boolean,
    // M6 step 572: Long, not Int — the
    // wire amount is an Int, but negating
    // Int.MIN_VALUE for an outgoing entry
    // has no Int answer (it wrapped to
    // itself), and totals over entries
    // overflow Int outright. Long holds
    // every signed wire amount exactly;
    // a stored amount can still stand at
    // Long width, so the totals refuse
    // sums no Long holds (step 574,
    // docs/M6-LEDGER-TOTAL-OVERFLOW.md).
    val signedAmount: Long,
    val balanceAfter: Int?,
    val atEpochMs: Long,
    val success: Boolean,
    val description: String,
    val source: TransactionLedgerSource = TransactionLedgerSource.SESSION,
) {
    // The amounts and transaction description
    // never ride a toString (M6 step 512).
    override fun toString(): String =
        "TransactionLedgerEntry(typeCode=$typeCode, " +
            "incoming=$incoming, " +
            "counterpartId=$counterpartId, " +
            "counterpartIsGroup=$counterpartIsGroup, " +
            "signedAmount=<redacted>, " +
            "balanceAfter=${if (balanceAfter == null) null else "<redacted>"}, " +
            "atEpochMs=$atEpochMs, success=$success, " +
            "description=<redacted>, source=$source)"

    /** The kind word this entry reads as on a ledger row. */
    val kindName: String get() = transactionKindName(typeCode)
}

/**
 * The entry [reply] records in the ledger, or null when
 * the reply records nothing — a pure balance update
 * (both ids the zero UUID, the base's
 * `MoneyTransaction.isPureBalanceUpdate`) or a reply
 * with no self id to place the books against (not
 * logged in — the feed only runs connected, so this is
 * the guard, never the path). The direction, the
 * counterpart and the signed amount follow the base's
 * `TransactionHistoryStore.record` exactly: incoming
 * when the destination is us, the counterpart the
 * source then and the destination otherwise, the amount
 * positive when we gained and negative when we paid
 * (a transaction neither to nor from us records
 * unsigned, from the destination's side). The settling
 * balance is the reply's own balance field — the new
 * balance on success, the unchanged one on a refusal —
 * so a refused entry still carries the balance it left
 * us at.
 */
fun ledgerEntryFor(
    reply: Incoming.MoneyBalance,
    selfId: UUID?,
    atEpochMs: Long,
): TransactionLedgerEntry? {
    if (selfId == null) return null
    if (reply.sourceId == UUID(0, 0) && reply.destId == UUID(0, 0)) return null
    val incoming = reply.destId == selfId
    return TransactionLedgerEntry(
        typeCode = reply.transactionType,
        incoming = incoming,
        counterpartId = if (incoming) reply.sourceId else reply.destId,
        counterpartIsGroup = if (incoming) reply.isSourceGroup else reply.isDestGroup,
        signedAmount = when {
            incoming -> reply.amount.toLong()
            reply.sourceId == selfId -> -reply.amount.toLong()
            else -> reply.amount.toLong()
        },
        balanceAfter = reply.balance,
        atEpochMs = atEpochMs,
        success = reply.success,
        description = reply.itemDescription,
    )
}

/**
 * Earned / spent / count over a ledger slice (design
 * §14 U-21) — the Transactions screen's summary strip.
 * Only settled ([TransactionLedgerEntry.success])
 * entries move money, so only they are summed; refused
 * entries stay visible in the list with their status
 * but never reach the totals (the base's
 * `TransactionHistoryTotals` rule).
 */
data class TransactionTotals(val earned: Long?, val spent: Long?, val count: Int) {
    // The earned / spent amounts never ride a
    // toString (M6 step 512).
    override fun toString(): String =
        "TransactionTotals(earned=<redacted>, " +
            "spent=<redacted>, count=$count)"

    // M6 step 574: exact or absent — a
    // stored amount stands at Long width
    // (the step-572 parser), so earned
    // minus spent can overflow Long and
    // wrap to the opposite sign. Null
    // when either side is absent or the
    // difference does not fit, never a
    // wrapped net.
    val net: Long?
        get() {
            val e = earned ?: return null
            val s = spent ?: return null
            return try {
                Math.subtractExact(e, s)
            } catch (overflow: ArithmeticException) {
                null
            }
        }
}

/**
 * The transaction-history ledger (design §14 U-21) — the
 * data source behind the Transactions screen, the shell's
 * rebuild of the base's `TransactionHistoryStore`. An
 * immutable value (the profiles discipline): the
 * activity holds it in one volatile var and swaps the
 * whole ledger on each record, so the loop thread never
 * reads a torn list. Entries are observations, newest
 * first. A retransmitted reply is recorded once — the
 * circuit suppresses duplicates before the listener
 * ever sees them, the same dedup the pay classification
 * relies on — and two genuinely separate transactions
 * with identical fields are two entries, as they should
 * be.
 */
data class TransactionLedger(
    val entries: List<TransactionLedgerEntry> = emptyList(),
) {
    // The transaction descriptions never ride a
    // toString (M6 step 512).
    override fun toString(): String =
        "TransactionLedger(entries=<redacted:${entries.size}>)"

    companion object {
        /** The empty ledger — a fresh login starts here. */
        val EMPTY: TransactionLedger = TransactionLedger()
    }

    /** Record [entry], newest first. */
    fun withEntry(entry: TransactionLedgerEntry): TransactionLedger =
        copy(entries = listOf(entry) + entries)

    /**
     * Record what [reply] means for the ledger, or stand
     * pat when the reply records nothing (a pure balance
     * update — [ledgerEntryFor] returns null).
     */
    fun withReply(
        reply: Incoming.MoneyBalance,
        selfId: UUID?,
        atEpochMs: Long,
    ): TransactionLedger {
        val entry = ledgerEntryFor(reply, selfId, atEpochMs) ?: return this
        return withEntry(entry)
    }

    /**
     * Merge records obtained outside this session's
     * protocol — the base's `TransactionHistoryStore
     * .addExternal` rule, rebuilt for the shell (M6 step
     * 148 — docs/M6-LEDGER-EXTERNAL.md): the source is
     * forced EXTERNAL on every merged entry — a shell
     * cannot mint session observations, so a stored
     * SESSION label never survives the merge — and the
     * merged list stays newest-first by [TransactionLedgerEntry.atEpochMs]
     * (the sort is stable, so a session entry and an
     * external one stamped the same millisecond keep the
     * session entry first). An empty merge stands pat.
     */
    fun withExternal(entries: List<TransactionLedgerEntry>): TransactionLedger {
        if (entries.isEmpty()) return this
        val forced = entries.map { it.copy(source = TransactionLedgerSource.EXTERNAL) }
        return copy(entries = (this.entries + forced).sortedByDescending { it.atEpochMs })
    }

    /**
     * A filtered slice of the ledger, newest first — the
     * Transactions screen's shape: its ALL / PAYMENTS /
     * RECEIPTS tabs are [incoming] unset / false / true.
     */
    fun query(incoming: Boolean? = null): List<TransactionLedgerEntry> =
        if (incoming == null) entries else entries.filter { it.incoming == incoming }

    /**
     * Earned / spent / count over a tab's slice (all
     * time, the tab's filter); settled entries only.
     * The summary strip reads the same slice the list
     * shows, so the numbers and the rows can never
     * disagree about what they cover.
     */
    fun totals(incoming: Boolean? = null): TransactionTotals {
        // M6 step 574: exact or absent. A
        // stored amount stands at Long
        // width (the step-572 parser
        // round-trips past-Int amounts), so
        // two large settled entries wrapped
        // the Long sum to the opposite
        // sign, and negating Long.MIN_VALUE
        // for the spent side wrapped to
        // itself — spent read negative. A
        // side no Long holds is null (the
        // summary reads "-"), the other
        // side and the count still stand;
        // ordinary sums are bit-for-bit.
        var earned: Long? = 0L
        var spent: Long? = 0L
        var count = 0
        for (e in query(incoming)) {
            if (!e.success) continue
            count++
            if (e.signedAmount >= 0) {
                earned = earned?.let {
                    try {
                        Math.addExact(it, e.signedAmount)
                    } catch (overflow: ArithmeticException) {
                        null
                    }
                }
            } else if (e.signedAmount == Long.MIN_VALUE) {
                spent = null
            } else {
                spent = spent?.let {
                    try {
                        Math.addExact(it, -e.signedAmount)
                    } catch (overflow: ArithmeticException) {
                        null
                    }
                }
            }
        }
        return TransactionTotals(earned, spent, count)
    }

    /** Drop every entry (the activity calls this on each new login). */
    fun clear(): TransactionLedger = EMPTY
}

/** One ledger row as the panel draws it — the text and whether it failed. */
data class LedgerRow(val text: String, val failed: Boolean) {
    // The ledger row text never rides a toString
    // (M6 step 512).
    override fun toString(): String =
        "LedgerRow(text=<redacted>, failed=$failed)"
}

/**
 * One ledger entry's line: "+L$ 50 GIFT Pyn" — the
 * signed amount, the kind word, the counterpart's name
 * (resolved by the caller, never a UUID — the
 * friends-list discipline). The description rides
 * after a hyphen when one stands (a payment memo, an
 * object's name — the base's entry carries it, and the
 * row shows it the way the design screen's rows show
 * theirs), and a refused entry reads " FAILED" at the
 * end, so a refusal is visible in the list even though
 * it never reaches the totals. A long row fits whole
 * at a stepped-down scale in the panel (step 280),
 * clipping only at the scale-1 floor.
 */
fun ledgerRowText(entry: TransactionLedgerEntry, counterpartName: String): String {
    val sign = if (entry.signedAmount >= 0) "+" else "-"
    // M6 step 574: the magnitude as text —
    // abs(Long.MIN_VALUE) stays negative,
    // so the row read "-L$ -9223..." for
    // a stored amount at Long width. The
    // digits are exact for every amount.
    val magnitude = entry.signedAmount.toString().removePrefix("-")
    val base = "$sign" + "L\$ $magnitude ${entry.kindName} $counterpartName"
    val withDescription = if (entry.description.isBlank()) base else "$base - ${entry.description}"
    return if (entry.success) withDescription else "$withDescription FAILED"
}

/**
 * The summary strip for a tab's totals: "EARNED L$
 * 1200 - SPENT L$ 350 - 3 TRANSACTIONS" — the earned /
 * spent / count the base's totals carry, over the same
 * slice the list shows. The hyphen is the panel font's
 * "-" (it has no em-dash — the step-105 note).
 */
fun ledgerSummaryLine(totals: TransactionTotals): String =
    "EARNED L\$ ${totals.earned ?: "-"} - SPENT L\$ ${totals.spent ?: "-"} - ${totals.count} TRANSACTIONS"

/** How many pages [rowCount] rows fill at [TRANSACTIONS_LIST_ROWS] a page — one, never zero. */
fun ledgerPageCount(rowCount: Int): Int =
    max(1, (rowCount + TRANSACTIONS_LIST_ROWS - 1) / TRANSACTIONS_LIST_ROWS)

/** The page's slice of [rows] — a page past either end clamps, never reads past the list. */
fun ledgerPageRows(rows: List<LedgerRow>, page: Int): List<LedgerRow> {
    val count = ledgerPageCount(rows.size)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * TRANSACTIONS_LIST_ROWS
    val to = minOf(rows.size, from + TRANSACTIONS_LIST_ROWS)
    return if (from >= to) emptyList() else rows.subList(from, to)
}

/** One page back — a no-op on the first page. */
fun ledgerPageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/** One page forward — a no-op on the last page. */
fun ledgerPageDown(page: Int, rowCount: Int): Int =
    (page + 1).coerceAtMost(ledgerPageCount(rowCount) - 1)

/**
 * M6 parity, step 231 — filter the Transactions
 * ledger by its displayed row
 * (docs/M6-TRANSACTIONS-FILTER.md).
 *
 * The ledger already paged nine rows a page over
 * the ALL / PAYMENTS / RECEIPTS tabs (step 147)
 * and, since step 148, a returning account's
 * persisted entries merge in — so the list can
 * run long — but it had no filter, and finding
 * one payment meant paging through all of it.
 * The band between the rows and the footer was
 * NOT free (the summary strip held it full
 * width, TAB holds the title row's right and
 * PREV / BACK / NEXT hold the footer), so the
 * band splits the objects list's way (step 221):
 * FILTER the left third, the summary narrowed
 * into the right two-thirds, lit while a query
 * stands. The summary still reads the tab's
 * totals — the strip and the tab can never
 * disagree; the title counts carry the filter.
 *
 * The query narrows the current tab's rows and
 * STANDS across a TAB cycle (the tabs are
 * slices of the same ledger, so the same query
 * reads against payments, then receipts; the
 * page resets on the cycle as it always has).
 * It clears on open, BACK, panel close and
 * fresh login. There is no send to refuse —
 * the rows are read, not pressed — so no
 * refused-send standing rule arises; a payment
 * landing while a query stands simply joins
 * (or not) the matches the frame it records.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until
 * a real Quest runs it.
 */

/** The longest transactions-filter query the keyboard takes (step 231 — docs/M6-TRANSACTIONS-FILTER.md): the picture filter's cap. */
const val TRANSACTIONS_FILTER_MAX_LENGTH: Int = 63

/**
 * The current tab's rows narrowed to [query]
 * (step 231): a blank query is the identity —
 * the whole list, newest-first order untouched.
 * Otherwise the query is trimmed and matched
 * case-insensitively as a substring of exactly
 * what the row displays ([LedgerRow.text] — the
 * signed amount, the kind word, the
 * counterpart's name, the description, the
 * FAILED mark), so "gift", a name, a memo word
 * and "failed" narrow too. No id is ever a
 * haystack — a row carries none. Order
 * preserved. Purely local: no wire, no re-read
 * of the grid.
 */
fun transactionsFilter(
    rows: List<LedgerRow>,
    query: String,
): List<LedgerRow> {
    val needle = query.trim()
    if (needle.isEmpty()) return rows
    return rows.filter { row -> row.text.contains(needle, ignoreCase = true) }
}

/** What a tap on the FILTER button means (step 231). */
sealed interface TransactionsFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : TransactionsFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : TransactionsFilterTap
}

/**
 * One FILTER tap, gated (step 231): with no
 * query standing the keyboard opens (draft
 * blank); with one standing the tap clears it
 * and the whole tab list returns. DONE on the
 * keyboard with a blank draft clears the same
 * way ([transactionsFilterApply]).
 */
fun transactionsFilterTap(query: String): TransactionsFilterTap =
    if (query.isBlank()) TransactionsFilterTap.OpenKeyboard
    else TransactionsFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 231):
 * the draft trimmed, capped at
 * [TRANSACTIONS_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun transactionsFilterApply(draft: String): String =
    draft.trim().take(TRANSACTIONS_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 231) — the query and the match count against
 * the current tab's whole listed list; a blank
 * query (the clear) reads empty.
 */
fun transactionsFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * The ledger view's title (step 231):
 * "TRANSACTIONS", with its page when there is
 * more than one — the step-147 shape
 * unfiltered. Filtered, the count is matches
 * against the current tab's listed list —
 * "(3/40)", even at zero matches — before the
 * page, so a filtered list never reads as the
 * whole tab. The counts' longest realistic
 * form, "(255/255) (29/29)", is 18 chars after
 * the 12-char base — 30 in all, inside the
 * title's 42-character clip at 1024 wide.
 */
fun transactionsTitle(
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String {
    val count = if (filterQuery.isNotBlank()) " ($matchedCount/$listedCount)" else ""
    val pagePart = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "TRANSACTIONS$count$pagePart"
}
