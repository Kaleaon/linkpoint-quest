package app.linkpoint.quest.xr

/**
 * M6 parity, step 121 — teleport to an event from its search row
 * (docs/M6-EVENT-TELEPORT.md).
 *
 * Pure Kotlin, no Android imports: the last leg of the step-118
 * events search — a row tap opens the event's detail, and this
 * step puts a TELEPORT button on it. The directory reply carries
 * an event id, not a region handle or a position, so the
 * teleport asks the dataserver for the event's info first:
 * EventInfoRequest (Low 179, AgentData + the event id as a U32)
 * and the reply (Low 180) carries the event's global position —
 * GlobalPos, an LLVector3d in meters — which this model turns
 * into the region handle + the local position the teleport sends,
 * the base's handle rule (`(regionMetersX shl 32) or
 * regionMetersY`, linkpoint-base ViewerSession.kt:5155, the same
 * rule [regionHandleFor] builds from a MapBlockReply and the
 * place teleport rides from its F32 globals).
 *
 * The template port is fresh: the base carries no EventInfoRequest
 * / EventInfoReply surface (no builder, no decode, no session
 * call — verified: no EventInfo in base-seed Wire.kt, Messages.kt
 * or ViewerSession.kt, nor in the vendored trunk), so the ids +
 * builder + decode ride the vendored trunk here, proven four ways
 * before any code was written — the linkpoint-agy
 * message_template.msg copy (EventInfoRequest Low 179 /
 * EventInfoReply Low 180, same block/field order),
 * linkpoint-agy's generated protocol (MessageIdRegistry:
 * 0xFFFF00B3 / 0xFFFF00B4), the SL wiki's EventInfoRequest /
 * EventInfoReply layouts (same blocks and fields), and Lumiya's
 * EventInfoRequest / EventInfoReply classes (same wire bytes
 * FF FF 00 B3 / B4, same field order). The request is reliable
 * (the template marks both messages reliable); the reply is
 * Unencoded in the template — unlike the parcel reply's
 * Zerocoded — so the simulator never sets the packet's
 * zero-code flag for it, and the decode is flag-driven either
 * way, so the arm reads the body exactly as it arrives.
 *
 * The position is the grid's own: the reply's globals are the
 * event's position as the dataserver reports it, and the
 * teleport sends them verbatim — no landing-point invention, no
 * centre computation. An event's real landing point (the parcel
 * it sits on, the ParcelProperties UserLocation the flat viewer
 * teleports to from a parcel's own panel) is a later chunk if
 * the grid's position proves wrong in practice; this step never
 * claims the globals are a landing point.
 *
 * Honesty rules, all harness-checked:
 * - A reply for another event never teleports: the fetch
 *   carries the event id it asked about, and the tick applies
 *   only a reply whose EventID matches it — a late reply for a
 *   closed detail drops, never fires.
 * - A malformed position never sends: a non-finite or negative
 *   global reads as no target ("NO POSITION"), never a guessed
 *   handle — grid coordinates are non-negative, so a negative
 *   is a broken reply, not a real event.
 * - An ask that never answers names the miss ("NO ANSWER")
 *   past the base's 15 s search bound — the same bound the
 *   event search itself rides — and the fetch clears, so a
 *   late reply drops by its event id.
 * - One ask at a time: a tap while a fetch is in flight is
 *   inert (the button draws dimmed), and BACK from the detail
 *   clears the fetch, so a teleport the wearer backed away
 *   from can never fire later by surprise.
 * - The teleport itself rides the existing machinery: the send
 *   is the step-19 `teleportTo` on the handle + local position,
 *   and its start / progress / failure / arrival narrate
 *   through `setTeleportStatus`, which routes to the event
 *   view while it is open — the wearer watches the outcome
 *   where they tapped, the landmark picker's pattern.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How long an event-info ask may go unanswered before the line names the miss — the base's 15 s search bound, the event search's own timeout. */
const val EVENT_TELEPORT_TIMEOUT_MS: Long = 15_000L

/** The status line while the event-info ask is out. */
const val EVENT_TELEPORT_STATUS_FINDING: String = "FINDING EVENT..."

/** The status line when the event-info ask never answers — an error, the reply-failure name beside "NOT CONNECTED"'s send-failure name. */
const val EVENT_TELEPORT_STATUS_NO_ANSWER: String = "NO ANSWER"

/** The status line when the reply carries no usable position — an error, a malformed reply, never a guessed handle. */
const val EVENT_TELEPORT_STATUS_NO_POSITION: String = "NO POSITION"

/**
 * One event-info ask in flight: the event id it asks about and
 * when it went out. Immutable value — the activity holds it in
 * one @Volatile var across the region scope (which clears it when
 * the reply lands) and the loop thread (which writes it when the
 * ask goes out and reads it on the frame tick), the event
 * search's own shape.
 */
data class EventTeleportFetch(
    val eventId: Long,
    val sentAtMs: Long,
)

/**
 * True once an event-info ask has gone unanswered past the
 * timeout: the frame loop's per-frame tick ages the pending ask
 * out at 15 s (the base's search bound), so an ask that never
 * answers names the miss instead of claiming the event is
 * still being found. An ask still inside its window keeps
 * narrating, and no ask never times out.
 */
fun eventTeleportTimedOut(fetch: EventTeleportFetch?, nowMs: Long): Boolean =
    fetch != null && nowMs - fetch.sentAtMs >= EVENT_TELEPORT_TIMEOUT_MS

/** One teleport target, as an event-info reply grounds it: the region handle + the local position inside it. */
data class EventTeleportTarget(
    val regionHandle: Long,
    val x: Float,
    val y: Float,
    val z: Float,
) {
    // The teleport destination never
    // rides a toString (M6 step 525).
    override fun toString(): String =
        "EventTeleportTarget(" +
            "regionHandle=<redacted>, " +
            "x=<redacted>, y=<redacted>, " +
            "z=<redacted>)"
}

/**
 * The teleport target for an event-info reply's global position,
 * or null when the reply carries no usable position. The region
 * is the global position's 256 m tile — the region meters are
 * the globals floored to the tile — and the local position is
 * the remainder inside it, so a position on a tile boundary
 * reads as the tile's origin, never the next tile's. The handle
 * packs the region meters the base's way: `(regionMetersX shl
 * 32) or regionMetersY` (linkpoint-base ViewerSession.kt:5155,
 * the [regionHandleFor] rule). The globals arrive as an
 * LLVector3d — doubles — so the tile math rides doubles and the
 * local position narrows to float at the end, the teleport's
 * own shape. A non-finite or negative global is a malformed
 * reply — grid coordinates are non-negative — and refuses,
 * never a guessed handle.
 */
fun eventTeleportTarget(globalX: Double, globalY: Double, globalZ: Double): EventTeleportTarget? {
    if (!globalX.isFinite() || !globalY.isFinite() || !globalZ.isFinite()) return null
    if (globalX < 0.0 || globalY < 0.0 || globalZ < 0.0) return null
    // M6 step 566: a global at or past 2^32 m
    // packs region meters that no longer fit
    // the handle's 32-bit half — the shift/OR
    // aliased another region, and far past it
    // Double.toLong() saturated outright.
    // Refuse on the same malformed path.
    if (globalX >= 4294967296.0 || globalY >= 4294967296.0) return null
    // M6 step 567: Z past the region
    // height limit the form and the
    // classified/pick teleports already
    // enforce — a huge finite Double Z
    // also narrowed to a Float infinity
    // the teleport request then carried.
    if (globalZ > TELEPORT_COORD_MAX_Z.toDouble()) return null
    val regionMetersX = (globalX / 256.0).toLong() * 256L
    val regionMetersY = (globalY / 256.0).toLong() * 256L
    val handle = (regionMetersX shl 32) or regionMetersY
    return EventTeleportTarget(
        regionHandle = handle,
        x = (globalX - regionMetersX).toFloat(),
        y = (globalY - regionMetersY).toFloat(),
        z = globalZ.toFloat(),
    )
}
