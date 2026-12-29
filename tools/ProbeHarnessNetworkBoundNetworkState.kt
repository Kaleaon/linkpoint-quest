package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkBoundNetworkState
import app.linkpoint.quest.network.networkBoundNetworkIsNoted
import app.linkpoint.quest.network.networkBoundNetworkLoopLine
import app.linkpoint.quest.network.networkBoundNetworkState
import app.linkpoint.quest.network.networkBoundNetworkStatusWord
import java.io.File

/**
 * ProbeHarness section 1034 (M6 step 980)
 * lives in its own file, like sections
 * 332-1033. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 979 read whether
 * the default network is
 * active; whether this process
 * is bound to a network was
 * still unread — nothing read
 * boundNetworkForProcess.
 * Honest shape: only presence
 * is read, never the Network
 * object or handle (since API
 * 23, below minSdk 29, no
 * guard); bound and unbound
 * are both ordinary and
 * silent; unread is unknown,
 * never unbound.
 * Fix: read at create, re-read
 * on resume (no receiver),
 * flat status always names
 * it, nothing gated, reading
 * rides step 923's
 * ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-BOUND-NETWORK-STATE.md.
 */
internal fun networkBoundNetworkStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkBoundNetworkState.kt",
    )

    // --- 1034. M6, network bound-network
    // state, step 980
    // (docs/M6-NETWORK-BOUND-NETWORK-STATE.md).
    check("network bound: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-BOUND-NETWORK-STATE.md",
        ).exists()
    }
    check("network bound: reads classify") {
        networkBoundNetworkState(true) ==
            NetworkBoundNetworkState.BOUND &&
            networkBoundNetworkState(false) ==
            NetworkBoundNetworkState.UNBOUND
    }
    check("network bound: unread unknown") {
        networkBoundNetworkState(null) ==
            NetworkBoundNetworkState.UNKNOWN &&
            networkBoundNetworkState(null) !=
            NetworkBoundNetworkState.UNBOUND
    }
    check("network bound: noted never") {
        !networkBoundNetworkIsNoted(
            NetworkBoundNetworkState.UNKNOWN,
        ) &&
            !networkBoundNetworkIsNoted(
                NetworkBoundNetworkState.BOUND,
            ) &&
            !networkBoundNetworkIsNoted(
                NetworkBoundNetworkState.UNBOUND,
            )
    }
    check("network bound: flat word") {
        networkBoundNetworkStatusWord(
            NetworkBoundNetworkState.UNKNOWN,
        ) == "unknown" &&
            networkBoundNetworkStatusWord(
                NetworkBoundNetworkState.BOUND,
            ) == "bound" &&
            networkBoundNetworkStatusWord(
                NetworkBoundNetworkState.UNBOUND,
            ) == "unbound"
    }
    check("network bound: loop line") {
        networkBoundNetworkLoopLine(
            NetworkBoundNetworkState.UNKNOWN,
        ) == "" &&
            networkBoundNetworkLoopLine(
                NetworkBoundNetworkState.BOUND,
            ) == "" &&
            networkBoundNetworkLoopLine(
                NetworkBoundNetworkState.UNBOUND,
            ) == ""
    }
    check("network bound: initial read") {
        activity.contains(
            "NetworkBoundNetworkState =\n" +
                "        NetworkBoundNetworkState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkDefaultActiveRead()\n" +
                    "        // M6 step 980",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkBoundNetworkRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network bound: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkBoundNetworkRead()",
        ) &&
            !activity.contains(
                "networkBoundNetworkReceiver",
            )
    }
    check("network bound: status lines") {
        activity.contains(
            "\"Network bound: \" +",
        ) &&
            activity.contains(
                "networkBoundNetworkStatusWord(",
            ) &&
            activity.contains(
                "networkBoundNetworkLoopLine(",
            )
    }
    check("network bound: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "cm.boundNetworkForProcess != null",
            )
    }
    check("network bound: unbound no fault") {
        networkBoundNetworkLoopLine(
            networkBoundNetworkState(false),
        ) == "" &&
            networkBoundNetworkStatusWord(
                networkBoundNetworkState(false),
            ) != "fault" &&
            !networkBoundNetworkIsNoted(
                networkBoundNetworkState(false),
            )
    }
    check("network bound: own words") {
        networkBoundNetworkStatusWord(
            NetworkBoundNetworkState.BOUND,
        ) != networkBoundNetworkStatusWord(
            NetworkBoundNetworkState.UNBOUND,
        ) &&
            networkBoundNetworkLoopLine(
                NetworkBoundNetworkState.BOUND,
            ) != " — NETWORK FAULT" &&
            networkBoundNetworkStatusWord(
                NetworkBoundNetworkState.BOUND,
            ) != networkBoundNetworkStatusWord(
                NetworkBoundNetworkState.UNKNOWN,
            )
    }
    networkAllNetworksStateChecks(seed)
}
