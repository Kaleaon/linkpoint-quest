package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 379 — the chat-session event
 * reply and the force-close
 * (docs/M6-CHAT-SESSION-EVENT-REPLY.md).
 *
 * Pure Kotlin, no Android imports. Step 378
 * dispatched the start reply, but the two caps
 * events that end a session from the grid's
 * side were still undispatched: a
 * ChatterBoxSessionEventReply reporting failure
 * (the simulator dropped the session — a
 * region restart, a session timeout) left the
 * local session reading JOINED with nobody
 * home, and a ForceCloseChatterBoxSession (the
 * grid closed the session outright, with its
 * reason) left it standing as an open chat the
 * wearer could keep typing into.
 *
 * The semantics are linkpoint-base's, field
 * for field. Its `GroupStore
 * .applySessionEventReply` reads session_id
 * and reports the session only when success is
 * literally false — a success, an absent
 * success, or any other value is not a failure
 * and changes nothing. Its `ViewerSession`
 * then re-joins on a failure, LibreMetaverse's
 * move, but only for a session it still tracks
 * as a group chat we are a member of: it
 * re-sends the SESSION_GROUP_START open and
 * marks the session not joined until the start
 * reply answers. Its ForceClose arm forgets
 * the session outright, clears its typing, and
 * surfaces the reason when the event carries
 * one ("The chat session was closed[: reason]"
 * in the base's strings).
 *
 * This shell's adaptations, all standing
 * idioms:
 * - The zero session id decodes to null in
 *   both events (never a session for nobody;
 *   the base accepts it).
 * - The base keys a group session by its group
 *   id, so its membership test and its rejoin
 *   address are the session id itself. This
 *   log records the group id separately from
 *   the wire session id and never assumes them
 *   equal, so the rejoin test reads the
 *   session's own group id against the
 *   membership and the rejoin sends the
 *   standing open ([GroupChatOpen]) to that
 *   group. A failed session whose group we no
 *   longer belong to (or a conference session
 *   with no group behind it) is not re-joined,
 *   exactly as the base leaves it — silently,
 *   because there is nothing honest to offer:
 *   the conversation's home is gone either way.
 * - The base's not-joined mark is this shell's
 *   [ChatSessionJoinState.PENDING]: the rejoin
 *   is out, the start reply (step 378) will
 *   confirm JOINED or name REFUSED, and a
 *   manual second start refuses meanwhile, so
 *   the conversation cannot split. When the
 *   rejoin cannot even send (not connected),
 *   the session stands
 *   [ChatSessionJoinState.REFUSED] instead —
 *   lines kept, no open chat read, OPEN CHAT
 *   offers the retry once there is a circuit
 *   again. The base sends unconditionally on
 *   its circuit; a shell that claimed
 *   REJOINING for a send that never left would
 *   be lying.
 * - A force-close forgets the session, lines
 *   and all, latest repointing — the base's
 *   forget, and the persisted log writes
 *   through so the closed session does not
 *   resurrect after a restart. This differs
 *   from a start refusal, which keeps its
 *   lines: a refusal is our ask answered no,
 *   a force-close is the grid ending the
 *   conversation itself. An unknown session
 *   changes nothing in the log, but the close
 *   still surfaces with its reason, as the
 *   base's system line does. A pending
 *   invitation for the same session is left
 *   standing, as the base leaves its invites:
 *   the event closes a session, it does not
 *   answer an invitation.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until
 * a real Quest runs it.
 */

/**
 * One ChatterBoxSessionEventReply, decoded:
 * the session it answers for, and whether it
 * reports failure — only a literal false
 * success is a failure (the base's reading);
 * success, absence, and every other value are
 * not.
 */
data class ChatSessionEventReply(
    val sessionId: UUID,
    val failed: Boolean,
) {
    /**
     * The status line for a rejoin going out,
     * naming the session when a name is known:
     * REJOINING, never JOINED — the start reply
     * decides, exactly as the open's SENT line
     * never claims the join.
     */
    fun rejoiningStatusLine(standingName: String = ""): String =
        "CHAT SESSION REJOINING" + nameSuffix(standingName)

    /**
     * The status line when the rejoin could not
     * even send: the failure is named, never
     * dressed as a rejoin in flight.
     */
    fun rejoinFailedStatusLine(standingName: String = ""): String =
        "CHAT SESSION REJOIN FAILED" + nameSuffix(standingName)

    private fun nameSuffix(name: String): String =
        if (name.isBlank()) "" else " - $name"
}

/**
 * A ChatterBoxSessionEventReply caps event
 * body, the base's fields exactly. Null when
 * the body carries no usable session id — the
 * caller drops it, never guesses.
 */
fun parseChatSessionEventReply(body: Map<String, Any?>): ChatSessionEventReply? {
    val sessionId = body["session_id"] as? UUID ?: return null
    if (sessionId == UUID(0, 0)) return null
    return ChatSessionEventReply(
        sessionId = sessionId,
        failed = body["success"] == false,
    )
}

/**
 * The group to re-join for this reply, or null
 * when no rejoin is owed: the reply is not a
 * failure, the session does not stand in this
 * log, or its group is not one we belong to
 * ([memberGroupIds] is the membership's ids).
 * The base's two conditions — tracked session,
 * member group — read through this log's
 * separate session/group ids (file header).
 */
fun VrGroupLog.chatSessionRejoinGroup(
    reply: ChatSessionEventReply,
    memberGroupIds: Set<UUID>,
): UUID? {
    if (!reply.failed) return null
    val session = sessions[reply.sessionId] ?: return null
    return session.groupId.takeIf { it in memberGroupIds }
}

/**
 * This log with [sessionId]'s rejoin out: the
 * session stands PENDING its start reply, lines
 * and unread untouched — the base's not-joined
 * mark in this shell's tri-state. A session the
 * log never held, or one already pending,
 * returns the log unchanged.
 */
fun VrGroupLog.rejoiningChatSession(sessionId: UUID): VrGroupLog {
    val session = sessions[sessionId] ?: return this
    if (session.joinState == ChatSessionJoinState.PENDING) return this
    return copy(
        sessions = sessions + (sessionId to session.copy(
            joinState = ChatSessionJoinState.PENDING,
        )),
    )
}

/**
 * This log with [sessionId]'s rejoin unsent:
 * the session stands REFUSED — history kept, no
 * open chat read, OPEN CHAT offers the retry —
 * because the grid already dropped it and no
 * rejoin left this viewer. A session the log
 * never held, or one already refused, returns
 * the log unchanged.
 */
fun VrGroupLog.chatSessionRejoinUnsent(sessionId: UUID): VrGroupLog {
    val session = sessions[sessionId] ?: return this
    if (session.joinState == ChatSessionJoinState.REFUSED) return this
    return copy(
        sessions = sessions + (sessionId to session.copy(
            joinState = ChatSessionJoinState.REFUSED,
        )),
    )
}

/**
 * One ForceCloseChatterBoxSession, decoded:
 * the session the grid closed and its reason
 * (blank when the event carries none — the
 * base's orEmpty reading).
 */
data class ForceCloseChatSession(
    val sessionId: UUID,
    val reason: String = "",
) {
    // M6 step 522: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "ForceCloseChatSession(sessionId=$sessionId, " +
            "reason=<redacted>)"

    /**
     * The status line for this close, naming
     * the session when a name is known and
     * carrying the grid's reason when it gave
     * one — the base's closed/closed-reason
     * pair in this shell's caps idiom. The
     * reason is trimmed for display; a blank
     * reason claims none.
     */
    fun statusLine(standingName: String = ""): String {
        val named = if (standingName.isBlank()) {
            "CHAT SESSION CLOSED"
        } else {
            "CHAT SESSION CLOSED - $standingName"
        }
        val trimmed = reason.trim()
        return if (trimmed.isEmpty()) named else "$named: $trimmed"
    }
}

/**
 * A ForceCloseChatterBoxSession caps event
 * body, the base's fields exactly: session_id
 * and reason. Null when the body carries no
 * usable session id — the caller drops it,
 * never guesses.
 */
fun parseForceCloseChatSession(body: Map<String, Any?>): ForceCloseChatSession? {
    val sessionId = body["session_id"] as? UUID ?: return null
    if (sessionId == UUID(0, 0)) return null
    return ForceCloseChatSession(
        sessionId = sessionId,
        reason = body["reason"]?.toString() ?: "",
    )
}

/**
 * This log with a force-closed session
 * forgotten — lines and all, the latest
 * repointing to the newest remaining session
 * ([VrGroupLog.withoutSession]'s drop). A
 * session the log never held changes nothing:
 * the close still surfaces on the status, but
 * no conversation is invented to drop.
 */
fun VrGroupLog.forceClosedChatSession(close: ForceCloseChatSession): VrGroupLog =
    withoutSession(close.sessionId)
