package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkCongestedState
import app.linkpoint.quest.network.networkCongestedIsWarning
import app.linkpoint.quest.network.networkCongestedLoopLine
import app.linkpoint.quest.network.networkCongestedState
import app.linkpoint.quest.network.networkCongestedStatusWord
import java.io.File

/**
 * ProbeHarness section 1003 (M6 step 949)
 * lives in its own file, like sections
 * 332-1001. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-948 claimed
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
 * VPN, captive portal and
network suspended; whether
 * the active network is congested
 * was still unclaimed — nothing
 * read NET_CAPABILITY_NOT_CONGESTED,
 * so a congested network delaying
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
 * congested-network signal), flat
 * status always names it,
 * in-world line speaks only while
 * congested, unknown never alarms
 * and is not not-congested,
 * nothing gated, no
 * network-changing ask, reading
 * rides step 923's declared
 * ACCESS_NETWORK_STATE, no
 * manifest change. Shell-owned,
 * no SEAM, no wire. Docs:
 * docs/M6-NETWORK-CONGESTED-STATE.md.
 */
internal fun networkCongestedStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkCongestedState.kt",
    )

    // --- 1003. M6, network congested state,
    // step 949
    // (docs/M6-NETWORK-CONGESTED-STATE.md).
    check("network congested: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-CONGESTED-STATE.md",
        ).exists()
    }
    check("network congested: reads classify") {
        // The raw answer is the
        // NOT_CONGESTED capability:
        // present is not congested,
        // absent is congested.
        networkCongestedState(true) ==
            NetworkCongestedState.NOT_CONGESTED &&
            networkCongestedState(false) ==
            NetworkCongestedState.CONGESTED
    }
    check("network congested: unread is unknown, not not-congested") {
        networkCongestedState(null) ==
            NetworkCongestedState.UNKNOWN &&
            networkCongestedState(null) !=
            NetworkCongestedState.NOT_CONGESTED
    }
    check("network congested: warning only congested") {
        !networkCongestedIsWarning(
            NetworkCongestedState.UNKNOWN,
        ) &&
            !networkCongestedIsWarning(
                NetworkCongestedState.NOT_CONGESTED,
            ) &&
            networkCongestedIsWarning(
                NetworkCongestedState.CONGESTED,
            )
    }
    check("network congested: flat word names state") {
        networkCongestedStatusWord(
            NetworkCongestedState.UNKNOWN,
        ) == "unknown" &&
            networkCongestedStatusWord(
                NetworkCongestedState.CONGESTED,
            ) == "congested" &&
            networkCongestedStatusWord(
                NetworkCongestedState.NOT_CONGESTED,
            ) == "not congested"
    }
    check("network congested: loop line speaks only congested") {
        networkCongestedLoopLine(
            NetworkCongestedState.UNKNOWN,
        ) == "" &&
            networkCongestedLoopLine(
                NetworkCongestedState.NOT_CONGESTED,
            ) == "" &&
            networkCongestedLoopLine(
                NetworkCongestedState.CONGESTED,
            ) == " — NETWORK CONGESTED"
    }
    check("network congested: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the network-suspended read,
        // before first render.
        activity.contains(
            "private var networkCongestedStateValue: " +
                "NetworkCongestedState =\n" +
                "        NetworkCongestedState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkSuspendedRead()\n" +
                    "        // M6 step 949",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkCongestedRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network congested: resume re-read, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkCongestedRead()") &&
            !activity.contains(
                "networkCongestedReceiver",
            )
    }
    check("network congested: status lines carry it") {
        activity.contains("\"Network congested: \" +") &&
            activity.contains(
                "networkCongestedStatusWord(",
            ) &&
            activity.contains(
                "networkCongestedLoopLine(",
            )
    }
    check("network congested: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "NET_CAPABILITY_NOT_CONGESTED",
            )
    }
    check("network congested: congested is not connectivity or suspended") {
        // A congested network warns on
        // its own word even though
        // the network joined and
        // connectivity, metered
        // network, VPN, captive portal
        // and network suspended may
        // read fine.
        networkCongestedState(false) !=
            NetworkCongestedState.NOT_CONGESTED &&
            networkCongestedLoopLine(
                networkCongestedState(false),
            ) != ""
    }
    check("network congested: each state own word") {
        networkCongestedLoopLine(
            NetworkCongestedState.CONGESTED,
        ) != networkCongestedLoopLine(
            NetworkCongestedState.NOT_CONGESTED,
        ) &&
            networkCongestedStatusWord(
                NetworkCongestedState.NOT_CONGESTED,
            ) != networkCongestedStatusWord(
                NetworkCongestedState.UNKNOWN,
            )
    }
    networkRestrictedStateChecks(seed)
}
