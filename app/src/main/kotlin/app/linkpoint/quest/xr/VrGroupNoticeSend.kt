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
