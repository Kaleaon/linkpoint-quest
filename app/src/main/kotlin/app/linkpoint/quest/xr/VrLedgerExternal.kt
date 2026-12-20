package app.linkpoint.quest.xr

import java.util.Base64
import java.util.UUID

/**
 * M6 parity, step 148 — the Transactions ledger's
 * external-ingest path (docs/M6-LEDGER-EXTERNAL.md).
 *
 * Pure Kotlin, no Android imports: the step-147 ledger
 * records only what this session's MoneyBalanceReply
 * confirmations report, so a fresh login started empty
 * — the coverage the design names as since-login by
 * protocol necessity (design §14 U-21: the viewer
 * protocol serves no grid history on any grid, and full
 * history lives only on the account website, behind a
 * web login the viewer never performs). The base's own
 * answer to that limit is the external-ingest seam
 * (`TransactionHistoryStore.addExternal`): shells that
 * obtain older records outside the viewer protocol merge
 * them through it — the base names "a future verified
 * parser for the account website's export" as the
 * example, and no website format is parsed here either,
 * because none could be verified against a primary
 * source. The source that exists and is verifiable now
 * is the shell's own prior sessions: this file is the
 * on-device store for them — one line per entry, newest
 * 200 per account — and the activity merges the stored
 * rows back on a fresh login as EXTERNAL, so a returning
 * account's ledger reaches back past this login while a
 * new account still starts empty.
 *
 * The wire format is the ledger's own, not a grid
 * format: nine `|`-separated fields per line, newest
 * first —
 *   typeCode | incoming | signedAmount | balanceAfter |
 *   atEpochMs | success | counterpartIsGroup |
 *   counterpartId | description (base64)
 * — the description base64'd because a payment memo can
 * carry anything, including the separator and newlines
 * (the Llsd.kt base64 idiom). A null settling balance
 * writes as an empty field: an external entry need not
 * know a balance, though this shell's own stored rows
 * always carry one. The source is NOT a field: the
 * parser forces EXTERNAL on everything it reads — a
 * stored row is, by definition, not this session's
 * observation (the base's addExternal rule).
 *
 * A torn or hand-edited store never poisons the ledger:
 * the parser drops a malformed line (wrong field count,
 * a number / boolean / UUID / base64 that does not
 * parse) and keeps the good ones, an empty or blank
 * store parses to no entries, and the parse re-sorts
 * newest-first and caps at [LEDGER_EXTERNAL_CAP] so a
 * file that grew past the cap still loads bounded.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many ledger entries the on-device store keeps — the newest that many, per account. */
const val LEDGER_EXTERNAL_CAP: Int = 200

/** The stored line's field separator — base64 descriptions never carry it. */
private const val LEDGER_FIELD_SEPARATOR: String = "|"

/** How many fields a stored ledger line carries. */
private const val LEDGER_FIELD_COUNT: Int = 9

/**
 * One ledger entry as one stored line — the nine fields
 * in the file's order, the description base64'd (a memo
 * can carry the separator and newlines), a null settling
 * balance as an empty field. The entry's [TransactionLedgerEntry.source]
 * is not written: the parser forces EXTERNAL on
 * everything it reads.
 */
fun serializeLedgerEntry(entry: TransactionLedgerEntry): String {
    val description = Base64.getEncoder()
        .encodeToString(entry.description.toByteArray(Charsets.UTF_8))
    return listOf(
        entry.typeCode.toString(),
        entry.incoming.toString(),
        entry.signedAmount.toString(),
        entry.balanceAfter?.toString() ?: "",
        entry.atEpochMs.toString(),
        entry.success.toString(),
        entry.counterpartIsGroup.toString(),
        entry.counterpartId.toString(),
        description,
    ).joinToString(LEDGER_FIELD_SEPARATOR)
}

/**
 * A ledger's stored form — one line per entry, newest
 * first, capped at [LEDGER_EXTERNAL_CAP] (the ledger
 * itself is uncapped in memory; the store bounds what
 * a login re-reads). An empty ledger stores as an empty
 * string, never a blank line.
 */
fun serializeLedgerEntries(entries: List<TransactionLedgerEntry>): String =
    entries.take(LEDGER_EXTERNAL_CAP).joinToString("\n") { serializeLedgerEntry(it) }

/**
 * Read a stored ledger back — every line an entry, the
 * source forced EXTERNAL, the list newest-first by
 * observation time and capped at [LEDGER_EXTERNAL_CAP].
 * A malformed line is dropped, never fatal: a torn
 * write or a hand edit costs that row, not the ledger.
 * Blank text reads as no entries.
 */
fun parseLedgerEntries(text: String): List<TransactionLedgerEntry> {
    if (text.isBlank()) return emptyList()
    val parsed = text.lines().mapNotNull { parseLedgerEntry(it) }
    return parsed.sortedByDescending { it.atEpochMs }.take(LEDGER_EXTERNAL_CAP)
}

/** One stored line back into an entry, or null when the line is malformed. */
private fun parseLedgerEntry(line: String): TransactionLedgerEntry? {
    val fields = line.split(LEDGER_FIELD_SEPARATOR)
    if (fields.size != LEDGER_FIELD_COUNT) return null
    return try {
        val description = decodeStoredText(fields[8])
        val balanceAfter = if (fields[3].isEmpty()) {
            null
        } else {
            parseStoredIntOrNull(fields[3]) ?: return null
        }
        TransactionLedgerEntry(
            typeCode = parseStoredIntOrNull(fields[0]) ?: return null,
            incoming = fields[1].toBooleanStrictOrNull() ?: return null,
            signedAmount = parseStoredLongOrNull(fields[2]) ?: return null,
            balanceAfter = balanceAfter,
            atEpochMs = parseStoredLongOrNull(fields[4]) ?: return null,
            success = fields[5].toBooleanStrictOrNull() ?: return null,
            counterpartIsGroup = fields[6].toBooleanStrictOrNull() ?: return null,
            counterpartId = parseStoredUuid(fields[7]),
            description = description,
            source = TransactionLedgerSource.EXTERNAL,
        )
    } catch (e: IllegalArgumentException) {
        // A number, UUID or base64 that does not parse —
        // NumberFormatException and the UUID / base64
        // failures are all IllegalArgumentException — so
        // the line is dropped, never fatal.
        null
    }
}
