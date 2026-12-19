package app.linkpoint.quest.tools

import app.linkpoint.core.net.Incoming
import app.linkpoint.quest.session.CrossedRegionFacts
import app.linkpoint.quest.xr.TeleportFinishFacts
import java.io.File

/**
 * ProbeHarness section 546 (M6 step 492)
 * lives in its own file, like sections
 * 332-545. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-491 redacted the login types;
 * the crossing types were still data
 * classes whose generated toString printed
 * the seed capability (and, on the
 * TeleportFinish facts, the circuit code)
 * verbatim. Each now stands its secrets
 * redacted. No check claims a crossing ran.
 * Docs: docs/M6-CROSSING-SECRET-TOSTRING.md.
 */
internal fun crossingSecretToStringChecks(seed: File) {
    // --- 546. M6, crossing secret
    // toString, step 492
    // (docs/M6-CROSSING-SECRET-TOSTRING.md).
    val crossed = Incoming.CrossedRegion(
        "127.0.0.1", 9000, 123456789L,
        "https://sim.example/seed-492",
        floatArrayOf(128f, 128f, 30f),
        floatArrayOf(0f, 1f, 0f),
    )
    check("crossed word hides the seed capability") {
        !crossed.toString().contains("seed-492")
    }
    check("crossed word stands the seed redacted") {
        crossed.toString().contains("seedCap=<redacted>")
    }
    check("crossed word keeps host, port and handle") {
        crossed.toString().contains("ip=127.0.0.1") &&
            crossed.toString().contains("port=9000") &&
            crossed.toString().contains("regionHandle=123456789")
    }
    val facts = CrossedRegionFacts(
        "127.0.0.1", 9001, 987654321L,
        "https://sim.example/seed-492",
        floatArrayOf(64f, 64f, 25f),
        floatArrayOf(1f, 0f, 0f),
    )
    check("facts word hides the seed capability") {
        !facts.toString().contains("seed-492")
    }
    check("facts word stands the seed redacted, keeps host") {
        facts.toString().contains("seedCapability=<redacted>") &&
            facts.toString().contains("ip=127.0.0.1") &&
            facts.toString().contains("port=9001")
    }
    val finish = TeleportFinishFacts(
        "127.0.0.1", 9002,
        "https://sim.example/seed-492", 424242,
        555000111L,
        floatArrayOf(128f, 128f, 30f),
        floatArrayOf(0f, 1f, 0f),
    )
    check("finish word hides the seed capability") {
        !finish.toString().contains("seed-492")
    }
    check("finish word hides the circuit code") {
        !finish.toString().contains("424242")
    }
    check("finish word stands both secrets redacted") {
        finish.toString().contains("seedCapability=<redacted>") &&
            finish.toString().contains("circuitCode=<redacted>")
    }
    check("finish word keeps host, port and handle") {
        finish.toString().contains("simIp=127.0.0.1") &&
            finish.toString().contains("simPort=9002") &&
            finish.toString().contains("regionHandle=555000111")
    }
    check("crossing secrets still reach their fields") {
        crossed.seedCap.endsWith("seed-492") &&
            facts.seedCapability.endsWith("seed-492") &&
            finish.seedCapability.endsWith("seed-492") &&
            finish.circuitCode == 424242
    }
    check("converted facts carry the seed, word hides it") {
        val converted = finish.toCrossedRegionFacts()
        converted.seedCapability.endsWith("seed-492") &&
            !converted.toString().contains("seed-492")
    }
    check("all three words are overridden in source") {
        // RegionConnect.kt gained two more
        // overrides at step 493 (RegionFacts,
        // QueuedReenter), one at step 531
        // (RegionInfo) and two at step 534
        // (the Failed words), so its count
        // is 6.
        listOf(
            "app/src/main/kotlin/app/linkpoint/core/net/Messages.kt" to 1,
            "app/src/main/kotlin/app/linkpoint/quest/session/RegionConnect.kt" to 6,
            "app/src/main/kotlin/app/linkpoint/quest/xr/VrEventQueue.kt" to 1,
        ).all { (path, count) ->
            File(seed, path).readText()
                .split("override fun toString()").size == count + 1
        }
    }
    check("crossed word renders the position, not an identity") {
        crossed.toString().contains("position=[128.0, 128.0, 30.0]")
    }
}
