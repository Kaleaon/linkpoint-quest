package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ScriptDialogAnswer
import app.linkpoint.quest.xr.ScriptDialogEntry
import app.linkpoint.quest.xr.ScriptDialogPanelState
import app.linkpoint.quest.xr.VrScriptDialogs
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 557 (M6 step 503)
 * lives in its own file, like sections
 * 332-556. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-502 redacted the login,
 * capture, keyboard and conversation
 * types, but the script-dialog types
 * still exposed their text: the entry
 * printed the script's message and its
 * button labels, the answer the chosen
 * label, and the panel state the unsent
 * textbox draft, the typed filter query
 * and a status that can embed that
 * query. All three now stand redacted;
 * the fields still carry the real values
 * to the panel and the wire. No check
 * claims a dialog was answered on a
 * headset.
 * Docs: docs/M6-SCRIPT-DIALOG-SECRET-TOSTRING.md.
 */
internal fun scriptDialogSecretToStringChecks(seed: File) {
    // --- 557. M6, script-dialog secret
    // toString, step 503
    // (docs/M6-SCRIPT-DIALOG-SECRET-TOSTRING.md).
    val objectId = UUID(0L, 21L)
    val entry = ScriptDialogEntry(
        objectId = objectId,
        objectName = "Vendor",
        ownerName = "Pyn",
        message = "dialog-message-secret",
        channel = -7,
        buttons = listOf("button-secret-a", "button-secret-b"),
        seq = 9L,
    )
    check("dialog entry word hides message and buttons") {
        val word = entry.toString()
        !word.contains("dialog-message") &&
            !word.contains("button-secret") &&
            !word.contains("secret")
    }
    check("dialog entry word stands redacted, ids stay") {
        entry.toString() ==
            "ScriptDialogEntry(objectId=$objectId, " +
            "objectName=Vendor, ownerName=Pyn, " +
            "message=<redacted>, channel=-7, " +
            "buttons=<redacted:2>, seq=9)"
    }
    check("dialog entry fields still carry the values") {
        entry.message == "dialog-message-secret" &&
            entry.buttons == listOf("button-secret-a", "button-secret-b") &&
            !entry.isTextBox
    }
    check("the queue word hides every dialog text") {
        val word = VrScriptDialogs(listOf(entry)).toString()
        // Step 534: the queue word count-
        // redacts its entries.
        !word.contains("secret") &&
            word.contains("entries=<redacted:1>")
    }
    val answer = VrScriptDialogs(listOf(entry)).answerFor(entry, 1)
    check("dialog answer word hides the label") {
        answer != null && !answer.toString().contains("secret")
    }
    check("dialog answer word stands redacted, index stays") {
        answer?.toString() ==
            "ScriptDialogAnswer(objectId=$objectId, " +
            "channel=-7, buttonIndex=1, label=<redacted>)"
    }
    check("dialog answer label still reaches its field") {
        answer?.label == "button-secret-b" &&
            ScriptDialogAnswer(objectId, -7, 0, "x").label == "x"
    }
    val state = ScriptDialogPanelState(
        entry = entry,
        draft = "textbox-draft-secret",
        cursor = 4,
        messagePage = 1,
        filterQuery = "filter-query-secret",
        status = "FILTER \"filter-query-secret\": 1 OF 2",
        statusError = true,
    )
    check("dialog panel word hides draft, query and status") {
        val word = state.toString()
        !word.contains("textbox-draft") &&
            !word.contains("filter-query") &&
            !word.contains("secret")
    }
    check("dialog panel word stands redacted, page stays") {
        state.toString().contains("draft=<redacted>") &&
            state.toString().contains("filterQuery=<redacted>") &&
            state.toString().contains("status=<redacted>") &&
            state.toString().contains("messagePage=1") &&
            state.toString().contains("statusError=true")
    }
    check("dialog panel fields still carry the values") {
        state.draft == "textbox-draft-secret" &&
            state.filterQuery == "filter-query-secret" &&
            state.entry === entry
    }
    check("a list of dialog states hides every text") {
        val word = listOf(entry, state).toString()
        !word.contains("secret")
    }
    check("all three words are overridden in source") {
        val dialog = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/" +
                "VrScriptDialog.kt",
        ).readText()
        val panel = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/" +
                "VrScriptDialogPanel.kt",
        ).readText()
        // Step 534 added the queue word.
        dialog.split("override fun toString").size - 1 == 3 &&
            dialog.contains("message=<redacted>") &&
            dialog.contains("label=<redacted>") &&
            panel.contains("ScriptDialogPanelState(entry=") &&
            panel.contains("draft=<redacted>")
    }
}
