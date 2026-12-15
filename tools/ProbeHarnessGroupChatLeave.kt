package app.linkpoint.quest.tools

import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Msg
import app.linkpoint.core.net.WireReader
import app.linkpoint.quest.xr.GROUP_CHAT_LEAVE_SENT_LINE
import app.linkpoint.quest.xr.GroupChatLeave
import app.linkpoint.quest.xr.GroupSession
import app.linkpoint.quest.xr.MembershipDetailHit
import app.linkpoint.quest.xr.MembershipDetailLayout
import app.linkpoint.quest.xr.MembershipPanelMode
import app.linkpoint.quest.xr.MembershipPanelState
import app.linkpoint.quest.xr.MembershipRow
import app.linkpoint.quest.xr.VrGroupLog
import app.linkpoint.quest.xr.groupChatLeaveLabel
import app.linkpoint.quest.xr.groupChatLeaveRefusal
import app.linkpoint.quest.xr.leftGroupChat
import app.linkpoint.quest.xr.openedGroupChat
import app.linkpoint.quest.xr.renderMembershipPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 429 (M6 step 375) lives
 * in its own file, like sections 332-428:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 374 let the wearer start a
 * group chat; nothing let them leave one short
 * of leaving the group itself. Now LEAVE CHAT
 * on the membership detail sends SESSION_LEAVE
 * (dialog 18, the base's leaveGroupChat shape)
 * and the local session drops on a sent leave.
 * Docs: docs/M6-GROUP-CHAT-LEAVE.md.
 */
internal fun groupChatLeaveChecks() {
    val agent = UUID.randomUUID()
    val session = UUID.randomUUID()
    val group = UUID.randomUUID()

    // --- 429. M6, group chat leave, step 375
    check("leave builds a reliable dialog-18 IM to the group on the group session") {
        val out = GroupChatLeave(group).toOutgoing(agent, session, "Test Resident")
        val r = WireReader(out.body)
        val a = r.uuid(); val s = r.uuid(); val fromGroup = r.bool()
        val to = r.uuid(); r.u32(); r.uuid(); r.vec3(); r.u8()
        val dialog = r.u8(); val imSession = r.uuid(); r.u32()
        val name = r.str1(); val text = r.str2(); val bucket = r.bin2()
        out.id == Msg.ImprovedInstantMessage && out.reliable &&
            a == agent && s == session && !fromGroup && to == group &&
            dialog == ImDialog.SESSION_LEAVE && dialog == 18 && imSession == group &&
            name == "Test Resident" && text.isEmpty() && bucket.isEmpty()
    }
    check("refusals in field order: no group, zero group, no chat open, then clear") {
        groupChatLeaveRefusal(null, true) == "NO GROUP YET" &&
            groupChatLeaveRefusal(null, false) == "NO GROUP YET" &&
            groupChatLeaveRefusal(UUID(0, 0), true) == "NO GROUP YET" &&
            groupChatLeaveRefusal(group, false) == "NO CHAT OPEN" &&
            groupChatLeaveRefusal(group, true) == null
    }
    check("label names the ask, then the standing state") {
        groupChatLeaveLabel(true) == "LEAVE CHAT" &&
            groupChatLeaveLabel(false) == "NO CHAT" &&
            GROUP_CHAT_LEAVE_SENT_LINE == "LEAVE CHAT SENT - GRID DECIDES"
    }
    check("leaving drops the session and its lines, latest clearing with it") {
        val log = VrGroupLog.EMPTY.openedGroupChat(group, "Builders")
            .appendOwn(group, group, "hello all", "Test Resident", ownAgentId = agent)
        val after = log.leftGroupChat(group)
        after.sessions.isEmpty() && after.latestSessionId == null &&
            after.sessionForGroup(group) == null && after.totalUnread == 0
    }
    check("leaving drops a session keyed away from the group id too") {
        val otherKey = UUID.randomUUID()
        val standing = VrGroupLog(
            sessions = mapOf(otherKey to GroupSession.forGroup(otherKey, group)),
            latestSessionId = otherKey,
        )
        standing.leftGroupChat(group).sessions.isEmpty()
    }
    check("another group's session survives a leave and latest re-points to it") {
        val other = UUID.randomUUID()
        val log = VrGroupLog.EMPTY.openedGroupChat(other, "Other")
            .openedGroupChat(group, "Builders")
        val after = log.leftGroupChat(group)
        after.sessions.size == 1 && after.session(other)?.groupName == "Other" &&
            after.latestSessionId == other
    }
    check("leaving a group with no session changes nothing") {
        val log = VrGroupLog.EMPTY.openedGroupChat(group, "Builders")
        log.leftGroupChat(UUID.randomUUID()) === log &&
            VrGroupLog.EMPTY.leftGroupChat(group) === VrGroupLog.EMPTY
    }
    check("the zero group leaves nothing") {
        val log = VrGroupLog.EMPTY.openedGroupChat(group, "Builders")
        log.leftGroupChat(UUID(0, 0)) === log
    }
    check("open then leave then open again stands a fresh empty session") {
        val log = VrGroupLog.EMPTY.openedGroupChat(group, "Builders")
            .appendOwn(group, group, "hello all", "Test Resident", ownAgentId = agent)
            .leftGroupChat(group)
            .openedGroupChat(group, "Builders")
        val s = log.session(group)
        s != null && s.lines.isEmpty() && log.latestSessionId == group
    }
    check("a later group line re-creates the session fresh after a leave") {
        val log = VrGroupLog.EMPTY.openedGroupChat(group, "Builders")
            .leftGroupChat(group)
        val m = Incoming.InstantMessage(
            fromGroup = false, fromAgentId = UUID.randomUUID(), toAgentId = group,
            regionId = UUID(0, 0), position = floatArrayOf(0f, 0f, 0f), offline = 0,
            dialog = ImDialog.SESSION_SEND, sessionId = group, timestamp = 0L,
            fromName = "Pyn", message = "still here", binaryBucket = ByteArray(0),
        )
        val after = log.appendIncoming(m, agent)
        after.sessions.size == 1 &&
            after.session(group)?.lines?.singleOrNull()?.text == "still here"
    }
    check("detail hit: leave-chat rect leaves, open/back unmoved, gaps miss") {
        val l = MembershipDetailLayout.leaveChatButton
        val c = MembershipDetailLayout.chatButton
        val b = MembershipDetailLayout.backButton
        MembershipDetailLayout.hitAt(l.x + l.w / 2, l.y + l.h / 2) ==
            MembershipDetailHit.LeaveChat &&
            MembershipDetailLayout.hitAt(c.x + c.w / 2, c.y + c.h / 2) ==
            MembershipDetailHit.OpenChat &&
            MembershipDetailLayout.hitAt(b.x + b.w / 2, b.y + b.h / 2) ==
            MembershipDetailHit.Back &&
            MembershipDetailLayout.hitAt(0.5f, 0.02f) == null &&
            MembershipDetailLayout.hitAt(Float.NaN, 0.8f) == null
    }
    check("detail renders LEAVE CHAT beside CHAT OPEN, then NO CHAT beside OPEN CHAT") {
        fun pixels(hasSession: Boolean) = renderMembershipPanelPixels(
            MembershipPanelState(
                mode = MembershipPanelMode.DETAIL,
                row = MembershipRow(group, "Builders", hasSession),
            ), 1024, 512,
        )
        val open = pixels(true)
        val closed = pixels(false)
        open.size == 1024 * 512 * 4 && !open.contentEquals(closed) &&
            open.contentEquals(pixels(true))
    }
}
