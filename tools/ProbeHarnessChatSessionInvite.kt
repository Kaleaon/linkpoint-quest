package app.linkpoint.quest.tools

import app.linkpoint.core.llsd.Llsd
import app.linkpoint.quest.xr.CHAT_SESSION_INVITE_MAX_ENTRIES
import app.linkpoint.quest.xr.CHAT_SESSION_INVITE_SENT_LINE
import app.linkpoint.quest.xr.ChatSessionInviteEntry
import app.linkpoint.quest.xr.GroupPanelLayout
import app.linkpoint.quest.xr.GroupPanelMode
import app.linkpoint.quest.xr.GroupPanelState
import app.linkpoint.quest.xr.VrChatSessionInviteLog
import app.linkpoint.quest.xr.VrGroupLog
import app.linkpoint.quest.xr.chatSessionAcceptBody
import app.linkpoint.quest.xr.chatSessionInviteLabel
import app.linkpoint.quest.xr.openedGroupChat
import app.linkpoint.quest.xr.parseChatSessionInvitation
import app.linkpoint.quest.xr.renderGroupPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 430 (M6 step 376) lives
 * in its own file, like sections 332-429:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: steps 374/375 opened and left a
 * group's chat, but an invitation into a chat
 * session never reached the wearer — the
 * ChatterBoxInvitation caps event was
 * undispatched. Now it decodes the base's way,
 * stands pending on the group list's CHAT INV
 * button, and the armed second tap accepts
 * through ChatSessionRequest. Docs:
 * docs/M6-CHAT-SESSION-INVITE.md.
 */
internal fun chatSessionInviteChecks() {
    val session = UUID.randomUUID()
    val from = UUID.randomUUID()

    // --- 430. M6, chat-session invite accept, step 376
    check("IM form decodes from_id, id, from_name, message, not voice") {
        val invite = parseChatSessionInvitation(
            mapOf(
                "instantmessage" to mapOf(
                    "message_params" to mapOf(
                        "from_id" to from, "id" to session,
                        "from_name" to "Pyn", "message" to "join us",
                    ),
                ),
            ),
        )
        invite == ChatSessionInviteEntry(session, from, "Pyn", "join us", voice = false)
    }
    check("voice form decodes from_id, session_id, from_name, voice, no message") {
        val invite = parseChatSessionInvitation(
            mapOf("from_id" to from, "session_id" to session, "from_name" to "Sen"),
        )
        invite == ChatSessionInviteEntry(session, from, "Sen", "", voice = true)
    }
    check("malformed bodies decode to null, never a guessed invitation") {
        parseChatSessionInvitation(emptyMap()) == null &&
            parseChatSessionInvitation(mapOf("instantmessage" to emptyMap<String, Any?>())) == null &&
            parseChatSessionInvitation(
                mapOf("instantmessage" to mapOf("message_params" to mapOf("from_id" to from))),
            ) == null &&
            parseChatSessionInvitation(mapOf("from_id" to from)) == null &&
            parseChatSessionInvitation(
                mapOf("from_id" to "not-a-uuid", "session_id" to session),
            ) == null
    }
    check("missing names and messages read blank, the invitation still stands") {
        val invite = parseChatSessionInvitation(
            mapOf("from_id" to from, "session_id" to session),
        )
        invite != null && invite.fromName.isEmpty() && invite.message.isEmpty() &&
            invite.inviterLabel().isNotBlank()
    }
    check("accept body is method + session-id, the base shape, LLSD-round-trippable") {
        val body = chatSessionAcceptBody(session)
        body.size == 2 && body["method"] == "accept invitation" &&
            body["session-id"] == session &&
            Llsd.toXml(body).contains(session.toString())
    }
    check("label: standing state, count, 99+ cap, ACCEPT? while armed") {
        chatSessionInviteLabel(0, false) == "NO CHAT INV" &&
            chatSessionInviteLabel(0, true) == "NO CHAT INV" &&
            chatSessionInviteLabel(1, false) == "CHAT INV (1)" &&
            chatSessionInviteLabel(150, false) == "CHAT INV (99+)" &&
            chatSessionInviteLabel(2, true) == "ACCEPT?" &&
            CHAT_SESSION_INVITE_SENT_LINE == "CHAT INVITE ACCEPT SENT"
    }
    check("arm line names the inviter and message, then the second tap") {
        ChatSessionInviteEntry(session, from, "Pyn", "join us", false).armLine() ==
            "CHAT INVITE FROM Pyn: join us - TAP AGAIN TO ACCEPT" &&
            ChatSessionInviteEntry(session, from, "Sen", "", true).armLine() ==
            "CHAT INVITE FROM Sen - TAP AGAIN TO ACCEPT"
    }
    check("append stands as latest; a re-sent session dedupes unchanged") {
        val invite = ChatSessionInviteEntry(session, from, "Pyn", "join us", false)
        val log = VrChatSessionInviteLog.EMPTY.appended(invite)
        log.totalPending == 1 && log.latestEntry == invite &&
            log.appended(invite.copy(message = "again")) === log
    }
    check("zero session or zero inviter records nothing") {
        VrChatSessionInviteLog.EMPTY.appended(
            ChatSessionInviteEntry(UUID(0, 0), from, "Pyn", "", false),
        ) === VrChatSessionInviteLog.EMPTY &&
            VrChatSessionInviteLog.EMPTY.appended(
                ChatSessionInviteEntry(session, UUID(0, 0), "Pyn", "", false),
            ) === VrChatSessionInviteLog.EMPTY
    }
    check("without removes, latest re-points, unknown is a no-op") {
        val other = UUID.randomUUID()
        val log = VrChatSessionInviteLog.EMPTY
            .appended(ChatSessionInviteEntry(other, from, "Sen", "", true))
            .appended(ChatSessionInviteEntry(session, from, "Pyn", "", false))
        val after = log.without(session)
        after.totalPending == 1 && after.latestSessionId == other &&
            log.without(UUID.randomUUID()) === log &&
            after.without(other).latestEntry == null
    }
    check("the log caps, oldest dropping off") {
        var log = VrChatSessionInviteLog.EMPTY
        repeat(CHAT_SESSION_INVITE_MAX_ENTRIES + 5) {
            log = log.appended(
                ChatSessionInviteEntry(UUID.randomUUID(), from, "Pyn", "", false),
            )
        }
        log.totalPending == CHAT_SESSION_INVITE_MAX_ENTRIES
    }
    check("an accepted invitation stands as a session keyed by its id") {
        val log = VrGroupLog.EMPTY.openedGroupChat(session, "")
        log.session(session) != null && log.latestSessionId == session &&
            log.sessionForGroup(session) != null
    }
    check("title-row rects sit in the corners, clear of the rows and footer") {
        val a = GroupPanelLayout.chatInviteButton
        val d = GroupPanelLayout.chatInviteDismissButton
        a.x + a.w < d.x && a.y + a.h <= 0.0938f && d.y == a.y &&
            a.contains(a.x + a.w / 2, a.y + a.h / 2) &&
            !a.contains(Float.NaN, a.y)
    }
    check("list renders NO CHAT INV, then CHAT INV (1) with DISMISS, then ACCEPT?") {
        fun pixels(count: Int, armed: Boolean) = renderGroupPanelPixels(
            GroupPanelState(
                mode = GroupPanelMode.LIST,
                chatInviteCount = count,
                chatInviteArmed = armed,
            ), 1024, 512,
        )
        val none = pixels(0, false)
        val pending = pixels(1, false)
        val armed = pixels(1, true)
        none.size == 1024 * 512 * 4 && !none.contentEquals(pending) &&
            !pending.contentEquals(armed) && pending.contentEquals(pixels(1, false))
    }
}
