package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkTrustedState
import app.linkpoint.quest.network.networkTrustedIsWarning
import app.linkpoint.quest.network.networkTrustedLoopLine
import app.linkpoint.quest.network.networkTrustedState
import app.linkpoint.quest.network.networkTrustedStatusWord
import java.io.File

/**
 * ProbeHarness section 1005 (M6 step 951)
 * lives in its own file, like sections
 * 332-1004. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-950 claimed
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
 * congested and network
 * restricted; whether
 * the active network is trusted
 * was still unclaimed — nothing
 * read NET_CAPABILITY_TRUSTED,
 * so an untrusted network behind
 * a joined, validated network
 * had no word, distinct from
 * connectivity (a validated
 * network exists), metered
 * network (what the link costs),
 * VPN (a tunnel over the link),
 * captive portal (a sign-in
 * page), network restricted
 * (not for general use), Wi-Fi
 * state (the radio) and data
 * saver.
 * Fix: read at create, re-read
 * on resume (no receiver — the
 * family's only broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and not a
 * trusted-network signal), flat
 * status always names it,
 * in-world line speaks only while
 * not trusted, unknown never
 * alarms and is not trusted,
 * nothing gated, no
 * network-changing ask, reading
 * rides step 923's declared
 * ACCESS_NETWORK_STATE, no
 * manifest change. Shell-owned,
 * no SEAM, no wire. Docs:
 * docs/M6-NETWORK-TRUSTED-STATE.md.
 */
internal fun networkTrustedStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkTrustedState.kt",
    )

    // --- 1005. M6, network trusted state,
    // step 951
    // (docs/M6-NETWORK-TRUSTED-STATE.md).
    check("network trusted: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-TRUSTED-STATE.md",
        ).exists()
    }
    check("network trusted: reads classify") {
        networkTrustedState(true) ==
            NetworkTrustedState.TRUSTED &&
            networkTrustedState(false) ==
            NetworkTrustedState.NOT_TRUSTED
    }
    check("network trusted: unread is unknown, not trusted") {
        networkTrustedState(null) ==
            NetworkTrustedState.UNKNOWN &&
            networkTrustedState(null) !=
            NetworkTrustedState.TRUSTED
    }
    check("network trusted: warning only not trusted") {
        !networkTrustedIsWarning(
            NetworkTrustedState.UNKNOWN,
        ) &&
            !networkTrustedIsWarning(
                NetworkTrustedState.TRUSTED,
            ) &&
            networkTrustedIsWarning(
                NetworkTrustedState.NOT_TRUSTED,
            )
    }
    check("network trusted: flat word names state") {
        networkTrustedStatusWord(
            NetworkTrustedState.UNKNOWN,
        ) == "unknown" &&
            networkTrustedStatusWord(
                NetworkTrustedState.TRUSTED,
            ) == "trusted" &&
            networkTrustedStatusWord(
                NetworkTrustedState.NOT_TRUSTED,
            ) == "not trusted"
    }
    check("network trusted: loop line speaks only not trusted") {
        networkTrustedLoopLine(
            NetworkTrustedState.UNKNOWN,
        ) == "" &&
            networkTrustedLoopLine(
                NetworkTrustedState.TRUSTED,
            ) == "" &&
            networkTrustedLoopLine(
                NetworkTrustedState.NOT_TRUSTED,
            ) == " — NETWORK NOT TRUSTED"
    }
    check("network trusted: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the network-restricted read,
        // before first render.
        activity.contains(
            "private var networkTrustedStateValue: " +
                "NetworkTrustedState =\n" +
                "        NetworkTrustedState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkRestrictedRead()\n" +
                    "        // M6 step 951",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkTrustedRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network trusted: resume re-read, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkTrustedRead()") &&
            !activity.contains(
                "networkTrustedReceiver",
            )
    }
    check("network trusted: status lines carry it") {
        activity.contains("\"Network trusted: \" +") &&
            activity.contains(
                "networkTrustedStatusWord(",
            ) &&
            activity.contains(
                "networkTrustedLoopLine(",
            )
    }
    check("network trusted: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "NET_CAPABILITY_TRUSTED",
            )
    }
    check("network trusted: not trusted is not connectivity or restricted") {
        // A not-trusted network warns
        // on its own word even though
        // the network joined and
        // connectivity, metered
        // network, VPN, captive portal
        // and network restricted may
        // read fine.
        networkTrustedState(false) !=
            NetworkTrustedState.TRUSTED &&
            networkTrustedLoopLine(
                networkTrustedState(false),
            ) != ""
    }
    check("network trusted: each state own word") {
        networkTrustedLoopLine(
            NetworkTrustedState.NOT_TRUSTED,
        ) != networkTrustedLoopLine(
            NetworkTrustedState.TRUSTED,
        ) &&
            networkTrustedStatusWord(
                NetworkTrustedState.TRUSTED,
            ) != networkTrustedStatusWord(
                NetworkTrustedState.UNKNOWN,
            )
    }
    networkForegroundStateChecks(seed)
}
