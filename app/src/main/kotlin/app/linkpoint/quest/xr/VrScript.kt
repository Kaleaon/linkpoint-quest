package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryItem
import app.linkpoint.core.model.ScriptRunStatus
import java.util.UUID

/**
 * M6 parity, step 177 — read an LSL script from the
 * inventory view (docs/M6-SCRIPT.md).
 *
 * Pure Kotlin, no Android imports: the model behind the
 * script reader. A tap on a script row in the inventory
 * view opens the script's source on the same quad panel
 * instead of answering "NOT WEARABLE" — the one inventory
 * kind the wear branches never claimed after the notecard
 * (step 176). The source arrives over the region's
 * `ViewerAsset` capability ([ScriptFetch]) and pages
 * front-to-back, nine wrapped lines a page — the list's
 * nine rows, the same area the inventory list uses — so a
 * long script reads like a book, not like a log: page 0 is
 * the script's first lines, and NEXT walks forward
 * through it. That is the notecard reader's shape exactly
 * (its own forward paging, not the chat scrollback's
 * newest-first `chatPageRows`), so this file carries the
 * same paging in script names rather than sharing the
 * notecard's — each reader stays self-contained, the
 * codebase's per-feature idiom.
 *
 * Step 190 (docs/M6-SCRIPT-RUNNING.md) adds the badge:
 * [scriptRunBadge] turns the grid's `ScriptRunningReply`
 * for the open script into the "RUNNING" / "STOPPED"
 * line the panel draws — null while no answer stands, so
 * an inventory script (no object runs it) never reads as
 * stopped.
 *
 * Step 191 (docs/M6-SCRIPT-TOGGLE.md) adds the toggle:
 * [scriptRunToggleLabel] / [scriptRunToggleTarget] turn
 * the same answer into the START / STOP button beside the
 * badge — the editor chunk's first piece, riding the
 * vendored `SetScriptRunning` (Low 244). No answer, no
 * toggle: unknown is never guessed at, so the button
 * draws only once the grid has answered.
 *
 * Step 192 (docs/M6-SCRIPT-RESET.md) adds the reset:
 * [scriptResetAvailable] says whether the open script
 * lives in an object — the only scripts that can be
 * reset, since no object runs an inventory script — and
 * the RESET button rides the vendored `ScriptReset`
 * (Low 246). A reset needs no known running state, so
 * the button draws as soon as the object stands, before
 * the running answer lands; the re-asked running answer
 * is the confirmation, never the send.
 *
 * Step 239 (docs/M6-SCRIPT-FILTER.md) adds the filter:
 * [scriptFilter] narrows the wrapped lines by their
 * displayed text, the notecard filter's shape (step
 * 238) — a long script pages nine lines at a time, and
 * finding a line meant paging through all of it.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The script asset type — the trunk's `Models.kt` table (0 texture, 1 sound, 3 landmark, 5 clothing, 6 object, 7 notecard, 10 script, 13 body part, 20 animation, 21 gesture, 49 mesh). */
const val SCRIPT_ASSET_TYPE: Int = 10

/** Whether [item] is an LSL script — the tap that opens the reader instead of the wear dispatch. */
fun isScriptItem(item: InventoryItem): Boolean = item.assetType == SCRIPT_ASSET_TYPE

/**
 * The running-state badge for the script reader (M6 step
 * 190 — docs/M6-SCRIPT-RUNNING.md): the grid's answer to
 * the `GetScriptRunning` this open asked for, as the panel
 * draws it. Null while no answer stands — the script came
 * from our inventory, where no object runs it, or the reply
 * has not landed yet — so the reader draws no badge at all:
 * unknown is never shown as stopped. A running script reads
 * "RUNNING", a stopped one "STOPPED", and a mono-compiled
 * one carries " (MONO)" — the reply's own bit, which is why
 * the badge names it: a scripter deciding whether to reset
 * a script wants to know which runtime it runs under.
 */
fun scriptRunBadge(status: ScriptRunStatus?): String? {
    if (status == null) return null
    val state = if (status.running) "RUNNING" else "STOPPED"
    return if (status.mono) "$state (MONO)" else state
}

/**
 * The start / stop button's label for the script reader
 * (M6 step 191 — docs/M6-SCRIPT-TOGGLE.md): the opposite
 * of the grid's answer — "STOP" while the script runs,
 * "START" while it is stopped. Null while no answer
 * stands, so the panel draws no button at all: a toggle
 * with no known state would be a guess at which way to
 * flip, and the reader never guesses. The mono bit does
 * not ride the label — the badge beside it already names
 * it.
 */
fun scriptRunToggleLabel(status: ScriptRunStatus?): String? {
    if (status == null) return null
    return if (status.running) "STOP" else "START"
}

/**
 * The running value the toggle sends (M6 step 191 —
 * docs/M6-SCRIPT-TOGGLE.md): the opposite of the grid's
 * answer — false while the script runs, true while it is
 * stopped. Null while no answer stands, so the activity
 * sends nothing: the send needs a known current state to
 * flip from. A tap before the reply lands re-sends the
 * same target — the state has not moved yet — so a
 * double-tap can never flip-flop the script.
 */
fun scriptRunToggleTarget(status: ScriptRunStatus?): Boolean? {
    if (status == null) return null
    return !status.running
}

/**
 * Whether the open script can be reset (M6 step 192 —
 * docs/M6-SCRIPT-RESET.md): true exactly when the script
 * lives in an object — [objectId] stands. An inventory
 * script has no object running it, so there is nothing to
 * reset, and the reader draws no RESET button for it. A
 * reset needs no known running state — unlike the toggle,
 * which must know which way to flip — so the button draws
 * as soon as the object stands, before the running answer
 * lands.
 */
fun scriptResetAvailable(objectId: UUID?): Boolean = objectId != null

/** How many wrapped lines one script page holds — the list's nine rows. */
const val SCRIPT_PAGE_LINES: Int = 9

/**
 * The wrap width for [width]×[height] panel pixels — the
 * renderer's own math, shared so the paging never wraps at
 * a different width than the draw: the list area's width
 * over the line type's six pixels per character.
 */
fun scriptMaxChars(width: Int, height: Int): Int {
    val lineScale = pxScale(2, height)
    val lw = (ImPanelLayout.threadArea.w * width).toInt()
    return maxOf(1, lw / (6 * lineScale))
}

/**
 * The script's source as wrapped lines at [maxChars]
 * columns — the script dialog's wrapper
 * ([wrapDialogMessage]), so a script's own line breaks
 * stand and a long line hard-splits instead of overflowing
 * the panel. A blank script wraps to nothing, never to one
 * empty line: the panel draws its "EMPTY SCRIPT" hint for
 * it, the inventory's "EMPTY FOLDER" idiom.
 */
fun scriptLines(text: String, maxChars: Int): List<String> {
    if (text.isBlank()) return emptyList()
    return wrapDialogMessage(text, maxChars)
}

/**
 * How many pages [totalLines] wrapped lines hold — at
 * least one, so an empty script still has its first page,
 * and nine lines fit on one page (the tenth line is what
 * opens the second).
 */
fun scriptPageCount(totalLines: Int): Int =
    maxOf(1, (maxOf(0, totalLines) + SCRIPT_PAGE_LINES - 1) / SCRIPT_PAGE_LINES)

/**
 * The lines on [page] of [lines] — page 0 is the script's
 * first page, in order, so a twelve-line script reads page
 * 0 as lines 0..8 and page 1 as lines 9..11. A page past
 * either end clamps to the nearest real page, never reads
 * past the list, and an empty script reads empty on every
 * page.
 */
fun scriptPageRows(lines: List<String>, page: Int): List<String> {
    val count = scriptPageCount(lines.size)
    val clamped = page.coerceIn(0, count - 1)
    return lines.drop(clamped * SCRIPT_PAGE_LINES).take(SCRIPT_PAGE_LINES)
}

/** One page back — toward page 0, a no-op on the first page (the ledger's pageUp idiom). */
fun scriptPageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/**
 * One page forward — toward the last page, a no-op on
 * the last page (the ledger's pageDown idiom).
 */
fun scriptPageDown(page: Int, totalLines: Int): Int =
    (page + 1).coerceAtMost(scriptPageCount(totalLines) - 1)

/**
 * "PAGE 2/6" — 1-based for the wearer, page 0 being the
 * first. A page past either end reads as the nearest real
 * page, and a page count below one reads as one.
 */
fun scriptPageLabel(page: Int, pageCount: Int): String {
    val count = maxOf(1, pageCount)
    val clamped = page.coerceIn(0, count - 1)
    return "PAGE ${clamped + 1}/$count"
}

/**
 * The reader's title for [name] on [page] of [pageCount]
 * pages — the name alone on a one-page script, with the
 * "(n/m)" suffix when the script pages, the history
 * picker's idiom. A page past either end reads as the
 * nearest real page, and a page count below one reads as
 * one.
 */
fun scriptTitle(
    name: String,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String {
    val count = maxOf(1, pageCount)
    val clamped = page.coerceIn(0, count - 1)
    // Filtered (step 239), the match count against the
    // script's wrapped lines — "(3/40)", even at zero
    // matches — stands before the page, so a filtered
    // script never reads as the whole script.
    val matches = if (filterQuery.isNotBlank()) " ($matchedCount/$listedCount)" else ""
    val pagePart = if (count > 1) " (${clamped + 1}/$count)" else ""
    return "$name$matches$pagePart"
}

/** The longest script-filter query the keyboard takes (step 239 — docs/M6-SCRIPT-FILTER.md): the notecard filter's cap. */
const val SCRIPT_FILTER_MAX_LENGTH: Int = 63

/**
 * The wrapped lines narrowed to [query] (step 239): a
 * blank query is the identity — the whole script, order
 * untouched. Otherwise the query is trimmed and matched
 * case-insensitively as a substring of each displayed
 * wrapped line, so a word narrows to the lines carrying
 * it. The haystack is the wrapped line the panel draws,
 * not the script's logical line: a phrase split across
 * a wrap boundary does not match, the displayed-row
 * rule the other filters keep. Order preserved. Purely
 * local: no wire, no re-fetch of the script — a long
 * script pages nine lines at a time, and this is how
 * the wearer finds a line without paging through all
 * of it.
 */
fun scriptFilter(lines: List<String>, query: String): List<String> {
    val needle = query.trim()
    if (needle.isEmpty()) return lines
    return lines.filter { it.contains(needle, ignoreCase = true) }
}

/** What a tap on the FILTER button means (step 239). */
sealed interface ScriptFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : ScriptFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : ScriptFilterTap
}

/**
 * One FILTER tap, gated (step 239): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole script
 * returns. DONE on the keyboard with a blank draft
 * clears the same way ([scriptFilterApply]).
 */
fun scriptFilterTap(query: String): ScriptFilterTap =
    if (query.isBlank()) ScriptFilterTap.OpenKeyboard
    else ScriptFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 239): the
 * draft trimmed, capped at [SCRIPT_FILTER_MAX_LENGTH]
 * — a blank draft applies blank, which is the clear.
 */
fun scriptFilterApply(draft: String): String =
    draft.trim().take(SCRIPT_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 239) —
 * the query and the match count against the script's
 * wrapped lines; a blank query (the clear) reads empty.
 */
fun scriptFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"
