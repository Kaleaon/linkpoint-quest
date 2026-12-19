package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryItem
import app.linkpoint.core.model.PendingOffer
import java.util.UUID

/**
 * M6 parity, step 15 — wearing items from the inventory
 * view (docs/M6-INVENTORY.md, step 15).
 *
 * Pure Kotlin, no Android imports: the tap on an item row
 * in the inventory view (step 14) becomes a wear action —
 * for an attachable object, a RezSingleAttachmentFromInv
 * (Low 395) at the item's default point; for an item this
 * login already rezzed, the same tap detaches it back into
 * inventory (DetachAttachmentIntoInv, Low 397). Clothing
 * and body parts are not worn here — they ride the
 * wearables flow (the full worn set reported with
 * AgentIsNowWearing, Low 383), which needs the inbound
 * AgentWearablesUpdate state the vendored trunk does not
 * parse yet, so a tap on one says so instead of
 * pretending to wear it.
 *
 * The wire is the trunk's, never re-derived:
 * [Messages.rezSingleAttachmentFromInv] (vendored in the
 * trunk's `app/linkpoint/core/net/Messages.kt`) and
 * [Messages.detachAttachmentIntoInv]. The attachment point
 * is the item's default point — the base's
 * ViewerSession.rezAttachment doc: 0 means the item's
 * default point (its last point, or the right hand when it
 * has none). The point picker (M6 step 17,
 * [VrAttachmentPointPicker]) fills the point in: the tap
 * opens it, DEFAULT is this same point 0, and the worn map
 * already carries the point each item was rezzed at, so the
 * picker changes no shape here.
 *
 * The worn set is this login's record only: the simulator
 * never sends the inventory item id back (the base's
 * ViewerSession doc says the same — the appearance echo
 * carries the object id, never the item id), so an
 * attachment worn before this login shows unworn until it
 * is re-worn, or until the shell tracks the inbound
 * appearance state. A fresh login clears the set, like
 * the logs. The grid still does the wearing: the rez is
 * the trigger, and the worn mesh appears in-world through
 * the existing WornMeshAttachments resolver (M3 mesh
 * fetch) when the grid's appearance update lands — no
 * new mesh code rides this step.
 *
 * Honesty rules, all harness-checked: an item is
 * attachable only by its inventory type (`invType == 6`,
 * the object type — a mesh object carries asset type 49
 * and the same inventory type); an item whose fetch reply
 * carried no inventory type reads as unwearable, never as
 * a guessed object — a malformed reply never invents a
 * wear action. A tap on a clothing / body-part item says
 * "WEARABLES LATER"; a tap on anything else unwearable
 * says "NOT WEARABLE". The send is marked only after the
 * region connect returns true, so a send with nowhere to
 * go never reads as worn.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The attachment point a tap wears at: the item's default point (base ViewerSession.rezAttachment). */
const val DEFAULT_ATTACHMENT_POINT: Int = 0

/** What a tap on an inventory item can do in this step. */
enum class WearKind {
    /** An attachable object (`invType == 6`) — tap rezzes it, tap again detaches it. */
    ATTACHMENT,
    /** Clothing / a body part (`assetType` 5 / 13) — the wearables flow, a later step. */
    WEARABLE,
    /** Anything else — textures, sounds, landmarks, notecards, scripts, animations, gestures. */
    OTHER,
}

/**
 * The kind of one inventory item: the inventory type
 * decides attachments first (an object is an object
 * whatever its asset type says — a mesh object carries
 * asset type 49), then the asset type decides wearables
 * (clothing 5 / body part 13 — the trunk's
 * [InventoryItem.wearableType] rule), and everything else
 * is unwearable. An item with no inventory type (`-1`,
 * the fetch's default for a missing `inv_type`) is never
 * an attachment.
 */
fun wearKindOf(item: InventoryItem): WearKind = when {
    item.invType == 6 -> WearKind.ATTACHMENT
    item.assetType == 5 || item.assetType == 13 -> WearKind.WEARABLE
    else -> WearKind.OTHER
}

/** The name the status line shows for one item: its own name, or its type label when blank. */
fun wearDisplayName(item: InventoryItem): String =
    item.name.ifBlank { PendingOffer.assetTypeLabelFor(item.assetType) }

/**
 * The attachments this login rezzed, as item id → the
 * attachment point they were rezzed at. Immutable value
 * — the activity holds it in one @Volatile var, so one
 * volatile write swaps the whole set.
 */
data class VrWear(
    val worn: Map<UUID, Int> = emptyMap(),
) {
    // The worn item ids never ride a
    // toString (M6 step 515).
    override fun toString(): String =
        "VrWear(worn=<redacted:${worn.size}>)"

    /** True when this login rezzed [itemId] and has not detached it since. */
    fun isWorn(itemId: UUID): Boolean = worn.containsKey(itemId)

    /** The point [itemId] was rezzed at, or null when this login did not rez it. */
    fun pointFor(itemId: UUID): Int? = worn[itemId]

    /** This login's record after rezzing [itemId] at [point] — a re-wear keeps one entry, at the new point. */
    fun withWorn(itemId: UUID, point: Int = DEFAULT_ATTACHMENT_POINT): VrWear =
        copy(worn = worn + (itemId to point))

    /** This login's record after detaching [itemId] — detaching one never worn is a no-op. */
    fun withoutWorn(itemId: UUID): VrWear =
        if (itemId !in worn) this else copy(worn = worn - itemId)

    companion object {
        val EMPTY = VrWear()
    }
}
