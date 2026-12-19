package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.LureAnswerState
import app.linkpoint.quest.xr.LurePanelMode
import app.linkpoint.quest.xr.LurePanelState
import app.linkpoint.quest.xr.LureSend
import app.linkpoint.quest.xr.TeleportLureEntry
import app.linkpoint.quest.xr.TeleportRequestAnswerState
import app.linkpoint.quest.xr.TeleportRequestEntry
import app.linkpoint.quest.xr.TeleportRequestPanelMode
import app.linkpoint.quest.xr.TeleportRequestPanelState
import app.linkpoint.quest.xr.TeleportRequestSend
import app.linkpoint.quest.xr.VrLureLog
import app.linkpoint.quest.xr.VrTeleportRequestLog
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 559 (M6 step 505)
 * lives in its own file, like sections
 * 332-558. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-504 redacted the login,
 * capture, keyboard, conversation,
 * stored-log, script-dialog and
 * friendship types, but the teleport
 * invitation types still exposed their
 * text: the lure and request entries
 * printed the private message, the
 * outgoing request the unsent message,
 * and both panel states a status plus
 * two typed filter queries. All five
 * now stand redacted; the fields still
 * carry the real values to the panels
 * and the wire. No check claims an
 * invitation was answered on a headset.
 * Docs: docs/M6-TELEPORT-SECRET-TOSTRING.md.
 */
internal fun teleportSecretToStringChecks(seed: File) {
    // --- 559. M6, teleport secret
    // toString, step 505
    // (docs/M6-TELEPORT-SECRET-TOSTRING.md).
    val sessionId = UUID(0L, 41L)
    val fromId = UUID(0L, 42L)
    val lure = TeleportLureEntry(
        sessionId = sessionId,
        fromId = fromId,
        fromName = "Pyn",
        text = "lure-secret",
        answer = LureAnswerState.PENDING,
    )
    check("lure entry word hides the lure text") {
        !lure.toString().contains("secret")
    }
    check("lure entry word stands redacted, ids stay") {
        lure.toString() ==
            "TeleportLureEntry(sessionId=$sessionId, " +
            "fromId=$fromId, fromName=Pyn, " +
            "text=<redacted>, answer=PENDING)"
    }
    check("lure entry fields still carry the values") {
        lure.text == "lure-secret" &&
            lure.describe() == "Pyn: lure-secret" &&
            !lure.isAnswered
    }
    check("the lure log and send words hide the text") {
        val logWord = VrLureLog(
            mapOf(sessionId to lure), sessionId,
        ).toString()
        // Step 534: the log word count-
        // redacts its entries.
        !logWord.contains("secret") &&
            logWord.contains("entries=<redacted:1>") &&
            !LureSend(lure, accept = true)
                .toString().contains("secret")
    }
    val lureState = LurePanelState(
        mode = LurePanelMode.LURE,
        lures = listOf(lure),
        lure = lure,
        status = "FILTER: lure-filter-secret",
        statusError = true,
        filterQuery = "lure-filter-secret",
        listedCount = 1,
        totalCount = 2,
        listPage = 1,
        listPageCount = 2,
        messageFilterQuery = "lure-message-secret",
        messagePage = 3,
    )
    check("lure panel word hides status and queries") {
        val word = lureState.toString()
        !word.contains("secret") &&
            word.contains("lures=<redacted:1>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains(
                "messageFilterQuery=<redacted>",
            ) &&
            word.contains("totalCount=2") &&
            word.contains("messagePage=3")
    }
    check("lure panel fields still carry the values") {
        lureState.filterQuery == "lure-filter-secret" &&
            lureState.messageFilterQuery ==
                "lure-message-secret" &&
            lureState.lure === lure
    }
    val request = TeleportRequestEntry(
        fromId = fromId,
        fromName = "Pyn",
        text = "request-secret",
        answer = TeleportRequestAnswerState.PENDING,
    )
    check("request entry word hides the request text") {
        !request.toString().contains("secret")
    }
    check("request entry word stands redacted, id stays") {
        request.toString() ==
            "TeleportRequestEntry(fromId=$fromId, " +
            "fromName=Pyn, text=<redacted>, " +
            "answer=PENDING)"
    }
    check("request entry fields still carry the values") {
        request.text == "request-secret" &&
            request.describe() == "Pyn: request-secret" &&
            !request.isAnswered
    }
    check("the request log word hides every text") {
        val word = VrTeleportRequestLog(
            mapOf(fromId to request), fromId,
        ).toString()
        // Step 534: the log word count-
        // redacts its entries.
        !word.contains("secret") &&
            word.contains("entries=<redacted:1>")
    }
    val send = TeleportRequestSend(
        toId = fromId,
        message = "request-send-secret",
    )
    check("request send word hides the message") {
        !send.toString().contains("secret")
    }
    check("request send word stands redacted, id stays") {
        send.toString() ==
            "TeleportRequestSend(toId=$fromId, " +
            "message=<redacted>)"
    }
    check("request send field still carries the message") {
        send.message == "request-send-secret" &&
            send.toId == fromId
    }
    val requestState = TeleportRequestPanelState(
        mode = TeleportRequestPanelMode.REQUEST,
        requests = listOf(request),
        request = request,
        status = "FILTER: request-filter-secret",
        statusError = true,
        filterQuery = "request-filter-secret",
        listedCount = 1,
        totalCount = 2,
        listPage = 1,
        listPageCount = 2,
        messageFilterQuery = "request-message-secret",
        messagePage = 3,
    )
    check("request panel word hides status and queries") {
        val word = requestState.toString()
        !word.contains("secret") &&
            word.contains("requests=<redacted:1>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains(
                "messageFilterQuery=<redacted>",
            ) &&
            word.contains("totalCount=2") &&
            word.contains("messagePage=3")
    }
    check("request panel fields still carry the values") {
        requestState.filterQuery ==
            "request-filter-secret" &&
            requestState.messageFilterQuery ==
                "request-message-secret" &&
            requestState.request === request
    }
    check("a list of teleport states hides every text") {
        !listOf(lure, lureState, request, send, requestState)
            .toString().contains("secret")
    }
    check("all five words are overridden in source") {
        val xr = "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/"
        val lureSrc = File(seed, xr + "VrTeleportLure.kt")
            .readText()
        val lurePanel = File(
            seed, xr + "VrTeleportLurePanel.kt",
        ).readText()
        val requestSrc = File(
            seed, xr + "VrTeleportRequest.kt",
        ).readText()
        val requestPanel = File(
            seed, xr + "VrTeleportRequestPanel.kt",
        ).readText()
        // Step 534 added both log words.
        lureSrc.split("override fun toString").size - 1 == 2 &&
            lureSrc.contains("text=<redacted>") &&
            lurePanel.contains("LurePanelState(mode=") &&
            lurePanel.contains("status=<redacted>") &&
            requestSrc.split("override fun toString")
                .size - 1 == 3 &&
            requestSrc.contains("text=<redacted>") &&
            requestSrc.contains("message=<redacted>") &&
            requestPanel.contains(
                "TeleportRequestPanelState(mode=",
            ) &&
            requestPanel.contains("status=<redacted>")
    }
}
