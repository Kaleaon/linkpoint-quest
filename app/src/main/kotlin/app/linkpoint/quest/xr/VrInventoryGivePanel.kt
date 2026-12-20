package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 45 — the give-recipient picker view
 * (docs/M6-INVENTORY.md).
 *
 * Pure Kotlin, no Android imports: the inventory view's
 * GIVE button arms the give ([InventoryGive]) and a tap on
 * an item row picks it up — this picker opens, and the
 * wearer picks the resident who gets it: tapping a row
 * sends the gift through the region connect's
 * `giveInventoryItem` (a reliable ImprovedInstantMessage,
 * dialog 4, carrying the picked item's name and its
 * asset-type + id bucket — the id never rides a label, so
 * a rename between the pick and the tap gives the right
 * item to the right resident) and the view's status
 * reports the send. BACK closes it back to the inventory
 * view without giving — the pick stands, so the wearer
 * can pick a different resident instead of starting over.
 *
 * The list is the nearby residents ([giveRecipients]) over
 * the list layout's nine rows a page, so PREV / NEXT walk
 * them; a page past either end clamps, never reads past
 * the list, and a disabled PREV / NEXT draws dimmed
 * ([BUTTON_FILL_BUSY], the offer view's dimmed-button
 * idiom) so the wearer sees it does nothing before
 * tapping it. The title carries the page ("GIVE TO
 * (2/3)") because the status line belongs to the give
 * result, not the paging. A picker with nobody nearby
 * reads "NO RESIDENTS NEARBY" — an empty region is a
 * state the wearer can tell apart from a broken panel. A
 * send with nowhere to go ("NOT CONNECTED") leaves the
 * picker open with the refusal on its status line, so the
 * wearer retries from the same row instead of losing it.
 *
 * The picker reuses the move-folder picker's layout
 * (the same 1024×512 panel, the same nine rows at
 * 28 px pitch, the same footer rects, so the lists
 * can never drift). Its rows are residents, not
 * folders, so it carries its own state + renderer: the
 * row label is the resident's name with the distance
 * ("NAME (12 m)"), bright — every row gives when tapped.
 *
 * FILTER (M6, step 225 — docs/M6-GIVE-RECIPIENT-
 * FILTER.md): the band between the rows and the
 * footer was wholly free, so FILTER holds it full
 * width, narrowing the picker by the displayed
 * recipient label (the distance rides the label,
 * so "(12 m)" narrows too), lit while a query
 * stands. The shared-layout trap is avoided by
 * construction: `MoveFolderPanelLayout.hitAt` and
 * `MoveFolderHit` are untouched — the move, copy
 * and notice-attachment pickers keep their exact
 * hits — and this picker wraps them in its own
 * [GiveRecipientPanelLayout] / [GiveRecipientHit],
 * checking its own FILTER rect first and mapping
 * the shared hits for everything else. The picker
 * has no sub-visit — a row tap gives and closes, a
 * refused give leaves it open on the narrowed
 * list — so the query stands until BACK, the give,
 * the panel close or a fresh login.
 *
 * Honesty rules: the picker lists nearby residents and
 * nothing else — our own avatar never appears as a row,
 * and a tap sends the tapped row's agent id, never a
 * guessed one; the rows are read from the live presence
 * each frame, so a resident walking in or out, or a name
 * resolving, moves their row at once.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many recipients the picker shows per page — the move-folder picker's nine, shared by design. */
const val GIVE_RECIPIENT_PICKER_VISIBLE_ROWS: Int = MOVE_FOLDER_PICKER_VISIBLE_ROWS

/**
 * One snapshot of the give-recipient picker, as the panel
 * draws it. [rows] is the visible slice of the recipient
 * list ([giveRecipientPageRows]); [page] / [pageCount]
 * drive the PREV / NEXT dimming; [hover] is the loop
 * thread's live hover; [status] is the one-line
 * confirmation / refusal shown at the bottom. The title is
 * always "GIVE TO" — the picker has one verb.
 */
data class GiveRecipientPanelState(
    val rows: List<GiveRecipientRow> = emptyList(),
    val page: Int = 0,
    val pageCount: Int = 1,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /**
     * The give-recipient filter query standing
     * (step 225 — docs/M6-GIVE-RECIPIENT-
     * FILTER.md): blank is no filter. Non-blank,
     * [rows] is one page of the [matchedCount]
     * matches against the [listedCount]-row
     * listed list, FILTER draws lit, the title
     * carries matches against the listed count,
     * and an empty match reads "NO MATCHES".
     */
    val filterQuery: String = "",
    /** The listed list's count (step 225) — the whole recipient list before filtering. */
    val listedCount: Int = rows.size,
    /** The matches' count (step 225) — [rows] is one page of them; the whole listed list unfiltered. */
    val matchedCount: Int = listedCount,
) {
    // The recipient rows, status and typed
    // filter query never ride a toString
    // (M6 step 511).
    override fun toString(): String =
        "GiveRecipientPanelState(" +
            "rows=<redacted:${rows.size}>, page=$page, " +
            "pageCount=$pageCount, hover=$hover, " +
            "status=<redacted>, statusError=$statusError, " +
            "filterQuery=<redacted>, " +
            "listedCount=$listedCount, " +
            "matchedCount=$matchedCount)"
}

/**
 * The rows on one page — the page clamped into range, so
 * a stale page (a picker left open across a feed that
 * shrank the list, or a tap racing a page turn) never
 * reads past the list. A negative page reads as the
 * first, one past the end as the last.
 */
fun giveRecipientPageRows(rows: List<GiveRecipientRow>, page: Int): List<GiveRecipientRow> {
    val count = giveRecipientPageCount(rows)
    val safe = page.coerceIn(0, count - 1)
    val from = safe * GIVE_RECIPIENT_PICKER_VISIBLE_ROWS
    val to = minOf(from + GIVE_RECIPIENT_PICKER_VISIBLE_ROWS, rows.size)
    return rows.subList(from, to)
}

/**
 * How many pages the recipient list spans — at least one,
 * so the title never reads "(0/0)" and the footer never
 * divides by nothing.
 */
fun giveRecipientPageCount(rows: List<GiveRecipientRow>): Int {
    val count = (rows.size + GIVE_RECIPIENT_PICKER_VISIBLE_ROWS - 1) / GIVE_RECIPIENT_PICKER_VISIBLE_ROWS
    return maxOf(count, 1)
}

/** The longest give-recipient-filter query the keyboard takes (step 225 — docs/M6-GIVE-RECIPIENT-FILTER.md): the longest entry name, the attachment-point filter's cap. */
const val GIVE_RECIPIENT_FILTER_MAX_LENGTH: Int = 63

/**
 * The recipient rows narrowed to [query] (step
 * 225): the picker already pages nine rows a page
 * (step 45) but had no filter, so finding one
 * resident in a crowd meant paging through all of
 * it. A blank query is the identity — the whole
 * list, the nearest-first order untouched.
 * Otherwise the query is trimmed and matched
 * case-insensitively as a substring of exactly
 * what the row displays: the label — the name
 * with the distance ("NAME (12 m)"), so "(12 m)"
 * narrows to that distance and a bare "12" also
 * catches "(120 m)". The agent id is never a
 * haystack. Order preserved. Purely local: no
 * wire, no re-fetch.
 */
fun giveRecipientFilter(
    rows: List<GiveRecipientRow>,
    query: String,
): List<GiveRecipientRow> {
    val needle = query.trim()
    if (needle.isEmpty()) return rows
    return rows.filter { row -> row.label.contains(needle, ignoreCase = true) }
}

/** What a tap on the FILTER button means (step 225). */
sealed interface GiveRecipientFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : GiveRecipientFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : GiveRecipientFilterTap
}

/**
 * One FILTER tap, gated (step 225): with no query
 * standing the keyboard opens (draft blank); with
 * one standing the tap clears it and the whole
 * list returns — the arms' toggle, so clearing
 * never means backspacing a query away. DONE on
 * the keyboard with a blank draft clears the same
 * way ([giveRecipientFilterApply]).
 */
fun giveRecipientFilterTap(query: String): GiveRecipientFilterTap =
    if (query.isBlank()) GiveRecipientFilterTap.OpenKeyboard
    else GiveRecipientFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 225):
 * the draft trimmed, capped at
 * [GIVE_RECIPIENT_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun giveRecipientFilterApply(draft: String): String =
    draft.trim().take(GIVE_RECIPIENT_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 225) — the query and the match count against
 * the whole listed list; a blank query (the
 * clear) reads empty.
 */
fun giveRecipientFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * The picker's title: "GIVE TO", with its page
 * when there is more than one — the step-45
 * shape. Filtered (step 225), the count is
 * matches against the listed list — "(3/40)",
 * even at zero matches — before the page, so a
 * filtered list never reads as the whole picker.
 * The counts' longest realistic form,
 * "(255/255) (29/29)", is 18 chars after "GIVE
 * TO", inside the title's 42-character clip at
 * 1024 wide.
 */
fun giveRecipientTitle(
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String {
    val count = if (filterQuery.isNotBlank()) " ($matchedCount/$listedCount)" else ""
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "GIVE TO$count$paging"
}

/** One hit of the give-recipient picker — a recipient row (by visible index), FILTER, or a footer button. */
sealed interface GiveRecipientHit {
    /** A tap on the [index]-th visible recipient row — gives the picked item to them. */
    data class RecipientRow(val index: Int) : GiveRecipientHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : GiveRecipientHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : GiveRecipientHit
    /** BACK — closes the picker back to the inventory view. */
    object Back : GiveRecipientHit
    /** FILTER — opens the keyboard for a query, or clears the standing one (M6, step 225). */
    object Filter : GiveRecipientHit
}

/**
 * The give picker's own hit test (step 225) —
 * the shared-layout trap avoided by construction:
 * the rows and footer are the move-folder
 * picker's, shared by design, but FILTER is this
 * picker's alone, so [MoveFolderPanelLayout.hitAt]
 * and [MoveFolderHit] stay untouched and the
 * move, copy and notice-attachment pickers keep
 * their exact hits (the free band stays no-hit
 * for them). Here the FILTER rect is checked
 * first and every other hit maps from the shared
 * test, so the lists still can never drift.
 */
object GiveRecipientPanelLayout {
    /**
     * FILTER — full width in the free band between
     * the rows and the footer (M6, step 225): the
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
    fun hitAt(u: Float, v: Float): GiveRecipientHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (filterButton.contains(u, v)) return GiveRecipientHit.Filter
        return when (val hit = MoveFolderPanelLayout.hitAt(u, v)) {
            null -> null
            MoveFolderHit.Back -> GiveRecipientHit.Back
            MoveFolderHit.Prev -> GiveRecipientHit.Prev
            MoveFolderHit.Next -> GiveRecipientHit.Next
            is MoveFolderHit.FolderRow -> GiveRecipientHit.RecipientRow(hit.index)
        }
    }
}

/**
 * Renders the give-recipient picker into RGBA8 pixels, top
 * row first — the same convention as the form, the
 * keyboard, the capture view, the chat view, the IM view,
 * the group view, the offer view, the friend view, the
 * inventory view, the point picker, the landmark picker
 * and the folder pickers, so the upload swizzles R↔B for
 * a BGRA runtime exactly like the copy does. [width] /
 * [height] must be positive (a programming error throws);
 * any size works — the layout is fractional, the font
 * scales with the height.
 *
 * One row per resident — the name with the distance
 * ("NAME (12 m)"), bright, because every row gives when
 * tapped. The footer carries PREV / BACK / NEXT: PREV
 * draws dimmed on the first page and NEXT on the last,
 * so a button that does nothing says so before it is
 * tapped. A row longer than the list area steps down a
 * size so it fits whole (step 300); a status longer than
 * the panel clips to its centred prefix.
 */
fun renderGiveRecipientPanelPixels(
    state: GiveRecipientPanelState,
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

    // Title, centred — "GIVE TO", with the matches
    // against the listed list when a filter stands
    // (step 225) and the page when there is more
    // than one, fitted to the panel (step 336),
    // so a long title never draws off the panel's edge.
    val title = giveRecipientTitle(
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

    // The recipient rows: one row each, all bright — every
    // row gives when tapped. A picker with nobody nearby
    // reads "NO RESIDENTS NEARBY" — an empty region is a
    // state, not a broken panel.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.rows.isEmpty()) {
        // No rows: an empty match reads "NO MATCHES"
        // (step 225) — never "NO RESIDENTS NEARBY",
        // which stays the nobody-nearby state; a
        // query standing over an emptied region
        // (listedCount 0) still reads the latter,
        // because nobody is there to match.
        drawText(
            pixels, width, height,
            if (state.filterQuery.isNotBlank() && state.listedCount > 0) "NO MATCHES"
            else "NO RESIDENTS NEARBY",
            lineScale,
            lx, ly + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        state.rows.take(GIVE_RECIPIENT_PICKER_VISIBLE_ROWS).forEachIndexed { i, row ->
            val text = row.label
            // A long give row fits whole (step 300):
            // the list holds only 77 chars at line type
            // at the default panel, while a resident's
            // display name plus its distance (" (12 m)")
            // runs well past that, so the distance — the
            // part that tells two same-named residents
            // apart, before tapping one and giving the
            // item to the wrong resident — clipped off
            // the end. The name is the grid's own
            // uncapped text. The row steps down via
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

    // FILTER (M6, step 225): full width in the free
    // band, lit while a query stands, so the wearer
    // sees it without reading the status line; a
    // hovered button wears the hover fill + outline.
    // This picker's own rect — the move/copy
    // pickers draw nothing here.
    val (fx, fy, fw, fh) = intArrayOf(
        (GiveRecipientPanelLayout.filterButton.x * width).toInt(),
        (GiveRecipientPanelLayout.filterButton.y * height).toInt(),
        (GiveRecipientPanelLayout.filterButton.w * width).toInt(),
        (GiveRecipientPanelLayout.filterButton.h * height).toInt(),
    )
    val filterHovered = state.hover?.let { GiveRecipientPanelLayout.filterButton.contains(it.u, it.v) } ?: false
    fillRect(
        pixels, width, height, fx, fy, fw, fh,
        if (state.filterQuery.isNotBlank() || filterHovered) BUTTON_FILL_HOVER else BUTTON_FILL,
    )
    if (filterHovered) {
        drawRectOutline(pixels, width, height, fx, fy, fw, fh, pxScale(2, height), HOVER_OUTLINE)
    }
    val filterY = fy + (fh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "FILTER", valueScale, fx + fw / 2, filterY, BUTTON_TEXT)

    // The status line, centred at the bottom — red
    // when it is an error. It fits whole (step 323):
    // the recipient filter status quotes the typed query (up to 63 chars) with the matched / listed counts,
    // while status type holds only 85 chars at the
    // default panel, so a long query's counts tail
    // clipped. The line steps down via
    // centredTextScale from base type 2 over the full
    // panel width, capped at that scale's span,
    // vertically centred on the status row; a line of
    // 85 or fewer draws exactly as before, and a
    // longer line clips only at the scale-1 floor
    // (170 held), as the inspector status already
    // does (step 322).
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
