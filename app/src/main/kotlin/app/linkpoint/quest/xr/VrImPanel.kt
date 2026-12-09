package app.linkpoint.quest.xr

import java.util.UUID
import kotlin.math.max

/**
 * M6 parity, step 4 — the IM thread view + reply composer
 * (docs/M6-CHAT.md, step 4).
 *
 * Pure Kotlin, no Android imports: the IM log step 3 built
 * ([VrImLog]) becomes something the wearer can read and reply
 * to while in-world. The chat view (step 2) gains an IMS button
 * that opens the thread list; a row opens that correspondent's
 * thread — the same log + composer + SEND shape as the chat
 * view, with BACK instead of DONE — and the composer opens the
 * VR keyboard on the IM draft ([LoginFormField.IM]). The panel
 * is the same quad swapchain, the same panel geometry, the same
 * laser + trigger-click pointer as the form, the keyboard, the
 * capture view and the chat view — no native change rides this
 * step.
 *
 * The thread view reuses the chat view's layout and rasterizer
 * ([ChatPanelLayout] + [renderChatPanelPixels] with the peer's
 * name as the title and BACK for DONE) — one log + composer
 * shape, drawn twice, so the two views can never drift. The
 * list view is its own layout: one row per thread, newest first
 * ([VrImLog.listedThreads]), the unread count on the row, the
 * latest line as its preview.
 *
 * Read state: opening a thread marks it read — the wearer is
 * looking at it — and lines arriving while it is open are
 * marked read at once, like the chat panel (step 2). Opening
 * the list marks nothing read: the wearer has not read any
 * thread yet. The flat status line keeps naming the latest IM
 * + the total unread count; the count clears thread by thread
 * as the wearer opens them.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many threads the list shows — the newest ones, latest first. */
const val IM_PANEL_VISIBLE_THREADS: Int = 9

/** How many lines the thread view shows — the newest ones, oldest first. */
const val IM_PANEL_VISIBLE_LINES: Int = 9

/** Which IM view the panel shows — the thread list, or one thread. */
enum class ImPanelMode {
    LIST,
    THREAD,
}

/**
 * One snapshot of the IM view, as the panel draws it. [mode]
 * picks the view: LIST draws [threads] (the visible slice of
 * the log, newest first — [VrImLog.listedThreads]); THREAD
 * draws [lines] (the visible slice of the open thread —
 * [ImThread.panelLines]) under the peer's name, with the reply
 * composer. [draft] is the unsent reply text and [cursor] its
 * caret (0 is before the first character, [draft].length is
 * after the last; out of range clamps in the rasterizer).
 * [hover] is the loop thread's live hover. [status] is the
 * one-line confirmation / refusal shown at the bottom.
 * [typingPeers] is the set of peers typing right now (M6 step
 * 7) — a list row reads "(typing)" while its peer types.
 * [typingLine] is "Pyn is typing..." for the open thread's
 * peer, or blank — the thread view's status line (M6 step 7).
 * [showFriendsButton] draws the FRIENDS button under the rows
 * (M6 step 39) — bottom-left of BACK, badged with the online
 * count in [friendsOnline] while any friend is online — that
 * opens the friends list; the button is list-only, never drawn
 * on the thread view.
 */
data class ImPanelState(
    val mode: ImPanelMode,
    val threads: List<ImThread> = emptyList(),
    val peerName: String = "",
    val lines: List<ImLine> = emptyList(),
    val draft: String = "",
    val cursor: Int = 0,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    val typingPeers: Set<UUID> = emptySet(),
    val typingLine: String = "",
    val showFriendsButton: Boolean = false,
    val friendsOnline: Int = 0,
    /**
     * The FOLLOW button on the thread view (M6 step 124):
     * "FOLLOW" — or "STOP" while following this thread's peer
     * — drawn at the chat view's INVENTORY rect, which the
     * thread view hides. Null draws nothing: the list view
     * never shows it (the FRIENDS button owns that rect
     * there). [followLit] says the autopilot is live for this
     * peer.
     */
    val followLabel: String? = null,
    val followLit: Boolean = false,
    /**
     * The TELEPORT button on the thread view (M6 step 139):
     * "TELEPORT" — drawn at the chat view's TELEPORT rect,
     * which the thread view hides. Null draws nothing: the
     * list view never shows it (the thread view is where a
     * peer becomes a teleport destination).
     */
    val teleportLabel: String? = null,
    /**
     * The scrollback page the thread shows (M6 step 157 —
     * docs/M6-IM-GROUP-SCROLLBACK.md) — page 0 is the
     * newest page, and [pageCount] is how many pages the
     * thread holds. [showScrollback] says the paging row
     * draws: the thread view only — the list view leaves
     * it false and keeps its nine rows, so a caller that
     * never passes these three fields renders exactly as
     * before. The same three fields the chat view gained
     * in step 156, on the same model.
     */
    val page: Int = 0,
    val pageCount: Int = 1,
    val showScrollback: Boolean = false,
    /**
     * The open thread holds no lines (M6 step 161) — the
     * thread view's SAVE button draws dimmed, the flat
     * viewer's `enabled = filtered.isNotEmpty()`. The
     * list view never passes it: it draws no SAVE.
     */
    val saveDimmed: Boolean = false,
)

/** The log lines this thread view shows — the newest [IM_PANEL_VISIBLE_LINES], oldest first. */
fun ImThread.panelLines(): List<ImLine> = lines.takeLast(IM_PANEL_VISIBLE_LINES)

/**
 * The threads in list order: the thread that spoke last first,
 * then the rest newest-created first. The log holds no
 * per-thread timestamp, so "newest-created" is the map's
 * insertion order reversed — a thread is created by its first
 * message, so insertion order is first-message order. An empty
 * log lists nothing.
 */
fun VrImLog.listedThreads(): List<ImThread> {
    val ordered = threads.values.toList()
    if (ordered.isEmpty()) return ordered
    val latest = latestPeerId?.let { threads[it] }
    val rest = ordered.filter { it.peerId != latestPeerId }.asReversed()
    return if (latest != null) listOf(latest) + rest else rest
}

/** One hit of the thread list — a thread row (by visible index) or BACK. */
sealed interface ImPanelHit {
    /** A tap on the [index]-th visible thread row — opens that thread. */
    data class ThreadRow(val index: Int) : ImPanelHit
    /** BACK — returns to the chat view. */
    object Back : ImPanelHit
}

/**
 * The thread list's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (title at y 20, the
 * thread rows at y 48..300 — the chat log's area, nine rows at
 * 28 px pitch — BACK at y 392..436, the form's button rect,
 * the status line at y 478), so the layout survives any panel
 * size.
 */
object ImPanelLayout {
    /** The thread rows' area — nine rows at 28 px pitch, 14 px type. */
    val threadArea = PanelRect(0.0469f, 0.0938f, 0.9062f, 0.4922f)
    /** BACK — centred under the rows, the form's button rect. */
    val backButton = PanelRect(0.3828f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * FRIENDS — bottom-left of BACK, the form's button rect
     * (M6 step 39): the friends list lives here, not on the
     * chat view — the chat view is full, and the IM view is
     * where a friend becomes a conversation. The hit test
     * does NOT cover it ([hitAt] is shared by the group,
     * offer, friend, inventory and mute-list panels, whose
     * `when` would need a new arm) — the activity checks
     * this rect first, before [hitAt], on the IM list only.
     */
    val friendsButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * INVITES — bottom-left of BACK, the form's button rect
     * (M6 step 51): the group-invite list lives here, not on
     * the chat view — the chat view is full, and the group view
     * is where a group becomes a conversation. The hit test
     * does NOT cover it ([hitAt] is shared by the group,
     * offer, friend, inventory and mute-list panels, whose
     * `when` would need a new arm) — the activity checks this
     * rect first, before [hitAt], on the group list only.
     */
    val invitesButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * SAVE — bottom-left of BACK, the form's button rect
     * (M6 step 174 — docs/M6-OFFER-EXPORT.md): the offer,
     * friend-request and group-invite lists each export their
     * log from here — the list IS the log's view, an entry
     * having no lines beneath it, so the export rides the
     * list, not a detail. The hit test does NOT cover it
     * ([hitAt] is shared by the group, offer, friend,
     * inventory and mute-list panels, whose `when` would need
     * a new arm) — the activity checks this rect first,
     * before [hitAt], on those three lists only. It shares
     * the friendsButton / invitesButton rect: each view uses
     * the bottom-left of BACK for its own purpose, and no
     * view draws two of them.
     */
    val saveButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * The visible row index at a click's UV, or null when the
     * click lands outside the thread area. The caller resolves
     * the index against the visible threads — a row past the
     * last thread is an empty row, never a thread. A
     * non-finite UV is no row, never a crash.
     */
    fun rowAt(u: Float, v: Float): Int? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (!threadArea.contains(u, v)) return null
        val row = ((v - threadArea.y) / (threadArea.h / IM_PANEL_VISIBLE_THREADS)).toInt()
        return row.coerceIn(0, IM_PANEL_VISIBLE_THREADS - 1)
    }

    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). BACK wins
     * over a row — the rects do not overlap, so the order is
     * only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): ImPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return ImPanelHit.Back
        val row = rowAt(u, v) ?: return null
        return ImPanelHit.ThreadRow(row)
    }
}

/**
 * Renders the IM view into RGBA8 pixels, top row first — the
 * same convention as the form, the keyboard, the capture view
 * and the chat view, so the upload swizzles R↔B for a BGRA
 * runtime exactly like the copy does. [width] / [height] must
 * be positive (a programming error throws); any size works —
 * the layout is fractional, the font scales with the height.
 *
 * LIST: one row per thread — the peer's name, the unread count
 * while any, and the latest line as the preview — unread rows
 * bright, read rows dim, so the eye finds the unread first; or
 * the empty hint when no thread exists yet, so an empty log
 * reads as empty, never as a broken panel. THREAD: the chat
 * view's rasterizer with the peer's name as the title and BACK
 * for DONE, and no IMS button — the thread view is already
 * inside the IMs. A row longer than the thread area clips to
 * its prefix; a draft longer than the composer box windows to
 * the cursor (the window follows the caret so it stays
 * visible); a status longer than the panel clips to its centred
 * prefix.
 */
fun renderImPanelPixels(
    state: ImPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    if (state.mode == ImPanelMode.THREAD) {
        return renderChatPanelPixels(
            ChatPanelState(
                lines = state.lines.map { line ->
                    // The thread's lines are ImLines; the chat
                    // rasterizer draws ChatLines — the same
                    // "Name: text" shape, rebuilt here so the
                    // thread view and the chat view draw one
                    // shape. An own line renders with our name,
                    // like anyone else's.
                    ChatLine(line.senderName, line.text, ChatKind.SAY, line.own)
                },
                draft = state.draft,
                cursor = state.cursor,
                hover = state.hover,
                status = state.status,
                statusError = state.statusError,
                typingLine = state.typingLine,
                // Scrollback (M6 step 157): the thread pages
                // its lines in eights, the paging row in the
                // log area's ninth row — the chat view's
                // step-156 shape, passed straight through.
                page = state.page,
                pageCount = state.pageCount,
                showScrollback = state.showScrollback,
                // SAVE (M6 step 161): the thread view's SAVE
                // exports this thread's log — dimmed while
                // the thread holds no lines.
                saveDimmed = state.saveDimmed,
            ),
            width, height,
            title = state.peerName.ifBlank { CHAT_FALLBACK_SENDER },
            doneLabel = "BACK",
            showImButton = false,
            // SAVE (M6 step 161): the thread view draws SAVE
            // at the bottom-row BALANCE gap — the centred
            // title is the peer's name, and a name of five
            // characters already draws over the title-row
            // SAVE rect.
            saveInBottomGap = true,
            // PROFILE (M6 step 46): the thread view hides the
            // IMS button, so the top-right rect is free — it
            // opens this peer's profile.
            showProfileButton = true,
            // FOLLOW (M6 step 124): the thread view hides the
            // INVENTORY button, so the bottom-left rect is free
            // — it follows this peer, or stops following them.
            followLabel = state.followLabel,
            followLit = state.followLit,
            // TELEPORT (M6 step 139): the thread view hides the
            // TELEPORT button, so the bottom-right rect is free
            // — it teleports to this peer.
            teleportLabel = state.teleportLabel,
        )
    }
    val pixels = ByteArray(width * height * 4)
    val titleScale = pxScale(4, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred.
    drawTextCentred(
        pixels, width, height, "IMS", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The threads: one row each, newest first — or the empty
    // hint when nobody has messaged yet.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.threads.isEmpty()) {
        drawTextCentred(
            pixels, width, height, "NO IMS YET", lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        val maxChars = max(1, lw / (6 * lineScale))
        val shown = state.threads.take(IM_PANEL_VISIBLE_THREADS)
        shown.forEachIndexed { i, thread ->
            val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
            val preview = thread.lastLine?.text ?: ""
            val row = buildString {
                append(thread.peerName)
                if (thread.unread > 0) append(" (${thread.unread})")
                if (preview.isNotEmpty()) append(": $preview")
                // Typing presence (M6 step 7): the row names it
                // while the peer types, beside the latest line —
                // the line stays visible, the presence joins it.
                if (thread.peerId in state.typingPeers) append(" (typing)")
            }
            // Unread rows draw bright, read rows dim — the eye
            // finds the unread first, and a read row never
            // shouts.
            drawText(
                pixels, width, height, row.take(maxChars),
                lineScale, lx, y,
                if (thread.unread > 0) VALUE_TEXT else LABEL_TEXT,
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

    // FRIENDS (M6 step 39): the friends list lives under the
    // rows, bottom-left of BACK — badged with the online count
    // while any friend is online, so the wearer sees at a
    // glance whether anyone is reachable. List-only: the
    // thread view never draws it.
    if (state.showFriendsButton) {
        val (fx, fy, fw, fh) = intArrayOf(
            (ImPanelLayout.friendsButton.x * width).toInt(),
            (ImPanelLayout.friendsButton.y * height).toInt(),
            (ImPanelLayout.friendsButton.w * width).toInt(),
            (ImPanelLayout.friendsButton.h * height).toInt(),
        )
        val friendsHovered = state.hover?.let { ImPanelLayout.friendsButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, fx, fy, fw, fh, if (friendsHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (friendsHovered) {
            drawRectOutline(pixels, width, height, fx, fy, fw, fh, pxScale(2, height), HOVER_OUTLINE)
        }
        val friendsCount = if (state.friendsOnline > 99) "99+" else state.friendsOnline.toString()
        val friendsLabel = if (state.friendsOnline > 0) "FRIENDS ($friendsCount)" else "FRIENDS"
        val friendsY = fy + (fh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, friendsLabel, valueScale, fx + fw / 2, friendsY, BUTTON_TEXT)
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
