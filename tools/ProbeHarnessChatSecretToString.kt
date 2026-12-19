package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ChatKind
import app.linkpoint.quest.xr.ChatLine
import app.linkpoint.quest.xr.ChatLogRow
import app.linkpoint.quest.xr.ChatPanelState
import app.linkpoint.quest.xr.ChatSend
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 555 (M6 step 501)
 * lives in its own file, like sections
 * 332-554. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-500 redacted the login,
 * capture, face, pose, keyboard, IM and
 * group types, but the nearby-chat types
 * still exposed their text: a ChatLine
 * printed it (whispers included), a
 * ChatSend printed the unsent line, and
 * the ChatPanelState snapshot printed
 * its draft, the typed filter query and
 * the wrapped message rows. All three
 * now stand redacted. No check claims a
 * message was read on a headset.
 * Docs: docs/M6-CHAT-SECRET-TOSTRING.md.
 */
internal fun chatSecretToStringChecks(seed: File) {
    // --- 555. M6, chat secret toString,
    // step 501
    // (docs/M6-CHAT-SECRET-TOSTRING.md).
    val sender = UUID(0L, 9L)
    val line = ChatLine(
        sender = "Pyn",
        text = "meet-me-secret",
        kind = ChatKind.WHISPER,
        own = false,
        atEpochMs = 42L,
        senderId = sender,
    )
    check("chat line word hides the text") {
        val word = line.toString()
        !word.contains("meet-me") && !word.contains("secret")
    }
    check("chat line word stands redacted, sender redacted") {
        line.toString() ==
            "ChatLine(sender=<redacted>, text=<redacted>, " +
            "kind=WHISPER, own=false, atEpochMs=42, " +
            "senderId=$sender)"
    }
    check("chat line text still reaches its field") {
        line.text == "meet-me-secret" && line.describe() ==
            "Pyn (whisper): meet-me-secret"
    }
    val send = ChatSend("reply-secret", ChatKind.WHISPER, 0, 5)
    check("chat send word hides the text") {
        val word = send.toString()
        !word.contains("reply") && !word.contains("secret")
    }
    check("chat send word stands redacted, channel stays") {
        send.toString() ==
            "ChatSend(text=<redacted>, kind=WHISPER, " +
            "chatType=0, channel=5)"
    }
    check("chat send text still reaches its field") {
        send.text == "reply-secret" && send.channel == 5
    }
    val state = ChatPanelState(
        lines = listOf(line),
        draft = "draft-secret",
        cursor = 5,
        filterQuery = "filter-secret",
        wrappedRows = listOf(ChatLogRow("wrapped-secret", 0)),
    )
    check("chat panel word hides draft and query") {
        val word = state.toString()
        !word.contains("draft-secret") &&
            !word.contains("filter-secret")
    }
    check("chat panel word hides lines and wrapped rows") {
        val word = state.toString()
        !word.contains("meet-me") &&
            !word.contains("wrapped-secret")
    }
    check("chat panel word stands redacted, cursor stays") {
        val word = state.toString()
        word.contains("cursor=5") &&
            word.contains("draft=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("wrappedRows=<redacted>")
    }
    check("chat panel draft still reaches its field") {
        state.draft == "draft-secret" && state.cursor == 5 &&
            state.wrappedRows?.first()?.text == "wrapped-secret"
    }
    check("empty chat panel word stands redacted") {
        ChatPanelState().toString().contains("draft=<redacted>")
    }
    check("all three words are overridden in source") {
        val chatFile = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/" +
                "VrChat.kt",
        ).readText()
        val panel = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/" +
                "VrChatPanel.kt",
        ).readText()
        chatFile.contains("ChatLine(sender=") &&
            chatFile.contains("text=<redacted>") &&
            panel.contains("draft=<redacted>") &&
            panel.contains("wrappedRows=<redacted>") &&
            chatFile.split("override fun toString").size - 1 == 3 &&
            panel.split("override fun toString").size - 1 == 1
    }
}
