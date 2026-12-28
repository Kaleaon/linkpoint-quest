package app.linkpoint.quest.tools

import app.linkpoint.quest.power.THERMAL_STATUS_CRITICAL
import app.linkpoint.quest.power.THERMAL_STATUS_EMERGENCY
import app.linkpoint.quest.power.THERMAL_STATUS_LIGHT
import app.linkpoint.quest.power.THERMAL_STATUS_MODERATE
import app.linkpoint.quest.power.THERMAL_STATUS_NONE
import app.linkpoint.quest.power.THERMAL_STATUS_SEVERE
import app.linkpoint.quest.power.THERMAL_STATUS_SHUTDOWN
import app.linkpoint.quest.power.THERMAL_WARNING_STATUS
import app.linkpoint.quest.power.ThermalLevel
import app.linkpoint.quest.power.thermalIsWarning
import app.linkpoint.quest.power.thermalLevel
import app.linkpoint.quest.power.thermalLoopLine
import app.linkpoint.quest.power.thermalStatusWord
import java.io.File

/**
 * ProbeHarness section 980 (M6 step 926)
 * lives in its own file, like sections
 * 332-979. UNVERIFIED-ON-DEVICE.
 *
 * Survey: nothing read the headset
 * thermal status — immersed, the
 * wearer saw only the symptoms of
 * Horizon OS throttling (or a
 * thermal shutdown ghosting the
 * avatar) with no word for the
 * cause. Fix: PowerManager initial
 * read + thermal-status listener on
 * the main executor, flat status
 * always names the level, in-world
 * line warns severe+, unknown never
 * alarms, nothing gated and no
 * throttling claimed. Shell-owned,
 * no SEAM, no wire, no permission.
 * Docs: docs/M6-THERMAL-STATE.md.
 */
internal fun thermalStateChecks(seed: File) {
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
            "quest/power/ThermalState.kt",
    )

    // --- 980. M6, thermal state,
    // step 926 (docs/M6-THERMAL-STATE.md).
    check("thermal state: doc exists") {
        File(seed, "docs/M6-THERMAL-STATE.md")
            .exists()
    }
    check("thermal state: statuses mirror platform") {
        THERMAL_STATUS_NONE == 0 &&
            THERMAL_STATUS_LIGHT == 1 &&
            THERMAL_STATUS_MODERATE == 2 &&
            THERMAL_STATUS_SEVERE == 3 &&
            THERMAL_STATUS_CRITICAL == 4 &&
            THERMAL_STATUS_EMERGENCY == 5 &&
            THERMAL_STATUS_SHUTDOWN == 6 &&
            THERMAL_WARNING_STATUS ==
            THERMAL_STATUS_SEVERE
    }
    check("thermal state: scale classifies") {
        thermalLevel(0) == ThermalLevel.NONE &&
            thermalLevel(1) == ThermalLevel.LIGHT &&
            thermalLevel(2) ==
            ThermalLevel.MODERATE &&
            thermalLevel(3) == ThermalLevel.SEVERE &&
            thermalLevel(4) ==
            ThermalLevel.CRITICAL &&
            thermalLevel(5) ==
            ThermalLevel.EMERGENCY &&
            thermalLevel(6) ==
            ThermalLevel.SHUTDOWN
    }
    check("thermal state: off-scale is unknown") {
        // A level this shell cannot name
        // is not evidence of heat.
        thermalLevel(-1) == ThermalLevel.UNKNOWN &&
            thermalLevel(7) == ThermalLevel.UNKNOWN &&
            thermalLevel(Int.MAX_VALUE) ==
            ThermalLevel.UNKNOWN &&
            thermalLevel(Int.MIN_VALUE) ==
            ThermalLevel.UNKNOWN
    }
    check("thermal state: warning only severe and up") {
        !thermalIsWarning(ThermalLevel.UNKNOWN) &&
            !thermalIsWarning(ThermalLevel.NONE) &&
            !thermalIsWarning(ThermalLevel.LIGHT) &&
            !thermalIsWarning(ThermalLevel.MODERATE) &&
            thermalIsWarning(ThermalLevel.SEVERE) &&
            thermalIsWarning(ThermalLevel.CRITICAL) &&
            thermalIsWarning(ThermalLevel.EMERGENCY) &&
            thermalIsWarning(ThermalLevel.SHUTDOWN)
    }
    check("thermal state: flat word names the level") {
        thermalStatusWord(ThermalLevel.UNKNOWN) ==
            "unknown" &&
            thermalStatusWord(ThermalLevel.NONE) ==
            "none" &&
            thermalStatusWord(ThermalLevel.LIGHT) ==
            "light" &&
            thermalStatusWord(ThermalLevel.MODERATE) ==
            "moderate" &&
            thermalStatusWord(ThermalLevel.SEVERE) ==
            "severe" &&
            thermalStatusWord(ThermalLevel.CRITICAL) ==
            "critical" &&
            thermalStatusWord(ThermalLevel.EMERGENCY) ==
            "emergency" &&
            thermalStatusWord(ThermalLevel.SHUTDOWN) ==
            "shutdown"
    }
    check("thermal state: loop line warns only severe+") {
        thermalLoopLine(ThermalLevel.UNKNOWN) == "" &&
            thermalLoopLine(ThermalLevel.NONE) == "" &&
            thermalLoopLine(ThermalLevel.LIGHT) == "" &&
            thermalLoopLine(ThermalLevel.MODERATE) ==
            "" &&
            thermalLoopLine(ThermalLevel.SEVERE) ==
            " — THERMAL SEVERE" &&
            thermalLoopLine(ThermalLevel.CRITICAL) ==
            " — THERMAL CRITICAL — COOL DOWN" &&
            thermalLoopLine(ThermalLevel.EMERGENCY) ==
            " — THERMAL EMERGENCY — COOL DOWN NOW" &&
            thermalLoopLine(ThermalLevel.SHUTDOWN) ==
            " — THERMAL SHUTDOWN — " +
            "DEVICE SHUTTING DOWN"
    }
    check("thermal state: initial read and listener") {
        // UNKNOWN until a read lands;
        // a null PowerManager returns
        // without inventing a level.
        activity.contains(
            "private var thermalLevelValue: " +
                "ThermalLevel =\n" +
                "        ThermalLevel.UNKNOWN",
        ) &&
            activity.contains("as? PowerManager") &&
            activity.contains(
                "Context.POWER_SERVICE",
            ) &&
            activity.contains(
                "powerManager.currentThermalStatus",
            ) &&
            activity.contains(
                "addThermalStatusListener(",
            ) &&
            activity.contains(
                "PowerManager." +
                    "OnThermalStatusChangedListener",
            ) &&
            // Main executor: every write
            // stays on the UI thread.
            activity.contains(
                "mainExecutor, listener,",
            ) &&
            // Registered at create, before
            // the first status render.
            activity.substringAfter(
                "registerBatteryReceiver()\n" +
                    "        // M6 step 926",
            ).let { tail ->
                tail.indexOf(
                    "registerThermalListener()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("thermal state: listener dies with activity") {
        activity.split(
            "unregisterThermalListener()",
        ).size - 1 == 2 &&
            activity.contains(
                "removeThermalStatusListener(",
            ) &&
            activity.substringAfter(
                "override fun onDestroy()",
            ).contains(
                "unregisterThermalListener()",
            )
    }
    check("thermal state: status lines carry the heat") {
        activity.contains("\"Thermal: \" +") &&
            activity.contains("thermalStatusWord(") &&
            activity.contains("thermalLoopLine(")
    }
    check("thermal state: no permission, nothing gated") {
        !manifest.contains("THERMAL") &&
            // The decision half is pure:
            // no platform import, no
            // throttling claim to make.
            !model.contains("import android") &&
            !activity.contains("WakeLock")
    }
    powerSaveStateChecks(seed)
}
