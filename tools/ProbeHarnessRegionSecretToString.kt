package app.linkpoint.quest.tools

import app.linkpoint.quest.login.LoginRegionFacts
import app.linkpoint.quest.session.RegionConnectResult
import app.linkpoint.quest.session.RegionFacts
import app.linkpoint.quest.session.RegionInfo
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 547 (M6 step 493)
 * lives in its own file, like sections
 * 332-546. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-492 redacted the login and
 * crossing types; RegionFacts — the facts
 * the live circuit actually holds — was
 * still a data class whose generated
 * toString printed the circuit code, seed
 * capability and session id its own doc
 * says are never logged, and the private
 * QueuedReenter printed its circuit code.
 * Both now stand their secrets redacted.
 * No check claims a connect ran.
 * Docs: docs/M6-REGION-SECRET-TOSTRING.md.
 */
internal fun regionSecretToStringChecks(seed: File) {
    // --- 547. M6, region secret
    // toString, step 493
    // (docs/M6-REGION-SECRET-TOSTRING.md).
    val session = UUID.fromString(
        "11111111-1111-1111-1111-111111111111",
    )
    val agent = UUID.fromString(
        "22222222-2222-2222-2222-222222222222",
    )
    val facts = RegionFacts(
        "127.0.0.1", 9000, 424243,
        "https://sim.example/seed-493",
        session, agent,
    )
    check("region word hides the seed capability") {
        !facts.toString().contains("seed-493")
    }
    check("region word hides the circuit code") {
        !facts.toString().contains("424243")
    }
    check("region word hides the session id") {
        !facts.toString().contains("11111111")
    }
    check("region word stands all three secrets redacted") {
        facts.toString().contains("circuitCode=<redacted>") &&
            facts.toString().contains("seedCapability=<redacted>") &&
            facts.toString().contains("sessionId=<redacted>")
    }
    check("region word keeps host, port and agent id") {
        facts.toString().contains("simIp=127.0.0.1") &&
            facts.toString().contains("simPort=9000") &&
            facts.toString().contains("agentId=$agent")
    }
    check("region secrets still reach their fields") {
        facts.circuitCode == 424243 &&
            facts.seedCapability.endsWith("seed-493") &&
            facts.sessionId == session &&
            facts.agentId == agent
    }
    check("fromLogin facts carry the secrets, word hides them") {
        val built = RegionFacts.fromLogin(
            LoginRegionFacts(
                "127.0.0.1", 9000, 424243,
                "https://sim.example/seed-493",
                session.toString(),
            ),
            agent.toString(),
        )
        built != null &&
            built.seedCapability.endsWith("seed-493") &&
            built.circuitCode == 424243 &&
            built.sessionId == session &&
            !built.toString().contains("seed-493") &&
            !built.toString().contains("424243") &&
            !built.toString().contains("11111111")
    }
    check("connect result word carries no secret") {
        val result = RegionConnectResult.Connected(
            RegionInfo(
                "Test Region", 0, 20f, 123456789L,
                floatArrayOf(128f, 128f, 30f),
                floatArrayOf(0f, 1f, 0f),
            ),
        )
        !result.toString().contains("Test Region") &&
            !result.toString().contains("seed-493") &&
            !result.toString().contains("424243")
    }
    check("both new words are overridden in source") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/session/RegionConnect.kt",
        ).readText()
        // CrossedRegionFacts (492) + RegionFacts
        // + QueuedReenter (493) + RegionInfo (531)
        // + the two Failed words (534).
        src.split("override fun toString()").size == 7 &&
            src.contains("RegionFacts(simIp=") &&
            src.contains("QueuedReenter(facts=")
    }
    check("circuit code stands redacted in both new words") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/session/RegionConnect.kt",
        ).readText()
        src.split("circuitCode=<redacted>").size == 3
    }
}
