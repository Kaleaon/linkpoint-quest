package app.linkpoint.quest.xr

import app.linkpoint.quest.session.CrossedRegionFacts

/**
 * M6 parity, step 20 — the event queue + TeleportFinish arrival
 * (docs/M6-EVENT-QUEUE.md).
 *
 * Pure Kotlin, no Android imports: a teleport to another region
 * lands with TeleportFinish over the event queue, and the shell
 * re-enters on the destination the same way it follows a
 * CrossedRegion — the same session / agent / circuit code, the
 * same re-enter loop ([RegionConnect] owns the loop; this file
 * only owns the event body's shape). The base
 * (linkpoint-base `ViewerSession.onEvent`, head `f251ca87`) is
 * the authority for that shape, and the Second Life wiki's
 * EventQueueGet page for the vectors: they arrive as arrays of
 * three reals, never as a bare `<vector3>` element (which this
 * trunk's LLSD parser would refuse).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The destination a TeleportFinish event names, parsed from its Info block. */
data class TeleportFinishFacts(
    /** Destination simulator host, dotted IPv4 ("10.0.0.2"). */
    val simIp: String,
    /** Destination simulator UDP port. */
    val simPort: Int,
    /** Destination seed capability URL ("" when the event does not carry one). */
    val seedCapability: String,
    /** Circuit code for the destination (the event's, or the current circuit's when absent). */
    val circuitCode: Int,
    /** Destination region handle (0 when the event does not carry one — the movement-complete supplies it). */
    val regionHandle: Long,
    /** Arrival position from the event's Location, or the region default (128/128/30) when absent. */
    val position: FloatArray,
    /** Arrival look direction from the event's LookAt, or +Y when absent. */
    val lookAt: FloatArray,
) {
    /** The crossing the re-enter loop follows, like a CrossedRegion. */
    fun toCrossedRegionFacts() =
        CrossedRegionFacts(simIp, simPort, regionHandle, seedCapability, position, lookAt)

    /**
     * M6 step 492 — the generated data-class
     * toString printed the seed capability
     * (a bearer <redacted>) and the circuit
     * code verbatim, so any log, status word
     * or bug report interpolating the arrival
     * leaked them
     * (docs/M6-CROSSING-SECRET-TOSTRING.md).
     * The secrets stand redacted; the rest
     * stays for diagnosis.
     */
    override fun toString(): String =
        "TeleportFinishFacts(simIp=$simIp, simPort=$simPort, " +
            "seedCapability=<redacted>, circuitCode=<redacted>, " +
            "regionHandle=$regionHandle, " +
            "position=${position.contentToString()}, " +
            "lookAt=${lookAt.contentToString()})"
}

/**
 * Parse a TeleportFinish event body into its destination, or null
 * when the body carries nothing usable — the session then stays
 * exactly where it is (the base's rule: a TeleportFinish without
 * a usable Info block must not break the session).
 *
 * The shape is the base's (`ViewerSession.onEvent`): `Info` is a
 * one-element list whose first entry is the map, or the map
 * itself; `SimIP` is a 4-byte binary (dotted) or a string;
 * `SimPort` is required; `SeedCapability` defaults to "";
 * `CircuitCode` defaults to [defaultCircuitCode] (the current
 * circuit's code — the base's rule); `RegionHandle` defaults to
 * 0; `Location` / `LookAt` are read only when they are arrays of
 * three numbers (the wiki's shape) — anything else reads as
 * absent, and the region default stands, so the new region's
 * AgentMovementComplete is the authority for the position, never
 * a guess.
 */
fun parseTeleportFinish(body: Map<String, Any?>, defaultCircuitCode: Int): TeleportFinishFacts? {
    val info = when (val raw = body["Info"]) {
        is List<*> -> raw.firstOrNull() as? Map<*, *>
        is Map<*, *> -> raw
        else -> null
    } ?: return null
    val simIp = when (val raw = info["SimIP"]) {
        is ByteArray -> if (raw.size == 4) {
            raw.joinToString(".") { (it.toInt() and 0xFF).toString() }
        } else {
            return null
        }
        is String -> raw
        else -> return null
    }
    val simPort = (info["SimPort"] as? Number)?.toInt() ?: return null
    val seedCapability = info["SeedCapability"]?.toString() ?: ""
    val circuitCode = (info["CircuitCode"] as? Number)?.toInt() ?: defaultCircuitCode
    val regionHandle = (info["RegionHandle"] as? Number)?.toLong() ?: 0L
    val position = vec3OrNull(info["Location"]) ?: floatArrayOf(128f, 128f, 30f)
    val lookAt = vec3OrNull(info["LookAt"]) ?: floatArrayOf(0f, 1f, 0f)
    return TeleportFinishFacts(simIp, simPort, seedCapability, circuitCode, regionHandle, position, lookAt)
}

/** Three numbers as a [FloatArray], or null when the value is not a 3-number list. */
private fun vec3OrNull(raw: Any?): FloatArray? {
    val list = raw as? List<*> ?: return null
    if (list.size < 3) return null
    val x = (list[0] as? Number)?.toFloat() ?: return null
    val y = (list[1] as? Number)?.toFloat() ?: return null
    val z = (list[2] as? Number)?.toFloat() ?: return null
    return floatArrayOf(x, y, z)
}
