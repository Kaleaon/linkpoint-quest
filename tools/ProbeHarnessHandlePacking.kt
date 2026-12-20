package app.linkpoint.quest.tools

import app.linkpoint.core.net.MapBlockInfo
import app.linkpoint.quest.xr.eventTeleportTarget
import app.linkpoint.quest.xr.placeTeleportTarget
import app.linkpoint.quest.xr.regionHandleFor
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 621 (M6 step 567)
 * lives in its own file, like sections
 * 332-620. UNVERIFIED-ON-DEVICE.
 *
 * Step 566 named the handle-packing
 * survey: `regionHandleFor` packed a
 * map block's Int grid coordinates
 * unchecked — a coordinate at or past
 * 2^24 packs meters past the handle's
 * 32-bit half (2^24 * 256 is 2^32, so X
 * aliased coordinate 0 and a large Y
 * ORed into the X half), and a negative
 * coordinate sign-extended across both
 * halves. The wire's u16 coordinates
 * never reach it, but the model now
 * refuses on its existing null path,
 * first match still winning. The same
 * survey's huge global Z: the event
 * target's Double Z narrowed to a
 * Float infinity past the Float range,
 * and neither event nor place target
 * bounded Z at all — both now refuse
 * past the 4096 m region height limit
 * the form and the classified/pick
 * teleports already enforce (those two
 * already capped Z, so their narrowing
 * was safe). The other two `shl 32`
 * packing sites are the step-566-bounded
 * tile math. Shell-owned only, no SEAM
 * entry. Docs: docs/M6-HANDLE-PACKING.md.
 */
private fun handleBlock(
    x: Int,
    y: Int,
    name: String = "Sunny",
) = MapBlockInfo(x, y, name, 0, 0L, 20, 0, UUID(0, 0))

internal fun handlePackingChecks(
    seed: File,
) {
    // --- 621. M6, handle packing,
    // step 567
    // (docs/M6-HANDLE-PACKING.md).
    check("ordinary grid coordinates pack exact") {
        regionHandleFor(
            listOf(handleBlock(1000, 1001)),
            "sunny",
        ) == ((256000L shl 32) or 256256L) &&
            regionHandleFor(
                listOf(handleBlock(0, 0)),
                "Sunny",
            ) == 0L &&
            regionHandleFor(
                listOf(handleBlock(65535, 65535)),
                "Sunny",
            ) == ((16776960L shl 32) or 16776960L)
    }
    check("largest grid coordinate below 2^24 packs exact") {
        regionHandleFor(
            listOf(handleBlock(16777215, 16777215)),
            "Sunny",
        ) == ((4294967040L shl 32) or 4294967040L)
    }
    check("grid X at or past 2^24 refuses, never aliases coordinate 0") {
        regionHandleFor(
            listOf(handleBlock(16777216, 1001)),
            "Sunny",
        ) == null &&
            regionHandleFor(
                listOf(handleBlock(Int.MAX_VALUE, 1001)),
                "Sunny",
            ) == null
    }
    check("grid Y at or past 2^24 and negative coordinates refuse") {
        regionHandleFor(
            listOf(handleBlock(1000, 16777216)),
            "Sunny",
        ) == null &&
            regionHandleFor(
                listOf(handleBlock(-1, 1001)),
                "Sunny",
            ) == null &&
            regionHandleFor(
                listOf(handleBlock(1000, -1)),
                "Sunny",
            ) == null &&
            regionHandleFor(
                listOf(handleBlock(Int.MIN_VALUE, Int.MIN_VALUE)),
                "Sunny",
            ) == null
    }
    check("a malformed first match refuses; a later valid namesake never wins") {
        regionHandleFor(
            listOf(
                handleBlock(16777216, 1001),
                handleBlock(1000, 1001),
            ),
            "Sunny",
        ) == null &&
            regionHandleFor(
                listOf(handleBlock(1000, 1001, "Elsewhere")),
                "Sunny",
            ) == null
    }
    check("event global Z at the height limit reads, past it refuses") {
        eventTeleportTarget(256100.5, 256300.25, 4096.0)
            ?.z == 4096f &&
            eventTeleportTarget(256100.5, 256300.25, 4096.5) == null &&
            // Past the Float range this
            // narrowed to infinity before.
            eventTeleportTarget(256100.5, 256300.25, 1.0e300) == null &&
            eventTeleportTarget(
                256100.5,
                256300.25,
                Double.MAX_VALUE,
            ) == null
    }
    check("place global Z at the height limit reads, past it refuses") {
        placeTeleportTarget(256100.5f, 256300.25f, 4096f)
            ?.z == 4096f &&
            placeTeleportTarget(256100.5f, 256300.25f, 4097f) == null &&
            placeTeleportTarget(256100.5f, 256300.25f, 3.0e38f) == null
    }
    check("handle packing guards stand in the three packing files") {
        val base = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        val teleport = File(seed, base + "VrTeleport.kt").readText()
        val event = File(seed, base + "VrEventTeleport.kt").readText()
        val place = File(seed, base + "VrPlaceTeleport.kt").readText()
        "0 until (1 shl 24)" in teleport &&
            "globalZ > TELEPORT_COORD_MAX_Z.toDouble()" in event &&
            "globalZ > TELEPORT_COORD_MAX_Z" in place
    }
}
