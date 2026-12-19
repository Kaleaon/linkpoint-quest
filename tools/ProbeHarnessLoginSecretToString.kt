package app.linkpoint.quest.tools

import app.linkpoint.quest.login.CoreLoginResult
import app.linkpoint.quest.login.LoginRegionFacts
import app.linkpoint.quest.login.QuestLoginRequest
import java.io.File

/**
 * ProbeHarness section 544 (M6 step 490)
 * lives in its own file, like sections
 * 332-543. UNVERIFIED-ON-DEVICE.
 *
 * The shell login types are data classes,
 * so their generated toString printed the
 * password, MFA token, seed capability,
 * session id and circuit code verbatim —
 * any log or status word interpolating
 * one leaked them. Each now stands its
 * secrets redacted. No check claims a
 * login ran.
 * Docs: docs/M6-LOGIN-SECRET-TOSTRING.md.
 */
internal fun loginSecretToStringChecks(seed: File) {
    // --- 544. M6, login secret toString,
    // step 490
    // (docs/M6-LOGIN-SECRET-TOSTRING.md).
    val request = QuestLoginRequest(
        "agni", "Test Resident", "s3cret-pw-490",
        "last", true, true, mfaToken = "mfa-490",
    )
    check("request word hides the password") {
        !request.toString().contains("s3cret-pw-490")
    }
    check("request word hides the MFA token") {
        !request.toString().contains("mfa-490")
    }
    check("request word stands both redacted") {
        request.toString().contains("password=<redacted>") &&
            request.toString().contains("mfaToken=<redacted>")
    }
    check("request word keeps grid and name") {
        request.toString().contains("gridKey=agni") &&
            request.toString().contains("username=Test Resident")
    }
    val facts = LoginRegionFacts(
        "127.0.0.1", 9000, 987654,
        "https://sim.example/seed-490",
        "session-490",
    )
    check("region word hides the seed capability") {
        !facts.toString().contains("seed-490")
    }
    check("region word hides the session id") {
        !facts.toString().contains("session-490")
    }
    check("region word hides the circuit code") {
        !facts.toString().contains("987654")
    }
    check("region word keeps host and port") {
        facts.toString().contains("simIp=127.0.0.1") &&
            facts.toString().contains("simPort=9000")
    }
    val loggedIn = CoreLoginResult.LoggedIn(
        "Test Resident", "agent-490", region = facts,
    )
    check("logged-in word hides the seed capability") {
        !loggedIn.toString().contains("seed-490")
    }
    check("logged-in word hides the session id") {
        !loggedIn.toString().contains("session-490")
    }
    check("logged-in word keeps name and agent") {
        loggedIn.toString().contains("avatarName=Test Resident") &&
            loggedIn.toString().contains("agentId=agent-490")
    }
    check("secrets still reach their fields") {
        request.password == "s3cret-pw-490" &&
            facts.seedCapability.endsWith("seed-490") &&
            facts.sessionId == "session-490"
    }
    check("all three words are overridden in source") {
        val source = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/login/" +
                "CoreLogin.kt",
        ).readText()
        source.split("override fun toString()").size == 6
    }
}
