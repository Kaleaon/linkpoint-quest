package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryItem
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
    // The landmark name never rides a
    // toString (M6 step 511).
    override fun toString(): String =
        "LandmarkEntry(itemId=$itemId, name=<redacted>)"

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

/**
 * The picker status line when the folder fetch ages
 * out (M6 step 847 —
 * docs/M6-TASK-LANDMARK-TIMEOUT.md): the fetch had
 * no clock of its own — the HTTP post underneath
 * gives up at 60 s, but until it does the picker
 * reads LOADING... and reopening it is refused by
 * the standing loading flag, so a slow-but-dead
 * fetch wedges the picker for twice the record
 * window with no word why. The ask narrates
 * nothing on the status line (the rows read
 * LOADING...), so a blank line, or a stored loading
 * narration, is this ask's own and names the miss
 * ([RECORD_STATUS_NO_ANSWER], an error) past the
 * record window ([recordRequestExpired], backwards
 * clock included). Anything else stands: a teleport
 * confirmation over the fetch is never wiped by
 * the timeout (step 845's rule), and a request
 * still inside its window keeps its line. The
 * activity drops the late HTTP reply by generation,
 * so it can neither clear a retry's loading flag
 * nor merge into a later login.
 */
fun landmarkStatusAfterTimeout(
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
 * M6 parity, step 178 — teleport to a landmark from the
 * inventory view (docs/M6-LANDMARK-TAP.md): the wearer
 * browses any folder, not only the Landmarks folder, and a
 * landmark row there teleports like a picker row does.
 *
 * A landmark item is an asset-type-3 item wherever it
 * sits: the Landmarks folder is where the picker lists
 * them, but a misfiled landmark — or one in a subfolder
 * the wearer opened — is still a landmark, and the wire
 * needs only the item id, never the folder. The folder is
 * not part of the rule, so the classification keys on the
 * asset type alone, like the picker's filter does.
 */
fun isLandmarkItem(item: InventoryItem): Boolean =
    item.assetType == LANDMARK_ASSET_TYPE

/**
 * The landmark entry for one inventory item, or null when
 * the item is not a landmark. The entry carries the tapped
 * row's item id — the base's rule (step 21) — never the
 * asset id, and never the first landmark sharing the name:
 * two landmarks with the same name keep their ids
 * distinct, and the tap sends the tapped row's id.
 */
fun landmarkEntryOf(item: InventoryItem): LandmarkEntry? =
    if (isLandmarkItem(item)) LandmarkEntry(item.id, item.name) else null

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

/** One page back (step 215) — a no-op on the first page. */
fun landmarkPageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/** One page forward (step 215) — a no-op on the last page. */
fun landmarkPageDown(page: Int, entryCount: Int): Int {
    val count = maxOf(
        1,
        (entryCount + LANDMARK_PICKER_VISIBLE_ROWS - 1) / LANDMARK_PICKER_VISIBLE_ROWS,
    )
    return (page + 1).coerceAtMost(count - 1)
}

/**
 * The longest landmark-filter query the keyboard takes
 * (step 215 — docs/M6-LANDMARK-FILTER.md): the longest
 * entry name, the group-invite filter's cap.
 */
const val LANDMARK_FILTER_MAX_LENGTH: Int = 63

/**
 * The landmarks narrowed to [query] (step 215): paging
 * already walked the whole folder nine rows at a time
 * (step 21), but a wearer with hundreds of landmarks
 * still paged to find one. A blank query is the
 * identity — the whole list, [landmarks]' sorted order
 * untouched. Otherwise the query is trimmed and matched
 * case-insensitively as a substring of the landmark's
 * name — the entry carries no region or description
 * (the destination data lives in the asset, which the
 * shell never reads), so the name is the only haystack,
 * and the item id is never one (a UUID query matches
 * nothing). A blank name matches on its row label
 * ("UNNAMED LANDMARK"), the text the wearer actually
 * sees, so an unnamed row is findable too. Order
 * preserved. Purely local: no wire, no re-fetch, and a
 * landmark arriving under a standing query is narrowed
 * the same way.
 */
fun landmarkFilter(entries: List<LandmarkEntry>, query: String): List<LandmarkEntry> {
    val needle = query.trim()
    if (needle.isEmpty()) return entries
    return entries.filter { it.label.contains(needle, ignoreCase = true) }
}

/** What a tap on the FILTER button means (step 215). */
sealed interface LandmarkFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : LandmarkFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : LandmarkFilterTap
}

/**
 * One FILTER tap, gated (step 215): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole list
 * returns — the arms' toggle, so clearing never means
 * backspacing a query away. DONE on the keyboard with
 * a blank draft clears the same way
 * ([landmarkFilterApply]).
 */
fun landmarkFilterTap(query: String): LandmarkFilterTap =
    if (query.isBlank()) LandmarkFilterTap.OpenKeyboard else LandmarkFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 215): the
 * draft trimmed, capped at [LANDMARK_FILTER_MAX_LENGTH]
 * — a blank draft applies blank, which is the clear.
 */
fun landmarkFilterApply(draft: String): String =
    draft.trim().take(LANDMARK_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 215) —
 * the query and the match count against the whole
 * list; a blank query (the clear) reads empty.
 */
fun landmarkFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * The landmark picker's title (step 215): "LANDMARKS",
 * with the page when there is more than one — the
 * step-21 shape, unchanged unfiltered. Filtered, the
 * count is matches against the whole list —
 * "LANDMARKS (3/40)" — even at zero matches, and the
 * page rides after it when the matches run past one.
 */
fun landmarkTitle(
    listedCount: Int,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    totalCount: Int = listedCount,
): String {
    val count = if (filterQuery.isNotBlank()) " ($listedCount/$totalCount)" else ""
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "LANDMARKS$count$paging"
}

/**
 * M6 parity, step 77 — create a landmark at the wearer's
 * current position from VR (docs/M6-LANDMARK-CREATE.md).
 *
 * Pure Kotlin, no Android imports: the create arm for the
 * landmark picker. Creating a landmark is not destructive —
 * the grid creates it on `CreateInventoryItem` (Low 305,
 * Type = AT_LANDMARK, InvType = IT_LANDMARK, into the
 * Landmarks folder — the base's `ViewerSession
 * .createLandmark`, Lumiya's DoCreateNewLandmark) — but the
 * landmark is born at the wearer's feet with a name the
 * wearer typed, so the view still never creates on a single
 * tap. NEW LANDMARK arms the picker and opens the VR
 * keyboard for the name, prefilled with the current region
 * name (the stock viewer's own default for a new landmark);
 * DONE on the keyboard returns to the picker with the draft
 * standing, and a tap on NEW LANDMARK applies it. A tap on
 * NEW LANDMARK with a blank draft re-opens the keyboard
 * instead of sending a packet the grid would reject — a
 * blank name can be fixed in place — and BACK clears the
 * draft and disarms (the picker closes, so there is no
 * re-edit path here, unlike the inventory view's NEW
 * FOLDER). A tap on a landmark row while the arm is latched
 * abandons the create — the arm drops and the draft clears,
 * then the tap proceeds as a teleport — so a standing draft
 * can never fire later by surprise. Closing the picker or a
 * fresh login disarms outright.
 *
 * The model only arms and validates. The send lives on the
 * region connect (`RegionConnect.createLandmark`), and the
 * local record takes no echo — the landmark's id is
 * sim-assigned, so the activity re-fetches the Landmarks
 * folder after a successful send (the step-44 copy rule)
 * instead of inventing an id.
 *
 * Honesty rules, all harness-checked:
 * - The arm is the only state here: the draft lives on the
 *   activity with the keyboard cursor (the rename draft's
 *   pattern), so the keyboard can type it while the arm
 *   says the picker is creating.
 * - A blank draft cannot be sent — it is refused with the
 *   reason on the status line instead of a packet the grid
 *   would reject. A name that duplicates a landmark the
 *   wearer already has is NOT refused: the grid permits
 *   same-name landmarks, and inventing a refusal would lie
 *   about the grid.
 * - The draft never exceeds the viewer's 63-character name
 *   cap: the activity trims it as it is typed, so the name
 *   the wearer sees is the name the grid gets — and the
 *   trunk builder truncates to 63 as well, so a long name
 *   can never overrun the packet either way.
 * - Arming and validating are one immutable value: the loop
 *   thread holds it in one var, so one write swaps the
 *   whole arm — no torn reads.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The viewer-side cap on a landmark's name — the create builder takes 63, and the folder create takes the same. */
const val LANDMARK_NAME_MAX_LENGTH: Int = 63

/**
 * The create arm: whether NEW LANDMARK is latched. An
 * immutable value; [EMPTY] is disarmed, the fresh-login
 * state. The draft itself lives on the activity with the
 * keyboard cursor (the rename draft's pattern), so the
 * keyboard can type it while the arm says the picker is
 * creating.
 */
data class LandmarkCreate(
    val armed: Boolean = false,
) {
    companion object {
        val EMPTY: LandmarkCreate = LandmarkCreate()
    }

    /**
     * The NEW LANDMARK button: latch the arm, or drop it — a
     * re-arm never carries a stale draft, because the
     * activity clears the draft whenever it disarms.
     */
    fun toggleArmed(): LandmarkCreate =
        LandmarkCreate(armed = !armed)

    /** Drop the arm outright — closing the picker, a fresh login, a row tap. */
    fun disarm(): LandmarkCreate = EMPTY
}

/**
 * The refusal for a landmark draft that cannot be sent, or
 * null when it can: a blank name is refused — the grid would
 * reject it — and anything else goes. A duplicate name is
 * not a refusal: the grid permits same-name landmarks.
 */
fun validateLandmarkName(name: String): String? = when {
    name.isBlank() -> "NAME CANNOT BE BLANK"
    else -> null
}
