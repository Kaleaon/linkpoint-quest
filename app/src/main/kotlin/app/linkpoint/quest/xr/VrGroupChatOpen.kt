package app.linkpoint.quest.xr

import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Outgoing
import java.util.UUID

/**
 * M6 parity, step 374 — open a group's chat from
 * VR (docs/M6-GROUP-CHAT-OPEN.md).
 *
 * Pure Kotlin, no Android imports. Survey angle:
 * the remaining never-called builders are all
 * surveyed drops (sale/parcel money, guessed-flag
 * writes, no-surface picks/agent-data/estate,
 * rez/object-add/land chunks), so this step took
 * the inbound/caps angle instead — and found a
 * plain gap: a group session only ever appeared
 * when another member spoke first (dialog 17
 * creates it in [VrGroupLog.appendIncoming]).
 * The wearer could reply in a group chat but
 * could never start one: no SESSION_GROUP_START
 * (dialog 15) send existed anywhere in the
 * shell, and the membership detail — the one
 * place every joined group is listed — offered
 * ACTIVATE / NOTICES / PAY / LEAVE / MEMBERS /
 * ROLES / TITLE, but no chat.
 *
 * The wire shape is linkpoint-base's
 * `ViewerSession.openGroupChat`, field for
 * field: a reliable ImprovedInstantMessage,
 * dialog [ImDialog.SESSION_GROUP_START], empty
 * text, empty binary bucket, addressed to the
 * group with the group id also as the IM
 * session id, our avatar name as fromName. The
 * base notes the session locally at once (its
 * `noteSession`); the simulator confirms with a
 * ChatterBoxSessionStartReply caps event —
 * undispatched when this step landed, so the
 * status read OPEN CHAT SENT - GRID DECIDES,
 * never JOINED. Step 378 dispatches the reply
 * (VrChatSessionStartReply.kt): the local
 * session stands PENDING until it answers,
 * JOINED is said only on its success, and a
 * refusal drops an empty session or marks one
 * with lines REFUSED so the retry is offered.
 * The local session is the place the wearer's
 * first line (and the group's replies, keyed
 * by that same session id in practice) lands.
 * No new wire, no trunk change, no SEAM entry:
 * dialog 15 and the instantMessage builder
 * were already vendored.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until
 * a real Quest runs it.
 */

/** The sent status: sent, never joined — the grid decides. */
const val GROUP_CHAT_OPEN_SENT_LINE: String = "OPEN CHAT SENT - GRID DECIDES"

/**
 * Why opening must refuse, or null when it may
 * send, in field order: no group record, the
 * zero group id (never a session for nobody),
 * or a session for this group already stands
 * (however it was keyed — a second start would
 * split the conversation).
 */
fun groupChatOpenRefusal(groupId: UUID?, hasSession: Boolean): String? = when {
    groupId == null -> "NO GROUP YET"
    groupId == UUID(0, 0) -> "NO GROUP YET"
    hasSession -> "CHAT ALREADY OPEN"
    else -> null
}

/** The OPEN CHAT button's label: the ask, or the standing state once a session exists. */
fun groupChatOpenLabel(hasSession: Boolean): String =
    if (hasSession) "CHAT OPEN" else "OPEN CHAT"

/**
 * One group-chat open: the group it starts.
 * The session id is the group id — the base's
 * `openGroupChat` shape, and the id the
 * simulator keys the session by in practice.
 */
data class GroupChatOpen(val groupId: UUID) {
    /** The ImprovedInstantMessage for this open (reliable, dialog 15, empty text and bucket). */
    fun toOutgoing(agentId: UUID, loginSessionId: UUID, fromName: String): Outgoing =
        Messages.instantMessage(
            agentId, loginSessionId, fromName, groupId, "",
            dialog = ImDialog.SESSION_GROUP_START, sessionIdForIm = groupId,
        )
}

/**
 * This log with [groupId]'s chat opened locally:
 * an empty session keyed by the group id,
 * named [groupName] when the grid gave one,
 * standing as the latest session so the group
 * list leads with it, PENDING the grid's start
 * reply (step 378). A joined or pending session
 * for the group already standing (under any
 * key) returns the log unchanged — opening
 * never duplicates or re-keys a conversation.
 * A REFUSED session for the group is the retry
 * (step 378): it re-opens in place under the
 * group id, lines, unread and standing name
 * kept, PENDING again — the history survives
 * the refusal and the second start. The zero
 * group id opens nothing. The empty session
 * carries no lines, so the persisted log (lines
 * only) does not resurrect it after a restart:
 * an unspoken-to chat is this login's only.
 */
fun VrGroupLog.openedGroupChat(groupId: UUID, groupName: String): VrGroupLog {
    if (groupId == UUID(0, 0)) return this
    val existing = sessionForGroup(groupId)
    if (existing != null && existing.joinState != ChatSessionJoinState.REFUSED) return this
    val session = if (existing != null) {
        existing.copy(
            sessionId = groupId,
            groupName = groupName.ifBlank { existing.groupName },
            joinState = ChatSessionJoinState.PENDING,
        )
    } else {
        GroupSession.forGroup(groupId, groupId)
            .copy(joinState = ChatSessionJoinState.PENDING)
            .named(groupName)
    }
    val kept = if (existing != null) sessions - existing.sessionId else sessions
    return copy(sessions = kept + (groupId to session), latestSessionId = groupId)
}
