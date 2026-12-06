package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryFolder
import app.linkpoint.core.model.InventoryState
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
 * Nothing here fetches folder contents: the descendents
 * of a folder arrive over the FetchInventoryDescendents2
 * capability, and that fetch is a later chunk. What this
 * step adds is the skeleton itself, and the one lookup the
 * shell already needed: the calling-card folder.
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
            val root = rootId?.let { runCatching { UUID.fromString(it) }.getOrNull() }
            val folders = LinkedHashMap<UUID, InventoryFolder>()
            for (folder in skeleton) folders.putIfAbsent(folder.id, folder)
            return VrInventory(InventoryState(rootId = root, folders = folders))
        }
    }
}
