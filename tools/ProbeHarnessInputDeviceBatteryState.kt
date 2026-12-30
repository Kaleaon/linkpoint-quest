package app.linkpoint.quest.tools

import app.linkpoint.quest.power.InputDeviceBatteryState
import app.linkpoint.quest.power.inputDeviceBatteryIsNoted
import app.linkpoint.quest.power.inputDeviceBatteryLoopLine
import app.linkpoint.quest.power.inputDeviceBatteryState
import app.linkpoint.quest.power.inputDeviceBatteryStatusWord
import java.io.File

/**
 * ProbeHarness section 1078 (M6 step 1024)
 * lives in its own file, like sections
 * 332-1077. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1023 named
 * InputDevice.getBatteryState
 * next; it (since API 31,
 * above minSdk 29, guarded)
 * was still unread, no
 * BatteryState hits at
 * all; a refused read, a
 * null device/battery state, an
 * empty enumeration, or a
 * below-API-31 device is
 * unknown, never absent; no
 * state speaks in-world;
 * no battery level ever
 * read out, the manager
 * never stored or shown.
 * Fix: read at create,
 * re-read on resume (no
 * listener), flat status
 * always names it, nothing
 * gated, no permission
 * needed. Shell-owned, no
 * SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-BATTERY-STATE.md.
 */
internal fun inputDeviceBatteryStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/power/InputDeviceBatteryState.kt",
    )

    // --- 1078. M6, input device battery
    // state, step 1024
    // (docs/M6-INPUT-DEVICE-BATTERY-STATE.md).
    check("input device battery state: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-BATTERY-STATE.md",
        ).exists()
    }
    check("input device battery state: reported") {
        inputDeviceBatteryState(true) ==
            InputDeviceBatteryState.REPORTED
    }
    check("input device battery state: named answers") {
        inputDeviceBatteryState(false) ==
            InputDeviceBatteryState.UNKNOWN &&
            inputDeviceBatteryState(null) ==
            InputDeviceBatteryState.UNKNOWN
    }
    check("input device battery state: unread unknown") {
        inputDeviceBatteryState(null) !=
            InputDeviceBatteryState.REPORTED
    }
    check("input device battery state: noted set") {
        InputDeviceBatteryState.entries.filter {
            inputDeviceBatteryIsNoted(it)
        } == emptyList<InputDeviceBatteryState>()
    }
    check("input device battery state: flat word") {
        inputDeviceBatteryStatusWord(
            InputDeviceBatteryState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceBatteryStatusWord(
                InputDeviceBatteryState.REPORTED,
            ) == "reported"
    }
    check("input device battery state: loop line") {
        InputDeviceBatteryState.entries.all {
            inputDeviceBatteryLoopLine(it) == ""
        }
    }
    check("input device battery state: initial read") {
        activity.contains(
            "InputDeviceBatteryState =\n" +
                "        InputDeviceBatteryState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceSensorManagerRead()\n" +
                    "        // M6 step 1024",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceBatteryRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device battery state: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceBatteryRead()",
        ) &&
            !activity.contains(
                "inputDeviceBatteryListener",
            )
    }
    check("input device battery state: status lines") {
        activity.contains(
            "\"Input device battery state: \" +",
        ) &&
            activity.contains(
                "inputDeviceBatteryStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceBatteryLoopLine(",
            )
    }
    check("input device battery state: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "device?.batteryState != null",
            )
    }
    check("input device battery state: own words") {
        InputDeviceBatteryState.entries
            .map { inputDeviceBatteryStatusWord(it) }
            .distinct().size ==
            InputDeviceBatteryState.entries.size
    }
    inputDeviceDescriptorStateChecks(seed)
}
