package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NETWORK_UPSTREAM_LOW_KBPS
import app.linkpoint.quest.network.NetworkUpstreamState
import app.linkpoint.quest.network.networkUpstreamIsWarning
import app.linkpoint.quest.network.networkUpstreamLoopLine
import app.linkpoint.quest.network.networkUpstreamState
import app.linkpoint.quest.network.networkUpstreamStatusWord
import java.io.File

/**
 * ProbeHarness section 1020 (M6 step 966)
 * lives in its own file, like sections
 * 332-1019. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 965 claimed the estimated
 * first-hop downstream bandwidth;
 * its upstream sibling was still
 * unread — nothing called
 * getLinkUpstreamBandwidthKbps.
 * A plainly low estimate is the
 * closest platform word for why
 * voice and pose egress stutter
 * on a link whose downstream
 * looks healthy. Honest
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
 * Docs: docs/M6-NETWORK-UPSTREAM-STATE.md.
 */
internal fun networkUpstreamStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkUpstreamState.kt",
    )

    // --- 1020. M6, network upstream
    // state, step 966
    // (docs/M6-NETWORK-UPSTREAM-STATE.md).
    check("network upstream: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-UPSTREAM-STATE.md",
        ).exists()
    }
    check("network upstream: reads classify") {
        networkUpstreamState(
            NETWORK_UPSTREAM_LOW_KBPS - 1,
        ) == NetworkUpstreamState.LOW &&
            networkUpstreamState(
                NETWORK_UPSTREAM_LOW_KBPS,
            ) == NetworkUpstreamState.NOT_LOW &&
            networkUpstreamState(100000) ==
            NetworkUpstreamState.NOT_LOW
    }
    check("network upstream: unread is unknown") {
        networkUpstreamState(null) ==
            NetworkUpstreamState.UNKNOWN &&
            networkUpstreamState(0) ==
            NetworkUpstreamState.UNKNOWN &&
            networkUpstreamState(-1) ==
            NetworkUpstreamState.UNKNOWN &&
            networkUpstreamState(null) !=
            NetworkUpstreamState.LOW
    }
    check("network upstream: warns only low") {
        !networkUpstreamIsWarning(
            NetworkUpstreamState.UNKNOWN,
        ) &&
            !networkUpstreamIsWarning(
                NetworkUpstreamState.NOT_LOW,
            ) &&
            networkUpstreamIsWarning(
                NetworkUpstreamState.LOW,
            )
    }
    check("network upstream: flat word") {
        networkUpstreamStatusWord(
            NetworkUpstreamState.UNKNOWN,
        ) == "unknown" &&
            networkUpstreamStatusWord(
                NetworkUpstreamState.LOW,
            ) == "low upstream" &&
            networkUpstreamStatusWord(
                NetworkUpstreamState.NOT_LOW,
            ) == "upstream ok"
    }
    check("network upstream: loop line") {
        networkUpstreamLoopLine(
            NetworkUpstreamState.UNKNOWN,
        ) == "" &&
            networkUpstreamLoopLine(
                NetworkUpstreamState.NOT_LOW,
            ) == "" &&
            networkUpstreamLoopLine(
                NetworkUpstreamState.LOW,
            ) == " — NETWORK LOW UPSTREAM"
    }
    check("network upstream: initial read") {
        activity.contains(
            "NetworkUpstreamState =\n" +
                "        NetworkUpstreamState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkDownstreamRead()\n" +
                    "        // M6 step 966",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkUpstreamRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network upstream: resume, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkUpstreamRead()") &&
            !activity.contains(
                "networkUpstreamReceiver",
            )
    }
    check("network upstream: status lines") {
        activity.contains(
            "\"Network upstream: \" +",
        ) &&
            activity.contains(
                "networkUpstreamStatusWord(",
            ) &&
            activity.contains(
                "networkUpstreamLoopLine(",
            )
    }
    check("network upstream: pure, ungated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "linkUpstreamBandwidthKbps",
            )
    }
    check("network upstream: adequate no fault") {
        networkUpstreamLoopLine(
            networkUpstreamState(100000),
        ) == "" &&
            networkUpstreamStatusWord(
                networkUpstreamState(100000),
            ) != "fault" &&
            !networkUpstreamIsWarning(
                networkUpstreamState(100000),
            )
    }
    check("network upstream: own words") {
        networkUpstreamLoopLine(
            NetworkUpstreamState.LOW,
        ) != networkUpstreamLoopLine(
            NetworkUpstreamState.NOT_LOW,
        ) &&
            networkUpstreamLoopLine(
                NetworkUpstreamState.LOW,
            ) != " — NETWORK FAULT" &&
            networkUpstreamStatusWord(
                NetworkUpstreamState.LOW,
            ) != networkUpstreamStatusWord(
                NetworkUpstreamState.UNKNOWN,
            )
    }
    networkSignalStateChecks(seed)
}
