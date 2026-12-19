package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 37 — the mute-list view's rows
 * (docs/M6-MUTE-LIST.md).
 *
 * Pure Kotlin, no Android imports: the muted objects
 * this login ([VrMute]) as the list shows them — one
 * row per muted object, in list order. The row's
 * identity is the object id (the same rule as the
 * mute itself: by id, never by name — two objects
 * sharing a name are distinct rows, and a rename
 * never moves one out of the list). The name is only
 * a label, from the best source the shell has: the
 * grid's seed entry (M6 step 36 — the mute file
 * carries the name), or the dialog / permission
 * request the wearer muted from (M6 step 35 — the
 * entry's `objectName` as the grid sent it). A row
 * whose name never arrived reads "Object <first 8
 * hex>" — never a blank row, and never an invented
 * name passed off as the grid's (the fallback is
 * display-only: the unmute wire carries the stored
 * name, blank when unknown — the id is the key).
 *
 * The row also carries whether the grid holds the
 * mute: a mute made in VR whose grid send failed is
 * local-only for this login (the step-35 rule — the
 * status said "NOT SYNCED"), so the detail view can
 * say so instead of claiming a mute the grid does
 * not have. A seeded id is synced by definition; a
 * successful unmute drops the row entirely.
 *
 * The resident half landed as M6 step 53
 * (docs/M6-MUTE-RESIDENT.md): muted residents list
 * beside muted objects — one row per muted resident,
 * by agent id, with the same name-or-fallback rule
 * ("Resident <first 8 hex>") and the same unmute
 * wire. The row's [kind] tells the detail view
 * which it is, so the TYPE line never has to guess
 * from the name.
 *
 * The group half landed as M6 step 63
 * (docs/M6-MUTE-GROUP.md): muted groups list beside
 * them — one row per muted group, by group id, with
 * the same name-or-fallback rule ("Group <first 8
 * hex>") and the same unmute wire.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** What a mute-list row mutes — an object, a resident (M6 step 53), or a group (M6 step 63). */
enum class MuteKind {
    OBJECT,
    RESIDENT,
    GROUP,
}

/**
 * One muted object as the list shows it: the grid's
 * id, the best-known name (blank when the shell never
 * learned one), and whether the grid holds the mute.
 * Since M6 step 53 the same row carries a muted
 * resident ([kind] == [MuteKind.RESIDENT]) — the id
 * is then the agent id, never an object id. Since M6
 * step 63 it carries a muted group ([kind] ==
 * [MuteKind.GROUP]) — the id is then the group id.
 */
data class MutedObjectRow(
    val id: UUID,
    val name: String = "",
    val synced: Boolean = true,
    val kind: MuteKind = MuteKind.OBJECT,
) {
    // The muted name never rides a toString (M6
    // step 512).
    override fun toString(): String =
        "MutedObjectRow(id=$id, name=<redacted>, " +
            "synced=$synced, kind=$kind)"

    /**
     * The row's text: the grid's name, or "Object
     * <first 8 hex>" — "Resident <first 8 hex>" for
     * a resident row, "Group <first 8 hex>" for a
     * group row — when the grid sent none — never a
     * blank row. Display-only: the unmute wire
     * carries [name], never this fallback.
     */
    val displayName: String
        get() = if (name.isNotBlank()) name
            else if (kind == MuteKind.RESIDENT) "Resident ${id.toString().take(8)}"
            else if (kind == MuteKind.GROUP) "Group ${id.toString().take(8)}"
            else "Object ${id.toString().take(8)}"
}

/**
 * The muted objects in list order: by display name,
 * case-insensitive, then by id — so two objects
 * sharing a name list deterministically, and a rename
 * never reorders the list out from under the wearer
 * (the id is the identity, the name is only the
 * label). Names with no muted id list nothing: the
 * set is the record, the map is only labels. An
 * unsynced id rides its row's [MutedObjectRow.synced]
 * as false; every other row is synced. Since M6 step
 * 53 the muted residents list in the same order, in
 * the same list — [residentIds] / [residentNames]
 * are the residents' set and labels, an object id
 * and a resident id never colliding (an id is one
 * kind of thing on the grid). The sort is over the
 * union, so a resident named "Pyn" sorts beside an
 * object named "Pyn" by id. Since M6 step 63 the
 * muted groups list in the same order too —
 * [groupIds] / [groupNames] are the groups' set and
 * labels, the same union rule.
 */
fun listedMuteRows(
    mutedIds: Set<UUID>,
    names: Map<UUID, String>,
    unsyncedIds: Set<UUID>,
    residentIds: Set<UUID> = emptySet(),
    residentNames: Map<UUID, String> = emptyMap(),
    groupIds: Set<UUID> = emptySet(),
    groupNames: Map<UUID, String> = emptyMap(),
): List<MutedObjectRow> {
    val objectRows = mutedIds.map { id ->
        MutedObjectRow(id, names[id] ?: "", id !in unsyncedIds, MuteKind.OBJECT)
    }
    val residentRows = residentIds.map { id ->
        MutedObjectRow(id, residentNames[id] ?: "", id !in unsyncedIds, MuteKind.RESIDENT)
    }
    val groupRows = groupIds.map { id ->
        MutedObjectRow(id, groupNames[id] ?: "", id !in unsyncedIds, MuteKind.GROUP)
    }
    return (objectRows + residentRows + groupRows)
        .sortedWith(compareBy({ it.displayName.lowercase() }, { it.id }))
}
