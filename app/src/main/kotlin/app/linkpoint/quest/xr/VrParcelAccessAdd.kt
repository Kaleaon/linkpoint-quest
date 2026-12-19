package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 362 — adding to the parcel
 * access lists (docs/M6-PARCEL-ACCESS.md).
 *
 * Pure Kotlin, no Android imports: the half step
 * 356 deliberately left absent ("there is no
 * resident picker on this surface to name who to
 * add, and inventing one is its own step"). The
 * picker is the one this shell already owns — the
 * friend-add-by-name resolution (step 104): type
 * the resident's name as the grid spells it, a
 * unique display-name-cache hit resolves at once,
 * otherwise the people directory answers and only
 * its exact legacy-name match counts, never a
 * near name. ADD ALLOWED / ADD BANNED arm that
 * flow for one list; the resolved id then rides
 * the step-356 update whole — the standing list
 * plus the new entry, survivors' time/flags
 * intact, send-first, and the re-asked reply is
 * the truth, so a refused edit (not the parcel's
 * owner) reads back unchanged, never as an add
 * that happened.
 *
 * Honesty rules, all harness-checked:
 * - The search carries the list kind and the
 *   parcel it was armed for (region + local id,
 *   the group-invite search carrying its group,
 *   step 151): a reply landing after the wearer
 *   walked to another parcel adds nobody there.
 * - A resident already on the list refuses by
 *   name; the update never carries a duplicate.
 * - An unanswered or still-asked list refuses:
 *   adding to a list the grid has not given us
 *   would replace it with only the new entry and
 *   drop everyone nobody removed.
 * - The wire's count byte caps a list at 255
 *   (the update sender refuses past it); a full
 *   list refuses here instead of truncating.
 * - The new entry rides time 0 / flags 0 — no
 *   timed-ban term is claimed or typed on this
 *   surface; the grid's reply carries whatever
 *   term it set, and removal (step 356) is how an
 *   entry leaves.
 * - The zero id never adds (step 133's rule).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The most entries one access list carries — the update wire's count byte. */
const val PARCEL_ACCESS_LIST_MAX: Int = 255

/**
 * One parcel-access add search in flight: the
 * query id the grid answers under, the list it
 * adds to, the parcel it was armed for, the typed
 * name, and when it went out. Immutable value —
 * the activity holds it in one @Volatile var
 * across the region scope (which clears it when
 * the reply lands) and the loop thread (which
 * writes it when the search goes out and ages it
 * out on the frame tick), the friend-add search's
 * discipline.
 */
data class ParcelAccessAddSearch(
    val queryId: UUID,
    val kind: ParcelAccessKind,
    val regionName: String,
    val parcelLocalId: Int,
    val name: String,
    val sentAtMs: Long,
) {
    // The typed add name and its region never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "ParcelAccessAddSearch(queryId=$queryId, " +
            "kind=$kind, regionName=<redacted>, " +
            "parcelLocalId=$parcelLocalId, " +
            "name=<redacted>, sentAtMs=$sentAtMs)"
}

/**
 * One add search's reply, resolved: the list and
 * parcel it answers for, the typed name, and the
 * exact match's id — or null when no hit carried
 * the name, plus whether the name matched only
 * null-id hits (step 133), so the tick names that
 * miss "NO PERSON ID" instead of "NO MATCH". The
 * region scope stashes it; the loop thread's
 * frame tick applies it.
 */
data class ParcelAccessAddReply(
    val kind: ParcelAccessKind,
    val regionName: String,
    val parcelLocalId: Int,
    val name: String,
    val matchId: UUID?,
    val matchHasNoId: Boolean = false,
) {
    // The typed add name and its region never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "ParcelAccessAddReply(kind=$kind, " +
            "regionName=<redacted>, " +
            "parcelLocalId=$parcelLocalId, " +
            "name=<redacted>, matchId=$matchId, " +
            "matchHasNoId=$matchHasNoId)"
}

/**
 * True once an add search has gone unanswered
 * past the people search's fifteen seconds (the
 * friend-add bound): the frame tick ages it out
 * with "NO ANSWER" and the pending search clears,
 * so a late reply drops by query id and adds
 * nobody.
 */
fun parcelAccessAddTimedOut(
    search: ParcelAccessAddSearch?,
    nowMs: Long,
): Boolean =
    search != null &&
        nowMs - search.sentAtMs >= FRIEND_ADD_SEARCH_TIMEOUT_MS

/**
 * Why adding [agentId] to [kind] must not go out,
 * or null when it may — field order: no parcel
 * named, an ask still out (the standing list may
 * already be stale), that list unanswered (the
 * replacement would drop everyone on it), the
 * zero id, already listed, list full. The status
 * line names the refusal; nothing is sent.
 */
fun parcelAccessAddRefusal(
    access: VrParcelAccess,
    kind: ParcelAccessKind,
    agentId: UUID,
): String? {
    if (access.parcelLocalId < 0) return "NO PARCEL YET"
    if (access.loading) return "ASK STILL OUT - WAIT"
    val entries = access.entriesFor(kind)
        ?: return "LIST NOT LOADED - REFRESH FIRST"
    if (agentId == UUID(0, 0)) return FRIEND_ADD_STATUS_NO_PERSON_ID
    if (entries.any { it.agentId == agentId }) {
        return "ALREADY ON ${kind.name} LIST"
    }
    if (entries.size >= PARCEL_ACCESS_LIST_MAX) {
        return "LIST FULL ($PARCEL_ACCESS_LIST_MAX)"
    }
    return null
}

/**
 * The replacement list for adding [agentId] to
 * [kind], or null when [parcelAccessAddRefusal]
 * refuses: the standing entries in the grid's
 * order with their own time/flags whole, the new
 * entry last at time 0 / flags 0. Validation
 * only — the caller sends first and the grid's
 * re-asked reply, not this list, becomes the
 * standing truth.
 */
fun parcelAccessAddition(
    access: VrParcelAccess,
    kind: ParcelAccessKind,
    agentId: UUID,
): List<ParcelAccessListEntry>? {
    if (parcelAccessAddRefusal(access, kind, agentId) != null) return null
    val entries = access.entriesFor(kind) ?: return null
    return entries + ParcelAccessListEntry(agentId)
}

/** The confirmation once an add went out — the removal line's mirror. */
fun parcelAccessAddSentLine(name: String, kind: ParcelAccessKind): String =
    "ADD SENT: $name TO ${kind.name}"
