package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.parseTeleportFinish
import java.io.File

/**
 * ProbeHarness section 618 (M6 step 564)
 * lives in its own file, like sections
 * 332-617. UNVERIFIED-ON-DEVICE.
 *
 * parseTeleportFinish read SimPort and
 * CircuitCode with Number.toInt(), which
 * truncates: a Long 2^32+9001 aliased port
 * 9001, a fractional real dropped its
 * fraction, NaN became 0, and any Int
 * outside 1..65535 stood as a port the
 * re-enter loop then dialled. Both require
 * an exact Int now (integral Long/real in
 * range still reads as before), the port
 * must be a real UDP port, and a malformed
 * numeric circuit code refuses the arrival
 * instead of aliasing another circuit;
 * absent / non-numeric still defaults.
 * Docs: docs/M6-TELEPORT-FINISH-PORT.md.
 */
private fun finishWith(
    simPort: Any? = 9001,
    circuitCode: Any? = 12345,
    includeCircuit: Boolean = true,
) = parseTeleportFinish(
    mapOf(
        "Info" to listOf(
            buildMap<String, Any?> {
                put("SimIP", "10.0.0.2")
                put("SimPort", simPort)
                if (includeCircuit) put("CircuitCode", circuitCode)
            },
        ),
    ),
    99,
)

internal fun teleportFinishPortChecks(
    seed: File,
) {
    // --- 618. M6, teleport finish port,
    // step 564
    // (docs/M6-TELEPORT-FINISH-PORT.md).
    check("ordinary port and circuit code parse exact") {
        val f = finishWith()
        f != null && f.simPort == 9001 && f.circuitCode == 12345
    }
    check("port and circuit boundaries are exact") {
        finishWith(simPort = 1)?.simPort == 1 &&
            finishWith(simPort = 65535)?.simPort == 65535 &&
            finishWith(circuitCode = Int.MIN_VALUE)
                ?.circuitCode == Int.MIN_VALUE &&
            finishWith(circuitCode = Int.MAX_VALUE)
                ?.circuitCode == Int.MAX_VALUE
    }
    check("Long port past 2^32 refuses instead of aliasing 9001") {
        finishWith(simPort = 4294967296L + 9001) == null &&
            finishWith(simPort = 65536) == null &&
            finishWith(simPort = 65536L) == null
    }
    check("zero and negative ports refuse") {
        finishWith(simPort = 0) == null &&
            finishWith(simPort = -9001) == null &&
            finishWith(simPort = -4294957295L) == null
    }
    check("fractional and non-finite ports refuse") {
        finishWith(simPort = 9001.5) == null &&
            finishWith(simPort = Double.NaN) == null &&
            finishWith(simPort = Double.POSITIVE_INFINITY) == null &&
            finishWith(simPort = 9001.5f) == null
    }
    check("Long circuit code past 2^32 refuses instead of aliasing") {
        finishWith(circuitCode = 4294967296L + 12345) == null &&
            finishWith(circuitCode = -4294967296L + 12345) == null &&
            finishWith(circuitCode = 2147483648L) == null
    }
    check("integral Long/real reads as before; absent circuit defaults") {
        val f = finishWith(simPort = 9001L, circuitCode = 12345.0)
        f != null && f.simPort == 9001 && f.circuitCode == 12345 &&
            finishWith(includeCircuit = false)?.circuitCode == 99 &&
            finishWith(circuitCode = "12345")?.circuitCode == 99 &&
            finishWith(circuitCode = 12345.5) == null &&
            finishWith(circuitCode = 2147483648f) == null
    }
    check("no truncating Number.toInt remains in the parser") {
        val parser = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/" +
                "VrEventQueue.kt",
        ).readText()
        "as? Number)?.toInt()" !in parser &&
            "exactIntOrNull" in parser
    }
}
