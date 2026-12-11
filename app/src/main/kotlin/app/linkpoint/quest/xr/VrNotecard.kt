package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryItem

/**
 * M6 parity, step 176 — read a notecard from the inventory
 * view (docs/M6-NOTECARD.md).
 *
 * Pure Kotlin, no Android imports: the model behind the
 * notecard reader. A tap on a notecard row in the inventory
 * view opens the card's text on the same quad panel instead
 * of answering "NOT WEARABLE" — the one inventory kind the
 * wear branches never claimed. The text arrives over the
 * region's `ViewerAsset` capability ([NotecardFetch]) and
 * pages front-to-back, nine wrapped lines a page — the
 * list's nine rows, the same area the inventory list uses
 * — so a long card reads like a book, not like a log: page
 * 0 is the card's first lines, and NEXT walks forward
 * through it. That is the opposite of the chat scrollback
 * (step 156), whose page 0 is the newest — a conversation
 * grows at the end, a notecard does not — so this file
 * carries its own forward paging instead of reusing
 * [chatPageRows].
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The notecard asset type — the trunk's `Models.kt` table (0 texture, 1 sound, 3 landmark, 5 clothing, 6 object, 7 notecard, 10 script, 13 body part, 20 animation, 21 gesture, 49 mesh). */
const val NOTECARD_ASSET_TYPE: Int = 7

/** Whether [item] is a notecard — the tap that opens the reader instead of the wear dispatch. */
fun isNotecardItem(item: InventoryItem): Boolean = item.assetType == NOTECARD_ASSET_TYPE

/** How many wrapped lines one notecard page holds — the list's nine rows. */
const val NOTECARD_PAGE_LINES: Int = 9

/**
 * The wrap width for [width]×[height] panel pixels — the
 * renderer's own math, shared so the paging never wraps at
 * a different width than the draw: the list area's width
 * over the line type's six pixels per character.
 */
fun notecardMaxChars(width: Int, height: Int): Int {
    val lineScale = pxScale(2, height)
    val lw = (ImPanelLayout.threadArea.w * width).toInt()
    return maxOf(1, lw / (6 * lineScale))
}

/**
 * The card's text as wrapped lines at [maxChars] columns —
 * the script dialog's wrapper ([wrapDialogMessage]), so a
 * card's own line breaks stand and a long word hard-splits
 * instead of overflowing the panel. A blank card wraps to
 * nothing, never to one empty line: the panel draws its
 * "EMPTY NOTECARD" hint for it, the inventory's "EMPTY
 * FOLDER" idiom.
 */
fun notecardLines(text: String, maxChars: Int): List<String> {
    if (text.isBlank()) return emptyList()
    return wrapDialogMessage(text, maxChars)
}

/**
 * How many pages [totalLines] wrapped lines hold — at
 * least one, so an empty card still has its first page,
 * and nine lines fit on one page (the tenth line is what
 * opens the second).
 */
fun notecardPageCount(totalLines: Int): Int =
    maxOf(1, (maxOf(0, totalLines) + NOTECARD_PAGE_LINES - 1) / NOTECARD_PAGE_LINES)

/**
 * The lines on [page] of [lines] — page 0 is the card's
 * first page, in order, so a twelve-line card reads page 0
 * as lines 0..8 and page 1 as lines 9..11. A page past
 * either end clamps to the nearest real page, never reads
 * past the list, and an empty card reads empty on every
 * page.
 */
fun notecardPageRows(lines: List<String>, page: Int): List<String> {
    val count = notecardPageCount(lines.size)
    val clamped = page.coerceIn(0, count - 1)
    return lines.drop(clamped * NOTECARD_PAGE_LINES).take(NOTECARD_PAGE_LINES)
}

/** One page back — toward page 0, a no-op on the first page (the ledger's pageUp idiom). */
fun notecardPageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/**
 * One page forward — toward the last page, a no-op on the
 * last page (the ledger's pageDown idiom).
 */
fun notecardPageDown(page: Int, totalLines: Int): Int =
    (page + 1).coerceAtMost(notecardPageCount(totalLines) - 1)

/**
 * "PAGE 2/6" — 1-based for the wearer, page 0 being the
 * first. A page past either end reads as the nearest real
 * page, and a page count below one reads as one.
 */
fun notecardPageLabel(page: Int, pageCount: Int): String {
    val count = maxOf(1, pageCount)
    val clamped = page.coerceIn(0, count - 1)
    return "PAGE ${clamped + 1}/$count"
}

/**
 * The reader's title for [name] on [page] of [pageCount]
 * pages — the name alone on a one-page card, with the
 * "(n/m)" suffix when the card pages, the history picker's
 * idiom. A page past either end reads as the nearest real
 * page, and a page count below one reads as one.
 */
fun notecardTitle(
    name: String,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String {
    val count = maxOf(1, pageCount)
    val clamped = page.coerceIn(0, count - 1)
    // Filtered (step 238), the match count against the
    // card's wrapped lines — "(3/40)", even at zero
    // matches — stands before the page, so a filtered
    // card never reads as the whole card.
    val matches = if (filterQuery.isNotBlank()) " ($matchedCount/$listedCount)" else ""
    val pagePart = if (count > 1) " (${clamped + 1}/$count)" else ""
    return "$name$matches$pagePart"
}

/** The longest notecard-filter query the keyboard takes (step 238 — docs/M6-NOTECARD-FILTER.md): the people filter's cap. */
const val NOTECARD_FILTER_MAX_LENGTH: Int = 63

/**
 * The wrapped lines narrowed to [query] (step 238): a
 * blank query is the identity — the whole card, order
 * untouched. Otherwise the query is trimmed and matched
 * case-insensitively as a substring of each displayed
 * wrapped line, so a word narrows to the lines carrying
 * it. The haystack is the wrapped line the panel draws,
 * not the card's logical line: a phrase split across a
 * wrap boundary does not match, the displayed-row rule
 * the other filters keep. Order preserved. Purely
 * local: no wire, no re-fetch of the card — a long card
 * pages nine lines at a time, and this is how the
 * wearer finds a line without paging through all of it.
 */
fun notecardFilter(lines: List<String>, query: String): List<String> {
    val needle = query.trim()
    if (needle.isEmpty()) return lines
    return lines.filter { it.contains(needle, ignoreCase = true) }
}

/** What a tap on the FILTER button means (step 238). */
sealed interface NotecardFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : NotecardFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : NotecardFilterTap
}

/**
 * One FILTER tap, gated (step 238): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole card
 * returns. DONE on the keyboard with a blank draft
 * clears the same way ([notecardFilterApply]).
 */
fun notecardFilterTap(query: String): NotecardFilterTap =
    if (query.isBlank()) NotecardFilterTap.OpenKeyboard
    else NotecardFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 238): the
 * draft trimmed, capped at [NOTECARD_FILTER_MAX_LENGTH]
 * — a blank draft applies blank, which is the clear.
 */
fun notecardFilterApply(draft: String): String =
    draft.trim().take(NOTECARD_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 238) —
 * the query and the match count against the card's
 * wrapped lines; a blank query (the clear) reads empty.
 */
fun notecardFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"
