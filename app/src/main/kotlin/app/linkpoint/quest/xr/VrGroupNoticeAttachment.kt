package app.linkpoint.quest.xr

import app.linkpoint.core.llsd.Llsd
import app.linkpoint.core.model.PendingOffer
import java.util.UUID

/**
 * M6 parity, step 62 — attach an inventory item to a
 * group notice, sent from VR (docs/M6-GROUP-NOTICE-ATTACH.md).
 *
 * Pure Kotlin, no Android imports: the attachment the
 * notice composer carries, the bucket it rides, and the
 * item picker it opens. The wire is the base's
 * `ViewerSession.sendGroupNotice` shape with its
 * `attachmentItemId` — the bucket is the `{item_id,
 * owner_id}` LLSD the base builds, and the text is the
 * same `subject|body` pack step 61 sends — so a notice
 * with an attachment is the same dialog-32
 * ImprovedInstantMessage with a non-empty bucket, and a
 * notice without one is exactly step 61's send.
 *
 * The picker is the move-folder picker's shape
 * ([MoveFolderPanelState] + `renderMoveFolderPanelPixels`,
 * the same layout and hit test, the same nine rows a
 * page, only the verb changes): it opens over the
 * composer on the composer's ATTACH button, lists the
 * open folder's entries ([VrInventory.listedEntries] —
 * subfolders first, then items, each sorted by name),
 * and a tap on a folder row opens that folder (fetching
 * on demand, the inventory view's rule) while a tap on
 * an item row attaches that item and closes the picker
 * back to the composer. BACK closes it with the
 * attachment standing, like the composer's own BACK.
 *
 * FILTER (M6, step 229 —
 * docs/M6-GROUP-NOTICE-ATTACH-FILTER.md): the band
 * between the rows and the footer was wholly free,
 * so FILTER holds it full width, narrowing the
 * CURRENT folder's rows by the displayed label,
 * lit while a query stands. The state + renderer
 * are SHARED with the move, copy, task destination
 * and profile / first-life picture pickers, so the
 * filter rides the [MoveFolderPanelState.showFilter]
 * gate (default off, now also set by this picker)
 * behind this picker's own
 * [NoticeAttachFilterPanelLayout] wrapper — the
 * shared hit test is untouched and the picture
 * modes keep their exact pixels and hits. Unlike
 * the destination pickers this picker HAS a
 * sub-visit (a folder row descends), so the query
 * clears on descending — it narrows one folder,
 * never the next — as well as on BACK, the item
 * pick, panel close and a fresh login.
 *
 * Honesty rules, all harness-checked:
 * - The pick is by item id, never by name: two items
 *   sharing a name are distinct attachments, and a
 *   rename between the pick and the send never attaches
 *   the wrong one.
 * - A folder row never attaches: only an item row does,
 *   and the row kind is resolved from the live inventory
 *   at tap time, never from the label — a folder and an
 *   item can never be confused by a shared name.
 * - The attachment is the wearer's choice, not the
 *   grid's: the shell never invents an item id, and a
 *   send carries the picked id verbatim — if the item
 *   left the inventory between the pick and the send,
 *   the grid's answer is the grid's, and the shell
 *   reports the send, not the arrival.
 * - The bucket carries exactly the two UUIDs the base
 *   carries, `item_id` then `owner_id` (our agent id) —
 *   nothing else rides it, and an unattached notice
 *   still sends the empty bucket, byte-identical to
 *   step 61.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The title the attachment picker wears — the move picker's shape, the notice's verb. */
const val NOTICE_ATTACH_PICKER_TITLE: String = "ATTACH ITEM"

/** What the attachment picker reads when the open folder lists nothing at all. */
const val NOTICE_ATTACH_PICKER_EMPTY_TEXT: String = "EMPTY FOLDER"

/**
 * One picked attachment: the item's id (what the
 * bucket carries) and the name the composer shows on
 * its ATTACH button (what the wearer picked). The name
 * is display only — the send never carries it.
 */
data class NoticeAttachment(
    val itemId: UUID,
    val itemName: String,
) {
    // M6 step 521: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "NoticeAttachment(itemId=$itemId, itemName=<redacted>)"
}

/**
 * The bucket for a notice carrying [itemId], owned by
 * [ownerId]: the base's shape, field for field — the
 * `{item_id, owner_id}` LLSD map, XML-encoded. The
 * vendored `Llsd.toXml` writes UUIDs as `<uuid>`, so
 * this is the base's bytes, not a re-derivation.
 */
fun noticeAttachmentBucket(itemId: UUID, ownerId: UUID): ByteArray =
    Llsd.toXml(mapOf("item_id" to itemId, "owner_id" to ownerId)).encodeToByteArray()

/**
 * The attachment picker's rows for [folderId]: the
 * open folder's entries as move-picker rows — a folder
 * reads "NAME /", an item "NAME (TYPE)", the inventory
 * view's own labels — so the wearer tells a row that
 * opens from a row that attaches before tapping it.
 * An unloaded folder lists the subfolders the skeleton
 * already knows and no items; an unknown folder lists
 * nothing.
 */
fun noticeAttachmentRows(inventory: VrInventory, folderId: UUID): List<MoveFolderRow> =
    inventory.listedEntries(folderId).map { MoveFolderRow(it.rowId(), it.describe()) }

/**
 * The id a picker row carries: a folder row its folder
 * id, an item row its item id — so the activity resolves
 * the tap against the live inventory, never the label.
 */
fun InventoryEntry.rowId(): UUID = when (this) {
    is InventoryEntry.Folder -> folder.id
    is InventoryEntry.Item -> item.id
}

/** What a tap on one of the picker's rows means. */
sealed interface AttachmentTap {
    /** A folder row — open that folder (fetching on demand). */
    data class Folder(val folderId: UUID) : AttachmentTap
    /** An item row — attach that item, by id and name. */
    data class Item(val itemId: UUID, val itemName: String) : AttachmentTap {
        // M6 step 521: the item name never rides a toString.
        override fun toString(): String =
            "Item(itemId=$itemId, itemName=<redacted>)"
    }
    /** Neither a folder nor an item of this folder — the row is stale, and the tap sends nothing. */
    object Unknown : AttachmentTap
}

/**
 * One tap on the picker's rows, resolved against the
 * live inventory: a folder id opens, an item id of the
 * open folder attaches, anything else is unknown — the
 * tap is spent, never a guess. The folder check wins:
 * an id the inventory knows as a folder is a folder,
 * even if an item somehow shared it.
 */
fun attachmentTap(inventory: VrInventory, folderId: UUID, rowId: UUID): AttachmentTap {
    if (rowId in inventory.state.folders) return AttachmentTap.Folder(rowId)
    val item = inventory.state.items[folderId]?.firstOrNull { it.id == rowId }
    if (item != null) {
        // The name the composer shows: the item's own, or
        // its asset-type label when it has none — the
        // inventory view's blank-name rule, so the button
        // never reads "ATTACHED: " with nothing after it.
        val name = item.name.ifBlank { PendingOffer.assetTypeLabelFor(item.assetType) }
        return AttachmentTap.Item(item.id, name)
    }
    return AttachmentTap.Unknown
}

/** The longest notice-attach-filter query the keyboard takes (step 229 — docs/M6-GROUP-NOTICE-ATTACH-FILTER.md): the longest entry name, the task destination filter's cap. */
const val NOTICE_ATTACH_FILTER_MAX_LENGTH: Int = 63

/**
 * The current folder's rows narrowed to [query]
 * (step 229): the picker already pages nine rows a
 * page (step 62) but had no filter, so finding one
 * entry among many meant paging through all of it.
 * A blank query is the identity — the whole list,
 * the listed order untouched (subfolders first,
 * then items, each sorted by name). Otherwise the
 * query is trimmed and matched case-insensitively
 * as a substring of exactly what the row displays:
 * the label — a folder's "NAME /", an item's
 * "NAME (TYPE)", so a type ("(clothing)") or the
 * folder slash narrows too. The row id is never a
 * haystack. Order preserved. Purely local: no
 * wire, no re-fetch, and it narrows the open
 * folder only — descending clears it, so a query
 * never silently narrows a folder it was not typed
 * against.
 */
fun noticeAttachFilter(
    rows: List<MoveFolderRow>,
    query: String,
): List<MoveFolderRow> {
    val needle = query.trim()
    if (needle.isEmpty()) return rows
    return rows.filter { row -> row.label.contains(needle, ignoreCase = true) }
}

/** What a tap on the FILTER button means (step 229). */
sealed interface NoticeAttachFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : NoticeAttachFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : NoticeAttachFilterTap
}

/**
 * One FILTER tap, gated (step 229): with no query
 * standing the keyboard opens (draft blank); with
 * one standing the tap clears it and the whole
 * folder list returns — the arms' toggle, so
 * clearing never means backspacing a query away.
 * DONE on the keyboard with a blank draft clears
 * the same way ([noticeAttachFilterApply]).
 */
fun noticeAttachFilterTap(query: String): NoticeAttachFilterTap =
    if (query.isBlank()) NoticeAttachFilterTap.OpenKeyboard
    else NoticeAttachFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 229):
 * the draft trimmed, capped at
 * [NOTICE_ATTACH_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun noticeAttachFilterApply(draft: String): String =
    draft.trim().take(NOTICE_ATTACH_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 229) — the query and the match count against
 * the current folder's whole listed list; a blank
 * query (the clear) reads empty.
 */
fun noticeAttachFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * The attachment picker's title:
 * [NOTICE_ATTACH_PICKER_TITLE] ("ATTACH ITEM"),
 * with its page when there is more than one — the
 * step-62 shape. Filtered (step 229), the count
 * is matches against the current folder's listed
 * list — "(3/40)", even at zero matches — before
 * the page, so a filtered list never reads as the
 * whole folder. The counts' longest realistic
 * form, "(255/255) (29/29)", is 18 chars after
 * the base, inside the title's 42-character clip
 * at 1024 wide. The renderer calls the shared
 * [moveFolderTitle] with a blank query for every
 * mode but the move, copy, task destination and
 * notice-attach pickers, so the picture titles
 * stay exact.
 */
fun noticeAttachTitle(
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String = moveFolderTitle(
    NOTICE_ATTACH_PICKER_TITLE, page, pageCount, filterQuery, matchedCount, listedCount,
)

/** One hit of the notice-attachment picker with its filter — a row (by visible index), FILTER, or a footer button (step 229). */
sealed interface NoticeAttachFilterHit {
    /** A tap on the [index]-th visible row — a folder row descends, an item row attaches (the kind resolved live, never from the label). */
    data class FolderRow(val index: Int) : NoticeAttachFilterHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : NoticeAttachFilterHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : NoticeAttachFilterHit
    /** BACK — closes the picker back to the composer, the attachment standing. */
    object Back : NoticeAttachFilterHit
    /** FILTER — opens the keyboard for a query, or clears the standing one (M6, step 229). */
    object Filter : NoticeAttachFilterHit
}

/**
 * The notice-attachment picker's own hit test
 * (step 229) — the shared-renderer trap avoided
 * by construction: the rows and footer are shared
 * with the move, copy, task destination and
 * picture pickers, but FILTER is this picker's
 * own here, so [MoveFolderPanelLayout.hitAt] and
 * [MoveFolderHit] stay untouched and the profile
 * / first-life picture pickers keep their exact
 * hits (the free band stays no-hit for them).
 * Here the FILTER rect is checked first and every
 * other hit maps from the shared test, so the
 * lists still can never drift.
 */
object NoticeAttachFilterPanelLayout {
    /**
     * FILTER — full width in the free band between
     * the rows and the footer (M6, step 229): the
     * rows end at y 0.586 and the footer sits at
     * y 0.7656, so the band at y 0.6641..0.75 sits
     * in the gap with room either side, wholly
     * free before this step.
     */
    val filterButton = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)

    /**
     * The picker hit at a click's UV, or null when
     * the click lands on no hit (title, gaps,
     * status line). A non-finite UV is no hit,
     * never a crash — the shared test's rule,
     * kept here before the FILTER check.
     */
    fun hitAt(u: Float, v: Float): NoticeAttachFilterHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (filterButton.contains(u, v)) return NoticeAttachFilterHit.Filter
        return when (val hit = MoveFolderPanelLayout.hitAt(u, v)) {
            null -> null
            MoveFolderHit.Back -> NoticeAttachFilterHit.Back
            MoveFolderHit.Prev -> NoticeAttachFilterHit.Prev
            MoveFolderHit.Next -> NoticeAttachFilterHit.Next
            is MoveFolderHit.FolderRow -> NoticeAttachFilterHit.FolderRow(hit.index)
        }
    }
}
