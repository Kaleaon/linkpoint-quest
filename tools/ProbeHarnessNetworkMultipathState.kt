package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkMultipathState
import app.linkpoint.quest.network.networkMultipathIsNoted
import app.linkpoint.quest.network.networkMultipathLoopLine
import app.linkpoint.quest.network.networkMultipathState
import app.linkpoint.quest.network.networkMultipathStatusWord
import java.io.File

/**
 * ProbeHarness section 1037 (M6 step 983)
 * lives in its own file, like sections
 * 332-1036. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 982 read whether
 * a default proxy is configured;
 * the active network's
 * multipath preference was
 * still unread — nothing read
 * getMultipathPreference.
 * Honest shape: the bitmask is
 * classified whole (handover 1,
 * reliability 2, performance 4,
 * since API 26, below minSdk
 * 29, no guard); combinations
 * keep every bit; no active
 * network or unknown bits read
 * unknown, never none; no state
 * speaks in-world.
 * Fix: read at create, re-read
 * on resume (no receiver),
 * flat status always names
 * it, nothing gated, reading
 * rides step 923's
 * ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-MULTIPATH-STATE.md.
 */
internal fun networkMultipathStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkMultipathState.kt",
    )

    // --- 1037. M6, network multipath
    // state, step 983
    // (docs/M6-NETWORK-MULTIPATH-STATE.md).
    check("network multipath: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-MULTIPATH-STATE.md",
        ).exists()
    }
    check("network multipath: reads classify") {
        networkMultipathState(0) ==
            NetworkMultipathState.NONE &&
            networkMultipathState(1) ==
            NetworkMultipathState.HANDOVER &&
            networkMultipathState(2) ==
            NetworkMultipathState.RELIABILITY &&
            networkMultipathState(4) ==
            NetworkMultipathState.PERFORMANCE
    }
    check("network multipath: combinations") {
        networkMultipathState(3) ==
            NetworkMultipathState.HANDOVER_RELIABILITY &&
            networkMultipathState(5) ==
            NetworkMultipathState.HANDOVER_PERFORMANCE &&
            networkMultipathState(6) ==
            NetworkMultipathState.RELIABILITY_PERFORMANCE &&
            networkMultipathState(7) ==
            NetworkMultipathState.ALL
    }
    check("network multipath: unread unknown") {
        networkMultipathState(null) ==
            NetworkMultipathState.UNKNOWN &&
            networkMultipathState(null) !=
            NetworkMultipathState.NONE &&
            networkMultipathState(8) ==
            NetworkMultipathState.UNKNOWN &&
            networkMultipathState(-1) ==
            NetworkMultipathState.UNKNOWN
    }
    check("network multipath: none noted") {
        NetworkMultipathState.entries.none {
            networkMultipathIsNoted(it)
        }
    }
    check("network multipath: flat word") {
        networkMultipathStatusWord(
            NetworkMultipathState.UNKNOWN,
        ) == "unknown" &&
            networkMultipathStatusWord(
                NetworkMultipathState.NONE,
            ) == "none" &&
            networkMultipathStatusWord(
                NetworkMultipathState.ALL,
            ) == "handover+reliability+performance"
    }
    check("network multipath: loop line") {
        NetworkMultipathState.entries.all {
            networkMultipathLoopLine(it) == ""
        }
    }
    check("network multipath: initial read") {
        activity.contains(
            "NetworkMultipathState =\n" +
                "        NetworkMultipathState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkDefaultProxyRead()\n" +
                    "        // M6 step 983",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkMultipathRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network multipath: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkMultipathRead()",
        ) &&
            !activity.contains(
                "networkMultipathReceiver",
            )
    }
    check("network multipath: status lines") {
        activity.contains(
            "\"Network multipath: \" +",
        ) &&
            activity.contains(
                "networkMultipathStatusWord(",
            ) &&
            activity.contains(
                "networkMultipathLoopLine(",
            )
    }
    check("network multipath: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "cm.getMultipathPreference(network)",
            )
    }
    check("network multipath: own words") {
        NetworkMultipathState.entries
            .map { networkMultipathStatusWord(it) }
            .distinct().size ==
            NetworkMultipathState.entries.size
    }
    dataSaverConstantsFixChecks(seed)
}
