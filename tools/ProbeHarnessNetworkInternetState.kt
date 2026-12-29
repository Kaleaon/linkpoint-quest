package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkInternetState
import app.linkpoint.quest.network.networkInternetIsWarning
import app.linkpoint.quest.network.networkInternetLoopLine
import app.linkpoint.quest.network.networkInternetState
import app.linkpoint.quest.network.networkInternetStatusWord
import java.io.File

/**
 * ProbeHarness section 1007 (M6 step 953)
 * lives in its own file, like sections
 * 332-1006. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-952 claimed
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
 * network trusted and network
 * internet; whether
 * the active network
 * offers internet access
 * was still unclaimed — nothing
 * read NET_CAPABILITY_INTERNET,
 * so a no-internet network
 * behind a joined, validated
 * network had no word, distinct
 * from
 * connectivity (a validated
 * network exists), metered
 * network (what the link costs),
 * VPN (a tunnel over the link),
 * captive portal (a sign-in
 * page), network restricted
 * (not for general use), network
 * trusted (platform vouches),
 * internet (foreground use),
 * Wi-Fi
 * state (the radio) and data
 * saver.
 * Fix: read at create, re-read
 * on resume (no receiver — the
 * family's only broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and not an
 * internet-network signal),
 * flat status always names it,
 * in-world line speaks only while
 * no internet, unknown never
 * alarms and is not internet
 * access,
 * nothing gated, no
 * network-changing ask, reading
 * rides step 923's declared
 * ACCESS_NETWORK_STATE, no
 * manifest change. Shell-owned,
 * no SEAM, no wire. Docs:
 * docs/M6-NETWORK-INTERNET-STATE.md.
 */
internal fun networkInternetStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkInternetState.kt",
    )

    // --- 1007. M6, network internet
    // state, step 953
    // (docs/M6-NETWORK-INTERNET-STATE.md).
    check("network internet: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-INTERNET-STATE.md",
        ).exists()
    }
    check("network internet: reads classify") {
        networkInternetState(true) ==
            NetworkInternetState.HAS_INTERNET &&
            networkInternetState(false) ==
            NetworkInternetState.NO_INTERNET
    }
    check("network internet: unread is unknown, no internet") {
        networkInternetState(null) ==
            NetworkInternetState.UNKNOWN &&
            networkInternetState(null) !=
            NetworkInternetState.HAS_INTERNET
    }
    check("network internet: warning only no internet") {
        !networkInternetIsWarning(
            NetworkInternetState.UNKNOWN,
        ) &&
            !networkInternetIsWarning(
                NetworkInternetState.HAS_INTERNET,
            ) &&
            networkInternetIsWarning(
                NetworkInternetState.NO_INTERNET,
            )
    }
    check("network internet: flat word names state") {
        networkInternetStatusWord(
            NetworkInternetState.UNKNOWN,
        ) == "unknown" &&
            networkInternetStatusWord(
                NetworkInternetState.HAS_INTERNET,
            ) == "has internet" &&
            networkInternetStatusWord(
                NetworkInternetState.NO_INTERNET,
            ) == "no internet"
    }
    check("network internet: loop line speaks only no internet") {
        networkInternetLoopLine(
            NetworkInternetState.UNKNOWN,
        ) == "" &&
            networkInternetLoopLine(
                NetworkInternetState.HAS_INTERNET,
            ) == "" &&
            networkInternetLoopLine(
                NetworkInternetState.NO_INTERNET,
            ) == " — NETWORK NO INTERNET"
    }
    check("network internet: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the network-internet read,
        // before first render.
        activity.contains(
            "private var networkInternetStateValue: " +
                "NetworkInternetState =\n" +
                "        NetworkInternetState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkForegroundRead()\n" +
                    "        // M6 step 953",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkInternetRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network internet: resume re-read, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkInternetRead()") &&
            !activity.contains(
                "networkInternetReceiver",
            )
    }
    check("network internet: status lines carry it") {
        activity.contains("\"Network internet: \" +") &&
            activity.contains(
                "networkInternetStatusWord(",
            ) &&
            activity.contains(
                "networkInternetLoopLine(",
            )
    }
    check("network internet: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "NET_CAPABILITY_INTERNET",
            )
    }
    check("network internet: no internet is not connectivity or internet") {
        // A no-internet network
        // warns on its own word even
        // though the network joined
        // and connectivity, metered
        // network, VPN, captive portal
        // and network trusted may
        // read fine.
        networkInternetState(false) !=
            NetworkInternetState.HAS_INTERNET &&
            networkInternetLoopLine(
                networkInternetState(false),
            ) != ""
    }
    check("network internet: each state own word") {
        networkInternetLoopLine(
            NetworkInternetState.NO_INTERNET,
        ) != networkInternetLoopLine(
            NetworkInternetState.HAS_INTERNET,
        ) &&
            networkInternetStatusWord(
                NetworkInternetState.HAS_INTERNET,
            ) != networkInternetStatusWord(
                NetworkInternetState.UNKNOWN,
            )
    }
    networkNotVpnStateChecks(seed)
}
