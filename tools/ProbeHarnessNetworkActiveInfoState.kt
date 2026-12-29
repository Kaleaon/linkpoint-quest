package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkActiveInfoState
import app.linkpoint.quest.network.networkActiveInfoIsNoted
import app.linkpoint.quest.network.networkActiveInfoLoopLine
import app.linkpoint.quest.network.networkActiveInfoState
import app.linkpoint.quest.network.networkActiveInfoStatusWord
import java.io.File

/**
 * ProbeHarness section 1041 (M6 step 987)
 * lives in its own file, like sections
 * 332-1040. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 986 read the
 * legacy background-data
 * setting; the active-network
 * info was still unread —
 * nothing read
 * getActiveNetworkInfo, and
 * getProcessDefaultNetwork
 * would duplicate step 980.
 * Honest shape: presence only
 * (the NetworkInfo object is
 * never read; deprecated since
 * API 29, still answers a
 * one-shot read); a platform
 * null is absent, a refused
 * read is unknown, never
 * absent; no state speaks
 * in-world. Fix: read at
 * create, re-read on resume
 * (no receiver), flat status
 * always names it, nothing
 * gated, reading rides step
 * 923's ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-ACTIVE-INFO-STATE.md.
 */
internal fun networkActiveInfoStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkActiveInfoState.kt",
    )

    // --- 1041. M6, network active
    // info state, step 987
    // (docs/M6-NETWORK-ACTIVE-INFO-STATE.md).
    check("network active info: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-ACTIVE-INFO-STATE.md",
        ).exists()
    }
    check("network active info: present") {
        networkActiveInfoState(true) ==
            NetworkActiveInfoState.PRESENT
    }
    check("network active info: absent") {
        networkActiveInfoState(false) ==
            NetworkActiveInfoState.ABSENT
    }
    check("network active info: unread unknown") {
        networkActiveInfoState(null) ==
            NetworkActiveInfoState.UNKNOWN &&
            networkActiveInfoState(null) !=
            NetworkActiveInfoState.ABSENT
    }
    check("network active info: noted set") {
        NetworkActiveInfoState.entries.filter {
            networkActiveInfoIsNoted(it)
        } == emptyList<NetworkActiveInfoState>()
    }
    check("network active info: flat word") {
        networkActiveInfoStatusWord(
            NetworkActiveInfoState.UNKNOWN,
        ) == "unknown" &&
            networkActiveInfoStatusWord(
                NetworkActiveInfoState.PRESENT,
            ) == "present" &&
            networkActiveInfoStatusWord(
                NetworkActiveInfoState.ABSENT,
            ) == "absent"
    }
    check("network active info: loop line") {
        NetworkActiveInfoState.entries.all {
            networkActiveInfoLoopLine(it) == ""
        }
    }
    check("network active info: initial read") {
        activity.contains(
            "NetworkActiveInfoState =\n" +
                "        NetworkActiveInfoState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkBackgroundDataRead()\n" +
                    "        // M6 step 987",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkActiveInfoRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network active info: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkActiveInfoRead()",
        ) &&
            !activity.contains(
                "networkActiveInfoReceiver",
            )
    }
    check("network active info: status lines") {
        activity.contains(
            "\"Network active info: \" +",
        ) &&
            activity.contains(
                "networkActiveInfoStatusWord(",
            ) &&
            activity.contains(
                "networkActiveInfoLoopLine(",
            )
    }
    check("network active info: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "cm.activeNetworkInfo != null",
            )
    }
    check("network active info: own words") {
        NetworkActiveInfoState.entries
            .map { networkActiveInfoStatusWord(it) }
            .distinct().size ==
            NetworkActiveInfoState.entries.size
    }
    networkAllInfoStateChecks(seed)
}
