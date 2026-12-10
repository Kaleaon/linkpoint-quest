package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryItem
import java.util.UUID

/**
 * M6 parity, step 179 — open a resident's profile from a
 * calling card in the inventory view
 * (docs/M6-CALLING-CARD.md).
 *
 * Pure Kotlin, no Android imports: the model behind the
 * calling-card tap. A tap on a calling-card row in the
 * inventory view opens that resident's profile on the
 * same quad panel (the step-46 profile view) instead of
 * answering "NOT WEARABLE" — the one inventory kind the
 * wear branches never claimed after the landmark (step
 * 178). The stock viewer opens a profile from a card the
 * same way: the Second Life wiki names it twice — "In
 * the Inventory window, right-click a calling card, and
 * select Open" opens the Profile, and "Open someone's
 * profile by double-clicking their calling card in your
 * inventory" — and a card "can be used to open a
 * Resident's profile".
 *
 * Which UUID the profile request carries: the card's
 * asset id — the resident's id. The inventory model
 * says so: the item is a wrapper around the asset, and
 * a calling card's asset IS the avatar — the wiki's
 * "Copy Asset UUID" caveat treats a card's UUID as a
 * resident's key ("this also applies to calling cards,
 * which are by nature 'no-transfer' items"), and
 * Lumiya's own profile flow reads the entry's assetUUID
 * as the avatar id (`applyProfilePic` in
 * `InventoryFragment` passes the entry's assetUUID where
 * the profile's avatar id goes). The shell's fetch
 * carries the asset id on the item (the step-41 full
 * record), so the tap needs no lookup: the card names
 * its resident directly.
 *
 * Honesty rules, all harness-checked:
 * - Only asset-type-2 items are calling cards: a folder
 *   could hold other kinds (a misfiled item, a subfolder's
 *   link), and those never open a profile — a tap on one
 *   reaches the wear dispatch, never the profile.
 * - The peer id is the asset id, never the item id: two
 *   cards sharing a name keep their residents distinct,
 *   and the tap opens the tapped row's resident.
 * - A card with no asset id — null, or the zero UUID the
 *   step-13 fetch reads as null — names nobody, so the
 *   tap refuses with "NO RESIDENT" on the inventory
 *   view's status line instead of opening a profile for
 *   an id the grid never sent. A real card from the grid
 *   always carries its resident's id; only a malformed
 *   record reaches the refusal.
 * - The folder is not part of the rule: a card in any
 *   folder opens its resident. The Calling Cards folder
 *   is where the grid files them, but a misfiled card —
 *   or one in a subfolder the wearer opened — is still a
 *   card, and the profile request needs only the asset id.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The asset type for calling-card items (`AT_CALLINGCARD` — the trunk's `Models.kt` table: 2 → "Calling Card"; Lumiya's `SLAssetType` enum carries the same ordinal). */
const val CALLING_CARD_ASSET_TYPE: Int = 2

/** Whether [item] is a calling card — the tap that opens the resident's profile instead of the wear dispatch. */
fun isCallingCardItem(item: InventoryItem): Boolean =
    item.assetType == CALLING_CARD_ASSET_TYPE

/**
 * The resident a calling card names — the card's asset
 * id — or null when the item is not a card, or when the
 * card carries no asset id (null, or the zero UUID the
 * fetch reads as null). The item id is never the answer:
 * it names the card, not the resident.
 */
fun callingCardPeerIdOf(item: InventoryItem): UUID? {
    if (!isCallingCardItem(item)) return null
    val assetId = item.assetId ?: return null
    return if (assetId == UUID(0, 0)) null else assetId
}
