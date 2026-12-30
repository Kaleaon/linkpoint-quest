package app.linkpoint.quest.tools

import app.linkpoint.quest.input.InputDeviceEnabledState
import app.linkpoint.quest.input.inputDeviceEnabledIsNoted
import app.linkpoint.quest.input.inputDeviceEnabledLoopLine
import app.linkpoint.quest.input.inputDeviceEnabledState
import app.linkpoint.quest.input.inputDeviceEnabledStatusWord
import java.io.File

/**
 * ProbeHarness section 1088 (M6 step 1034) lives in its own file,
 * like sections 332-1087. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1033 named InputDevice.isEnabled next; it
 * (since API 27, below minSdk 29, no guard needed) was still
 * unread, no InputDevice isEnabled hits; the platform answer is
 * boolean, so both true (enabled) and false (disabled) are
 * legitimate reported answers — reported means the call answered
 * at all; a refused read, a null device, or an empty enumeration
 * is unknown, never absent; no state speaks in-world; the
 * enabled value itself never stored or shown.
 * Fix: read at create, re-read on resume (no listener), flat status
 * always names it, nothing gated, no permission needed.
 * Shell-owned, no SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-ENABLED-STATE.md.
 */
internal fun inputDeviceEnabledStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/input/InputDeviceEnabledState.kt",
    )

    // --- 1088. M6, input device enabled state, step 1034
    // (docs/M6-INPUT-DEVICE-ENABLED-STATE.md).
    check("input device enabled state: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-ENABLED-STATE.md",
        ).exists()
    }
    check("input device enabled state: reported") {
        inputDeviceEnabledState(true) ==
            InputDeviceEnabledState.REPORTED
    }
    check("input device enabled state: named answers") {
        inputDeviceEnabledState(false) ==
            InputDeviceEnabledState.UNKNOWN &&
            inputDeviceEnabledState(null) ==
            InputDeviceEnabledState.UNKNOWN
    }
    check("input device enabled state: unread unknown") {
        inputDeviceEnabledState(null) !=
            InputDeviceEnabledState.REPORTED
    }
    check("input device enabled state: noted set") {
        InputDeviceEnabledState.entries.filter {
            inputDeviceEnabledIsNoted(it)
        } == emptyList<InputDeviceEnabledState>()
    }
    check("input device enabled state: flat word") {
        inputDeviceEnabledStatusWord(
            InputDeviceEnabledState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceEnabledStatusWord(
                InputDeviceEnabledState.REPORTED,
            ) == "reported"
    }
    check("input device enabled state: loop line") {
        InputDeviceEnabledState.entries.all {
            inputDeviceEnabledLoopLine(it) == ""
        }
    }
    check("input device enabled state: initial read") {
        activity.contains(
            "InputDeviceEnabledState =\n" +
                "        InputDeviceEnabledState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceMicrophoneRead()\n" +
                    "        // M6 step 1034",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceEnabledRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device enabled state: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceEnabledRead()",
        ) &&
            !activity.contains(
                "inputDeviceEnabledListener",
            )
    }
    check("input device enabled state: status lines") {
        activity.contains(
            "\"Input device enabled: \" +",
        ) &&
            activity.contains(
                "inputDeviceEnabledStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceEnabledLoopLine(",
            )
    }
    check("input device enabled state: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "device?.isEnabled()?.let { true }",
            )
    }
    check("input device enabled state: own words") {
        InputDeviceEnabledState.entries
            .map { inputDeviceEnabledStatusWord(it) }
            .distinct().size ==
            InputDeviceEnabledState.entries.size
    }
    inputDeviceExternalStateChecks(seed)
}
