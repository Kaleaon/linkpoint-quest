package app.linkpoint.quest.tools

import app.linkpoint.quest.input.InputDeviceNameState
import app.linkpoint.quest.input.inputDeviceNameIsNoted
import app.linkpoint.quest.input.inputDeviceNameLoopLine
import app.linkpoint.quest.input.inputDeviceNameState
import app.linkpoint.quest.input.inputDeviceNameStatusWord
import java.io.File

/**
 * ProbeHarness section 1080 (M6 step 1026)
 * lives in its own file, like sections
 * 332-1079. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1025 named
 * InputDevice.getName
 * next; it (no since entry,
 * class since API 9,
 * below minSdk 29, no guard
 * needed) was still unread,
 * only targetName hits; a refused read, a
 * null device, a null or
 * empty name, or an
 * empty enumeration is
 * unknown, never absent; no
 * state speaks in-world;
 * the name itself
 * never stored or shown.
 * Fix: read at create,
 * re-read on resume (no
 * listener), flat status
 * always names it, nothing
 * gated, no permission
 * needed. Shell-owned, no
 * SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-NAME-STATE.md.
 */
internal fun inputDeviceNameStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/input/InputDeviceNameState.kt",
    )

    // --- 1080. M6, input device name
    // state, step 1026
    // (docs/M6-INPUT-DEVICE-NAME-STATE.md).
    check("input device name state: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-NAME-STATE.md",
        ).exists()
    }
    check("input device name state: reported") {
        inputDeviceNameState(true) ==
            InputDeviceNameState.REPORTED
    }
    check("input device name state: named answers") {
        inputDeviceNameState(false) ==
            InputDeviceNameState.UNKNOWN &&
            inputDeviceNameState(null) ==
            InputDeviceNameState.UNKNOWN
    }
    check("input device name state: unread unknown") {
        inputDeviceNameState(null) !=
            InputDeviceNameState.REPORTED
    }
    check("input device name state: noted set") {
        InputDeviceNameState.entries.filter {
            inputDeviceNameIsNoted(it)
        } == emptyList<InputDeviceNameState>()
    }
    check("input device name state: flat word") {
        inputDeviceNameStatusWord(
            InputDeviceNameState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceNameStatusWord(
                InputDeviceNameState.REPORTED,
            ) == "reported"
    }
    check("input device name state: loop line") {
        InputDeviceNameState.entries.all {
            inputDeviceNameLoopLine(it) == ""
        }
    }
    check("input device name state: initial read") {
        activity.contains(
            "InputDeviceNameState =\n" +
                "        InputDeviceNameState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceDescriptorRead()\n" +
                    "        // M6 step 1026",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceNameRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device name state: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceNameRead()",
        ) &&
            !activity.contains(
                "inputDeviceNameListener",
            )
    }
    check("input device name state: status lines") {
        activity.contains(
            "\"Input device name: \" +",
        ) &&
            activity.contains(
                "inputDeviceNameStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceNameLoopLine(",
            )
    }
    check("input device name state: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "device?.name?.isNotEmpty() == true",
            )
    }
    check("input device name state: own words") {
        InputDeviceNameState.entries
            .map { inputDeviceNameStatusWord(it) }
            .distinct().size ==
            InputDeviceNameState.entries.size
    }
    inputDeviceSourcesStateChecks(seed)
}
