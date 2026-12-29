package app.linkpoint.quest.tools

import app.linkpoint.quest.audio.StreamMuteState
import app.linkpoint.quest.audio.streamMuteIsWarning
import app.linkpoint.quest.audio.streamMuteLoopLine
import app.linkpoint.quest.audio.streamMuteState
import app.linkpoint.quest.audio.streamMuteStatusWord
import java.io.File

/**
 * ProbeHarness section 998 (M6 step 944)
 * lives in its own file, like sections
 * 332-997. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-943 claimed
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
 * speakerphone and Bluetooth
 * A2DP; whether the music stream
 * is muted at platform level was
 * still unclaimed — nothing read
 * isStreamMute, so sound silently
 * going nowhere had no word,
 * distinct from volume (how
 * loud; zero cannot say turned
 * down vs muted), microphone
 * mute (voice out), ringer/DND
 * (ringing/notifications), audio
 * mode (who holds the path) and
 * the SCO/speakerphone/A2DP
 * routes (a muted stream is
 * silent on every route). Scope
 * STREAM_MUSIC only: all shell
 * audio lands there (924), no
 * voice-call stream is used.
 * Fix: read at create, re-read
 * on resume (no receiver —
 * AudioManager publishes no
 * public stream-mute broadcast),
 * flat status always names it,
 * in-world line speaks only
 * while muted, unknown never
 * alarms and is not unmuted,
 * nothing gated, no mute-setting
 * ask, no permission or manifest
 * change. Shell-owned, no SEAM,
 * no wire. Docs:
 * docs/M6-STREAM-MUTE-STATE.md.
 */
internal fun streamMuteStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/audio/StreamMuteState.kt",
    )

    // --- 998. M6, stream mute state,
    // step 944
    // (docs/M6-STREAM-MUTE-STATE.md).
    check("stream mute: doc exists") {
        File(
            seed,
            "docs/M6-STREAM-MUTE-STATE.md",
        ).exists()
    }
    check("stream mute: reads classify") {
        streamMuteState(true) ==
            StreamMuteState.MUTED &&
            streamMuteState(false) ==
            StreamMuteState.UNMUTED
    }
    check("stream mute: unread is unknown, not unmuted") {
        streamMuteState(null) ==
            StreamMuteState.UNKNOWN &&
            streamMuteState(null) !=
            StreamMuteState.UNMUTED
    }
    check("stream mute: warning only muted") {
        !streamMuteIsWarning(
            StreamMuteState.UNKNOWN,
        ) &&
            !streamMuteIsWarning(
                StreamMuteState.UNMUTED,
            ) &&
            streamMuteIsWarning(
                StreamMuteState.MUTED,
            )
    }
    check("stream mute: flat word names state") {
        streamMuteStatusWord(
            StreamMuteState.UNKNOWN,
        ) == "unknown" &&
            streamMuteStatusWord(
                StreamMuteState.MUTED,
            ) == "muted" &&
            streamMuteStatusWord(
                StreamMuteState.UNMUTED,
            ) == "unmuted"
    }
    check("stream mute: loop line speaks only muted") {
        streamMuteLoopLine(
            StreamMuteState.UNKNOWN,
        ) == "" &&
            streamMuteLoopLine(
                StreamMuteState.UNMUTED,
            ) == "" &&
            streamMuteLoopLine(
                StreamMuteState.MUTED,
            ) == " — STREAM MUTED"
    }
    check("stream mute: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the Bluetooth A2DP read,
        // before
        // first render.
        activity.contains(
            "private var streamMuteStateValue: " +
                "StreamMuteState =\n" +
                "        StreamMuteState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyBluetoothA2dpRead()\n" +
                    "        // M6 step 944",
            ).let { tail ->
                tail.indexOf(
                    "applyStreamMuteRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("stream mute: resume re-read, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyStreamMuteRead()") &&
            !activity.contains(
                "streamMuteReceiver",
            )
    }
    check("stream mute: status lines carry it") {
        activity.contains("\"Stream mute: \" +") &&
            activity.contains(
                "streamMuteStatusWord(",
            ) &&
            activity.contains(
                "streamMuteLoopLine(",
            )
    }
    check("stream mute: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "setStreamMute(",
            ) &&
            !activity.contains(
                "adjustStreamVolume(",
            )
    }
    check("stream mute: mute is not volume or route") {
        // A muted stream warns on
        // its own word even though
        // volume, microphone and
        // routes may read fine.
        streamMuteState(true) !=
            StreamMuteState.UNMUTED &&
            streamMuteLoopLine(
                streamMuteState(true),
            ) != ""
    }
    check("stream mute: each state own word") {
        streamMuteLoopLine(
            StreamMuteState.MUTED,
        ) != streamMuteLoopLine(
            StreamMuteState.UNMUTED,
        ) &&
            streamMuteStatusWord(
                StreamMuteState.UNMUTED,
            ) != streamMuteStatusWord(
                StreamMuteState.UNKNOWN,
            )
    }
    meteredNetworkStateChecks(seed)
}
