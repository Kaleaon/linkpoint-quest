package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 9 — the offer view + ACCEPT / DECLINE
 * buttons (docs/M6-CHAT.md, step 9).
 *
 * Pure Kotlin, no Android imports: the offer log step 8 built
 * ([VrOfferLog]) becomes something the wearer can read and
 * answer while in-world. The chat view (step 2) gains an
 * OFFERS button that opens the offer list; a row opens that
 * offer — its sender, item, type and answer state, with
 * ACCEPT and DECLINE side by side and BACK under them — and
 * the answer rides the region connect's
 * [RegionConnect.answerInventoryOffer] path step 8 built. The
 * panel is the same quad swapchain, the same panel geometry,
 * the same laser + trigger-click pointer as the form, the
 * keyboard, the capture view, the chat view, the IM view and
 * the group view — no native change rides this step.
 *
 * The list view reuses the IM thread list's layout
 * ([ImPanelLayout]: the offer rows at y 48..300, BACK at y
 * 392..436) and its row shape — one list shape, drawn three
 * times now, so the views can never drift. The offer view is
 * its own layout ([OfferDetailLayout]): the details in the
 * log's area, ACCEPT and DECLINE on the composer row, BACK on
 * the form's button rect.
 *
 * Answer state: opening an offer marks nothing — the offer
 * is only answered by tapping ACCEPT or DECLINE, and the
 * unanswered count ([VrOfferLog.totalUnanswered]) clears
 * offer by offer as the answers land. An answered offer
 * still opens — the wearer can see what they answered — but
 * its buttons draw dimmed and are inert: the model refuses a
 * second answer ([VrOfferLog.markAnswered] is a no-op on an
 * answered session) and the activity never sends one, so
 * answering twice can never give the item twice. The flat
 * status line keeps naming the latest offer + the unanswered
 * count; the count clears as the wearer answers, and the
 * chat view's OFFERS badge is the same count, so the wearer
 * sees it before opening the panel.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many offers the list shows — the newest ones, latest first. */
const val OFFER_PANEL_VISIBLE_OFFERS: Int = 9

/** Which offer view the panel shows — the offer list, or one offer. */
enum class OfferPanelMode {
    LIST,
    OFFER,
}

/**
 * One snapshot of the offer view, as the panel draws it.
 * [mode] picks the view: LIST draws [offers] (the visible
 * slice of the log, latest first — [VrOfferLog
 * .listedOffers]); OFFER draws [offer] (the open offer, or
 * null when the log cleared under it — the activity falls
 * back to the list) with its ACCEPT / DECLINE buttons.
 * [hover] is the loop thread's live hover. [status] is the
 * one-line confirmation / refusal shown at the bottom.
 */
data class OfferPanelState(
    val mode: OfferPanelMode,
    val offers: List<InventoryOfferEntry> = emptyList(),
    val offer: InventoryOfferEntry? = null,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
)

/**
 * The offers in list order: the offer that arrived last
 * first, then the rest newest-created first. The log carries
 * the arrival time on each entry ([InventoryOfferEntry.
 * atEpochMs], M6 step 174), but the list still orders by the
 * map's insertion order reversed — an offer is created by
 * its first arrival, so insertion order is first-arrival
 * order, and a re-offer refreshes the entry in place. An
 * empty log lists nothing.
 */
fun VrOfferLog.listedOffers(): List<InventoryOfferEntry> {
    val ordered = entries.values.toList()
    if (ordered.isEmpty()) return ordered
    val latest = latestSessionId?.let { entries[it] }
    val rest = ordered.filter { it.sessionId != latestSessionId }.asReversed()
    return if (latest != null) listOf(latest) + rest else rest
}

/** One hit of the offer list — an offer row (by visible index) or BACK. */
sealed interface OfferPanelHit {
    /** A tap on the [index]-th visible offer row — opens that offer. */
    data class OfferRow(val index: Int) : OfferPanelHit
    /** BACK — returns to the chat view. */
    object Back : OfferPanelHit
}

/**
 * The offer list's hit test — the IM thread list's layout
 * ([ImPanelLayout]), shared by design: the same 1024×512
 * panel, the same nine rows at 28 px pitch, the same BACK
 * rect, so the three lists can never drift. The hit type is
 * the offer's own ([OfferPanelHit]) so the activity's `when`
 * reads as offers, not threads.
 */
object OfferPanelLayout {
    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). BACK wins
     * over a row — the rects do not overlap, so the order is
     * only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): OfferPanelHit? {
        return when (val hit = ImPanelLayout.hitAt(u, v)) {
            null -> null
            ImPanelHit.Back -> OfferPanelHit.Back
            is ImPanelHit.ThreadRow -> OfferPanelHit.OfferRow(hit.index)
        }
    }
}

/** One hit of the offer detail — ACCEPT, DECLINE, or BACK. */
sealed interface OfferDetailHit {
    /** ACCEPT — answers the open offer yes (inert once answered). */
    object Accept : OfferDetailHit
    /** DECLINE — answers the open offer no (inert once answered). */
    object Decline : OfferDetailHit
    /** BACK — returns to the offer list. */
    object Back : OfferDetailHit
}

/**
 * The offer detail's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (the details at y
 * 48..300 — the chat log's area, four lines at 28 px pitch —
 * ACCEPT / DECLINE at y 320..372, the composer's row, BACK at
 * y 392..436, the form's button rect, the status line at y
 * 478), so the layout survives any panel size.
 */
object OfferDetailLayout {
    /** The offer details' area — four lines at 28 px pitch, 14 px type. */
    val detailArea = PanelRect(0.0469f, 0.0938f, 0.9062f, 0.4922f)
    /** ACCEPT — left half of the composer row. */
    val acceptButton = PanelRect(0.0469f, 0.625f, 0.4297f, 0.1016f)
    /** DECLINE — right half of the composer row. */
    val declineButton = PanelRect(0.5234f, 0.625f, 0.4297f, 0.1016f)
    /** BACK — centred under the answer row, the form's button rect. */
    val backButton = PanelRect(0.3828f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * The detail hit at a click's UV, or null when the click
     * lands on no hit (title, details, gaps, status line).
     * BACK wins over an answer — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit,
     * never a crash.
     */
    fun hitAt(u: Float, v: Float): OfferDetailHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return OfferDetailHit.Back
        if (acceptButton.contains(u, v)) return OfferDetailHit.Accept
        if (declineButton.contains(u, v)) return OfferDetailHit.Decline
        return null
    }
}

/**
 * Renders the offer view into RGBA8 pixels, top row first —
 * the same convention as the form, the keyboard, the capture
 * view, the chat view, the IM view and the group view, so the
 * upload swizzles R↔B for a BGRA runtime exactly like the copy
 * does. [width] / [height] must be positive (a programming
 * error throws); any size works — the layout is fractional,
 * the font scales with the height.
 *
 * LIST: one row per offer — the sender plus the item
 * ([InventoryOfferEntry.describe]), with the answer state
 * while answered (" (ACCEPTED)" / " (DECLINED)") — unanswered
 * rows bright, answered rows dim, so the eye finds the
 * unanswered first; or the empty hint when no offer exists
 * yet, so an empty log reads as empty, never as a broken
 * panel. OFFER: the offer's details — FROM, ITEM, TYPE (the
 * asset-type label, with " — TASK" for an object offer), and
 * STATUS (PENDING / ACCEPTED / DECLINED) — with ACCEPT and
 * DECLINE side by side and BACK under them; the answer
 * buttons draw teal while the offer is unanswered and dimmed
 * once it is answered, so a answered offer never reads as
 * answerable. A row longer than the offer area clips to its
 * prefix; a status longer than the panel clips to its centred
 * prefix.
 */
fun renderOfferPanelPixels(
    state: OfferPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = ByteArray(width * height * 4)
    val titleScale = pxScale(4, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    if (state.mode == OfferPanelMode.OFFER) {
        val offer = state.offer
        // Title, centred.
        drawTextCentred(
            pixels, width, height, "OFFER", titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )
        if (offer != null) {
            // The details: FROM, ITEM, TYPE, STATUS — one line
            // each in the log's area. The item name is the
            // grid's own text (or the asset-type label when the
            // grid sent none); a task offer says so, so the
            // wearer knows an object, not a resident, is asking.
            val (lx, ly, lw) = intArrayOf(
                (OfferDetailLayout.detailArea.x * width).toInt(),
                (OfferDetailLayout.detailArea.y * height).toInt(),
                (OfferDetailLayout.detailArea.w * width).toInt(),
            )
            val linePitch = pxScale(14, height) * 2
            val maxChars = max(1, lw / (6 * lineScale))
            val typeLine = "TYPE: ${offer.assetTypeLabel}" +
                if (offer.isTaskOffer) " — TASK" else ""
            val lines = listOf(
                "FROM: ${offer.fromName}",
                "ITEM: ${offer.displayText()}",
                typeLine,
                "STATUS: ${offer.answer}",
            )
            lines.forEachIndexed { i, line ->
                val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
                drawText(
                    pixels, width, height, line.take(maxChars),
                    lineScale, lx, y, VALUE_TEXT,
                )
            }
            // ACCEPT / DECLINE: teal while the offer waits for
            // an answer, dimmed once it is answered — an
            // answered offer never reads as answerable, and the
            // dim is the same fill the chat view's SEND wears
            // while its draft is blank.
            val answered = offer.isAnswered
            val (ax, ay, aw, ah) = intArrayOf(
                (OfferDetailLayout.acceptButton.x * width).toInt(),
                (OfferDetailLayout.acceptButton.y * height).toInt(),
                (OfferDetailLayout.acceptButton.w * width).toInt(),
                (OfferDetailLayout.acceptButton.h * height).toInt(),
            )
            val acceptHovered = !answered &&
                (state.hover?.let { OfferDetailLayout.acceptButton.contains(it.u, it.v) } ?: false)
            fillRect(
                pixels, width, height, ax, ay, aw, ah,
                when {
                    answered -> BUTTON_FILL_BUSY
                    acceptHovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                },
            )
            if (acceptHovered) {
                drawRectOutline(pixels, width, height, ax, ay, aw, ah, pxScale(2, height), HOVER_OUTLINE)
            }
            val acceptY = ay + (ah - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, "ACCEPT", valueScale, ax + aw / 2, acceptY, BUTTON_TEXT)

            val (dx, dy, dw, dh) = intArrayOf(
                (OfferDetailLayout.declineButton.x * width).toInt(),
                (OfferDetailLayout.declineButton.y * height).toInt(),
                (OfferDetailLayout.declineButton.w * width).toInt(),
                (OfferDetailLayout.declineButton.h * height).toInt(),
            )
            val declineHovered = !answered &&
                (state.hover?.let { OfferDetailLayout.declineButton.contains(it.u, it.v) } ?: false)
            fillRect(
                pixels, width, height, dx, dy, dw, dh,
                when {
                    answered -> BUTTON_FILL_BUSY
                    declineHovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                },
            )
            if (declineHovered) {
                drawRectOutline(pixels, width, height, dx, dy, dw, dh, pxScale(2, height), HOVER_OUTLINE)
            }
            val declineY = dy + (dh - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, "DECLINE", valueScale, dx + dw / 2, declineY, BUTTON_TEXT)
        }
        // BACK: teal, centred under the answer row.
        val (bx, by, bw, bh) = intArrayOf(
            (OfferDetailLayout.backButton.x * width).toInt(),
            (OfferDetailLayout.backButton.y * height).toInt(),
            (OfferDetailLayout.backButton.w * width).toInt(),
            (OfferDetailLayout.backButton.h * height).toInt(),
        )
        val backHovered = state.hover?.let { OfferDetailLayout.backButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (backHovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val backY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)
    } else {
        // Title, centred.
        drawTextCentred(
            pixels, width, height, "OFFERS", titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )

        // The offers: one row each, latest first — or the empty
        // hint when nobody has offered yet.
        val (lx, ly, lw, lh) = intArrayOf(
            (ImPanelLayout.threadArea.x * width).toInt(),
            (ImPanelLayout.threadArea.y * height).toInt(),
            (ImPanelLayout.threadArea.w * width).toInt(),
            (ImPanelLayout.threadArea.h * height).toInt(),
        )
        val linePitch = pxScale(14, height) * 2
        if (state.offers.isEmpty()) {
            drawTextCentred(
                pixels, width, height, "NO OFFERS YET", lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else {
            val maxChars = max(1, lw / (6 * lineScale))
            val shown = state.offers.take(OFFER_PANEL_VISIBLE_OFFERS)
            shown.forEachIndexed { i, offer ->
                val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
                val row = buildString {
                    append(offer.describe())
                    when (offer.answer) {
                        OfferAnswerState.ACCEPTED -> append(" (ACCEPTED)")
                        OfferAnswerState.DECLINED -> append(" (DECLINED)")
                        OfferAnswerState.PENDING -> {}
                    }
                }
                // Unanswered rows draw bright, answered rows dim
                // — the eye finds the unanswered first, and an
                // answered row never shouts.
                drawText(
                    pixels, width, height, row.take(maxChars),
                    lineScale, lx, y,
                    if (offer.isAnswered) LABEL_TEXT else VALUE_TEXT,
                )
            }
        }

        // BACK: teal, centred under the rows.
        val (bx, by, bw, bh) = intArrayOf(
            (ImPanelLayout.backButton.x * width).toInt(),
            (ImPanelLayout.backButton.y * height).toInt(),
            (ImPanelLayout.backButton.w * width).toInt(),
            (ImPanelLayout.backButton.h * height).toInt(),
        )
        val backHovered = state.hover?.let { ImPanelLayout.backButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (backHovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val backY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)

        // SAVE (M6 step 174 — docs/M6-OFFER-EXPORT.md):
        // bottom-left of BACK, the chat view's SAVE fill rule —
        // dimmed (BUTTON_FILL_BUSY) while the log is empty, the
        // button's own guard, teal while there is a log to save.
        val (sx, sy, sw, sh) = intArrayOf(
            (ImPanelLayout.saveButton.x * width).toInt(),
            (ImPanelLayout.saveButton.y * height).toInt(),
            (ImPanelLayout.saveButton.w * width).toInt(),
            (ImPanelLayout.saveButton.h * height).toInt(),
        )
        val saveHovered = state.hover?.let { ImPanelLayout.saveButton.contains(it.u, it.v) } ?: false
        val saveFill = when {
            state.offers.isEmpty() -> BUTTON_FILL_BUSY
            saveHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, sx, sy, sw, sh, saveFill)
        if (saveHovered) {
            drawRectOutline(pixels, width, height, sx, sy, sw, sh, pxScale(2, height), HOVER_OUTLINE)
        }
        val saveY = sy + (sh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "SAVE", valueScale, sx + sw / 2, saveY, BUTTON_TEXT)
    }

    // The status line, centred at the bottom — red when it is an error.
    if (state.status.isNotEmpty()) {
        val maxStatusChars = max(1, width / (6 * statusScale))
        val shown = state.status.uppercase().take(maxStatusChars)
        drawTextCentred(
            pixels, width, height, shown, statusScale,
            width / 2, (0.935f * height).toInt(),
            if (state.statusError) STATUS_ERROR else STATUS_TEXT,
        )
    }
    return pixels
}
