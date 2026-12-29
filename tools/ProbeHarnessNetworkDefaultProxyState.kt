package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkDefaultProxyState
import app.linkpoint.quest.network.networkDefaultProxyIsNoted
import app.linkpoint.quest.network.networkDefaultProxyLoopLine
import app.linkpoint.quest.network.networkDefaultProxyState
import app.linkpoint.quest.network.networkDefaultProxyStatusWord
import java.io.File

/**
 * ProbeHarness section 1036 (M6 step 982)
 * lives in its own file, like sections
 * 332-1035. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 981 read whether
 * the device has any network
 * at all; whether a default
 * proxy is configured was
 * still unread — nothing read
 * defaultProxy (step 971 read
 * the active network's
 * httpProxy, a different
 * surface).
 * Honest shape: only presence
 * is read, never the ProxyInfo
 * object, host, port, or
 * exclusions (since API 23,
 * below minSdk 29, no guard);
 * neither state speaks
 * in-world; unread unknown,
 * never absent.
 * Fix: read at create, re-read
 * on resume (no receiver),
 * flat status always names
 * it, nothing gated, reading
 * rides step 923's
 * ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-DEFAULT-PROXY-STATE.md.
 */
internal fun networkDefaultProxyStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkDefaultProxyState.kt",
    )

    // --- 1036. M6, network default-proxy
    // state, step 982
    // (docs/M6-NETWORK-DEFAULT-PROXY-STATE.md).
    check("network default proxy: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-DEFAULT-PROXY-STATE.md",
        ).exists()
    }
    check("network default proxy: reads classify") {
        networkDefaultProxyState(true) ==
            NetworkDefaultProxyState.PRESENT &&
            networkDefaultProxyState(false) ==
            NetworkDefaultProxyState.ABSENT
    }
    check("network default proxy: unread unknown") {
        networkDefaultProxyState(null) ==
            NetworkDefaultProxyState.UNKNOWN &&
            networkDefaultProxyState(null) !=
            NetworkDefaultProxyState.ABSENT
    }
    check("network default proxy: neither noted") {
        !networkDefaultProxyIsNoted(
            NetworkDefaultProxyState.UNKNOWN,
        ) &&
            !networkDefaultProxyIsNoted(
                NetworkDefaultProxyState.PRESENT,
            ) &&
            !networkDefaultProxyIsNoted(
                NetworkDefaultProxyState.ABSENT,
            )
    }
    check("network default proxy: flat word") {
        networkDefaultProxyStatusWord(
            NetworkDefaultProxyState.UNKNOWN,
        ) == "unknown" &&
            networkDefaultProxyStatusWord(
                NetworkDefaultProxyState.PRESENT,
            ) == "present" &&
            networkDefaultProxyStatusWord(
                NetworkDefaultProxyState.ABSENT,
            ) == "absent"
    }
    check("network default proxy: loop line") {
        networkDefaultProxyLoopLine(
            NetworkDefaultProxyState.UNKNOWN,
        ) == "" &&
            networkDefaultProxyLoopLine(
                NetworkDefaultProxyState.PRESENT,
            ) == "" &&
            networkDefaultProxyLoopLine(
                NetworkDefaultProxyState.ABSENT,
            ) == ""
    }
    check("network default proxy: initial read") {
        activity.contains(
            "NetworkDefaultProxyState =\n" +
                "        NetworkDefaultProxyState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkAllNetworksRead()\n" +
                    "        // M6 step 982",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkDefaultProxyRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network default proxy: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkDefaultProxyRead()",
        ) &&
            !activity.contains(
                "networkDefaultProxyReceiver",
            )
    }
    check("network default proxy: status lines") {
        activity.contains(
            "\"Network default proxy: \" +",
        ) &&
            activity.contains(
                "networkDefaultProxyStatusWord(",
            ) &&
            activity.contains(
                "networkDefaultProxyLoopLine(",
            )
    }
    check("network default proxy: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "cm.defaultProxy != null",
            )
    }
    check("network default proxy: both silent") {
        networkDefaultProxyLoopLine(
            networkDefaultProxyState(true),
        ) == "" &&
            networkDefaultProxyLoopLine(
                networkDefaultProxyState(false),
            ) == "" &&
            !networkDefaultProxyIsNoted(
                networkDefaultProxyState(true),
            )
    }
    check("network default proxy: own words") {
        networkDefaultProxyStatusWord(
            NetworkDefaultProxyState.PRESENT,
        ) != networkDefaultProxyStatusWord(
            NetworkDefaultProxyState.ABSENT,
        ) &&
            networkDefaultProxyStatusWord(
                NetworkDefaultProxyState.PRESENT,
            ) != networkDefaultProxyStatusWord(
                NetworkDefaultProxyState.UNKNOWN,
            ) &&
            networkDefaultProxyStatusWord(
                NetworkDefaultProxyState.ABSENT,
            ) != networkDefaultProxyStatusWord(
                NetworkDefaultProxyState.UNKNOWN,
            )
    }
    networkMultipathStateChecks(seed)
}
