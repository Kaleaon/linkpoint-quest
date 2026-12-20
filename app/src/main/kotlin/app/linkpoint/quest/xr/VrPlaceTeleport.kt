package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 120 — teleport to a place from its search row
 * (docs/M6-PLACE-TELEPORT.md).
 *
 * Pure Kotlin, no Android imports: the last leg of the step-119
 * place search — a row tap opens the place's detail, and this
 * step puts a TELEPORT button on it. The directory reply carries
 * a parcel id, not a region handle or a position, so the
 * teleport asks the dataserver for the parcel's info first:
 * ParcelInfoRequest (Low 54, AgentData + the parcel id) and the
 * reply (Low 55) carries the parcel's global position — GlobalX /
 * GlobalY / GlobalZ in meters — which this model turns into the
 * region handle + the local position the teleport sends, the
 * base's handle rule (`(regionMetersX shl 32) or regionMetersY`,
 * linkpoint-base ViewerSession.kt:5155, the same rule
 * [regionHandleFor] builds from a MapBlockReply).
 *
 * The template port is fresh: the base carries no ParcelInfoRequest
 * / ParcelInfoReply surface (no builder, no decode, no session
 * call — only the ParcelInfo model the parcel properties carry),
 * so the ids + builder + decode ride the vendored trunk here,
 * proven three ways before any code was written — the two local
 * message_template.msg copies (libremetaverse + linkpoint-agy,
 * both Low 54 / 55 with the same block/field order), the SL wiki's
 * ParcelInfoRequest / ParcelInfoReply layouts (same blocks and
 * fields), and linkpoint-agy's generated protocol (ParcelInfoRequest
 * Low 54, ParcelInfoReply Low 55). The request is reliable
 * (the template marks both messages reliable); the reply is
 * Zerocoded, like the other directory replies, so the circuit's
 * zero-decode applies before the decode arm reads it.
 *
 * The position is the grid's own: the reply's globals are the
 * parcel's position as the dataserver reports it, and the
 * teleport sends them verbatim — no landing-point invention, no
 * centre computation. A parcel's real landing point (the
 * ParcelProperties UserLocation the flat viewer teleports to
 * from a parcel's own panel) is a later chunk if the grid's
 * position proves wrong in practice; this step never claims the
 * globals are a landing point.
 *
 * Honesty rules, all harness-checked:
 * - A reply for another parcel never teleports: the fetch
 *   carries the parcel id it asked about, and the tick applies
 *   only a reply whose ParcelID matches it — a late reply for a
 *   closed detail drops, never fires.
 * - A malformed position never sends: a non-finite or negative
 *   global reads as no target ("NO POSITION"), never a guessed
 *   handle — grid coordinates are non-negative, so a negative
 *   is a broken reply, not a real parcel.
 * - A place with no parcel id never sends either (M6 step 130,
 *   docs/M6-PLACE-BLANK-NAMES.md): the decode carries null-id
 *   hits the base's way, so one still lists — under "UNNAMED"
 *   — but its TELEPORT refuses "NO PLACE ID" and draws
 *   dimmed, because a ParcelInfoRequest for the zero UUID is
 *   an ask about nothing.
 * - An ask that never answers names the miss ("NO ANSWER")
 *   past the base's 15 s search bound — the same bound the
 *   place search itself rides — and the fetch clears, so a
 *   late reply drops by its parcel id.
 * - One ask at a time: a tap while a fetch is in flight is
 *   inert (the button draws dimmed), and BACK from the detail
 *   clears the fetch, so a teleport the wearer backed away
 *   from can never fire later by surprise.
 * - The teleport itself rides the existing machinery: the send
 *   is the step-19 `teleportTo` on the handle + local position,
 *   and its start / progress / failure / arrival narrate
 *   through `setTeleportStatus`, which routes to the place
 *   view while it is open — the wearer watches the outcome
 *   where they tapped, the landmark picker's pattern.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How long a parcel-info ask may go unanswered before the line names the miss — the base's 15 s search bound, the place search's own timeout. */
const val PLACE_TELEPORT_TIMEOUT_MS: Long = 15_000L

/** The status line while the parcel-info ask is out. */
const val PLACE_TELEPORT_STATUS_FINDING: String = "FINDING PLACE..."

/** The status line when the parcel-info ask never answers — an error, the reply-failure name beside "NOT CONNECTED"'s send-failure name. */
const val PLACE_TELEPORT_STATUS_NO_ANSWER: String = "NO ANSWER"

/** The status line when the reply carries no usable position — an error, a malformed reply, never a guessed handle. */
const val PLACE_TELEPORT_STATUS_NO_POSITION: String = "NO POSITION"

/** The status line when the open detail's place has no parcel id — an error, the ask never goes out. */
const val PLACE_TELEPORT_STATUS_NO_PLACE_ID: String = "NO PLACE ID"

/**
 * The teleport's refusal for a parcel id, or null when the
 * id can be asked about (M6 step 130,
 * docs/M6-PLACE-BLANK-NAMES.md). The decode carries every
 * hit the base's way, null-id ones included, so a place the
 * grid answered without an id still lists — but the
 * dataserver has no parcel to report a position for, and a
 * ParcelInfoRequest for the zero UUID is an ask about
 * nothing. The refusal names the miss instead of sending
 * it: "NO PLACE ID", the pay / buy refusal idiom. A real id
 * — any non-zero UUID — never refuses here.
 */
fun placeTeleportRefusal(parcelId: UUID): String? =
    if (parcelId == UUID(0, 0)) PLACE_TELEPORT_STATUS_NO_PLACE_ID else null

/**
 * One parcel-info ask in flight: the parcel id it asks about and
 * when it went out. Immutable value — the activity holds it in
 * one @Volatile var across the region scope (which clears it when
 * the reply lands) and the loop thread (which writes it when the
 * ask goes out and reads it on the frame tick), the place
 * search's own shape.
 */
data class PlaceTeleportFetch(
    val parcelId: UUID,
    val sentAtMs: Long,
)

/**
 * True once a parcel-info ask has gone unanswered past the
 * timeout: the frame loop's per-frame tick ages the pending ask
 * out at 15 s (the base's search bound), so an ask that never
 * answers names the miss instead of claiming the parcel is
 * still being found. An ask still inside its window keeps
 * narrating, and no ask never times out.
 */
fun placeTeleportTimedOut(fetch: PlaceTeleportFetch?, nowMs: Long): Boolean =
    fetch != null && nowMs - fetch.sentAtMs >= PLACE_TELEPORT_TIMEOUT_MS

/** One teleport target, as a parcel-info reply grounds it: the region handle + the local position inside it. */
data class PlaceTeleportTarget(
    val regionHandle: Long,
    val x: Float,
    val y: Float,
    val z: Float,
) {
    // The teleport destination never
    // rides a toString (M6 step 525).
    override fun toString(): String =
        "PlaceTeleportTarget(" +
            "regionHandle=<redacted>, " +
            "x=<redacted>, y=<redacted>, " +
            "z=<redacted>)"
}

/**
 * The teleport target for a parcel-info reply's global position,
 * or null when the reply carries no usable position. The region
 * is the global position's 256 m tile — the region meters are
 * the globals floored to the tile — and the local position is
 * the remainder inside it, so a position on a tile boundary
 * reads as the tile's origin, never the next tile's. The handle
 * packs the region meters the base's way: `(regionMetersX shl
 * 32) or regionMetersY` (linkpoint-base ViewerSession.kt:5155,
 * the [regionHandleFor] rule). A non-finite or negative global
 * is a malformed reply — grid coordinates are non-negative —
 * and refuses, never a guessed handle.
 */
fun placeTeleportTarget(globalX: Float, globalY: Float, globalZ: Float): PlaceTeleportTarget? {
    if (!globalX.isFinite() || !globalY.isFinite() || !globalZ.isFinite()) return null
    if (globalX < 0f || globalY < 0f || globalZ < 0f) return null
    // M6 step 566: a global at or past 2^32 m
    // packs region meters that no longer fit
    // the handle's 32-bit half — the shift/OR
    // aliased another region, and far past it
    // Float.toInt() saturated outright.
    // Refuse on the same malformed path.
    if (globalX >= 4294967296f || globalY >= 4294967296f) return null
    // M6 step 567: Z past the region
    // height limit the form and the
    // classified/pick teleports already
    // enforce refuses on the same
    // malformed path (the event target's
    // Double Z narrowed to Float infinity
    // up there; this Float Z rode the
    // request as sent).
    if (globalZ > TELEPORT_COORD_MAX_Z) return null
    val regionMetersX = (globalX / 256f).toInt().toLong() * 256L
    val regionMetersY = (globalY / 256f).toInt().toLong() * 256L
    val handle = (regionMetersX shl 32) or regionMetersY
    return PlaceTeleportTarget(
        regionHandle = handle,
        x = globalX - regionMetersX.toFloat(),
        y = globalY - regionMetersY.toFloat(),
        z = globalZ,
    )
}
