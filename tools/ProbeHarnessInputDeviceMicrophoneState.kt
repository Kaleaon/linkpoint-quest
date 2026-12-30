package app.linkpoint.quest.tools

import app.linkpoint.quest.input.InputDeviceMicrophoneState
import app.linkpoint.quest.input.inputDeviceMicrophoneIsNoted
import app.linkpoint.quest.input.inputDeviceMicrophoneLoopLine
import app.linkpoint.quest.input.inputDeviceMicrophoneState
import app.linkpoint.quest.input.inputDeviceMicrophoneStatusWord
import java.io.File

/**
 * ProbeHarness section 1087 (M6 step 1033) lives in its own file,
 * like sections 332-1086. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1032 named InputDevice.hasMicrophone next; it
 * (since API 23, below minSdk 29, no guard needed) was still
 * unread, no hasMicrophone hits; the platform answer is boolean,
 * so both true (has a microphone) and false (does not) are
 * legitimate reported answers — reported means the call answered
 * at all; a refused read, a null device, or an empty enumeration
 * is unknown, never absent; no state speaks in-world; the
 * microphone presence value itself never stored or shown.
 * Fix: read at create, re-read on resume (no listener), flat status
 * always names it, nothing gated, no permission needed.
 * Shell-owned, no SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-MICROPHONE-STATE.md.
 */
internal fun inputDeviceMicrophoneStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/input/InputDeviceMicrophoneState.kt",
    )

    // --- 1087. M6, input device microphone state, step 1033
    // (docs/M6-INPUT-DEVICE-MICROPHONE-STATE.md).
    check("input device microphone state: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-MICROPHONE-STATE.md",
        ).exists()
    }
    check("input device microphone state: reported") {
        inputDeviceMicrophoneState(true) ==
            InputDeviceMicrophoneState.REPORTED
    }
    check("input device microphone state: named answers") {
        inputDeviceMicrophoneState(false) ==
            InputDeviceMicrophoneState.UNKNOWN &&
            inputDeviceMicrophoneState(null) ==
            InputDeviceMicrophoneState.UNKNOWN
    }
    check("input device microphone state: unread unknown") {
        inputDeviceMicrophoneState(null) !=
            InputDeviceMicrophoneState.REPORTED
    }
    check("input device microphone state: noted set") {
        InputDeviceMicrophoneState.entries.filter {
            inputDeviceMicrophoneIsNoted(it)
        } == emptyList<InputDeviceMicrophoneState>()
    }
    check("input device microphone state: flat word") {
        inputDeviceMicrophoneStatusWord(
            InputDeviceMicrophoneState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceMicrophoneStatusWord(
                InputDeviceMicrophoneState.REPORTED,
            ) == "reported"
    }
    check("input device microphone state: loop line") {
        InputDeviceMicrophoneState.entries.all {
            inputDeviceMicrophoneLoopLine(it) == ""
        }
    }
    check("input device microphone state: initial read") {
        activity.contains(
            "InputDeviceMicrophoneState =\n" +
                "        InputDeviceMicrophoneState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceControllerNumberRead()\n" +
                    "        // M6 step 1033",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceMicrophoneRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device microphone state: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceMicrophoneRead()",
        ) &&
            !activity.contains(
                "inputDeviceMicrophoneListener",
            )
    }
    check("input device microphone state: status lines") {
        activity.contains(
            "\"Input device microphone: \" +",
        ) &&
            activity.contains(
                "inputDeviceMicrophoneStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceMicrophoneLoopLine(",
            )
    }
    check("input device microphone state: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "device?.hasMicrophone()?.let { true }",
            )
    }
    check("input device microphone state: own words") {
        InputDeviceMicrophoneState.entries
            .map { inputDeviceMicrophoneStatusWord(it) }
            .distinct().size ==
            InputDeviceMicrophoneState.entries.size
    }
    inputDeviceEnabledStateChecks(seed)
}
