package app.linkpoint.quest.tools

import app.linkpoint.core.login.Grid
import app.linkpoint.core.login.LoginRequest
import app.linkpoint.core.login.LoginResult
import java.io.File

/**
 * ProbeHarness section 545 (M6 step 491)
 * lives in its own file, like sections
 * 332-544. UNVERIFIED-ON-DEVICE.
 *
 * Step 490 redacted the shell login types;
 * the vendored trunk types they bind to
 * were still data classes whose generated
 * toString printed the password, MFA token
 * and hash, device id, session ids,
 * circuit code, seed capability and the
 * whole raw response map verbatim. Each
 * now stands its secrets redacted. No
 * check claims a login ran.
 * Docs: docs/M6-CORE-LOGIN-SECRET-TOSTRING.md.
 */
internal fun coreLoginSecretToStringChecks(seed: File) {
    // --- 545. M6, core login secret
    // toString, step 491
    // (docs/M6-CORE-LOGIN-SECRET-TOSTRING.md).
    val request = LoginRequest(
        Grid.AGNI, "Test Resident", "s3cret-pw-491",
        mfaToken = "mfa-491", mfaHash = "mfahash-491",
        deviceId = "device-491",
    )
    check("core request word hides the password") {
        !request.toString().contains("s3cret-pw-491")
    }
    check("core request word hides the MFA token and hash") {
        !request.toString().contains("mfa-491") &&
            !request.toString().contains("mfahash-491")
    }
    check("core request word hides the device id") {
        !request.toString().contains("device-491")
    }
    check("core request word stands its secrets redacted") {
        request.toString().contains("password=<redacted>") &&
            request.toString().contains("mfaToken=<redacted>") &&
            request.toString().contains("deviceId=<redacted>")
    }
    check("core request word keeps grid and name") {
        request.toString().contains("grid=agni") &&
            request.toString().contains("username=Test Resident")
    }
    val result = LoginResult(
        "agent-491", "session-491", "secure-491", 987654,
        "127.0.0.1", 9000, "https://sim.example/seed-491",
        "Test", "Resident", 1000, 1000, "welcome",
        emptyList(), "root-491",
        mfaHash = "mfahash-491",
        raw = mapOf("seed_capability" to "https://sim.example/seed-491"),
    )
    check("core result word hides the seed capability") {
        !result.toString().contains("seed-491")
    }
    check("core result word hides both session ids") {
        !result.toString().contains("session-491") &&
            !result.toString().contains("secure-491")
    }
    check("core result word hides the circuit code") {
        !result.toString().contains("987654")
    }
    check("core result word hides the MFA hash and raw map") {
        !result.toString().contains("mfahash-491") &&
            result.toString().contains("raw=<redacted>")
    }
    check("core result word keeps name, host and port") {
        result.toString().contains("firstName=Test") &&
            result.toString().contains("simIp=127.0.0.1") &&
            result.toString().contains("simPort=9000")
    }
    check("core secrets still reach their fields") {
        request.password == "s3cret-pw-491" &&
            request.deviceId == "device-491" &&
            result.seedCapability.endsWith("seed-491") &&
            result.sessionId == "session-491" &&
            result.circuitCode == 987654
    }
    check("both core words are overridden in source") {
        val source = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/core/login/" +
                "Login.kt",
        ).readText()
        source.split("override fun toString()").size == 3
    }
    check("core result word counts, never lists, its buddies") {
        result.toString().contains("buddies=0") &&
            result.toString().contains("inventorySkeleton=0 folders")
    }
}
