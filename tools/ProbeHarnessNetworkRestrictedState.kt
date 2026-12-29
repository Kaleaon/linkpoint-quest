package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkRestrictedState
import app.linkpoint.quest.network.networkRestrictedIsWarning
import app.linkpoint.quest.network.networkRestrictedLoopLine
import app.linkpoint.quest.network.networkRestrictedState
import app.linkpoint.quest.network.networkRestrictedStatusWord
import java.io.File

/**
 * ProbeHarness section 1004 (M6 step 950)
 * lives in its own file, like sections
 * 332-1003. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-949 claimed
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
 * network suspended and network
 * congested; whether
 * the active network is restricted
 * was still unclaimed — nothing
 * read NET_CAPABILITY_NOT_RESTRICTED,
 * so a restricted network not
 * available for general use
 * behind a joined,
 * validated network had no word,
 * distinct from connectivity (a
 * validated network exists),
 * metered network (what the link
 * costs), VPN (a tunnel over the
 * link), captive portal (a
 * sign-in page), Wi-Fi state (the
 * radio) and data saver.
 * Fix: read at create, re-read
 * on resume (no receiver — the
 * family's only broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and not a
 * restricted-network signal), flat
 * status always names it,
 * in-world line speaks only while
 * restricted, unknown never alarms
 * and is not not-restricted,
 * nothing gated, no
 * network-changing ask, reading
 * rides step 923's declared
 * ACCESS_NETWORK_STATE, no
 * manifest change. Shell-owned,
 * no SEAM, no wire. Docs:
 * docs/M6-NETWORK-RESTRICTED-STATE.md.
 */
internal fun networkRestrictedStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkRestrictedState.kt",
    )

    // --- 1004. M6, network restricted state,
    // step 950
    // (docs/M6-NETWORK-RESTRICTED-STATE.md).
    check("network restricted: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-RESTRICTED-STATE.md",
        ).exists()
    }
    check("network restricted: reads classify") {
        // The raw answer is the
        // NOT_RESTRICTED capability:
        // present is not restricted,
        // absent is restricted.
        networkRestrictedState(true) ==
            NetworkRestrictedState.NOT_RESTRICTED &&
            networkRestrictedState(false) ==
            NetworkRestrictedState.RESTRICTED
    }
    check("network restricted: unread is unknown, not not-restricted") {
        networkRestrictedState(null) ==
            NetworkRestrictedState.UNKNOWN &&
            networkRestrictedState(null) !=
            NetworkRestrictedState.NOT_RESTRICTED
    }
    check("network restricted: warning only restricted") {
        !networkRestrictedIsWarning(
            NetworkRestrictedState.UNKNOWN,
        ) &&
            !networkRestrictedIsWarning(
                NetworkRestrictedState.NOT_RESTRICTED,
            ) &&
            networkRestrictedIsWarning(
                NetworkRestrictedState.RESTRICTED,
            )
    }
    check("network restricted: flat word names state") {
        networkRestrictedStatusWord(
            NetworkRestrictedState.UNKNOWN,
        ) == "unknown" &&
            networkRestrictedStatusWord(
                NetworkRestrictedState.RESTRICTED,
            ) == "restricted" &&
            networkRestrictedStatusWord(
                NetworkRestrictedState.NOT_RESTRICTED,
            ) == "not restricted"
    }
    check("network restricted: loop line speaks only restricted") {
        networkRestrictedLoopLine(
            NetworkRestrictedState.UNKNOWN,
        ) == "" &&
            networkRestrictedLoopLine(
                NetworkRestrictedState.NOT_RESTRICTED,
            ) == "" &&
            networkRestrictedLoopLine(
                NetworkRestrictedState.RESTRICTED,
            ) == " — NETWORK RESTRICTED"
    }
    check("network restricted: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the network-congested read,
        // before first render.
        activity.contains(
            "private var networkRestrictedStateValue: " +
                "NetworkRestrictedState =\n" +
                "        NetworkRestrictedState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkCongestedRead()\n" +
                    "        // M6 step 950",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkRestrictedRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network restricted: resume re-read, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkRestrictedRead()") &&
            !activity.contains(
                "networkRestrictedReceiver",
            )
    }
    check("network restricted: status lines carry it") {
        activity.contains("\"Network restricted: \" +") &&
            activity.contains(
                "networkRestrictedStatusWord(",
            ) &&
            activity.contains(
                "networkRestrictedLoopLine(",
            )
    }
    check("network restricted: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "NET_CAPABILITY_NOT_RESTRICTED",
            )
    }
    check("network restricted: restricted is not connectivity or congested") {
        // A restricted network warns on
        // its own word even though
        // the network joined and
        // connectivity, metered
        // network, VPN, captive portal
        // and network congested may
        // read fine.
        networkRestrictedState(false) !=
            NetworkRestrictedState.NOT_RESTRICTED &&
            networkRestrictedLoopLine(
                networkRestrictedState(false),
            ) != ""
    }
    check("network restricted: each state own word") {
        networkRestrictedLoopLine(
            NetworkRestrictedState.RESTRICTED,
        ) != networkRestrictedLoopLine(
            NetworkRestrictedState.NOT_RESTRICTED,
        ) &&
            networkRestrictedStatusWord(
                NetworkRestrictedState.NOT_RESTRICTED,
            ) != networkRestrictedStatusWord(
                NetworkRestrictedState.UNKNOWN,
            )
    }
    networkTrustedStateChecks(seed)
}
