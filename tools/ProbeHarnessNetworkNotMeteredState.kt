package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkNotMeteredState
import app.linkpoint.quest.network.networkNotMeteredIsWarning
import app.linkpoint.quest.network.networkNotMeteredLoopLine
import app.linkpoint.quest.network.networkNotMeteredState
import app.linkpoint.quest.network.networkNotMeteredStatusWord
import java.io.File

/**
 * ProbeHarness section 1009 (M6 step 955)
 * lives in its own file, like sections
 * 332-1008. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-954 claimed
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
 * foreground, network internet
 * and network not-VPN; whether
 * the platform affirms the active
 * network is not metered was
 * still unclaimed — nothing read
 * NET_CAPABILITY_NOT_METERED, so
 * a metered network on this
 * capability signal had no word,
 * distinct from metered network
 * (945, the isActiveNetworkMetered
 * read, a different platform
 * signal), connectivity (a
 * validated network exists),
 * network not-VPN (the tunnel
 * affirmation), captive portal
 * (a sign-in page), network
 * restricted (not for general
 * use), network trusted
 * (platform vouches), network
 * foreground (foreground use),
 * network internet (internet
 * access), Wi-Fi state (the
 * radio) and data saver.
 * Fix: read at create, re-read
 * on resume (no receiver — the
 * family's only broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and not a
 * not-metered signal), flat
 * status always names it,
 * in-world line speaks only
 * while metered (NETWORK
 * METERED, apart from step
 * 945's METERED NETWORK),
 * unknown never alarms and is
 * not not-metered, nothing
 * gated, no network-changing
 * ask, reading rides step 923's
 * declared ACCESS_NETWORK_STATE,
 * no manifest change.
 * Shell-owned, no SEAM, no wire.
 * Docs:
 * docs/M6-NETWORK-NOT-METERED-STATE.md.
 */
internal fun networkNotMeteredStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkNotMeteredState.kt",
    )

    // --- 1009. M6, network not-metered
    // state, step 955
    // (docs/M6-NETWORK-NOT-METERED-STATE.md).
    check("network not metered: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-NOT-METERED-STATE.md",
        ).exists()
    }
    check("network not metered: reads classify") {
        networkNotMeteredState(true) ==
            NetworkNotMeteredState.NOT_METERED &&
            networkNotMeteredState(false) ==
            NetworkNotMeteredState.METERED
    }
    check("network not metered: unread is unknown, not not-metered") {
        networkNotMeteredState(null) ==
            NetworkNotMeteredState.UNKNOWN &&
            networkNotMeteredState(null) !=
            NetworkNotMeteredState.NOT_METERED
    }
    check("network not metered: warning only metered") {
        !networkNotMeteredIsWarning(
            NetworkNotMeteredState.UNKNOWN,
        ) &&
            !networkNotMeteredIsWarning(
                NetworkNotMeteredState.NOT_METERED,
            ) &&
            networkNotMeteredIsWarning(
                NetworkNotMeteredState.METERED,
            )
    }
    check("network not metered: flat word names state") {
        networkNotMeteredStatusWord(
            NetworkNotMeteredState.UNKNOWN,
        ) == "unknown" &&
            networkNotMeteredStatusWord(
                NetworkNotMeteredState.NOT_METERED,
            ) == "not metered" &&
            networkNotMeteredStatusWord(
                NetworkNotMeteredState.METERED,
            ) == "metered"
    }
    check("network not metered: loop line speaks only metered") {
        networkNotMeteredLoopLine(
            NetworkNotMeteredState.UNKNOWN,
        ) == "" &&
            networkNotMeteredLoopLine(
                NetworkNotMeteredState.NOT_METERED,
            ) == "" &&
            networkNotMeteredLoopLine(
                NetworkNotMeteredState.METERED,
            ) == " — NETWORK METERED"
    }
    check("network not metered: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the network-not-VPN read,
        // before first render.
        activity.contains(
            "private var networkNotMeteredStateValue: " +
                "NetworkNotMeteredState =\n" +
                "        NetworkNotMeteredState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkNotVpnRead()\n" +
                    "        // M6 step 955",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkNotMeteredRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network not metered: resume re-read, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkNotMeteredRead()") &&
            !activity.contains(
                "networkNotMeteredReceiver",
            )
    }
    check("network not metered: status lines carry it") {
        activity.contains("\"Network not metered: \" +") &&
            activity.contains(
                "networkNotMeteredStatusWord(",
            ) &&
            activity.contains(
                "networkNotMeteredLoopLine(",
            )
    }
    check("network not metered: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "NET_CAPABILITY_NOT_METERED",
            )
    }
    check("network not metered: metered is not connectivity or not-metered") {
        // A metered network warns on
        // its own word even though
        // the network joined and
        // connectivity, metered
        // network (945), captive
        // portal, network trusted
        // and network internet may
        // read fine.
        networkNotMeteredState(false) !=
            NetworkNotMeteredState.NOT_METERED &&
            networkNotMeteredLoopLine(
                networkNotMeteredState(false),
            ) != ""
    }
    check("network not metered: each state own word") {
        networkNotMeteredLoopLine(
            NetworkNotMeteredState.METERED,
        ) != networkNotMeteredLoopLine(
            NetworkNotMeteredState.NOT_METERED,
        ) &&
            networkNotMeteredLoopLine(
                NetworkNotMeteredState.METERED,
            ) != " — METERED NETWORK" &&
            networkNotMeteredStatusWord(
                NetworkNotMeteredState.NOT_METERED,
            ) != networkNotMeteredStatusWord(
                NetworkNotMeteredState.UNKNOWN,
            )
    }
    networkTemporarilyNotMeteredStateChecks(seed)
}
