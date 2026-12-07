package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 47 — the teleport-lure view + ACCEPT /
 * DECLINE buttons (docs/M6-TELEPORT-LURE.md).
 *
 * Pure Kotlin, no Android imports: the lure log step 47
 * built ([VrLureLog]) becomes something the wearer can read
 * and answer while in-world. The teleport view (step 19)
 * gains a LURES button — in the free band between its
 * action row and the cross-region hint — that opens the
 * lure list; a row opens that lure — its sender, message
 * and answer state, with ACCEPT and DECLINE side by side
 * and BACK under them — and the answer rides the region
 * connect's [RegionConnect.answerTeleportLure] path step 47
 * built. The panel is the same quad swapchain, the same
 * panel geometry, the same laser + trigger-click pointer as
 * the form, the keyboard, the capture view, the chat view,
 * the IM view, the group view and the offer view — no native
 * change rides this step.
 *
 * The list view reuses the IM thread list's layout
 * ([ImPanelLayout]: the lure rows at y 48..300, BACK at y
 * 392..436) and its row shape — one list shape, drawn four
 * times now, so the views can never drift. The lure view is
 * its own layout ([LureDetailLayout]): the details in the
 * log's area, ACCEPT and DECLINE on the composer row, BACK
 * on the form's button rect — the offer detail's shape, so
 * the detail views can never drift either.
 *
 * Answer state: opening a lure marks nothing — the lure is
 * only answered by tapping ACCEPT or DECLINE, and the
 * unanswered count ([VrLureLog.totalUnanswered]) clears
 * lure by lure as the answers land. An answered lure still
 * opens — the wearer can see what they answered — but its
 * buttons draw dimmed and are inert: the model refuses a
 * second answer ([VrLureLog.markAnswered] is a no-op on an
 * answered session) and the activity never sends one, so
 * answering twice can never teleport twice. A decline sends
 * no wire message (the flat viewer's rule — docs/M6
 * -TELEPORT-LURE.md), so a declined lure's buttons dim the
 * same frame the tap lands, with nothing to wait for. The
 * flat status line keeps naming the latest lure + the
 * unanswered count; the count clears as the wearer answers,
 * and the teleport view's LURES badge is the same count, so
 * the wearer sees it before opening the panel.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many lures the list shows — the newest ones, latest first. */
const val LURE_PANEL_VISIBLE_LURES: Int = 9

/** Which lure view the panel shows — the lure list, or one lure. */
enum class LurePanelMode {
    LIST,
    LURE,
}

/**
 * One snapshot of the lure view, as the panel draws it.
 * [mode] picks the view: LIST draws [lures] (the visible
 * slice of the log, latest first — [VrLureLog
 * .listedLures]); LURE draws [lure] (the open lure, or
 * null when the log cleared under it — the activity falls
 * back to the list) with its ACCEPT / DECLINE buttons.
 * [hover] is the loop thread's live hover. [status] is the
 * one-line confirmation / refusal shown at the bottom.
 */
data class LurePanelState(
    val mode: LurePanelMode,
    val lures: List<TeleportLureEntry> = emptyList(),
    val lure: TeleportLureEntry? = null,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
)

/** One hit of the lure list — a lure row (by visible index) or BACK. */
sealed interface LurePanelHit {
    /** A tap on the [index]-th visible lure row — opens that lure. */
    data class LureRow(val index: Int) : LurePanelHit
    /** BACK — returns to the teleport view. */
    object Back : LurePanelHit
}

/**
 * The lure list's hit test — the IM thread list's layout
 * ([ImPanelLayout]), shared by design: the same 1024×512
 * panel, the same nine rows at 28 px pitch, the same BACK
 * rect, so the lists can never drift. The hit type is the
 * lure's own ([LurePanelHit]) so the activity's `when`
 * reads as lures, not threads.
 */
object LurePanelLayout {
    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). BACK wins
     * over a row — the rects do not overlap, so the order is
     * only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): LurePanelHit? {
        return when (val hit = ImPanelLayout.hitAt(u, v)) {
            null -> null
            ImPanelHit.Back -> LurePanelHit.Back
            is ImPanelHit.ThreadRow -> LurePanelHit.LureRow(hit.index)
        }
    }
}

/** One hit of the lure detail — ACCEPT, DECLINE, or BACK. */
sealed interface LureDetailHit {
    /** ACCEPT — answers the open lure yes (inert once answered). */
    object Accept : LureDetailHit
    /** DECLINE — answers the open lure no (inert once answered). */
    object Decline : LureDetailHit
    /** BACK — returns to the lure list. */
    object Back : LureDetailHit
}

/**
 * The lure detail's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (the details at y
 * 48..300 — the chat log's area — ACCEPT / DECLINE at y
 * 320..372, the composer's row, BACK at y 392..436, the
 * form's button rect, the status line at y 478), so the
 * layout survives any panel size. ACCEPT / DECLINE are the
 * offer detail's rects ([OfferDetailLayout.acceptButton] /
 * [OfferDetailLayout.declineButton]) — one two-answer shape,
 * so the two can never drift.
 */
object LureDetailLayout {
    /** The lure details' area — the chat log's area, 14 px type. */
    val detailArea = OfferDetailLayout.detailArea
    /** ACCEPT — left half of the composer row (the offer detail's ACCEPT rect). */
    val acceptButton = OfferDetailLayout.acceptButton
    /** DECLINE — right half of the composer row (the offer detail's DECLINE rect). */
    val declineButton = OfferDetailLayout.declineButton
    /** BACK — centred under the answer row, the form's button rect. */
    val backButton = OfferDetailLayout.backButton

    /**
     * The detail hit at a click's UV, or null when the click
     * lands on no hit (title, details, gaps, status line).
     * BACK wins over an answer — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit,
     * never a crash.
     */
    fun hitAt(u: Float, v: Float): LureDetailHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return LureDetailHit.Back
        if (acceptButton.contains(u, v)) return LureDetailHit.Accept
        if (declineButton.contains(u, v)) return LureDetailHit.Decline
        return null
    }
}

/**
 * Renders the lure view into RGBA8 pixels, top row first —
 * the same convention as the form, the keyboard, the capture
 * view, the chat view, the IM view, the group view and the
 * offer view, so the upload swizzles R↔B for a BGRA runtime
 * exactly like the copy does. [width] / [height] must be
 * positive (a programming error throws); any size works —
 * the layout is fractional, the font scales with the height.
 *
 * LIST: one row per lure — the sender plus the message
 * ([TeleportLureEntry.describe]), with the answer state
 * while answered (" (ACCEPTED)" / " (DECLINED)") —
 * unanswered rows bright, answered rows dim, so the eye
 * finds the unanswered first; or the empty hint when no
 * lure exists yet, so an empty log reads as empty, never as
 * a broken panel. LURE: the lure's details — FROM, MESSAGE
 * (wrapped to the panel's width, four lines at most), and
 * STATUS (PENDING / ACCEPTED / DECLINED) — with ACCEPT and
 * DECLINE side by side and BACK under them; the answer
 * buttons draw teal while the lure is unanswered and dimmed
 * once it is answered, so an answered lure never reads as
 * answerable. A row longer than the lure area clips to its
 * prefix; a status longer than the panel clips to its centred
 * prefix.
 */
fun renderTeleportLurePanelPixels(
    state: LurePanelState,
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

    if (state.mode == LurePanelMode.LURE) {
        val lure = state.lure
        // Title, centred.
        drawTextCentred(
            pixels, width, height, "TELEPORT LURE", titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )
        if (lure != null) {
            // The details: FROM, the MESSAGE wrapped to the
            // panel's width, STATUS — in the log's area. The
            // message is the grid's own text; a blank message
            // reads as the sender alone on the list, and here
            // as "-" — never an invented invitation.
            val (lx, ly, lw) = intArrayOf(
                (LureDetailLayout.detailArea.x * width).toInt(),
                (LureDetailLayout.detailArea.y * height).toInt(),
                (LureDetailLayout.detailArea.w * width).toInt(),
            )
            val linePitch = pxScale(14, height) * 2
            val maxChars = max(1, lw / (6 * lineScale))
            drawText(
                pixels, width, height, "FROM: ${lure.fromName}".take(maxChars),
                lineScale, lx, ly + (linePitch - 7 * lineScale) / 2, VALUE_TEXT,
            )
            val messageLines = if (lure.text.isBlank()) {
                listOf("MESSAGE: -")
            } else {
                val wrapped = wrapDialogMessage(lure.text, maxChars)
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
                pixels, width, height, "STATUS: ${lure.answer}".take(maxChars),
                lineScale, lx, statusY, VALUE_TEXT,
            )
            // ACCEPT / DECLINE: teal while the lure waits for
            // an answer, dimmed once it is answered — an
            // answered lure never reads as answerable, and the
            // dim is the same fill the chat view's SEND wears
            // while its draft is blank.
            val answered = lure.isAnswered
            val (ax, ay, aw, ah) = intArrayOf(
                (LureDetailLayout.acceptButton.x * width).toInt(),
                (LureDetailLayout.acceptButton.y * height).toInt(),
                (LureDetailLayout.acceptButton.w * width).toInt(),
                (LureDetailLayout.acceptButton.h * height).toInt(),
            )
            val acceptHovered = !answered &&
                (state.hover?.let { LureDetailLayout.acceptButton.contains(it.u, it.v) } ?: false)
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
                (LureDetailLayout.declineButton.x * width).toInt(),
                (LureDetailLayout.declineButton.y * height).toInt(),
                (LureDetailLayout.declineButton.w * width).toInt(),
                (LureDetailLayout.declineButton.h * height).toInt(),
            )
            val declineHovered = !answered &&
                (state.hover?.let { LureDetailLayout.declineButton.contains(it.u, it.v) } ?: false)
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
            (LureDetailLayout.backButton.x * width).toInt(),
            (LureDetailLayout.backButton.y * height).toInt(),
            (LureDetailLayout.backButton.w * width).toInt(),
            (LureDetailLayout.backButton.h * height).toInt(),
        )
        val backHovered = state.hover?.let { LureDetailLayout.backButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (backHovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val backY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)
    } else {
        // Title, centred.
        drawTextCentred(
            pixels, width, height, "TELEPORT LURES", titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )

        // The lures: one row each, latest first — or the empty
        // hint when nobody has lured yet.
        val (lx, ly, lw, lh) = intArrayOf(
            (ImPanelLayout.threadArea.x * width).toInt(),
            (ImPanelLayout.threadArea.y * height).toInt(),
            (ImPanelLayout.threadArea.w * width).toInt(),
            (ImPanelLayout.threadArea.h * height).toInt(),
        )
        val linePitch = pxScale(14, height) * 2
        if (state.lures.isEmpty()) {
            drawTextCentred(
                pixels, width, height, "NO LURES YET", lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else {
            val maxChars = max(1, lw / (6 * lineScale))
            val shown = state.lures.take(LURE_PANEL_VISIBLE_LURES)
            shown.forEachIndexed { i, lure ->
                val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
                val row = buildString {
                    append(lure.describe())
                    when (lure.answer) {
                        LureAnswerState.ACCEPTED -> append(" (ACCEPTED)")
                        LureAnswerState.DECLINED -> append(" (DECLINED)")
                        LureAnswerState.PENDING -> {}
                    }
                }
                // Unanswered rows draw bright, answered rows dim
                // — the eye finds the unanswered first, and an
                // answered row never shouts.
                drawText(
                    pixels, width, height, row.take(maxChars),
                    lineScale, lx, y,
                    if (lure.isAnswered) LABEL_TEXT else VALUE_TEXT,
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
