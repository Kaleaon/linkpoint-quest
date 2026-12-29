package app.linkpoint.quest.tools

import app.linkpoint.quest.audio.MicrophoneMuteState
import app.linkpoint.quest.audio.microphoneMuteIsWarning
import app.linkpoint.quest.audio.microphoneMuteLoopLine
import app.linkpoint.quest.audio.microphoneMuteState
import app.linkpoint.quest.audio.microphoneMuteStatusWord
import java.io.File

/**
 * ProbeHarness section 993 (M6 step 939)
 * lives in its own file, like sections
 * 332-992. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-938 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen, keyguard,
 * do-not-disturb, ringer mode and
 * Wi-Fi radio; whether the
 * platform microphone is muted
 * was still unclaimed — nothing
 * read isMicrophoneMute or
 * listened for
 * ACTION_MICROPHONE_MUTE_CHANGED,
 * so a muted microphone had no
 * word for voice going nowhere,
 * distinct from volume (how
 * loud), ringer mode and
 * do-not-disturb (what may
 * sound). Fix: isMicrophoneMute
 * read at create, re-read on the
 * mute-changed broadcast and on
 * resume, flat status always
 * names it, in-world line speaks
 * only while muted, unknown
 * never alarms and is not
 * unmuted, nothing gated, no
 * mute-toggling ask, no
 * permission or manifest change.
 * Shell-owned, no SEAM, no wire.
 * Docs:
 * docs/M6-MICROPHONE-MUTE-STATE.md.
 */
internal fun microphoneMuteStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/audio/MicrophoneMuteState.kt",
    )

    // --- 993. M6, microphone mute state,
    // step 939
    // (docs/M6-MICROPHONE-MUTE-STATE.md).
    check("microphone mute: doc exists") {
        File(
            seed,
            "docs/M6-MICROPHONE-MUTE-STATE.md",
        ).exists()
    }
    check("microphone mute: reads classify") {
        microphoneMuteState(true) ==
            MicrophoneMuteState.MUTED &&
            microphoneMuteState(false) ==
            MicrophoneMuteState.UNMUTED
    }
    check("microphone mute: unread is unknown, not unmuted") {
        microphoneMuteState(null) ==
            MicrophoneMuteState.UNKNOWN &&
            microphoneMuteState(null) !=
            MicrophoneMuteState.UNMUTED &&
            microphoneMuteState(null) !=
            MicrophoneMuteState.MUTED
    }
    check("microphone mute: warning only muted") {
        !microphoneMuteIsWarning(
            MicrophoneMuteState.UNKNOWN,
        ) &&
            !microphoneMuteIsWarning(
                MicrophoneMuteState.UNMUTED,
            ) &&
            microphoneMuteIsWarning(
                MicrophoneMuteState.MUTED,
            )
    }
    check("microphone mute: flat word names state") {
        microphoneMuteStatusWord(
            MicrophoneMuteState.UNKNOWN,
        ) == "unknown" &&
            microphoneMuteStatusWord(
                MicrophoneMuteState.MUTED,
            ) == "muted" &&
            microphoneMuteStatusWord(
                MicrophoneMuteState.UNMUTED,
            ) == "unmuted"
    }
    check("microphone mute: loop line speaks only muted") {
        microphoneMuteLoopLine(
            MicrophoneMuteState.UNKNOWN,
        ) == "" &&
            microphoneMuteLoopLine(
                MicrophoneMuteState.UNMUTED,
            ) == "" &&
            microphoneMuteLoopLine(
                MicrophoneMuteState.MUTED,
            ) == " — MIC MUTED"
    }
    check("microphone mute: initial read at create") {
        // UNKNOWN until a read lands;
        // the register stands after
        // the Wi-Fi register, before
        // first render.
        activity.contains(
            "private var microphoneMuteStateValue: " +
                "MicrophoneMuteState =\n" +
                "        MicrophoneMuteState.UNKNOWN",
        ) &&
            activity.contains(
                "isMicrophoneMute",
            ) &&
            activity.substringAfter(
                "registerWifiReceiver()\n" +
                    "        // M6 step 939",
            ).let { tail ->
                tail.indexOf(
                    "registerMicrophoneMuteReceiver()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("microphone mute: broadcast and resume re-read") {
        activity.contains(
            "ACTION_MICROPHONE_MUTE_CHANGED",
        ) &&
            activity.contains(
                "unregisterMicrophoneMuteReceiver()",
            ) &&
            activity.substringAfter(
                "override fun onResume()",
            ).contains("applyMicrophoneMuteRead()")
    }
    check("microphone mute: status lines carry it") {
        activity.contains("\"Microphone: \" +") &&
            activity.contains(
                "microphoneMuteStatusWord(",
            ) &&
            activity.contains(
                "microphoneMuteLoopLine(",
            )
    }
    check("microphone mute: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "setMicrophoneMute",
            )
    }
    check("microphone mute: muted is not volume or ringer") {
        // A muted microphone warns on
        // its own word even though
        // volume and ringer may read
        // fine.
        microphoneMuteState(true) !=
            MicrophoneMuteState.UNMUTED &&
            microphoneMuteLoopLine(
                microphoneMuteState(true),
            ) != ""
    }
    check("microphone mute: each state own word") {
        microphoneMuteLoopLine(
            MicrophoneMuteState.MUTED,
        ) != microphoneMuteLoopLine(
            MicrophoneMuteState.UNMUTED,
        ) &&
            microphoneMuteStatusWord(
                MicrophoneMuteState.MUTED,
            ) != microphoneMuteStatusWord(
                MicrophoneMuteState.UNKNOWN,
            )
    }
    audioModeStateChecks(seed)
}
