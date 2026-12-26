package app.linkpoint.quest.xr

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

/**
 * M6 parity, step 160 — export the nearby-chat log as plain
 * text from VR (docs/M6-CHAT-EXPORT.md).
 *
 * Pure Kotlin, no Android imports: the step-153 doc's named
 * later chunk — "Exporting it is a later chunk (the flat
 * viewer's plain-text export, cycle 340)". The flat viewer's
 * shape is verified against its own source, not re-derived:
 * Linkpoint-Android main, `ChatLogStore.formatPlainTextExport`
 * (`app/src/main/kotlin/app/linkpoint/viewer/data/ChatLogStore.kt`,
 * commit d7557524429593056b71b97e0b80bf2d75a56250) —
 *   # Linkpoint Chat Log — <account> (<channel>)
 *   # Entries: <n>
 *
 *   [<yyyy-MM-dd HH:mm:ss>] [<channel>] <You|sender|Unknown>: <message>
 * — and the wearer's nearby chat is the flat viewer's
 * "Local Chat" channel (`ViewerHost.kt`: local chat records
 * carry channelKey "local", channelLabel "Local Chat"). The
 * export file is named the flat viewer's way
 * (`PresenceAndLogsUi.kt`): `linkpoint_chat_<safe>.txt`,
 * where safe is the account label with every character
 * outside `[A-Za-z0-9._-]` replaced by `_`, blank reading
 * "linkpoint".
 *
 * The Quest adaptations, each honest about what this log
 * does not carry:
 * - The flat record carries a timestamp per line; the Quest
 *   log did not, so this step stamps one: [ChatLine.atEpochMs]
 *   is set at append time (0 only for a line restored from a
 *   store written before this step, or a local notice). A
 *   line with no recorded time prints "[unknown]" — never a
 *   stamped time it did not observe.
 * - The flat record carries no kind, so the export carries
 *   none either: a whisper or a shout reads as a plain line,
 *   the flat viewer's export losing the same distinction.
 * - The flat viewer never logs system lines (`ChatKind.SYSTEM
 *   -> continue` in its record builder), so the export skips
 *   them too — and the Entries count counts only the lines
 *   exported, never the skipped ones.
 * - The flat viewer exports the filtered stored records (up
 *   to 8,000 lines); this shell exports the live log (at most
 *   [CHAT_MAX_LINES] lines, this login's plus the restored
 *   prior sessions') — the whole log the wearer can see.
 *   The IM threads' and group sessions' logs are separate
 *   stores with their own line shapes; their export landed
 *   as M6 step 161 (docs/M6-IM-GROUP-EXPORT.md), on this
 *   step's model — one file per conversation, the flat
 *   viewer's per-record channel labels ("IM · <partner>",
 *   "Group · <name>"), the same timestamp rule.
 * - The flat viewer hands the text to SAF / the Share sheet;
 *   neither exists in VR, so the activity writes the file to
 *   the app's external files dir (no permission needed) and
 *   names it on the status line — the wearer pulls it over
 *   USB / SideQuest / the Quest file browser.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The channel label the export carries — the flat viewer's label for local (nearby) chat. */
const val CHAT_EXPORT_CHANNEL_LABEL: String = "Local Chat"

/** What a line with no recorded arrival time prints as — never a stamped time it did not observe. */
const val CHAT_EXPORT_TIMESTAMP_UNKNOWN: String = "unknown"

/**
 * One export line's timestamp — the flat viewer's
 * `yyyy-MM-dd HH:mm:ss`, or "unknown" when no such text
 * names the recorded time honestly (M6 step 576 —
 * docs/M6-EXPORT-TIMESTAMP-RANGE.md). [atEpochMs] is a
 * stored Long read back unbounded, so a torn or hand-edited
 * store can carry Long.MIN_VALUE / Long.MAX_VALUE: the
 * bare formatter printed the BC extreme as a positive
 * nine-digit year with no era (aliasing an AD date) and
 * past-9999 years wider than the `yyyy` the format
 * promises. A timestamp formats only when its year in
 * the formatter's zone is AD 1..9999 — exactly what
 * `yyyy` names — and reads "unknown" otherwise, the
 * existing absent form; 0 (no recorded time) and every
 * ordinary stamp, 1969 included, are bit-for-bit.
 */
internal fun exportTimestampText(
    atEpochMs: Long,
    fmt: SimpleDateFormat,
): String {
    if (atEpochMs == 0L) return CHAT_EXPORT_TIMESTAMP_UNKNOWN
    val cal = fmt.calendar.clone() as Calendar
    cal.timeInMillis = atEpochMs
    val year = cal.get(Calendar.YEAR)
    return if (cal.get(Calendar.ERA) == GregorianCalendar.AD &&
        year in 1..9999
    ) {
        fmt.format(Date(atEpochMs))
    } else {
        CHAT_EXPORT_TIMESTAMP_UNKNOWN
    }
}

/**
 * The lines the export carries, in arrival order: the live
 * log minus its local notices. The flat viewer never logs
 * system lines, so the export skips them too.
 */
fun chatExportLines(lines: List<ChatLine>): List<ChatLine> =
    lines.filter { it.kind != ChatKind.SYSTEM }

/**
 * The export file's name for an [accountLabel] — the flat
 * viewer's rule: `linkpoint_chat_<safe>.txt`, safe being the
 * label with every character outside `[A-Za-z0-9._-]` turned
 * into `_`, a blank label reading "linkpoint".
 */
fun chatExportFileName(accountLabel: String): String {
    val safe = accountLabel.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "linkpoint" }
    return "linkpoint_chat_$safe.txt"
}

/**
 * The nearby-chat log as the flat viewer's plain-text
 * transcript: the two header lines, a blank line, then one
 * line per exported line — `[<timestamp>] [Local Chat]
 * <You|sender|Unknown>: <message>`. The timestamp is the
 * flat viewer's `yyyy-MM-dd HH:mm:ss` (device timezone, the
 * flat viewer's rule — [timeZone] defaults to it and exists
 * so the harness can pin a zone); a line with no recorded
 * time prints "[unknown]". The kind is not carried — the
 * flat record has none. An empty log exports the header
 * with zero entries.
 */
fun formatChatLogExport(
    lines: List<ChatLine>,
    accountLabel: String,
    timeZone: TimeZone = TimeZone.getDefault(),
): String {
    val exported = chatExportLines(lines)
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    fmt.timeZone = timeZone
    return buildString {
        appendLine("# Linkpoint Chat Log — $accountLabel ($CHAT_EXPORT_CHANNEL_LABEL)")
        appendLine("# Entries: ${exported.size}")
        appendLine()
        for (line in exported) {
            val ts = exportTimestampText(line.atEpochMs, fmt)
            val dir = if (line.own) "You" else line.sender.ifBlank { "Unknown" }
            appendLine("[$ts] [$CHAT_EXPORT_CHANNEL_LABEL] $dir: ${line.text}")
        }
    }
}

/**
 * The channel label an IM thread's export carries — the flat
 * viewer's rule (`ViewerHost.kt`): `"IM · <partner>"`, the
 * partner the peer's name as the grid gave it, "IM" while
 * unnamed. The shell's thread peer name is never blank in
 * practice (`ImThread.forPeer` reads a blank name as
 * "Resident"), so the fallback is a guard for a
 * directly-built thread, never a label the wearer sees.
 */
fun imChannelLabel(peerName: String): String = "IM · ${peerName.ifBlank { "IM" }}"

/**
 * The channel label a group session's export carries — the
 * flat viewer's rule (`ViewerHost.kt`): `"Group · <name>"`,
 * the group's name as the grid gave it, "Group" while
 * unnamed. The shell's session group name is blank until
 * the grid names it, so an unnamed session exports under
 * "Group · Group" — the flat viewer's label, not the
 * panel's "Group chat" view label.
 */
fun groupChannelLabel(groupName: String): String = "Group · ${groupName.ifBlank { "Group" }}"

/**
 * The export file's name for one IM thread — the flat
 * viewer's sanitize rule on the peer's name:
 * `linkpoint_im_<safe>.txt`, a blank name reading
 * "linkpoint". The flat viewer exports one filtered sheet
 * under one name (`linkpoint_chat_<account>.txt`); VR
 * exports one conversation per file from its own view, so
 * the conversation joins the name — otherwise the thread's
 * export would overwrite the chat log's.
 */
fun imExportFileName(peerName: String): String {
    val safe = peerName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "linkpoint" }
    return "linkpoint_im_$safe.txt"
}

/**
 * The export file's name for one group session — the flat
 * viewer's sanitize rule on the group's display name:
 * `linkpoint_group_<safe>.txt`, a blank name reading
 * "linkpoint". The caller passes the display name (the
 * "Group chat" fallback while unnamed), so an unnamed
 * session's file reads `linkpoint_group_Group_chat.txt`,
 * never the bare "linkpoint".
 */
fun groupExportFileName(groupDisplayName: String): String {
    val safe = groupDisplayName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "linkpoint" }
    return "linkpoint_group_$safe.txt"
}

/**
 * One IM thread as the flat viewer's plain-text transcript:
 * the two header lines (the account + the thread's "IM ·
 * <partner>" label), a blank line, then one line per thread
 * line — `[<timestamp>] [IM · <partner>] <You|sender|
 * Unknown>: <message>`. The timestamp is the flat viewer's
 * `yyyy-MM-dd HH:mm:ss` (device timezone — [timeZone]
 * defaults to it and exists so the harness can pin a zone);
 * a line with no recorded time prints "[unknown]", never a
 * stamped time it did not observe. An empty thread exports
 * the header with zero entries. The thread's lines are all
 * exported — an IM log carries no system lines to skip.
 */
fun formatImLogExport(
    thread: ImThread,
    accountLabel: String,
    timeZone: TimeZone = TimeZone.getDefault(),
): String {
    val label = imChannelLabel(thread.peerName)
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    fmt.timeZone = timeZone
    return buildString {
        appendLine("# Linkpoint Chat Log — $accountLabel ($label)")
        appendLine("# Entries: ${thread.lines.size}")
        appendLine()
        for (line in thread.lines) {
            val ts = exportTimestampText(line.atEpochMs, fmt)
            val dir = if (line.own) "You" else line.senderName.ifBlank { "Unknown" }
            appendLine("[$ts] [$label] $dir: ${line.text}")
        }
    }
}

/**
 * One group session as the flat viewer's plain-text
 * transcript: the two header lines (the account + the
 * session's "Group · <name>" label), a blank line, then one
 * line per session line — `[<timestamp>] [Group · <name>]
 * <You|sender|Unknown>: <message>`. The timestamp is the
 * flat viewer's `yyyy-MM-dd HH:mm:ss` (device timezone —
 * [timeZone] defaults to it and exists so the harness can
 * pin a zone); a line with no recorded time prints
 * "[unknown]", never a stamped time it did not observe. An
 * empty session exports the header with zero entries. The
 * session's lines are all exported — a group log carries no
 * system lines to skip.
 */
fun formatGroupLogExport(
    session: GroupSession,
    accountLabel: String,
    timeZone: TimeZone = TimeZone.getDefault(),
): String {
    val label = groupChannelLabel(session.groupName)
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    fmt.timeZone = timeZone
    return buildString {
        appendLine("# Linkpoint Chat Log — $accountLabel ($label)")
        appendLine("# Entries: ${session.lines.size}")
        appendLine()
        for (line in session.lines) {
            val ts = exportTimestampText(line.atEpochMs, fmt)
            val dir = if (line.own) "You" else line.senderName.ifBlank { "Unknown" }
            appendLine("[$ts] [$label] $dir: ${line.text}")
        }
    }
}

/**
 * Whether a log export's status may still
 * land on its surface as it stands now (M6
 * step 855 — docs/M6-EXPORT-LANDING.md): the
 * seven log exports (chat / IM / group /
 * offer / friend / group-invite / teleport
 * history) write their snapshot file on the
 * IO scope and land SAVED / EXPORT FAILED on
 * the UI thread afterwards, judged on
 * nothing. A slow write could therefore land
 * after a newer export on the same surface
 * (overwriting its answer, error flag
 * included), after the wearer switched IM
 * thread / group session (naming the old
 * conversation's file on the new one's
 * status line), or after a fresh login
 * cleared the statuses (standing the old
 * login's SAVED in the new login). The
 * status stands only while its captured
 * per-surface generation is still current
 * AND its owner still stands — the captured
 * login session still the activity's, and
 * for IM / group the captured conversation
 * still open; a stale landing drops whole.
 * The file write itself is not judged: the
 * snapshot is the wearer's ask either way.
 * Judged inside the UI-thread landing, where
 * generation bumps, conversation switches,
 * and fresh logins also happen, so nothing
 * interleaves between judge and write.
 */
fun logExportLandingStands(
    capturedGeneration: Int,
    currentGeneration: Int,
    ownerIsCurrent: Boolean,
): Boolean =
    capturedGeneration == currentGeneration &&
        ownerIsCurrent
