package app.linkpoint.quest.tools

import app.linkpoint.quest.session.GroupMemberData
import app.linkpoint.quest.xr.eventTeleportTarget
import app.linkpoint.quest.xr.parseTeleportFinish
import app.linkpoint.quest.xr.placeTeleportTarget
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 620 (M6 step 566)
 * lives in its own file, like sections
 * 332-619. UNVERIFIED-ON-DEVICE.
 *
 * Step 565 named the remaining shell
 * Number.toLong() sites: group powers
 * (GroupMemberData default_powers /
 * powers) and the TeleportFinish region
 * handle. Number.toLong() saturates a
 * real past the Long range — a powers
 * real of 2^63 read as Long.MAX_VALUE,
 * every power bit set — drops fractions,
 * and reads NaN as 0. All read through
 * wireLongOrNull now; a malformed number
 * takes the field's existing absent
 * default, integral Long/real in range
 * reads as before, sign and all. The
 * survey also found the teleport tile
 * math: a global at or past 2^32 m packs
 * region meters past the handle's
 * 32-bit half and aliased another region
 * (far past it, toLong/toInt saturated);
 * both targets refuse on their existing
 * malformed path. Left standing as
 * genuinely safe: Int widenings, the
 * StereoFrame budget fraction (a bounded
 * constant), and the ledger's
 * String.toLong() inside its drop-the-
 * line try/catch (overflow throws, the
 * row drops). Vendored trunk files
 * untouched, no SEAM entry.
 * Docs: docs/M6-WIRE-LONG-PARSERS.md.
 */
private val wireLongGroupId =
    UUID.fromString("33333333-3333-3333-3333-333333333333")
private val wireLongMemberId =
    UUID.fromString("44444444-4444-4444-4444-444444444444")
private const val WIRE_LONG_BIG_POWERS =
    (1L shl 40) or 0xFFL

private fun wireLongGroup(
    defaultPowers: Any? = 0x1FFL,
    powers: Any? = WIRE_LONG_BIG_POWERS,
) = GroupMemberData.parseReply(
    mapOf(
        "group_id" to wireLongGroupId,
        "defaults" to mapOf(
            "default_powers" to defaultPowers,
        ),
        "members" to mapOf(
            wireLongMemberId.toString() to
                if (powers == null) {
                    emptyMap<String, Any?>()
                } else {
                    mapOf("powers" to powers)
                },
        ),
    ),
)

private fun wireLongFinish(
    regionHandle: Any? = (256000L shl 32) or 256256L,
) = parseTeleportFinish(
    mapOf(
        "Info" to listOf(
            mapOf(
                "SimIP" to "10.0.0.2",
                "SimPort" to 9001,
                "RegionHandle" to regionHandle,
            ),
        ),
    ),
    99,
)

internal fun wireLongParsersChecks(
    seed: File,
) {
    // --- 620. M6, wire long parsers,
    // step 566
    // (docs/M6-WIRE-LONG-PARSERS.md).
    check("ordinary group powers parse exact, past 2^32 and via default") {
        wireLongGroup()?.members?.single()?.powers ==
            WIRE_LONG_BIG_POWERS &&
            wireLongGroup(powers = null)
                ?.members?.single()?.powers == 0x1FFL &&
            wireLongGroup(powers = 255)
                ?.members?.single()?.powers == 255L
    }
    check("group powers real past the Long range never saturates to all bits") {
        // 2^63 saturated to Long.MAX_VALUE
        // under Number.toLong(); malformed
        // member powers take the default,
        // malformed default powers take 0.
        wireLongGroup(powers = 9223372036854775808.0)
            ?.members?.single()?.powers == 0x1FFL &&
            wireLongGroup(
                defaultPowers = 1.0e19,
                powers = null,
            )?.members?.single()?.powers == 0L &&
            wireLongGroup(powers = -1.0e19)
                ?.members?.single()?.powers == 0x1FFL
    }
    check("group powers fractional and non-finite take defaults; integral real reads") {
        wireLongGroup(powers = 255.5)
            ?.members?.single()?.powers == 0x1FFL &&
            wireLongGroup(powers = Double.NaN)
                ?.members?.single()?.powers == 0x1FFL &&
            wireLongGroup(powers = Double.POSITIVE_INFINITY)
                ?.members?.single()?.powers == 0x1FFL &&
            wireLongGroup(powers = 1099511627776.0)
                ?.members?.single()?.powers == (1L shl 40) &&
            wireLongGroup(powers = 16777216f)
                ?.members?.single()?.powers == 16777216L &&
            wireLongGroup(powers = -1L)
                ?.members?.single()?.powers == -1L
    }
    check("ordinary region handle parses exact") {
        wireLongFinish()?.regionHandle ==
            ((256000L shl 32) or 256256L) &&
            wireLongFinish(regionHandle = 555)
                ?.regionHandle == 555L &&
            wireLongFinish(regionHandle = 555.0)
                ?.regionHandle == 555L &&
            wireLongFinish(regionHandle = null)
                ?.regionHandle == 0L
    }
    check("region handle past the Long range, fractional or NaN takes absent 0") {
        wireLongFinish(
            regionHandle = 9223372036854775808.0,
        )?.regionHandle == 0L &&
            wireLongFinish(regionHandle = 555.5)
                ?.regionHandle == 0L &&
            wireLongFinish(regionHandle = Double.NaN)
                ?.regionHandle == 0L &&
            wireLongFinish(
                regionHandle = Double.NEGATIVE_INFINITY,
            )?.regionHandle == 0L
    }
    check("region handle boundary reals read exact, never saturated") {
        // -2^63 is Long.MIN_VALUE exactly;
        // the largest Double below 2^63 is
        // 2^63-1024 and reads as itself.
        wireLongFinish(
            regionHandle = -9223372036854775808.0,
        )?.regionHandle == Long.MIN_VALUE &&
            wireLongFinish(
                regionHandle = 9223372036854774784.0,
            )?.regionHandle == 9223372036854774784L &&
            wireLongFinish(regionHandle = Long.MAX_VALUE)
                ?.regionHandle == Long.MAX_VALUE
    }
    check("teleport globals at or past 2^32 refuse, just below reads exact") {
        eventTeleportTarget(4294967296.0, 256256.0, 25.0) == null &&
            eventTeleportTarget(1.0e300, 256256.0, 25.0) == null &&
            placeTeleportTarget(4294967296f, 256256f, 25f) == null &&
            placeTeleportTarget(3.0e38f, 256256f, 25f) == null &&
            eventTeleportTarget(4294967295.0, 256256.0, 25.0)
                ?.let {
                    it.regionHandle ==
                        ((4294967040L shl 32) or 256256L) &&
                        it.x == 255f
                } == true &&
            placeTeleportTarget(4294967040f, 256256f, 25f)
                ?.let {
                    it.regionHandle ==
                        ((4294967040L shl 32) or 256256L) &&
                        it.x == 0f
                } == true
    }
    check("no truncating Number.toLong remains in the wire parsers") {
        val base = "app/src/main/kotlin/app/linkpoint/quest/"
        listOf(
            "session/GroupMemberData.kt",
            "xr/VrEventQueue.kt",
        ).all { path ->
            val src = File(seed, base + path).readText()
            "as? Number)?.toLong()" !in src &&
                "wireLongOrNull" in src
        }
    }
}
