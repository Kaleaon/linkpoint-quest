package app.linkpoint.quest.xr

/**
 * M6 parity, step 359 — the classified detail view
 * (docs/M6-CLASSIFIEDS-SEARCH.md).
 *
 * Pure Kotlin, no Android imports: the sub-view a
 * classifieds-search row tap opens, on the same quad
 * panel and the search list's geometry — the detail
 * lines nine to a page in the rows area, TELEPORT,
 * SNAPSHOT, EDIT and DELETE quartering the band the
 * search list gives FILTER (steps 360-361, 364, 372),
 * PREV / BACK / NEXT
 * in the
 * footer, status under it. BACK returns to the
 * search results, it does not close the search. While the ask is out the rows area reads
 * "LOADING..."; an ask that timed out leaves the
 * area empty under its "NO ANSWER" status, never a
 * half-record.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One snapshot of the classified detail view, as the panel draws it. */
data class ClassifiedDetailPanelState(
    /** The detail lines on the standing page; empty while loading or unanswered. */
    val lines: List<String> = emptyList(),
    val page: Int = 0,
    val pageCount: Int = 1,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /** True while the grid's answer to the detail ask is out — the rows area reads "LOADING...". */
    val loading: Boolean = false,
    /** True while a classified teleport's lookup/send is in flight — TELEPORT draws dimmed and a second tap is inert. */
    val teleporting: Boolean = false,
    /** A delete of our own classified is armed (step 364) — DELETE draws lit, second tap sends. */
    val deleteArmed: Boolean = false,
    /** True when the standing record is our own listing (step 364) — otherwise DELETE draws dimmed and its tap refuses by name. */
    val deleteAvailable: Boolean = false,
    /** True when the standing record is our own listing (step 372) — otherwise EDIT draws dimmed and its tap refuses by name. */
    val editAvailable: Boolean = false,
    /** An edit draft stands for the standing record (step 372) — EDIT draws lit, its tap sends. */
    val editDraftStanding: Boolean = false,
) {
    // The lines are the ad's whole record,
    // description included, and the status can
    // name it: neither rides a toString (M6 step
    // 508). The lines stand as a count; pages and
    // flags stay.
    override fun toString(): String =
        "ClassifiedDetailPanelState(" +
            "lines=<redacted:${lines.size}>, page=$page, " +
            "pageCount=$pageCount, hover=$hover, " +
            "status=<redacted>, " +
            "statusError=$statusError, " +
            "loading=$loading, " +
            "teleporting=$teleporting, " +
            "deleteArmed=$deleteArmed, " +
            "deleteAvailable=$deleteAvailable, " +
            "editAvailable=$editAvailable, " +
            "editDraftStanding=$editDraftStanding)"
}

/** One hit of the classified detail view — a footer button. The lines carry no hit: read-only. */
sealed interface ClassifiedDetailPanelHit {
    /** PREV — one page of lines back (a no-op on the first page). */
    object Prev : ClassifiedDetailPanelHit
    /** NEXT — one page of lines forward (a no-op on the last page). */
    object Next : ClassifiedDetailPanelHit
    /** BACK — returns to the search results, filter and page standing. */
    object Back : ClassifiedDetailPanelHit
    /** TELEPORT — to the classified's region + position (step 360); refusals name themselves on the status line. */
    object Teleport : ClassifiedDetailPanelHit
    /** SNAPSHOT — the classified's snapshot picture (step 361); refusals name themselves on the status line. */
    object Snapshot : ClassifiedDetailPanelHit
    /** DELETE — arms / confirms deleting our own classified (step 364; lit while armed). */
    object Delete : ClassifiedDetailPanelHit
    /** EDIT — opens the name/description keyboards, or sends the standing draft (step 372; lit while a draft stands). */
    object Edit : ClassifiedDetailPanelHit
}

/**
 * The detail view's layout — the search list's own
 * footer rects, so the buttons never move between
 * the two views. The band the search list gives
 * FILTER carries TELEPORT (step 360), SNAPSHOT
 * (step 361), EDIT (step 372) and DELETE (step
 * 364) here — quarters with the thirds' gaps
 * between them, inside the band's span (the
 * membership band's quarter fractions).
 */
object ClassifiedDetailPanelLayout {
    /** PREV — the search list's PREV. */
    val prevButton = ClassifiedSearchPanelLayout.prevButton
    /** BACK — the search list's BACK. */
    val backButton = ClassifiedSearchPanelLayout.backButton
    /** NEXT — the search list's NEXT. */
    val nextButton = ClassifiedSearchPanelLayout.nextButton
    /** TELEPORT — the left quarter of the free band (full width until step 361, half until step 364, third until step 372). */
    val teleportButton = PanelRect(0.0469f, 0.6641f, 0.2031f, 0.0859f)
    /** SNAPSHOT — the second quarter of the same band (step 361; right half until step 364, middle third until step 372). */
    val snapshotButton = PanelRect(0.2813f, 0.6641f, 0.2031f, 0.0859f)
    /** EDIT — the third quarter of the same band (step 372). */
    val editButton = PanelRect(0.5157f, 0.6641f, 0.2031f, 0.0859f)
    /** DELETE — the right quarter of the same band (step 364; right third until step 372). */
    val deleteButton = PanelRect(0.7501f, 0.6641f, 0.2031f, 0.0859f)

    /** The detail hit at a click's UV, or null. A non-finite UV is no hit, never a crash. */
    fun hitAt(u: Float, v: Float): ClassifiedDetailPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (teleportButton.contains(u, v)) return ClassifiedDetailPanelHit.Teleport
        if (snapshotButton.contains(u, v)) return ClassifiedDetailPanelHit.Snapshot
        if (editButton.contains(u, v)) return ClassifiedDetailPanelHit.Edit
        if (deleteButton.contains(u, v)) return ClassifiedDetailPanelHit.Delete
        if (backButton.contains(u, v)) return ClassifiedDetailPanelHit.Back
        if (prevButton.contains(u, v)) return ClassifiedDetailPanelHit.Prev
        if (nextButton.contains(u, v)) return ClassifiedDetailPanelHit.Next
        return null
    }
}

/**
 * Renders the classified detail view into RGBA8
 * pixels, top row first — the other panels'
 * convention. A line longer than the rows area steps
 * down a size until it fits whole (the search row's
 * rule), clipping only at the scale-1 floor; the
 * title and status fit whole the same way.
 */
fun renderClassifiedDetailPanelPixels(
    state: ClassifiedDetailPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    drawPanelBackground(pixels, width, height)

    val title = classifiedDetailTitle(state.page, state.pageCount)
    val fittedTitleScale = panelTitleScale(title, width, height)
    drawTextCentred(
        pixels, width, height,
        title.take(panelTitleMaxChars(width, fittedTitleScale)),
        fittedTitleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.loading) {
        drawTextCentred(
            pixels, width, height, CLASSIFIED_DETAIL_STATUS_LOADING, lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        val shown = state.lines.take(CLASSIFIED_SEARCH_PANEL_VISIBLE_ROWS)
        shown.forEachIndexed { i, line ->
            if (line.isEmpty()) return@forEachIndexed
            val rowScale = centredTextScale(line, lw, height, 2)
            val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
            drawText(
                pixels, width, height,
                line.take(centredTitleMaxChars(lw, rowScale)),
                rowScale, lx, y, VALUE_TEXT,
            )
        }
    }

    fun drawFooterButton(
        rect: PanelRect, label: String, dimmed: Boolean,
        lit: Boolean = false,
    ) {
        val (bx, by, bw, bh) = intArrayOf(
            (rect.x * width).toInt(),
            (rect.y * height).toInt(),
            (rect.w * width).toInt(),
            (rect.h * height).toInt(),
        )
        val hovered = !dimmed && state.hover?.let { rect.contains(it.u, it.v) } ?: false
        val fill = when {
            dimmed && !lit -> BUTTON_FILL_BUSY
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
    drawFooterButton(
        ClassifiedDetailPanelLayout.teleportButton, "TELEPORT", state.teleporting,
    )
    drawFooterButton(
        ClassifiedDetailPanelLayout.snapshotButton, "SNAPSHOT", false,
    )
    drawFooterButton(
        ClassifiedDetailPanelLayout.editButton, "EDIT",
        !state.editAvailable, lit = state.editDraftStanding,
    )
    drawFooterButton(
        ClassifiedDetailPanelLayout.deleteButton, "DELETE",
        !state.deleteAvailable, lit = state.deleteArmed,
    )
    drawFooterButton(ClassifiedDetailPanelLayout.prevButton, "PREV", state.page <= 0)
    drawFooterButton(ClassifiedDetailPanelLayout.backButton, "BACK", false)
    drawFooterButton(
        ClassifiedDetailPanelLayout.nextButton, "NEXT",
        state.page >= state.pageCount - 1,
    )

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
