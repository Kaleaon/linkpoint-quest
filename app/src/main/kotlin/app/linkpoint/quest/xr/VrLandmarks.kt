package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 21 — landmark teleport (docs/M6-TELEPORT.md):
 * the wearer's landmarks, as the picker lists them.
 *
 * Pure Kotlin, no Android imports: the Landmarks system
 * folder (`typeDefault == 3`, `FT_LANDMARK` — linkpoint-base
 * `InventoryOrphans`) resolved from the inventory skeleton
 * ([VrInventory.folderByType], the same lookup the
 * calling-card folder and the Current Outfit Folder use),
 * and the landmark items inside it (asset type 3,
 * `AT_LANDMARK` — the trunk's `InventoryItem` table),
 * sorted by name like the inventory view sorts its rows.
 * The picker shows these entries; tapping one teleports
 * to it through the region connect's `teleportLandmark`
 * (reliable TeleportLandmarkRequest, Low 65 — the trunk
 * builder, the base's `ViewerSession.teleportToLandmark`
 * shape).
 *
 * Which UUID the request carries: the landmark inventory
 * item's `id` — that is what the base sends, in two
 * places: `ViewerSession.teleportToLandmark` ("Teleports
 * to a landmark by its inventory item id") and the base's
 * `Messages.teleportLandmark` ("AgentData + the landmark
 * item id"), and the flat PC viewer calls it with
 * `item.id` (`pc-seed/.../TextMode.kt`). The vendored
 * trunk copy's comment says "landmark asset UUID" — loose
 * wording on the same field, not a different value; the
 * base governs, so the entry carries the item id. The
 * entry keeps the item id only: the asset id is the
 * landmark's destination data, which the simulator reads
 * from the item — the shell never needs it.
 *
 * Honesty rules, all harness-checked:
 * - No Landmarks folder in the skeleton, or a folder
 *   whose contents were never fetched, reads as no
 *   landmarks — never as a guessed folder or a stale list
 *   from an earlier login (the inventory is per-account
 *   and replaced on a fresh login, so the list follows it).
 * - Only asset-type-3 items are landmarks: a folder could
 *   hold other kinds (a misfiled item, a subfolder's link),
 *   and those never appear as rows — a tap on one could
 *   never teleport anywhere.
 * - A blank name reads as "UNNAMED LANDMARK" on the row,
 *   never as a blank row the wearer cannot tell apart
 *   from its neighbours (the same fallback discipline as
 *   the chat logs' "Resident" for a blank sender).
 * - The list is sorted case-insensitively by name, so the
 *   order is stable across fetches; two landmarks sharing
 *   a name keep their item ids distinct, and the tap sends
 *   the tapped row's id, never the first match.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The inventory folder type for landmarks (`FT_LANDMARK`, base `InventoryOrphans`). */
const val LANDMARKS_FOLDER_TYPE: Int = 3

/** The asset type for landmark items (`AT_LANDMARK`, the trunk's `InventoryItem` table). */
const val LANDMARK_ASSET_TYPE: Int = 3

/** How many landmark rows the picker shows per page — the list layout's nine rows. */
const val LANDMARK_PICKER_VISIBLE_ROWS: Int = 9

/** One row of the landmark picker — a landmark the wearer can teleport to. */
data class LandmarkEntry(
    /** The inventory item id the TeleportLandmarkRequest carries (the base's rule — see above). */
    val itemId: UUID,
    /** The landmark's name as the grid sent it (blank when the grid sent none). */
    val name: String,
) {
    /** The row's text: the name, or "UNNAMED LANDMARK" when the grid sent none. */
    val label: String get() = name.ifBlank { "UNNAMED LANDMARK" }
}

/**
 * The wearer's landmarks, from the inventory skeleton:
 * the Landmarks folder's contents, landmark items only,
 * sorted by name. Empty when the skeleton knows no
 * Landmarks folder, when the folder's contents were never
 * fetched, or when it holds no landmark items.
 */
fun landmarks(inventory: VrInventory): List<LandmarkEntry> {
    val folder = inventory.folderByType(LANDMARKS_FOLDER_TYPE) ?: return emptyList()
    return inventory.state.items[folder].orEmpty()
        .filter { it.assetType == LANDMARK_ASSET_TYPE }
        .sortedBy { it.name.lowercase() }
        .map { LandmarkEntry(it.id, it.name) }
}

/** The picker's page count over the entries — 1 page for up to 9 landmarks. */
fun landmarkPageCount(entries: List<LandmarkEntry>): Int {
    val count = (entries.size + LANDMARK_PICKER_VISIBLE_ROWS - 1) / LANDMARK_PICKER_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The entries on one page — the page clamped into range,
 * so a stale page (a picker left open across a fetch that
 * shrank the list, or a tap racing a page turn) never
 * reads past the list. A negative page reads as the
 * first, one past the end as the last.
 */
fun landmarkPageRows(entries: List<LandmarkEntry>, page: Int): List<LandmarkEntry> {
    val count = landmarkPageCount(entries)
    val safe = page.coerceIn(0, count - 1)
    val from = safe * LANDMARK_PICKER_VISIBLE_ROWS
    val to = minOf(from + LANDMARK_PICKER_VISIBLE_ROWS, entries.size)
    return entries.subList(from, to)
}
