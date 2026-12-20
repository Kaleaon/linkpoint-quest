package app.linkpoint.quest.xr

import java.util.UUID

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

/**
 * The longest IM-list-filter query the keyboard takes
 * (step 210 — docs/M6-IM-FILTER.md): the longest entry
 * name, the friends-list filter's cap — a query longer
 * than any peer name could still match a long preview,
 * but the cap keeps the draft one name long like every
 * other filter, so it is trimmed to it as it is typed.
 */
const val IM_LIST_FILTER_MAX_LENGTH: Int = 63

/**
 * The threads narrowed to [query] (step 210): the list
 * can run far past one page — until this step only the
 * first nine threads showed at all, so thread ten
 * onward could not be opened from VR. A blank query is
 * the identity — the whole list, [listedThreads]' order
 * untouched. Otherwise the query is trimmed and matched
 * case-insensitively as a substring of the peer's name
 * OR the latest line's text (the row's preview — find a
 * conversation by what was last said in it, ours or
 * theirs; an empty thread matches its name alone). The
 * unread state is deliberately NOT a filter word:
 * "read" is a substring of "unread", so any substring
 * rule over those two words matches read rows for an
 * "unread" query or the reverse — the name/preview pair
 * has no such collision, and the unread count already
 * draws bright on the row. Order preserved. Purely
 * local: no wire, no re-fetch, and a line arriving
 * under a standing query is narrowed the same way.
 */
fun imThreadFilter(threads: List<ImThread>, query: String): List<ImThread> {
    val needle = query.trim()
    if (needle.isEmpty()) return threads
    return threads.filter { thread ->
        thread.peerName.contains(needle, ignoreCase = true) ||
            (thread.lastLine?.text?.contains(needle, ignoreCase = true) ?: false)
    }
}

/** What a tap on the FILTER button means (step 210). */
sealed interface ImThreadFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : ImThreadFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : ImThreadFilterTap
}

/**
 * One FILTER tap, gated (step 210): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole list
 * returns — the arms' toggle, so clearing never means
 * backspacing a query away. DONE on the keyboard with
 * a blank draft clears the same way
 * ([imThreadFilterApply]).
 */
fun imThreadFilterTap(query: String): ImThreadFilterTap =
    if (query.isBlank()) ImThreadFilterTap.OpenKeyboard else ImThreadFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 210): the
 * draft trimmed, capped at [IM_LIST_FILTER_MAX_LENGTH]
 * — a blank draft applies blank, which is the clear.
 * The applied query is what the panel carries and the
 * status names, never the raw draft's padding.
 */
fun imThreadFilterApply(draft: String): String =
    draft.trim().take(IM_LIST_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 210) —
 * the query and the match count against the whole
 * list, so a narrowed list never reads as the whole
 * thread list; a blank query (the clear) reads empty,
 * the arms' disarm shape. The title carries the
 * standing count pair while the query stands.
 */
fun imThreadFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a (filtered) thread list runs to
 * (step 210) — nine rows a page, at least one page
 * even when the list holds nobody, the friends list's
 * shape. The list pages now, filtered or not: until
 * this step only the first nine threads showed at all.
 */
fun imThreadPageCount(threads: List<ImThread>): Int {
    val count = (threads.size + IM_PANEL_VISIBLE_THREADS - 1) / IM_PANEL_VISIBLE_THREADS
    return maxOf(count, 1)
}

/**
 * The threads on one page (step 210) — the page
 * clamped into range, so a stale page (a filter that
 * narrowed the list) never reads past the end. The
 * order is [listedThreads]' own: latest first, then
 * newest-created first.
 */
fun imThreadPageRows(threads: List<ImThread>, page: Int): List<ImThread> {
    val count = imThreadPageCount(threads)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * IM_PANEL_VISIBLE_THREADS
    val to = minOf(from + IM_PANEL_VISIBLE_THREADS, threads.size)
    if (from >= threads.size) return emptyList()
    return threads.subList(from, to)
}

/** One page back (step 210) — a no-op on the first page. */
fun imThreadPageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/** One page forward (step 210) — a no-op on the last page. */
fun imThreadPageDown(page: Int, threadCount: Int): Int {
    val count = maxOf(
        1,
        (threadCount + IM_PANEL_VISIBLE_THREADS - 1) / IM_PANEL_VISIBLE_THREADS,
    )
    return (page + 1).coerceAtMost(count - 1)
}

/**
 * The thread list's title (step 210): "IMS", with the
 * count and the page when there is more than one, so
 * a long list never reads as one page. Filtered, the
 * count is matches against the whole list —
 * "IMS (3/40)" — even at zero matches, so the title
 * never lets a narrowed list read as the whole set.
 */
fun imThreadTitle(
    listedCount: Int,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    totalCount: Int = listedCount,
): String {
    val count = when {
        filterQuery.isNotBlank() -> " ($listedCount/$totalCount)"
        listedCount > 0 -> " ($listedCount)"
        else -> ""
    }
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "IMS$count$paging"
}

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
    /**
     * The IM-list filter query standing (step 210 —
     * docs/M6-IM-FILTER.md): blank is no filter — the
     * whole list, FILTER unlit. Non-blank, [threads] /
     * [listedCount] are the matches, the FILTER button
     * draws lit, the title carries matches against
     * [totalCount], and an empty match reads "NO
     * MATCHES", never "NO IMS YET" — the list is not
     * empty, the query just found nothing. List-only:
     * the thread view never passes it.
     */
    val filterQuery: String = "",
    /** The matches' count (step 210) — [threads] is one page of them; the whole list's count unfiltered. */
    val listedCount: Int = threads.size,
    /** The whole thread list's count (step 210) — equal to [listedCount] unfiltered. */
    val totalCount: Int = listedCount,
    /**
     * The list page shown (step 210) — the list pages
     * nine rows at a time, filtered or not. Named
     * apart from [page], which is the thread view's
     * scrollback page (step 157): the two pages never
     * share a value.
     */
    val listPage: Int = 0,
    /** How many pages the (filtered) list runs to (step 210) — at least one. */
    val listPageCount: Int = 1,
    /**
     * The thread log filter query standing (step 241 —
     * docs/M6-IM-GROUP-LOG-FILTER.md): blank is no
     * filter — the whole thread, FILTER unlit.
     * Non-blank, [lines] / [page] / [pageCount] are the
     * matches', the scrollback row draws even at one
     * page of matches, FILTER draws lit, the row's
     * label counts [logMatchedCount] against
     * [logTotalCount], and an empty match reads "NO
     * MATCHES", never the empty-thread hint.
     * Thread-only, and named apart from [filterQuery],
     * which is the list's (step 210): the two queries
     * never share a value.
     */
    val logFilterQuery: String = "",
    /** The thread matches' count (step 241) — [lines] is one page of them. */
    val logMatchedCount: Int = 0,
    /** The whole thread's line count (step 241). */
    val logTotalCount: Int = 0,
    /** The page's wrapped rows (step 260) — the chat view's shape, passed straight through; null clips as before. Thread-only. */
    val wrappedRows: List<ChatLogRow>? = null,
) {
    // M6 step 499: the snapshot carries the unsent draft,
    // the filter queries the wearer typed and the wrapped
    // message rows — none of that private text rides a
    // toString; mode, counts and flags stay. Threads and
    // lines nest ImLine, whose own word stands redacted.
    override fun toString(): String =
        "ImPanelState(mode=$mode, " +
            "threads=<redacted:${threads.size}>, " +
            "peerName=<redacted>, " +
            "lines=<redacted:${lines.size}>, " +
            "draft=<redacted>, cursor=$cursor, hover=$hover, " +
            "status=<redacted>, statusError=$statusError, " +
            "typingPeers=$typingPeers, typingLine=<redacted>, " +
            "showFriendsButton=$showFriendsButton, " +
            "friendsOnline=$friendsOnline, " +
            "followLabel=$followLabel, followLit=$followLit, " +
            "teleportLabel=$teleportLabel, page=$page, " +
            "pageCount=$pageCount, " +
            "showScrollback=$showScrollback, " +
            "saveDimmed=$saveDimmed, " +
            "filterQuery=<redacted>, " +
            "listedCount=$listedCount, totalCount=$totalCount, " +
            "listPage=$listPage, listPageCount=$listPageCount, " +
            "logFilterQuery=<redacted>, " +
            "logMatchedCount=$logMatchedCount, " +
            "logTotalCount=$logTotalCount, " +
            "wrappedRows=<redacted>)"
}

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
     * FILTER / PREV / NEXT — the free band between the
     * rows (ending y 0.586) and the footer (y 0.7656),
     * in thirds (step 210): the IM list's footer holds
     * FRIENDS / BACK with the bottom-right free and the
     * title row is free, but the band thirds keep the
     * one geometry the friends list's filter already
     * uses (y 0.625, h 0.1016, x 0.0469 / 0.3594 /
     * 0.6719, w 0.2812 — the group-members view's
     * profile / roles / eject thirds) — clear of the
     * rows above and the footer below, and the title
     * keeps its centre for its count and page. The hit
     * test does NOT cover them ([hitAt] is shared by
     * the group, offer, friend, inventory and mute-list
     * panels, whose `when` would need new arms) — the
     * activity checks these rects first, before
     * [hitAt], on the IM list only, the [friendsButton]
     * discipline.
     */
    val filterButton = PanelRect(0.0469f, 0.625f, 0.2812f, 0.1016f)
    val prevButton = PanelRect(0.3594f, 0.625f, 0.2812f, 0.1016f)
    val nextButton = PanelRect(0.6719f, 0.625f, 0.2812f, 0.1016f)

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
 * inside the IMs. A long row fits whole at a stepped-down
 * scale (step 288), clipping only at the scale-1 floor; a
 * draft longer than the composer box windows to
 * the cursor (the window follows the caret so it stays
 * visible); a long list status fits whole at a stepped-down
 * scale (step 312), clipping only at the scale-1 floor.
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
                // FILTER (M6 step 241): the thread view
                // offers the scrollback row's FILTER on
                // its own query — the chat view's
                // step-240 shape, passed straight through.
                showLogFilter = true,
                filterQuery = state.logFilterQuery,
                matchedCount = state.logMatchedCount,
                totalCount = state.logTotalCount,
                // Wrapped rows (step 260): the thread pages
                // wrapped rows, passed straight through.
                wrappedRows = state.wrappedRows,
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
    val pixels = panelPixelBuffer(width, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred — the count and page ride it (step
    // 210), matches against total while filtered.
    // The title fits whole (step 338): the
    // counts/page tail is unbounded, so a
    // large enough tail ran the bare title
    // off both panel edges at fixed title
    // type. It steps down via
    // panelTitleScale, clipping only at the
    // scale-1 floor; a short title draws
    // exactly as before.
    val listTitleText = imThreadTitle(
        state.listedCount, state.listPage, state.listPageCount,
        state.filterQuery, state.totalCount,
    )
    val fittedListTitleScale =
        panelTitleScale(listTitleText, width, height)
    drawTextCentred(
        pixels, width, height,
        listTitleText.take(
            panelTitleMaxChars(width, fittedListTitleScale),
        ),
        fittedListTitleScale,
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
        // An empty match is not an empty list (step
        // 210): "NO MATCHES" while a query stands over a
        // non-empty list, "NO IMS YET" only when the
        // list holds nobody at all.
        drawTextCentred(
            pixels, width, height,
            if (state.filterQuery.isNotBlank() && state.totalCount > 0) "NO MATCHES"
            else "NO IMS YET",
            lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        val shown = state.threads.take(IM_PANEL_VISIBLE_THREADS)
        shown.forEachIndexed { i, thread ->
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
            // A long IM thread row fits whole (step 288):
            // the list holds only 77 chars at line type at
            // the default panel, while a 20-char peer name
            // + " (3)" + ": " + a 60-char preview +
            // " (typing)" runs to 95, so the preview tail
            // and the typing mark clipped off the end.
            // The preview is the grid's own uncapped text.
            // The row steps down via centredTextScale from
            // base type 2, capped at that scale's span,
            // vertically centred in its pitch; a row of 77
            // or fewer draws exactly as before, and a
            // longer row clips only at the scale-1 floor
            // (154 held).
            val rowScale = centredTextScale(row, lw, height, 2)
            val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
            // Unread rows draw bright, read rows dim — the eye
            // finds the unread first, and a read row never
            // shouts.
            drawText(
                pixels, width, height,
                row.take(centredTitleMaxChars(lw, rowScale)),
                rowScale, lx, y,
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

    // FILTER / PREV / NEXT (step 210) — the free band's
    // thirds, between the rows and the footer, the
    // friends list's geometry. FILTER draws lit while a
    // query stands — the arms' lit shape, so the wearer
    // sees the list is narrowed before paging it; a tap
    // then clears the query. PREV / NEXT page the
    // (filtered) rows and draw dimmed past their end,
    // the friends list's idiom.
    fun drawBandButton(rect: PanelRect, label: String, lit: Boolean, dimmed: Boolean) {
        val (tx, ty, tw, th) = intArrayOf(
            (rect.x * width).toInt(),
            (rect.y * height).toInt(),
            (rect.w * width).toInt(),
            (rect.h * height).toInt(),
        )
        val hovered = !dimmed && state.hover?.let { rect.contains(it.u, it.v) } ?: false
        val fill = when {
            dimmed -> BUTTON_FILL_BUSY
            lit || hovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, tx, ty, tw, th, fill)
        if (hovered) {
            drawRectOutline(pixels, width, height, tx, ty, tw, th, pxScale(2, height), HOVER_OUTLINE)
        }
        val labelY = ty + (th - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, label, valueScale, tx + tw / 2, labelY, BUTTON_TEXT)
    }
    drawBandButton(
        ImPanelLayout.filterButton, "FILTER",
        lit = state.filterQuery.isNotBlank(), dimmed = false,
    )
    drawBandButton(ImPanelLayout.prevButton, "PREV", lit = false, dimmed = state.listPage <= 0)
    drawBandButton(
        ImPanelLayout.nextButton, "NEXT",
        lit = false, dimmed = state.listPage >= state.listPageCount - 1,
    )

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 312): the list status embeds
    // grid-supplied names (the filter status names the
    // query, FOLLOWING / NO POSITION name the peer, SAVED
    // names the export file), uncapped, while status type
    // holds only 85 chars at the default panel, so the
    // tail clipped. The line steps down via
    // centredTextScale from base type 2 over the full
    // panel width, capped at that scale's span,
    // vertically centred on the status row; a line of 85
    // or fewer draws exactly as before, and a longer line
    // clips only at the scale-1 floor (170 held), as the
    // chat status already does (step 311).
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
