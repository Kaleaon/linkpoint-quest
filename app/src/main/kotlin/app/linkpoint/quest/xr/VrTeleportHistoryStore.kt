package app.linkpoint.quest.xr

import java.util.Base64

/**
 * M6 parity, step 163 — the teleport history persists per
 * account across logins (docs/M6-TELEPORT-HISTORY-PERSIST.md).
 *
 * Pure Kotlin, no Android imports: the step-60 rule cleared
 * the teleport history on every fresh login — "a destination
 * the wearer wants to keep is a landmark" — so a returning
 * account's history picker started empty, and a place
 * visited last login was a retyped region name again. That
 * was the logs' rule before steps 153 / 154 / 162, and it
 * has not survived them: the nearby-chat log, the IM /
 * group logs and the offer logs all persist per account
 * now, because a returning account's own record reaching
 * back past this login is worth more than a clean slate.
 * The history is the same shape — a per-account record of
 * where this account has been, newest first, capped at 20
 * — and the same answer: the source that exists and is
 * verifiable now is the shell's own prior sessions. The
 * landmark picker stays the keep-forever route (a landmark
 * is a named destination the wearer chose to keep; the
 * history is a record of arrivals, and it still caps at
 * 20 and still drops the oldest), so this step changes
 * where the history lives, not what the landmark picker is
 * for.
 *
 * The wire format is the log's own, not a grid format —
 * the chat store's `|`-separated shape, one line per
 * entry, arrival order (oldest first — the order IS the
 * log, so nothing is re-sorted on load):
 *   region (base64) | x | y | z | atEpochMs
 * — the region base64'd because a region name can carry
 * the separator (and a newline, which a stored line must
 * never contain); the coordinates ride bare as whole
 * metres, the form's own units. The arrival time is the
 * fifth field (M6 step 175 — docs/M6-TELEPORT-HISTORY-EXPORT.md):
 * a store written before this step carries four fields, and
 * its lines read with no time (0), the chat export's
 * "[unknown]" rule. The model stores newest first, so the
 * serialize reverses to arrival order and the restore folds
 * [TeleportHistory.withArrival] over the arrival-order rows,
 * which re-applies the model's own dedup (a re-arrival moves
 * to the top) and cap on the way back in — a hand-edited store
 * with a duplicate row still loads as the model would have
 * recorded it. The restore passes each row's stored time
 * through, so a restored entry keeps the time it was
 * recorded with, never the restore's.
 *
 * What the restore keeps: the entries stand exactly as
 * recorded — region as the grid sent it, whole-metre
 * coordinates — so a row tap on a restored entry refills
 * the teleport form with the same destination it refilled
 * last login, and the HISTORY badge still counts the
 * recorded destinations. The history is a record of
 * arrivals, not of requests: the restore can never put a
 * failed teleport in the list, because only arrivals were
 * ever written to the store.
 *
 * A torn or hand-edited store never poisons the history:
 * the parser drops a malformed line (wrong field count, an
 * int / base64 that does not parse) and keeps the good
 * ones, an empty or blank store parses to no entries, and
 * the parse caps at the history's cap.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The stored line's field separator — a base64 region never carries it, ints never carry it. */
private const val TELEPORT_HISTORY_FIELD_SEPARATOR: String = "|"

/** How many fields a stored teleport-history entry carries — five since M6 step 175 (four before it). */
private const val TELEPORT_HISTORY_ENTRY_FIELD_COUNT: Int = 5

/** How many fields a stored teleport-history entry carried before M6 step 175 (no arrival time). */
private const val TELEPORT_HISTORY_ENTRY_LEGACY_FIELD_COUNT: Int = 4

private fun base64(text: String): String =
    Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))

private fun unbase64(text: String): String =
    String(Base64.getDecoder().decode(text), Charsets.UTF_8)

/** One teleport-history entry as one stored line — the five fields in the file's order. */
fun serializeTeleportHistoryEntry(entry: TeleportHistoryEntry): String = listOf(
    base64(entry.region),
    entry.x.toString(),
    entry.y.toString(),
    entry.z.toString(),
    entry.atEpochMs.toString(),
).joinToString(TELEPORT_HISTORY_FIELD_SEPARATOR)

/**
 * A teleport history's stored form — one line per entry,
 * arrival order (oldest first), capped at
 * [TELEPORT_HISTORY_CAP]. An empty history stores as an
 * empty string, never a blank line.
 */
fun serializeTeleportHistory(history: TeleportHistory): String =
    history.entries.take(TELEPORT_HISTORY_CAP).reversed()
        .joinToString("\n") { serializeTeleportHistoryEntry(it) }

/**
 * Read a stored teleport history back — every line a
 * [TeleportHistoryEntry], arrival order kept, capped at
 * [TELEPORT_HISTORY_CAP]. A malformed line is dropped,
 * never fatal: a torn write or a hand edit costs that
 * entry, not the history. Blank text reads as no entries.
 * A four-field line — a store written before M6 step 175 —
 * reads with no arrival time (0); a fifth field that is
 * not a long drops the line, like any other malformed
 * field.
 */
fun parseTeleportHistoryEntries(text: String): List<TeleportHistoryEntry> {
    if (text.isBlank()) return emptyList()
    return text.lines().mapNotNull { parseTeleportHistoryEntry(it) }.takeLast(TELEPORT_HISTORY_CAP)
}

/** One stored teleport-history line back into a [TeleportHistoryEntry], or null when the line is malformed. */
private fun parseTeleportHistoryEntry(line: String): TeleportHistoryEntry? {
    val fields = line.split(TELEPORT_HISTORY_FIELD_SEPARATOR)
    if (fields.size != TELEPORT_HISTORY_ENTRY_FIELD_COUNT &&
        fields.size != TELEPORT_HISTORY_ENTRY_LEGACY_FIELD_COUNT
    ) return null
    return try {
        TeleportHistoryEntry(
            region = unbase64(fields[0]),
            x = fields[1].toIntOrNull() ?: return null,
            y = fields[2].toIntOrNull() ?: return null,
            z = fields[3].toIntOrNull() ?: return null,
            atEpochMs = if (fields.size == TELEPORT_HISTORY_ENTRY_FIELD_COUNT) {
                fields[4].toLongOrNull() ?: return null
            } else {
                0L
            },
        )
    } catch (e: IllegalArgumentException) {
        // Base64 that does not parse — the line is dropped,
        // never fatal.
        null
    }
}

/**
 * Stored teleport-history entries back into a live history
 * — the arrival-order rows folded through
 * [TeleportHistory.withArrival], so the restored history
 * is newest first, deduped the model's own way (a
 * re-arrival at a recorded destination moves it to the
 * top), and capped at [TELEPORT_HISTORY_CAP]. A restored
 * entry refills the teleport form with the same
 * destination it refilled last login — and keeps the
 * arrival time it was recorded with, passed through to
 * [TeleportHistory.withArrival], never the restore's.
 */
fun restoredTeleportHistory(entries: List<TeleportHistoryEntry>): TeleportHistory =
    entries.takeLast(TELEPORT_HISTORY_CAP).fold(TeleportHistory.EMPTY) { history, entry ->
        // M6 step 568: the restore rode the
        // stored Int coordinates through
        // Float (withArrival's shape), so a
        // hand-edited coordinate past 2^24
        // aliased to a neighbouring metre
        // and the row then refilled the form
        // with a destination never recorded.
        // The entry now stands exactly as
        // stored, with withArrival's blank-
        // region refusal, dedup and cap.
        if (entry.region.isBlank()) {
            history
        } else {
            val kept = history.entries.filterNot {
                it.region.equals(entry.region, ignoreCase = true) &&
                    it.x == entry.x && it.y == entry.y && it.z == entry.z
            }
            TeleportHistory((listOf(entry) + kept).take(TELEPORT_HISTORY_CAP))
        }
    }
