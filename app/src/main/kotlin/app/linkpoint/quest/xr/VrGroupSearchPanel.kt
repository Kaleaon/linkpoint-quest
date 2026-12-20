package app.linkpoint.quest.xr

import java.util.UUID
import kotlin.math.max

/**
 * M6 parity, step 117 — the group directory search view
 * (docs/M6-GROUP-SEARCH.md).
 *
 * Pure Kotlin, no Android imports: the search view the
 * membership list's SEARCH button opens — a sub-view of
 * the membership view (the membership list stays open
 * underneath, like the lure view over the teleport view).
 * The view shows the grid's answer to a group-directory
 * search (DirFindQuery, Low 31, flags GROUPS = 16): one
 * row per result — the group's name with its member
 * count — paged at nine rows, the list layout's nine,
 * with PREV / BACK / NEXT in the footer band, the
 * membership list's footer shape. A row tap arms the
 * join for that group (" (JOIN?)"); a second tap on the
 * same row sends the JoinGroupRequest. A row for a group
 * the wearer is already in draws dim and never arms —
 * the membership list is the authority, and the row says
 * so (" (MEMBER)").
 *
 * The panel is the same quad swapchain, the same panel
 * geometry, the same laser + trigger-click pointer as the
 * form, the keyboard, the capture view, the chat view, the
 * IM view, the group view, the offer view, the friend view
 * and the inventory view — no native change rides this step.
 *
 * Honesty rules: the list is the grid's last answer, read
 * each frame — a reply landing while the view is open
 * replaces the rows at once, and a row whose group left
 * the answer falls back to nothing, never a dead join. A
 * join landing while the view is open marks its row at
 * once (" (JOINING)" while the grid's answer is in
 * flight, "JOINED <name>" on the status line when it
 * answers success); a refused join ("CANNOT JOIN -
 * <name>") leaves the row standing to retry. The empty
 * states are the search's own: "SEARCHING..." while the
 * reply is out, "NO GROUPS FOUND" when the grid
 * answered with none. The list filters locally (step
 * 236 — docs/M6-GROUP-SEARCH-FILTER.md): FILTER takes the free
 * band between the rows and the footer, narrows the
 * grid's answer by the displayed row, and never re-asks
 * the grid.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many search results one page of the list shows — the list layout's nine rows. */
const val GROUP_SEARCH_PANEL_VISIBLE_ROWS: Int = 9

/** One search-result row, as the panel draws it: the group id, its name, its member count, and the marks the row stands in. */
data class GroupSearchRow(
    val id: UUID,
    val displayName: String,
    val memberCount: Int,
    /** True when the wearer is already in this group — the row draws dim and never arms. */
    val isMember: Boolean = false,
    /** True when the join arm is live for this group — the row reads " (JOIN?)". */
    val joinPending: Boolean = false,
    /** True when the grid's answer to joining this group is in flight — the row reads " (JOINING)". */
    val joining: Boolean = false,
) {
    // M6 step 521: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "GroupSearchRow(id=$id, displayName=<redacted>, " +
            "memberCount=$memberCount, isMember=$isMember, " +
            "joinPending=$joinPending, joining=$joining)"
}

/** One snapshot of the group-search view, as the panel draws it. */
data class GroupSearchPanelState(
    val rows: List<GroupSearchRow> = emptyList(),
    val page: Int = 0,
    val pageCount: Int = 1,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /** True while the grid's answer to the search is out — the rows area reads "SEARCHING...". */
    val searching: Boolean = false,
    /** The standing filter query (step 236) — blank is no filter; lit FILTER while it stands. */
    val filterQuery: String = "",
    /** How many results the filter matched (step 236) — the title's count numerator. */
    val matchedCount: Int = 0,
    /** How many results the grid answered (step 236) — the title's count denominator. */
    val listedCount: Int = 0,
) {
    // The status can embed the typed filter query
    // and the query itself is wearer-typed text:
    // neither rides a toString (M6 step 509). The
    // rows stand as a count; pages and flags stay.
    override fun toString(): String =
        "GroupSearchPanelState(" +
            "rows=<redacted:${rows.size}>, page=$page, " +
            "pageCount=$pageCount, hover=$hover, " +
            "status=<redacted>, " +
            "statusError=$statusError, " +
            "searching=$searching, " +
            "filterQuery=<redacted>, " +
            "matchedCount=$matchedCount, " +
            "listedCount=$listedCount)"
}

/** One hit of the group-search list — a result row (by visible index) or a footer button. */
sealed interface GroupSearchPanelHit {
    /** A tap on the [index]-th visible row — arms the join for that group, or sends it on the confirming second tap. */
    data class Row(val index: Int) : GroupSearchPanelHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : GroupSearchPanelHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : GroupSearchPanelHit
    /** BACK — returns to the membership list. */
    object Back : GroupSearchPanelHit
    /** FILTER — keyboard for a row-text query, or clear the standing one (step 236). */
    object Filter : GroupSearchPanelHit
}

/**
 * The group-search list's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests.
 * The panel is 1024×512 by default (VrPanelGeometry.DEFAULT);
 * the fractions are the 1024×512 pixel layout (the rows at y
 * 48..300 — the IM thread list's area, nine rows at 28 px
 * pitch — PREV / BACK / NEXT at y 392..436, the form's
 * button rect, the status line at y 478), so the layout
 * survives any panel size.
 */
object GroupSearchPanelLayout {
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * FILTER — the list's filter (step 236), full width
     * in the free band between the rows (ending y 300)
     * and the footer (starting y 392): nothing else
     * draws there while the list shows.
     */
    val filterButton = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)

    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). The footer
     * buttons win over a row — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): GroupSearchPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (filterButton.contains(u, v)) return GroupSearchPanelHit.Filter
        if (backButton.contains(u, v)) return GroupSearchPanelHit.Back
        if (prevButton.contains(u, v)) return GroupSearchPanelHit.Prev
        if (nextButton.contains(u, v)) return GroupSearchPanelHit.Next
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        return GroupSearchPanelHit.Row(row)
    }
}

/**
 * Renders the group-search view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view and the inventory
 * view, so the upload swizzles R↔B for a BGRA runtime
 * exactly like the copy does. [width] / [height] must be
 * positive (a programming error throws); any size works —
 * the layout is fractional, the font scales with the height.
 *
 * One row per result — its name with its member count,
 * bright unless the wearer is already in the group or the
 * join is in flight (those rows are inert, so they draw
 * dim, the friends list's read-row idiom) — or the empty
 * hint when the grid answered with none ("NO GROUPS
 * FOUND"), or "SEARCHING..." while the reply is out. The
 * title carries the page ("SEARCH GROUPS (2/3)") when
 * there is more than one. A row longer than the list area
 * clips to its prefix; a status longer than the panel
 * clips to its centred prefix.
 */
fun renderGroupSearchPanelPixels(
    state: GroupSearchPanelState,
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

    // Title, centred — with the page when there is more
    // than one, because the status line belongs to the
    // join result, not the paging.
    val title = groupSearchTitle(
        state.page, state.pageCount,
        state.filterQuery, state.matchedCount, state.listedCount,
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

    // The results: one row each, by the grid's order — or
    // the empty hint when the grid answered with none, or
    // "SEARCHING..." while the reply is out.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.searching) {
        drawTextCentred(
            pixels, width, height, "SEARCHING...", lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else if (state.rows.isEmpty()) {
        // An empty match reads NO MATCHES (step
        // 236), never the grid's NO GROUPS FOUND:
        // the grid answered, the filter narrowed
        // it to nothing.
        val empty = if (state.filterQuery.isNotBlank() && state.listedCount > 0) {
            "NO MATCHES"
        } else {
            "NO GROUPS FOUND"
        }
        drawTextCentred(
            pixels, width, height, empty, lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        val shown = state.rows.take(GROUP_SEARCH_PANEL_VISIBLE_ROWS)
        shown.forEachIndexed { i, row ->
            val text = groupSearchRowText(
                row.displayName, row.memberCount,
                row.isMember, row.joinPending, row.joining,
            )
            // A long group-search row fits whole (step
            // 293): the list holds only 77 chars at line
            // type at the default panel, while a 70-char
            // group name + " (1234 members)" runs to 85, so
            // the name tail and the member count clipped
            // off the end. The name is the grid's own
            // uncapped text. The row steps down via
            // centredTextScale from base type 2, capped
            // at that scale's span, vertically centred in
            // its pitch; a row of 77 or fewer draws
            // exactly as before, and a longer row clips
            // only at the scale-1 floor (154 held).
            val rowScale = centredTextScale(text, lw, height, 2)
            val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
            // A row for a group the wearer is already in, or
            // one whose join is in flight, draws dim: it is
            // inert, so it never reads as tappable. Every
            // other row draws bright: every one of them arms
            // a join.
            val colour = if (row.isMember || row.joining) LABEL_TEXT else VALUE_TEXT
            drawText(
                pixels, width, height,
                text.take(centredTitleMaxChars(lw, rowScale)),
                rowScale, lx, y, colour,
            )
        }
    }

    // The footer: PREV / BACK / NEXT. A button past its
    // end draws dimmed ([BUTTON_FILL_BUSY], the offer
    // view's dimmed-button idiom); a hovered live button
    // wears the hover fill + outline.
    fun drawFooterButton(rect: PanelRect, label: String, dimmed: Boolean, lit: Boolean = false) {
        val (bx, by, bw, bh) = intArrayOf(
            (rect.x * width).toInt(),
            (rect.y * height).toInt(),
            (rect.w * width).toInt(),
            (rect.h * height).toInt(),
        )
        val hovered = !dimmed && state.hover?.let { rect.contains(it.u, it.v) } ?: false
        val fill = when {
            dimmed -> BUTTON_FILL_BUSY
            hovered || lit -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, bx, by, bw, bh, fill)
        if (hovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val labelY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, label, valueScale, bx + bw / 2, labelY, BUTTON_TEXT)
    }
    // FILTER in the free band (step 236), lit
    // while a query stands — the hover fill held
    // on, the other filters' idiom.
    drawFooterButton(
        GroupSearchPanelLayout.filterButton, "FILTER", false,
        lit = state.filterQuery.isNotBlank(),
    )
    drawFooterButton(GroupSearchPanelLayout.prevButton, "PREV", state.page <= 0)
    drawFooterButton(GroupSearchPanelLayout.backButton, "BACK", false)
    drawFooterButton(GroupSearchPanelLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)

    // The status line, centred at the bottom — red
    // when it is an error. It fits whole (step 325):
    // the filter status quotes the typed query (up to 63 chars) with the matched / listed counts,
    // and the join statuses name the group, while
    // status type holds only 85 chars at the default
    // panel, so a long query's counts tail clipped.
    // The line steps down via centredTextScale from
    // base type 2 over the full panel width, capped
    // at that scale's span, vertically centred on the
    // status row; a line of 85 or fewer draws exactly
    // as before, and a longer line clips only at the
    // scale-1 floor (170 held), as the script status
    // already does (step 324).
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
