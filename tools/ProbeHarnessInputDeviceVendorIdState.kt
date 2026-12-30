package app.linkpoint.quest.tools

import app.linkpoint.quest.input.InputDeviceVendorIdState
import app.linkpoint.quest.input.inputDeviceVendorIdIsNoted
import app.linkpoint.quest.input.inputDeviceVendorIdLoopLine
import app.linkpoint.quest.input.inputDeviceVendorIdState
import app.linkpoint.quest.input.inputDeviceVendorIdStatusWord
import java.io.File

/**
 * ProbeHarness section 1083 (M6 step 1029)
 * lives in its own file, like sections
 * 332-1082. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1028 named
 * InputDevice.getVendorId
 * next; it (since API 19,
 * below minSdk 29, no guard
 * needed) was still unread,
 * no getVendorId hits; a
 * refused read, a null
 * device, a zero vendor id, or
 * an empty enumeration is
 * unknown, never absent; no
 * state speaks in-world;
 * the vendor id itself never
 * stored or shown.
 * Fix: read at create,
 * re-read on resume (no
 * listener), flat status
 * always names it, nothing
 * gated, no permission
 * needed. Shell-owned, no
 * SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-VENDOR-ID-STATE.md.
 */
internal fun inputDeviceVendorIdStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/input/InputDeviceVendorIdState.kt",
    )

    // --- 1083. M6, input device vendor id
    // state, step 1029
    // (docs/M6-INPUT-DEVICE-VENDOR-ID-STATE.md).
    check("input device vendor id state: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-VENDOR-ID-STATE.md",
        ).exists()
    }
    check("input device vendor id state: reported") {
        inputDeviceVendorIdState(true) ==
            InputDeviceVendorIdState.REPORTED
    }
    check("input device vendor id state: named answers") {
        inputDeviceVendorIdState(false) ==
            InputDeviceVendorIdState.UNKNOWN &&
            inputDeviceVendorIdState(null) ==
            InputDeviceVendorIdState.UNKNOWN
    }
    check("input device vendor id state: unread unknown") {
        inputDeviceVendorIdState(null) !=
            InputDeviceVendorIdState.REPORTED
    }
    check("input device vendor id state: noted set") {
        InputDeviceVendorIdState.entries.filter {
            inputDeviceVendorIdIsNoted(it)
        } == emptyList<InputDeviceVendorIdState>()
    }
    check("input device vendor id state: flat word") {
        inputDeviceVendorIdStatusWord(
            InputDeviceVendorIdState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceVendorIdStatusWord(
                InputDeviceVendorIdState.REPORTED,
            ) == "reported"
    }
    check("input device vendor id state: loop line") {
        InputDeviceVendorIdState.entries.all {
            inputDeviceVendorIdLoopLine(it) == ""
        }
    }
    check("input device vendor id state: initial read") {
        activity.contains(
            "InputDeviceVendorIdState =\n" +
                "        InputDeviceVendorIdState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceProductIdRead()\n" +
                    "        // M6 step 1029",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceVendorIdRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device vendor id state: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceVendorIdRead()",
        ) &&
            !activity.contains(
                "inputDeviceVendorIdListener",
            )
    }
    check("input device vendor id state: status lines") {
        activity.contains(
            "\"Input device vendor id: \" +",
        ) &&
            activity.contains(
                "inputDeviceVendorIdStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceVendorIdLoopLine(",
            )
    }
    check("input device vendor id state: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "(device?.vendorId ?: 0) != 0",
            )
    }
    check("input device vendor id state: own words") {
        InputDeviceVendorIdState.entries
            .map { inputDeviceVendorIdStatusWord(it) }
            .distinct().size ==
            InputDeviceVendorIdState.entries.size
    }
    inputDeviceKeyboardTypeStateChecks(seed)
}
