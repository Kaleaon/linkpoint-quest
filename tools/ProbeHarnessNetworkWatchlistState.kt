package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkWatchlistState
import app.linkpoint.quest.network.networkWatchlistIsNoted
import app.linkpoint.quest.network.networkWatchlistLoopLine
import app.linkpoint.quest.network.networkWatchlistState
import app.linkpoint.quest.network.networkWatchlistStatusWord
import java.io.File

/**
 * ProbeHarness section 1043 (M6 step 989)
 * lives in its own file, like sections
 * 332-1042. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 988 read the
 * legacy all-networks info
 * count; the watchlist config
 * hash was still unread —
 * nothing read
 * getNetworkWatchlistConfigHash.
 * Honest shape: presence only
 * (hash bytes never read;
 * since API 28, below minSdk
 * 29); a refused read is
 * unknown, never absent; no
 * state speaks in-world. Fix:
 * read at create, re-read on
 * resume (no receiver), flat
 * status always names it,
 * nothing gated, reading rides
 * step 923's
 * ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-WATCHLIST-STATE.md.
 */
internal fun networkWatchlistStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkWatchlistState.kt",
    )

    // --- 1043. M6, network
    // watchlist state, step 989
    // (docs/M6-NETWORK-WATCHLIST-STATE.md).
    check("network watchlist: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-WATCHLIST-STATE.md",
        ).exists()
    }
    check("network watchlist: present") {
        networkWatchlistState(true) ==
            NetworkWatchlistState.PRESENT
    }
    check("network watchlist: absent") {
        networkWatchlistState(false) ==
            NetworkWatchlistState.ABSENT
    }
    check("network watchlist: unread unknown") {
        networkWatchlistState(null) ==
            NetworkWatchlistState.UNKNOWN &&
            networkWatchlistState(null) !=
            NetworkWatchlistState.ABSENT
    }
    check("network watchlist: noted set") {
        NetworkWatchlistState.entries.filter {
            networkWatchlistIsNoted(it)
        } == emptyList<NetworkWatchlistState>()
    }
    check("network watchlist: flat word") {
        networkWatchlistStatusWord(
            NetworkWatchlistState.UNKNOWN,
        ) == "unknown" &&
            networkWatchlistStatusWord(
                NetworkWatchlistState.PRESENT,
            ) == "present" &&
            networkWatchlistStatusWord(
                NetworkWatchlistState.ABSENT,
            ) == "absent"
    }
    check("network watchlist: loop line") {
        NetworkWatchlistState.entries.all {
            networkWatchlistLoopLine(it) == ""
        }
    }
    check("network watchlist: initial read") {
        activity.contains(
            "NetworkWatchlistState =\n" +
                "        NetworkWatchlistState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkAllInfoRead()\n" +
                    "        // M6 step 989",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkWatchlistRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network watchlist: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkWatchlistRead()",
        ) &&
            !activity.contains(
                "networkWatchlistReceiver",
            )
    }
    check("network watchlist: status lines") {
        activity.contains(
            "\"Network watchlist: \" +",
        ) &&
            activity.contains(
                "networkWatchlistStatusWord(",
            ) &&
            activity.contains(
                "networkWatchlistLoopLine(",
            )
    }
    check("network watchlist: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "cm.getNetworkWatchlistConfigHash() != null",
            )
    }
    check("network watchlist: own words") {
        NetworkWatchlistState.entries
            .map { networkWatchlistStatusWord(it) }
            .distinct().size ==
            NetworkWatchlistState.entries.size
    }
    networkInfoStateChecks(seed)
}
