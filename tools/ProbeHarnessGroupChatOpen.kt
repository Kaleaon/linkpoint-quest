package app.linkpoint.quest.tools

import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Msg
import app.linkpoint.core.net.WireReader
import app.linkpoint.quest.xr.GROUP_CHAT_OPEN_SENT_LINE
import app.linkpoint.quest.xr.GroupChatOpen
import app.linkpoint.quest.xr.GroupSession
import app.linkpoint.quest.xr.MembershipDetailHit
import app.linkpoint.quest.xr.MembershipDetailLayout
import app.linkpoint.quest.xr.MembershipPanelMode
import app.linkpoint.quest.xr.MembershipPanelState
import app.linkpoint.quest.xr.MembershipRow
import app.linkpoint.quest.xr.VrGroupLog
import app.linkpoint.quest.xr.groupChatOpenLabel
import app.linkpoint.quest.xr.groupChatOpenRefusal
import app.linkpoint.quest.xr.openedGroupChat
import app.linkpoint.quest.xr.renderMembershipPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 428 (M6 step 374) lives
 * in its own file, like sections 332-427:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: a group session only appeared when
 * another member spoke first — the wearer could
 * reply in a group chat but never start one.
 * Now OPEN CHAT on the membership detail sends
 * SESSION_GROUP_START (dialog 15, the base's
 * openGroupChat shape) and the empty session
 * stands in the group list. Docs:
 * docs/M6-GROUP-CHAT-OPEN.md.
 */
internal fun groupChatOpenChecks() {
    val agent = UUID.randomUUID()
    val session = UUID.randomUUID()
    val group = UUID.randomUUID()

    // --- 428. M6, group chat open, step 374
    check("open builds a reliable dialog-15 IM to the group on the group session") {
        val out = GroupChatOpen(group).toOutgoing(agent, session, "Test Resident")
        val r = WireReader(out.body)
        val a = r.uuid(); val s = r.uuid(); val fromGroup = r.bool()
        val to = r.uuid(); r.u32(); r.uuid(); r.vec3(); r.u8()
        val dialog = r.u8(); val imSession = r.uuid(); r.u32()
        val name = r.str1(); val text = r.str2(); val bucket = r.bin2()
        out.id == Msg.ImprovedInstantMessage && out.reliable &&
            a == agent && s == session && !fromGroup && to == group &&
            dialog == ImDialog.SESSION_GROUP_START && imSession == group &&
            name == "Test Resident" && text.isEmpty() && bucket.isEmpty()
    }
    check("refusals in field order: no group, zero group, already open, then clear") {
        groupChatOpenRefusal(null, false) == "NO GROUP YET" &&
            groupChatOpenRefusal(null, true) == "NO GROUP YET" &&
            groupChatOpenRefusal(UUID(0, 0), false) == "NO GROUP YET" &&
            groupChatOpenRefusal(group, true) == "CHAT ALREADY OPEN" &&
            groupChatOpenRefusal(group, false) == null
    }
    check("label names the ask, then the standing state") {
        groupChatOpenLabel(false) == "OPEN CHAT" &&
            groupChatOpenLabel(true) == "CHAT OPEN" &&
            GROUP_CHAT_OPEN_SENT_LINE == "OPEN CHAT SENT - GRID DECIDES"
    }
    check("opening stands an empty named session, latest, keyed by the group") {
        val log = VrGroupLog.EMPTY.openedGroupChat(group, "Builders")
        val s = log.session(group)
        s != null && s.groupId == group && s.groupName == "Builders" &&
            s.lines.isEmpty() && s.unread == 0 && log.latestSessionId == group &&
            log.sessionForGroup(group) === s
    }
    check("a blank group name names nothing and the fallback label stands") {
        val log = VrGroupLog.EMPTY.openedGroupChat(group, "")
        val s = log.session(group)
        s != null && s.groupName.isEmpty() && s.displayName() == "Group chat"
    }
    check("opening over a standing session changes nothing, whatever its key") {
        val otherKey = UUID.randomUUID()
        val standing = VrGroupLog(
            sessions = mapOf(otherKey to GroupSession.forGroup(otherKey, group)),
            latestSessionId = otherKey,
        )
        standing.openedGroupChat(group, "Builders") === standing &&
            VrGroupLog.EMPTY.openedGroupChat(group, "B")
                .openedGroupChat(group, "Other").session(group)?.groupName == "B"
    }
    check("the zero group opens nothing") {
        VrGroupLog.EMPTY.openedGroupChat(UUID(0, 0), "Nobody") === VrGroupLog.EMPTY
    }
    check("another group's session survives an open and latest moves") {
        val other = UUID.randomUUID()
        val log = VrGroupLog.EMPTY.openedGroupChat(other, "Other")
            .openedGroupChat(group, "Builders")
        log.sessions.size == 2 && log.session(other)?.groupName == "Other" &&
            log.latestSessionId == group
    }
    check("a reply lands in the opened session, not a second one") {
        val log = VrGroupLog.EMPTY.openedGroupChat(group, "Builders")
        val m = Incoming.InstantMessage(
            fromGroup = false, fromAgentId = UUID.randomUUID(), toAgentId = group,
            regionId = UUID(0, 0), position = floatArrayOf(0f, 0f, 0f), offline = 0,
            dialog = ImDialog.SESSION_SEND, sessionId = group, timestamp = 0L,
            fromName = "Pyn", message = "hi", binaryBucket = ByteArray(0),
        )
        val after = log.appendIncoming(m, agent)
        after.sessions.size == 1 &&
            after.session(group)?.lines?.singleOrNull()?.text == "hi" &&
            after.session(group)?.unread == 1
    }
    check("our first line appends to the opened session") {
        val log = VrGroupLog.EMPTY.openedGroupChat(group, "Builders")
            .appendOwn(group, group, "hello all", "Test Resident", ownAgentId = agent)
        log.sessions.size == 1 &&
            log.session(group)?.lines?.singleOrNull()?.own == true
    }
    check("detail hit: chat rect opens, BACK unmoved, gaps miss") {
        val c = MembershipDetailLayout.chatButton
        val b = MembershipDetailLayout.backButton
        MembershipDetailLayout.hitAt(c.x + c.w / 2, c.y + c.h / 2) ==
            MembershipDetailHit.OpenChat &&
            MembershipDetailLayout.hitAt(b.x + b.w / 2, b.y + b.h / 2) ==
            MembershipDetailHit.Back &&
            MembershipDetailLayout.hitAt(0.5f, 0.02f) == null &&
            MembershipDetailLayout.hitAt(Float.NaN, 0.8f) == null
    }
    check("detail renders OPEN CHAT, then CHAT OPEN once a session stands") {
        fun pixels(hasSession: Boolean) = renderMembershipPanelPixels(
            MembershipPanelState(
                mode = MembershipPanelMode.DETAIL,
                row = MembershipRow(group, "Builders", hasSession),
            ), 1024, 512,
        )
        val closed = pixels(false)
        val open = pixels(true)
        closed.size == 1024 * 512 * 4 && !closed.contentEquals(open) &&
            closed.contentEquals(pixels(false))
    }
}
