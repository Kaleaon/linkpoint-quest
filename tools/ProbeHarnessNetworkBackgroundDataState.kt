package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkBackgroundDataState
import app.linkpoint.quest.network.networkBackgroundDataIsNoted
import app.linkpoint.quest.network.networkBackgroundDataLoopLine
import app.linkpoint.quest.network.networkBackgroundDataState
import app.linkpoint.quest.network.networkBackgroundDataStatusWord
import java.io.File

/**
 * ProbeHarness section 1040 (M6 step 986)
 * lives in its own file, like sections
 * 332-1039. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 985 read the
 * preferred network type; the
 * legacy background-data
 * setting was still unread —
 * nothing read
 * getBackgroundDataSetting.
 * Honest shape: the boolean
 * is classified whole (true
 * allowed, false disallowed;
 * deprecated since API 15,
 * still answers a one-shot
 * read); a refused read is
 * unknown, never disallowed;
 * only disallowed speaks
 * in-world. Fix: read at
 * create, re-read on resume
 * (no receiver), flat status
 * always names it, nothing
 * gated, reading rides step
 * 923's ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-BACKGROUND-DATA-STATE.md.
 */
internal fun networkBackgroundDataStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkBackgroundDataState.kt",
    )

    // --- 1040. M6, network background
    // data state, step 986
    // (docs/M6-NETWORK-BACKGROUND-DATA-STATE.md).
    check("network background data: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-BACKGROUND-DATA-STATE.md",
        ).exists()
    }
    check("network background data: allowed") {
        networkBackgroundDataState(true) ==
            NetworkBackgroundDataState.ALLOWED
    }
    check("network background data: disallowed") {
        networkBackgroundDataState(false) ==
            NetworkBackgroundDataState.DISALLOWED
    }
    check("network background data: unread unknown") {
        networkBackgroundDataState(null) ==
            NetworkBackgroundDataState.UNKNOWN &&
            networkBackgroundDataState(null) !=
            NetworkBackgroundDataState.DISALLOWED
    }
    check("network background data: noted set") {
        NetworkBackgroundDataState.entries.filter {
            networkBackgroundDataIsNoted(it)
        } == listOf(
            NetworkBackgroundDataState.DISALLOWED,
        )
    }
    check("network background data: flat word") {
        networkBackgroundDataStatusWord(
            NetworkBackgroundDataState.UNKNOWN,
        ) == "unknown" &&
            networkBackgroundDataStatusWord(
                NetworkBackgroundDataState.ALLOWED,
            ) == "allowed" &&
            networkBackgroundDataStatusWord(
                NetworkBackgroundDataState.DISALLOWED,
            ) == "disallowed"
    }
    check("network background data: loop line") {
        networkBackgroundDataLoopLine(
            NetworkBackgroundDataState.DISALLOWED,
        ) == " — BACKGROUND DATA OFF" &&
            networkBackgroundDataLoopLine(
                NetworkBackgroundDataState.ALLOWED,
            ) == "" &&
            networkBackgroundDataLoopLine(
                NetworkBackgroundDataState.UNKNOWN,
            ) == ""
    }
    check("network background data: initial read") {
        activity.contains(
            "NetworkBackgroundDataState =\n" +
                "        NetworkBackgroundDataState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkPreferenceRead()\n" +
                    "        // M6 step 986",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkBackgroundDataRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network background data: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkBackgroundDataRead()",
        ) &&
            !activity.contains(
                "networkBackgroundDataReceiver",
            )
    }
    check("network background data: status lines") {
        activity.contains(
            "\"Network background data: \" +",
        ) &&
            activity.contains(
                "networkBackgroundDataStatusWord(",
            ) &&
            activity.contains(
                "networkBackgroundDataLoopLine(",
            )
    }
    check("network background data: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "cm.backgroundDataSetting",
            )
    }
    check("network background data: own words") {
        NetworkBackgroundDataState.entries
            .map { networkBackgroundDataStatusWord(it) }
            .distinct().size ==
            NetworkBackgroundDataState.entries.size
    }
    networkActiveInfoStateChecks(seed)
}
