package app.linkpoint.quest.tools

import app.linkpoint.quest.power.BATTERY_CRITICAL_PERCENT
import app.linkpoint.quest.power.BATTERY_LOW_PERCENT
import app.linkpoint.quest.power.BATTERY_STATUS_CHARGING
import app.linkpoint.quest.power.BATTERY_STATUS_FULL
import app.linkpoint.quest.power.BatteryLevel
import app.linkpoint.quest.power.batteryIsCharging
import app.linkpoint.quest.power.batteryIsFull
import app.linkpoint.quest.power.batteryLevel
import app.linkpoint.quest.power.batteryLoopLine
import app.linkpoint.quest.power.batteryPercent
import app.linkpoint.quest.power.batteryStatusWord
import java.io.File

/**
 * ProbeHarness section 979 (M6 step 925)
 * lives in its own file, like sections
 * 332-978. UNVERIFIED-ON-DEVICE.
 *
 * Survey: nothing read the headset
 * battery — immersed, the wearer had
 * no gauge and the first word was
 * the headset dying mid-world. Fix:
 * sticky ACTION_BATTERY_CHANGED read
 * + receiver, flat status always
 * names the charge, in-world line
 * warns low/critical (charging
 * marked, never silenced), unknown
 * never alarms, nothing gated.
 * Shell-owned, no SEAM, no wire,
 * no permission. Docs:
 * docs/M6-BATTERY-STATE.md.
 */
internal fun batteryStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val manifest = read(
        "app/src/main/AndroidManifest.xml",
    )

    // --- 979. M6, battery state,
    // step 925 (docs/M6-BATTERY-STATE.md).
    check("battery state: doc exists") {
        File(seed, "docs/M6-BATTERY-STATE.md")
            .exists()
    }
    check("battery state: percent from level and scale") {
        batteryPercent(82, 100) == 82 &&
            batteryPercent(1, 2) == 50 &&
            batteryPercent(1, 3) == 33 &&
            batteryPercent(2, 3) == 67 &&
            batteryPercent(0, 100) == 0 &&
            // Past the scale is dust.
            batteryPercent(150, 100) == 100
    }
    check("battery state: unanswerable pair is null") {
        batteryPercent(-1, 100) == null &&
            batteryPercent(50, 0) == null &&
            batteryPercent(50, -1) == null
    }
    check("battery state: thresholds classify") {
        BATTERY_LOW_PERCENT == 20 &&
            BATTERY_CRITICAL_PERCENT == 10 &&
            batteryLevel(null) ==
            BatteryLevel.UNKNOWN &&
            batteryLevel(100) == BatteryLevel.OK &&
            batteryLevel(21) == BatteryLevel.OK &&
            batteryLevel(20) == BatteryLevel.LOW &&
            batteryLevel(11) == BatteryLevel.LOW &&
            batteryLevel(10) ==
            BatteryLevel.CRITICAL &&
            batteryLevel(0) ==
            BatteryLevel.CRITICAL
    }
    check("battery state: status words mirror platform") {
        BATTERY_STATUS_CHARGING == 2 &&
            BATTERY_STATUS_FULL == 5 &&
            batteryIsCharging(2) &&
            !batteryIsCharging(3) &&
            !batteryIsCharging(5) &&
            batteryIsFull(5) &&
            !batteryIsFull(2) &&
            !batteryIsFull(-1)
    }
    check("battery state: flat word names qualifiers") {
        batteryStatusWord(null, false, false) ==
            "unknown" &&
            batteryStatusWord(82, false, false) ==
            "82%" &&
            batteryStatusWord(82, true, false) ==
            "82% (charging)" &&
            batteryStatusWord(100, false, true) ==
            "100% (full)" &&
            batteryStatusWord(15, false, false) ==
            "15% (low)" &&
            batteryStatusWord(15, true, false) ==
            "15% (low, charging)" &&
            batteryStatusWord(8, false, false) ==
            "8% (critical)"
    }
    check("battery state: loop line warns only when low") {
        batteryLoopLine(null, false) == "" &&
            batteryLoopLine(82, false) == "" &&
            batteryLoopLine(21, false) == "" &&
            batteryLoopLine(20, false) ==
            " — BATTERY LOW 20%" &&
            batteryLoopLine(10, false) ==
            " — BATTERY CRITICAL 10% — PLUG IN" &&
            // Charging marks, never silences.
            batteryLoopLine(15, true) ==
            " — BATTERY LOW 15% (CHARGING)" &&
            batteryLoopLine(8, true) ==
            " — BATTERY CRITICAL 8% (CHARGING)"
    }
    check("battery state: sticky read and receiver") {
        activity.contains(
            "Intent.ACTION_BATTERY_CHANGED",
        ) &&
            activity.contains(
                "registerReceiver(null, filter)",
            ) &&
            activity.contains(
                "BatteryManager.EXTRA_LEVEL",
            ) &&
            activity.contains(
                "BatteryManager.EXTRA_SCALE",
            ) &&
            activity.contains(
                "BatteryManager.EXTRA_STATUS",
            ) &&
            // Registered at create, before
            // the first status render.
            activity.substringAfter(
                "registerNetworkCallback()\n" +
                    "        // M6 step 925",
            ).let { tail ->
                tail.indexOf(
                    "registerBatteryReceiver()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("battery state: receiver dies with activity") {
        activity.split(
            "unregisterBatteryReceiver()",
        ).size - 1 == 2 &&
            activity.substringAfter(
                "override fun onDestroy()",
            ).contains(
                "unregisterBatteryReceiver()",
            )
    }
    check("battery state: status lines carry the charge") {
        activity.contains("\"Battery: \" +") &&
            activity.contains("batteryStatusWord(") &&
            activity.contains("batteryLoopLine(")
    }
    check("battery state: no permission, nothing gated") {
        !manifest.contains("BATTERY") &&
            // Surfaces only: no login gate,
            // no circuit teardown, no
            // wake lock held over it.
            !activity.contains("WakeLock") &&
            !activity.contains(
                "ACTION_BATTERY_LOW",
            )
    }
    thermalStateChecks(seed)
}
