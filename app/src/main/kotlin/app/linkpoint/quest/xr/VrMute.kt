package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 35 — mute objects from script
 * dialogs / permission requests (docs/M6-MUTE.md).
 *
 * Pure Kotlin, no Android imports: the objects the
 * wearer has muted this login, by the object id the
 * wire carries — a dialog's `objectId`, a permission
 * request's `taskId`. A muted object never reaches the
 * dialog or question queue: the region connect's
 * listeners drop its arrivals before they enqueue, so
 * a spammy script goes quiet instead of filling the
 * queue, and the MUTE button on either view mutes the
 * object the current entry comes from (and drops the
 * queued entries it already sent).
 *
 * The shape follows the grid's own mute list: the
 * vendored trunk's `Messages.updateMuteListEntry`
 * (Low 263) carries the mute to the simulator with
 * muteType 2 (object — the builder's own table: 0
 * by-name, 1 resident, 2 object, 3 group), so the
 * mute stands on the flat viewer too, and the
 * simulator keeps the record across logins. What this
 * model is NOT (yet): the grid's list itself. The
 * local set is this login's record only — a fresh
 * login starts unmuted, the same rule as the gesture
 * record (step 34) — until the seed fetch lands
 * (`MuteListRequest`, Low 262, → `MuteListUpdate`, Low
 * 318, → the Xfer file over the trunk's `requestXfer`):
 * that chunk re-seeds this set from the grid's list
 * on login, so a mute made on the flat viewer also
 * suppresses in VR. A mute made here whose grid send
 * failed is local-only for this login — the view's
 * status says so ("NOT SYNCED"), never silently.
 *
 * The seed fetch landed as M6 step 36
 * ([MuteListFetch], docs/M6-MUTE-SEED.md): it merges
 * the grid's object ids in through [withSeeded] — a
 * merge, never a replace, so a mute made in VR
 * before the seed lands survives it.
 *
 * The resident half landed as M6 step 53
 * (docs/M6-MUTE-RESIDENT.md): the same set, the same
 * wire, muteType 1 — the muted residents' IMs,
 * group lines, inventory offers, friendship offers,
 * teleport lures and typing notices never enqueue,
 * and the MUTE button on a resident's profile view
 * mutes them (their queued lures / offers drop at
 * once, their IM history stays — a mute blocks new
 * arrivals, it never erases a conversation). Group
 * invitations are NOT filtered: the invitation
 * carries the inviter's name only, never their id
 * (the wire's from-agent id is the group id), so
 * there is no id to match — the doc names that
 * limit instead of pretending the filter covers it.
 *
 * Honesty rules, all harness-checked:
 * - Muting is by object id, never by name: two
 *   objects sharing a name are distinct mutes, and a
 *   rename never unmutes one.
 * - A mute never answers for the wearer — except on
 *   the permission view, where muting first sends the
 *   denial (ScriptAnswerYes carrying no permissions,
 *   the step-30 rule: a denial is a reply, not
 *   silence), so the script hears the refusal and
 *   only then goes quiet. On the dialog view the mute
 *   dismisses without answering, the dialog ignore
 *   path — a dialog's silence is already an answer
 *   the script can hear (no listen event fires).
 * - The set is a set: muting an already-muted object
 *   changes nothing, and unmuting one that was never
 *   muted changes nothing — a double tap can never
 *   corrupt it.
 * - The mute record survives a region crossing (it
 *   belongs to the account, not the region) and clears
 *   on a fresh login, like the worn set and the
 *   gesture record.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The grid's mute type for an object (`UpdateMuteListEntry`, Low 263 — the trunk builder's table). */
const val MUTE_TYPE_OBJECT: Int = 2

/** The grid's mute type for a resident (`UpdateMuteListEntry`, Low 263 — the trunk builder's table). */
const val MUTE_TYPE_RESIDENT: Int = 1

/**
 * The objects muted this login, by object id. An
 * immutable value: the loop thread writes it (a MUTE
 * tap) while the region scope reads it (the dialog /
 * question listeners), so one volatile write swaps
 * the whole set — no torn reads, the same discipline
 * as the dialog and question queues. The residents
 * ride the same value (M6 step 53): the listeners
 * read both sets from one swap, so a mute and its
 * filter can never disagree for a frame.
 */
data class VrMute(
    val mutedObjectIds: Set<UUID> = emptySet(),
    /** The residents muted this login, by agent id (M6 step 53 — docs/M6-MUTE-RESIDENT.md). */
    val mutedResidentIds: Set<UUID> = emptySet(),
) {
    companion object {
        val EMPTY = VrMute()
    }

    /** True when this object id is muted — its dialogs and permission requests never enqueue. */
    fun isMuted(objectId: UUID): Boolean = objectId in mutedObjectIds

    /** Mutes one object — muting an already-muted object changes nothing. */
    fun mute(objectId: UUID): VrMute = copy(mutedObjectIds = mutedObjectIds + objectId)

    /** Unmutes one object — unmuting one that was never muted changes nothing. */
    fun unmute(objectId: UUID): VrMute = copy(mutedObjectIds = mutedObjectIds - objectId)

    /**
     * Merges the grid's seeded object ids in (M6 step
     * 36 — the seed fetch): a union, never a replace —
     * a mute made in VR before the seed lands survives
     * it, and the seed never unmutes anything.
     */
    fun withSeeded(objectIds: Set<UUID>): VrMute =
        copy(mutedObjectIds = mutedObjectIds + objectIds)

    /** True when this resident id is muted — their IMs, offers, lures and typing never enqueue. */
    fun isResidentMuted(residentId: UUID): Boolean = residentId in mutedResidentIds

    /** Mutes one resident — muting an already-muted resident changes nothing. */
    fun muteResident(residentId: UUID): VrMute =
        copy(mutedResidentIds = mutedResidentIds + residentId)

    /** Unmutes one resident — unmuting one that was never muted changes nothing. */
    fun unmuteResident(residentId: UUID): VrMute =
        copy(mutedResidentIds = mutedResidentIds - residentId)

    /**
     * Merges the grid's seeded resident ids in (M6 step
     * 53 — the seed fetch carries them now): a union,
     * never a replace — the same rule as [withSeeded].
     */
    fun withSeededResidents(residentIds: Set<UUID>): VrMute =
        copy(mutedResidentIds = mutedResidentIds + residentIds)
}
