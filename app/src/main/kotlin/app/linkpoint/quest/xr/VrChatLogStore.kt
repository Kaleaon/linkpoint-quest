package app.linkpoint.quest.xr

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.util.Base64
import java.util.UUID

/**
 * M6 parity, step 153 — the nearby-chat log persists per
 * account across logins (docs/M6-CHAT-LOG-PERSIST.md).
 *
 * Pure Kotlin, no Android imports: the step-1 log records
 * only what this login's simulator feed reports, so a fresh
 * login started empty — the coverage the design names as
 * since-login by protocol necessity (the viewer protocol
 * serves no grid history on any grid, and full history lives
 * only on the account website, behind a web login the viewer
 * never performs). The base's own answer to that limit is
 * the external-ingest seam, and the step-148 ledger proved
 * the shape on this shell: the source that exists and is
 * verifiable now is the shell's own prior sessions. This
 * file is the on-device store for the chat log — one line
 * per ChatLine, newest 50 per account — and the activity
 * merges the stored rows back on a fresh login, so a
 * returning account's chat panel reaches back past this
 * login while a new account still starts empty.
 *
 * The wire format is the log's own, not a grid format:
 * six `|`-separated fields per line, arrival order
 * (oldest first — the order IS the log, so unlike the
 * ledger nothing is re-sorted on load) —
 *   sender (base64) | text (base64) | kind | own | atEpochMs | senderId
 * — the sender and the text both base64'd because either
 * can carry the separator and newlines (a chat text can
 * carry anything; the Llsd.kt base64 idiom). The kind
 * rides as its enum name; the unread count is NOT a field:
 * a restored log always starts read (unread 0) — lines
 * from a prior session are history, never a badge. The
 * fifth field is the line's arrival time, epoch millis
 * (M6 step 160 — the export's timestamp): a store written
 * before this step carries four fields, and those lines
 * still read, with atEpochMs 0 — the export prints them
 * as "[unknown]". The sixth field is the speaker's agent
 * id, bare (M6 step 172 — the profile tap): empty when
 * the line carries none, and a store written before this
 * step carries five fields, whose lines still read with a
 * null id — a tap on one is read-only.
 *
 * A torn or hand-edited store never poisons the log:
 * the parser drops a malformed line (wrong field count,
 * a kind name that is not a ChatKind, a boolean / base64
 * that does not parse) and keeps the good ones, an empty
 * or blank store parses to no lines, and the parse caps
 * at [CHAT_LOG_STORE_CAP] so a file that grew past the
 * cap still loads bounded.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many chat lines the on-device store keeps — the newest that many, per account. */
const val CHAT_LOG_STORE_CAP: Int = CHAT_MAX_LINES

/**
 * One stored id field back into a UUID, exact or
 * absent (M6 step 577 —
 * docs/M6-STORED-UUID-CANONICAL.md): every store
 * writes ids with [UUID.toString], the canonical
 * 36-char lowercase form, but [UUID.fromString]
 * accepts far more — short components
 * ("1-1-1-1-1"), uppercase, and a first component
 * wider than eight digits, which it truncates
 * ("123456789-…" reads as "23456789-…"), so a
 * torn or hand-edited field could alias an id
 * the store never held. A field that is not
 * exactly the canonical form throws
 * [IllegalArgumentException], the failure every
 * store parser already drops the line for.
 */
internal fun parseStoredUuid(field: String): UUID {
    val id = UUID.fromString(field)
    if (id.toString() != field) {
        throw IllegalArgumentException(
            "stored UUID is not canonical: $field",
        )
    }
    return id
}

/**
 * One login-reply id back into a UUID, exact or
 * absent (M6 step 584 —
 * docs/M6-LOGIN-UUID-CANONICAL.md): the grid sends
 * ids in the canonical 36-char lowercase form, but
 * [UUID.fromString] accepts far more — short
 * components ("1-1-1-1-1"), uppercase, and a first
 * component wider than eight digits, which it
 * truncates ("123456789-…" reads as "23456789-…"),
 * so a malformed reply could alias an inventory
 * root or a buddy the grid never named. A field
 * that is not exactly the canonical form reads
 * null, the absent form both login parsers already
 * drop / fall back for. The stored-field twin is
 * step 577 ([parseStoredUuid]).
 */
internal fun parseLoginUuidOrNull(field: String): UUID? =
    runCatching { parseStoredUuid(field) }.getOrNull()

/**
 * One capability-reply id back into a UUID, exact
 * or absent (M6 step 585 —
 * docs/M6-SESSION-CAPS-UUID-CANONICAL.md): the grid
 * sends ids in the canonical 36-char lowercase
 * form (as LLSD `<uuid>` elements, which arrive
 * already parsed, or as strings / map keys), but
 * [UUID.fromString] accepts far more — short
 * components ("1-1-1-1-1"), uppercase, and a first
 * component wider than eight digits, which it
 * truncates ("123456789-…" reads as
 * "23456789-…"), so a malformed reply could alias
 * a resident or a group the grid never named. A
 * field that is not exactly the canonical form
 * reads null, the absent form each caps parser
 * already skips / falls back for. The login twin
 * is step 584 ([parseLoginUuidOrNull]).
 */
internal fun parseCapsUuidOrNull(field: String): UUID? =
    runCatching { parseStoredUuid(field) }.getOrNull()

/**
 * One stored base64 field back into bytes, exact or
 * absent (M6 step 578 —
 * docs/M6-STORED-BASE64-CANONICAL.md): every store
 * writes fields with [Base64.getEncoder], whose
 * output is canonical (padded, unused trailing bits
 * zero), but [Base64.getDecoder] accepts more —
 * missing padding ("aGVsbG8" for "hello") and
 * non-zero trailing bits ("QR==" for "A", whose
 * canonical form is "QQ==") — so a torn or
 * hand-edited field could alias bytes the store
 * never held. A field whose re-encoding is not
 * itself throws [IllegalArgumentException], the
 * failure every store parser already drops the
 * line for.
 */
internal fun decodeStoredBase64(field: String): ByteArray {
    val bytes = Base64.getDecoder().decode(field)
    if (Base64.getEncoder().encodeToString(bytes) != field) {
        throw IllegalArgumentException(
            "stored base64 is not canonical: $field",
        )
    }
    return bytes
}

/**
 * One stored base64 text field back into a string,
 * exact or absent (M6 step 578): the base64 must
 * be canonical ([decodeStoredBase64]) and the
 * bytes must be well-formed UTF-8 — the plain
 * `String(bytes, UTF_8)` constructor silently
 * replaces malformed sequences (a lone 0xFF, an
 * overlong encoding) with U+FFFD, inventing text
 * the store never held where the parser already
 * drops a malformed line. Malformed input throws
 * [IllegalArgumentException] like every other
 * malformed stored field.
 */
internal fun decodeStoredText(field: String): String {
    val bytes = decodeStoredBase64(field)
    return try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    } catch (e: java.nio.charset.CharacterCodingException) {
        throw IllegalArgumentException(
            "stored text is not well-formed UTF-8",
            e,
        )
    }
}

/**
 * One stored numeric field back into a number, exact
 * or absent (M6 step 579 —
 * docs/M6-STORED-NUMBER-CANONICAL.md): every store
 * writes numbers with [Int.toString] / [Long.toString],
 * the canonical decimal form (no sign on a positive,
 * no leading zeros, "-0" never), but the plain parsers
 * accept far more — "+5", "007", "-0", and even
 * non-ASCII decimal digits ("\u0661\u0662\u0663" reads
 * as 123) — so a torn or hand-edited field could alias
 * a value the store never held, where every parser
 * already drops a malformed line. A field that is not
 * exactly the canonical form reads null, the absent
 * form each parser drops the line for.
 */
internal fun parseStoredIntOrNull(field: String): Int? {
    val value = field.toIntOrNull() ?: return null
    return value.takeIf { it.toString() == field }
}

internal fun parseStoredLongOrNull(field: String): Long? {
    val value = field.toLongOrNull() ?: return null
    return value.takeIf { it.toString() == field }
}

/** The stored line's field separator — base64 sender / text never carry it. */
private const val CHAT_LOG_FIELD_SEPARATOR: String = "|"

/** How many fields a stored chat line carries (M6 step 172 — the sixth is the speaker's agent id). */
private const val CHAT_LOG_FIELD_COUNT: Int = 6

/** How many fields a store written before step 160 carries — those lines still read, with atEpochMs 0. */
private const val CHAT_LOG_FIELD_COUNT_LEGACY: Int = 4

/** How many fields a store written before step 172 carries — those lines still read, with a null sender id. */
private const val CHAT_LOG_FIELD_COUNT_LEGACY_5: Int = 5

/**
 * One chat line as one stored line — the six fields in
 * the file's order, sender and text base64'd, the kind as
 * its enum name, the arrival time as epoch millis, the
 * speaker's agent id bare (empty when the line carries
 * none). The unread count is not written: a restored log
 * always starts read.
 */
fun serializeChatLine(line: ChatLine): String {
    val sender = Base64.getEncoder()
        .encodeToString(line.sender.toByteArray(Charsets.UTF_8))
    val text = Base64.getEncoder()
        .encodeToString(line.text.toByteArray(Charsets.UTF_8))
    return listOf(
        sender,
        text,
        line.kind.name,
        line.own.toString(),
        line.atEpochMs.toString(),
        line.senderId?.toString() ?: "",
    ).joinToString(CHAT_LOG_FIELD_SEPARATOR)
}

/**
 * A log's stored form — one line per ChatLine, arrival
 * order, capped at [CHAT_LOG_STORE_CAP] (the log itself
 * is capped in memory; the store bounds what a login
 * re-reads). An empty log stores as an empty string,
 * never a blank line.
 */
fun serializeChatLines(lines: List<ChatLine>): String =
    lines.takeLast(CHAT_LOG_STORE_CAP).joinToString("\n") { serializeChatLine(it) }

/**
 * Read a stored log back — every line a ChatLine, arrival
 * order kept, capped at [CHAT_LOG_STORE_CAP]. A malformed
 * line is dropped, never fatal: a torn write or a hand
 * edit costs that line, not the log. Blank text reads as
 * no lines.
 */
fun parseChatLines(text: String): List<ChatLine> {
    if (text.isBlank()) return emptyList()
    return text.lines().mapNotNull { parseChatLine(it) }.takeLast(CHAT_LOG_STORE_CAP)
}

/** One stored line back into a ChatLine, or null when the line is malformed. */
private fun parseChatLine(line: String): ChatLine? {
    val fields = line.split(CHAT_LOG_FIELD_SEPARATOR)
    if (fields.size != CHAT_LOG_FIELD_COUNT &&
        fields.size != CHAT_LOG_FIELD_COUNT_LEGACY_5 &&
        fields.size != CHAT_LOG_FIELD_COUNT_LEGACY
    ) return null
    return try {
        val sender = decodeStoredText(fields[0])
        val text = decodeStoredText(fields[1])
        val kind = ChatKind.valueOf(fields[2])
        val own = fields[3].toBooleanStrictOrNull() ?: return null
        // A four-field line is a store written before step
        // 160: no arrival time was recorded, so the line
        // reads 0 and the export prints it "[unknown]".
        val atEpochMs = if (fields.size == CHAT_LOG_FIELD_COUNT_LEGACY) {
            0L
        } else {
            parseStoredLongOrNull(fields[4]) ?: return null
        }
        // A five-field line is a store written before step
        // 172: no speaker id was recorded, so the line reads
        // null and a tap on it is read-only. A six-field line
        // carries the id bare, or an empty sixth field for a
        // line with none (an object line, a system line, a
        // local notice); a sixth field that is neither empty
        // nor a UUID drops the line, like any malformed field.
        val senderId = if (fields.size == CHAT_LOG_FIELD_COUNT) {
            val raw = fields[5]
            if (raw.isEmpty()) null else parseStoredUuid(raw)
        } else {
            null
        }
        ChatLine(sender, text, kind, own, atEpochMs = atEpochMs, senderId = senderId)
    } catch (e: IllegalArgumentException) {
        // A kind name that is not a ChatKind, base64 that
        // does not parse, or a sixth field that is not a UUID
        // — the line is dropped, never fatal.
        null
    }
}

/**
 * A stored log back into a live log — the lines stand in
 * arrival order, the unread count starts at zero: lines
 * from a prior session are history, never a badge. The
 * echo dedup still holds on the restored log: an echo
 * arriving for a restored own last line is dropped by
 * [VrChatLog.appendIncoming], because the send was
 * already logged before the login ended.
 */
fun restoredChatLog(lines: List<ChatLine>): VrChatLog =
    VrChatLog(lines = lines.takeLast(CHAT_LOG_STORE_CAP), unread = 0)
