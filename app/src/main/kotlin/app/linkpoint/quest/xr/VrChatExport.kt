package app.linkpoint.quest.xr

import java.text.SimpleDateFormat
import java.util.Date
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
 *   stores with their own line shapes; their export is a
 *   later chunk, not this step's.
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
            val ts = if (line.atEpochMs == 0L) {
                CHAT_EXPORT_TIMESTAMP_UNKNOWN
            } else {
                fmt.format(Date(line.atEpochMs))
            }
            val dir = if (line.own) "You" else line.sender.ifBlank { "Unknown" }
            appendLine("[$ts] [$CHAT_EXPORT_CHANNEL_LABEL] $dir: ${line.text}")
        }
    }
}
