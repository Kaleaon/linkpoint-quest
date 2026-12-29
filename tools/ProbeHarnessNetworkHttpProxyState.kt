package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkHttpProxyState
import app.linkpoint.quest.network.networkHttpProxyIsWarning
import app.linkpoint.quest.network.networkHttpProxyLoopLine
import app.linkpoint.quest.network.networkHttpProxyState
import app.linkpoint.quest.network.networkHttpProxyStatusWord
import java.io.File

/**
 * ProbeHarness section 1025 (M6 step 971)
 * lives in its own file, like sections
 * 332-1024. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 970 claimed
 * private DNS; whether the
 * link carries an HTTP proxy
 * was still unread — nothing
 * called getHttpProxy. Honest
 * shape: only presence is
 * read, never host or port;
 * present warns; absent is
 * ordinary and silent; unread
 * is unknown, never absent.
 * Fix: read at
 * create, re-read on resume
 * (no receiver), flat status
 * always names it, nothing
 * gated, reading rides step
 * 923's ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-HTTP-PROXY-STATE.md.
 */
internal fun networkHttpProxyStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkHttpProxyState.kt",
    )

    // --- 1025. M6, network http
    // proxy state, step 971
    // (docs/M6-NETWORK-HTTP-PROXY-STATE.md).
    check("network http proxy: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-HTTP-PROXY-STATE.md",
        ).exists()
    }
    check("network http proxy: reads classify") {
        networkHttpProxyState(true) ==
            NetworkHttpProxyState.PRESENT &&
            networkHttpProxyState(false) ==
            NetworkHttpProxyState.ABSENT
    }
    check("network http proxy: unread unknown") {
        networkHttpProxyState(null) ==
            NetworkHttpProxyState.UNKNOWN &&
            networkHttpProxyState(null) !=
            NetworkHttpProxyState.ABSENT
    }
    check("network http proxy: warns present") {
        !networkHttpProxyIsWarning(
            NetworkHttpProxyState.UNKNOWN,
        ) &&
            !networkHttpProxyIsWarning(
                NetworkHttpProxyState.ABSENT,
            ) &&
            networkHttpProxyIsWarning(
                NetworkHttpProxyState.PRESENT,
            )
    }
    check("network http proxy: flat word") {
        networkHttpProxyStatusWord(
            NetworkHttpProxyState.UNKNOWN,
        ) == "unknown" &&
            networkHttpProxyStatusWord(
                NetworkHttpProxyState.PRESENT,
            ) == "http proxy present" &&
            networkHttpProxyStatusWord(
                NetworkHttpProxyState.ABSENT,
            ) == "no http proxy"
    }
    check("network http proxy: loop line") {
        networkHttpProxyLoopLine(
            NetworkHttpProxyState.UNKNOWN,
        ) == "" &&
            networkHttpProxyLoopLine(
                NetworkHttpProxyState.ABSENT,
            ) == "" &&
            networkHttpProxyLoopLine(
                NetworkHttpProxyState.PRESENT,
            ) == " — NETWORK HTTP PROXY"
    }
    check("network http proxy: initial read") {
        activity.contains(
            "NetworkHttpProxyState =\n" +
                "        NetworkHttpProxyState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkPrivateDnsRead()\n" +
                    "        // M6 step 971",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkHttpProxyRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network http proxy: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkHttpProxyRead()",
        ) &&
            !activity.contains(
                "networkHttpProxyReceiver",
            )
    }
    check("network http proxy: status lines") {
        activity.contains(
            "\"Network http proxy: \" +",
        ) &&
            activity.contains(
                "networkHttpProxyStatusWord(",
            ) &&
            activity.contains(
                "networkHttpProxyLoopLine(",
            )
    }
    check("network http proxy: pure, presence only") {
        !model.contains("import android") &&
            activity.contains(
                "httpProxy != null",
            ) &&
            !activity.contains(
                "httpProxy?.host",
            ) &&
            !activity.contains(
                "httpProxy?.port",
            )
    }
    check("network http proxy: absent no fault") {
        networkHttpProxyLoopLine(
            networkHttpProxyState(false),
        ) == "" &&
            networkHttpProxyStatusWord(
                networkHttpProxyState(false),
            ) != "fault" &&
            !networkHttpProxyIsWarning(
                networkHttpProxyState(false),
            )
    }
    check("network http proxy: own words") {
        networkHttpProxyLoopLine(
            NetworkHttpProxyState.PRESENT,
        ) != networkHttpProxyLoopLine(
            NetworkHttpProxyState.ABSENT,
        ) &&
            networkHttpProxyLoopLine(
                NetworkHttpProxyState.PRESENT,
            ) != " — NETWORK FAULT" &&
            networkHttpProxyStatusWord(
                NetworkHttpProxyState.PRESENT,
            ) != networkHttpProxyStatusWord(
                NetworkHttpProxyState.UNKNOWN,
            )
    }
    networkDefaultRouteStateChecks(seed)
}
