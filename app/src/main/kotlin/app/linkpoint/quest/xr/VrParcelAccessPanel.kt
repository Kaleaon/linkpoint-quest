package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 355 — the parcel access view
 * (docs/M6-PARCEL-ACCESS.md).
 *
 * Pure Kotlin, no Android imports: the current
 * parcel's Allowed / Banned resident lists
 * ([VrParcelAccess]) become something the wearer
 * can read — the parcel line, the counts, nine
 * rows a page (allowed first, then banned, each
 * row naming its list), a REFRESH that re-asks,
 * PREV / NEXT paging, BACK to the teleport view it
 * was reached from (the teleport view's HISTORY
 * band thirds: HISTORY / COVENANT / ACCESS). The
 * panel is the same quad swapchain, the same panel
 * geometry, the same laser + trigger-click pointer
 * as the other views — no native change rides this
 * step. Step 356 makes the rows live for removal:
 * a tap arms that row (it draws lit with its
 * TAP AGAIN tail, the friend-remove discipline),
 * a second tap on the same row confirms, a tap on
 * a different row re-arms there instead — never a
 * cross-row confirm. Step 362 splits the REFRESH
 * band into thirds — ADD ALLOWED / ADD BANNED /
 * REFRESH, the teleport HISTORY band's geometry —
 * the add arm lit while its name is typed or its
 * search runs. Step 363 quarters the footer —
 * PREV / RETURN / BACK / NEXT — RETURN arming
 * the return of other residents' objects
 * (VrParcelReturn.kt), lit while armed.
 *
 * The layout is the single source of truth for both
 * the pixels and the hit test, the other views'
 * discipline: [ParcelAccessPanelLayout] owns the
 * rects in panel fractions, the rasterizer draws
 * them, and [ParcelAccessPanelLayout.itemAt] maps
 * a click's UV to the item. The view shares the
 * panel palette + the 5x7 font with the form
 * (PanelPixels.kt).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** One clickable item of the access view — a row, ADD ALLOWED, ADD BANNED, REFRESH, PREV, RETURN, NEXT or BACK. */
sealed interface ParcelAccessPanelHit {
    /** The [index]-th visible row — arms its removal, or confirms it (step 356). */
    data class Row(val index: Int) : ParcelAccessPanelHit
    /** Arms adding to the Allowed list by typed name (step 362; lit while armed/searching). */
    data object AddAllowed : ParcelAccessPanelHit
    /** Arms adding to the Banned list by typed name (step 362; lit while armed/searching). */
    data object AddBanned : ParcelAccessPanelHit
    /** Re-asks the grid for both lists (dimmed while an ask is out). */
    data object Refresh : ParcelAccessPanelHit
    /** One page back through the rows (dimmed on the first page). */
    data object Prev : ParcelAccessPanelHit
    /** Arms / confirms returning other residents' objects (step 363; lit while armed). */
    data object ReturnOthers : ParcelAccessPanelHit
    /** One page forward through the rows (dimmed on the last page). */
    data object Next : ParcelAccessPanelHit
    /** Closes the access view and returns to the teleport view. */
    data object Back : ParcelAccessPanelHit
}

/**
 * The access view's layout in panel fractions. The
 * panel is 1024x512 by default (VrPanelGeometry
 * .DEFAULT); the fractions are the 1024x512 pixel
 * layout (title at y 20, the parcel line at y 52,
 * the counts at y 76, nine rows from y 104 at 26 px
 * pitch ending y 338, ADD ALLOWED / ADD BANNED /
 * REFRESH at y 340..384 — the teleport HISTORY
 * band's row and thirds geometry (step 362) — PREV /
 * RETURN / BACK / NEXT quarters at y 392..436
 * (step 363; PREV / BACK / NEXT thirds before it),
 * and the status line at y 478), so the
 * layout survives any panel size. The rows' last
 * pitch ends 4 px clear of REFRESH, the inspector
 * rows' clearance.
 */
object ParcelAccessPanelLayout {
    /** ADD ALLOWED — the band's left third (step 362), the teleport thirds' geometry. */
    val addAllowedButton = PanelRect(0.0469f, 0.6641f, 0.2864f, 0.0859f)
    /** ADD BANNED — the band's middle third (step 362). */
    val addBannedButton = PanelRect(0.3567f, 0.6641f, 0.2864f, 0.0859f)
    /** REFRESH — the band's right third (step 362; full width before it). */
    val refreshButton = PanelRect(0.6665f, 0.6641f, 0.2864f, 0.0859f)
    /** PREV — the footer's left quarter (step 363 quarters the footer). */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2109f, 0.0859f)
    /** RETURN — the footer's second quarter (step 363): return other residents' objects. */
    val returnButton = PanelRect(0.2788f, 0.7656f, 0.2109f, 0.0859f)
    /** BACK — the footer's third quarter (step 363). */
    val backButton = PanelRect(0.5107f, 0.7656f, 0.2109f, 0.0859f)
    /** NEXT — the footer's right quarter (step 363). */
    val nextButton = PanelRect(0.7422f, 0.7656f, 0.2109f, 0.0859f)

    fun rect(hit: ParcelAccessPanelHit): PanelRect = when (hit) {
        is ParcelAccessPanelHit.Row -> rowRect(hit.index)
        ParcelAccessPanelHit.AddAllowed -> addAllowedButton
        ParcelAccessPanelHit.AddBanned -> addBannedButton
        ParcelAccessPanelHit.Refresh -> refreshButton
        ParcelAccessPanelHit.Prev -> prevButton
        ParcelAccessPanelHit.ReturnOthers -> returnButton
        ParcelAccessPanelHit.Next -> nextButton
        ParcelAccessPanelHit.Back -> backButton
    }

    /** The rows' top edge — nine rows at 26 px pitch from y 104 of 512. */
    const val ROWS_TOP: Float = 0.2031f
    /** One row's pitch as a panel fraction — 26 of 512. */
    const val ROW_PITCH: Float = 0.0508f

    /** The [index]-th visible row's rect (step 356) — the rows' own band. */
    fun rowRect(index: Int): PanelRect =
        PanelRect(0.0469f, ROWS_TOP + index * ROW_PITCH, 0.9062f, ROW_PITCH)

    /**
     * The item at a click's UV, or null when the click
     * lands on no item (title, parcel line, counts,
     * gaps, status line). A row tap names its visible
     * index; whether a row stands there is the
     * activity's check against the page it drew. A
     * non-finite UV is no item, never a crash.
     */
    fun itemAt(u: Float, v: Float): ParcelAccessPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (addAllowedButton.contains(u, v)) return ParcelAccessPanelHit.AddAllowed
        if (addBannedButton.contains(u, v)) return ParcelAccessPanelHit.AddBanned
        if (refreshButton.contains(u, v)) return ParcelAccessPanelHit.Refresh
        if (prevButton.contains(u, v)) return ParcelAccessPanelHit.Prev
        if (returnButton.contains(u, v)) return ParcelAccessPanelHit.ReturnOthers
        if (nextButton.contains(u, v)) return ParcelAccessPanelHit.Next
        if (backButton.contains(u, v)) return ParcelAccessPanelHit.Back
        if (u >= 0.0469f && u < 0.9531f &&
            v >= ROWS_TOP && v < ROWS_TOP + PARCEL_ACCESS_PAGE_SIZE * ROW_PITCH
        ) {
            return ParcelAccessPanelHit.Row(((v - ROWS_TOP) / ROW_PITCH).toInt())
        }
        return null
    }
}

/**
 * One snapshot of the access view, as the panel
 * draws it. [access] is this login's lists + ask
 * state; [names] resolves row ids live (a missing
 * name reads "Resident", never a UUID); [page] is
 * the rows page showing (clamped when drawn);
 * [hover] is the loop thread's live hover; [status]
 * is the one-line confirmation / refusal shown at
 * the bottom.
 */
data class ParcelAccessPanelState(
    val access: VrParcelAccess = VrParcelAccess.EMPTY,
    val names: Map<UUID, String> = emptyMap(),
    val page: Int = 0,
    /** The row armed for removal (step 356) — draws lit, second tap confirms. */
    val pendingRemoval: ParcelAccessRow? = null,
    /** The list an add is armed for (step 362) — its ADD button draws lit. */
    val addArmedKind: ParcelAccessKind? = null,
    /** An add name search is in flight (step 362) — both ADD buttons dim, taps inert. */
    val addSearching: Boolean = false,
    /** A return of other objects is armed (step 363) — RETURN draws lit, second tap sends. */
    val returnArmed: Boolean = false,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
) {
    // The access lists, names, armed row and status never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "ParcelAccessPanelState(access=<redacted>, " +
            "names=<redacted:${names.size}>, page=$page, " +
            "pendingRemoval=" +
            "${if (pendingRemoval == null) null else "<redacted>"}, " +
            "addArmedKind=$addArmedKind, " +
            "addSearching=$addSearching, " +
            "returnArmed=$returnArmed, hover=$hover, " +
            "status=<redacted>, " +
            "statusError=$statusError)"
}

/**
 * Renders the access view into RGBA8 pixels, top
 * row first — the other views' convention, so the
 * upload swizzles R<->B for a BGRA runtime exactly
 * like the copy does. [width] / [height] must be
 * positive (a programming error throws); any size
 * works — the layout is fractional, the font scales
 * with the height. Standing lists win over loading
 * and failed (a refresh in flight, or one that went
 * nowhere, keeps the rows on show); LOADING... /
 * COULD NOT LOAD / NO ONE LISTED are the states
 * before any row stands — NO ONE LISTED only once
 * both lists answered empty, so an unanswered list
 * never reads as an empty one. The font has no
 * lowercase, so values render uppercased.
 */
fun renderParcelAccessPanelPixels(
    state: ParcelAccessPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val titleScale = pxScale(4, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred.
    drawTextCentred(
        pixels, width, height, "PARCEL ACCESS", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    val lx = (0.0469f * width).toInt()
    val spanPx = (0.9062f * width).toInt()

    // The parcel line, fitted whole like the covenant
    // rows: a grid-supplied parcel name is uncapped.
    val parcelLine = parcelAccessParcelLine(state.access.parcelName).uppercase()
    val parcelScale = centredTextScale(parcelLine, spanPx, height, 2)
    drawText(
        pixels, width, height,
        parcelLine.take(centredTitleMaxChars(spanPx, parcelScale)),
        parcelScale, lx,
        (0.1016f * height).toInt() + (7 * lineScale - 7 * parcelScale) / 2,
        LABEL_TEXT,
    )

    // The counts line: an unanswered list reads "?",
    // never 0. While rows stand and no ask is out,
    // the removal hint rides beside it (step 356).
    val countsLine = parcelAccessCountsLine(state.access)
    drawText(
        pixels, width, height,
        countsLine,
        lineScale, lx, (0.1484f * height).toInt(), LABEL_TEXT,
    )
    if (!state.access.loading &&
        listedParcelAccessRows(state.access).isNotEmpty()
    ) {
        drawText(
            pixels, width, height,
            "TAP A ROW TO REMOVE",
            lineScale,
            lx + textWidth(countsLine, lineScale) + pxScale(12, height),
            (0.1484f * height).toInt(), LABEL_TEXT,
        )
    }

    val rows = listedParcelAccessRows(state.access)
    val pageCount = parcelAccessPageCount(rows.size)
    val page = state.page.coerceIn(0, pageCount - 1)
    if (rows.isNotEmpty()) {
        // Nine rows a page at 26 px pitch, each fitted
        // whole (the covenant rows' discipline). The
        // armed row (step 356) draws lit with its
        // TAP AGAIN tail; the rest stay dim.
        val pitch = pxScale(13, height) * 2
        parcelAccessPageRows(rows, page).forEachIndexed { i, row ->
            val armed = row == state.pendingRemoval
            val base = parcelAccessRowLine(row, state.names[row.agentId] ?: "")
            val line = (if (armed) "$base - TAP AGAIN TO REMOVE" else base)
                .uppercase()
            val scale = centredTextScale(line, spanPx, height, 2)
            val y = (0.2031f * height).toInt() + i * pitch +
                (pitch - 7 * scale) / 2
            drawText(
                pixels, width, height,
                line.take(centredTitleMaxChars(spanPx, scale)),
                scale, lx, y,
                if (armed) TITLE_TEXT else LABEL_TEXT,
            )
        }
        // The page, right-aligned over the rows' end —
        // only while more than one page stands.
        if (pageCount > 1) {
            val pageLine = "PAGE ${page + 1} OF $pageCount"
            drawText(
                pixels, width, height, pageLine, lineScale,
                lx + spanPx - textWidth(pageLine, lineScale),
                (0.1484f * height).toInt(), LABEL_TEXT,
            )
        }
    } else {
        // No row stands: LOADING... while an ask is
        // out, COULD NOT LOAD once it failed, NO ONE
        // LISTED once both lists answered empty — and
        // while one list answered empty and the other
        // is still out, LOADING... (the pending list
        // may yet bring rows).
        val hint = when {
            state.access.loading -> "LOADING..."
            state.access.failed -> "COULD NOT LOAD"
            state.access.allowed != null && state.access.banned != null -> "NO ONE LISTED"
            else -> "LOADING..."
        }
        drawTextCentred(
            pixels, width, height, hint,
            lineScale, width / 2, (0.3906f * height).toInt(), LABEL_TEXT,
        )
    }

    // ADD ALLOWED / ADD BANNED (step 362): lit while
    // armed for that list, dimmed while a list ask
    // or an add search is out — a tap then is inert
    // (the activity's guard). REFRESH: teal, dimmed
    // while an ask is out.
    drawParcelAccessButton(
        pixels, width, height, state,
        ParcelAccessPanelLayout.addAllowedButton, "ADD ALLOWED",
        valueScale,
        enabled = !state.access.loading && !state.addSearching,
        lit = state.addArmedKind == ParcelAccessKind.ALLOWED,
    )
    drawParcelAccessButton(
        pixels, width, height, state,
        ParcelAccessPanelLayout.addBannedButton, "ADD BANNED",
        valueScale,
        enabled = !state.access.loading && !state.addSearching,
        lit = state.addArmedKind == ParcelAccessKind.BANNED,
    )
    drawParcelAccessButton(
        pixels, width, height, state,
        ParcelAccessPanelLayout.refreshButton, "REFRESH",
        valueScale, enabled = !state.access.loading,
    )
    // PREV / NEXT: dimmed past either end, a tap then
    // inert; RETURN lit while armed (step 363), its
    // refusal named on the status line, never dimmed
    // into silence; BACK always live.
    drawParcelAccessButton(
        pixels, width, height, state,
        ParcelAccessPanelLayout.prevButton, "PREV",
        valueScale, enabled = page > 0,
    )
    drawParcelAccessButton(
        pixels, width, height, state,
        ParcelAccessPanelLayout.returnButton, "RETURN",
        valueScale, enabled = true, lit = state.returnArmed,
    )
    drawParcelAccessButton(
        pixels, width, height, state,
        ParcelAccessPanelLayout.backButton, "BACK",
        valueScale, enabled = true,
    )
    drawParcelAccessButton(
        pixels, width, height, state,
        ParcelAccessPanelLayout.nextButton, "NEXT",
        valueScale, enabled = page < pageCount - 1,
    )

    // The status line, centred at the bottom — red
    // when it is an error, fitted whole like the
    // covenant view's.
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

/** One button of the access view — dimmed while disabled, teal otherwise. */
private fun drawParcelAccessButton(
    pixels: ByteArray,
    width: Int,
    height: Int,
    state: ParcelAccessPanelState,
    rect: PanelRect,
    label: String,
    valueScale: Int,
    enabled: Boolean,
    lit: Boolean = false,
) {
    val (x, y, w, h) = intArrayOf(
        (rect.x * width).toInt(),
        (rect.y * height).toInt(),
        (rect.w * width).toInt(),
        (rect.h * height).toInt(),
    )
    val hovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
    val fill = when {
        !enabled && !lit -> BUTTON_FILL_BUSY
        hovered || lit -> BUTTON_FILL_HOVER
        else -> BUTTON_FILL
    }
    fillRect(pixels, width, height, x, y, w, h, fill)
    if (hovered && enabled) {
        drawRectOutline(pixels, width, height, x, y, w, h, pxScale(2, height), HOVER_OUTLINE)
    }
    val labelY = y + (h - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, label, valueScale, x + w / 2, labelY, BUTTON_TEXT)
}
