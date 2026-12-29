package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkEthernetState
import app.linkpoint.quest.network.networkEthernetIsNoted
import app.linkpoint.quest.network.networkEthernetLoopLine
import app.linkpoint.quest.network.networkEthernetState
import app.linkpoint.quest.network.networkEthernetStatusWord
import java.io.File

/**
 * ProbeHarness section 1015 (M6 step 961)
 * lives in its own file, like sections
 * 332-1014. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-960 claimed
 * memory trim through network
 * local network; the public
 * capability words are
 * exhausted (carrier/telephony
 * words and NOT_ROAMING passed
 * over), and of the transport
 * words only TRANSPORT_VPN
 * (946) was claimed. Whether
 * the active network actually
 * rides ethernet was still
 * unclaimed — nothing read
 * TRANSPORT_ETHERNET,
 * so a docked or wired Quest
 * (the best-latency link for a
 * VR grid session) had no word,
 * distinct from the Wi-Fi radio
 * state (938, radio enabled or
 * not), connectivity, VPN /
 * network not-VPN, network
 * local network (960), network
 * prioritize bandwidth (959),
 * network prioritize
 * latency (958), network
 * Wi-Fi P2P (957), network
 * internet,
 * network trusted, network
 * foreground, captive portal and
 * data saver. TRANSPORT_WIFI
 * likewise unclaimed. Honest
 * shape: absence is the normal
 * Wi-Fi state and proves nothing
 * wrong, so it never warns;
 * only presence speaks in-world,
 * as a positive note.
 * Fix: read at create, re-read
 * on resume (no receiver — the
 * family's only broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and not an
 * ethernet signal),
 * flat status always names it,
 * in-world line notes only a
 * present ethernet transport,
 * unknown never alarms
 * and is not
 * ethernet, nothing
 * gated, no network-changing
 * ask, reading rides step 923's
 * declared
 * ACCESS_NETWORK_STATE, no
 * manifest change.
 * Shell-owned, no SEAM, no wire.
 * Docs:
 * docs/M6-NETWORK-ETHERNET-STATE.md.
 */
internal fun networkEthernetStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkEthernetState.kt",
    )

    // --- 1015. M6, network ethernet
    // state, step 961
    // (docs/M6-NETWORK-ETHERNET-STATE.md).
    check("network ethernet: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-ETHERNET-STATE.md",
        ).exists()
    }
    check("network ethernet: reads classify") {
        networkEthernetState(true) ==
            NetworkEthernetState.ETHERNET &&
            networkEthernetState(false) ==
            NetworkEthernetState.NOT_ETHERNET
    }
    check("network ethernet: unread is unknown") {
        networkEthernetState(null) ==
            NetworkEthernetState.UNKNOWN &&
            networkEthernetState(null) !=
            NetworkEthernetState.ETHERNET
    }
    check("network ethernet: noted only present") {
        !networkEthernetIsNoted(
            NetworkEthernetState.UNKNOWN,
        ) &&
            !networkEthernetIsNoted(
                NetworkEthernetState.NOT_ETHERNET,
            ) &&
            networkEthernetIsNoted(
                NetworkEthernetState.ETHERNET,
            )
    }
    check("network ethernet: flat word") {
        networkEthernetStatusWord(
            NetworkEthernetState.UNKNOWN,
        ) == "unknown" &&
            networkEthernetStatusWord(
                NetworkEthernetState.ETHERNET,
            ) == "ethernet" &&
            networkEthernetStatusWord(
                NetworkEthernetState.NOT_ETHERNET,
            ) == "not ethernet"
    }
    check("network ethernet: loop line") {
        networkEthernetLoopLine(
            NetworkEthernetState.UNKNOWN,
        ) == "" &&
            networkEthernetLoopLine(
                NetworkEthernetState.NOT_ETHERNET,
            ) == "" &&
            networkEthernetLoopLine(
                NetworkEthernetState.ETHERNET,
            ) == " — NETWORK ETHERNET"
    }
    check("network ethernet: initial read") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the network-local-network
        // read, before
        // first render.
        activity.contains(
            "NetworkEthernetState =\n" +
                "        NetworkEthernetState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkLocalNetworkRead()\n" +
                    "        // M6 step 961",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkEthernetRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network ethernet: resume, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkEthernetRead()") &&
            !activity.contains(
                "networkEthernetReceiver",
            )
    }
    check("network ethernet: status lines") {
        activity.contains(
            "\"Network ethernet: \" +",
        ) &&
            activity.contains(
                "networkEthernetStatusWord(",
            ) &&
            activity.contains(
                "networkEthernetLoopLine(",
            )
    }
    check("network ethernet: pure, ungated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "TRANSPORT_ETHERNET",
            )
    }
    check("network ethernet: absence no fault") {
        // Absence is the ordinary
        // Wi-Fi state: it must not speak
        // in-world and must not be
        // worded as a fault verdict.
        networkEthernetLoopLine(
            networkEthernetState(false),
        ) == "" &&
            networkEthernetStatusWord(
                networkEthernetState(false),
            ) != "fault" &&
            !networkEthernetIsNoted(
                networkEthernetState(false),
            )
    }
    check("network ethernet: own words") {
        networkEthernetLoopLine(
            NetworkEthernetState.ETHERNET,
        ) != networkEthernetLoopLine(
            NetworkEthernetState.NOT_ETHERNET,
        ) &&
            networkEthernetLoopLine(
                NetworkEthernetState.ETHERNET,
            ) != " — NETWORK FAULT" &&
            networkEthernetStatusWord(
                NetworkEthernetState.ETHERNET,
            ) != networkEthernetStatusWord(
                NetworkEthernetState.UNKNOWN,
            )
    }
    networkUsbStateChecks(seed)
}
