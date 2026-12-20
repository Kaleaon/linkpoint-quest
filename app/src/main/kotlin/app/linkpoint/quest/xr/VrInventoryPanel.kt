package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryFolder
import app.linkpoint.core.model.InventoryItem
import app.linkpoint.core.model.PendingOffer
import java.util.UUID
import kotlin.math.max

/**
 * M6 parity, step 14 — the inventory view in VR
 * (docs/M6-INVENTORY.md, step 14).
 *
 * Pure Kotlin, no Android imports: the skeleton step 12
 * built ([VrInventory]) and the contents step 13 fetched
 * ([InventoryFetch] + [VrInventory.withContents]) become
 * something the wearer can browse while in-world. The chat
 * view (step 2) gains an INVENTORY button that opens the
 * root folder; a row opens that subfolder — its contents
 * fetched on demand through the region connect's
 * [RegionConnect.fetchInventoryFolder] when they are not
 * loaded yet — and BACK walks back up: to the parent folder
 * from a subfolder, to the chat view from the root. The panel
 * is the same quad swapchain, the same panel geometry, the
 * same laser + trigger-click pointer as the form, the
 * keyboard, the capture view, the chat view, the IM view, the
 * group view, the offer view and the friend view — no native
 * change rides this step.
 *
 * The list view reuses the IM thread list's layout
 * ([ImPanelLayout]: the rows at y 48..300, BACK at y
 * 392..436) and its row shape — one list shape, drawn four
 * times now, so the views can never drift. Folders list
 * first (sorted by name — [InventoryState.children]), then
 * items (sorted by name — the fetch sorts them); a folder row
 * reads "NAME /" and an item row "NAME (TYPE)" (the trunk's
 * asset-type label, [PendingOffer.assetTypeLabelFor]).
 *
 * Honesty rules: a folder row is bright — tapping it opens
 * the folder — and an item row is dim, because an item is
 * not a folder; a tap on an attachable object opens the
 * point picker (M6 step 17 — the wearer picks the point,
 * DEFAULT is the item's default point), and a tap on one
 * this login already rezzed detaches it — while a tap on
 * clothing / a body part toggles it in the wearables flow
 * (M6 step 16) and a tap on anything else unwearable says
 * so, instead of pretending to wear it. A worn item's row
 * reads " (WORN)" after its name. A folder whose contents have not loaded yet still
 * lists the subfolders the skeleton already knows, with
 * "LOADING..." on the status line until the fetch lands —
 * the pixels provider reads the live inventory each frame,
 * so the items appear the frame the merge lands. A folder
 * with no inventory at all reads "NO INVENTORY", never a
 * pretend root; an empty folder reads "EMPTY FOLDER". The
 * inventory is per-account, so the view stands across region
 * crossings and a fresh login replaces it with the new
 * account's (the view closes with the panel, like the other
 * sub-views).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many entries the list shows — the newest ones, folders first. */
const val INVENTORY_PANEL_VISIBLE_ENTRIES: Int = 9

/**
 * One row of the inventory list — a subfolder, or an item.
 * Folders open when tapped; items wear on tap (M6 step 15 +
 * step 17): an attachable object opens the point picker,
 * one this login already rezzed detaches, and anything else
 * unwearable says so on the status line — so the rasterizer
 * draws them dim and the activity never pretends a tap wore
 * one.
 */
sealed interface InventoryEntry {
    /** A subfolder — tapping it opens the folder. */
    data class Folder(val folder: InventoryFolder) : InventoryEntry {
        // The folder name never rides a
        // toString (M6 step 511).
        override fun toString(): String =
            "Folder(folderId=${folder.id}, folder=<redacted>)"
    }
    /** An item — tap opens the point picker (attachments), detaches it (worn this login), or plays / stops it (an animation, M6 step 33). */
    data class Item(val item: InventoryItem) : InventoryEntry {
        // The item name / description never
        // rides a toString (M6 step 511).
        override fun toString(): String =
            "Item(itemId=${item.id}, item=<redacted>)"
    }

    /**
     * The row's text: a folder reads "NAME /" (the slash
     * marks it as openable) and an item "NAME (TYPE)" (the
     * trunk's asset-type label). A blank name reads as the
     * fallback — "Folder" for a folder, the type label for
     * an item — never as a blank row.
     */
    fun describe(): String = when (this) {
        is Folder -> "${folder.name.ifBlank { "Folder" }} /"
        is Item -> {
            val type = PendingOffer.assetTypeLabelFor(item.assetType)
            if (item.name.isBlank()) type else "${item.name} ($type)"
        }
    }
}

/**
 * The entries of one folder, in list order: the subfolders
 * first, sorted by name ([InventoryState.children] sorts),
 * then the items, sorted by name (the fetch sorts them).
 * An unloaded folder lists the subfolders the skeleton
 * already knows and no items — the fetch fills the items in
 * when it lands. An unknown folder lists nothing.
 */
fun VrInventory.listedEntries(folderId: UUID): List<InventoryEntry> {
    val folders = state.children(folderId).map { InventoryEntry.Folder(it) }
    val items = (state.items[folderId] ?: emptyList()).map { InventoryEntry.Item(it) }
    return folders + items
}

/**
 * The title for one folder: the folder's own name, or
 * "INVENTORY" for the root (the root folder itself is never
 * in the skeleton — only its id is) and for an unknown
 * folder, never a guessed name. A blank folder name reads as
 * "Folder".
 */
fun VrInventory.folderTitle(folderId: UUID?): String {
    if (folderId == null) return "INVENTORY"
    if (folderId == rootId) return "INVENTORY"
    return folders[folderId]?.name?.ifBlank { "Folder" } ?: "INVENTORY"
}

/**
 * The longest inventory-filter query the keyboard takes
 * (step 206 — docs/M6-INVENTORY-FILTER.md): the longest
 * entry name, the contents filter's cap — a query longer
 * than any name or type label could never match, so the
 * draft is trimmed to it as it is typed.
 */
const val INVENTORY_FILTER_MAX_LENGTH: Int = 63

/**
 * One folder's entries narrowed to [query] (step 206):
 * a folder can hold far more than nine rows a page, and
 * paging was the only way to find an entry in it. A
 * blank query is the identity — the whole folder, the
 * subfolders-first-then-items order untouched.
 * Otherwise the query is trimmed and matched
 * case-insensitively as a substring of the entry's name
 * OR its type label: an item matches its asset-type
 * label ("script" finds every Script whatever it is
 * called) and a folder matches "Folder" — the trunk's
 * asset-type-8 label, the same word its blank name
 * falls back to — so "folder" finds every subfolder.
 * Order preserved. Purely local: no wire, no re-fetch
 * — the filter narrows the folder already loaded, and
 * a fetch landing under a standing query is narrowed
 * the same way.
 */
fun inventoryFilter(entries: List<InventoryEntry>, query: String): List<InventoryEntry> {
    val needle = query.trim()
    if (needle.isEmpty()) return entries
    return entries.filter { entry ->
        when (entry) {
            is InventoryEntry.Folder ->
                entry.folder.name.contains(needle, ignoreCase = true) ||
                    PendingOffer.assetTypeLabelFor(8).contains(needle, ignoreCase = true)
            is InventoryEntry.Item ->
                entry.item.name.contains(needle, ignoreCase = true) ||
                    PendingOffer.assetTypeLabelFor(entry.item.assetType)
                        .contains(needle, ignoreCase = true)
        }
    }
}

/** What a tap on the FILTER button means (step 206). */
sealed interface InventoryFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : InventoryFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : InventoryFilterTap
}

/**
 * One FILTER tap, gated (step 206): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole folder
 * returns — the arms' toggle, so clearing never means
 * backspacing a query away. DONE on the keyboard with
 * a blank draft clears the same way
 * ([inventoryFilterApply]).
 */
fun inventoryFilterTap(query: String): InventoryFilterTap =
    if (query.isBlank()) InventoryFilterTap.OpenKeyboard else InventoryFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 206): the
 * draft trimmed, capped at [INVENTORY_FILTER_MAX_LENGTH]
 * — a blank draft applies blank, which is the clear.
 * The applied query is what the panel carries and the
 * status names, never the raw draft's padding.
 */
fun inventoryFilterApply(draft: String): String =
    draft.trim().take(INVENTORY_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 206) —
 * the query and the match count against the whole
 * folder, so a narrowed list never reads as the
 * folder's whole contents; a blank query (the clear)
 * reads empty, the arms' disarm shape. The title
 * carries the standing count pair while the query
 * stands.
 */
fun inventoryFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a (filtered) folder runs to (step
 * 206) — nine rows a page, at least one page even
 * when the folder is empty, the contents list's shape.
 * The folder pages now, filtered or not: until this
 * step only the first nine entries showed at all.
 */
fun inventoryPageCount(entries: List<InventoryEntry>): Int {
    val count = (entries.size + INVENTORY_PANEL_VISIBLE_ENTRIES - 1) / INVENTORY_PANEL_VISIBLE_ENTRIES
    return maxOf(count, 1)
}

/**
 * The entries on one page (step 206) — the page
 * clamped into range, so a stale page (a fetch that
 * shrank the folder, a filter that narrowed it) never
 * reads past the end. The order is [listedEntries]'
 * own: subfolders first, then items.
 */
fun inventoryPageRows(entries: List<InventoryEntry>, page: Int): List<InventoryEntry> {
    val count = inventoryPageCount(entries)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * INVENTORY_PANEL_VISIBLE_ENTRIES
    val to = minOf(from + INVENTORY_PANEL_VISIBLE_ENTRIES, entries.size)
    if (from >= entries.size) return emptyList()
    return entries.subList(from, to)
}

/** One page back (step 206) — a no-op on the first page. */
fun inventoryPageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/** One page forward (step 206) — a no-op on the last page. */
fun inventoryPageDown(page: Int, entryCount: Int): Int {
    val count = maxOf(
        1,
        (entryCount + INVENTORY_PANEL_VISIBLE_ENTRIES - 1) / INVENTORY_PANEL_VISIBLE_ENTRIES,
    )
    return (page + 1).coerceAtMost(count - 1)
}

/**
 * The inventory title (step 206): the folder's name,
 * with the count and the page when there is more than
 * one, so a long folder never reads as one page.
 * Filtered, the count is matches against the whole
 * folder — "OBJECTS (3/40)" — even at zero matches,
 * so the title never lets a narrowed list read as the
 * folder's whole contents.
 */
fun inventoryTitle(
    folderTitle: String,
    listedCount: Int,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    totalCount: Int = listedCount,
): String {
    val count = when {
        filterQuery.isNotBlank() -> " ($listedCount/$totalCount)"
        listedCount > 0 -> " ($listedCount)"
        else -> ""
    }
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "$folderTitle$count$paging"
}

/**
 * One snapshot of the inventory view, as the panel draws it.
 * [folderTitle] is the open folder's title
 * ([VrInventory.folderTitle]); [entries] is the visible slice
 * of the folder ([VrInventory.listedEntries], folders first,
 * then items); [loading] says a fetch for this folder is in
 * flight (the rows may still be filling in); [hasInventory]
 * says login carried an inventory at all — without one the
 * view reads "NO INVENTORY" instead of a pretend root.
 * [hover] is the loop thread's live hover. [status] is the
 * one-line confirmation / refusal shown at the bottom.
 * [wornItemIds] is the ids this login rezzed ([VrWear]) —
 * their rows read " (WORN)" after the name, so the wearer
 * sees what is on; an attachment worn before this login
 * is not in the set (the grid never sends the item id back).
 */
data class InventoryPanelState(
    val folderTitle: String = "INVENTORY",
    val entries: List<InventoryEntry> = emptyList(),
    val loading: Boolean = false,
    val hasInventory: Boolean = false,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    val wornItemIds: Set<UUID> = emptySet(),
    /**
     * The animation asset ids the simulator's AvatarAnimation
     * echo (M6 step 32) currently reports active for our own
     * avatar (M6, step 33 — docs/M6-ANIMATIONS.md): an
     * animation item's row reads " (PLAYING)" while its asset
     * id stands here. The set is the grid's word, never the
     * tap's — a row only marks once the echo confirms the
     * animation is playing.
     */
    val playingAnimationIds: Set<UUID> = emptySet(),
    /**
     * The gesture item ids this login activated (M6, step
     * 34 — docs/M6-GESTURES.md): a gesture item's row reads
     * " (ACTIVE)" while its item id stands here. The set is
     * this login's own record, never the grid's word — the
     * grid sends no gesture-active echo, so a row only marks
     * once the activate send succeeded, and a refused send
     * never marks it.
     */
    val activeGestureItemIds: Set<UUID> = emptySet(),
    /**
     * The muted objects this login (M6, step 37 —
     * docs/M6-MUTE-LIST.md): the MUTED button's count badge
     * ("MUTED (3)", capped at 99+). The button draws even
     * at zero — the wearer opens the list to check it is
     * empty, not only to unmute.
     */
    val mutedCount: Int = 0,
    /**
     * The delete arm (M6, step 38 —
     * docs/M6-INVENTORY.md): [deleteArmed] says DELETE is
     * latched, and [pendingDeleteId] is the item or folder
     * id waiting for its confirming second tap, if any
     * (M6, step 347 — the arm covers folder rows too). The
     * pending row reads " (DELETE?)" after its name, so the
     * confirm the wearer is about to give is visible on the
     * row itself, not only on the status line.
     */
    val deleteArmed: Boolean = false,
    val pendingDeleteId: UUID? = null,
    /**
     * The move arm (M6, step 40 —
     * docs/M6-INVENTORY.md): [moveArmed] says MOVE is
     * latched, and [pendingMoveId] is the item or folder
     * id picked for its destination folder, if any (M6,
     * step 346 — the arm covers folder rows too). The
     * picked row reads " (MOVE?)" after its name, so the
     * pick the wearer is about to complete is visible on
     * the row itself, not only on the status line.
     */
    val moveArmed: Boolean = false,
    val pendingMoveId: UUID? = null,
    /**
     * The rename arm (M6, step 41 —
     * docs/M6-INVENTORY.md): [renameArmed] says RENAME is
     * latched, and [pendingRenameId] is the item or folder
     * id waiting for its new name, if any (M6, step 43 —
     * the arm covers folder rows too). The pending row reads
     * " (RENAME?)" after its name, so the rename the wearer
     * is about to apply is visible on the row itself, not
     * only on the status line.
     */
    val renameArmed: Boolean = false,
    val pendingRenameId: UUID? = null,
    /**
     * The copy arm (M6, step 44 —
     * docs/M6-INVENTORY.md): [copyArmed] says COPY is
     * latched, and [pendingCopyId] is the item id picked
     * for its destination folder, if any. The picked row
     * reads " (COPY?)" after its name, so the pick the
     * wearer is about to complete is visible on the row
     * itself, not only on the status line.
     */
    val copyArmed: Boolean = false,
    val pendingCopyId: UUID? = null,
    /**
     * The give arm (M6, step 45 —
     * docs/M6-INVENTORY.md): [giveArmed] says GIVE is
     * latched, and [pendingGiveId] is the item id picked
     * for its recipient, if any. The picked row reads
     * " (GIVE?)" after its name, so the pick the wearer
     * is about to complete is visible on the row itself,
     * not only on the status line.
     */
    val giveArmed: Boolean = false,
    val pendingGiveId: UUID? = null,
    /**
     * The link arm (M6, step 348 —
     * docs/M6-INVENTORY.md): [linkArmed] says LINK is
     * latched, and [pendingLinkId] is the item or folder
     * id picked for its destination folder, if any. The
     * picked row reads " (LINK?)" after its name, so the
     * pick the wearer is about to complete is visible on
     * the row itself, not only on the status line.
     */
    val linkArmed: Boolean = false,
    val pendingLinkId: UUID? = null,
    /**
     * The new-folder arm (M6, step 42 —
     * docs/M6-INVENTORY.md): [newFolderArmed] says NEW
     * FOLDER is latched — the keyboard has been opened for
     * the name, or a draft stands waiting to be applied.
     * The button draws lit while armed, so the wearer sees
     * the arm is live before tapping it to apply.
     */
    val newFolderArmed: Boolean = false,
    /**
     * The empty-trash slot (M6, step 365 —
     * docs/M6-INVENTORY.md): [showEmptyTrash] says
     * the open folder is the trash itself, so the
     * NEW FOLDER slot reads EMPTY TRASH instead —
     * creating a folder inside the trash is not a
     * thing the wearer needs, emptying it is.
     * [emptyTrashArmed] says the first tap armed
     * the purge; the button draws lit while armed,
     * so the wearer sees the confirm is live
     * before the second tap sends it.
     */
    val showEmptyTrash: Boolean = false,
    val emptyTrashArmed: Boolean = false,
    /**
     * The inventory filter query standing (M6 step 206 —
     * docs/M6-INVENTORY-FILTER.md): blank is no filter —
     * the whole folder, FILTER unlit. Non-blank,
     * [entries] / [listedCount] are the matches, the
     * FILTER button draws lit, the title carries matches
     * against [totalCount], and an empty match reads "NO
     * MATCHES", never "EMPTY FOLDER" — the folder is not
     * empty, the query just found nothing.
     */
    val filterQuery: String = "",
    /** The matches' count (step 206) — [entries] is one page of them; the whole folder's count unfiltered. */
    val listedCount: Int = entries.size,
    /** The folder's whole entry count (step 206) — equal to [listedCount] unfiltered. */
    val totalCount: Int = listedCount,
    /** The page shown (step 206) — the folder pages nine rows at a time, filtered or not. */
    val page: Int = 0,
    /** How many pages the (filtered) list runs to (step 206) — at least one. */
    val pageCount: Int = 1,
) {
    // The folder title, entries, status
    // and typed filter query never ride a
    // toString (M6 step 511).
    override fun toString(): String =
        "InventoryPanelState(folderTitle=<redacted>, " +
            "entries=<redacted:${entries.size}>, " +
            "loading=$loading, " +
            "hasInventory=$hasInventory, hover=$hover, " +
            "status=<redacted>, statusError=$statusError, " +
            "wornItemIds=$wornItemIds, " +
            "playingAnimationIds=$playingAnimationIds, " +
            "activeGestureItemIds=$activeGestureItemIds, " +
            "mutedCount=$mutedCount, " +
            "deleteArmed=$deleteArmed, " +
            "pendingDeleteId=$pendingDeleteId, " +
            "moveArmed=$moveArmed, " +
            "pendingMoveId=$pendingMoveId, " +
            "renameArmed=$renameArmed, " +
            "pendingRenameId=$pendingRenameId, " +
            "copyArmed=$copyArmed, " +
            "pendingCopyId=$pendingCopyId, " +
            "giveArmed=$giveArmed, " +
            "pendingGiveId=$pendingGiveId, " +
            "linkArmed=$linkArmed, " +
            "pendingLinkId=$pendingLinkId, " +
            "newFolderArmed=$newFolderArmed, " +
            "showEmptyTrash=$showEmptyTrash, " +
            "emptyTrashArmed=$emptyTrashArmed, " +
            "filterQuery=<redacted>, " +
            "listedCount=$listedCount, " +
            "totalCount=$totalCount, page=$page, " +
            "pageCount=$pageCount)"
}

/** One hit of the inventory list — an entry row (by visible index), the MUTED button, the DELETE button, the MOVE button, the COPY button, the GIVE button, the RENAME button, the NEW FOLDER button, or BACK. */
sealed interface InventoryPanelHit {
    /** A tap on the [index]-th visible entry row — opens that folder, or wears / detaches that item. */
    data class EntryRow(val index: Int) : InventoryPanelHit
    /**
     * The MUTED button (M6 step 37, docs/M6-MUTE-LIST.md) —
     * opens the mute-list view (the muted objects, with
     * unmute), a sub-view of the inventory view; BACK from
     * the list returns here.
     */
    object Muted : InventoryPanelHit
    /**
     * The DELETE button (M6 step 38, docs/M6-INVENTORY.md)
     * — latches the delete arm; a tap on an item row then
     * marks it pending, and a second tap on the same row
     * deletes it. The button draws even when nothing is
     * armed — the wearer arms it to delete, not only to
     * check the arm.
     */
    object Delete : InventoryPanelHit
    /**
     * The MOVE button (M6 step 40, docs/M6-INVENTORY.md)
     * — latches the move arm; a tap on an item row then
     * picks it up, and the folder picker opens for its
     * destination. The button draws even when nothing is
     * armed — the wearer arms it to move, not only to
     * check the arm.
     */
    object Move : InventoryPanelHit
    /**
     * The COPY button (M6 step 44, docs/M6-INVENTORY.md)
     * — latches the copy arm; a tap on an item row then
     * picks it up, and the folder picker opens for its
     * destination. The button draws even when nothing is
     * armed — the wearer arms it to copy, not only to
     * check the arm.
     */
    object Copy : InventoryPanelHit
    /**
     * The GIVE button (M6 step 45, docs/M6-INVENTORY.md)
     * — latches the give arm; a tap on an item row then
     * picks it up, and the recipient picker opens for the
     * resident who gets it. The button draws even when
     * nothing is armed — the wearer arms it to give, not
     * only to check the arm.
     */
    object Give : InventoryPanelHit
    /**
     * The LINK button (M6 step 348, docs/M6-INVENTORY.md)
     * — latches the link arm; a tap on an item or folder
     * row then picks it up, and the folder picker opens
     * for the link's destination. The button draws even
     * when nothing is armed — the wearer arms it to link,
     * not only to check the arm.
     */
    object Link : InventoryPanelHit
    /**
     * The RENAME button (M6 step 41, docs/M6-INVENTORY.md)
     * — latches the rename arm, or applies the standing
     * draft when one is pending; a tap on an item row then
     * opens the VR keyboard prefilled with that item's
     * name. The button draws even when nothing is armed —
     * the wearer arms it to rename, not only to check the
     * arm.
     */
    object Rename : InventoryPanelHit
    /**
     * The NEW FOLDER button (M6 step 42, docs/M6-INVENTORY.md)
     * — opens the VR keyboard for the new folder's name, or
     * applies the standing draft when one is pending. The
     * button draws even when nothing is armed — the wearer
     * arms it to create, not only to check the arm.
     */
    object NewFolder : InventoryPanelHit
    /**
     * The EMPTY TRASH button (M6 step 365,
     * docs/M6-INVENTORY.md) — the NEW FOLDER slot
     * while the open folder is the trash itself:
     * first tap arms the purge, second sends it.
     * Outside the trash the same slot is
     * [NewFolder], never both.
     */
    object EmptyTrash : InventoryPanelHit
    /** BACK — to the parent folder, or to the chat view from the root. */
    object Back : InventoryPanelHit
    /** FILTER — opens the keyboard for a name/type query, or clears the standing one (step 206). */
    object Filter : InventoryPanelHit
    /** PREV — one page back through the (filtered) entries (step 206). */
    object Prev : InventoryPanelHit
    /** NEXT — one page forward through the (filtered) entries (step 206). */
    object Next : InventoryPanelHit
}

/**
 * The inventory list's hit test — the IM thread list's
 * layout ([ImPanelLayout]), shared by design: the same
 * 1024×512 panel, the same nine rows at 28 px pitch, the
 * same BACK rect, so the four lists can never drift. The hit
 * type is the inventory's own ([InventoryPanelHit]) so the
 * activity's `when` reads as inventory, not threads.
 */
object InventoryPanelLayout {
    /**
     * MUTED — bottom row, left of BACK, the chat view's
     * INVENTORY button's rect; opens the mute-list view
     * (M6 step 37, docs/M6-MUTE-LIST.md). The bottom row's
     * left half was free — BACK sits centred, the rows end
     * above — so the button takes the free slot without
     * moving anything the wearer's hand already knows.
     */
    val mutedButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * DELETE — bottom row, right of BACK, the mirror of the
     * MUTED button (M6 step 38, docs/M6-INVENTORY.md):
     * latches the delete arm. The bottom row's right half
     * was free — MUTED sits left, BACK sits centred — so
     * the button takes the free slot without moving
     * anything the wearer's hand already knows.
     */
    val deleteButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * MOVE — the band between the rows and the bottom row
     * (M6 step 40, docs/M6-INVENTORY.md): latches the move
     * arm. The bottom row is full (MUTED / BACK / DELETE),
     * and the band is empty in this view — the rows end at
     * the thread area's bottom (0.5860) and the bottom row
     * starts at 0.7656 — so the button sits in the band,
     * the same size as BACK, without moving anything the
     * wearer's hand already knows. The band holds five arms
     * now (M6 step 45): RENAME / MOVE / COPY / GIVE / NEW
     * FOLDER — the four short verbs share one width
     * (0.1661), NEW FOLDER keeps its own (0.2188) so its
     * ten-character label still fits, and only the short
     * verbs shifted sideways to make room, keeping their
     * order.
     */
    val moveButton = PanelRect(0.1748f, 0.6600f, 0.1280f, 0.0859f)

    /**
     * COPY — the band between the rows and the bottom row
     * (M6 step 44, docs/M6-INVENTORY.md): latches the copy
     * arm. It sits right of MOVE in the band — the fourth
     * arm, which is why the band went from three buttons
     * to four — the same size as the other three short
     * verbs, without moving anything the wearer's hand
     * already knows except the sideways shift the fifth
     * button costs (M6 step 45).
     */
    val copyButton = PanelRect(0.3184f, 0.6600f, 0.1280f, 0.0859f)

    /**
     * GIVE — the band between the rows and the bottom row
     * (M6 step 45, docs/M6-INVENTORY.md): latches the give
     * arm. It sits right of COPY in the band — the fifth
     * arm, which is why the band went from four buttons to
     * five — the same size as the other three short verbs,
     * without moving anything the wearer's hand already
     * knows except the sideways shift the fifth button
     * costs; NEW FOLDER does not move at all.
     */
    val giveButton = PanelRect(0.4620f, 0.6600f, 0.1280f, 0.0859f)

    /**
     * RENAME — the band between the rows and the bottom row
     * (M6 step 41, docs/M6-INVENTORY.md): latches the rename
     * arm, or applies the standing draft when one is pending.
     * It sits left of MOVE in the band — the mirror of MUTED's
     * slot on the bottom row — the same size as BACK, without
     * moving anything the wearer's hand already knows.
     */
    val renameButton = PanelRect(0.0312f, 0.6600f, 0.1280f, 0.0859f)

    /**
     * NEW FOLDER — the band between the rows and the bottom
     * row (M6 step 42, docs/M6-INVENTORY.md): opens the VR
     * keyboard for the new folder's name, or applies the
     * standing draft when one is pending. It sits right of
     * GIVE in the band — the mirror of DELETE's slot on the
     * bottom row — the same size as BACK, without moving
     * anything the wearer's hand already knows. The band is
     * full now: RENAME / MOVE / COPY / GIVE / NEW FOLDER.
     */
    val newFolderButton = PanelRect(0.7578f, 0.6600f, 0.2188f, 0.0859f)

    /**
     * LINK — the band between the rows and the bottom row
     * (M6 step 348, docs/M6-INVENTORY.md): latches the
     * link arm. It sits right of GIVE in the band — the
     * sixth arm, which is why the band went from five
     * buttons to six: the five short verbs share a
     * narrower width now (0.1280 — RENAME, the longest,
     * still fits whole at value type) and only they
     * shifted sideways to make room, keeping their
     * order; NEW FOLDER does not move at all.
     */
    val linkButton = PanelRect(0.6056f, 0.6600f, 0.1280f, 0.0859f)

    /**
     * FILTER — title row, top-left, the contents view's
     * FILTER geometry (step 206): opens the keyboard for
     * a name/type query narrowing this folder, or clears
     * the standing one. The title row was free — the
     * band and the bottom row are full — so the button
     * takes the free slot without moving anything.
     */
    val filterButton = PanelRect(0.0469f, 0.0312f, 0.1875f, 0.0625f)

    /**
     * PREV / NEXT — title row, top-right (step 206):
     * the folder pages nine rows at a time. NEXT takes
     * the contents view's REFRESH rect; PREV sits left
     * of it at the same size. The bottom corners the
     * contents view pages from hold MUTED / DELETE
     * here, so paging rides the title row's free right
     * half, clear of FILTER and the rows.
     */
    val prevButton = PanelRect(0.5625f, 0.0312f, 0.1875f, 0.0625f)
    val nextButton = PanelRect(0.7656f, 0.0312f, 0.1875f, 0.0625f)

    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). MUTED,
     * DELETE, MOVE, COPY, GIVE, RENAME and NEW FOLDER win over a row — the rects do not
     * overlap, so the order is only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float, inTrash: Boolean = false): InventoryPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (mutedButton.contains(u, v)) return InventoryPanelHit.Muted
        if (deleteButton.contains(u, v)) return InventoryPanelHit.Delete
        if (moveButton.contains(u, v)) return InventoryPanelHit.Move
        if (copyButton.contains(u, v)) return InventoryPanelHit.Copy
        if (giveButton.contains(u, v)) return InventoryPanelHit.Give
        if (linkButton.contains(u, v)) return InventoryPanelHit.Link
        if (renameButton.contains(u, v)) return InventoryPanelHit.Rename
        if (newFolderButton.contains(u, v)) {
            return if (inTrash) InventoryPanelHit.EmptyTrash else InventoryPanelHit.NewFolder
        }
        if (filterButton.contains(u, v)) return InventoryPanelHit.Filter
        if (prevButton.contains(u, v)) return InventoryPanelHit.Prev
        if (nextButton.contains(u, v)) return InventoryPanelHit.Next
        return when (val hit = ImPanelLayout.hitAt(u, v)) {
            null -> null
            ImPanelHit.Back -> InventoryPanelHit.Back
            is ImPanelHit.ThreadRow -> InventoryPanelHit.EntryRow(hit.index)
        }
    }
}

/**
 * Renders the inventory view into RGBA8 pixels, top row first —
 * the same convention as the form, the keyboard, the capture
 * view, the chat view, the IM view, the group view, the offer
 * view and the friend view, so the upload swizzles R↔B for a
 * BGRA runtime exactly like the copy does. [width] / [height]
 * must be positive (a programming error throws); any size
 * works — the layout is fractional, the font scales with the
 * height.
 *
 * One row per entry — folders first, then items: a folder row
 * reads "NAME /" and draws bright (tapping it opens the
 * folder), an item row reads "NAME (TYPE)" and draws dim (an
 * item is not a folder — a tap opens the point picker, or
 * detaches it when this login already rezzed it, or plays /
 * stops it when it is an animation (M6 step 33), or
 * activates / deactivates it when it is a gesture (M6 step
 * 34), and the row reads " (WORN)" after the name then, or
 * " (PLAYING)" while the simulator's echo reports its asset
 * id active, or " (ACTIVE)" while this login's own record
 * holds its item id as an activated gesture, or " (DELETE?)"
 * while the delete arm waits for its confirming second tap
 * on it (M6 step 38). DELETE latches the arm from the
 * bottom row, right of BACK; MUTED opens the mute list
 * from the bottom row, left of BACK; MOVE latches the move
 * arm from the band between the rows and the bottom row,
 * and a picked item's row reads " (MOVE?)" while the folder
 * picker waits for its destination (M6 step 40); COPY
 * latches the copy arm from the same band, right of MOVE,
 * and a picked item's row reads " (COPY?)" while the folder
 * picker waits for its destination (M6 step 44); GIVE
 * latches the give arm from the same band, right of COPY,
 * and a picked item's row reads " (GIVE?)" while the
 * recipient picker waits for its resident (M6 step 45);
 * RENAME latches the rename arm from the same band, left
 * of MOVE, and a pending rename's row reads " (RENAME?)"
 * while the new name waits to be applied (M6 step 41);
 * NEW FOLDER opens the VR keyboard for the new folder's
 * name from the same band, right of GIVE, and a tap on it
 * applies the standing draft (M6 step 42). The band holds
 * five arms now (M6 step 45): RENAME / MOVE / COPY / GIVE
 * / NEW FOLDER. Or the empty hint when
 * the folder has nothing to show yet: "NO INVENTORY" when login
 * carried no inventory at all, "LOADING..." while a fetch for
 * the folder is in flight, "EMPTY FOLDER" when the folder
 * loaded with nothing in it — so an empty folder reads as
 * empty, never as a broken panel. A row longer than the list
 * area clips to its prefix; a status longer than the panel
 * steps down a size so it fits whole (step 268 — the
 * two-name confirmations, "MOVED <name> TO <folder>" and
 * its copy/give/wear kin, used to clip to their centred
 * prefix and lose the destination on the tail, exactly
 * what the status exists to confirm).
 */
fun renderInventoryPanelPixels(
    state: InventoryPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred — the open folder's name, with its
    // count and page. A long folder name steps the title
    // down a size so it fits whole (step 264 — it used
    // to clip to its 42-char prefix and the count /
    // page on its tail were lost); a short title draws
    // exactly as before.
    val title = inventoryTitle(
        state.folderTitle, state.listedCount, state.page, state.pageCount,
        state.filterQuery, state.totalCount,
    )
    val fittedTitleScale = panelTitleScale(title, width, height)
    drawTextCentred(
        pixels, width, height,
        title.take(panelTitleMaxChars(width, fittedTitleScale)),
        fittedTitleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The entries: one row each, folders first then items — or
    // the empty hint when the folder has nothing to show yet.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.entries.isEmpty()) {
        val hint = when {
            !state.hasInventory -> "NO INVENTORY"
            // Filtered to nothing (step 206) reads "NO
            // MATCHES" — the folder holds entries, the
            // query found none; "EMPTY FOLDER" is only
            // for a folder that loaded with nothing.
            state.filterQuery.isNotBlank() && state.totalCount > 0 -> "NO MATCHES"
            state.loading -> "LOADING..."
            else -> "EMPTY FOLDER"
        }
        drawTextCentred(
            pixels, width, height, hint, lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        val shown = state.entries.take(INVENTORY_PANEL_VISIBLE_ENTRIES)
        shown.forEachIndexed { i, entry ->
            // A folder row draws bright — tapping it opens the
            // folder — and an item row draws dim, because an
            // item is not a folder. A worn item's row reads
            // " (WORN)" after its name, so the wearer sees
            // what is on (this login's record only — an
            // attachment worn before this login is not marked).
            // An animation item's row reads " (PLAYING)" after
            // its name while the simulator's echo reports its
            // asset id active (M6 step 33) — the grid's word,
            // not the tap's. A gesture item's row reads
            // " (ACTIVE)" after its name while this login's own
            // record holds its item id as activated (M6 step
            // 34) — the grid sends no gesture-active echo, so
            // the mark follows the send, not an echo.
            // A pending delete's row reads " (DELETE?)" after
            // its name while the arm waits for its confirming
            // second tap (M6 step 38) — the confirm the wearer
            // is about to give is visible on the row itself —
            // and a folder row pending a delete reads the same
            // mark (M6 step 347).
            // A picked move's row reads " (MOVE?)" after its
            // name while the arm waits for its destination
            // folder (M6 step 40) — the pick the wearer is
            // about to complete is visible on the row itself
            // — and a folder row picked for a move reads the
            // same mark (M6 step 346).
            // A pending rename's row reads " (RENAME?)" after
            // its name while the arm waits for the new name to
            // be applied (M6 step 41) — the rename the wearer
            // is about to apply is visible on the row itself —
            // and a folder row pending a rename reads the same
            // mark (M6 step 43), so the wearer sees which
            // folder the draft belongs to. A picked copy's row
            // reads " (COPY?)" after its name while the arm
            // waits for its destination folder (M6 step 44) —
            // the same mark, the other verb. A picked give's
            // row reads " (GIVE?)" after its name while the
            // arm waits for its recipient (M6 step 45) — the
            // same mark, the other verb.
            val text = entry.describe() +
                if (entry is InventoryEntry.Item && entry.item.id in state.wornItemIds) " (WORN)" else "" +
                if (entry is InventoryEntry.Item && entry.item.assetId != null &&
                    entry.item.assetId in state.playingAnimationIds
                ) " (PLAYING)" else "" +
                if (entry is InventoryEntry.Item && entry.item.id in state.activeGestureItemIds) " (ACTIVE)" else "" +
                if (entry is InventoryEntry.Item && entry.item.id == state.pendingDeleteId) " (DELETE?)" else "" +
                if (entry is InventoryEntry.Folder && entry.folder.id == state.pendingDeleteId) " (DELETE?)" else "" +
                if (entry is InventoryEntry.Item && entry.item.id == state.pendingMoveId) " (MOVE?)" else "" +
                if (entry is InventoryEntry.Folder && entry.folder.id == state.pendingMoveId) " (MOVE?)" else "" +
                if (entry is InventoryEntry.Item && entry.item.id == state.pendingCopyId) " (COPY?)" else "" +
                if (entry is InventoryEntry.Item && entry.item.id == state.pendingGiveId) " (GIVE?)" else "" +
                if (entry is InventoryEntry.Item && entry.item.id == state.pendingLinkId) " (LINK?)" else "" +
                if (entry is InventoryEntry.Folder && entry.folder.id == state.pendingLinkId) " (LINK?)" else "" +
                if (entry is InventoryEntry.Item && entry.item.id == state.pendingRenameId) " (RENAME?)" else "" +
                if (entry is InventoryEntry.Folder && entry.folder.id == state.pendingRenameId) " (RENAME?)" else ""
            // A long row fits whole (step 278): the list
            // holds only 77 chars at line type at the
            // default panel, while a 63-char item name
            // plus its type label already runs to 78
            // (" (Calling Card)") and a pending mark
            // takes it to 88 — the mark the wearer must
            // confirm used to lose its tail to the
            // prefix clip. The row steps down via
            // centredTextScale from base type 2, capped
            // at that scale's span, vertically centred
            // in its pitch; a row of 77 or fewer draws
            // exactly as before, and a longer row clips
            // only at the scale-1 floor (154 held).
            val rowScale = centredTextScale(text, lw, height, 2)
            val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
            drawText(
                pixels, width, height,
                text.take(centredTitleMaxChars(lw, rowScale)),
                rowScale, lx, y,
                if (entry is InventoryEntry.Folder) VALUE_TEXT else LABEL_TEXT,
            )
        }
    }

    // MUTED: teal, bottom row left of BACK — opens the
    // mute-list view (M6 step 37, docs/M6-MUTE-LIST.md);
    // the label carries the muted count while any object
    // is muted ("MUTED (3)"), capped at 99+ so it fits
    // the button. It draws even at zero, so the wearer
    // can open the list to check it is empty.
    val (mx, my, mw, mh) = intArrayOf(
        (InventoryPanelLayout.mutedButton.x * width).toInt(),
        (InventoryPanelLayout.mutedButton.y * height).toInt(),
        (InventoryPanelLayout.mutedButton.w * width).toInt(),
        (InventoryPanelLayout.mutedButton.h * height).toInt(),
    )
    val mutedHovered = state.hover?.let { InventoryPanelLayout.mutedButton.contains(it.u, it.v) } ?: false
    fillRect(pixels, width, height, mx, my, mw, mh, if (mutedHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (mutedHovered) {
        drawRectOutline(pixels, width, height, mx, my, mw, mh, pxScale(2, height), HOVER_OUTLINE)
    }
    val mutedCount = if (state.mutedCount > 99) "99+" else state.mutedCount.toString()
    val mutedLabel = if (state.mutedCount > 0) "MUTED ($mutedCount)" else "MUTED"
    val mutedY = my + (mh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, mutedLabel, valueScale, mx + mw / 2, mutedY, BUTTON_TEXT)

    // BACK: teal, centred under the rows.
    val (bx, by, bw, bh) = intArrayOf(
        (ImPanelLayout.backButton.x * width).toInt(),
        (ImPanelLayout.backButton.y * height).toInt(),
        (ImPanelLayout.backButton.w * width).toInt(),
        (ImPanelLayout.backButton.h * height).toInt(),
    )
    val backHovered = state.hover?.let { ImPanelLayout.backButton.contains(it.u, it.v) } ?: false
    fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (backHovered) {
        drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
    }
    val backY = by + (bh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)

    // DELETE: teal, bottom row right of BACK — latches the
    // delete arm (M6 step 38, docs/M6-INVENTORY.md); lit
    // while armed, so the wearer sees the arm is live
    // before tapping a row. It draws even when disarmed,
    // so the wearer arms it to delete, not only to check
    // the arm.
    val (dx, dy, dw, dh) = intArrayOf(
        (InventoryPanelLayout.deleteButton.x * width).toInt(),
        (InventoryPanelLayout.deleteButton.y * height).toInt(),
        (InventoryPanelLayout.deleteButton.w * width).toInt(),
        (InventoryPanelLayout.deleteButton.h * height).toInt(),
    )
    val deleteHovered = state.hover?.let { InventoryPanelLayout.deleteButton.contains(it.u, it.v) } ?: false
    val deleteFill = if (state.deleteArmed) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, dx, dy, dw, dh, if (deleteHovered) BUTTON_FILL_HOVER else deleteFill)
    if (deleteHovered) {
        drawRectOutline(pixels, width, height, dx, dy, dw, dh, pxScale(2, height), HOVER_OUTLINE)
    }
    val deleteY = dy + (dh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "DELETE", valueScale, dx + dw / 2, deleteY, BUTTON_TEXT)

    // MOVE: teal, the band between the rows and the bottom
    // row — latches the move arm (M6 step 40,
    // docs/M6-INVENTORY.md); lit while armed, so the wearer
    // sees the arm is live before tapping a row. It draws
    // even when disarmed, so the wearer arms it to move,
    // not only to check the arm.
    val (vx, vy, vw, vh) = intArrayOf(
        (InventoryPanelLayout.moveButton.x * width).toInt(),
        (InventoryPanelLayout.moveButton.y * height).toInt(),
        (InventoryPanelLayout.moveButton.w * width).toInt(),
        (InventoryPanelLayout.moveButton.h * height).toInt(),
    )
    val moveHovered = state.hover?.let { InventoryPanelLayout.moveButton.contains(it.u, it.v) } ?: false
    val moveFill = if (state.moveArmed) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, vx, vy, vw, vh, if (moveHovered) BUTTON_FILL_HOVER else moveFill)
    if (moveHovered) {
        drawRectOutline(pixels, width, height, vx, vy, vw, vh, pxScale(2, height), HOVER_OUTLINE)
    }
    val moveY = vy + (vh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "MOVE", valueScale, vx + vw / 2, moveY, BUTTON_TEXT)

    // COPY: teal, the band between the rows and the bottom
    // row, right of MOVE — latches the copy arm (M6 step 44,
    // docs/M6-INVENTORY.md); lit while armed, so the wearer
    // sees the arm is live before tapping a row. It draws
    // even when disarmed, so the wearer arms it to copy,
    // not only to check the arm.
    val (cx, cy, cw, ch) = intArrayOf(
        (InventoryPanelLayout.copyButton.x * width).toInt(),
        (InventoryPanelLayout.copyButton.y * height).toInt(),
        (InventoryPanelLayout.copyButton.w * width).toInt(),
        (InventoryPanelLayout.copyButton.h * height).toInt(),
    )
    val copyHovered = state.hover?.let { InventoryPanelLayout.copyButton.contains(it.u, it.v) } ?: false
    val copyFill = if (state.copyArmed) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, cx, cy, cw, ch, if (copyHovered) BUTTON_FILL_HOVER else copyFill)
    if (copyHovered) {
        drawRectOutline(pixels, width, height, cx, cy, cw, ch, pxScale(2, height), HOVER_OUTLINE)
    }
    val copyY = cy + (ch - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "COPY", valueScale, cx + cw / 2, copyY, BUTTON_TEXT)

    // GIVE: teal, the band between the rows and the bottom
    // row, right of COPY — latches the give arm (M6 step 45,
    // docs/M6-INVENTORY.md); lit while armed, so the wearer
    // sees the arm is live before tapping a row. It draws
    // even when disarmed, so the wearer arms it to give,
    // not only to check the arm.
    val (gx, gy, gw, gh) = intArrayOf(
        (InventoryPanelLayout.giveButton.x * width).toInt(),
        (InventoryPanelLayout.giveButton.y * height).toInt(),
        (InventoryPanelLayout.giveButton.w * width).toInt(),
        (InventoryPanelLayout.giveButton.h * height).toInt(),
    )
    val giveHovered = state.hover?.let { InventoryPanelLayout.giveButton.contains(it.u, it.v) } ?: false
    val giveFill = if (state.giveArmed) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, gx, gy, gw, gh, if (giveHovered) BUTTON_FILL_HOVER else giveFill)
    if (giveHovered) {
        drawRectOutline(pixels, width, height, gx, gy, gw, gh, pxScale(2, height), HOVER_OUTLINE)
    }
    val giveY = gy + (gh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "GIVE", valueScale, gx + gw / 2, giveY, BUTTON_TEXT)

    // LINK: teal, the band between the rows and the bottom
    // row, right of GIVE — latches the link arm (M6 step
    // 348, docs/M6-INVENTORY.md); lit while armed, so the
    // wearer sees the arm is live before tapping a row. It
    // draws even when disarmed, so the wearer arms it to
    // link, not only to check the arm.
    val (kx, ky, kw, kh) = intArrayOf(
        (InventoryPanelLayout.linkButton.x * width).toInt(),
        (InventoryPanelLayout.linkButton.y * height).toInt(),
        (InventoryPanelLayout.linkButton.w * width).toInt(),
        (InventoryPanelLayout.linkButton.h * height).toInt(),
    )
    val linkHovered = state.hover?.let { InventoryPanelLayout.linkButton.contains(it.u, it.v) } ?: false
    val linkFill = if (state.linkArmed) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, kx, ky, kw, kh, if (linkHovered) BUTTON_FILL_HOVER else linkFill)
    if (linkHovered) {
        drawRectOutline(pixels, width, height, kx, ky, kw, kh, pxScale(2, height), HOVER_OUTLINE)
    }
    val linkY = ky + (kh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "LINK", valueScale, kx + kw / 2, linkY, BUTTON_TEXT)

    // RENAME: teal, the band between the rows and the bottom
    // row, left of MOVE — latches the rename arm, or applies
    // the standing draft when one is pending (M6 step 41,
    // docs/M6-INVENTORY.md); lit while armed, so the wearer
    // sees the arm is live before tapping a row. It draws
    // even when disarmed, so the wearer arms it to rename,
    // not only to check the arm.
    val (rx, ry, rw, rh) = intArrayOf(
        (InventoryPanelLayout.renameButton.x * width).toInt(),
        (InventoryPanelLayout.renameButton.y * height).toInt(),
        (InventoryPanelLayout.renameButton.w * width).toInt(),
        (InventoryPanelLayout.renameButton.h * height).toInt(),
    )
    val renameHovered = state.hover?.let { InventoryPanelLayout.renameButton.contains(it.u, it.v) } ?: false
    val renameFill = if (state.renameArmed) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, rx, ry, rw, rh, if (renameHovered) BUTTON_FILL_HOVER else renameFill)
    if (renameHovered) {
        drawRectOutline(pixels, width, height, rx, ry, rw, rh, pxScale(2, height), HOVER_OUTLINE)
    }
    val renameY = ry + (rh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "RENAME", valueScale, rx + rw / 2, renameY, BUTTON_TEXT)

    // NEW FOLDER: teal, the band between the rows and the
    // bottom row, right of MOVE — opens the VR keyboard for
    // the new folder's name, or applies the standing draft
    // when one is pending (M6 step 42,
    // docs/M6-INVENTORY.md); lit while armed, so the wearer
    // sees the arm is live before tapping it to apply. It
    // draws even when disarmed, so the wearer arms it to
    // create, not only to check the arm.
    val (nx, ny, nw, nh) = intArrayOf(
        (InventoryPanelLayout.newFolderButton.x * width).toInt(),
        (InventoryPanelLayout.newFolderButton.y * height).toInt(),
        (InventoryPanelLayout.newFolderButton.w * width).toInt(),
        (InventoryPanelLayout.newFolderButton.h * height).toInt(),
    )
    val newFolderHovered = state.hover?.let { InventoryPanelLayout.newFolderButton.contains(it.u, it.v) } ?: false
    val newFolderFill = if (state.newFolderArmed || state.emptyTrashArmed) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, nx, ny, nw, nh, if (newFolderHovered) BUTTON_FILL_HOVER else newFolderFill)
    if (newFolderHovered) {
        drawRectOutline(pixels, width, height, nx, ny, nw, nh, pxScale(2, height), HOVER_OUTLINE)
    }
    val newFolderY = ny + (nh - 7 * valueScale) / 2
    drawTextCentred(
        pixels, width, height,
        if (state.showEmptyTrash) "EMPTY TRASH" else "NEW FOLDER",
        valueScale, nx + nw / 2, newFolderY, BUTTON_TEXT,
    )

    // FILTER / PREV / NEXT: title-row buttons (step
    // 206). FILTER draws lit while a query stands — the
    // arms' lit shape, so the wearer sees the folder is
    // narrowed before paging it; a tap then clears the
    // query. PREV / NEXT page the (filtered) entries
    // and draw dimmed past their end, the contents
    // view's footer idiom.
    fun drawTitleButton(rect: PanelRect, label: String, lit: Boolean, dimmed: Boolean) {
        val (tx, ty, tw, th) = intArrayOf(
            (rect.x * width).toInt(),
            (rect.y * height).toInt(),
            (rect.w * width).toInt(),
            (rect.h * height).toInt(),
        )
        val hovered = !dimmed && state.hover?.let { rect.contains(it.u, it.v) } ?: false
        val fill = when {
            dimmed -> BUTTON_FILL_BUSY
            lit || hovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, tx, ty, tw, th, fill)
        if (hovered) {
            drawRectOutline(pixels, width, height, tx, ty, tw, th, pxScale(2, height), HOVER_OUTLINE)
        }
        val labelY = ty + (th - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, label, valueScale, tx + tw / 2, labelY, BUTTON_TEXT)
    }
    drawTitleButton(
        InventoryPanelLayout.filterButton, "FILTER",
        lit = state.filterQuery.isNotBlank(), dimmed = false,
    )
    drawTitleButton(InventoryPanelLayout.prevButton, "PREV", lit = false, dimmed = state.page <= 0)
    drawTitleButton(
        InventoryPanelLayout.nextButton, "NEXT",
        lit = false, dimmed = state.page >= state.pageCount - 1,
    )

    // The status line, centred at the bottom — red when it is an error.
    // A long status steps down a size so it fits whole
    // (step 268): the two-name confirmations — "MOVED
    // <name> TO <folder>", "COPIED <name> TO <folder>",
    // "GAVE <name> TO <recipient>", "WEARING <name> @
    // <point>" — run past the 85 chars status type holds
    // at the default panel (names up to 63 each, so up to
    // ~137), and clipping to the centred prefix lost the
    // destination/recipient on the tail. There is no free
    // row under the status to wrap onto, so the smaller
    // glyphs centre vertically in the old line height; a
    // short status draws exactly as before. A status
    // longer than even scale 1 holds (170 at the default
    // panel) still clips to its prefix at the draw.
    if (state.status.isNotEmpty()) {
        val status = state.status.uppercase()
        val fittedScale = centredTextScale(status, width, height, 2)
        val shown = status.take(centredTitleMaxChars(width, fittedScale))
        drawTextCentred(
            pixels, width, height, shown, fittedScale,
            width / 2,
            (0.935f * height).toInt() + (7 * statusScale - 7 * fittedScale) / 2,
            if (state.statusError) STATUS_ERROR else STATUS_TEXT,
        )
    }
    return pixels
}
