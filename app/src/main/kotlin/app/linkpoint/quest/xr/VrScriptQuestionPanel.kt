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
 * eyes open or not at all.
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
 * One snapshot of the script permission view, as the panel
 * draws it. [entry] is the queued request the panel shows
 * (the queue's current, or null when the queue cleared
 * under it — the activity falls back, never a dead view).
 * [hover] is the loop thread's live hover. [status] is the
 * one-line confirmation / refusal shown at the bottom.
 */
data class ScriptQuestionPanelState(
    val entry: ScriptQuestionEntry? = null,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
)

/** One hit of the script permission view — GRANT, DENY, or MUTE. */
sealed interface ScriptQuestionPanelHit {
    /** GRANT — answers the request with the full requested permission set. */
    object Grant : ScriptQuestionPanelHit
    /** DENY — answers the request with no permissions (a reply, not silence). */
    object Deny : ScriptQuestionPanelHit
    /**
     * MUTE — denies the request first (a reply, not
     * silence — the step-30 rule) and then mutes the
     * object (M6 step 35, docs/M6-MUTE.md): the object
     * joins this login's mute set, its queued requests
     * drop, and the grid records the mute.
     */
    object Mute : ScriptQuestionPanelHit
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
        return null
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
 * outline, like the offer view's ACCEPT / DECLINE. A
 * status longer than the panel clips to its centred prefix.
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
    val pixels = ByteArray(width * height * 4)
    val titleScale = pxScale(4, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred.
    drawTextCentred(
        pixels, width, height, "SCRIPT PERMISSION", titleScale,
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
        val (fx, fy, fw) = intArrayOf(
            (ScriptQuestionPanelLayout.fromArea.x * width).toInt(),
            (ScriptQuestionPanelLayout.fromArea.y * height).toInt(),
            (ScriptQuestionPanelLayout.fromArea.w * width).toInt(),
        )
        val fromMaxChars = max(1, fw / (6 * lineScale))
        val from = buildString {
            append("FROM: ${entry.objectName.ifBlank { "Object" }}")
            if (entry.objectOwner.isNotBlank()) append(" — ${entry.objectOwner}")
        }
        drawText(
            pixels, width, height, from.take(fromMaxChars),
            lineScale, fx, fy, VALUE_TEXT,
        )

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
    }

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
