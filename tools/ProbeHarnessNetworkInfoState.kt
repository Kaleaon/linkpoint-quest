package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkInfoState
import app.linkpoint.quest.network.networkInfoIsNoted
import app.linkpoint.quest.network.networkInfoLoopLine
import app.linkpoint.quest.network.networkInfoState
import app.linkpoint.quest.network.networkInfoStatusWord
import java.io.File

/**
 * ProbeHarness section 1044 (M6 step 990)
 * lives in its own file, like sections
 * 332-1043. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 989 read the
 * watchlist config hash
 * presence; the per-network
 * info was still unread —
 * nothing read
 * getNetworkInfo(Network).
 * Honest shape: presence only
 * (the NetworkInfo object
 * never read; since API 21,
 * deprecated API 29, at
 * minSdk 29); no active
 * network or a refused read
 * is unknown, never absent;
 * no state speaks in-world.
 * Fix: read at create,
 * re-read on resume (no
 * receiver), flat status
 * always names it, nothing
 * gated, reading rides step
 * 923's ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-INFO-STATE.md.
 */
internal fun networkInfoStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkInfoState.kt",
    )

    // --- 1044. M6, network
    // info state, step 990
    // (docs/M6-NETWORK-INFO-STATE.md).
    check("network info: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-INFO-STATE.md",
        ).exists()
    }
    check("network info: present") {
        networkInfoState(true) ==
            NetworkInfoState.PRESENT
    }
    check("network info: absent") {
        networkInfoState(false) ==
            NetworkInfoState.ABSENT
    }
    check("network info: unread unknown") {
        networkInfoState(null) ==
            NetworkInfoState.UNKNOWN &&
            networkInfoState(null) !=
            NetworkInfoState.ABSENT
    }
    check("network info: noted set") {
        NetworkInfoState.entries.filter {
            networkInfoIsNoted(it)
        } == emptyList<NetworkInfoState>()
    }
    check("network info: flat word") {
        networkInfoStatusWord(
            NetworkInfoState.UNKNOWN,
        ) == "unknown" &&
            networkInfoStatusWord(
                NetworkInfoState.PRESENT,
            ) == "present" &&
            networkInfoStatusWord(
                NetworkInfoState.ABSENT,
            ) == "absent"
    }
    check("network info: loop line") {
        NetworkInfoState.entries.all {
            networkInfoLoopLine(it) == ""
        }
    }
    check("network info: initial read") {
        activity.contains(
            "NetworkInfoState =\n" +
                "        NetworkInfoState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkWatchlistRead()\n" +
                    "        // M6 step 990",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkInfoRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network info: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkInfoRead()",
        ) &&
            !activity.contains(
                "networkInfoReceiver",
            )
    }
    check("network info: status lines") {
        activity.contains(
            "\"Network info: \" +",
        ) &&
            activity.contains(
                "networkInfoStatusWord(",
            ) &&
            activity.contains(
                "networkInfoLoopLine(",
            )
    }
    check("network info: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "cm.getNetworkInfo(network) != null",
            )
    }
    check("network info: own words") {
        NetworkInfoState.entries
            .map { networkInfoStatusWord(it) }
            .distinct().size ==
            NetworkInfoState.entries.size
    }
    networkTypeValidStateChecks(seed)
}
