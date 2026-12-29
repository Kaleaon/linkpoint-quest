package app.linkpoint.quest.tools

import app.linkpoint.quest.network.VpnState
import app.linkpoint.quest.network.vpnIsWarning
import app.linkpoint.quest.network.vpnLoopLine
import app.linkpoint.quest.network.vpnState
import app.linkpoint.quest.network.vpnStatusWord
import java.io.File

/**
 * ProbeHarness section 1000 (M6 step 946)
 * lives in its own file, like sections
 * 332-999. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-945 claimed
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
 * stream mute and metered
 * network; whether the active
 * network runs over a VPN was
 * still unclaimed — nothing read
 * TRANSPORT_VPN, so a tunnel
 * rerouting every grid connection
 * had no word, distinct from
 * connectivity (a validated
 * network exists), metered
 * network (what the link costs),
 * Wi-Fi state (the radio under
 * the tunnel) and data saver.
 * Fix: read at create, re-read
 * on resume (no receiver — the
 * family's only broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and not a VPN
 * signal), flat status always
 * names it, in-world line speaks
 * only while active, unknown
 * never alarms and is not
 * inactive, nothing gated, no
 * VPN-changing ask, reading
 * rides step 923's declared
 * ACCESS_NETWORK_STATE, no
 * manifest change. Shell-owned,
 * no SEAM, no wire. Docs:
 * docs/M6-VPN-STATE.md.
 */
internal fun vpnStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/VpnState.kt",
    )

    // --- 1000. M6, VPN state,
    // step 946
    // (docs/M6-VPN-STATE.md).
    check("vpn: doc exists") {
        File(
            seed,
            "docs/M6-VPN-STATE.md",
        ).exists()
    }
    check("vpn: reads classify") {
        vpnState(true) ==
            VpnState.ACTIVE &&
            vpnState(false) ==
            VpnState.INACTIVE
    }
    check("vpn: unread is unknown, not inactive") {
        vpnState(null) ==
            VpnState.UNKNOWN &&
            vpnState(null) !=
            VpnState.INACTIVE
    }
    check("vpn: warning only active") {
        !vpnIsWarning(
            VpnState.UNKNOWN,
        ) &&
            !vpnIsWarning(
                VpnState.INACTIVE,
            ) &&
            vpnIsWarning(
                VpnState.ACTIVE,
            )
    }
    check("vpn: flat word names state") {
        vpnStatusWord(
            VpnState.UNKNOWN,
        ) == "unknown" &&
            vpnStatusWord(
                VpnState.ACTIVE,
            ) == "active" &&
            vpnStatusWord(
                VpnState.INACTIVE,
            ) == "inactive"
    }
    check("vpn: loop line speaks only active") {
        vpnLoopLine(
            VpnState.UNKNOWN,
        ) == "" &&
            vpnLoopLine(
                VpnState.INACTIVE,
            ) == "" &&
            vpnLoopLine(
                VpnState.ACTIVE,
            ) == " — VPN ACTIVE"
    }
    check("vpn: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the metered network read,
        // before
        // first render.
        activity.contains(
            "private var vpnStateValue: " +
                "VpnState =\n" +
                "        VpnState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyMeteredNetworkRead()\n" +
                    "        // M6 step 946",
            ).let { tail ->
                tail.indexOf(
                    "applyVpnRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("vpn: resume re-read, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyVpnRead()") &&
            !activity.contains(
                "vpnReceiver",
            )
    }
    check("vpn: status lines carry it") {
        activity.contains("\"VPN: \" +") &&
            activity.contains(
                "vpnStatusWord(",
            ) &&
            activity.contains(
                "vpnLoopLine(",
            )
    }
    check("vpn: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "TRANSPORT_VPN",
            )
    }
    check("vpn: active is not metered or radio") {
        // An active VPN warns on
        // its own word even though
        // connectivity, metered
        // network and Wi-Fi may
        // read fine.
        vpnState(true) !=
            VpnState.INACTIVE &&
            vpnLoopLine(
                vpnState(true),
            ) != ""
    }
    check("vpn: each state own word") {
        vpnLoopLine(
            VpnState.ACTIVE,
        ) != vpnLoopLine(
            VpnState.INACTIVE,
        ) &&
            vpnStatusWord(
                VpnState.INACTIVE,
            ) != vpnStatusWord(
                VpnState.UNKNOWN,
            )
    }
    captivePortalStateChecks(seed)
}
