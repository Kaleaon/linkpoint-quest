package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 141 — the objects list view from VR
 * (docs/M6-OBJECTS.md).
 *
 * Pure Kotlin, no Android imports: the radar view's
 * OBJECTS button opens this list — the same quad panel,
 * the same nine-row list layout, the same laser +
 * trigger-click pointer as the landmark picker — and the
 * wearer picks an object: tapping a row opens the
 * inspector for it through the activity's
 * `openObjectInspect` (the row's full id — the touch
 * path's open, same id). BACK closes it back to the
 * radar view without inspecting anything. SEARCH opens
 * the Area Search form over the list (M6 step 143,
 * docs/M6-AREA-SEARCH.md) — the name / owner /
 * description filters over this same snapshot, joined to
 * the properties store.
 *
 * The list is the live snapshot, re-read every frame —
 * an object rezzing or leaving moves the rows the frame
 * the feed says so, and a page that empties under the
 * wearer clamps (the activity clamps the page on every
 * render, so a stale page never reads past the list).
 * A row with no full id yet draws dim (LABEL_TEXT, the
 * unresolved resident's idiom) and its tap refuses
 * "NO OBJECT ID" on the status line instead of opening
 * an inspector for an id the shell does not have.
 * The counts line rides the free band between the rows
 * and the footer (the landmark picker's NEW LANDMARK
 * band) — the flat screen's header, centred, so the
 * wearer reads how much world is around them without
 * opening a view for it.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One snapshot of the objects view, as the panel draws
 * it. [rows] is the visible page's slice
 * ([objectsPageRows]); [page] / [pageCount] drive the
 * PREV / NEXT dimming; [header] is the flat screen's
 * counts line; [hover] is the loop thread's live hover;
 * [status] is the one-line confirmation / refusal shown
 * at the bottom.
 */
data class ObjectsPanelState(
    val rows: List<ObjectRow> = emptyList(),
    val page: Int = 0,
    val pageCount: Int = 1,
    val header: String = "",
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
)

/** One hit of the objects view — an object row (by visible index), SEARCH, or a footer button. */
sealed interface ObjectsPanelHit {
    /** A tap on the [index]-th visible object row — opens that object's inspector. */
    data class ObjectRow(val index: Int) : ObjectsPanelHit
    /** SEARCH — opens the Area Search form over the list (M6 step 143). */
    object Search : ObjectsPanelHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : ObjectsPanelHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : ObjectsPanelHit
    /** BACK — closes the list back to the radar view. */
    object Back : ObjectsPanelHit
}

/**
 * The view's hit test — the landmark picker's layout,
 * shared by design: the same 1024×512 panel, the same
 * nine rows at 28 px pitch, the same BACK rect, so the
 * lists can never drift. PREV and NEXT flank BACK in
 * the same footer band. A row past the listed rows is no
 * hit — the click lands on empty list space, never on an
 * object who is not there. A non-finite UV is no hit,
 * never a crash.
 */
object ObjectsPanelLayout {
    /**
     * SEARCH — top-right in the title row, the membership
     * list's SEARCH geometry (M6 step 117: 192×32 px at x
     * 784..976, y 16..48): the footer is full (PREV / BACK /
     * NEXT), so the search lives where the friends list's
     * SEARCH lives — beside the centred title, never over it
     * (the title, "OBJECTS", ends well left of it) — and the
     * hit test checks it before the rows, which start below
     * the title row.
     */
    val searchButton = PanelRect(0.7656f, 0.0312f, 0.1875f, 0.0625f)
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)

    /** The counts line's band — the landmark picker's NEW LANDMARK band, between the rows and the footer. */
    val headerBand = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)

    fun hitAt(u: Float, v: Float, rowCount: Int): ObjectsPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (searchButton.contains(u, v)) return ObjectsPanelHit.Search
        if (backButton.contains(u, v)) return ObjectsPanelHit.Back
        if (prevButton.contains(u, v)) return ObjectsPanelHit.Prev
        if (nextButton.contains(u, v)) return ObjectsPanelHit.Next
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        if (row >= minOf(rowCount, OBJECTS_LIST_ROWS)) return null
        return ObjectsPanelHit.ObjectRow(row)
    }
}

/**
 * Renders the objects view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view, the inventory
 * view, the point picker and the landmark picker, so the
 * upload swizzles R↔B for a BGRA runtime exactly like the
 * copy does. [width] / [height] must be positive (a
 * programming error throws); any size works — the layout
 * is fractional, the font scales with the height.
 *
 * One row per object — the kind + local id + hover text +
 * distance, bright when the row opens an inspector, dim
 * while its full id has not arrived yet. An empty list
 * reads "NO OBJECTS YET" — the snapshot is empty, not
 * the view broken. The footer carries PREV / BACK /
 * NEXT: PREV draws dimmed on the first page and NEXT on
 * the last, so a button that does nothing says so before
 * it is tapped. A row longer than the list area clips to
 * its prefix; a status longer than the panel clips to its
 * centred prefix.
 */
fun renderObjectsPanelPixels(
    state: ObjectsPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = ByteArray(width * height * 4)
    val titleScale = pxScale(4, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred — "OBJECTS", with the page when there
    // is more than one, clipped to the panel like the status
    // line, so a long title never draws off the panel's edge.
    val title = if (state.pageCount > 1) {
        "OBJECTS (${state.page + 1}/${state.pageCount})"
    } else {
        "OBJECTS"
    }
    val maxTitleChars = max(1, width / (6 * titleScale))
    drawTextCentred(
        pixels, width, height, title.take(maxTitleChars), titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The object rows: one row each, bright when the row
    // opens an inspector, dim while its full id has not
    // arrived yet — and dim while this session derendered
    // it (M6 step 150: a hidden row still opens the
    // inspector, whose HIDE button reads SHOW then, so the
    // dimming names the state, never a dead row — the
    // "(HIDDEN)" suffix on the line carries the reason).
    // The hovered row wears the outline, the way the
    // radar's rows do. An empty list reads "NO OBJECTS
    // YET": the snapshot is empty, not the view broken — a
    // region with nothing rezzed in it is a real place.
    val (lx, ly, lw, _) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    val maxChars = max(1, lw / (6 * lineScale))
    if (state.rows.isEmpty()) {
        drawText(
            pixels, width, height, "NO OBJECTS YET", lineScale,
            lx, ly + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        state.rows.take(OBJECTS_LIST_ROWS).forEachIndexed { i, row ->
            val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
            val rowRect = PanelRect(
                ImPanelLayout.threadArea.x,
                ImPanelLayout.threadArea.y + i * (ImPanelLayout.threadArea.h / OBJECTS_LIST_ROWS),
                ImPanelLayout.threadArea.w,
                ImPanelLayout.threadArea.h / OBJECTS_LIST_ROWS,
            )
            val hovered = state.hover?.let { rowRect.contains(it.u, it.v) } ?: false
            if (hovered) {
                val (rx, ry, rw, rh) = intArrayOf(
                    (rowRect.x * width).toInt(),
                    (rowRect.y * height).toInt(),
                    (rowRect.w * width).toInt(),
                    (rowRect.h * height).toInt(),
                )
                drawRectOutline(pixels, width, height, rx, ry, rw, rh, pxScale(2, height), HOVER_OUTLINE)
            }
            drawText(
                pixels, width, height, objectRowText(row).take(maxChars),
                lineScale, lx, y, if (row.inspectable && !row.hidden) VALUE_TEXT else LABEL_TEXT,
            )
        }
    }

    // The counts line: centred in the free band between the
    // rows and the footer (the landmark picker's NEW
    // LANDMARK band) — the flat screen's header, so the
    // wearer reads how much world is around them.
    if (state.header.isNotEmpty()) {
        val maxHeaderChars = max(1, width / (6 * lineScale))
        val (hx, hy, hw, hh) = intArrayOf(
            (ObjectsPanelLayout.headerBand.x * width).toInt(),
            (ObjectsPanelLayout.headerBand.y * height).toInt(),
            (ObjectsPanelLayout.headerBand.w * width).toInt(),
            (ObjectsPanelLayout.headerBand.h * height).toInt(),
        )
        drawTextCentred(
            pixels, width, height, state.header.uppercase().take(maxHeaderChars), lineScale,
            hx + hw / 2, hy + (hh - 7 * lineScale) / 2, LABEL_TEXT,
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
    drawFooterButton(ObjectsPanelLayout.prevButton, "PREV", state.page <= 0)
    drawFooterButton(ObjectsPanelLayout.backButton, "BACK", false)
    drawFooterButton(ObjectsPanelLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)
    // SEARCH: teal, top-right in the title row — the
    // friends-list SEARCH geometry (M6 step 143); the footer
    // helper draws it, the title row only places it.
    drawFooterButton(ObjectsPanelLayout.searchButton, "SEARCH", false)

    // The status line, centred at the bottom — red when it is an error.
    if (state.status.isNotEmpty()) {
        val maxStatusChars = max(1, width / (6 * statusScale))
        val shown = state.status.uppercase().take(maxStatusChars)
        drawTextCentred(
            pixels, width, height, shown, statusScale,
            width / 2, (0.935f * height).toInt(),
            if (state.statusError) STATUS_ERROR else STATUS_TEXT,
        )
    }
    return pixels
}
