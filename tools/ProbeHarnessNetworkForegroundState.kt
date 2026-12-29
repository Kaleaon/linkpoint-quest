package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkForegroundState
import app.linkpoint.quest.network.networkForegroundIsWarning
import app.linkpoint.quest.network.networkForegroundLoopLine
import app.linkpoint.quest.network.networkForegroundState
import app.linkpoint.quest.network.networkForegroundStatusWord
import java.io.File

/**
 * ProbeHarness section 1006 (M6 step 952)
 * lives in its own file, like sections
 * 332-1005. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-951 claimed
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
 * congested, network restricted
 * and network trusted; whether
 * the active network is
 * available for foreground use
 * was still unclaimed — nothing
 * read NET_CAPABILITY_FOREGROUND,
 * so a not-foreground network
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
 * Wi-Fi
 * state (the radio) and data
 * saver.
 * Fix: read at create, re-read
 * on resume (no receiver — the
 * family's only broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and not a
 * foreground-network signal),
 * flat status always names it,
 * in-world line speaks only while
 * not foreground, unknown never
 * alarms and is not foreground,
 * nothing gated, no
 * network-changing ask, reading
 * rides step 923's declared
 * ACCESS_NETWORK_STATE, no
 * manifest change. Shell-owned,
 * no SEAM, no wire. Docs:
 * docs/M6-NETWORK-FOREGROUND-STATE.md.
 */
internal fun networkForegroundStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkForegroundState.kt",
    )

    // --- 1006. M6, network foreground
    // state, step 952
    // (docs/M6-NETWORK-FOREGROUND-STATE.md).
    check("network foreground: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-FOREGROUND-STATE.md",
        ).exists()
    }
    check("network foreground: reads classify") {
        networkForegroundState(true) ==
            NetworkForegroundState.FOREGROUND &&
            networkForegroundState(false) ==
            NetworkForegroundState.NOT_FOREGROUND
    }
    check("network foreground: unread is unknown, not foreground") {
        networkForegroundState(null) ==
            NetworkForegroundState.UNKNOWN &&
            networkForegroundState(null) !=
            NetworkForegroundState.FOREGROUND
    }
    check("network foreground: warning only not foreground") {
        !networkForegroundIsWarning(
            NetworkForegroundState.UNKNOWN,
        ) &&
            !networkForegroundIsWarning(
                NetworkForegroundState.FOREGROUND,
            ) &&
            networkForegroundIsWarning(
                NetworkForegroundState.NOT_FOREGROUND,
            )
    }
    check("network foreground: flat word names state") {
        networkForegroundStatusWord(
            NetworkForegroundState.UNKNOWN,
        ) == "unknown" &&
            networkForegroundStatusWord(
                NetworkForegroundState.FOREGROUND,
            ) == "foreground" &&
            networkForegroundStatusWord(
                NetworkForegroundState.NOT_FOREGROUND,
            ) == "not foreground"
    }
    check("network foreground: loop line speaks only not foreground") {
        networkForegroundLoopLine(
            NetworkForegroundState.UNKNOWN,
        ) == "" &&
            networkForegroundLoopLine(
                NetworkForegroundState.FOREGROUND,
            ) == "" &&
            networkForegroundLoopLine(
                NetworkForegroundState.NOT_FOREGROUND,
            ) == " — NETWORK NOT FOREGROUND"
    }
    check("network foreground: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the network-trusted read,
        // before first render.
        activity.contains(
            "private var networkForegroundStateValue: " +
                "NetworkForegroundState =\n" +
                "        NetworkForegroundState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkTrustedRead()\n" +
                    "        // M6 step 952",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkForegroundRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network foreground: resume re-read, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkForegroundRead()") &&
            !activity.contains(
                "networkForegroundReceiver",
            )
    }
    check("network foreground: status lines carry it") {
        activity.contains("\"Network foreground: \" +") &&
            activity.contains(
                "networkForegroundStatusWord(",
            ) &&
            activity.contains(
                "networkForegroundLoopLine(",
            )
    }
    check("network foreground: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "NET_CAPABILITY_FOREGROUND",
            )
    }
    check("network foreground: not foreground is not connectivity or trusted") {
        // A not-foreground network
        // warns on its own word even
        // though the network joined
        // and connectivity, metered
        // network, VPN, captive portal
        // and network trusted may
        // read fine.
        networkForegroundState(false) !=
            NetworkForegroundState.FOREGROUND &&
            networkForegroundLoopLine(
                networkForegroundState(false),
            ) != ""
    }
    check("network foreground: each state own word") {
        networkForegroundLoopLine(
            NetworkForegroundState.NOT_FOREGROUND,
        ) != networkForegroundLoopLine(
            NetworkForegroundState.FOREGROUND,
        ) &&
            networkForegroundStatusWord(
                NetworkForegroundState.FOREGROUND,
            ) != networkForegroundStatusWord(
                NetworkForegroundState.UNKNOWN,
            )
    }
    networkInternetStateChecks(seed)
}
