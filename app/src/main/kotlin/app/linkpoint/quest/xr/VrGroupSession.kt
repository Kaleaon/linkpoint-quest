package app.linkpoint.quest.xr

import app.linkpoint.core.model.GroupInfo
import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Outgoing
import java.util.UUID

/**
 * M6 parity, step 5 — group sessions: receive + log + send
 * (docs/M6-CHAT.md).
 *
 * Pure Kotlin, no Android imports: the per-session group chat
 * log the session feed fills from `Incoming.InstantMessage`
 * and the send command a reply composer will hand the region
 * connect. The wire already exists in the vendored trunk
 * (`Messages.parse` decodes ImprovedInstantMessage,
 * `Messages.instantMessage` builds the send — dialog
 * [ImDialog.SESSION_SEND] is a message in a group session);
 * this file is only the shell-side shape around it.
 *
 * What a group session is: a conversation in a group, keyed
 * by the wire session id ([Incoming.InstantMessage.sessionId])
 * — the id the simulator put on the session, which for a
 * group session is the group id in practice, but the log
 * never assumes it: the group id is recorded separately from
 * [Incoming.InstantMessage.toAgentId] (the message is
 * addressed to the group), and the send carries both
 * explicitly. Every other dialog is NOT a group chat line and
 * is never logged here: a 1:1 message (MESSAGE_FROM_AGENT,
 * 0) belongs to its peer thread, a group notice (32) is a
 * notice with its own flow, an inventory / friendship offer
 * (4 / 38) has its own accept/decline flow, a typing notice
 * (41/42) is presence, not text, and a session start (15) or
 * leave (18) is membership, not a line — logging any of them
 * as chat would invent a conversation that does not exist.
 * Those are later M6 steps, each with its own model.
 *
 * Honesty rules, all harness-checked:
 * - A blank message appends no line (there is nothing to show).
 * - A blank speaker reads as "Resident" — the same fallback
 *   the chat log, the nameplates and the 1:1 threads use
 *   (docs/M6-CHAT.md, docs/M5-SOCIAL.md) — never a UUID
 *   fragment, never a name the grid did not give us.
 * - The session's name is blank until the grid gives it to
 *   us (the wearer's group list, from AgentGroupDataUpdate —
 *   the resolution step is owed, not invented here); the
 *   display label meanwhile is [GROUP_FALLBACK_NAME]
 *   ("Group chat"), a label, not a name claim — the stored
 *   name stays blank so a real name can still upgrade it.
 * - Our own send is logged at once by [VrGroupLog.appendOwn],
 *   and an incoming line that duplicates our last own line in
 *   the same session is dropped — the simulator does not
 *   normally echo our group sends back, so the dedup is
 *   defensive, for a relay that does.
 * - A message we sent from another viewer logged in as us
 *   (fromAgentId == our id) lands in the session as an own
 *   line — the group is the session, not us — and never opens
 *   a session with ourselves.
 * - Each session caps at [GROUP_MAX_LINES_PER_SESSION] lines,
 *   oldest dropped — a busy group never grows the log without
 *   bound. The offline flag (a group line delivered on login
 *   after we were offline) changes nothing about the logging:
 *   it is still a line in that session.
 *
 * NOT in this step: the group view + reply composer (the
 * wearer cannot pick a session or type a reply in VR yet —
 * that is step 6, on the same panel the chat and IM views
 * ride — docs/M6-CHAT.md, landed Dec 5, 2026, VrGroupPanel.kt).
 * The flat status line names the latest group line meanwhile
 * (QuestVrActivity.groupLine), and
 * [VrGroupLog.totalUnread] is the count the panel will clear.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** At most this many lines are kept per session; the oldest drops off. */
const val GROUP_MAX_LINES_PER_SESSION: Int = 50

/** The display label for a session whose group name the grid has not given us yet — a label, not a name. */
const val GROUP_FALLBACK_NAME: String = "Group chat"

/** One group-chat line: who said it, what they said, whether it is ours. */
data class GroupLine(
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
    /**
     * The speaker's agent id (M6 step 173 — the profile tap
     * on the group session view's lines, docs
     * /M6-GROUP-CHAT-PROFILE.md): stamped at append for
     * every line — a group session message (dialog 17) is
     * always a resident speaking to the group, so there is
     * no object / system variant to exclude the way public
     * chat excludes them by sourceType (the base carries
     * object IMs on their own dialog 19, never 17, and the
     * step-5 filter already drops every non-17 dialog).
     * Null for a line restored from a store written before
     * this step. A tap on a line with an id opens the
     * speaker's profile; a line without one is read, not
     * pressed.
     */
    val senderId: UUID? = null,
) {
    /**
     * The id a profile tap opens for this line, or null when
     * the line has no resident to open: no id at all, or the
     * zero UUID — never a profile request for nobody.
     */
    val profileId: UUID?
        get() = if (senderId != null && senderId != UUID(0, 0)) senderId else null
    /** "Pyn: hello" — an own line renders with our name, like anyone else's. */
    fun describe(): String = "$senderName: $text"

    // M6 step 500: a group-chat line is private
    // conversation — its text never rides a toString
    // into a log or bug report; sender, own flag,
    // timestamp and sender id stay.
    override fun toString(): String =
        "GroupLine(senderName=<redacted>, text=<redacted>, " +
            "own=$own, atEpochMs=$atEpochMs, senderId=$senderId)"
}

/**
 * A group line as the chat view draws it: the session view
 * renders through the chat rasterizer ([renderChatPanelPixels]
 * with the group's display name as the title), so the line
 * crosses as a [ChatLine] — the same "Name: text" shape, with
 * the speaker's id riding along so the session view's line
 * tap ([ChatPanelLayout.chatLineAt] on the mapped slice)
 * reads the same [ChatLine.profileId] the chat view's tap
 * reads. The kind is always SAY: a group line has no
 * whisper / shout / emote shape of its own.
 */
fun GroupLine.toChatLine(): ChatLine =
    ChatLine(senderName, text, ChatKind.SAY, own, atEpochMs = atEpochMs, senderId = senderId)

/**
 * One group conversation: the session, its group, their lines
 * in arrival order (oldest first), and how many incoming lines
 * arrived since the session was last read. Immutable value —
 * every append returns the new session, so the log can hold it
 * in one volatile swap across the region scope and the UI thread.
 */
data class GroupSession(
    val sessionId: UUID,
    val groupId: UUID,
    /** The group's name as the grid gave it, or blank until it does — [displayName] is the label. */
    val groupName: String = "",
    val lines: List<GroupLine> = emptyList(),
    /** Incoming lines since [markRead]; own lines never count. */
    val unread: Int = 0,
    /**
     * Whether the grid has confirmed this session
     * (M6 step 378 — docs/M6-CHAT-SESSION-START-REPLY.md).
     * The default is [ChatSessionJoinState.JOINED]:
     * a session traffic created and a session
     * restored from the persisted log (which stores
     * lines only, so only spoken-in sessions return)
     * are proven by their lines, and neither must
     * read as unjoined. Only a locally opened or
     * accepted session starts PENDING, and only a
     * ChatterBoxSessionStartReply moves it — to
     * JOINED on success, REFUSED on failure. The
     * state is this login's only: it is not a
     * persisted field, so a refused session's lines
     * restore as history, joined like any other.
     */
    val joinState: ChatSessionJoinState = ChatSessionJoinState.JOINED,
) {
    // M6 step 521: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "GroupSession(sessionId=$sessionId, groupId=$groupId, " +
            "groupName=<redacted>, " +
            "lines=<redacted:${lines.size}>, unread=$unread, " +
            "joinState=$joinState)"

    /** The latest line, or null when the session is empty. */
    val lastLine: GroupLine? get() = lines.lastOrNull()

    /** The label the wearer sees: the group's real name, or the "Group chat" fallback while unnamed. */
    fun displayName(): String = groupName.ifBlank { GROUP_FALLBACK_NAME }

    /**
     * The session named — the grid gave us the group's name
     * (the wearer's group list, a later step). A blank name
     * names nothing: the session keeps its standing name.
     * Returns this session unchanged when the name is blank
     * or already the standing name.
     */
    fun named(name: String): GroupSession {
        if (name.isBlank() || name == groupName) return this
        return copy(groupName = name)
    }

    /**
     * One incoming group message, from the decoded [Incoming
     * .InstantMessage]. Returns this session unchanged when the
     * dialog is not a group session send, when the message is
     * blank, and when the line duplicates our last own line in
     * this session (same text, last line own) — the send was
     * already logged by [appendOwn]. Otherwise appends the line
     * (capped at [GROUP_MAX_LINES_PER_SESSION]) and counts one
     * unread. The caller routes by session: this session only
     * ever sees messages for its own sessionId.
     */
    fun appendIncoming(
        m: Incoming.InstantMessage,
        ownAgentId: UUID?,
        /** When the line arrived — the caller stamps it; the default is now (the step-160 idiom). */
        nowMs: Long = System.currentTimeMillis(),
    ): GroupSession {
        if (m.dialog != ImDialog.SESSION_SEND) return this
        if (m.message.isBlank()) return this
        val own = ownAgentId != null && m.fromAgentId == ownAgentId
        val sender = m.fromName.ifBlank { CHAT_FALLBACK_SENDER }
        // The speaker's id rides the line (M6 step 173): a
        // group session message is always a resident speaking
        // to the group — dialog 17 carries no sourceType, and
        // the base carries object IMs on dialog 19, never 17
        // — so the wire's fromAgentId is the speaker, ours
        // included: an own line opens our own profile on a
        // tap, like any resident's line.
        val line = GroupLine(sender, m.message.trim(), own, atEpochMs = nowMs, senderId = m.fromAgentId)
        val last = lines.lastOrNull()
        if (own && last != null && last.own && last.text == line.text) {
            return this
        }
        // A line arriving in the session is the
        // grid's own proof the conversation stands
        // (M6 step 378): a pending or refused
        // session that starts receiving is joined,
        // whatever the start reply said or never
        // said. Our own logged send proves nothing
        // and never flips the state.
        return append(line, countUnread = true)
            .copy(joinState = ChatSessionJoinState.JOINED)
    }

    /**
     * Our own send to this session, logged at once so the
     * wearer sees it without waiting for anything from the
     * grid (which does not echo group sends back). The line
     * carries our avatar name; a blank name reads as
     * [CHAT_FALLBACK_SENDER].
     */
    fun appendOwn(
        text: String,
        ownName: String,
        /** When the send went out — the caller stamps it; the default is now. */
        nowMs: Long = System.currentTimeMillis(),
        /**
         * Our own agent id (M6 step 173 — the profile tap):
         * an own line opens our own profile on a tap, like
         * any resident's line. Null when the caller does not
         * know it, and the line reads without an id.
         */
        ownAgentId: UUID? = null,
    ): GroupSession {
        if (text.isBlank()) return this
        val sender = ownName.ifBlank { CHAT_FALLBACK_SENDER }
        return append(GroupLine(sender, text.trim(), own = true, atEpochMs = nowMs, senderId = ownAgentId), countUnread = false)
    }

    /** All lines in this session read — the count clears, the lines stay. */
    fun markRead(): GroupSession = copy(unread = 0)

    private fun append(line: GroupLine, countUnread: Boolean): GroupSession {
        val kept = (lines + line).takeLast(GROUP_MAX_LINES_PER_SESSION)
        return copy(lines = kept, unread = if (countUnread) unread + 1 else unread)
    }

    companion object {
        /** A session with no lines yet, keyed by the wire session id and addressed to its group. */
        fun forGroup(sessionId: UUID, groupId: UUID): GroupSession =
            GroupSession(sessionId, groupId)
    }
}

/**
 * The group log: one session per group conversation, keyed by
 * the wire session id, plus which session spoke last.
 * Immutable value — every append returns the new log, so the
 * activity can hold it in one @Volatile var across the region
 * scope and the UI thread.
 */
data class VrGroupLog(
    val sessions: Map<UUID, GroupSession> = emptyMap(),
    /** The session of the most recently appended line, or null when the log is empty. */
    val latestSessionId: UUID? = null,
) {
    // M6 step 521: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "VrGroupLog(sessions=<redacted:${sessions.size}>, " +
            "latestSessionId=$latestSessionId, " +
            "totalUnread=$totalUnread)"

    /** Incoming lines across all sessions since the last read; own lines never count. */
    val totalUnread: Int get() = sessions.values.sumOf { it.unread }

    /** The latest line anywhere, or null when the log is empty. */
    val latestLine: GroupLine? get() = latestSessionId?.let { sessions[it]?.lastLine }

    /** The session that spoke last, or null when the log is empty. */
    val latestSession: GroupSession? get() = latestSessionId?.let { sessions[it] }

    /** One session, or null when nothing has arrived in it (or been sent to it). */
    fun session(sessionId: UUID): GroupSession? = sessions[sessionId]

    /**
     * One incoming group message, from the decoded [Incoming
     * .InstantMessage]. Returns this log unchanged when the
     * dialog is not a group session send or the message is
     * blank. Otherwise routes it to its session — keyed by the
     * wire session id, the group recorded from the toAgentId —
     * and that session becomes the latest. A session whose
     * group id arrives on a later message is the same session
     * while the session id matches; the session id is the key,
     * the group id is the address.
     */
    fun appendIncoming(
        m: Incoming.InstantMessage,
        ownAgentId: UUID?,
        /** When the line arrived — the caller stamps it; the default is now. */
        nowMs: Long = System.currentTimeMillis(),
    ): VrGroupLog {
        if (m.dialog != ImDialog.SESSION_SEND) return this
        if (m.message.isBlank()) return this
        val existing = sessions[m.sessionId]
        val session = existing ?: GroupSession.forGroup(m.sessionId, m.toAgentId)
        val updated = session.appendIncoming(m, ownAgentId, nowMs)
        if (updated === session) return this
        return copy(sessions = sessions + (m.sessionId to updated), latestSessionId = m.sessionId)
    }

    /**
     * Our own send to a session, logged at once in that
     * session (created when nothing has arrived in it yet —
     * the group id is what the caller knows). A blank text
     * logs nothing.
     */
    fun appendOwn(
        sessionId: UUID,
        groupId: UUID,
        text: String,
        ownName: String,
        /** When the send went out — the caller stamps it; the default is now. */
        nowMs: Long = System.currentTimeMillis(),
        /**
         * Our own agent id (M6 step 173 — the profile tap):
         * carried to the session's [GroupSession.appendOwn],
         * so an own line opens our own profile on a tap.
         */
        ownAgentId: UUID? = null,
    ): VrGroupLog {
        if (text.isBlank()) return this
        val existing = sessions[sessionId]
        val session = existing ?: GroupSession.forGroup(sessionId, groupId)
        val updated = session.appendOwn(text, ownName, nowMs, ownAgentId)
        return copy(sessions = sessions + (sessionId to updated), latestSessionId = sessionId)
    }

    /** One session read — its count clears, the lines stay, the other sessions untouched. */
    fun markRead(sessionId: UUID): VrGroupLog {
        val session = sessions[sessionId] ?: return this
        if (session.unread == 0) return this
        return copy(sessions = sessions + (sessionId to session.markRead()))
    }

    /** All sessions read — the counts clear, the lines stay. */
    fun markAllRead(): VrGroupLog {
        if (totalUnread == 0) return this
        return copy(sessions = sessions.mapValues { (_, s) -> s.markRead() })
    }

    /**
     * One session dropped (M6 step 54 — leaving a group,
     * docs/M6-GROUP-LEAVE.md): the session leaves the log
     * outright — its lines go with it, a leave is a leave —
     * and the latest re-points to the newest remaining
     * session, or null when none stands. A session id the
     * log never held drops nothing: the log returns itself,
     * so a stale or foreign reply can never invent a drop.
     * Returns this log unchanged when the session is absent.
     */
    fun withoutSession(sessionId: UUID): VrGroupLog {
        if (!sessions.containsKey(sessionId)) return this
        val kept = sessions - sessionId
        return copy(sessions = kept, latestSessionId = repointLatest(kept))
    }

    /**
     * One group by its group id (M6 step 54): the first
     * session addressed to [groupId], or null when no
     * session speaks for that group. Sessions are keyed by
     * the wire session id — the group id is the address, and
     * the two are never assumed equal — so the leave, which
     * is by group, finds its session this way.
     */
    fun sessionForGroup(groupId: UUID): GroupSession? =
        sessions.values.firstOrNull { it.groupId == groupId }

    /**
     * Every session of one group dropped (M6 step 54):
     * leaving a group ends all its conversations, not just
     * the open one — and the latest re-points to the newest
     * remaining session, or null when none stands. A group
     * id the log never held drops nothing: the log returns
     * itself, so a stale or foreign reply can never invent
     * a drop. Returns this log unchanged when no session
     * speaks for the group.
     */
    fun withoutGroup(groupId: UUID): VrGroupLog {
        if (sessions.values.none { it.groupId == groupId }) return this
        val kept = sessions.filterValues { it.groupId != groupId }
        return copy(sessions = kept, latestSessionId = repointLatest(kept))
    }

    /**
     * The latest of [kept] after a drop: the standing latest
     * when it survived, else the newest-created remaining
     * session, or null when none stands. The log holds no
     * per-session timestamp, so "newest" is the map's
     * insertion order reversed, like [listedSessions] — a
     * session is created by its first message, so insertion
     * order is first-message order.
     */
    private fun repointLatest(kept: Map<UUID, GroupSession>): UUID? {
        if (latestSessionId != null && kept.containsKey(latestSessionId)) return latestSessionId
        return kept.values.toList().asReversed().firstOrNull()?.sessionId
    }

    /**
     * The sessions of one group named (M6 step 6 — the
     * group-name resolution): every session whose groupId is
     * [groupId] takes [name] through [GroupSession.named]. A
     * blank name names nothing, and a group with no session
     * here names nothing — the list shows conversations, not
     * the wearer's whole group list, so a group with no lines
     * never opens a session. Returns this log unchanged when
     * nothing names.
     */
    fun namedByGroup(groupId: UUID, name: String): VrGroupLog {
        if (name.isBlank()) return this
        var updated = sessions
        var changed = false
        for ((id, session) in sessions) {
            if (session.groupId != groupId) continue
            val named = session.named(name)
            if (named !== session) {
                updated = updated + (id to named)
                changed = true
            }
        }
        return if (changed) copy(sessions = updated) else this
    }

    /**
     * The wearer's group list applied (M6 step 6 — the
     * group-name resolution, from AgentGroupDataUpdate): each
     * [GroupInfo] names the sessions of its group, in list
     * order — a later entry for the same group wins, like a
     * later update from the grid. A group the log never heard
     * from names nothing; a blank name names nothing. The
     * sessions' lines and unread counts are untouched — naming
     * is a label change, never a read.
     */
    fun applyGroupData(groups: List<GroupInfo>): VrGroupLog {
        var log = this
        for (group in groups) {
            log = log.namedByGroup(group.id, group.name)
        }
        return log
    }

    /**
     * The sessions named from a UUIDGroupNameReply map
     * (M6 step 371 — docs/M6-LEGACY-NAMES.md): the same
     * by-group-id naming as [applyGroupData], for groups
     * the wearer's own list never carried. A blank name
     * names nothing ([GroupSession.named]'s rule).
     */
    fun applyGroupNames(names: Map<UUID, String>): VrGroupLog {
        var log = this
        for ((id, name) in names) {
            log = log.namedByGroup(id, name)
        }
        return log
    }

    /** Group ids of sessions still unnamed — the UUIDGroupNameRequest ask set. */
    fun unnamedGroupIds(): Set<UUID> =
        sessions.values.filter { it.groupName.isBlank() }.map { it.groupId }.toSet()

    /** The log emptied (a disconnect clears it — a new region is a new conversation). */
    fun clear(): VrGroupLog = EMPTY

    companion object {
        val EMPTY = VrGroupLog()
    }
}

/**
 * One group send: the session, the group it is addressed to,
 * and the text. The session id rides the wire as the IM
 * session id (`Messages.instantMessage`'s sessionIdForIm) and
 * the group id as the toAgentId — the two are carried
 * separately, never assumed equal — and the dialog is
 * [ImDialog.SESSION_SEND]; the fromName is our avatar name,
 * carried on the wire so the other members' viewers can show
 * it.
 */
data class GroupSend(
    val sessionId: UUID,
    val groupId: UUID,
    val text: String,
) {
    // M6 step 500: the unsent group reply is private
    // too — its text stands redacted; session and
    // group ids stay.
    override fun toString(): String =
        "GroupSend(sessionId=$sessionId, groupId=$groupId, " +
            "text=<redacted>)"

    /** The ImprovedInstantMessage for this send (reliable, dialog 17, on the group session id). */
    fun toOutgoing(agentId: UUID, loginSessionId: UUID, fromName: String): Outgoing =
        Messages.instantMessage(
            agentId, loginSessionId, fromName, groupId, text,
            dialog = ImDialog.SESSION_SEND, sessionIdForIm = sessionId,
        )

    companion object {
        /**
         * Parse raw composer text into a send, or null when
         * there is nothing to send: blank text. Group sends
         * carry no slash commands — "/shout hello" typed to a
         * group goes out verbatim as the text "/shout hello",
         * which is what the wearer typed (unlike public chat,
         * where the composer interprets /shout, /whisper and
         * /me).
         */
        fun parse(sessionId: UUID, groupId: UUID, raw: String): GroupSend? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            return GroupSend(sessionId, groupId, trimmed)
        }
    }
}
