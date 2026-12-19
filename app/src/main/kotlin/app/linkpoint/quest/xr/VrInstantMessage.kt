package app.linkpoint.quest.xr

import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Outgoing
import java.util.UUID

/**
 * M6 parity, step 3 — instant messages: receive + log + send
 * (docs/M6-CHAT.md).
 *
 * Pure Kotlin, no Android imports: the per-correspondent IM
 * threads the session feed fills from `Incoming
 * .InstantMessage` and the send command a reply composer will
 * hand the region connect. The wire already exists in the
 * vendored trunk (`Messages.parse` decodes
 * ImprovedInstantMessage, `Messages.instantMessage` builds the
 * send — dialog 0 is a 1:1 message from an agent, the session
 * id the deterministic XOR of the two agent ids); this file is
 * only the shell-side shape around it.
 *
 * What an IM is: a 1:1 message (dialog
 * [ImDialog.MESSAGE_FROM_AGENT]) between us and one other
 * resident, kept in that resident's thread. Every other dialog
 * is NOT a 1:1 chat line and is never logged here: a group
 * session (SESSION_SEND, 17) is a group conversation, an
 * inventory offer (4) / friendship offer (38) / group
 * invitation (3) is an offer with its own accept/decline flow,
 * a typing notice (41/42) is presence, not text — logging any
 * of them as chat would invent a conversation that does not
 * exist. Those are later M6 steps, each with its own model.
 *
 * Honesty rules, all harness-checked:
 * - A blank message appends no line (there is nothing to show).
 * - A blank sender reads as "Resident" — the same fallback the
 *   chat log and the nameplates use (docs/M6-CHAT.md,
 *   docs/M5-SOCIAL.md) — never a UUID fragment, never a name
 *   the grid did not give us. A thread whose first message came
 *   nameless upgrades to the real name when a later message
 *   carries one.
 * - Our own send is logged at once by [VrImLog.appendOwn],
 *   and an incoming line that duplicates our last own line in
 *   the same thread is dropped — the simulator does not
 *   normally echo our IMs back (unlike public chat), so the
 *   dedup is defensive, for a relay that does.
 * - A message we sent from another viewer logged in as us
 *   (fromAgentId == our id) lands in the recipient's thread as
 *   an own line — the peer is the toAgentId, not us — and never
 *   opens a thread with ourselves.
 * - Each thread caps at [IM_MAX_LINES_PER_THREAD] lines,
 *   oldest dropped — a busy correspondent never grows the log
 *   without bound. The offline flag (an IM delivered on login
 *   after we were offline) changes nothing about the logging:
 *   it is still a message from that resident, in that thread.
 *
 * NOT in this step: the IM thread view + reply composer (the
 * wearer cannot pick a thread or type a reply in VR yet — that
 * is step 4, on the same panel the chat view rides). The flat
 * status line names the latest IM meanwhile (QuestVrActivity
 * .imLine), and [VrImLog.totalUnread] is the count the panel
 * will clear.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** At most this many lines are kept per thread; the oldest drops off. */
const val IM_MAX_LINES_PER_THREAD: Int = 50

/** One instant-message line: who sent it, what they said, whether it is ours. */
data class ImLine(
    val senderName: String,
    val text: String,
    /** True when the line is our own send (or a copy of it arriving from another viewer). */
    val own: Boolean,
    /**
     * When the line arrived, epoch millis (M6 step 161 —
     * the export's timestamp, docs/M6-IM-GROUP-EXPORT.md):
     * the flat viewer's plain-text export prints a timestamp
     * per line, and a log that never recorded arrival times
     * could not print one honestly. 0 means no time was
     * recorded: a line restored from a store written before
     * this step, which the export prints as "[unknown]".
     */
    val atEpochMs: Long = 0L,
) {
    /** "Pyn: hello" — an own line renders with our name, like anyone else's. */
    fun describe(): String = "$senderName: $text"

    // M6 step 499: a 1:1 message is private conversation —
    // its text never rides a toString into a log or bug
    // report; sender, own flag and timestamp stay.
    override fun toString(): String =
        "ImLine(senderName=<redacted>, text=<redacted>, " +
            "own=$own, atEpochMs=$atEpochMs)"
}

/**
 * One 1:1 conversation: the peer, their lines in arrival
 * order (oldest first), and how many incoming lines arrived
 * since the thread was last read. Immutable value — every
 * append returns the new thread, so the log can hold it in one
 * volatile swap across the region scope and the UI thread.
 */
data class ImThread(
    val peerId: UUID,
    val peerName: String,
    val lines: List<ImLine> = emptyList(),
    /** Incoming lines since [markRead]; own lines never count. */
    val unread: Int = 0,
) {
    // M6 step 522: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "ImThread(peerId=$peerId, peerName=<redacted>, " +
            "lines=<redacted:${lines.size}>, unread=$unread)"

    /** The latest line, or null when the thread is empty. */
    val lastLine: ImLine? get() = lines.lastOrNull()

    /**
     * One incoming 1:1 message, from the decoded [Incoming
     * .InstantMessage]. Returns this thread unchanged when the
     * dialog is not a 1:1 message, when the message is blank,
     * and when the line duplicates our last own line in this
     * thread (same text, last line own) — the send was already
     * logged by [appendOwn]. Otherwise appends the line
     * (capped at [IM_MAX_LINES_PER_THREAD]) and counts one
     * unread. The caller routes by peer: this thread only ever
     * sees messages for its own peerId.
     */
    fun appendIncoming(
        m: Incoming.InstantMessage,
        ownAgentId: UUID?,
        /** When the line arrived — the caller stamps it; the default is now (the step-160 idiom). */
        nowMs: Long = System.currentTimeMillis(),
    ): ImThread {
        if (m.dialog != ImDialog.MESSAGE_FROM_AGENT) return this
        if (m.message.isBlank()) return this
        val own = ownAgentId != null && m.fromAgentId == ownAgentId
        val sender = m.fromName.ifBlank { CHAT_FALLBACK_SENDER }
        val line = ImLine(sender, m.message.trim(), own, atEpochMs = nowMs)
        val last = lines.lastOrNull()
        if (own && last != null && last.own && last.text == line.text) {
            return this
        }
        return append(line, countUnread = true)
    }

    /**
     * Our own send to this peer, logged at once so the wearer
     * sees it without waiting for anything from the grid (which
     * does not echo IMs back). The line carries our avatar
     * name; a blank name reads as [CHAT_FALLBACK_SENDER].
     */
    fun appendOwn(
        text: String,
        ownName: String,
        /** When the send went out — the caller stamps it; the default is now. */
        nowMs: Long = System.currentTimeMillis(),
    ): ImThread {
        if (text.isBlank()) return this
        val sender = ownName.ifBlank { CHAT_FALLBACK_SENDER }
        return append(ImLine(sender, text.trim(), own = true, atEpochMs = nowMs), countUnread = false)
    }

    /** All lines in this thread read — the count clears, the lines stay. */
    fun markRead(): ImThread = copy(unread = 0)

    private fun append(line: ImLine, countUnread: Boolean): ImThread {
        val kept = (lines + line).takeLast(IM_MAX_LINES_PER_THREAD)
        return copy(lines = kept, unread = if (countUnread) unread + 1 else unread)
    }

    companion object {
        /** A thread with no lines yet, named by the peer's name (or "Resident" when blank). */
        fun forPeer(peerId: UUID, peerName: String): ImThread =
            ImThread(peerId, peerName.ifBlank { CHAT_FALLBACK_SENDER })
    }
}

/**
 * The IM log: one thread per correspondent, keyed by agent id,
 * plus which thread spoke last. Immutable value — every append
 * returns the new log, so the activity can hold it in one
 * @Volatile var across the region scope and the UI thread.
 */
data class VrImLog(
    val threads: Map<UUID, ImThread> = emptyMap(),
    /** The peer of the most recently appended line, or null when the log is empty. */
    val latestPeerId: UUID? = null,
) {
    // M6 step 522: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "VrImLog(threads=<redacted:${threads.size}>, " +
            "latestPeerId=$latestPeerId, " +
            "totalUnread=$totalUnread)"

    /** Incoming lines across all threads since the last read; own lines never count. */
    val totalUnread: Int get() = threads.values.sumOf { it.unread }

    /** The latest line anywhere, or null when the log is empty. */
    val latestLine: ImLine? get() = latestPeerId?.let { threads[it]?.lastLine }

    /** The thread that spoke last, or null when the log is empty. */
    val latestThread: ImThread? get() = latestPeerId?.let { threads[it] }

    /** One correspondent's thread, or null when they have never messaged (or been messaged). */
    fun thread(peerId: UUID): ImThread? = threads[peerId]

    /**
     * One incoming 1:1 message, from the decoded [Incoming
     * .InstantMessage]. Returns this log unchanged when the
     * dialog is not a 1:1 message or the message is blank.
     * Otherwise routes it to its thread — the peer is the
     * sender, except for a message we sent from another viewer
     * (fromAgentId == our id), whose peer is the recipient —
     * and that thread becomes the latest. A thread whose peer
     * name is still the "Resident" fallback upgrades to the
     * real name when the message carries one.
     */
    fun appendIncoming(
        m: Incoming.InstantMessage,
        ownAgentId: UUID?,
        /** When the line arrived — the caller stamps it; the default is now. */
        nowMs: Long = System.currentTimeMillis(),
    ): VrImLog {
        if (m.dialog != ImDialog.MESSAGE_FROM_AGENT) return this
        if (m.message.isBlank()) return this
        val own = ownAgentId != null && m.fromAgentId == ownAgentId
        val peerId = if (own) m.toAgentId else m.fromAgentId
        val existing = threads[peerId]
        val thread = existing ?: ImThread.forPeer(
            peerId,
            if (own) CHAT_FALLBACK_SENDER else m.fromName,
        )
        val named = if (!own && m.fromName.isNotBlank() && thread.peerName == CHAT_FALLBACK_SENDER) {
            thread.copy(peerName = m.fromName)
        } else {
            thread
        }
        val updated = named.appendIncoming(m, ownAgentId, nowMs)
        if (updated === named) return this
        return copy(threads = threads + (peerId to updated), latestPeerId = peerId)
    }

    /**
     * Our own send to a peer, logged at once in their thread
     * (created when they have never messaged — the peer name
     * is what the caller knows, or "Resident" when blank).
     * A blank text logs nothing.
     */
    fun appendOwn(
        toId: UUID,
        toName: String,
        text: String,
        ownName: String,
        /** When the send went out — the caller stamps it; the default is now. */
        nowMs: Long = System.currentTimeMillis(),
    ): VrImLog {
        if (text.isBlank()) return this
        val existing = threads[toId]
        val thread = existing ?: ImThread.forPeer(toId, toName)
        val updated = thread.appendOwn(text, ownName, nowMs)
        return copy(threads = threads + (toId to updated), latestPeerId = toId)
    }

    /** One thread read — its count clears, the lines stay, the other threads untouched. */
    fun markRead(peerId: UUID): VrImLog {
        val thread = threads[peerId] ?: return this
        if (thread.unread == 0) return this
        return copy(threads = threads + (peerId to thread.markRead()))
    }

    /**
     * The thread for a peer, created empty when they have never
     * messaged (or been messaged) — the radar view's tap-to-IM
     * (M6 step 27) opens the thread so the wearer can write
     * first. Returns this log unchanged when the thread already
     * exists, and never touches [latestPeerId]: an empty thread
     * the wearer opened is not the thread that spoke last. A
     * later incoming line still appends into it, and the first
     * own send still logs through [appendOwn].
     */
    fun ensureThread(peerId: UUID, peerName: String): VrImLog {
        if (threads.containsKey(peerId)) return this
        return copy(threads = threads + (peerId to ImThread.forPeer(peerId, peerName)))
    }

    /** All threads read — the counts clear, the lines stay. */
    fun markAllRead(): VrImLog {
        if (totalUnread == 0) return this
        return copy(threads = threads.mapValues { (_, t) -> t.markRead() })
    }

    /** The log emptied (a disconnect clears it — a new region is a new conversation). */
    fun clear(): VrImLog = EMPTY

    companion object {
        val EMPTY = VrImLog()
    }
}

/**
 * One IM send: the peer, the text, and the wire values it
 * maps to. The session id is the deterministic XOR of the two
 * agent ids (`Messages.imSessionId`) — the same session the
 * peer's replies arrive on — and the dialog is
 * [ImDialog.MESSAGE_FROM_AGENT]; the fromName is our avatar
 * name, carried on the wire so the peer's viewer can show it.
 */
data class ImSend(
    val toId: UUID,
    val toName: String,
    val text: String,
) {
    // M6 step 499: the unsent reply is private too — its
    // text stands redacted; recipient stays.
    override fun toString(): String =
        "ImSend(toId=$toId, toName=<redacted>, text=<redacted>)"

    /** The ImprovedInstantMessage for this send (reliable, dialog 0). */
    fun toOutgoing(agentId: UUID, sessionId: UUID, fromName: String): Outgoing =
        Messages.instantMessage(agentId, sessionId, fromName, toId, text)

    companion object {
        /**
         * Parse raw composer text into a send, or null when
         * there is nothing to send: blank text. IMs carry no
         * slash commands — "/shout hello" typed to a peer goes
         * out verbatim as the text "/shout hello", which is
         * what the wearer typed (unlike public chat, where the
         * composer interprets /shout, /whisper and /me).
         */
        fun parse(toId: UUID, toName: String, raw: String): ImSend? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            return ImSend(toId, toName, trimmed)
        }
    }
}
