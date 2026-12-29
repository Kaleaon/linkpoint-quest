package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkDefaultActiveState
import app.linkpoint.quest.network.networkDefaultActiveIsNoted
import app.linkpoint.quest.network.networkDefaultActiveLoopLine
import app.linkpoint.quest.network.networkDefaultActiveState
import app.linkpoint.quest.network.networkDefaultActiveStatusWord
import java.io.File

/**
 * ProbeHarness section 1033 (M6 step 979)
 * lives in its own file, like sections
 * 332-1032. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 968-978 read
 * LinkProperties field by
 * field; whether the default
 * network is active was still
 * unread — nothing read
 * isDefaultNetworkActive.
 * Honest shape: only the
 * boolean is read (since API
 * 21, below minSdk 29, no
 * guard); active and inactive
 * are both ordinary and
 * silent; unread is unknown,
 * never inactive.
 * Fix: read at create, re-read
 * on resume (no receiver),
 * flat status always names
 * it, nothing gated, reading
 * rides step 923's
 * ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-DEFAULT-ACTIVE-STATE.md.
 */
internal fun networkDefaultActiveStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkDefaultActiveState.kt",
    )

    // --- 1033. M6, network default-active
    // state, step 979
    // (docs/M6-NETWORK-DEFAULT-ACTIVE-STATE.md).
    check("network default active: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-DEFAULT-ACTIVE-STATE.md",
        ).exists()
    }
    check("network default active: reads classify") {
        networkDefaultActiveState(true) ==
            NetworkDefaultActiveState.ACTIVE &&
            networkDefaultActiveState(false) ==
            NetworkDefaultActiveState.INACTIVE
    }
    check("network default active: unread unknown") {
        networkDefaultActiveState(null) ==
            NetworkDefaultActiveState.UNKNOWN &&
            networkDefaultActiveState(null) !=
            NetworkDefaultActiveState.INACTIVE
    }
    check("network default active: noted never") {
        !networkDefaultActiveIsNoted(
            NetworkDefaultActiveState.UNKNOWN,
        ) &&
            !networkDefaultActiveIsNoted(
                NetworkDefaultActiveState.ACTIVE,
            ) &&
            !networkDefaultActiveIsNoted(
                NetworkDefaultActiveState.INACTIVE,
            )
    }
    check("network default active: flat word") {
        networkDefaultActiveStatusWord(
            NetworkDefaultActiveState.UNKNOWN,
        ) == "unknown" &&
            networkDefaultActiveStatusWord(
                NetworkDefaultActiveState.ACTIVE,
            ) == "default active" &&
            networkDefaultActiveStatusWord(
                NetworkDefaultActiveState.INACTIVE,
            ) == "default inactive"
    }
    check("network default active: loop line") {
        networkDefaultActiveLoopLine(
            NetworkDefaultActiveState.UNKNOWN,
        ) == "" &&
            networkDefaultActiveLoopLine(
                NetworkDefaultActiveState.ACTIVE,
            ) == "" &&
            networkDefaultActiveLoopLine(
                NetworkDefaultActiveState.INACTIVE,
            ) == ""
    }
    check("network default active: initial read") {
        activity.contains(
            "NetworkDefaultActiveState =\n" +
                "        NetworkDefaultActiveState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkWakeOnLanRead()\n" +
                    "        // M6 step 979",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkDefaultActiveRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network default active: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkDefaultActiveRead()",
        ) &&
            !activity.contains(
                "networkDefaultActiveReceiver",
            )
    }
    check("network default active: status lines") {
        activity.contains(
            "\"Network default active: \" +",
        ) &&
            activity.contains(
                "networkDefaultActiveStatusWord(",
            ) &&
            activity.contains(
                "networkDefaultActiveLoopLine(",
            )
    }
    check("network default active: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "cm.isDefaultNetworkActive",
            )
    }
    check("network default active: inactive no fault") {
        networkDefaultActiveLoopLine(
            networkDefaultActiveState(false),
        ) == "" &&
            networkDefaultActiveStatusWord(
                networkDefaultActiveState(false),
            ) != "fault" &&
            !networkDefaultActiveIsNoted(
                networkDefaultActiveState(false),
            )
    }
    check("network default active: own words") {
        networkDefaultActiveStatusWord(
            NetworkDefaultActiveState.ACTIVE,
        ) != networkDefaultActiveStatusWord(
            NetworkDefaultActiveState.INACTIVE,
        ) &&
            networkDefaultActiveLoopLine(
                NetworkDefaultActiveState.ACTIVE,
            ) != " — NETWORK FAULT" &&
            networkDefaultActiveStatusWord(
                NetworkDefaultActiveState.ACTIVE,
            ) != networkDefaultActiveStatusWord(
                NetworkDefaultActiveState.UNKNOWN,
            )
    }
    networkBoundNetworkStateChecks(seed)
}
