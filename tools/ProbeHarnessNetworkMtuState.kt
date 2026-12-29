package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NETWORK_MTU_LOW_BYTES
import app.linkpoint.quest.network.NetworkMtuState
import app.linkpoint.quest.network.networkMtuIsWarning
import app.linkpoint.quest.network.networkMtuLoopLine
import app.linkpoint.quest.network.networkMtuState
import app.linkpoint.quest.network.networkMtuStatusWord
import java.io.File

/**
 * ProbeHarness section 1022 (M6 step 968)
 * lives in its own file, like sections
 * 332-1021. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 965-967 claimed
 * the estimated bandwidths and
 * radio strength; the link MTU
 * was still unread — nothing
 * called getLinkProperties or
 * getMtu. A plainly low MTU names
 * fragmentation the estimates
 * miss. Honest shape: ordinary
 * is silent; only low speaks
 * in-world; zero and implausible
 * figures are unknown, never low.
 * Fix: read at create, re-read on
 * resume (no receiver), flat
 * status always names it, nothing
 * gated, reading rides step 923's
 * ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-MTU-STATE.md.
 */
internal fun networkMtuStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkMtuState.kt",
    )

    // --- 1022. M6, network mtu
    // state, step 968
    // (docs/M6-NETWORK-MTU-STATE.md).
    check("network mtu: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-MTU-STATE.md",
        ).exists()
    }
    check("network mtu: reads classify") {
        networkMtuState(
            NETWORK_MTU_LOW_BYTES - 1,
        ) == NetworkMtuState.LOW &&
            networkMtuState(
                NETWORK_MTU_LOW_BYTES,
            ) == NetworkMtuState.NOT_LOW &&
            networkMtuState(1500) ==
            NetworkMtuState.NOT_LOW
    }
    check("network mtu: unread is unknown") {
        networkMtuState(null) ==
            NetworkMtuState.UNKNOWN &&
            networkMtuState(0) ==
            NetworkMtuState.UNKNOWN &&
            networkMtuState(9001) ==
            NetworkMtuState.UNKNOWN &&
            networkMtuState(null) !=
            NetworkMtuState.LOW
    }
    check("network mtu: warns only low") {
        !networkMtuIsWarning(
            NetworkMtuState.UNKNOWN,
        ) &&
            !networkMtuIsWarning(
                NetworkMtuState.NOT_LOW,
            ) &&
            networkMtuIsWarning(
                NetworkMtuState.LOW,
            )
    }
    check("network mtu: flat word") {
        networkMtuStatusWord(
            NetworkMtuState.UNKNOWN,
        ) == "unknown" &&
            networkMtuStatusWord(
                NetworkMtuState.LOW,
            ) == "low mtu" &&
            networkMtuStatusWord(
                NetworkMtuState.NOT_LOW,
            ) == "mtu ok"
    }
    check("network mtu: loop line") {
        networkMtuLoopLine(
            NetworkMtuState.UNKNOWN,
        ) == "" &&
            networkMtuLoopLine(
                NetworkMtuState.NOT_LOW,
            ) == "" &&
            networkMtuLoopLine(
                NetworkMtuState.LOW,
            ) == " — NETWORK LOW MTU"
    }
    check("network mtu: initial read") {
        activity.contains(
            "NetworkMtuState =\n" +
                "        NetworkMtuState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkSignalRead()\n" +
                    "        // M6 step 968",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkMtuRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network mtu: resume, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkMtuRead()") &&
            !activity.contains(
                "networkMtuReceiver",
            )
    }
    check("network mtu: status lines") {
        activity.contains(
            "\"Network mtu: \" +",
        ) &&
            activity.contains(
                "networkMtuStatusWord(",
            ) &&
            activity.contains(
                "networkMtuLoopLine(",
            )
    }
    check("network mtu: pure, ungated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "getLinkProperties",
            )
    }
    check("network mtu: adequate no fault") {
        networkMtuLoopLine(
            networkMtuState(1500),
        ) == "" &&
            networkMtuStatusWord(
                networkMtuState(1500),
            ) != "fault" &&
            !networkMtuIsWarning(
                networkMtuState(1500),
            )
    }
    check("network mtu: own words") {
        networkMtuLoopLine(
            NetworkMtuState.LOW,
        ) != networkMtuLoopLine(
            NetworkMtuState.NOT_LOW,
        ) &&
            networkMtuLoopLine(
                NetworkMtuState.LOW,
            ) != " — NETWORK FAULT" &&
            networkMtuStatusWord(
                NetworkMtuState.LOW,
            ) != networkMtuStatusWord(
                NetworkMtuState.UNKNOWN,
            )
    }
    networkDnsStateChecks(seed)
}
