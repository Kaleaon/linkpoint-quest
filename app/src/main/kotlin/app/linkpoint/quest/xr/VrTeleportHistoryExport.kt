package app.linkpoint.quest.xr

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * M6 parity, step 175 — export the teleport history as
 * plain text from VR (docs/M6-TELEPORT-HISTORY-EXPORT.md).
 *
 * Pure Kotlin, no Android imports: the last persisted
 * per-account log with no way out of the headset — the
 * nearby-chat log (step 160), the IM / group logs (step
 * 161) and the offer logs (step 174) all export on the
 * step-160 model, and the teleport history is the same
 * shape — a per-account record, newest first, capped at
 * 20 — so it exports on the same model: one file, the
 * whole log, in arrival order:
 *   # Linkpoint Teleport History — <account>
 *   # Entries: <n>
 *
 *   [<yyyy-MM-dd HH:mm:ss>] <region> - <x>, <y>, <z>
 * — one line per arrival, the entry's own label with its
 * arrival time in front. Unlike the offer export there is
 * no parenthetical label in the header: the log has one
 * name and it is the header's, and unlike chat there is
 * no channel to name — a history has no channel, only
 * destinations. Unlike the offer logs there is no
 * flat-viewer export format for a teleport history to
 * verify against (the flat viewer's world-map history
 * never exported), so the shape is the shell's own,
 * modelled on the step-160/161 chat export (the same
 * header convention, the same timestamp rule, the same
 * file-name sanitize rule, the same external-files-dir
 * write the activity performs).
 *
 * The timestamp rule is the chat export's: the entry's
 * [TeleportHistoryEntry.atEpochMs], stamped at arrival
 * time — a line with no recorded time (a store written
 * before step 175) prints "[unknown]", never a stamped
 * time it did not observe. The timestamp is the flat
 * viewer's `yyyy-MM-dd HH:mm:ss` (device timezone, the
 * flat viewer's rule — [timeZone] defaults to it and
 * exists so the harness can pin a zone).
 *
 * The export is in arrival order (oldest first): the
 * model stores newest first, so the formatter reverses
 * — the file reads as a journey, oldest arrival first,
 * the way a log reads, not the way the picker lists.
 *
 * The flat viewer hands the text to SAF / the Share sheet;
 * neither exists in VR, so the activity writes the file to
 * the app's external files dir (no permission needed) and
 * names it on the status line — the wearer pulls it over
 * USB / SideQuest / the Quest file browser.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * The export file's name for the teleport history of an
 * account — the chat export's sanitize rule on the account
 * label: `linkpoint_teleport_history_<safe>.txt`, a blank
 * label reading "linkpoint".
 */
fun teleportHistoryExportFileName(accountLabel: String): String {
    val safe = accountLabel.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "linkpoint" }
    return "linkpoint_teleport_history_$safe.txt"
}

/**
 * The teleport history as a plain-text transcript: the two
 * header lines, a blank line, then one line per arrival in
 * arrival order — `[<timestamp>] <region> - <x>, <y>, <z>`.
 * An empty history exports the header with zero entries.
 */
fun formatTeleportHistoryExport(
    history: TeleportHistory,
    accountLabel: String,
    timeZone: TimeZone = TimeZone.getDefault(),
): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    fmt.timeZone = timeZone
    val entries = history.entries.reversed()
    return buildString {
        appendLine("# Linkpoint Teleport History — $accountLabel")
        appendLine("# Entries: ${entries.size}")
        appendLine()
        for (entry in entries) {
            val ts = if (entry.atEpochMs == 0L) {
                CHAT_EXPORT_TIMESTAMP_UNKNOWN
            } else {
                fmt.format(Date(entry.atEpochMs))
            }
            appendLine("[$ts] ${entry.label}")
        }
    }
}
