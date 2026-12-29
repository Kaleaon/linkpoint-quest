package app.linkpoint.quest.tools

import app.linkpoint.quest.audio.AudioModeState
import app.linkpoint.quest.audio.audioModeIsWarning
import app.linkpoint.quest.audio.audioModeLoopLine
import app.linkpoint.quest.audio.audioModeState
import app.linkpoint.quest.audio.audioModeStatusWord
import java.io.File

/**
 * ProbeHarness section 994 (M6 step 940)
 * lives in its own file, like sections
 * 332-993. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-939 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen, keyguard,
 * do-not-disturb, ringer mode,
 * Wi-Fi radio and microphone
 * mute; which audio mode the
 * platform is in was still
 * unclaimed — nothing read
 * AudioManager's mode, so a
 * call holding the audio path
 * had no word, distinct from
 * volume (how loud), ringer
 * mode and do-not-disturb (what
 * may sound) and microphone
 * mute (whether voice leaves).
 * Fix: mode read at create and
 * re-read on resume (no
 * mode-changed broadcast
 * exists), flat status always
 * names it, in-world line
 * speaks only while not
 * normal, unknown never alarms
 * and is not normal, nothing
 * gated, no mode-setting ask,
 * no permission or manifest
 * change. Shell-owned, no
 * SEAM, no wire. Docs:
 * docs/M6-AUDIO-MODE-STATE.md.
 */
internal fun audioModeStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/audio/AudioModeState.kt",
    )

    // --- 994. M6, audio mode state,
    // step 940
    // (docs/M6-AUDIO-MODE-STATE.md).
    check("audio mode: doc exists") {
        File(
            seed,
            "docs/M6-AUDIO-MODE-STATE.md",
        ).exists()
    }
    check("audio mode: reads classify") {
        audioModeState(0) ==
            AudioModeState.NORMAL &&
            audioModeState(1) ==
            AudioModeState.RINGTONE &&
            audioModeState(2) ==
            AudioModeState.IN_CALL &&
            audioModeState(3) ==
            AudioModeState.IN_COMMUNICATION &&
            audioModeState(4) ==
            AudioModeState.CALL_SCREENING &&
            audioModeState(5) ==
            AudioModeState.CALL_REDIRECT &&
            audioModeState(6) ==
            AudioModeState.COMMUNICATION_REDIRECT
    }
    check("audio mode: unread is unknown, not normal") {
        audioModeState(null) ==
            AudioModeState.UNKNOWN &&
            audioModeState(null) !=
            AudioModeState.NORMAL &&
            audioModeState(-1) ==
            AudioModeState.UNKNOWN &&
            audioModeState(-2) ==
            AudioModeState.UNKNOWN &&
            audioModeState(7) ==
            AudioModeState.UNKNOWN
    }
    check("audio mode: warning only not normal") {
        !audioModeIsWarning(
            AudioModeState.UNKNOWN,
        ) &&
            !audioModeIsWarning(
                AudioModeState.NORMAL,
            ) &&
            audioModeIsWarning(
                AudioModeState.RINGTONE,
            ) &&
            audioModeIsWarning(
                AudioModeState.IN_CALL,
            ) &&
            audioModeIsWarning(
                AudioModeState.IN_COMMUNICATION,
            ) &&
            audioModeIsWarning(
                AudioModeState.CALL_SCREENING,
            ) &&
            audioModeIsWarning(
                AudioModeState.CALL_REDIRECT,
            ) &&
            audioModeIsWarning(
                AudioModeState.COMMUNICATION_REDIRECT,
            )
    }
    check("audio mode: flat word names state") {
        audioModeStatusWord(
            AudioModeState.UNKNOWN,
        ) == "unknown" &&
            audioModeStatusWord(
                AudioModeState.NORMAL,
            ) == "normal" &&
            audioModeStatusWord(
                AudioModeState.RINGTONE,
            ) == "ringtone" &&
            audioModeStatusWord(
                AudioModeState.IN_CALL,
            ) == "in call" &&
            audioModeStatusWord(
                AudioModeState.IN_COMMUNICATION,
            ) == "in communication" &&
            audioModeStatusWord(
                AudioModeState.CALL_SCREENING,
            ) == "call screening" &&
            audioModeStatusWord(
                AudioModeState.CALL_REDIRECT,
            ) == "call redirect" &&
            audioModeStatusWord(
                AudioModeState.COMMUNICATION_REDIRECT,
            ) == "communication redirect"
    }
    check("audio mode: loop line speaks only not normal") {
        audioModeLoopLine(
            AudioModeState.UNKNOWN,
        ) == "" &&
            audioModeLoopLine(
                AudioModeState.NORMAL,
            ) == "" &&
            audioModeLoopLine(
                AudioModeState.RINGTONE,
            ) == " — AUDIO RINGTONE" &&
            audioModeLoopLine(
                AudioModeState.IN_CALL,
            ) == " — AUDIO IN CALL" &&
            audioModeLoopLine(
                AudioModeState.IN_COMMUNICATION,
            ) == " — AUDIO IN COMMUNICATION" &&
            audioModeLoopLine(
                AudioModeState.CALL_SCREENING,
            ) == " — AUDIO CALL SCREENING" &&
            audioModeLoopLine(
                AudioModeState.CALL_REDIRECT,
            ) == " — AUDIO CALL REDIRECT" &&
            audioModeLoopLine(
                AudioModeState.COMMUNICATION_REDIRECT,
            ) == " — AUDIO COMMUNICATION REDIRECT"
    }
    check("audio mode: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after the
        // microphone-mute register,
        // before first render.
        activity.contains(
            "private var audioModeStateValue: " +
                "AudioModeState =\n" +
                "        AudioModeState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "registerMicrophoneMuteReceiver()\n" +
                    "        // M6 step 940",
            ).let { tail ->
                tail.indexOf(
                    "applyAudioModeRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("audio mode: resume re-reads, no receiver") {
        // No mode-changed broadcast
        // exists, so there is no
        // receiver to unregister;
        // resume is the re-read.
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyAudioModeRead()") &&
            !activity.contains(
                "audioModeReceiver",
            )
    }
    check("audio mode: status lines carry it") {
        activity.contains("\"Audio mode: \" +") &&
            activity.contains(
                "audioModeStatusWord(",
            ) &&
            activity.contains(
                "audioModeLoopLine(",
            )
    }
    check("audio mode: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "setMode(",
            )
    }
    check("audio mode: call is not volume or mute") {
        // A call holding the path
        // warns on its own word even
        // though volume, ringer and
        // microphone may read fine.
        audioModeState(3) !=
            AudioModeState.NORMAL &&
            audioModeLoopLine(
                audioModeState(3),
            ) != ""
    }
    check("audio mode: each state own word") {
        audioModeLoopLine(
            AudioModeState.IN_CALL,
        ) != audioModeLoopLine(
            AudioModeState.IN_COMMUNICATION,
        ) &&
            audioModeStatusWord(
                AudioModeState.NORMAL,
            ) != audioModeStatusWord(
                AudioModeState.UNKNOWN,
            )
    }
    bluetoothScoStateChecks(seed)
}
