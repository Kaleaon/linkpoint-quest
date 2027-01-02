package app.linkpoint.quest.tools

import app.linkpoint.quest.input.InputDeviceLightsManagerState
import app.linkpoint.quest.input.inputDeviceLightsManagerIsNoted
import app.linkpoint.quest.input.inputDeviceLightsManagerLoopLine
import app.linkpoint.quest.input.inputDeviceLightsManagerState
import app.linkpoint.quest.input.inputDeviceLightsManagerStatusWord
import java.io.File

/**
 * ProbeHarness section 1093 (M6 step 1039) lives in its own file,
 * like sections 332-1092. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1038 named InputDevice.getLightsManager next; it
 * (since API 31, above minSdk 29, so the read is guarded) was
 * still unread, no getLightsManager hits; the platform answer
 * is an object, so a non-null manager is the reported answer —
 * a null manager, a refused read, a null device, an older
 * platform, or an empty enumeration is unknown, never absent;
 * no state speaks in-world; the manager itself never stored or
 * shown.
 * Fix: read at create, re-read on resume (no listener), flat status
 * always names it, nothing gated, no permission needed.
 * Shell-owned, no SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-LIGHTS-MANAGER-STATE.md.
 */
internal fun inputDeviceLightsManagerStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/input/InputDeviceLightsManagerState.kt",
    )

    // --- 1093. M6, input device lights manager state, step 1039
    // (docs/M6-INPUT-DEVICE-LIGHTS-MANAGER-STATE.md).
    check("input device lights manager state: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-LIGHTS-MANAGER-STATE.md",
        ).exists()
    }
    check("input device lights manager state: reported") {
        inputDeviceLightsManagerState(true) ==
            InputDeviceLightsManagerState.REPORTED
    }
    check("input device lights manager state: named answers") {
        inputDeviceLightsManagerState(false) ==
            InputDeviceLightsManagerState.UNKNOWN &&
            inputDeviceLightsManagerState(null) ==
            InputDeviceLightsManagerState.UNKNOWN
    }
    check("input device lights manager state: unread unknown") {
        inputDeviceLightsManagerState(null) !=
            InputDeviceLightsManagerState.REPORTED
    }
    check("input device lights manager state: noted set") {
        InputDeviceLightsManagerState.entries.filter {
            inputDeviceLightsManagerIsNoted(it)
        } == emptyList<InputDeviceLightsManagerState>()
    }
    check("input device lights manager state: flat word") {
        inputDeviceLightsManagerStatusWord(
            InputDeviceLightsManagerState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceLightsManagerStatusWord(
                InputDeviceLightsManagerState.REPORTED,
            ) == "reported"
    }
    check("input device lights manager state: loop line") {
        InputDeviceLightsManagerState.entries.all {
            inputDeviceLightsManagerLoopLine(it) == ""
        }
    }
    check("input device lights manager state: initial read") {
        activity.contains(
            "InputDeviceLightsManagerState =\n" +
                "        InputDeviceLightsManagerState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceKeyCharacterMapRead()\n" +
                    "        // M6 step 1039",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceLightsManagerRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device lights manager state: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceLightsManagerRead()",
        ) &&
            !activity.contains(
                "inputDeviceLightsManagerListener",
            )
    }
    check("input device lights manager state: status lines") {
        activity.contains(
            "\"Input device lights manager: \" +",
        ) &&
            activity.contains(
                "inputDeviceLightsManagerStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceLightsManagerLoopLine(",
            )
    }
    check("input device lights manager state: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "device?.getLightsManager()?.let { true }",
            ) &&
            activity.contains(
                "Build.VERSION.SDK_INT >= 31",
            )
    }
    check("input device lights manager state: own words") {
        InputDeviceLightsManagerState.entries
            .map { inputDeviceLightsManagerStatusWord(it) }
            .distinct().size ==
            InputDeviceLightsManagerState.entries.size
    }
    inputDeviceHasKeysStateChecks(seed)
}
