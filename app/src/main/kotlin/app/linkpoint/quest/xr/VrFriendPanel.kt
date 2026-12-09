package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 11 — the friend view + ACCEPT / DECLINE
 * buttons (docs/M6-CHAT.md, step 11).
 *
 * Pure Kotlin, no Android imports: the friend log step 10
 * built ([VrFriendLog]) becomes something the wearer can read
 * and answer while in-world. The chat view (step 2) gains a
 * FRIENDS button that opens the friend list; a row opens that
 * request — its sender, message and answer state, with ACCEPT
 * and DECLINE side by side and BACK under them — and the
 * answer rides the region connect's
 * [RegionConnect.answerFriendshipOffer] path step 10 built.
 * The panel is the same quad swapchain, the same panel
 * geometry, the same laser + trigger-click pointer as the
 * form, the keyboard, the capture view, the chat view, the IM
 * view, the group view and the offer view — no native change
 * rides this step.
 *
 * The list view reuses the IM thread list's layout
 * ([ImPanelLayout]: the friend rows at y 48..300, BACK at y
 * 392..436) and its row shape — one list shape, drawn four
 * times now, so the views can never drift. The friend view is
 * its own layout ([FriendDetailLayout]): the details in the
 * log's area, ACCEPT and DECLINE on the composer row, BACK on
 * the form's button rect.
 *
 * Answer state: opening a request marks nothing — the
 * request is only answered by tapping ACCEPT or DECLINE, and
 * the unanswered count ([VrFriendLog.totalUnanswered]) clears
 * request by request as the answers land. An answered request
 * still opens — the wearer can see what they answered — but
 * its buttons draw dimmed and are inert: the model refuses a
 * second answer ([VrFriendLog.markAnswered] is a no-op on an
 * answered session) and the activity never sends one, so
 * answering twice can never befriend twice. The flat status
 * line keeps naming the latest request + the unanswered
 * count; the count clears as the wearer answers, and the
 * chat view's FRIENDS badge is the same count, so the wearer
 * sees it before opening the panel.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many friend requests the list shows — the newest ones, latest first. */
const val FRIEND_PANEL_VISIBLE_FRIENDS: Int = 9

/** Which friend view the panel shows — the friend list, or one request. */
enum class FriendPanelMode {
    LIST,
    FRIEND,
}

/**
 * One snapshot of the friend view, as the panel draws it.
 * [mode] picks the view: LIST draws [friends] (the visible
 * slice of the log, latest first — [VrFriendLog
 * .listedFriends]); FRIEND draws [friend] (the open request,
 * or null when the log cleared under it — the activity falls
 * back to the list) with its ACCEPT / DECLINE buttons.
 * [hover] is the loop thread's live hover. [status] is the
 * one-line confirmation / refusal shown at the bottom.
 */
data class FriendPanelState(
    val mode: FriendPanelMode,
    val friends: List<FriendshipOfferEntry> = emptyList(),
    val friend: FriendshipOfferEntry? = null,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
)

/**
 * The friend requests in list order: the request that
 * arrived last first, then the rest newest-created first. The
 * log carries the arrival time on each entry
 * ([FriendshipOfferEntry.atEpochMs], M6 step 174), but the
 * list still orders by the map's insertion order reversed —
 * a request is created by its first arrival, so insertion
 * order is first-arrival order, and a re-offer refreshes the
 * entry in place. An empty log lists nothing.
 */
fun VrFriendLog.listedFriends(): List<FriendshipOfferEntry> {
    val ordered = entries.values.toList()
    if (ordered.isEmpty()) return ordered
    val latest = latestSessionId?.let { entries[it] }
    val rest = ordered.filter { it.sessionId != latestSessionId }.asReversed()
    return if (latest != null) listOf(latest) + rest else rest
}

/** One hit of the friend list — a friend row (by visible index) or BACK. */
sealed interface FriendPanelHit {
    /** A tap on the [index]-th visible friend row — opens that request. */
    data class FriendRow(val index: Int) : FriendPanelHit
    /** BACK — returns to the chat view. */
    object Back : FriendPanelHit
}

/**
 * The friend list's hit test — the IM thread list's layout
 * ([ImPanelLayout]), shared by design: the same 1024×512
 * panel, the same nine rows at 28 px pitch, the same BACK
 * rect, so the four lists can never drift. The hit type is
 * the friend's own ([FriendPanelHit]) so the activity's `when`
 * reads as friends, not threads.
 */
object FriendPanelLayout {
    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). BACK wins
     * over a row — the rects do not overlap, so the order is
     * only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): FriendPanelHit? {
        return when (val hit = ImPanelLayout.hitAt(u, v)) {
            null -> null
            ImPanelHit.Back -> FriendPanelHit.Back
            is ImPanelHit.ThreadRow -> FriendPanelHit.FriendRow(hit.index)
        }
    }
}

/** One hit of the friend detail — ACCEPT, DECLINE, or BACK. */
sealed interface FriendDetailHit {
    /** ACCEPT — answers the open request yes (inert once answered). */
    object Accept : FriendDetailHit
    /** DECLINE — answers the open request no (inert once answered). */
    object Decline : FriendDetailHit
    /** BACK — returns to the friend list. */
    object Back : FriendDetailHit
}

/**
 * The friend detail's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (the details at y
 * 48..300 — the chat log's area, four lines at 28 px pitch —
 * ACCEPT / DECLINE at y 320..372, the composer's row, BACK at
 * y 392..436, the form's button rect, the status line at y
 * 478), so the layout survives any panel size. The rects are
 * the offer detail's ([OfferDetailLayout]) — the same view
 * shape, so the two answer views can never drift.
 */
object FriendDetailLayout {
    /** The request details' area — three lines at 28 px pitch, 14 px type. */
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
    fun hitAt(u: Float, v: Float): FriendDetailHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return FriendDetailHit.Back
        if (acceptButton.contains(u, v)) return FriendDetailHit.Accept
        if (declineButton.contains(u, v)) return FriendDetailHit.Decline
        return null
    }
}

/**
 * Renders the friend view into RGBA8 pixels, top row first —
 * the same convention as the form, the keyboard, the capture
 * view, the chat view, the IM view, the group view and the
 * offer view, so the upload swizzles R↔B for a BGRA runtime
 * exactly like the copy does. [width] / [height] must be
 * positive (a programming error throws); any size works — the
 * layout is fractional, the font scales with the height.
 *
 * LIST: one row per request — the sender plus the message
 * ([FriendshipOfferEntry.describe]), with the answer state
 * while answered (" (ACCEPTED)" / " (DECLINED)") — unanswered
 * rows bright, answered rows dim, so the eye finds the
 * unanswered first; or the empty hint when no request exists
 * yet, so an empty log reads as empty, never as a broken
 * panel. FRIEND: the request's details — FROM, MESSAGE (the
 * grid's own text, or "—" when the grid sent none), STATUS
 * (PENDING / ACCEPTED / DECLINED), and RIGHTS (the right
 * accepting grants — SEE ONLINE both ways, step 105) — with
 * ACCEPT and DECLINE side by side and BACK under them; the
 * answer buttons draw teal while the request is unanswered and
 * dimmed once it is answered, so an answered request never
 * reads as answerable. A row longer than the friend area
 * clips to its prefix; a status longer than the panel clips
 * to its centred prefix.
 */
fun renderFriendPanelPixels(
    state: FriendPanelState,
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

    if (state.mode == FriendPanelMode.FRIEND) {
        val friend = state.friend
        // Title, centred.
        drawTextCentred(
            pixels, width, height, "FRIEND REQUEST", titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )
        if (friend != null) {
            // The details: FROM, MESSAGE, STATUS, RIGHTS —
            // one line each in the log's area. The message is
            // the grid's own text; when the grid sent none the
            // line reads "—", never an invented message. The
            // RIGHTS line names the right accepting grants
            // (SEE ONLINE both ways, step 105) — the offer
            // itself carries no rights on the wire, so the
            // line is the UI naming the grid's creation rule.
            val (lx, ly, lw) = intArrayOf(
                (FriendDetailLayout.detailArea.x * width).toInt(),
                (FriendDetailLayout.detailArea.y * height).toInt(),
                (FriendDetailLayout.detailArea.w * width).toInt(),
            )
            val linePitch = pxScale(14, height) * 2
            val maxChars = max(1, lw / (6 * lineScale))
            val lines = listOf(
                "FROM: ${friend.fromName}",
                "MESSAGE: ${friend.text.ifBlank { "—" }}",
                "STATUS: ${friend.answer}",
                friendOfferRightsLine(),
            )
            lines.forEachIndexed { i, line ->
                val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
                drawText(
                    pixels, width, height, line.take(maxChars),
                    lineScale, lx, y, VALUE_TEXT,
                )
            }
            // ACCEPT / DECLINE: teal while the request waits
            // for an answer, dimmed once it is answered — an
            // answered request never reads as answerable, and
            // the dim is the same fill the chat view's SEND
            // wears while its draft is blank.
            val answered = friend.isAnswered
            val (ax, ay, aw, ah) = intArrayOf(
                (FriendDetailLayout.acceptButton.x * width).toInt(),
                (FriendDetailLayout.acceptButton.y * height).toInt(),
                (FriendDetailLayout.acceptButton.w * width).toInt(),
                (FriendDetailLayout.acceptButton.h * height).toInt(),
            )
            val acceptHovered = !answered &&
                (state.hover?.let { FriendDetailLayout.acceptButton.contains(it.u, it.v) } ?: false)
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
                (FriendDetailLayout.declineButton.x * width).toInt(),
                (FriendDetailLayout.declineButton.y * height).toInt(),
                (FriendDetailLayout.declineButton.w * width).toInt(),
                (FriendDetailLayout.declineButton.h * height).toInt(),
            )
            val declineHovered = !answered &&
                (state.hover?.let { FriendDetailLayout.declineButton.contains(it.u, it.v) } ?: false)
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
            (FriendDetailLayout.backButton.x * width).toInt(),
            (FriendDetailLayout.backButton.y * height).toInt(),
            (FriendDetailLayout.backButton.w * width).toInt(),
            (FriendDetailLayout.backButton.h * height).toInt(),
        )
        val backHovered = state.hover?.let { FriendDetailLayout.backButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (backHovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val backY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)
    } else {
        // Title, centred.
        drawTextCentred(
            pixels, width, height, "FRIENDS", titleScale,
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
        if (state.friends.isEmpty()) {
            drawTextCentred(
                pixels, width, height, "NO FRIEND REQUESTS YET", lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else {
            val maxChars = max(1, lw / (6 * lineScale))
            val shown = state.friends.take(FRIEND_PANEL_VISIBLE_FRIENDS)
            shown.forEachIndexed { i, friend ->
                val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
                val row = buildString {
                    append(friend.describe())
                    when (friend.answer) {
                        FriendAnswerState.ACCEPTED -> append(" (ACCEPTED)")
                        FriendAnswerState.DECLINED -> append(" (DECLINED)")
                        FriendAnswerState.PENDING -> {}
                    }
                }
                // Unanswered rows draw bright, answered rows dim
                // — the eye finds the unanswered first, and an
                // answered row never shouts.
                drawText(
                    pixels, width, height, row.take(maxChars),
                    lineScale, lx, y,
                    if (friend.isAnswered) LABEL_TEXT else VALUE_TEXT,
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
            state.friends.isEmpty() -> BUTTON_FILL_BUSY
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
