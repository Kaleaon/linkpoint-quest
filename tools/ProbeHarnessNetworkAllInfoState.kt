package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkAllInfoState
import app.linkpoint.quest.network.networkAllInfoIsNoted
import app.linkpoint.quest.network.networkAllInfoLoopLine
import app.linkpoint.quest.network.networkAllInfoState
import app.linkpoint.quest.network.networkAllInfoStatusWord
import java.io.File

/**
 * ProbeHarness section 1042 (M6 step 988)
 * lives in its own file, like sections
 * 332-1041. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 987 read the
 * active network's info
 * presence; the legacy
 * all-networks info list was
 * still unread — nothing read
 * getAllNetworkInfo. Honest
 * shape: count only (no
 * NetworkInfo entry is ever
 * read; deprecated since API
 * 23, still answers a one-shot
 * read); a null array or
 * refused read is unknown,
 * never none; no state speaks
 * in-world (step 981 already
 * warns no-network). Fix: read
 * at create, re-read on resume
 * (no receiver), flat status
 * always names it, nothing
 * gated, reading rides step
 * 923's ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-ALL-INFO-STATE.md.
 */
internal fun networkAllInfoStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkAllInfoState.kt",
    )

    // --- 1042. M6, network all
    // info state, step 988
    // (docs/M6-NETWORK-ALL-INFO-STATE.md).
    check("network all info: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-ALL-INFO-STATE.md",
        ).exists()
    }
    check("network all info: some") {
        networkAllInfoState(1) ==
            NetworkAllInfoState.SOME &&
            networkAllInfoState(3) ==
            NetworkAllInfoState.SOME
    }
    check("network all info: none") {
        networkAllInfoState(0) ==
            NetworkAllInfoState.NONE
    }
    check("network all info: unread unknown") {
        networkAllInfoState(null) ==
            NetworkAllInfoState.UNKNOWN &&
            networkAllInfoState(null) !=
            NetworkAllInfoState.NONE &&
            networkAllInfoState(-1) ==
            NetworkAllInfoState.UNKNOWN
    }
    check("network all info: noted set") {
        NetworkAllInfoState.entries.filter {
            networkAllInfoIsNoted(it)
        } == emptyList<NetworkAllInfoState>()
    }
    check("network all info: flat word") {
        networkAllInfoStatusWord(
            NetworkAllInfoState.UNKNOWN,
        ) == "unknown" &&
            networkAllInfoStatusWord(
                NetworkAllInfoState.SOME,
            ) == "some" &&
            networkAllInfoStatusWord(
                NetworkAllInfoState.NONE,
            ) == "none"
    }
    check("network all info: loop line") {
        NetworkAllInfoState.entries.all {
            networkAllInfoLoopLine(it) == ""
        }
    }
    check("network all info: initial read") {
        activity.contains(
            "NetworkAllInfoState =\n" +
                "        NetworkAllInfoState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkActiveInfoRead()\n" +
                    "        // M6 step 988",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkAllInfoRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network all info: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkAllInfoRead()",
        ) &&
            !activity.contains(
                "networkAllInfoReceiver",
            )
    }
    check("network all info: status lines") {
        activity.contains(
            "\"Network all info: \" +",
        ) &&
            activity.contains(
                "networkAllInfoStatusWord(",
            ) &&
            activity.contains(
                "networkAllInfoLoopLine(",
            )
    }
    check("network all info: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "cm.allNetworkInfo?.size",
            )
    }
    check("network all info: own words") {
        NetworkAllInfoState.entries
            .map { networkAllInfoStatusWord(it) }
            .distinct().size ==
            NetworkAllInfoState.entries.size
    }
    networkWatchlistStateChecks(seed)
}
