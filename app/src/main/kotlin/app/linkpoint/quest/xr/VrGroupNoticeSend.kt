package app.linkpoint.quest.xr

/**
 * M6 parity, step 61 — send a group notice from VR
 * (docs/M6-GROUP-NOTICE-SEND.md).
 *
 * Pure Kotlin, no Android imports: the notice composer —
 * the flat viewer's other half of the group-notice pair
 * (reading is step 57, docs/M6-GROUP-NOTICES.md). The
 * grid's send is the base's `ViewerSession.sendGroupNotice`
 * shape: one ImprovedInstantMessage to the group with
 * dialog 32, the text packed as `subject + "|" + body`,
 * the session id the zero UUID, and an empty bucket when
 * the notice carries no attachment. The shell sends the
 * same bytes through the already-vendored trunk
 * `Messages.instantMessage` builder (step 58 already rides
 * it for dialogs 33/34), so no SEAM entry is owed — no
 * trunk file changes, no new wire, no port.
 *
 * Honesty rules, all harness-checked:
 * - The refusal table is the whole validation: a blank
 *   subject or a blank body sends nothing, and the
 *   refusal names the missing half — the base trims both
 *   halves before packing, so a whitespace-only draft is
 *   blank, never a notice that reads as empty.
 * - The packed text is the wire's text, nothing more:
 *   the trimmed subject, "|", the trimmed body — the
 *   model never invents a subject, a body, or a
 *   separator, and the grid's echo (or the list re-fetch
 *   after a send) is what confirms the notice landed.
 * - No attachment rides this step: the composer sends
 *   text only, and the bucket stays empty — picking an
 *   inventory item to attach is a named later chunk, not
 *   a silent default.
 * - No length cap is invented here: the IM text is a
 *   str2 (a U32 length), and no grid cap for a notice
 *   subject or body is on record — the draft grows as
 *   typed, windowed in the composer's boxes like the
 *   chat composer's draft, and the preview shows the
 *   packed text as the grid will receive it.
 * - The draft stands across close (the chat draft's
 *   rule) and across Exit VR, like the notices view
 *   itself; it clears on a fresh login, when its group
 *   leaves, and on a successful send — the wearer sees
 *   the notice in the list when the grid's push, or the
 *   re-fetch after the send, brings it back.
 *
 * PREVIEW FILTER (M6, step 251 — docs/M6-NOTICE-
 * PREVIEW-FILTER.md): the composer's preview used
 * to cut the packed notice at three wrapped lines
 * with "..." and the rest was unreachable before
 * sending — the last "..." cut in the shell. Now
 * it wraps whole, pages two lines at a time under
 * its label and filters by its displayed wrapped
 * lines.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The packed notice text the wire carries — the trimmed subject, "|", the trimmed body. */
fun noticeSendText(subject: String, body: String): String =
    "${subject.trim()}|${body.trim()}"

/**
 * The refusal for a notice draft, or null when it can be
 * sent: a blank subject refuses first, then a blank body
 * — the wearer fixes one half at a time, and the message
 * names the half. Whitespace-only counts as blank, the
 * base's trim rule.
 */
fun noticeSendRefusal(subject: String, body: String): String? = when {
    subject.isBlank() -> "NEEDS A SUBJECT"
    body.isBlank() -> "NEEDS A MESSAGE"
    else -> null
}

/**
 * The packed notice wrapped whole for the composer
 * preview (step 251 — docs/M6-NOTICE-PREVIEW-
 * FILTER.md): word-wrapped ([wrapDialogMessage] —
 * the dialog view's wrapper, so the views wrap
 * alike), no cap and no "..." — the panel pages
 * it [GROUP_NOTICE_SEND_PREVIEW_MAX_LINES] lines
 * at a time under its label, so a long draft is
 * readable to its end before sending. Both fields
 * blank wraps to nothing — the panel draws no
 * preview for it, unfiltered, never a notice that
 * says "|".
 */
fun noticePreviewLines(subject: String, body: String, maxChars: Int): List<String> =
    if (subject.isBlank() && body.isBlank()) emptyList()
    else wrapDialogMessage(noticeSendText(subject, body), maxChars)

/**
 * How many characters one preview line holds at
 * this panel size (step 251) — the one definition
 * the renderer draws with and the activity clamps
 * / counts with, so the counted lines are the
 * drawn lines. The lines keep the preview area's
 * full width, under their label.
 */
fun noticePreviewMaxChars(width: Int, height: Int): Int {
    val lineScale = pxScale(2, height)
    val lw = (GroupNoticeSendLayout.previewArea.w * width).toInt()
    return maxOf(1, lw / (6 * lineScale))
}

/**
 * The longest notice-preview-filter query the
 * keyboard takes (step 251 — docs/M6-NOTICE-
 * PREVIEW-FILTER.md): the readers' cap.
 */
const val NOTICE_PREVIEW_FILTER_MAX_LENGTH: Int = 63

/**
 * The wrapped preview lines narrowed to [query]
 * (step 251): the object-description filter
 * (step 250) over the composer's packed notice.
 * A blank query is the identity — every wrapped
 * line, order untouched. Otherwise the query is
 * trimmed and matched case-insensitively as a
 * substring of each displayed wrapped line alone,
 * never concatenated, so a phrase split across a
 * wrap boundary does not match. The group name
 * and the attachment name are not preview lines,
 * never haystacks; the wrap never changes under
 * a query. Purely local: no wire, the draft and
 * the send untouched.
 */
fun noticePreviewFilter(lines: List<String>, query: String): List<String> {
    val needle = query.trim()
    if (needle.isEmpty()) return lines
    return lines.filter { it.contains(needle, ignoreCase = true) }
}

/** What a tap on the composer's FILTER button means (step 251). */
sealed interface NoticePreviewFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : NoticePreviewFilterTap
    /** A query stands — the tap clears it, the readers' toggle shape. */
    object Clear : NoticePreviewFilterTap
}

/** One FILTER tap, gated (step 251) — blank DONE clears the same way ([noticePreviewFilterApply]). */
fun noticePreviewFilterTap(query: String): NoticePreviewFilterTap =
    if (query.isBlank()) NoticePreviewFilterTap.OpenKeyboard
    else NoticePreviewFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 251):
 * the draft trimmed, capped at
 * [NOTICE_PREVIEW_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun noticePreviewFilterApply(draft: String): String =
    draft.trim().take(NOTICE_PREVIEW_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 251) — the query and the match count against
 * the whole wrapped preview; a blank query reads
 * empty.
 */
fun noticePreviewFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a wrapped preview runs to, at
 * [GROUP_NOTICE_SEND_PREVIEW_MAX_LINES] lines a
 * page — at least one, so a short preview is one
 * page.
 */
fun noticePreviewPageCount(lines: List<String>): Int =
    maxOf(1, (lines.size + GROUP_NOTICE_SEND_PREVIEW_MAX_LINES - 1) / GROUP_NOTICE_SEND_PREVIEW_MAX_LINES)

/** The preview lines one page shows — clamped to the first / last page. */
fun noticePreviewPageLines(lines: List<String>, page: Int): List<String> {
    val pages = noticePreviewPageCount(lines)
    val p = page.coerceIn(0, pages - 1)
    return lines.drop(p * GROUP_NOTICE_SEND_PREVIEW_MAX_LINES).take(GROUP_NOTICE_SEND_PREVIEW_MAX_LINES)
}

/**
 * The PREVIEW label (step 251): "PREVIEW:" with
 * the match counts "(m/t)" first while a query
 * stands, then the preview page "(p/n)" when the
 * text pages — the readers' title shape, on the
 * label row, the space the label band leaves left
 * of the FILTER button.
 */
fun noticePreviewLabel(
    query: String,
    matched: Int,
    total: Int,
    page: Int,
    pageCount: Int,
): String {
    val pages = maxOf(1, pageCount)
    val counts = if (query.isNotBlank()) " ($matched/$total)" else ""
    val paging = if (pages > 1) " (${page.coerceIn(0, pages - 1) + 1}/$pages)" else ""
    return "PREVIEW:$counts$paging"
}
