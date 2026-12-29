package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkLocalNetworkState
import app.linkpoint.quest.network.networkLocalNetworkIsNoted
import app.linkpoint.quest.network.networkLocalNetworkLoopLine
import app.linkpoint.quest.network.networkLocalNetworkState
import app.linkpoint.quest.network.networkLocalNetworkStatusWord
import java.io.File

/**
 * ProbeHarness section 1014 (M6 step 960)
 * lives in its own file, like sections
 * 332-1013. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-959 claimed
 * memory trim through network
 * prioritize bandwidth; whether
 * the platform says the active
 * network is local-network-only
 * was still unclaimed — nothing
 * read
 * NET_CAPABILITY_LOCAL_NETWORK,
 * so a LAN-only link (relevant
 * to LAN OpenSim / local grid
 * hosting) had no word, distinct from
 * connectivity, network
 * congested (an observed
 * condition), network prioritize
 * bandwidth (959), network prioritize
 * latency (958), network
 * Wi-Fi P2P (957), network
 * internet,
 * network trusted, network
 * foreground, VPN / network
 * not-VPN, captive portal and
 * data saver. Remaining
 * unclaimed public capabilities
 * are carrier/telephony words
 * and NOT_ROAMING (no cellular
 * radio), passed over. Honest
 * shape: absence is the normal
 * state and proves nothing
 * wrong, so it never warns;
 * only presence speaks in-world,
 * as a positive note.
 * Fix: read at create, re-read
 * on resume (no receiver — the
 * family's only broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and not a
 * local-network signal),
 * flat status always names it,
 * in-world line notes only a
 * present local-network-only
 * network, unknown never alarms
 * and is not
 * local-network, nothing
 * gated, no network-changing
 * ask, reading rides step 923's
 * declared
 * ACCESS_NETWORK_STATE, no
 * manifest change.
 * Shell-owned, no SEAM, no wire.
 * Docs:
 * docs/M6-NETWORK-LOCAL-NETWORK-STATE.md.
 */
internal fun networkLocalNetworkStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkLocalNetworkState.kt",
    )

    // --- 1014. M6, network local
    // network state, step 960
    // (docs/M6-NETWORK-LOCAL-NETWORK-STATE.md).
    check("network local network: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-LOCAL-NETWORK-STATE.md",
        ).exists()
    }
    check("network local network: reads classify") {
        networkLocalNetworkState(true) ==
            NetworkLocalNetworkState.LOCAL_NETWORK &&
            networkLocalNetworkState(false) ==
            NetworkLocalNetworkState.NOT_LOCAL_NETWORK
    }
    check("network local network: unread is unknown") {
        networkLocalNetworkState(null) ==
            NetworkLocalNetworkState.UNKNOWN &&
            networkLocalNetworkState(null) !=
            NetworkLocalNetworkState.LOCAL_NETWORK
    }
    check("network local network: noted only present") {
        !networkLocalNetworkIsNoted(
            NetworkLocalNetworkState.UNKNOWN,
        ) &&
            !networkLocalNetworkIsNoted(
                NetworkLocalNetworkState.NOT_LOCAL_NETWORK,
            ) &&
            networkLocalNetworkIsNoted(
                NetworkLocalNetworkState.LOCAL_NETWORK,
            )
    }
    check("network local network: flat word") {
        networkLocalNetworkStatusWord(
            NetworkLocalNetworkState.UNKNOWN,
        ) == "unknown" &&
            networkLocalNetworkStatusWord(
                NetworkLocalNetworkState.LOCAL_NETWORK,
            ) == "local network" &&
            networkLocalNetworkStatusWord(
                NetworkLocalNetworkState.NOT_LOCAL_NETWORK,
            ) == "not local network"
    }
    check("network local network: loop line") {
        networkLocalNetworkLoopLine(
            NetworkLocalNetworkState.UNKNOWN,
        ) == "" &&
            networkLocalNetworkLoopLine(
                NetworkLocalNetworkState.NOT_LOCAL_NETWORK,
            ) == "" &&
            networkLocalNetworkLoopLine(
                NetworkLocalNetworkState.LOCAL_NETWORK,
            ) == " — NETWORK LOCAL NETWORK"
    }
    check("network local network: initial read") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the network-prioritize-
        // bandwidth read, before
        // first render.
        activity.contains(
            "NetworkLocalNetworkState =\n" +
                "        NetworkLocalNetworkState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkPrioritizeBandwidthRead()\n" +
                    "        // M6 step 960",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkLocalNetworkRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network local network: resume, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkLocalNetworkRead()") &&
            !activity.contains(
                "networkLocalNetworkReceiver",
            )
    }
    check("network local network: status lines") {
        activity.contains(
            "\"Network local network: \" +",
        ) &&
            activity.contains(
                "networkLocalNetworkStatusWord(",
            ) &&
            activity.contains(
                "networkLocalNetworkLoopLine(",
            )
    }
    check("network local network: pure, ungated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "NET_CAPABILITY_LOCAL_NETWORK",
            )
    }
    check("network local network: absence no fault") {
        // Absence is the ordinary
        // state: it must not speak
        // in-world and must not be
        // worded as a fault verdict.
        networkLocalNetworkLoopLine(
            networkLocalNetworkState(false),
        ) == "" &&
            networkLocalNetworkStatusWord(
                networkLocalNetworkState(false),
            ) != "fault" &&
            !networkLocalNetworkIsNoted(
                networkLocalNetworkState(false),
            )
    }
    check("network local network: own words") {
        networkLocalNetworkLoopLine(
            NetworkLocalNetworkState.LOCAL_NETWORK,
        ) != networkLocalNetworkLoopLine(
            NetworkLocalNetworkState.NOT_LOCAL_NETWORK,
        ) &&
            networkLocalNetworkLoopLine(
                NetworkLocalNetworkState.LOCAL_NETWORK,
            ) != " — NETWORK FAULT" &&
            networkLocalNetworkStatusWord(
                NetworkLocalNetworkState.LOCAL_NETWORK,
            ) != networkLocalNetworkStatusWord(
                NetworkLocalNetworkState.UNKNOWN,
            )
    }
    networkEthernetStateChecks(seed)
}
