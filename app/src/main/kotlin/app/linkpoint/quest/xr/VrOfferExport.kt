package app.linkpoint.quest.xr

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/**
 * M6 parity, step 174 — export the offer logs as plain text
 * from VR (docs/M6-OFFER-EXPORT.md).
 *
 * Pure Kotlin, no Android imports: the step-162 doc's named
 * later chunk — "No offer / friend / invite export ...
 * Exporting them is a later chunk on the export model — and
 * unlike chat there is no flat-viewer export format for them
 * to verify against, so it waits on its own format decision."
 * The decision this step makes: the shape is the shell's own,
 * modelled on the step-160/161 chat export (the same header
 * convention, the same timestamp rule, the same file-name
 * sanitize rule, the same external-files-dir write the
 * activity performs) — one file per log, the whole log, in
 * arrival order:
 *   # Linkpoint Offer Log — <account> (<label>)
 *   # Entries: <n>
 *
 *   [<yyyy-MM-dd HH:mm:ss>] <from>: <what> — <ANSWER>
 * — where <what> is the offer's item, the friend request's
 * message, or the invitation's group + fee, and <ANSWER> is
 * the entry's answer state (PENDING / ACCEPTED / DECLINED).
 * The flat viewer exports one filtered sheet per channel
 * under one name; VR exports one conversation per file from
 * its own view — and an offer entry has no lines beneath it,
 * so the list IS the log's view: the SAVE button sits on each
 * list, not on a detail (the IM-group export doc's "the
 * lists show previews" rule does not apply here — a list row
 * is the whole entry, not a preview of a conversation).
 *
 * The timestamp rule is the chat export's: the entry's
 * [InventoryOfferEntry.atEpochMs] / [FriendshipOfferEntry.
 * atEpochMs] / [GroupInviteEntry.atEpochMs], stamped at
 * append time — a line with no recorded time (a store written
 * before step 174) prints "[unknown]", never a stamped time
 * it did not observe. The timestamp is the flat viewer's
 * `yyyy-MM-dd HH:mm:ss` (device timezone, the flat viewer's
 * rule — [timeZone] defaults to it and exists so the harness
 * can pin a zone).
 *
 * The group name rides the same map the invite view reads
 * ([GroupInvitePanelState.groupNames]); a group the grid has
 * not named yet prints "Group <first 8 hex>" — the mute
 * list's fallback — never an invented name, never "..." in a
 * file. The fee prints the entry's own [GroupInviteEntry.
 * feeLine] ("L$ 300" / "FREE").
 *
 * The flat viewer hands the text to SAF / the Share sheet;
 * neither exists in VR, so the activity writes the file to
 * the app's external files dir (no permission needed) and
 * names it on the status line — the wearer pulls it over
 * USB / SideQuest / the Quest file browser.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The label the inventory-offer export carries in its header. */
const val OFFER_EXPORT_LABEL: String = "Inventory Offers"

/** The label the friendship-offer export carries in its header. */
const val FRIEND_EXPORT_LABEL: String = "Friendship Offers"

/** The label the group-invitation export carries in its header. */
const val GROUP_INVITE_EXPORT_LABEL: String = "Group Invitations"

/**
 * The export file's name for the inventory-offer log of an
 * account — the chat export's sanitize rule on the account
 * label: `linkpoint_offers_<safe>.txt`, a blank label reading
 * "linkpoint".
 */
fun offerExportFileName(accountLabel: String): String {
    val safe = accountLabel.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "linkpoint" }
    return "linkpoint_offers_$safe.txt"
}

/**
 * The export file's name for the friendship-offer log of an
 * account — the chat export's sanitize rule on the account
 * label: `linkpoint_friend_offers_<safe>.txt`, a blank label
 * reading "linkpoint".
 */
fun friendExportFileName(accountLabel: String): String {
    val safe = accountLabel.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "linkpoint" }
    return "linkpoint_friend_offers_$safe.txt"
}

/**
 * The export file's name for the group-invitation log of an
 * account — the chat export's sanitize rule on the account
 * label: `linkpoint_group_invites_<safe>.txt`, a blank label
 * reading "linkpoint".
 */
fun groupInviteExportFileName(accountLabel: String): String {
    val safe = accountLabel.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "linkpoint" }
    return "linkpoint_group_invites_$safe.txt"
}

/**
 * One export line's timestamp — the flat viewer's
 * `yyyy-MM-dd HH:mm:ss`, or "unknown" for a line with no
 * recorded arrival time (the chat export's unknown word, the
 * one rule for all three logs).
 */
private fun exportTimestamp(atEpochMs: Long, fmt: SimpleDateFormat): String =
    if (atEpochMs == 0L) CHAT_EXPORT_TIMESTAMP_UNKNOWN else fmt.format(Date(atEpochMs))

/**
 * The item segment of an inventory-offer export line: the
 * grid's item name with the asset-type label beside it —
 * "a gift (Texture)" — or the label alone when the grid sent
 * no name, so a blank name never reads "Texture (Texture)".
 * The panel's detail shows the same two facts on two lines;
 * the export line carries them in one segment.
 */
fun offerExportItemText(entry: InventoryOfferEntry): String =
    if (entry.text.isBlank()) entry.assetTypeLabel else "${entry.text} (${entry.assetTypeLabel})"

/**
 * The message segment of a friendship-offer export line: the
 * grid's message, or "friendship offer" when the grid sent
 * none — a bare name with no message would read as a line
 * about nothing.
 */
fun friendExportMessageText(entry: FriendshipOfferEntry): String =
    entry.text.ifBlank { "friendship offer" }

/**
 * The group segment of a group-invitation export line: the
 * resolved name when the grid has given one, else "Group
 * <first 8 hex>" — the mute list's fallback, never an
 * invented name. The invitation's message, when the grid
 * sent one, rides in parentheses after the name, so the line
 * keeps what the offerer wrote without a second line.
 */
fun groupInviteExportGroupText(
    entry: GroupInviteEntry,
    groupNames: Map<UUID, String> = emptyMap(),
): String {
    val name = groupNames[entry.groupId] ?: "Group ${entry.groupId.toString().take(8)}"
    return if (entry.text.isBlank()) name else "$name (\"${entry.text}\")"
}

/**
 * The inventory-offer log as a plain-text transcript: the two
 * header lines, a blank line, then one line per entry in
 * arrival order — `[<timestamp>] <from>: <item> (<type>) —
 * <ANSWER>`, with " — TASK" before the answer for an object
 * offer. An empty log exports the header with zero entries.
 */
fun formatOfferLogExport(
    log: VrOfferLog,
    accountLabel: String,
    timeZone: TimeZone = TimeZone.getDefault(),
): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    fmt.timeZone = timeZone
    val entries = log.entries.values.toList()
    return buildString {
        appendLine("# Linkpoint Offer Log — $accountLabel ($OFFER_EXPORT_LABEL)")
        appendLine("# Entries: ${entries.size}")
        appendLine()
        for (entry in entries) {
            val ts = exportTimestamp(entry.atEpochMs, fmt)
            val task = if (entry.isTaskOffer) " — TASK" else ""
            appendLine("[$ts] ${entry.fromName}: ${offerExportItemText(entry)}$task — ${entry.answer.name}")
        }
    }
}

/**
 * The friendship-offer log as a plain-text transcript: the
 * two header lines, a blank line, then one line per entry in
 * arrival order — `[<timestamp>] <from>: <message> —
 * <ANSWER>`. An empty log exports the header with zero
 * entries.
 */
fun formatFriendLogExport(
    log: VrFriendLog,
    accountLabel: String,
    timeZone: TimeZone = TimeZone.getDefault(),
): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    fmt.timeZone = timeZone
    val entries = log.entries.values.toList()
    return buildString {
        appendLine("# Linkpoint Offer Log — $accountLabel ($FRIEND_EXPORT_LABEL)")
        appendLine("# Entries: ${entries.size}")
        appendLine()
        for (entry in entries) {
            val ts = exportTimestamp(entry.atEpochMs, fmt)
            appendLine("[$ts] ${entry.fromName}: ${friendExportMessageText(entry)} — ${entry.answer.name}")
        }
    }
}

/**
 * The group-invitation log as a plain-text transcript: the
 * two header lines, a blank line, then one line per entry in
 * arrival order — `[<timestamp>] <from>: <group> — <fee> —
 * <ANSWER>`. An empty log exports the header with zero
 * entries.
 */
fun formatGroupInviteLogExport(
    log: VrGroupInviteLog,
    accountLabel: String,
    groupNames: Map<UUID, String> = emptyMap(),
    timeZone: TimeZone = TimeZone.getDefault(),
): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    fmt.timeZone = timeZone
    val entries = log.entries.values.toList()
    return buildString {
        appendLine("# Linkpoint Offer Log — $accountLabel ($GROUP_INVITE_EXPORT_LABEL)")
        appendLine("# Entries: ${entries.size}")
        appendLine()
        for (entry in entries) {
            val ts = exportTimestamp(entry.atEpochMs, fmt)
            appendLine("[$ts] ${entry.fromName}: ${groupInviteExportGroupText(entry, groupNames)} — ${entry.feeLine()} — ${entry.answer.name}")
        }
    }
}
