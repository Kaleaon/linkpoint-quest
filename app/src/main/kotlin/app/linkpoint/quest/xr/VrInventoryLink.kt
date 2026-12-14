package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryFolder
import app.linkpoint.core.model.InventoryItem
import java.util.UUID

/**
 * M6 parity, step 348 — create inventory links from VR
 * (docs/M6-INVENTORY.md).
 *
 * Pure Kotlin, no Android imports: the link arm for the
 * inventory view, and the destination-folder picker it
 * opens. The survey: `Messages.linkInventoryItem`
 * (Low 429) sat in the vendored trunk never called by
 * this shell, while the base's `ViewerSession.
 * createInventoryLink` sends exactly it over UDP (the
 * `UdpInventoryDataSource.createLink` fallback whenever
 * AIS3 is absent) — so a link could be worn from VR
 * (the COF's links resolve since the outfit steps) but
 * never made there. LINK arms the view; a tap on an
 * item or folder row picks it up ("PICK THE
 * DESTINATION FOLDER", " (LINK?)" on the row) and opens
 * the folder picker — the move picker's shape with a
 * "LINK TO" title; a tap on a folder there sends the
 * link, and the activity closes the picker. LINK again
 * disarms (the pick goes with it), BACK clears the
 * picked mark, and closing the view or a fresh login
 * disarms outright.
 *
 * The link shape is the base's, field-for-field: an
 * item target links with asset type 24
 * ([LINK_ASSET_TYPE]) and the target's own inventory
 * type; a folder target with asset type 25 and
 * inventory type 8 — "the link shape every viewer
 * codebase agrees on" (the base's doc). The name and
 * description are the target's own, so the link reads
 * as what it points at. The model only arms and picks;
 * the send lives on the region connect
 * (`RegionConnect.createInventoryLink`), and the local
 * record takes no echo: the link's new id comes from
 * the grid — the shell never invents one — so after a
 * successful send the activity re-fetches the
 * destination folder and the merge lands the link under
 * its real id, the copy arm's rule.
 *
 * Honesty rules, all harness-checked:
 * - A tap while disarmed is not a link tap at all —
 *   the activity routes it to the wear / open path, so
 *   the LINK button is the only way into the arm.
 * - An item that is already a link (asset type 24 or
 *   25) is refused with the reason: a link to a link
 *   points at a pointer, and the wearer wants the
 *   target, not a chain the grid may or may not
 *   resolve. The root folder is refused the same way;
 *   a protected system folder is NOT — linking to
 *   Trash or Textures is a legitimate favourite, and
 *   nothing about the folder is written.
 * - The picker for an item excludes nothing: a link
 *   beside its target is legitimate, the copy rule.
 *   The picker for a folder excludes the folder itself
 *   and its known descendants — a link inside its own
 *   subtree would cycle browsing — but keeps its
 *   current parent, where a link beside the folder is
 *   the common case. Descendants are known exactly as
 *   far as the shell's folder map reaches, the move
 *   picker's rule; the grid arbitrates the rest.
 * - The pick is by id with its kind, never by name:
 *   two rows sharing a name are distinct links, and a
 *   re-target from an item to a folder (or back) never
 *   links the first one.
 * - Arming, picking and paging are one immutable
 *   value: the loop thread holds it in one var, so one
 *   write swaps the whole arm — no torn reads.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real
 * Quest runs it.
 */

/** The asset type of an inventory link to a folder (the base's `createInventoryLink`). */
const val FOLDER_LINK_ASSET_TYPE: Int = 25

/** The inventory type a folder link carries (the base's `createInventoryLink`). */
const val FOLDER_LINK_INV_TYPE: Int = 8

/** What a tap on an item or folder row means while the link arm is considered. */
sealed interface InventoryLinkTap {
    /** The arm is off — the tap is not a link tap; the activity wears / opens instead. */
    object NotArmed : InventoryLinkTap
    /** First tap on this item or folder — it is now picked; the picker opens. */
    data class Picked(val targetId: UUID) : InventoryLinkTap
    /** The arm is on but this row cannot be linked — the reason goes on the status line. */
    data class Refused(val reason: String) : InventoryLinkTap
}

/** What the pending id names — an item row or a folder row. */
enum class LinkPendingKind {
    ITEM,
    FOLDER,
}

/**
 * The link arm: whether LINK is latched, and which item
 * or folder id — if any — is picked and waiting for its
 * destination folder, with its kind. An immutable
 * value; [EMPTY] is disarmed with nothing picked, the
 * fresh-login state.
 */
data class InventoryLink(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
    val pendingKind: LinkPendingKind = LinkPendingKind.ITEM,
) {
    companion object {
        val EMPTY: InventoryLink = InventoryLink()
    }

    /**
     * The LINK button: latch the arm, or drop it — and
     * the picked mark goes with the arm either way, so a
     * re-arm never carries a stale pick.
     */
    fun toggleArmed(): InventoryLink =
        InventoryLink(armed = !armed, pendingId = null)

    /** Drop the arm outright — closing the view, a fresh login. */
    fun disarm(): InventoryLink = EMPTY

    /** Clear only the picked mark — BACK, or opening a folder. */
    fun clearPending(): InventoryLink =
        copy(pendingId = null, pendingKind = LinkPendingKind.ITEM)

    /**
     * One tap on an item row: disarmed is not a link
     * tap; an item that is already a link is refused
     * with the reason (the arm and any standing pick
     * stay, so the refusal never loses the pick); any
     * other item becomes the picked one — a tap on a
     * different row re-targets the pick instead of
     * linking the first one.
     */
    fun tap(item: InventoryItem): Pair<InventoryLink, InventoryLinkTap> =
        when {
            !armed -> this to InventoryLinkTap.NotArmed
            item.assetType == LINK_ASSET_TYPE ||
                item.assetType == FOLDER_LINK_ASSET_TYPE ->
                this to InventoryLinkTap.Refused("ALREADY A LINK")
            else -> copy(pendingId = item.id, pendingKind = LinkPendingKind.ITEM) to
                InventoryLinkTap.Picked(item.id)
        }

    /**
     * One tap on a folder row: disarmed is not a link
     * tap — the folder opens instead; the inventory
     * root is refused with the reason; any other folder
     * — protected system folders included, linking
     * writes nothing about the folder — becomes the
     * picked one, re-targeting like an item tap.
     */
    fun tapFolder(folder: InventoryFolder, isRoot: Boolean): Pair<InventoryLink, InventoryLinkTap> =
        when {
            !armed -> this to InventoryLinkTap.NotArmed
            isRoot -> this to InventoryLinkTap.Refused("CANNOT LINK ROOT")
            else -> copy(pendingId = folder.id, pendingKind = LinkPendingKind.FOLDER) to
                InventoryLinkTap.Picked(folder.id)
        }
}

/**
 * The link picker's destinations for an item target:
 * every folder the shell knows and the root, sorted
 * like [copyFolders] — the item's own folder included,
 * because a link beside its target is legitimate.
 */
fun linkItemTargets(inventory: VrInventory): List<MoveFolderRow> =
    folderPickerRows(inventory, null)

/**
 * The link picker's destinations for a folder target:
 * every folder the shell knows and the root, minus the
 * folder itself and every known descendant — a link
 * inside its own subtree would cycle browsing — but
 * keeping its current parent, where a link beside the
 * folder is the common case. A descendant is known
 * when its parent chain, walked through the shell's
 * folder map, reaches the target folder; a chain that
 * breaks at an unseen folder proves nothing either
 * way, so that destination stays listed and the grid
 * arbitrates. An unknown folder excludes only itself.
 */
fun linkFolderTargets(inventory: VrInventory, folderId: UUID): List<MoveFolderRow> {
    if (folderId !in inventory.state.folders) {
        return folderPickerRows(inventory, folderId)
    }
    val excluded = HashSet<UUID>()
    excluded += folderId
    inventory.state.folders.values.forEach { candidate ->
        if (inventory.state.isInSubtree(candidate.id, folderId)) {
            excluded += candidate.id
        }
    }
    return folderPickerRows(inventory, excluded)
}

/**
 * The refusal for a folder link that cannot be sent,
 * or null when it can: the root is refused outright,
 * and a destination that is the folder itself or a
 * known descendant is refused with the reason instead
 * of a packet that cycles browsing. Checked again at
 * send time, because a fetch landing while the picker
 * stands can change what is known.
 */
fun validateFolderLink(
    inventory: VrInventory,
    folder: InventoryFolder,
    destinationId: UUID,
): String? = when {
    folder.id == inventory.rootId -> "CANNOT LINK ROOT"
    destinationId == folder.id -> "CANNOT LINK INTO ITSELF"
    inventory.state.isInSubtree(destinationId, folder.id) ->
        "CANNOT LINK INTO ITS OWN FOLDER"
    else -> null
}

/**
 * The refusal for an item link that cannot be sent, or
 * null when it can: an item that is already a link is
 * refused — checked again at send time, because the
 * row the picker stands over can be re-fetched under
 * it.
 */
fun validateItemLink(item: InventoryItem): String? =
    if (item.assetType == LINK_ASSET_TYPE ||
        item.assetType == FOLDER_LINK_ASSET_TYPE
    ) {
        "ALREADY A LINK"
    } else {
        null
    }
