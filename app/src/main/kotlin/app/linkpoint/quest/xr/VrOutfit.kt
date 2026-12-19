package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryItem
import java.util.UUID

/**
 * M6 parity, step 18 — detaching attachments worn
 * before this login (docs/M6-INVENTORY.md, step 18).
 *
 * Pure Kotlin, no Android imports: the worn attachments
 * the grid has on from before this login, as the
 * inventory item ids the Current Outfit Folder resolves
 * them to. The simulator never sends the item id back —
 * AvatarAppearance carries the object id + point only
 * (the base's ViewerSession.detachAttachment doc says
 * the same) — so [VrWear] only knows what this login
 * rezzed, and an attachment worn before this login
 * showed unworn until this step. The item id comes from
 * the inventory instead: the Current Outfit Folder holds
 * a link to everything worn, and a link's `asset_id` is
 * the worn item's id.
 *
 * The route, and the base's parenthetical answered: the
 * base's ViewerSession doc says the item id comes "from
 * the inventory (invType 17)". Checked against the
 * viewer headers (the pyogp copy of llassettype.h /
 * llfoldertype.h): no item inventory type 17 names a
 * worn attachment — in the asset-type numbering the
 * trunk uses, 17 is a WAV sound and a link is asset
 * type 24; in the old folder-type numbering the base's
 * own FT_ constants use, 17 is the Attachments folder,
 * which the login skeleton does not carry as a worn
 * set. The route that yields worn item ids on the wire
 * is the Current Outfit Folder: folder type 46
 * (`FT_CURRENT_OUTFIT`, Current_Outfit = 46 in the same
 * header copy — a value the old numbering predates, so
 * it stands beside the seed's older folder numbers
 * rather than conflicting with them), fetched over the
 * step-13 FetchInventoryDescendents2 path, its link
 * items resolved here.
 *
 * A link is an item whose asset type is 24 (a link to
 * an item — the base's InventoryRepository doc) and
 * whose `inv_type` is the target's inventory type: 6
 * for an object, so a link to an object is a worn
 * attachment. Links to wearables are not attachments
 * — the wearables flow ([VrWearables], from the inbound
 * AgentWearablesUpdate) already knows that set, so this
 * model records attachments only. A link with no target
 * (`asset_id` null — the fetch's rule for a missing or
 * zero asset id) contributes nothing, and a non-link
 * item in the folder contributes nothing: the COF holds
 * links, and a direct item's own id is not a link
 * target, so counting it would detach the wrong thing.
 * The detach itself needs only the item id
 * (DetachAttachmentIntoInv, Low 397, carries agent +
 * item id — no object id, no point), so no object→item
 * join is needed for the tap: the wearer taps the worn
 * item's own row in the inventory view, and the row IS
 * the item. The worn item browses from its home folder,
 * not from the COF: the COF fetch never merges into
 * [VrInventory], so its link rows never appear in the
 * view — a tap on a link id would send the link's id as
 * the item id, which is exactly the wrong id.
 *
 * The model is a pure function of one fetch: a re-fetch
 * replaces the set wholesale (the trunk's merge rule),
 * so a detached link drops out of the set the next time
 * the folder is fetched, and the activity also drops the
 * id locally the moment its detach send succeeds, like
 * [VrWear.withoutWorn]. The outfit belongs to the
 * account, like the skeleton: a fresh login replaces it
 * (the COF fetch runs once per login, after the root
 * fetch), and it stands across Exit VR until the next
 * login. No skeleton COF folder means no fetch and an
 * empty set — the worn rows stay this login's only, as
 * before, never a guessed folder.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The inventory folder type of the Current Outfit Folder (`FT_CURRENT_OUTFIT`). */
const val COF_FOLDER_TYPE: Int = 46

/** The asset type of an inventory link to an item (the base's InventoryRepository doc). */
const val LINK_ASSET_TYPE: Int = 24

/** The inventory type of an object (`invType == 6` — the [WearKind] rule). */
const val ATTACHMENT_INV_TYPE: Int = 6

/**
 * The attachments the grid has on from before this
 * login, as inventory item ids — the Current Outfit
 * Folder's link targets. Immutable value — the activity
 * holds it in one @Volatile var, so one volatile write
 * swaps the whole set.
 */
data class VrOutfit(
    val wornAttachmentIds: Set<UUID> = emptySet(),
) {
    // The worn attachment ids never ride
    // a toString (M6 step 515).
    override fun toString(): String =
        "VrOutfit(wornAttachmentIds=" +
            "<redacted:${wornAttachmentIds.size}>)"

    /** True when [itemId] is a worn attachment the COF links resolve to. */
    fun isWornAttachment(itemId: UUID): Boolean = itemId in wornAttachmentIds

    /** This login's record after detaching [itemId] — detaching one never worn is a no-op. */
    fun withoutWorn(itemId: UUID): VrOutfit =
        if (itemId !in wornAttachmentIds) this else copy(wornAttachmentIds = wornAttachmentIds - itemId)

    companion object {
        val EMPTY = VrOutfit()

        /**
         * One outfit from a Current Outfit Folder's
         * contents: every link to an object (asset type 24,
         * `inv_type` 6) contributes its target item id.
         * Links to anything else, links with no target,
         * and non-link items contribute nothing — never a
         * guessed id. A re-fetch replaces the set
         * wholesale: ids the new contents no longer link
         * drop out.
         */
        fun fromContents(items: List<InventoryItem>): VrOutfit {
            val ids = LinkedHashSet<UUID>()
            for (item in items) {
                if (item.assetType != LINK_ASSET_TYPE) continue
                if (item.invType != ATTACHMENT_INV_TYPE) continue
                ids += item.assetId ?: continue
            }
            return VrOutfit(ids)
        }
    }
}
