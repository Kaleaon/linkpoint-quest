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
 * M6 parity, step 350 — the link destination picker's
 * FILTER band (docs/M6-INVENTORY.md): step 348 left the
 * picker paging nine rows a page with no filter, the
 * last shared-renderer picker without one. The filter
 * below mirrors the copy picker's (step 227) exactly,
 * adapted to this picker's listed rows: an item target
 * lists every folder (its own included) and a folder
 * target lists every folder minus itself and its known
 * descendants, keeping its parent — the filter narrows
 * whichever list stands and never resurrects an
 * excluded destination.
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
    data class Refused(val reason: String) : InventoryLinkTap {
        // M6 step 521: the status reason never rides a toString.
        override fun toString(): String =
            "Refused(reason=<redacted>)"
    }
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

/** The longest link-folder-filter query the keyboard takes (step 350 — docs/M6-INVENTORY.md): the longest entry name, the copy-folder filter's cap. */
const val LINK_FOLDER_FILTER_MAX_LENGTH: Int = 63

/**
 * The destination rows narrowed to [query] (step
 * 350): the picker already pages nine rows a page
 * (step 348) but had no filter, so finding one
 * folder among many meant paging through all of
 * it. A blank query is the identity — the whole
 * listed list, the sorted order untouched,
 * whichever target listed it ([linkItemTargets]
 * excludes nothing, [linkFolderTargets] excludes
 * the folder itself and its known descendants
 * and keeps its parent — filtering never brings
 * an excluded destination back). Otherwise the
 * query is trimmed and matched case-insensitively
 * as a substring of exactly what the row
 * displays: the label — the name, with the parent
 * riding a shared name ("NAME — in PARENT", so
 * "in parent" narrows too) and the root reading
 * "INVENTORY". The folder id is never a
 * haystack. Order preserved. Purely local: no
 * wire, no re-fetch.
 */
fun linkFolderFilter(
    rows: List<MoveFolderRow>,
    query: String,
): List<MoveFolderRow> {
    val needle = query.trim()
    if (needle.isEmpty()) return rows
    return rows.filter { row -> row.label.contains(needle, ignoreCase = true) }
}

/** What a tap on the FILTER button means (step 350). */
sealed interface LinkFolderFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : LinkFolderFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : LinkFolderFilterTap
}

/**
 * One FILTER tap, gated (step 350): with no query
 * standing the keyboard opens (draft blank); with
 * one standing the tap clears it and the whole
 * listed list returns — the arms' toggle, so
 * clearing never means backspacing a query away.
 * DONE on the keyboard with a blank draft clears
 * the same way ([linkFolderFilterApply]).
 */
fun linkFolderFilterTap(query: String): LinkFolderFilterTap =
    if (query.isBlank()) LinkFolderFilterTap.OpenKeyboard
    else LinkFolderFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 350):
 * the draft trimmed, capped at
 * [LINK_FOLDER_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun linkFolderFilterApply(draft: String): String =
    draft.trim().take(LINK_FOLDER_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 350) — the query and the match count against
 * the whole listed list; a blank query (the
 * clear) reads empty.
 */
fun linkFolderFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * The link picker's title: [base] ("LINK TO"),
 * with its page when there is more than one —
 * the step-348 shape. Filtered (step 350), the
 * count is matches against the listed list —
 * "(3/40)", even at zero matches — before the
 * page, so a filtered list never reads as the
 * whole picker. The counts' longest realistic
 * form, "(255/255) (29/29)", is 18 chars after
 * "LINK TO", inside the title's 42-character
 * clip at 1024 wide. The renderer calls the
 * shared [moveFolderTitle] with a blank query
 * for every mode but the filtered pickers, so
 * their titles stay exact.
 */
fun linkFolderTitle(
    base: String,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String = moveFolderTitle(base, page, pageCount, filterQuery, matchedCount, listedCount)

/** One hit of the link-folder picker with its filter — a folder row (by visible index), FILTER, or a footer button (step 350). */
sealed interface LinkFolderFilterHit {
    /** A tap on the [index]-th visible folder row — creates the link there. */
    data class FolderRow(val index: Int) : LinkFolderFilterHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : LinkFolderFilterHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : LinkFolderFilterHit
    /** BACK — closes the picker back to the inventory view. */
    object Back : LinkFolderFilterHit
    /** FILTER — opens the keyboard for a query, or clears the standing one (M6, step 350). */
    object Filter : LinkFolderFilterHit
}

/**
 * The link picker's own hit test (step 350) —
 * the shared-renderer trap avoided by
 * construction: the rows and footer are shared
 * with the move, copy, task move/copy,
 * notice-attachment and picture pickers, but
 * FILTER is the link picker's own here, so
 * [MoveFolderPanelLayout.hitAt] and
 * [MoveFolderHit] stay untouched and every
 * other picker keeps its exact hits (the free
 * band stays no-hit for them). Here the FILTER
 * rect is checked first and every other hit
 * maps from the shared test, so the lists still
 * can never drift.
 */
object LinkFolderFilterPanelLayout {
    /**
     * FILTER — full width in the free band between
     * the rows and the footer (M6, step 350): the
     * rows end at y 0.586 and the footer sits at
     * y 0.7656, so the band at y 0.6641..0.75 sits
     * in the gap with room either side, wholly
     * free on this picker before this step.
     */
    val filterButton = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)

    /**
     * The picker hit at a click's UV, or null when
     * the click lands on no hit (title, gaps,
     * status line). A non-finite UV is no hit,
     * never a crash — the shared test's rule,
     * kept here before the FILTER check.
     */
    fun hitAt(u: Float, v: Float): LinkFolderFilterHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (filterButton.contains(u, v)) return LinkFolderFilterHit.Filter
        return when (val hit = MoveFolderPanelLayout.hitAt(u, v)) {
            null -> null
            MoveFolderHit.Back -> LinkFolderFilterHit.Back
            MoveFolderHit.Prev -> LinkFolderFilterHit.Prev
            MoveFolderHit.Next -> LinkFolderFilterHit.Next
            is MoveFolderHit.FolderRow -> LinkFolderFilterHit.FolderRow(hit.index)
        }
    }
}
