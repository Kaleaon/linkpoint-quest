package app.linkpoint.quest.xr

import app.linkpoint.core.scene.AttachmentPoint
import kotlin.math.max

/**
 * M6 parity, step 17 — the attachment-point picker
 * (docs/M6-INVENTORY.md, step 17).
 *
 * Pure Kotlin, no Android imports: the tap on an
 * attachable object in the inventory view (step 15) wore
 * it at its default point (0 — its last point, or the
 * right hand when it has none), with no way to choose
 * where it went. Now the tap opens this picker instead —
 * the same quad panel, the same list layout, the same
 * laser + trigger-click pointer as the inventory list —
 * and the wearer picks the point: DEFAULT (the old
 * one-tap wear, point 0) first, then every point in the
 * trunk's 55-point table ([AttachmentPoint.ALL]) by id,
 * HUD points marked "(HUD)" so a body object never lands
 * on the screen by accident. Tapping a point wears the
 * item there through the region connect's `wearAttachment`
 * (RezSingleAttachmentFromInv, Low 395 — it already took
 * the point, step 15) and closes the picker back to the
 * inventory view; BACK closes it without wearing. A tap
 * on an attachment this login already rezzed still
 * detaches it straight from its inventory row (step 15) —
 * the picker is only for wearing, never for taking off,
 * so moving an attachment is detach, tap again, pick the
 * new point.
 *
 * The list is 56 rows — DEFAULT + 55 points — over the
 * list layout's nine rows a page, so seven pages: PREV /
 * NEXT walk them, BACK sits between them in the footer
 * band. A page past either end clamps, never reads past
 * the list, and a disabled PREV / NEXT draws dimmed
 * ([BUTTON_FILL_BUSY], the offer view's dimmed-button
 * idiom) so the wearer sees it does nothing before
 * tapping it. The title carries the page ("POINT FOR
 * <name> (2/7)") because the status line belongs to the
 * wear result, not the paging.
 *
 * Honesty rules: the picker lists the trunk's table and
 * nothing else — a point id the table does not know never
 * appears as a row, and a wear at one is never offered;
 * DEFAULT is point 0, the item's own default, never a
 * guessed point (the base's ViewerSession.rezAttachment
 * doc). The worn map ([VrWear]) already carried the point
 * each item was rezzed at, so the picker fills it in
 * without changing that shape — the row's " (WORN)" mark
 * follows the wear, at whatever point it landed. A wear
 * with nowhere to go ("NOT CONNECTED") leaves the picker
 * open with the refusal on its status line, so the wearer
 * retries from the same point instead of losing it.
 *
 * FILTER (M6, step 224 — docs/M6-ATTACHMENT-POINT-
 * FILTER.md): the band between the rows and the
 * footer was wholly free, so FILTER holds it full
 * width, narrowing the picker by the displayed
 * point label (the "(HUD)" mark rides the label,
 * and DEFAULT reads "DEFAULT (LAST POINT)"), lit
 * while a query stands. The picker has no
 * sub-visit — a row tap wears and closes, a
 * refused wear leaves it open on the narrowed
 * list — so the query stands until BACK, the
 * wear, the panel close or a fresh login.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many point rows the picker shows per page — the list layout's nine rows. */
const val ATTACHMENT_PICKER_VISIBLE_POINTS: Int = 9

/** One row of the picker — a point the wearer can wear at. */
data class AttachmentPointRow(
    /** The point id the wear sends (0 = the item's default point). */
    val pointId: Int,
    /** The row's text: the point's name, or "DEFAULT (LAST POINT)" for point 0. */
    val label: String,
) {
    // The row label never rides a
    // toString (M6 step 515).
    override fun toString(): String =
        "AttachmentPointRow(pointId=$pointId, " +
            "label=<redacted>)"
}

/**
 * The picker's rows, in order: DEFAULT first — the old
 * one-tap wear — then every point in the trunk's
 * 55-point table by id, HUD points marked "(HUD)". The
 * table is the single source of truth, so a point the
 * table does not know never appears as a row.
 */
fun attachmentPointRows(): List<AttachmentPointRow> {
    val rows = ArrayList<AttachmentPointRow>(AttachmentPoint.ALL.size + 1)
    rows += AttachmentPointRow(DEFAULT_ATTACHMENT_POINT, "DEFAULT (LAST POINT)")
    for (point in AttachmentPoint.ALL) {
        val label = if (point.isHud) "${point.name} (HUD)" else point.name
        rows += AttachmentPointRow(point.id, label)
    }
    return rows
}

/** The picker's page count over the rows — 7 pages for 56 rows at 9 per page. */
fun attachmentPointPageCount(): Int = attachmentPointPageCount(attachmentPointRows())

/**
 * The page count over [rows] — the filtered matches
 * when a filter stands (step 224), never less than
 * one, so an empty match still reads as one page.
 */
fun attachmentPointPageCount(rows: List<AttachmentPointRow>): Int {
    val count = (rows.size + ATTACHMENT_PICKER_VISIBLE_POINTS - 1) /
        ATTACHMENT_PICKER_VISIBLE_POINTS
    return maxOf(count, 1)
}

/**
 * The rows on one page — the page clamped into range, so
 * a stale page (a picker left open across a table change
 * that never happens, or a tap racing a page turn) never
 * reads past the list. A negative page reads as the first,
 * one past the end as the last.
 */
fun attachmentPointPageRows(page: Int): List<AttachmentPointRow> =
    attachmentPointPageRows(attachmentPointRows(), page)

/**
 * The rows on one page of [rows] — the filtered
 * matches when a filter stands (step 224) — the
 * page clamped into range the same way, so a
 * stale page never reads past the matches and an
 * empty match reads as no rows.
 */
fun attachmentPointPageRows(
    rows: List<AttachmentPointRow>,
    page: Int,
): List<AttachmentPointRow> {
    val count = attachmentPointPageCount(rows)
    val safe = page.coerceIn(0, count - 1)
    val from = safe * ATTACHMENT_PICKER_VISIBLE_POINTS
    val to = minOf(from + ATTACHMENT_PICKER_VISIBLE_POINTS, rows.size)
    if (from >= rows.size) return emptyList()
    return rows.subList(from, to)
}

/**
 * The name the status line shows for a point id:
 * "DEFAULT" for 0, the table's name for a known point,
 * "POINT <id>" for one the table does not know — never a
 * blank, never a guessed name.
 */
fun attachmentPointDisplayName(pointId: Int): String {
    if (pointId == DEFAULT_ATTACHMENT_POINT) return "DEFAULT"
    return AttachmentPoint.of(pointId)?.name ?: "POINT $pointId"
}

/** The longest attachment-point-filter query the keyboard takes (step 224 — docs/M6-ATTACHMENT-POINT-FILTER.md): the longest entry name, the group-titles filter's cap. */
const val ATTACHMENT_POINT_FILTER_MAX_LENGTH: Int = 63

/**
 * The point rows narrowed to [query] (step 224):
 * the picker already pages nine rows a page (step
 * 17) but had no filter, so finding one point in
 * the 56-row list meant paging through all of it.
 * A blank query is the identity — the whole list,
 * the table order untouched. Otherwise the query
 * is trimmed and matched case-insensitively as a
 * substring of exactly what the row displays:
 * the label — "DEFAULT (LAST POINT)" for point 0,
 * the point's name, and the "(HUD)" mark riding
 * the label on HUD points, so "(HUD)" narrows to
 * the eight HUD points and "default" to the
 * DEFAULT row. The point id is never a haystack.
 * Order preserved. Purely local: no wire, no
 * re-fetch.
 */
fun attachmentPointFilter(
    rows: List<AttachmentPointRow>,
    query: String,
): List<AttachmentPointRow> {
    val needle = query.trim()
    if (needle.isEmpty()) return rows
    return rows.filter { row -> row.label.contains(needle, ignoreCase = true) }
}

/** What a tap on the FILTER button means (step 224). */
sealed interface AttachmentPointFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : AttachmentPointFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : AttachmentPointFilterTap
}

/**
 * One FILTER tap, gated (step 224): with no query
 * standing the keyboard opens (draft blank); with
 * one standing the tap clears it and the whole
 * list returns — the arms' toggle, so clearing
 * never means backspacing a query away. DONE on
 * the keyboard with a blank draft clears the same
 * way ([attachmentPointFilterApply]).
 */
fun attachmentPointFilterTap(query: String): AttachmentPointFilterTap =
    if (query.isBlank()) AttachmentPointFilterTap.OpenKeyboard
    else AttachmentPointFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 224):
 * the draft trimmed, capped at
 * [ATTACHMENT_POINT_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun attachmentPointFilterApply(draft: String): String =
    draft.trim().take(ATTACHMENT_POINT_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 224) — the query and the match count against
 * the whole listed list; a blank query (the
 * clear) reads empty.
 */
fun attachmentPointFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * The picker's title: the item the picker is open
 * for, with its page when there is more than one
 * — so a long list never reads as one page.
 * Filtered (step 224), the count is matches
 * against the listed list — "(8/56)", even at
 * zero matches — before the page, so a filtered
 * list never reads as the whole picker; the
 * step-17 shape is kept unfiltered. The counts'
 * longest form, "(56/56) (7/7)", is 13 chars
 * after the item name; with a full 63-char name
 * the title is 87 chars and steps down to
 * scale 1 to fit whole (step 264).
 */
fun attachmentPointTitle(
    itemName: String,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String {
    val base = "POINT FOR ${itemName.uppercase()}"
    val count = if (filterQuery.isNotBlank()) " ($matchedCount/$listedCount)" else ""
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "$base$count$paging"
}

/**
 * One snapshot of the point picker, as the panel draws
 * it. [title] is the item the picker is open for, with
 * its page ("POINT FOR <name> (2/7)"); [rows] is the
 * visible slice of the point list
 * ([attachmentPointPageRows]); [page] / [pageCount] drive
 * the PREV / NEXT dimming; [hover] is the loop thread's
 * live hover; [status] is the one-line confirmation /
 * refusal shown at the bottom.
 */
data class AttachmentPickerPanelState(
    val title: String = "ATTACH POINT",
    val rows: List<AttachmentPointRow> = emptyList(),
    val page: Int = 0,
    val pageCount: Int = 1,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /**
     * The attachment-point filter query standing
     * (step 224 — docs/M6-ATTACHMENT-POINT-
     * FILTER.md): blank is no filter. Non-blank,
     * [rows] is one page of the [matchedCount]
     * matches against the [listedCount]-row
     * listed list, FILTER draws lit, the title
     * carries matches against the listed count,
     * and an empty match reads "NO MATCHES".
     */
    val filterQuery: String = "",
    /** The listed list's count (step 224) — the whole picker list before filtering. */
    val listedCount: Int = rows.size,
    /** The matches' count (step 224) — [rows] is one page of them; the whole listed list unfiltered. */
    val matchedCount: Int = listedCount,
) {
    // The item title, rows, status and
    // typed filter query never ride a
    // toString (M6 step 515).
    override fun toString(): String =
        "AttachmentPickerPanelState(" +
            "title=<redacted>, " +
            "rows=<redacted:${rows.size}>, " +
            "page=$page, pageCount=$pageCount, " +
            "hover=$hover, status=<redacted>, " +
            "statusError=$statusError, " +
            "filterQuery=<redacted>, " +
            "listedCount=$listedCount, " +
            "matchedCount=$matchedCount)"
}

/** One hit of the point picker — a point row (by visible index) or a footer button. */
sealed interface AttachmentPickerHit {
    /** A tap on the [index]-th visible point row — wears the item at that point. */
    data class PointRow(val index: Int) : AttachmentPickerHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : AttachmentPickerHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : AttachmentPickerHit
    /** BACK — closes the picker without wearing. */
    object Back : AttachmentPickerHit
    /** FILTER — opens the keyboard for a query, or clears the standing one (M6, step 224). */
    object Filter : AttachmentPickerHit
}

/**
 * The picker's hit test — the IM thread list's layout
 * ([ImPanelLayout]), shared by design: the same 1024×512
 * panel, the same nine rows at 28 px pitch, the same BACK
 * rect, so the lists can never drift. PREV and NEXT flank
 * BACK in the same footer band. The hit type is the
 * picker's own ([AttachmentPickerHit]) so the activity's
 * `when` reads as picker, not inventory.
 */
object AttachmentPickerLayout {
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * FILTER — full width in the free band between
     * the rows and the footer (M6, step 224): the
     * rows end at y 0.586 and the footer sits at
     * y 0.7656, so the band at y 0.6641..0.75 sits
     * in the gap with room either side, wholly
     * free before this step. This layout's hit
     * test is the picker's own — no other panel
     * or mode shares it — so the Filter arm
     * changes nothing outside the picker.
     */
    val filterButton = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)

    /**
     * The picker hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). The footer
     * buttons win over a row — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit,
     * never a crash.
     */
    fun hitAt(u: Float, v: Float): AttachmentPickerHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return AttachmentPickerHit.Back
        if (prevButton.contains(u, v)) return AttachmentPickerHit.Prev
        if (nextButton.contains(u, v)) return AttachmentPickerHit.Next
        if (filterButton.contains(u, v)) return AttachmentPickerHit.Filter
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        return AttachmentPickerHit.PointRow(row)
    }
}

/**
 * Renders the point picker into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view and the inventory
 * view, so the upload swizzles R↔B for a BGRA runtime
 * exactly like the copy does. [width] / [height] must be
 * positive (a programming error throws); any size works —
 * the layout is fractional, the font scales with the
 * height.
 *
 * One row per point — the point's name, bright, because
 * every row wears when tapped; DEFAULT reads "DEFAULT
 * (LAST POINT)" and HUD points read "NAME (HUD)". The
 * footer carries PREV / BACK / NEXT: PREV draws dimmed
 * on the first page and NEXT on the last, so a button
 * that does nothing says so before it is tapped. A row
 * longer than the list area clips to its prefix; a long
 * status fits whole at a stepped-down scale (step 317),
 * clipping only at the scale-1 floor.
 */
fun renderAttachmentPickerPixels(
    state: AttachmentPickerPanelState,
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

    // Title, centred — "POINT FOR <item>", with its
    // counts and page. A long item name steps the
    // title down a size so it fits whole (step 264
    // — it used to clip to its 42-char prefix and
    // the counts / page on its tail were lost); a
    // short title draws exactly as before.
    val fittedTitleScale = panelTitleScale(state.title, width, height)
    drawTextCentred(
        pixels, width, height,
        state.title.take(panelTitleMaxChars(width, fittedTitleScale)),
        fittedTitleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The point rows: one row each, all bright — every row
    // wears when tapped.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.rows.isEmpty()) {
        // No rows: an empty match reads "NO MATCHES"
        // (step 224) — the unfiltered list is the
        // fixed 56 rows and never empties, so "NO
        // POINTS" is the unreachable guard, never a
        // filter result wearing the wrong words.
        drawTextCentred(
            pixels, width, height,
            if (state.filterQuery.isNotBlank() && state.listedCount > 0) "NO MATCHES"
            else "NO POINTS",
            lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    }
    val maxChars = max(1, lw / (6 * lineScale))
    state.rows.take(ATTACHMENT_PICKER_VISIBLE_POINTS).forEachIndexed { i, row ->
        val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
        drawText(
            pixels, width, height, row.label.take(maxChars),
            lineScale, lx, y, VALUE_TEXT,
        )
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
    drawFooterButton(AttachmentPickerLayout.prevButton, "PREV", state.page <= 0)
    drawFooterButton(AttachmentPickerLayout.backButton, "BACK", false)
    drawFooterButton(AttachmentPickerLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)

    // FILTER (M6, step 224): full width in the free
    // band, lit while a query stands, so the wearer
    // sees it without reading the status line; a
    // hovered button wears the hover fill + outline.
    val (fx, fy, fw, fh) = intArrayOf(
        (AttachmentPickerLayout.filterButton.x * width).toInt(),
        (AttachmentPickerLayout.filterButton.y * height).toInt(),
        (AttachmentPickerLayout.filterButton.w * width).toInt(),
        (AttachmentPickerLayout.filterButton.h * height).toInt(),
    )
    val filterHovered = state.hover?.let { AttachmentPickerLayout.filterButton.contains(it.u, it.v) } ?: false
    fillRect(
        pixels, width, height, fx, fy, fw, fh,
        if (state.filterQuery.isNotBlank() || filterHovered) BUTTON_FILL_HOVER else BUTTON_FILL,
    )
    if (filterHovered) {
        drawRectOutline(pixels, width, height, fx, fy, fw, fh, pxScale(2, height), HOVER_OUTLINE)
    }
    val filterY = fy + (fh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "FILTER", valueScale, fx + fw / 2, filterY, BUTTON_TEXT)

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 317): the status is the
    // inventory status, embedding uncapped text
    // (FILTER quotes the query, WEARING / MOVED
    // name the item and folder), while status type
    // holds only 85 chars at the default panel, so
    // the tail clipped. The line steps down via
    // centredTextScale from base type 2 over the
    // full panel width, capped at that scale's span,
    // vertically centred on the status row; a line
    // of 85 or fewer draws exactly as before, and a
    // longer line clips only at the scale-1 floor
    // (170 held), as the group-invite status
    // already does (step 316).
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
