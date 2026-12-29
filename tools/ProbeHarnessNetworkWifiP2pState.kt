package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkWifiP2pState
import app.linkpoint.quest.network.networkWifiP2pIsNoted
import app.linkpoint.quest.network.networkWifiP2pLoopLine
import app.linkpoint.quest.network.networkWifiP2pState
import app.linkpoint.quest.network.networkWifiP2pStatusWord
import java.io.File

/**
 * ProbeHarness section 1011 (M6 step 957)
 * lives in its own file, like sections
 * 332-1010. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-956 claimed
 * memory trim through network
 * temporarily-not-metered;
 * whether the platform says
 * the active network is a
 * Wi-Fi peer-to-peer link was
 * still unclaimed — nothing
 * read NET_CAPABILITY_WIFI_P2P,
 * so a direct peer link had no
 * word, distinct from Wi-Fi
 * radio state, network
 * temporarily-not-metered
 * (956), network not-metered
 * (955), connectivity, VPN /
 * network not-VPN, captive
 * portal, network restricted,
 * network trusted, network
 * foreground, network internet
 * and data saver. The hidden
 * PARTIAL_CONNECTIVITY
 * capability was passed over:
 * it is not in the public
 * android-34 jar. Honest
 * shape: absence is the normal
 * infrastructure-link state
 * and proves nothing wrong,
 * so it never warns; only
 * presence speaks in-world, as
 * a positive note.
 * Fix: read at create, re-read
 * on resume (no receiver — the
 * family's only broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and not a
 * Wi-Fi-P2P signal), flat
 * status always names it,
 * in-world line notes only a
 * present peer link, unknown
 * never alarms and is not
 * Wi-Fi P2P, nothing gated, no
 * network-changing ask, no P2P
 * group started or stopped,
 * reading rides step 923's
 * declared
 * ACCESS_NETWORK_STATE, no
 * manifest change.
 * Shell-owned, no SEAM, no wire.
 * Docs:
 * docs/M6-NETWORK-WIFI-P2P-STATE.md.
 */
internal fun networkWifiP2pStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkWifiP2pState.kt",
    )

    // --- 1011. M6, network Wi-Fi
    // P2P state, step 957
    // (docs/M6-NETWORK-WIFI-P2P-STATE.md).
    check("network wifi p2p: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-WIFI-P2P-STATE.md",
        ).exists()
    }
    check("network wifi p2p: reads classify") {
        networkWifiP2pState(true) ==
            NetworkWifiP2pState.WIFI_P2P &&
            networkWifiP2pState(false) ==
            NetworkWifiP2pState.NOT_WIFI_P2P
    }
    check("network wifi p2p: unread is unknown, not wifi p2p") {
        networkWifiP2pState(null) ==
            NetworkWifiP2pState.UNKNOWN &&
            networkWifiP2pState(null) !=
            NetworkWifiP2pState.WIFI_P2P
    }
    check("network wifi p2p: noted only when present") {
        !networkWifiP2pIsNoted(
            NetworkWifiP2pState.UNKNOWN,
        ) &&
            !networkWifiP2pIsNoted(
                NetworkWifiP2pState.NOT_WIFI_P2P,
            ) &&
            networkWifiP2pIsNoted(
                NetworkWifiP2pState.WIFI_P2P,
            )
    }
    check("network wifi p2p: flat word names state") {
        networkWifiP2pStatusWord(
            NetworkWifiP2pState.UNKNOWN,
        ) == "unknown" &&
            networkWifiP2pStatusWord(
                NetworkWifiP2pState.WIFI_P2P,
            ) == "wifi p2p" &&
            networkWifiP2pStatusWord(
                NetworkWifiP2pState.NOT_WIFI_P2P,
            ) == "not wifi p2p"
    }
    check("network wifi p2p: loop line notes only present") {
        networkWifiP2pLoopLine(
            NetworkWifiP2pState.UNKNOWN,
        ) == "" &&
            networkWifiP2pLoopLine(
                NetworkWifiP2pState.NOT_WIFI_P2P,
            ) == "" &&
            networkWifiP2pLoopLine(
                NetworkWifiP2pState.WIFI_P2P,
            ) == " — NETWORK WIFI P2P"
    }
    check("network wifi p2p: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the network-temporarily-
        // not-metered read, before
        // first render.
        activity.contains(
            "NetworkWifiP2pState =\n" +
                "        NetworkWifiP2pState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkTemporarilyNotMeteredRead()\n" +
                    "        // M6 step 957",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkWifiP2pRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network wifi p2p: resume re-read, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkWifiP2pRead()") &&
            !activity.contains(
                "networkWifiP2pReceiver",
            )
    }
    check("network wifi p2p: status lines carry it") {
        activity.contains(
            "\"Network wifi p2p: \" +",
        ) &&
            activity.contains(
                "networkWifiP2pStatusWord(",
            ) &&
            activity.contains(
                "networkWifiP2pLoopLine(",
            )
    }
    check("network wifi p2p: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "NET_CAPABILITY_WIFI_P2P",
            )
    }
    check("network wifi p2p: absence is not a fault") {
        // Absence is the ordinary
        // infrastructure state: it
        // must not speak in-world
        // and must not be worded
        // as a fault verdict.
        networkWifiP2pLoopLine(
            networkWifiP2pState(false),
        ) == "" &&
            networkWifiP2pStatusWord(
                networkWifiP2pState(false),
            ) != "fault" &&
            !networkWifiP2pIsNoted(
                networkWifiP2pState(false),
            )
    }
    check("network wifi p2p: each state own word") {
        networkWifiP2pLoopLine(
            NetworkWifiP2pState.WIFI_P2P,
        ) != networkWifiP2pLoopLine(
            NetworkWifiP2pState.NOT_WIFI_P2P,
        ) &&
            networkWifiP2pLoopLine(
                NetworkWifiP2pState.WIFI_P2P,
            ) != " — NETWORK FAULT" &&
            networkWifiP2pStatusWord(
                NetworkWifiP2pState.WIFI_P2P,
            ) != networkWifiP2pStatusWord(
                NetworkWifiP2pState.UNKNOWN,
            )
    }
    networkPrioritizeLatencyStateChecks(seed)
}
