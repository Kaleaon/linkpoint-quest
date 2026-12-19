package app.linkpoint.quest.xr

import app.linkpoint.core.model.GroupNoticeSummary
import app.linkpoint.core.model.PendingOffer
import java.util.UUID

/**
 * M6 parity, step 57 — group notices from VR
 * (docs/M6-GROUP-NOTICES.md).
 *
 * Pure Kotlin, no Android imports: a group's notices, as
 * the grid last gave them in GroupNoticesListReply (Low 59)
 * plus the full bodies that land as instant messages —
 * dialog 32 when the grid pushes a fresh notice, dialog 37
 * answering our GroupNoticeRequest (Low 60). The two paths
 * feed one store, the base's shape (`ViewerSession`'s
 * `groupStore`: `noticeLists` per group + `notices` by
 * notice id, deduplicated by id): the list is the grid's
 * latest list, wholesale per group, and a full notice that
 * arrives for a group whose list we hold joins that list at
 * once, so a notice pushed while the view is open shows
 * without a re-fetch.
 *
 * The wire is the vendored trunk's (`Messages
 * .groupNoticesListRequest` / `groupNoticeRequest` + the
 * `GroupNoticesListReply` decode + `parseGroupNoticePayload`),
 * byte-identical to linkpoint-base's Low 58 / 59 / 60 shapes
 * — the shell carries no group-notice wire of its own, so
 * no SEAM entry is owed. The notice's id is the IM's
 * session id and its group is the sender id, the base's
 * `groupNoticeFromIm` packing (OpenSim's
 * CreateGroupNoticeIM): the text is `subject + "|" +
 * body`, and the bucket — when at least 18 bytes — is
 * [has-attachment flag, attachment asset type, group id
 * (16 bytes), attachment name (NUL-terminated)]. The
 * trunk's parser prefers the bucket's group id where the
 * base takes the sender id; the two agree on every notice
 * the grid sends, because the grid writes its own group id
 * in both places.
 *
 * Honesty rules, all harness-checked:
 * - The list is the grid's order, never re-sorted here:
 *   the reply's order stands, and a pushed notice prepends
 *   (it just arrived — it is the newest), so the wearer
 *   reads what the grid said in the order it said it.
 * - A full notice already in the store (same notice id) is
 *   kept — the two paths carry the same notice, and the
 *   first copy stands, the base's `applyNotice` rule.
 * - A body that has not landed reads as not landed: the
 *   detail shows "LOADING..." while its GroupNoticeRequest
 *   is out, never a body from another notice, and a notice
 *   whose body never arrives keeps its summary row.
 * - The date is the grid's UTC timestamp as a plain date
 *   ("2026-12-07") — no timezone is claimed, and no time
 *   of day is invented from a seconds value.
 * - An attachment is a line until it is answered: the
 *   detail names it ("ATTACHMENT: <name> (<type>)") and
 *   taking it into inventory is step 58
 *   (docs/M6-NOTICE-ATTACHMENT.md) — ACCEPT / DECLINE on
 *   the detail, never a silent download.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many notices one page of the list shows — the list layout's nine rows. */
const val GROUP_NOTICES_PANEL_VISIBLE_ROWS: Int = 9

/** How many wrapped body lines the notice detail shows — the header takes four, the area holds nine. */
const val GROUP_NOTICE_BODY_MAX_LINES: Int = 5

/**
 * One group notice: a list summary joined with its full
 * body when the body has landed. [body] is null until a
 * dialog-32 push or a dialog-37 answer carries it; the
 * attachment name arrives with the body, never with the
 * summary (the summary carries only the flag + the type).
 */
data class GroupNoticeEntry(
    val groupId: UUID,
    val noticeId: UUID,
    val timestampSec: Long,
    val fromName: String,
    val subject: String,
    val body: String? = null,
    val hasAttachment: Boolean = false,
    val attachmentAssetType: Int? = null,
    val attachmentName: String? = null,
) {
    /** True once a push or an answer has carried this notice's body. */
    val hasBody: Boolean get() = body != null

    // The subject and body are the notice's text, addressed
    // to the group's members: neither rides a toString into
    // a log or bug report (M6 step 507).
    override fun toString(): String =
        "GroupNoticeEntry(groupId=$groupId, " +
            "noticeId=$noticeId, " +
            "timestampSec=$timestampSec, " +
            "fromName=$fromName, " +
            "subject=<redacted>, " +
            "body=" + (if (body == null) "null" else "<redacted>") + ", " +
            "hasAttachment=$hasAttachment, " +
            "attachmentAssetType=$attachmentAssetType, " +
            "attachmentName=$attachmentName)"

    /** "2026-12-07" — the grid's UTC timestamp as a plain date. */
    fun dateLine(): String = noticeDate(timestampSec)

    /** The attachment line for the detail view — the name + type, the type alone while the name is unknown, or NONE. */
    fun attachmentLine(): String = if (hasAttachment) {
        val type = PendingOffer.assetTypeLabelFor(attachmentAssetType ?: -1)
        val name = attachmentName?.ifBlank { null }
        if (name != null) "ATTACHMENT: $name ($type)" else "ATTACHMENT: $type"
    } else {
        "ATTACHMENT: NONE"
    }

    /**
     * One list row: subject, sender, date — all ASCII, so
     * the panel font carries them. A long row fits whole
     * at a stepped-down scale in the panel (step 281),
     * clipping only at the scale-1 floor.
     */
    fun rowLine(): String = "$subject - $fromName (${dateLine()})"

    companion object {
        /** One entry from a list summary — the body still to fetch. */
        fun fromSummary(groupId: UUID, summary: GroupNoticeSummary): GroupNoticeEntry =
            GroupNoticeEntry(
                groupId = groupId,
                noticeId = summary.noticeId,
                timestampSec = summary.timestamp,
                fromName = summary.fromName,
                subject = summary.subject,
                body = null,
                hasAttachment = summary.hasAttachment,
                attachmentAssetType = summary.assetType,
                attachmentName = null,
            )
    }
}

/**
 * The UTC date (YYYY-MM-DD) for a unix-seconds timestamp —
 * pure arithmetic (Howard Hinnant's civil-from-days), no
 * locale and no timezone claimed: the grid's timestamp is
 * UTC, so the date shown is the UTC date.
 */
fun noticeDate(timestampSec: Long): String {
    val days = Math.floorDiv(timestampSec, 86_400L)
    val z = days + 719_468L
    val era = Math.floorDiv(z, 146_097L)
    val doe = z - era * 146_097L
    val yoe = (doe - doe / 1_460L + doe / 36_524L - doe / 146_096L) / 365L
    val y = yoe + era * 400L
    val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
    val mp = (5L * doy + 2L) / 153L
    val d = doy - (153L * mp + 2L) / 5L + 1L
    val m = if (mp < 10L) mp + 3L else mp - 9L
    val year = if (m <= 2L) y + 1L else y
    return "${year.toString().padStart(4, '0')}-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
}

/**
 * A group's notices: the list summaries per group + the
 * full notices by notice id. Immutable value — every
 * update returns the new store, so the activity can hold
 * it in one @Volatile var across the region scope and the
 * UI thread. [latest] is the last notice the grid pushed
 * (dialog 32) — an answer to our own request (dialog 37)
 * is not news, so it never becomes the latest.
 * [answeredAttachments] is the attachment answer per
 * notice id (step 58, docs/M6-NOTICE-ATTACHMENT.md):
 * true for taken, false for declined — an answer moves
 * once, so a second tap never answers twice, and the
 * map clears with the store on a fresh login.
 */
data class VrGroupNotices(
    val lists: Map<UUID, List<GroupNoticeSummary>> = emptyMap(),
    val full: Map<UUID, GroupNoticeEntry> = emptyMap(),
    val latest: GroupNoticeEntry? = null,
    val answeredAttachments: Map<UUID, Boolean> = emptyMap(),
) {
    // The lists hold trunk summaries whose generated word
    // prints each subject, and the full map holds whole
    // notices: both stand as counts (M6 step 507). The
    // latest notice redacts through its own override; the
    // attachment answers are ids and flags only.
    override fun toString(): String =
        "VrGroupNotices(" +
            "lists=<redacted:${lists.values.sumOf { it.size }}>, " +
            "full=<redacted:${full.size}>, " +
            "latest=$latest, " +
            "answeredAttachments=$answeredAttachments)"

    /** True when this group has a list — the reply landed at least once. */
    fun hasList(groupId: UUID): Boolean = lists.containsKey(groupId)

    /** The attachment answer for [noticeId], or null when it is still unanswered. */
    fun attachmentAnswer(noticeId: UUID): Boolean? = answeredAttachments[noticeId]

    /**
     * Record an attachment answer (step 58): the entry
     * moves once — an already-answered notice keeps its
     * first answer, so a second tap can never answer
     * twice. The activity calls this only after the send
     * succeeds, so a failed send never reads as answered.
     */
    fun withAttachmentAnswered(noticeId: UUID, accepted: Boolean): VrGroupNotices =
        if (answeredAttachments.containsKey(noticeId)) this
        else copy(answeredAttachments = answeredAttachments + (noticeId to accepted))

    /**
     * The list for [groupId], wholesale (the base's
     * `applyNoticesList` rule): the reply replaces the
     * group's list outright. Each summary joins its full
     * body when one stands. A group with no list lists
     * nothing.
     */
    fun listedNotices(groupId: UUID): List<GroupNoticeEntry> {
        val summaries = lists[groupId] ?: return emptyList()
        return summaries.map { summary ->
            val body = full[summary.noticeId]
            GroupNoticeEntry.fromSummary(groupId, summary).copy(
                body = body?.body,
                attachmentName = body?.attachmentName,
            )
        }
    }

    /** One full notice by its id, or null when its body never landed. */
    fun notice(noticeId: UUID): GroupNoticeEntry? = full[noticeId]

    /**
     * Record a list reply (the base's `applyNoticesList`
     * rule): the group's list is replaced outright. A
     * group id the reply never named keeps its old list.
     */
    fun withList(groupId: UUID, entries: List<GroupNoticeSummary>): VrGroupNotices =
        copy(lists = lists + (groupId to entries))

    /**
     * Record a full notice from its IM (dialog 32 pushed,
     * dialog 37 answering a GroupNoticeRequest). The full
     * store keeps the first copy of an id (the base's
     * `applyNotice` rule — the two paths carry the same
     * notice); the list gains the row when the group has
     * one — in place when the row stands, prepended when
     * the grid pushed a notice the list never held — and a
     * requested answer for a group with no list leaves the
     * list alone (the list fetch, not the answer, is what
     * builds it). A push becomes [latest]; an answer never
     * does.
     */
    fun withNotice(entry: GroupNoticeEntry, pushed: Boolean): VrGroupNotices {
        val kept = full[entry.noticeId] ?: entry
        val newFull = if (full.containsKey(entry.noticeId)) full else full + (entry.noticeId to entry)
        val summaries = lists[entry.groupId]
        val newLists = if (summaries == null) {
            lists
        } else {
            val row = GroupNoticeSummary(
                groupId = entry.groupId,
                noticeId = entry.noticeId,
                timestamp = entry.timestampSec,
                fromName = entry.fromName,
                subject = entry.subject,
                hasAttachment = entry.hasAttachment,
                assetType = entry.attachmentAssetType ?: -1,
            )
            val index = summaries.indexOfFirst { it.noticeId == entry.noticeId }
            val updated = if (index >= 0) {
                summaries.toMutableList().also { it[index] = row }
            } else if (pushed) {
                listOf(row) + summaries
            } else {
                summaries
            }
            lists + (entry.groupId to updated)
        }
        return copy(
            lists = newLists,
            full = newFull,
            latest = if (pushed) kept else latest,
        )
    }

    /**
     * Drop everything one group said (M6 step 63 —
     * docs/M6-MUTE-GROUP.md): its list, its full
     * notices, their attachment answers, and the
     * latest when it names that group. A group with
     * nothing here returns the same store — the
     * mute's drop is a no-op for a group that never
     * spoke, never a fresh object. The list is gone,
     * not emptied: a group with no list lists
     * nothing either way, but a dropped list also
     * forgets the fetch, so reopening its notices
     * asks the grid again.
     */
    fun withoutGroup(groupId: UUID): VrGroupNotices {
        if (!lists.containsKey(groupId) &&
            full.values.none { it.groupId == groupId }
        ) {
            return this
        }
        val droppedNoticeIds = full.values
            .filter { it.groupId == groupId }
            .map { it.noticeId }
            .toSet()
        return copy(
            lists = lists - groupId,
            full = full.filterValues { it.groupId != groupId },
            latest = if (latest?.groupId == groupId) null else latest,
            answeredAttachments = answeredAttachments - droppedNoticeIds,
        )
    }

    /** The store emptied (a fresh login clears it — a new region is a new notice store). */
    fun clear(): VrGroupNotices = EMPTY

    companion object {
        val EMPTY = VrGroupNotices()
    }
}

/**
 * How many pages the notice list needs — the list paged at
 * [GROUP_NOTICES_PANEL_VISIBLE_ROWS] rows, so a group with
 * more than nine notices still reaches every one (the
 * reply carries up to 255). At least one page, even for an
 * empty list — the empty list is a page, not a broken
 * panel.
 */
fun noticesPageCount(entries: List<GroupNoticeEntry>): Int {
    val count = (entries.size + GROUP_NOTICES_PANEL_VISIBLE_ROWS - 1) / GROUP_NOTICES_PANEL_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The entries on one page — the page clamped into range,
 * so a stale page (a view left open across a list reply
 * that shrank the list, or a tap racing a page turn) never
 * reads past the list. A negative page reads as the first,
 * one past the end as the last.
 */
fun noticesPageRows(entries: List<GroupNoticeEntry>, page: Int): List<GroupNoticeEntry> {
    val count = noticesPageCount(entries)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * GROUP_NOTICES_PANEL_VISIBLE_ROWS
    val to = minOf(from + GROUP_NOTICES_PANEL_VISIBLE_ROWS, entries.size)
    if (from >= entries.size) return emptyList()
    return entries.subList(from, to)
}
