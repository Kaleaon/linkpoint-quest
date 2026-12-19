package app.linkpoint.quest.xr

import app.linkpoint.core.llsd.asLlsdMap
import java.util.UUID

/**
 * M6 parity, step 378 — the chat-session start
 * reply (docs/M6-CHAT-SESSION-START-REPLY.md).
 *
 * Pure Kotlin, no Android imports. Steps
 * 374/376/377 let the wearer open a group's
 * chat and accept an invitation into one, but
 * the simulator's answer — the
 * ChatterBoxSessionStartReply caps event — was
 * undispatched: the status could only ever say
 * SENT / GRID DECIDES, and a session the grid
 * refused stood locally in silence, reading as
 * an open chat and blocking a retry.
 *
 * The parse is linkpoint-base's
 * `GroupStore.applySessionStartReply`, field
 * for field: session_id (required), success
 * (only true is joined), temp_session_id (the
 * local id the real one replaces), and
 * session_info.session_name. Two deliberate
 * differences, both this shell's standing
 * idioms: the zero session id decodes to null
 * (never a session for nobody — the invite
 * log's and the open's rule; the base accepts
 * it), and a zero temp id reads as absent.
 *
 * The apply keeps the base's spine — the
 * session stands under the real id, the temp
 * entry goes, a name in the reply names it and
 * no name keeps the standing one, joined is
 * the reply's success — with this shell's
 * lines in the balance:
 * - Success confirms [ChatSessionJoinState
 *   .JOINED], remapping a temp-keyed session
 *   with its lines, unread, name and group id
 *   intact. An unknown session is created, as
 *   the base creates it: the grid says we are
 *   in a conversation this login never noted
 *   (opened from another viewer, a reply after
 *   a restart), and a joined session the log
 *   cannot show or send to would be a lie by
 *   omission. Its group id is the session id —
 *   the one address the reply carries, and the
 *   base's own implicit shape (its chats are
 *   keyed by session and re-joined by it); the
 *   log still never assumes the two equal for
 *   a session traffic created, whose group id
 *   came off the wire.
 * - Failure marks [ChatSessionJoinState
 *   .REFUSED] and the status names the refusal.
 *   An empty refused session drops outright —
 *   nothing was said in it, and a standing empty
 *   session would read CHAT OPEN and refuse a
 *   retry the grid never actually blocked. A
 *   refused session with lines stands marked,
 *   its history kept (the base keeps its marked
 *   session too; here the lines are the reason),
 *   and [VrGroupLog.hasOpenSessionForGroup]
 *   reads it as no open chat, so OPEN CHAT
 *   offers the retry and [openedGroupChat]
 *   re-opens it in place, lines intact. An
 *   unknown failure creates nothing — there is
 *   no conversation to mark, and an empty
 *   refused entry would only block and confuse;
 *   the refusal still surfaces on the status.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until
 * a real Quest runs it.
 */

/**
 * Whether the grid has confirmed this session,
 * in three states the wearer can tell apart:
 * [JOINED] — traffic proved it, a stored line
 * restored it, or a start reply said success;
 * [PENDING] — opened or accepted locally, the
 * grid's answer still out; [REFUSED] — the
 * start reply said no. A Boolean could not
 * separate pending from refused, and the two
 * must behave differently: a pending open
 * refuses a second start, a refused one
 * offers the retry.
 */
enum class ChatSessionJoinState { JOINED, PENDING, REFUSED }

/**
 * One ChatterBoxSessionStartReply, decoded:
 * the real session id, whether the grid joined
 * us, the temp local id it replaces (null when
 * the reply carries none), and the session's
 * name (blank when the reply carries none).
 */
data class ChatSessionStartReply(
    val sessionId: UUID,
    val success: Boolean,
    val tempSessionId: UUID? = null,
    val sessionName: String = "",
) {
    // M6 step 522: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "ChatSessionStartReply(sessionId=$sessionId, " +
            "success=$success, " +
            "tempSessionId=$tempSessionId, " +
            "sessionName=<redacted>)"

    /**
     * The status line for this reply, naming the
     * session when a name is known ([standingName]
     * is the log's name for it, the reply's own
     * name winning): JOINED is said only here,
     * on the grid's success — never on a send —
     * and a refusal is named as one.
     */
    fun statusLine(standingName: String = ""): String {
        val name = sessionName.ifBlank { standingName }
        val suffix = if (name.isBlank()) "" else " - $name"
        return if (success) "CHAT SESSION JOINED$suffix" else "CHAT SESSION REFUSED$suffix"
    }
}

/**
 * A ChatterBoxSessionStartReply caps event
 * body, the base's fields exactly. Null when
 * the body carries no usable session id — the
 * caller drops it, never guesses. A success
 * that is not literally true is a refusal, a
 * blank session name names nothing, and a zero
 * temp id reads as no temp id.
 */
fun parseChatSessionStartReply(body: Map<String, Any?>): ChatSessionStartReply? {
    val sessionId = body["session_id"] as? UUID ?: return null
    if (sessionId == UUID(0, 0)) return null
    val tempId = (body["temp_session_id"] as? UUID)?.takeIf { it != UUID(0, 0) }
    val name = body["session_info"].asLlsdMap()?.get("session_name")?.toString() ?: ""
    return ChatSessionStartReply(
        sessionId = sessionId,
        success = body["success"] == true,
        tempSessionId = tempId,
        sessionName = name,
    )
}

/**
 * Whether an open chat stands for [groupId] —
 * a session addressed to the group that the
 * grid has not refused. This is the OPEN CHAT
 * / LEAVE CHAT / (CHAT)-mark reading: a
 * pending session stands (a second start would
 * split the conversation), a refused one does
 * not (the retry must be offered), and a
 * joined one stands. The session itself, lines
 * and all, is [VrGroupLog.sessionForGroup]'s.
 */
fun VrGroupLog.hasOpenSessionForGroup(groupId: UUID): Boolean =
    sessionForGroup(groupId)?.let { it.joinState != ChatSessionJoinState.REFUSED } ?: false

/**
 * This log with one start reply applied — the
 * file header's rules. The latest pointer
 * follows a remapped or dropped session (a
 * dropped latest re-points to the newest
 * remaining, the drop rule), a created session
 * stands as the latest (it is the conversation
 * just joined), and no other session's standing
 * moves. When both the real id and the temp id
 * stand as separate sessions, the real one
 * wins and the temp entry goes — the base's
 * resolution; merging two conversations' lines
 * would invent an interleaving neither had.
 */
fun VrGroupLog.appliedChatSessionStartReply(reply: ChatSessionStartReply): VrGroupLog {
    val tempId = reply.tempSessionId?.takeIf { it != reply.sessionId }
    val existing = sessions[reply.sessionId] ?: tempId?.let { sessions[it] }
    if (existing == null) {
        if (!reply.success) return this
        val created = GroupSession(
            sessionId = reply.sessionId,
            groupId = reply.sessionId,
            groupName = reply.sessionName,
            joinState = ChatSessionJoinState.JOINED,
        )
        return copy(
            sessions = sessions + (reply.sessionId to created),
            latestSessionId = reply.sessionId,
        )
    }
    val withoutTemp = if (tempId != null) sessions - tempId else sessions
    if (!reply.success && existing.lines.isEmpty()) {
        val kept = withoutTemp - reply.sessionId
        if (kept == sessions) return this
        return copy(sessions = kept, latestSessionId = repointAfterDrop(kept))
    }
    val updated = existing.copy(
        sessionId = reply.sessionId,
        groupName = reply.sessionName.ifBlank { existing.groupName },
        joinState = if (reply.success) {
            ChatSessionJoinState.JOINED
        } else {
            ChatSessionJoinState.REFUSED
        },
    )
    val latest = when (latestSessionId) {
        tempId -> reply.sessionId
        else -> latestSessionId
    }
    return copy(sessions = withoutTemp + (reply.sessionId to updated), latestSessionId = latest)
}

/**
 * The latest of [kept] after a drop — the
 * standing latest when it survived, else the
 * newest-created remaining session, else null.
 * The same rule as [VrGroupLog.withoutSession]'s
 * repoint, restated here because that one is
 * the log's private half.
 */
private fun VrGroupLog.repointAfterDrop(kept: Map<UUID, GroupSession>): UUID? {
    if (latestSessionId != null && kept.containsKey(latestSessionId)) return latestSessionId
    return kept.values.toList().asReversed().firstOrNull()?.sessionId
}
