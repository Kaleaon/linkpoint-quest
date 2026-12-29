package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkBluetoothState
import app.linkpoint.quest.network.networkBluetoothIsWarning
import app.linkpoint.quest.network.networkBluetoothLoopLine
import app.linkpoint.quest.network.networkBluetoothState
import app.linkpoint.quest.network.networkBluetoothStatusWord
import java.io.File

/**
 * ProbeHarness section 1017 (M6 step 963)
 * lives in its own file, like sections
 * 332-1016. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-962 claimed
 * memory trim through network
 * USB; of the transport words
 * VPN (946), ethernet (961) and
 * USB (962) were claimed, and
 * TRANSPORT_WIFI stays passed
 * over (normal state, would
 * always speak). Whether the
 * active network rides Bluetooth
 * was unclaimed — nothing read
 * TRANSPORT_BLUETOOTH; the
 * Bluetooth mentions were the
 * SCO/A2DP audio routes
 * (941/943), not the network.
 * A Bluetooth-tethered Quest is
 * on a narrow link worth
 * warning about. Honest shape:
 * absence is the normal Wi-Fi
 * state and never warns; only
 * presence speaks in-world.
 * Fix: read at create, re-read
 * on resume (no receiver), flat
 * status always names it,
 * unknown never alarms and is
 * not Bluetooth, nothing gated,
 * reading rides step 923's
 * ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-BLUETOOTH-STATE.md.
 */
internal fun networkBluetoothStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkBluetoothState.kt",
    )

    // --- 1017. M6, network Bluetooth
    // state, step 963
    // (docs/M6-NETWORK-BLUETOOTH-STATE.md).
    check("network bluetooth: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-BLUETOOTH-STATE.md",
        ).exists()
    }
    check("network bluetooth: reads classify") {
        networkBluetoothState(true) ==
            NetworkBluetoothState.BLUETOOTH &&
            networkBluetoothState(false) ==
            NetworkBluetoothState.NOT_BLUETOOTH
    }
    check("network bluetooth: unread is unknown") {
        networkBluetoothState(null) ==
            NetworkBluetoothState.UNKNOWN &&
            networkBluetoothState(null) !=
            NetworkBluetoothState.BLUETOOTH
    }
    check("network bluetooth: warns only present") {
        !networkBluetoothIsWarning(
            NetworkBluetoothState.UNKNOWN,
        ) &&
            !networkBluetoothIsWarning(
                NetworkBluetoothState.NOT_BLUETOOTH,
            ) &&
            networkBluetoothIsWarning(
                NetworkBluetoothState.BLUETOOTH,
            )
    }
    check("network bluetooth: flat word") {
        networkBluetoothStatusWord(
            NetworkBluetoothState.UNKNOWN,
        ) == "unknown" &&
            networkBluetoothStatusWord(
                NetworkBluetoothState.BLUETOOTH,
            ) == "bluetooth" &&
            networkBluetoothStatusWord(
                NetworkBluetoothState.NOT_BLUETOOTH,
            ) == "not bluetooth"
    }
    check("network bluetooth: loop line") {
        networkBluetoothLoopLine(
            NetworkBluetoothState.UNKNOWN,
        ) == "" &&
            networkBluetoothLoopLine(
                NetworkBluetoothState.NOT_BLUETOOTH,
            ) == "" &&
            networkBluetoothLoopLine(
                NetworkBluetoothState.BLUETOOTH,
            ) == " — NETWORK BLUETOOTH"
    }
    check("network bluetooth: initial read") {
        activity.contains(
            "NetworkBluetoothState =\n" +
                "        NetworkBluetoothState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkUsbRead()\n" +
                    "        // M6 step 963",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkBluetoothRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network bluetooth: resume, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkBluetoothRead()") &&
            !activity.contains(
                "networkBluetoothReceiver",
            )
    }
    check("network bluetooth: status lines") {
        activity.contains(
            "\"Network bluetooth: \" +",
        ) &&
            activity.contains(
                "networkBluetoothStatusWord(",
            ) &&
            activity.contains(
                "networkBluetoothLoopLine(",
            )
    }
    check("network bluetooth: pure, ungated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "TRANSPORT_BLUETOOTH",
            )
    }
    check("network bluetooth: absence no fault") {
        networkBluetoothLoopLine(
            networkBluetoothState(false),
        ) == "" &&
            networkBluetoothStatusWord(
                networkBluetoothState(false),
            ) != "fault" &&
            !networkBluetoothIsWarning(
                networkBluetoothState(false),
            )
    }
    check("network bluetooth: own words") {
        networkBluetoothLoopLine(
            NetworkBluetoothState.BLUETOOTH,
        ) != networkBluetoothLoopLine(
            NetworkBluetoothState.NOT_BLUETOOTH,
        ) &&
            networkBluetoothLoopLine(
                NetworkBluetoothState.BLUETOOTH,
            ) != " — NETWORK FAULT" &&
            networkBluetoothStatusWord(
                NetworkBluetoothState.BLUETOOTH,
            ) != networkBluetoothStatusWord(
                NetworkBluetoothState.UNKNOWN,
            )
    }
    networkWifiAwareStateChecks(seed)
}
