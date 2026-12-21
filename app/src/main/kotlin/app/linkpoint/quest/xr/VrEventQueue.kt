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
        // M6 step 586 (docs/M6-SIM-IP-CANONICAL.md):
        // the string form stood unchecked, so a
        // hostname, "127.1", "0177.0.0.1" (octal to
        // InetAddress), a bare integer, or
        // "999.0.0.1" rode into the re-enter loop's
        // dial as a destination the event never
        // named in dotted form. Canonical dotted
        // IPv4 or the arrival is refused, like a
        // wrong-size binary.
        is String -> parseDottedIpv4OrNull(raw) ?: return null
        else -> return null
    }
    // M6 step 564 (docs/M6-TELEPORT-FINISH-PORT.md):
    // SimPort / CircuitCode were read with
    // Number.toInt(), which truncates: a Long
    // 2^32+9001 aliased port 9001, a fractional
    // real dropped its fraction, NaN became 0,
    // and any Int outside 1..65535 stood as a
    // port the re-enter loop then dialled.
    // Both now require an exact Int (integral
    // Long/real in range still reads as before);
    // the port must also be a real UDP port.
    // A malformed numeric circuit code refuses
    // the whole arrival rather than aliasing
    // another circuit; absent / non-numeric
    // still defaults, as before.
    val simPort = (info["SimPort"] as? Number)
        ?.let(::exactIntOrNull)
        ?.takeIf { it in 1..65535 } ?: return null
    val seedCapability = info["SeedCapability"]?.toString() ?: ""
    val circuitCode = when (val raw = info["CircuitCode"]) {
        is Number -> exactIntOrNull(raw) ?: return null
        else -> defaultCircuitCode
    }
    // M6 step 566 (docs/M6-WIRE-LONG-PARSERS.md):
    // RegionHandle was read with Number.toLong(),
    // which saturates a real past the Long range
    // to Long.MAX_VALUE, drops a fraction, and
    // reads NaN as 0 — a handle naming no region
    // the event sent. It now requires an exact
    // Long; malformed takes the absent default 0.
    val regionHandle = info["RegionHandle"].wireLongOrNull() ?: 0L
    // The arrival position is region-local:
    // past the 4096 m coordinate limit it
    // names no place in the region (a huge
    // finite real / Long narrowed to a
    // finite Float far outside it), so the
    // absent default stands there too.
    val position = vec3OrNull(info["Location"], maxAbs = 4096f)
        ?: floatArrayOf(128f, 128f, 30f)
    val lookAt = vec3OrNull(info["LookAt"]) ?: floatArrayOf(0f, 1f, 0f)
    return TeleportFinishFacts(simIp, simPort, seedCapability, circuitCode, regionHandle, position, lookAt)
}

/**
 * The exact [Int] a wire [Number] names, or null
 * when it names none: a Long outside the Int
 * range, a fractional or non-finite real, or a
 * number type the LLSD wire never carries.
 * (M6 step 564 — `Number.toInt()` truncated all
 * of those into a plausible-looking Int.
 * Step 565 shares it with the other shell
 * LLSD parsers — inventory, group members,
 * parcel — through [wireIntOrNull].)
 */

/** The exact [Int] a wire value names, or null when it is not a number naming one. */
internal fun Any?.wireIntOrNull(): Int? =
    (this as? Number)?.let(::exactIntOrNull)

/** The exact [Long] a wire value names, or null when it is not a number naming one. */
internal fun Any?.wireLongOrNull(): Long? =
    (this as? Number)?.let(::exactLongOrNull)

/**
 * The exact [Long] a wire [Number] names, or null
 * when it names none: a fractional or non-finite
 * real, a real past the Long range (which
 * `Number.toLong()` saturated to Long.MAX_VALUE
 * / Long.MIN_VALUE), or a number type the LLSD
 * wire never carries. Integral types read as
 * before, sign and all — a group powers mask or
 * region handle with the high bit set is a real
 * bit pattern, not an error. (M6 step 566.)
 */
internal fun exactLongOrNull(value: Number): Long? = when (value) {
    is Byte, is Short, is Int, is Long -> value.toLong()
    is Float -> value.takeIf {
        it.isFinite() && it % 1f == 0f &&
            it >= -9223372036854775808f &&
            // 2^63 itself saturates to Long.MAX_VALUE.
            it < 9223372036854775808f
    }?.toLong()
    is Double -> value.takeIf {
        it.isFinite() && it % 1.0 == 0.0 &&
            it >= -9223372036854775808.0 &&
            it < 9223372036854775808.0
    }?.toLong()
    else -> null
}

internal fun exactIntOrNull(value: Number): Int? = when (value) {
    is Byte, is Short, is Int -> value.toInt()
    is Long -> value.takeIf {
        it in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()
    }?.toInt()
    is Float -> value.takeIf {
        it.isFinite() && it % 1f == 0f &&
            it >= Int.MIN_VALUE.toFloat() &&
            // Int.MAX_VALUE.toFloat() rounds up
            // to 2^31, which toInt() saturates.
            it < 2147483648f
    }?.toInt()
    is Double -> value.takeIf {
        it.isFinite() && it % 1.0 == 0.0 &&
            it >= Int.MIN_VALUE.toDouble() &&
            it <= Int.MAX_VALUE.toDouble()
    }?.toInt()
    else -> null
}

/** Three numbers as a [FloatArray], or null when the value is not a 3-number list. */
private fun vec3OrNull(raw: Any?, maxAbs: Float? = null): FloatArray? {
    val list = raw as? List<*> ?: return null
    if (list.size < 3) return null
    // M6 step 568: a huge or non-finite
    // wire real narrowed to a Float
    // infinity / NaN arrival position
    // (or look direction) the re-enter
    // loop then acted on. A component
    // naming no finite Float takes the
    // absent path, so the region default
    // stands, as for a non-number.
    val x = (list[0] as? Number)?.toFloat()
        ?.takeIf {
            it.isFinite() &&
                (maxAbs == null || it in -maxAbs..maxAbs)
        } ?: return null
    val y = (list[1] as? Number)?.toFloat()
        ?.takeIf {
            it.isFinite() &&
                (maxAbs == null || it in -maxAbs..maxAbs)
        } ?: return null
    val z = (list[2] as? Number)?.toFloat()
        ?.takeIf {
            it.isFinite() &&
                (maxAbs == null || it in -maxAbs..maxAbs)
        } ?: return null
    return floatArrayOf(x, y, z)
}

/**
 * The canonical dotted-IPv4 form of [field], or
 * null when it is not exactly that: four decimal
 * octets 0..255, no leading zeros, no sign, no
 * spaces, ASCII digits only (M6 step 586 —
 * docs/M6-SIM-IP-CANONICAL.md). The grid names a
 * simulator by dotted IPv4 (the login reply's
 * `sim_ip`, TeleportFinish's string `SimIP` — its
 * binary form is four bytes), but the dial
 * resolves whatever string it is handed:
 * `InetAddress.getByName` accepts hostnames,
 * "127.1", octal "0177.0.0.1", and a bare
 * integer, so a malformed reply could point the
 * circuit at a host the grid never named.
 * Canonical form passes bit-for-bit; anything
 * else reads null, the absent form each caller
 * already refuses for.
 */
internal fun parseDottedIpv4OrNull(field: String): String? {
    val parts = field.split('.')
    if (parts.size != 4) return null
    for (part in parts) {
        if (part.isEmpty() || part.length > 3) return null
        if (part.length > 1 && part[0] == '0') return null
        var value = 0
        for (c in part) {
            if (c !in '0'..'9') return null
            value = value * 10 + (c - '0')
        }
        if (value > 255) return null
    }
    return field
}
