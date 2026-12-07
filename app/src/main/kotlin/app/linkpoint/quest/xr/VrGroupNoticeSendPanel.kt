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
 * it — `subject|body`, wrapped to three lines with "..."
 * on the cut, the detail's `noticeBodyLines` shape — so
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

/** How many wrapped preview lines the composer shows — the packed notice, cut with "...". */
const val GROUP_NOTICE_SEND_PREVIEW_MAX_LINES: Int = 3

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
)

/** One hit of the notice composer — a field box, SEND, BACK, or the ATTACH band. */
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
}

/**
 * The notice composer's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests.
 * The panel is 1024×512 by default (VrPanelGeometry.DEFAULT);
 * the fractions are the 1024×512 pixel layout (the subject
 * box at y 64..116, the message box at y 152..204, the
 * preview at y 224..308, SEND / BACK at y 320..372, the
 * offer detail's answer row, the ATTACH band at y 384..436,
 * the status line at y 478), so the layout survives any panel size.
 */
object GroupNoticeSendLayout {
    /** SUBJECT — the full-width value box, the chat composer's shape. */
    val subjectBox = PanelRect(0.0469f, 0.1250f, 0.9062f, 0.1016f)
    /** MESSAGE — the full-width value box, under the subject. */
    val messageBox = PanelRect(0.0469f, 0.2969f, 0.9062f, 0.1016f)
    /** The preview area — three wrapped lines of the packed notice. */
    val previewArea = PanelRect(0.0469f, 0.4375f, 0.9062f, 0.1641f)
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
     * lands on no hit (title, preview, gaps, status line).
     * SEND wins over BACK — the rects do not overlap, so the
     * order is only a guard. [hasAttachment] splits the ATTACH
     * band: without one the whole band opens the picker, with
     * one the right third clears it and the left two-thirds
     * re-open the picker to change it. A non-finite UV is no
     * hit, never a crash.
     */
    fun hitAt(u: Float, v: Float, hasAttachment: Boolean = false): GroupNoticeSendHit? {
        if (!u.isFinite() || !v.isFinite()) return null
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
 * notice as the grid will receive it, dim, three lines at
 * most — nothing while both fields are blank, so an empty
 * composer reads as empty, never as a notice that says
 * "|". SEND draws teal while the draft can send, dimmed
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
    val titleScale = pxScale(4, height)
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
    val maxTitleChars = max(1, width / (6 * titleScale))
    drawTextCentred(
        pixels, width, height, title.take(maxTitleChars).uppercase(), titleScale,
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

    // The preview: the packed notice as the grid will receive
    // it, dim, three lines at most — nothing while both fields
    // are blank, so an empty composer never previews "|".
    if (state.subject.isNotBlank() || state.body.isNotBlank()) {
        val (px, py, pw) = intArrayOf(
            (GroupNoticeSendLayout.previewArea.x * width).toInt(),
            (GroupNoticeSendLayout.previewArea.y * height).toInt(),
            (GroupNoticeSendLayout.previewArea.w * width).toInt(),
        )
        val linePitch = pxScale(14, height) * 2
        val maxChars = max(1, pw / (6 * lineScale))
        val packed = noticeSendText(state.subject, state.body)
        noticeBodyLines(packed, maxChars, GROUP_NOTICE_SEND_PREVIEW_MAX_LINES)
            .forEachIndexed { i, line ->
                val y = py + i * linePitch + (linePitch - 7 * lineScale) / 2
                drawText(
                    pixels, width, height, line.take(maxChars),
                    lineScale, px, y, LABEL_TEXT,
                )
            }
    }

    // SEND / BACK — the offer detail's answer row. SEND is
    // teal while the draft can send, dimmed while the subject
    // or the body is blank; BACK is teal.
    val sendable = state.subject.isNotBlank() && state.body.isNotBlank()
    fun drawAnswerButton(rect: PanelRect, label: String, dimmed: Boolean) {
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
        val labelY = ay + (ah - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, label, valueScale, ax + aw / 2, labelY, BUTTON_TEXT)
    }
    drawAnswerButton(GroupNoticeSendLayout.sendButton, "SEND", !sendable)
    drawAnswerButton(GroupNoticeSendLayout.backButton, "BACK", false)

    // The ATTACH band — the free band under the answer row.
    // No attachment: one full-width "ATTACH ITEM". With one:
    // "ATTACHED: <name>" on the left two-thirds (tap to
    // change it) and "CLEAR" on the right third — the name
    // clips to the button, never off the panel.
    if (state.attachmentName == null) {
        drawAnswerButton(GroupNoticeSendLayout.attachButton, "ATTACH ITEM", false)
    } else {
        val (_, _, aw, _) = intArrayOf(
            (GroupNoticeSendLayout.attachButtonAttached.x * width).toInt(),
            (GroupNoticeSendLayout.attachButtonAttached.y * height).toInt(),
            (GroupNoticeSendLayout.attachButtonAttached.w * width).toInt(),
            (GroupNoticeSendLayout.attachButtonAttached.h * height).toInt(),
        )
        val maxAttachChars = max(1, aw / (6 * valueScale))
        val label = "ATTACHED: ${state.attachmentName}".uppercase().take(maxAttachChars)
        drawAnswerButton(GroupNoticeSendLayout.attachButtonAttached, label, false)
        drawAnswerButton(GroupNoticeSendLayout.clearAttachButton, "CLEAR", false)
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
