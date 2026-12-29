package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkLinkAddressState
import app.linkpoint.quest.network.networkLinkAddressIsWarning
import app.linkpoint.quest.network.networkLinkAddressLoopLine
import app.linkpoint.quest.network.networkLinkAddressState
import app.linkpoint.quest.network.networkLinkAddressStatusWord
import java.io.File

/**
 * ProbeHarness section 1027 (M6 step 973)
 * lives in its own file, like sections
 * 332-1026. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 972 claimed
 * the default route; whether
 * the link carries any address
 * was still unread — nothing
 * called getLinkAddresses.
 * Honest shape: only the count
 * is read, never an address;
 * missing warns; assigned is
 * ordinary and silent; unread
 * is unknown, never missing.
 * Fix: read at create, re-read
 * on resume (no receiver), flat
 * status always names it,
 * nothing gated, reading rides
 * step 923's
 * ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-LINK-ADDRESS-STATE.md.
 */
internal fun networkLinkAddressStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkLinkAddressState.kt",
    )

    // --- 1027. M6, network link
    // address state, step 973
    // (docs/M6-NETWORK-LINK-ADDRESS-STATE.md).
    check("network link address: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-LINK-ADDRESS-STATE.md",
        ).exists()
    }
    check("network link address: reads classify") {
        networkLinkAddressState(1) ==
            NetworkLinkAddressState.HAS_ADDRESS &&
            networkLinkAddressState(3) ==
            NetworkLinkAddressState.HAS_ADDRESS &&
            networkLinkAddressState(0) ==
            NetworkLinkAddressState.NO_ADDRESS
    }
    check("network link address: unread unknown") {
        networkLinkAddressState(null) ==
            NetworkLinkAddressState.UNKNOWN &&
            networkLinkAddressState(null) !=
            NetworkLinkAddressState.NO_ADDRESS &&
            networkLinkAddressState(-1) ==
            NetworkLinkAddressState.UNKNOWN
    }
    check("network link address: warns missing") {
        !networkLinkAddressIsWarning(
            NetworkLinkAddressState.UNKNOWN,
        ) &&
            !networkLinkAddressIsWarning(
                NetworkLinkAddressState.HAS_ADDRESS,
            ) &&
            networkLinkAddressIsWarning(
                NetworkLinkAddressState.NO_ADDRESS,
            )
    }
    check("network link address: flat word") {
        networkLinkAddressStatusWord(
            NetworkLinkAddressState.UNKNOWN,
        ) == "unknown" &&
            networkLinkAddressStatusWord(
                NetworkLinkAddressState.HAS_ADDRESS,
            ) == "address assigned" &&
            networkLinkAddressStatusWord(
                NetworkLinkAddressState.NO_ADDRESS,
            ) == "no address assigned"
    }
    check("network link address: loop line") {
        networkLinkAddressLoopLine(
            NetworkLinkAddressState.UNKNOWN,
        ) == "" &&
            networkLinkAddressLoopLine(
                NetworkLinkAddressState.HAS_ADDRESS,
            ) == "" &&
            networkLinkAddressLoopLine(
                NetworkLinkAddressState.NO_ADDRESS,
            ) == " — NETWORK NO ADDRESS"
    }
    check("network link address: initial read") {
        activity.contains(
            "NetworkLinkAddressState =\n" +
                "        NetworkLinkAddressState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkDefaultRouteRead()\n" +
                    "        // M6 step 973",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkLinkAddressRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network link address: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkLinkAddressRead()",
        ) &&
            !activity.contains(
                "networkLinkAddressReceiver",
            )
    }
    check("network link address: status lines") {
        activity.contains(
            "\"Network link address: \" +",
        ) &&
            activity.contains(
                "networkLinkAddressStatusWord(",
            ) &&
            activity.contains(
                "networkLinkAddressLoopLine(",
            )
    }
    check("network link address: pure, count only") {
        !model.contains("import android") &&
            activity.contains(
                "props.linkAddresses.size",
            ) &&
            !activity.contains(
                "linkAddresses[",
            ) &&
            !activity.contains(
                ".address.hostAddress",
            )
    }
    check("network link address: assigned no fault") {
        networkLinkAddressLoopLine(
            networkLinkAddressState(2),
        ) == "" &&
            networkLinkAddressStatusWord(
                networkLinkAddressState(2),
            ) != "fault" &&
            !networkLinkAddressIsWarning(
                networkLinkAddressState(2),
            )
    }
    check("network link address: own words") {
        networkLinkAddressLoopLine(
            NetworkLinkAddressState.NO_ADDRESS,
        ) != networkLinkAddressLoopLine(
            NetworkLinkAddressState.HAS_ADDRESS,
        ) &&
            networkLinkAddressLoopLine(
                NetworkLinkAddressState.NO_ADDRESS,
            ) != " — NETWORK FAULT" &&
            networkLinkAddressStatusWord(
                NetworkLinkAddressState.NO_ADDRESS,
            ) != networkLinkAddressStatusWord(
                NetworkLinkAddressState.UNKNOWN,
            )
    }
    networkNat64StateChecks(seed)
}
