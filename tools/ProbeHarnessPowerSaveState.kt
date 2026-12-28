package app.linkpoint.quest.tools

import app.linkpoint.quest.power.PowerSaveState
import app.linkpoint.quest.power.powerSaveIsWarning
import app.linkpoint.quest.power.powerSaveLoopLine
import app.linkpoint.quest.power.powerSaveState
import app.linkpoint.quest.power.powerSaveStatusWord
import java.io.File

/**
 * ProbeHarness section 981 (M6 step 927)
 * lives in its own file, like sections
 * 332-980. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-926 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery and thermal; power-save
 * mode was the last system contract
 * beside battery/thermal still
 * unclaimed — immersed, saver
 * deferring work had no word for
 * its cause. Fix: PowerManager
 * isPowerSaveMode initial read +
 * ACTION_POWER_SAVE_MODE_CHANGED
 * receiver re-reading on each
 * broadcast, flat status always
 * names the state, in-world line
 * speaks only while on, unknown
 * never alarms and is not off,
 * nothing gated and no exemption
 * asked. Shell-owned, no SEAM, no
 * wire, no permission. Docs:
 * docs/M6-POWER-SAVE-STATE.md.
 */
internal fun powerSaveStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val manifest = read(
        "app/src/main/AndroidManifest.xml",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/power/PowerSaveState.kt",
    )

    // --- 981. M6, power-save state,
    // step 927 (docs/M6-POWER-SAVE-STATE.md).
    check("power save state: doc exists") {
        File(seed, "docs/M6-POWER-SAVE-STATE.md")
            .exists()
    }
    check("power save state: read classifies") {
        powerSaveState(true) == PowerSaveState.ON &&
            powerSaveState(false) ==
            PowerSaveState.OFF
    }
    check("power save state: unread is unknown, not off") {
        // A read that could not answer
        // is not evidence saver is off.
        powerSaveState(null) ==
            PowerSaveState.UNKNOWN &&
            powerSaveState(null) != PowerSaveState.OFF
    }
    check("power save state: warning only while on") {
        !powerSaveIsWarning(PowerSaveState.UNKNOWN) &&
            !powerSaveIsWarning(PowerSaveState.OFF) &&
            powerSaveIsWarning(PowerSaveState.ON)
    }
    check("power save state: flat word names the state") {
        powerSaveStatusWord(PowerSaveState.UNKNOWN) ==
            "unknown" &&
            powerSaveStatusWord(PowerSaveState.OFF) ==
            "off" &&
            powerSaveStatusWord(PowerSaveState.ON) ==
            "on"
    }
    check("power save state: loop line speaks only on") {
        powerSaveLoopLine(PowerSaveState.UNKNOWN) ==
            "" &&
            powerSaveLoopLine(PowerSaveState.OFF) ==
            "" &&
            powerSaveLoopLine(PowerSaveState.ON) ==
            " — POWER SAVE ON"
    }
    check("power save state: initial read and receiver") {
        // UNKNOWN until a read lands;
        // the broadcast carries no state,
        // so each one re-reads.
        activity.contains(
            "private var powerSaveStateValue: " +
                "PowerSaveState =\n" +
                "        PowerSaveState.UNKNOWN",
        ) &&
            activity.contains(
                "as? PowerManager)?.isPowerSaveMode",
            ) &&
            activity.contains(
                "ACTION_POWER_SAVE_MODE_CHANGED",
            ) &&
            activity.contains("applyPowerSaveRead()") &&
            // Not exported on API 33+, the
            // battery receiver's shape.
            activity.contains("RECEIVER_NOT_EXPORTED") &&
            // Registered at create, after
            // thermal, before first render.
            activity.substringAfter(
                "registerThermalListener()\n" +
                    "        // M6 step 927",
            ).let { tail ->
                tail.indexOf(
                    "registerPowerSaveReceiver()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("power save state: receiver dies with activity") {
        activity.split(
            "unregisterPowerSaveReceiver()",
        ).size - 1 == 2 &&
            activity.substringAfter(
                "override fun onDestroy()",
            ).contains(
                "unregisterPowerSaveReceiver()",
            )
    }
    check("power save state: status lines carry saver") {
        activity.contains("\"Power save: \" +") &&
            activity.contains("powerSaveStatusWord(") &&
            activity.contains("powerSaveLoopLine(")
    }
    check("power save state: no permission, nothing gated") {
        !manifest.contains("POWER_SAVE") &&
            !manifest.contains(
                "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
            ) &&
            // The decision half is pure:
            // no platform import, no
            // exemption claim to make.
            !model.contains("import android") &&
            !activity.contains(
                "isIgnoringBatteryOptimizations",
            ) &&
            !activity.contains("WakeLock")
    }
    storageStateChecks(seed)
}
