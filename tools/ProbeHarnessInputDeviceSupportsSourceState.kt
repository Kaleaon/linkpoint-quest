package app.linkpoint.quest.tools

import app.linkpoint.quest.input.InputDeviceSupportsSourceState
import app.linkpoint.quest.input.inputDeviceSupportsSourceIsNoted
import app.linkpoint.quest.input.inputDeviceSupportsSourceLoopLine
import app.linkpoint.quest.input.inputDeviceSupportsSourceState
import app.linkpoint.quest.input.inputDeviceSupportsSourceStatusWord
import java.io.File

/**
 * ProbeHarness section 1091 (M6 step 1037) lives in its own file,
 * like sections 332-1090. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1036 named InputDevice.supportsSource next; it
 * (since API 21, below minSdk 29, no guard needed) was still
 * unread, no supportsSource hits; asked with SOURCE_ANY, the
 * platform answer is boolean, so both true (supports some
 * source) and false (supports none) are
 * legitimate reported answers — reported means the call answered
 * at all; a refused read, a null device, or an empty enumeration
 * is unknown, never absent; no state speaks in-world; the
 * supports-source value itself never stored or shown.
 * Fix: read at create, re-read on resume (no listener), flat status
 * always names it, nothing gated, no permission needed.
 * Shell-owned, no SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-SUPPORTS-SOURCE-STATE.md.
 */
internal fun inputDeviceSupportsSourceStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/input/InputDeviceSupportsSourceState.kt",
    )

    // --- 1091. M6, input device supports source state, step 1037
    // (docs/M6-INPUT-DEVICE-SUPPORTS-SOURCE-STATE.md).
    check("input device supports source state: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-SUPPORTS-SOURCE-STATE.md",
        ).exists()
    }
    check("input device supports source state: reported") {
        inputDeviceSupportsSourceState(true) ==
            InputDeviceSupportsSourceState.REPORTED
    }
    check("input device supports source state: named answers") {
        inputDeviceSupportsSourceState(false) ==
            InputDeviceSupportsSourceState.UNKNOWN &&
            inputDeviceSupportsSourceState(null) ==
            InputDeviceSupportsSourceState.UNKNOWN
    }
    check("input device supports source state: unread unknown") {
        inputDeviceSupportsSourceState(null) !=
            InputDeviceSupportsSourceState.REPORTED
    }
    check("input device supports source state: noted set") {
        InputDeviceSupportsSourceState.entries.filter {
            inputDeviceSupportsSourceIsNoted(it)
        } == emptyList<InputDeviceSupportsSourceState>()
    }
    check("input device supports source state: flat word") {
        inputDeviceSupportsSourceStatusWord(
            InputDeviceSupportsSourceState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceSupportsSourceStatusWord(
                InputDeviceSupportsSourceState.REPORTED,
            ) == "reported"
    }
    check("input device supports source state: loop line") {
        InputDeviceSupportsSourceState.entries.all {
            inputDeviceSupportsSourceLoopLine(it) == ""
        }
    }
    check("input device supports source state: initial read") {
        activity.contains(
            "InputDeviceSupportsSourceState =\n" +
                "        InputDeviceSupportsSourceState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceVirtualRead()\n" +
                    "        // M6 step 1037",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceSupportsSourceRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device supports source state: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceSupportsSourceRead()",
        ) &&
            !activity.contains(
                "inputDeviceSupportsSourceListener",
            )
    }
    check("input device supports source state: status lines") {
        activity.contains(
            "\"Input device supports source: \" +",
        ) &&
            activity.contains(
                "inputDeviceSupportsSourceStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceSupportsSourceLoopLine(",
            )
    }
    check("input device supports source state: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "device?.supportsSource(" +
                    "InputDevice.SOURCE_ANY)?.let { true }",
            )
    }
    check("input device supports source state: own words") {
        InputDeviceSupportsSourceState.entries
            .map { inputDeviceSupportsSourceStatusWord(it) }
            .distinct().size ==
            InputDeviceSupportsSourceState.entries.size
    }
    inputDeviceKeyCharacterMapStateChecks(seed)
}
