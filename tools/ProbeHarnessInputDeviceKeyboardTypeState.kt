package app.linkpoint.quest.tools

import app.linkpoint.quest.input.InputDeviceKeyboardTypeState
import app.linkpoint.quest.input.inputDeviceKeyboardTypeIsNoted
import app.linkpoint.quest.input.inputDeviceKeyboardTypeLoopLine
import app.linkpoint.quest.input.inputDeviceKeyboardTypeState
import app.linkpoint.quest.input.inputDeviceKeyboardTypeStatusWord
import java.io.File

/**
 * ProbeHarness section 1084 (M6 step 1030)
 * lives in its own file, like sections
 * 332-1083. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1029 named
 * InputDevice.getKeyboardType
 * next; it (no since entry
 * in api-versions.xml, class
 * since API 9, below
 * minSdk 29, no guard
 * needed) was still unread,
 * no getKeyboardType hits;
 * zero is a legitimate
 * reported value
 * (KEYBOARD_TYPE_NONE), so
 * reported means a known
 * constant (0/1/2), never
 * non-zero; a refused read,
 * a null device, an
 * unrecognised value, or
 * an empty enumeration is
 * unknown, never absent; no
 * state speaks in-world;
 * the keyboard type value
 * itself never stored or
 * shown.
 * Fix: read at create,
 * re-read on resume (no
 * listener), flat status
 * always names it, nothing
 * gated, no permission
 * needed. Shell-owned, no
 * SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-KEYBOARD-TYPE-STATE.md.
 */
internal fun inputDeviceKeyboardTypeStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/input/InputDeviceKeyboardTypeState.kt",
    )

    // --- 1084. M6, input device keyboard type
    // state, step 1030
    // (docs/M6-INPUT-DEVICE-KEYBOARD-TYPE-STATE.md).
    check("input device keyboard type state: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-KEYBOARD-TYPE-STATE.md",
        ).exists()
    }
    check("input device keyboard type state: reported") {
        inputDeviceKeyboardTypeState(true) ==
            InputDeviceKeyboardTypeState.REPORTED
    }
    check("input device keyboard type state: named answers") {
        inputDeviceKeyboardTypeState(false) ==
            InputDeviceKeyboardTypeState.UNKNOWN &&
            inputDeviceKeyboardTypeState(null) ==
            InputDeviceKeyboardTypeState.UNKNOWN
    }
    check("input device keyboard type state: unread unknown") {
        inputDeviceKeyboardTypeState(null) !=
            InputDeviceKeyboardTypeState.REPORTED
    }
    check("input device keyboard type state: noted set") {
        InputDeviceKeyboardTypeState.entries.filter {
            inputDeviceKeyboardTypeIsNoted(it)
        } == emptyList<InputDeviceKeyboardTypeState>()
    }
    check("input device keyboard type state: flat word") {
        inputDeviceKeyboardTypeStatusWord(
            InputDeviceKeyboardTypeState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceKeyboardTypeStatusWord(
                InputDeviceKeyboardTypeState.REPORTED,
            ) == "reported"
    }
    check("input device keyboard type state: loop line") {
        InputDeviceKeyboardTypeState.entries.all {
            inputDeviceKeyboardTypeLoopLine(it) == ""
        }
    }
    check("input device keyboard type state: initial read") {
        activity.contains(
            "InputDeviceKeyboardTypeState =\n" +
                "        InputDeviceKeyboardTypeState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceVendorIdRead()\n" +
                    "        // M6 step 1030",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceKeyboardTypeRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device keyboard type state: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceKeyboardTypeRead()",
        ) &&
            !activity.contains(
                "inputDeviceKeyboardTypeListener",
            )
    }
    check("input device keyboard type state: status lines") {
        activity.contains(
            "\"Input device keyboard type: \" +",
        ) &&
            activity.contains(
                "inputDeviceKeyboardTypeStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceKeyboardTypeLoopLine(",
            )
    }
    check("input device keyboard type state: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "device?.keyboardType?.let { it in 0..2 }",
            )
    }
    check("input device keyboard type state: own words") {
        InputDeviceKeyboardTypeState.entries
            .map { inputDeviceKeyboardTypeStatusWord(it) }
            .distinct().size ==
            InputDeviceKeyboardTypeState.entries.size
    }
    inputDeviceMotionRangesStateChecks(seed)
}
