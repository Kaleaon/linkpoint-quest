package app.linkpoint.quest.tools

import app.linkpoint.quest.sensors.InputDeviceSensorManagerState
import app.linkpoint.quest.sensors.inputDeviceSensorManagerIsNoted
import app.linkpoint.quest.sensors.inputDeviceSensorManagerLoopLine
import app.linkpoint.quest.sensors.inputDeviceSensorManagerState
import app.linkpoint.quest.sensors.inputDeviceSensorManagerStatusWord
import java.io.File

/**
 * ProbeHarness section 1077 (M6 step 1023)
 * lives in its own file, like sections
 * 332-1076. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1022 named
 * InputDevice.getSensorManager
 * next; it (since API 31,
 * above minSdk 29, guarded)
 * was still unread, no
 * SensorManager hits at
 * all; a refused read, a
 * null device/manager, an
 * empty enumeration, or a
 * below-API-31 device is
 * unknown, never absent; no
 * state speaks in-world;
 * no sensor ever
 * registered, the manager
 * never stored or shown.
 * Fix: read at create,
 * re-read on resume (no
 * listener), flat status
 * always names it, nothing
 * gated, no permission
 * needed. Shell-owned, no
 * SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-SENSOR-MANAGER-STATE.md.
 */
internal fun inputDeviceSensorManagerStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/sensors/InputDeviceSensorManagerState.kt",
    )

    // --- 1077. M6, input device sensor
    // manager state, step 1023
    // (docs/M6-INPUT-DEVICE-SENSOR-MANAGER-STATE.md).
    check("input device sensor manager: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-SENSOR-MANAGER-STATE.md",
        ).exists()
    }
    check("input device sensor manager: reported") {
        inputDeviceSensorManagerState(true) ==
            InputDeviceSensorManagerState.REPORTED
    }
    check("input device sensor manager: named answers") {
        inputDeviceSensorManagerState(false) ==
            InputDeviceSensorManagerState.UNKNOWN &&
            inputDeviceSensorManagerState(null) ==
            InputDeviceSensorManagerState.UNKNOWN
    }
    check("input device sensor manager: unread unknown") {
        inputDeviceSensorManagerState(null) !=
            InputDeviceSensorManagerState.REPORTED
    }
    check("input device sensor manager: noted set") {
        InputDeviceSensorManagerState.entries.filter {
            inputDeviceSensorManagerIsNoted(it)
        } == emptyList<InputDeviceSensorManagerState>()
    }
    check("input device sensor manager: flat word") {
        inputDeviceSensorManagerStatusWord(
            InputDeviceSensorManagerState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceSensorManagerStatusWord(
                InputDeviceSensorManagerState.REPORTED,
            ) == "reported"
    }
    check("input device sensor manager: loop line") {
        InputDeviceSensorManagerState.entries.all {
            inputDeviceSensorManagerLoopLine(it) == ""
        }
    }
    check("input device sensor manager: initial read") {
        activity.contains(
            "InputDeviceSensorManagerState =\n" +
                "        InputDeviceSensorManagerState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceVibratorRead()\n" +
                    "        // M6 step 1023",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceSensorManagerRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device sensor manager: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceSensorManagerRead()",
        ) &&
            !activity.contains(
                "inputDeviceSensorManagerListener",
            )
    }
    check("input device sensor manager: status lines") {
        activity.contains(
            "\"Input device sensor manager: \" +",
        ) &&
            activity.contains(
                "inputDeviceSensorManagerStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceSensorManagerLoopLine(",
            )
    }
    check("input device sensor manager: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "device?.sensorManager != null",
            )
    }
    check("input device sensor manager: own words") {
        InputDeviceSensorManagerState.entries
            .map { inputDeviceSensorManagerStatusWord(it) }
            .distinct().size ==
            InputDeviceSensorManagerState.entries.size
    }
    inputDeviceBatteryStateChecks(seed)
}
