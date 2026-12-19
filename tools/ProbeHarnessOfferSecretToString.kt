package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.InventoryOfferEntry
import app.linkpoint.quest.xr.OfferAnswerState
import app.linkpoint.quest.xr.OfferPanelMode
import app.linkpoint.quest.xr.OfferPanelState
import app.linkpoint.quest.xr.OfferSend
import app.linkpoint.quest.xr.VrOfferLog
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 560 (M6 step 506)
 * lives in its own file, like sections
 * 332-559. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-505 redacted the login,
 * capture, keyboard, conversation,
 * stored-log, script-dialog, friendship
 * and teleport types, but the inventory
 * offer types still exposed their text:
 * the entry printed the offer's text,
 * and the panel state a status plus two
 * typed filter queries. Both now stand
 * redacted; the fields still carry the
 * real values to the panel and the wire.
 * No check claims an offer was answered
 * on a headset.
 * Docs: docs/M6-OFFER-SECRET-TOSTRING.md.
 */
internal fun offerSecretToStringChecks(seed: File) {
    // --- 560. M6, offer secret toString,
    // step 506
    // (docs/M6-OFFER-SECRET-TOSTRING.md).
    val sessionId = UUID(0L, 51L)
    val fromId = UUID(0L, 52L)
    val objectId = UUID(0L, 53L)
    val offer = InventoryOfferEntry(
        sessionId = sessionId,
        fromId = fromId,
        fromName = "Pyn",
        text = "offer-secret",
        assetType = 6,
        objectId = objectId,
        isTaskOffer = true,
        bucket = byteArrayOf(1, 2, 3),
        answer = OfferAnswerState.PENDING,
        atEpochMs = 1234L,
    )
    check("offer entry word hides the offer text") {
        !offer.toString().contains("secret")
    }
    check("offer entry word stands redacted, ids stay") {
        offer.toString() ==
            "InventoryOfferEntry(sessionId=$sessionId, " +
            "fromId=$fromId, fromName=<redacted>, " +
            "text=<redacted>, assetType=6, " +
            "objectId=$objectId, isTaskOffer=true, " +
            "bucket=<redacted:3>, answer=PENDING, " +
            "atEpochMs=1234)"
    }
    check("offer entry fields still carry the values") {
        offer.text == "offer-secret" &&
            offer.describe() == "Pyn: offer-secret" &&
            offer.bucket.contentEquals(
                byteArrayOf(1, 2, 3),
            ) && !offer.isAnswered
    }
    check("the offer log and send words hide the text") {
        val logWord = VrOfferLog(
            mapOf(sessionId to offer), sessionId,
        ).toString()
        !logWord.contains("secret") &&
            logWord.contains("<redacted:") &&
            !OfferSend(offer, accept = true)
                .toString().contains("secret")
    }
    val state = OfferPanelState(
        mode = OfferPanelMode.OFFER,
        offers = listOf(offer),
        offer = offer,
        status = "FILTER: offer-filter-secret",
        statusError = true,
        filterQuery = "offer-filter-secret",
        listedCount = 1,
        totalCount = 2,
        listPage = 1,
        listPageCount = 2,
        detailFilterQuery = "offer-detail-secret",
        detailPage = 3,
    )
    check("offer panel word hides status and queries") {
        val word = state.toString()
        !word.contains("secret") &&
            word.contains("offers=<redacted:1>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains(
                "detailFilterQuery=<redacted>",
            ) &&
            word.contains("totalCount=2") &&
            word.contains("detailPage=3")
    }
    check("offer panel fields still carry the values") {
        state.filterQuery == "offer-filter-secret" &&
            state.detailFilterQuery ==
                "offer-detail-secret" &&
            state.offer === offer
    }
    check("a list of offer states hides every text") {
        !listOf(offer, state).toString()
            .contains("secret")
    }
    check("both words are overridden in source") {
        val xr = "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/"
        val offerSrc = File(
            seed, xr + "VrInventoryOffer.kt",
        ).readText()
        val panelSrc = File(
            seed, xr + "VrOfferPanel.kt",
        ).readText()
        offerSrc.split("override fun toString")
            .size - 1 == 3 &&
            offerSrc.contains("text=<redacted>") &&
            offerSrc.contains("bucket=<redacted:") &&
            panelSrc.split("override fun toString")
            .size - 1 == 1 &&
            panelSrc.contains("OfferPanelState(mode=") &&
            panelSrc.contains("status=<redacted>")
    }
}
