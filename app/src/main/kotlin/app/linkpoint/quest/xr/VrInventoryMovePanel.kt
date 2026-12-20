package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 40 — the move-folder picker view
 * (docs/M6-INVENTORY.md).
 *
 * Pure Kotlin, no Android imports: the inventory view's
 * MOVE button arms the move ([InventoryMove]) and a tap on
 * an item row picks it up — this picker opens, and the
 * wearer picks the destination folder: tapping a row moves
 * the item there through the region connect's
 * `moveInventoryItem` (reliable MoveInventoryItem, Low 268,
 * carrying the picked item's id and the row's folder id —
 * the name never rides the message, so a rename between
 * the pick and the tap moves the right item) and the
 * view's status reports the send. BACK closes it back to
 * the inventory view without moving — the pick stands, so
 * the wearer can pick a different folder instead of
 * starting over.
 *
 * The list is every folder the inventory knows
 * ([moveFolders]) over the list layout's nine rows a page,
 * so PREV / NEXT walk them; a page past either end
 * clamps, never reads past the list, and a disabled PREV /
 * NEXT draws dimmed ([BUTTON_FILL_BUSY], the offer view's
 * dimmed-button idiom) so the wearer sees it does nothing
 * before tapping it. The title carries the page ("MOVE TO
 * (2/3)") because the status line belongs to the move
 * result, not the paging. A picker with no folders at all
 * reads "NO FOLDERS YET" — an inventory with a root but no
 * folders to move into is a state the wearer can tell
 * apart from a broken panel. A send with nowhere to go
 * ("NOT CONNECTED") leaves the picker open with the
 * refusal on its status line, so the wearer retries from
 * the same row instead of losing it.
 *
 * FILTER (M6, step 226 — docs/M6-MOVE-FOLDER-
 * FILTER.md; the copy picker joined at step 227 —
 * docs/M6-COPY-FOLDER-FILTER.md): the band between
 * the rows and the footer was wholly free, so
 * FILTER holds it full width, narrowing the move
 * picker by the displayed folder label, lit while
 * a query stands. This state + renderer are
 * SHARED with the copy-folder, task move/copy,
 * notice-attachment and profile / first-life
 * picture pickers, so the filter is gated:
 * [MoveFolderPanelState.showFilter] defaults off
 * and each picker sets it as its filter lands
 * (move, copy, task destination, notice-attach,
 * at step 230 the picture pickers, and at step
 * 350 the link destination picker last) —
 * a mode that does not set it stays exact
 * — and the move picker wraps the shared hit test
 * in its own [MoveFolderFilterPanelLayout] /
 * [MoveFolderFilterHit], checking its own FILTER
 * rect first and mapping the shared hits for
 * everything else, so [MoveFolderPanelLayout.hitAt]
 * and [MoveFolderHit] are untouched and the band
 * stays no-hit for every other picker. The picker
 * has no sub-visit — a row tap moves and closes, a
 * refused move leaves it open on the narrowed
 * list — so the query stands until BACK, the move,
 * the panel close or a fresh login.
 *
 * Honesty rules: the picker lists destination folders and
 * nothing else — the item's own folder never appears as a
 * row, and a tap sends the tapped row's folder id, never a
 * guessed one; the rows are read from the live inventory
 * each frame, so a fetch landing while the view is open
 * fills its rows at once.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One snapshot of the move-folder picker, as the panel
 * draws it. [rows] is the visible slice of the folder
 * list ([moveFolderPageRows]); [page] / [pageCount] drive
 * the PREV / NEXT dimming; [hover] is the loop thread's
 * live hover; [status] is the one-line confirmation /
 * refusal shown at the bottom. [title] is the picker's
 * title — "MOVE TO" for the move picker (M6 step 40),
 * "COPY TO" for the copy picker (M6 step 44), which reuses
 * this shape: the same layout, the same hit test, the same
 * nine rows a page, only the verb changes. [emptyText] is
 * what an empty list reads — "NO FOLDERS YET" for the
 * folder pickers; the notice-attachment picker (M6, step
 * 62) lists a folder's entries, so it says "EMPTY FOLDER"
 * instead, and a folder with nothing in it is not a
 * folder with nowhere to move to.
 */
data class MoveFolderPanelState(
    val title: String = "MOVE TO",
    val rows: List<MoveFolderRow> = emptyList(),
    val page: Int = 0,
    val pageCount: Int = 1,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    val emptyText: String = "NO FOLDERS YET",
    /**
     * Whether FILTER draws at all (step 226 —
     * docs/M6-MOVE-FOLDER-FILTER.md; copy picker
     * step 227, task destination step 228,
     * notice-attach step 229): default off, set
     * only by the inventory move, copy, task
     * destination, notice-attach, (step 230)
     * profile / first-life picture and (step 350)
     * link destination pickers — every
     * mode sharing this state now sets it, so the
     * gate is what keeps a mode that does not set
     * it exact: no FILTER, no title counts,
     * [emptyText] unchanged — whatever the fields
     * below hold.
     */
    val showFilter: Boolean = false,
    /**
     * The filter query standing (step 226 move,
     * step 227 copy, step 228 task, step 229
     * notice-attach, step 230 picture, step 350
     * link): blank is
     * no filter.
     * Non-blank (and [showFilter] on), [rows] is one page of the
     * [matchedCount] matches against the
     * [listedCount]-row listed list, FILTER draws
     * lit, the title carries matches against the
     * listed count, and an empty match reads
     * "NO MATCHES".
     */
    val filterQuery: String = "",
    /** The listed list's count (step 226) — the whole folder list before filtering. */
    val listedCount: Int = rows.size,
    /** The matches' count (step 226) — [rows] is one page of them; the whole listed list unfiltered. */
    val matchedCount: Int = listedCount,
) {
    // The title, folder rows, status,
    // empty text and typed filter query
    // never ride a toString (M6 step 511).
    override fun toString(): String =
        "MoveFolderPanelState(title=<redacted>, " +
            "rows=<redacted:${rows.size}>, page=$page, " +
            "pageCount=$pageCount, hover=$hover, " +
            "status=<redacted>, statusError=$statusError, " +
            "emptyText=<redacted>, " +
            "showFilter=$showFilter, " +
            "filterQuery=<redacted>, " +
            "listedCount=$listedCount, " +
            "matchedCount=$matchedCount)"
}

/** One hit of the move-folder picker — a folder row (by visible index) or a footer button. */
sealed interface MoveFolderHit {
    /** A tap on the [index]-th visible folder row — moves the picked item there. */
    data class FolderRow(val index: Int) : MoveFolderHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : MoveFolderHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : MoveFolderHit
    /** BACK — closes the picker back to the inventory view. */
    object Back : MoveFolderHit
}

/**
 * The picker's hit test — the landmark picker's layout,
 * shared by design: the same 1024×512 panel, the same
 * nine rows at 28 px pitch, the same BACK rect, so the
 * lists can never drift. PREV and NEXT flank BACK in the
 * same footer band. The hit type is the picker's own
 * ([MoveFolderHit]) so the activity's `when` reads as a
 * move, not a landmark.
 */
object MoveFolderPanelLayout {
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * The picker hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). The footer
     * buttons win over a row — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): MoveFolderHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return MoveFolderHit.Back
        if (prevButton.contains(u, v)) return MoveFolderHit.Prev
        if (nextButton.contains(u, v)) return MoveFolderHit.Next
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        return MoveFolderHit.FolderRow(row)
    }
}

/** The longest move-folder-filter query the keyboard takes (step 226 — docs/M6-MOVE-FOLDER-FILTER.md): the longest entry name, the give-recipient filter's cap. */
const val MOVE_FOLDER_FILTER_MAX_LENGTH: Int = 63

/**
 * The folder rows narrowed to [query] (step
 * 226): the picker already pages nine rows a page
 * (step 40) but had no filter, so finding one
 * folder among many meant paging through all of
 * it. A blank query is the identity — the whole
 * list, the sorted order untouched. Otherwise
 * the query is trimmed and matched
 * case-insensitively as a substring of exactly
 * what the row displays: the label — the name,
 * with the parent riding a shared name ("NAME —
 * in PARENT", so "in parent" narrows too) and
 * the root reading "INVENTORY". The folder id is
 * never a haystack. Order preserved. Purely
 * local: no wire, no re-fetch.
 */
fun moveFolderFilter(
    rows: List<MoveFolderRow>,
    query: String,
): List<MoveFolderRow> {
    val needle = query.trim()
    if (needle.isEmpty()) return rows
    return rows.filter { row -> row.label.contains(needle, ignoreCase = true) }
}

/** What a tap on the FILTER button means (step 226). */
sealed interface MoveFolderFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : MoveFolderFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : MoveFolderFilterTap
}

/**
 * One FILTER tap, gated (step 226): with no query
 * standing the keyboard opens (draft blank); with
 * one standing the tap clears it and the whole
 * list returns — the arms' toggle, so clearing
 * never means backspacing a query away. DONE on
 * the keyboard with a blank draft clears the same
 * way ([moveFolderFilterApply]).
 */
fun moveFolderFilterTap(query: String): MoveFolderFilterTap =
    if (query.isBlank()) MoveFolderFilterTap.OpenKeyboard
    else MoveFolderFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 226):
 * the draft trimmed, capped at
 * [MOVE_FOLDER_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun moveFolderFilterApply(draft: String): String =
    draft.trim().take(MOVE_FOLDER_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 226) — the query and the match count against
 * the whole listed list; a blank query (the
 * clear) reads empty.
 */
fun moveFolderFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * The move picker's title: [base] ("MOVE TO"),
 * with its page when there is more than one —
 * the step-40 shape. Filtered (step 226), the
 * count is matches against the listed list —
 * "(3/40)", even at zero matches — before the
 * page, so a filtered list never reads as the
 * whole picker. The counts' longest realistic
 * form, "(255/255) (29/29)", is 18 chars after
 * "MOVE TO", inside the title's 42-character
 * clip at 1024 wide. The renderer calls this
 * with a blank query for every mode but the
 * move picker, so their titles stay exact.
 */
fun moveFolderTitle(
    base: String,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String {
    val count = if (filterQuery.isNotBlank()) " ($matchedCount/$listedCount)" else ""
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "$base$count$paging"
}

/** One hit of the move-folder picker with its filter — a folder row (by visible index), FILTER, or a footer button (step 226). */
sealed interface MoveFolderFilterHit {
    /** A tap on the [index]-th visible folder row — moves the picked item there. */
    data class FolderRow(val index: Int) : MoveFolderFilterHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : MoveFolderFilterHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : MoveFolderFilterHit
    /** BACK — closes the picker back to the inventory view. */
    object Back : MoveFolderFilterHit
    /** FILTER — opens the keyboard for a query, or clears the standing one (M6, step 226). */
    object Filter : MoveFolderFilterHit
}

/**
 * The move picker's own hit test (step 226) —
 * the shared-renderer trap avoided by
 * construction: the rows and footer are shared
 * with the copy, task move/copy,
 * notice-attachment and picture pickers, but
 * FILTER is the move picker's alone, so
 * [MoveFolderPanelLayout.hitAt] and
 * [MoveFolderHit] stay untouched and every other
 * picker keeps its exact hits (the free band
 * stays no-hit for them). Here the FILTER rect
 * is checked first and every other hit maps from
 * the shared test, so the lists still can never
 * drift.
 */
object MoveFolderFilterPanelLayout {
    /**
     * FILTER — full width in the free band between
     * the rows and the footer (M6, step 226): the
     * rows end at y 0.586 and the footer sits at
     * y 0.7656, so the band at y 0.6641..0.75 sits
     * in the gap with room either side, wholly
     * free before this step.
     */
    val filterButton = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)

    /**
     * The picker hit at a click's UV, or null when
     * the click lands on no hit (title, gaps,
     * status line). A non-finite UV is no hit,
     * never a crash — the shared test's rule,
     * kept here before the FILTER check.
     */
    fun hitAt(u: Float, v: Float): MoveFolderFilterHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (filterButton.contains(u, v)) return MoveFolderFilterHit.Filter
        return when (val hit = MoveFolderPanelLayout.hitAt(u, v)) {
            null -> null
            MoveFolderHit.Back -> MoveFolderFilterHit.Back
            MoveFolderHit.Prev -> MoveFolderFilterHit.Prev
            MoveFolderHit.Next -> MoveFolderFilterHit.Next
            is MoveFolderHit.FolderRow -> MoveFolderFilterHit.FolderRow(hit.index)
        }
    }
}

/**
 * Renders the move-folder picker into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view, the inventory
 * view, the point picker and the landmark picker, so the
 * upload swizzles R↔B for a BGRA runtime exactly like the
 * copy does. [width] / [height] must be positive (a
 * programming error throws); any size works — the layout
 * is fractional, the font scales with the height.
 *
 * One row per folder — the folder's label, bright, because
 * every row moves when tapped. The footer carries PREV /
 * BACK / NEXT: PREV draws dimmed on the first page and
 * NEXT on the last, so a button that does nothing says so
 * before it is tapped. A row longer than the list area
 * steps down a size so it fits whole (step 299); a status
 * longer than the panel clips to its centred prefix.
 */
fun renderMoveFolderPanelPixels(
    state: MoveFolderPanelState,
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

    // Title, centred — the picker's title ("MOVE TO" or
    // "COPY TO", M6 step 44), with the matches against
    // the listed list when a folder filter stands (step
    // 226/227, gated on showFilter so every other mode's
    // title stays exact) and the page when there is
    // more than one, fitted to the panel (step 336),
    // so a long title never draws off the
    // panel's edge.
    val title = moveFolderTitle(
        state.title, state.page, state.pageCount,
        if (state.showFilter) state.filterQuery else "",
        state.matchedCount, state.listedCount,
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

    // The folder rows: one row each, all bright — every row
    // moves when tapped. A picker with no folders reads its
    // [emptyText] — "NO FOLDERS YET" for the folder
    // pickers, "EMPTY FOLDER" for the notice-attachment
    // picker (M6, step 62) — an inventory with nothing to
    // move into, or a folder with nothing in it, is a
    // state, not a broken panel.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.rows.isEmpty()) {
        // No rows: an empty folder-filter match reads
        // "NO MATCHES" (step 226/227/228/229/230) — never the mode's
        // [emptyText] ("NO FOLDERS YET" stays the
        // no-folders state; a query standing over an
        // emptied list, listedCount 0, still reads
        // it, because no folder is there to match).
        // Gated on showFilter: the other modes read
        // their emptyText exactly as before.
        drawText(
            pixels, width, height,
            if (state.showFilter && state.filterQuery.isNotBlank() && state.listedCount > 0) {
                "NO MATCHES"
            } else {
                state.emptyText
            },
            lineScale,
            lx, ly + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        state.rows.take(MOVE_FOLDER_PICKER_VISIBLE_ROWS).forEachIndexed { i, row ->
            val text = row.label
            // A long folder row fits whole (step 299):
            // the list holds only 77 chars at line type
            // at the default panel, while a folder name
            // plus its parent disambiguation (" — in
            // <parent>") runs well past that, so the
            // parent — the part that tells two same-named
            // folders apart — clipped off the end. The
            // names are the grid's own uncapped text.
            // The row steps down via centredTextScale
            // from base type 2, capped at that scale's
            // span, vertically centred in its pitch; a
            // row of 77 or fewer draws exactly as
            // before, and a longer row clips only at
            // the scale-1 floor (154 held). This state
            // + renderer are shared with the copy, task
            // destination, notice-attach and picture
            // pickers, whose rows carry the same
            // uncapped names, so they fit whole too.
            val rowScale = centredTextScale(text, lw, height, 2)
            val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
            drawText(
                pixels, width, height,
                text.take(centredTitleMaxChars(lw, rowScale)),
                rowScale, lx, y, VALUE_TEXT,
            )
        }
    }

    // The footer: PREV / BACK / NEXT. A button past its end
    // draws dimmed ([BUTTON_FILL_BUSY], the offer view's
    // dimmed-button idiom); a hovered live button wears the
    // hover fill + outline.
    fun drawFooterButton(rect: PanelRect, label: String, dimmed: Boolean) {
        val (bx, by, bw, bh) = intArrayOf(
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
    drawFooterButton(MoveFolderPanelLayout.prevButton, "PREV", state.page <= 0)
    drawFooterButton(MoveFolderPanelLayout.backButton, "BACK", false)
    drawFooterButton(MoveFolderPanelLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)

    // FILTER (M6, step 226 move, step 227 copy,
    // step 228 task, step 229 notice-attach,
    // step 230 picture): full
    // width in the free band, lit while a query
    // stands, so the wearer sees it without reading
    // the status line; a hovered button wears the
    // hover fill + outline. Gated on showFilter — the
    // every picker sharing this state now sets it;
    // a mode that does not draws nothing here,
    // pixels exact.
    if (state.showFilter) {
        val (fx, fy, fw, fh) = intArrayOf(
            (MoveFolderFilterPanelLayout.filterButton.x * width).toInt(),
            (MoveFolderFilterPanelLayout.filterButton.y * height).toInt(),
            (MoveFolderFilterPanelLayout.filterButton.w * width).toInt(),
            (MoveFolderFilterPanelLayout.filterButton.h * height).toInt(),
        )
        val filterHovered = state.hover?.let {
            MoveFolderFilterPanelLayout.filterButton.contains(it.u, it.v)
        } ?: false
        fillRect(
            pixels, width, height, fx, fy, fw, fh,
            if (state.filterQuery.isNotBlank() || filterHovered) BUTTON_FILL_HOVER else BUTTON_FILL,
        )
        if (filterHovered) {
            drawRectOutline(pixels, width, height, fx, fy, fw, fh, pxScale(2, height), HOVER_OUTLINE)
        }
        val filterY = fy + (fh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "FILTER", valueScale, fx + fw / 2, filterY, BUTTON_TEXT)
    }

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 319): this shared picker
    // status embeds uncapped text (FILTER quotes the
    // query; move / copy / picture confirmations name
    // the item and folder), while status type holds
    // only 85 chars at the default panel, so the tail
    // clipped. The line steps down via
    // centredTextScale from base type 2 over the
    // full panel width, capped at that scale's span,
    // vertically centred on the status row; a line
    // of 85 or fewer draws exactly as before, and a
    // longer line clips only at the scale-1 floor
    // (170 held), as the script-dialog status already
    // does (step 318).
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
