package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkTemporarilyNotMeteredState
import app.linkpoint.quest.network.networkTemporarilyNotMeteredIsNoted
import app.linkpoint.quest.network.networkTemporarilyNotMeteredLoopLine
import app.linkpoint.quest.network.networkTemporarilyNotMeteredState
import app.linkpoint.quest.network.networkTemporarilyNotMeteredStatusWord
import java.io.File

/**
 * ProbeHarness section 1010 (M6 step 956)
 * lives in its own file, like sections
 * 332-1009. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-955 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen, keyguard,
 * do-not-disturb, ringer mode,
 * Wi-Fi radio, microphone mute,
 * audio mode, Bluetooth SCO,
 * speakerphone, Bluetooth A2DP,
 * stream mute, metered network,
 * VPN, captive portal,
 * network suspended, network
 * congested, network restricted,
 * network trusted, network
 * foreground, network internet,
 * network not-VPN and network
 * not-metered; whether the
 * platform says the active
 * network is temporarily not
 * metered was still unclaimed —
 * nothing read
 * NET_CAPABILITY_TEMPORARILY_
 * NOT_METERED, so a grace
 * window had no word, distinct
 * from network not-metered
 * (955, the standing affirmation
 * whose absence does mean
 * metered), metered network
 * (945), connectivity, network
 * not-VPN, captive portal,
 * network restricted, network
 * trusted, network foreground,
 * network internet, Wi-Fi state
 * and data saver. Honest shape:
 * absence is the normal state
 * and does not prove metered,
 * so it never warns; only
 * presence speaks in-world, as
 * a positive note.
 * Fix: read at create, re-read
 * on resume (no receiver — the
 * family's only broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and not a
 * temporarily-not-metered
 * signal), flat status always
 * names it, in-world line
 * notes only a present grace
 * window, unknown never alarms
 * and is not temporarily not
 * metered, nothing gated, no
 * network-changing ask, reading
 * rides step 923's declared
 * ACCESS_NETWORK_STATE, no
 * manifest change.
 * Shell-owned, no SEAM, no wire.
 * Docs:
 * docs/M6-NETWORK-TEMPORARILY-
 * NOT-METERED-STATE.md.
 */
internal fun networkTemporarilyNotMeteredStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkTemporarilyNotMeteredState.kt",
    )

    // --- 1010. M6, network temporarily
    // not-metered state, step 956
    // (docs/M6-NETWORK-TEMPORARILY-
    // NOT-METERED-STATE.md).
    check("network temporarily not metered: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-TEMPORARILY-NOT-METERED-STATE.md",
        ).exists()
    }
    check("network temporarily not metered: reads classify") {
        networkTemporarilyNotMeteredState(true) ==
            NetworkTemporarilyNotMeteredState.TEMPORARILY_NOT_METERED &&
            networkTemporarilyNotMeteredState(false) ==
            NetworkTemporarilyNotMeteredState.NOT_TEMPORARILY_NOT_METERED
    }
    check("network temporarily not metered: unread is unknown, not temporarily not metered") {
        networkTemporarilyNotMeteredState(null) ==
            NetworkTemporarilyNotMeteredState.UNKNOWN &&
            networkTemporarilyNotMeteredState(null) !=
            NetworkTemporarilyNotMeteredState.TEMPORARILY_NOT_METERED
    }
    check("network temporarily not metered: noted only when present") {
        !networkTemporarilyNotMeteredIsNoted(
            NetworkTemporarilyNotMeteredState.UNKNOWN,
        ) &&
            !networkTemporarilyNotMeteredIsNoted(
                NetworkTemporarilyNotMeteredState.NOT_TEMPORARILY_NOT_METERED,
            ) &&
            networkTemporarilyNotMeteredIsNoted(
                NetworkTemporarilyNotMeteredState.TEMPORARILY_NOT_METERED,
            )
    }
    check("network temporarily not metered: flat word names state") {
        networkTemporarilyNotMeteredStatusWord(
            NetworkTemporarilyNotMeteredState.UNKNOWN,
        ) == "unknown" &&
            networkTemporarilyNotMeteredStatusWord(
                NetworkTemporarilyNotMeteredState.TEMPORARILY_NOT_METERED,
            ) == "temporarily not metered" &&
            networkTemporarilyNotMeteredStatusWord(
                NetworkTemporarilyNotMeteredState.NOT_TEMPORARILY_NOT_METERED,
            ) == "not temporarily not metered"
    }
    check("network temporarily not metered: loop line notes only present") {
        networkTemporarilyNotMeteredLoopLine(
            NetworkTemporarilyNotMeteredState.UNKNOWN,
        ) == "" &&
            networkTemporarilyNotMeteredLoopLine(
                NetworkTemporarilyNotMeteredState.NOT_TEMPORARILY_NOT_METERED,
            ) == "" &&
            networkTemporarilyNotMeteredLoopLine(
                NetworkTemporarilyNotMeteredState.TEMPORARILY_NOT_METERED,
            ) == " — NETWORK TEMPORARILY NOT METERED"
    }
    check("network temporarily not metered: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the network-not-metered
        // read, before first render.
        activity.contains(
            "NetworkTemporarilyNotMeteredState =\n" +
                "        NetworkTemporarilyNotMeteredState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkNotMeteredRead()\n" +
                    "        // M6 step 956",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkTemporarilyNotMeteredRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network temporarily not metered: resume re-read, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkTemporarilyNotMeteredRead()") &&
            !activity.contains(
                "networkTemporarilyNotMeteredReceiver",
            )
    }
    check("network temporarily not metered: status lines carry it") {
        activity.contains(
            "\"Network temporarily not metered: \" +",
        ) &&
            activity.contains(
                "networkTemporarilyNotMeteredStatusWord(",
            ) &&
            activity.contains(
                "networkTemporarilyNotMeteredLoopLine(",
            )
    }
    check("network temporarily not metered: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "NET_CAPABILITY_TEMPORARILY_NOT_METERED",
            )
    }
    check("network temporarily not metered: absence is not metered") {
        // Absence is the ordinary
        // state: it must not speak
        // in-world and must not be
        // worded as a metered
        // verdict — that is step
        // 955's NOT_METERED job.
        networkTemporarilyNotMeteredLoopLine(
            networkTemporarilyNotMeteredState(false),
        ) == "" &&
            networkTemporarilyNotMeteredStatusWord(
                networkTemporarilyNotMeteredState(false),
            ) != "metered" &&
            !networkTemporarilyNotMeteredIsNoted(
                networkTemporarilyNotMeteredState(false),
            )
    }
    check("network temporarily not metered: each state own word") {
        networkTemporarilyNotMeteredLoopLine(
            NetworkTemporarilyNotMeteredState.TEMPORARILY_NOT_METERED,
        ) != networkTemporarilyNotMeteredLoopLine(
            NetworkTemporarilyNotMeteredState.NOT_TEMPORARILY_NOT_METERED,
        ) &&
            networkTemporarilyNotMeteredLoopLine(
                NetworkTemporarilyNotMeteredState.TEMPORARILY_NOT_METERED,
            ) != " — NETWORK METERED" &&
            networkTemporarilyNotMeteredStatusWord(
                NetworkTemporarilyNotMeteredState.TEMPORARILY_NOT_METERED,
            ) != networkTemporarilyNotMeteredStatusWord(
                NetworkTemporarilyNotMeteredState.UNKNOWN,
            )
    }
    networkWifiP2pStateChecks(seed)
}
