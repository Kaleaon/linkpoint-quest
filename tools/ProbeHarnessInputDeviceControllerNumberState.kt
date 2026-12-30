package app.linkpoint.quest.tools

import app.linkpoint.quest.input.InputDeviceControllerNumberState
import app.linkpoint.quest.input.inputDeviceControllerNumberIsNoted
import app.linkpoint.quest.input.inputDeviceControllerNumberLoopLine
import app.linkpoint.quest.input.inputDeviceControllerNumberState
import app.linkpoint.quest.input.inputDeviceControllerNumberStatusWord
import java.io.File

/**
 * ProbeHarness section 1086 (M6 step 1032) lives in its own file,
 * like sections 332-1085. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1031 named InputDevice.getControllerNumber next; it
 * (since API 19, below minSdk 29, no guard needed) was still
 * unread, no getControllerNumber hits; zero is a legitimate
 * reported value (the platform assigns 0 to a device that is not a
 * gamepad or joystick, a unique positive number to each that is),
 * so reported means a recognised number, zero included; a refused
 * read, a null device, a negative number, or an empty enumeration
 * is unknown, never absent; no state speaks in-world; the number
 * itself never stored or shown.
 * Fix: read at create, re-read on resume (no listener), flat status
 * always names it, nothing gated, no permission needed.
 * Shell-owned, no SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-CONTROLLER-NUMBER-STATE.md.
 */
internal fun inputDeviceControllerNumberStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/input/InputDeviceControllerNumberState.kt",
    )

    // --- 1086. M6, input device controller number state, step 1032
    // (docs/M6-INPUT-DEVICE-CONTROLLER-NUMBER-STATE.md).
    check("input device controller number state: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-CONTROLLER-NUMBER-STATE.md",
        ).exists()
    }
    check("input device controller number state: reported") {
        inputDeviceControllerNumberState(true) ==
            InputDeviceControllerNumberState.REPORTED
    }
    check("input device controller number state: named answers") {
        inputDeviceControllerNumberState(false) ==
            InputDeviceControllerNumberState.UNKNOWN &&
            inputDeviceControllerNumberState(null) ==
            InputDeviceControllerNumberState.UNKNOWN
    }
    check("input device controller number state: unread unknown") {
        inputDeviceControllerNumberState(null) !=
            InputDeviceControllerNumberState.REPORTED
    }
    check("input device controller number state: noted set") {
        InputDeviceControllerNumberState.entries.filter {
            inputDeviceControllerNumberIsNoted(it)
        } == emptyList<InputDeviceControllerNumberState>()
    }
    check("input device controller number state: flat word") {
        inputDeviceControllerNumberStatusWord(
            InputDeviceControllerNumberState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceControllerNumberStatusWord(
                InputDeviceControllerNumberState.REPORTED,
            ) == "reported"
    }
    check("input device controller number state: loop line") {
        InputDeviceControllerNumberState.entries.all {
            inputDeviceControllerNumberLoopLine(it) == ""
        }
    }
    check("input device controller number state: initial read") {
        activity.contains(
            "InputDeviceControllerNumberState =\n" +
                "        InputDeviceControllerNumberState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceMotionRangesRead()\n" +
                    "        // M6 step 1032",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceControllerNumberRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device controller number state: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceControllerNumberRead()",
        ) &&
            !activity.contains(
                "inputDeviceControllerNumberListener",
            )
    }
    check("input device controller number state: status lines") {
        activity.contains(
            "\"Input device controller number: \" +",
        ) &&
            activity.contains(
                "inputDeviceControllerNumberStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceControllerNumberLoopLine(",
            )
    }
    check("input device controller number state: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "device?.controllerNumber?.let { it >= 0 }",
            )
    }
    check("input device controller number state: own words") {
        InputDeviceControllerNumberState.entries
            .map { inputDeviceControllerNumberStatusWord(it) }
            .distinct().size ==
            InputDeviceControllerNumberState.entries.size
    }
    inputDeviceMicrophoneStateChecks(seed)
}
