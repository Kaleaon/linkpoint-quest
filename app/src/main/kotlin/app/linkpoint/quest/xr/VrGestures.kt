package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryItem
import java.util.UUID

/**
 * M6 parity, step 34 — activate / deactivate our own
 * inventory gestures from the inventory view
 * (docs/M6-GESTURES.md): the wearer's gestures, as the
 * inventory view lists them.
 *
 * Pure Kotlin, no Android imports: the Gestures system
 * folder (`typeDefault == 21`, `FT_GESTURE` — the
 * `llfoldertype.h` table, where the folder type mirrors
 * the asset type exactly as the Animations folder's 20
 * mirrors `AT_ANIMATION`, the Landmarks folder's 3
 * mirrors `AT_LANDMARK`, and the calling-card folder's 2
 * mirrors its type) resolved from the inventory skeleton
 * ([VrInventory.folderByType], the same lookup the
 * calling-card folder, the Current Outfit Folder, the
 * Landmarks folder, and the Animations folder use), and
 * the gesture items inside it (asset type 21,
 * `AT_GESTURE` — the trunk's `InventoryItem` table:
 * "20 animation, 21 gesture"), sorted by name like the
 * inventory view sorts its rows. A tap on one activates
 * it through the region connect's `activateGesture`
 * (reliable `ActivateGestures`, Low 316 — the trunk
 * builder); a tap on one already active deactivates it
 * the same way (`DeactivateGestures`, Low 317).
 *
 * Which UUIDs the request carries: the gesture
 * inventory item's id AND its asset id — that is what
 * `ActivateGestures` names, in the trunk builder's own
 * shape (a list of item-id / asset-id pairs with a
 * trailing u32 each). The entry keeps both ids: the item
 * id identifies the row, the asset id is what plays when
 * the gesture's chat trigger fires. An item whose asset
 * id is null (a zero `asset_id` in the fetch reply reads
 * as null, step 13) cannot activate and never appears as
 * a row.
 *
 * Honesty rules, all harness-checked:
 * - No Gestures folder in the skeleton, or a folder
 *   whose contents were never fetched, reads as no
 *   gestures — never as a guessed folder or a stale list
 *   from an earlier login (the inventory is per-account
 *   and replaced on a fresh login, so the list follows
 *   it).
 * - Only asset-type-21 items with a real asset id are
 *   gestures: a folder could hold other kinds (a
 *   misfiled item, a subfolder's link), and those never
 *   appear as rows — a tap on one could never activate
 *   anything.
 * - A blank name reads as "UNNAMED GESTURE" on the row,
 *   never as a blank row the wearer cannot tell apart
 *   from its neighbours (the same fallback discipline as
 *   the chat logs' "Resident" for a blank sender, the
 *   landmarks' "UNNAMED LANDMARK", and the animations'
 *   "UNNAMED ANIMATION").
 * - The list is sorted case-insensitively by name, so the
 *   order is stable across fetches; two gestures sharing
 *   a name keep their item ids distinct, and the tap
 *   sends the tapped row's ids, never the first match.
 * - Whether one is active is this login's own record, not
 *   the grid's word: the grid sends no gesture-active
 *   echo (unlike the AvatarAnimation echo the animation
 *   rows follow, step 32), so the activity's active set
 *   is written only when the activate / deactivate send
 *   succeeds, and cleared on a fresh login. A row only
 *   reads " (ACTIVE)" once the send went out — a refused
 *   send never marks it. The status line names the
 *   request ("GESTURE <name>" / "GESTURE OFF <name>")
 *   the moment the send succeeds — the same request-side
 *   wording the wear and animation paths use.
 * - A gesture answers its chat trigger: activating one
 *   does not play it at once. The animation it triggers
 *   reaches the wearer through the grid's own
 *   AvatarAnimation broadcast, the same broadcast the
 *   step-32 echo reads — so the animation row, not the
 *   gesture row, is what reports the gesture's animation
 *   playing.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The inventory folder type for gestures (`FT_GESTURE`, `llfoldertype.h`). */
const val GESTURES_FOLDER_TYPE: Int = 21

/** The asset type for gesture items (`AT_GESTURE`, the trunk's `InventoryItem` table). */
const val GESTURE_ASSET_TYPE: Int = 21

/** One row of the gestures list — a gesture the wearer can activate or deactivate. */
data class GestureEntry(
    /** The inventory item id — identifies the row, and what `ActivateGestures` / `DeactivateGestures` carry. */
    val itemId: UUID,
    /** The gesture asset id — what `ActivateGestures` carries beside the item id. */
    val assetId: UUID,
    /** The gesture's name as the grid sent it (blank when the grid sent none). */
    val name: String,
) {
    /** The row's text: the name, or "UNNAMED GESTURE" when the grid sent none. */
    val label: String get() = name.ifBlank { "UNNAMED GESTURE" }

    // The gesture name never rides a
    // toString (M6 step 515).
    override fun toString(): String =
        "GestureEntry(itemId=$itemId, " +
            "assetId=$assetId, name=<redacted>)"
}

/**
 * The entry for one inventory item, or null when the item
 * is not an activatable gesture: the wrong asset type, or a
 * null asset id (a zero `asset_id` in the fetch reply).
 * The inventory view's tap dispatch uses this to decide
 * whether a tap activates a gesture or wears the item.
 */
fun gestureEntryOf(item: InventoryItem): GestureEntry? {
    val assetId = item.assetId ?: return null
    if (item.assetType != GESTURE_ASSET_TYPE) return null
    return GestureEntry(item.id, assetId, item.name)
}

/**
 * The wearer's gestures, from the inventory skeleton:
 * the Gestures folder's contents, gesture items only,
 * sorted by name. Empty when the skeleton knows no
 * Gestures folder, when the folder's contents were never
 * fetched, or when it holds no gesture items.
 */
fun gestures(inventory: VrInventory): List<GestureEntry> {
    val folder = inventory.folderByType(GESTURES_FOLDER_TYPE) ?: return emptyList()
    return inventory.state.items[folder].orEmpty()
        .mapNotNull { gestureEntryOf(it) }
        .sortedBy { it.name.lowercase() }
}
