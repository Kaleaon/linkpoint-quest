package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkTypeValidState
import app.linkpoint.quest.network.networkTypeValidIsNoted
import app.linkpoint.quest.network.networkTypeValidLoopLine
import app.linkpoint.quest.network.networkTypeValidState
import app.linkpoint.quest.network.networkTypeValidStatusWord
import java.io.File

/**
 * ProbeHarness section 1045 (M6 step 991)
 * lives in its own file, like sections
 * 332-1044. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 990 read the
 * per-network info presence;
 * isNetworkTypeValid was still
 * unread among the remaining
 * ConnectivityManager getters
 * (getConnectionOwnerUid passed
 * over — it needs socket
 * addresses to interrogate).
 * Honest shape: whether the
 * platform still calls
 * TYPE_WIFI valid (getter
 * deprecated API 23, TYPE_WIFI
 * API 28, below minSdk 29); a
 * refused read is unknown,
 * never invalid; no state
 * speaks in-world. Fix: read
 * at create, re-read on resume
 * (no receiver), flat status
 * always names it, nothing
 * gated, reading rides step
 * 923's ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-TYPE-VALID-STATE.md.
 */
internal fun networkTypeValidStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkTypeValidState.kt",
    )

    // --- 1045. M6, network
    // type-valid state, step 991
    // (docs/M6-NETWORK-TYPE-VALID-STATE.md).
    check("network type valid: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-TYPE-VALID-STATE.md",
        ).exists()
    }
    check("network type valid: valid") {
        networkTypeValidState(true) ==
            NetworkTypeValidState.VALID
    }
    check("network type valid: invalid") {
        networkTypeValidState(false) ==
            NetworkTypeValidState.INVALID
    }
    check("network type valid: unread unknown") {
        networkTypeValidState(null) ==
            NetworkTypeValidState.UNKNOWN &&
            networkTypeValidState(null) !=
            NetworkTypeValidState.INVALID
    }
    check("network type valid: noted set") {
        NetworkTypeValidState.entries.filter {
            networkTypeValidIsNoted(it)
        } == emptyList<NetworkTypeValidState>()
    }
    check("network type valid: flat word") {
        networkTypeValidStatusWord(
            NetworkTypeValidState.UNKNOWN,
        ) == "unknown" &&
            networkTypeValidStatusWord(
                NetworkTypeValidState.VALID,
            ) == "valid" &&
            networkTypeValidStatusWord(
                NetworkTypeValidState.INVALID,
            ) == "invalid"
    }
    check("network type valid: loop line") {
        NetworkTypeValidState.entries.all {
            networkTypeValidLoopLine(it) == ""
        }
    }
    check("network type valid: initial read") {
        activity.contains(
            "NetworkTypeValidState =\n" +
                "        NetworkTypeValidState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkInfoRead()\n" +
                    "        // M6 step 991",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkTypeValidRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network type valid: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkTypeValidRead()",
        ) &&
            !activity.contains(
                "networkTypeValidReceiver",
            )
    }
    check("network type valid: status lines") {
        activity.contains(
            "\"Network type valid: \" +",
        ) &&
            activity.contains(
                "networkTypeValidStatusWord(",
            ) &&
            activity.contains(
                "networkTypeValidLoopLine(",
            )
    }
    check("network type valid: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "ConnectivityManager.isNetworkTypeValid(",
            )
    }
    check("network type valid: own words") {
        NetworkTypeValidState.entries
            .map { networkTypeValidStatusWord(it) }
            .distinct().size ==
            NetworkTypeValidState.entries.size
    }
    accessibilityEnabledStateChecks(seed)
}
