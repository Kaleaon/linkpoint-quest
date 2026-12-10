package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 44 — copy inventory items from VR
 * (docs/M6-INVENTORY.md).
 *
 * Pure Kotlin, no Android imports: the copy arm for the
 * inventory view, and the destination-folder picker it
 * opens. Copying is not destructive — the grid duplicates
 * the item on `CopyInventoryItem` (Low 269, the
 * linkpoint-base builder ported into the vendored trunk;
 * the flat viewer's `InventoryRepository` always copies
 * over UDP) — so the view still never copies on a single
 * tap. COPY arms the view; a tap on an item row then picks
 * it up ("PICK THE DESTINATION FOLDER" on the status line,
 * " (COPY?)" on the row itself) and opens the folder
 * picker; a tap on a folder there sends the copy, and the
 * activity closes the picker. A tap on a folder in the
 * inventory view opens it and clears the picked mark, so
 * navigation never carries a live pick into another folder.
 * COPY again disarms (the pick goes with it), BACK clears
 * the picked mark, and closing the view or a fresh login
 * disarms outright.
 *
 * The model only arms and picks. The send lives on the
 * region connect (`RegionConnect.copyInventoryItem`), and
 * the local record takes no echo: the copy's new id comes
 * from the grid — the shell never invents one — so after
 * a successful send the activity re-fetches the
 * destination folder and the merge lands the copy under
 * its real id. Arming COPY disarms the delete, move, give
 * (M6 step 45), rename and new-folder arms (and arming any
 * of those disarms the copy arm) — the activity enforces
 * it — so a row tap is never both a copy and something
 * else.
 *
 * The picker is the move picker's shape with a "COPY TO"
 * title ([MoveFolderPanelState] + `renderMoveFolderPanelPixels`,
 * the same layout and hit test, the same nine rows a page):
 * the band holds five arms now (M6 step 45), so the picker
 * reuses the one the wearer already knows instead of growing
 * a second. It differs from the move picker in one rule:
 * the item's own folder is listed — a copy into the same
 * folder is a legitimate duplicate, not a no-op — so
 * [copyFolders] excludes nothing.
 *
 * FILTER (M6, step 227 — docs/M6-COPY-FOLDER-
 * FILTER.md): the band between the rows and the
 * footer was wholly free, so FILTER holds it full
 * width, narrowing the copy picker by the
 * displayed folder label, lit while a query
 * stands — the move picker's step-226 shape. The
 * shared state + renderer are gated by
 * [MoveFolderPanelState.showFilter], now set by
 * the move and copy pickers alone, and the copy
 * picker wraps the shared hit test in its own
 * [CopyFolderFilterPanelLayout] /
 * [CopyFolderFilterHit], so the task move/copy,
 * notice-attachment and picture pickers keep
 * their exact pixels and hits. The picker has no
 * sub-visit — a row tap copies and closes, a
 * refused copy leaves it open on the narrowed
 * list — so the query stands until BACK, the
 * copy, the panel close or a fresh login. The
 * filter never hides the item's own folder: a
 * same-folder duplicate stays reachable whenever
 * its label matches.
 *
 * Honesty rules, all harness-checked:
 * - A tap while disarmed is not a copy tap at all — the
 *   activity routes it to the wear path, so the COPY
 *   button is the only way into the arm.
 * - The pick is by item id, never by name: two items
 *   sharing a name are distinct copies, and a rename
 *   between the pick and the folder tap never copies the
 *   wrong one.
 * - The copy keeps the item's name: no rename rides the
 *   message (the new name is empty), so a rename between
 *   the pick and the tap copies the right item under its
 *   current name.
 * - A folder name shared by two folders reads with its
 *   parent's name ("NAME — in PARENT"), so the wearer
 *   never picks between two identical rows blind; the
 *   root folder reads as "INVENTORY", never as a blank.
 * - Arming, picking and paging are one immutable value:
 *   the loop thread holds it in one var, so one write
 *   swaps the whole arm — no torn reads.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** What a tap on an item row means while the copy arm is considered. */
sealed interface InventoryCopyTap {
    /** The arm is off — the tap is not a copy tap; the activity tries the move arm next. */
    object NotArmed : InventoryCopyTap
    /** First tap on this item — it is now picked; the picker opens. */
    data class Picked(val itemId: UUID) : InventoryCopyTap
}

/**
 * The copy arm: whether COPY is latched, and which item
 * id — if any — is picked and waiting for its destination
 * folder. An immutable value; [EMPTY] is disarmed with
 * nothing picked, the fresh-login state.
 */
data class InventoryCopy(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
) {
    companion object {
        val EMPTY: InventoryCopy = InventoryCopy()
    }

    /**
     * The COPY button: latch the arm, or drop it — and
     * the picked mark goes with the arm either way, so a
     * re-arm never carries a stale pick.
     */
    fun toggleArmed(): InventoryCopy =
        InventoryCopy(armed = !armed, pendingId = null)

    /** Drop the arm outright — closing the view, a fresh login. */
    fun disarm(): InventoryCopy = EMPTY

    /** Clear only the picked mark — BACK, or opening a folder. */
    fun clearPending(): InventoryCopy = copy(pendingId = null)

    /**
     * One tap on an item row: disarmed is not a copy tap;
     * any item becomes the picked one (a tap on a different
     * row re-targets the pick instead of copying the first
     * one — a slip of the hand can never copy the wrong
     * item).
     */
    fun tap(itemId: UUID): Pair<InventoryCopy, InventoryCopyTap> =
        when {
            !armed -> this to InventoryCopyTap.NotArmed
            else -> copy(pendingId = itemId) to InventoryCopyTap.Picked(itemId)
        }
}

/**
 * The copy picker's folders, from the inventory: every
 * folder the shell knows — the skeleton's plus every
 * fetched one's — and the root, sorted by name
 * case-insensitively (then by id, so the order is stable
 * across fetches). Unlike [moveFolders], the item's own
 * folder is listed: a copy into the same folder is a
 * legitimate duplicate, so the list never hides a
 * destination the grid would accept — and the function
 * takes no item id, because no item is ever excluded. A
 * folder the inventory does not know is never listed.
 * A blank folder name reads as "Folder"; the root reads
 * as "INVENTORY".
 */
fun copyFolders(inventory: VrInventory): List<MoveFolderRow> =
    folderPickerRows(inventory, null)

/** The longest copy-folder-filter query the keyboard takes (step 227 — docs/M6-COPY-FOLDER-FILTER.md): the longest entry name, the move-folder filter's cap. */
const val COPY_FOLDER_FILTER_MAX_LENGTH: Int = 63

/**
 * The folder rows narrowed to [query] (step
 * 227): the picker already pages nine rows a page
 * (step 44) but had no filter, so finding one
 * folder among many meant paging through all of
 * it. A blank query is the identity — the whole
 * list, the sorted order untouched, the item's
 * own folder included exactly as [copyFolders]
 * listed it. Otherwise the query is trimmed and
 * matched case-insensitively as a substring of
 * exactly what the row displays: the label — the
 * name, with the parent riding a shared name
 * ("NAME — in PARENT", so "in parent" narrows
 * too) and the root reading "INVENTORY". The
 * folder id is never a haystack. Order
 * preserved. Purely local: no wire, no re-fetch.
 */
fun copyFolderFilter(
    rows: List<MoveFolderRow>,
    query: String,
): List<MoveFolderRow> {
    val needle = query.trim()
    if (needle.isEmpty()) return rows
    return rows.filter { row -> row.label.contains(needle, ignoreCase = true) }
}

/** What a tap on the FILTER button means (step 227). */
sealed interface CopyFolderFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : CopyFolderFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : CopyFolderFilterTap
}

/**
 * One FILTER tap, gated (step 227): with no query
 * standing the keyboard opens (draft blank); with
 * one standing the tap clears it and the whole
 * list returns — the arms' toggle, so clearing
 * never means backspacing a query away. DONE on
 * the keyboard with a blank draft clears the same
 * way ([copyFolderFilterApply]).
 */
fun copyFolderFilterTap(query: String): CopyFolderFilterTap =
    if (query.isBlank()) CopyFolderFilterTap.OpenKeyboard
    else CopyFolderFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 227):
 * the draft trimmed, capped at
 * [COPY_FOLDER_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun copyFolderFilterApply(draft: String): String =
    draft.trim().take(COPY_FOLDER_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 227) — the query and the match count against
 * the whole listed list; a blank query (the
 * clear) reads empty.
 */
fun copyFolderFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * The copy picker's title: [base] ("COPY TO"),
 * with its page when there is more than one —
 * the step-44 shape. Filtered (step 227), the
 * count is matches against the listed list —
 * "(3/40)", even at zero matches — before the
 * page, so a filtered list never reads as the
 * whole picker. The counts' longest realistic
 * form, "(255/255) (29/29)", is 18 chars after
 * "COPY TO", inside the title's 42-character
 * clip at 1024 wide. The renderer calls the
 * shared [moveFolderTitle] with a blank query
 * for every mode but the move and copy pickers,
 * so their titles stay exact.
 */
fun copyFolderTitle(
    base: String,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String = moveFolderTitle(base, page, pageCount, filterQuery, matchedCount, listedCount)

/** One hit of the copy-folder picker with its filter — a folder row (by visible index), FILTER, or a footer button (step 227). */
sealed interface CopyFolderFilterHit {
    /** A tap on the [index]-th visible folder row — copies the picked item there. */
    data class FolderRow(val index: Int) : CopyFolderFilterHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : CopyFolderFilterHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : CopyFolderFilterHit
    /** BACK — closes the picker back to the inventory view. */
    object Back : CopyFolderFilterHit
    /** FILTER — opens the keyboard for a query, or clears the standing one (M6, step 227). */
    object Filter : CopyFolderFilterHit
}

/**
 * The copy picker's own hit test (step 227) —
 * the shared-renderer trap avoided by
 * construction: the rows and footer are shared
 * with the move, task move/copy,
 * notice-attachment and picture pickers, but
 * FILTER is the copy picker's own here, so
 * [MoveFolderPanelLayout.hitAt] and
 * [MoveFolderHit] stay untouched and the task /
 * notice-attachment / picture pickers keep
 * their exact hits (the free band stays no-hit
 * for them). Here the FILTER rect is checked
 * first and every other hit maps from the shared
 * test, so the lists still can never drift.
 */
object CopyFolderFilterPanelLayout {
    /**
     * FILTER — full width in the free band between
     * the rows and the footer (M6, step 227): the
     * rows end at y 0.586 and the footer sits at
     * y 0.7656, so the band at y 0.6641..0.75 sits
     * in the gap with room either side, wholly
     * free before this step.
     */
    val filterButton = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)

    /**
     * The picker hit at a click's UV, or null when
     * the click lands on no hit (title, gaps,
     * status line). A non-finite UV is no hit,
     * never a crash — the shared test's rule,
     * kept here before the FILTER check.
     */
    fun hitAt(u: Float, v: Float): CopyFolderFilterHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (filterButton.contains(u, v)) return CopyFolderFilterHit.Filter
        return when (val hit = MoveFolderPanelLayout.hitAt(u, v)) {
            null -> null
            MoveFolderHit.Back -> CopyFolderFilterHit.Back
            MoveFolderHit.Prev -> CopyFolderFilterHit.Prev
            MoveFolderHit.Next -> CopyFolderFilterHit.Next
            is MoveFolderHit.FolderRow -> CopyFolderFilterHit.FolderRow(hit.index)
        }
    }
}
