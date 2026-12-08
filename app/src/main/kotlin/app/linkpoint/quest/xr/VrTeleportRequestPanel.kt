package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 123 — the teleport-request view + YES /
 * NO buttons (docs/M6-TELEPORT-REQUEST.md).
 *
 * Pure Kotlin, no Android imports: the request log step
 * 123 built ([VrTeleportRequestLog]) becomes something the
 * wearer can read and answer while in-world. The teleport
 * view (step 19) gains a REQUESTS button — the LURES
 * button's right half, in the free band between its action
 * row and the cross-region hint — that opens the request
 * list; a row opens that request — its sender, message and
 * answer state, with YES and NO side by side and BACK under
 * them — and the answer rides the region connect's
 * `offerTeleport` path (the lure offer's shape) for a YES,
 * and sends NOTHING for a NO, the official viewer's rule
 * (docs/M6-TELEPORT-REQUEST.md). The panel is the same quad
 * swapchain, the same panel geometry, the same laser +
 * trigger-click pointer as the form, the keyboard, the
 * capture view, the chat view, the IM view, the group view,
 * the offer view and the lure view — no native change rides
 * this step.
 *
 * The list view reuses the IM thread list's layout
 * ([ImPanelLayout]: the request rows at y 48..300, BACK at y
 * 392..436) and its row shape — one list shape, drawn five
 * times now, so the views can never drift. The request view
 * is its own layout ([TeleportRequestDetailLayout]): the
 * details in the log's area, YES / NO on the composer row,
 * BACK on the form's button rect — the offer detail's shape,
 * so the detail views can never drift either.
 *
 * Answer state: opening a request marks nothing — the
 * request is only answered by tapping YES or NO, and the
 * unanswered count ([VrTeleportRequestLog.totalUnanswered])
 * clears request by request as the answers land. An answered
 * request still opens — the wearer can see what they
 * answered — but its buttons draw dimmed and are inert: the
 * model refuses a second answer
 * ([VrTeleportRequestLog.markAnswered] is a no-op on an
 * answered request) and the activity never sends one, so
 * answering twice can never offer twice. A NO sends no wire
 * message (the official viewer's rule — docs/M6
 * -TELEPORT-REQUEST.md), so a declined request's buttons dim
 * the same frame the tap lands, with nothing to wait for.
 * The flat status line keeps naming the latest request +
 * the unanswered count; the count clears as the wearer
 * answers, and the teleport view's REQUESTS badge is the
 * same count, so the wearer sees it before opening the
 * panel.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many requests the list shows — the newest ones, latest first. */
const val TELEPORT_REQUEST_PANEL_VISIBLE_REQUESTS: Int = 9

/** Which request view the panel shows — the request list, or one request. */
enum class TeleportRequestPanelMode {
    LIST,
    REQUEST,
}

/**
 * One snapshot of the request view, as the panel draws it.
 * [mode] picks the view: LIST draws [requests] (the visible
 * slice of the log, latest first — [VrTeleportRequestLog
 * .listedRequests]); REQUEST draws [request] (the open
 * request, or null when the log cleared under it — the
 * activity falls back to the list) with its YES / NO
 * buttons. [hover] is the loop thread's live hover.
 * [status] is the one-line confirmation / refusal shown at
 * the bottom.
 */
data class TeleportRequestPanelState(
    val mode: TeleportRequestPanelMode,
    val requests: List<TeleportRequestEntry> = emptyList(),
    val request: TeleportRequestEntry? = null,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
)

/** One hit of the request list — a request row (by visible index) or BACK. */
sealed interface TeleportRequestPanelHit {
    /** A tap on the [index]-th visible request row — opens that request. */
    data class RequestRow(val index: Int) : TeleportRequestPanelHit
    /** BACK — returns to the teleport view. */
    object Back : TeleportRequestPanelHit
}

/**
 * The request list's hit test — the IM thread list's
 * layout ([ImPanelLayout]), shared by design: the same
 * 1024×512 panel, the same nine rows at 28 px pitch, the
 * same BACK rect, so the lists can never drift. The hit
 * type is the request's own ([TeleportRequestPanelHit]) so
 * the activity's `when` reads as requests, not threads.
 */
object TeleportRequestPanelLayout {
    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). BACK wins
     * over a row — the rects do not overlap, so the order is
     * only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): TeleportRequestPanelHit? {
        return when (val hit = ImPanelLayout.hitAt(u, v)) {
            null -> null
            ImPanelHit.Back -> TeleportRequestPanelHit.Back
            is ImPanelHit.ThreadRow -> TeleportRequestPanelHit.RequestRow(hit.index)
        }
    }
}

/** One hit of the request detail — YES, NO, or BACK. */
sealed interface TeleportRequestDetailHit {
    /** YES — answers the open request yes: offers them a teleport (inert once answered). */
    object Yes : TeleportRequestDetailHit
    /** NO — answers the open request no: sends nothing (inert once answered). */
    object No : TeleportRequestDetailHit
    /** BACK — returns to the request list. */
    object Back : TeleportRequestDetailHit
}

/**
 * The request detail's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (the details at y
 * 48..300 — the chat log's area — YES / NO at y 320..372,
 * the composer's row, BACK at y 392..436, the form's button
 * rect, the status line at y 478), so the layout survives any
 * panel size. YES / NO are the offer detail's rects
 * ([OfferDetailLayout.acceptButton] /
 * [OfferDetailLayout.declineButton]) — one two-answer shape,
 * so the two can never drift.
 */
object TeleportRequestDetailLayout {
    /** The request details' area — the chat log's area, 14 px type. */
    val detailArea = OfferDetailLayout.detailArea
    /** YES — left half of the composer row (the offer detail's ACCEPT rect). */
    val yesButton = OfferDetailLayout.acceptButton
    /** NO — right half of the composer row (the offer detail's DECLINE rect). */
    val noButton = OfferDetailLayout.declineButton
    /** BACK — centred under the answer row, the form's button rect. */
    val backButton = OfferDetailLayout.backButton

    /**
     * The detail hit at a click's UV, or null when the click
     * lands on no hit (title, details, gaps, status line).
     * BACK wins over an answer — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit,
     * never a crash.
     */
    fun hitAt(u: Float, v: Float): TeleportRequestDetailHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return TeleportRequestDetailHit.Back
        if (yesButton.contains(u, v)) return TeleportRequestDetailHit.Yes
        if (noButton.contains(u, v)) return TeleportRequestDetailHit.No
        return null
    }
}

/**
 * Renders the request view into RGBA8 pixels, top row first —
 * the same convention as the form, the keyboard, the capture
 * view, the chat view, the IM view, the group view, the offer
 * view and the lure view, so the upload swizzles R↔B for a
 * BGRA runtime exactly like the copy does. [width] / [height]
 * must be positive (a programming error throws); any size
 * works — the layout is fractional, the font scales with the
 * height.
 *
 * LIST: one row per request — the sender plus the message
 * ([TeleportRequestEntry.describe]), with the answer state
 * while answered (" (OFFERED)" / " (DECLINED)") —
 * unanswered rows bright, answered rows dim, so the eye
 * finds the unanswered first; or the empty hint when no
 * request exists yet, so an empty log reads as empty, never
 * as a broken panel. REQUEST: the request's details — FROM,
 * MESSAGE (wrapped to the panel's width, four lines at most),
 * and STATUS (PENDING / OFFERED / DECLINED) — with YES and NO
 * side by side and BACK under them; the answer buttons draw
 * teal while the request is unanswered and dimmed once it is
 * answered, so an answered request never reads as
 * answerable. A row longer than the request area clips to its
 * prefix; a status longer than the panel clips to its centred
 * prefix.
 */
fun renderTeleportRequestPanelPixels(
    state: TeleportRequestPanelState,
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

    if (state.mode == TeleportRequestPanelMode.REQUEST) {
        val request = state.request
        // Title, centred.
        drawTextCentred(
            pixels, width, height, "TELEPORT REQUEST", titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )
        if (request != null) {
            // The details: FROM, the MESSAGE wrapped to the
            // panel's width, STATUS — in the log's area. The
            // message is the grid's own text; a blank message
            // reads as the sender alone on the list, and here
            // as "-" — never an invented invitation.
            val (lx, ly, lw) = intArrayOf(
                (TeleportRequestDetailLayout.detailArea.x * width).toInt(),
                (TeleportRequestDetailLayout.detailArea.y * height).toInt(),
                (TeleportRequestDetailLayout.detailArea.w * width).toInt(),
            )
            val linePitch = pxScale(14, height) * 2
            val maxChars = max(1, lw / (6 * lineScale))
            drawText(
                pixels, width, height, "FROM: ${request.fromName}".take(maxChars),
                lineScale, lx, ly + (linePitch - 7 * lineScale) / 2, VALUE_TEXT,
            )
            val messageLines = if (request.text.isBlank()) {
                listOf("MESSAGE: -")
            } else {
                val wrapped = wrapDialogMessage(request.text, maxChars)
                    .take(4)
                    .mapIndexed { i, line ->
                        if (i == 0) "MESSAGE: $line" else line
                    }
                if (wrapped.isEmpty()) listOf("MESSAGE: -") else wrapped
            }
            messageLines.forEachIndexed { i, line ->
                val y = ly + (i + 1) * linePitch + (linePitch - 7 * lineScale) / 2
                drawText(
                    pixels, width, height, line.take(maxChars),
                    lineScale, lx, y, VALUE_TEXT,
                )
            }
            val statusY = ly + (messageLines.size + 1) * linePitch +
                (linePitch - 7 * lineScale) / 2
            drawText(
                pixels, width, height, "STATUS: ${request.answer}".take(maxChars),
                lineScale, lx, statusY, VALUE_TEXT,
            )
            // YES / NO: teal while the request waits for an
            // answer, dimmed once it is answered — an
            // answered request never reads as answerable, and
            // the dim is the same fill the chat view's SEND
            // wears while its draft is blank.
            val answered = request.isAnswered
            val (ax, ay, aw, ah) = intArrayOf(
                (TeleportRequestDetailLayout.yesButton.x * width).toInt(),
                (TeleportRequestDetailLayout.yesButton.y * height).toInt(),
                (TeleportRequestDetailLayout.yesButton.w * width).toInt(),
                (TeleportRequestDetailLayout.yesButton.h * height).toInt(),
            )
            val yesHovered = !answered &&
                (state.hover?.let { TeleportRequestDetailLayout.yesButton.contains(it.u, it.v) } ?: false)
            fillRect(
                pixels, width, height, ax, ay, aw, ah,
                when {
                    answered -> BUTTON_FILL_BUSY
                    yesHovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                },
            )
            if (yesHovered) {
                drawRectOutline(pixels, width, height, ax, ay, aw, ah, pxScale(2, height), HOVER_OUTLINE)
            }
            val yesY = ay + (ah - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, "YES", valueScale, ax + aw / 2, yesY, BUTTON_TEXT)

            val (dx, dy, dw, dh) = intArrayOf(
                (TeleportRequestDetailLayout.noButton.x * width).toInt(),
                (TeleportRequestDetailLayout.noButton.y * height).toInt(),
                (TeleportRequestDetailLayout.noButton.w * width).toInt(),
                (TeleportRequestDetailLayout.noButton.h * height).toInt(),
            )
            val noHovered = !answered &&
                (state.hover?.let { TeleportRequestDetailLayout.noButton.contains(it.u, it.v) } ?: false)
            fillRect(
                pixels, width, height, dx, dy, dw, dh,
                when {
                    answered -> BUTTON_FILL_BUSY
                    noHovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                },
            )
            if (noHovered) {
                drawRectOutline(pixels, width, height, dx, dy, dw, dh, pxScale(2, height), HOVER_OUTLINE)
            }
            val noY = dy + (dh - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, "NO", valueScale, dx + dw / 2, noY, BUTTON_TEXT)
        }
        // BACK: teal, centred under the answer row.
        val (bx, by, bw, bh) = intArrayOf(
            (TeleportRequestDetailLayout.backButton.x * width).toInt(),
            (TeleportRequestDetailLayout.backButton.y * height).toInt(),
            (TeleportRequestDetailLayout.backButton.w * width).toInt(),
            (TeleportRequestDetailLayout.backButton.h * height).toInt(),
        )
        val backHovered = state.hover?.let { TeleportRequestDetailLayout.backButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (backHovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val backY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)
    } else {
        // Title, centred.
        drawTextCentred(
            pixels, width, height, "TELEPORT REQUESTS", titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )

        // The requests: one row each, latest first — or the
        // empty hint when nobody has asked yet.
        val (lx, ly, lw, lh) = intArrayOf(
            (ImPanelLayout.threadArea.x * width).toInt(),
            (ImPanelLayout.threadArea.y * height).toInt(),
            (ImPanelLayout.threadArea.w * width).toInt(),
            (ImPanelLayout.threadArea.h * height).toInt(),
        )
        val linePitch = pxScale(14, height) * 2
        if (state.requests.isEmpty()) {
            drawTextCentred(
                pixels, width, height, "NO REQUESTS YET", lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else {
            val maxChars = max(1, lw / (6 * lineScale))
            val shown = state.requests.take(TELEPORT_REQUEST_PANEL_VISIBLE_REQUESTS)
            shown.forEachIndexed { i, request ->
                val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
                val row = buildString {
                    append(request.describe())
                    when (request.answer) {
                        TeleportRequestAnswerState.OFFERED -> append(" (OFFERED)")
                        TeleportRequestAnswerState.DECLINED -> append(" (DECLINED)")
                        TeleportRequestAnswerState.PENDING -> {}
                    }
                }
                // Unanswered rows draw bright, answered rows dim
                // — the eye finds the unanswered first, and an
                // answered row never shouts.
                drawText(
                    pixels, width, height, row.take(maxChars),
                    lineScale, lx, y,
                    if (request.isAnswered) LABEL_TEXT else VALUE_TEXT,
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
