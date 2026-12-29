package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkPreferenceState
import app.linkpoint.quest.network.networkPreferenceIsNoted
import app.linkpoint.quest.network.networkPreferenceLoopLine
import app.linkpoint.quest.network.networkPreferenceState
import app.linkpoint.quest.network.networkPreferenceStatusWord
import java.io.File

/**
 * ProbeHarness section 1039 (M6 step 985)
 * lives in its own file, like sections
 * 332-1038. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 983 read the
 * multipath preference and
 * step 984 corrected the
 * data-saver constants; the
 * preferred network type was
 * still unread — nothing read
 * getNetworkPreference.
 * Honest shape: the type is
 * classified whole (mobile 0,
 * wifi 1 the default, mms 2,
 * supl 3, dun 4, hipri 5,
 * wimax 6, bluetooth 7,
 * dummy 8, ethernet 9, vpn
 * 17; deprecated since API
 * 21, still answers a
 * one-shot read); unknown
 * values read unknown; no
 * state speaks in-world.
 * Fix: read at create, re-read
 * on resume (no receiver),
 * flat status always names
 * it, nothing gated, reading
 * rides step 923's
 * ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-PREFERENCE-STATE.md.
 */
internal fun networkPreferenceStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkPreferenceState.kt",
    )

    // --- 1039. M6, network preference
    // state, step 985
    // (docs/M6-NETWORK-PREFERENCE-STATE.md).
    check("network preference: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-PREFERENCE-STATE.md",
        ).exists()
    }
    check("network preference: reads classify") {
        networkPreferenceState(0) ==
            NetworkPreferenceState.MOBILE &&
            networkPreferenceState(1) ==
            NetworkPreferenceState.WIFI &&
            networkPreferenceState(9) ==
            NetworkPreferenceState.ETHERNET &&
            networkPreferenceState(17) ==
            NetworkPreferenceState.VPN
    }
    check("network preference: full table") {
        networkPreferenceState(2) ==
            NetworkPreferenceState.MMS &&
            networkPreferenceState(3) ==
            NetworkPreferenceState.SUPL &&
            networkPreferenceState(4) ==
            NetworkPreferenceState.DUN &&
            networkPreferenceState(5) ==
            NetworkPreferenceState.HIPRI &&
            networkPreferenceState(6) ==
            NetworkPreferenceState.WIMAX &&
            networkPreferenceState(7) ==
            NetworkPreferenceState.BLUETOOTH &&
            networkPreferenceState(8) ==
            NetworkPreferenceState.DUMMY
    }
    check("network preference: unread unknown") {
        networkPreferenceState(null) ==
            NetworkPreferenceState.UNKNOWN &&
            networkPreferenceState(10) ==
            NetworkPreferenceState.UNKNOWN &&
            networkPreferenceState(16) ==
            NetworkPreferenceState.UNKNOWN &&
            networkPreferenceState(-1) ==
            NetworkPreferenceState.UNKNOWN
    }
    check("network preference: none noted") {
        NetworkPreferenceState.entries.none {
            networkPreferenceIsNoted(it)
        }
    }
    check("network preference: flat word") {
        networkPreferenceStatusWord(
            NetworkPreferenceState.UNKNOWN,
        ) == "unknown" &&
            networkPreferenceStatusWord(
                NetworkPreferenceState.WIFI,
            ) == "wifi" &&
            networkPreferenceStatusWord(
                NetworkPreferenceState.VPN,
            ) == "vpn"
    }
    check("network preference: loop line") {
        NetworkPreferenceState.entries.all {
            networkPreferenceLoopLine(it) == ""
        }
    }
    check("network preference: initial read") {
        activity.contains(
            "NetworkPreferenceState =\n" +
                "        NetworkPreferenceState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkMultipathRead()\n" +
                    "        // M6 step 985",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkPreferenceRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network preference: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkPreferenceRead()",
        ) &&
            !activity.contains(
                "networkPreferenceReceiver",
            )
    }
    check("network preference: status lines") {
        activity.contains(
            "\"Network preference: \" +",
        ) &&
            activity.contains(
                "networkPreferenceStatusWord(",
            ) &&
            activity.contains(
                "networkPreferenceLoopLine(",
            )
    }
    check("network preference: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "cm.networkPreference",
            )
    }
    check("network preference: own words") {
        NetworkPreferenceState.entries
            .map { networkPreferenceStatusWord(it) }
            .distinct().size ==
            NetworkPreferenceState.entries.size
    }
    networkBackgroundDataStateChecks(seed)
}
