package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ChatLogRow
import app.linkpoint.quest.xr.ImLine
import app.linkpoint.quest.xr.ImPanelMode
import app.linkpoint.quest.xr.ImPanelState
import app.linkpoint.quest.xr.ImSend
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 553 (M6 step 499)
 * lives in its own file, like sections
 * 332-552. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-498 redacted the login,
 * capture, face, pose and keyboard
 * types, but the 1:1 IM types still
 * exposed private conversation: an
 * ImLine printed its text, an ImSend
 * printed the unsent reply, and the
 * ImPanelState snapshot printed its
 * draft, the typed filter queries and
 * the wrapped message rows. All three
 * now stand redacted. No check claims
 * a message was read on a headset.
 * Docs: docs/M6-IM-SECRET-TOSTRING.md.
 */
internal fun imSecretToStringChecks(seed: File) {
    // --- 553. M6, IM secret toString,
    // step 499
    // (docs/M6-IM-SECRET-TOSTRING.md).
    val line = ImLine(
        senderName = "Pyn",
        text = "meet-me-secret",
        own = false,
        atEpochMs = 42L,
    )
    check("im line word hides the text") {
        val word = line.toString()
        !word.contains("meet-me") && !word.contains("secret")
    }
    check("im line word stands redacted, sender redacted") {
        line.toString() ==
            "ImLine(senderName=<redacted>, text=<redacted>, " +
            "own=false, atEpochMs=42)"
    }
    check("im line text still reaches its field") {
        line.text == "meet-me-secret" && line.describe() ==
            "Pyn: meet-me-secret"
    }
    val peer = UUID(0L, 7L)
    val send = ImSend(peer, "Pyn", "reply-secret")
    check("im send word hides the text") {
        val word = send.toString()
        !word.contains("reply") && !word.contains("secret")
    }
    check("im send word stands redacted, recipient redacted") {
        send.toString() ==
            "ImSend(toId=$peer, toName=<redacted>, text=<redacted>)"
    }
    check("im send text still reaches its field") {
        send.text == "reply-secret" && send.toId == peer
    }
    val state = ImPanelState(
        mode = ImPanelMode.THREAD,
        peerName = "Pyn",
        lines = listOf(line),
        draft = "draft-secret",
        cursor = 5,
        filterQuery = "filter-secret",
        logFilterQuery = "logfilter-secret",
        wrappedRows = listOf(ChatLogRow("wrapped-secret", 0)),
    )
    check("im panel word hides draft and queries") {
        val word = state.toString()
        !word.contains("draft-secret") &&
            !word.contains("filter-secret") &&
            !word.contains("logfilter-secret")
    }
    check("im panel word hides lines and wrapped rows") {
        val word = state.toString()
        !word.contains("meet-me") &&
            !word.contains("wrapped-secret")
    }
    check("im panel word stands redacted, mode stays") {
        val word = state.toString()
        word.contains("mode=THREAD") &&
            word.contains("draft=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("logFilterQuery=<redacted>") &&
            word.contains("wrappedRows=<redacted>")
    }
    check("im panel draft still reaches its field") {
        state.draft == "draft-secret" && state.cursor == 5 &&
            state.wrappedRows?.first()?.text == "wrapped-secret"
    }
    check("empty im panel word stands redacted") {
        ImPanelState(mode = ImPanelMode.LIST)
            .toString().contains("draft=<redacted>")
    }
    check("all three words are overridden in source") {
        val im = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/" +
                "VrInstantMessage.kt",
        ).readText()
        val panel = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/" +
                "VrImPanel.kt",
        ).readText()
        im.contains("ImLine(senderName=") &&
            im.contains("text=<redacted>") &&
            panel.contains("draft=<redacted>") &&
            panel.contains("wrappedRows=<redacted>") &&
            im.split("override fun toString").size - 1 == 4 &&
            panel.split("override fun toString").size - 1 == 1
    }
}
