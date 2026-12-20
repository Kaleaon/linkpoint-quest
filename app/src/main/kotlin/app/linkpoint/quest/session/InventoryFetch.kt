package app.linkpoint.quest.session

import app.linkpoint.core.llsd.Llsd
import app.linkpoint.core.llsd.asLlsdList
import app.linkpoint.core.llsd.asLlsdMap
import app.linkpoint.core.model.InventoryFolder
import app.linkpoint.core.model.InventoryItem
import app.linkpoint.core.net.Http
import app.linkpoint.quest.xr.wireIntOrNull
import kotlinx.coroutines.CancellationException
import java.io.IOException
import java.util.UUID

/**
 * M6 parity, step 13 — folder contents over
 * FetchInventoryDescendents2 (docs/M6-INVENTORY.md).
 *
 * The inventory skeleton (step 12) is only the folders login
 * sent — not what is in them. A folder's contents arrive over
 * the region's FetchInventoryDescendents2 capability (already
 * in the trunk's [Caps.WANTED] list, so the seed fetch asks
 * for it — no explicit ask needed, unlike GetDisplayNames).
 * The wire here is the flat viewer's own
 * `ViewerSession.fetchInventoryFolder`, never re-derived: one
 * LLSD POST asking for one folder's subfolders + items, and
 * the reply's `folders` array carrying that folder's
 * `categories` + `items`. The MockGrid in the flat viewer
 * answers exactly this shape (`/inv`), so the harness
 * checks build their replies the same way.
 *
 * [parseReply] never throws: a malformed reply (a non-map
 * root, no `folders` array, an entry with no folder id, a
 * category with no category id, an item with no item id)
 * yields fewer contents, never a crash — an unanswered
 * folder simply stays unloaded. [fetch] throws [IOException]
 * the trunk's way — a blank capability URL, or a non-2xx
 * answer — and returns null when the reply carries no entry
 * for the asked folder, so the caller merges nothing and a
 * later retry still fetches. The merge itself lives on
 * [app.linkpoint.quest.xr.VrInventory.withContents]: the
 * trunk's rule, wholesale — a re-fetch replaces the folder's
 * contents, so deleted items disappear, and the folder joins
 * `InventoryState.loaded`.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
object InventoryFetch {
    /**
     * The sale-type names an AIS3-shaped reply sends for
     * `sale_info.sale_type` (linkpoint-base's `SALE_TYPE_NAMES`,
     * the FOR_SALE_NAMES spellings: not / orig / copy / cntn).
     */
    private val SALE_TYPE_NAMES = listOf("not", "orig", "copy", "cntn")

    /**
     * The request body for one folder: an LLSD map with a
     * single `folders` entry — the folder id, the wearer's
     * agent id as `owner_id`, `fetch_folders` + `fetch_items`
     * both true, `sort_order` 1 (the trunk's value — the
     * flat viewer asks the same way).
     */
    fun requestBody(folderId: UUID, ownerId: UUID): String =
        Llsd.toXml(mapOf("folders" to listOf(mapOf(
            "folder_id" to folderId,
            "owner_id" to ownerId,
            "fetch_folders" to true,
            "fetch_items" to true,
            "sort_order" to 1,
        ))))

    /**
     * One folder's contents per reply entry: the entry's
     * `folder_id` (skipped when absent), its `categories`
     * as [InventoryFolder]s (a category with no
     * `category_id` skipped; a missing `parent_id` reads as
     * the entry's own folder; a missing name reads as "";
     * a missing `type_default` reads as -1, a missing
     * `version` as 0) and its `items` as [InventoryItem]s
     * (an item with no `item_id` skipped; a missing
     * `parent_id` reads as the entry's own folder; a missing
     * name or description reads as ""; a missing `type` /
     * `inv_type` reads as -1; a missing or zero `asset_id`
     * reads as null — the trunk's rule), items sorted by
     * name, case-insensitively, the trunk's order.
     *
     * The full item record (M6 step 41 — docs/M6-INVENTORY.md):
     * the reply carries `permissions` / `sale_info` / `flags` /
     * `created_at` alongside the identity fields, and the model
     * holds them all — the UDP UpdateInventoryItem rename writes
     * the whole record back, so a fetch that dropped them would
     * corrupt an item on rename (linkpoint-base's U-22 rule, its
     * `parseFetchedItem` read field-for-field). Shapes are read
     * defensively: flags also arrives as a 4-byte big-endian
     * binary in AIS3-shaped replies, and sale_type as its
     * FOR_SALE_NAMES string there.
     */
    fun parseReply(parsed: Any?): List<FolderContents> {
        val root = parsed.asLlsdMap() ?: return emptyList()
        val folders = root["folders"].asLlsdList() ?: return emptyList()
        val out = ArrayList<FolderContents>()
        for (entry in folders) {
            val fm = entry.asLlsdMap() ?: continue
            val fid = fm["folder_id"] as? UUID ?: continue
            val categories = fm["categories"].asLlsdList().orEmpty().mapNotNull { c ->
                val cm = c.asLlsdMap() ?: return@mapNotNull null
                InventoryFolder(
                    cm["category_id"] as? UUID ?: return@mapNotNull null,
                    (cm["parent_id"] as? UUID) ?: fid,
                    cm["name"]?.toString() ?: "",
                    cm["type_default"].wireIntOrNull() ?: -1,
                    cm["version"].wireIntOrNull() ?: 0,
                )
            }
            val items = fm["items"].asLlsdList().orEmpty().mapNotNull { i ->
                val im = i.asLlsdMap() ?: return@mapNotNull null
                parseFetchedItem(im, fid)
            }.sortedBy { it.name.lowercase() }
            out += FolderContents(fid, categories, items)
        }
        return out
    }

    /**
     * One fetched item map (the descendents shape), with
     * [fallbackParent] when the map carries no parent — the
     * base's `parseFetchedItem`, field-for-field (see the
     * [parseReply] doc): the permissions map, the sale-info
     * map, the flags (a number, or a 4-byte big-endian binary
     * in AIS3-shaped replies) and the creation date, with the
     * same defaults the base uses when a shape is absent.
     */
    fun parseFetchedItem(im: Map<String, Any?>, fallbackParent: UUID): InventoryItem? {
        val perms = im["permissions"].asLlsdMap()
        val sale = im["sale_info"].asLlsdMap()
        return InventoryItem(
            (im["item_id"] as? UUID) ?: return null,
            (im["parent_id"] as? UUID) ?: fallbackParent,
            im["name"]?.toString() ?: "",
            im["type"].wireIntOrNull() ?: -1,
            im["inv_type"].wireIntOrNull() ?: -1,
            im["desc"]?.toString() ?: "",
            (im["asset_id"] as? UUID)?.takeIf { it.mostSignificantBits != 0L || it.leastSignificantBits != 0L },
            creatorId = (perms?.get("creator_id") as? UUID) ?: UUID(0, 0),
            ownerId = (perms?.get("owner_id") as? UUID) ?: UUID(0, 0),
            groupId = (perms?.get("group_id") as? UUID) ?: UUID(0, 0),
            baseMask = perms?.get("base_mask").wireIntOrNull() ?: 0,
            ownerMask = perms?.get("owner_mask").wireIntOrNull() ?: 0,
            groupMask = perms?.get("group_mask").wireIntOrNull() ?: 0,
            everyoneMask = perms?.get("everyone_mask").wireIntOrNull() ?: 0,
            nextOwnerMask = perms?.get("next_owner_mask").wireIntOrNull() ?: 0,
            groupOwned = (perms?.get("is_owner_group") as? Boolean) ?: false,
            flags = when (val f = im["flags"]) {
                is Number -> f.wireIntOrNull() ?: 0
                is ByteArray -> f.fold(0) { acc, b -> (acc shl 8) or (b.toInt() and 0xFF) }
                else -> 0
            },
            saleType = when (val s = sale?.get("sale_type")) {
                is Number -> s.wireIntOrNull() ?: 0
                is String -> SALE_TYPE_NAMES.indexOf(s).takeIf { it >= 0 } ?: 0
                else -> 0
            },
            salePrice = sale?.get("sale_price").wireIntOrNull() ?: 0,
            creationDate = im["created_at"].wireIntOrNull() ?: 0,
        )
    }

    /**
     * Fetch one folder's contents over its capability URL, or
     * null when the reply carries no entry for [folderId].
     * Throws [IOException] on a blank URL or a non-2xx answer
     * — the trunk's messages, so the caller reads the same
     * failure the flat viewer would. Never throws except on
     * cancellation: a malformed reply parses to no entry, and
     * the fetch returns null instead of crashing.
     */
    suspend fun fetch(http: Http, url: String, folderId: UUID, ownerId: UUID): FolderContents? {
        if (url.isBlank()) throw IOException("This region does not offer inventory fetching")
        val r = http.post(
            url,
            requestBody(folderId, ownerId).toByteArray(Charsets.UTF_8),
            "application/llsd+xml",
            mapOf("Accept" to "application/llsd+xml"),
            60_000,
        )
        if (!r.ok) throw IOException("Inventory service answered HTTP ${r.status}")
        return try {
            parseReply(Llsd.parseXml(r.body)).firstOrNull { it.folderId == folderId }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
}

/**
 * One folder's contents as FetchInventoryDescendents2
 * returned them: the subfolders ([InventoryFolder]s) and
 * the items ([InventoryItem]s) that live directly in it.
 * The folder id is the entry's own `folder_id` — the reply
 * echoes one entry per folder asked for.
 */
data class FolderContents(
    val folderId: UUID,
    val folders: List<InventoryFolder> = emptyList(),
    val items: List<InventoryItem> = emptyList(),
) {
    // The folders and items whole (names,
    // descriptions, asset ids) never ride a
    // toString (M6 step 519).
    override fun toString(): String =
        "FolderContents(folderId=$folderId, " +
            "folders=<redacted:${folders.size}>, " +
            "items=<redacted:${items.size}>)"
}
