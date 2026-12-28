package app.linkpoint.quest.tools

import app.linkpoint.quest.audio.AUDIO_FOCUS_GAIN
import app.linkpoint.quest.audio.AUDIO_FOCUS_LOSS
import app.linkpoint.quest.audio.AUDIO_FOCUS_LOSS_TRANSIENT
import app.linkpoint.quest.audio.AUDIO_FOCUS_LOSS_TRANSIENT_CAN_DUCK
import app.linkpoint.quest.audio.AudioFocusAction
import app.linkpoint.quest.audio.audioFocusAction
import app.linkpoint.quest.audio.audioFocusDuckedAfter
import app.linkpoint.quest.audio.audioFocusHeldAfter
import app.linkpoint.quest.audio.audioFocusPausedAfter
import app.linkpoint.quest.audio.audioFocusVolume
import app.linkpoint.quest.audio.audioFocusWanted
import java.io.File

/**
 * ProbeHarness section 972 (M6 step 918)
 * lives in its own file, like sections
 * 332-971. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 915-917 gated sounding
 * surfaces on the activity foreground,
 * but nothing ever asked Android for
 * audio focus, so parcel music/media
 * played over other audio and nothing
 * ducked or paused it. Fix: a focus
 * gate on the parcel streams.
 * Shell-owned, no SEAM, no wire. Docs:
 * docs/M6-AUDIO-FOCUS.md.
 */
internal fun audioFocusChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )

    // --- 972. M6, parcel-stream audio
    // focus gate, step 918
    // (docs/M6-AUDIO-FOCUS.md).
    check("audio focus: doc exists") {
        File(seed, "docs/M6-AUDIO-FOCUS.md")
            .exists()
    }
    check("audio focus: duck offer ducks once") {
        audioFocusAction(
            AUDIO_FOCUS_LOSS_TRANSIENT_CAN_DUCK,
            ducked = false, paused = false,
        ) == AudioFocusAction.DUCK &&
            audioFocusAction(
                AUDIO_FOCUS_LOSS_TRANSIENT_CAN_DUCK,
                ducked = true, paused = false,
            ) == AudioFocusAction.HOLD &&
            // Already silent under a pause:
            // a duck offer changes nothing.
            audioFocusAction(
                AUDIO_FOCUS_LOSS_TRANSIENT_CAN_DUCK,
                ducked = false, paused = true,
            ) == AudioFocusAction.HOLD
    }
    check("audio focus: transient loss pauses") {
        audioFocusAction(
            AUDIO_FOCUS_LOSS_TRANSIENT,
            ducked = false, paused = false,
        ) == AudioFocusAction.PAUSE &&
            audioFocusAction(
                AUDIO_FOCUS_LOSS_TRANSIENT,
                ducked = true, paused = false,
            ) == AudioFocusAction.PAUSE &&
            audioFocusAction(
                AUDIO_FOCUS_LOSS_TRANSIENT,
                ducked = false, paused = true,
            ) == AudioFocusAction.HOLD
    }
    check("audio focus: permanent loss releases") {
        audioFocusAction(
            AUDIO_FOCUS_LOSS,
            ducked = false, paused = false,
        ) == AudioFocusAction.PAUSE_AND_RELEASE &&
            !audioFocusHeldAfter(
                AudioFocusAction.PAUSE_AND_RELEASE, true,
            ) &&
            audioFocusHeldAfter(
                AudioFocusAction.PAUSE, true,
            ) &&
            audioFocusHeldAfter(
                AudioFocusAction.DUCK, true,
            )
    }
    check("audio focus: gain resumes/unducks only claimed") {
        audioFocusAction(
            AUDIO_FOCUS_GAIN,
            ducked = false, paused = true,
        ) == AudioFocusAction.RESUME &&
            audioFocusAction(
                AUDIO_FOCUS_GAIN,
                ducked = true, paused = false,
            ) == AudioFocusAction.UNDUCK &&
            // Nothing claimed: a gain restarts
            // nothing the wearer stopped.
            audioFocusAction(
                AUDIO_FOCUS_GAIN,
                ducked = false, paused = false,
            ) == AudioFocusAction.HOLD &&
            audioFocusAction(
                99, ducked = true, paused = true,
            ) == AudioFocusAction.HOLD
    }
    check("audio focus: claim transitions") {
        audioFocusDuckedAfter(
            AudioFocusAction.DUCK, false,
        ) &&
            !audioFocusDuckedAfter(
                AudioFocusAction.UNDUCK, true,
            ) &&
            !audioFocusDuckedAfter(
                AudioFocusAction.PAUSE, true,
            ) &&
            audioFocusPausedAfter(
                AudioFocusAction.PAUSE, false,
            ) &&
            audioFocusPausedAfter(
                AudioFocusAction.PAUSE_AND_RELEASE, false,
            ) &&
            !audioFocusPausedAfter(
                AudioFocusAction.RESUME, true,
            ) &&
            audioFocusDuckedAfter(
                AudioFocusAction.HOLD, true,
            ) &&
            audioFocusPausedAfter(
                AudioFocusAction.HOLD, true,
            )
    }
    check("audio focus: wanted rule") {
        audioFocusWanted(
            connected = true, musicOn = true,
            foreground = true, hasParcelAudio = true,
        ) &&
            !audioFocusWanted(
                connected = false, musicOn = true,
                foreground = true, hasParcelAudio = true,
            ) &&
            !audioFocusWanted(
                connected = true, musicOn = false,
                foreground = true, hasParcelAudio = true,
            ) &&
            !audioFocusWanted(
                connected = true, musicOn = true,
                foreground = false, hasParcelAudio = true,
            ) &&
            !audioFocusWanted(
                connected = true, musicOn = true,
                foreground = true, hasParcelAudio = false,
            )
    }
    check("audio focus: ducked volume") {
        audioFocusVolume(0.6f, ducked = false) == 0.6f &&
            audioFocusVolume(0.5f, ducked = true) == 0.1f &&
            audioFocusVolume(0f, ducked = true) == 0f &&
            audioFocusVolume(2f, ducked = false) == 1f &&
            audioFocusVolume(-1f, ducked = true) == 0f
    }
    check("audio focus: activity request wired") {
        activity.contains(
            "AudioManager.AUDIOFOCUS_GAIN",
        ) &&
            activity.contains(
                "setAcceptsDelayedFocusGain(true)",
            ) &&
            activity.contains(
                "requestAudioFocus(request)",
            ) &&
            activity.contains(
                "abandonAudioFocusRequest(request)",
            ) &&
            // A standing pause claim never
            // re-asks, so a permanent loss
            // cannot restart over its taker.
            activity.contains(
                "if (!audioFocusPaused) requestAudioFocus()",
            )
    }
    check("audio focus: gate rides plan + feed") {
        // Step 922: the plan + feed read
        // the effective pause (focus or
        // the becoming-noisy latch).
        activity.contains(
            "foreground = activityForeground &&",
        ) &&
            activity.contains(
                "!audioEffectivePaused(",
            ) &&
            activity.contains(
                "musicOn = activityForeground &&",
            ) &&
            activity.contains("audioFocusVolume(")
    }
    audioFocusSurfacesChecks(seed)
}
