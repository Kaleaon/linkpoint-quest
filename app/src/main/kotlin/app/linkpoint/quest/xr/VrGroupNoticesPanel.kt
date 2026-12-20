package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 57 — the group-notices view (docs/M6-GROUP-NOTICES.md).
 *
 * Pure Kotlin, no Android imports: the notice store step 57
 * built ([VrGroupNotices]) becomes something the wearer can
 * read while in-world. The membership detail (step 55) gains
 * a NOTICES button — the composer row splits into thirds,
 * ACTIVATE / NOTICES / LEAVE — that opens the notice list
 * for that group; a row opens that notice — its subject, its
 * sender, its date, its attachment line, and its body
 * wrapped — and the body rides the region connect's
 * [RegionConnect.requestGroupNotice] path step 57 built (a
 * reliable `GroupNoticeRequest`, Low 60, answered by an
 * instant message with dialog 37). The panel is the same
 * quad swapchain, the same panel geometry, the same laser +
 * trigger-click pointer as the form, the keyboard, the
 * capture view, the chat view, the IM view, the group view,
 * the offer view, the friend view, the inventory view and
 * the membership view — no native change rides this step.
 *
 * The list view reuses the IM thread list's layout
 * ([ImPanelLayout]: the rows at y 48..300, BACK at y
 * 392..436) and its row shape — one list shape, drawn
 * seven times now, so the views can never drift — with
 * PREV / NEXT flanking BACK in the footer band, the
 * move-folder picker's paging shape, because a notice list
 * can hold up to 255 summaries and nine rows a page cannot
 * hold them all. The detail view is its own layout
 * ([GroupNoticesDetailLayout]): the details in the log's
 * area — SUBJECT, FROM, DATE, ATTACHMENT, then the body
 * wrapped — with BACK on the form's button rect, the
 * mute-list detail's shape.
 *
 * Body state: a notice whose body has not landed reads
 * "LOADING..." while its request is out — the activity
 * asks for the body when the detail opens — never a body
 * from another notice, and a notice whose answer never
 * arrives keeps its summary row. An attachment is a line
 * until it is answered ([GroupNoticeEntry.attachmentLine]):
 * step 58 puts ACCEPT / DECLINE on the detail (the offer
 * detail's answer row), never a silent download. The list
 * is the grid's order, newest push first among pushes —
 * the model owns the order, the panel only pages it.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * The longest group-notices-filter query the keyboard
 * takes (step 219 — docs/M6-GROUP-NOTICES-FILTER.md):
 * the longest entry name, the teleport-request
 * filter's cap.
 */
const val GROUP_NOTICES_FILTER_MAX_LENGTH: Int = 63

/**
 * The group notices narrowed to [query] (step 219):
 * the list already pages nine rows a page (step 57)
 * but had no filter, so finding one notice in a
 * 255-summary list meant paging through all of it.
 * A blank query is the identity — the whole list,
 * the grid's order untouched. Otherwise the query is
 * trimmed and matched case-insensitively as a
 * substring of the subject ([GroupNoticeEntry.subject])
 * OR the sender's name ([GroupNoticeEntry.fromName])
 * OR the displayed UTC date ([GroupNoticeEntry.dateLine],
 * "2026-12-07" — the row shows it, so "2026-12"
 * narrows to a month). Each haystack is checked
 * alone, never concatenated, so a query cannot match
 * across a boundary. There is no read/unread state on
 * a notice, so no state word rides the filter — the
 * body is never a haystack either (it may not have
 * landed, and filtering must not depend on a fetch).
 * Order preserved. Purely local: no wire, no
 * re-fetch, and a notice arriving under a standing
 * query is narrowed the same way.
 */
fun groupNoticesFilter(
    notices: List<GroupNoticeEntry>,
    query: String,
): List<GroupNoticeEntry> {
    val needle = query.trim()
    if (needle.isEmpty()) return notices
    return notices.filter { notice ->
        notice.subject.contains(needle, ignoreCase = true) ||
            notice.fromName.contains(needle, ignoreCase = true) ||
            notice.dateLine().contains(needle, ignoreCase = true)
    }
}

/** What a tap on the FILTER button means (step 219). */
sealed interface GroupNoticesFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : GroupNoticesFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : GroupNoticesFilterTap
}

/**
 * One FILTER tap, gated (step 219): with no query
 * standing the keyboard opens (draft blank); with
 * one standing the tap clears it and the whole
 * list returns — the arms' toggle, so clearing
 * never means backspacing a query away. DONE on
 * the keyboard with a blank draft clears the same
 * way ([groupNoticesFilterApply]).
 */
fun groupNoticesFilterTap(query: String): GroupNoticesFilterTap =
    if (query.isBlank()) GroupNoticesFilterTap.OpenKeyboard
    else GroupNoticesFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 219):
 * the draft trimmed, capped at
 * [GROUP_NOTICES_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun groupNoticesFilterApply(draft: String): String =
    draft.trim().take(GROUP_NOTICES_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 219) — the query and the match count against
 * the whole list; a blank query (the clear) reads
 * empty.
 */
fun groupNoticesFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * The notice list's title (step 219): "NOTICES",
 * with the page when there is more than one (the
 * step-57 shape, kept unfiltered). Filtered, the
 * count is matches against the whole list —
 * "NOTICES (3/20)" — even at zero matches, with
 * the page after it. The longest form,
 * "NOTICES (255/255) (29/29)", is 25 chars, inside
 * the 42-char title clip at 1024 wide.
 */
fun groupNoticesTitle(
    listedCount: Int,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    totalCount: Int = listedCount,
): String {
    val count = if (filterQuery.isNotBlank()) " ($listedCount/$totalCount)" else ""
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "NOTICES$count$paging"
}


/**
 * The longest notice-body-filter query the keyboard
 * takes (step 244 — docs/M6-NOTICE-BODY-FILTER.md):
 * the readers' cap.
 */
const val NOTICE_BODY_FILTER_MAX_LENGTH: Int = 63

/**
 * One notice body's wrapped lines, whole (step 244):
 * the detail used to cut the body at
 * [GROUP_NOTICE_BODY_MAX_LINES] lines with "..." and
 * the rest was unreachable. Now the wrap is whole and
 * the detail pages it five lines at a time under the
 * four header lines. A blank body reads as one "-"
 * line, never an empty detail. The composer preview
 * kept its cut then; step 251 (docs/M6-NOTICE-
 * PREVIEW-FILTER.md) pages and filters it too.
 */
fun noticeBodyWrapped(body: String, maxChars: Int): List<String> =
    if (body.isBlank()) listOf("-") else wrapDialogMessage(body, maxChars)

/**
 * How many characters one detail line holds at this
 * panel size (step 244) — the one definition the
 * renderer draws with and the activity clamps /
 * counts with, so the counted lines are the drawn
 * lines.
 */
fun noticeBodyMaxChars(width: Int, height: Int): Int {
    val lineScale = pxScale(2, height)
    val lw = (GroupNoticesDetailLayout.detailArea.w * width).toInt()
    return max(1, lw / (6 * lineScale))
}

/**
 * The wrapped body lines narrowed to [query] (step
 * 244): the dialog filter (step 243) over a notice
 * body. A blank query is the identity — every
 * wrapped line, order untouched. Otherwise the
 * query is trimmed and matched case-insensitively
 * as a substring of each displayed wrapped line
 * alone, never concatenated, so a phrase split
 * across a wrap boundary does not match. The
 * SUBJECT / FROM / DATE / ATTACHMENT header lines
 * are not body lines, never haystacks; the wrap
 * never changes under a query. Purely local: no
 * wire, the attachment answer untouched.
 */
fun noticeBodyFilter(lines: List<String>, query: String): List<String> {
    val needle = query.trim()
    if (needle.isEmpty()) return lines
    return lines.filter { it.contains(needle, ignoreCase = true) }
}

/** What a tap on the detail's FILTER button means (step 244). */
sealed interface NoticeBodyFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : NoticeBodyFilterTap
    /** A query stands — the tap clears it, the readers' toggle shape. */
    object Clear : NoticeBodyFilterTap
}

/** One FILTER tap, gated (step 244) — blank DONE clears the same way ([noticeBodyFilterApply]). */
fun noticeBodyFilterTap(query: String): NoticeBodyFilterTap =
    if (query.isBlank()) NoticeBodyFilterTap.OpenKeyboard
    else NoticeBodyFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 244): the
 * draft trimmed, capped at
 * [NOTICE_BODY_FILTER_MAX_LENGTH] — a blank draft
 * applies blank, which is the clear.
 */
fun noticeBodyFilterApply(draft: String): String =
    draft.trim().take(NOTICE_BODY_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 244)
 * — the query and the match count against the
 * whole wrapped body; a blank query reads empty.
 */
fun noticeBodyFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a wrapped body runs to, at
 * [GROUP_NOTICE_BODY_MAX_LINES] lines a page — at
 * least one, so a short body is one page.
 */
fun noticeBodyPageCount(lines: List<String>): Int =
    max(1, (lines.size + GROUP_NOTICE_BODY_MAX_LINES - 1) / GROUP_NOTICE_BODY_MAX_LINES)

/** The body lines one page shows — clamped to the first / last page. */
fun noticeBodyPageLines(lines: List<String>, page: Int): List<String> {
    val pages = noticeBodyPageCount(lines)
    val p = page.coerceIn(0, pages - 1)
    return lines.drop(p * GROUP_NOTICE_BODY_MAX_LINES).take(GROUP_NOTICE_BODY_MAX_LINES)
}

/**
 * The detail's title (step 244): "NOTICE", with the
 * body page when there is more than one — a long
 * body never reads as one page.
 */
fun noticeBodyTitle(page: Int, pageCount: Int): String {
    val pages = max(1, pageCount)
    return if (pages > 1) "NOTICE (${page.coerceIn(0, pages - 1) + 1}/$pages)" else "NOTICE"
}

/**
 * The detail's title while a body filter stands
 * (step 244): the match counts "(m/t)" first, then
 * the page "(p/n)" when the matches page — the
 * readers' title shape.
 */
fun noticeBodyFilterTitle(matched: Int, total: Int, page: Int, pageCount: Int): String {
    val pages = max(1, pageCount)
    val base = "NOTICE ($matched/$total)"
    return if (pages > 1) "$base (${page.coerceIn(0, pages - 1) + 1}/$pages)" else base
}

/** Which group-notices view the panel shows — the notice list, or one notice. */
enum class GroupNoticesPanelMode {
    LIST,
    NOTICE,
}

/**
 * One snapshot of the group-notices view, as the panel draws
 * it. [mode] picks the view: LIST draws [notices] (the
 * visible slice of the group's list, in the grid's order —
 * [noticesPageRows] paged at
 * [GROUP_NOTICES_PANEL_VISIBLE_ROWS]); NOTICE draws
 * [notice] (the open notice, or null when the store cleared
 * under it — the activity falls back to the list) with its
 * body. [groupName] is the membership's display name, so
 * the detail names its group without a lookup. [page] /
 * [pageCount] drive the PREV / NEXT dimming. [hover] is the
 * loop thread's live hover. [status] is the one-line
 * confirmation / refusal shown at the bottom.
 * [attachmentAnswer] is the open notice's attachment
 * answer (step 58, docs/M6-NOTICE-ATTACHMENT.md): true
 * when taken, false when declined, null while unanswered
 * — the ACCEPT / DECLINE buttons draw dimmed once it
 * stands, so an answered attachment never reads as
 * answerable.
 */
data class GroupNoticesPanelState(
    val mode: GroupNoticesPanelMode,
    val notices: List<GroupNoticeEntry> = emptyList(),
    val notice: GroupNoticeEntry? = null,
    val groupName: String = "",
    val page: Int = 0,
    val pageCount: Int = 1,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    val attachmentAnswer: Boolean? = null,
    /**
     * The group-notices filter query standing (step
     * 219 — docs/M6-GROUP-NOTICES-FILTER.md): blank
     * is no filter. Non-blank, [notices] /
     * [listedCount] are the matches, FILTER draws
     * lit, the title carries matches against
     * [totalCount], and an empty match reads "NO
     * MATCHES", never "NO NOTICES YET". List-only:
     * the detail never passes it.
     */
    val filterQuery: String = "",
    /** The matches' count (step 219) — [notices] is one page of them. */
    val listedCount: Int = notices.size,
    /** The whole list's count (step 219). */
    val totalCount: Int = listedCount,
    /**
     * The notice-body filter query standing (step
     * 244 — docs/M6-NOTICE-BODY-FILTER.md): blank
     * is no filter. Detail-only: the list never
     * passes it, and it is distinct from the list
     * [filterQuery] (step 219), which stands across
     * the detail visit untouched.
     */
    val bodyFilterQuery: String = "",
    /** The body page standing (step 244) — clamped in the renderer and written back by the activity. */
    val bodyPage: Int = 0,
) {
    // The status can embed a notice's subject and both
    // filter queries are text the wearer typed: none of
    // them ride a toString (M6 step 507). The listed
    // notices stand as a count; the open notice redacts
    // through its own override.
    override fun toString(): String =
        "GroupNoticesPanelState(mode=$mode, " +
            "notices=<redacted:${notices.size}>, " +
            "notice=$notice, groupName=<redacted>, " +
            "page=$page, pageCount=$pageCount, " +
            "hover=$hover, status=<redacted>, " +
            "statusError=$statusError, " +
            "attachmentAnswer=$attachmentAnswer, " +
            "filterQuery=<redacted>, " +
            "listedCount=$listedCount, " +
            "totalCount=$totalCount, " +
            "bodyFilterQuery=<redacted>, " +
            "bodyPage=$bodyPage)"
}

/** One hit of the notices list — a notice row (by visible index) or a footer button. */
sealed interface GroupNoticesPanelHit {
    /** A tap on the [index]-th visible row — opens that notice. */
    data class Row(val index: Int) : GroupNoticesPanelHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : GroupNoticesPanelHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : GroupNoticesPanelHit
    /** BACK — returns to the membership detail. */
    object Back : GroupNoticesPanelHit
    /**
     * COMPOSE — opens the notice composer (M6, step 61):
     * the wearer types a notice for this group, and SEND
     * posts it through the region connect.
     */
    object Compose : GroupNoticesPanelHit
    /**
     * FILTER — opens the keyboard for a query, or
     * clears the standing one (M6, step 219).
     */
    object Filter : GroupNoticesPanelHit
}

/**
 * The notices list's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests.
 * The panel is 1024×512 by default (VrPanelGeometry.DEFAULT);
 * the fractions are the 1024×512 pixel layout (the rows at y
 * 48..300 — the IM thread list's area, nine rows at 28 px
 * pitch — PREV / BACK / NEXT at y 392..436, the form's
 * button rect, the status line at y 478), so the layout
 * survives any panel size.
 */
object GroupNoticesPanelLayout {
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * FILTER — left half of the band between the rows
     * and the footer (M6, step 219): the band was not
     * free (COMPOSE held it full width since step 61,
     * and PREV / BACK / NEXT hold the footer), so the
     * band splits into halves — the detail's ACCEPT /
     * DECLINE geometry — FILTER left, COMPOSE right,
     * neither button broken.
     */
    val filterButton = PanelRect(0.0469f, 0.625f, 0.4297f, 0.1016f)
    /**
     * COMPOSE — right half of the band between the rows
     * and the footer (M6, step 61; halved step 219 to
     * seat FILTER beside it): the rows end at y 300
     * and the footer starts at y 392, so the band at
     * y 320..372 holds the button that opens the
     * composer for this group.
     */
    val composeButton = PanelRect(0.5234f, 0.625f, 0.4297f, 0.1016f)

    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). The footer
     * buttons win over a row — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): GroupNoticesPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return GroupNoticesPanelHit.Back
        if (prevButton.contains(u, v)) return GroupNoticesPanelHit.Prev
        if (nextButton.contains(u, v)) return GroupNoticesPanelHit.Next
        if (filterButton.contains(u, v)) return GroupNoticesPanelHit.Filter
        if (composeButton.contains(u, v)) return GroupNoticesPanelHit.Compose
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        return GroupNoticesPanelHit.Row(row)
    }
}

/** One hit of the notice detail — ACCEPT, DECLINE, FILTER, PREV, NEXT, or BACK. */
sealed interface GroupNoticesDetailHit {
    /** FILTER — opens the keyboard for a body query, or clears the standing one (step 244). */
    object Filter : GroupNoticesDetailHit
    /** PREV — one body page back (a no-op on the first page, step 244). */
    object Prev : GroupNoticesDetailHit
    /** NEXT — one body page forward (a no-op on the last page, step 244). */
    object Next : GroupNoticesDetailHit
    /** ACCEPT — takes the open notice's attachment into inventory (inert once answered, or with no attachment). */
    object Accept : GroupNoticesDetailHit
    /** DECLINE — declines the open notice's attachment (inert once answered, or with no attachment). */
    object Decline : GroupNoticesDetailHit
    /** BACK — returns to the notice list. */
    object Back : GroupNoticesDetailHit
}

/**
 * The notice detail's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (the details at y
 * 48..300 — the chat log's area, nine lines at 28 px pitch:
 * SUBJECT, FROM, DATE, ATTACHMENT, then the body wrapped —
 * ACCEPT / DECLINE at y 320..372, the offer detail's answer
 * row, BACK at y 392..436, the form's button rect, the status
 * line at y 478), so the layout survives any panel size.
 */
object GroupNoticesDetailLayout {
    /** The notice details' area — nine lines at 28 px pitch, 14 px type. */
    val detailArea = PanelRect(0.0469f, 0.0938f, 0.9062f, 0.4922f)
    /** ACCEPT — left half of the answer row, the offer detail's shape. */
    val acceptButton = PanelRect(0.0469f, 0.625f, 0.4297f, 0.1016f)
    /** DECLINE — right half of the answer row, the offer detail's shape. */
    val declineButton = PanelRect(0.5234f, 0.625f, 0.4297f, 0.1016f)
    /** BACK — centred under the answer row, the form's button rect. */
    val backButton = PanelRect(0.3828f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * FILTER — top-left (step 244), the dialog
     * filter's rect: the title centres short
     * ("NOTICE"), so the top row's left end is
     * free and nothing else holds it.
     */
    val filterButton = PanelRect(0.0469f, 0.0234f, 0.1172f, 0.0625f)
    /** PREV — the list footer's left rect, free in the detail (step 244). */
    val prevButton = GroupNoticesPanelLayout.prevButton
    /** NEXT — the list footer's right rect, free in the detail (step 244). */
    val nextButton = GroupNoticesPanelLayout.nextButton

    /**
     * The detail hit at a click's UV, or null when the click
     * lands on no hit (title, details, gaps, status line).
     * BACK wins over an answer — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): GroupNoticesDetailHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return GroupNoticesDetailHit.Back
        if (acceptButton.contains(u, v)) return GroupNoticesDetailHit.Accept
        if (declineButton.contains(u, v)) return GroupNoticesDetailHit.Decline
        if (filterButton.contains(u, v)) return GroupNoticesDetailHit.Filter
        if (prevButton.contains(u, v)) return GroupNoticesDetailHit.Prev
        if (nextButton.contains(u, v)) return GroupNoticesDetailHit.Next
        return null
    }
}

/**
 * Renders the group-notices view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view, the inventory view,
 * the mute-list view and the membership view, so the upload
 * swizzles R↔B for a BGRA runtime exactly like the copy
 * does. [width] / [height] must be positive (a programming
 * error throws); any size works — the layout is fractional,
 * the font scales with the height.
 *
 * LIST: one row per notice — its subject, its sender, its
 * date ([GroupNoticeEntry.rowLine]) — all bright, because
 * every row opens a detail; or the empty hint when the
 * group has sent no notices yet, so an empty list reads as
 * empty, never as a broken panel. The title carries the
 * page ("NOTICES (2/3)") when there is more than one.
 * NOTICE: the notice's details — SUBJECT, FROM, DATE,
 * ATTACHMENT, then the body wrapped whole and paged
 * (step 244) —
 * or "LOADING..." while the body is still on its way, so a
 * slow answer never reads as an empty notice. A long row
 * fits whole at a stepped-down scale (step 281), clipping
 * only at the scale-1 floor; a status longer than the
 * panel clips to its centred prefix.
 */
fun renderGroupNoticesPanelPixels(
    state: GroupNoticesPanelState,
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

    if (state.mode == GroupNoticesPanelMode.NOTICE) {
        val notice = state.notice
        // Title, centred — the view, so one notice never
        // reads as the list; the body page rides it
        // when the body pages, and the match counts
        // while a body filter stands (step 244). While
        // the body is still out the title stays plain:
        // there are no lines to count yet.
        val detailBody = notice?.body
        val detailWrapped = detailBody?.let {
            noticeBodyWrapped(it, noticeBodyMaxChars(width, height))
        }
        val detailMatched = detailWrapped?.let {
            noticeBodyFilter(it, state.bodyFilterQuery)
        }
        val detailPages = detailMatched?.let { noticeBodyPageCount(it) } ?: 1
        val detailTitle = when {
            detailWrapped == null || detailMatched == null -> "NOTICE"
            state.bodyFilterQuery.isNotBlank() -> noticeBodyFilterTitle(
                detailMatched.size, detailWrapped.size, state.bodyPage, detailPages,
            )
            else -> noticeBodyTitle(state.bodyPage, detailPages)
        }
        // The detail title fits whole (step 337):
        // the body match counts and page on its tail
        // are unbounded (a long notice body wraps to
        // as many lines as it likes), so the bare
        // title ran off both panel edges at fixed
        // title type. It steps down via
        // panelTitleScale, clipping only at the
        // scale-1 floor; a short title draws exactly
        // as before.
        val fittedDetailTitleScale =
            panelTitleScale(detailTitle, width, height)
        drawTextCentred(
            pixels, width, height,
            detailTitle.take(
                panelTitleMaxChars(width, fittedDetailTitleScale),
            ),
            fittedDetailTitleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )
        // FILTER — top-left, lit while a body query
        // stands (step 244); only over an open notice.
        if (notice != null) {
            val fr = GroupNoticesDetailLayout.filterButton
            val (fx, fy, fw, fh) = intArrayOf(
                (fr.x * width).toInt(), (fr.y * height).toInt(),
                (fr.w * width).toInt(), (fr.h * height).toInt(),
            )
            val filterHovered = state.hover?.let { fr.contains(it.u, it.v) } ?: false
            fillRect(
                pixels, width, height, fx, fy, fw, fh,
                if (state.bodyFilterQuery.isNotBlank() || filterHovered) {
                    BUTTON_FILL_HOVER
                } else {
                    BUTTON_FILL
                },
            )
            if (filterHovered) {
                drawRectOutline(pixels, width, height, fx, fy, fw, fh, pxScale(2, height), HOVER_OUTLINE)
            }
            val filterLabelY = fy + (fh - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, "FILTER", valueScale, fx + fw / 2, filterLabelY, BUTTON_TEXT)
        }
        if (notice != null) {
            // The details: SUBJECT, FROM, DATE, ATTACHMENT —
            // one line each in the log's area — then the body
            // wrapped. The subject and sender are the grid's
            // own text; the date is the grid's UTC timestamp
            // as a plain date; the attachment line names the
            // item, never a fetch.
            val (lx, ly, lw) = intArrayOf(
                (GroupNoticesDetailLayout.detailArea.x * width).toInt(),
                (GroupNoticesDetailLayout.detailArea.y * height).toInt(),
                (GroupNoticesDetailLayout.detailArea.w * width).toInt(),
            )
            val linePitch = pxScale(14, height) * 2
            val maxChars = max(1, lw / (6 * lineScale))
            val header = listOf(
                "SUBJECT: ${notice.subject}",
                "FROM: ${notice.fromName}",
                "DATE: ${notice.dateLine()}",
                notice.attachmentLine(),
            )
            // The body pages whole now (step 244) —
            // five wrapped lines a page, the matches
            // while a query stands; NO MATCHES only
            // while a query stands over a landed body
            // with no matching line (a blank body
            // keeps its dash unfiltered, LOADING...
            // while the body is out).
            val body = when {
                notice.body == null -> listOf("LOADING...")
                state.bodyFilterQuery.isNotBlank() &&
                    detailMatched.isNullOrEmpty() -> listOf("NO MATCHES")
                else -> noticeBodyPageLines(
                    detailMatched ?: noticeBodyWrapped(notice.body, maxChars),
                    state.bodyPage,
                )
            }
            (header + body).forEachIndexed { i, line ->
                // The header fits whole (step 327): the
                // detail area holds only 77 chars at line
                // type at the default panel, while the
                // subject, sender and attachment name are
                // grid-supplied and uncapped, so their
                // tails clipped above the wrapped body.
                // Those lines step down via
                // centredTextScale from base type 2,
                // capped at that scale's span,
                // vertically centred in the pitch; a line
                // of 77 or fewer draws exactly as before,
                // and a longer line clips only at the
                // scale-1 floor (154 held), as the
                // membership detail's NAME line does
                // (step 327). DATE keeps line type (a
                // short fixed line) and the body keeps
                // line type — it wraps whole.
                val scale = if (i == 0 || i == 1 || i == 3) {
                    centredTextScale(line, lw, height, 2)
                } else {
                    lineScale
                }
                val shown = if (i == 0 || i == 1 || i == 3) {
                    line.take(centredTitleMaxChars(lw, scale))
                } else {
                    line.take(maxChars)
                }
                val y = ly + i * linePitch + (linePitch - 7 * scale) / 2
                drawText(
                    pixels, width, height, shown,
                    scale, lx, y, VALUE_TEXT,
                )
            }
        }
        // ACCEPT / DECLINE — the offer detail's answer row,
        // only when the notice carries an attachment: a
        // notice with none has nothing to answer. Teal while
        // the attachment waits for an answer, dimmed once it
        // is answered, so an answered attachment never reads
        // as answerable.
        if (notice?.hasAttachment == true) {
            val answered = state.attachmentAnswer != null
            fun drawAnswerButton(rect: PanelRect, label: String) {
                val (ax, ay, aw, ah) = intArrayOf(
                    (rect.x * width).toInt(),
                    (rect.y * height).toInt(),
                    (rect.w * width).toInt(),
                    (rect.h * height).toInt(),
                )
                val hovered = !answered && state.hover?.let { rect.contains(it.u, it.v) } ?: false
                val fill = when {
                    answered -> BUTTON_FILL_BUSY
                    hovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                }
                fillRect(pixels, width, height, ax, ay, aw, ah, fill)
                if (hovered) {
                    drawRectOutline(pixels, width, height, ax, ay, aw, ah, pxScale(2, height), HOVER_OUTLINE)
                }
                val labelY = ay + (ah - 7 * valueScale) / 2
                drawTextCentred(pixels, width, height, label, valueScale, ax + aw / 2, labelY, BUTTON_TEXT)
            }
            drawAnswerButton(GroupNoticesDetailLayout.acceptButton, "ACCEPT")
            drawAnswerButton(GroupNoticesDetailLayout.declineButton, "DECLINE")
        }
        // BACK: teal, centred under the details.
        val (bx, by, bw, bh) = intArrayOf(
            (GroupNoticesDetailLayout.backButton.x * width).toInt(),
            (GroupNoticesDetailLayout.backButton.y * height).toInt(),
            (GroupNoticesDetailLayout.backButton.w * width).toInt(),
            (GroupNoticesDetailLayout.backButton.h * height).toInt(),
        )
        val backHovered = state.hover?.let { GroupNoticesDetailLayout.backButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (backHovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val backY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)
        // PREV / NEXT — the list footer's rects,
        // paging the body (step 244); dimmed past
        // either end, the list footer's idiom.
        fun drawDetailFooterButton(rect: PanelRect, label: String, dimmed: Boolean) {
            val (px, py, pw, ph) = intArrayOf(
                (rect.x * width).toInt(), (rect.y * height).toInt(),
                (rect.w * width).toInt(), (rect.h * height).toInt(),
            )
            val hovered = !dimmed && state.hover?.let { rect.contains(it.u, it.v) } ?: false
            val fill = when {
                dimmed -> BUTTON_FILL_BUSY
                hovered -> BUTTON_FILL_HOVER
                else -> BUTTON_FILL
            }
            fillRect(pixels, width, height, px, py, pw, ph, fill)
            if (hovered) {
                drawRectOutline(pixels, width, height, px, py, pw, ph, pxScale(2, height), HOVER_OUTLINE)
            }
            val labelY = py + (ph - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, label, valueScale, px + pw / 2, labelY, BUTTON_TEXT)
        }
        val clampedBodyPage = state.bodyPage.coerceIn(0, detailPages - 1)
        drawDetailFooterButton(GroupNoticesDetailLayout.prevButton, "PREV", clampedBodyPage <= 0)
        drawDetailFooterButton(GroupNoticesDetailLayout.nextButton, "NEXT", clampedBodyPage >= detailPages - 1)
    } else {
        // Title, centred — with the page when there is more
        // than one, because the status line belongs to the
        // load result, not the paging.
        val title = groupNoticesTitle(
            state.listedCount, state.page, state.pageCount,
            state.filterQuery, state.totalCount,
        )
        // Step 336: a long title steps down a size so
        // its counts / page tail fits whole; a short
        // title draws exactly as before.
        val fittedTitleScale = panelTitleScale(title, width, height)
        drawTextCentred(
            pixels, width, height,
            title.take(panelTitleMaxChars(width, fittedTitleScale)),
            fittedTitleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )

        // The notices: one row each, in the grid's order — or
        // the empty hint when the group has sent none yet.
        val (lx, ly, lw, lh) = intArrayOf(
            (ImPanelLayout.threadArea.x * width).toInt(),
            (ImPanelLayout.threadArea.y * height).toInt(),
            (ImPanelLayout.threadArea.w * width).toInt(),
            (ImPanelLayout.threadArea.h * height).toInt(),
        )
        val linePitch = pxScale(14, height) * 2
        if (state.notices.isEmpty()) {
            drawTextCentred(
                pixels, width, height,
                if (state.filterQuery.isNotBlank() && state.totalCount > 0) "NO MATCHES"
                else "NO NOTICES YET",
                lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else {
            val shown = state.notices.take(GROUP_NOTICES_PANEL_VISIBLE_ROWS)
            shown.forEachIndexed { i, notice ->
                // Every row draws bright: every row opens a
                // detail, so none of them is inert. A long
                // row fits whole (step 281): the list holds
                // only 77 chars at line type at the default
                // panel, while a 50-char subject + " - " + a
                // 20-char sender + " (2026-01-01)" runs to
                // 86, so the date clipped off the end and a
                // longer subject lost the sender too. The
                // row steps down via centredTextScale from
                // base type 2, capped at that scale's span,
                // vertically centred in its pitch; a row of
                // 77 or fewer draws exactly as before, and a
                // longer row clips only at the scale-1
                // floor (154 held).
                val row = notice.rowLine()
                val rowScale = centredTextScale(row, lw, height, 2)
                val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
                drawText(
                    pixels, width, height,
                    row.take(centredTitleMaxChars(lw, rowScale)),
                    rowScale, lx, y, VALUE_TEXT,
                )
            }
        }

        // FILTER / COMPOSE — the band between the rows
        // and the footer in halves (M6, steps 61 + 219):
        // FILTER lit while a query stands, COMPOSE teal
        // opening the composer for this group. A hovered
        // button wears the hover fill + outline.
        fun drawBandButton(rect: PanelRect, label: String, lit: Boolean) {
            val (tx, ty, tw, th) = intArrayOf(
                (rect.x * width).toInt(),
                (rect.y * height).toInt(),
                (rect.w * width).toInt(),
                (rect.h * height).toInt(),
            )
            val hovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
            fillRect(
                pixels, width, height, tx, ty, tw, th,
                if (lit || hovered) BUTTON_FILL_HOVER else BUTTON_FILL,
            )
            if (hovered) {
                drawRectOutline(pixels, width, height, tx, ty, tw, th, pxScale(2, height), HOVER_OUTLINE)
            }
            val labelY = ty + (th - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, label, valueScale, tx + tw / 2, labelY, BUTTON_TEXT)
        }
        drawBandButton(
            GroupNoticesPanelLayout.filterButton, "FILTER",
            lit = state.filterQuery.isNotBlank(),
        )
        drawBandButton(GroupNoticesPanelLayout.composeButton, "COMPOSE", lit = false)

        // The footer: PREV / BACK / NEXT. A button past its
        // end draws dimmed ([BUTTON_FILL_BUSY], the offer
        // view's dimmed-button idiom); a hovered live button
        // wears the hover fill + outline.
        fun drawFooterButton(rect: PanelRect, label: String, dimmed: Boolean) {            val (bx, by, bw, bh) = intArrayOf(
                (rect.x * width).toInt(),
                (rect.y * height).toInt(),
                (rect.w * width).toInt(),
                (rect.h * height).toInt(),
            )
            val hovered = !dimmed && state.hover?.let { rect.contains(it.u, it.v) } ?: false
            val fill = when {
                dimmed -> BUTTON_FILL_BUSY
                hovered -> BUTTON_FILL_HOVER
                else -> BUTTON_FILL
            }
            fillRect(pixels, width, height, bx, by, bw, bh, fill)
            if (hovered) {
                drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
            }
            val labelY = by + (bh - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, label, valueScale, bx + bw / 2, labelY, BUTTON_TEXT)
        }
        drawFooterButton(GroupNoticesPanelLayout.prevButton, "PREV", state.page <= 0)
        drawFooterButton(GroupNoticesPanelLayout.backButton, "BACK", false)
        drawFooterButton(GroupNoticesPanelLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)
    }

    // The status line, centred at the bottom — red when it is an error.
    // A long status steps down a size so it fits whole
    // (step 271): the sent confirmation carries the
    // notice subject the wearer typed, which no cap
    // bounds, far past the 85 chars status type holds
    // at the default panel, and clipping to the centred
    // prefix lost the subject's tail — exactly what a
    // confirmation exists to show. There is no free row
    // under the status to wrap onto, so the smaller
    // glyphs centre vertically in the old line height; a
    // short status draws exactly as before. A status
    // longer than even scale 1 holds (170 at the default
    // panel) still clips to its prefix at the draw.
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
