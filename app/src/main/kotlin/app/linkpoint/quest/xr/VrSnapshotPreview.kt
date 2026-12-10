package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryItem

/**
 * M6 parity, step 187 — preview a snapshot from the inventory
 * view (docs/M6-SNAPSHOT-PREVIEW.md).
 *
 * Pure Kotlin, no Android imports: the model behind the
 * snapshot preview. A tap on a snapshot row in the inventory
 * view opens the snapshot itself on the same quad panel
 * instead of answering "NOT WEARABLE" — the one inventory
 * kind the wear branches never claimed after the sound
 * (step 181). A snapshot is a picture in the inventory, the
 * same as a texture: the wearer took it to keep it, and a
 * viewer that cannot show it makes the row a blind label.
 *
 * A snapshot's asset is a JPEG2000 image in the asset
 * system — the same format the trunk's [TextureFetcher]
 * decodes — and the inventory type is a classification,
 * not a format: Lumiya files it as IT_SNAPSHOT(15)
 * beside IT_TEXTURE(0), and the stock viewer shows a
 * snapshot through its texture preview. So the preview
 * rides the texture preview's own fetch and view
 * (GetTexture by asset id, the fitted blit, BACK alone)
 * with only the kind rule new here. If the grid ever
 * refuses a snapshot's asset id over GetTexture, the
 * view reads COULD NOT LOAD — the fetch-failure path,
 * never another picture's pixels.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** A snapshot's asset type — Lumiya's IT_SNAPSHOT(15), the SL wiki's AT_SNAPSHOT. */
const val SNAPSHOT_ASSET_TYPE: Int = 15

/**
 * Whether [item] is a snapshot — the tap that opens the preview
 * instead of the wear dispatch. Keyed on the asset type alone,
 * never the folder: the Snapshots folder is where the grid files
 * them, but a misfiled snapshot — or one in a subfolder the
 * wearer opened — is still a snapshot, and the preview needs
 * only the asset id. A texture (type 0) is never a snapshot:
 * the kinds stay disjoint even though they share the view.
 */
fun isSnapshotItem(item: InventoryItem): Boolean =
    item.assetType == SNAPSHOT_ASSET_TYPE
