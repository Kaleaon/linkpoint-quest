package app.linkpoint.quest.xr

import app.linkpoint.core.model.GroupTitleChoice
import app.linkpoint.core.net.Incoming
import java.util.UUID
import kotlin.math.max

/**
 * M6 parity, step 134 — a group's titles from VR
 * (docs/M6-GROUP-TITLE.md).
 *
 * Pure Kotlin, no Android imports: our titles in a group,
 * as the grid last gave them in GroupTitlesReply (Low
 * 376) answering our GroupTitlesRequest (Low 375). The
 * wire is the vendored trunk's
 * (`Messages.groupTitlesRequest` + the
 * `GroupTitlesData` decode + the `GroupTitleChoice`
 * model), ported field-for-field from linkpoint-base —
 * the android trunk carries none of the three ids, so
 * docs/SEAM.md records the divergence. The title list is
 * the grid's latest list, wholesale per group, the base's
 * `groupStore.titleChoices` shape: each reply replaces
 * that group's titles outright.
 *
 * A title is one of the roles' titles we hold in the
 * group — the reply names the role behind each title, so
 * the shell never guesses from the title string (two
 * roles may share one). The selected choice is the title
 * we currently show in that group; setting another rides
 * GroupTitleUpdate (Low 377) through
 * [RegionConnect.setGroupTitle].
 *
 * Honesty rules, all harness-checked:
 * - The list is the grid's latest list, wholesale: each
 *   reply replaces the group's titles outright (the same
 *   shape as the role list), so a title the grid removed
 *   leaves the view when the next reply lands.
 * - The rows are sorted by title, case-insensitive, then
 *   by role id (the membership list's idiom) — two roles
 *   sharing a title stay distinct and in a stable order,
 *   and a title is always set by role id, never by its
 *   string.
 * - A reply for a group nobody asked about replaces its
 *   list all the same (the grid only answers a request, so
 *   an unasked reply cannot arrive) — the notices
 *   listener's rule.
 * - A blank title is a real choice (the Everyone role
 *   often carries none): it reads "(NO TITLE)", never an
 *   empty row, and never a name invented for it.
 * - The selected mark follows the send (the step-38
 *   delete rule): the caller applies [withSelected] only
 *   when the GroupTitleUpdate went out, and the grid's
 *   next reply confirms it.
 *
 * FILTER (M6, step 223 — docs/M6-GROUP-TITLES-
 * FILTER.md): the band y 0.6641 between the rows
 * and the footer was wholly free, so FILTER holds
 * it full width, narrowing the picker by the
 * displayed title text or the shown mark, lit
 * while a query stands; the query stands across
 * setting a title, so a filtered picker is worked
 * title by title.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many titles one page of the picker shows — the list layout's nine rows. */
const val GROUP_TITLES_PANEL_VISIBLE_ROWS: Int = 9

/**
 * One title row, as the picker draws it: the title
 * string, the role it belongs to, and whether it is the
 * title currently shown in the group.
 */
data class GroupTitleRow(
    val title: String,
    val roleId: UUID,
    val selected: Boolean = false,
) {
    // The title is the wearer's standing in the
    // group: it never rides a toString (M6 step
    // 509). Role id and the selected flag stay.
    override fun toString(): String =
        "GroupTitleRow(title=<redacted>, " +
            "roleId=$roleId, selected=$selected)"

    /**
     * One picker row: the title, or "(NO TITLE)" when the
     * grid gave none — a blank title is a choice, not a
     * missing label — with " (TITLE)" while this is the
     * title shown, the step-72 "(IN ROLE)" mark idiom.
     */
    fun rowLine(): String {
        val shown = title.ifBlank { "(NO TITLE)" }
        return if (selected) "$shown (TITLE)" else shown
    }

    companion object {
        /** One row from a grid choice — the title is the grid's own text, never invented. */
        fun fromChoice(choice: GroupTitleChoice): GroupTitleRow = GroupTitleRow(
            title = choice.title,
            roleId = choice.roleId,
            selected = choice.selected,
        )
    }
}

/**
 * Our titles per group: the title lists from
 * GroupTitlesReply, keyed by group id. Immutable value —
 * every update returns the new store, so the activity can
 * hold it in one @Volatile var across the region scope
 * and the UI thread.
 */
data class VrGroupTitles(
    val titles: Map<UUID, List<GroupTitleChoice>> = emptyMap(),
) {
    // The lists hold trunk choices whose generated
    // word prints each title: they stand as a
    // count (M6 step 509).
    override fun toString(): String =
        "VrGroupTitles(" +
            "titles=<redacted:${titles.values.sumOf { it.size }}>)"

    /** True when this group has a list — the reply landed at least once. */
    fun hasList(groupId: UUID): Boolean = titles.containsKey(groupId)

    /**
     * The titles for [groupId] as rows, sorted by title
     * case-insensitive, then by role id — the membership
     * list's idiom, so two roles sharing a title stay
     * distinct and in a stable order. A group with no list
     * lists nothing.
     */
    fun listedTitles(groupId: UUID): List<GroupTitleRow> {
        val list = titles[groupId] ?: return emptyList()
        return list
            .map { GroupTitleRow.fromChoice(it) }
            .sortedWith(compareBy({ it.title.lowercase() }, { it.roleId }))
    }

    /**
     * The title currently shown in [groupId] — the
     * selected choice's string — or null when no list ever
     * landed or no choice stands selected. A blank
     * selected title reads as "" here, never null: the
     * caller labels it "(NO TITLE)", the row's rule.
     */
    fun selectedTitle(groupId: UUID): String? =
        titles[groupId]?.firstOrNull { it.selected }?.title

    /**
     * The label the membership detail's TITLE button wears
     * for [groupId]: the selected title, "(NO TITLE)"
     * when the shown title is blank, "—" while no list
     * ever landed or no choice stands selected — "no
     * title known" is not "no title".
     */
    fun selectedTitleLabel(groupId: UUID): String {
        val list = titles[groupId] ?: return "—"
        val selected = list.firstOrNull { it.selected } ?: return "—"
        return selected.title.ifBlank { "(NO TITLE)" }
    }

    /**
     * Record a titles reply (the base's
     * `applyTitleChoices` rule): the group's list is
     * replaced outright. A group id the reply never named
     * keeps its old list.
     */
    fun withTitles(data: Incoming.GroupTitlesData): VrGroupTitles =
        withTitles(data.groupId, data.titles)

    /**
     * Record a title list: the group and its titles
     * wholesale. A group id the answer never named keeps
     * its old list — so a title the grid removed leaves
     * the view when the next reply lands.
     */
    fun withTitles(groupId: UUID, choices: List<GroupTitleChoice>): VrGroupTitles =
        copy(titles = titles + (groupId to choices))

    /**
     * Record a set (M6 step 134): the title in [groupId]
     * with [roleId] becomes the shown one, and every other
     * choice in the group stands unselected. The record
     * follows the send (the step-38 delete rule): the
     * caller applies this only when the GroupTitleUpdate
     * went out. A group with no list, or no such role,
     * returns the same store.
     */
    fun withSelected(groupId: UUID, roleId: UUID): VrGroupTitles {
        val list = titles[groupId] ?: return this
        if (list.none { it.roleId == roleId }) return this
        if (list.count { it.selected } == 1 && list.first { it.selected }.roleId == roleId) return this
        return copy(
            titles = titles + (groupId to list.map {
                if (it.roleId == roleId) it.copy(selected = true) else it.copy(selected = false)
            }),
        )
    }

    /**
     * Drop everything one group listed (M6 step 134): its
     * titles. A group with nothing here returns the same
     * store — the drop is a no-op for a group that never
     * listed, never a fresh object. The list is gone, not
     * emptied: a group with no list lists nothing either
     * way, but a dropped list also forgets the fetch, so
     * reopening its titles asks the grid again.
     */
    fun withoutGroup(groupId: UUID): VrGroupTitles {
        if (!titles.containsKey(groupId)) return this
        return copy(titles = titles - groupId)
    }

    /** The store emptied (a fresh login clears it — a new region is a new titles store). */
    fun clear(): VrGroupTitles = EMPTY

    companion object {
        val EMPTY = VrGroupTitles()
    }
}

/**
 * How many pages the title picker needs — the picker paged
 * at [GROUP_TITLES_PANEL_VISIBLE_ROWS] rows, so a group
 * with more than nine titles still reaches every one (the
 * reply carries at most 255). At least one page, even for
 * an empty list — the empty list is a page, not a broken
 * panel.
 */
fun titlesPageCount(entries: List<GroupTitleRow>): Int {
    val count = (entries.size + GROUP_TITLES_PANEL_VISIBLE_ROWS - 1) / GROUP_TITLES_PANEL_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The entries on one page — the page clamped into range,
 * so a stale page (a view left open across a list reply
 * that shrank the list, or a tap racing a page turn) never
 * reads past the list. A negative page reads as the
 * first, one past the end as the last.
 */
fun titlesPageRows(entries: List<GroupTitleRow>, page: Int): List<GroupTitleRow> {
    val count = titlesPageCount(entries)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * GROUP_TITLES_PANEL_VISIBLE_ROWS
    val to = minOf(from + GROUP_TITLES_PANEL_VISIBLE_ROWS, entries.size)
    if (from >= entries.size) return emptyList()
    return entries.subList(from, to)
}

/** The longest group-titles-filter query the keyboard takes (step 223 — docs/M6-GROUP-TITLES-FILTER.md): the longest entry name, the group-roles filter's cap. */
const val GROUP_TITLES_FILTER_MAX_LENGTH: Int = 63

/**
 * The group titles narrowed to [query] (step 223):
 * the picker already pages nine rows a page (step
 * 134) but had no filter, so finding one title in
 * a 255-row list meant paging through all of it.
 * A blank query is the identity — the whole list,
 * the sorted order untouched. Otherwise the query
 * is trimmed and matched case-insensitively as a
 * substring of exactly what the row displays: the
 * shown title text — the title itself, or
 * "(NO TITLE)" for a blank one, the words the row
 * prints in its place — OR the shown mark
 * "(TITLE)", present only on the title currently
 * shown, so "(TITLE)" narrows to that one row and
 * "(NO TITLE)" to the blank choices. Each haystack
 * is checked alone, never concatenated (the row
 * line as a whole is not a haystack), so a query
 * cannot match across the boundary between the
 * title text and the mark. The role id is never a
 * haystack. Order preserved. Purely local: no
 * wire, no re-fetch, and a title arriving under a
 * standing query is narrowed the same way.
 */
fun groupTitlesFilter(
    titles: List<GroupTitleRow>,
    query: String,
): List<GroupTitleRow> {
    val needle = query.trim()
    if (needle.isEmpty()) return titles
    return titles.filter { row ->
        row.title.ifBlank { "(NO TITLE)" }.contains(needle, ignoreCase = true) ||
            (row.selected && "(TITLE)".contains(needle, ignoreCase = true))
    }
}

/** What a tap on the FILTER button means (step 223). */
sealed interface GroupTitlesFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : GroupTitlesFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : GroupTitlesFilterTap
}

/**
 * One FILTER tap, gated (step 223): with no query
 * standing the keyboard opens (draft blank); with
 * one standing the tap clears it and the whole
 * list returns — the arms' toggle, so clearing
 * never means backspacing a query away. DONE on
 * the keyboard with a blank draft clears the same
 * way ([groupTitlesFilterApply]).
 */
fun groupTitlesFilterTap(query: String): GroupTitlesFilterTap =
    if (query.isBlank()) GroupTitlesFilterTap.OpenKeyboard
    else GroupTitlesFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 223): the
 * draft trimmed, capped at
 * [GROUP_TITLES_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun groupTitlesFilterApply(draft: String): String =
    draft.trim().take(GROUP_TITLES_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 223)
 * — the query and the match count against the whole
 * listed list; a blank query (the clear) reads empty.
 */
fun groupTitlesFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"
