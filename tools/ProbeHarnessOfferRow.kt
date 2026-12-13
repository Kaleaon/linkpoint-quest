package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.InventoryOfferEntry
import app.linkpoint.quest.xr.OfferAnswerState
import app.linkpoint.quest.xr.OfferPanelMode
import app.linkpoint.quest.xr.OfferPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderOfferPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 340 (M6 step 286) lives in its
 * own file, like sections 332-339: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun offerRowFitChecks() {
    fun countPx(
        pixels: ByteArray, width: Int, x0: Int, y0: Int,
        w: Int, h: Int, r: Int, g: Int, b: Int,
    ): Int {
        var n = 0
        for (y in y0 until y0 + h) {
            for (x in x0 until x0 + w) {
                val o = (y * width + x) * 4
                if ((pixels[o].toInt() and 0xFF) == r &&
                    (pixels[o + 1].toInt() and 0xFF) == g &&
                    (pixels[o + 2].toInt() and 0xFF) == b
                ) {
                    n++
                }
            }
        }
        return n
    }
    // --- 340. M6, offer rows fit whole, step 286
    // (docs/M6-OFFER-ROW-FIT.md). Survey: steps
    // 263-285 fitted titles, statuses, the notice
    // ATTACHED label and the inventory / friend /
    // transactions / group-notices / objects /
    // group-members / area-search / task-contents
    // rows; the offer rows still clipped at 77
    // chars (927 px list at line type 2), while a
    // 20-char sender + ": " + a 50-char item name +
    // " (ACCEPTED)" runs to 83, so the item tail
    // and the ACCEPTED / DECLINED mark clipped.
    // Item names are the grid's own uncapped text.
    // Group powers / script-question pick passed
    // over, Asset Blacklist waits on Joe. No new
    // state, no wire/trunk/SEAM. Row 0 x 48 y 48
    // pitch 28, VALUE 235,240,245, LABEL
    // 203,213,225.
    val longOffer = InventoryOfferEntry(
        UUID(0, 1), UUID(0, 2), "Pyn", "A".repeat(80),
        6, null, false, ByteArray(0),
    )
    fun offerRender(
        state: OfferPanelState, w: Int = 1024, h: Int = 512,
    ) = renderOfferPanelPixels(state, w, h)
    fun offerState(offers: List<InventoryOfferEntry>) =
        OfferPanelState(mode = OfferPanelMode.LIST, offers = offers)
    check("offer list draws a long pending row's item tail whole") {
        val pixels = offerRender(offerState(listOf(longOffer)))
        longOffer.describe().length == 85 &&
            countPx(pixels, 1024, 522, 58, 36, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down offer row stays left-aligned inside the list") {
        val pixels = offerRender(offerState(listOf(longOffer)))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short offer row is unchanged at line type") {
        val pixels = offerRender(
            offerState(listOf(longOffer.copy(text = "a gift"))),
        )
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0
    }
    check("the ACCEPTED tail draws whole, not as a pending twin") {
        val accepted = longOffer.copy(
            text = "A".repeat(70), answer = OfferAnswerState.ACCEPTED,
        )
        val marked = offerRender(offerState(listOf(accepted)))
        val pending = offerRender(
            offerState(listOf(accepted.copy(answer = OfferAnswerState.PENDING))),
        )
        !marked.contentEquals(pending) &&
            countPx(marked, 1024, 510, 58, 54, 7, 203, 213, 225) > 0
    }
    check("a short offer row under a long row keeps line type") {
        val pixels = offerRender(
            offerState(
                listOf(
                    longOffer,
                    longOffer.copy(sessionId = UUID(0, 3), text = "a gift"),
                ),
            ),
        )
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("offer list draws a dim row's ACCEPTED tail whole, dim") {
        val accepted = longOffer.copy(
            text = "A".repeat(70), answer = OfferAnswerState.ACCEPTED,
        )
        val pixels = offerRender(offerState(listOf(accepted)))
        (accepted.describe() + " (ACCEPTED)").length == 86 &&
            countPx(pixels, 1024, 510, 58, 54, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 48, 927, 28, 235, 240, 245) == 0
    }
    check("offer list draws a dim row's DECLINED tail whole, dim") {
        val declined = longOffer.copy(
            text = "A".repeat(70), answer = OfferAnswerState.DECLINED,
        )
        val pixels = offerRender(offerState(listOf(declined)))
        (declined.describe() + " (DECLINED)").length == 86 &&
            countPx(pixels, 1024, 510, 58, 54, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 203, 213, 225) == 0
    }
    check("offer row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray {
            val offer = longOffer.copy(text = "A".repeat(n))
            return offerRender(offerState(listOf(offer)), w = 512, h = 256)
        }
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char offer row fits whole at scale 1") {
        val accepted = longOffer.copy(
            text = "A".repeat(123), answer = OfferAnswerState.ACCEPTED,
        )
        val text = accepted.describe() + " (ACCEPTED)"
        text.length == 139 && centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char offer row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
