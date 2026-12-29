package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkPrioritizeLatencyState
import app.linkpoint.quest.network.networkPrioritizeLatencyIsNoted
import app.linkpoint.quest.network.networkPrioritizeLatencyLoopLine
import app.linkpoint.quest.network.networkPrioritizeLatencyState
import app.linkpoint.quest.network.networkPrioritizeLatencyStatusWord
import java.io.File

/**
 * ProbeHarness section 1012 (M6 step 958)
 * lives in its own file, like sections
 * 332-1011. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-957 claimed
 * memory trim through network
 * Wi-Fi P2P; whether the
 * platform says the active
 * network prioritizes latency
 * was still unclaimed — nothing
 * read
 * NET_CAPABILITY_PRIORITIZE_LATENCY,
 * so a latency-first link had
 * no word, distinct from
 * connectivity, network
 * congested (an observed
 * condition, not a priority
 * policy), network Wi-Fi P2P
 * (957), network internet,
 * network trusted, network
 * foreground, VPN / network
 * not-VPN, captive portal and
 * data saver. Its sibling
 * PRIORITIZE_BANDWIDTH is a
 * different affirmation and is
 * not claimed here. Honest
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
 * prioritize-latency signal),
 * flat status always names it,
 * in-world line notes only a
 * present latency-first
 * network, unknown never alarms
 * and is not
 * prioritize-latency, nothing
 * gated, no network-changing
 * ask, reading rides step 923's
 * declared
 * ACCESS_NETWORK_STATE, no
 * manifest change.
 * Shell-owned, no SEAM, no wire.
 * Docs:
 * docs/M6-NETWORK-PRIORITIZE-LATENCY-STATE.md.
 */
internal fun networkPrioritizeLatencyStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkPrioritizeLatencyState.kt",
    )

    // --- 1012. M6, network prioritize
    // latency state, step 958
    // (docs/M6-NETWORK-PRIORITIZE-LATENCY-STATE.md).
    check("network prioritize latency: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-PRIORITIZE-LATENCY-STATE.md",
        ).exists()
    }
    check("network prioritize latency: reads classify") {
        networkPrioritizeLatencyState(true) ==
            NetworkPrioritizeLatencyState.PRIORITIZE_LATENCY &&
            networkPrioritizeLatencyState(false) ==
            NetworkPrioritizeLatencyState.NOT_PRIORITIZE_LATENCY
    }
    check("network prioritize latency: unread is unknown") {
        networkPrioritizeLatencyState(null) ==
            NetworkPrioritizeLatencyState.UNKNOWN &&
            networkPrioritizeLatencyState(null) !=
            NetworkPrioritizeLatencyState.PRIORITIZE_LATENCY
    }
    check("network prioritize latency: noted only present") {
        !networkPrioritizeLatencyIsNoted(
            NetworkPrioritizeLatencyState.UNKNOWN,
        ) &&
            !networkPrioritizeLatencyIsNoted(
                NetworkPrioritizeLatencyState.NOT_PRIORITIZE_LATENCY,
            ) &&
            networkPrioritizeLatencyIsNoted(
                NetworkPrioritizeLatencyState.PRIORITIZE_LATENCY,
            )
    }
    check("network prioritize latency: flat word") {
        networkPrioritizeLatencyStatusWord(
            NetworkPrioritizeLatencyState.UNKNOWN,
        ) == "unknown" &&
            networkPrioritizeLatencyStatusWord(
                NetworkPrioritizeLatencyState.PRIORITIZE_LATENCY,
            ) == "prioritize latency" &&
            networkPrioritizeLatencyStatusWord(
                NetworkPrioritizeLatencyState.NOT_PRIORITIZE_LATENCY,
            ) == "not prioritize latency"
    }
    check("network prioritize latency: loop line") {
        networkPrioritizeLatencyLoopLine(
            NetworkPrioritizeLatencyState.UNKNOWN,
        ) == "" &&
            networkPrioritizeLatencyLoopLine(
                NetworkPrioritizeLatencyState.NOT_PRIORITIZE_LATENCY,
            ) == "" &&
            networkPrioritizeLatencyLoopLine(
                NetworkPrioritizeLatencyState.PRIORITIZE_LATENCY,
            ) == " — NETWORK PRIORITIZE LATENCY"
    }
    check("network prioritize latency: initial read") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the network-Wi-Fi-P2P
        // read, before first render.
        activity.contains(
            "NetworkPrioritizeLatencyState =\n" +
                "        NetworkPrioritizeLatencyState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkWifiP2pRead()\n" +
                    "        // M6 step 958",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkPrioritizeLatencyRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network prioritize latency: resume, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkPrioritizeLatencyRead()") &&
            !activity.contains(
                "networkPrioritizeLatencyReceiver",
            )
    }
    check("network prioritize latency: status lines") {
        activity.contains(
            "\"Network prioritize latency: \" +",
        ) &&
            activity.contains(
                "networkPrioritizeLatencyStatusWord(",
            ) &&
            activity.contains(
                "networkPrioritizeLatencyLoopLine(",
            )
    }
    check("network prioritize latency: pure, ungated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "NET_CAPABILITY_PRIORITIZE_LATENCY",
            )
    }
    check("network prioritize latency: absence no fault") {
        // Absence is the ordinary
        // state: it must not speak
        // in-world and must not be
        // worded as a fault verdict.
        networkPrioritizeLatencyLoopLine(
            networkPrioritizeLatencyState(false),
        ) == "" &&
            networkPrioritizeLatencyStatusWord(
                networkPrioritizeLatencyState(false),
            ) != "fault" &&
            !networkPrioritizeLatencyIsNoted(
                networkPrioritizeLatencyState(false),
            )
    }
    check("network prioritize latency: own words") {
        networkPrioritizeLatencyLoopLine(
            NetworkPrioritizeLatencyState.PRIORITIZE_LATENCY,
        ) != networkPrioritizeLatencyLoopLine(
            NetworkPrioritizeLatencyState.NOT_PRIORITIZE_LATENCY,
        ) &&
            networkPrioritizeLatencyLoopLine(
                NetworkPrioritizeLatencyState.PRIORITIZE_LATENCY,
            ) != " — NETWORK FAULT" &&
            networkPrioritizeLatencyStatusWord(
                NetworkPrioritizeLatencyState.PRIORITIZE_LATENCY,
            ) != networkPrioritizeLatencyStatusWord(
                NetworkPrioritizeLatencyState.UNKNOWN,
            )
    }
    networkPrioritizeBandwidthStateChecks(seed)
}
