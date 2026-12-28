package app.linkpoint.quest.tools

import app.linkpoint.quest.power.KeyguardState
import app.linkpoint.quest.power.keyguardIsWarning
import app.linkpoint.quest.power.keyguardLoopLine
import app.linkpoint.quest.power.keyguardState
import app.linkpoint.quest.power.keyguardStatusWord
import java.io.File

/**
 * ProbeHarness section 989 (M6 step 935)
 * lives in its own file, like sections
 * 332-988. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-934 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket
 * and interactive screen; whether
 * the keyguard is locked was still
 * unclaimed — nothing read
 * isKeyguardLocked or listened for
 * ACTION_USER_PRESENT, so waking
 * behind a lock left the session
 * with input going nowhere and no
 * word for the cause, distinct
 * from screen on/off (a locked
 * headset reads screen on and lock
 * locked at once). Fix:
 * isKeyguardLocked read at create,
 * re-read on USER_PRESENT /
 * SCREEN_OFF broadcasts and on
 * resume, flat status always names
 * it, in-world line speaks only
 * while locked, unknown never
 * alarms and is not unlocked,
 * nothing gated and no dismiss /
 * show-over-lock ask. Shell-owned,
 * no SEAM, no wire, no permission.
 * Docs: docs/M6-KEYGUARD-STATE.md.
 */
internal fun keyguardStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val manifest = read(
        "app/src/main/AndroidManifest.xml",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/power/KeyguardState.kt",
    )

    // --- 989. M6, keyguard state,
    // step 935
    // (docs/M6-KEYGUARD-STATE.md).
    check("keyguard state: doc exists") {
        File(
            seed,
            "docs/M6-KEYGUARD-STATE.md",
        ).exists()
    }
    check("keyguard state: reads classify") {
        keyguardState(true) ==
            KeyguardState.LOCKED &&
            keyguardState(false) ==
            KeyguardState.UNLOCKED
    }
    check("keyguard state: unread is unknown, not unlocked") {
        keyguardState(null) ==
            KeyguardState.UNKNOWN &&
            keyguardState(null) !=
            KeyguardState.UNLOCKED
    }
    check("keyguard state: warning only locked") {
        !keyguardIsWarning(
            KeyguardState.UNKNOWN,
        ) &&
            !keyguardIsWarning(
                KeyguardState.UNLOCKED,
            ) &&
            keyguardIsWarning(
                KeyguardState.LOCKED,
            )
    }
    check("keyguard state: flat word names state") {
        keyguardStatusWord(
            KeyguardState.UNKNOWN,
        ) == "unknown" &&
            keyguardStatusWord(
                KeyguardState.UNLOCKED,
            ) == "unlocked" &&
            keyguardStatusWord(
                KeyguardState.LOCKED,
            ) == "locked"
    }
    check("keyguard state: loop line speaks only locked") {
        keyguardLoopLine(
            KeyguardState.UNKNOWN,
        ) == "" &&
            keyguardLoopLine(
                KeyguardState.UNLOCKED,
            ) == "" &&
            keyguardLoopLine(
                KeyguardState.LOCKED,
            ) == " — DEVICE LOCKED"
    }
    check("keyguard state: initial read at create") {
        // UNKNOWN until a read lands;
        // the register stands after
        // the interactive register,
        // before first render.
        activity.contains(
            "private var keyguardStateValue: " +
                "KeyguardState =\n" +
                "        KeyguardState.UNKNOWN",
        ) &&
            activity.contains("isKeyguardLocked") &&
            activity.substringAfter(
                "registerInteractiveReceiver()\n" +
                    "        // M6 step 935",
            ).let { tail ->
                tail.indexOf(
                    "registerKeyguardReceiver()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("keyguard state: broadcasts and resume re-read") {
        activity.contains(
            "Intent.ACTION_USER_PRESENT",
        ) &&
            activity.contains(
                "unregisterKeyguardReceiver()",
            ) &&
            activity.substringAfter(
                "override fun onResume()",
            ).contains("applyKeyguardRead()")
    }
    check("keyguard state: status lines carry it") {
        activity.contains("\"Lock: \" +") &&
            activity.contains(
                "keyguardStatusWord(",
            ) &&
            activity.contains(
                "keyguardLoopLine(",
            )
    }
    check("keyguard state: no permission, nothing gated") {
        !manifest.contains("DISABLE_KEYGUARD") &&
            !model.contains("import android") &&
            !activity.contains(
                "requestDismissKeyguard",
            ) &&
            !activity.contains(
                "setShowWhenLocked",
            ) &&
            !activity.contains(
                "FLAG_DISMISS_KEYGUARD",
            )
    }
    check("keyguard state: locked is not screen off") {
        // A locked keyguard warns on
        // its own word even though the
        // display may be on.
        keyguardState(true) !=
            KeyguardState.UNLOCKED &&
            keyguardLoopLine(
                keyguardState(true),
            ) != ""
    }
    doNotDisturbStateChecks(seed)
}
