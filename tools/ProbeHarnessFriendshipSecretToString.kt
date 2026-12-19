package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.FriendAnswerState
import app.linkpoint.quest.xr.FriendPanelMode
import app.linkpoint.quest.xr.FriendPanelState
import app.linkpoint.quest.xr.FriendRequestSend
import app.linkpoint.quest.xr.FriendshipOfferEntry
import app.linkpoint.quest.xr.VrFriendLog
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 558 (M6 step 504)
 * lives in its own file, like sections
 * 332-557. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-503 redacted the login,
 * capture, keyboard, conversation and
 * script-dialog types, but the
 * friendship-offer types still exposed
 * their text: the entry printed the
 * offer's message, the outgoing request
 * the unsent message, and the panel
 * state a status that can embed the
 * armed request message plus both typed
 * filter queries. All three now stand
 * redacted; the fields still carry the
 * real values to the panel and the wire.
 * No check claims an offer was answered
 * on a headset.
 * Docs: docs/M6-FRIENDSHIP-SECRET-TOSTRING.md.
 */
internal fun friendshipSecretToStringChecks(seed: File) {
    // --- 558. M6, friendship secret
    // toString, step 504
    // (docs/M6-FRIENDSHIP-SECRET-TOSTRING.md).
    val sessionId = UUID(0L, 31L)
    val fromId = UUID(0L, 32L)
    val entry = FriendshipOfferEntry(
        sessionId = sessionId,
        fromId = fromId,
        fromName = "Pyn",
        text = "friend-offer-secret",
        answer = FriendAnswerState.PENDING,
        atEpochMs = 123L,
    )
    check("friend entry word hides the offer text") {
        val word = entry.toString()
        !word.contains("friend-offer") &&
            !word.contains("secret")
    }
    check("friend entry word stands redacted, ids stay") {
        entry.toString() ==
            "FriendshipOfferEntry(sessionId=$sessionId, " +
            "fromId=$fromId, fromName=<redacted:true>, " +
            "text=<redacted>, answer=PENDING, " +
            "atEpochMs=123)"
    }
    check("friend entry fields still carry the values") {
        entry.text == "friend-offer-secret" &&
            entry.describe() == "Pyn: friend-offer-secret" &&
            !entry.isAnswered
    }
    check("the friend log word hides every offer text") {
        val word = VrFriendLog(
            mapOf(sessionId to entry), sessionId,
        ).toString()
        !word.contains("secret") &&
            word.contains("entries=<redacted:1>")
    }
    val send = FriendRequestSend(
        toId = fromId,
        message = "friend-request-secret",
        fromName = "Kal",
    )
    check("friend request word hides the message") {
        !send.toString().contains("secret")
    }
    check("friend request word stands redacted, id stays") {
        send.toString() ==
            "FriendRequestSend(toId=$fromId, " +
            "message=<redacted>, fromName=<redacted:true>)"
    }
    check("friend request field still carries the message") {
        send.message == "friend-request-secret" &&
            send.toId == fromId
    }
    val state = FriendPanelState(
        mode = FriendPanelMode.FRIEND,
        friends = listOf(entry),
        friend = entry,
        status = "REQUEST: friend-request-secret",
        statusError = true,
        filterQuery = "filter-query-secret",
        listedCount = 1,
        totalCount = 2,
        listPage = 1,
        listPageCount = 2,
        messageFilterQuery = "message-query-secret",
        messagePage = 3,
    )
    check("friend panel word hides status and queries") {
        val word = state.toString()
        !word.contains("friend-request") &&
            !word.contains("filter-query") &&
            !word.contains("message-query") &&
            !word.contains("secret")
    }
    check("friend panel word stands redacted, counts stay") {
        state.toString().contains("friends=<redacted:1>") &&
            state.toString().contains("status=<redacted>") &&
            state.toString().contains("filterQuery=<redacted>") &&
            state.toString()
                .contains("messageFilterQuery=<redacted>") &&
            state.toString().contains("totalCount=2") &&
            state.toString().contains("messagePage=3")
    }
    check("friend panel fields still carry the values") {
        state.filterQuery == "filter-query-secret" &&
            state.messageFilterQuery == "message-query-secret" &&
            state.friend === entry
    }
    check("a list of friendship states hides every text") {
        !listOf(entry, send, state).toString()
            .contains("secret")
    }
    check("all three words are overridden in source") {
        val offer = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/" +
                "VrFriendshipOffer.kt",
        ).readText()
        val panel = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/" +
                "VrFriendPanel.kt",
        ).readText()
        offer.split("override fun toString").size - 1 == 5 &&
            offer.contains("text=<redacted>") &&
            offer.contains("message=<redacted>") &&
            panel.contains("FriendPanelState(mode=") &&
            panel.contains("status=<redacted>")
    }
}
