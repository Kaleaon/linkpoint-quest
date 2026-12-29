package app.linkpoint.quest.tools

import app.linkpoint.quest.network.WifiState
import app.linkpoint.quest.network.wifiIsWarning
import app.linkpoint.quest.network.wifiLoopLine
import app.linkpoint.quest.network.wifiState
import app.linkpoint.quest.network.wifiStatusWord
import java.io.File

/**
 * ProbeHarness section 992 (M6 step 938)
 * lives in its own file, like sections
 * 332-991. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-937 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen, keyguard,
 * do-not-disturb and ringer mode;
 * whether the Wi-Fi radio itself
 * is enabled was still unclaimed
 * — nothing read wifiState or
 * listened for
 * WIFI_STATE_CHANGED_ACTION, so a
 * disabled radio (the Quest's
 * grid path) had no word for the
 * cause, distinct from
 * connectivity (a network up),
 * airplane mode (master switch)
 * and data saver (metered
 * restraint). Fix: wifiState read
 * at create, re-read on the
 * state-changed broadcast and on
 * resume, flat status always names
 * it, in-world line speaks only
 * while not enabled, unknown
 * never alarms and is not
 * enabled, nothing gated, no
 * radio-toggling ask, no SSID or
 * scan read. Shell-owned, no
 * SEAM, no wire; ACCESS_WIFI_STATE
 * (normal, install-time) joins
 * the manifest for the read.
 * Docs: docs/M6-WIFI-STATE.md.
 */
internal fun wifiStateChecks(seed: File) {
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
            "quest/network/WifiState.kt",
    )

    // --- 992. M6, Wi-Fi radio state,
    // step 938
    // (docs/M6-WIFI-STATE.md).
    check("wifi state: doc exists") {
        File(
            seed,
            "docs/M6-WIFI-STATE.md",
        ).exists()
    }
    check("wifi state: reads classify") {
        wifiState(0) ==
            WifiState.DISABLING &&
            wifiState(1) ==
            WifiState.DISABLED &&
            wifiState(2) ==
            WifiState.ENABLING &&
            wifiState(3) ==
            WifiState.ENABLED
    }
    check("wifi state: unread is unknown, not enabled") {
        wifiState(null) ==
            WifiState.UNKNOWN &&
            wifiState(4) ==
            WifiState.UNKNOWN &&
            wifiState(99) ==
            WifiState.UNKNOWN &&
            wifiState(-1) ==
            WifiState.UNKNOWN &&
            wifiState(null) !=
            WifiState.ENABLED
    }
    check("wifi state: warning only not-enabled") {
        !wifiIsWarning(
            WifiState.UNKNOWN,
        ) &&
            !wifiIsWarning(
                WifiState.ENABLED,
            ) &&
            wifiIsWarning(
                WifiState.DISABLING,
            ) &&
            wifiIsWarning(
                WifiState.DISABLED,
            ) &&
            wifiIsWarning(
                WifiState.ENABLING,
            )
    }
    check("wifi state: flat word names state") {
        wifiStatusWord(
            WifiState.UNKNOWN,
        ) == "unknown" &&
            wifiStatusWord(
                WifiState.DISABLING,
            ) == "disabling" &&
            wifiStatusWord(
                WifiState.DISABLED,
            ) == "disabled" &&
            wifiStatusWord(
                WifiState.ENABLING,
            ) == "enabling" &&
            wifiStatusWord(
                WifiState.ENABLED,
            ) == "enabled"
    }
    check("wifi state: loop line speaks only not-enabled") {
        wifiLoopLine(
            WifiState.UNKNOWN,
        ) == "" &&
            wifiLoopLine(
                WifiState.ENABLED,
            ) == "" &&
            wifiLoopLine(
                WifiState.DISABLING,
            ) == " — WIFI DISABLING" &&
            wifiLoopLine(
                WifiState.DISABLED,
            ) == " — WIFI DISABLED" &&
            wifiLoopLine(
                WifiState.ENABLING,
            ) == " — WIFI ENABLING"
    }
    check("wifi state: initial read at create") {
        // UNKNOWN until a read lands;
        // the register stands after
        // the ringer register, before
        // first render.
        activity.contains(
            "private var wifiStateValue: " +
                "WifiState =\n" +
                "        WifiState.UNKNOWN",
        ) &&
            activity.contains(
                "wifiState",
            ) &&
            activity.substringAfter(
                "registerRingerModeReceiver()\n" +
                    "        // M6 step 938",
            ).let { tail ->
                tail.indexOf(
                    "registerWifiReceiver()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("wifi state: broadcast and resume re-read") {
        activity.contains(
            "WIFI_STATE_CHANGED_ACTION",
        ) &&
            activity.contains(
                "unregisterWifiReceiver()",
            ) &&
            activity.substringAfter(
                "override fun onResume()",
            ).contains("applyWifiRead()")
    }
    check("wifi state: status lines carry it") {
        activity.contains("\"Wi-Fi: \" +") &&
            activity.contains(
                "wifiStatusWord(",
            ) &&
            activity.contains(
                "wifiLoopLine(",
            )
    }
    check("wifi state: read permission only, nothing gated") {
        manifest.contains(
            "android.permission.ACCESS_WIFI_STATE",
        ) &&
            !manifest.contains(
                "android.permission.CHANGE_WIFI_STATE",
            ) &&
            !manifest.contains(
                "android.permission.ACCESS_FINE_LOCATION",
            ) &&
            !model.contains("import android") &&
            !activity.contains(
                "setWifiEnabled",
            ) &&
            !activity.contains(
                "connectionInfo",
            ) &&
            !activity.contains(
                "scanResults",
            )
    }
    check("wifi state: disabled is not offline or airplane") {
        // A disabled radio warns on
        // its own word even though
        // connectivity may read
        // offline and airplane off.
        wifiState(1) !=
            WifiState.ENABLED &&
            wifiLoopLine(
                wifiState(1),
            ) != ""
    }
    check("wifi state: each state own word") {
        wifiLoopLine(
            WifiState.DISABLED,
        ) != wifiLoopLine(
            WifiState.ENABLING,
        ) &&
            wifiStatusWord(
                WifiState.DISABLED,
            ) != wifiStatusWord(
                WifiState.DISABLING,
            )
    }
    microphoneMuteStateChecks(seed)
}
