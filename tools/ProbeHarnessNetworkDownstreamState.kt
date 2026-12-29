package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NETWORK_DOWNSTREAM_LOW_KBPS
import app.linkpoint.quest.network.NetworkDownstreamState
import app.linkpoint.quest.network.networkDownstreamIsWarning
import app.linkpoint.quest.network.networkDownstreamLoopLine
import app.linkpoint.quest.network.networkDownstreamState
import app.linkpoint.quest.network.networkDownstreamStatusWord
import java.io.File

/**
 * ProbeHarness section 1019 (M6 step 965)
 * lives in its own file, like sections
 * 332-1018. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-964 claimed
 * memory trim through network
 * Wi-Fi Aware; beyond the
 * transport words, the active
 * network's estimated first-hop
 * downstream bandwidth was
 * unclaimed — nothing read
 * getLinkDownstreamBandwidthKbps.
 * A plainly low estimate is the
 * closest platform word for why
 * streaming crawls on a link
 * that is otherwise up. Honest
 * shape: adequate is ordinary
 * and silent; only low speaks
 * in-world; a non-positive or
 * missing estimate is unknown,
 * never low. Fix: read at
 * create, re-read on resume (no
 * receiver), flat status always
 * names it, nothing gated,
 * reading rides step 923's
 * ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-DOWNSTREAM-STATE.md.
 */
internal fun networkDownstreamStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkDownstreamState.kt",
    )

    // --- 1019. M6, network downstream
    // state, step 965
    // (docs/M6-NETWORK-DOWNSTREAM-STATE.md).
    check("network downstream: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-DOWNSTREAM-STATE.md",
        ).exists()
    }
    check("network downstream: reads classify") {
        networkDownstreamState(
            NETWORK_DOWNSTREAM_LOW_KBPS - 1,
        ) == NetworkDownstreamState.LOW &&
            networkDownstreamState(
                NETWORK_DOWNSTREAM_LOW_KBPS,
            ) == NetworkDownstreamState.NOT_LOW &&
            networkDownstreamState(100000) ==
            NetworkDownstreamState.NOT_LOW
    }
    check("network downstream: unread is unknown") {
        networkDownstreamState(null) ==
            NetworkDownstreamState.UNKNOWN &&
            networkDownstreamState(0) ==
            NetworkDownstreamState.UNKNOWN &&
            networkDownstreamState(-1) ==
            NetworkDownstreamState.UNKNOWN &&
            networkDownstreamState(null) !=
            NetworkDownstreamState.LOW
    }
    check("network downstream: warns only low") {
        !networkDownstreamIsWarning(
            NetworkDownstreamState.UNKNOWN,
        ) &&
            !networkDownstreamIsWarning(
                NetworkDownstreamState.NOT_LOW,
            ) &&
            networkDownstreamIsWarning(
                NetworkDownstreamState.LOW,
            )
    }
    check("network downstream: flat word") {
        networkDownstreamStatusWord(
            NetworkDownstreamState.UNKNOWN,
        ) == "unknown" &&
            networkDownstreamStatusWord(
                NetworkDownstreamState.LOW,
            ) == "low downstream" &&
            networkDownstreamStatusWord(
                NetworkDownstreamState.NOT_LOW,
            ) == "downstream ok"
    }
    check("network downstream: loop line") {
        networkDownstreamLoopLine(
            NetworkDownstreamState.UNKNOWN,
        ) == "" &&
            networkDownstreamLoopLine(
                NetworkDownstreamState.NOT_LOW,
            ) == "" &&
            networkDownstreamLoopLine(
                NetworkDownstreamState.LOW,
            ) == " — NETWORK LOW DOWNSTREAM"
    }
    check("network downstream: initial read") {
        activity.contains(
            "NetworkDownstreamState =\n" +
                "        NetworkDownstreamState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkWifiAwareRead()\n" +
                    "        // M6 step 965",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkDownstreamRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network downstream: resume, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkDownstreamRead()") &&
            !activity.contains(
                "networkDownstreamReceiver",
            )
    }
    check("network downstream: status lines") {
        activity.contains(
            "\"Network downstream: \" +",
        ) &&
            activity.contains(
                "networkDownstreamStatusWord(",
            ) &&
            activity.contains(
                "networkDownstreamLoopLine(",
            )
    }
    check("network downstream: pure, ungated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "linkDownstreamBandwidthKbps",
            )
    }
    check("network downstream: adequate no fault") {
        networkDownstreamLoopLine(
            networkDownstreamState(100000),
        ) == "" &&
            networkDownstreamStatusWord(
                networkDownstreamState(100000),
            ) != "fault" &&
            !networkDownstreamIsWarning(
                networkDownstreamState(100000),
            )
    }
    check("network downstream: own words") {
        networkDownstreamLoopLine(
            NetworkDownstreamState.LOW,
        ) != networkDownstreamLoopLine(
            NetworkDownstreamState.NOT_LOW,
        ) &&
            networkDownstreamLoopLine(
                NetworkDownstreamState.LOW,
            ) != " — NETWORK FAULT" &&
            networkDownstreamStatusWord(
                NetworkDownstreamState.LOW,
            ) != networkDownstreamStatusWord(
                NetworkDownstreamState.UNKNOWN,
            )
    }
    networkUpstreamStateChecks(seed)
}
