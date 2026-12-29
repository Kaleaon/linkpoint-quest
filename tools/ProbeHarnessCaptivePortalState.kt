package app.linkpoint.quest.tools

import app.linkpoint.quest.network.CaptivePortalState
import app.linkpoint.quest.network.captivePortalIsWarning
import app.linkpoint.quest.network.captivePortalLoopLine
import app.linkpoint.quest.network.captivePortalState
import app.linkpoint.quest.network.captivePortalStatusWord
import java.io.File

/**
 * ProbeHarness section 1001 (M6 step 947)
 * lives in its own file, like sections
 * 332-1000. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-946 claimed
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
 * stream mute, metered network
 * and VPN; whether the active
 * network sits behind a captive
 * portal was still unclaimed —
 * the portal was named only as a
 * possible cause in the
 * connectivity and airplane-mode
 * docs, and nothing read
 * NET_CAPABILITY_CAPTIVE_PORTAL,
 * so a sign-in page intercepting
 * login and grid traffic behind a
 * joined network had no word,
 * distinct from connectivity (a
 * validated network exists),
 * metered network (what the link
 * costs), VPN (a tunnel over the
 * link), Wi-Fi state (the radio)
 * and data saver.
 * Fix: read at create, re-read
 * on resume (no receiver — the
 * family's only broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and not a
 * captive-portal signal), flat
 * status always names it,
 * in-world line speaks only while
 * present, unknown never alarms
 * and is not absent, nothing
 * gated, no portal-opening or
 * network-changing ask, reading
 * rides step 923's declared
 * ACCESS_NETWORK_STATE, no
 * manifest change. Shell-owned,
 * no SEAM, no wire. Docs:
 * docs/M6-CAPTIVE-PORTAL-STATE.md.
 */
internal fun captivePortalStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/CaptivePortalState.kt",
    )

    // --- 1001. M6, captive-portal state,
    // step 947
    // (docs/M6-CAPTIVE-PORTAL-STATE.md).
    check("captive portal: doc exists") {
        File(
            seed,
            "docs/M6-CAPTIVE-PORTAL-STATE.md",
        ).exists()
    }
    check("captive portal: reads classify") {
        captivePortalState(true) ==
            CaptivePortalState.PRESENT &&
            captivePortalState(false) ==
            CaptivePortalState.ABSENT
    }
    check("captive portal: unread is unknown, not absent") {
        captivePortalState(null) ==
            CaptivePortalState.UNKNOWN &&
            captivePortalState(null) !=
            CaptivePortalState.ABSENT
    }
    check("captive portal: warning only present") {
        !captivePortalIsWarning(
            CaptivePortalState.UNKNOWN,
        ) &&
            !captivePortalIsWarning(
                CaptivePortalState.ABSENT,
            ) &&
            captivePortalIsWarning(
                CaptivePortalState.PRESENT,
            )
    }
    check("captive portal: flat word names state") {
        captivePortalStatusWord(
            CaptivePortalState.UNKNOWN,
        ) == "unknown" &&
            captivePortalStatusWord(
                CaptivePortalState.PRESENT,
            ) == "present" &&
            captivePortalStatusWord(
                CaptivePortalState.ABSENT,
            ) == "absent"
    }
    check("captive portal: loop line speaks only present") {
        captivePortalLoopLine(
            CaptivePortalState.UNKNOWN,
        ) == "" &&
            captivePortalLoopLine(
                CaptivePortalState.ABSENT,
            ) == "" &&
            captivePortalLoopLine(
                CaptivePortalState.PRESENT,
            ) == " — CAPTIVE PORTAL"
    }
    check("captive portal: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the VPN read, before
        // first render.
        activity.contains(
            "private var captivePortalStateValue: " +
                "CaptivePortalState =\n" +
                "        CaptivePortalState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyVpnRead()\n" +
                    "        // M6 step 947",
            ).let { tail ->
                tail.indexOf(
                    "applyCaptivePortalRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("captive portal: resume re-read, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyCaptivePortalRead()") &&
            !activity.contains(
                "captivePortalReceiver",
            )
    }
    check("captive portal: status lines carry it") {
        activity.contains("\"Captive portal: \" +") &&
            activity.contains(
                "captivePortalStatusWord(",
            ) &&
            activity.contains(
                "captivePortalLoopLine(",
            )
    }
    check("captive portal: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "NET_CAPABILITY_CAPTIVE_PORTAL",
            )
    }
    check("captive portal: present is not connectivity or tunnel") {
        // A present portal warns on
        // its own word even though
        // the network joined and
        // connectivity, metered
        // network and VPN may
        // read fine.
        captivePortalState(true) !=
            CaptivePortalState.ABSENT &&
            captivePortalLoopLine(
                captivePortalState(true),
            ) != ""
    }
    check("captive portal: each state own word") {
        captivePortalLoopLine(
            CaptivePortalState.PRESENT,
        ) != captivePortalLoopLine(
            CaptivePortalState.ABSENT,
        ) &&
            captivePortalStatusWord(
                CaptivePortalState.ABSENT,
            ) != captivePortalStatusWord(
                CaptivePortalState.UNKNOWN,
            )
    }
    networkSuspendedStateChecks(seed)
}
