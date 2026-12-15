package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ChatSessionEventReply
import app.linkpoint.quest.xr.ChatSessionJoinState
import app.linkpoint.quest.xr.ForceCloseChatSession
import app.linkpoint.quest.xr.GroupSession
import app.linkpoint.quest.xr.VrGroupLog
import app.linkpoint.quest.xr.chatSessionRejoinGroup
import app.linkpoint.quest.xr.chatSessionRejoinUnsent
import app.linkpoint.quest.xr.forceClosedChatSession
import app.linkpoint.quest.xr.hasOpenSessionForGroup
import app.linkpoint.quest.xr.openedGroupChat
import app.linkpoint.quest.xr.parseChatSessionEventReply
import app.linkpoint.quest.xr.parseForceCloseChatSession
import app.linkpoint.quest.xr.rejoiningChatSession
import java.util.UUID

/**
 * ProbeHarness section 433 (M6 step 379) lives
 * in its own file, like sections 332-432:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in
 * sibling files and verify.sh compiles them
 * beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 378 dispatched the start reply,
 * but ChatterBoxSessionEventReply and
 * ForceCloseChatterBoxSession were undispatched
 * — a session the simulator dropped read JOINED
 * with nobody home, and a grid-closed session
 * stood as an open chat. Now a failed session
 * event re-joins a tracked member group's chat
 * (the base's LibreMetaverse move) and a
 * force-close forgets the session with its
 * reason. Docs:
 * docs/M6-CHAT-SESSION-EVENT-REPLY.md.
 */
internal fun chatSessionEventReplyChecks() {
    val group = UUID.randomUUID()
    val session = UUID.randomUUID()
    val other = UUID.randomUUID()

    // --- 433. M6, chat-session event reply + force-close, step 379
    check("a literal-false success decodes as the failure it is") {
        parseChatSessionEventReply(
            mapOf("session_id" to session, "success" to false),
        ) == ChatSessionEventReply(session, true)
    }
    check("success, absent and mistyped success are not failures") {
        parseChatSessionEventReply(
            mapOf("session_id" to session, "success" to true),
        ) == ChatSessionEventReply(session, false) &&
            parseChatSessionEventReply(mapOf("session_id" to session)) ==
            ChatSessionEventReply(session, false) &&
            parseChatSessionEventReply(
                mapOf("session_id" to session, "success" to "false"),
            ) == ChatSessionEventReply(session, false)
    }
    check("missing, mistyped and zero session ids decode to null, never a guess") {
        parseChatSessionEventReply(emptyMap()) == null &&
            parseChatSessionEventReply(mapOf("session_id" to "not-a-uuid")) == null &&
            parseChatSessionEventReply(
                mapOf("session_id" to UUID(0, 0), "success" to false),
            ) == null &&
            parseForceCloseChatSession(emptyMap()) == null &&
            parseForceCloseChatSession(mapOf("session_id" to UUID(0, 0))) == null
    }
    check("a failed event for a tracked member group's session owes a rejoin") {
        val log = VrGroupLog(
            sessions = mapOf(session to GroupSession(session, group, "Builders")),
            latestSessionId = session,
        )
        log.chatSessionRejoinGroup(
            ChatSessionEventReply(session, true), setOf(group, other),
        ) == group
    }
    check("no rejoin for a success, an untracked session or a group we left") {
        val log = VrGroupLog(
            sessions = mapOf(session to GroupSession(session, group, "Builders")),
            latestSessionId = session,
        )
        log.chatSessionRejoinGroup(
            ChatSessionEventReply(session, false), setOf(group),
        ) == null &&
            log.chatSessionRejoinGroup(
                ChatSessionEventReply(other, true), setOf(group),
            ) == null &&
            log.chatSessionRejoinGroup(
                ChatSessionEventReply(session, true), setOf(other),
            ) == null &&
            log.chatSessionRejoinGroup(
                ChatSessionEventReply(session, true), emptySet(),
            ) == null
    }
    check("the rejoin address is the session's group id, never assumed the session id") {
        val log = VrGroupLog(
            sessions = mapOf(session to GroupSession(session, group, "Builders")),
            latestSessionId = session,
        )
        // Membership holding the session id but not the group id
        // owes nothing: the open sends to the group.
        log.chatSessionRejoinGroup(
            ChatSessionEventReply(session, true), setOf(session),
        ) == null
    }
    check("a rejoin out stands PENDING, lines and unread intact, still an open chat") {
        val before = VrGroupLog(
            sessions = mapOf(
                session to GroupSession(session, group, "Builders", unread = 2)
                    .appendOwn("hello all", "Test Resident"),
            ),
            latestSessionId = session,
        )
        val log = before.rejoiningChatSession(session)
        val s = log.session(session)
        s != null && s.joinState == ChatSessionJoinState.PENDING &&
            s.lines.singleOrNull()?.text == "hello all" && s.unread == 2 &&
            log.hasOpenSessionForGroup(group) &&
            log.rejoiningChatSession(session) === log &&
            log.rejoiningChatSession(other) === log
    }
    check("an unsent rejoin stands REFUSED, history kept, retry offered") {
        val before = VrGroupLog(
            sessions = mapOf(
                session to GroupSession(session, group, "Builders")
                    .appendOwn("hello all", "Test Resident"),
            ),
            latestSessionId = session,
        )
        val log = before.chatSessionRejoinUnsent(session)
        val s = log.session(session)
        s != null && s.joinState == ChatSessionJoinState.REFUSED &&
            s.lines.singleOrNull()?.text == "hello all" &&
            !log.hasOpenSessionForGroup(group) &&
            log.openedGroupChat(group, "").session(group)?.joinState ==
            ChatSessionJoinState.PENDING &&
            log.chatSessionRejoinUnsent(session) === log &&
            log.chatSessionRejoinUnsent(other) === log
    }
    check("force-close decodes session and reason; absent reason reads blank") {
        parseForceCloseChatSession(
            mapOf("session_id" to session, "reason" to "session timed out"),
        ) == ForceCloseChatSession(session, "session timed out") &&
            parseForceCloseChatSession(mapOf("session_id" to session)) ==
            ForceCloseChatSession(session, "")
    }
    check("a force-close forgets the session, lines and all, latest repointing") {
        val log = VrGroupLog.EMPTY.openedGroupChat(other, "Other")
            .appendOwn(other, other, "hi", "Test Resident")
            .appendOwn(session, group, "hello all", "Test Resident")
            .forceClosedChatSession(ForceCloseChatSession(session, "closed"))
        log.session(session) == null && log.session(other) != null &&
            log.latestSessionId == other && !log.hasOpenSessionForGroup(group)
    }
    check("a force-close for an unknown session changes nothing") {
        val log = VrGroupLog.EMPTY.openedGroupChat(group, "Builders")
        log.forceClosedChatSession(ForceCloseChatSession(session)) === log
    }
    check("status lines: rejoining never joined, failure named, close carries reason") {
        val reply = ChatSessionEventReply(session, true)
        reply.rejoiningStatusLine() == "CHAT SESSION REJOINING" &&
            reply.rejoiningStatusLine("Builders") ==
            "CHAT SESSION REJOINING - Builders" &&
            reply.rejoinFailedStatusLine("Builders") ==
            "CHAT SESSION REJOIN FAILED - Builders" &&
            ForceCloseChatSession(session).statusLine() == "CHAT SESSION CLOSED" &&
            ForceCloseChatSession(session).statusLine("Builders") ==
            "CHAT SESSION CLOSED - Builders" &&
            ForceCloseChatSession(session, "timed out").statusLine() ==
            "CHAT SESSION CLOSED: timed out" &&
            ForceCloseChatSession(session, " timed out ").statusLine("Builders") ==
            "CHAT SESSION CLOSED - Builders: timed out" &&
            ForceCloseChatSession(session, "  ").statusLine() == "CHAT SESSION CLOSED"
    }
}
