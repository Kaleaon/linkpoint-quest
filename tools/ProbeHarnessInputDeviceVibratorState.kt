package app.linkpoint.quest.tools

import app.linkpoint.quest.haptics.InputDeviceVibratorState
import app.linkpoint.quest.haptics.inputDeviceVibratorIsNoted
import app.linkpoint.quest.haptics.inputDeviceVibratorLoopLine
import app.linkpoint.quest.haptics.inputDeviceVibratorState
import app.linkpoint.quest.haptics.inputDeviceVibratorStatusWord
import java.io.File

/**
 * ProbeHarness section 1076 (M6 step 1022)
 * lives in its own file, like sections
 * 332-1075. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1021 named
 * InputDevice.getVibrator
 * next; it (since API 16,
 * below minSdk 29, no guard;
 * deprecated API 31) was
 * still unread as an
 * InputDevice getter; a
 * refused read, a null
 * device/vibrator, or an
 * empty enumeration is
 * unknown, never absent; no
 * state speaks in-world;
 * nothing ever vibrated,
 * the vibrator never stored
 * or shown. Fix: read at
 * create, re-read on resume
 * (no listener), flat status
 * always names it, nothing
 * gated, no permission
 * needed. Shell-owned, no
 * SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-VIBRATOR-STATE.md.
 */
internal fun inputDeviceVibratorStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/haptics/InputDeviceVibratorState.kt",
    )

    // --- 1076. M6, input device vibrator
    // state, step 1022
    // (docs/M6-INPUT-DEVICE-VIBRATOR-STATE.md).
    check("input device vibrator: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-VIBRATOR-STATE.md",
        ).exists()
    }
    check("input device vibrator: reported") {
        inputDeviceVibratorState(true) ==
            InputDeviceVibratorState.REPORTED
    }
    check("input device vibrator: named answers") {
        inputDeviceVibratorState(false) ==
            InputDeviceVibratorState.UNKNOWN &&
            inputDeviceVibratorState(null) ==
            InputDeviceVibratorState.UNKNOWN
    }
    check("input device vibrator: unread unknown") {
        inputDeviceVibratorState(null) !=
            InputDeviceVibratorState.REPORTED
    }
    check("input device vibrator: noted set") {
        InputDeviceVibratorState.entries.filter {
            inputDeviceVibratorIsNoted(it)
        } == emptyList<InputDeviceVibratorState>()
    }
    check("input device vibrator: flat word") {
        inputDeviceVibratorStatusWord(
            InputDeviceVibratorState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceVibratorStatusWord(
                InputDeviceVibratorState.REPORTED,
            ) == "reported"
    }
    check("input device vibrator: loop line") {
        InputDeviceVibratorState.entries.all {
            inputDeviceVibratorLoopLine(it) == ""
        }
    }
    check("input device vibrator: initial read") {
        activity.contains(
            "InputDeviceVibratorState =\n" +
                "        InputDeviceVibratorState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceVibratorManagerRead()\n" +
                    "        // M6 step 1022",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceVibratorRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device vibrator: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceVibratorRead()",
        ) &&
            !activity.contains(
                "inputDeviceVibratorListener",
            )
    }
    check("input device vibrator: status lines") {
        activity.contains(
            "\"Input device vibrator: \" +",
        ) &&
            activity.contains(
                "inputDeviceVibratorStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceVibratorLoopLine(",
            )
    }
    check("input device vibrator: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "device?.vibrator != null",
            )
    }
    check("input device vibrator: own words") {
        InputDeviceVibratorState.entries
            .map { inputDeviceVibratorStatusWord(it) }
            .distinct().size ==
            InputDeviceVibratorState.entries.size
    }
    inputDeviceSensorManagerStateChecks(seed)
}
