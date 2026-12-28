package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 2 — the in-world chat panel view + composer
 * (docs/M6-CHAT.md, step 2).
 *
 * Pure Kotlin, no Android imports: the chat log step 1 built
 * ([VrChatLog]) becomes something the wearer can see and type
 * into while in-world. The login panel hides on login success,
 * so the chat panel is a view the wearer re-summons — the Y
 * button (left secondary) toggles it open and closed
 * ([ChatPanelToggle]), and DONE closes it too. The panel is the
 * same quad swapchain, the same panel geometry, the same laser +
 * trigger-click pointer (PanelPointer) as the form, the keyboard
 * and the capture view — no native change rides this step.
 *
 * The view: the last lines of the log, a composer box, a SEND
 * button, DONE. Tapping the composer opens the VR keyboard
 * ([VrKeyboard]) with the chat draft as its field
 * ([LoginFormField.CHAT]) — the keyboard's edits land on the
 * draft, DONE on the keyboard returns to the chat view — and
 * SEND parses the draft ([ChatSend.parse]) and hands it to the
 * region connect. The layout is the single source of truth for
 * both the pixels and the hit test, the same discipline as the
 * form, the keyboard and the capture view: [ChatPanelLayout]
 * owns the rects in panel fractions, the rasterizer draws them,
 * and [ChatPanelLayout.itemAt] maps a click's UV to the item —
 * so the drawn view and the clickable view can never drift.
 * The view shares the panel palette + the 5×7 font with the
 * form (PanelPixels.kt).
 *
 * The re-summon binding is Y, not the menu button: on Quest the
 * menu button opens Horizon OS's universal menu, so it is left
 * to the OS; X stays unbound. Y is a press edge — holding it
 * never re-toggles, and it only toggles the panel once logged
 * in (before login the panel is the form, and Y does nothing).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many log lines the panel shows — the newest ones, oldest first. */
const val CHAT_PANEL_VISIBLE_LINES: Int = 9

/** One clickable item of the chat view — the log, the composer box, SEND, DONE, IMS, GROUPS, OFFERS, FRIENDS, INVENTORY, TELEPORT, BALANCE, LEDGER, or SAVE. */
enum class ChatPanelItem {
    /** The log lines — tapping them does nothing (they are read, not pressed). */
    LOG,
    /** The composer box — tapping it opens the VR keyboard on the draft. */
    COMPOSER,
    /** Sends the draft (nothing when it is blank). */
    SEND,
    /** Closes the chat view and hides the panel. */
    DONE,
    /**
     * Opens the IM thread list (M6 step 4) — the wearer reads
     * and replies to 1:1 messages from there; BACK returns
     * here. The label carries the total unread count while any
     * thread is unread.
     */
    IMS,
    /**
     * Opens the group session list (M6 step 6) — the wearer
     * reads and replies to group messages from there; BACK
     * returns here. The label carries the total unread count
     * while any session is unread.
     */
    GROUPS,
    /**
     * Opens the inventory-offer list (M6 step 9) — the wearer
     * reads and answers offers from there; BACK returns here.
     * The label carries the unanswered count while any offer
     * waits for an answer.
     */
    OFFERS,
    /**
     * Opens the friend-request list (M6 step 11) — the wearer
     * reads and answers requests from there; BACK returns
     * here. The label carries the unanswered count while any
     * request waits for an answer.
     */
    FRIENDS,
    /**
     * Opens the inventory view (M6 step 14) — the wearer
     * browses folders + items from there; BACK returns here
     * from the root, or to the parent folder from a subfolder.
     * It carries no badge: there is nothing to count in an
     * inventory. It sits on the bottom row, left of DONE: the
     * top row is full (GROUPS / OFFERS / the centred title /
     * FRIENDS / IMS), and the bottom row's left half was free.
     */
    INVENTORY,
    /**
     * Opens the teleport view (M6 step 19) — the wearer types
     * a region + coordinates and teleports there, or home. It
     * carries no badge: there is nothing to count in a
     * teleport. It sits on the bottom row, right of DONE: the
     * top row is full and the bottom row's left half is the
     * inventory's. The bottom row's left-hand gap — between
     * INVENTORY and DONE — is the last free slot on the chat
     * view: BALANCE (M6 step 106) took the right-hand gap
     * between DONE and TELEPORT, and LEDGER (M6 step 147)
     * took the left-hand gap between INVENTORY and DONE —
     * the bottom row is full now, so the next view lives
     * inside another view.
     */
    TELEPORT,
    /**
     * Re-asks the wearer's L$ balance from the grid (M6 step
     * 106 — docs/M6-BALANCE-REFRESH.md): the same
     * MoneyBalanceRequest the connect sends once per connect,
     * on demand. It sits on the bottom row, in the right-hand
     * gap between DONE and TELEPORT: the balance is what the
     * pay flow validates against, and the chat view is the hub
     * the wearer reaches the profile from — every other panel
     * is full, and the left-hand gap was free then. It draws
     * dimmed while a refresh is out (the in-flight guard's
     * idiom), and a tap while one is out sends nothing.
     */
    BALANCE,
    /**
     * Opens the Transactions ledger view (M6 step 147 —
     * docs/M6-TRANSACTIONS.md): the session's money
     * history since login, newest first, over the ALL /
     * PAYMENTS / RECEIPTS tabs. It sits on the bottom row,
     * in the left-hand gap between INVENTORY and DONE —
     * the last free slot on the chat view, which the
     * BALANCE doc used to call free. It carries no badge:
     * there is nothing to count in a ledger that the
     * summary strip does not already count.
     */
    LEDGER,
    /**
     * Saves the nearby-chat log as a plain-text file (M6
     * step 160 — docs/M6-CHAT-EXPORT.md): the flat
     * viewer's `linkpoint_chat_<name>.txt` export, written
     * to the app's external files dir. It sits in the
     * title row's right-hand gap, between the centred
     * title and FRIENDS — the bottom row is full
     * (INVENTORY / LEDGER / DONE / BALANCE / TELEPORT),
     * so the next button lives in the title row, the
     * ledger view's TAB idiom. It draws dimmed while the
     * log holds nothing exportable (no non-system line):
     * the flat viewer's `enabled = filtered.isNotEmpty()`.
     * The IM thread view and the group session view draw
     * it too (M6 step 161 — docs/M6-IM-GROUP-EXPORT.md),
     * at the bottom-row BALANCE gap instead: their
     * centred titles are the peer's / group's name, and a
     * name of five characters already draws over the
     * title-row rect.
     */
    SAVE,
}

/**
 * One hit of the chat view's scrollback paging row (M6
 * step 156 — docs/M6-CHAT-SCROLLBACK.md): the row sits in
 * the log area's ninth row, which the page's eight lines
 * leave free, so it is hit-tested before the log, never
 * through it. The IM thread view and the group session
 * view share this panel's renderer and draw the same row
 * from step 157 (docs/M6-IM-GROUP-SCROLLBACK.md) — the
 * hit is one shared function for all three views.
 */
enum class ChatScrollbackItem {
    /** One page newer — a no-op on the newest page. */
    PREV,
    /** One page older — a no-op on the oldest page. */
    NEXT,
    /**
     * FILTER — narrows the view's log by displayed text
     * (M6 step 240 — docs/M6-CHAT-LOG-FILTER.md; the IM
     * thread and group session views from step 241 —
     * docs/M6-IM-GROUP-LOG-FILTER.md). All three
     * conversation views offer it, each on its own
     * query; the hit stays gated on the caller saying
     * the view filters, so a caller that never offers
     * it keeps the label band read, not pressed.
     */
    FILTER,
}

/**
 * The chat view's layout in panel fractions — the one definition
 * the rasterizer draws and [itemAt] hit-tests. The panel is
 * 1024×512 by default (VrPanelGeometry.DEFAULT); the fractions
 * are the 1024×512 pixel layout (title at y 20, the log at y
 * 48..300, the composer box + SEND at y 320..372, DONE at y
 * 392..436, the status line at y 478), so the layout survives
 * any panel size.
 */
object ChatPanelLayout {
    /** The log lines' area — nine lines at 28 px pitch, 14 px type. */
    val logArea = PanelRect(0.0469f, 0.0938f, 0.9062f, 0.4922f)
    /** The composer box — the draft, with a caret at its cursor. */
    val composerBox = PanelRect(0.0469f, 0.625f, 0.6953f, 0.1016f)
    /** SEND — right of the composer, same row. */
    val sendButton = PanelRect(0.7578f, 0.625f, 0.1953f, 0.1016f)
    /** DONE — centred under the composer row, the form's button rect. */
    val doneButton = PanelRect(0.3828f, 0.7656f, 0.2344f, 0.0859f)
    /** IMS — top-right, clear of the centred title; opens the IM thread list (M6 step 4). */
    val imButton = PanelRect(0.8281f, 0.0195f, 0.125f, 0.0586f)
    /**
     * GROUPS — top-left, clear of the centred title; opens the
     * group session list (M6 step 6). Wider than the IMS button
     * so the badged label ("GROUPS (99+)") still fits its rect.
     */
    val groupButton = PanelRect(0.0469f, 0.0195f, 0.1719f, 0.0586f)
    /**
     * OFFERS — top row, right of GROUPS and clear of the
     * centred title; opens the inventory-offer list (M6 step
     * 9). The same width as GROUPS so the badged label
     * ("OFFERS (99+)") still fits its rect.
     */
    val offerButton = PanelRect(0.2344f, 0.0195f, 0.1719f, 0.0586f)
    /**
     * FRIENDS — top row, right of the centred title and left
     * of IMS; opens the friend-request list (M6 step 11).
     * The same width as GROUPS so the badged label
     * ("FRIENDS (99+)") still fits its rect. The centred
     * title ("CHAT", 96 px at 1024 wide) ends at 0.5469 and
     * IMS starts at 0.8281, so this rect (0.6094..0.7813) is
     * clear of both.
     */
    val friendButton = PanelRect(0.6094f, 0.0195f, 0.1719f, 0.0586f)
    /**
     * INVENTORY — bottom row, left of DONE; opens the
     * inventory view (M6 step 14). The same size as DONE, so
     * the bottom row reads as two buttons; the label
     * ("INVENTORY", 9 characters) fits with room. It sits
     * clear of DONE (0.3828..0.6172), the composer row above
     * it, and the log area.
     */
    val inventoryButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * TELEPORT — bottom row, right of DONE; opens the
     * teleport view (M6 step 19). The same size as DONE and
     * INVENTORY, so the bottom row reads as three buttons; the
     * label ("TELEPORT", 8 characters) fits with room. It sits
     * clear of DONE (0.3828..0.6172), the composer row above
     * it, and the log area.
     */
    val teleportButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * BALANCE — bottom row, in the right-hand gap between DONE
     * and TELEPORT (M6 step 106): re-asks the wearer's L$
     * balance from the grid. The gap is 0.1016 wide (104 px at
     * 1024) — the label ("BALANCE", 7 characters) fits at line
     * type (7 × 6 × 2 px = 84 px at 512 tall) with room, where
     * it would not at value type (126 px). It sits clear of
     * DONE (which ends at 0.6172), TELEPORT (which starts at
     * 0.7188), the composer row above it, and the log area.
     * The left-hand gap — between INVENTORY and DONE — is
     * LEDGER's now (M6 step 147): the bottom row is full.
     */
    val balanceButton = PanelRect(0.6172f, 0.7656f, 0.1016f, 0.0859f)
    /**
     * LEDGER — bottom row, in the left-hand gap between
     * INVENTORY and DONE (M6 step 147): opens the
     * Transactions ledger view. The gap is 0.1015 wide
     * (103 px at 1024) — the label ("LEDGER", 6 characters)
     * fits at line type (6 × 6 × 2 px = 72 px at 512 tall)
     * with room, where it would not at value type (108 px).
     * It sits clear of INVENTORY (which ends at 0.2813),
     * DONE (which starts at 0.3828), the composer row above
     * it, and the log area. The bottom row is full now:
     * INVENTORY / LEDGER / DONE / BALANCE / TELEPORT.
     */
    val ledgerButton = PanelRect(0.2813f, 0.7656f, 0.1015f, 0.0859f)
    /**
     * SAVE — title row, in the right-hand gap between the
     * centred title and FRIENDS (M6 step 160): saves the
     * nearby-chat log as a plain-text file. The gap is
     * 0.0625 wide (64 px at 1024) — the label ("SAVE", 4
     * characters) fits at line type (4 × 6 × 2 px = 48 px
     * at 512 tall) with 8 px clear each side, where it
     * would not at value type (72 px). The title ("CHAT",
     * 96 px at 1024, centred) ends at 0.5469 and FRIENDS
     * starts at 0.6094, so the rect is clear of both; it
     * abuts FRIENDS at the shared edge, the
     * INVENTORY / LEDGER idiom, and FRIENDS wins a click
     * exactly on that edge (it is earlier in the enum).
     * The IM thread view and the group session view draw
     * SAVE at the bottom-row BALANCE gap instead (M6 step
     * 161): their centred titles are the peer's / group's
     * name, and a name of five characters already draws
     * over this rect — drawTextCentred clips nothing.
     */
    val saveButton = PanelRect(0.5469f, 0.0195f, 0.0625f, 0.0586f)

    /**
     * PREV — the scrollback row's left button (M6 step
     * 156): one page newer. It sits in the log area's
     * ninth row (y 272..300 at 512 tall — the log's 28 px
     * pitch, eight lines from y 48) at the INVENTORY
     * button's width, so the row reads as the list
     * footers do. The row draws only while the log spans
     * more than one page.
     */
    val scrollPrevButton = PanelRect(0.0469f, 0.5313f, 0.2344f, 0.0547f)
    /**
     * NEXT — the scrollback row's right button (M6 step
     * 156): one page older. The same row and size as
     * PREV, right-aligned with the TELEPORT button.
     */
    val scrollNextButton = PanelRect(0.7188f, 0.5313f, 0.2344f, 0.0547f)
    /**
     * FILTER — the scrollback row's centre-left button
     * (M6 step 240): narrows the nearby chat log by
     * displayed text. The row's centre band between PREV
     * (ends x 288 at 1024 wide) and NEXT (starts x 736)
     * held only the centred page label, so FILTER takes
     * its left half (x 296..504, 8 px clear of PREV) and
     * the label centres in the right half (x 512..728,
     * 8 px clear of NEXT) — "(3/50) PAGE 1/1" at line
     * type is 180 px in a 216 px band. Same y/h as PREV
     * and NEXT. It draws only in a view that filters
     * ([ChatPanelState.showLogFilter]) — all three
     * conversation views since step 241.
     */
    val scrollFilterButton = PanelRect(0.2891f, 0.5313f, 0.2031f, 0.0547f)

    /**
     * The scrollback paging hit at a click's UV, or null —
     * the row draws only while the log spans more than one
     * page ([pageCount] > 1), so a one-page log reads the
     * band as the log (read, not pressed). Step 240: a
     * standing filter keeps the row drawn even when the
     * matches fit one page ([filterStanding]) — otherwise
     * the lit FILTER that clears it would vanish exactly
     * when it narrowed the log to a page. [showFilter]
     * says the view offers FILTER at all (all three
     * conversation views since step 241). A
     * non-finite UV is no hit, never a crash. Checked
     * before [itemAt]: the band sits inside the log area,
     * which [itemAt] would otherwise read as LOG.
     */
    fun scrollbackItemAt(
        u: Float,
        v: Float,
        pageCount: Int,
        filterStanding: Boolean = false,
        showFilter: Boolean = false,
    ): ChatScrollbackItem? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (pageCount <= 1 && !filterStanding) return null
        if (scrollPrevButton.contains(u, v)) return ChatScrollbackItem.PREV
        if (scrollNextButton.contains(u, v)) return ChatScrollbackItem.NEXT
        if (showFilter && scrollFilterButton.contains(u, v)) return ChatScrollbackItem.FILTER
        return null
    }

    /**
     * The chat line at a click's UV, or null — the row hit
     * (M6 step 172): a tap on a log line opens the speaker's
     * profile, the chat view's way of reaching who just
     * spoke. [lines] is the visible slice the pixels
     * provider passes (oldest first, at most eight — the
     * scrollback page), drawn top-aligned in the log area,
     * one row each; the ninth row never holds a line (the
     * paging row while the log spans more than one page,
     * empty space otherwise), so a click there reads null
     * and the scrollback check — which the activity runs
     * first — owns it. A click past the slice, outside the
     * log area, or non-finite reads null, never a crash. The
     * caller opens the profile only for a line whose
     * [ChatLine.profileId] stands; a line without one is
     * read, not pressed.
     */
    fun chatLineAt(u: Float, v: Float, lines: List<ChatLine>): ChatLine? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (!logArea.contains(u, v)) return null
        val rowHeight = logArea.h / CHAT_PANEL_VISIBLE_LINES
        val row = ((v - logArea.y) / rowHeight).toInt()
        if (row < 0 || row >= CHAT_PANEL_VISIBLE_LINES - 1) return null
        if (row >= lines.size) return null
        return lines[row]
    }

    /**
     * The wrapped row at a click's UV, or null (M6
     * step 260) — [chatLineAt]'s row math on the
     * page's wrapped rows, so a tap on any row of a
     * long line reads that line (through
     * [ChatLogRow.lineIndex]) instead of the line
     * that used to sit in that row. The ninth row
     * never holds a row; a click past the slice,
     * outside the log area, or non-finite reads null,
     * never a crash.
     */
    fun chatRowAt(u: Float, v: Float, rows: List<ChatLogRow>): ChatLogRow? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (!logArea.contains(u, v)) return null
        val rowHeight = logArea.h / CHAT_PANEL_VISIBLE_LINES
        val row = ((v - logArea.y) / rowHeight).toInt()
        if (row < 0 || row >= CHAT_PANEL_VISIBLE_LINES - 1) return null
        if (row >= rows.size) return null
        return rows[row]
    }

    fun rect(item: ChatPanelItem): PanelRect = when (item) {
        ChatPanelItem.LOG -> logArea
        ChatPanelItem.COMPOSER -> composerBox
        ChatPanelItem.SEND -> sendButton
        ChatPanelItem.DONE -> doneButton
        ChatPanelItem.IMS -> imButton
        ChatPanelItem.GROUPS -> groupButton
        ChatPanelItem.OFFERS -> offerButton
        ChatPanelItem.FRIENDS -> friendButton
        ChatPanelItem.INVENTORY -> inventoryButton
        ChatPanelItem.TELEPORT -> teleportButton
        ChatPanelItem.BALANCE -> balanceButton
        ChatPanelItem.LEDGER -> ledgerButton
        ChatPanelItem.SAVE -> saveButton
    }

    /**
     * The item at a click's UV, or null when the click lands on
     * no item (title, gaps, status line). The rects do not
     * overlap, so the first hit is the hit. A non-finite UV is
     * no item, never a crash.
     */
    fun itemAt(u: Float, v: Float): ChatPanelItem? {
        if (!u.isFinite() || !v.isFinite()) return null
        return ChatPanelItem.entries.firstOrNull { rect(it).contains(u, v) }
    }
}

/**
 * One snapshot of the chat view, as the panel draws it.
 * [lines] is the visible slice of the log (newest last —
 * [VrChatLog.panelLines]); [draft] is the unsent composer text
 * and [cursor] its caret (0 is before the first character,
 * [draft].length is after the last; out of range clamps in the
 * rasterizer). [hover] is the loop thread's live hover. [status]
 * is the one-line confirmation / refusal shown at the bottom.
 */
data class ChatPanelState(
    val lines: List<ChatLine> = emptyList(),
    val draft: String = "",
    val cursor: Int = 0,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /** Total unread IMs across threads — the IMS button's count badge (M6 step 4). */
    val imUnread: Int = 0,
    /** Total unread group lines across sessions — the GROUPS button's count badge (M6 step 6). */
    val groupUnread: Int = 0,
    /** Offers still waiting for an answer — the OFFERS button's count badge (M6 step 9). */
    val offerUnanswered: Int = 0,
    /** Friend requests still waiting for an answer — the FRIENDS button's count badge (M6 step 11). */
    val friendUnanswered: Int = 0,
    /** "Pyn is typing..." — the IM thread view's presence line (M6 step 7); blank when nobody is typing. */
    val typingLine: String = "",
    /** A manual balance refresh is out (M6 step 106) — the BALANCE button draws dimmed while it is. */
    val balanceRefreshing: Boolean = false,
    /**
     * The log holds nothing exportable (M6 step 160) — no
     * non-system line — so the SAVE button draws dimmed.
     * The flat viewer's `enabled = filtered.isNotEmpty()`.
     */
    val saveDimmed: Boolean = false,
    /**
     * The scrollback page the log shows (M6 step 156) —
     * page 0 is the newest page, and [pageCount] is how
     * many pages the log holds. [showScrollback] says the
     * paging row draws: the IM thread view and the group
     * session view pass their own pages through the same
     * three fields from step 157
     * (docs/M6-IM-GROUP-SCROLLBACK.md), so a caller that
     * never passes them renders exactly as before.
     */
    val page: Int = 0,
    val pageCount: Int = 1,
    val showScrollback: Boolean = false,
    /**
     * The log filter (M6 step 240; the IM thread and
     * group session views from step 241): [showLogFilter]
     * says this view offers FILTER in the scrollback row.
     * [filterQuery] is the query standing —
     * blank is no filter, FILTER unlit; non-blank, the
     * row draws even at one page of matches, FILTER
     * draws lit, and the row's label counts
     * [matchedCount] against [totalCount]. [lines] /
     * [page] / [pageCount] are already the matches'.
     */
    val showLogFilter: Boolean = false,
    val filterQuery: String = "",
    val matchedCount: Int = 0,
    val totalCount: Int = 0,
    /**
     * The wrapped rows this page draws (M6 step 260 —
     * docs/M6-CHAT-LOG-WRAP.md): the (matched) lines
     * wrapped at the log area's width and paged eight
     * rows at a time, so a long line's tail is
     * reachable by paging instead of clipped. Null
     * draws [lines] clipped as before — a caller that
     * never passes it renders exactly as before; the
     * three conversation views pass it.
     */
    val wrappedRows: List<ChatLogRow>? = null,
    /**
     * The installed package version (M6 step 910,
     * docs/M6-IN-WORLD-ABOUT.md), drawn in the free
     * band between the bottom button row and the
     * status line so build identity stays readable
     * in-world, not only on the login form (step
     * 909). Only the chat hub passes it; the IM
     * thread and group session views sharing this
     * renderer leave it blank and render as before.
     * Blank draws nothing.
     */
    val version: String = "",
) {
    // M6 step 501: the snapshot carries the unsent
    // draft, the filter query the wearer typed and
    // the wrapped message rows — none of that text
    // rides a toString; counts and flags stay.
    // Lines nest ChatLine, whose own word stands
    // redacted.
    override fun toString(): String =
        "ChatPanelState(lines=<redacted:${lines.size}>, " +
            "draft=<redacted>, " +
            "cursor=$cursor, hover=$hover, status=<redacted>, " +
            "statusError=$statusError, imUnread=$imUnread, " +
            "groupUnread=$groupUnread, " +
            "offerUnanswered=$offerUnanswered, " +
            "friendUnanswered=$friendUnanswered, " +
            "typingLine=<redacted>, " +
            "balanceRefreshing=$balanceRefreshing, " +
            "saveDimmed=$saveDimmed, page=$page, " +
            "pageCount=$pageCount, " +
            "showScrollback=$showScrollback, " +
            "showLogFilter=$showLogFilter, " +
            "filterQuery=<redacted>, " +
            "matchedCount=$matchedCount, " +
            "totalCount=$totalCount, " +
            "wrappedRows=<redacted>, " +
            "version=$version)"
}

/** The log lines this view shows — the newest [CHAT_PANEL_VISIBLE_LINES], oldest first. */
fun VrChatLog.panelLines(): List<ChatLine> = lines.takeLast(CHAT_PANEL_VISIBLE_LINES)

/**
 * The wrap width for [width]×[height] panel pixels
 * (step 260) — the renderer's own math, shared so
 * the paging never wraps at a different width than
 * the draw: the log area's width over the line
 * type's six pixels per character, the notecard
 * reader's [notecardMaxChars] shape.
 */
fun chatLogMaxChars(width: Int, height: Int): Int {
    val lineScale = pxScale(2, height)
    val lw = (ChatPanelLayout.logArea.w * width).toInt()
    return max(1, lw / (6 * lineScale))
}

/**
 * The chat-panel toggle: the Y button (left secondary,
 * [TOUCH_BUTTON_SECONDARY]) press edge. One instance per VR
 * session (owned by the capture sampler); [step] is called once
 * per sampled frame with the frame's touch state and returns
 * true on the frame Y goes down — a held Y never re-fires, and
 * X / A / B / menu never fire it (menu is the OS's universal
 * menu on Quest; X stays unbound). Never throws for a bad touch
 * state — the button mask is just bits.
 */
class ChatPanelToggle {
    /** Y presses seen so far — the frame loop mirrors this count and fires once per new press. */
    var presses: Int = 0
        private set

    private var previousLeftButtons: Int = 0

    /** Forget the button state — the harness / re-enter path. */
    fun reset() {
        presses = 0
        previousLeftButtons = 0
    }

    /** One frame's touch state: true on the frame Y goes down, false otherwise (held or up). */
    fun step(touch: TouchState): Boolean {
        val pressed = (touch.left.buttons and TOUCH_BUTTON_SECONDARY) != 0 &&
            (previousLeftButtons and TOUCH_BUTTON_SECONDARY) == 0
        previousLeftButtons = touch.left.buttons
        if (pressed) presses++
        return pressed
    }
}

/**
 * Renders the chat view into RGBA8 pixels, top row first —
 * the same convention as the form, the keyboard and the capture
 * view, so the upload swizzles R↔B for a BGRA runtime exactly
 * like the copy does. [width] / [height] must be positive (a
 * programming error throws); any size works — the layout is
 * fractional, the font scales with the height. A log line longer
 * than the log area wraps whole and pages by wrapped row
 * (step 260 — a caller passing no [ChatPanelState.wrappedRows]
 * still clips to the prefix, as before); a draft longer than the
 * composer box windows to the cursor (the window follows the
 * caret so it stays visible); a status longer than the panel
 * clips to its centred prefix.
 *
 * [title] is the centred title ("CHAT" — the IM thread view
 * passes its peer's name, M6 step 4, the group session view
 * its group's display name, M6 step 6), [doneLabel] the bottom
 * button's label ("DONE" — the thread / session views pass
 * "BACK"), and [showImButton] whether the IMS, GROUPS,
 * OFFERS, FRIENDS and INVENTORY buttons draw (the thread /
 * session views are already inside the IMs / groups, so they
 * hide all five).
 * The defaults are the chat view itself, so existing callers
 * are unchanged.
 */
fun renderChatPanelPixels(
    state: ChatPanelState,
    width: Int,
    height: Int,
    title: String = "CHAT",
    doneLabel: String = "DONE",
    showImButton: Boolean = true,
    /**
     * Whether the PROFILE button draws (M6 profile view, step
     * 46 — docs/M6-PROFILE.md): the IM thread view passes
     * true — the thread view hides the IMS button, so the
     * top-right rect is free, and PROFILE opens the thread's
     * peer's profile. The chat view, the group session view
     * and every other caller leave it false — the rect is the
     * IMS button's there, or the view has no peer to profile.
     */
    showProfileButton: Boolean = false,
    /**
     * The LEAVE button's label (M6 leave a group, step 54 —
     * docs/M6-GROUP-LEAVE.md): the group session view passes
     * "LEAVE" — the session view hides the IMS button, so the
     * top-right rect is free, and LEAVE arms the leave for
     * that session's group. Null draws nothing: the chat
     * view, the IM thread view and every other caller leave
     * it null — the rect is the IMS / PROFILE button's there,
     * or the view has no group to leave. [leaveArmed] says
     * the arm is live — the button draws lit, so the wearer
     * sees the arm before tapping LEAVE again to confirm.
     */
    leaveLabel: String? = null,
    leaveArmed: Boolean = false,
    /**
     * The MUTE button's label (M6 mute a group, step
     * 63 — docs/M6-MUTE-GROUP.md): the group session
     * view passes "MUTE" — the session view hides the
     * FRIENDS button, so the top-row rect right of the
     * title is free, and MUTE mutes that session's
     * group — or "MUTED", dimmed, while it already is.
     * Null draws nothing: the chat view, the IM thread
     * view and every other caller leave it null — the
     * rect is the FRIENDS button's there, or the view
     * has no group to mute.
     */
    muteLabel: String? = null,
    muteDimmed: Boolean = false,
    /**
     * The FOLLOW button's label (M6 follow a resident, step
     * 124 — docs/M6-FOLLOW.md): the IM thread view passes
     * "FOLLOW" — the thread view hides the INVENTORY button,
     * so the bottom-left rect is free, and FOLLOW starts
     * following the thread's peer — or "STOP" while following
     * them. Null draws nothing: the chat view, the group
     * session view and every other caller leave it null — the
     * rect is the INVENTORY button's there, or the view has no
     * peer to follow. [followLit] says the autopilot is live
     * — the button draws lit, so the wearer sees it before
     * tapping STOP.
     */
    followLabel: String? = null,
    followLit: Boolean = false,
    /**
     * The TELEPORT button's label (M6 teleport to a
     * resident, step 139 — docs/M6-TELEPORT-TO-RESIDENT.md):
     * the IM thread view passes "TELEPORT" — the thread view
     * hides the teleport view button, so the bottom-right
     * rect is free, and TELEPORT teleports to the thread's
     * peer. Null draws nothing: the chat view, the group
     * session view and every other caller leave it null — the
     * rect is the teleport view button's there, or the view
     * has no peer to teleport to.
     */
    teleportLabel: String? = null,
    /**
     * Whether SAVE draws at the bottom-row BALANCE gap
     * instead of the title row (M6 step 161 —
     * docs/M6-IM-GROUP-EXPORT.md): the IM thread view and
     * the group session view pass true — their centred
     * titles are the peer's / group's name, and a name of
     * five characters already draws over the title-row
     * SAVE rect (drawTextCentred clips nothing), while the
     * bottom-row BALANCE gap is clear of every title and
     * free in both views (they hide BALANCE). The chat view
     * leaves it false — SAVE stays in the title row there,
     * where the title is the short "CHAT".
     */
    saveInBottomGap: Boolean = false,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred — fitted to the free span between
    // the title row's buttons (step 266 —
    // docs/M6-CONVERSATION-TITLE-FIT.md): the thread /
    // session views title with the peer's / group's
    // name, and the centred draw clipped nothing, so a
    // long name ran off both edges and under PROFILE /
    // MUTE / LEAVE, drawn after it. The span is twice
    // the nearer bound's distance from centre: OFFERS'
    // end on the left in the chat view, the nearest of
    // SAVE / FRIENDS-or-MUTE / PROFILE-or-LEAVE on the
    // right; a short title ("CHAT") draws as before.
    val titleLeftBound = if (showImButton) {
        ((ChatPanelLayout.offerButton.x + ChatPanelLayout.offerButton.w) * width).toInt()
    } else {
        0
    }
    var titleRightBound = width
    if (showImButton || muteLabel != null) {
        titleRightBound = minOf(
            titleRightBound, (ChatPanelLayout.friendButton.x * width).toInt(),
        )
    }
    if (!saveInBottomGap) {
        titleRightBound = minOf(
            titleRightBound, (ChatPanelLayout.saveButton.x * width).toInt(),
        )
    }
    if (showProfileButton || leaveLabel != null) {
        titleRightBound = minOf(
            titleRightBound, (ChatPanelLayout.imButton.x * width).toInt(),
        )
    }
    val titleSpan = 2 * minOf(width / 2 - titleLeftBound, titleRightBound - width / 2)
    val fittedTitleScale = centredTitleScale(title, titleSpan, height)
    drawTextCentred(
        pixels, width, height,
        title.take(centredTitleMaxChars(titleSpan, fittedTitleScale)),
        fittedTitleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // IMS — top-right, opens the IM thread list (M6 step 4);
    // the label carries the total unread count while any
    // thread is unread ("IMS (2)"), capped at 99+ so it fits
    // the button. The thread view hides it: it is already
    // inside the IMs.
    if (showImButton) {
        val (ix, iy, iw, ih) = intArrayOf(
            (ChatPanelLayout.imButton.x * width).toInt(),
            (ChatPanelLayout.imButton.y * height).toInt(),
            (ChatPanelLayout.imButton.w * width).toInt(),
            (ChatPanelLayout.imButton.h * height).toInt(),
        )
        val imHovered = state.hover?.let { ChatPanelLayout.imButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, ix, iy, iw, ih, if (imHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (imHovered) {
            drawRectOutline(pixels, width, height, ix, iy, iw, ih, pxScale(2, height), HOVER_OUTLINE)
        }
        val count = if (state.imUnread > 99) "99+" else state.imUnread.toString()
        val imLabel = if (state.imUnread > 0) "IMS ($count)" else "IMS"
        val imY = iy + (ih - 7 * lineScale) / 2
        drawTextCentred(pixels, width, height, imLabel, lineScale, ix + iw / 2, imY, BUTTON_TEXT)

        // GROUPS — top-left, opens the group session list (M6
        // step 6); the label carries the total unread count
        // while any session is unread ("GROUPS (2)"), capped at
        // 99+ so it fits the button. The session view hides it:
        // it is already inside the groups.
        val (gx, gy, gw, gh) = intArrayOf(
            (ChatPanelLayout.groupButton.x * width).toInt(),
            (ChatPanelLayout.groupButton.y * height).toInt(),
            (ChatPanelLayout.groupButton.w * width).toInt(),
            (ChatPanelLayout.groupButton.h * height).toInt(),
        )
        val groupHovered = state.hover?.let { ChatPanelLayout.groupButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, gx, gy, gw, gh, if (groupHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (groupHovered) {
            drawRectOutline(pixels, width, height, gx, gy, gw, gh, pxScale(2, height), HOVER_OUTLINE)
        }
        val groupCount = if (state.groupUnread > 99) "99+" else state.groupUnread.toString()
        val groupLabel = if (state.groupUnread > 0) "GROUPS ($groupCount)" else "GROUPS"
        val groupY = gy + (gh - 7 * lineScale) / 2
        drawTextCentred(pixels, width, height, groupLabel, lineScale, gx + gw / 2, groupY, BUTTON_TEXT)

        // OFFERS — top row, right of GROUPS, opens the
        // inventory-offer list (M6 step 9); the label carries
        // the unanswered count while any offer waits for an
        // answer ("OFFERS (2)"), capped at 99+ so it fits the
        // button. The offer view hides it: it is already inside
        // the offers.
        val (ox, oy, ow, oh) = intArrayOf(
            (ChatPanelLayout.offerButton.x * width).toInt(),
            (ChatPanelLayout.offerButton.y * height).toInt(),
            (ChatPanelLayout.offerButton.w * width).toInt(),
            (ChatPanelLayout.offerButton.h * height).toInt(),
        )
        val offerHovered = state.hover?.let { ChatPanelLayout.offerButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, ox, oy, ow, oh, if (offerHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (offerHovered) {
            drawRectOutline(pixels, width, height, ox, oy, ow, oh, pxScale(2, height), HOVER_OUTLINE)
        }
        val offerCount = if (state.offerUnanswered > 99) "99+" else state.offerUnanswered.toString()
        val offerLabel = if (state.offerUnanswered > 0) "OFFERS ($offerCount)" else "OFFERS"
        val offerY = oy + (oh - 7 * lineScale) / 2
        drawTextCentred(pixels, width, height, offerLabel, lineScale, ox + ow / 2, offerY, BUTTON_TEXT)

        // FRIENDS — top row, right of the centred title and
        // left of IMS, opens the friend-request list (M6 step
        // 11); the label carries the unanswered count while
        // any request waits for an answer ("FRIENDS (2)"),
        // capped at 99+ so it fits the button. The friend view
        // hides it: it is already inside the requests.
        val (fx, fy, fw, fh) = intArrayOf(
            (ChatPanelLayout.friendButton.x * width).toInt(),
            (ChatPanelLayout.friendButton.y * height).toInt(),
            (ChatPanelLayout.friendButton.w * width).toInt(),
            (ChatPanelLayout.friendButton.h * height).toInt(),
        )
        val friendHovered = state.hover?.let { ChatPanelLayout.friendButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, fx, fy, fw, fh, if (friendHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (friendHovered) {
            drawRectOutline(pixels, width, height, fx, fy, fw, fh, pxScale(2, height), HOVER_OUTLINE)
        }
        val friendCount = if (state.friendUnanswered > 99) "99+" else state.friendUnanswered.toString()
        val friendLabel = if (state.friendUnanswered > 0) "FRIENDS ($friendCount)" else "FRIENDS"
        val friendY = fy + (fh - 7 * lineScale) / 2
        drawTextCentred(pixels, width, height, friendLabel, lineScale, fx + fw / 2, friendY, BUTTON_TEXT)

        // INVENTORY — bottom row, left of DONE, opens the
        // inventory view (M6 step 14); no badge — there is
        // nothing to count in an inventory. The sub-views hide
        // it: they are already inside the chat's views.
        val (nx, ny, nw, nh) = intArrayOf(
            (ChatPanelLayout.inventoryButton.x * width).toInt(),
            (ChatPanelLayout.inventoryButton.y * height).toInt(),
            (ChatPanelLayout.inventoryButton.w * width).toInt(),
            (ChatPanelLayout.inventoryButton.h * height).toInt(),
        )
        val inventoryHovered = state.hover?.let { ChatPanelLayout.inventoryButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, nx, ny, nw, nh, if (inventoryHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (inventoryHovered) {
            drawRectOutline(pixels, width, height, nx, ny, nw, nh, pxScale(2, height), HOVER_OUTLINE)
        }
        val inventoryY = ny + (nh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "INVENTORY", valueScale, nx + nw / 2, inventoryY, BUTTON_TEXT)

        // TELEPORT — bottom row, right of DONE, opens the
        // teleport view (M6 step 19); no badge — there is
        // nothing to count in a teleport. The sub-views hide
        // it: they are already inside the chat's views.
        val (tx, ty, tw, th) = intArrayOf(
            (ChatPanelLayout.teleportButton.x * width).toInt(),
            (ChatPanelLayout.teleportButton.y * height).toInt(),
            (ChatPanelLayout.teleportButton.w * width).toInt(),
            (ChatPanelLayout.teleportButton.h * height).toInt(),
        )
        val teleportHovered = state.hover?.let { ChatPanelLayout.teleportButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, tx, ty, tw, th, if (teleportHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (teleportHovered) {
            drawRectOutline(pixels, width, height, tx, ty, tw, th, pxScale(2, height), HOVER_OUTLINE)
        }
        val teleportY = ty + (th - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "TELEPORT", valueScale, tx + tw / 2, teleportY, BUTTON_TEXT)

        // BALANCE — bottom row, in the right-hand gap between
        // DONE and TELEPORT, re-asks the wearer's L$ balance
        // (M6 step 106). The label draws at line type — the
        // rect is 104 px wide at 1024 and "BALANCE" is 84 px
        // at line type, where it would not fit at value type.
        // Dimmed while a refresh is out (the in-flight guard's
        // idiom), so a tap then sends nothing and the wearer
        // sees it is already asking. The sub-views hide it:
        // they are already inside the chat's views.
        val (bx, by, bw, bh) = intArrayOf(
            (ChatPanelLayout.balanceButton.x * width).toInt(),
            (ChatPanelLayout.balanceButton.y * height).toInt(),
            (ChatPanelLayout.balanceButton.w * width).toInt(),
            (ChatPanelLayout.balanceButton.h * height).toInt(),
        )
        val balanceHovered = state.hover?.let { ChatPanelLayout.balanceButton.contains(it.u, it.v) } ?: false
        val balanceFill = when {
            state.balanceRefreshing -> BUTTON_FILL_BUSY
            balanceHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, bx, by, bw, bh, balanceFill)
        if (balanceHovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val balanceY = by + (bh - 7 * lineScale) / 2
        drawTextCentred(pixels, width, height, "BALANCE", lineScale, bx + bw / 2, balanceY, BUTTON_TEXT)

        // LEDGER — bottom row, in the left-hand gap between
        // INVENTORY and DONE, opens the Transactions ledger
        // view (M6 step 147). The label draws at line type —
        // the rect is 104 px wide at 1024 and "LEDGER" is 72 px
        // at line type, where it would not fit at value type.
        // The sub-views hide it: they are already inside the
        // chat's views.
        val (lx, ly, lw, lh) = intArrayOf(
            (ChatPanelLayout.ledgerButton.x * width).toInt(),
            (ChatPanelLayout.ledgerButton.y * height).toInt(),
            (ChatPanelLayout.ledgerButton.w * width).toInt(),
            (ChatPanelLayout.ledgerButton.h * height).toInt(),
        )
        val ledgerHovered = state.hover?.let { ChatPanelLayout.ledgerButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, lx, ly, lw, lh, if (ledgerHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (ledgerHovered) {
            drawRectOutline(pixels, width, height, lx, ly, lw, lh, pxScale(2, height), HOVER_OUTLINE)
        }
        val ledgerY = ly + (lh - 7 * lineScale) / 2
        drawTextCentred(pixels, width, height, "LEDGER", lineScale, lx + lw / 2, ledgerY, BUTTON_TEXT)
    }

    // SAVE — saves the log this view shows as a plain-text
    // file (M6 step 160 the nearby-chat log, M6 step 161
    // the open thread / session). The chat view draws it in
    // the title row, in the right-hand gap between the
    // centred title and FRIENDS; the thread / session views
    // draw it at the bottom-row BALANCE gap instead — their
    // centred titles are the peer's / group's name, and a
    // name of five characters already draws over the
    // title-row rect. The label draws at line type — the
    // title-row rect is 64 px wide at 1024 and "SAVE" is 48
    // px at line type, the BALANCE gap 104 px, where it
    // would not fit at value type in the title row. Dimmed
    // while the log holds nothing exportable (the in-flight
    // guard's idiom), so a tap then sends nothing and the
    // wearer sees it is empty.
    run {
        val saveRect = if (saveInBottomGap) ChatPanelLayout.balanceButton else ChatPanelLayout.saveButton
        val (vx, vy, vw, vh) = intArrayOf(
            (saveRect.x * width).toInt(),
            (saveRect.y * height).toInt(),
            (saveRect.w * width).toInt(),
            (saveRect.h * height).toInt(),
        )
        val saveHovered = state.hover?.let { saveRect.contains(it.u, it.v) } ?: false
        val saveFill = when {
            state.saveDimmed -> BUTTON_FILL_BUSY
            saveHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, vx, vy, vw, vh, saveFill)
        if (saveHovered) {
            drawRectOutline(pixels, width, height, vx, vy, vw, vh, pxScale(2, height), HOVER_OUTLINE)
        }
        val saveY = vy + (vh - 7 * lineScale) / 2
        drawTextCentred(pixels, width, height, "SAVE", lineScale, vx + vw / 2, saveY, BUTTON_TEXT)
    }

    // PROFILE — top-right, the IMS button's rect (M6 step 46):
    // the thread view hides IMS, so the rect is free — PROFILE
    // opens the thread's peer's profile. Drawn only when the
    // caller asks (the IM thread view): the chat view's rect is
    // the IMS button's, and the group session view has no peer
    // to profile.
    if (showProfileButton) {
        val (px, py, pw, ph) = intArrayOf(
            (ChatPanelLayout.imButton.x * width).toInt(),
            (ChatPanelLayout.imButton.y * height).toInt(),
            (ChatPanelLayout.imButton.w * width).toInt(),
            (ChatPanelLayout.imButton.h * height).toInt(),
        )
        val profileHovered = state.hover?.let { ChatPanelLayout.imButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, px, py, pw, ph, if (profileHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (profileHovered) {
            drawRectOutline(pixels, width, height, px, py, pw, ph, pxScale(2, height), HOVER_OUTLINE)
        }
        val profileY = py + (ph - 7 * lineScale) / 2
        drawTextCentred(pixels, width, height, "PROFILE", lineScale, px + pw / 2, profileY, BUTTON_TEXT)
    }

    // LEAVE — top-right, at the IMS button's rect (M6 step
    // 54): the group session view hides IMS, so the rect is
    // free — LEAVE arms the leave for that session's group,
    // and a second tap on it confirms. The label is the
    // caller's ("LEAVE", "LEAVE?" while the arm is live,
    // "LEAVING" while the grid's answer is in flight), and
    // the button draws lit while armed, like the inventory
    // view's DELETE / MOVE / COPY / GIVE / RENAME arms, so
    // the wearer sees the arm is live before tapping again.
    // Drawn only when the caller asks (the group session
    // view): the chat view's rect is the IMS button's, and
    // the IM thread view's is PROFILE's.
    if (leaveLabel != null) {
        val (lx, ly, lw, lh) = intArrayOf(
            (ChatPanelLayout.imButton.x * width).toInt(),
            (ChatPanelLayout.imButton.y * height).toInt(),
            (ChatPanelLayout.imButton.w * width).toInt(),
            (ChatPanelLayout.imButton.h * height).toInt(),
        )
        val leaveHovered = state.hover?.let { ChatPanelLayout.imButton.contains(it.u, it.v) } ?: false
        val leaveFill = if (leaveArmed) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, lx, ly, lw, lh, if (leaveHovered) BUTTON_FILL_HOVER else leaveFill)
        if (leaveHovered) {
            drawRectOutline(pixels, width, height, lx, ly, lw, lh, pxScale(2, height), HOVER_OUTLINE)
        }
        val leaveY = ly + (lh - 7 * lineScale) / 2
        drawTextCentred(pixels, width, height, leaveLabel, lineScale, lx + lw / 2, leaveY, BUTTON_TEXT)
    }

    // MUTE — top row, at the FRIENDS button's rect (M6
    // step 63): the group session view hides FRIENDS,
    // so the rect is free — MUTE mutes that session's
    // group, and the label reads "MUTED", dimmed, while
    // it already is (the profile view's rule, step 53).
    // Drawn only when the caller asks (the group
    // session view): the chat view's rect is the
    // FRIENDS button's, and the IM thread view's is
    // inert by the same rule.
    if (muteLabel != null) {
        val (mx, my, mw, mh) = intArrayOf(
            (ChatPanelLayout.friendButton.x * width).toInt(),
            (ChatPanelLayout.friendButton.y * height).toInt(),
            (ChatPanelLayout.friendButton.w * width).toInt(),
            (ChatPanelLayout.friendButton.h * height).toInt(),
        )
        val muteHovered = state.hover?.let { ChatPanelLayout.friendButton.contains(it.u, it.v) } ?: false
        val muteFill = if (muteDimmed) BUTTON_FILL_BUSY else BUTTON_FILL
        fillRect(pixels, width, height, mx, my, mw, mh, if (muteHovered) BUTTON_FILL_HOVER else muteFill)
        if (muteHovered) {
            drawRectOutline(pixels, width, height, mx, my, mw, mh, pxScale(2, height), HOVER_OUTLINE)
        }
        val muteY = my + (mh - 7 * lineScale) / 2
        drawTextCentred(pixels, width, height, muteLabel, lineScale, mx + mw / 2, muteY, BUTTON_TEXT)
    }

    // FOLLOW — bottom-left, the INVENTORY button's rect (M6
    // step 124): the thread view hides INVENTORY, so the rect
    // is free — FOLLOW starts following the thread's peer, STOP
    // stops. Drawn only when the caller asks (the IM thread
    // view): the chat view, the group session view and every
    // other caller leave it null — the rect is INVENTORY's
    // there, or the view has no peer to follow. Lit while the
    // autopilot is live, the LEAVE arm's idiom, so the wearer
    // sees it before tapping STOP.
    if (followLabel != null) {
        val (fx, fy, fw, fh) = intArrayOf(
            (ChatPanelLayout.inventoryButton.x * width).toInt(),
            (ChatPanelLayout.inventoryButton.y * height).toInt(),
            (ChatPanelLayout.inventoryButton.w * width).toInt(),
            (ChatPanelLayout.inventoryButton.h * height).toInt(),
        )
        val followHovered = state.hover?.let { ChatPanelLayout.inventoryButton.contains(it.u, it.v) } ?: false
        val followFill = if (followLit) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, fx, fy, fw, fh, if (followHovered) BUTTON_FILL_HOVER else followFill)
        if (followHovered) {
            drawRectOutline(pixels, width, height, fx, fy, fw, fh, pxScale(2, height), HOVER_OUTLINE)
        }
        val followY = fy + (fh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, followLabel, valueScale, fx + fw / 2, followY, BUTTON_TEXT)
    }

    // TELEPORT — bottom-right, the TELEPORT button's rect (M6
    // step 139): the thread view hides the teleport view
    // button, so the rect is free — TELEPORT teleports to the
    // thread's peer. Drawn only when the caller asks (the IM
    // thread view): the chat view, the group session view and
    // every other caller leave it null — the rect is the
    // teleport view button's there, or the view has no peer to
    // teleport to. One-shot, never lit: the send narrates on
    // the thread's status line instead.
    if (teleportLabel != null) {
        val (tx, ty, tw, th) = intArrayOf(
            (ChatPanelLayout.teleportButton.x * width).toInt(),
            (ChatPanelLayout.teleportButton.y * height).toInt(),
            (ChatPanelLayout.teleportButton.w * width).toInt(),
            (ChatPanelLayout.teleportButton.h * height).toInt(),
        )
        val teleportHovered = state.hover?.let { ChatPanelLayout.teleportButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, tx, ty, tw, th, if (teleportHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (teleportHovered) {
            drawRectOutline(pixels, width, height, tx, ty, tw, th, pxScale(2, height), HOVER_OUTLINE)
        }
        val teleportY = ty + (th - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, teleportLabel, valueScale, tx + tw / 2, teleportY, BUTTON_TEXT)
    }

    // The log: the newest lines, oldest first, newest at the
    // bottom — or the empty hint when nothing has arrived yet,
    // so an empty log reads as empty, never as a broken panel.
    val (lx, ly, lw, lh) = intArrayOf(
        (ChatPanelLayout.logArea.x * width).toInt(),
        (ChatPanelLayout.logArea.y * height).toInt(),
        (ChatPanelLayout.logArea.w * width).toInt(),
        (ChatPanelLayout.logArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.lines.isEmpty() && state.wrappedRows.isNullOrEmpty()) {
        // Filtered to nothing (step 240) reads NO
        // MATCHES, never NO CHAT YET — the log holds
        // lines, the query just names none of them.
        val emptyLabel =
            if (state.filterQuery.isNotBlank() && state.totalCount > 0) "NO MATCHES"
            else "NO CHAT YET"
        drawTextCentred(
            pixels, width, height, emptyLabel, lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        val maxChars = max(1, lw / (6 * lineScale))
        // Wrapped rows (step 260): the page's eight rows,
        // drawn as they stand — each already fits the log
        // area, so the take is only the guard a hand-built
        // row needs. Without them, the lines clip to
        // their prefix exactly as before.
        val shown = state.wrappedRows?.map { it.text }
            ?: state.lines.takeLast(CHAT_PANEL_VISIBLE_LINES).map { it.describe() }
        shown.takeLast(CHAT_PANEL_VISIBLE_LINES).forEachIndexed { i, line ->
            val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
            drawText(
                pixels, width, height, line.take(maxChars),
                lineScale, lx, y, VALUE_TEXT,
            )
        }
    }

    // The scrollback paging row (M6 step 156) — the ninth
    // row, which the page's eight lines leave free. It draws
    // only while the log spans more than one page: a
    // one-page log reads the row as log space. PREV goes one
    // page newer and draws dimmed on the newest page; NEXT
    // goes one page older and draws dimmed on the oldest;
    // the centred label names the page, 1-based, so the
    // wearer always knows where in the log they are. The
    // row is drawn, never hit-tested, here — the layout's
    // scrollbackItemAt owns the hits. Step 240: a standing
    // filter keeps the row drawn at one page of matches,
    // FILTER lit in the centre band's left half and the
    // label — counts and page — centred in its right
    // half; a view that does not filter keeps the label
    // centred in the whole band, exactly as before.
    if (state.showScrollback && (state.pageCount > 1 || state.filterQuery.isNotBlank())) {
        val page = state.page.coerceIn(0, state.pageCount - 1)
        val (pvx, pvy, pvw, pvh) = intArrayOf(
            (ChatPanelLayout.scrollPrevButton.x * width).toInt(),
            (ChatPanelLayout.scrollPrevButton.y * height).toInt(),
            (ChatPanelLayout.scrollPrevButton.w * width).toInt(),
            (ChatPanelLayout.scrollPrevButton.h * height).toInt(),
        )
        val prevHovered = state.hover?.let { ChatPanelLayout.scrollPrevButton.contains(it.u, it.v) } ?: false
        val prevFill = when {
            page == 0 -> BUTTON_FILL_BUSY
            prevHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, pvx, pvy, pvw, pvh, prevFill)
        if (prevHovered) {
            drawRectOutline(pixels, width, height, pvx, pvy, pvw, pvh, pxScale(2, height), HOVER_OUTLINE)
        }
        val prevY = pvy + (pvh - 7 * lineScale) / 2
        drawTextCentred(pixels, width, height, "PREV", lineScale, pvx + pvw / 2, prevY, BUTTON_TEXT)

        val (nvx, nvy, nvw, nvh) = intArrayOf(
            (ChatPanelLayout.scrollNextButton.x * width).toInt(),
            (ChatPanelLayout.scrollNextButton.y * height).toInt(),
            (ChatPanelLayout.scrollNextButton.w * width).toInt(),
            (ChatPanelLayout.scrollNextButton.h * height).toInt(),
        )
        val nextHovered = state.hover?.let { ChatPanelLayout.scrollNextButton.contains(it.u, it.v) } ?: false
        val nextFill = when {
            page == state.pageCount - 1 -> BUTTON_FILL_BUSY
            nextHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, nvx, nvy, nvw, nvh, nextFill)
        if (nextHovered) {
            drawRectOutline(pixels, width, height, nvx, nvy, nvw, nvh, pxScale(2, height), HOVER_OUTLINE)
        }
        val nextY = nvy + (nvh - 7 * lineScale) / 2
        drawTextCentred(pixels, width, height, "NEXT", lineScale, nvx + nvw / 2, nextY, BUTTON_TEXT)

        if (state.showLogFilter) {
            val (fvx, fvy, fvw, fvh) = intArrayOf(
                (ChatPanelLayout.scrollFilterButton.x * width).toInt(),
                (ChatPanelLayout.scrollFilterButton.y * height).toInt(),
                (ChatPanelLayout.scrollFilterButton.w * width).toInt(),
                (ChatPanelLayout.scrollFilterButton.h * height).toInt(),
            )
            val filterHovered = state.hover?.let { ChatPanelLayout.scrollFilterButton.contains(it.u, it.v) } ?: false
            // Lit while a query stands (step 240), the
            // other filters' rule.
            val filterFill = when {
                state.filterQuery.isNotBlank() -> BUTTON_FILL_HOVER
                filterHovered -> BUTTON_FILL_HOVER
                else -> BUTTON_FILL
            }
            fillRect(pixels, width, height, fvx, fvy, fvw, fvh, filterFill)
            if (filterHovered) {
                drawRectOutline(pixels, width, height, fvx, fvy, fvw, fvh, pxScale(2, height), HOVER_OUTLINE)
            }
            val filterY = fvy + (fvh - 7 * lineScale) / 2
            drawTextCentred(pixels, width, height, "FILTER", lineScale, fvx + fvw / 2, filterY, BUTTON_TEXT)
        }

        // With FILTER in the band the label centres in
        // the band's right half (x 512..728 at 1024
        // wide); without it, centred as before.
        val labelX = if (state.showLogFilter) (0.6055f * width).toInt() else width / 2
        val scrollLabel = chatScrollbackLabel(
            page, state.pageCount,
            state.filterQuery, state.matchedCount, state.totalCount,
        )
        // The label fits whole (step 342): with FILTER
        // standing its band is only 216 px at the
        // default panel, holding 18 chars at line type,
        // while the page count runs over wrapped rows
        // (step 260) of grid-supplied lines the shell
        // never caps — "(50/50) PAGE 100/100" is 20
        // chars and ran bare under FILTER and NEXT,
        // drawTextCentred clipping nothing. It steps
        // down via centredTextScale from base type 2
        // over the band (the whole centre span without
        // FILTER, 448 px holding 37 — past even the
        // Int-maximum "PAGE" label's 26, so that shape
        // draws exactly as before), capped at that
        // scale's span, vertically centred in the row;
        // a label the band already holds draws exactly
        // as before, and the filtered maximum stands
        // whole at scale 1 (36 held).
        val labelSpanPx = if (state.showLogFilter) {
            nvx - (ChatPanelLayout.scrollFilterButton.x * width).toInt() -
                (ChatPanelLayout.scrollFilterButton.w * width).toInt() -
                2 * pxScale(8, height)
        } else {
            nvx - (pvx + pvw)
        }
        val labelScale = centredTextScale(scrollLabel, labelSpanPx, height, 2)
        val labelY = pvy + (pvh - 7 * labelScale) / 2
        drawTextCentred(
            pixels, width, height,
            scrollLabel.take(centredTitleMaxChars(labelSpanPx, labelScale)),
            labelScale, labelX, labelY, LABEL_TEXT,
        )
    }

    // The composer box: the draft, windowed to the cursor, with
    // the caret — or the hint when the draft is empty, so the
    // wearer can see the box is for typing.
    val (cx, cy, cw, ch) = intArrayOf(
        (ChatPanelLayout.composerBox.x * width).toInt(),
        (ChatPanelLayout.composerBox.y * height).toInt(),
        (ChatPanelLayout.composerBox.w * width).toInt(),
        (ChatPanelLayout.composerBox.h * height).toInt(),
    )
    val composerHovered = state.hover?.let { ChatPanelLayout.composerBox.contains(it.u, it.v) } ?: false
    fillRect(pixels, width, height, cx, cy, cw, ch, if (composerHovered) BOX_FILL_HOVER else BOX_FILL)
    drawRectOutline(pixels, width, height, cx, cy, cw, ch, pxScale(1, height), BOX_BORDER)
    if (composerHovered) {
        drawRectOutline(pixels, width, height, cx, cy, cw, ch, pxScale(2, height), HOVER_OUTLINE)
    }
    val padding = max(2, (8 * width + 512) / 1024)
    val valueY = cy + (ch - 7 * valueScale) / 2
    val maxChars = max(0, (cw - 2 * padding) / (6 * valueScale))
    val cursor = state.cursor.coerceIn(0, state.draft.length)
    val windowStart = if (maxChars > 0) max(0, cursor - maxChars + 1) else 0
    val shownDraft = state.draft.substring(
        windowStart, minOf(state.draft.length, windowStart + maxChars),
    )
    if (shownDraft.isNotEmpty()) {
        drawText(pixels, width, height, shownDraft.uppercase(), valueScale, cx + padding, valueY, VALUE_TEXT)
    } else {
        drawText(pixels, width, height, "TAP TO TYPE", valueScale, cx + padding, valueY, LABEL_TEXT)
    }
    // The caret: a vertical bar at the cursor's slot — after
    // the (cursor - windowStart)-th shown character, so it sits
    // between characters (or at the start / end). It draws even
    // for an empty draft, so the wearer always sees where typing
    // lands.
    val caretX = cx + padding + (cursor - windowStart) * 6 * valueScale
    fillRect(pixels, width, height, caretX, valueY, max(2, valueScale), 7 * valueScale, VALUE_TEXT)

    // SEND: teal while the draft has something to send, dimmed
    // while it is blank — a blank draft parses to nothing, so
    // the button says so before the wearer taps it.
    val (sx, sy, sw, sh) = intArrayOf(
        (ChatPanelLayout.sendButton.x * width).toInt(),
        (ChatPanelLayout.sendButton.y * height).toInt(),
        (ChatPanelLayout.sendButton.w * width).toInt(),
        (ChatPanelLayout.sendButton.h * height).toInt(),
    )
    val sendHovered = state.hover?.let { ChatPanelLayout.sendButton.contains(it.u, it.v) } ?: false
    val sendFill = when {
        state.draft.isBlank() -> BUTTON_FILL_BUSY
        sendHovered -> BUTTON_FILL_HOVER
        else -> BUTTON_FILL
    }
    fillRect(pixels, width, height, sx, sy, sw, sh, sendFill)
    if (sendHovered) {
        drawRectOutline(pixels, width, height, sx, sy, sw, sh, pxScale(2, height), HOVER_OUTLINE)
    }
    val sendY = sy + (sh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "SEND", valueScale, sx + sw / 2, sendY, BUTTON_TEXT)

    // DONE: teal, centred under the composer row.
    val (dx, dy, dw, dh) = intArrayOf(
        (ChatPanelLayout.doneButton.x * width).toInt(),
        (ChatPanelLayout.doneButton.y * height).toInt(),
        (ChatPanelLayout.doneButton.w * width).toInt(),
        (ChatPanelLayout.doneButton.h * height).toInt(),
    )
    val doneHovered = state.hover?.let { ChatPanelLayout.doneButton.contains(it.u, it.v) } ?: false
    fillRect(pixels, width, height, dx, dy, dw, dh, if (doneHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (doneHovered) {
        drawRectOutline(pixels, width, height, dx, dy, dw, dh, pxScale(2, height), HOVER_OUTLINE)
    }
    val doneY = dy + (dh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, doneLabel, valueScale, dx + dw / 2, doneY, BUTTON_TEXT)

    // The build version in-world (M6 step 910,
    // docs/M6-IN-WORLD-ABOUT.md) — the installed
    // package version the activity snapshotted,
    // centred in the free band between the bottom
    // button row (ends 0.8516 of height) and the
    // status line (0.935), clear of both. Blank
    // draws nothing, so the IM thread and group
    // session views sharing this renderer render
    // as before. Not a button: no rect, no click —
    // onPanelClick is untouched.
    if (state.version.isNotBlank()) {
        drawTextCentred(
            pixels, width, height,
            "VERSION " + state.version.trim(),
            lineScale,
            width / 2, (0.875f * height).toInt(), LABEL_TEXT,
        )
    }

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 311): the line embeds grid-supplied
    // names (the leave arm names the group, the filter status
    // names the query), uncapped, while status type holds
    // only 85 chars at the default panel, so the tail — the
    // very name the wearer is being asked about — clipped.
    // The line steps down via centredTextScale from base
    // type 2 over the full panel width, capped at that
    // scale's span, vertically centred on the status row;
    // a line of 85 or fewer draws exactly as before, and a
    // longer line clips only at the scale-1 floor (170
    // held), as the profile status already does (step 273).
    // This renderer is shared, so the chat, IM thread and
    // group session views all fit.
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
    // The typing line, centred at the bottom like the status —
    // teal, shown only when no status is showing: a send
    // confirmation or refusal matters more than presence, and
    // the two never share the line. The IM thread view passes
    // it (M6 step 7); the chat and group views leave it blank.
    if (state.status.isEmpty() && state.typingLine.isNotEmpty()) {
        // The typing line fits whole too (step 311): it
        // names the peer, grid-supplied and uncapped, on
        // the same 85-char status row.
        val typing = state.typingLine.uppercase()
        val fittedScale = centredTextScale(typing, width, height, 2)
        val shown = typing.take(centredTitleMaxChars(width, fittedScale))
        drawTextCentred(
            pixels, width, height, shown, fittedScale,
            width / 2,
            (0.935f * height).toInt() + (7 * statusScale - 7 * fittedScale) / 2,
            BUTTON_FILL,
        )
    }
    return pixels
}
