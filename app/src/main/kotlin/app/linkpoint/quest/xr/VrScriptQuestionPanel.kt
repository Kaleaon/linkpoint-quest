package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 30 — the script permission request view
 * (docs/M6-SCRIPT-QUESTION.md).
 *
 * Pure Kotlin, no Android imports: the question queue step
 * 30's model built ([VrScriptQuestions]) becomes something
 * the wearer can read and answer while in-world. The panel
 * is the same quad swapchain, the same panel geometry, the
 * same laser + trigger-click pointer as the form, the
 * keyboard, the capture view, the chat view and the rest —
 * no native change rides this step.
 *
 * The view: the object asking, the permissions it asks for
 * as a wrapped paragraph, and the answer — GRANT and DENY
 * side by side on the offer detail's answer row
 * ([OfferDetailLayout.acceptButton] /
 * [OfferDetailLayout.declineButton]) — one two-answer shape,
 * so the two can never drift. There is no IGNORE: a denial
 * IS the answer (ScriptAnswerYes carrying no permissions),
 * and the base has no local-only dismiss for a permission
 * request — dismissing one without answering would leave
 * the script waiting forever. Closing the chat panel
 * closes this view too, and the request stays queued; the
 * next arrival re-opens it, and the flat status line names
 * the waiting request meanwhile. The layout is the single
 * source of truth for both the pixels and the hit test,
 * the same discipline as the form, the keyboard and the
 * capture view: [ScriptQuestionPanelLayout] owns the rects
 * in panel fractions, the rasterizer draws them, and
 * [ScriptQuestionPanelLayout.hitAt] maps a click's UV to
 * the hit — so the drawn view and the clickable view can
 * never drift.
 *
 * A grant is all-or-nothing — the full requested set, the
 * base's rule — so the view lists every requested
 * permission before the buttons, and nothing about the
 * request is hidden behind a tap. Debit L$ is money, and
 * its label says so in the list; the wearer grants it with
 * eyes open or not at all. Step 159
 * (docs/M6-SCRIPT-QUESTION-PICK.md) adds the PICK mode:
 * the same view, the requested bits as toggle rows, so a
 * grant can carry a picked subset while GRANT keeps its
 * all-or-nothing meaning — the picker never hides a bit
 * GRANT would have given, and an unnamed bit rides the
 * draft untouched.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * How many permission lines the view shows — the answer row below needs the room.
 *
 * The cap is a guard, not a page size: the worst case — all
 * fifteen LSL permission bits set, a 244-character paragraph
 * — wraps to four lines at the DEFAULT 1024×512 panel (77
 * columns a line), so the cap never engages at the geometry
 * the shell builds, and a grant is never a blind tap. The
 * bound rides the panel's 2:1 aspect, not its absolute size
 * (the same four lines at 512×256), and harness section 192
 * pins it. A squarer panel would break it — eight lines at
 * 1:1 — so a future geometry change must re-prove the bound
 * first, or page the paragraph the step-137 dialog-scroll
 * way; it must never silently grow the cap.
 */
const val SCRIPT_QUESTION_PERMISSION_LINES: Int = 7

/**
 * The requested permissions as wrapped paragraph lines at
 * this panel size — the single source of truth for the
 * rasterizer and the harness, so the drawn lines and the
 * counted lines can never disagree. The paragraph is the
 * entry's labels comma-joined, wrapped to the permissions
 * area's width at this panel size; the full width, no
 * gutter — the question view has no scroll buttons, because
 * the worst case fits (see [SCRIPT_QUESTION_PERMISSION_LINES]).
 */
fun questionPermissionWrapped(entry: ScriptQuestionEntry, width: Int, height: Int): List<String> {
    val lineScale = pxScale(2, height)
    val paragraphMaxChars = max(
        1,
        (ScriptQuestionPanelLayout.permissionsArea.w * width).toInt() / (6 * lineScale),
    )
    val paragraph = entry.permissionLabels.joinToString(", ")
    return wrapDialogMessage(paragraph, paragraphMaxChars)
}

/**
 * Which script-permission view the panel shows — the
 * request (ASK) or the per-permission picker (PICK, M6
 * step 159).
 */
enum class ScriptQuestionPanelMode {
    ASK,
    PICK,
}

/**
 * One snapshot of the script permission view, as the panel
 * draws it. [entry] is the queued request the panel shows
 * (the queue's current, or null when the queue cleared
 * under it — the activity falls back, never a dead view).
 * [hover] is the loop thread's live hover. [status] is the
 * one-line confirmation / refusal shown at the bottom.
 * [mode] picks the view: ASK draws the request with GRANT
 * / DENY (+ PICK); PICK draws [pickLines] (the visible
 * slice of the request's pick lines, paged at
 * [SCRIPT_QUESTION_PICK_VISIBLE_ROWS]) with APPLY in the
 * free band and PREV / BACK / NEXT in the footer.
 * [pickLineCount] is the full line count and [pickPage] /
 * [pickPageCount] drive the PREV / NEXT dimming.
 * [pickApplyLit] lights APPLY exactly while a picked
 * subset stands. [pickedCount] / [requestedCount] are the
 * title's counts.
 */
data class ScriptQuestionPanelState(
    val entry: ScriptQuestionEntry? = null,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    val mode: ScriptQuestionPanelMode = ScriptQuestionPanelMode.ASK,
    val pickLines: List<ScriptPermissionPickLine> = emptyList(),
    val pickLineCount: Int = 0,
    val pickPage: Int = 0,
    val pickPageCount: Int = 1,
    val pickApplyLit: Boolean = false,
    val pickedCount: Int = 0,
    val requestedCount: Int = 0,
) {
    // The entry, hover, status and pick lines
    // never ride a toString (M6 step 523);
    // mode, counts and flags stay.
    override fun toString(): String =
        "ScriptQuestionPanelState(" +
            "entry=<redacted:${entry != null}>, " +
            "hover=<redacted:${hover != null}>, " +
            "status=<redacted>, " +
            "statusError=$statusError, mode=$mode, " +
            "pickLines=<redacted:${pickLines.size}>, " +
            "pickLineCount=$pickLineCount, " +
            "pickPage=$pickPage, " +
            "pickPageCount=$pickPageCount, " +
            "pickApplyLit=$pickApplyLit, " +
            "pickedCount=$pickedCount, " +
            "requestedCount=$requestedCount)"
}

/** One hit of the script permission view — GRANT, DENY, PICK, or MUTE. */
sealed interface ScriptQuestionPanelHit {
    /** GRANT — answers the request with the full requested permission set. */
    object Grant : ScriptQuestionPanelHit
    /** DENY — answers the request with no permissions (a reply, not silence). */
    object Deny : ScriptQuestionPanelHit
    /**
     * PICK — opens the per-permission picker (M6 step 159,
     * docs/M6-SCRIPT-QUESTION-PICK.md): the requested bits
     * as toggle rows, seeded from the full requested set,
     * so the wearer grants a picked subset instead of the
     * whole set. Sends nothing by itself.
     */
    object Pick : ScriptQuestionPanelHit
    /**
     * MUTE — denies the request first (a reply, not
     * silence — the step-30 rule) and then mutes the
     * object (M6 step 35, docs/M6-MUTE.md): the object
     * joins this login's mute set, its queued requests
     * drop, and the grid records the mute.
     */
    object Mute : ScriptQuestionPanelHit
}

/** One hit of the per-permission picker — a pick row, a footer button, or APPLY. */
sealed interface ScriptQuestionPickHit {
    /** A tap on the [index]-th visible pick row — toggles that permission (a header/unknown tap is not a hit). */
    data class Row(val index: Int) : ScriptQuestionPickHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : ScriptQuestionPickHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : ScriptQuestionPickHit
    /** BACK — returns to the request view, the draft standing. */
    object Back : ScriptQuestionPickHit
    /** APPLY — sends the picked subset (a refused draft answers with its refusal). */
    object Apply : ScriptQuestionPickHit
}

/**
 * The script permission view's layout in panel fractions —
 * the one definition the rasterizer draws and [hitAt]
 * hit-tests. The panel is 1024×512 by default
 * (VrPanelGeometry.DEFAULT); the fractions are the
 * 1024×512 pixel layout (title at y 20, the FROM line at y
 * 48, the REQUESTS label at y 76, the permission paragraph
 * at y 104..300, GRANT / DENY on the offer detail's answer
 * row at y 320..372, the status line at y 478), so the
 * layout survives any panel size. GRANT / DENY are the
 * offer detail's rects ([OfferDetailLayout.acceptButton] /
 * [OfferDetailLayout.declineButton]) — one two-answer
 * shape, so the two can never drift.
 */
object ScriptQuestionPanelLayout {
    /** The FROM line — one line at 14 px type, the object + owner. */
    val fromArea = PanelRect(0.0469f, 0.0938f, 0.9062f, 0.0547f)
    /** The REQUESTS label — one line at 14 px type, above the paragraph. */
    val requestsLabelArea = PanelRect(0.0469f, 0.1484f, 0.9062f, 0.0547f)
    /** The permission paragraph's area — seven lines at 28 px pitch, 14 px type. */
    val permissionsArea = PanelRect(0.0469f, 0.2031f, 0.9062f, 0.3828f)
    /** GRANT — left half of the answer row (the offer detail's ACCEPT rect). */
    val grantButton = OfferDetailLayout.acceptButton
    /** DENY — right half of the answer row (the offer detail's DECLINE rect). */
    val denyButton = OfferDetailLayout.declineButton
    /**
     * MUTE — top-right, the dialog view's rect
     * ([ScriptDialogPanelLayout.muteButton]): the wearer's
     * hand finds the mute in the same place on both views.
     */
    val muteButton = ScriptDialogPanelLayout.muteButton
    /**
     * PICK — full width in the free band between the answer
     * row and the status line (M6, step 159), the list
     * layout's BACK row at y 392..436: the answer row ends
     * at y 372 px and the status line sits at y 478 px, so
     * the button sits in the gap with room either side. It
     * opens the per-permission picker, never sends.
     */
    val pickButton = PanelRect(0.0469f, 0.7656f, 0.9062f, 0.0859f)
    /**
     * APPLY — full width in the free band between the pick
     * rows and the footer (M6, step 159), the roles list's
     * band rect at y 340..384 px (step 222 split
     * the band only on the roles list): the pick rows end at y
     * 300 px and the footer sits at y 392 px, so the button
     * sits in the gap with room either side. Lit exactly
     * while a picked subset stands.
     */
    val applyButton = GroupRolesPanelLayout.bandButton
    /** PREV — left of BACK in the footer band, the roles list's footer shape. */
    val pickPrevButton = GroupRolesPanelLayout.prevButton
    /** BACK — the list layout's own BACK, centred under the rows. */
    val pickBackButton = GroupRolesPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the roles list's footer shape. */
    val pickNextButton = GroupRolesPanelLayout.nextButton

    /**
     * The question hit at a click's UV, or null when the
     * click lands on no hit (title, FROM, the permission
     * list, gaps, status line). MUTE wins over GRANT / DENY
     * — the rects do not overlap, so the order is only a
     * guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float, entry: ScriptQuestionEntry): ScriptQuestionPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (muteButton.contains(u, v)) return ScriptQuestionPanelHit.Mute
        if (grantButton.contains(u, v)) return ScriptQuestionPanelHit.Grant
        if (denyButton.contains(u, v)) return ScriptQuestionPanelHit.Deny
        if (pickButton.contains(u, v)) return ScriptQuestionPanelHit.Pick
        return null
    }

    /**
     * The visible pick row index at a click's UV, or null
     * when the click lands outside the pick rows' area
     * (the permission paragraph's area, y 104..300 — seven
     * rows at 28 px pitch). The caller resolves the index
     * against the visible lines — a row past the last line
     * is an empty row, never a permission. A non-finite UV
     * is no row, never a crash.
     */
    fun pickRowAt(u: Float, v: Float): Int? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (!permissionsArea.contains(u, v)) return null
        val row = ((v - permissionsArea.y) / (permissionsArea.h / SCRIPT_QUESTION_PICK_VISIBLE_ROWS)).toInt()
        return row.coerceIn(0, SCRIPT_QUESTION_PICK_VISIBLE_ROWS - 1)
    }

    /**
     * The picker hit at a click's UV, or null when the
     * click lands on no hit (title, FROM, the PICK label,
     * gaps, status line). The footer buttons win over a
     * row, APPLY wins over the footer — the rects do not
     * overlap, so the order is only a guard. A non-finite
     * UV is no hit, never a crash.
     */
    fun pickHitAt(u: Float, v: Float): ScriptQuestionPickHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (pickBackButton.contains(u, v)) return ScriptQuestionPickHit.Back
        if (pickPrevButton.contains(u, v)) return ScriptQuestionPickHit.Prev
        if (pickNextButton.contains(u, v)) return ScriptQuestionPickHit.Next
        if (applyButton.contains(u, v)) return ScriptQuestionPickHit.Apply
        val row = pickRowAt(u, v) ?: return null
        return ScriptQuestionPickHit.Row(row)
    }
}

/**
 * Renders the script permission view into RGBA8 pixels, top
 * row first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view and the dialog view, so the upload
 * swizzles R↔B for a BGRA runtime exactly like the copy
 * does. [width] / [height] must be positive (a programming
 * error throws); any size works — the layout is fractional,
 * the font scales with the height.
 *
 * The title names the view ("SCRIPT PERMISSION"); the FROM
 * line names the object (plus its owner when the grid sent
 * one); the REQUESTS paragraph lists every requested
 * permission, comma-joined and wrapped to the panel's
 * width — seven lines at most, and fifteen labels fit in
 * four — so a grant is never a blind tap. GRANT and DENY
 * sit side by side on the answer row, teal with a hover
 * outline, like the offer view's ACCEPT / DECLINE, and
 * PICK PERMISSIONS sits full width below them, opening the
 * picker (M6 step 159): the requested bits as toggle rows
 * in the paragraph's area — a picked permission bright
 * with "[X] ", an unpicked one dim with "[ ] ", the
 * unknown-bits line dim — with APPLY, lit exactly while a
 * picked subset stands, and PREV / BACK / NEXT in the
 * footer. A long FROM line fits whole at a stepped-down
 * scale (step 309), clipping only at the scale-1 floor.
 * A status longer than the panel clips to its centred prefix.
 * With no request queued the view draws its empty hint, so
 * an empty queue reads as empty, never as a broken panel.
 */
fun renderScriptQuestionPanelPixels(
    state: ScriptQuestionPanelState,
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

    // Title, centred — "SCRIPT PERMISSION" on the request,
    // the picker's title (with the picked count and the
    // page) while picking.
    val title = if (state.mode == ScriptQuestionPanelMode.PICK) {
        questionPickTitle(state.pickedCount, state.requestedCount, state.pickPage, state.pickPageCount)
    } else {
        "SCRIPT PERMISSION"
    }
    val maxTitleChars = max(1, width / (6 * titleScale))
    drawTextCentred(
        pixels, width, height, title.take(maxTitleChars), titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // MUTE: teal, top-right — denies this request first
    // and then mutes the object (M6 step 35,
    // docs/M6-MUTE.md). Drawn before the entry check, like
    // the dialog view's MUTE and IGNORE — the view's
    // chrome, not the entry's.
    val (mx0, my0, mw0, mh0) = intArrayOf(
        (ScriptQuestionPanelLayout.muteButton.x * width).toInt(),
        (ScriptQuestionPanelLayout.muteButton.y * height).toInt(),
        (ScriptQuestionPanelLayout.muteButton.w * width).toInt(),
        (ScriptQuestionPanelLayout.muteButton.h * height).toInt(),
    )
    val muteHovered = state.hover?.let { ScriptQuestionPanelLayout.muteButton.contains(it.u, it.v) } ?: false
    fillRect(pixels, width, height, mx0, my0, mw0, mh0, if (muteHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (muteHovered) {
        drawRectOutline(pixels, width, height, mx0, my0, mw0, mh0, pxScale(2, height), HOVER_OUTLINE)
    }
    val muteY = my0 + (mh0 - 7 * lineScale) / 2
    drawTextCentred(pixels, width, height, "MUTE", lineScale, mx0 + mw0 / 2, muteY, BUTTON_TEXT)

    val entry = state.entry
    if (entry == null) {
        drawTextCentred(
            pixels, width, height, "NO PERMISSION REQUESTS", lineScale,
            width / 2, (0.30f * height).toInt(), LABEL_TEXT,
        )
    } else {
        // FROM: the object, plus its owner when the grid sent
        // one — the grid's own words, never an invented name.
        // Both modes show it, so the wearer picking always
        // knows whose request the bits belong to.
        fun drawFrom() {
            val (fx, fy, fw) = intArrayOf(
                (ScriptQuestionPanelLayout.fromArea.x * width).toInt(),
                (ScriptQuestionPanelLayout.fromArea.y * height).toInt(),
                (ScriptQuestionPanelLayout.fromArea.w * width).toInt(),
            )
            val from = buildString {
                append("FROM: ${entry.objectName.ifBlank { "Object" }}")
                if (entry.objectOwner.isNotBlank()) append(" — ${entry.objectOwner}")
            }
            // FROM fits whole (step 309): the FROM
            // area holds only 77 chars at line type
            // at the default panel, while the object
            // / owner names are grid-supplied and
            // uncapped, so their tail clipped on the
            // very view the wearer grants from. The
            // line steps down via centredTextScale
            // from base type 2, capped at that
            // scale's span, vertically centred in
            // the line's glyph box (fy is the glyph
            // top, not a pitch top, so a line of 77
            // or fewer draws exactly as before); a
            // longer line clips only at the scale-1
            // floor (154 held). Both modes share
            // this draw, so the picker fits too. The
            // REQUESTS paragraph wraps whole and is
            // untouched.
            val fromScale = centredTextScale(from, fw, height, 2)
            val fromY = fy + (7 * lineScale - 7 * fromScale) / 2
            drawText(
                pixels, width, height,
                from.take(centredTitleMaxChars(fw, fromScale)),
                fromScale, fx, fromY, VALUE_TEXT,
            )
        }
        if (state.mode == ScriptQuestionPanelMode.PICK) {
            drawFrom()
            // PICK: the label, then the requested bits as
            // toggle rows in the paragraph's area — seven
            // rows at 28 px pitch. A picked permission draws
            // bright with "[X] ", an unpicked one dim with
            // "[ ] ", the unknown-bits line dim — the roles
            // picker's shape, so a picked subset reads before
            // it is sent. No lines at all (questions 0) reads
            // "NO PERMISSIONS REQUESTED", never a dead picker.
            val (rx, ry) = intArrayOf(
                (ScriptQuestionPanelLayout.requestsLabelArea.x * width).toInt(),
                (ScriptQuestionPanelLayout.requestsLabelArea.y * height).toInt(),
            )
            drawText(pixels, width, height, "PICK:", lineScale, rx, ry, LABEL_TEXT)
            val (px, py, pw) = intArrayOf(
                (ScriptQuestionPanelLayout.permissionsArea.x * width).toInt(),
                (ScriptQuestionPanelLayout.permissionsArea.y * height).toInt(),
                (ScriptQuestionPanelLayout.permissionsArea.w * width).toInt(),
            )
            val linePitch = pxScale(14, height) * 2
            val maxChars = max(1, pw / (6 * lineScale))
            if (state.pickLines.isEmpty()) {
                drawTextCentred(
                    pixels, width, height, "NO PERMISSIONS REQUESTED", lineScale,
                    px + pw / 2, py + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
                )
            } else {
                val shown = state.pickLines.take(SCRIPT_QUESTION_PICK_VISIBLE_ROWS)
                shown.forEachIndexed { i, line ->
                    val y = py + i * linePitch + (linePitch - 7 * lineScale) / 2
                    when (line) {
                        is ScriptPermissionPickLine.Permission -> {
                            val mark = if (line.picked) "[X] " else "[ ] "
                            drawText(
                                pixels, width, height, (mark + line.label).take(maxChars),
                                lineScale, px, y, if (line.picked) VALUE_TEXT else LABEL_TEXT,
                            )
                        }
                        is ScriptPermissionPickLine.Unknown -> drawText(
                            pixels, width, height,
                            unknownPermissionBitsLabel(line.bits).take(maxChars),
                            lineScale, px, y, LABEL_TEXT,
                        )
                    }
                }
            }
            // APPLY: teal, full width in the free band between
            // the rows and the footer — the roles list's
            // create rect — lit exactly while a picked subset
            // stands, dimmed otherwise, so a tap on an unlit
            // APPLY can only say why, never send a no-op.
            val (ax, ay, aw, ah) = intArrayOf(
                (ScriptQuestionPanelLayout.applyButton.x * width).toInt(),
                (ScriptQuestionPanelLayout.applyButton.y * height).toInt(),
                (ScriptQuestionPanelLayout.applyButton.w * width).toInt(),
                (ScriptQuestionPanelLayout.applyButton.h * height).toInt(),
            )
            val applyHovered = state.pickApplyLit && state.hover?.let {
                ScriptQuestionPanelLayout.applyButton.contains(it.u, it.v)
            } ?: false
            val applyFill = when {
                !state.pickApplyLit -> BUTTON_FILL_BUSY
                applyHovered -> BUTTON_FILL_HOVER
                else -> BUTTON_FILL
            }
            fillRect(pixels, width, height, ax, ay, aw, ah, applyFill)
            if (applyHovered) {
                drawRectOutline(pixels, width, height, ax, ay, aw, ah, pxScale(2, height), HOVER_OUTLINE)
            }
            val applyY = ay + (ah - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, "APPLY", valueScale, ax + aw / 2, applyY, BUTTON_TEXT)
            // The footer: PREV / BACK / NEXT. A button past
            // its end draws dimmed ([BUTTON_FILL_BUSY], the
            // offer view's dimmed-button idiom); a hovered
            // live button wears the hover fill + outline.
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
            drawFooterButton(ScriptQuestionPanelLayout.pickPrevButton, "PREV", state.pickPage <= 0)
            drawFooterButton(ScriptQuestionPanelLayout.pickBackButton, "BACK", false)
            drawFooterButton(ScriptQuestionPanelLayout.pickNextButton, "NEXT", state.pickPage >= state.pickPageCount - 1)
        } else {
            drawFrom()
            // REQUESTS: the label, then the requested permissions
            // as one wrapped paragraph — every permission the
            // grant would give, before the buttons, so a grant is
            // never a blind tap.
            val (rx, ry) = intArrayOf(
                (ScriptQuestionPanelLayout.requestsLabelArea.x * width).toInt(),
                (ScriptQuestionPanelLayout.requestsLabelArea.y * height).toInt(),
            )
            drawText(pixels, width, height, "REQUESTS:", lineScale, rx, ry, LABEL_TEXT)
            val (px, py) = intArrayOf(
                (ScriptQuestionPanelLayout.permissionsArea.x * width).toInt(),
                (ScriptQuestionPanelLayout.permissionsArea.y * height).toInt(),
            )
            val wrapped = questionPermissionWrapped(entry, width, height)
                .take(SCRIPT_QUESTION_PERMISSION_LINES)
            val linePitch = pxScale(14, height) * 2
            wrapped.forEachIndexed { i, line ->
                val y = py + i * linePitch + (linePitch - 7 * lineScale) / 2
                drawText(pixels, width, height, line, lineScale, px, y, VALUE_TEXT)
            }

            // GRANT / DENY: teal with a hover outline, on the
            // offer detail's answer row — the same two-answer
            // shape as ACCEPT / DECLINE.
            for ((rect, label) in listOf(
                ScriptQuestionPanelLayout.grantButton to "GRANT",
                ScriptQuestionPanelLayout.denyButton to "DENY",
            )) {
                val (bx, by, bw, bh) = intArrayOf(
                    (rect.x * width).toInt(),
                    (rect.y * height).toInt(),
                    (rect.w * width).toInt(),
                    (rect.h * height).toInt(),
                )
                val hovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
                fillRect(pixels, width, height, bx, by, bw, bh, if (hovered) BUTTON_FILL_HOVER else BUTTON_FILL)
                if (hovered) {
                    drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
                }
                val labelY = by + (bh - 7 * valueScale) / 2
                drawTextCentred(
                    pixels, width, height, label, valueScale, bx + bw / 2, labelY, BUTTON_TEXT,
                )
            }

            // PICK: teal with a hover outline, full width in
            // the free band between the answer row and the
            // status line — it opens the picker, never sends.
            val (kx, ky, kw, kh) = intArrayOf(
                (ScriptQuestionPanelLayout.pickButton.x * width).toInt(),
                (ScriptQuestionPanelLayout.pickButton.y * height).toInt(),
                (ScriptQuestionPanelLayout.pickButton.w * width).toInt(),
                (ScriptQuestionPanelLayout.pickButton.h * height).toInt(),
            )
            val pickHovered = state.hover?.let { ScriptQuestionPanelLayout.pickButton.contains(it.u, it.v) } ?: false
            fillRect(pixels, width, height, kx, ky, kw, kh, if (pickHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
            if (pickHovered) {
                drawRectOutline(pixels, width, height, kx, ky, kw, kh, pxScale(2, height), HOVER_OUTLINE)
            }
            val pickY = ky + (kh - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, "PICK PERMISSIONS", valueScale, kx + kw / 2, pickY, BUTTON_TEXT)
        }
    }

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 319): the status embeds
    // uncapped text (MUTED names the object), while
    // status type holds only 85 chars at the default
    // panel, so the tail clipped. The line steps down
    // via centredTextScale from base type 2 over the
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
