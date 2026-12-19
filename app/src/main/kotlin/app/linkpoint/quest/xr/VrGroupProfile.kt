package app.linkpoint.quest.xr

import app.linkpoint.core.model.GroupProfile
import java.util.UUID

/**
 * M6 parity, step 52 — the group-profile lookup for invite
 * rows (docs/M6-GROUP-PROFILE.md).
 *
 * Pure Kotlin, no Android imports: the group invitation
 * (step 51) carries no group name — the grid sends the
 * group's id, the inviter's name, the message, the fee and
 * the role id — so the invite view could never say which
 * group invited the wearer. The dataserver answers that
 * question: a GroupProfileRequest (Low 351) carrying our
 * agent + session ids and the group id, answered by a
 * GroupProfileReply (Low 352) whose [GroupProfile.name] is
 * the group's display name. Both halves already live in the
 * vendored trunk (`Messages.groupProfileRequest` + the
 * `GroupProfileReply` decode), byte-identical to
 * linkpoint-base's — the shell carries no group-profile wire
 * of its own, so no SEAM entry is owed. The base asks the
 * same question the same way (`ViewerSession
 * .requestGroupProfile`, which fills `groupStore.profiles`).
 *
 * The cache is this login's: a name fetched once is kept
 * for the login (the grid's group names do not change under
 * the wearer), a fresh login starts empty, and a group is
 * asked for at most once per login — the [requested] set is
 * the dedup, so an invitation arriving, the invite list
 * opening, and the detail opening never re-ask for the same
 * group. A reply with a blank name caches nothing (there is
 * no name to show — the view reads "GROUP: ..." instead),
 * but the id stays asked-for: the dataserver answered, so
 * re-asking the same server would not conjure a name. A
 * request that never went out — the send had nowhere to go —
 * clears the asked-for mark instead, so opening the view
 * again retries it (the profile view's failed-request
 * discipline, docs/M6-PROFILE.md).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * The group names this login, keyed by group id — an
 * immutable value, so one volatile write swaps the whole
 * cache (the profile discipline): the region scope writes
 * it (the group-profile listener) while the loop thread
 * reads it (the pixels provider) and the loop thread writes
 * it too (opening an invitation marks it asked-for) — no
 * torn reads. [names] is the resolved names; [requested]
 * the ids with a request out (or answered with no name).
 * A fresh login starts empty.
 */
data class VrGroupProfiles(
    val names: Map<UUID, String> = emptyMap(),
    val requested: Set<UUID> = emptySet(),
) {
    // The cached names say which groups invited the
    // wearer: the map stands as a count, never its
    // entries, in a toString (M6 step 508). The
    // requested ids stay.
    override fun toString(): String =
        "VrGroupProfiles(names=<redacted:${names.size}>, " +
            "requested=$requested)"

    companion object {
        val EMPTY = VrGroupProfiles()
    }

    /** The cached name for [groupId], or null when none arrived yet. */
    fun nameFor(groupId: UUID): String? = names[groupId]

    /**
     * True when [groupId] still needs asking for: no name
     * cached, and no request out for it. False once named, or
     * once asked — a group is asked for at most once per
     * login.
     */
    fun needsRequest(groupId: UUID): Boolean =
        names[groupId] == null && groupId !in requested

    /** Mark [groupId] asked-for — the request is going out now. */
    fun withRequested(groupId: UUID): VrGroupProfiles =
        copy(requested = requested + groupId)

    /**
     * Mark [groupId]'s request as never sent — the send had
     * nowhere to go — so opening the view again retries it.
     * A cached name stands: a failed re-request never drops
     * the name the wearer already saw.
     */
    fun withRequestFailed(groupId: UUID): VrGroupProfiles =
        copy(requested = requested - groupId)

    /**
     * Record [profile] — the reply landed: the name joins
     * the cache when the grid sent one, and the id leaves
     * asked-for with it, so a named group never re-asks. A
     * reply with a blank name caches nothing and the id
     * stays asked-for: the dataserver answered, so re-asking
     * the same server would not conjure a name — the view
     * reads "GROUP: ..." for it, never an empty name.
     */
    fun withProfile(profile: GroupProfile): VrGroupProfiles {
        val name = profile.name
        return if (name.isBlank()) {
            this
        } else {
            copy(
                names = names + (profile.groupId to name),
                requested = requested - profile.groupId,
            )
        }
    }
}
