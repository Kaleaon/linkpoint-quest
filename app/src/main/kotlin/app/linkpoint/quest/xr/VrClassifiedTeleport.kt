package app.linkpoint.quest.xr

import app.linkpoint.core.model.AvatarClassifiedDetail

/**
 * M6 parity, step 360 — teleport to a classified from
 * its detail (docs/M6-CLASSIFIEDS-SEARCH.md).
 *
 * Pure Kotlin, no Android imports: the follow-up step
 * 359 named. The detail record already carries what a
 * teleport needs — the region name (`simName`) and the
 * global position (`posGlobalX/Y/Z`) — so no new wire
 * is invented here: the TELEPORT button on the detail
 * view turns that record into the step-19
 * [TeleportDestination] (region name + region-local
 * coordinates) and the activity sends it through the
 * existing machinery — `lookupRegionHandle` for the
 * name, then `teleportTo` — exactly as the teleport
 * form's own send does. Arrival narrates through the
 * standing TeleportStart / Progress / Failed / Local /
 * Finish listeners, routed to the detail view while it
 * is open; only the send is ever claimed here.
 *
 * The local coordinates are the globals' remainder
 * inside their 256 m region tile (global modulo 256),
 * so a position on a tile boundary reads as that
 * tile's origin, and Z is the global Z as sent. Both
 * are validated against the teleport form's ranges
 * (X / Y 0..256, Z 0..4096 — [TELEPORT_COORD_MAX_XY] /
 * [TELEPORT_COORD_MAX_Z]) rather than clamped into a
 * spot the grid never named.
 *
 * Honesty rules, all harness-checked:
 * - No detail answered yet (the ask still out, or it
 *   aged out) refuses "NO DETAIL YET" — there is no
 *   record to teleport to, and nothing is sent.
 * - A blank region name refuses "NO REGION": the
 *   lookup is by name, and a nameless record has
 *   nowhere to look up. The position alone is never
 *   turned into a guessed handle here.
 * - A position that is absent (all-zero, the grid's
 *   no-position shape), non-finite, negative, or with
 *   Z outside 0..4096 refuses "NO POSITION" — grid
 *   coordinates are non-negative, so a negative is a
 *   broken record, not a real place (the place /
 *   event teleport rule).
 * - A refusal sends nothing; the status line names
 *   the miss and the wearer stays where they are.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The status line when TELEPORT is tapped before the detail record has answered. */
const val CLASSIFIED_TELEPORT_STATUS_NO_DETAIL: String = "NO DETAIL YET"

/** The status line when the detail record carries no region name to look up. */
const val CLASSIFIED_TELEPORT_STATUS_NO_REGION: String = "NO REGION"

/** The status line when the detail record carries no usable global position. */
const val CLASSIFIED_TELEPORT_STATUS_NO_POSITION: String = "NO POSITION"

/** One region tile's side in metres — the modulus the local coordinates are the remainder of. */
const val CLASSIFIED_TELEPORT_REGION_METERS: Double = 256.0

/**
 * Why [detail] cannot be teleported to, or null when
 * it can — the first miss in field order (no record,
 * then region, then position), the teleport form's
 * refusal discipline. A null detail is the ask still
 * out or aged out; it never reads as a place.
 */
fun classifiedTeleportRefusal(detail: AvatarClassifiedDetail?): String? {
    if (detail == null) return CLASSIFIED_TELEPORT_STATUS_NO_DETAIL
    if (detail.simName.isBlank()) return CLASSIFIED_TELEPORT_STATUS_NO_REGION
    val x = detail.posGlobalX
    val y = detail.posGlobalY
    val z = detail.posGlobalZ
    if (!x.isFinite() || !y.isFinite() || !z.isFinite()) {
        return CLASSIFIED_TELEPORT_STATUS_NO_POSITION
    }
    // M6 step 568: a global at or past
    // 2^32 m (the step-566 event/place
    // bound) moduloed to a plausible local
    // spot — far past it, to tile origin —
    // a destination the record never named.
    if (x < 0.0 || y < 0.0 || z < 0.0 || z > TELEPORT_COORD_MAX_Z.toDouble() ||
        x >= 4294967296.0 || y >= 4294967296.0
    ) {
        return CLASSIFIED_TELEPORT_STATUS_NO_POSITION
    }
    if (x == 0.0 && y == 0.0 && z == 0.0) {
        return CLASSIFIED_TELEPORT_STATUS_NO_POSITION
    }
    return null
}

/**
 * The teleport destination [detail] names, or null
 * when it names none ([classifiedTeleportRefusal]
 * says why). The region is the record's own name,
 * trimmed; the local X / Y are the globals modulo
 * one region tile, held inside the form's 0..256
 * range against float rounding at the tile edge; Z
 * is the global Z as sent, already validated inside
 * 0..4096. A null never means "teleport somewhere
 * near" — nothing is sent.
 */
fun classifiedTeleportDestination(
    detail: AvatarClassifiedDetail?,
): TeleportDestination? {
    if (detail == null || classifiedTeleportRefusal(detail) != null) return null
    val localX = (detail.posGlobalX % CLASSIFIED_TELEPORT_REGION_METERS)
        .toFloat().coerceIn(0f, TELEPORT_COORD_MAX_XY)
    val localY = (detail.posGlobalY % CLASSIFIED_TELEPORT_REGION_METERS)
        .toFloat().coerceIn(0f, TELEPORT_COORD_MAX_XY)
    return TeleportDestination(
        region = detail.simName.trim(),
        x = localX,
        y = localY,
        z = detail.posGlobalZ.toFloat(),
    )
}
