package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkSuspendedState
import app.linkpoint.quest.network.networkSuspendedIsWarning
import app.linkpoint.quest.network.networkSuspendedLoopLine
import app.linkpoint.quest.network.networkSuspendedState
import app.linkpoint.quest.network.networkSuspendedStatusWord
import java.io.File

/**
 * ProbeHarness section 1002 (M6 step 948)
 * lives in its own file, like sections
 * 332-1001. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-947 claimed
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
 * VPN and captive portal; whether
 * the active network is suspended
 * was still unclaimed — nothing
 * read NET_CAPABILITY_NOT_SUSPENDED,
 * so a suspended network stalling
 * grid traffic behind a joined,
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
 * suspended-network signal), flat
 * status always names it,
 * in-world line speaks only while
 * suspended, unknown never alarms
 * and is not not-suspended,
 * nothing gated, no
 * network-changing ask, reading
 * rides step 923's declared
 * ACCESS_NETWORK_STATE, no
 * manifest change. Shell-owned,
 * no SEAM, no wire. Docs:
 * docs/M6-NETWORK-SUSPENDED-STATE.md.
 */
internal fun networkSuspendedStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkSuspendedState.kt",
    )

    // --- 1002. M6, network suspended state,
    // step 948
    // (docs/M6-NETWORK-SUSPENDED-STATE.md).
    check("network suspended: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-SUSPENDED-STATE.md",
        ).exists()
    }
    check("network suspended: reads classify") {
        // The raw answer is the
        // NOT_SUSPENDED capability:
        // present is not suspended,
        // absent is suspended.
        networkSuspendedState(true) ==
            NetworkSuspendedState.NOT_SUSPENDED &&
            networkSuspendedState(false) ==
            NetworkSuspendedState.SUSPENDED
    }
    check("network suspended: unread is unknown, not not-suspended") {
        networkSuspendedState(null) ==
            NetworkSuspendedState.UNKNOWN &&
            networkSuspendedState(null) !=
            NetworkSuspendedState.NOT_SUSPENDED
    }
    check("network suspended: warning only suspended") {
        !networkSuspendedIsWarning(
            NetworkSuspendedState.UNKNOWN,
        ) &&
            !networkSuspendedIsWarning(
                NetworkSuspendedState.NOT_SUSPENDED,
            ) &&
            networkSuspendedIsWarning(
                NetworkSuspendedState.SUSPENDED,
            )
    }
    check("network suspended: flat word names state") {
        networkSuspendedStatusWord(
            NetworkSuspendedState.UNKNOWN,
        ) == "unknown" &&
            networkSuspendedStatusWord(
                NetworkSuspendedState.SUSPENDED,
            ) == "suspended" &&
            networkSuspendedStatusWord(
                NetworkSuspendedState.NOT_SUSPENDED,
            ) == "not suspended"
    }
    check("network suspended: loop line speaks only suspended") {
        networkSuspendedLoopLine(
            NetworkSuspendedState.UNKNOWN,
        ) == "" &&
            networkSuspendedLoopLine(
                NetworkSuspendedState.NOT_SUSPENDED,
            ) == "" &&
            networkSuspendedLoopLine(
                NetworkSuspendedState.SUSPENDED,
            ) == " — NETWORK SUSPENDED"
    }
    check("network suspended: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the captive-portal read,
        // before first render.
        activity.contains(
            "private var networkSuspendedStateValue: " +
                "NetworkSuspendedState =\n" +
                "        NetworkSuspendedState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyCaptivePortalRead()\n" +
                    "        // M6 step 948",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkSuspendedRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network suspended: resume re-read, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkSuspendedRead()") &&
            !activity.contains(
                "networkSuspendedReceiver",
            )
    }
    check("network suspended: status lines carry it") {
        activity.contains("\"Network suspended: \" +") &&
            activity.contains(
                "networkSuspendedStatusWord(",
            ) &&
            activity.contains(
                "networkSuspendedLoopLine(",
            )
    }
    check("network suspended: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "NET_CAPABILITY_NOT_SUSPENDED",
            )
    }
    check("network suspended: suspended is not connectivity or portal") {
        // A suspended network warns on
        // its own word even though
        // the network joined and
        // connectivity, metered
        // network, VPN and captive
        // portal may read fine.
        networkSuspendedState(false) !=
            NetworkSuspendedState.NOT_SUSPENDED &&
            networkSuspendedLoopLine(
                networkSuspendedState(false),
            ) != ""
    }
    check("network suspended: each state own word") {
        networkSuspendedLoopLine(
            NetworkSuspendedState.SUSPENDED,
        ) != networkSuspendedLoopLine(
            NetworkSuspendedState.NOT_SUSPENDED,
        ) &&
            networkSuspendedStatusWord(
                NetworkSuspendedState.NOT_SUSPENDED,
            ) != networkSuspendedStatusWord(
                NetworkSuspendedState.UNKNOWN,
            )
    }
    networkCongestedStateChecks(seed)
}
