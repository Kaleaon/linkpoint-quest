package app.linkpoint.quest.tools

import app.linkpoint.quest.network.MeteredNetworkState
import app.linkpoint.quest.network.meteredNetworkIsWarning
import app.linkpoint.quest.network.meteredNetworkLoopLine
import app.linkpoint.quest.network.meteredNetworkState
import app.linkpoint.quest.network.meteredNetworkStatusWord
import java.io.File

/**
 * ProbeHarness section 999 (M6 step 945)
 * lives in its own file, like sections
 * 332-998. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-944 claimed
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
 * speakerphone, Bluetooth A2DP
 * and stream mute; whether the
 * active network is metered was
 * still unclaimed — nothing read
 * isActiveNetworkMetered, so
 * fetches costing the wearer
 * data on a hotspot or tether
 * had no word, distinct from
 * connectivity (a validated
 * network exists), data saver
 * (restraint policy, either way
 * over either link), Wi-Fi state
 * (the radio; a hotspot link is
 * the metered case it cannot
 * name) and airplane mode.
 * Fix: read at create, re-read
 * on resume (no receiver — the
 * family's only broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and not a metered
 * signal), flat status always
 * names it, in-world line speaks
 * only while metered, unknown
 * never alarms and is not
 * unmetered, nothing gated, no
 * network-changing ask, reading
 * rides step 923's declared
 * ACCESS_NETWORK_STATE, no
 * manifest change. Shell-owned,
 * no SEAM, no wire. Docs:
 * docs/M6-METERED-NETWORK-STATE.md.
 */
internal fun meteredNetworkStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/MeteredNetworkState.kt",
    )

    // --- 999. M6, metered network state,
    // step 945
    // (docs/M6-METERED-NETWORK-STATE.md).
    check("metered network: doc exists") {
        File(
            seed,
            "docs/M6-METERED-NETWORK-STATE.md",
        ).exists()
    }
    check("metered network: reads classify") {
        meteredNetworkState(true) ==
            MeteredNetworkState.METERED &&
            meteredNetworkState(false) ==
            MeteredNetworkState.UNMETERED
    }
    check("metered network: unread is unknown, not unmetered") {
        meteredNetworkState(null) ==
            MeteredNetworkState.UNKNOWN &&
            meteredNetworkState(null) !=
            MeteredNetworkState.UNMETERED
    }
    check("metered network: warning only metered") {
        !meteredNetworkIsWarning(
            MeteredNetworkState.UNKNOWN,
        ) &&
            !meteredNetworkIsWarning(
                MeteredNetworkState.UNMETERED,
            ) &&
            meteredNetworkIsWarning(
                MeteredNetworkState.METERED,
            )
    }
    check("metered network: flat word names state") {
        meteredNetworkStatusWord(
            MeteredNetworkState.UNKNOWN,
        ) == "unknown" &&
            meteredNetworkStatusWord(
                MeteredNetworkState.METERED,
            ) == "metered" &&
            meteredNetworkStatusWord(
                MeteredNetworkState.UNMETERED,
            ) == "unmetered"
    }
    check("metered network: loop line speaks only metered") {
        meteredNetworkLoopLine(
            MeteredNetworkState.UNKNOWN,
        ) == "" &&
            meteredNetworkLoopLine(
                MeteredNetworkState.UNMETERED,
            ) == "" &&
            meteredNetworkLoopLine(
                MeteredNetworkState.METERED,
            ) == " — METERED NETWORK"
    }
    check("metered network: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the stream mute read,
        // before
        // first render.
        activity.contains(
            "private var meteredNetworkStateValue: " +
                "MeteredNetworkState =\n" +
                "        MeteredNetworkState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyStreamMuteRead()\n" +
                    "        // M6 step 945",
            ).let { tail ->
                tail.indexOf(
                    "applyMeteredNetworkRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("metered network: resume re-read, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyMeteredNetworkRead()") &&
            !activity.contains(
                "meteredNetworkReceiver",
            )
    }
    check("metered network: status lines carry it") {
        activity.contains("\"Metered network: \" +") &&
            activity.contains(
                "meteredNetworkStatusWord(",
            ) &&
            activity.contains(
                "meteredNetworkLoopLine(",
            )
    }
    check("metered network: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "isActiveNetworkMetered",
            )
    }
    check("metered network: metered is not saver or radio") {
        // A metered network warns on
        // its own word even though
        // connectivity, data saver
        // and Wi-Fi may read fine.
        meteredNetworkState(true) !=
            MeteredNetworkState.UNMETERED &&
            meteredNetworkLoopLine(
                meteredNetworkState(true),
            ) != ""
    }
    check("metered network: each state own word") {
        meteredNetworkLoopLine(
            MeteredNetworkState.METERED,
        ) != meteredNetworkLoopLine(
            MeteredNetworkState.UNMETERED,
        ) &&
            meteredNetworkStatusWord(
                MeteredNetworkState.UNMETERED,
            ) != meteredNetworkStatusWord(
                MeteredNetworkState.UNKNOWN,
            )
    }
    vpnStateChecks(seed)
}
