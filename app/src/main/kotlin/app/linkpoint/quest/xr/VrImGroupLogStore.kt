package app.linkpoint.quest.xr

import java.util.Base64
import java.util.UUID

/**
 * M6 parity, step 154 — the IM threads + group sessions
 * persist per account across logins (docs/M6-IM-GROUP-LOG-PERSIST.md).
 *
 * Pure Kotlin, no Android imports: the step-153 shape for
 * the other two conversation logs. The step-3 / step-5 rule
 * cleared the IM threads and the group sessions on every
 * fresh login, so a returning account's IM view and group
 * view started empty — the same since-login limit the
 * nearby-chat log carried before step 153, and the same
 * answer: the source that exists and is verifiable now is
 * the shell's own prior sessions. This file is the
 * on-device store for both logs — one line per ImLine /
 * GroupLine — and the activity merges the stored rows back
 * on a fresh login, so a returning account's threads and
 * sessions reach back past this login while a new account
 * still starts empty.
 *
 * The wire format is the log's own, not a grid format —
 * the chat store's `|`-separated shape, one line per line,
 * arrival order (oldest first — the order IS the log, so
 * nothing is re-sorted on load):
 *   IM:    peerId | peerName (base64) | sender (base64) | text (base64) | own | atEpochMs
 *   group: sessionId | groupId | groupName (base64) | sender (base64) | text (base64) | own | atEpochMs | senderId
 * — the ids ride bare (a UUID has no `|` in it), the names
 * and the texts base64'd because either can carry the
 * separator and newlines (a chat text can carry anything;
 * the Llsd.kt base64 idiom). The group line's eighth field
 * is the speaker's agent id (M6 step 173 — the profile tap
 * on the group session view's lines): bare, empty when the
 * line has none. The unread count is NOT a field: a restored thread / session always starts read
 * (unread 0) — lines from a prior session are history,
 * never a badge — the step-153 rule. The last field is the
 * line's arrival time, epoch millis (M6 step 161 — the
 * export's timestamp): a store written before this step
 * carries seven group fields, and those lines still read,
 * with a null sender id; a store written before step 161
 * carries six, and those lines still read, with atEpochMs 0
 * — the export prints them as "[unknown]".
 *
 * Bounds: each thread / session keeps its model's cap
 * ([IM_MAX_LINES_PER_THREAD] / [GROUP_MAX_LINES_PER_SESSION],
 * 50), and the store keeps the newest-created
 * [IM_LOG_STORE_MAX_THREADS] threads /
 * [GROUP_LOG_STORE_MAX_SESSIONS] sessions (20 each) — the
 * whole store stays bounded, and a thread created long ago
 * that never spoke again is the one that drops first. A
 * thread's peer name is the last line's peer name (the most
 * current — the live log upgrades a nameless thread's name
 * in place when a later message carries one); a session's
 * group name the same (blank until the grid names it — the
 * next AgentGroupDataUpdate re-names it anyway, so a
 * restored blank name self-heals within the login).
 *
 * A torn or hand-edited store never poisons the logs: the
 * parser drops a malformed line (wrong field count, an id
 * that is not a UUID, a boolean / base64 that does not
 * parse) and keeps the good ones, an empty or blank store
 * parses to no lines, and the parse caps like the serialize
 * so a file that grew past the caps still loads bounded.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many IM threads the on-device store keeps — the newest-created that many, per account. */
const val IM_LOG_STORE_MAX_THREADS: Int = 20

/** How many group sessions the on-device store keeps — the newest-created that many, per account. */
const val GROUP_LOG_STORE_MAX_SESSIONS: Int = 20

/** The stored line's field separator — base64 names / texts never carry it, UUIDs never carry it. */
private const val IM_GROUP_LOG_FIELD_SEPARATOR: String = "|"

/** How many fields a stored IM line carries (M6 step 161 — the sixth is the arrival time). */
private const val IM_LOG_FIELD_COUNT: Int = 6

/** How many fields a store written before step 161 carries — those lines still read, with atEpochMs 0. */
private const val IM_LOG_FIELD_COUNT_LEGACY: Int = 5

/** How many fields a stored group line carries (M6 step 173 — the eighth is the speaker's agent id). */
private const val GROUP_LOG_FIELD_COUNT: Int = 8

/** How many fields a store written before step 173 carries — those lines still read, with a null sender id. */
private const val GROUP_LOG_FIELD_COUNT_LEGACY: Int = 7

/** How many fields a store written before step 161 carries — those lines still read, with atEpochMs 0. */
private const val GROUP_LOG_FIELD_COUNT_LEGACY_PRE161: Int = 6

/**
 * One IM line as stored: the thread it belongs to (its
 * peer id + the peer name as it stood when the line was
 * written) and the line itself. The peer name rides per
 * line so the restore can read the thread's most current
 * name off its last line.
 */
data class StoredImLine(
    val peerId: UUID,
    val peerName: String,
    val senderName: String,
    val text: String,
    val own: Boolean,
    /** When the line arrived, epoch millis — 0 when no time was recorded (M6 step 161). */
    val atEpochMs: Long = 0L,
) {
    // M6 step 502: a stored IM line is private
    // conversation at rest — its text never rides
    // a toString into a log or bug report; ids,
    // names, own flag and timestamp stay. The
    // serialize path reads the field directly.
    override fun toString(): String =
        "StoredImLine(peerId=$peerId, peerName=$peerName, " +
            "senderName=$senderName, text=<redacted>, " +
            "own=$own, atEpochMs=$atEpochMs)"
}

/**
 * One group line as stored: the session it belongs to
 * (its session id + group id + the group name as it stood
 * when the line was written) and the line itself. The
 * group name rides per line so the restore can read the
 * session's most current name off its last line; a blank
 * name stores as an empty base64 field.
 */
data class StoredGroupLine(
    val sessionId: UUID,
    val groupId: UUID,
    val groupName: String,
    val senderName: String,
    val text: String,
    val own: Boolean,
    /** When the line arrived, epoch millis — 0 when no time was recorded (M6 step 161). */
    val atEpochMs: Long = 0L,
    /**
     * The speaker's agent id (M6 step 173 — the profile
     * tap on the group session view's lines): null for a
     * line restored from a store written before this step.
     */
    val senderId: UUID? = null,
) {
    // M6 step 502: a stored group line likewise —
    // text stands redacted; ids, names, own flag,
    // timestamp and sender id stay.
    override fun toString(): String =
        "StoredGroupLine(sessionId=$sessionId, " +
            "groupId=$groupId, groupName=$groupName, " +
            "senderName=$senderName, text=<redacted>, " +
            "own=$own, atEpochMs=$atEpochMs, " +
            "senderId=$senderId)"
}

private fun base64(text: String): String =
    Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))

private fun unbase64(text: String): String =
    String(Base64.getDecoder().decode(text), Charsets.UTF_8)

/** One IM line as one stored line — the six fields in the file's order. */
fun serializeImLine(line: StoredImLine): String = listOf(
    line.peerId.toString(),
    base64(line.peerName),
    base64(line.senderName),
    base64(line.text),
    line.own.toString(),
    line.atEpochMs.toString(),
).joinToString(IM_GROUP_LOG_FIELD_SEPARATOR)

/** One group line as one stored line — the eight fields in the file's order. */
fun serializeGroupLine(line: StoredGroupLine): String = listOf(
    line.sessionId.toString(),
    line.groupId.toString(),
    base64(line.groupName),
    base64(line.senderName),
    base64(line.text),
    line.own.toString(),
    line.atEpochMs.toString(),
    line.senderId?.toString() ?: "",
).joinToString(IM_GROUP_LOG_FIELD_SEPARATOR)

/**
 * An IM log's stored form — one line per ImLine, threads
 * in creation order, each thread's lines in arrival order,
 * capped at [IM_LOG_STORE_MAX_THREADS] threads and
 * [IM_MAX_LINES_PER_THREAD] lines per thread. An empty log
 * stores as an empty string, never a blank line.
 */
fun serializeImLog(log: VrImLog): String {
    val threads = log.threads.values.toList().takeLast(IM_LOG_STORE_MAX_THREADS)
    return threads.flatMap { thread ->
        thread.lines.takeLast(IM_MAX_LINES_PER_THREAD).map { line ->
            StoredImLine(thread.peerId, thread.peerName, line.senderName, line.text, line.own, line.atEpochMs)
        }
    }.joinToString("\n") { serializeImLine(it) }
}

/**
 * A group log's stored form — one line per GroupLine,
 * sessions in creation order, each session's lines in
 * arrival order, capped at [GROUP_LOG_STORE_MAX_SESSIONS]
 * sessions and [GROUP_MAX_LINES_PER_SESSION] lines per
 * session. An empty log stores as an empty string, never a
 * blank line.
 */
fun serializeGroupLog(log: VrGroupLog): String {
    val sessions = log.sessions.values.toList().takeLast(GROUP_LOG_STORE_MAX_SESSIONS)
    return sessions.flatMap { session ->
        session.lines.takeLast(GROUP_MAX_LINES_PER_SESSION).map { line ->
            StoredGroupLine(
                session.sessionId, session.groupId, session.groupName,
                line.senderName, line.text, line.own, line.atEpochMs, line.senderId,
            )
        }
    }.joinToString("\n") { serializeGroupLine(it) }
}

/**
 * Read a stored IM log back — every line a StoredImLine,
 * thread order kept (first-seen), arrival order kept
 * within each thread, capped like the serialize (a
 * hand-edited file that grew past the caps still loads
 * bounded). A malformed line is dropped, never fatal: a
 * torn write or a hand edit costs that line, not the log.
 * Blank text reads as no lines.
 */
fun parseImLines(text: String): List<StoredImLine> {
    if (text.isBlank()) return emptyList()
    val parsed = text.lines().mapNotNull { parseImLine(it) }
    return capImLines(parsed)
}

/**
 * Read a stored group log back — every line a
 * StoredGroupLine, session order kept (first-seen),
 * arrival order kept within each session, capped like the
 * serialize. A malformed line is dropped, never fatal.
 * Blank text reads as no lines.
 */
fun parseGroupLines(text: String): List<StoredGroupLine> {
    if (text.isBlank()) return emptyList()
    val parsed = text.lines().mapNotNull { parseGroupLine(it) }
    return capGroupLines(parsed)
}

/** One stored IM line back into a StoredImLine, or null when the line is malformed. */
private fun parseImLine(line: String): StoredImLine? {
    val fields = line.split(IM_GROUP_LOG_FIELD_SEPARATOR)
    if (fields.size != IM_LOG_FIELD_COUNT && fields.size != IM_LOG_FIELD_COUNT_LEGACY) return null
    return try {
        val peerId = UUID.fromString(fields[0])
        val peerName = unbase64(fields[1])
        val sender = unbase64(fields[2])
        val text = unbase64(fields[3])
        val own = fields[4].toBooleanStrictOrNull() ?: return null
        // A five-field line is a store written before step
        // 161: no arrival time was recorded, so the line
        // reads 0 and the export prints it "[unknown]".
        val atEpochMs = if (fields.size == IM_LOG_FIELD_COUNT) {
            fields[5].toLongOrNull() ?: return null
        } else {
            0L
        }
        StoredImLine(peerId, peerName, sender, text, own, atEpochMs)
    } catch (e: IllegalArgumentException) {
        // An id that is not a UUID, or base64 that does not
        // parse — the line is dropped, never fatal.
        null
    }
}

/** One stored group line back into a StoredGroupLine, or null when the line is malformed. */
private fun parseGroupLine(line: String): StoredGroupLine? {
    val fields = line.split(IM_GROUP_LOG_FIELD_SEPARATOR)
    if (fields.size != GROUP_LOG_FIELD_COUNT &&
        fields.size != GROUP_LOG_FIELD_COUNT_LEGACY &&
        fields.size != GROUP_LOG_FIELD_COUNT_LEGACY_PRE161
    ) return null
    return try {
        val sessionId = UUID.fromString(fields[0])
        val groupId = UUID.fromString(fields[1])
        val groupName = unbase64(fields[2])
        val sender = unbase64(fields[3])
        val text = unbase64(fields[4])
        val own = fields[5].toBooleanStrictOrNull() ?: return null
        // A six-field line is a store written before step
        // 161: no arrival time was recorded, so the line
        // reads 0 and the export prints it "[unknown]".
        val atEpochMs = if (fields.size == GROUP_LOG_FIELD_COUNT_LEGACY_PRE161) {
            0L
        } else {
            fields[6].toLongOrNull() ?: return null
        }
        // An eight-field line carries the speaker's id (M6
        // step 173): empty reads as no id, and a field that
        // is neither empty nor a UUID drops the line, like
        // any malformed field. A seven- or six-field line is
        // a store written before this step, and reads with
        // a null id — a tap on one is read-only.
        val senderId = if (fields.size == GROUP_LOG_FIELD_COUNT) {
            val raw = fields[7]
            if (raw.isEmpty()) null else UUID.fromString(raw)
        } else {
            null
        }
        StoredGroupLine(sessionId, groupId, groupName, sender, text, own, atEpochMs, senderId)
    } catch (e: IllegalArgumentException) {
        // An id that is not a UUID, or base64 that does not
        // parse — the line is dropped, never fatal.
        null
    }
}

/**
 * The store's caps on a flat IM line list: threads in
 * first-seen order, each thread's lines in arrival order,
 * newest-created [IM_LOG_STORE_MAX_THREADS] threads, newest
 * [IM_MAX_LINES_PER_THREAD] lines per thread. Grouping is
 * by peer id, so lines for one peer stay together even
 * when a hand edit interleaved them.
 */
private fun capImLines(lines: List<StoredImLine>): List<StoredImLine> {
    val byPeer = LinkedHashMap<UUID, MutableList<StoredImLine>>()
    for (line in lines) {
        byPeer.getOrPut(line.peerId) { mutableListOf() }.add(line)
    }
    return byPeer.entries.toList().takeLast(IM_LOG_STORE_MAX_THREADS).flatMap { (_, peerLines) ->
        peerLines.takeLast(IM_MAX_LINES_PER_THREAD)
    }
}

/**
 * The store's caps on a flat group line list: sessions in
 * first-seen order, each session's lines in arrival order,
 * newest-created [GROUP_LOG_STORE_MAX_SESSIONS] sessions,
 * newest [GROUP_MAX_LINES_PER_SESSION] lines per session.
 */
private fun capGroupLines(lines: List<StoredGroupLine>): List<StoredGroupLine> {
    val bySession = LinkedHashMap<UUID, MutableList<StoredGroupLine>>()
    for (line in lines) {
        bySession.getOrPut(line.sessionId) { mutableListOf() }.add(line)
    }
    return bySession.entries.toList().takeLast(GROUP_LOG_STORE_MAX_SESSIONS).flatMap { (_, sessionLines) ->
        sessionLines.takeLast(GROUP_MAX_LINES_PER_SESSION)
    }
}

/**
 * Stored IM lines back into a live log — one thread per
 * peer, in first-seen order, each thread's lines standing
 * in arrival order, the thread's name the last line's peer
 * name (the most current — the live log upgrades a
 * nameless thread's name in place when a later message
 * carries one). The unread count starts at zero: lines
 * from a prior session are history, never a badge. The
 * echo dedup still holds on the restored log: an echo
 * arriving for a restored own last line is dropped by
 * [ImThread.appendIncoming], because the send was already
 * logged before the login ended.
 */
fun restoredImLog(lines: List<StoredImLine>): VrImLog {
    val capped = capImLines(lines)
    val byPeer = LinkedHashMap<UUID, MutableList<StoredImLine>>()
    for (line in capped) {
        byPeer.getOrPut(line.peerId) { mutableListOf() }.add(line)
    }
    var log = VrImLog.EMPTY
    for ((peerId, peerLines) in byPeer) {
        val peerName = peerLines.last().peerName.ifBlank { CHAT_FALLBACK_SENDER }
        val thread = ImThread(
            peerId = peerId,
            peerName = peerName,
            lines = peerLines.map { ImLine(it.senderName, it.text, it.own, atEpochMs = it.atEpochMs) },
            unread = 0,
        )
        log = log.copy(
            threads = log.threads + (peerId to thread),
            latestPeerId = peerId,
        )
    }
    return log
}

/**
 * Stored group lines back into a live log — one session per
 * session id, in first-seen order, each session's lines
 * standing in arrival order, the session's group name the
 * last line's group name (blank until the grid names it —
 * the next AgentGroupDataUpdate re-names it anyway). The
 * unread count starts at zero: lines from a prior session
 * are history, never a badge. The echo dedup still holds
 * on the restored log: an echo arriving for a restored own
 * last line is dropped by [GroupSession.appendIncoming],
 * because the send was already logged before the login
 * ended.
 */
fun restoredGroupLog(lines: List<StoredGroupLine>): VrGroupLog {
    val capped = capGroupLines(lines)
    val bySession = LinkedHashMap<UUID, MutableList<StoredGroupLine>>()
    for (line in capped) {
        bySession.getOrPut(line.sessionId) { mutableListOf() }.add(line)
    }
    var log = VrGroupLog.EMPTY
    for ((sessionId, sessionLines) in bySession) {
        val last = sessionLines.last()
        val session = GroupSession(
            sessionId = sessionId,
            groupId = last.groupId,
            groupName = last.groupName,
            lines = sessionLines.map { GroupLine(it.senderName, it.text, it.own, atEpochMs = it.atEpochMs, senderId = it.senderId) },
            unread = 0,
        )
        log = log.copy(
            sessions = log.sessions + (sessionId to session),
            latestSessionId = sessionId,
        )
    }
    return log
}
