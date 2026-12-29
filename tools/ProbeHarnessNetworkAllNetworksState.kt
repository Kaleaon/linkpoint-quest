package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkAllNetworksState
import app.linkpoint.quest.network.networkAllNetworksIsWarning
import app.linkpoint.quest.network.networkAllNetworksLoopLine
import app.linkpoint.quest.network.networkAllNetworksState
import app.linkpoint.quest.network.networkAllNetworksStatusWord
import java.io.File

/**
 * ProbeHarness section 1035 (M6 step 981)
 * lives in its own file, like sections
 * 332-1034. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 980 read whether
 * this process is bound to a
 * network; whether the device
 * has any network at all was
 * still unread — nothing read
 * allNetworks.
 * Honest shape: only the count
 * is read, never any Network
 * object or handle (since API
 * 21, deprecated API 31, still
 * answers a one-shot count);
 * zero warns in-world, one or
 * more ordinary and silent;
 * unread/negative unknown,
 * never none.
 * Fix: read at create, re-read
 * on resume (no receiver),
 * flat status always names
 * it, nothing gated, reading
 * rides step 923's
 * ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-ALL-NETWORKS-STATE.md.
 */
internal fun networkAllNetworksStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkAllNetworksState.kt",
    )

    // --- 1035. M6, network all-networks
    // state, step 981
    // (docs/M6-NETWORK-ALL-NETWORKS-STATE.md).
    check("network all: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-ALL-NETWORKS-STATE.md",
        ).exists()
    }
    check("network all: reads classify") {
        networkAllNetworksState(1) ==
            NetworkAllNetworksState.HAS_NETWORK &&
            networkAllNetworksState(3) ==
            NetworkAllNetworksState.HAS_NETWORK &&
            networkAllNetworksState(0) ==
            NetworkAllNetworksState.NO_NETWORK
    }
    check("network all: unread unknown") {
        networkAllNetworksState(null) ==
            NetworkAllNetworksState.UNKNOWN &&
            networkAllNetworksState(-1) ==
            NetworkAllNetworksState.UNKNOWN &&
            networkAllNetworksState(null) !=
            NetworkAllNetworksState.NO_NETWORK
    }
    check("network all: warning only none") {
        !networkAllNetworksIsWarning(
            NetworkAllNetworksState.UNKNOWN,
        ) &&
            !networkAllNetworksIsWarning(
                NetworkAllNetworksState.HAS_NETWORK,
            ) &&
            networkAllNetworksIsWarning(
                NetworkAllNetworksState.NO_NETWORK,
            )
    }
    check("network all: flat word") {
        networkAllNetworksStatusWord(
            NetworkAllNetworksState.UNKNOWN,
        ) == "unknown" &&
            networkAllNetworksStatusWord(
                NetworkAllNetworksState.HAS_NETWORK,
            ) == "has network" &&
            networkAllNetworksStatusWord(
                NetworkAllNetworksState.NO_NETWORK,
            ) == "no network"
    }
    check("network all: loop line") {
        networkAllNetworksLoopLine(
            NetworkAllNetworksState.UNKNOWN,
        ) == "" &&
            networkAllNetworksLoopLine(
                NetworkAllNetworksState.HAS_NETWORK,
            ) == "" &&
            networkAllNetworksLoopLine(
                NetworkAllNetworksState.NO_NETWORK,
            ) == " — NETWORK NONE"
    }
    check("network all: initial read") {
        activity.contains(
            "NetworkAllNetworksState =\n" +
                "        NetworkAllNetworksState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkBoundNetworkRead()\n" +
                    "        // M6 step 981",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkAllNetworksRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network all: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkAllNetworksRead()",
        ) &&
            !activity.contains(
                "networkAllNetworksReceiver",
            )
    }
    check("network all: status lines") {
        activity.contains(
            "\"Network all: \" +",
        ) &&
            activity.contains(
                "networkAllNetworksStatusWord(",
            ) &&
            activity.contains(
                "networkAllNetworksLoopLine(",
            )
    }
    check("network all: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "cm.allNetworks.size",
            )
    }
    check("network all: none warns, has silent") {
        networkAllNetworksLoopLine(
            networkAllNetworksState(0),
        ) == " — NETWORK NONE" &&
            networkAllNetworksLoopLine(
                networkAllNetworksState(2),
            ) == "" &&
            networkAllNetworksIsWarning(
                networkAllNetworksState(0),
            )
    }
    check("network all: own words") {
        networkAllNetworksStatusWord(
            NetworkAllNetworksState.HAS_NETWORK,
        ) != networkAllNetworksStatusWord(
            NetworkAllNetworksState.NO_NETWORK,
        ) &&
            networkAllNetworksLoopLine(
                NetworkAllNetworksState.HAS_NETWORK,
            ) != " — NETWORK NONE" &&
            networkAllNetworksStatusWord(
                NetworkAllNetworksState.HAS_NETWORK,
            ) != networkAllNetworksStatusWord(
                NetworkAllNetworksState.UNKNOWN,
            )
    }
    networkDefaultProxyStateChecks(seed)
}
