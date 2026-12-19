package app.linkpoint.quest.xr

import kotlin.math.max
import kotlin.math.min

/**
 * M6 parity, step 61 — the group-notice composer view
 * (docs/M6-GROUP-NOTICE-SEND.md).
 *
 * Pure Kotlin, no Android imports: the composer the wearer
 * types a group notice into, reached from the notices
 * list's COMPOSE button (the free band between the rows
 * and the footer, the teleport view's LURES / HISTORY
 * shape). The panel is the same quad swapchain, the same
 * panel geometry, the same laser + trigger-click pointer
 * as the form, the keyboard, the capture view, the chat
 * view, the IM view, the group view, the offer view, the
 * friend view, the inventory view, the mute-list view, the
 * membership view and the notices view — no native change
 * rides this step.
 *
 * Two fields, one row each: SUBJECT and MESSAGE — each a
 * value box in the chat composer's shape (the draft
 * windowed to the cursor, with the caret, "TAP TO TYPE"
 * while empty), each opening the VR keyboard on its own
 * field (NOTICE_SUBJECT / NOTICE_BODY) when tapped, DONE
 * returning to the composer with the draft standing. Under
 * them the packed notice previews as the grid will receive
 * it — `subject|body`, wrapped whole under its PREVIEW
 * label, paged two lines at a time and filtered by its
 * displayed wrapped lines (step 251 — docs/M6-NOTICE-
 * PREVIEW-FILTER.md; it used to cut at three lines with
 * "..." and the rest was unreachable before sending) — so
 * the wearer sees the send before sending it. SEND sits
 * beside BACK on the offer detail's answer row: teal while
 * the draft can send, dimmed while the subject or the
 * body is blank (a tap on a dimmed SEND still says why,
 * the chat SEND's rule — the refusal names the missing
 * half, never a silent nothing).
 *
 * The draft stands across close (the chat draft's rule)
 * and across Exit VR, like the notices view itself; it
 * clears on a fresh login, when its group leaves, and on
 * a successful send — the wearer sees the notice in the
 * list when the grid's push, or the re-fetch after the
 * send, brings it back, which is the confirmation. An
 * attachment rides the bucket when one is picked (M6,
 * step 62 — docs/M6-GROUP-NOTICE-ATTACH.md): the ATTACH
 * band under the answer row opens the item picker, and
 * the picked item's name reads on the button until it is
 * cleared or sent.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many wrapped preview lines one composer page shows (step 251): the preview used to cap the packed notice at three lines with "..." and the rest was unreachable; now it pages whole, two lines a page under its label, and filters. */
const val GROUP_NOTICE_SEND_PREVIEW_MAX_LINES: Int = 2

/**
 * One snapshot of the group-notice composer, as the panel
 * draws it. [subject] / [body] are the drafts with their
 * cursors ([subjectCursor] / [bodyCursor]); [groupName]
 * is the membership's display name, so the title names
 * the group the notice goes to. [attachmentName] is the
 * picked attachment's name, or null when none is picked
 * (M6, step 62) — it reads on the ATTACH band, and the
 * band splits into ATTACH + CLEAR while one stands.
 * [hover] is the loop thread's live hover. [status] is
 * the one-line confirmation / refusal shown at the
 * bottom.
 */
data class GroupNoticeSendPanelState(
    val subject: String = "",
    val subjectCursor: Int = 0,
    val body: String = "",
    val bodyCursor: Int = 0,
    val groupName: String = "",
    val attachmentName: String? = null,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /**
     * The notice-preview filter query standing
     * (step 251 — docs/M6-NOTICE-PREVIEW-
     * FILTER.md): blank is no filter. One query
     * for the composer's draft — it stands and
     * clears with the draft itself, so it never
     * narrows another notice's preview.
     */
    val previewFilterQuery: String = "",
    /** The preview page standing (step 251) — clamped in the renderer and written back by the activity. */
    val previewPage: Int = 0,
) {
    // The subject and body are the wearer's unsent draft,
    // the status can embed them, and the preview filter
    // query is text the wearer typed: none of them ride a
    // toString (M6 step 507).
    override fun toString(): String =
        "GroupNoticeSendPanelState(" +
            "subject=<redacted>, " +
            "subjectCursor=$subjectCursor, " +
            "body=<redacted>, bodyCursor=$bodyCursor, " +
            "groupName=$groupName, " +
            "attachmentName=$attachmentName, " +
            "hover=$hover, status=<redacted>, " +
            "statusError=$statusError, " +
            "previewFilterQuery=<redacted>, " +
            "previewPage=$previewPage)"
}

/** One hit of the notice composer — a field box, SEND, BACK, the ATTACH band, or FILTER, PREV or NEXT (step 251). */
sealed interface GroupNoticeSendHit {
    /** SUBJECT — opens the VR keyboard on NOTICE_SUBJECT. */
    object Subject : GroupNoticeSendHit
    /** MESSAGE — opens the VR keyboard on NOTICE_BODY. */
    object Message : GroupNoticeSendHit
    /** SEND — sends the notice (a blank draft answers with its refusal). */
    object Send : GroupNoticeSendHit
    /** BACK — returns to the notice list, the draft standing. */
    object Back : GroupNoticeSendHit
    /** ATTACH — opens the item picker (M6, step 62). */
    object Attach : GroupNoticeSendHit
    /** CLEAR — drops the picked attachment, the draft standing (M6, step 62). */
    object ClearAttachment : GroupNoticeSendHit
    /**
     * FILTER — opens the keyboard for a preview
     * query, or clears the standing one (step
     * 251): the object inspector's FILTER (step
     * 250) on the PREVIEW label band, narrowing
     * the packed notice's wrapped lines. It draws
     * only while a preview stands (a draft, or a
     * query over a blanked draft), and the hit
     * lands only then too.
     */
    object Filter : GroupNoticeSendHit
    /** PREV — one preview page back (a no-op on the first page, step 251). */
    object Prev : GroupNoticeSendHit
    /** NEXT — one preview page forward (a no-op on the last page, step 251). */
    object Next : GroupNoticeSendHit
}

/**
 * The notice composer's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests.
 * The panel is 1024×512 by default (VrPanelGeometry.DEFAULT);
 * the fractions are the 1024×512 pixel layout (the subject
 * box at y 64..116, the message box at y 152..204, the
 * preview label band at y 224..252 and its lines at
 * y 252..308 (step 251), SEND / BACK at y 320..372, the
 * offer detail's answer row, the ATTACH band at y 384..436,
 * the status line at y 478), so the layout survives any panel size.
 */
object GroupNoticeSendLayout {
    /** SUBJECT — the full-width value box, the chat composer's shape. */
    val subjectBox = PanelRect(0.0469f, 0.1250f, 0.9062f, 0.1016f)
    /** MESSAGE — the full-width value box, under the subject. */
    val messageBox = PanelRect(0.0469f, 0.2969f, 0.9062f, 0.1016f)
    /** The preview area — the label band and the wrapped lines of the packed notice. */
    val previewArea = PanelRect(0.0469f, 0.4375f, 0.9062f, 0.1641f)
    /** PREVIEW — the label row (step 251); the wrapped lines live below it. */
    val previewLabelRow = PanelRect(0.0469f, 0.4375f, 0.9062f, 0.0547f)
    /** The wrapped PREVIEW lines — two lines at 28 px pitch (step 251). */
    val previewLinesArea = PanelRect(0.0469f, 0.4922f, 0.9062f, 0.1094f)
    /**
     * FILTER / PREV / NEXT — the preview paging
     * band (step 251 — docs/M6-NOTICE-PREVIEW-
     * FILTER.md): every lower band is spoken for
     * (SEND / BACK, ATTACH, the status line), so
     * the three ride the PREVIEW label band itself
     * — y 224..252 at the default panel size, the
     * row between the message box (ending y 204,
     * a 20 px gap) and the preview lines
     * (starting y 252), 28 px tall, the row's own
     * pitch. FILTER x 404..524, PREV x 548..668,
     * NEXT x 692..812 — the role label band's x
     * geometry (step 246), and the label with its
     * counts keeps x 48..380 left of FILTER. They
     * draw only while a preview stands; FILTER lit
     * while a query stands, PREV / NEXT dimmed
     * past either end.
     */
    val previewFilterButton = PanelRect(0.3945f, 0.4375f, 0.1172f, 0.0547f)
    /** PREV — one preview page back (step 251), the label band's middle button. */
    val previewPrevButton = PanelRect(0.5352f, 0.4375f, 0.1172f, 0.0547f)
    /** NEXT — one preview page forward (step 251), the label band's right button. */
    val previewNextButton = PanelRect(0.6758f, 0.4375f, 0.1172f, 0.0547f)
    /** SEND — left half of the answer row, the offer detail's shape. */
    val sendButton = PanelRect(0.0469f, 0.625f, 0.4297f, 0.1016f)
    /** BACK — right half of the answer row, the offer detail's shape. */
    val backButton = PanelRect(0.5234f, 0.625f, 0.4297f, 0.1016f)
    /** ATTACH — full width in the free band under the answer row, while no attachment is picked. */
    val attachButton = PanelRect(0.0469f, 0.75f, 0.9062f, 0.1016f)
    /** ATTACH — left two-thirds of the band while an attachment stands (tap to change it). */
    val attachButtonAttached = PanelRect(0.0469f, 0.75f, 0.6016f, 0.1016f)
    /** CLEAR — right third of the band while an attachment stands. */
    val clearAttachButton = PanelRect(0.6719f, 0.75f, 0.2812f, 0.1016f)

    /**
     * The composer hit at a click's UV, or null when the click
     * lands on no hit (title, preview lines, gaps, status
     * line). SEND wins over BACK — the rects do not overlap,
     * so the order is only a guard. [hasAttachment] splits
     * the ATTACH band: without one the whole band opens the
     * picker, with one the right third clears it and the
     * left two-thirds re-open the picker to change it.
     * [previewVisible] gates FILTER / PREV / NEXT on a
     * preview standing (step 251). A non-finite UV is no
     * hit, never a crash.
     */
    fun hitAt(u: Float, v: Float, hasAttachment: Boolean = false, previewVisible: Boolean = false): GroupNoticeSendHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        // FILTER / PREV / NEXT (step 251): the label
        // band's buttons, live exactly while a
        // preview stands — the rects touch no other
        // hit (the message box ends above them, the
        // preview lines start where they end), so
        // the order is only a guard.
        if (previewVisible && previewFilterButton.contains(u, v)) return GroupNoticeSendHit.Filter
        if (previewVisible && previewPrevButton.contains(u, v)) return GroupNoticeSendHit.Prev
        if (previewVisible && previewNextButton.contains(u, v)) return GroupNoticeSendHit.Next
        if (sendButton.contains(u, v)) return GroupNoticeSendHit.Send
        if (backButton.contains(u, v)) return GroupNoticeSendHit.Back
        if (hasAttachment) {
            if (clearAttachButton.contains(u, v)) return GroupNoticeSendHit.ClearAttachment
            if (attachButtonAttached.contains(u, v)) return GroupNoticeSendHit.Attach
        } else if (attachButton.contains(u, v)) {
            return GroupNoticeSendHit.Attach
        }
        if (subjectBox.contains(u, v)) return GroupNoticeSendHit.Subject
        if (messageBox.contains(u, v)) return GroupNoticeSendHit.Message
        return null
    }
}

/**
 * Renders the group-notice composer into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard, the
 * capture view, the chat view, the IM view, the group view,
 * the offer view, the friend view, the inventory view, the
 * mute-list view, the membership view and the notices view,
 * so the upload swizzles R↔B for a BGRA runtime exactly like
 * the copy does. [width] / [height] must be positive (a
 * programming error throws); any size works — the layout is
 * fractional, the font scales with the height.
 *
 * The title names the group ("NEW NOTICE - <group>") when
 * the group is known, so the wearer never posts to a group
 * they cannot name. Each field box draws its draft windowed
 * to the cursor with the caret (the chat composer's shape),
 * or its hint while empty ("SUBJECT - TAP TO TYPE" /
 * "MESSAGE - TAP TO TYPE"). The preview draws the packed
 * notice as the grid will receive it, dim, wrapped whole
 * and paged two lines at a time under its PREVIEW label
 * with FILTER / PREV / NEXT on the label band (step 251)
 * — nothing while both fields are blank and no query
 * stands, so an empty composer reads as empty, never as
 * a notice that says "|"; under a query a blanked draft
 * reads NO MATCHES like any preview with no matching
 * line. SEND draws teal while the draft can send, dimmed
 * while the subject or the body is blank; BACK draws teal.
 * The ATTACH band under the answer row reads "ATTACH ITEM"
 * while no attachment is picked; with one it reads
 * "ATTACHED: <name>" on its left two-thirds (tap to change
 * it) and "CLEAR" on its right third — the name clips to
 * the button, never off the panel. The preview is text
 * only: the attachment rides the bucket, not the text, so
 * the button is the only place it shows. A status longer
 * than the panel clips to its centred prefix.
 */
fun renderGroupNoticeSendPanelPixels(
    state: GroupNoticeSendPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = ByteArray(width * height * 4)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred — with the group when it is known.
    val title = if (state.groupName.isBlank()) {
        "NEW NOTICE"
    } else {
        "NEW NOTICE - ${state.groupName}"
    }
    // Fitted whole (step 265): a long group name steps
    // the title down instead of clipping its tail.
    val fittedTitleScale = panelTitleScale(title.uppercase(), width, height)
    drawTextCentred(
        pixels, width, height,
        title.uppercase().take(panelTitleMaxChars(width, fittedTitleScale)), fittedTitleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // One field box: the draft, windowed to the cursor, with
    // the caret — or the hint while empty, so the wearer can
    // see the box is for typing. The chat composer's shape.
    fun drawFieldBox(rect: PanelRect, draft: String, cursor: Int, hint: String) {
        val (bx, by, bw, bh) = intArrayOf(
            (rect.x * width).toInt(),
            (rect.y * height).toInt(),
            (rect.w * width).toInt(),
            (rect.h * height).toInt(),
        )
        val hovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, bx, by, bw, bh, if (hovered) BOX_FILL_HOVER else BOX_FILL)
        drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(1, height), BOX_BORDER)
        if (hovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val padding = max(2, (8 * width + 512) / 1024)
        val valueY = by + (bh - 7 * valueScale) / 2
        val maxChars = max(0, (bw - 2 * padding) / (6 * valueScale))
        val clampedCursor = cursor.coerceIn(0, draft.length)
        val windowStart = if (maxChars > 0) max(0, clampedCursor - maxChars + 1) else 0
        val shownDraft = draft.substring(
            windowStart, minOf(draft.length, windowStart + maxChars),
        )
        if (shownDraft.isNotEmpty()) {
            drawText(pixels, width, height, shownDraft.uppercase(), valueScale, bx + padding, valueY, VALUE_TEXT)
        } else {
            drawText(pixels, width, height, hint, valueScale, bx + padding, valueY, LABEL_TEXT)
        }
        // The caret: a vertical bar at the cursor's slot — after
        // the (cursor - windowStart)-th shown character, so it sits
        // between characters (or at the start / end). It draws even
        // for an empty draft, so the wearer always sees where typing
        // lands.
        val caretX = bx + padding + (clampedCursor - windowStart) * 6 * valueScale
        fillRect(pixels, width, height, caretX, valueY, max(2, valueScale), 7 * valueScale, VALUE_TEXT)
    }
    drawFieldBox(
        GroupNoticeSendLayout.subjectBox, state.subject, state.subjectCursor,
        "SUBJECT - TAP TO TYPE",
    )
    drawFieldBox(
        GroupNoticeSendLayout.messageBox, state.body, state.bodyCursor,
        "MESSAGE - TAP TO TYPE",
    )

    // The preview: the packed notice as the grid will
    // receive it, dim, wrapped whole and paged two
    // lines at a time under the standing filter (step
    // 251 — docs/M6-NOTICE-PREVIEW-FILTER.md; the view
    // used to cut at three lines with "..." and the
    // rest was unreachable). Nothing while both fields
    // are blank and no query stands, so an empty
    // composer never previews "|"; under a query a
    // blanked draft reads NO MATCHES. The label
    // carries the match counts "(m/t)" while a query
    // stands and the page "(p/n)" while the text
    // pages, fitted to the label space (step 335) left of FILTER
    // so counts never run under the button.
    if (state.subject.isNotBlank() || state.body.isNotBlank() ||
        state.previewFilterQuery.isNotBlank()
    ) {
        val linePitch = pxScale(14, height) * 2
        val previewMaxChars = noticePreviewMaxChars(width, height)
        val previewWrapped = noticePreviewLines(
            state.subject, state.body, previewMaxChars,
        )
        val previewMatched = noticePreviewFilter(
            previewWrapped, state.previewFilterQuery,
        )
        val previewPages = noticePreviewPageCount(previewMatched)
        val previewLabel = noticePreviewLabel(
            state.previewFilterQuery,
            previewMatched.size, previewWrapped.size,
            state.previewPage, previewPages,
        )
        val lx = (GroupNoticeSendLayout.previewArea.x * width).toInt()
        // The label fits whole (step 335): the space
        // left of FILTER holds only 29 chars at line
        // type at the default panel, while the counts
        // and page on the label's tail run past that
        // on a long filtered preview, so the page
        // tail clipped. It steps down via
        // centredTextScale from base type 2 over that
        // span, capped at that scale's span,
        // vertically centred in the pitch; 29 or
        // fewer draws exactly as before, longer fits
        // whole to the 59-char scale-1 floor.
        val previewLabelSpanPx =
            (GroupNoticeSendLayout.previewFilterButton.x * width).toInt() - lx
        val previewLabelScale =
            centredTextScale(previewLabel, previewLabelSpanPx, height, 2)
        val previewLabelY = (GroupNoticeSendLayout.previewLabelRow.y * height).toInt() +
            (linePitch - 7 * previewLabelScale) / 2
        drawText(
            pixels, width, height,
            previewLabel.take(
                centredTitleMaxChars(previewLabelSpanPx, previewLabelScale),
            ),
            previewLabelScale, lx, previewLabelY, LABEL_TEXT,
        )
        val previewLines = when {
            state.previewFilterQuery.isNotBlank() &&
                previewMatched.isEmpty() -> listOf("NO MATCHES")
            else -> noticePreviewPageLines(previewMatched, state.previewPage)
        }
        val previewY = (GroupNoticeSendLayout.previewLinesArea.y * height).toInt()
        previewLines.forEachIndexed { i, line ->
            val y = previewY + i * linePitch + (linePitch - 7 * lineScale) / 2
            drawText(
                pixels, width, height, line.take(previewMaxChars),
                lineScale, lx, y, LABEL_TEXT,
            )
        }
        // FILTER / PREV / NEXT — the label band's
        // buttons (step 251), drawn while a preview
        // stands: FILTER lit while a query stands,
        // PREV / NEXT dimmed past either end of the
        // matched pages, the list footer's idiom.
        fun drawPreviewButton(rect: PanelRect, label: String, lit: Boolean, dimmed: Boolean) {
            val (gx, gy, gw, gh) = intArrayOf(
                (rect.x * width).toInt(), (rect.y * height).toInt(),
                (rect.w * width).toInt(), (rect.h * height).toInt(),
            )
            val hovered = !dimmed &&
                (state.hover?.let { rect.contains(it.u, it.v) } ?: false)
            val fill = when {
                dimmed -> BUTTON_FILL_BUSY
                lit || hovered -> BUTTON_FILL_HOVER
                else -> BUTTON_FILL
            }
            fillRect(pixels, width, height, gx, gy, gw, gh, fill)
            if (hovered) {
                drawRectOutline(pixels, width, height, gx, gy, gw, gh, pxScale(2, height), HOVER_OUTLINE)
            }
            val labelY = gy + (gh - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, label, valueScale, gx + gw / 2, labelY, BUTTON_TEXT)
        }
        val clampedPreviewPage = state.previewPage.coerceIn(0, previewPages - 1)
        drawPreviewButton(
            GroupNoticeSendLayout.previewFilterButton, "FILTER",
            lit = state.previewFilterQuery.isNotBlank(), dimmed = false,
        )
        drawPreviewButton(
            GroupNoticeSendLayout.previewPrevButton, "PREV",
            lit = false, dimmed = clampedPreviewPage <= 0,
        )
        drawPreviewButton(
            GroupNoticeSendLayout.previewNextButton, "NEXT",
            lit = false, dimmed = clampedPreviewPage >= previewPages - 1,
        )
    }

    // SEND / BACK — the offer detail's answer row. SEND is
    // teal while the draft can send, dimmed while the subject
    // or the body is blank; BACK is teal.
    val sendable = state.subject.isNotBlank() && state.body.isNotBlank()
    fun drawAnswerButton(
        rect: PanelRect, label: String, dimmed: Boolean,
        fitLabel: Boolean = false,
    ) {
        val (ax, ay, aw, ah) = intArrayOf(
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
        fillRect(pixels, width, height, ax, ay, aw, ah, fill)
        if (hovered) {
            drawRectOutline(pixels, width, height, ax, ay, aw, ah, pxScale(2, height), HOVER_OUTLINE)
        }
        // A fitted label (step 277) steps down from value
        // type until it fits the button whole, capped at
        // that scale's span, vertically centred in the
        // button; a short label draws exactly as before.
        val labelScale = if (fitLabel) {
            centredTextScale(label, aw, height, 3)
        } else {
            valueScale
        }
        val shownLabel = if (fitLabel) {
            label.take(centredTitleMaxChars(aw, labelScale))
        } else {
            label
        }
        val labelY = ay + (ah - 7 * labelScale) / 2
        drawTextCentred(pixels, width, height, shownLabel, labelScale, ax + aw / 2, labelY, BUTTON_TEXT)
    }
    drawAnswerButton(GroupNoticeSendLayout.sendButton, "SEND", !sendable)
    drawAnswerButton(GroupNoticeSendLayout.backButton, "BACK", false)

    // The ATTACH band — the free band under the answer row.
    // No attachment: one full-width "ATTACH ITEM". With one:
    // "ATTACHED: <name>" on the left two-thirds (tap to
    // change it) and "CLEAR" on the right third. The label
    // fits whole (step 277): the picked item's name is
    // grid-supplied and uncapped here, and the button holds
    // only 34 chars at value type at the default panel, so
    // any name past 24 chars used to lose its tail to the
    // centred-prefix clip; now it steps down (a 63-char
    // name's 73-char label fits at scale 1, which holds
    // 102 in the button) and clips only at that floor.
    if (state.attachmentName == null) {
        drawAnswerButton(GroupNoticeSendLayout.attachButton, "ATTACH ITEM", false)
    } else {
        val label = "ATTACHED: ${state.attachmentName}".uppercase()
        drawAnswerButton(
            GroupNoticeSendLayout.attachButtonAttached, label, false,
            fitLabel = true,
        )
        drawAnswerButton(GroupNoticeSendLayout.clearAttachButton, "CLEAR", false)
    }

    // The status line, centred at the bottom — red
    // when it is an error. It fits whole (step 325):
    // the preview-filter status quotes the typed query (up to 63 chars) with the matched / total counts,
    // while status type holds only 85 chars at the
    // default panel, so a long query's counts tail
    // clipped. The line steps down via
    // centredTextScale from base type 2 over the full
    // panel width, capped at that scale's span,
    // vertically centred on the status row; a line of
    // 85 or fewer draws exactly as before, and a
    // longer line clips only at the scale-1 floor
    // (170 held), as the task-contents status already
    // does (step 324).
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
