package app.linkpoint.quest.tools

import app.linkpoint.quest.input.InputDeviceHasKeysState
import app.linkpoint.quest.input.inputDeviceHasKeysIsNoted
import app.linkpoint.quest.input.inputDeviceHasKeysLoopLine
import app.linkpoint.quest.input.inputDeviceHasKeysState
import app.linkpoint.quest.input.inputDeviceHasKeysStatusWord
import java.io.File

/**
 * ProbeHarness section 1094 (M6 step 1040) lives in its own file,
 * like sections 332-1093. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1039 named InputDevice.hasKeys next; it
 * (since API 19, below minSdk 29, so no guard needed) was
 * still unread, no hasKeys hits; it takes keycode varargs,
 * so the honest keycode is KeyEvent.KEYCODE_BUTTON_A, the
 * primary controller button; the platform answer is an
 * object, so a non-null answer array is the reported
 * answer — a null array, a refused read, a null device, or
 * an empty enumeration is unknown, never absent; no state
 * speaks in-world; the answer array itself never stored or
 * shown.
 * Fix: read at create, re-read on resume (no listener), flat status
 * always names it, nothing gated, no permission needed.
 * Shell-owned, no SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-HAS-KEYS-STATE.md.
 */
internal fun inputDeviceHasKeysStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/input/InputDeviceHasKeysState.kt",
    )

    // --- 1094. M6, input device has-keys state, step 1040
    // (docs/M6-INPUT-DEVICE-HAS-KEYS-STATE.md).
    check("input device has keys state: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-HAS-KEYS-STATE.md",
        ).exists()
    }
    check("input device has keys state: reported") {
        inputDeviceHasKeysState(true) ==
            InputDeviceHasKeysState.REPORTED
    }
    check("input device has keys state: named answers") {
        inputDeviceHasKeysState(false) ==
            InputDeviceHasKeysState.UNKNOWN &&
            inputDeviceHasKeysState(null) ==
            InputDeviceHasKeysState.UNKNOWN
    }
    check("input device has keys state: unread unknown") {
        inputDeviceHasKeysState(null) !=
            InputDeviceHasKeysState.REPORTED
    }
    check("input device has keys state: noted set") {
        InputDeviceHasKeysState.entries.filter {
            inputDeviceHasKeysIsNoted(it)
        } == emptyList<InputDeviceHasKeysState>()
    }
    check("input device has keys state: flat word") {
        inputDeviceHasKeysStatusWord(
            InputDeviceHasKeysState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceHasKeysStatusWord(
                InputDeviceHasKeysState.REPORTED,
            ) == "reported"
    }
    check("input device has keys state: loop line") {
        InputDeviceHasKeysState.entries.all {
            inputDeviceHasKeysLoopLine(it) == ""
        }
    }
    check("input device has keys state: initial read") {
        activity.contains(
            "InputDeviceHasKeysState =\n" +
                "        InputDeviceHasKeysState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceLightsManagerRead()\n" +
                    "        // M6 step 1040",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceHasKeysRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device has keys state: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceHasKeysRead()",
        ) &&
            !activity.contains(
                "inputDeviceHasKeysListener",
            )
    }
    check("input device has keys state: status lines") {
        activity.contains(
            "\"Input device has keys: \" +",
        ) &&
            activity.contains(
                "inputDeviceHasKeysStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceHasKeysLoopLine(",
            )
    }
    check("input device has keys state: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "device?.hasKeys(KeyEvent.KEYCODE_BUTTON_A)?.let { true }",
            ) &&
            activity.contains(
                "import android.view.KeyEvent",
            )
    }
    check("input device has keys state: own words") {
        InputDeviceHasKeysState.entries
            .map { inputDeviceHasKeysStatusWord(it) }
            .distinct().size ==
            InputDeviceHasKeysState.entries.size
    }
}
