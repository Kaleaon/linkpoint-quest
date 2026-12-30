package app.linkpoint.quest.tools

import app.linkpoint.quest.input.InputDeviceSourcesState
import app.linkpoint.quest.input.inputDeviceSourcesIsNoted
import app.linkpoint.quest.input.inputDeviceSourcesLoopLine
import app.linkpoint.quest.input.inputDeviceSourcesState
import app.linkpoint.quest.input.inputDeviceSourcesStatusWord
import java.io.File

/**
 * ProbeHarness section 1081 (M6 step 1027)
 * lives in its own file, like sections
 * 332-1080. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1026 named
 * InputDevice.getSources
 * next; it (no since entry,
 * class since API 9,
 * below minSdk 29, no guard
 * needed) was still unread,
 * no getSources hits; a
 * refused read, a null
 * device, a zero mask, or
 * an empty enumeration is
 * unknown, never absent; no
 * state speaks in-world;
 * the mask itself never
 * stored or shown.
 * Fix: read at create,
 * re-read on resume (no
 * listener), flat status
 * always names it, nothing
 * gated, no permission
 * needed. Shell-owned, no
 * SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-SOURCES-STATE.md.
 */
internal fun inputDeviceSourcesStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/input/InputDeviceSourcesState.kt",
    )

    // --- 1081. M6, input device sources
    // state, step 1027
    // (docs/M6-INPUT-DEVICE-SOURCES-STATE.md).
    check("input device sources state: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-SOURCES-STATE.md",
        ).exists()
    }
    check("input device sources state: reported") {
        inputDeviceSourcesState(true) ==
            InputDeviceSourcesState.REPORTED
    }
    check("input device sources state: named answers") {
        inputDeviceSourcesState(false) ==
            InputDeviceSourcesState.UNKNOWN &&
            inputDeviceSourcesState(null) ==
            InputDeviceSourcesState.UNKNOWN
    }
    check("input device sources state: unread unknown") {
        inputDeviceSourcesState(null) !=
            InputDeviceSourcesState.REPORTED
    }
    check("input device sources state: noted set") {
        InputDeviceSourcesState.entries.filter {
            inputDeviceSourcesIsNoted(it)
        } == emptyList<InputDeviceSourcesState>()
    }
    check("input device sources state: flat word") {
        inputDeviceSourcesStatusWord(
            InputDeviceSourcesState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceSourcesStatusWord(
                InputDeviceSourcesState.REPORTED,
            ) == "reported"
    }
    check("input device sources state: loop line") {
        InputDeviceSourcesState.entries.all {
            inputDeviceSourcesLoopLine(it) == ""
        }
    }
    check("input device sources state: initial read") {
        activity.contains(
            "InputDeviceSourcesState =\n" +
                "        InputDeviceSourcesState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceNameRead()\n" +
                    "        // M6 step 1027",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceSourcesRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device sources state: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceSourcesRead()",
        ) &&
            !activity.contains(
                "inputDeviceSourcesListener",
            )
    }
    check("input device sources state: status lines") {
        activity.contains(
            "\"Input device sources: \" +",
        ) &&
            activity.contains(
                "inputDeviceSourcesStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceSourcesLoopLine(",
            )
    }
    check("input device sources state: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "(device?.sources ?: 0) != 0",
            )
    }
    check("input device sources state: own words") {
        InputDeviceSourcesState.entries
            .map { inputDeviceSourcesStatusWord(it) }
            .distinct().size ==
            InputDeviceSourcesState.entries.size
    }
    inputDeviceProductIdStateChecks(seed)
}
