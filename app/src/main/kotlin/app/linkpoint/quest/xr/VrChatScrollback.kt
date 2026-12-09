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
