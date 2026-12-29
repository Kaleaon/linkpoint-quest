package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkWifiAwareState
import app.linkpoint.quest.network.networkWifiAwareIsWarning
import app.linkpoint.quest.network.networkWifiAwareLoopLine
import app.linkpoint.quest.network.networkWifiAwareState
import app.linkpoint.quest.network.networkWifiAwareStatusWord
import java.io.File

/**
 * ProbeHarness section 1018 (M6 step 964)
 * lives in its own file, like sections
 * 332-1017. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-963 claimed
 * memory trim through network
 * Bluetooth; of the transport
 * words VPN (946), ethernet
 * (961), USB (962) and Bluetooth
 * (963) were claimed, and
 * TRANSPORT_WIFI stays passed
 * over (normal state, would
 * always speak). Whether the
 * active network rides Wi-Fi
 * Aware was unclaimed — nothing
 * read TRANSPORT_WIFI_AWARE; the
 * Wi-Fi mentions were the radio
 * state (938) and the WIFI_P2P
 * capability word. A Wi-Fi Aware
 * peer link as the active
 * network ordinarily has no
 * grid route, worth warning
 * about. Honest shape: absence
 * is the normal Wi-Fi state and
 * never warns; only presence
 * speaks in-world. Fix: read at
 * create, re-read on resume (no
 * receiver), flat status always
 * names it, unknown never alarms
 * and is not Wi-Fi Aware,
 * nothing gated, reading rides
 * step 923's
 * ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-WIFI-AWARE-STATE.md.
 */
internal fun networkWifiAwareStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkWifiAwareState.kt",
    )

    // --- 1018. M6, network Wi-Fi Aware
    // state, step 964
    // (docs/M6-NETWORK-WIFI-AWARE-STATE.md).
    check("network wifi aware: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-WIFI-AWARE-STATE.md",
        ).exists()
    }
    check("network wifi aware: reads classify") {
        networkWifiAwareState(true) ==
            NetworkWifiAwareState.WIFI_AWARE &&
            networkWifiAwareState(false) ==
            NetworkWifiAwareState.NOT_WIFI_AWARE
    }
    check("network wifi aware: unread is unknown") {
        networkWifiAwareState(null) ==
            NetworkWifiAwareState.UNKNOWN &&
            networkWifiAwareState(null) !=
            NetworkWifiAwareState.WIFI_AWARE
    }
    check("network wifi aware: warns only present") {
        !networkWifiAwareIsWarning(
            NetworkWifiAwareState.UNKNOWN,
        ) &&
            !networkWifiAwareIsWarning(
                NetworkWifiAwareState.NOT_WIFI_AWARE,
            ) &&
            networkWifiAwareIsWarning(
                NetworkWifiAwareState.WIFI_AWARE,
            )
    }
    check("network wifi aware: flat word") {
        networkWifiAwareStatusWord(
            NetworkWifiAwareState.UNKNOWN,
        ) == "unknown" &&
            networkWifiAwareStatusWord(
                NetworkWifiAwareState.WIFI_AWARE,
            ) == "wifi aware" &&
            networkWifiAwareStatusWord(
                NetworkWifiAwareState.NOT_WIFI_AWARE,
            ) == "not wifi aware"
    }
    check("network wifi aware: loop line") {
        networkWifiAwareLoopLine(
            NetworkWifiAwareState.UNKNOWN,
        ) == "" &&
            networkWifiAwareLoopLine(
                NetworkWifiAwareState.NOT_WIFI_AWARE,
            ) == "" &&
            networkWifiAwareLoopLine(
                NetworkWifiAwareState.WIFI_AWARE,
            ) == " — NETWORK WIFI AWARE"
    }
    check("network wifi aware: initial read") {
        activity.contains(
            "NetworkWifiAwareState =\n" +
                "        NetworkWifiAwareState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkBluetoothRead()\n" +
                    "        // M6 step 964",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkWifiAwareRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network wifi aware: resume, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkWifiAwareRead()") &&
            !activity.contains(
                "networkWifiAwareReceiver",
            )
    }
    check("network wifi aware: status lines") {
        activity.contains(
            "\"Network wifi aware: \" +",
        ) &&
            activity.contains(
                "networkWifiAwareStatusWord(",
            ) &&
            activity.contains(
                "networkWifiAwareLoopLine(",
            )
    }
    check("network wifi aware: pure, ungated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "TRANSPORT_WIFI_AWARE",
            )
    }
    check("network wifi aware: absence no fault") {
        networkWifiAwareLoopLine(
            networkWifiAwareState(false),
        ) == "" &&
            networkWifiAwareStatusWord(
                networkWifiAwareState(false),
            ) != "fault" &&
            !networkWifiAwareIsWarning(
                networkWifiAwareState(false),
            )
    }
    check("network wifi aware: own words") {
        networkWifiAwareLoopLine(
            NetworkWifiAwareState.WIFI_AWARE,
        ) != networkWifiAwareLoopLine(
            NetworkWifiAwareState.NOT_WIFI_AWARE,
        ) &&
            networkWifiAwareLoopLine(
                NetworkWifiAwareState.WIFI_AWARE,
            ) != " — NETWORK FAULT" &&
            networkWifiAwareStatusWord(
                NetworkWifiAwareState.WIFI_AWARE,
            ) != networkWifiAwareStatusWord(
                NetworkWifiAwareState.UNKNOWN,
            )
    }
    networkDownstreamStateChecks(seed)
}
