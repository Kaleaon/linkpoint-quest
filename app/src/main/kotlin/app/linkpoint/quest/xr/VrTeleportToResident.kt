package app.linkpoint.quest.xr

import app.linkpoint.core.scene.Vec3
import java.util.UUID

/**
 * M6 parity, step 139 — teleport to a resident from VR
 * (docs/M6-TELEPORT-TO-RESIDENT.md).
 *
 * Pure Kotlin, no Android imports: the flat viewer's
 * RadarTeleportDialog Teleport action — the fourth and last
 * of its four actions (Teleport / Offer / Request / Follow).
 * Offer landed as step 112, Request as step 123, Follow as
 * step 124; this step closes the set. Teleporting to a
 * resident is the step-19 teleport form's wire
 * (TeleportLocationRequest, [RegionConnect.teleportTo]) aimed
 * at the resident's feed position in the current region —
 * no new wire, no trunk change, so no SEAM entry is owed.
 *
 * The position is the grid's own: the presence snapshot
 * inside 32 m first, the coarse feed region-wide second —
 * the follow's two sources, so a resident anywhere in the
 * region is teleportable, not only a nearby one. Unlike the
 * follow, which steers horizontal only, the teleport carries
 * the resident's height too: a resident on a sky platform
 * is landed at their height, not dropped to the ground
 * under them.
 *
 * Same-region only: the feeds carry only the current
 * region — a resident across the border has no position in
 * them, so there is nothing to aim at. That is the same
 * bound Firestorm's teleport-to-avatar carries (its `tp2`
 * command teleports "to any avatar in the same region", and
 * its radar's right-click menu offers teleport to a nearby
 * resident) — the grid's TeleportLocationRequest takes a
 * region handle, and this step only ever has the current
 * region's.
 *
 * The send is one-shot and the arrival is the grid's:
 * TeleportLocal lands a same-region teleport, TeleportFailed
 * refuses it, and the activity's pending peer pairs the
 * arrival with the send — a later teleport send clears the
 * pending first, so an arrival never names the wrong
 * resident.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The thread view's TELEPORT button label: teleport to this thread's peer. */
const val TELEPORT_TO_RESIDENT_LABEL: String = "TELEPORT"

/** The refusal when the peer is ourselves — a thread peer is never us, but the guard stands. */
const val TELEPORT_TO_RESIDENT_REFUSAL_SELF: String = "CANNOT TELEPORT TO YOURSELF"

/** The refusal when neither feed carries the peer's position. */
const val TELEPORT_TO_RESIDENT_REFUSAL_NO_POSITION: String = "NO POSITION"

/** The refusal when there is no region to teleport inside of. */
const val TELEPORT_TO_RESIDENT_REFUSAL_NOT_CONNECTED: String = "NOT CONNECTED"

/**
 * The teleport's refusal for a peer, or null when the send
 * may go out. [peerName] rides the no-position refusal so
 * the thread's status line names whom it cannot place ("NO
 * POSITION — Pyn", the follow's idiom). Self refuses before
 * position — a thread peer is never us, but the guard
 * stands; a missing region handle refuses before a missing
 * position, because no circuit outranks no feed entry. A
 * non-finite position is no position: the feeds never carry
 * one, so a NaN in them is a broken feed, never a place to
 * land.
 */
fun teleportToResidentRefusal(
    peerId: UUID,
    ownId: UUID?,
    peerName: String,
    position: Vec3?,
    regionHandle: Long?,
): String? {
    if (ownId != null && peerId == ownId) return TELEPORT_TO_RESIDENT_REFUSAL_SELF
    if (regionHandle == null) return TELEPORT_TO_RESIDENT_REFUSAL_NOT_CONNECTED
    if (position == null || !position.x.isFinite() || !position.y.isFinite() || !position.z.isFinite()) {
        return "$TELEPORT_TO_RESIDENT_REFUSAL_NO_POSITION — $peerName"
    }
    return null
}

/**
 * The teleport target for a resident's feed position in a
 * region, or null when the position is not a place to land.
 * The handle rides verbatim — the caller owns it (the
 * current region's, from the region connect) — and the
 * local position is the resident's feed position verbatim,
 * height included, so a resident on a sky platform is
 * landed at their height. A non-finite component refuses:
 * the grid's positions are finite, so a NaN is a broken
 * feed, never a teleport.
 */
fun residentTeleportTarget(position: Vec3, regionHandle: Long): PlaceTeleportTarget? {
    if (!position.x.isFinite() || !position.y.isFinite() || !position.z.isFinite()) return null
    return PlaceTeleportTarget(regionHandle, position.x, position.y, position.z)
}

/** The thread view's status line while the teleport is out: "TELEPORTING TO <name>". */
fun teleportToResidentTeleportingLine(peerName: String): String = "TELEPORTING TO $peerName"

/** The thread view's status line when the teleport lands: "ARRIVED AT <name>". */
fun teleportToResidentArrivedLine(peerName: String): String = "ARRIVED AT $peerName"
