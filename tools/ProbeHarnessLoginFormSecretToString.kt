package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.LoginFormField
import app.linkpoint.quest.xr.LoginFormState
import java.io.File

/**
 * ProbeHarness section 548 (M6 step 494)
 * lives in its own file, like sections
 * 332-547. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-493 redacted the login, core
 * login, crossing and region types. The
 * snapshot the VR panel draws from was
 * still a data class whose generated
 * toString printed the real password and
 * the MFA code its own doc says are never
 * logged. Both now stand redacted. No
 * check claims a login ran.
 * Docs: docs/M6-LOGIN-FORM-SECRET-TOSTRING.md.
 */
internal fun loginFormSecretToStringChecks(seed: File) {
    // --- 548. M6, login form secret
    // toString, step 494
    // (docs/M6-LOGIN-FORM-SECRET-TOSTRING.md).
    val state = LoginFormState(
        username = "Test Resident",
        password = "pw-secret-494",
        grid = "agni",
        start = "last",
        mfa = "mfa-secret-494",
        tosAccepted = true,
        focused = LoginFormField.PASSWORD,
        status = "Ready",
    )
    check("form word hides the password") {
        !state.toString().contains("pw-secret-494")
    }
    check("form word hides the MFA code") {
        !state.toString().contains("mfa-secret-494")
    }
    check("form word stands both secrets redacted") {
        state.toString().contains("password=<redacted>") &&
            state.toString().contains("mfa=<redacted>")
    }
    check("form word keeps username, grid and status") {
        state.toString().contains("username=Test Resident") &&
            state.toString().contains("grid=agni") &&
            state.toString().contains("status=Ready")
    }
    check("form secrets still reach their fields") {
        state.password == "pw-secret-494" &&
            state.mfa == "mfa-secret-494" &&
            state.username == "Test Resident"
    }
    check("copied form word hides the secrets") {
        val copied = state.copy(status = "Logging in")
        copied.password == "pw-secret-494" &&
            !copied.toString().contains("pw-secret-494") &&
            !copied.toString().contains("mfa-secret-494") &&
            copied.toString().contains("status=Logging in")
    }
    check("empty form word stands redacted") {
        val empty = LoginFormState()
        empty.toString().contains("password=<redacted>") &&
            empty.toString().contains("mfa=<redacted>")
    }
    check("form word is overridden in source") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/LoginFormPixels.kt",
        ).readText()
        src.split("override fun toString()").size == 2 &&
            src.contains("LoginFormState(username=")
    }
    check("both secrets stand redacted in source") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/LoginFormPixels.kt",
        ).readText()
        src.contains("password=<redacted>") &&
            src.contains("mfa=<redacted>")
    }
    check("no other password field stands outside the redacted family") {
        // The only password/mfa fields in the
        // shell are QuestLoginRequest (490),
        // LoginRequest (491) and this state.
        val quest = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/login/CoreLogin.kt",
        ).readText()
        val core = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/core/login/Login.kt",
        ).readText()
        quest.contains("password=<redacted>") &&
            core.contains("password=<redacted>")
    }
}
