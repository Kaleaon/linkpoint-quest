package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ChatLogRow
import app.linkpoint.quest.xr.GroupLine
import app.linkpoint.quest.xr.GroupPanelMode
import app.linkpoint.quest.xr.GroupPanelState
import app.linkpoint.quest.xr.GroupSend
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 554 (M6 step 500)
 * lives in its own file, like sections
 * 332-553. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-499 redacted the login,
 * capture, face, pose, keyboard and IM
 * types, but the group-chat types still
 * exposed private conversation: a
 * GroupLine printed its text, a
 * GroupSend printed the unsent reply,
 * and the GroupPanelState snapshot
 * printed its draft, the typed filter
 * queries and the wrapped message rows.
 * All three now stand redacted. No
 * check claims a message was read on a
 * headset.
 * Docs: docs/M6-GROUP-SECRET-TOSTRING.md.
 */
internal fun groupSecretToStringChecks(seed: File) {
    // --- 554. M6, group secret toString,
    // step 500
    // (docs/M6-GROUP-SECRET-TOSTRING.md).
    val sender = UUID(0L, 9L)
    val line = GroupLine(
        senderName = "Pyn",
        text = "meet-me-secret",
        own = false,
        atEpochMs = 42L,
        senderId = sender,
    )
    check("group line word hides the text") {
        val word = line.toString()
        !word.contains("meet-me") && !word.contains("secret")
    }
    check("group line word stands redacted, sender stays") {
        line.toString() ==
            "GroupLine(senderName=<redacted>, text=<redacted>, " +
            "own=false, atEpochMs=42, senderId=$sender)"
    }
    check("group line text still reaches its field") {
        line.text == "meet-me-secret" && line.describe() ==
            "Pyn: meet-me-secret"
    }
    val session = UUID(0L, 7L)
    val group = UUID(0L, 8L)
    val send = GroupSend(session, group, "reply-secret")
    check("group send word hides the text") {
        val word = send.toString()
        !word.contains("reply") && !word.contains("secret")
    }
    check("group send word stands redacted, ids stay") {
        send.toString() ==
            "GroupSend(sessionId=$session, groupId=$group, " +
            "text=<redacted>)"
    }
    check("group send text still reaches its field") {
        send.text == "reply-secret" && send.groupId == group
    }
    val state = GroupPanelState(
        mode = GroupPanelMode.SESSION,
        groupName = "Family",
        lines = listOf(line),
        draft = "draft-secret",
        cursor = 5,
        filterQuery = "filter-secret",
        logFilterQuery = "logfilter-secret",
        wrappedRows = listOf(ChatLogRow("wrapped-secret", 0)),
    )
    check("group panel word hides draft and queries") {
        val word = state.toString()
        !word.contains("draft-secret") &&
            !word.contains("filter-secret") &&
            !word.contains("logfilter-secret")
    }
    check("group panel word hides lines and wrapped rows") {
        val word = state.toString()
        !word.contains("meet-me") &&
            !word.contains("wrapped-secret")
    }
    check("group panel word stands redacted, mode stays") {
        val word = state.toString()
        word.contains("mode=SESSION") &&
            word.contains("draft=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("logFilterQuery=<redacted>") &&
            word.contains("wrappedRows=<redacted>")
    }
    check("group panel draft still reaches its field") {
        state.draft == "draft-secret" && state.cursor == 5 &&
            state.wrappedRows?.first()?.text == "wrapped-secret"
    }
    check("empty group panel word stands redacted") {
        GroupPanelState(mode = GroupPanelMode.LIST)
            .toString().contains("draft=<redacted>")
    }
    check("all three words are overridden in source") {
        val sessionFile = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/" +
                "VrGroupSession.kt",
        ).readText()
        val panel = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/" +
                "VrGroupPanel.kt",
        ).readText()
        sessionFile.contains("GroupLine(senderName=") &&
            sessionFile.contains("text=<redacted>") &&
            panel.contains("draft=<redacted>") &&
            panel.contains("wrappedRows=<redacted>") &&
            sessionFile.split("override fun toString").size - 1 == 4 &&
            panel.split("override fun toString").size - 1 == 1
    }
}
