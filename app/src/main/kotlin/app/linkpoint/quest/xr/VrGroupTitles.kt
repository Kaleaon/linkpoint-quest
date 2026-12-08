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
