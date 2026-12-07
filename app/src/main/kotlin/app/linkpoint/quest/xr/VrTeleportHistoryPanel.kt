package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 60 — the teleport-history picker view
 * (docs/M6-TELEPORT-HISTORY.md).
 *
 * Pure Kotlin, no Android imports: the teleport view's
 * HISTORY button opens this picker — the same quad
 * panel, the same list layout, the same laser +
 * trigger-click pointer as the landmark picker — and the
 * wearer picks a destination they already arrived at:
 * tapping a row refills the teleport form with that
 * destination (region + coordinates) and returns to the
 * form view, where TELEPORT sends it again; BACK returns
 * to the form view without filling anything in. The row
 * never teleports by itself — the wearer sees the filled
 * form first and sends it, so a mistap costs a BACK, not
 * a teleport.
 *
 * The list is the login's arrivals ([TeleportHistory]),
 * newest first, over the list layout's nine rows a page,
 * so PREV / NEXT walk them; a page past either end
 * clamps, never reads past the list, and a disabled PREV
 * / NEXT draws dimmed ([BUTTON_FILL_BUSY], the offer
 * view's dimmed-button idiom) so the wearer sees it does
 * nothing before tapping it. The title carries the page
 * ("TELEPORT HISTORY (2/3)") because the status line
 * belongs to the teleport result, not the paging. An
 * empty history reads "NO TELEPORTS YET" — the wearer
 * has not arrived anywhere by teleport this login — which
 * is a different state from a list that exists, and the
 * wearer can tell which one they are in. The view has no
 * status of its own: nothing about it is asynchronous,
 * so its status line stays blank and the form view's
 * status carries the "FILLED IN <region>" confirmation
 * after a row tap.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One snapshot of the history picker, as the panel draws
 * it. [entries] is the visible slice of the history
 * ([teleportHistoryPageRows]); [page] / [pageCount] drive
 * the PREV / NEXT dimming; [hover] is the loop thread's
 * live hover; [status] is the one-line confirmation /
 * refusal shown at the bottom — always blank for this
 * view, kept so the renderer shares its shape with the
 * other list panels.
 */
data class TeleportHistoryPanelState(
    val entries: List<TeleportHistoryEntry> = emptyList(),
    val page: Int = 0,
    val pageCount: Int = 1,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
)

/** One hit of the history picker — a history row (by visible index) or a footer button. */
sealed interface TeleportHistoryHit {
    /** A tap on the [index]-th visible history row — refills the form with that destination. */
    data class HistoryRow(val index: Int) : TeleportHistoryHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : TeleportHistoryHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : TeleportHistoryHit
    /** BACK — closes the picker back to the teleport view. */
    object Back : TeleportHistoryHit
}

/**
 * The picker's hit test — the landmark picker's layout,
 * shared by design: the same 1024×512 panel, the same
 * nine rows at 28 px pitch, the same BACK rect, so the
 * lists can never drift. PREV and NEXT flank BACK in
 * the same footer band. The hit type is the picker's own
 * ([TeleportHistoryHit]) so the activity's `when` reads
 * as history, not landmark.
 */
object TeleportHistoryPanelLayout {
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
     * the order is only a guard. A non-finite UV is no hit,
     * never a crash.
     */
    fun hitAt(u: Float, v: Float): TeleportHistoryHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return TeleportHistoryHit.Back
        if (prevButton.contains(u, v)) return TeleportHistoryHit.Prev
        if (nextButton.contains(u, v)) return TeleportHistoryHit.Next
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        return TeleportHistoryHit.HistoryRow(row)
    }
}

/**
 * Renders the history picker into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view, the inventory
 * view, the point picker and the landmark picker, so the
 * upload swizzles R↔B for a BGRA runtime exactly like the
 * copy does. [width] / [height] must be positive (a
 * programming error throws); any size works — the layout
 * is fractional, the font scales with the height.
 *
 * One row per arrival — the destination's label, bright,
 * because every row refills the form when tapped. The
 * footer carries PREV / BACK / NEXT: PREV draws dimmed
 * on the first page and NEXT on the last, so a button
 * that does nothing says so before it is tapped. A row
 * longer than the list area clips to its prefix; a status
 * longer than the panel clips to its centred prefix.
 */
fun renderTeleportHistoryPanelPixels(
    state: TeleportHistoryPanelState,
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

    // Title, centred — "TELEPORT HISTORY", with the page
    // when there is more than one, clipped to the panel
    // like the status line, so a long title never draws
    // off the panel's edge.
    val title = if (state.pageCount > 1) {
        "TELEPORT HISTORY (${state.page + 1}/${state.pageCount})"
    } else {
        "TELEPORT HISTORY"
    }
    val maxTitleChars = max(1, width / (6 * titleScale))
    drawTextCentred(
        pixels, width, height, title.take(maxTitleChars), titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The history rows: one row each, all bright — every
    // row refills the form when tapped. An empty history
    // reads "NO TELEPORTS YET" — the wearer has not
    // arrived anywhere by teleport this login — which is
    // a different state from a list that exists, and the
    // wearer can tell which one they are in.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    val maxChars = max(1, lw / (6 * lineScale))
    if (state.entries.isEmpty()) {
        drawText(
            pixels, width, height, "NO TELEPORTS YET", lineScale,
            lx, ly + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        state.entries.take(TELEPORT_HISTORY_VISIBLE_ROWS).forEachIndexed { i, entry ->
            val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
            drawText(
                pixels, width, height, entry.label.take(maxChars),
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
    drawFooterButton(TeleportHistoryPanelLayout.prevButton, "PREV", state.page <= 0)
    drawFooterButton(TeleportHistoryPanelLayout.backButton, "BACK", false)
    drawFooterButton(TeleportHistoryPanelLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)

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
