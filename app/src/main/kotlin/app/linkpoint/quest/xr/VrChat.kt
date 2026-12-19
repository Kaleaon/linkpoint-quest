package app.linkpoint.quest.xr

import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Outgoing
import java.util.UUID

/**
 * M6 parity, step 1 — in-world chat: receive + log + send
 * (docs/M6-CHAT.md).
 *
 * Pure Kotlin, no Android imports: the chat log the session
 * feed fills from `Incoming.ChatFromSimulator` and the send
 * command the composer will hand the region connect. The wire
 * already exists in the vendored trunk (`Messages.parse`
 * decodes ChatFromSimulator, `Messages.chatFromViewer` builds
 * the send — chatType 0 whisper, 1 normal, 2 shout, channel 0
 * is public chat); this file is only the shell-side shape
 * around it.
 *
 * What a line is: a sender, a text, a kind, and whether it is
 * ours. The kind comes from the wire's chatType (0 whisper, 1
 * normal, 2 shout) — an unknown type still shows as SAY, never
 * dropped, because the grid may grow types we do not know yet.
 * A "/me " prefix on an incoming line renders as EMOTE (the
 * receiving viewer renders it — the prefix is the wire's own
 * convention, kept verbatim when we send one). Object chat
 * (sourceType != agent) shows with the object's name, which
 * the simulator puts in fromName; nothing here filters by
 * source — the wearer sees what the region says. Every line
 * also carries when it arrived ([ChatLine.atEpochMs], epoch
 * millis — M6 step 160, docs/M6-CHAT-EXPORT.md): the flat
 * viewer's plain-text export prints a timestamp per line, and
 * a log that never recorded arrival times could not print one
 * honestly. 0 means no time was recorded — only a line
 * restored from a store written before this step, or a local
 * notice, ever reads 0; the export prints those as
 * "[unknown]", never a stamped time it did not observe.
 *
 * Honesty rules, all harness-checked:
 * - A blank message appends no line (there is nothing to show).
 * - A blank sender reads as "Resident" — the same fallback the
 *   nameplates use (docs/M5-SOCIAL.md) — never a UUID fragment,
 *   never a name the grid did not give us.
 * - Our own send is logged at once by [VrChatLog.appendOwn],
 *   and the simulator's echo of it is dropped by
 *   [VrChatLog.appendIncoming] when it matches the last own
 *   line — one line per send, never a doubled echo. The echo
 *   is recognised by sender + text + kind, and only when the
 *   last line is our own: someone else saying the same words
 *   still shows.
 * - The log caps at [CHAT_MAX_LINES] lines, oldest dropped —
 *   a busy region never grows the log without bound.
 * - Send parsing interprets the three commands this step
 *   knows — /shout, /whisper, /me — plus the channel form
 *   "/<digits> <text>", which sends the text on that channel
 *   (Lumiya's SendLocalChatMessage rule — M6 step 158,
 *   docs/M6-CHAT-CHANNEL.md) — and passes anything else
 *   through verbatim as SAY. The trunk's composer slash
 *   commands (/tp, /home, /follow — trunk c1c850b5) are viewer
 *   commands, not chat, and are NOT interpreted here: "/tp
 *   home" typed in VR goes out as the chat text "/tp home",
 *   which is what the wearer typed. A command with no text
 *   after it sends nothing — including a bare "/5".
 *
 * NOT in this step: the chat panel view + composer (the VR
 * keyboard is tied to the login form's fields today, and the
 * panel hides on login success — showing chat after login
 * needs the panel re-summonable, which is step 2's design).
 * The flat status line names the latest line meanwhile
 * (QuestVrActivity.chatLine), and [VrChatLog.unread] is the
 * count the panel will clear.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** At most this many lines are kept; the oldest drops off. */
const val CHAT_MAX_LINES: Int = 50

/** What a blank sender reads as — the nameplate fallback, never a UUID fragment. */
const val CHAT_FALLBACK_SENDER: String = "Resident"

/** The public chat channel (ChatFromViewer channel 0). */
const val CHAT_CHANNEL_PUBLIC: Int = 0

/** The wire chat types (Messages.chatFromViewer): 0 whisper, 1 normal, 2 shout. */
const val CHAT_TYPE_WHISPER: Int = 0
const val CHAT_TYPE_SAY: Int = 1
const val CHAT_TYPE_SHOUT: Int = 2

/** One chat kind: what the line is, and how it renders. */
enum class ChatKind {
    /** Normal chat (chatType 1). */
    SAY,
    /** Whisper (chatType 0). */
    WHISPER,
    /** Shout (chatType 2). */
    SHOUT,
    /** "/me ..." — an action, not a quote. */
    EMOTE,
    /** A local notice (never from the grid). */
    SYSTEM,
}

/** One chat line: who said it, what they said, how, and whether it is ours. */
data class ChatLine(
    val sender: String,
    val text: String,
    val kind: ChatKind,
    /** True when the line is our own send (or its echo, before the dedup drops it). */
    val own: Boolean,
    /**
     * When the line arrived, epoch millis (M6 step 160 — the
     * export's timestamp). 0 means no time was recorded: a
     * line restored from a store written before this step, or
     * a local notice, which the appends below never stamp.
     */
    val atEpochMs: Long = 0L,
    /**
     * The speaker's agent id (M6 step 172 — the profile tap):
     * stamped at append for a resident's line, null for a
     * scripted object's line (its source id is an object,
     * never a resident), for a simulator system line, for a
     * local notice, and for a line restored from a store
     * written before this step. A tap on a line with an id
     * opens the speaker's profile; a line without one is
     * read, not pressed.
     */
    val senderId: UUID? = null,
) {
    /**
     * The id a profile tap opens for this line, or null when
     * the line has no resident to open: no id at all, or the
     * zero UUID a simulator system line carries — never a
     * profile request for nobody.
     */
    val profileId: UUID?
        get() = if (senderId != null && senderId != UUID(0, 0)) senderId else null
    /**
     * "Pyn: hello", "Pyn (whisper): hello", "Pyn (shout): hello",
     * "Pyn waves" for an emote, "— Chat cleared" for a system
     * line. An own line renders with our name, like anyone else's.
     */
    fun describe(): String = when (kind) {
        ChatKind.SAY -> "$sender: $text"
        ChatKind.WHISPER -> "$sender (whisper): $text"
        ChatKind.SHOUT -> "$sender (shout): $text"
        ChatKind.EMOTE -> "$sender $text"
        ChatKind.SYSTEM -> "— $text"
    }

    // M6 step 501: nearby chat includes whispers
    // and script-channel lines — its text never
    // rides a toString into a log or bug report;
    // sender, kind, own flag, timestamp and
    // sender id stay.
    override fun toString(): String =
        "ChatLine(sender=<redacted>, text=<redacted>, " +
            "kind=$kind, own=$own, atEpochMs=$atEpochMs, " +
            "senderId=$senderId)"
}

/**
 * The chat log: the lines in arrival order (oldest first) and
 * how many incoming lines arrived since the last read. Immutable
 * value — every append returns the new log, so the activity can
 * hold it in one @Volatile var across the region scope and the
 * UI thread.
 */
data class VrChatLog(
    val lines: List<ChatLine> = emptyList(),
    /** Incoming lines since [markRead]; own lines never count. */
    val unread: Int = 0,
) {
    // M6 step 522: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "VrChatLog(lines=<redacted:${lines.size}>, " +
            "unread=$unread)"

    /** The latest line, or null when the log is empty. */
    val lastLine: ChatLine? get() = lines.lastOrNull()

    /**
     * One simulator chat line, from the decoded
     * [Incoming.ChatFromSimulator]. Returns this log unchanged
     * when the message is blank, and when the line is the echo
     * of our own last send (same sender + text + kind, last
     * line own) — the send was already logged by [appendOwn].
     * Otherwise appends the line (capped at [CHAT_MAX_LINES])
     * and counts one unread.
     */
    fun appendIncoming(
        m: Incoming.ChatFromSimulator,
        ownAgentId: UUID?,
        /** When the line arrived — the caller stamps it (the activity passes the arrival time); the default is now. */
        nowMs: Long = System.currentTimeMillis(),
    ): VrChatLog {
        val raw = m.message
        if (raw.isBlank()) return this
        val sender = m.fromName.ifBlank { CHAT_FALLBACK_SENDER }
        val own = ownAgentId != null && m.sourceId == ownAgentId
        val (kind, text) = parseIncoming(raw, m.chatType)
        // The speaker's id rides the line (M6 step 172): a
        // resident's line only — the wire's sourceType table
        // is 0 system, 1 agent, 2 object (the base's
        // ViewerSession.chatMuted reads it the same way, and
        // its `sourceType == 2` branch names the object kind),
        // so an object's line and a system line carry no id
        // and their taps stay read-only.
        val senderId = if (m.sourceType == 1) m.sourceId else null
        val line = ChatLine(sender, text, kind, own, atEpochMs = nowMs, senderId = senderId)
        val last = lines.lastOrNull()
        if (own && last != null && last.own && last.sender == sender &&
            last.text == text && last.kind == kind
        ) {
            return this
        }
        return append(line, countUnread = true)
    }

    /**
     * Our own send, logged at once so the wearer sees it
     * without waiting for the simulator's echo (which
     * [appendIncoming] then drops). The line carries our avatar
     * name; a blank name reads as [CHAT_FALLBACK_SENDER].
     * The echo dedup compares sender + text + kind, never the
     * arrival time — a restored own line stamped in a prior
     * session still drops its echo this login.
     */
    fun appendOwn(
        send: ChatSend,
        ownName: String,
        /** When the send went out — the caller stamps it; the default is now. */
        nowMs: Long = System.currentTimeMillis(),
        /**
         * Our own agent id (M6 step 172 — the profile tap): an
         * own line opens our own profile on a tap, like any
         * resident's line. Null when the caller does not know
         * it, and the line reads without an id.
         */
        ownAgentId: UUID? = null,
    ): VrChatLog {
        val sender = ownName.ifBlank { CHAT_FALLBACK_SENDER }
        return append(ChatLine(sender, send.text, send.kind, own = true, atEpochMs = nowMs, senderId = ownAgentId), countUnread = false)
    }

    /** A local notice (never from the grid) — a system line, no unread. */
    fun appendSystem(text: String): VrChatLog {
        if (text.isBlank()) return this
        return append(ChatLine(CHAT_FALLBACK_SENDER, text.trim(), ChatKind.SYSTEM, own = false), countUnread = false)
    }

    /** All lines read — the count clears, the lines stay. */
    fun markRead(): VrChatLog = copy(unread = 0)

    /** The log emptied (a disconnect clears it — a new region is a new conversation). */
    fun clear(): VrChatLog = EMPTY

    private fun append(line: ChatLine, countUnread: Boolean): VrChatLog {
        val kept = (lines + line).takeLast(CHAT_MAX_LINES)
        return copy(lines = kept, unread = if (countUnread) unread + 1 else unread)
    }

    companion object {
        val EMPTY = VrChatLog()
    }
}

/**
 * A chat line split from an incoming message: the "/me "
 * prefix becomes EMOTE with the prefix stripped; any other
 * text keeps the wire's chatType (0 whisper, 1 normal, 2
 * shout — anything else reads as SAY, never dropped).
 */
private fun parseIncoming(message: String, chatType: Int): Pair<ChatKind, String> {
    val trimmed = message.trim()
    if (trimmed.startsWith("/me ")) {
        val rest = trimmed.removePrefix("/me ").trim()
        if (rest.isNotEmpty()) return ChatKind.EMOTE to rest
    }
    val kind = when (chatType) {
        CHAT_TYPE_WHISPER -> ChatKind.WHISPER
        CHAT_TYPE_SHOUT -> ChatKind.SHOUT
        else -> ChatKind.SAY
    }
    return kind to trimmed
}

/**
 * One send: the text to log, its kind, and the wire values it
 * maps to. [sentText] is what actually goes on the wire — an
 * emote keeps its "/me " prefix so other viewers render it;
 * every other kind sends the text as-is.
 */
data class ChatSend(
    val text: String,
    val kind: ChatKind,
    val chatType: Int,
    val channel: Int = CHAT_CHANNEL_PUBLIC,
) {
    // M6 step 501: the unsent chat line — a whisper
    // or a script-channel command as readily as a
    // say — stands redacted; kind, chat type and
    // channel stay.
    override fun toString(): String =
        "ChatSend(text=<redacted>, kind=$kind, " +
            "chatType=$chatType, channel=$channel)"

    /** What goes on the wire (an emote keeps its "/me " prefix). */
    val sentText: String get() = if (kind == ChatKind.EMOTE) "/me $text" else text

    /** The ChatFromViewer message for this send (reliable;
     * channel 0 is public chat; any other channel is script
     * traffic — a channel send is never logged as an own line,
     * see docs/M6-CHAT-CHANNEL.md). */
    fun toOutgoing(agentId: UUID, sessionId: UUID): Outgoing =
        Messages.chatFromViewer(agentId, sessionId, sentText, chatType, channel)

    companion object {
        /**
         * Parse raw composer text into a send, or null when
         * there is nothing to send: blank text, or a known
         * command with no text after it ("/shout", "/me",
         * "/5"). "/shout <text>" → SHOUT, "/whisper <text>" →
         * WHISPER, "/me <text>" → EMOTE, "/<digits> <text>"
         * → the text as SAY on that channel ([channelSendOf]);
         * anything else — plain text, or an unknown
         * "/command ..." — goes out verbatim as SAY.
         */
        fun parse(raw: String): ChatSend? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            channelSendOf(trimmed)?.let { return it }
            if (isBareChannel(trimmed)) return null
            val (command, rest) = splitCommand(trimmed)
            return when (command) {
                "/shout" -> rest?.let { ChatSend(it, ChatKind.SHOUT, CHAT_TYPE_SHOUT) }
                "/whisper" -> rest?.let { ChatSend(it, ChatKind.WHISPER, CHAT_TYPE_WHISPER) }
                "/me" -> rest?.let { ChatSend(it, ChatKind.EMOTE, CHAT_TYPE_SAY) }
                else -> ChatSend(trimmed, ChatKind.SAY, CHAT_TYPE_SAY)
            }
        }

        /**
         * The channel form "/<digits> <text>" (M6 step 158 —
         * docs/M6-CHAT-CHANNEL.md): Lumiya's
         * SendLocalChatMessage rule — the leading digits
         * after the slash are the channel, the rest is the
         * text, sent as SAY on that channel. No space is
         * needed after the digits ("/5hello" sends "hello"
         * on channel 5); a bare "/5" sends nothing, the same
         * empty-send rule as a bare "/shout" — enforced by
         * [isBareChannel], since a null here also means "not
         * a channel form" and would otherwise fall through
         * to the verbatim SAY. A token with no
         * digits after the slash ("/-1") or a number too big
         * for an Int is not a channel form at all — null
         * here, and the caller falls through to the verbatim
         * SAY, exactly as Lumiya's failed parseInt leaves
         * the text untouched on channel 0. A non-digit after
         * the digits is just text: "/5x hello" sends
         * "x hello" on channel 5.
         */
        private fun channelSendOf(trimmed: String): ChatSend? {
            if (!trimmed.startsWith("/")) return null
            var end = 1
            while (end < trimmed.length && trimmed[end].isDigit()) end++
            if (end == 1) return null
            val channel = trimmed.substring(1, end).toIntOrNull() ?: return null
            val text = trimmed.substring(end).trim()
            if (text.isEmpty()) return null
            return ChatSend(text, ChatKind.SAY, CHAT_TYPE_SAY, channel)
        }

        /**
         * A bare channel form "/<digits>" with no text after
         * it: [channelSendOf] returns null for it — the same
         * empty-send rule as a bare "/shout" — but a null
         * there also means "not a channel form", so without
         * this check the caller would fall through to the
         * verbatim SAY and send "/5" as public chat. A number
         * too big for an Int is not a bare channel either —
         * Lumiya's failed parseInt leaves it as public text.
         */
        private fun isBareChannel(trimmed: String): Boolean {
            if (!trimmed.startsWith("/")) return false
            var end = 1
            while (end < trimmed.length && trimmed[end].isDigit()) end++
            return end > 1 && end == trimmed.length &&
                trimmed.substring(1, end).toIntOrNull() != null
        }

        /**
         * Split "/command rest" into the command and the rest
         * (null when there is no rest, or the rest is blank).
         * Plain text returns (null, the whole text) — the
         * caller treats a null command as SAY.
         */
        private fun splitCommand(trimmed: String): Pair<String?, String?> {
            if (!trimmed.startsWith("/")) return null to trimmed
            val space = trimmed.indexOf(' ')
            if (space < 0) return trimmed to null
            val rest = trimmed.substring(space + 1).trim()
            return trimmed.substring(0, space) to rest.ifEmpty { null }
        }
    }
}
