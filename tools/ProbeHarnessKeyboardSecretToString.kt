package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.KeyboardEditResult
import app.linkpoint.quest.xr.LoginFormField
import app.linkpoint.quest.xr.VrKeyboardEdit
import app.linkpoint.quest.xr.VrKeyboardState
import java.io.File

/**
 * ProbeHarness section 552 (M6 step 498)
 * lives in its own file, like sections
 * 332-551. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-497 redacted the login,
 * capture and face types, but the VR
 * keyboard types still exposed what the
 * wearer types: VrKeyboardState's own
 * doc says the state is never logged,
 * yet its generated word printed the
 * value (the password, MFA code or a
 * media page's password), the edit
 * result printed the whole edited text,
 * and a Char edit printed the typed
 * character. All three now stand
 * redacted. No check claims a key was
 * pressed on a headset.
 * Docs: docs/M6-KEYBOARD-SECRET-TOSTRING.md.
 */
internal fun keyboardSecretToStringChecks(seed: File) {
    // --- 552. M6, keyboard secret
    // toString, step 498
    // (docs/M6-KEYBOARD-SECRET-TOSTRING.md).
    val state = VrKeyboardState(
        field = LoginFormField.PASSWORD,
        value = "hunter2-secret",
        cursor = 7,
        masked = true,
    )
    check("keyboard state word hides the value") {
        val word = state.toString()
        !word.contains("hunter2") && !word.contains("secret")
    }
    check("keyboard state word stands redacted, field stays") {
        state.toString() ==
            "VrKeyboardState(field=PASSWORD, value=<redacted>, " +
            "cursor=7, shift=false, symbols=false, hover=null, " +
            "status=, statusError=false, masked=true)"
    }
    check("keyboard state value still reaches its field") {
        state.value == "hunter2-secret" && state.cursor == 7
    }
    val mfa = VrKeyboardState(
        field = LoginFormField.MFA, value = "482910",
    )
    check("mfa keyboard word hides the code") {
        !mfa.toString().contains("482910") &&
            mfa.toString().contains("value=<redacted>")
    }
    val result = KeyboardEditResult("hunter2-secret", 7)
    check("edit result word hides the text") {
        val word = result.toString()
        !word.contains("hunter2") && !word.contains("secret")
    }
    check("edit result word stands redacted, cursor stays") {
        result.toString() ==
            "KeyboardEditResult(text=<redacted>, cursor=7)"
    }
    check("edit result text still reaches its field") {
        result.text == "hunter2-secret" && result.cursor == 7
    }
    val edit = VrKeyboardEdit.Char('q')
    check("char edit word hides the character") {
        !edit.toString().contains("q")
    }
    check("char edit word stands redacted") {
        edit.toString() == "Char(ch=<redacted>)"
    }
    check("char edit value still reaches its field") {
        edit.ch == 'q'
    }
    check("empty keyboard word stands redacted") {
        VrKeyboardState(field = LoginFormField.USERNAME)
            .toString().contains("value=<redacted>")
    }
    check("all three words are overridden in source") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/VrKeyboard.kt",
        ).readText()
        src.contains("Char(ch=<redacted>)") &&
            src.contains("KeyboardEditResult(text=<redacted>") &&
            src.contains("value=<redacted>") &&
            src.split("override fun toString").size - 1 == 3
    }
}
