package app.linkpoint.quest.tools

import app.linkpoint.quest.input.InputDeviceVirtualState
import app.linkpoint.quest.input.inputDeviceVirtualIsNoted
import app.linkpoint.quest.input.inputDeviceVirtualLoopLine
import app.linkpoint.quest.input.inputDeviceVirtualState
import app.linkpoint.quest.input.inputDeviceVirtualStatusWord
import java.io.File

/**
 * ProbeHarness section 1090 (M6 step 1036) lives in its own file,
 * like sections 332-1089. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1035 named InputDevice.isVirtual next; it
 * (since API 16, below minSdk 29, no guard needed) was still
 * unread, no InputDevice isVirtual hits; the platform answer is
 * boolean, so both true (virtual) and false (physical) are
 * legitimate reported answers — reported means the call answered
 * at all; a refused read, a null device, or an empty enumeration
 * is unknown, never absent; no state speaks in-world; the
 * virtual value itself never stored or shown.
 * Fix: read at create, re-read on resume (no listener), flat status
 * always names it, nothing gated, no permission needed.
 * Shell-owned, no SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-VIRTUAL-STATE.md.
 */
internal fun inputDeviceVirtualStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/input/InputDeviceVirtualState.kt",
    )

    // --- 1090. M6, input device virtual state, step 1036
    // (docs/M6-INPUT-DEVICE-VIRTUAL-STATE.md).
    check("input device virtual state: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-VIRTUAL-STATE.md",
        ).exists()
    }
    check("input device virtual state: reported") {
        inputDeviceVirtualState(true) ==
            InputDeviceVirtualState.REPORTED
    }
    check("input device virtual state: named answers") {
        inputDeviceVirtualState(false) ==
            InputDeviceVirtualState.UNKNOWN &&
            inputDeviceVirtualState(null) ==
            InputDeviceVirtualState.UNKNOWN
    }
    check("input device virtual state: unread unknown") {
        inputDeviceVirtualState(null) !=
            InputDeviceVirtualState.REPORTED
    }
    check("input device virtual state: noted set") {
        InputDeviceVirtualState.entries.filter {
            inputDeviceVirtualIsNoted(it)
        } == emptyList<InputDeviceVirtualState>()
    }
    check("input device virtual state: flat word") {
        inputDeviceVirtualStatusWord(
            InputDeviceVirtualState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceVirtualStatusWord(
                InputDeviceVirtualState.REPORTED,
            ) == "reported"
    }
    check("input device virtual state: loop line") {
        InputDeviceVirtualState.entries.all {
            inputDeviceVirtualLoopLine(it) == ""
        }
    }
    check("input device virtual state: initial read") {
        activity.contains(
            "InputDeviceVirtualState =\n" +
                "        InputDeviceVirtualState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceExternalRead()\n" +
                    "        // M6 step 1036",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceVirtualRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device virtual state: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceVirtualRead()",
        ) &&
            !activity.contains(
                "inputDeviceVirtualListener",
            )
    }
    check("input device virtual state: status lines") {
        activity.contains(
            "\"Input device virtual: \" +",
        ) &&
            activity.contains(
                "inputDeviceVirtualStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceVirtualLoopLine(",
            )
    }
    check("input device virtual state: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "device?.isVirtual()?.let { true }",
            )
    }
    check("input device virtual state: own words") {
        InputDeviceVirtualState.entries
            .map { inputDeviceVirtualStatusWord(it) }
            .distinct().size ==
            InputDeviceVirtualState.entries.size
    }
    inputDeviceSupportsSourceStateChecks(seed)
}
