package app.linkpoint.quest.xr

import app.linkpoint.core.llsd.asLlsdMap
import java.util.UUID

/**
 * M6 parity, step 376 — chat-session invitation
 * accept (docs/M6-CHAT-SESSION-INVITE.md).
 *
 * Pure Kotlin, no Android imports. Steps 374/375
 * let the wearer open and leave a group's chat;
 * an invitation INTO a chat session (a group or
 * conference the grid invites us to join) had
 * no path at all: the ChatterBoxInvitation caps
 * event was undispatched, so the invitation
 * never even reached the wearer.
 *
 * The shapes are linkpoint-base's, field for
 * field: `parseInvitation` (GroupStore.kt)
 * decodes the event in its IM form
 * (instantmessage.message_params: from_id, id,
 * from_name, message) or its voice form
 * (from_id, session_id, from_name, voice=true),
 * the store dedupes by session id, and
 * `ViewerSession.acceptGroupChatInvite` accepts
 * through the ChatSessionRequest capability
 * with the body {method: "accept invitation",
 * session-id: <id>} (GroupCapsProtocol
 * .acceptInvitationBody) — the capability was
 * already in the vendored trunk's wanted list,
 * so no trunk change and no SEAM entry.
 * Declining has no wire form in the base:
 * dismissing is local only, and this shell
 * keeps that.
 *
 * Where this shell differs, deliberately: the
 * base removes the invitation and notes the
 * session before the POST lands, reporting
 * failure as a notice. Here the invitation
 * stands until the capability answers 2xx
 * (send-first, the steps 374/375 rule), so a
 * failed accept never reads as joined and the
 * wearer can tap again; the local session is
 * created only on that answer. The status
 * reads ACCEPT SENT, never JOINED: a 2xx from
 * the capability is the grid accepting the
 * request. Since step 378 the session stands
 * PENDING until the ChatterBoxSessionStartReply
 * answers (VrChatSessionStartReply.kt) — its
 * success is what says JOINED, its failure
 * names the refusal and unblocks the retry —
 * and the session's own traffic proves the
 * conversation either way.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until
 * a real Quest runs it.
 */

/** At most this many chat-session invitations are kept; the oldest drops off. */
const val CHAT_SESSION_INVITE_MAX_ENTRIES: Int = 20

/** The sent status: sent, never joined — the session's traffic proves the rest. */
const val CHAT_SESSION_INVITE_SENT_LINE: String = "CHAT INVITE ACCEPT SENT"

/**
 * One pending chat-session invitation: which
 * session, who invited us, what they wrote,
 * and whether it is the voice form. Immutable
 * value — [VrChatSessionInviteLog] holds it in
 * one volatile swap across the event queue's
 * scope and the loop thread.
 */
data class ChatSessionInviteEntry(
    val sessionId: UUID,
    val fromId: UUID,
    /** The inviter's name as the grid sent it — blank when it sent none. */
    val fromName: String,
    /** The invitation's message text — blank on the voice form. */
    val message: String,
    val voice: Boolean,
) {
    // M6 step 522: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "ChatSessionInviteEntry(sessionId=$sessionId, " +
            "fromId=$fromId, fromName=<redacted>, " +
            "message=<redacted>, voice=$voice)"

    /** Who invited us, for display: the grid's name, or the shared fallback. */
    fun inviterLabel(): String = fromName.ifBlank { CHAT_FALLBACK_SENDER }

    /** "CHAT INVITE FROM Pyn: join us - TAP AGAIN TO ACCEPT" — the arm line. */
    fun armLine(): String {
        val who = inviterLabel()
        val what = if (message.isBlank()) "" else ": $message"
        return "CHAT INVITE FROM $who$what - TAP AGAIN TO ACCEPT"
    }
}

/**
 * A ChatterBoxInvitation caps event body, in
 * either its IM form or its voice form — the
 * base's `parseInvitation` exactly. Null when
 * the body carries no usable inviter/session
 * pair; the caller drops it, never guesses.
 */
fun parseChatSessionInvitation(body: Map<String, Any?>): ChatSessionInviteEntry? {
    val im = body["instantmessage"].asLlsdMap()
    if (im != null) {
        val params = im["message_params"].asLlsdMap() ?: return null
        val fromId = params["from_id"] as? UUID ?: return null
        val sessionId = params["id"] as? UUID ?: return null
        return ChatSessionInviteEntry(
            sessionId, fromId,
            params["from_name"]?.toString() ?: "",
            params["message"]?.toString() ?: "",
            voice = false,
        )
    }
    val fromId = body["from_id"] as? UUID ?: return null
    val sessionId = body["session_id"] as? UUID ?: return null
    return ChatSessionInviteEntry(
        sessionId, fromId, body["from_name"]?.toString() ?: "", "", voice = true,
    )
}

/**
 * The ChatSessionRequest body that accepts an
 * invitation — the base's
 * `GroupCapsProtocol.acceptInvitationBody`:
 * the method name and the session id are the
 * whole body.
 */
fun chatSessionAcceptBody(sessionId: UUID): Map<String, Any?> =
    mapOf("method" to "accept invitation", "session-id" to sessionId)

/**
 * The CHAT INV button's label: the standing
 * state while none waits, the count while any
 * do, ACCEPT? while the arm is live for the
 * latest — the leave button's idiom.
 */
fun chatSessionInviteLabel(count: Int, armed: Boolean): String = when {
    armed && count > 0 -> "ACCEPT?"
    count > 99 -> "CHAT INV (99+)"
    count > 0 -> "CHAT INV ($count)"
    else -> "NO CHAT INV"
}

/**
 * The pending chat-session invitations, keyed
 * by session id, plus which arrived last.
 * Immutable value — every change returns the
 * new log, so the activity can hold it in one
 * @Volatile var across the event queue's scope
 * and the loop thread. The base's invite list,
 * with this shell's cap.
 */
data class VrChatSessionInviteLog(
    val entries: Map<UUID, ChatSessionInviteEntry> = emptyMap(),
    /** The session id of the most recently arrived invitation, or null when empty. */
    val latestSessionId: UUID? = null,
) {
    // M6 step 522: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "VrChatSessionInviteLog(" +
            "entries=<redacted:${entries.size}>, " +
            "latestSessionId=$latestSessionId, " +
            "totalPending=$totalPending)"

    /** Invitations still waiting for an answer. */
    val totalPending: Int get() = entries.size

    /** The invitation that arrived last, or null when none waits. */
    val latestEntry: ChatSessionInviteEntry? get() = latestSessionId?.let { entries[it] }

    /** One invitation by session id, or null when it is not pending. */
    fun entry(sessionId: UUID): ChatSessionInviteEntry? = entries[sessionId]

    /**
     * One invitation arrived. A session already
     * pending keeps its standing entry (the
     * base's dedupe — the same invitation
     * re-sent is not a second one) and the log
     * returns unchanged; the zero session or
     * zero inviter records nothing. Otherwise
     * the invitation stands as the latest,
     * capped at [CHAT_SESSION_INVITE_MAX_ENTRIES]
     * with the oldest dropping off.
     */
    fun appended(invite: ChatSessionInviteEntry): VrChatSessionInviteLog {
        if (invite.sessionId == UUID(0, 0) || invite.fromId == UUID(0, 0)) return this
        if (invite.sessionId in entries) return this
        val kept = (entries + (invite.sessionId to invite))
            .entries.toList().takeLast(CHAT_SESSION_INVITE_MAX_ENTRIES)
            .associate { it.key to it.value }
        return copy(entries = kept, latestSessionId = invite.sessionId)
    }

    /**
     * One invitation answered or dismissed: it
     * leaves the pending list, the latest
     * re-pointing to the newest remaining or
     * null. An unknown session returns the log
     * unchanged.
     */
    fun without(sessionId: UUID): VrChatSessionInviteLog {
        if (sessionId !in entries) return this
        val kept = entries - sessionId
        val latest = if (latestSessionId == sessionId) {
            kept.keys.lastOrNull()
        } else {
            latestSessionId
        }
        return copy(entries = kept, latestSessionId = latest)
    }

    companion object {
        val EMPTY = VrChatSessionInviteLog()
    }
}

/**
 * Whether a blocking invite answer launched
 * from the activity may still land on the
 * activity as it stands now (M6 step 854 —
 * docs/M6-INVITE-LANDING.md): the chat-session
 * accept POST and the offline group-invite
 * answer POST both block while the wearer can
 * log in fresh, which replaces the region
 * connect wholesale and clears the in-flight
 * sets and logs. Judged on nothing, the old
 * login's landing removed / marked invitations
 * in the new login, opened a group session
 * there, wrote its statuses, and — for the
 * group invite — persisted the log under the
 * NEW login's agent id. The landing stands
 * only while its captured connect is still
 * the activity's AND its session is still in
 * flight; a stale landing drops whole,
 * touching neither set (the fresh login
 * already cleared it). A same-instance
 * re-enter keeps the connect and the set, so
 * an answer the wearer still wants stands.
 */
fun inviteAnswerLandingStands(
    connectIsCurrent: Boolean,
    stillInFlight: Boolean,
): Boolean =
    connectIsCurrent && stillInFlight
