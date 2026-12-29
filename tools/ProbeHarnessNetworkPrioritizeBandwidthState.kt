package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkPrioritizeBandwidthState
import app.linkpoint.quest.network.networkPrioritizeBandwidthIsNoted
import app.linkpoint.quest.network.networkPrioritizeBandwidthLoopLine
import app.linkpoint.quest.network.networkPrioritizeBandwidthState
import app.linkpoint.quest.network.networkPrioritizeBandwidthStatusWord
import java.io.File

/**
 * ProbeHarness section 1013 (M6 step 959)
 * lives in its own file, like sections
 * 332-1012. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-958 claimed
 * memory trim through network
 * prioritize latency; whether
 * the platform says the active
 * network prioritizes bandwidth
 * was still unclaimed — nothing
 * read
 * NET_CAPABILITY_PRIORITIZE_BANDWIDTH,
 * so a bandwidth-first link had
 * no word, distinct from
 * connectivity, network
 * congested (an observed
 * condition, not a priority
 * policy), network prioritize
 * latency (958), network
 * Wi-Fi P2P (957), network
 * internet,
 * network trusted, network
 * foreground, VPN / network
 * not-VPN, captive portal and
 * data saver. Its sibling
 * PRIORITIZE_LATENCY is a
 * different affirmation,
 * claimed by step 958. Honest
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
 * prioritize-bandwidth signal),
 * flat status always names it,
 * in-world line notes only a
 * present bandwidth-first
 * network, unknown never alarms
 * and is not
 * prioritize-bandwidth, nothing
 * gated, no network-changing
 * ask, reading rides step 923's
 * declared
 * ACCESS_NETWORK_STATE, no
 * manifest change.
 * Shell-owned, no SEAM, no wire.
 * Docs:
 * docs/M6-NETWORK-PRIORITIZE-BANDWIDTH-STATE.md.
 */
internal fun networkPrioritizeBandwidthStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkPrioritizeBandwidthState.kt",
    )

    // --- 1013. M6, network prioritize
    // bandwidth state, step 959
    // (docs/M6-NETWORK-PRIORITIZE-BANDWIDTH-STATE.md).
    check("network prioritize bandwidth: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-PRIORITIZE-BANDWIDTH-STATE.md",
        ).exists()
    }
    check("network prioritize bandwidth: reads classify") {
        networkPrioritizeBandwidthState(true) ==
            NetworkPrioritizeBandwidthState.PRIORITIZE_BANDWIDTH &&
            networkPrioritizeBandwidthState(false) ==
            NetworkPrioritizeBandwidthState.NOT_PRIORITIZE_BANDWIDTH
    }
    check("network prioritize bandwidth: unread is unknown") {
        networkPrioritizeBandwidthState(null) ==
            NetworkPrioritizeBandwidthState.UNKNOWN &&
            networkPrioritizeBandwidthState(null) !=
            NetworkPrioritizeBandwidthState.PRIORITIZE_BANDWIDTH
    }
    check("network prioritize bandwidth: noted only present") {
        !networkPrioritizeBandwidthIsNoted(
            NetworkPrioritizeBandwidthState.UNKNOWN,
        ) &&
            !networkPrioritizeBandwidthIsNoted(
                NetworkPrioritizeBandwidthState.NOT_PRIORITIZE_BANDWIDTH,
            ) &&
            networkPrioritizeBandwidthIsNoted(
                NetworkPrioritizeBandwidthState.PRIORITIZE_BANDWIDTH,
            )
    }
    check("network prioritize bandwidth: flat word") {
        networkPrioritizeBandwidthStatusWord(
            NetworkPrioritizeBandwidthState.UNKNOWN,
        ) == "unknown" &&
            networkPrioritizeBandwidthStatusWord(
                NetworkPrioritizeBandwidthState.PRIORITIZE_BANDWIDTH,
            ) == "prioritize bandwidth" &&
            networkPrioritizeBandwidthStatusWord(
                NetworkPrioritizeBandwidthState.NOT_PRIORITIZE_BANDWIDTH,
            ) == "not prioritize bandwidth"
    }
    check("network prioritize bandwidth: loop line") {
        networkPrioritizeBandwidthLoopLine(
            NetworkPrioritizeBandwidthState.UNKNOWN,
        ) == "" &&
            networkPrioritizeBandwidthLoopLine(
                NetworkPrioritizeBandwidthState.NOT_PRIORITIZE_BANDWIDTH,
            ) == "" &&
            networkPrioritizeBandwidthLoopLine(
                NetworkPrioritizeBandwidthState.PRIORITIZE_BANDWIDTH,
            ) == " — NETWORK PRIORITIZE BANDWIDTH"
    }
    check("network prioritize bandwidth: initial read") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the network-prioritize-
        // latency read, before
        // first render.
        activity.contains(
            "NetworkPrioritizeBandwidthState =\n" +
                "        NetworkPrioritizeBandwidthState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkPrioritizeLatencyRead()\n" +
                    "        // M6 step 959",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkPrioritizeBandwidthRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network prioritize bandwidth: resume, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkPrioritizeBandwidthRead()") &&
            !activity.contains(
                "networkPrioritizeBandwidthReceiver",
            )
    }
    check("network prioritize bandwidth: status lines") {
        activity.contains(
            "\"Network prioritize bandwidth: \" +",
        ) &&
            activity.contains(
                "networkPrioritizeBandwidthStatusWord(",
            ) &&
            activity.contains(
                "networkPrioritizeBandwidthLoopLine(",
            )
    }
    check("network prioritize bandwidth: pure, ungated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "NET_CAPABILITY_PRIORITIZE_BANDWIDTH",
            )
    }
    check("network prioritize bandwidth: absence no fault") {
        // Absence is the ordinary
        // state: it must not speak
        // in-world and must not be
        // worded as a fault verdict.
        networkPrioritizeBandwidthLoopLine(
            networkPrioritizeBandwidthState(false),
        ) == "" &&
            networkPrioritizeBandwidthStatusWord(
                networkPrioritizeBandwidthState(false),
            ) != "fault" &&
            !networkPrioritizeBandwidthIsNoted(
                networkPrioritizeBandwidthState(false),
            )
    }
    check("network prioritize bandwidth: own words") {
        networkPrioritizeBandwidthLoopLine(
            NetworkPrioritizeBandwidthState.PRIORITIZE_BANDWIDTH,
        ) != networkPrioritizeBandwidthLoopLine(
            NetworkPrioritizeBandwidthState.NOT_PRIORITIZE_BANDWIDTH,
        ) &&
            networkPrioritizeBandwidthLoopLine(
                NetworkPrioritizeBandwidthState.PRIORITIZE_BANDWIDTH,
            ) != " — NETWORK FAULT" &&
            networkPrioritizeBandwidthStatusWord(
                NetworkPrioritizeBandwidthState.PRIORITIZE_BANDWIDTH,
            ) != networkPrioritizeBandwidthStatusWord(
                NetworkPrioritizeBandwidthState.UNKNOWN,
            )
    }
    networkLocalNetworkStateChecks(seed)
}
