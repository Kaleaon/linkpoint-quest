package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkNotVpnState
import app.linkpoint.quest.network.networkNotVpnIsWarning
import app.linkpoint.quest.network.networkNotVpnLoopLine
import app.linkpoint.quest.network.networkNotVpnState
import app.linkpoint.quest.network.networkNotVpnStatusWord
import java.io.File

/**
 * ProbeHarness section 1008 (M6 step 954)
 * lives in its own file, like sections
 * 332-1007. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-953 claimed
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
 * foreground and network
 * internet; whether the platform
 * affirms the active network is
 * not a VPN was still unclaimed
 * — nothing read
 * NET_CAPABILITY_NOT_VPN, so a
 * VPN network on this capability
 * signal had no word, distinct
 * from VPN (946, the
 * TRANSPORT_VPN transport type,
 * a different platform signal),
 * connectivity (a validated
 * network exists), metered
 * network (what the link costs),
 * captive portal (a sign-in
 * page), network restricted
 * (not for general use), network
 * trusted (platform vouches),
 * network foreground (foreground
 * use), network internet
 * (internet access), Wi-Fi
 * state (the radio) and data
 * saver.
 * Fix: read at create, re-read
 * on resume (no receiver — the
 * family's only broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and not a not-VPN
 * signal), flat status always
 * names it, in-world line speaks
 * only while VPN, unknown never
 * alarms and is not not-VPN,
 * nothing gated, no
 * network-changing ask, reading
 * rides step 923's declared
 * ACCESS_NETWORK_STATE, no
 * manifest change. Shell-owned,
 * no SEAM, no wire. Docs:
 * docs/M6-NETWORK-NOT-VPN-STATE.md.
 */
internal fun networkNotVpnStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkNotVpnState.kt",
    )

    // --- 1008. M6, network not-VPN
    // state, step 954
    // (docs/M6-NETWORK-NOT-VPN-STATE.md).
    check("network not vpn: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-NOT-VPN-STATE.md",
        ).exists()
    }
    check("network not vpn: reads classify") {
        networkNotVpnState(true) ==
            NetworkNotVpnState.NOT_VPN &&
            networkNotVpnState(false) ==
            NetworkNotVpnState.VPN
    }
    check("network not vpn: unread is unknown, not not-vpn") {
        networkNotVpnState(null) ==
            NetworkNotVpnState.UNKNOWN &&
            networkNotVpnState(null) !=
            NetworkNotVpnState.NOT_VPN
    }
    check("network not vpn: warning only vpn") {
        !networkNotVpnIsWarning(
            NetworkNotVpnState.UNKNOWN,
        ) &&
            !networkNotVpnIsWarning(
                NetworkNotVpnState.NOT_VPN,
            ) &&
            networkNotVpnIsWarning(
                NetworkNotVpnState.VPN,
            )
    }
    check("network not vpn: flat word names state") {
        networkNotVpnStatusWord(
            NetworkNotVpnState.UNKNOWN,
        ) == "unknown" &&
            networkNotVpnStatusWord(
                NetworkNotVpnState.NOT_VPN,
            ) == "not VPN" &&
            networkNotVpnStatusWord(
                NetworkNotVpnState.VPN,
            ) == "VPN"
    }
    check("network not vpn: loop line speaks only vpn") {
        networkNotVpnLoopLine(
            NetworkNotVpnState.UNKNOWN,
        ) == "" &&
            networkNotVpnLoopLine(
                NetworkNotVpnState.NOT_VPN,
            ) == "" &&
            networkNotVpnLoopLine(
                NetworkNotVpnState.VPN,
            ) == " — NETWORK VPN"
    }
    check("network not vpn: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the network-internet read,
        // before first render.
        activity.contains(
            "private var networkNotVpnStateValue: " +
                "NetworkNotVpnState =\n" +
                "        NetworkNotVpnState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkInternetRead()\n" +
                    "        // M6 step 954",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkNotVpnRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network not vpn: resume re-read, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkNotVpnRead()") &&
            !activity.contains(
                "networkNotVpnReceiver",
            )
    }
    check("network not vpn: status lines carry it") {
        activity.contains("\"Network not VPN: \" +") &&
            activity.contains(
                "networkNotVpnStatusWord(",
            ) &&
            activity.contains(
                "networkNotVpnLoopLine(",
            )
    }
    check("network not vpn: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "NET_CAPABILITY_NOT_VPN",
            )
    }
    check("network not vpn: vpn is not connectivity or not-vpn") {
        // A VPN network warns on its
        // own word even though the
        // network joined and
        // connectivity, metered
        // network, captive portal,
        // network trusted and network
        // internet may read fine.
        networkNotVpnState(false) !=
            NetworkNotVpnState.NOT_VPN &&
            networkNotVpnLoopLine(
                networkNotVpnState(false),
            ) != ""
    }
    check("network not vpn: each state own word") {
        networkNotVpnLoopLine(
            NetworkNotVpnState.VPN,
        ) != networkNotVpnLoopLine(
            NetworkNotVpnState.NOT_VPN,
        ) &&
            networkNotVpnStatusWord(
                NetworkNotVpnState.NOT_VPN,
            ) != networkNotVpnStatusWord(
                NetworkNotVpnState.UNKNOWN,
            )
    }
    networkNotMeteredStateChecks(seed)
}
