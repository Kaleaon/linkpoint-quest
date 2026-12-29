package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NETWORK_SIGNAL_WEAK_DBM
import app.linkpoint.quest.network.NetworkSignalState
import app.linkpoint.quest.network.networkSignalIsWarning
import app.linkpoint.quest.network.networkSignalLoopLine
import app.linkpoint.quest.network.networkSignalState
import app.linkpoint.quest.network.networkSignalStatusWord
import java.io.File

/**
 * ProbeHarness section 1021 (M6 step 967)
 * lives in its own file, like sections
 * 332-1019. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 965-966 claimed
 * the estimated first-hop
 * bandwidths; the radio strength
 * behind them was still unread
 * — nothing called
 * getSignalStrength. A plainly
 * weak reading names coverage-edge
 * fragility the estimates miss.
 * Honest shape: adequate is
 * ordinary and silent; only weak
 * speaks in-world; the unspecified
 * sentinel and implausible figures
 * are unknown, never weak. Fix:
 * read at create, re-read on
 * resume (no receiver), flat
 * status always names it, nothing
 * gated, reading rides step 923's
 * ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-SIGNAL-STATE.md.
 */
internal fun networkSignalStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkSignalState.kt",
    )

    // --- 1021. M6, network signal
    // state, step 967
    // (docs/M6-NETWORK-SIGNAL-STATE.md).
    check("network signal: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-SIGNAL-STATE.md",
        ).exists()
    }
    check("network signal: reads classify") {
        networkSignalState(
            NETWORK_SIGNAL_WEAK_DBM - 1,
        ) == NetworkSignalState.WEAK &&
            networkSignalState(
                NETWORK_SIGNAL_WEAK_DBM,
            ) == NetworkSignalState.NOT_WEAK &&
            networkSignalState(-40) ==
            NetworkSignalState.NOT_WEAK
    }
    check("network signal: unread is unknown") {
        networkSignalState(null) ==
            NetworkSignalState.UNKNOWN &&
            networkSignalState(0) ==
            NetworkSignalState.UNKNOWN &&
            networkSignalState(Int.MIN_VALUE) ==
            NetworkSignalState.UNKNOWN &&
            networkSignalState(null) !=
            NetworkSignalState.WEAK
    }
    check("network signal: warns only low") {
        !networkSignalIsWarning(
            NetworkSignalState.UNKNOWN,
        ) &&
            !networkSignalIsWarning(
                NetworkSignalState.NOT_WEAK,
            ) &&
            networkSignalIsWarning(
                NetworkSignalState.WEAK,
            )
    }
    check("network signal: flat word") {
        networkSignalStatusWord(
            NetworkSignalState.UNKNOWN,
        ) == "unknown" &&
            networkSignalStatusWord(
                NetworkSignalState.WEAK,
            ) == "weak signal" &&
            networkSignalStatusWord(
                NetworkSignalState.NOT_WEAK,
            ) == "signal ok"
    }
    check("network signal: loop line") {
        networkSignalLoopLine(
            NetworkSignalState.UNKNOWN,
        ) == "" &&
            networkSignalLoopLine(
                NetworkSignalState.NOT_WEAK,
            ) == "" &&
            networkSignalLoopLine(
                NetworkSignalState.WEAK,
            ) == " — NETWORK WEAK SIGNAL"
    }
    check("network signal: initial read") {
        activity.contains(
            "NetworkSignalState =\n" +
                "        NetworkSignalState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkUpstreamRead()\n" +
                    "        // M6 step 967",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkSignalRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network signal: resume, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkSignalRead()") &&
            !activity.contains(
                "networkSignalReceiver",
            )
    }
    check("network signal: status lines") {
        activity.contains(
            "\"Network signal: \" +",
        ) &&
            activity.contains(
                "networkSignalStatusWord(",
            ) &&
            activity.contains(
                "networkSignalLoopLine(",
            )
    }
    check("network signal: pure, ungated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "signalStrength",
            )
    }
    check("network signal: adequate no fault") {
        networkSignalLoopLine(
            networkSignalState(-40),
        ) == "" &&
            networkSignalStatusWord(
                networkSignalState(-40),
            ) != "fault" &&
            !networkSignalIsWarning(
                networkSignalState(-40),
            )
    }
    check("network signal: own words") {
        networkSignalLoopLine(
            NetworkSignalState.WEAK,
        ) != networkSignalLoopLine(
            NetworkSignalState.NOT_WEAK,
        ) &&
            networkSignalLoopLine(
                NetworkSignalState.WEAK,
            ) != " — NETWORK FAULT" &&
            networkSignalStatusWord(
                NetworkSignalState.WEAK,
            ) != networkSignalStatusWord(
                NetworkSignalState.UNKNOWN,
            )
    }
    networkMtuStateChecks(seed)
}
