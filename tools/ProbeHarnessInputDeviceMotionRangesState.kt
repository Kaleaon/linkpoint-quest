package app.linkpoint.quest.tools

import app.linkpoint.quest.input.InputDeviceMotionRangesState
import app.linkpoint.quest.input.inputDeviceMotionRangesIsNoted
import app.linkpoint.quest.input.inputDeviceMotionRangesLoopLine
import app.linkpoint.quest.input.inputDeviceMotionRangesState
import app.linkpoint.quest.input.inputDeviceMotionRangesStatusWord
import java.io.File

/**
 * ProbeHarness section 1085 (M6 step 1031) lives in its own file,
 * like sections 332-1084. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1030 named InputDevice.getMotionRanges next; it
 * (since API 12, below minSdk 29, no guard needed) was still
 * unread, no getMotionRanges hits; an empty list is a legitimate
 * reported value (a device with no motion axes), so reported means
 * a non-null list, empty included; a refused read, a null device, a
 * null list, or an empty enumeration is unknown, never absent; no
 * state speaks in-world; the ranges and their count themselves
 * never stored or shown.
 * Fix: read at create, re-read on resume (no listener), flat status
 * always names it, nothing gated, no permission needed.
 * Shell-owned, no SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-MOTION-RANGES-STATE.md.
 */
internal fun inputDeviceMotionRangesStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/input/InputDeviceMotionRangesState.kt",
    )

    // --- 1085. M6, input device motion ranges state, step 1031
    // (docs/M6-INPUT-DEVICE-MOTION-RANGES-STATE.md).
    check("input device motion ranges state: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-MOTION-RANGES-STATE.md",
        ).exists()
    }
    check("input device motion ranges state: reported") {
        inputDeviceMotionRangesState(true) ==
            InputDeviceMotionRangesState.REPORTED
    }
    check("input device motion ranges state: named answers") {
        inputDeviceMotionRangesState(false) ==
            InputDeviceMotionRangesState.UNKNOWN &&
            inputDeviceMotionRangesState(null) ==
            InputDeviceMotionRangesState.UNKNOWN
    }
    check("input device motion ranges state: unread unknown") {
        inputDeviceMotionRangesState(null) !=
            InputDeviceMotionRangesState.REPORTED
    }
    check("input device motion ranges state: noted set") {
        InputDeviceMotionRangesState.entries.filter {
            inputDeviceMotionRangesIsNoted(it)
        } == emptyList<InputDeviceMotionRangesState>()
    }
    check("input device motion ranges state: flat word") {
        inputDeviceMotionRangesStatusWord(
            InputDeviceMotionRangesState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceMotionRangesStatusWord(
                InputDeviceMotionRangesState.REPORTED,
            ) == "reported"
    }
    check("input device motion ranges state: loop line") {
        InputDeviceMotionRangesState.entries.all {
            inputDeviceMotionRangesLoopLine(it) == ""
        }
    }
    check("input device motion ranges state: initial read") {
        activity.contains(
            "InputDeviceMotionRangesState =\n" +
                "        InputDeviceMotionRangesState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceKeyboardTypeRead()\n" +
                    "        // M6 step 1031",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceMotionRangesRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device motion ranges state: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceMotionRangesRead()",
        ) &&
            !activity.contains(
                "inputDeviceMotionRangesListener",
            )
    }
    check("input device motion ranges state: status lines") {
        activity.contains(
            "\"Input device motion ranges: \" +",
        ) &&
            activity.contains(
                "inputDeviceMotionRangesStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceMotionRangesLoopLine(",
            )
    }
    check("input device motion ranges state: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "device?.motionRanges?.let { true }",
            )
    }
    check("input device motion ranges state: own words") {
        InputDeviceMotionRangesState.entries
            .map { inputDeviceMotionRangesStatusWord(it) }
            .distinct().size ==
            InputDeviceMotionRangesState.entries.size
    }
    inputDeviceControllerNumberStateChecks(seed)
}
