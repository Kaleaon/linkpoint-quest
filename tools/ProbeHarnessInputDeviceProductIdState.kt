package app.linkpoint.quest.tools

import app.linkpoint.quest.input.InputDeviceProductIdState
import app.linkpoint.quest.input.inputDeviceProductIdIsNoted
import app.linkpoint.quest.input.inputDeviceProductIdLoopLine
import app.linkpoint.quest.input.inputDeviceProductIdState
import app.linkpoint.quest.input.inputDeviceProductIdStatusWord
import java.io.File

/**
 * ProbeHarness section 1082 (M6 step 1028)
 * lives in its own file, like sections
 * 332-1081. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1027 named
 * InputDevice.getProductId
 * next; it (since API 19,
 * below minSdk 29, no guard
 * needed) was still unread,
 * no getProductId hits; a
 * refused read, a null
 * device, a zero product id, or
 * an empty enumeration is
 * unknown, never absent; no
 * state speaks in-world;
 * the product id itself never
 * stored or shown.
 * Fix: read at create,
 * re-read on resume (no
 * listener), flat status
 * always names it, nothing
 * gated, no permission
 * needed. Shell-owned, no
 * SEAM, no wire. Docs:
 * docs/M6-INPUT-DEVICE-PRODUCT-ID-STATE.md.
 */
internal fun inputDeviceProductIdStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/input/InputDeviceProductIdState.kt",
    )

    // --- 1081. M6, input device product id
    // state, step 1028
    // (docs/M6-INPUT-DEVICE-PRODUCT-ID-STATE.md).
    check("input device product id state: doc exists") {
        File(
            seed,
            "docs/M6-INPUT-DEVICE-PRODUCT-ID-STATE.md",
        ).exists()
    }
    check("input device product id state: reported") {
        inputDeviceProductIdState(true) ==
            InputDeviceProductIdState.REPORTED
    }
    check("input device product id state: named answers") {
        inputDeviceProductIdState(false) ==
            InputDeviceProductIdState.UNKNOWN &&
            inputDeviceProductIdState(null) ==
            InputDeviceProductIdState.UNKNOWN
    }
    check("input device product id state: unread unknown") {
        inputDeviceProductIdState(null) !=
            InputDeviceProductIdState.REPORTED
    }
    check("input device product id state: noted set") {
        InputDeviceProductIdState.entries.filter {
            inputDeviceProductIdIsNoted(it)
        } == emptyList<InputDeviceProductIdState>()
    }
    check("input device product id state: flat word") {
        inputDeviceProductIdStatusWord(
            InputDeviceProductIdState.UNKNOWN,
        ) == "unknown" &&
            inputDeviceProductIdStatusWord(
                InputDeviceProductIdState.REPORTED,
            ) == "reported"
    }
    check("input device product id state: loop line") {
        InputDeviceProductIdState.entries.all {
            inputDeviceProductIdLoopLine(it) == ""
        }
    }
    check("input device product id state: initial read") {
        activity.contains(
            "InputDeviceProductIdState =\n" +
                "        InputDeviceProductIdState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyInputDeviceSourcesRead()\n" +
                    "        // M6 step 1028",
            ).let { tail ->
                tail.indexOf(
                    "applyInputDeviceProductIdRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("input device product id state: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyInputDeviceProductIdRead()",
        ) &&
            !activity.contains(
                "inputDeviceProductIdListener",
            )
    }
    check("input device product id state: status lines") {
        activity.contains(
            "\"Input device product id: \" +",
        ) &&
            activity.contains(
                "inputDeviceProductIdStatusWord(",
            ) &&
            activity.contains(
                "inputDeviceProductIdLoopLine(",
            )
    }
    check("input device product id state: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "(device?.productId ?: 0) != 0",
            )
    }
    check("input device product id state: own words") {
        InputDeviceProductIdState.entries
            .map { inputDeviceProductIdStatusWord(it) }
            .distinct().size ==
            InputDeviceProductIdState.entries.size
    }
    inputDeviceVendorIdStateChecks(seed)
}
