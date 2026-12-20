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
 * Step 248 (docs/M6-INVITE-MESSAGE-FILTER.md): the
 * detail's MESSAGE used to clip to one line with no
 * marker — the rest unreachable. It now wraps whole
 * under its label, pages four lines at a time and
 * filters by its displayed wrapped lines, over the
 * shared invite-message model the group-invite
 * detail shares.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many friend requests the list shows — the newest ones, latest first. */
const val FRIEND_PANEL_VISIBLE_FRIENDS: Int = 9

/**
 * The longest friend-request-filter query the keyboard
 * takes (step 213 — docs/M6-FRIEND-FILTER.md): the
 * longest entry name, the offer-list filter's cap.
 */
const val FRIEND_REQUEST_FILTER_MAX_LENGTH: Int = 63

/**
 * The friend requests narrowed to [query] (step 213):
 * the log caps at twenty ([FRIEND_MAX_ENTRIES]) but
 * until this step only the first nine showed at all,
 * so request ten onward could not be opened from VR.
 * A blank query is the identity — the whole list,
 * [listedFriends]' order untouched. Otherwise the
 * query is trimmed and matched case-insensitively as
 * a substring of the sender's display name
 * ([FriendshipOfferEntry.fromName]) OR the request
 * message ([FriendshipOfferEntry.text], blank when
 * the grid sent none — a blank message matches no
 * non-blank query) OR the answer-state word
 * (PENDING / ACCEPTED / DECLINED, the detail's STATUS
 * word). Each haystack is checked alone, never
 * concatenated, so a query cannot match across a
 * boundary. The state words are safe as substrings —
 * none of PENDING / ACCEPTED / DECLINED sits inside
 * another, unlike the IM/group lists' read/unread
 * pair (steps 210/211). Order preserved. Purely
 * local: no wire, no re-fetch, and a request arriving
 * under a standing query is narrowed the same way.
 */
fun friendFilter(friends: List<FriendshipOfferEntry>, query: String): List<FriendshipOfferEntry> {
    val needle = query.trim()
    if (needle.isEmpty()) return friends
    return friends.filter { friend ->
        friend.fromName.contains(needle, ignoreCase = true) ||
            friend.text.contains(needle, ignoreCase = true) ||
            friend.answer.name.contains(needle, ignoreCase = true)
    }
}

/** What a tap on the FILTER button means (step 213). */
sealed interface FriendFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : FriendFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : FriendFilterTap
}

/**
 * One FILTER tap, gated (step 213): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole list
 * returns — the arms' toggle, so clearing never means
 * backspacing a query away. DONE on the keyboard with
 * a blank draft clears the same way
 * ([friendFilterApply]).
 */
fun friendFilterTap(query: String): FriendFilterTap =
    if (query.isBlank()) FriendFilterTap.OpenKeyboard else FriendFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 213): the
 * draft trimmed, capped at
 * [FRIEND_REQUEST_FILTER_MAX_LENGTH] — a blank draft
 * applies blank, which is the clear.
 */
fun friendFilterApply(draft: String): String =
    draft.trim().take(FRIEND_REQUEST_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 213) —
 * the query and the match count against the whole
 * list; a blank query (the clear) reads empty.
 */
fun friendFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a (filtered) friend-request list
 * runs to (step 213) — nine rows a page, at least
 * one page even when the list holds nobody, the
 * offer list's shape.
 */
fun friendPageCount(friends: List<FriendshipOfferEntry>): Int {
    val count = (friends.size + FRIEND_PANEL_VISIBLE_FRIENDS - 1) / FRIEND_PANEL_VISIBLE_FRIENDS
    return maxOf(count, 1)
}

/**
 * The requests on one page (step 213) — the page
 * clamped into range, so a stale page (a filter that
 * narrowed the list, an answer that dropped a row
 * out of a "pending" match) never reads past the end.
 */
fun friendPageRows(friends: List<FriendshipOfferEntry>, page: Int): List<FriendshipOfferEntry> {
    val count = friendPageCount(friends)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * FRIEND_PANEL_VISIBLE_FRIENDS
    val to = minOf(from + FRIEND_PANEL_VISIBLE_FRIENDS, friends.size)
    if (from >= friends.size) return emptyList()
    return friends.subList(from, to)
}

/** One page back (step 213) — a no-op on the first page. */
fun friendPageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/** One page forward (step 213) — a no-op on the last page. */
fun friendPageDown(page: Int, friendCount: Int): Int {
    val count = maxOf(
        1,
        (friendCount + FRIEND_PANEL_VISIBLE_FRIENDS - 1) / FRIEND_PANEL_VISIBLE_FRIENDS,
    )
    return (page + 1).coerceAtMost(count - 1)
}

/**
 * The friend-request list's title (step 213):
 * "FRIENDS", with the count and the page when there
 * is more than one. Filtered, the count is matches
 * against the whole list — "FRIENDS (3/20)" — even
 * at zero matches.
 */
fun friendTitle(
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


/** How many wrapped message lines one detail page shows (step 248): the details used to clip the message to one line with no marker and the rest was unreachable; now it pages whole, four lines a page, and filters. */
const val INVITE_MESSAGE_MAX_LINES: Int = 4

/**
 * The message wrapped for an invitation detail,
 * whole (step 248 —
 * docs/M6-INVITE-MESSAGE-FILTER.md):
 * word-wrapped ([wrapDialogMessage]), no cap —
 * the panel pages it [INVITE_MESSAGE_MAX_LINES]
 * lines at a time under its label, so a message
 * past one displayed line (the wire text rides
 * the IM `str2`; the shell's own typed cap is
 * 254) is readable to its end. A blank message
 * wraps to nothing — the panel draws
 * "MESSAGE: —" for it, unfiltered. Shared by
 * the friend-request detail and the group-invite
 * detail, whose messages are the same shape.
 */
fun inviteMessageLines(text: String, maxChars: Int): List<String> =
    if (text.isBlank()) emptyList()
    else wrapDialogMessage(text, maxChars)

/**
 * How many characters one message line holds at
 * this panel size (step 248) — the one definition
 * the renderers draw with and the activity clamps /
 * counts with. The friend and invite detail areas
 * are the same rect, so one width serves both.
 */
fun inviteMessageMaxChars(width: Int, height: Int): Int {
    val lineScale = pxScale(2, height)
    val lw = (FriendDetailLayout.detailArea.w * width).toInt()
    return maxOf(1, lw / (6 * lineScale))
}

/** The longest invite-message-filter query the keyboard takes (step 248): the readers' cap. */
const val INVITE_MESSAGE_FILTER_MAX_LENGTH: Int = 63

/**
 * The wrapped message lines narrowed to [query]
 * (step 248): the teleport-message filter (step
 * 247) over an invitation message. A blank query
 * is the identity — every wrapped line, order
 * untouched. Otherwise the query is trimmed and
 * matched case-insensitively as a substring of
 * each displayed wrapped line alone, never
 * concatenated, so a phrase split across a wrap
 * boundary does not match. The FROM / GROUP /
 * FEE / STATUS / RIGHTS rows are not message
 * lines, never haystacks; the sender, group and
 * session ids never are either; the wrap never
 * changes under a query. Purely local: no wire,
 * no re-fetch.
 */
fun inviteMessageFilter(lines: List<String>, query: String): List<String> {
    val needle = query.trim()
    if (needle.isEmpty()) return lines
    return lines.filter { it.contains(needle, ignoreCase = true) }
}

/** What a tap on a detail's message FILTER button means (step 248). */
sealed interface InviteMessageFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : InviteMessageFilterTap
    /** A query stands — the tap clears it, the readers' toggle shape. */
    object Clear : InviteMessageFilterTap
}

/** One FILTER tap, gated (step 248) — blank DONE clears the same way ([inviteMessageFilterApply]). */
fun inviteMessageFilterTap(query: String): InviteMessageFilterTap =
    if (query.isBlank()) InviteMessageFilterTap.OpenKeyboard
    else InviteMessageFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 248):
 * the draft trimmed, capped at
 * [INVITE_MESSAGE_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun inviteMessageFilterApply(draft: String): String =
    draft.trim().take(INVITE_MESSAGE_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 248) — the query and the match count against
 * the whole wrapped message; a blank query reads
 * empty.
 */
fun inviteMessageFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a wrapped message runs to, at
 * [INVITE_MESSAGE_MAX_LINES] lines a page — at
 * least one, so a short message is one page.
 */
fun inviteMessagePageCount(lines: List<String>): Int =
    maxOf(1, (lines.size + INVITE_MESSAGE_MAX_LINES - 1) / INVITE_MESSAGE_MAX_LINES)

/** The message lines one page shows — clamped to the first / last page. */
fun inviteMessagePageLines(lines: List<String>, page: Int): List<String> {
    val pages = inviteMessagePageCount(lines)
    val p = page.coerceIn(0, pages - 1)
    return lines.drop(p * INVITE_MESSAGE_MAX_LINES).take(INVITE_MESSAGE_MAX_LINES)
}

/**
 * The MESSAGE label (step 248): "MESSAGE:" with
 * the match counts "(m/t)" first while a query
 * stands, then the message page "(p/n)" when the
 * text pages — the readers' title shape, on the
 * label row left of the FILTER button. A blank
 * message unfiltered is the renderer's dash,
 * never this label's.
 */
fun inviteMessageLabel(
    query: String,
    matched: Int,
    total: Int,
    page: Int,
    pageCount: Int,
): String {
    val pages = maxOf(1, pageCount)
    val counts = if (query.isNotBlank()) " ($matched/$total)" else ""
    val paging = if (pages > 1) " (${page.coerceIn(0, pages - 1) + 1}/$pages)" else ""
    return "MESSAGE:$counts$paging"
}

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
    /**
     * The friend-request filter query standing (step
     * 213 — docs/M6-FRIEND-FILTER.md): blank is no
     * filter. Non-blank, [friends] / [listedCount] are
     * the matches, FILTER draws lit, the title carries
     * matches against [totalCount], and an empty match
     * reads "NO MATCHES", never "NO FRIEND REQUESTS
     * YET". List-only: the detail never passes it.
     */
    val filterQuery: String = "",
    /** The matches' count (step 213) — [friends] is one page of them. */
    val listedCount: Int = friends.size,
    /** The whole list's count (step 213) — SAVE dims on this, never on the page. */
    val totalCount: Int = listedCount,
    /** The list page shown (step 213). */
    val listPage: Int = 0,
    /** How many pages the (filtered) list runs to (step 213) — at least one. */
    val listPageCount: Int = 1,
    /**
     * The message filter query standing (step 248
     * — docs/M6-INVITE-MESSAGE-FILTER.md): blank is
     * no filter. One query for the open request's
     * message — the activity clears it when the
     * detail closes or the request changes, so it
     * never narrows another request's text.
     * Detail-only: the list never passes it, and it
     * is not the list's [filterQuery] (step 213).
     */
    val messageFilterQuery: String = "",
    /** The message page standing (step 248) — clamped in the renderer and written back by the activity. */
    val messagePage: Int = 0,
) {
    // The status can embed the armed request message and
    // the filter queries are typed text: none of them ride
    // a toString (M6 step 504). The nested entries stand
    // redacted through their own override.
    override fun toString(): String =
        "FriendPanelState(mode=$mode, " +
            "friends=<redacted:${friends.size}>, " +
            "friend=$friend, hover=$hover, " +
            "status=<redacted>, " +
            "statusError=$statusError, " +
            "filterQuery=<redacted>, " +
            "listedCount=$listedCount, " +
            "totalCount=$totalCount, " +
            "listPage=$listPage, " +
            "listPageCount=$listPageCount, " +
            "messageFilterQuery=<redacted>, " +
            "messagePage=$messagePage)"
}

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
     * FILTER / PREV / NEXT — the free band between the
     * rows (ending y 0.586) and the footer (y 0.7656),
     * in thirds (step 213): the offer list's geometry
     * (y 0.625, h 0.1016, x 0.0469 / 0.3594 / 0.6719, w
     * 0.2812), clear of the rows above and of SAVE /
     * BACK below. The hit test does NOT cover them
     * ([hitAt] rides the shared [ImPanelLayout.hitAt])
     * — the activity checks these rects first, before
     * [hitAt], on the friend-request list only, the
     * saveButton discipline.
     */
    val filterButton = PanelRect(0.0469f, 0.625f, 0.2812f, 0.1016f)
    val prevButton = PanelRect(0.3594f, 0.625f, 0.2812f, 0.1016f)
    val nextButton = PanelRect(0.6719f, 0.625f, 0.2812f, 0.1016f)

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

/** One hit of the friend detail — ACCEPT, DECLINE, BACK, FILTER, PREV or NEXT. */
sealed interface FriendDetailHit {
    /** ACCEPT — answers the open request yes (inert once answered). */
    object Accept : FriendDetailHit
    /** DECLINE — answers the open request no (inert once answered). */
    object Decline : FriendDetailHit
    /** BACK — returns to the friend list. */
    object Back : FriendDetailHit

    /**
     * FILTER — opens the keyboard for a message
     * query, or clears the standing one (step
     * 248): the teleport detail's FILTER (step
     * 247) on the MESSAGE label band, narrowing
     * the open request's wrapped message lines.
     * It draws only while a request stands, and
     * the hit lands only then too.
     */
    object Filter : FriendDetailHit

    /** PREV — one message page back (a no-op on the first page, step 248). */
    object Prev : FriendDetailHit

    /** NEXT — one message page forward (a no-op on the last page, step 248). */
    object Next : FriendDetailHit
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
     * FILTER / PREV / NEXT — the message paging
     * band (step 248 — docs/M6-INVITE-MESSAGE-
     * FILTER.md): every lower band is spoken for
     * (ACCEPT / DECLINE, BACK, the status line),
     * so the three ride the MESSAGE label band
     * itself — y 76..104 at the default panel
     * size, the label row between FROM (ending
     * y 76) and the message lines (starting
     * y 104), 28 px tall, the row's own pitch.
     * FILTER x 404..524, PREV x 548..668, NEXT
     * x 692..812 — the teleport label band's x
     * geometry (step 247), and the label with its
     * counts keeps x 48..380 left of FILTER. They
     * draw only while a request stands; FILTER
     * lit while a query stands, PREV / NEXT
     * dimmed past either end.
     */
    val messageFilterButton = PanelRect(0.3945f, 0.1484f, 0.1172f, 0.0547f)
    /** PREV — one message page back (step 248), the label band's middle button. */
    val messagePrevButton = PanelRect(0.5352f, 0.1484f, 0.1172f, 0.0547f)
    /** NEXT — one message page forward (step 248), the label band's right button. */
    val messageNextButton = PanelRect(0.6758f, 0.1484f, 0.1172f, 0.0547f)

    /**
     * The detail hit at a click's UV, or null when the click
     * lands on no hit (title, details, gaps, status line).
     * BACK wins over an answer — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit,
     * never a crash.
     */
    fun hitAt(u: Float, v: Float, messageFilterVisible: Boolean = false): FriendDetailHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return FriendDetailHit.Back
        // FILTER / PREV / NEXT (step 248): the label
        // band's buttons, live exactly while a
        // request stands — the rects touch no other
        // hit (the FROM row ends where they begin,
        // the message lines start where they end),
        // so the order is only a guard.
        if (messageFilterVisible && messageFilterButton.contains(u, v)) return FriendDetailHit.Filter
        if (messageFilterVisible && messagePrevButton.contains(u, v)) return FriendDetailHit.Prev
        if (messageFilterVisible && messageNextButton.contains(u, v)) return FriendDetailHit.Next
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
 * panel. FRIEND: the request's details — FROM, MESSAGE
 * (wrapped whole, paged four lines at a time and
 * filtered, step 248; "—" when the grid sent none), STATUS
 * (PENDING / ACCEPTED / DECLINED), and RIGHTS (the right
 * accepting grants — SEE ONLINE both ways, step 105) — with
 * ACCEPT and DECLINE side by side and BACK under them; the
 * answer buttons draw teal while the request is unanswered and
 * dimmed once it is answered, so an answered request never
 * reads as answerable. A long row fits whole at a stepped-down
 * scale (step 287), as does the detail's FROM line
 * (step 307), clipping only at the scale-1 floor; a long
 * status fits whole at a stepped-down scale (step 313),
 * clipping only at the scale-1 floor.
 */
fun renderFriendPanelPixels(
    state: FriendPanelState,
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

    if (state.mode == FriendPanelMode.FRIEND) {
        val friend = state.friend
        // Title, centred.
        drawTextCentred(
            pixels, width, height, "FRIEND REQUEST", titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )
        if (friend != null) {
            // The details: FROM, the MESSAGE label,
            // four wrapped message lines, STATUS and
            // RIGHTS on their stable rows — eight
            // lines in the log's area. The message is
            // the grid's own text, wrapped whole and
            // paged four lines at a time under its
            // label, filtered by the standing query
            // (step 248 — docs/M6-INVITE-MESSAGE-
            // FILTER.md; the view used to clip it to
            // one line with no marker and the rest
            // was unreachable). A blank message reads
            // "—" on the label row unfiltered and
            // draws no lines below it; under a query
            // it reads NO MATCHES like any message
            // with no matching line. The label carries
            // the match counts "(m/t)" while a query
            // stands and the page "(p/n)" while the
            // text pages, fitted to the label space (step 335)
            // left of FILTER so counts never run
            // under the button. The RIGHTS line names
            // the right accepting grants (SEE ONLINE
            // both ways, step 105) — the offer itself
            // carries no rights on the wire, so the
            // line is the UI naming the grid's
            // creation rule.
            val (lx, ly) = intArrayOf(
                (FriendDetailLayout.detailArea.x * width).toInt(),
                (FriendDetailLayout.detailArea.y * height).toInt(),
            )
            val linePitch = pxScale(14, height) * 2
            val maxChars = inviteMessageMaxChars(width, height)
            val messageWrapped = inviteMessageLines(friend.text, maxChars)
            val messageMatched = inviteMessageFilter(
                messageWrapped, state.messageFilterQuery,
            )
            val messagePages = inviteMessagePageCount(messageMatched)
            val messageLabel = inviteMessageLabel(
                state.messageFilterQuery,
                messageMatched.size, messageWrapped.size,
                state.messagePage, messagePages,
            )
            val messageLabelSpanPx =
                (FriendDetailLayout.messageFilterButton.x * width).toInt() - lx
            val messageLines = when {
                friend.text.isBlank() &&
                    state.messageFilterQuery.isBlank() -> emptyList()
                state.messageFilterQuery.isNotBlank() &&
                    messageMatched.isEmpty() -> listOf("NO MATCHES")
                else -> inviteMessagePageLines(messageMatched, state.messagePage)
            }
            val lines = listOf(
                "FROM: ${friend.fromName}",
                (if (friend.text.isBlank() &&
                    state.messageFilterQuery.isBlank()
                ) {
                    "$messageLabel —"
                } else {
                    messageLabel
                }),
            ) + messageLines.map { it.take(maxChars) } +
                List(INVITE_MESSAGE_MAX_LINES - messageLines.size) { "" } +
                listOf(
                    "STATUS: ${friend.answer}".take(maxChars),
                    friendOfferRightsLine().take(maxChars),
                )
            val detailWidth = (FriendDetailLayout.detailArea.w * width).toInt()
            lines.forEachIndexed { i, line ->
                if (line.isEmpty()) return@forEachIndexed
                // FROM fits whole (step 307): the detail
                // area holds only 77 chars at line type
                // at the default panel, while the sender
                // name is grid-supplied and uncapped, so
                // its tail clipped on the very detail
                // the wearer opened to read it. That line
                // steps down via centredTextScale from
                // base type 2, capped at that scale's
                // span, vertically centred in the pitch;
                // a line of 77 or fewer draws exactly as
                // before, and a longer line clips only
                // at the scale-1 floor (154 held). The
                // MESSAGE lines, STATUS and RIGHTS keep
                // line type — the message
                // wraps whole.
                // The count label fits whole too (step
                // 335): the space left of FILTER holds
                // only 29 chars at line type at the
                // default panel, while the counts and
                // page on its tail run past that on a
                // long filtered text, so the page tail
                // clipped. It steps down over that span
                // the same way, whole to the 59-char
                // scale-1 floor; 29 or fewer draws
                // exactly as before.
                val scale = when {
                    i == 0 ->
                        centredTextScale(line, detailWidth, height, 2)
                    i == 1 ->
                        centredTextScale(line, messageLabelSpanPx, height, 2)
                    else -> lineScale
                }
                val shown = when {
                    i == 0 ->
                        line.take(centredTitleMaxChars(detailWidth, scale))
                    i == 1 -> line.take(
                        centredTitleMaxChars(messageLabelSpanPx, scale),
                    )
                    else -> line
                }
                val y = ly + i * linePitch + (linePitch - 7 * scale) / 2
                drawText(
                    pixels, width, height, shown,
                    scale, lx, y, VALUE_TEXT,
                )
            }
            // FILTER / PREV / NEXT — the label
            // band's buttons (step 248), drawn while
            // a request stands: FILTER lit while a
            // query stands, PREV / NEXT dimmed past
            // either end of the matched pages, the
            // list footer's idiom.
            fun drawMessageButton(rect: PanelRect, label: String, lit: Boolean, dimmed: Boolean) {
                val (gx, gy, gw, gh) = intArrayOf(
                    (rect.x * width).toInt(), (rect.y * height).toInt(),
                    (rect.w * width).toInt(), (rect.h * height).toInt(),
                )
                val hovered = !dimmed &&
                    (state.hover?.let { rect.contains(it.u, it.v) } ?: false)
                val fill = when {
                    dimmed -> BUTTON_FILL_BUSY
                    lit || hovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                }
                fillRect(pixels, width, height, gx, gy, gw, gh, fill)
                if (hovered) {
                    drawRectOutline(pixels, width, height, gx, gy, gw, gh, pxScale(2, height), HOVER_OUTLINE)
                }
                val labelY = gy + (gh - 7 * valueScale) / 2
                drawTextCentred(pixels, width, height, label, valueScale, gx + gw / 2, labelY, BUTTON_TEXT)
            }
            val clampedMessagePage = state.messagePage.coerceIn(0, messagePages - 1)
            drawMessageButton(
                FriendDetailLayout.messageFilterButton, "FILTER",
                lit = state.messageFilterQuery.isNotBlank(), dimmed = false,
            )
            drawMessageButton(
                FriendDetailLayout.messagePrevButton, "PREV",
                lit = false, dimmed = clampedMessagePage <= 0,
            )
            drawMessageButton(
                FriendDetailLayout.messageNextButton, "NEXT",
                lit = false, dimmed = clampedMessagePage >= messagePages - 1,
            )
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
        // Title, centred — count and page ride it
        // (step 213), matches against total filtered.
        drawTextCentred(
            pixels, width, height,
            friendTitle(
                state.listedCount, state.listPage, state.listPageCount,
                state.filterQuery, state.totalCount,
            ),
            titleScale,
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
                pixels, width, height,
                if (state.filterQuery.isNotBlank() && state.totalCount > 0) "NO MATCHES"
                else "NO FRIEND REQUESTS YET",
                lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else {
            val shown = state.friends.take(FRIEND_PANEL_VISIBLE_FRIENDS)
            shown.forEachIndexed { i, friend ->
                val row = buildString {
                    append(friend.describe())
                    when (friend.answer) {
                        FriendAnswerState.ACCEPTED -> append(" (ACCEPTED)")
                        FriendAnswerState.DECLINED -> append(" (DECLINED)")
                        FriendAnswerState.PENDING -> {}
                    }
                }
                // A long friend-request row fits whole
                // (step 287): the list holds only 77 chars
                // at line type at the default panel, while
                // a 20-char sender + ": " + a 50-char
                // message + " (ACCEPTED)" runs to 83, so
                // the message tail and the ACCEPTED /
                // DECLINED mark clipped off the end. The
                // message is the grid's own uncapped text.
                // The row steps down via centredTextScale
                // from base type 2, capped at that scale's
                // span, vertically centred in its pitch; a
                // row of 77 or fewer draws exactly as
                // before, and a longer row clips only at
                // the scale-1 floor (154 held).
                val rowScale = centredTextScale(row, lw, height, 2)
                val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
                // Unanswered rows draw bright, answered rows dim
                // — the eye finds the unanswered first, and an
                // answered row never shouts.
                drawText(
                    pixels, width, height,
                    row.take(centredTitleMaxChars(lw, rowScale)),
                    rowScale, lx, y,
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
            // Whole log's count (step 213), never the page.
            state.totalCount == 0 -> BUTTON_FILL_BUSY
            saveHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, sx, sy, sw, sh, saveFill)
        if (saveHovered) {
            drawRectOutline(pixels, width, height, sx, sy, sw, sh, pxScale(2, height), HOVER_OUTLINE)
        }
        val saveY = sy + (sh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "SAVE", valueScale, sx + sw / 2, saveY, BUTTON_TEXT)

        // FILTER / PREV / NEXT (step 213) — the free
        // band's thirds, the offer list's geometry.
        // FILTER lit while a query stands; PREV / NEXT
        // dimmed past their end.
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
            FriendPanelLayout.filterButton, "FILTER",
            lit = state.filterQuery.isNotBlank(), dimmed = false,
        )
        drawBandButton(FriendPanelLayout.prevButton, "PREV", lit = false, dimmed = state.listPage <= 0)
        drawBandButton(
            FriendPanelLayout.nextButton, "NEXT",
            lit = false, dimmed = state.listPage >= state.listPageCount - 1,
        )
    }

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 313): the status embeds
    // grid-supplied names (the filter status names the
    // query, SAVED names the export file), uncapped,
    // while status type holds only 85 chars at the
    // default panel, so the tail clipped. The line steps
    // down via centredTextScale from base type 2 over
    // the full panel width, capped at that scale's span,
    // vertically centred on the status row; a line of 85
    // or fewer draws exactly as before, and a longer
    // line clips only at the scale-1 floor (170 held),
    // as the list status already does (step 312).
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
