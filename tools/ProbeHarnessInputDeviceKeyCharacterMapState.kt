package app.linkpoint.quest.tools

import app.linkpoint.quest.input.InputDeviceKeyCharacterMapState
import app.linkpoint.quest.input.inputDeviceKeyCharacterMapIsNoted
import app.linkpoint.quest.input.inputDeviceKeyCharacterMapLoopLine
import app.linkpoint.quest.input.inputDeviceKeyCharacterMapState
import app.linkpoint.quest.input.inputDeviceKeyCharacterMapStatusWord
import java.io.File

/**
 * ProbeHarness section 1092 (M6 step 1038) lives in its own file,
 * like sections 332-1091. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1037 named InputDevice.getKeyCharacterMap next; it
 * (no since in api-versions.xml, below minSdk 29, no guard
 * needed) was still unread, no getKeyCharacterMap hits; the
 * platform answer is an object, so a non-null map is the
 * reported answer — a null map, a refused read, a null device,
 * or an empty enumeration is unknown, never absent; no state
 * speaks in-world; the map itself never stored or shown.
 * Fix: read at create, re-read on resume (no listener), flat status
 * always names it, nothing gated, no permission needed.
 * Shell-owned, no SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-KEY-CHARACTER-MAP-STATE.md.
 */
internal fun inputDeviceKeyCharacterMapStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/input/InputDeviceKeyCharacterMapState.kt",
    )

    // --- 1092. M6, input device key character map state, step 1038
    // (docs/M6-INPUT-DEVICE-KEY-CHARACTER-MAP-STATE.md).
    check("input device key character map state: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-KEY-CHARACTER-MAP-STATE.md",
        ).exists()
    }
    check("input device key character map state: reported") {
        inputDeviceKeyCharacterMapState(true) ==
            InputDeviceKeyCharacterMapState.REPORTED
    }
    check("input device key character map state: named answers") {
        inputDeviceKeyCharacterMapState(false) ==
            InputDeviceKeyCharacterMapState.UNKNOWN &&
            inputDeviceKeyCharacterMapState(null) ==
            InputDeviceKeyCharacterMapState.UNKNOWN
    }
    check("input device key character map state: unread unknown") {
        inputDeviceKeyCharacterMapState(null) !=
            InputDeviceKeyCharacterMapState.REPORTED
    }
    check("input device key character map state: noted set") {
        InputDeviceKeyCharacterMapState.entries.filter {
            inputDeviceKeyCharacterMapIsNoted(it)
        } == emptyList<InputDeviceKeyCharacterMapState>()
    }
    check("input device key character map state: flat word") {
        inputDeviceKeyCharacterMapStatusWord(
            InputDeviceKeyCharacterMapState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceKeyCharacterMapStatusWord(
                InputDeviceKeyCharacterMapState.REPORTED,
            ) == "reported"
    }
    check("input device key character map state: loop line") {
        InputDeviceKeyCharacterMapState.entries.all {
            inputDeviceKeyCharacterMapLoopLine(it) == ""
        }
    }
    check("input device key character map state: initial read") {
        activity.contains(
            "InputDeviceKeyCharacterMapState =\n" +
                "        InputDeviceKeyCharacterMapState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceSupportsSourceRead()\n" +
                    "        // M6 step 1038",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceKeyCharacterMapRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device key character map state: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceKeyCharacterMapRead()",
        ) &&
            !activity.contains(
                "inputDeviceKeyCharacterMapListener",
            )
    }
    check("input device key character map state: status lines") {
        activity.contains(
            "\"Input device key character map: \" +",
        ) &&
            activity.contains(
                "inputDeviceKeyCharacterMapStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceKeyCharacterMapLoopLine(",
            )
    }
    check("input device key character map state: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "device?.getKeyCharacterMap()?.let { true }",
            )
    }
    check("input device key character map state: own words") {
        InputDeviceKeyCharacterMapState.entries
            .map { inputDeviceKeyCharacterMapStatusWord(it) }
            .distinct().size ==
            InputDeviceKeyCharacterMapState.entries.size
    }
    inputDeviceLightsManagerStateChecks(seed)
}
