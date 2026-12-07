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
 * The picker reuses the move-folder picker's layout and
 * hit test (`MoveFolderPanelLayout.hitAt` — the same
 * 1024×512 panel, the same nine rows at 28 px pitch, the
 * same BACK rect, so the lists can never drift; the
 * activity reads a `MoveFolderHit.FolderRow` index as a
 * recipient row index). Its rows are residents, not
 * folders, so it carries its own state + renderer: the
 * row label is the resident's name with the distance
 * ("NAME (12 m)"), bright — every row gives when tapped.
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
)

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
 * tapped. A row longer than the list area clips to its
 * prefix; a status longer than the panel clips to its
 * centred prefix.
 */
fun renderGiveRecipientPanelPixels(
    state: GiveRecipientPanelState,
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

    // Title, centred — "GIVE TO", with the page when there
    // is more than one, clipped to the panel like the status
    // line, so a long title never draws off the panel's edge.
    val title = if (state.pageCount > 1) {
        "GIVE TO (${state.page + 1}/${state.pageCount})"
    } else {
        "GIVE TO"
    }
    val maxTitleChars = max(1, width / (6 * titleScale))
    drawTextCentred(
        pixels, width, height, title.take(maxTitleChars), titleScale,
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
    val maxChars = max(1, lw / (6 * lineScale))
    if (state.rows.isEmpty()) {
        drawText(
            pixels, width, height, "NO RESIDENTS NEARBY", lineScale,
            lx, ly + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        state.rows.take(GIVE_RECIPIENT_PICKER_VISIBLE_ROWS).forEachIndexed { i, row ->
            val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
            drawText(
                pixels, width, height, row.label.take(maxChars),
                lineScale, lx, y, VALUE_TEXT,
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
