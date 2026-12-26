package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryFolder
import app.linkpoint.core.model.InventoryState
import app.linkpoint.quest.session.FolderContents
import java.util.UUID

/**
 * M6 parity, step 12 — the inventory skeleton:
 * the login reply's inventory root + system folders
 * (docs/M6-INVENTORY.md).
 *
 * Pure Kotlin, no Android imports: the resident's
 * inventory as far as login hands it to us — the root
 * folder id plus the skeleton, the system folders with
 * their `typeDefault` values (`InventoryFolder`, vendored
 * in the trunk's `app/linkpoint/core/model/Models.kt`).
 * Folder contents arrive over the FetchInventoryDescendents2
 * capability ([app.linkpoint.quest.session.InventoryFetch],
 * step 13) and merge in through [withContents] — the
 * trunk's rule, wholesale: a re-fetch replaces the folder's
 * contents, so deleted items disappear, and the folder joins
 * `InventoryState.loaded`. What this step adds is the skeleton
 * itself, and the one lookup the shell already needed: the
 * calling-card folder.
 *
 * The calling-card folder is the flat viewer's chain,
 * never invented: the folder whose `typeDefault == 2`
 * ([CALLING_CARD_FOLDER_TYPE]), falling back to the
 * inventory root, then to the zero UUID. That is the
 * folder the friendship answer files the card in
 * (`FriendSend.callingCardFolder`, step 10) — until this
 * chunk it was always the zero UUID, because the shell
 * had no skeleton to read it from. Now the activity
 * supplies `inventory.callingCardFolderId` on every
 * accept, and the zero UUID only stands when the login
 * reply carried no skeleton and no root at all.
 *
 * The model wraps the trunk's [InventoryState] — the
 * flat viewer's own inventory state, folders keyed by id
 * — and adds only the shell's resolution on top of it:
 * the skeleton is the trunk's shape, the calling-card
 * chain is the shell's need. A duplicate folder id keeps
 * the first entry in skeleton order, and a folder type
 * claimed twice resolves to the first folder in skeleton
 * order carrying it — the grid sends each system folder
 * once, so either rule only bites on a malformed reply,
 * and first-in-order is the deterministic answer then.
 *
 * Honesty rules, all harness-checked:
 * - The root id is a string in the reply and a UUID here:
 *   an unparseable root reads as no root, never as a
 *   guessed folder — the chain falls through to the zero
 *   UUID, and the answer still sends.
 * - A skeleton with no type-2 folder falls back to the
 *   root; a reply with neither falls back to the zero
 *   UUID. The fallback is the flat viewer's chain, in
 *   order — never a folder the grid did not send.
 * - `hasSkeleton` is false on the empty model: no root
 *   and no folders means login carried no inventory at
 *   all, and the shell says so instead of pretending
 *   the zero UUID is a folder.
 * - The inventory is per-account, not per-region: a
 *   fresh login replaces it, and it stands across Exit
 *   VR like the logs stand until the next login — the
 *   skeleton belongs to the account, not the region.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The inventory folder type for calling cards (`FT_CALLINGCARD`). */
const val CALLING_CARD_FOLDER_TYPE: Int = 2

/**
 * The resident's inventory skeleton: the root folder id
 * plus the system folders login sent, wrapped around the
 * trunk's [InventoryState]. Immutable value — the activity
 * holds it in one @Volatile var, so one volatile write
 * swaps the whole skeleton.
 */
data class VrInventory(
    val state: InventoryState = InventoryState(),
) {
    // The trunk inventory (folder / item
    // names and descriptions) never rides
    // a toString (M6 step 511).
    override fun toString(): String =
        "VrInventory(state=<redacted:${state.folders.size}>)"

    /** The inventory root folder id, or null when the reply carried none (or none parseable). */
    val rootId: UUID? get() = state.rootId

    /** The skeleton folders, keyed by folder id in skeleton order. */
    val folders: Map<UUID, InventoryFolder> get() = state.folders

    /** True when the login reply carried an inventory root or any skeleton folder. */
    val hasSkeleton: Boolean get() = state.rootId != null || state.folders.isNotEmpty()

    /**
     * The first folder in skeleton order carrying
     * [typeDefault], or null when no skeleton folder does.
     */
    fun folderByType(typeDefault: Int): UUID? =
        state.folders.values.firstOrNull { it.typeDefault == typeDefault }?.id

    /**
     * Merge one folder's fetched contents (M6, step 13 —
     * docs/M6-INVENTORY.md): the subfolders join the skeleton
     * keyed by id, the items replace the folder's contents
     * wholesale — the trunk's rule, so a re-fetch drops
     * items the grid no longer lists — and the folder joins
     * `InventoryState.loaded`. The skeleton folders stand:
     * a fetched category with an id login already sent
     * overwrites that folder's entry with the fetched one
     * (same id, same folder — the grid sends each folder once).
     */
    fun withContents(contents: FolderContents): VrInventory =
        VrInventory(
            state.copy(
                folders = state.folders + contents.folders.associateBy { it.id },
                items = state.items + (contents.folderId to contents.items),
                loaded = state.loaded + contents.folderId,
            ),
        )

    /**
     * Drop one item from the local record (M6, step 38 —
     * docs/M6-INVENTORY.md): the folder holding it lists
     * one item fewer; every other folder stands, and an
     * unknown id changes nothing. The folder stays in
     * `loaded` — it was fetched, and an empty list is a
     * fetched answer, not an unfetched one. A re-fetch
     * would drop it anyway (the trunk's wholesale rule),
     * so this is only the immediate echo of a delete send
     * that already returned true.
     */
    fun withoutItem(itemId: UUID): VrInventory {
        val holder = state.items.entries.firstOrNull { (_, items) ->
            items.any { it.id == itemId }
        } ?: return this
        return VrInventory(
            state.copy(
                items = state.items + (holder.key to holder.value.filter { it.id != itemId }),
            ),
        )
    }

    /**
     * Drop one folder and its known subtree from the local
     * record (M6, step 347 — docs/M6-INVENTORY.md): the
     * folder, every known descendant folder, the fetched
     * items filed under any of them, and their `loaded`
     * marks all go, so no orphan row or stale contents list
     * stands for a folder the grid no longer holds. Known
     * is exactly as far as the shell's folder map reaches
     * (the skeleton plus every fetched folder): a descendant
     * the shell has never seen has no local record to drop,
     * and a re-fetch of the parent would not list the folder
     * anyway (the trunk's wholesale rule), so this is only
     * the immediate echo of a delete send that already
     * returned true. An unknown folder, the root, or a
     * protected system folder changes nothing — the local
     * record never drops what the grid protects, even if a
     * caller skipped validation. What the grid does with
     * the contents is the grid's word, not claimed here:
     * this drop mirrors the folder's going, nothing more.
     */
    fun withoutFolder(folderId: UUID): VrInventory {
        val folder = state.folders[folderId] ?: return this
        if (folderId == state.rootId || folder.isProtectedDefault) return this
        val subtree = state.subtreeFolderIds(folderId)
        return VrInventory(
            state.copy(
                folders = state.folders - subtree,
                items = state.items
                    .filterKeys { it !in subtree }
                    .mapValues { (_, items) -> items.filter { it.parentId !in subtree } },
                loaded = state.loaded - subtree,
            ),
        )
    }

    /**
     * Move one item's local record to another folder (M6,
     * step 40 — docs/M6-INVENTORY.md): the folder holding
     * it lists one item fewer and the destination lists one
     * more, sorted by name like the fetch sorts them — but
     * only when the destination's contents were already
     * fetched: an unfetched destination gains nothing here,
     * so its list never reads as a partial one — the item
     * shows there when the folder is fetched, which replaces
     * the contents wholesale anyway. An unknown item, an
     * unknown destination, or a move into the folder it
     * already sits in changes nothing. The folders stay in
     * `loaded` as they were. This is only the immediate echo
     * of a move send that already returned true.
     */
    fun withMoved(itemId: UUID, folderId: UUID): VrInventory {
        val holder = state.items.entries.firstOrNull { (_, items) ->
            items.any { it.id == itemId }
        } ?: return this
        if (holder.key == folderId) return this
        val item = holder.value.first { it.id == itemId }
        val dest = state.items[folderId] ?: return VrInventory(
            state.copy(
                items = state.items + (holder.key to holder.value.filter { it.id != itemId }),
            ),
        )
        return VrInventory(
            state.copy(
                items = state.items +
                    (holder.key to holder.value.filter { it.id != itemId }) +
                    (folderId to (dest + item).sortedBy { it.name.lowercase() }),
            ),
        )
    }

    /**
     * Rename one item's local record (M6, step 41 —
     * docs/M6-INVENTORY.md): the folder holding it keeps
     * the item under its new name, sorted by name like the
     * fetch sorts them — a rename can move the row — and
     * every other folder stands. An unknown id changes
     * nothing. The folder stays in `loaded` — it was
     * fetched, and the rename is only the immediate echo of
     * a rename send that already returned true.
     */
    fun withRenamed(itemId: UUID, newName: String): VrInventory {
        val holder = state.items.entries.firstOrNull { (_, items) ->
            items.any { it.id == itemId }
        } ?: return this
        val item = holder.value.first { it.id == itemId }
        val renamed = item.copy(name = newName)
        return VrInventory(
            state.copy(
                items = state.items + (holder.key to holder.value
                    .map { if (it.id == itemId) renamed else it }
                    .sortedBy { it.name.lowercase() }),
            ),
        )
    }

    /**
     * Rename one folder's local record (M6, step 43 —
     * docs/M6-INVENTORY.md): the folder keeps its parent,
     * type and version under its new name, and it lists
     * under its parent in name order like the fetch sorts
     * them — a rename can move the row. An unknown id
     * changes nothing. This is only the immediate echo of
     * a rename send that already returned true.
     */
    fun withRenamedFolder(folderId: UUID, newName: String): VrInventory {
        val folder = state.folders[folderId] ?: return this
        return VrInventory(
            state.copy(
                folders = state.folders + (folderId to folder.copy(name = newName)),
            ),
        )
    }

    /**
     * Move one folder's local record under a new parent
     * (M6, step 346 — docs/M6-INVENTORY.md): the folder
     * keeps its name, type and version, and it lists
     * under its new parent in name order like the fetch
     * sorts them. An unknown folder, a move under itself
     * or a known descendant, or a move to the parent it
     * already has changes nothing — the local record
     * never cycles, even if a caller skipped validation.
     * The folder's own contents and `loaded` stand: the
     * subtree rides with it. This is only the immediate
     * echo of a move send that already returned true.
     */
    fun withMovedFolder(folderId: UUID, newParentId: UUID): VrInventory {
        val folder = state.folders[folderId] ?: return this
        if (newParentId == folder.parentId) return this
        if (state.isInSubtree(newParentId, folderId)) return this
        return VrInventory(
            state.copy(
                folders = state.folders + (folderId to folder.copy(parentId = newParentId)),
            ),
        )
    }

    /**
     * Add one folder to the local record (M6, step 42 —
     * docs/M6-INVENTORY.md): the folder joins the skeleton
     * keyed by id, so it lists under its parent in name
     * order the moment it is added — a duplicate id keeps
     * the first entry, like [fromLogin], so a re-created
     * folder never overwrites the one the grid already sent.
     * The folder does NOT join `loaded` — its contents were
     * never fetched, so opening it fetches them on demand
     * like any other folder. An unknown parent changes
     * nothing about the folders already listed: the folder
     * is stored under its parent id and appears when that
     * parent opens. This is only the immediate echo of a
     * create send that already returned true.
     */
    fun withFolder(folder: InventoryFolder): VrInventory {
        if (folder.id in state.folders) return this
        return VrInventory(
            state.copy(folders = state.folders + (folder.id to folder)),
        )
    }

    /**
     * The folder a friendship accept files the calling card
     * in — the flat viewer's chain: the folder with
     * `typeDefault == 2`, then the inventory root, then the
     * zero UUID. The zero UUID is the honest "no folder"
     * answer, never a folder the grid did not send.
     */
    val callingCardFolderId: UUID
        get() = folderByType(CALLING_CARD_FOLDER_TYPE) ?: state.rootId ?: UUID(0, 0)

    companion object {
        val EMPTY = VrInventory()

        /**
         * One inventory skeleton from a login reply: the
         * root id as the reply sent it (a string — an
         * unparseable root reads as no root) plus the
         * skeleton folders. A duplicate folder id keeps the
         * first entry in skeleton order.
         */
        fun fromLogin(rootId: String?, skeleton: List<InventoryFolder>): VrInventory {
            val root = rootId?.let { parseLoginUuidOrNull(it) }
            val folders = LinkedHashMap<UUID, InventoryFolder>()
            for (folder in skeleton) folders.putIfAbsent(folder.id, folder)
            return VrInventory(InventoryState(rootId = root, folders = folders))
        }
    }
}

/**
 * The status line when a folder fetch ages out (M6
 * step 848 — docs/M6-INVENTORY-FOLDER-TIMEOUT.md):
 * the inventory view's folder fetch and the three
 * folder pickers' (notice attach, first-life
 * picture, profile picture) had no clock of their
 * own — the HTTP post underneath gives up at 60 s,
 * but until it does the rows read LOADING... with
 * no word why, and a reply landing after a fresh
 * login would merge the old account's folder into
 * the new one's inventory. The ask narrates
 * nothing on the status line (LOADING... is
 * derived in the pixels provider from the loading
 * flag, never stored), so a blank line, or a
 * stored loading narration, is this ask's own and
 * names the miss ([RECORD_STATUS_NO_ANSWER], an
 * error) past the record window
 * ([recordRequestExpired], backwards clock
 * included). Anything else stands: a give/copy/
 * rename confirmation over a refetch, or a picker
 * instruction, is never wiped by the timeout (step
 * 845's rule), and a request still inside its
 * window keeps its line. The activity drops the
 * late HTTP reply by generation, so it can neither
 * clear a retry's loading flag nor merge into a
 * later login.
 */
fun inventoryFolderStatusAfterTimeout(
    currentText: String,
    currentError: Boolean,
    requestedAtMs: Long,
    nowMs: Long,
): Pair<String, Boolean> =
    if (recordRequestExpired(requestedAtMs, nowMs) &&
        (currentText.isBlank() ||
            currentText == RECORD_STATUS_LOADING ||
            currentText == RECORD_STATUS_REFRESHING)
    ) {
        RECORD_STATUS_NO_ANSWER to true
    } else {
        currentText to currentError
    }

/**
 * Whether a silent login inventory fetch may still
 * land (M6 step 849 —
 * docs/M6-SILENT-INVENTORY-FETCH.md): the root
 * contents fetch and the Current Outfit Folder
 * fetch run once per login with no loading flag
 * and, before this step, no name for which login
 * they belonged to — each waits up to 15 s for the
 * caps map and then on an HTTP post that gives up
 * at 60 s, so a reply could land after a fresh
 * login replaced the inventory and outfit
 * wholesale and merge the old account's root into
 * the new one's, or stand the old account's worn
 * set as the new one's. The fetch stands only
 * while its captured login generation is still
 * the current one AND the folder it asked for is
 * still the folder the current skeleton names for
 * that role (the root id, or the type-46 COF) —
 * a null captured folder never stands, so a fetch
 * that somehow launched without one drops rather
 * than merging by generation alone.
 */
fun silentInventoryFetchStands(
    capturedGeneration: Int,
    currentGeneration: Int,
    capturedFolderId: UUID?,
    currentFolderId: UUID?,
): Boolean =
    capturedGeneration == currentGeneration &&
        capturedFolderId != null &&
        capturedFolderId == currentFolderId
