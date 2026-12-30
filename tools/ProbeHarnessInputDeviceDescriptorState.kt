package app.linkpoint.quest.tools

import app.linkpoint.quest.input.InputDeviceDescriptorState
import app.linkpoint.quest.input.inputDeviceDescriptorIsNoted
import app.linkpoint.quest.input.inputDeviceDescriptorLoopLine
import app.linkpoint.quest.input.inputDeviceDescriptorState
import app.linkpoint.quest.input.inputDeviceDescriptorStatusWord
import java.io.File

/**
 * ProbeHarness section 1079 (M6 step 1025)
 * lives in its own file, like sections
 * 332-1078. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1024 named
 * InputDevice.getDescriptor
 * next; it (since API 16,
 * below minSdk 29, no guard
 * needed) was still unread,
 * no descriptor hits at
 * all; a refused read, a
 * null device, a null or
 * empty descriptor, or an
 * empty enumeration is
 * unknown, never absent; no
 * state speaks in-world;
 * the descriptor itself
 * never stored or shown.
 * Fix: read at create,
 * re-read on resume (no
 * listener), flat status
 * always names it, nothing
 * gated, no permission
 * needed. Shell-owned, no
 * SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-DESCRIPTOR-STATE.md.
 */
internal fun inputDeviceDescriptorStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/input/InputDeviceDescriptorState.kt",
    )

    // --- 1079. M6, input device descriptor
    // state, step 1025
    // (docs/M6-INPUT-DEVICE-DESCRIPTOR-STATE.md).
    check("input device descriptor state: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-DESCRIPTOR-STATE.md",
        ).exists()
    }
    check("input device descriptor state: reported") {
        inputDeviceDescriptorState(true) ==
            InputDeviceDescriptorState.REPORTED
    }
    check("input device descriptor state: named answers") {
        inputDeviceDescriptorState(false) ==
            InputDeviceDescriptorState.UNKNOWN &&
            inputDeviceDescriptorState(null) ==
            InputDeviceDescriptorState.UNKNOWN
    }
    check("input device descriptor state: unread unknown") {
        inputDeviceDescriptorState(null) !=
            InputDeviceDescriptorState.REPORTED
    }
    check("input device descriptor state: noted set") {
        InputDeviceDescriptorState.entries.filter {
            inputDeviceDescriptorIsNoted(it)
        } == emptyList<InputDeviceDescriptorState>()
    }
    check("input device descriptor state: flat word") {
        inputDeviceDescriptorStatusWord(
            InputDeviceDescriptorState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceDescriptorStatusWord(
                InputDeviceDescriptorState.REPORTED,
            ) == "reported"
    }
    check("input device descriptor state: loop line") {
        InputDeviceDescriptorState.entries.all {
            inputDeviceDescriptorLoopLine(it) == ""
        }
    }
    check("input device descriptor state: initial read") {
        activity.contains(
            "InputDeviceDescriptorState =\n" +
                "        InputDeviceDescriptorState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceBatteryRead()\n" +
                    "        // M6 step 1025",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceDescriptorRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device descriptor state: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceDescriptorRead()",
        ) &&
            !activity.contains(
                "inputDeviceDescriptorListener",
            )
    }
    check("input device descriptor state: status lines") {
        activity.contains(
            "\"Input device descriptor: \" +",
        ) &&
            activity.contains(
                "inputDeviceDescriptorStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceDescriptorLoopLine(",
            )
    }
    check("input device descriptor state: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "device?.descriptor?.isNotEmpty() == true",
            )
    }
    check("input device descriptor state: own words") {
        InputDeviceDescriptorState.entries
            .map { inputDeviceDescriptorStatusWord(it) }
            .distinct().size ==
            InputDeviceDescriptorState.entries.size
    }
    inputDeviceNameStateChecks(seed)
}
