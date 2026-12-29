package app.linkpoint.quest.tools

import app.linkpoint.quest.audio.SpeakerphoneState
import app.linkpoint.quest.audio.speakerphoneIsWarning
import app.linkpoint.quest.audio.speakerphoneLoopLine
import app.linkpoint.quest.audio.speakerphoneState
import app.linkpoint.quest.audio.speakerphoneStatusWord
import java.io.File

/**
 * ProbeHarness section 996 (M6 step 942)
 * lives in its own file, like sections
 * 332-995. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-941 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen, keyguard,
 * do-not-disturb, ringer mode,
 * Wi-Fi radio, microphone mute
 * audio mode and Bluetooth SCO;
 * whether voice plays out loud
 * on speakerphone was still
 * unclaimed — nothing read
 * isSpeakerphoneOn, so voice
 * audible to the room and echoing
 * back had no word, distinct
 * from SCO (headset route),
 * audio mode (who holds the
 * path), microphone mute (whether
 * voice leaves) and volume (how
 * loud). Music-active passed
 * over: no broadcast, cannot
 * tell own parcel music from
 * another app's.
 * Fix: read at create, re-read on
 * ACTION_SPEAKERPHONE_STATE_CHANGED
 * and on resume, flat status
 * always names it, in-world line
 * speaks only while on, unknown
 * never alarms and is not off,
 * nothing gated, no route-setting
 * ask, no permission or manifest
 * change. Shell-owned, no SEAM,
 * no wire. Docs:
 * docs/M6-SPEAKERPHONE-STATE.md.
 */
internal fun speakerphoneStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/audio/SpeakerphoneState.kt",
    )

    // --- 996. M6, Speakerphone state,
    // step 942
    // (docs/M6-SPEAKERPHONE-STATE.md).
    check("speakerphone: doc exists") {
        File(
            seed,
            "docs/M6-SPEAKERPHONE-STATE.md",
        ).exists()
    }
    check("speakerphone: reads classify") {
        speakerphoneState(true) ==
            SpeakerphoneState.ON &&
            speakerphoneState(false) ==
            SpeakerphoneState.OFF
    }
    check("speakerphone: unread is unknown, not off") {
        speakerphoneState(null) ==
            SpeakerphoneState.UNKNOWN &&
            speakerphoneState(null) !=
            SpeakerphoneState.OFF
    }
    check("speakerphone: warning only on") {
        !speakerphoneIsWarning(
            SpeakerphoneState.UNKNOWN,
        ) &&
            !speakerphoneIsWarning(
                SpeakerphoneState.OFF,
            ) &&
            speakerphoneIsWarning(
                SpeakerphoneState.ON,
            )
    }
    check("speakerphone: flat word names state") {
        speakerphoneStatusWord(
            SpeakerphoneState.UNKNOWN,
        ) == "unknown" &&
            speakerphoneStatusWord(
                SpeakerphoneState.ON,
            ) == "on" &&
            speakerphoneStatusWord(
                SpeakerphoneState.OFF,
            ) == "off"
    }
    check("speakerphone: loop line speaks only on") {
        speakerphoneLoopLine(
            SpeakerphoneState.UNKNOWN,
        ) == "" &&
            speakerphoneLoopLine(
                SpeakerphoneState.OFF,
            ) == "" &&
            speakerphoneLoopLine(
                SpeakerphoneState.ON,
            ) == " — SPEAKERPHONE ON"
    }
    check("speakerphone: initial read at create") {
        // UNKNOWN until a read lands;
        // the register stands after
        // the Bluetooth SCO register,
        // before
        // first render.
        activity.contains(
            "private var speakerphoneStateValue: " +
                "SpeakerphoneState =\n" +
                "        SpeakerphoneState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "registerBluetoothScoReceiver()\n" +
                    "        // M6 step 942",
            ).let { tail ->
                tail.indexOf(
                    "registerSpeakerphoneReceiver()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("speakerphone: receiver, resume, unregister") {
        activity.contains(
            "ACTION_SPEAKERPHONE_STATE_CHANGED",
        ) &&
            activity.substringAfter(
                "override fun onResume()",
            ).contains("applySpeakerphoneRead()") &&
            activity.contains(
                "unregisterSpeakerphoneReceiver()",
            )
    }
    check("speakerphone: status lines carry it") {
        activity.contains("\"Speakerphone: \" +") &&
            activity.contains(
                "speakerphoneStatusWord(",
            ) &&
            activity.contains(
                "speakerphoneLoopLine(",
            )
    }
    check("speakerphone: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "setSpeakerphoneOn(",
            )
    }
    check("speakerphone: route is not mode or mute") {
        // A speakerphone-held route
        // warns on
        // its own word even though
        // mode, volume and microphone
        // may read fine.
        speakerphoneState(true) !=
            SpeakerphoneState.OFF &&
            speakerphoneLoopLine(
                speakerphoneState(true),
            ) != ""
    }
    check("speakerphone: each state own word") {
        speakerphoneLoopLine(
            SpeakerphoneState.ON,
        ) != speakerphoneLoopLine(
            SpeakerphoneState.OFF,
        ) &&
            speakerphoneStatusWord(
                SpeakerphoneState.OFF,
            ) != speakerphoneStatusWord(
                SpeakerphoneState.UNKNOWN,
            )
    }
    bluetoothA2dpStateChecks(seed)
}
