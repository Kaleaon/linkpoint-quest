package app.linkpoint.quest.tools

import app.linkpoint.quest.haptics.InputDeviceVibratorManagerState
import app.linkpoint.quest.haptics.inputDeviceVibratorManagerIsNoted
import app.linkpoint.quest.haptics.inputDeviceVibratorManagerLoopLine
import app.linkpoint.quest.haptics.inputDeviceVibratorManagerState
import app.linkpoint.quest.haptics.inputDeviceVibratorManagerStatusWord
import java.io.File

/**
 * ProbeHarness section 1075 (M6 step 1021)
 * lives in its own file, like sections
 * 332-1074. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1020 named
 * InputDevice vibrator
 * getters next; it (since
 * API 31, above minSdk 29,
 * guarded read) was still
 * unread; a refused read, a
 * null device/manager, an
 * empty enumeration, or a
 * platform below API 31 is
 * unknown, never absent; no
 * state speaks in-world;
 * nothing ever vibrated,
 * the manager never stored
 * or shown. Fix: read at
 * create, re-read on resume
 * (no listener), flat status
 * always names it, nothing
 * gated, no permission
 * needed. Shell-owned, no
 * SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-VIBRATOR-MANAGER-STATE.md.
 */
internal fun inputDeviceVibratorManagerStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/haptics/InputDeviceVibratorManagerState.kt",
    )

    // --- 1075. M6, input device vibrator manager
    // state, step 1021
    // (docs/M6-INPUT-DEVICE-VIBRATOR-MANAGER-STATE.md).
    check("input device vibrator manager: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-VIBRATOR-MANAGER-STATE.md",
        ).exists()
    }
    check("input device vibrator manager: reported") {
        inputDeviceVibratorManagerState(true) ==
            InputDeviceVibratorManagerState.REPORTED
    }
    check("input device vibrator manager: named answers") {
        inputDeviceVibratorManagerState(false) ==
            InputDeviceVibratorManagerState.UNKNOWN &&
            inputDeviceVibratorManagerState(null) ==
            InputDeviceVibratorManagerState.UNKNOWN
    }
    check("input device vibrator manager: unread unknown") {
        inputDeviceVibratorManagerState(null) !=
            InputDeviceVibratorManagerState.REPORTED
    }
    check("input device vibrator manager: noted set") {
        InputDeviceVibratorManagerState.entries.filter {
            inputDeviceVibratorManagerIsNoted(it)
        } == emptyList<InputDeviceVibratorManagerState>()
    }
    check("input device vibrator manager: flat word") {
        inputDeviceVibratorManagerStatusWord(
            InputDeviceVibratorManagerState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceVibratorManagerStatusWord(
                InputDeviceVibratorManagerState.REPORTED,
            ) == "reported"
    }
    check("input device vibrator manager: loop line") {
        InputDeviceVibratorManagerState.entries.all {
            inputDeviceVibratorManagerLoopLine(it) == ""
        }
    }
    check("input device vibrator manager: initial read") {
        activity.contains(
            "InputDeviceVibratorManagerState =\n" +
                "        InputDeviceVibratorManagerState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyVibratorByIdRead()\n" +
                    "        // M6 step 1021",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceVibratorManagerRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device vibrator manager: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceVibratorManagerRead()",
        ) &&
            !activity.contains(
                "inputDeviceVibratorManagerListener",
            )
    }
    check("input device vibrator manager: status lines") {
        activity.contains(
            "\"Input device vibrator manager: \" +",
        ) &&
            activity.contains(
                "inputDeviceVibratorManagerStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceVibratorManagerLoopLine(",
            )
    }
    check("input device vibrator manager: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "device?.vibratorManager",
            ) &&
            activity.contains(
                "SDK_INT >= 31",
            )
    }
    check("input device vibrator manager: own words") {
        InputDeviceVibratorManagerState.entries
            .map { inputDeviceVibratorManagerStatusWord(it) }
            .distinct().size ==
            InputDeviceVibratorManagerState.entries.size
    }
    inputDeviceVibratorStateChecks(seed)
}
