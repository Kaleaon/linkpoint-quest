package app.linkpoint.quest.xr

import app.linkpoint.core.model.PendingOffer
import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Outgoing
import java.util.UUID

/**
 * M6 parity, step 58 — a group notice's inventory
 * attachment, taken into inventory from VR
 * (docs/M6-NOTICE-ATTACHMENT.md).
 *
 * Pure Kotlin, no Android imports: the answer command a
 * reply composer hands the region connect, plus the
 * destination-folder resolution the accept needs. The
 * wire is the base's `respondToGroupNoticeAttachment`
 * shape (`ViewerSession`, U-24): the same reply shape as
 * an inventory offer, under the notice's own transaction
 * id — dialog 33 on accept with the destination folder's
 * id in the bucket, 34 with an empty bucket on decline —
 * addressed to the notice's group id, on the notice's id
 * as the IM session id. A notice without an attachment
 * answers nothing.
 *
 * The destination is the base's `destinationFolderId`
 * rule (`Offers.kt`): the root's own child folder
 * carrying the attachment's asset type as its
 * `typeDefault`, else any folder carrying that type, else
 * the inventory root itself — the `LLFolderType::
 * assetTypeToFolderType` identity mapping, so an Object
 * files into the Objects folder, a Texture into
 * Textures, and so on. The Quest shell carries no
 * Accept-In settings surface (the base's per-source /
 * per-sender overrides), so the legacy type-folder rule
 * is the whole resolution here — never a folder the
 * grid did not send, and null when the login reply
 * carried no inventory root at all, so the activity
 * refuses the accept instead of sending a bucket it
 * invented. An unknown asset type files into the root:
 * there is no type folder to prefer.
 *
 * Honesty rules, all harness-checked:
 * - The answer moves once: the store's
 *   `withAttachmentAnswered` is a no-op on an already
 *   answered notice, and the activity marks only after
 *   the send succeeds, so a failed send never reads as
 *   answered and a second tap never answers twice.
 * - The accept bucket carries exactly the destination
 *   folder's 16 raw bytes; the decline bucket is empty.
 * - The item's id is never invented: only the grid
 *   knows it, so after a successful accept the activity
 *   re-fetches the destination folder (the base's rule)
 *   and the item joins the local model from the reply.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * The answer to one notice's attachment: accept takes
 * the item into [destinationFolderId], decline sends
 * the empty bucket. The ImprovedInstantMessage for
 * this answer (reliable, dialog 33/34) — the offer
 * answer's shape, on the notice's own ids.
 */
data class NoticeAttachmentSend(
    val notice: GroupNoticeEntry,
    val accept: Boolean,
    val destinationFolderId: UUID?,
) {
    // M6 step 521: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "NoticeAttachmentSend(notice=$notice, accept=$accept, " +
            "destinationFolderId=$destinationFolderId)"

    fun toOutgoing(agentId: UUID, sessionId: UUID, fromName: String): Outgoing {
        val dialog = if (accept) ImDialog.GROUP_NOTICE_INVENTORY_ACCEPTED
        else ImDialog.GROUP_NOTICE_INVENTORY_DECLINED
        val bucket = if (accept && destinationFolderId != null) {
            Messages.uuidBytes(destinationFolderId)
        } else {
            ByteArray(0)
        }
        return Messages.instantMessage(
            agentId, sessionId, fromName, notice.groupId, "",
            dialog = dialog, sessionIdForIm = notice.noticeId, binaryBucket = bucket,
        )
    }
}

/**
 * Where an accepted attachment of [assetType] belongs
 * in [inventory]: the root's own child folder carrying
 * that type, else any folder carrying it, else the
 * inventory root itself — the base's
 * `destinationFolderId` rule, field for field. Null
 * when the inventory has no root: the accept has
 * nowhere to file into.
 */
fun noticeAttachmentDestination(inventory: VrInventory, assetType: Int?): UUID? {
    val rootId = inventory.rootId ?: return null
    if (assetType != null) {
        inventory.folders.values.firstOrNull { it.parentId == rootId && it.typeDefault == assetType }?.let { return it.id }
        inventory.folders.values.firstOrNull { it.typeDefault == assetType }?.let { return it.id }
    }
    return rootId
}

/**
 * The name the status line reports for an answered
 * attachment: the grid's attachment name when it has
 * one, else the asset-type label — never an invented
 * name, never a UUID fragment.
 */
fun noticeAttachmentDisplayName(notice: GroupNoticeEntry): String {
    val name = notice.attachmentName?.ifBlank { null }
    if (name != null) return name
    return PendingOffer.assetTypeLabelFor(notice.attachmentAssetType ?: -1)
}
