package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkDefaultRouteState
import app.linkpoint.quest.network.networkDefaultRouteIsWarning
import app.linkpoint.quest.network.networkDefaultRouteLoopLine
import app.linkpoint.quest.network.networkDefaultRouteState
import app.linkpoint.quest.network.networkDefaultRouteStatusWord
import java.io.File

/**
 * ProbeHarness section 1026 (M6 step 972)
 * lives in its own file, like sections
 * 332-1025. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 971 claimed
 * the HTTP proxy; whether the
 * link carries a default route
 * was still unread — nothing
 * called getRoutes. Honest
 * shape: only presence is
 * read, never destination or
 * gateway; absent warns;
 * present is ordinary and
 * silent; unread is unknown,
 * never absent.
 * Fix: read at
 * create, re-read on resume
 * (no receiver), flat status
 * always names it, nothing
 * gated, reading rides step
 * 923's ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-DEFAULT-ROUTE-STATE.md.
 */
internal fun networkDefaultRouteStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkDefaultRouteState.kt",
    )

    // --- 1026. M6, network default
    // route state, step 972
    // (docs/M6-NETWORK-DEFAULT-ROUTE-STATE.md).
    check("network default route: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-DEFAULT-ROUTE-STATE.md",
        ).exists()
    }
    check("network default route: reads classify") {
        networkDefaultRouteState(true) ==
            NetworkDefaultRouteState.PRESENT &&
            networkDefaultRouteState(false) ==
            NetworkDefaultRouteState.ABSENT
    }
    check("network default route: unread unknown") {
        networkDefaultRouteState(null) ==
            NetworkDefaultRouteState.UNKNOWN &&
            networkDefaultRouteState(null) !=
            NetworkDefaultRouteState.ABSENT
    }
    check("network default route: warns absent") {
        !networkDefaultRouteIsWarning(
            NetworkDefaultRouteState.UNKNOWN,
        ) &&
            !networkDefaultRouteIsWarning(
                NetworkDefaultRouteState.PRESENT,
            ) &&
            networkDefaultRouteIsWarning(
                NetworkDefaultRouteState.ABSENT,
            )
    }
    check("network default route: flat word") {
        networkDefaultRouteStatusWord(
            NetworkDefaultRouteState.UNKNOWN,
        ) == "unknown" &&
            networkDefaultRouteStatusWord(
                NetworkDefaultRouteState.PRESENT,
            ) == "default route present" &&
            networkDefaultRouteStatusWord(
                NetworkDefaultRouteState.ABSENT,
            ) == "no default route"
    }
    check("network default route: loop line") {
        networkDefaultRouteLoopLine(
            NetworkDefaultRouteState.UNKNOWN,
        ) == "" &&
            networkDefaultRouteLoopLine(
                NetworkDefaultRouteState.PRESENT,
            ) == "" &&
            networkDefaultRouteLoopLine(
                NetworkDefaultRouteState.ABSENT,
            ) == " — NETWORK NO DEFAULT ROUTE"
    }
    check("network default route: initial read") {
        activity.contains(
            "NetworkDefaultRouteState =\n" +
                "        NetworkDefaultRouteState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkHttpProxyRead()\n" +
                    "        // M6 step 972",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkDefaultRouteRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network default route: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkDefaultRouteRead()",
        ) &&
            !activity.contains(
                "networkDefaultRouteReceiver",
            )
    }
    check("network default route: status lines") {
        activity.contains(
            "\"Network default route: \" +",
        ) &&
            activity.contains(
                "networkDefaultRouteStatusWord(",
            ) &&
            activity.contains(
                "networkDefaultRouteLoopLine(",
            )
    }
    check("network default route: pure, presence only") {
        !model.contains("import android") &&
            activity.contains(
                "it.isDefaultRoute",
            ) &&
            !activity.contains(
                ".destination",
            ) &&
            !activity.contains(
                ".gateway",
            )
    }
    check("network default route: present no fault") {
        networkDefaultRouteLoopLine(
            networkDefaultRouteState(true),
        ) == "" &&
            networkDefaultRouteStatusWord(
                networkDefaultRouteState(true),
            ) != "fault" &&
            !networkDefaultRouteIsWarning(
                networkDefaultRouteState(true),
            )
    }
    check("network default route: own words") {
        networkDefaultRouteLoopLine(
            NetworkDefaultRouteState.ABSENT,
        ) != networkDefaultRouteLoopLine(
            NetworkDefaultRouteState.PRESENT,
        ) &&
            networkDefaultRouteLoopLine(
                NetworkDefaultRouteState.ABSENT,
            ) != " — NETWORK FAULT" &&
            networkDefaultRouteStatusWord(
                NetworkDefaultRouteState.ABSENT,
            ) != networkDefaultRouteStatusWord(
                NetworkDefaultRouteState.UNKNOWN,
            )
    }
    networkLinkAddressStateChecks(seed)
}
