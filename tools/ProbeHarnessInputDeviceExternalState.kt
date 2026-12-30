package app.linkpoint.quest.tools

import app.linkpoint.quest.input.InputDeviceExternalState
import app.linkpoint.quest.input.inputDeviceExternalIsNoted
import app.linkpoint.quest.input.inputDeviceExternalLoopLine
import app.linkpoint.quest.input.inputDeviceExternalState
import app.linkpoint.quest.input.inputDeviceExternalStatusWord
import java.io.File

/**
 * ProbeHarness section 1089 (M6 step 1035) lives in its own file,
 * like sections 332-1088. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1034 named InputDevice.isExternal next; it
 * (since API 29, equal to minSdk 29, no guard needed) was still
 * unread, no InputDevice isExternal hits; the platform answer is
 * boolean, so both true (external) and false (internal) are
 * legitimate reported answers — reported means the call answered
 * at all; a refused read, a null device, or an empty enumeration
 * is unknown, never absent; no state speaks in-world; the
 * external value itself never stored or shown.
 * Fix: read at create, re-read on resume (no listener), flat status
 * always names it, nothing gated, no permission needed.
 * Shell-owned, no SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-EXTERNAL-STATE.md.
 */
internal fun inputDeviceExternalStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/input/InputDeviceExternalState.kt",
    )

    // --- 1089. M6, input device external state, step 1035
    // (docs/M6-INPUT-DEVICE-EXTERNAL-STATE.md).
    check("input device external state: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-EXTERNAL-STATE.md",
        ).exists()
    }
    check("input device external state: reported") {
        inputDeviceExternalState(true) ==
            InputDeviceExternalState.REPORTED
    }
    check("input device external state: named answers") {
        inputDeviceExternalState(false) ==
            InputDeviceExternalState.UNKNOWN &&
            inputDeviceExternalState(null) ==
            InputDeviceExternalState.UNKNOWN
    }
    check("input device external state: unread unknown") {
        inputDeviceExternalState(null) !=
            InputDeviceExternalState.REPORTED
    }
    check("input device external state: noted set") {
        InputDeviceExternalState.entries.filter {
            inputDeviceExternalIsNoted(it)
        } == emptyList<InputDeviceExternalState>()
    }
    check("input device external state: flat word") {
        inputDeviceExternalStatusWord(
            InputDeviceExternalState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceExternalStatusWord(
                InputDeviceExternalState.REPORTED,
            ) == "reported"
    }
    check("input device external state: loop line") {
        InputDeviceExternalState.entries.all {
            inputDeviceExternalLoopLine(it) == ""
        }
    }
    check("input device external state: initial read") {
        activity.contains(
            "InputDeviceExternalState =\n" +
                "        InputDeviceExternalState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceEnabledRead()\n" +
                    "        // M6 step 1035",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceExternalRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device external state: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceExternalRead()",
        ) &&
            !activity.contains(
                "inputDeviceExternalListener",
            )
    }
    check("input device external state: status lines") {
        activity.contains(
            "\"Input device external: \" +",
        ) &&
            activity.contains(
                "inputDeviceExternalStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceExternalLoopLine(",
            )
    }
    check("input device external state: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "device?.isExternal()?.let { true }",
            )
    }
    check("input device external state: own words") {
        InputDeviceExternalState.entries
            .map { inputDeviceExternalStatusWord(it) }
            .distinct().size ==
            InputDeviceExternalState.entries.size
    }
    inputDeviceVirtualStateChecks(seed)
}
