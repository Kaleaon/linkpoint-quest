package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 39 — the friends list view
 * (docs/M6-FRIENDS-LIST.md).
 *
 * Pure Kotlin, no Android imports: the friends list step
 * 39 built ([VrFriends]) becomes something the wearer can
 * read and act on while in-world. The IM view (M6 step 4)
 * gains a FRIENDS button — bottom-left of BACK, badged with
 * the online count while any friend is online — that opens
 * the list; a row opens that friend's IM thread (created
 * empty when they have never messaged), so the wearer can
 * write first. The panel is the same quad swapchain, the
 * same panel geometry, the same laser + trigger-click
 * pointer as the form, the keyboard, the capture view, the
 * chat view, the IM view, the group view, the offer view,
 * the friend view and the inventory view — no native change
 * rides this step.
 *
 * The list view reuses the IM thread list's layout
 * ([ImPanelLayout]: the rows at y 48..300, BACK at y
 * 392..436) and its row shape — one list shape, drawn six
 * times now, so the views can never drift. The FRIENDS
 * button on the IM list is its own rect
 * ([ImPanelLayout.friendsButton]) — the hit test checks it
 * before the rows, in the activity, so the other panels
 * that share [ImPanelLayout.hitAt] never see it.
 *
 * The friends list is a sub-view of the IM view, not a
 * chat-view button: the chat view is full (the step-19 doc
 * says so — the next view lives inside another view), and
 * the IM view is where a friend becomes a conversation —
 * the row opens the thread, so the list lives where the
 * threads do. BACK from the list returns to the IM thread
 * list; opening a thread closes the list with it.
 *
 * Honesty rules: the list is the live friends value, read
 * each frame — a name resolving or a friend coming online
 * while the view is open re-sorts its rows at once, and a
 * row whose friend left the list (a fresh login cleared it
 * under the view) never opens a dead thread: the activity
 * falls back to the IM list, never a dead view. A friend
 * with no resolved name reads "Resident", never a UUID.
 * Online rows draw bright with "(online)", offline rows
 * dim with "(offline)" — the state is written out, not
 * left to brightness alone.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many friends one page of the list shows — online first then by name (step 208 pages past the first nine). */
const val FRIEND_LIST_PANEL_VISIBLE_ROWS: Int = 9

/**
 * The longest friends-list-filter query the keyboard
 * takes (step 208 — docs/M6-FRIENDS-FILTER.md): the
 * longest entry name, the mute-list filter's cap — a
 * query longer than any name or state word could never
 * match, so the draft is trimmed to it as it is typed.
 */
const val FRIEND_LIST_FILTER_MAX_LENGTH: Int = 63

/** A friend row's state word — the row's "(online)" / "(offline)" text and the filter's state word (step 208). */
fun friendStateLabel(online: Boolean): String = if (online) "ONLINE" else "OFFLINE"

/**
 * The friends narrowed to [query] (step 208): the list
 * can run far past one page — until this step only the
 * first nine rows showed at all, so friend ten onward
 * could not be IMed, removed or rights-edited from VR.
 * A blank query is the identity — the whole list, the
 * online-first by-name order untouched. Otherwise the
 * query is trimmed and matched case-insensitively as a
 * substring of the row's name OR its state word
 * ("online" finds every online friend whatever they are
 * called; an unresolved row matches its "Resident"
 * fallback too, the text the wearer actually sees).
 * The state word is the row's OWN word, checked alone:
 * "online" is not a substring of "offline", so the
 * query "online" (or "onl") never matches an offline
 * row, and "off" never matches an online one — a needle
 * both words share ("line") matches both, as it should,
 * being in both. Order preserved. Purely local: no
 * wire, no re-fetch, and NOT the SEARCH flow — that is
 * a people-directory search; this narrows the friends
 * already held, and a friend coming online under a
 * standing query is narrowed the same way.
 */
fun friendListFilter(rows: List<FriendRow>, query: String): List<FriendRow> {
    val needle = query.trim()
    if (needle.isEmpty()) return rows
    return rows.filter { row ->
        row.name.contains(needle, ignoreCase = true) ||
            friendStateLabel(row.online).contains(needle, ignoreCase = true)
    }
}

/** What a tap on the FILTER button means (step 208). */
sealed interface FriendListFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : FriendListFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : FriendListFilterTap
}

/**
 * One FILTER tap, gated (step 208): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole list
 * returns — the arms' toggle, so clearing never means
 * backspacing a query away. DONE on the keyboard with
 * a blank draft clears the same way
 * ([friendListFilterApply]).
 */
fun friendListFilterTap(query: String): FriendListFilterTap =
    if (query.isBlank()) FriendListFilterTap.OpenKeyboard else FriendListFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 208): the
 * draft trimmed, capped at [FRIEND_LIST_FILTER_MAX_LENGTH]
 * — a blank draft applies blank, which is the clear.
 * The applied query is what the panel carries and the
 * status names, never the raw draft's padding.
 */
fun friendListFilterApply(draft: String): String =
    draft.trim().take(FRIEND_LIST_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 208) —
 * the query and the match count against the whole
 * list, so a narrowed list never reads as the whole
 * friends list; a blank query (the clear) reads empty,
 * the arms' disarm shape. The title carries the
 * standing count pair while the query stands.
 */
fun friendListFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a (filtered) friends list runs to
 * (step 208) — nine rows a page, at least one page
 * even when the list holds nobody, the mute list's
 * shape. The list pages now, filtered or not: until
 * this step only the first nine rows showed at all.
 */
fun friendListPageCount(rows: List<FriendRow>): Int {
    val count = (rows.size + FRIEND_LIST_PANEL_VISIBLE_ROWS - 1) / FRIEND_LIST_PANEL_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The rows on one page (step 208) — the page clamped
 * into range, so a stale page (a removal that shrank
 * the list, a filter that narrowed it) never reads
 * past the end. The order is [listedFriends]' own:
 * online first, then by name.
 */
fun friendListPageRows(rows: List<FriendRow>, page: Int): List<FriendRow> {
    val count = friendListPageCount(rows)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * FRIEND_LIST_PANEL_VISIBLE_ROWS
    val to = minOf(from + FRIEND_LIST_PANEL_VISIBLE_ROWS, rows.size)
    if (from >= rows.size) return emptyList()
    return rows.subList(from, to)
}

/** One page back (step 208) — a no-op on the first page. */
fun friendListPageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/** One page forward (step 208) — a no-op on the last page. */
fun friendListPageDown(page: Int, rowCount: Int): Int {
    val count = maxOf(
        1,
        (rowCount + FRIEND_LIST_PANEL_VISIBLE_ROWS - 1) / FRIEND_LIST_PANEL_VISIBLE_ROWS,
    )
    return (page + 1).coerceAtMost(count - 1)
}

/**
 * The friends list's title (step 208): "FRIENDS", with
 * the count and the page when there is more than one,
 * so a long list never reads as one page. Filtered,
 * the count is matches against the whole list —
 * "FRIENDS (3/40)" — even at zero matches, so the
 * title never lets a narrowed list read as the whole
 * set.
 */
fun friendListTitle(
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
    return "FRIENDS$count$paging"
}

/**
 * One snapshot of the friends list view, as the panel draws
 * it. [rows] is the visible slice of the list, in view order
 * ([VrFriends.listedFriends]); [hover] is the loop thread's
 * live hover. [status] is the one-line confirmation /
 * refusal shown at the bottom. [removeArmed] says REMOVE is
 * latched (M6 step 50 — docs/M6-FRIENDS-LIST.md), and
 * [removePendingId] is the friend waiting for its confirming
 * second tap — their row reads " (REMOVE?)".
 */
data class FriendListPanelState(
    val rows: List<FriendRow> = emptyList(),
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    val removeArmed: Boolean = false,
    val removePendingId: UUID? = null,
    val rightsArmed: Boolean = false,
    val addArmed: Boolean = false,
    val searchArmed: Boolean = false,
    /**
     * The friends-list filter query standing (step 208
     * — docs/M6-FRIENDS-FILTER.md): blank is no filter
     * — the whole list, FILTER unlit. Non-blank, [rows]
     * / [listedCount] are the matches, the FILTER
     * button draws lit, the title carries matches
     * against [totalCount], and an empty match reads
     * "NO MATCHES", never "NO FRIENDS YET" — the list
     * is not empty, the query just found nothing.
     */
    val filterQuery: String = "",
    /** The matches' count (step 208) — [rows] is one page of them; the whole list's count unfiltered. */
    val listedCount: Int = rows.size,
    /** The whole friends list's count (step 208) — equal to [listedCount] unfiltered. */
    val totalCount: Int = listedCount,
    /** The page shown (step 208) — the list pages nine rows at a time, filtered or not. */
    val page: Int = 0,
    /** How many pages the (filtered) list runs to (step 208) — at least one. */
    val pageCount: Int = 1,
) {
    // M6 step 520: the generated toString
    // printed the rows whole plus the
    // status and typed filter query; rows
    // stand as a redacted count, status /
    // query as redacted presence, hover /
    // flags / counts / page stay
    // (docs/M6-BUILD-FRIENDS-SECRET-TOSTRING.md).
    override fun toString(): String =
        "FriendListPanelState(" +
            "rows=<redacted:${rows.size}>, " +
            "hover=$hover, " +
            "status=<redacted:${status.isNotBlank()}>, " +
            "statusError=$statusError, " +
            "removeArmed=$removeArmed, " +
            "removePendingId=$removePendingId, " +
            "rightsArmed=$rightsArmed, " +
            "addArmed=$addArmed, " +
            "searchArmed=$searchArmed, " +
            "filterQuery=<redacted:${filterQuery.isNotBlank()}>, " +
            "listedCount=$listedCount, " +
            "totalCount=$totalCount, page=$page, " +
            "pageCount=$pageCount)"
}

/** One hit of the friends list — a friend row (by visible index), ADD, SEARCH, FILTER, PREV, NEXT, REMOVE, RIGHTS, or BACK. */
sealed interface FriendListPanelHit {
    /** A tap on the [index]-th visible row — opens that friend's IM thread, or arms/confirms a removal. */
    data class Row(val index: Int) : FriendListPanelHit
    /** ADD — opens the VR keyboard for the name to offer friendship to (M6 step 104). */
    object Add : FriendListPanelHit
    /** SEARCH — opens the VR keyboard for the name to search the people directory for (M6 step 135). */
    object Search : FriendListPanelHit
    /** REMOVE — latches (or drops) the remove arm (M6 step 50). */
    object Remove : FriendListPanelHit
    /** RIGHTS — latches (or drops) the rights arm (M6 step 88). */
    object Rights : FriendListPanelHit
    /** BACK — returns to the IM thread list. */
    object Back : FriendListPanelHit
    /** FILTER — opens the keyboard for a name/state query, or clears the standing one (step 208). */
    object Filter : FriendListPanelHit
    /** PREV — one page back through the (filtered) rows (step 208). */
    object Prev : FriendListPanelHit
    /** NEXT — one page forward through the (filtered) rows (step 208). */
    object Next : FriendListPanelHit
}

/**
 * The friends list's hit test — the IM thread list's layout
 * ([ImPanelLayout]), shared by design: the same 1024×512
 * panel, the same nine rows at 28 px pitch, the same BACK
 * rect, so the lists can never drift. The hit type is the
 * friends list's own ([FriendListPanelHit]) so the
 * activity's `when` reads as friends, not threads.
 */
object FriendListPanelLayout {
    /**
     * ADD — top-left in the title row, the 1ST LIFE toggle's
     * geometry (M6 step 97: 192×32 px at x 48..240, y
     * 16..48): the footer is full (REMOVE / BACK / RIGHTS),
     * so the add lives where the profile's tab toggle lives
     * — beside the centred title, never over it — and the
     * hit test checks it before the rows, which start below
     * the title row. The hit test does NOT cover it through
     * [ImPanelLayout.hitAt] — the shared hit test must not
     * gain a new arm — the activity checks this rect here,
     * before delegating, on the friends list only.
     */
    val addButton = PanelRect(0.0469f, 0.0312f, 0.1875f, 0.0625f)

    /**
     * SEARCH — top-right in the title row, the membership
     * list's SEARCH geometry (M6 step 117: 192×32 px at x
     * 784..976, y 16..48): the mirror of ADD across the
     * centred title, clear of it — the title is shorter
     * here ("FRIENDS", seven letters) than the membership
     * title it already clears. The hit test checks it
     * before the rows, which start below the title row.
     * The hit test does NOT cover it through
     * [ImPanelLayout.hitAt] — the shared hit test must not
     * gain a new arm — the activity checks this rect here,
     * before delegating, on the friends list only.
     */
    val searchButton = PanelRect(0.7656f, 0.0312f, 0.1875f, 0.0625f)

    /**
     * RIGHTS — bottom-right of BACK, the form's button rect
     * (M6 step 88): the mirror of REMOVE across BACK (the
     * membership button's rect, 0.7188 — the same gap from
     * BACK as REMOVE's on the left), so the footer reads
     * REMOVE / BACK / RIGHTS. The hit test does NOT cover
     * it through [ImPanelLayout.hitAt] — the shared hit test
     * must not gain a new arm — the activity checks this
     * rect here, before delegating, on the friends list
     * only.
     */
    val rightsButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * FILTER / PREV / NEXT — the free band between the
     * rows (ending y 0.586) and the footer (y 0.7656),
     * in thirds (step 208): the title row is occupied
     * (ADD left, SEARCH right) and the footer is full
     * (REMOVE / BACK / RIGHTS), so the filter and the
     * paging ride the band the group-members view's
     * profile / roles / eject thirds already use (y
     * 0.625, h 0.1016, x 0.0469 / 0.3594 / 0.6719, w
     * 0.2812) — clear of the rows above and the footer
     * below, and the title keeps its centre for its
     * count and page. The hit test does NOT cover them
     * through [ImPanelLayout.hitAt] — the shared hit
     * test must not gain new arms — the activity checks
     * these rects here, before delegating, on the
     * friends list only.
     */
    val filterButton = PanelRect(0.0469f, 0.625f, 0.2812f, 0.1016f)
    val prevButton = PanelRect(0.3594f, 0.625f, 0.2812f, 0.1016f)
    val nextButton = PanelRect(0.6719f, 0.625f, 0.2812f, 0.1016f)

    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). REMOVE wins
     * over a row — the rects do not overlap, so the order is
     * only a guard — and BACK wins over a row the same way. A
     * non-finite UV is no hit, never a crash. REMOVE sits on
     * the IM list's FRIENDS rect ([ImPanelLayout.friendsButton],
     * bottom-left of BACK): the friends list has nothing there,
     * and the rect is the button's own — the shared `hitAt`
     * never sees it, so the other panels that share it need no
     * new arm. RIGHTS sits on the mirror rect, bottom-right
     * of BACK, by the same rule.
     */
    fun hitAt(u: Float, v: Float): FriendListPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (addButton.contains(u, v)) return FriendListPanelHit.Add
        if (searchButton.contains(u, v)) return FriendListPanelHit.Search
        if (filterButton.contains(u, v)) return FriendListPanelHit.Filter
        if (prevButton.contains(u, v)) return FriendListPanelHit.Prev
        if (nextButton.contains(u, v)) return FriendListPanelHit.Next
        if (ImPanelLayout.friendsButton.contains(u, v)) return FriendListPanelHit.Remove
        if (rightsButton.contains(u, v)) return FriendListPanelHit.Rights
        return when (val hit = ImPanelLayout.hitAt(u, v)) {
            null -> null
            ImPanelHit.Back -> FriendListPanelHit.Back
            is ImPanelHit.ThreadRow -> FriendListPanelHit.Row(hit.index)
        }
    }
}

/**
 * Renders the friends list view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard, the
 * capture view and the chat view, so the upload swizzles R↔B
 * for a BGRA runtime exactly like the copy does. [width] /
 * [height] must be positive (a programming error throws); any
 * size works — the layout is fractional, the font scales with
 * the height.
 *
 * One row per friend — the name with "(online)" / "(offline)"
 * and the rights we grant them as words ("- SEE ONLINE, SEE
 * ON MAP", "NONE" when the set grants nothing — the step-88
 * words, M6 step 103, docs/M6-FRIEND-RIGHTS-LINE.md) — online
 * rows bright, offline rows dim, so the eye finds who is
 * reachable first; or the empty hint when the wearer has no
 * friends on the list yet, so an empty list reads as empty,
 * never as a broken panel. A row longer than the list area
 * clips to its prefix; a long status fits whole at a
 * stepped-down scale (step 315), clipping only at the
 * scale-1 floor. The rights shown are the ones we
 * grant (rightsGiven) — what the friend may do with us — the
 * set they grant us stays in the editor's read-only line.
 */
fun renderFriendListPanelPixels(
    state: FriendListPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred — the count and page ride it (step
    // 208), matches against total while filtered.
    // The title fits whole (step 338): the
    // counts/page tail is unbounded, so a
    // large enough tail ran the bare title
    // off both panel edges at fixed title
    // type. It steps down via
    // panelTitleScale, clipping only at the
    // scale-1 floor; a short title draws
    // exactly as before.
    val listTitleText = friendListTitle(
        state.listedCount, state.page, state.pageCount,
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

    // ADD: teal, top-left in the title row — the 1ST LIFE
    // toggle's geometry (M6 step 97), free on this view
    // (M6 step 104). Lit while the add flow is live (the
    // name keyboard open, or a search in flight), so the
    // wearer sees the flow's state without reading the
    // status line.
    val (ax, ay, aw, ah) = intArrayOf(
        (FriendListPanelLayout.addButton.x * width).toInt(),
        (FriendListPanelLayout.addButton.y * height).toInt(),
        (FriendListPanelLayout.addButton.w * width).toInt(),
        (FriendListPanelLayout.addButton.h * height).toInt(),
    )
    val addHovered = state.hover?.let { FriendListPanelLayout.addButton.contains(it.u, it.v) } ?: false
    val addFill = if (state.addArmed || addHovered) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, ax, ay, aw, ah, addFill)
    if (addHovered) {
        drawRectOutline(pixels, width, height, ax, ay, aw, ah, pxScale(2, height), HOVER_OUTLINE)
    }
    val addY = ay + (ah - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "ADD", valueScale, ax + aw / 2, addY, BUTTON_TEXT)

    // SEARCH: teal, top-right in the title row — the
    // membership SEARCH geometry (M6 step 117), free on
    // this view (M6 step 135). Lit while the people-search
    // flow is live (the name keyboard open, or a search in
    // flight), so the wearer sees the flow's state without
    // reading the status line.
    val (sx, sy, sw, sh) = intArrayOf(
        (FriendListPanelLayout.searchButton.x * width).toInt(),
        (FriendListPanelLayout.searchButton.y * height).toInt(),
        (FriendListPanelLayout.searchButton.w * width).toInt(),
        (FriendListPanelLayout.searchButton.h * height).toInt(),
    )
    val searchHovered = state.hover?.let { FriendListPanelLayout.searchButton.contains(it.u, it.v) } ?: false
    val searchFill = if (state.searchArmed || searchHovered) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, sx, sy, sw, sh, searchFill)
    if (searchHovered) {
        drawRectOutline(pixels, width, height, sx, sy, sw, sh, pxScale(2, height), HOVER_OUTLINE)
    }
    val searchY = sy + (sh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "SEARCH", valueScale, sx + sw / 2, searchY, BUTTON_TEXT)

    // The friends: one row each, online first then by name —
    // or the empty hint when the list holds nobody yet.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.rows.isEmpty()) {
        // An empty match is not an empty list (step
        // 208): "NO MATCHES" while a query stands over a
        // non-empty list, "NO FRIENDS YET" only when the
        // list holds nobody at all.
        drawTextCentred(
            pixels, width, height,
            if (state.filterQuery.isNotBlank() && state.totalCount > 0) "NO MATCHES"
            else "NO FRIENDS YET",
            lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        val shown = state.rows.take(FRIEND_LIST_PANEL_VISIBLE_ROWS)
        shown.forEachIndexed { i, row ->
            val text = row.name + if (row.online) " (online)" else " (offline)" +
                // The rights we grant this friend, as words
                // (M6 step 103) — the row names what the
                // friend may do with us, so the wearer need
                // not open the editor to read it.
                " - " + friendRightsWords(row.rightsGiven) +
                // A pending removal's row reads " (REMOVE?)"
                // after its state (M6 step 50) — the confirm
                // is visible on the row itself, not only on
                // the status line.
                if (row.id == state.removePendingId) " (REMOVE?)" else ""
            // Online rows draw bright, offline rows dim — the
            // eye finds the reachable first, and the text names
            // the state either way, so brightness is never the
            // only signal.
            // A long row fits whole (step 279): the list
            // holds only 77 chars at line type at the
            // default panel, while the row's own tail —
            // " (offline) - SEE ONLINE, SEE ON MAP,
            // MODIFY OBJECTS (REMOVE?)" — already runs
            // to 61, so any name past 16 chars lost the
            // rights words and the pending-remove mark
            // the wearer must confirm to the prefix
            // clip. The row steps down via
            // centredTextScale from base type 2, capped
            // at that scale's span, vertically centred
            // in its pitch; a row of 77 or fewer draws
            // exactly as before, and a longer row clips
            // only at the scale-1 floor (154 held).
            val rowScale = centredTextScale(text, lw, height, 2)
            val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
            drawText(
                pixels, width, height,
                text.take(centredTitleMaxChars(lw, rowScale)),
                rowScale, lx, y,
                if (row.online) VALUE_TEXT else LABEL_TEXT,
            )
        }
    }

    // REMOVE: teal, bottom-left of BACK — the IM list's
    // FRIENDS rect, free on this view (M6 step 50). Lit
    // while the arm is latched, so the wearer sees the
    // armed state without reading the status line.
    val (rx, ry, rw, rh) = intArrayOf(
        (ImPanelLayout.friendsButton.x * width).toInt(),
        (ImPanelLayout.friendsButton.y * height).toInt(),
        (ImPanelLayout.friendsButton.w * width).toInt(),
        (ImPanelLayout.friendsButton.h * height).toInt(),
    )
    val removeHovered = state.hover?.let { ImPanelLayout.friendsButton.contains(it.u, it.v) } ?: false
    val removeFill = if (state.removeArmed || removeHovered) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, rx, ry, rw, rh, removeFill)
    if (removeHovered) {
        drawRectOutline(pixels, width, height, rx, ry, rw, rh, pxScale(2, height), HOVER_OUTLINE)
    }
    val removeY = ry + (rh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "REMOVE", valueScale, rx + rw / 2, removeY, BUTTON_TEXT)

    // RIGHTS: teal, bottom-right of BACK — the mirror rect,
    // free on this view (M6 step 88). Lit while the arm is
    // latched, so the wearer sees the armed state without
    // reading the status line.
    val (gx, gy, gw, gh) = intArrayOf(
        (FriendListPanelLayout.rightsButton.x * width).toInt(),
        (FriendListPanelLayout.rightsButton.y * height).toInt(),
        (FriendListPanelLayout.rightsButton.w * width).toInt(),
        (FriendListPanelLayout.rightsButton.h * height).toInt(),
    )
    val rightsHovered = state.hover?.let { FriendListPanelLayout.rightsButton.contains(it.u, it.v) } ?: false
    val rightsFill = if (state.rightsArmed || rightsHovered) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, gx, gy, gw, gh, rightsFill)
    if (rightsHovered) {
        drawRectOutline(pixels, width, height, gx, gy, gw, gh, pxScale(2, height), HOVER_OUTLINE)
    }
    val rightsY = gy + (gh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "RIGHTS", valueScale, gx + gw / 2, rightsY, BUTTON_TEXT)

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

    // FILTER / PREV / NEXT (step 208) — the free band's
    // thirds, between the rows and the footer. FILTER
    // draws lit while a query stands — the arms' lit
    // shape, so the wearer sees the list is narrowed
    // before paging it; a tap then clears the query.
    // PREV / NEXT page the (filtered) rows and draw
    // dimmed past their end, the mute list's idiom.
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
        FriendListPanelLayout.filterButton, "FILTER",
        lit = state.filterQuery.isNotBlank(), dimmed = false,
    )
    drawBandButton(FriendListPanelLayout.prevButton, "PREV", lit = false, dimmed = state.page <= 0)
    drawBandButton(
        FriendListPanelLayout.nextButton, "NEXT",
        lit = false, dimmed = state.page >= state.pageCount - 1,
    )

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 315): the status embeds
    // grid-supplied names (REMOVED and
    // TAP AGAIN TO REMOVE name the friend), uncapped,
    // while status type holds only 85 chars at the
    // default panel, so the tail clipped. The line steps
    // down via centredTextScale from base type 2 over
    // the full panel width, capped at that scale's span,
    // vertically centred on the status row; a line of 85
    // or fewer draws exactly as before, and a longer
    // line clips only at the scale-1 floor (170 held),
    // as the teleport status already does (step 314).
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
