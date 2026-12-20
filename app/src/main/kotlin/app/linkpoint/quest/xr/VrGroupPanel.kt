package app.linkpoint.quest.xr


/**
 * M6 parity, step 6 — the group session view + reply composer
 * (docs/M6-CHAT.md, step 6).
 *
 * Pure Kotlin, no Android imports: the group log step 5 built
 * ([VrGroupLog]) becomes something the wearer can read and
 * reply to while in-world. The chat view (step 2) gains a
 * GROUPS button that opens the session list; a row opens that
 * group's session — the same log + composer + SEND shape as
 * the chat view, with BACK instead of DONE — and the composer
 * opens the VR keyboard on the group draft
 * ([LoginFormField.GROUP]). The panel is the same quad
 * swapchain, the same panel geometry, the same laser +
 * trigger-click pointer as the form, the keyboard, the capture
 * view, the chat view and the IM view — no native change rides
 * this step.
 *
 * The session view reuses the chat view's layout and
 * rasterizer ([ChatPanelLayout] + [renderChatPanelPixels]
 * with the group's display name as the title and BACK for
 * DONE) — one log + composer shape, drawn three times now, so
 * the views can never drift. The list view reuses the IM
 * thread list's layout ([ImPanelLayout]: the session rows at
 * y 48..300, BACK at y 392..436) and its row shape — one list
 * shape, drawn twice.
 *
 * Read state: opening a session marks it read — the wearer is
 * looking at it — and lines arriving while it is open are
 * marked read at once, like the chat panel (step 2) and the IM
 * thread (step 4). Opening the list marks nothing read: the
 * wearer has not read any session yet. The flat status line
 * keeps naming the latest group line + the total unread count;
 * the count clears session by session as the wearer opens
 * them. The chat view's GROUPS badge is the same count, so the
 * wearer sees it before opening the panel.
 *
 * The group-name resolution rides with this step: the region
 * connect's onAgentGroupData listener (docs/M6-CHAT.md) names
 * the sessions from the wearer's group list
 * (AgentGroupDataUpdate) — [VrGroupLog.applyGroupData] — so a
 * session shows its real name once the grid has given it, and
 * "Group chat" only while unnamed.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many sessions the list shows — the newest ones, latest first. */
const val GROUP_PANEL_VISIBLE_SESSIONS: Int = 9

/** How many lines the session view shows — the newest ones, oldest first. */
const val GROUP_PANEL_VISIBLE_LINES: Int = 9

/**
 * The longest group-list-filter query the keyboard takes
 * (step 211 — docs/M6-GROUP-FILTER.md): the longest entry
 * name, the IM-list filter's cap — a query longer than
 * any group name could still match a long preview, but
 * the cap keeps the draft one name long like every other
 * filter, so it is trimmed to it as it is typed.
 */
const val GROUP_LIST_FILTER_MAX_LENGTH: Int = 63

/**
 * The sessions narrowed to [query] (step 211): the list
 * can run far past one page — until this step only the
 * first nine sessions showed at all, so session ten
 * onward could not be opened from VR. A blank query is
 * the identity — the whole list, [listedSessions]' order
 * untouched. Otherwise the query is trimmed and matched
 * case-insensitively as a substring of the group's
 * display name OR the latest line's text (the row's
 * preview — find a conversation by what was last said
 * in it, ours or theirs; an empty session matches its
 * name alone, and an unnamed session matches the
 * "Group chat" label the row actually shows). The
 * unread state is deliberately NOT a filter word, the
 * IM list's rule (step 210): "read" is a substring of
 * "unread", so any substring rule over those two words
 * matches read rows for an "unread" query or the
 * reverse — the name/preview pair has no such
 * collision, and the unread count already draws bright
 * on the row. Order preserved. Purely local: no wire,
 * no re-fetch, and a line arriving under a standing
 * query is narrowed the same way.
 */
fun groupSessionFilter(sessions: List<GroupSession>, query: String): List<GroupSession> {
    val needle = query.trim()
    if (needle.isEmpty()) return sessions
    return sessions.filter { session ->
        session.displayName().contains(needle, ignoreCase = true) ||
            (session.lastLine?.text?.contains(needle, ignoreCase = true) ?: false)
    }
}

/** What a tap on the FILTER button means (step 211). */
sealed interface GroupSessionFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : GroupSessionFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : GroupSessionFilterTap
}

/**
 * One FILTER tap, gated (step 211): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole list
 * returns — the arms' toggle, so clearing never means
 * backspacing a query away. DONE on the keyboard with
 * a blank draft clears the same way
 * ([groupSessionFilterApply]).
 */
fun groupSessionFilterTap(query: String): GroupSessionFilterTap =
    if (query.isBlank()) GroupSessionFilterTap.OpenKeyboard else GroupSessionFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 211): the
 * draft trimmed, capped at [GROUP_LIST_FILTER_MAX_LENGTH]
 * — a blank draft applies blank, which is the clear.
 * The applied query is what the panel carries and the
 * status names, never the raw draft's padding.
 */
fun groupSessionFilterApply(draft: String): String =
    draft.trim().take(GROUP_LIST_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 211) —
 * the query and the match count against the whole
 * list, so a narrowed list never reads as the whole
 * session list; a blank query (the clear) reads empty,
 * the arms' disarm shape. The title carries the
 * standing count pair while the query stands.
 */
fun groupSessionFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a (filtered) session list runs to
 * (step 211) — nine rows a page, at least one page
 * even when the list holds nobody, the IM list's
 * shape. The list pages now, filtered or not: until
 * this step only the first nine sessions showed at all.
 */
fun groupSessionPageCount(sessions: List<GroupSession>): Int {
    val count = (sessions.size + GROUP_PANEL_VISIBLE_SESSIONS - 1) / GROUP_PANEL_VISIBLE_SESSIONS
    return maxOf(count, 1)
}

/**
 * The sessions on one page (step 211) — the page
 * clamped into range, so a stale page (a filter that
 * narrowed the list) never reads past the end. The
 * order is [listedSessions]' own: latest first, then
 * newest-created first.
 */
fun groupSessionPageRows(sessions: List<GroupSession>, page: Int): List<GroupSession> {
    val count = groupSessionPageCount(sessions)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * GROUP_PANEL_VISIBLE_SESSIONS
    val to = minOf(from + GROUP_PANEL_VISIBLE_SESSIONS, sessions.size)
    if (from >= sessions.size) return emptyList()
    return sessions.subList(from, to)
}

/** One page back (step 211) — a no-op on the first page. */
fun groupSessionPageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/** One page forward (step 211) — a no-op on the last page. */
fun groupSessionPageDown(page: Int, sessionCount: Int): Int {
    val count = maxOf(
        1,
        (sessionCount + GROUP_PANEL_VISIBLE_SESSIONS - 1) / GROUP_PANEL_VISIBLE_SESSIONS,
    )
    return (page + 1).coerceAtMost(count - 1)
}

/**
 * The session list's title (step 211): "GROUPS", with
 * the count and the page when there is more than one,
 * so a long list never reads as one page. Filtered,
 * the count is matches against the whole list —
 * "GROUPS (3/40)" — even at zero matches, so the title
 * never lets a narrowed list read as the whole set.
 */
fun groupSessionTitle(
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
    return "GROUPS$count$paging"
}

/** Which group view the panel shows — the session list, or one session. */
enum class GroupPanelMode {
    LIST,
    SESSION,
}

/**
 * One snapshot of the group view, as the panel draws it.
 * [mode] picks the view: LIST draws [sessions] (the visible
 * slice of the log, latest first — [VrGroupLog
 * .listedSessions]); SESSION draws [lines] (the visible slice
 * of the open session — [GroupSession.panelLines]) under the
 * group's display name, with the reply composer. [draft] is
 * the unsent reply text and [cursor] its caret (0 is before
 * the first character, [draft].length is after the last; out of
 * range clamps in the rasterizer). [hover] is the loop
 * thread's live hover. [status] is the one-line confirmation /
 * refusal shown at the bottom.
 */
data class GroupPanelState(
    val mode: GroupPanelMode,
    val sessions: List<GroupSession> = emptyList(),
    val groupName: String = "",
    val lines: List<GroupLine> = emptyList(),
    val draft: String = "",
    val cursor: Int = 0,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /**
     * How many group invitations still wait for an answer
     * (M6 step 51): the INVITES button on the session list
     * wears the count as its badge while any wait, so the
     * wearer sees it before opening the list.
     */
    val inviteCount: Int = 0,
    /**
     * How many chat-session invitations wait
     * (M6 step 376): the CHAT INV button on the
     * session list's title row wears the count,
     * and DISMISS draws opposite it while any
     * wait. [chatInviteArmed] says an arm is
     * live for a pending invitation (step 377:
     * selected in the pending list, which the
     * button opens), so the button reads
     * ACCEPT? lit. List-only.
     */
    val chatInviteCount: Int = 0,
    val chatInviteArmed: Boolean = false,
    /**
     * The LEAVE button's label on the session view (M6 step
     * 54 — leaving a group, docs/M6-GROUP-LEAVE.md): "LEAVE",
     * "LEAVE?" while the arm is live, "LEAVING" while the
     * grid's answer is in flight. Null draws nothing — the
     * list view has no session to leave. [leaveArmed] says
     * the arm is live, so the button draws lit.
     */
    val leaveLabel: String? = null,
    val leaveArmed: Boolean = false,
    /**
     * The MUTE button's label on the session view (M6 step
     * 63 — mute a group, docs/M6-MUTE-GROUP.md): "MUTE",
     * or "MUTED" while the session's group is muted.
     * Null draws nothing — the list view has no session
     * to mute. [muteDimmed] says the group is muted, so
     * the button draws dimmed, like the profile view's
     * MUTED button (M6 step 53).
     */
    val muteLabel: String? = null,
    val muteDimmed: Boolean = false,
    /**
     * The scrollback page the session shows (M6 step 157 —
     * docs/M6-IM-GROUP-SCROLLBACK.md) — page 0 is the
     * newest page, and [pageCount] is how many pages the
     * session holds. [showScrollback] says the paging row
     * draws: the session view only — the list view leaves
     * it false and keeps its nine rows, so a caller that
     * never passes these three fields renders exactly as
     * before. The same three fields the chat view gained
     * in step 156, on the same model.
     */
    val page: Int = 0,
    val pageCount: Int = 1,
    val showScrollback: Boolean = false,
    /**
     * The open session holds no lines (M6 step 161) — the
     * session view's SAVE button draws dimmed, the flat
     * viewer's `enabled = filtered.isNotEmpty()`. The
     * list view never passes it: it draws no SAVE.
     */
    val saveDimmed: Boolean = false,
    /**
     * The group-list filter query standing (step 211 —
     * docs/M6-GROUP-FILTER.md): blank is no filter — the
     * whole list, FILTER unlit. Non-blank, [sessions] /
     * [listedCount] are the matches, the FILTER button
     * draws lit, the title carries matches against
     * [totalCount], and an empty match reads "NO
     * MATCHES", never "NO GROUPS YET" — the list is not
     * empty, the query just found nothing. List-only:
     * the session view never passes it.
     */
    val filterQuery: String = "",
    /** The matches' count (step 211) — [sessions] is one page of them; the whole list's count unfiltered. */
    val listedCount: Int = sessions.size,
    /** The whole session list's count (step 211) — equal to [listedCount] unfiltered. */
    val totalCount: Int = listedCount,
    /**
     * The list page shown (step 211) — the list pages
     * nine rows at a time, filtered or not. Named
     * apart from [page], which is the session view's
     * scrollback page (step 157): the two pages never
     * share a value.
     */
    val listPage: Int = 0,
    /** How many pages the (filtered) list runs to (step 211) — at least one. */
    val listPageCount: Int = 1,
    /**
     * The session log filter query standing (step 241 —
     * docs/M6-IM-GROUP-LOG-FILTER.md): blank is no
     * filter — the whole session, FILTER unlit.
     * Non-blank, [lines] / [page] / [pageCount] are the
     * matches', the scrollback row draws even at one
     * page of matches, FILTER draws lit, the row's
     * label counts [logMatchedCount] against
     * [logTotalCount], and an empty match reads "NO
     * MATCHES", never the empty-session hint.
     * Session-only, and named apart from [filterQuery],
     * which is the list's (step 211): the two queries
     * never share a value.
     */
    val logFilterQuery: String = "",
    /** The session matches' count (step 241) — [lines] is one page of them. */
    val logMatchedCount: Int = 0,
    /** The whole session's line count (step 241). */
    val logTotalCount: Int = 0,
    /** The page's wrapped rows (step 260) — the chat view's shape, passed straight through; null clips as before. Session-only. */
    val wrappedRows: List<ChatLogRow>? = null,
) {
    // M6 step 500: the snapshot carries the unsent
    // draft, the filter queries the wearer typed and
    // the wrapped message rows — none of that private
    // text rides a toString; mode, counts and flags
    // stay. Sessions and lines nest GroupLine, whose
    // own word stands redacted.
    override fun toString(): String =
        "GroupPanelState(mode=$mode, " +
            "sessions=<redacted:${sessions.size}>, " +
            "groupName=<redacted>, " +
            "lines=<redacted:${lines.size}>, " +
            "draft=<redacted>, cursor=$cursor, hover=$hover, " +
            "status=<redacted>, statusError=$statusError, " +
            "inviteCount=$inviteCount, " +
            "chatInviteCount=$chatInviteCount, " +
            "chatInviteArmed=$chatInviteArmed, " +
            "leaveLabel=$leaveLabel, leaveArmed=$leaveArmed, " +
            "muteLabel=$muteLabel, muteDimmed=$muteDimmed, " +
            "page=$page, pageCount=$pageCount, " +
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

/** The log lines this session view shows — the newest [GROUP_PANEL_VISIBLE_LINES], oldest first. */
fun GroupSession.panelLines(): List<GroupLine> = lines.takeLast(GROUP_PANEL_VISIBLE_LINES)

/**
 * The sessions in list order: the session that spoke last
 * first, then the rest newest-created first. The log holds no
 * per-session timestamp, so "newest-created" is the map's
 * insertion order reversed — a session is created by its first
 * message, so insertion order is first-message order. An empty
 * log lists nothing.
 */
fun VrGroupLog.listedSessions(): List<GroupSession> {
    val ordered = sessions.values.toList()
    if (ordered.isEmpty()) return ordered
    val latest = latestSessionId?.let { sessions[it] }
    val rest = ordered.filter { it.sessionId != latestSessionId }.asReversed()
    return if (latest != null) listOf(latest) + rest else rest
}

/** One hit of the session list — a session row (by visible index) or BACK. */
sealed interface GroupPanelHit {
    /** A tap on the [index]-th visible session row — opens that session. */
    data class SessionRow(val index: Int) : GroupPanelHit
    /** BACK — returns to the chat view. */
    object Back : GroupPanelHit
}

/**
 * The session list's hit test — the IM thread list's layout
 * ([ImPanelLayout]), shared by design: the same 1024×512
 * panel, the same nine rows at 28 px pitch, the same BACK
 * rect, so the two lists can never drift. The hit type is the
 * group's own ([GroupPanelHit]) so the activity's `when` reads
 * as groups, not threads.
 */
object GroupPanelLayout {
    /**
     * FILTER / PREV / NEXT — the free band between the
     * rows (ending y 0.586) and the footer (y 0.7656),
     * in thirds (step 211): the session list's footer
     * holds INVITES / BACK / MEMBERSHIP and its title
     * row is free, but the band thirds keep the one
     * geometry the IM list's filter already uses (y
     * 0.625, h 0.1016, x 0.0469 / 0.3594 / 0.6719, w
     * 0.2812) — clear of the rows above and the footer
     * below, and the title keeps its centre for its
     * count and page. The hit test does NOT cover them
     * ([hitAt] rides the shared [ImPanelLayout.hitAt],
     * whose other panels would need new arms) — the
     * activity checks these rects first, before
     * [hitAt], on the session list only, the
     * invitesButton discipline.
     */
    val filterButton = PanelRect(0.0469f, 0.625f, 0.2812f, 0.1016f)
    val prevButton = PanelRect(0.3594f, 0.625f, 0.2812f, 0.1016f)
    val nextButton = PanelRect(0.6719f, 0.625f, 0.2812f, 0.1016f)

    /**
     * CHAT INV / DISMISS (M6 step 376) — the
     * title row's free corners, left and right
     * of the centred title: every lower band is
     * spoken for (rows, FILTER/PREV/NEXT,
     * INVITES/BACK/MEMBERSHIP, status), and the
     * corners are the profile view's title-row
     * geometry. Checked by the activity before
     * [hitAt], list-only, the invitesButton
     * discipline. DISMISS draws only while an
     * invitation waits.
     */
    val chatInviteButton = PanelRect(0.0469f, 0.0313f, 0.2344f, 0.0625f)
    val chatInviteDismissButton = PanelRect(0.7188f, 0.0313f, 0.2344f, 0.0625f)

    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). BACK wins
     * over a row — the rects do not overlap, so the order is
     * only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): GroupPanelHit? {
        return when (val hit = ImPanelLayout.hitAt(u, v)) {
            null -> null
            ImPanelHit.Back -> GroupPanelHit.Back
            is ImPanelHit.ThreadRow -> GroupPanelHit.SessionRow(hit.index)
        }
    }
}

/**
 * Renders the group view into RGBA8 pixels, top row first —
 * the same convention as the form, the keyboard, the capture
 * view, the chat view and the IM view, so the upload swizzles
 * R↔B for a BGRA runtime exactly like the copy does. [width]
 * / [height] must be positive (a programming error throws);
 * any size works — the layout is fractional, the font scales
 * with the height.
 *
 * LIST: one row per session — the group's display name (its
 * real name once the grid has given it, "Group chat" while
 * unnamed), the unread count while any, and the latest line as
 * its preview — unread rows bright, read rows dim, so the eye
 * finds the unread first; or the empty hint when no session
 * exists yet, so an empty log reads as empty, never as a
 * broken panel. SESSION: the chat view's rasterizer with the
 * group's display name as the title and BACK for DONE, and no
 * IMS / GROUPS button — the session view is already inside the
 * groups. A long row fits whole at a stepped-down scale
 * (step 289), clipping only at the scale-1 floor; a draft
 * longer than the composer box windows to the cursor (the
 * window follows the caret so it stays visible); a long
 * list status fits whole at a stepped-down scale (step
 * 312), clipping only at the scale-1 floor.
 */
fun renderGroupPanelPixels(
    state: GroupPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    if (state.mode == GroupPanelMode.SESSION) {
        return renderChatPanelPixels(
            ChatPanelState(
                lines = state.lines.map { line ->
                    // The session's lines are GroupLines; the
                    // chat rasterizer draws ChatLines — the same
                    // "Name: text" shape, rebuilt here so the
                    // session view and the chat view draw one
                    // shape. An own line renders with our name,
                    // like anyone else's. The speaker's id rides
                    // the conversion (M6 step 173), so the
                    // session view's line tap reads the same
                    // profileId the chat view's tap reads.
                    line.toChatLine()
                },
                draft = state.draft,
                cursor = state.cursor,
                hover = state.hover,
                status = state.status,
                statusError = state.statusError,
                // Scrollback (M6 step 157): the session pages
                // its lines in eights, the paging row in the
                // log area's ninth row — the chat view's
                // step-156 shape, passed straight through.
                page = state.page,
                pageCount = state.pageCount,
                showScrollback = state.showScrollback,
                // FILTER (M6 step 241): the session view
                // offers the scrollback row's FILTER on
                // its own query — the chat view's
                // step-240 shape, passed straight through.
                showLogFilter = true,
                filterQuery = state.logFilterQuery,
                matchedCount = state.logMatchedCount,
                totalCount = state.logTotalCount,
                // Wrapped rows (step 260): the session pages
                // wrapped rows, passed straight through.
                wrappedRows = state.wrappedRows,
                // SAVE (M6 step 161): the session view's SAVE
                // exports this session's log — dimmed while
                // the session holds no lines.
                saveDimmed = state.saveDimmed,
            ),
            width, height,
            title = state.groupName.ifBlank { GROUP_FALLBACK_NAME },
            doneLabel = "BACK",
            showImButton = false,
            // SAVE (M6 step 161): the session view draws SAVE
            // at the bottom-row BALANCE gap — the centred
            // title is the group's display name, and a name of
            // five characters already draws over the title-row
            // SAVE rect.
            saveInBottomGap = true,
            leaveLabel = state.leaveLabel,
            leaveArmed = state.leaveArmed,
            muteLabel = state.muteLabel,
            muteDimmed = state.muteDimmed,
        )
    }
    val pixels = panelPixelBuffer(width, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred — the count and page ride it (step
    // 211), matches against total while filtered.
    // The title fits whole (step 338): the
    // counts/page tail is unbounded, so a
    // large enough tail ran the bare title
    // off both panel edges at fixed title
    // type. It steps down via
    // panelTitleScale, clipping only at the
    // scale-1 floor; a short title draws
    // exactly as before.
    val listTitleText = groupSessionTitle(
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

    // CHAT INV / DISMISS (M6 step 376): the
    // title row's corners. CHAT INV always
    // draws — dim NO CHAT INV while none waits,
    // the count while any do, ACCEPT? lit
    // while the arm is live — and DISMISS only
    // while one waits. The label fits whole at
    // a stepped-down scale.
    fun drawTitleButton(rect: PanelRect, label: String, lit: Boolean, dimmed: Boolean) {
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
        val labelScale = centredTextScale(label, tw, height, 3)
        val labelY = ty + (th - 7 * labelScale) / 2
        drawTextCentred(
            pixels, width, height,
            label.take(centredTitleMaxChars(tw, labelScale)),
            labelScale, tx + tw / 2, labelY, BUTTON_TEXT,
        )
    }
    drawTitleButton(
        GroupPanelLayout.chatInviteButton,
        chatSessionInviteLabel(state.chatInviteCount, state.chatInviteArmed),
        lit = state.chatInviteArmed && state.chatInviteCount > 0,
        dimmed = state.chatInviteCount == 0,
    )
    if (state.chatInviteCount > 0) {
        drawTitleButton(
            GroupPanelLayout.chatInviteDismissButton, "DISMISS",
            lit = false, dimmed = false,
        )
    }

    // The sessions: one row each, latest first — or the empty
    // hint when nobody has messaged yet.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.sessions.isEmpty()) {
        // An empty match is not an empty list (step
        // 211): "NO MATCHES" while a query stands over a
        // non-empty list, "NO GROUPS YET" only when the
        // list holds nobody at all.
        drawTextCentred(
            pixels, width, height,
            if (state.filterQuery.isNotBlank() && state.totalCount > 0) "NO MATCHES"
            else "NO GROUPS YET",
            lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        val shown = state.sessions.take(GROUP_PANEL_VISIBLE_SESSIONS)
        shown.forEachIndexed { i, session ->
            val preview = session.lastLine?.text ?: ""
            val row = buildString {
                append(session.displayName())
                if (session.unread > 0) append(" (${session.unread})")
                if (preview.isNotEmpty()) append(": $preview")
            }
            // A long group session row fits whole (step
            // 289): the list holds only 77 chars at line
            // type at the default panel, while a 35-char
            // group name + " (3)" + ": " + a 60-char
            // preview runs to 101, so the preview tail
            // clipped off the end. The preview is the
            // grid's own uncapped text. The row steps
            // down via centredTextScale from base type 2,
            // capped at that scale's span, vertically
            // centred in its pitch; a row of 77 or fewer
            // draws exactly as before, and a longer row
            // clips only at the scale-1 floor (154 held).
            val rowScale = centredTextScale(row, lw, height, 2)
            val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
            // Unread rows draw bright, read rows dim — the eye
            // finds the unread first, and a read row never
            // shouts.
            drawText(
                pixels, width, height,
                row.take(centredTitleMaxChars(lw, rowScale)),
                rowScale, lx, y,
                if (session.unread > 0) VALUE_TEXT else LABEL_TEXT,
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

    // INVITES (M6 step 51): the group-invite list lives under
    // the rows, bottom-left of BACK — badged with the
    // unanswered count while any invitation waits, so the
    // wearer sees at a glance whether anyone has invited them.
    // List-only: the session view never draws it.
    run {
        val (fx, fy, fw, fh) = intArrayOf(
            (ImPanelLayout.invitesButton.x * width).toInt(),
            (ImPanelLayout.invitesButton.y * height).toInt(),
            (ImPanelLayout.invitesButton.w * width).toInt(),
            (ImPanelLayout.invitesButton.h * height).toInt(),
        )
        val invitesHovered = state.hover?.let { ImPanelLayout.invitesButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, fx, fy, fw, fh, if (invitesHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (invitesHovered) {
            drawRectOutline(pixels, width, height, fx, fy, fw, fh, pxScale(2, height), HOVER_OUTLINE)
        }
        val invitesCount = if (state.inviteCount > 99) "99+" else state.inviteCount.toString()
        val invitesLabel = if (state.inviteCount > 0) "INVITES ($invitesCount)" else "INVITES"
        val invitesY = fy + (fh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, invitesLabel, valueScale, fx + fw / 2, invitesY, BUTTON_TEXT)
    }

    // MEMBERSHIP (M6 step 55): the membership list lives
    // under the rows, bottom-right of BACK, mirroring
    // INVITES — the group view is the groups hub, and the
    // chat view is full. List-only: the session view never
    // draws it.
    run {
        val (mx, my, mw, mh) = intArrayOf(
            (MembershipPanelLayout.membershipButton.x * width).toInt(),
            (MembershipPanelLayout.membershipButton.y * height).toInt(),
            (MembershipPanelLayout.membershipButton.w * width).toInt(),
            (MembershipPanelLayout.membershipButton.h * height).toInt(),
        )
        val membershipHovered = state.hover?.let { MembershipPanelLayout.membershipButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, mx, my, mw, mh, if (membershipHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (membershipHovered) {
            drawRectOutline(pixels, width, height, mx, my, mw, mh, pxScale(2, height), HOVER_OUTLINE)
        }
        val membershipY = my + (mh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "MEMBERSHIP", valueScale, mx + mw / 2, membershipY, BUTTON_TEXT)
    }

    // FILTER / PREV / NEXT (step 211) — the free band's
    // thirds, between the rows and the footer, the IM
    // list's geometry. FILTER draws lit while a query
    // stands — the arms' lit shape, so the wearer sees
    // the list is narrowed before paging it; a tap then
    // clears the query. PREV / NEXT page the (filtered)
    // rows and draw dimmed past their end, the IM list's
    // idiom.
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
        GroupPanelLayout.filterButton, "FILTER",
        lit = state.filterQuery.isNotBlank(), dimmed = false,
    )
    drawBandButton(GroupPanelLayout.prevButton, "PREV", lit = false, dimmed = state.listPage <= 0)
    drawBandButton(
        GroupPanelLayout.nextButton, "NEXT",
        lit = false, dimmed = state.listPage >= state.listPageCount - 1,
    )

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 312): the list status embeds
    // grid-supplied names (the filter status names the
    // query, LEAVING / MUTED name the group, SAVED names
    // the export file), uncapped, while status type holds
    // only 85 chars at the default panel, so the tail
    // clipped. The line steps down via centredTextScale
    // from base type 2 over the full panel width, capped
    // at that scale's span, vertically centred on the
    // status row; a line of 85 or fewer draws exactly as
    // before, and a longer line clips only at the
    // scale-1 floor (170 held), as the chat status
    // already does (step 311).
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
