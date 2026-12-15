package app.linkpoint.quest.tools

import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Incoming
import app.linkpoint.quest.xr.ChatSessionJoinState
import app.linkpoint.quest.xr.ChatSessionStartReply
import app.linkpoint.quest.xr.GroupSession
import app.linkpoint.quest.xr.VrGroupLog
import app.linkpoint.quest.xr.appliedChatSessionStartReply
import app.linkpoint.quest.xr.hasOpenSessionForGroup
import app.linkpoint.quest.xr.openedGroupChat
import app.linkpoint.quest.xr.parseChatSessionStartReply
import java.util.UUID

/**
 * ProbeHarness section 432 (M6 step 378) lives
 * in its own file, like sections 332-431:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in
 * sibling files and verify.sh compiles them
 * beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: steps 374/376/377 opened and
 * accepted chat sessions, but the grid's
 * ChatterBoxSessionStartReply was undispatched
 * — SENT was the last word, and a refused
 * session stood locally in silence. Now the
 * reply confirms JOINED, or names the refusal
 * and unblocks the retry. Docs:
 * docs/M6-CHAT-SESSION-START-REPLY.md.
 */
internal fun chatSessionStartReplyChecks() {
    val group = UUID.randomUUID()
    val session = UUID.randomUUID()
    val temp = UUID.randomUUID()
    val other = UUID.randomUUID()

    // --- 432. M6, chat-session start reply, step 378
    check("full body decodes session, success, temp id and session name") {
        parseChatSessionStartReply(
            mapOf(
                "session_id" to session, "success" to true,
                "temp_session_id" to temp,
                "session_info" to mapOf("session_name" to "Builders"),
            ),
        ) == ChatSessionStartReply(session, true, temp, "Builders")
    }
    check("missing, mistyped and zero session ids decode to null, never a guess") {
        parseChatSessionStartReply(emptyMap()) == null &&
            parseChatSessionStartReply(mapOf("session_id" to "not-a-uuid")) == null &&
            parseChatSessionStartReply(mapOf("session_id" to UUID(0, 0), "success" to true)) == null
    }
    check("only literal true is success; absent temp and name read absent") {
        val refused = parseChatSessionStartReply(mapOf("session_id" to session))
        val odd = parseChatSessionStartReply(
            mapOf(
                "session_id" to session, "success" to "true",
                "temp_session_id" to UUID(0, 0),
                "session_info" to mapOf("session_name" to ""),
            ),
        )
        refused == ChatSessionStartReply(session, false, null, "") &&
            odd == ChatSessionStartReply(session, false, null, "")
    }
    check("an opened session stands PENDING, traffic and restored sessions JOINED") {
        val opened = VrGroupLog.EMPTY.openedGroupChat(group, "Builders")
        opened.session(group)?.joinState == ChatSessionJoinState.PENDING &&
            GroupSession.forGroup(session, group).joinState == ChatSessionJoinState.JOINED &&
            opened.hasOpenSessionForGroup(group)
    }
    check("success confirms the pending session JOINED and names it from the reply") {
        val log = VrGroupLog.EMPTY.openedGroupChat(group, "")
            .appliedChatSessionStartReply(
                ChatSessionStartReply(group, true, sessionName = "Builders"),
            )
        val s = log.session(group)
        s != null && s.joinState == ChatSessionJoinState.JOINED &&
            s.groupName == "Builders" && log.latestSessionId == group
    }
    check("success with no name keeps the standing name") {
        val log = VrGroupLog.EMPTY.openedGroupChat(group, "Builders")
            .appliedChatSessionStartReply(ChatSessionStartReply(group, true))
        log.session(group)?.groupName == "Builders" &&
            log.session(group)?.joinState == ChatSessionJoinState.JOINED
    }
    check("temp remap carries lines, unread, name, group id and the latest pointer") {
        val before = VrGroupLog(
            sessions = mapOf(
                temp to GroupSession(
                    temp, group, "Builders", unread = 2,
                    joinState = ChatSessionJoinState.PENDING,
                ).appendOwn("hello all", "Test Resident"),
            ),
            latestSessionId = temp,
        )
        val log = before.appliedChatSessionStartReply(
            ChatSessionStartReply(session, true, tempSessionId = temp),
        )
        val s = log.session(session)
        log.session(temp) == null && s != null && s.groupId == group &&
            s.groupName == "Builders" && s.unread == 2 &&
            s.lines.singleOrNull()?.text == "hello all" &&
            s.joinState == ChatSessionJoinState.JOINED &&
            log.latestSessionId == session
    }
    check("both ids standing: the real session wins, the temp entry goes") {
        val log = VrGroupLog(
            sessions = mapOf(
                session to GroupSession(session, group, "Real"),
                temp to GroupSession(temp, group, "Temp"),
            ),
            latestSessionId = other,
        ).appliedChatSessionStartReply(
            ChatSessionStartReply(session, true, tempSessionId = temp),
        )
        log.sessions.size == 1 && log.session(session)?.groupName == "Real" &&
            log.latestSessionId == other
    }
    check("success for an unknown session creates it joined, named, latest") {
        val log = VrGroupLog.EMPTY.openedGroupChat(other, "Other")
            .appliedChatSessionStartReply(
                ChatSessionStartReply(session, true, sessionName = "Builders"),
            )
        val s = log.session(session)
        s != null && s.groupId == session && s.groupName == "Builders" &&
            s.joinState == ChatSessionJoinState.JOINED &&
            log.latestSessionId == session && log.session(other) != null
    }
    check("failure drops an empty session and repoints the latest, retry unblocked") {
        val log = VrGroupLog.EMPTY.openedGroupChat(other, "Other")
            .openedGroupChat(group, "Builders")
            .appliedChatSessionStartReply(ChatSessionStartReply(group, false))
        log.session(group) == null && !log.hasOpenSessionForGroup(group) &&
            log.latestSessionId == other &&
            log.openedGroupChat(group, "Builders").session(group)?.joinState ==
            ChatSessionJoinState.PENDING
    }
    check("failure with lines stands REFUSED, history kept, no open chat, retry re-opens") {
        val refused = VrGroupLog.EMPTY.openedGroupChat(group, "Builders")
            .appendOwn(group, group, "hello all", "Test Resident")
            .appliedChatSessionStartReply(ChatSessionStartReply(group, false))
        val s = refused.session(group)
        val retried = refused.openedGroupChat(group, "")
        s != null && s.joinState == ChatSessionJoinState.REFUSED &&
            s.lines.singleOrNull()?.text == "hello all" &&
            !refused.hasOpenSessionForGroup(group) &&
            retried.session(group)?.joinState == ChatSessionJoinState.PENDING &&
            retried.session(group)?.groupName == "Builders" &&
            retried.session(group)?.lines?.size == 1 &&
            retried.latestSessionId == group
    }
    check("failure for an unknown session creates nothing and changes nothing") {
        val log = VrGroupLog.EMPTY.openedGroupChat(other, "Other")
        log.appliedChatSessionStartReply(ChatSessionStartReply(session, false)) === log &&
            log.appliedChatSessionStartReply(
                ChatSessionStartReply(session, false, tempSessionId = temp),
            ) === log
    }
    check("a line arriving in a refused session proves it joined again") {
        val refused = VrGroupLog.EMPTY.openedGroupChat(group, "Builders")
            .appendOwn(group, group, "hello all", "Test Resident")
            .appliedChatSessionStartReply(ChatSessionStartReply(group, false))
        val m = Incoming.InstantMessage(
            fromGroup = false, fromAgentId = UUID.randomUUID(), toAgentId = group,
            regionId = UUID(0, 0), position = floatArrayOf(0f, 0f, 0f), offline = 0,
            dialog = ImDialog.SESSION_SEND, sessionId = group, timestamp = 0L,
            fromName = "Pyn", message = "hi", binaryBucket = ByteArray(0),
        )
        val after = refused.appendIncoming(m, UUID.randomUUID())
        after.session(group)?.joinState == ChatSessionJoinState.JOINED &&
            after.session(group)?.lines?.size == 2 &&
            after.hasOpenSessionForGroup(group)
    }
    check("status lines: JOINED only on success, refusal named, name when known") {
        ChatSessionStartReply(session, true).statusLine() == "CHAT SESSION JOINED" &&
            ChatSessionStartReply(session, true, sessionName = "Builders").statusLine() ==
            "CHAT SESSION JOINED - Builders" &&
            ChatSessionStartReply(session, true).statusLine("Builders") ==
            "CHAT SESSION JOINED - Builders" &&
            ChatSessionStartReply(session, false).statusLine() == "CHAT SESSION REFUSED" &&
            ChatSessionStartReply(session, false, sessionName = "Builders")
                .statusLine("Other") == "CHAT SESSION REFUSED - Builders"
    }
}
