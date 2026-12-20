package app.linkpoint.quest.xr

import app.linkpoint.core.model.TaskInventoryItem
import java.util.UUID
import kotlin.math.max

/**
 * M6 parity, step 189 — an object's contents from VR
 * (docs/M6-TASK-INVENTORY.md).
 *
 * Pure Kotlin, no Android imports: the contents view
 * [VrTaskInventory] built becomes something the wearer
 * can read while in-world. The inspector (M6 step 81)
 * gains a CONTENTS button — top-left in the title row,
 * the friends list's SEARCH geometry mirrored left (the
 * band below is full, the step-150 precedent for a
 * title-row button) — that opens the contents list for
 * that object; a row opens that item — a script in the
 * step-177 reader, a notecard in the step-176 reader —
 * and the list rides the region connect's
 * [RegionConnect.requestTaskInventory] path this step
 * built (a reliable `RequestTaskInventory`, Low 289,
 * answered by `ReplyTaskInventory`, Low 290, and the
 * Xfer download the reply names). The panel is the same
 * quad swapchain, the same panel geometry, the same
 * laser + trigger-click pointer as the form, the
 * keyboard, the capture view, the chat view, the IM
 * view, the group view, the offer view, the friend view,
 * the inventory view, the membership view and the
 * notices view — no native change rides this step.
 *
 * The list view reuses the IM thread list's layout
 * ([ImPanelLayout]: the rows at y 48..300, BACK at y
 * 392..436) and its row shape — one list shape, drawn
 * nine times now, so the views can never drift — with
 * PREV / NEXT flanking BACK in the footer band, the
 * move-folder picker's paging shape, because a prim
 * can hold more scripts than nine rows a page can hold.
 * The inspector is closed while the contents view is
 * open (the view is the inspector's child, and the
 * readers that open from it sit before the inventory
 * view in the provider — so the contents branch sits
 * with them, and BACK from the contents re-shows the
 * inspector on the same object, its entry cache
 * standing, no re-request); the readers' BACK returns
 * to the contents view the same way it returns to the
 * inventory view, because the view flags fall through
 * in provider order.
 *
 * List state: an object whose reply has not landed reads
 * "LOADING..." while its request is out — the activity
 * asks for the list when the view opens, and re-asks on
 * reopen (the inspector's step-84 discipline: the
 * cached list stands while the refresh is in flight,
 * so the wearer never loses what they were reading to
 * a spinner) — never an empty list, and an object whose
 * reply landed empty reads "NO CONTENTS". A failed
 * request reads "COULD NOT LOAD" instead of a spinner
 * that never ends, and retries on reopen. The title
 * carries the count the grid reported, so a long list
 * never reads as one page.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One snapshot of the contents view, as the panel draws
 * it. [items] is the visible slice of the object's list
 * ([taskContentsPageRows], the parser's order — scripts
 * first, then by name). [hasList] says a reply landed:
 * false reads "LOADING..." while the request is out
 * (never an empty list), and [failed] says the last
 * request failed: with no list it reads "COULD NOT
 * LOAD". [page] / [pageCount] drive the PREV / NEXT
 * dimming. [hover] is the loop thread's live hover.
 * [status] is the one-line confirmation / refusal shown
 * at the bottom.
 */
data class TaskInventoryPanelState(
    val items: List<TaskInventoryItem> = emptyList(),
    val listedCount: Int = 0,
    val hasList: Boolean = false,
    val loading: Boolean = false,
    val failed: Boolean = false,
    val page: Int = 0,
    val pageCount: Int = 1,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /**
     * The animation asset ids the simulator's
     * AvatarAnimation echo currently reports active for
     * our own avatar (step 196): a playable animation
     * row reads " (PLAYING)" while its asset id stands
     * here — the inventory row's step-33 set, the grid's
     * word, never the tap's.
     */
    val playingAnimationIds: Set<UUID> = emptySet(),
    /**
     * Whether the COPY arm is latched (step 199): while
     * armed a row tap copies that item to the wearer's
     * inventory instead of opening it, the COPY button
     * draws lit, and a row draws bright exactly while it
     * may be copied ([canCopyTaskItem]).
     */
    val copyArmed: Boolean = false,
    /**
     * The item id picked for a contents copy, if any
     * (step 201): its row reads " (COPY?)" while the
     * destination picker stands over the contents and
     * after BACK from it, the inventory panel's
     * pendingCopyId shape. Null marks nothing.
     */
    val pendingCopyId: UUID? = null,
    /**
     * Whether the MOVE arm is latched (step 202): while
     * armed a row tap picks that item to move out of the
     * object into the wearer's inventory instead of
     * opening it, the MOVE button draws lit, and a row
     * draws bright exactly while it may be moved
     * ([canMoveTaskItem]). The two arms are a radio:
     * arming one disarms the other.
     */
    val moveArmed: Boolean = false,
    /**
     * The item id picked for a contents move, if any
     * (step 202): its row reads " (MOVE?)" while the
     * destination picker stands over the contents and
     * after BACK from it, [pendingCopyId]'s shape. Null
     * marks nothing.
     */
    val pendingMoveId: UUID? = null,
    /**
     * Whether the DELETE arm is latched (step 203):
     * while armed a row tap marks that item for
     * deletion (a second tap on the marked row
     * confirms) instead of opening it, the DELETE
     * button draws lit, and every row draws bright —
     * the grid, not an item mask, decides whether the
     * wearer may empty this object. A radio with COPY
     * and MOVE: arming one disarms the others.
     */
    val deleteArmed: Boolean = false,
    /**
     * The item id marked for deletion, if any (step
     * 203): its row reads " (DELETE?)" until the
     * confirming tap, a re-target, or disarming.
     * Null marks nothing.
     */
    val pendingDeleteId: UUID? = null,
    /**
     * The contents filter query standing (step 205):
     * blank is no filter — the whole list, FILTER
     * unlit. Non-blank, [items] / [listedCount] are
     * the matches, the FILTER button draws lit, the
     * title carries matches against [totalCount], and
     * an empty match reads "NO MATCHES", never "NO
     * CONTENTS" — the object is not empty, the query
     * just found nothing.
     */
    val filterQuery: String = "",
    /** The object's whole contents count (step 205) — [listedCount] is the filtered count while a query stands; equal to it unfiltered. */
    val totalCount: Int = listedCount,
) {
    // The contents items, status and typed
    // filter query never ride a toString
    // (M6 step 511).
    override fun toString(): String =
        "TaskInventoryPanelState(" +
            "items=<redacted:${items.size}>, " +
            "listedCount=$listedCount, " +
            "hasList=$hasList, loading=$loading, " +
            "failed=$failed, page=$page, " +
            "pageCount=$pageCount, hover=$hover, " +
            "status=<redacted>, statusError=$statusError, " +
            "playingAnimationIds=$playingAnimationIds, " +
            "copyArmed=$copyArmed, " +
            "pendingCopyId=$pendingCopyId, " +
            "moveArmed=$moveArmed, " +
            "pendingMoveId=$pendingMoveId, " +
            "deleteArmed=$deleteArmed, " +
            "pendingDeleteId=$pendingDeleteId, " +
            "filterQuery=<redacted>, " +
            "totalCount=$totalCount)"
}

/** One hit of the contents list — a contents row (by visible index), or a footer button. */
sealed interface TaskInventoryPanelHit {
    /** A tap on the [index]-th visible row — opens that item's reader (or, for a texture, its preview), or answers "NOT READABLE". */
    data class Row(val index: Int) : TaskInventoryPanelHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : TaskInventoryPanelHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : TaskInventoryPanelHit
    /** BACK — returns to the inspector. */
    object Back : TaskInventoryPanelHit
    /** COPY — latches / drops the copy-to-inventory arm (step 199). */
    object Copy : TaskInventoryPanelHit
    /** MOVE — latches / drops the move-out-of-object arm (step 202). */
    object Move : TaskInventoryPanelHit
    /** DELETE — latches / drops the delete-from-object arm (step 203). */
    object Delete : TaskInventoryPanelHit
    /** REFRESH — re-asks for this object's contents in place (step 204). */
    object Refresh : TaskInventoryPanelHit
    /** FILTER — opens the keyboard for a name/type query, or clears the standing one (step 205). */
    object Filter : TaskInventoryPanelHit
}

/**
 * The contents list's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests.
 * The panel is 1024×512 by default (VrPanelGeometry.DEFAULT);
 * the fractions are the 1024×512 pixel layout (the rows at y
 * 48..300 — the IM thread list's area, nine rows at 28 px
 * pitch — PREV / BACK / NEXT at y 392..436, the form's button
 * rect, the status line at y 478), so the layout survives any
 * panel size.
 */
object TaskInventoryPanelLayout {
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)
    /** COPY — the free band between the rows and the footer, left third (step 199; thirds since DELETE joined at step 203, 0.02 gaps, the inventory band's y + height). */
    val copyButton = PanelRect(0.0480f, 0.6600f, 0.2880f, 0.0859f)
    /** MOVE — the band's middle third (step 202). */
    val moveButton = PanelRect(0.3560f, 0.6600f, 0.2880f, 0.0859f)
    /** DELETE — the band's right third (step 203). */
    val deleteButton = PanelRect(0.6640f, 0.6600f, 0.2880f, 0.0859f)
    /** REFRESH — title row, top-right, the friends list's SEARCH geometry (step 204); the band and footer are full. */
    val refreshButton = PanelRect(0.7656f, 0.0312f, 0.1875f, 0.0625f)
    /** FILTER — title row, top-left, the inspector's CONTENTS geometry mirrored (step 205); REFRESH holds the right. */
    val filterButton = PanelRect(0.0469f, 0.0312f, 0.1875f, 0.0625f)

    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). The footer
     * buttons win over a row — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): TaskInventoryPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return TaskInventoryPanelHit.Back
        if (prevButton.contains(u, v)) return TaskInventoryPanelHit.Prev
        if (nextButton.contains(u, v)) return TaskInventoryPanelHit.Next
        if (copyButton.contains(u, v)) return TaskInventoryPanelHit.Copy
        if (moveButton.contains(u, v)) return TaskInventoryPanelHit.Move
        if (deleteButton.contains(u, v)) return TaskInventoryPanelHit.Delete
        if (refreshButton.contains(u, v)) return TaskInventoryPanelHit.Refresh
        if (filterButton.contains(u, v)) return TaskInventoryPanelHit.Filter
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        return TaskInventoryPanelHit.Row(row)
    }
}

/**
 * The contents list's title: "CONTENTS", carrying the
 * grid's count when one stands — "CONTENTS (3)" — and
 * the page when there is more than one, so a long list
 * never reads as one page.
 */
fun contentsTitle(
    listedCount: Int,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    totalCount: Int = listedCount,
): String {
    // Filtered (step 205): matches against the whole
    // list — "CONTENTS (3/40)" — even at zero matches,
    // so the title never lets a narrowed list read as
    // the object's whole contents.
    val count = when {
        filterQuery.isNotBlank() -> " ($listedCount/$totalCount)"
        listedCount > 0 -> " ($listedCount)"
        else -> ""
    }
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "CONTENTS$count$paging"
}

/**
 * Renders the contents view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view, the inventory
 * view, the mute-list view, the membership view and the
 * notices view, so the upload swizzles R↔B for a BGRA
 * runtime exactly like the copy does. [width] / [height]
 * must be positive (a programming error throws); any size
 * works — the layout is fractional, the font scales with
 * the height.
 *
 * One row per item — "NAME (TYPE)" ([taskContentsRowLine])
 * — bright while the row opens something (a reader for a
 * script or a notecard, the preview for a texture — the
 * [taskContentsRowOpens] rule) and dim while it answers
 * "NOT READABLE" (the offer view's answered-row idiom), so
 * the wearer sees what opens before tapping; or "LOADING..." while the
 * reply is still on its way, "COULD NOT LOAD" when the
 * request failed with no list to show, "NO CONTENTS"
 * when the reply landed empty, so a slow answer never
 * reads as an empty object. A long row fits whole at a
 * stepped-down scale (step 285), clipping only at the
 * scale-1 floor; a status longer than the panel clips
 * to its centred prefix.
 */
fun renderTaskInventoryPanelPixels(
    state: TaskInventoryPanelState,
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

    // Title, centred — with the count and the page, so a
    // long list never reads as one page.
    val title = contentsTitle(state.listedCount, state.page, state.pageCount, state.filterQuery, state.totalCount)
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

    // The contents: one row each, in the parser's order —
    // or "LOADING..." while the reply is still on its way,
    // "COULD NOT LOAD" when the request failed with no
    // list, "NO CONTENTS" when the reply landed empty.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (!state.hasList && state.loading) {
        drawTextCentred(
            pixels, width, height, "LOADING...", lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else if (!state.hasList && state.failed) {
        drawTextCentred(
            pixels, width, height, "COULD NOT LOAD", lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else if (state.items.isEmpty()) {
        // Filtered to nothing (step 205) reads "NO
        // MATCHES" — the object holds contents, the
        // query found none; "NO CONTENTS" is only for
        // a reply that landed empty.
        drawTextCentred(
            pixels, width, height,
            if (state.filterQuery.isNotBlank() && state.totalCount > 0) "NO MATCHES" else "NO CONTENTS",
            lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        val shown = state.items.take(TASK_CONTENTS_PANEL_VISIBLE_ROWS)
        shown.forEachIndexed { i, item ->
            // A long contents row fits whole (step 285):
            // the list holds only 77 chars at line type
            // at the default panel, while a 60-char item
            // name + " (LSL Script)" + " (DELETE?)" runs
            // to 83 and a 70-char name's type label alone
            // to 83, so the type and the pending mark
            // clipped off the end. Item names are the
            // grid's own uncapped text. The row steps
            // down via centredTextScale from base type
            // 2, capped at that scale's span, vertically
            // centred in its pitch; a row of 77 or fewer
            // draws exactly as before, and a longer row
            // clips only at the scale-1 floor (154
            // held).
            val line = taskContentsRowLine(
                item, state.playingAnimationIds, state.pendingCopyId,
                state.pendingMoveId, state.pendingDeleteId,
            )
            val rowScale = centredTextScale(line, lw, height, 2)
            val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
            drawText(
                pixels, width, height,
                line.take(centredTitleMaxChars(lw, rowScale)),
                rowScale, lx, y,
                if (when {
                        state.deleteArmed -> true
                        state.moveArmed -> canMoveTaskItem(item)
                        state.copyArmed -> canCopyTaskItem(item)
                        else -> taskContentsRowOpens(item)
                    }
                ) {
                    VALUE_TEXT
                } else {
                    LABEL_TEXT
                },
            )
        }
    }

    // The footer: PREV / BACK / NEXT. A button past its
    // end draws dimmed ([BUTTON_FILL_BUSY], the offer
    // view's dimmed-button idiom); a hovered live button
    // wears the hover fill + outline.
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
    drawFooterButton(TaskInventoryPanelLayout.prevButton, "PREV", state.page <= 0)
    drawFooterButton(TaskInventoryPanelLayout.backButton, "BACK", false)
    drawFooterButton(TaskInventoryPanelLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)

    // COPY / MOVE: the band between the rows and the
    // footer — latch the copy-to-inventory arm (step
    // 199, docs/M6-TASK-COPY.md) and the
    // move-out-of-object arm (step 202,
    // docs/M6-TASK-MOVE.md); lit while armed, so the
    // wearer sees which arm is live before tapping a
    // row. The arms are a radio in the activity, so at
    // most one draws lit.
    fun drawArmButton(rect: PanelRect, label: String, armed: Boolean) {
        val (bx, by, bw, bh) = intArrayOf(
            (rect.x * width).toInt(),
            (rect.y * height).toInt(),
            (rect.w * width).toInt(),
            (rect.h * height).toInt(),
        )
        val hovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
        val fill = if (armed || hovered) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, bx, by, bw, bh, fill)
        if (hovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val labelY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, label, valueScale, bx + bw / 2, labelY, BUTTON_TEXT)
    }
    drawArmButton(TaskInventoryPanelLayout.copyButton, "COPY", state.copyArmed)
    drawArmButton(TaskInventoryPanelLayout.moveButton, "MOVE", state.moveArmed)
    drawArmButton(TaskInventoryPanelLayout.deleteButton, "DELETE", state.deleteArmed)
    // REFRESH (step 204): title-row button, dimmed
    // while a fetch for this object is already in
    // flight — a tap then is a no-op, so it never
    // draws live for a request it cannot make.
    drawFooterButton(TaskInventoryPanelLayout.refreshButton, "REFRESH", state.loading)
    // FILTER (step 205): title-row button, lit while
    // a query stands — the arms' lit shape, so the
    // wearer sees the list is narrowed before paging
    // it; a tap then clears the query.
    drawArmButton(TaskInventoryPanelLayout.filterButton, "FILTER", state.filterQuery.isNotBlank())

    // The status line, centred at the bottom — red
    // when it is an error. It fits whole (step 324):
    // the filter status quotes the typed query (up to 63 chars) with the matched / listed counts,
    // while status type holds only 85 chars at the
    // default panel, so a long query's counts tail
    // clipped. The line steps down via
    // centredTextScale from base type 2 over the full
    // panel width, capped at that scale's span,
    // vertically centred on the status row; a line of
    // 85 or fewer draws exactly as before, and a
    // longer line clips only at the scale-1 floor
    // (170 held), as the notecard status already
    // does (step 323).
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
