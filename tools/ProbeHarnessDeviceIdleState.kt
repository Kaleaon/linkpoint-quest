package app.linkpoint.quest.tools

import app.linkpoint.quest.power.DeviceIdleState
import app.linkpoint.quest.power.deviceIdleIsWarning
import app.linkpoint.quest.power.deviceIdleLoopLine
import app.linkpoint.quest.power.deviceIdleState
import app.linkpoint.quest.power.deviceIdleStatusWord
import java.io.File

/**
 * ProbeHarness section 983 (M6 step 929)
 * lives in its own file, like sections
 * 332-982. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-928 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save and
 * storage; device idle (Doze) was
 * still unclaimed — nothing read
 * isDeviceIdleMode, so a headset
 * left sitting deferred network
 * access with no word for the
 * frozen/ghosted session. Idle is
 * not power-save: saver is policy,
 * idle is the platform's sleep
 * decision. Fix: isDeviceIdleMode
 * read at create, re-read on
 * ACTION_DEVICE_IDLE_MODE_CHANGED,
 * flat status always names it,
 * in-world line speaks only on,
 * unknown never alarms and is not
 * off, nothing gated and no wake
 * lock or exemption claimed.
 * Shell-owned, no SEAM, no wire,
 * no permission.
 * Docs: docs/M6-DEVICE-IDLE-STATE.md.
 */
internal fun deviceIdleStateChecks(seed: File) {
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
            "quest/power/DeviceIdleState.kt",
    )

    // --- 983. M6, device idle state,
    // step 929 (docs/M6-DEVICE-IDLE-STATE.md).
    check("device idle state: doc exists") {
        File(seed, "docs/M6-DEVICE-IDLE-STATE.md")
            .exists()
    }
    check("device idle state: reads classify") {
        deviceIdleState(true) ==
            DeviceIdleState.ON &&
            deviceIdleState(false) ==
            DeviceIdleState.OFF
    }
    check("device idle state: unread is unknown, not off") {
        // A read that could not answer
        // is not evidence the device is
        // awake.
        deviceIdleState(null) ==
            DeviceIdleState.UNKNOWN &&
            deviceIdleState(null) !=
            DeviceIdleState.OFF
    }
    check("device idle state: warning only on") {
        !deviceIdleIsWarning(DeviceIdleState.UNKNOWN) &&
            !deviceIdleIsWarning(DeviceIdleState.OFF) &&
            deviceIdleIsWarning(DeviceIdleState.ON)
    }
    check("device idle state: flat word names state") {
        deviceIdleStatusWord(
            DeviceIdleState.UNKNOWN,
        ) == "unknown" &&
            deviceIdleStatusWord(
                DeviceIdleState.OFF,
            ) == "off" &&
            deviceIdleStatusWord(
                DeviceIdleState.ON,
            ) == "on"
    }
    check("device idle state: loop line speaks only on") {
        deviceIdleLoopLine(DeviceIdleState.UNKNOWN) ==
            "" &&
            deviceIdleLoopLine(DeviceIdleState.OFF) ==
            "" &&
            deviceIdleLoopLine(DeviceIdleState.ON) ==
            " — DEVICE IDLE"
    }
    check("device idle state: initial read at create") {
        // UNKNOWN until a read lands;
        // the register stands after
        // storage, before first render.
        activity.contains(
            "private var deviceIdleStateValue: " +
                "DeviceIdleState =\n" +
                "        DeviceIdleState.UNKNOWN",
        ) &&
            activity.contains("isDeviceIdleMode") &&
            activity.substringAfter(
                "applyStorageRead()\n" +
                    "        // M6 step 929",
            ).let { tail ->
                tail.indexOf(
                    "registerDeviceIdleReceiver()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("device idle state: broadcast re-reads, destroy unregisters") {
        activity.contains(
            "ACTION_DEVICE_IDLE_MODE_CHANGED",
        ) &&
            activity.contains(
                "unregisterDeviceIdleReceiver()",
            ) &&
            // The broadcast carries no
            // state: each one re-reads.
            activity.substringAfter(
                "private fun registerDeviceIdleReceiver()",
            ).substringBefore(
                "private fun unregisterDeviceIdleReceiver()",
            ).contains("applyDeviceIdleRead()")
    }
    check("device idle state: status lines carry idle") {
        activity.contains("\"Device idle: \" +") &&
            activity.contains("deviceIdleStatusWord(") &&
            activity.contains("deviceIdleLoopLine(")
    }
    check("device idle state: no permission, nothing gated") {
        !manifest.contains("DEVICE_IDLE") &&
            !manifest.contains("WAKE_LOCK") &&
            // The decision half is pure:
            // no platform import, no
            // exemption claim to make.
            !model.contains("import android") &&
            !activity.contains("WakeLock") &&
            !activity.contains(
                "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
            )
    }
    airplaneModeStateChecks(seed)
}
