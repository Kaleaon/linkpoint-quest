package app.linkpoint.quest.xr

import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Outgoing
import java.util.UUID

/**
 * M6 parity, step 375 — leave a group's chat
 * session from VR (docs/M6-GROUP-CHAT-LEAVE.md).
 *
 * Pure Kotlin, no Android imports. Step 374 let
 * the wearer start a group chat; nothing let
 * them leave one short of leaving the group
 * itself (step 54, which drops the session as a
 * side effect). A chat opened by mistake, or a
 * busy group the wearer wants quiet without
 * resigning membership, had no exit: the
 * session stood in the group list for the whole
 * login, unread climbing.
 *
 * The wire shape is linkpoint-base's
 * `ViewerSession.leaveGroupChat`, field for
 * field: a reliable ImprovedInstantMessage,
 * dialog 18 (the base's SESSION_DROP; the
 * vendored trunk names the same code
 * [ImDialog.SESSION_LEAVE]), empty text, empty
 * binary bucket, addressed to the group with
 * the group id also as the IM session id, our
 * avatar name as fromName. The base forgets the
 * session locally at once (its `forgetSession`);
 * no reply is dispatched in this shell, so the
 * status reads LEAVE CHAT SENT - GRID DECIDES,
 * never LEFT, and the local session drops only
 * on a sent leave — a failed send keeps the
 * conversation standing rather than pretending
 * we left it. Dropping the local session drops
 * its lines with it (the persisted log is
 * written through on the drop, so a restart
 * does not resurrect a left chat); a later
 * dialog-17 line from the group re-creates the
 * session fresh, which is the grid's word that
 * the conversation goes on without us or that
 * we were re-added. No new wire, no trunk
 * change, no SEAM entry: dialog 18 and the
 * instantMessage builder were already vendored.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until
 * a real Quest runs it.
 */

/** The sent status: sent, never left — the grid decides. */
const val GROUP_CHAT_LEAVE_SENT_LINE: String = "LEAVE CHAT SENT - GRID DECIDES"

/**
 * Why leaving must refuse, or null when it may
 * send, in field order: no group record, the
 * zero group id (never a leave for nobody), or
 * no session for this group stands (there is
 * no chat to leave — however it was keyed).
 */
fun groupChatLeaveRefusal(groupId: UUID?, hasSession: Boolean): String? = when {
    groupId == null -> "NO GROUP YET"
    groupId == UUID(0, 0) -> "NO GROUP YET"
    !hasSession -> "NO CHAT OPEN"
    else -> null
}

/** The LEAVE CHAT button's label: the ask while a session stands, the standing state while none does. */
fun groupChatLeaveLabel(hasSession: Boolean): String =
    if (hasSession) "LEAVE CHAT" else "NO CHAT"

/**
 * One group-chat leave: the group whose chat
 * ends. The session id is the group id — the
 * base's `leaveGroupChat` shape, and the id
 * the open (step 374) keyed the session by.
 */
data class GroupChatLeave(val groupId: UUID) {
    /** The ImprovedInstantMessage for this leave (reliable, dialog 18, empty text and bucket). */
    fun toOutgoing(agentId: UUID, loginSessionId: UUID, fromName: String): Outgoing =
        Messages.instantMessage(
            agentId, loginSessionId, fromName, groupId, "",
            dialog = ImDialog.SESSION_LEAVE, sessionIdForIm = groupId,
        )
}

/**
 * This log with [groupId]'s chat left locally:
 * every session addressed to the group drops
 * (its lines with it — a leave is a leave),
 * the latest re-pointing to the newest
 * remaining session or null. The base's
 * `forgetSession`, over [VrGroupLog.withoutGroup]
 * (step 54's drop, reused rather than
 * re-derived). A group with no session here
 * returns the log unchanged, and the zero
 * group id leaves nothing.
 */
fun VrGroupLog.leftGroupChat(groupId: UUID): VrGroupLog {
    if (groupId == UUID(0, 0)) return this
    return withoutGroup(groupId)
}
