package app.linkpoint.quest.xr

/**
 * M6 parity, step 156 — chat log scrollback from VR
 * (docs/M6-CHAT-SCROLLBACK.md).
 *
 * Pure Kotlin, no Android imports: the chat view step 2
 * built shows only the newest nine lines of a log capped
 * at fifty ([VrChatLog.panelLines]), so a busy region's
 * earlier lines were unreachable — the wearer could see
 * the latest line on the flat status line but never read
 * back. This file is the paging behind the view: the log
 * pages in eights, page 0 the newest, and the ninth row
 * of the log area carries the paging row (PREV / NEXT +
 * the page label) instead of a ninth line.
 *
 * The page index counts from the newest because the log
 * grows at the end: a new line arriving while the wearer
 * reads an older page shifts that page's slice by one
 * (the slice is always taken from the live log, never
 * cached), and the flat status line still names the
 * latest line, so nothing typed is missed while reading
 * back. Opening the chat view resets to the newest page
 * — the same rule as opening it marking the log read
 * (step 2) — and a fresh login clears the page with the
 * log. New lines never drag the page back to newest on
 * their own: the wearer chose to read back, and the view
 * stays where they put it until they page, close, or
 * log in again.
 *
 * The IM thread view and the group session view share the
 * chat view's renderer ([renderChatPanelPixels]) — from M6
 * step 157 they adopt this file's paging too
 * (docs/M6-IM-GROUP-SCROLLBACK.md): the same eight-line
 * pages, the same ninth-row paging row, the same page 0 is
 * the newest. No new wire rides this step: the lines are
 * already in the logs.
 *
 * Step 260 (docs/M6-CHAT-LOG-WRAP.md) wraps the
 * lines themselves: a line longer than the log area
 * used to clip to its prefix in all three views, so
 * its tail was unreachable even while paging and
 * filtering it. [chatLogWrappedRows] turns the
 * (matched) lines into wrapped rows at the log
 * area's width — the readers' wrapper — and the
 * scrollback pages rows, eight a page, page 0 the
 * newest rows; each row remembers its line, so a
 * tap on any wrapped row still opens that line's
 * speaker. Filter counts stay line counts.
 *
 * Step 240 (docs/M6-CHAT-LOG-FILTER.md) adds the nearby
 * chat log's filter: [chatLogFilter] narrows the log's
 * lines by their displayed text, the readers' shape
 * (steps 238-239) — a fifty-line log pages eight lines
 * at a time, and finding a line meant paging through all
 * of it. Step 241 (docs/M6-IM-GROUP-LOG-FILTER.md) is
 * that step's named follow-on: [imLogFilter] and
 * [groupLogFilter] give the IM thread and group session
 * views the same filter, each view its own query, so a
 * query typed in one conversation never narrows another.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many log lines one scrollback page holds — the ninth row is the paging row. */
const val CHAT_SCROLLBACK_PAGE_LINES: Int = 8

/**
 * How many scrollback pages a log of [totalLines] lines
 * holds — at least one, so an empty log still has its
 * newest page, and a log of exactly eight lines fits on
 * one page (the ninth line is what opens the second).
 */
fun chatPageCount(totalLines: Int): Int =
    maxOf(1, (maxOf(0, totalLines) + CHAT_SCROLLBACK_PAGE_LINES - 1) / CHAT_SCROLLBACK_PAGE_LINES)

/**
 * The lines on [page] of [lines] — page 0 is the newest
 * page, oldest first within the page, so a twelve-line
 * log reads page 0 as lines 4..11 and page 1 as lines
 * 0..3. A page past either end clamps to the nearest
 * real page, never reads past the list, and an empty log
 * reads empty on every page. The paging is over the list,
 * not over chat lines: the IM thread view pages its
 * [ImLine]s and the group session view its [GroupLine]s
 * through this same function (M6 step 157), so the three
 * conversation views can never drift.
 */
fun <T> chatPageRows(lines: List<T>, page: Int): List<T> {
    val count = chatPageCount(lines.size)
    val clamped = page.coerceIn(0, count - 1)
    val fromEnd = clamped * CHAT_SCROLLBACK_PAGE_LINES
    return lines.dropLast(fromEnd).takeLast(CHAT_SCROLLBACK_PAGE_LINES)
}

/** One page newer — toward page 0, a no-op on the newest page (the ledger's pageUp idiom). */
fun chatPageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/**
 * One page older — toward the last page, a no-op on the
 * oldest page (the ledger's pageDown idiom).
 */
fun chatPageDown(page: Int, totalLines: Int): Int =
    (page + 1).coerceAtMost(chatPageCount(totalLines) - 1)

/**
 * "PAGE 2/6" — 1-based for the wearer, page 0 being the
 * newest. A page past either end reads as the nearest
 * real page, and a page count below one reads as one.
 */
fun chatPageLabel(page: Int, pageCount: Int): String {
    val count = maxOf(1, pageCount)
    val clamped = page.coerceIn(0, count - 1)
    return "PAGE ${clamped + 1}/$count"
}

/**
 * The scrollback row's label (step 240): [chatPageLabel],
 * with the filter's match count against the whole log —
 * "(3/50) PAGE 1/1", even at zero matches — standing
 * before it while a query stands, so a filtered log
 * never reads as the whole log. The counts ride this
 * label, not the title: the chat title row is full
 * (GROUPS / OFFERS / SAVE / FRIENDS / IMS around the
 * centred "CHAT"), where the row's label band is not.
 */
/** One wrapped row of a conversation log (step 260): [text] as drawn, [lineIndex] the line it came from in the (matched) list it was wrapped from — a long line owns several rows, every one of them tapping back to the same line. */
data class ChatLogRow(val text: String, val lineIndex: Int) {
    // M6 step 522: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "ChatLogRow(text=<redacted>, lineIndex=$lineIndex)"
}

/**
 * The (matched) [lines] as wrapped rows at [maxChars]
 * columns (step 260) — the script dialog's wrapper
 * ([wrapDialogMessage]), so a line's own breaks stand
 * and a long word hard-splits instead of clipping.
 * Order preserved, newest last, so the scrollback
 * pages the rows newest-first exactly as it paged
 * the lines. A blank line still owns one empty row,
 * never nothing, so rows and lines never drift.
 */
fun <T> chatLogWrappedRows(
    lines: List<T>,
    maxChars: Int,
    describe: (T) -> String,
): List<ChatLogRow> =
    lines.flatMapIndexed { index, line ->
        wrapDialogMessage(describe(line), maxChars).map { ChatLogRow(it, index) }
    }

fun chatScrollbackLabel(
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    totalCount: Int = 0,
): String {
    val matches = if (filterQuery.isNotBlank()) "($matchedCount/$totalCount) " else ""
    return "$matches${chatPageLabel(page, pageCount)}"
}

/** The longest chat-log-filter query the keyboard takes (step 240 — docs/M6-CHAT-LOG-FILTER.md): the readers' cap. */
const val CHAT_LOG_FILTER_MAX_LENGTH: Int = 63

/**
 * The log's lines narrowed to [query] (step 240): a
 * blank query is the identity — the whole log, order
 * untouched. Otherwise the query is trimmed and matched
 * case-insensitively as a substring of each line's
 * displayed text ([ChatLine.describe] — sender, kind
 * word and text as the panel draws them), so a name or
 * a word narrows to the lines carrying it. The sender's
 * id is never a haystack. Order preserved, newest last
 * as the log holds them, so the scrollback pages the
 * matches newest-first exactly as it pages the log.
 * Purely local: no wire, no re-fetch — a fifty-line log
 * pages eight lines at a time, and this is how the
 * wearer finds a line without paging through all of it.
 */
fun chatLogFilter(lines: List<ChatLine>, query: String): List<ChatLine> {
    val needle = query.trim()
    if (needle.isEmpty()) return lines
    return lines.filter { it.describe().contains(needle, ignoreCase = true) }
}

/** What a tap on the FILTER button means (step 240). */
sealed interface ChatLogFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : ChatLogFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : ChatLogFilterTap
}

/**
 * One FILTER tap, gated (step 240): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole log returns.
 * DONE on the keyboard with a blank draft clears the
 * same way ([chatLogFilterApply]).
 */
fun chatLogFilterTap(query: String): ChatLogFilterTap =
    if (query.isBlank()) ChatLogFilterTap.OpenKeyboard
    else ChatLogFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 240): the
 * draft trimmed, capped at [CHAT_LOG_FILTER_MAX_LENGTH]
 * — a blank draft applies blank, which is the clear.
 */
fun chatLogFilterApply(draft: String): String =
    draft.trim().take(CHAT_LOG_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 240) —
 * the query and the match count against the whole log;
 * a blank query (the clear) reads empty.
 */
fun chatLogFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/** The longest IM-log-filter query the keyboard takes (step 241 — docs/M6-IM-GROUP-LOG-FILTER.md): the chat log's cap. */
const val IM_LOG_FILTER_MAX_LENGTH: Int = 63

/**
 * The thread's lines narrowed to [query] (step 241):
 * step 240's shape on the IM thread view — a blank
 * query is the identity, otherwise the query is
 * trimmed and matched case-insensitively as a substring
 * of each line's displayed text ([ImLine.describe] —
 * sender and text as the panel draws them). The peer's
 * id is never a haystack (a line does not even carry
 * it). Order preserved, newest last, so the scrollback
 * pages the matches newest-first exactly as it pages
 * the thread. Purely local: no wire, no re-fetch.
 */
fun imLogFilter(lines: List<ImLine>, query: String): List<ImLine> {
    val needle = query.trim()
    if (needle.isEmpty()) return lines
    return lines.filter { it.describe().contains(needle, ignoreCase = true) }
}

/** What a tap on the thread view's FILTER button means (step 241). */
sealed interface ImLogFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : ImLogFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : ImLogFilterTap
}

/**
 * One FILTER tap, gated (step 241): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole thread
 * returns. DONE on the keyboard with a blank draft
 * clears the same way ([imLogFilterApply]).
 */
fun imLogFilterTap(query: String): ImLogFilterTap =
    if (query.isBlank()) ImLogFilterTap.OpenKeyboard
    else ImLogFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 241): the
 * draft trimmed, capped at [IM_LOG_FILTER_MAX_LENGTH]
 * — a blank draft applies blank, which is the clear.
 */
fun imLogFilterApply(draft: String): String =
    draft.trim().take(IM_LOG_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 241) —
 * the query and the match count against the whole
 * thread; a blank query (the clear) reads empty.
 */
fun imLogFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/** The longest group-log-filter query the keyboard takes (step 241 — docs/M6-IM-GROUP-LOG-FILTER.md): the chat log's cap. */
const val GROUP_LOG_FILTER_MAX_LENGTH: Int = 63

/**
 * The session's lines narrowed to [query] (step 241):
 * step 240's shape on the group session view — a blank
 * query is the identity, otherwise the query is
 * trimmed and matched case-insensitively as a substring
 * of each line's displayed text ([GroupLine.describe]
 * — sender and text as the panel draws them). The
 * sender's agent id and the session / group ids are
 * never haystacks, and neither is the group's name:
 * only the lines as drawn. Order preserved, newest
 * last, so the scrollback pages the matches
 * newest-first exactly as it pages the session.
 * Purely local: no wire, no re-fetch.
 */
fun groupLogFilter(lines: List<GroupLine>, query: String): List<GroupLine> {
    val needle = query.trim()
    if (needle.isEmpty()) return lines
    return lines.filter { it.describe().contains(needle, ignoreCase = true) }
}

/** What a tap on the session view's FILTER button means (step 241). */
sealed interface GroupLogFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : GroupLogFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : GroupLogFilterTap
}

/**
 * One FILTER tap, gated (step 241): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole session
 * returns. DONE on the keyboard with a blank draft
 * clears the same way ([groupLogFilterApply]).
 */
fun groupLogFilterTap(query: String): GroupLogFilterTap =
    if (query.isBlank()) GroupLogFilterTap.OpenKeyboard
    else GroupLogFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 241): the
 * draft trimmed, capped at [GROUP_LOG_FILTER_MAX_LENGTH]
 * — a blank draft applies blank, which is the clear.
 */
fun groupLogFilterApply(draft: String): String =
    draft.trim().take(GROUP_LOG_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 241) —
 * the query and the match count against the whole
 * session; a blank query (the clear) reads empty.
 */
fun groupLogFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"
