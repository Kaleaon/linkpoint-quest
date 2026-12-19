package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryItem
import java.util.UUID

/**
 * M6 parity, step 33 — play / stop our own inventory
 * animations from the inventory view (docs/M6-ANIMATIONS.md):
 * the wearer's animations, as the inventory view lists them.
 *
 * Pure Kotlin, no Android imports: the Animations system
 * folder (`typeDefault == 20`, `FT_ANIMATION` — the
 * `llfoldertype.h` table the base's `InventoryOrphans`
 * cites, where the folder type mirrors the asset type
 * exactly as the Landmarks folder's 3 mirrors `AT_LANDMARK`
 * and the calling-card folder's 2 mirrors its type)
 * resolved from the inventory skeleton
 * ([VrInventory.folderByType], the same lookup the
 * calling-card folder, the Current Outfit Folder, and the
 * Landmarks folder use), and the animation items inside it
 * (asset type 20, `AT_ANIMATION` — the trunk's
 * `InventoryItem` table), sorted by name like the inventory
 * view sorts its rows. A tap on one plays it through the
 * region connect's `playAnimation` (reliable
 * `AgentAnimation`, High 5 — the trunk builder); a tap on
 * one already playing stops it the same way.
 *
 * Which UUID the request carries: the animation inventory
 * item's `assetId` — that is what `AgentAnimation` names,
 * in the trunk builder's own words ("Start or stop an
 * avatar animation") and the base's shape: the animation
 * asset, not the inventory item. The entry keeps both ids:
 * the item id identifies the row, the asset id is what
 * plays. An item whose asset id is null (a zero `asset_id`
 * in the fetch reply reads as null, step 13) cannot play
 * and never appears as a row.
 *
 * Honesty rules, all harness-checked:
 * - No Animations folder in the skeleton, or a folder
 *   whose contents were never fetched, reads as no
 *   animations — never as a guessed folder or a stale list
 *   from an earlier login (the inventory is per-account
 *   and replaced on a fresh login, so the list follows it).
 * - Only asset-type-20 items with a real asset id are
 *   animations: a folder could hold other kinds (a
 *   misfiled item, a subfolder's link), and those never
 *   appear as rows — a tap on one could never play
 *   anything.
 * - A blank name reads as "UNNAMED ANIMATION" on the row,
 *   never as a blank row the wearer cannot tell apart
 *   from its neighbours (the same fallback discipline as
 *   the chat logs' "Resident" for a blank sender, and the
 *   landmarks' "UNNAMED LANDMARK").
 * - The list is sorted case-insensitively by name, so the
 *   order is stable across fetches; two animations sharing
 *   a name keep their asset ids distinct, and the tap
 *   sends the tapped row's asset id, never the first
 *   match.
 * - Whether one is playing is the grid's word, not the
 *   tap's: the activity's playing set comes from the
 *   AvatarAnimation echo (M6 step 32), so a row only
 *   reads " (PLAYING)" once the simulator confirms the
 *   animation is active. The status line names the
 *   request ("PLAYING <name>") the moment the send
 *   succeeds — the same request-side wording the wear
 *   path uses ("WEARING <name>") — and the echo corrects
 *   the row if the simulator refuses it.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The inventory folder type for animations (`FT_ANIMATION`, `llfoldertype.h`). */
const val ANIMATIONS_FOLDER_TYPE: Int = 20

/** The asset type for animation items (`AT_ANIMATION`, the trunk's `InventoryItem` table). */
const val ANIMATION_ASSET_TYPE: Int = 20

/** One row of the animations list — an animation the wearer can play or stop. */
data class AnimationEntry(
    /** The inventory item id — identifies the row. */
    val itemId: UUID,
    /** The animation asset id — what `AgentAnimation` carries. */
    val assetId: UUID,
    /** The animation's name as the grid sent it (blank when the grid sent none). */
    val name: String,
) {
    /** The row's text: the name, or "UNNAMED ANIMATION" when the grid sent none. */
    val label: String get() = name.ifBlank { "UNNAMED ANIMATION" }

    // The animation name never rides a
    // toString (M6 step 515).
    override fun toString(): String =
        "AnimationEntry(itemId=$itemId, " +
            "assetId=$assetId, name=<redacted>)"
}

/**
 * The entry for one inventory item, or null when the item
 * is not a playable animation: the wrong asset type, or a
 * null asset id (a zero `asset_id` in the fetch reply).
 * The inventory view's tap dispatch uses this to decide
 * whether a tap plays an animation or wears the item.
 */
fun animationEntryOf(item: InventoryItem): AnimationEntry? {
    val assetId = item.assetId ?: return null
    if (item.assetType != ANIMATION_ASSET_TYPE) return null
    return AnimationEntry(item.id, assetId, item.name)
}

/**
 * The wearer's animations, from the inventory skeleton:
 * the Animations folder's contents, animation items only,
 * sorted by name. Empty when the skeleton knows no
 * Animations folder, when the folder's contents were never
 * fetched, or when it holds no animation items.
 */
fun animations(inventory: VrInventory): List<AnimationEntry> {
    val folder = inventory.folderByType(ANIMATIONS_FOLDER_TYPE) ?: return emptyList()
    return inventory.state.items[folder].orEmpty()
        .mapNotNull { animationEntryOf(it) }
        .sortedBy { it.name.lowercase() }
}
