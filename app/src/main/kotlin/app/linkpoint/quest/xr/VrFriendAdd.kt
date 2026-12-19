package app.linkpoint.quest.xr

import app.linkpoint.core.model.DirPeopleResult
import java.util.UUID

/**
 * M6 parity, step 104 — offer friendship by typing a name
 * (docs/M6-FRIEND-ADD-BY-NAME.md).
 *
 * Pure Kotlin, no Android imports: the named later chunk
 * the step-80 doc owed — offering by typing a name needs
 * the name-to-id lookup the base's
 * `ViewerSession.sendFriendRequestByName` rides, and this
 * file is the shell's shape of it. The profile view's ADD
 * FRIEND (step 80) offers to a resident the wearer already
 * meets — the profile carries their id — but a name typed
 * cold carries no id, so the wearer types the resident's
 * name as the grid spells it (first + last, the legacy
 * full name the directory answers with), the shell
 * resolves it, and the offer goes out with the flat
 * viewer's default message.
 *
 * The resolution follows the base exactly
 * (`findUuidByName` + `sendFriendRequestByName`):
 * 1. A name the shell already knows — exactly one id in
 *    the region's display-name cache carrying it — resolves
 *    without a search, so a resident the wearer has already
 *    seen (a plate, a row, a friend) answers at once. Two
 *    ids sharing one display name resolve to nothing: a
 *    display name is not unique, and the search's exact
 *    legacy-name match is the authority, never a guess.
 * 2. Otherwise the shell searches the people directory
 *    (DirFindQuery, Low 31, flags PEOPLE = 1 — the trunk's
 *    old per-kind query numbers were phantoms, see the
 *    step doc) and takes the first hit whose full name
 *    equals the typed name, case-insensitive. A search
 *    with no exact match offers nobody: near is not
 *    exact, and a mistyped name never befriends a
 *    stranger.
 * 3. The offer itself is the step-80 send — a reliable
 *    ImprovedInstantMessage, dialog 38, with the flat
 *    viewer's "Would you like to be my friend?" — and the
 *    grid's dialog-39/40 answer lands on the same listener
 *    step 80 wired. The by-name flow never types a custom
 *    message: one keyboard round names the resident, and
 *    the custom-message path stays the profile arm.
 *
 * Honesty rules, all harness-checked:
 * - A blank name searches nothing — the base's
 *   `searchPeople` requires non-empty after trim — and
 *   the keyboard caps the draft at the longest legacy
 *   full name (31 + 1 + 31), so the text the wearer sees
 *   is the text the grid gets.
 * - A search that never answers names the miss ("NO
 *   ANSWER") past the base's 15 s, and the pending search
 *   clears — a reply landing late for a cleared search is
 *   dropped by its query id, never offered on.
 * - A name the grid answers with no id behind it names
 *   the miss "NO PERSON ID" (M6 step 133 —
 *   docs/M6-PEOPLE-NULL-ID.md): the decode carries the
 *   null-id hit the base's way, the exact match skips it,
 *   and no resolution path — search or cache — ever
 *   offers to the zero UUID.
 * - The offer's guards are the profile arm's: already a
 *   friend refuses "ALREADY FRIENDS", ourselves refuses
 *   "CANNOT ADD YOURSELF", and a send with nowhere to go
 *   says "NOT CONNECTED" and never reads as offered.
 * - A muted resident is NOT refused here: offering is
 *   ours to send, and their answer completes an offer we
 *   sent — the step-80 rule, not a new arrival to
 *   suppress.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The longest name the VR keyboard types for a friend-add — the longest legacy full name (31 + 1 + 31). */
const val FRIEND_ADD_NAME_MAX_LENGTH: Int = 63

/**
 * How long a people search may go unanswered before the
 * line names the miss — the base's `searchPeople` timeout
 * (15 s), the family's slow-grid bound for a search.
 */
const val FRIEND_ADD_SEARCH_TIMEOUT_MS: Long = 15_000L

/** The directory-search flags for a people search — linkpoint-base's `DirFindFlags.PEOPLE`. */
const val DIR_FIND_FLAGS_PEOPLE: Int = 1

/** The status line while a people search is in flight. */
const val FRIEND_ADD_STATUS_SEARCHING: String = "SEARCHING..."

/** The status line when a people search's reply never came — an error, the reply-failure name beside "NOT CONNECTED"'s send-failure name. */
const val FRIEND_ADD_STATUS_NO_ANSWER: String = "NO ANSWER"

/**
 * The status line when the typed name matched only a hit
 * with no id (M6 step 133 — docs/M6-PEOPLE-NULL-ID.md):
 * the grid answered the name, but with nobody to offer
 * to — an error, the place / group "NO PLACE ID" /
 * "NO GROUP ID" refusal idiom.
 */
const val FRIEND_ADD_STATUS_NO_PERSON_ID: String = "NO PERSON ID"

/**
 * A typed name is searchable when it is not blank — the
 * base's `searchPeople` requires non-empty after trim, so
 * a blank draft never sends a query the grid would refuse.
 */
fun friendAddNameValid(name: String): Boolean = name.trim().isNotBlank()

/**
 * The id a typed name resolves to without a search, or
 * null when the name needs the grid: the base's
 * `findUuidByName` checks its name store first, and the
 * shell's store is the region's display-name cache — the
 * names the wearer has already seen. An exact match
 * (case-insensitive) against exactly one id resolves at
 * once; two ids sharing one display name resolve to
 * nothing — a display name is not unique, and the
 * search's exact legacy-name match decides instead — and
 * no match resolves to nothing. A blank name never
 * resolves: it is not a name, it is an empty draft. A
 * zero-UUID entry never resolves (M6 step 133 —
 * docs/M6-PEOPLE-NULL-ID.md): a name the cache carries
 * under no id is not a person, so the search decides
 * instead — the cache keys come from GetDisplayNames
 * lookups of real ids and cannot hold the zero UUID
 * today, but the guard closes the class at this path
 * too, the way the search path skips null-id hits.
 */
fun friendAddCachedId(name: String, names: Map<UUID, String>): UUID? {
    val trimmed = name.trim()
    if (trimmed.isBlank()) return null
    val matches = names.entries
        .filter { it.key != UUID(0, 0) && it.value.equals(trimmed, ignoreCase = true) }
        .map { it.key }
    return if (matches.size == 1) matches[0] else null
}

/**
 * The exact match for a typed name among a people
 * search's hits, or null when no hit carries it: the
 * base's `findUuidByName` rule — the first hit whose full
 * name equals the typed name, case-insensitive. A search
 * with no exact match offers nobody, however near the
 * hits read: a mistyped name never befriends a stranger,
 * and the wearer retypes. A blank name matches nothing.
 * A null-id hit never matches (M6 step 133 —
 * docs/M6-PEOPLE-NULL-ID.md): the grid may answer a name
 * with no id, and offering to the zero UUID would be an
 * ask about nothing — the first hit with a real id wins,
 * and a name carried only by null-id hits matches nothing
 * here (see [exactPeopleMatchHasNoId]).
 */
fun exactPeopleMatch(name: String, results: List<DirPeopleResult>): UUID? {
    val trimmed = name.trim()
    if (trimmed.isBlank()) return null
    return results.firstOrNull {
        it.agentId != UUID(0, 0) && it.fullName.equals(trimmed, ignoreCase = true)
    }?.agentId
}

/**
 * True when the typed name matched only hits with no id
 * (M6 step 133 — docs/M6-PEOPLE-NULL-ID.md): at least one
 * hit carries the name exactly, case-insensitive, and
 * every such hit is the zero UUID. The reply carries a
 * name the grid answered with nobody behind it — the
 * frame tick names it "NO PERSON ID" instead of "NO
 * MATCH", so the wearer learns the grid answered the
 * name with no id rather than retyping a name the grid
 * already gave. False when a real-id hit carries the
 * name, when no hit carries it, and for a blank name.
 */
fun exactPeopleMatchHasNoId(name: String, results: List<DirPeopleResult>): Boolean {
    val trimmed = name.trim()
    if (trimmed.isBlank()) return false
    val matches = results.filter { it.fullName.equals(trimmed, ignoreCase = true) }
    return matches.isNotEmpty() && matches.all { it.agentId == UUID(0, 0) }
}

/**
 * One people search in flight: the query id the grid
 * answers under, the typed name it carries, and when it
 * went out. Immutable value — the activity holds it in
 * one @Volatile var across the region scope (which clears
 * it when the reply lands) and the loop thread (which
 * writes it when the search goes out and reads it on the
 * frame tick).
 */
data class FriendAddSearch(
    val queryId: UUID,
    val name: String,
    val sentAtMs: Long,
) {
    // M6 step 520: the typed name stands
    // as redacted presence; query id and
    // timestamp stay
    // (docs/M6-BUILD-FRIENDS-SECRET-TOSTRING.md).
    override fun toString(): String =
        "FriendAddSearch(queryId=$queryId, " +
            "name=<redacted:${name.isNotBlank()}>, " +
            "sentAtMs=$sentAtMs)"
}

/**
 * One people-search reply, resolved: the typed name it
 * answers and the exact match's id, or null when no hit
 * carried the name — plus whether the name matched only
 * null-id hits (M6 step 133), so the tick can name that
 * miss "NO PERSON ID" instead of "NO MATCH". The region
 * scope stashes it in one @Volatile var when the reply
 * lands, and the loop thread's frame tick applies it —
 * the offer itself, and the status line it writes, stay
 * loop-thread work, the way the record timeout's tick
 * owns its status line.
 */
data class FriendAddReply(
    val name: String,
    val matchId: UUID?,
    val matchHasNoId: Boolean = false,
) {
    // M6 step 520: the typed name stands
    // as redacted presence; match id and
    // flag stay
    // (docs/M6-BUILD-FRIENDS-SECRET-TOSTRING.md).
    override fun toString(): String =
        "FriendAddReply(" +
            "name=<redacted:${name.isNotBlank()}>, " +
            "matchId=$matchId, " +
            "matchHasNoId=$matchHasNoId)"
}

/**
 * True once a search has gone unanswered past the
 * timeout: the frame loop's per-frame tick ages the
 * pending search out at 15 s (the base's `searchPeople`
 * timeout), so a reply that never comes names the miss
 * instead of claiming the search is still running. A
 * search still inside its window keeps narrating, and no
 * search never times out.
 */
fun friendAddTimedOut(search: FriendAddSearch?, nowMs: Long): Boolean =
    search != null && nowMs - search.sentAtMs >= FRIEND_ADD_SEARCH_TIMEOUT_MS
