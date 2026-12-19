package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ChatKind
import app.linkpoint.quest.xr.ChatLine
import app.linkpoint.quest.xr.ChatLogRow
import app.linkpoint.quest.xr.ChatPanelState
import app.linkpoint.quest.xr.ChatSessionInviteEntry
import app.linkpoint.quest.xr.ChatSessionInvitePanelState
import app.linkpoint.quest.xr.ChatSessionStartReply
import app.linkpoint.quest.xr.ForceCloseChatSession
import app.linkpoint.quest.xr.ImLine
import app.linkpoint.quest.xr.ImPanelMode
import app.linkpoint.quest.xr.ImPanelState
import app.linkpoint.quest.xr.ImSend
import app.linkpoint.quest.xr.ImThread
import app.linkpoint.quest.xr.StoredGroupLine
import app.linkpoint.quest.xr.StoredImLine
import app.linkpoint.quest.xr.TypingEntry
import app.linkpoint.quest.xr.VrChatLog
import app.linkpoint.quest.xr.VrChatSessionInviteLog
import app.linkpoint.quest.xr.VrImLog
import app.linkpoint.quest.xr.VrTyping
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 576 (M6 step 522)
 * lives in its own file, like sections
 * 332-575. UNVERIFIED-ON-DEVICE.
 *
 * The chat / IM panel survey named next
 * found the earlier words still printing
 * names: the chat and IM lines their
 * sender, the IM send its recipient, the
 * panel states their lines / threads
 * whole plus status and typing line
 * (the IM panel its peer name too), and
 * the stored lines their peer / group /
 * sender names. Beside them the chat
 * log, the IM thread and log, the
 * wrapped log row, the chat-session
 * invite entry / log / panel state, the
 * force-close and start-reply words and
 * the typing entry / presence carried
 * no override at all. All now stand
 * redacted; the fields still carry the
 * real values. No check claims a chat
 * or IM action ran on a headset. Docs:
 * docs/M6-CHAT-IM-PANEL-SECRET-TOSTRING.md.
 */
internal fun chatImPanelSecretToStringChecks(
    seed: File,
) {
    // --- 576. M6, chat / IM panel secret
    // toString, step 522 (docs/
    // M6-CHAT-IM-PANEL-SECRET-TOSTRING.md).
    val secret = "Secret522"
    val pid = UUID(0L, 522L)
    val chatLine = ChatLine(
        "$secret Speaker", "$secret words",
        ChatKind.SAY, false, 522L, pid,
    )
    val chatLog = VrChatLog(listOf(chatLine), 1)
    val row = ChatLogRow("$secret wrapped", 3)
    check("chat words hide sender and text") {
        val words = listOf(chatLine, chatLog, row)
            .toString()
        !words.contains(secret) &&
            chatLine.toString()
                .contains("sender=<redacted>") &&
            chatLog.toString()
                .contains("lines=<redacted:1>") &&
            chatLog.toString().contains("unread=1") &&
            row.toString()
                .contains("text=<redacted>") &&
            row.toString().contains("lineIndex=3") &&
            chatLine.sender == "$secret Speaker" &&
            chatLog.lines.size == 1 &&
            row.text == "$secret wrapped"
    }
    val imLine = ImLine(
        "$secret Peer", "$secret reply", false, 522L,
    )
    val thread = ImThread(
        pid, "$secret Peer", listOf(imLine), 1,
    )
    val imLog = VrImLog(mapOf(pid to thread), pid)
    val imSend = ImSend(pid, "$secret Peer", "$secret out")
    check("im words hide peer sender and text") {
        val words = listOf(imLine, thread, imLog, imSend)
            .toString()
        !words.contains(secret) &&
            imLine.toString()
                .contains("senderName=<redacted>") &&
            thread.toString()
                .contains("peerName=<redacted>") &&
            thread.toString()
                .contains("lines=<redacted:1>") &&
            imLog.toString()
                .contains("threads=<redacted:1>") &&
            imLog.toString().contains("totalUnread=1") &&
            imSend.toString()
                .contains("toName=<redacted>") &&
            thread.peerName == "$secret Peer" &&
            imLog.threads.size == 1 &&
            imSend.text == "$secret out"
    }
    val chatPanel = ChatPanelState(
        lines = listOf(chatLine),
        status = "$secret status",
        typingLine = "$secret is typing",
    )
    val imPanel = ImPanelState(
        ImPanelMode.THREAD,
        threads = listOf(thread),
        peerName = "$secret Peer",
        lines = listOf(imLine),
        status = "$secret status",
        typingLine = "$secret is typing",
    )
    check("panel words hide lines names and status") {
        val words = listOf(chatPanel, imPanel).toString()
        !words.contains(secret) &&
            chatPanel.toString()
                .contains("lines=<redacted:1>") &&
            chatPanel.toString()
                .contains("status=<redacted>") &&
            chatPanel.toString()
                .contains("typingLine=<redacted>") &&
            imPanel.toString()
                .contains("threads=<redacted:1>") &&
            imPanel.toString()
                .contains("peerName=<redacted>") &&
            imPanel.toString()
                .contains("lines=<redacted:1>") &&
            chatPanel.status == "$secret status" &&
            imPanel.peerName == "$secret Peer"
    }
    val storedIm = StoredImLine(
        pid, "$secret Peer", "$secret Peer",
        "$secret stored", false, 522L,
    )
    val storedGroup = StoredGroupLine(
        pid, pid, "$secret Group", "$secret Speaker",
        "$secret stored", false, 522L, pid,
    )
    check("stored words hide peer group and sender") {
        val words = listOf(storedIm, storedGroup)
            .toString()
        !words.contains(secret) &&
            storedIm.toString()
                .contains("peerName=<redacted>") &&
            storedIm.toString()
                .contains("senderName=<redacted>") &&
            storedGroup.toString()
                .contains("groupName=<redacted>") &&
            storedGroup.toString()
                .contains("senderName=<redacted>") &&
            storedIm.peerName == "$secret Peer" &&
            storedGroup.groupName == "$secret Group"
    }
    val invite = ChatSessionInviteEntry(
        pid, pid, "$secret Inviter",
        "$secret join us", false,
    )
    val inviteLog = VrChatSessionInviteLog(
        mapOf(pid to invite), pid,
    )
    val invitePanel = ChatSessionInvitePanelState(
        invites = listOf(invite),
        status = "$secret status",
    )
    check("invite words hide inviter message and status") {
        val words = listOf(invite, inviteLog, invitePanel)
            .toString()
        !words.contains(secret) &&
            invite.toString()
                .contains("fromName=<redacted>") &&
            invite.toString()
                .contains("message=<redacted>") &&
            inviteLog.toString()
                .contains("entries=<redacted:1>") &&
            inviteLog.toString()
                .contains("totalPending=1") &&
            invitePanel.toString()
                .contains("invites=<redacted:1>") &&
            invitePanel.toString()
                .contains("status=<redacted>") &&
            invite.fromName == "$secret Inviter" &&
            invitePanel.status == "$secret status"
    }
    val forceClose = ForceCloseChatSession(
        pid, "$secret reason",
    )
    val startReply = ChatSessionStartReply(
        pid, true, pid, "$secret Session",
    )
    val typingEntry = TypingEntry(pid, "$secret Peer", 522L)
    val typing = VrTyping(mapOf(pid to typingEntry))
    check("session and typing words hide names and reason") {
        val words = listOf(
            forceClose, startReply, typingEntry, typing,
        ).toString()
        !words.contains(secret) &&
            forceClose.toString()
                .contains("reason=<redacted>") &&
            startReply.toString()
                .contains("sessionName=<redacted>") &&
            startReply.toString().contains("success=true") &&
            typingEntry.toString()
                .contains("peerName=<redacted>") &&
            typing.toString()
                .contains("entries=<redacted:1>") &&
            forceClose.reason == "$secret reason" &&
            startReply.sessionName == "$secret Session" &&
            typingEntry.peerName == "$secret Peer"
    }
    check("a list of the words hides every value") {
        val word = listOf(
            chatLine, chatLog, row, imLine, thread,
            imLog, imSend, chatPanel, imPanel,
            storedIm, storedGroup, invite, inviteLog,
            invitePanel, forceClose, startReply,
            typingEntry, typing,
        ).toString()
        !word.contains(secret)
    }
    check("all eighteen words are overridden") {
        val xr = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        fun overrides(path: String): Int =
            File(seed, path).readText()
                .split("override fun toString").size - 1
        // Eleven new overrides this step
        // (chat log, IM thread / log, log
        // row, invite entry / log / panel,
        // force-close, start reply, typing
        // entry / presence); seven earlier
        // words tightened in place.
        overrides(xr + "VrChat.kt") == 3 &&
            overrides(xr + "VrInstantMessage.kt") == 4 &&
            overrides(xr + "VrChatScrollback.kt") == 1 &&
            overrides(
                xr + "VrChatSessionInvite.kt",
            ) == 2 &&
            overrides(
                xr + "VrChatSessionInvitePanel.kt",
            ) == 1 &&
            overrides(
                xr + "VrChatSessionEventReply.kt",
            ) == 1 &&
            overrides(
                xr + "VrChatSessionStartReply.kt",
            ) == 1 &&
            overrides(xr + "VrTyping.kt") == 2
    }
}
