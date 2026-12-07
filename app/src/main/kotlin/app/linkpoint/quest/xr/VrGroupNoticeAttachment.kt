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
)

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
    data class Item(val itemId: UUID, val itemName: String) : AttachmentTap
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
