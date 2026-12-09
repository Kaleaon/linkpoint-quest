package app.linkpoint.quest.xr

import java.util.Base64
import java.util.UUID

/**
 * M6 parity, step 162 — the offer logs persist per account
 * across logins (docs/M6-OFFER-LOG-PERSIST.md).
 *
 * Pure Kotlin, no Android imports: the step-8 / step-10 /
 * step-51 rule cleared the inventory-offer, friendship-offer
 * and group-invitation logs on every fresh login, so a
 * returning account's offer, friend and invite views started
 * empty — the same since-login limit the nearby-chat log
 * carried before step 153, and the same answer: the source
 * that exists and is verifiable now is the shell's own prior
 * sessions. This file is the on-device store for the three
 * logs — one line per entry — and the activity merges the
 * stored rows back on a fresh login, so a returning
 * account's offer views reach back past this login while a
 * new account still starts empty.
 *
 * The wire format is the log's own, not a grid format —
 * the chat store's `|`-separated shape, one line per entry,
 * arrival order (oldest first — the order IS the log, so
 * nothing is re-sorted on load):
 *   offer:  sessionId | fromId | fromName (base64) | text (base64) |
 *           assetType | objectId | isTaskOffer | bucket (base64) | answer |
 *           atEpochMs
 *   friend: sessionId | fromId | fromName (base64) | text (base64) | answer |
 *           atEpochMs
 *   invite: sessionId | groupId | fromName (base64) | text (base64) |
 *           fee | roleId | transactionId | offline | answer | atEpochMs
 * — the ids ride bare (a UUID has no `|` in it), the names
 * and the texts base64'd because either can carry the
 * separator and newlines (a chat text can carry anything;
 * the Llsd.kt base64 idiom), the bucket base64'd because it
 * is raw bytes the answer echoes back verbatim. A null id
 * (the offer's object id, the invite's role id / transaction
 * id) rides as an empty field. The answer rides as its enum
 * name. The arrival time rides last as a bare long (M6, step
 * 174 — docs/M6-OFFER-EXPORT.md): the export dates each
 * line from it, and a store written before this step reads
 * with atEpochMs 0 — the chat store's legacy rule, never a
 * stamped time the entry did not observe.
 *
 * What the restore keeps, and why it differs from the chat
 * rule: the answer state stands — an answered entry
 * restored is still answered, so a re-delivered offer for
 * that session is dropped by the log's appendIncoming and
 * the answer can never be sent twice — and the unanswered
 * count stays live. The chat store starts a restored log
 * read because its lines are history; a restored offer is
 * not history, it is an open decision, and the badge is the
 * count of decisions still waiting. The latest pointer
 * stands at the last stored entry, so the flat status line
 * still names the newest waiting offer on a fresh login.
 *
 * Teleport lures are NOT in this file, deliberately: a lure
 * is a live invitation to teleport to where the offerer is
 * right now, not a durable decision — after a logout the
 * offerer's teleport session is gone, so a restored lure
 * would offer an answer the grid can no longer honor. The
 * lure log stays session-only, and the teleport-request log
 * with it (a request is the same live shape, the other way
 * round). The invite log IS durable: an offline invitation
 * carries no transaction id and the grid re-delivers it on
 * the next login, so its answer must stand across logins
 * exactly like an offer's.
 *
 * Bounds: each log keeps its model's cap ([OFFER_MAX_ENTRIES] /
 * [FRIEND_MAX_ENTRIES] / [GROUP_INVITE_MAX_ENTRIES], 20 each)
 * — the store keeps the newest 20 entries, and the parse caps
 * like the serialize so a file that grew past the cap still
 * loads bounded.
 *
 * A torn or hand-edited store never poisons the logs: the
 * parser drops a malformed line (wrong field count, an id
 * that is not a UUID, an int / boolean / base64 / answer
 * name that does not parse) and keeps the good ones, an
 * empty or blank store parses to no entries, and the parse
 * caps at the log's cap.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The stored line's field separator — base64 names / texts / buckets never carry it, UUIDs never carry it. */
private const val OFFER_LOG_FIELD_SEPARATOR: String = "|"

/** How many fields a stored inventory-offer entry carries. */
private const val OFFER_ENTRY_FIELD_COUNT: Int = 10

/** How many fields a stored friendship-offer entry carries. */
private const val FRIEND_ENTRY_FIELD_COUNT: Int = 6

/** How many fields a stored group-invitation entry carries. */
private const val GROUP_INVITE_ENTRY_FIELD_COUNT: Int = 10

/** How many fields a stored inventory-offer entry carried before step 174 (no arrival time). */
private const val OFFER_ENTRY_LEGACY_FIELD_COUNT: Int = 9

/** How many fields a stored friendship-offer entry carried before step 174 (no arrival time). */
private const val FRIEND_ENTRY_LEGACY_FIELD_COUNT: Int = 5

/** How many fields a stored group-invitation entry carried before step 174 (no arrival time). */
private const val GROUP_INVITE_ENTRY_LEGACY_FIELD_COUNT: Int = 9

private fun base64(bytes: ByteArray): String =
    Base64.getEncoder().encodeToString(bytes)

private fun base64(text: String): String =
    Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))

private fun unbase64Bytes(text: String): ByteArray =
    Base64.getDecoder().decode(text)

private fun unbase64(text: String): String =
    String(Base64.getDecoder().decode(text), Charsets.UTF_8)

/** A nullable id as a stored field — the zero UUID is a real id, so null rides as an empty field. */
private fun nullableId(id: UUID?): String = id?.toString() ?: ""

/** A stored id field back into a UUID, or null when the field is empty. */
private fun parseNullableId(field: String): UUID? =
    if (field.isEmpty()) null else UUID.fromString(field)

/** One inventory-offer entry as one stored line — the ten fields in the file's order. */
fun serializeOfferEntry(entry: InventoryOfferEntry): String = listOf(
    entry.sessionId.toString(),
    entry.fromId.toString(),
    base64(entry.fromName),
    base64(entry.text),
    entry.assetType.toString(),
    nullableId(entry.objectId),
    entry.isTaskOffer.toString(),
    base64(entry.bucket),
    entry.answer.name,
    entry.atEpochMs.toString(),
).joinToString(OFFER_LOG_FIELD_SEPARATOR)

/** One friendship-offer entry as one stored line — the six fields in the file's order. */
fun serializeFriendEntry(entry: FriendshipOfferEntry): String = listOf(
    entry.sessionId.toString(),
    entry.fromId.toString(),
    base64(entry.fromName),
    base64(entry.text),
    entry.answer.name,
    entry.atEpochMs.toString(),
).joinToString(OFFER_LOG_FIELD_SEPARATOR)

/** One group-invitation entry as one stored line — the ten fields in the file's order. */
fun serializeGroupInviteEntry(entry: GroupInviteEntry): String = listOf(
    entry.sessionId.toString(),
    entry.groupId.toString(),
    base64(entry.fromName),
    base64(entry.text),
    entry.fee.toString(),
    nullableId(entry.roleId),
    nullableId(entry.transactionId),
    entry.offline.toString(),
    entry.answer.name,
    entry.atEpochMs.toString(),
).joinToString(OFFER_LOG_FIELD_SEPARATOR)

/**
 * An offer log's stored form — one line per entry, arrival
 * order, capped at [OFFER_MAX_ENTRIES]. An empty log stores
 * as an empty string, never a blank line.
 */
fun serializeOfferLog(log: VrOfferLog): String =
    log.entries.values.toList().takeLast(OFFER_MAX_ENTRIES)
        .joinToString("\n") { serializeOfferEntry(it) }

/**
 * A friend log's stored form — one line per entry, arrival
 * order, capped at [FRIEND_MAX_ENTRIES]. An empty log stores
 * as an empty string, never a blank line.
 */
fun serializeFriendLog(log: VrFriendLog): String =
    log.entries.values.toList().takeLast(FRIEND_MAX_ENTRIES)
        .joinToString("\n") { serializeFriendEntry(it) }

/**
 * An invite log's stored form — one line per entry, arrival
 * order, capped at [GROUP_INVITE_MAX_ENTRIES]. An empty log
 * stores as an empty string, never a blank line.
 */
fun serializeGroupInviteLog(log: VrGroupInviteLog): String =
    log.entries.values.toList().takeLast(GROUP_INVITE_MAX_ENTRIES)
        .joinToString("\n") { serializeGroupInviteEntry(it) }

/**
 * Read a stored offer log back — every line an
 * [InventoryOfferEntry], arrival order kept, capped at
 * [OFFER_MAX_ENTRIES]. A malformed line is dropped, never
 * fatal: a torn write or a hand edit costs that entry, not
 * the log. Blank text reads as no entries.
 */
fun parseOfferEntries(text: String): List<InventoryOfferEntry> {
    if (text.isBlank()) return emptyList()
    return text.lines().mapNotNull { parseOfferEntry(it) }.takeLast(OFFER_MAX_ENTRIES)
}

/**
 * Read a stored friend log back — every line a
 * [FriendshipOfferEntry], arrival order kept, capped at
 * [FRIEND_MAX_ENTRIES]. A malformed line is dropped, never
 * fatal. Blank text reads as no entries.
 */
fun parseFriendEntries(text: String): List<FriendshipOfferEntry> {
    if (text.isBlank()) return emptyList()
    return text.lines().mapNotNull { parseFriendEntry(it) }.takeLast(FRIEND_MAX_ENTRIES)
}

/**
 * Read a stored invite log back — every line a
 * [GroupInviteEntry], arrival order kept, capped at
 * [GROUP_INVITE_MAX_ENTRIES]. A malformed line is dropped,
 * never fatal. Blank text reads as no entries.
 */
fun parseGroupInviteEntries(text: String): List<GroupInviteEntry> {
    if (text.isBlank()) return emptyList()
    return text.lines().mapNotNull { parseGroupInviteEntry(it) }.takeLast(GROUP_INVITE_MAX_ENTRIES)
}

/** One stored offer line back into an [InventoryOfferEntry], or null when the line is malformed. */
private fun parseOfferEntry(line: String): InventoryOfferEntry? {
    val fields = line.split(OFFER_LOG_FIELD_SEPARATOR)
    if (fields.size != OFFER_ENTRY_FIELD_COUNT && fields.size != OFFER_ENTRY_LEGACY_FIELD_COUNT) return null
    // A store written before step 174 carries nine fields and
    // no arrival time — it reads with atEpochMs 0, the chat
    // store's legacy rule; a tenth field that is not a long
    // drops the line, like any malformed field.
    val atEpochMs = if (fields.size == OFFER_ENTRY_FIELD_COUNT) {
        fields[9].toLongOrNull() ?: return null
    } else {
        0L
    }
    return try {
        InventoryOfferEntry(
            sessionId = UUID.fromString(fields[0]),
            fromId = UUID.fromString(fields[1]),
            fromName = unbase64(fields[2]),
            text = unbase64(fields[3]),
            assetType = fields[4].toIntOrNull() ?: return null,
            objectId = parseNullableId(fields[5]),
            isTaskOffer = fields[6].toBooleanStrictOrNull() ?: return null,
            bucket = unbase64Bytes(fields[7]),
            answer = OfferAnswerState.valueOf(fields[8]),
            atEpochMs = atEpochMs,
        )
    } catch (e: IllegalArgumentException) {
        // An id that is not a UUID, base64 that does not
        // parse, or an answer name that is not an
        // OfferAnswerState — the line is dropped, never fatal.
        null
    }
}

/** One stored friend line back into a [FriendshipOfferEntry], or null when the line is malformed. */
private fun parseFriendEntry(line: String): FriendshipOfferEntry? {
    val fields = line.split(OFFER_LOG_FIELD_SEPARATOR)
    if (fields.size != FRIEND_ENTRY_FIELD_COUNT && fields.size != FRIEND_ENTRY_LEGACY_FIELD_COUNT) return null
    // A store written before step 174 carries five fields and
    // no arrival time — it reads with atEpochMs 0; a sixth
    // field that is not a long drops the line.
    val atEpochMs = if (fields.size == FRIEND_ENTRY_FIELD_COUNT) {
        fields[5].toLongOrNull() ?: return null
    } else {
        0L
    }
    return try {
        FriendshipOfferEntry(
            sessionId = UUID.fromString(fields[0]),
            fromId = UUID.fromString(fields[1]),
            fromName = unbase64(fields[2]),
            text = unbase64(fields[3]),
            answer = FriendAnswerState.valueOf(fields[4]),
            atEpochMs = atEpochMs,
        )
    } catch (e: IllegalArgumentException) {
        // An id that is not a UUID, base64 that does not
        // parse, or an answer name that is not a
        // FriendAnswerState — the line is dropped, never fatal.
        null
    }
}

/** One stored invite line back into a [GroupInviteEntry], or null when the line is malformed. */
private fun parseGroupInviteEntry(line: String): GroupInviteEntry? {
    val fields = line.split(OFFER_LOG_FIELD_SEPARATOR)
    if (fields.size != GROUP_INVITE_ENTRY_FIELD_COUNT && fields.size != GROUP_INVITE_ENTRY_LEGACY_FIELD_COUNT) return null
    // A store written before step 174 carries nine fields and
    // no arrival time — it reads with atEpochMs 0; a tenth
    // field that is not a long drops the line.
    val atEpochMs = if (fields.size == GROUP_INVITE_ENTRY_FIELD_COUNT) {
        fields[9].toLongOrNull() ?: return null
    } else {
        0L
    }
    return try {
        GroupInviteEntry(
            sessionId = UUID.fromString(fields[0]),
            groupId = UUID.fromString(fields[1]),
            fromName = unbase64(fields[2]),
            text = unbase64(fields[3]),
            fee = fields[4].toIntOrNull() ?: return null,
            roleId = parseNullableId(fields[5]),
            transactionId = parseNullableId(fields[6]),
            offline = fields[7].toBooleanStrictOrNull() ?: return null,
            answer = GroupInviteAnswerState.valueOf(fields[8]),
            atEpochMs = atEpochMs,
        )
    } catch (e: IllegalArgumentException) {
        // An id that is not a UUID, base64 that does not
        // parse, or an answer name that is not a
        // GroupInviteAnswerState — the line is dropped, never
        // fatal.
        null
    }
}

/**
 * Stored offer entries back into a live log — the entries
 * stand in arrival order, the latest pointer at the last
 * one, the answer states standing so a re-delivered offer
 * for an answered session is dropped by appendIncoming.
 * The unanswered count stays live: a restored offer is an
 * open decision, not history, so the badge is the count of
 * decisions still waiting.
 */
fun restoredOfferLog(entries: List<InventoryOfferEntry>): VrOfferLog {
    val kept = entries.takeLast(OFFER_MAX_ENTRIES)
    return VrOfferLog(
        entries = kept.associateBy { it.sessionId },
        latestSessionId = kept.lastOrNull()?.sessionId,
    )
}

/**
 * Stored friend entries back into a live log — the entries
 * stand in arrival order, the latest pointer at the last
 * one, the answer states standing so a re-delivered offer
 * for an answered session is dropped by appendIncoming.
 * The unanswered count stays live, the offer rule: a
 * restored friendship offer is an open decision, not
 * history.
 */
fun restoredFriendLog(entries: List<FriendshipOfferEntry>): VrFriendLog {
    val kept = entries.takeLast(FRIEND_MAX_ENTRIES)
    return VrFriendLog(
        entries = kept.associateBy { it.sessionId },
        latestSessionId = kept.lastOrNull()?.sessionId,
    )
}

/**
 * Stored invite entries back into a live log — the entries
 * stand in arrival order, the latest pointer at the last
 * one, the answer states standing so a re-delivered
 * invitation for an answered session is dropped by
 * appendIncoming. The unanswered count stays live, the
 * offer rule: a restored invitation is an open decision,
 * not history. An offline invitation's key is its group id
 * (the log key, not the transaction id), so the restore
 * carries it exactly as the log keyed it.
 */
fun restoredGroupInviteLog(entries: List<GroupInviteEntry>): VrGroupInviteLog {
    val kept = entries.takeLast(GROUP_INVITE_MAX_ENTRIES)
    return VrGroupInviteLog(
        entries = kept.associateBy { it.sessionId },
        latestSessionId = kept.lastOrNull()?.sessionId,
    )
}
