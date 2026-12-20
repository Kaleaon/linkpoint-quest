package app.linkpoint.quest.xr

import kotlin.math.roundToInt

/**
 * M6 parity, step 60 — teleport history (docs/M6-TELEPORT-HISTORY.md):
 * the destinations the wearer actually arrived at, newest
 * first, so a place already visited is one tap away instead
 * of a retyped region name.
 *
 * Pure Kotlin, no Android imports: the history is a record
 * of arrivals, not of requests. An entry joins only when a
 * teleport lands — TeleportLocal for a same-region move, the
 * TeleportFinish re-enter for a cross-region one — so a
 * lookup that found no region, a timed-out lookup, a failed
 * teleport, or a request that never went out can never
 * pollute it (the flat viewer's world-map history had
 * exactly that pollution bug: failed lookups landing in
 * the history — here the record is written at the arrival,
 * never at the send). A region crossing is not a teleport
 * and is not recorded; the login region is not a teleport
 * either, so neither joins the list.
 *
 * The coordinates are whole metres, rounded at record time:
 * the simulator lands within centimetres of the asked spot,
 * and the form the row refills takes whole numbers — a row
 * that refilled with 128.37 would parse, but the wearer
 * reads metres, not centimetres. The region name is kept
 * as the grid sent it; the row renders uppercased like
 * every other panel row, and the lookup matches
 * case-insensitively when the form is sent again.
 *
 * The history is this login's record, like the offer /
 * friend / lure logs: it clears on a fresh login, and it
 * is never persisted — a destination the wearer wants to
 * keep is a landmark, and the landmark picker is the place
 * for those.
 *
 * CORRECTION (M6 step 163 — docs/M6-TELEPORT-HISTORY-PERSIST.md):
 * the history persists per account across logins now, the
 * step-153 / 154 / 162 shape — the fresh-login clear above
 * is replaced by a restore from the per-account store, so a
 * returning account's history picker reaches back past this
 * login. The landmark picker stays the keep-forever route;
 * the history still caps at 20 and still drops the oldest.
 *
 * CORRECTION (M6 step 175 — docs/M6-TELEPORT-HISTORY-EXPORT.md):
 * each arrival now carries its arrival time, so the history
 * can leave the headset as plain text on the step-160/161/174
 * export model. The time is stamped at record time and rides
 * the store as a fifth field; a line restored from a store
 * written before this step reads with no time (0) and exports
 * as "[unknown]", never a stamped time it did not observe.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many arrived-at destinations the history keeps — the lure log's cap. */
const val TELEPORT_HISTORY_CAP: Int = 20

/** How many history rows the picker shows per page — the list layout's nine rows. */
const val TELEPORT_HISTORY_VISIBLE_ROWS: Int = 9

/** One arrived-at destination: the region name as the grid sent it + the landed spot, in whole metres. */
data class TeleportHistoryEntry(
    val region: String,
    val x: Int,
    val y: Int,
    val z: Int,
    /**
     * The arrival's epoch time in milliseconds — stamped at
     * record time (M6 step 175), so the export can date the
     * line. 0 is an undated entry: one restored from a store
     * written before step 175, which carried no time.
     */
    val atEpochMs: Long = 0L,
) {
    // The visited region never rides a
    // toString (M6 step 511).
    override fun toString(): String =
        "TeleportHistoryEntry(region=<redacted>, " +
            "x=$x, y=$y, z=$z, atEpochMs=$atEpochMs)"

    /** The row's text: the region, then the spot — "Ahern - 128, 128, 30". */
    val label: String get() = "$region - $x, $y, $z"

    /** The teleport form this row refills — the region + the three coordinates, carets at the end. */
    fun form(): TeleportForm {
        val xText = x.toString()
        val yText = y.toString()
        val zText = z.toString()
        return TeleportForm(
            region = region,
            regionCursor = region.length,
            x = xText,
            xCursor = xText.length,
            y = yText,
            yCursor = yText.length,
            z = zText,
            zCursor = zText.length,
        )
    }
}

/**
 * The teleport history: the arrived-at destinations,
 * newest first. [EMPTY] is the fresh-login state.
 */
data class TeleportHistory(
    val entries: List<TeleportHistoryEntry> = emptyList(),
) {
    // The visited destinations never ride
    // a toString (M6 step 511).
    override fun toString(): String =
        "TeleportHistory(entries=<redacted:${entries.size}>)"

    companion object {
        val EMPTY: TeleportHistory = TeleportHistory()
    }

    /**
     * The history with one more arrival recorded — or
     * unchanged when there is nothing to record: a blank
     * region (the grid never named where we landed) or a
     * position that is not three finite numbers (a short
     * or NaN wire read) records nothing, never a guessed
     * destination. The newest arrival goes first; an
     * arrival at a destination already on the list moves
     * it to the top instead of duplicating it (the region
     * matches case-insensitively — "Ahern" and "AHERN"
     * are the same region — and the coordinates must
     * match exactly, so the same region at a different
     * spot is a different row); the cap drops the oldest.
     * A re-arrival re-stamps the time — the newest arrival
     * is the one the export dates (M6 step 175) — and
     * [nowMs] defaults to the clock so the call sites at
     * the arrivals need no argument; the restore passes
     * the stored time so a restored entry keeps the time
     * it was recorded with, never the restore's.
     */
    fun withArrival(region: String, position: FloatArray, nowMs: Long = System.currentTimeMillis()): TeleportHistory {
        if (region.isBlank()) return this
        if (position.size != 3) return this
        if (!position.all { it.isFinite() }) return this
        // M6 step 569: a component no Int
        // can name records nothing —
        // roundToInt() saturated it to
        // Int.MAX_VALUE / MIN_VALUE, a
        // destination the arrival never
        // named that the picker then
        // refilled the teleport form with
        // (docs/M6-FLOAT-INT-SATURATION.md).
        if (!position.all { it >= -2147483648f && it < 2147483648f }) return this
        val entry = TeleportHistoryEntry(
            region = region,
            x = position[0].roundToInt(),
            y = position[1].roundToInt(),
            z = position[2].roundToInt(),
            atEpochMs = nowMs,
        )
        val kept = entries.filterNot {
            it.region.equals(entry.region, ignoreCase = true) &&
                it.x == entry.x && it.y == entry.y && it.z == entry.z
        }
        return TeleportHistory((listOf(entry) + kept).take(TELEPORT_HISTORY_CAP))
    }

    /** The entries as the picker lists them — newest first. */
    fun listedEntries(): List<TeleportHistoryEntry> = entries
}

/** The history picker's page count over the entries — 1 page for up to 9 arrivals. */
fun teleportHistoryPageCount(entries: List<TeleportHistoryEntry>): Int {
    val count = (entries.size + TELEPORT_HISTORY_VISIBLE_ROWS - 1) / TELEPORT_HISTORY_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The entries on one page — the page clamped into range,
 * so a stale page (a picker left open across a fresh login
 * that cleared the list, or a tap racing a page turn)
 * never reads past the list. A negative page reads as the
 * first, one past the end as the last.
 */
fun teleportHistoryPageRows(entries: List<TeleportHistoryEntry>, page: Int): List<TeleportHistoryEntry> {
    val count = teleportHistoryPageCount(entries)
    val safe = page.coerceIn(0, count - 1)
    val from = safe * TELEPORT_HISTORY_VISIBLE_ROWS
    val to = minOf(from + TELEPORT_HISTORY_VISIBLE_ROWS, entries.size)
    return entries.subList(from, to)
}

/** One page back (step 216) — a no-op on the first page. */
fun teleportHistoryPageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/** One page forward (step 216) — a no-op on the last page. */
fun teleportHistoryPageDown(page: Int, entryCount: Int): Int {
    val count = maxOf(
        1,
        (entryCount + TELEPORT_HISTORY_VISIBLE_ROWS - 1) / TELEPORT_HISTORY_VISIBLE_ROWS,
    )
    return (page + 1).coerceAtMost(count - 1)
}

/**
 * The longest teleport-history-filter query the keyboard
 * takes (step 216 — docs/M6-TELEPORT-HISTORY-FILTER.md):
 * the landmark filter's cap.
 */
const val TELEPORT_HISTORY_FILTER_MAX_LENGTH: Int = 63

/**
 * The history narrowed to [query] (step 216): paging
 * already walked the arrivals nine rows at a time
 * (step 60), but a wearer at the cap still paged to
 * find one. A blank query is the identity — the whole
 * history, newest-first order untouched. Otherwise the
 * query is trimmed and matched case-insensitively as a
 * substring of the row's label — region and coordinates
 * exactly as the wearer sees them ("Ahern - 128, 128,
 * 30"), so a region name narrows and a coordinate
 * fragment narrows too. The arrival time is never a
 * haystack: the row does not show it, and a date or
 * epoch query matches nothing. Order preserved.
 * Purely local: no wire, no re-fetch, and an arrival
 * landing under a standing query is narrowed the same
 * way.
 */
fun teleportHistoryFilter(
    entries: List<TeleportHistoryEntry>,
    query: String,
): List<TeleportHistoryEntry> {
    val needle = query.trim()
    if (needle.isEmpty()) return entries
    return entries.filter { it.label.contains(needle, ignoreCase = true) }
}

/** What a tap on the FILTER button means (step 216). */
sealed interface TeleportHistoryFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : TeleportHistoryFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : TeleportHistoryFilterTap
}

/**
 * One FILTER tap, gated (step 216): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole history
 * returns — the arms' toggle, so clearing never means
 * backspacing a query away. DONE on the keyboard with
 * a blank draft clears the same way
 * ([teleportHistoryFilterApply]).
 */
fun teleportHistoryFilterTap(query: String): TeleportHistoryFilterTap =
    if (query.isBlank()) TeleportHistoryFilterTap.OpenKeyboard
    else TeleportHistoryFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 216): the
 * draft trimmed, capped at
 * [TELEPORT_HISTORY_FILTER_MAX_LENGTH] — a blank draft
 * applies blank, which is the clear.
 */
fun teleportHistoryFilterApply(draft: String): String =
    draft.trim().take(TELEPORT_HISTORY_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 216) —
 * the query and the match count against the whole
 * history; a blank query (the clear) reads empty.
 */
fun teleportHistoryFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * The history picker's title (step 216): "TELEPORT
 * HISTORY", with the page when there is more than one
 * — the step-60 shape, unchanged unfiltered. Filtered,
 * the count is matches against the whole history —
 * "TELEPORT HISTORY (3/20)" — even at zero matches,
 * and the page rides after it when the matches run
 * past one. The longest form, "(20/20) (3/3)", is 30
 * characters — inside the title's 42-character clip at
 * 1024 wide, so nothing truncates.
 */
fun teleportHistoryTitle(
    listedCount: Int,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    totalCount: Int = listedCount,
): String {
    val count = if (filterQuery.isNotBlank()) " ($listedCount/$totalCount)" else ""
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "TELEPORT HISTORY$count$paging"
}
