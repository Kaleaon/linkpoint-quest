package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 377 — the pending
 * chat-session invitation list
 * (docs/M6-CHAT-SESSION-INVITE-LIST.md).
 *
 * Pure Kotlin, no Android imports. Step 376
 * answered the latest invitation only, from
 * the group list's title-row corners: an
 * older invitation surfaced only as the
 * latest cleared, so the wearer could not
 * see who else was waiting or answer an
 * older one first. This view lists every
 * pending invitation, latest first, nine a
 * page (the log caps at twenty, so at most
 * three pages); a row tap selects, ACCEPT
 * arms then accepts the selected one, and
 * DISMISS drops the selected one locally.
 *
 * The list reuses the IM thread list's row
 * geometry ([ImPanelLayout.threadArea], nine
 * rows) and BACK rect, so the lists can
 * never drift. ACCEPT / DISMISS ride the
 * composer band's halves (the group-invite
 * detail's answer geometry); PREV / NEXT
 * take the footer thirds either side of
 * BACK. No rect touches another: rows end
 * at y 0.586, the band runs 0.625..0.7266,
 * the footer 0.7656..0.8515.
 *
 * Selection is honest about staleness: a
 * selected invitation that leaves the log
 * (answered, dismissed, capped off) resolves
 * to the latest remaining, and an empty log
 * selects nothing — ACCEPT / DISMISS then
 * draw dimmed and say so, never acting on a
 * ghost. Selecting a different invitation
 * disarms a standing arm, so a confirm can
 * never land on an invitation other than
 * the one the arm named. The accept itself
 * keeps step 376's send-first rule: the
 * invitation stands until the capability
 * answers 2xx, the local session stands
 * only then, and the status reads ACCEPT
 * SENT, never JOINED. DISMISS is local
 * only, as the base has no decline wire.
 *
 * Everything here is UNVERIFIED-ON-DEVICE
 * until a real Quest runs it.
 */

/** How many chat-session invitations the list shows — the newest ones, latest first. */
const val CHAT_SESSION_INVITE_PANEL_VISIBLE: Int = 9

/**
 * The pending invitations in list order: the
 * one that arrived last first, then the rest
 * newest-arrived first — the group-invite
 * list's order ([listedInvites]). An empty
 * log lists nothing.
 */
fun VrChatSessionInviteLog.listedChatSessionInvites(): List<ChatSessionInviteEntry> {
    val ordered = entries.values.toList()
    if (ordered.isEmpty()) return ordered
    val latest = latestSessionId?.let { entries[it] }
    val rest = ordered.filter { it.sessionId != latestSessionId }.asReversed()
    return if (latest != null) listOf(latest) + rest else rest
}

/** How many pages the pending list runs to — nine rows a page, at least one. */
fun chatSessionInvitePageCount(invites: List<ChatSessionInviteEntry>): Int {
    val count = (invites.size + CHAT_SESSION_INVITE_PANEL_VISIBLE - 1) /
        CHAT_SESSION_INVITE_PANEL_VISIBLE
    return maxOf(count, 1)
}

/**
 * The invitations on one page — the page
 * clamped into range, so a stale page (an
 * answer that emptied the last page) never
 * reads past the end.
 */
fun chatSessionInvitePageRows(
    invites: List<ChatSessionInviteEntry>,
    page: Int,
): List<ChatSessionInviteEntry> {
    val clamped = page.coerceIn(0, chatSessionInvitePageCount(invites) - 1)
    val from = clamped * CHAT_SESSION_INVITE_PANEL_VISIBLE
    val to = minOf(from + CHAT_SESSION_INVITE_PANEL_VISIBLE, invites.size)
    if (from >= invites.size) return emptyList()
    return invites.subList(from, to)
}

/** One page back — a no-op on the first page. */
fun chatSessionInvitePageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/** One page forward — a no-op on the last page. */
fun chatSessionInvitePageDown(page: Int, inviteCount: Int): Int {
    val count = maxOf(
        1,
        (inviteCount + CHAT_SESSION_INVITE_PANEL_VISIBLE - 1) /
            CHAT_SESSION_INVITE_PANEL_VISIBLE,
    )
    return (page + 1).coerceAtMost(count - 1)
}

/**
 * The list's title: "CHAT INVITES", with the
 * pending count and the page when there is
 * more than one, so a long list never reads
 * as one page.
 */
fun chatSessionInviteTitle(count: Int, page: Int, pageCount: Int): String {
    val counted = if (count > 0) " ($count)" else ""
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "CHAT INVITES$counted$paging"
}

/**
 * The selection resolved against the live
 * log: the selected invitation while it
 * still stands, else the latest remaining,
 * else null on an empty log. A stale
 * selection (answered, dismissed, capped
 * off, a fresh login's empty log) never
 * acts on a ghost.
 */
fun resolvedChatSessionInviteSelection(
    log: VrChatSessionInviteLog,
    selectedSessionId: UUID?,
): ChatSessionInviteEntry? =
    selectedSessionId?.let { log.entry(it) } ?: log.latestEntry

/**
 * One row's text: the selection marker, the
 * inviter, the voice mark on the voice form,
 * and the invitation's message while it sent
 * one — "  Pyn: join us", "> Sen (VOICE)".
 */
fun ChatSessionInviteEntry.rowText(selected: Boolean): String {
    val marker = if (selected) "> " else "  "
    val voiceMark = if (voice) " (VOICE)" else ""
    val what = if (message.isBlank()) "" else ": $message"
    return "$marker${inviterLabel()}$voiceMark$what"
}

/** The status line when a row is selected — who, what, and the next tap. */
fun ChatSessionInviteEntry.selectLine(): String {
    val what = if (message.isBlank()) "" else ": $message"
    return "CHAT INVITE FROM ${inviterLabel()}$what - TAP ACCEPT"
}

/**
 * The ACCEPT button's label: ACCEPTING while
 * the selected invitation's answer is in
 * flight, ACCEPT? lit while the arm stands
 * for it, ACCEPT otherwise.
 */
fun chatSessionInviteAcceptLabel(armed: Boolean, accepting: Boolean): String = when {
    accepting -> "ACCEPTING"
    armed -> "ACCEPT?"
    else -> "ACCEPT"
}

/**
 * One snapshot of the list view, as the
 * panel draws it. [invites] is the visible
 * page, latest first
 * ([listedChatSessionInvites] paged);
 * [selectedSessionId] / [armedSessionId] /
 * [acceptingSessionIds] name the selection,
 * the standing arm and the in-flight
 * accepts by session id, so a row draws its
 * own state and a stale id simply matches
 * no row. [totalCount] is the whole pending
 * count — [invites] is one page of it.
 * [hover] is the loop thread's live hover.
 * [status] is the one-line confirmation /
 * refusal at the bottom.
 */
data class ChatSessionInvitePanelState(
    val invites: List<ChatSessionInviteEntry> = emptyList(),
    val selectedSessionId: UUID? = null,
    val armedSessionId: UUID? = null,
    val acceptingSessionIds: Set<UUID> = emptySet(),
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /** The whole pending count — [invites] is one page of it. */
    val totalCount: Int = invites.size,
    /** The list page shown. */
    val listPage: Int = 0,
    /** How many pages the list runs to — at least one. */
    val listPageCount: Int = 1,
) {
    // M6 step 522: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "ChatSessionInvitePanelState(" +
            "invites=<redacted:${invites.size}>, " +
            "selectedSessionId=$selectedSessionId, " +
            "armedSessionId=$armedSessionId, " +
            "acceptingSessionIds=$acceptingSessionIds, " +
            "hover=$hover, status=<redacted>, " +
            "statusError=$statusError, " +
            "totalCount=$totalCount, listPage=$listPage, " +
            "listPageCount=$listPageCount)"
}

/** One hit of the list — a row, ACCEPT, DISMISS, PREV, NEXT or BACK. */
sealed interface ChatSessionInvitePanelHit {
    /** A tap on the [index]-th visible row — selects that invitation. */
    data class InviteRow(val index: Int) : ChatSessionInvitePanelHit
    /** ACCEPT — arms, then accepts, the selected invitation. */
    object Accept : ChatSessionInvitePanelHit
    /** DISMISS — drops the selected invitation locally. */
    object Dismiss : ChatSessionInvitePanelHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : ChatSessionInvitePanelHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : ChatSessionInvitePanelHit
    /** BACK — returns to the group list. */
    object Back : ChatSessionInvitePanelHit
}

/**
 * The list's layout in panel fractions — the
 * one definition the rasterizer draws and
 * [hitAt] hit-tests. Rows and BACK are the
 * IM list's own rects; ACCEPT / DISMISS are
 * the group-invite detail's answer halves
 * on the composer band; PREV / NEXT are the
 * footer thirds either side of BACK. No two
 * rects overlap, so the hit order is only a
 * guard.
 */
object ChatSessionInvitePanelLayout {
    /** ACCEPT — left half of the composer band. */
    val acceptButton = PanelRect(0.0469f, 0.625f, 0.4297f, 0.1016f)
    /** DISMISS — right half of the composer band. */
    val dismissButton = PanelRect(0.5234f, 0.625f, 0.4297f, 0.1016f)
    /** PREV — the footer third left of BACK. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** NEXT — the footer third right of BACK. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * The list hit at a click's UV, or null
     * when the click lands on no hit (title,
     * gaps, status line). A non-finite UV is
     * no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): ChatSessionInvitePanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (acceptButton.contains(u, v)) return ChatSessionInvitePanelHit.Accept
        if (dismissButton.contains(u, v)) return ChatSessionInvitePanelHit.Dismiss
        if (prevButton.contains(u, v)) return ChatSessionInvitePanelHit.Prev
        if (nextButton.contains(u, v)) return ChatSessionInvitePanelHit.Next
        return when (val hit = ImPanelLayout.hitAt(u, v)) {
            null -> null
            ImPanelHit.Back -> ChatSessionInvitePanelHit.Back
            is ImPanelHit.ThreadRow -> ChatSessionInvitePanelHit.InviteRow(hit.index)
        }
    }
}

/**
 * Renders the pending-invitation list into
 * RGBA8 pixels, top row first — the same
 * convention as every other panel, so the
 * upload swizzles R↔B for a BGRA runtime
 * exactly like the copy does. [width] /
 * [height] must be positive (a programming
 * error throws); any size works — the
 * layout is fractional, the font scales
 * with the height.
 *
 * One row per invitation, latest first: the
 * selection marker, the inviter, the voice
 * mark and the message — the selected row
 * bright, the rest dim, so the eye finds
 * the selection first; or the empty hint
 * when nobody is waiting, so an empty log
 * reads as empty, never as a broken panel.
 * ACCEPT / DISMISS draw dimmed while
 * nothing is selected or the selected
 * answer is in flight, ACCEPT lit while
 * its arm stands; PREV / NEXT dim past
 * their end. A long row fits whole at a
 * stepped-down scale, clipping only at the
 * scale-1 floor; a long status fits whole
 * the same way.
 */
fun renderChatSessionInvitePanelPixels(
    state: ChatSessionInvitePanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val titleScale = pxScale(4, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred — count and page ride it.
    val titleText = chatSessionInviteTitle(
        state.totalCount, state.listPage, state.listPageCount,
    )
    val fittedTitleScale = panelTitleScale(titleText, width, height)
    drawTextCentred(
        pixels, width, height,
        titleText.take(panelTitleMaxChars(width, fittedTitleScale)),
        fittedTitleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The invitations: one row each, latest
    // first — or the empty hint.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.invites.isEmpty()) {
        drawTextCentred(
            pixels, width, height, "NO CHAT INVITES YET",
            lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        val shown = state.invites.take(CHAT_SESSION_INVITE_PANEL_VISIBLE)
        shown.forEachIndexed { i, invite ->
            val selected = invite.sessionId == state.selectedSessionId
            val row = invite.rowText(selected)
            // A long row fits whole: the message
            // is the grid's own uncapped text,
            // so the row steps down via
            // centredTextScale from base type 2,
            // vertically centred in its pitch,
            // clipping only at the scale-1
            // floor — the group list's rule.
            val rowScale = centredTextScale(row, lw, height, 2)
            val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
            drawText(
                pixels, width, height,
                row.take(centredTitleMaxChars(lw, rowScale)),
                rowScale, lx, y,
                if (selected) VALUE_TEXT else LABEL_TEXT,
            )
        }
    }

    // ACCEPT / DISMISS on the band, PREV /
    // BACK / NEXT in the footer. The answer
    // buttons dim while nothing is selected
    // or the selected answer is in flight —
    // a dimmed button never reads as
    // answerable — and ACCEPT lights while
    // its arm stands for the selection.
    val selectedId = state.selectedSessionId
    val selectedAccepting = selectedId != null && selectedId in state.acceptingSessionIds
    val answerDimmed = selectedId == null || selectedAccepting
    fun drawButton(rect: PanelRect, label: String, lit: Boolean, dimmed: Boolean) {
        val (tx, ty, tw, th) = intArrayOf(
            (rect.x * width).toInt(),
            (rect.y * height).toInt(),
            (rect.w * width).toInt(),
            (rect.h * height).toInt(),
        )
        val hovered = !dimmed && (state.hover?.let { rect.contains(it.u, it.v) } ?: false)
        val fill = when {
            dimmed -> BUTTON_FILL_BUSY
            lit || hovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, tx, ty, tw, th, fill)
        if (hovered) {
            drawRectOutline(pixels, width, height, tx, ty, tw, th, pxScale(2, height), HOVER_OUTLINE)
        }
        val labelScale = centredTextScale(label, tw, height, 3)
        val labelY = ty + (th - 7 * labelScale) / 2
        drawTextCentred(
            pixels, width, height,
            label.take(centredTitleMaxChars(tw, labelScale)),
            labelScale, tx + tw / 2, labelY, BUTTON_TEXT,
        )
    }
    drawButton(
        ChatSessionInvitePanelLayout.acceptButton,
        chatSessionInviteAcceptLabel(
            armed = selectedId != null && selectedId == state.armedSessionId,
            accepting = selectedAccepting,
        ),
        lit = selectedId != null && selectedId == state.armedSessionId,
        dimmed = answerDimmed,
    )
    drawButton(
        ChatSessionInvitePanelLayout.dismissButton, "DISMISS",
        lit = false, dimmed = answerDimmed,
    )
    drawButton(
        ChatSessionInvitePanelLayout.prevButton, "PREV",
        lit = false, dimmed = state.listPage <= 0,
    )
    drawButton(ImPanelLayout.backButton, "BACK", lit = false, dimmed = false)
    drawButton(
        ChatSessionInvitePanelLayout.nextButton, "NEXT",
        lit = false, dimmed = state.listPage >= state.listPageCount - 1,
    )

    // The status line, centred at the bottom
    // — red when it is an error. It fits
    // whole at a stepped-down scale, clipping
    // only at the scale-1 floor.
    if (state.status.isNotEmpty()) {
        val status = state.status.uppercase()
        val fittedScale = centredTextScale(status, width, height, 2)
        val shown = status.take(centredTitleMaxChars(width, fittedScale))
        drawTextCentred(
            pixels, width, height, shown, fittedScale,
            width / 2,
            (0.935f * height).toInt() + (7 * statusScale - 7 * fittedScale) / 2,
            if (state.statusError) STATUS_ERROR else STATUS_TEXT,
        )
    }
    return pixels
}
