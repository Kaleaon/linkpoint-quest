package app.linkpoint.quest.tools

import app.linkpoint.quest.audio.BecomingNoisyAction
import app.linkpoint.quest.audio.audioEffectivePaused
import app.linkpoint.quest.audio.becomingNoisyAction
import app.linkpoint.quest.audio.becomingNoisySounding
import java.io.File

/**
 * ProbeHarness section 976 (M6 step 922)
 * lives in its own file, like sections
 * 332-975. UNVERIFIED-ON-DEVICE.
 *
 * Survey: no ACTION_AUDIO_BECOMING_NOISY
 * handling anywhere in the shell — a
 * route drop (headphones unplugged,
 * Bluetooth gone) re-routed long-form
 * audio to the built-in speakers at
 * headphone volume and kept it there.
 * Fix: pure latch decision + receiver
 * registered while resumed, effective
 * pause claim beside the focus gate's,
 * wearer-action-only clear, no
 * auto-resume on replug. Shell-owned,
 * no SEAM, no wire. Docs:
 * docs/M6-AUDIO-BECOMING-NOISY.md.
 */
internal fun becomingNoisyChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )

    // --- 976. M6, audio becoming-noisy,
    // step 922 (docs/M6-AUDIO-BECOMING-NOISY.md).
    check("becoming noisy: doc exists") {
        File(seed, "docs/M6-AUDIO-BECOMING-NOISY.md")
            .exists()
    }
    check("becoming noisy: sounding latches, silent holds") {
        becomingNoisyAction(
            sounding = true, latched = false,
        ) == BecomingNoisyAction.LATCH_PAUSE &&
            // Nothing playing: music walked
            // into later starts normally.
            becomingNoisyAction(
                sounding = false, latched = false,
            ) == BecomingNoisyAction.HOLD &&
            // Already latched: the wearer's
            // to clear, not a second latch.
            becomingNoisyAction(
                sounding = true, latched = true,
            ) == BecomingNoisyAction.HOLD &&
            becomingNoisyAction(
                sounding = false, latched = true,
            ) == BecomingNoisyAction.HOLD
    }
    check("becoming noisy: sounding is focus-wanted or preview") {
        becomingNoisySounding(
            focusWanted = true, previewActive = false,
        ) &&
            becomingNoisySounding(
                focusWanted = false, previewActive = true,
            ) &&
            becomingNoisySounding(
                focusWanted = true, previewActive = true,
            ) &&
            !becomingNoisySounding(
                focusWanted = false, previewActive = false,
            )
    }
    check("becoming noisy: effective pause is either claim") {
        audioEffectivePaused(
            focusPaused = false, noisyLatched = false,
        ) == false &&
            audioEffectivePaused(
                focusPaused = true, noisyLatched = false,
            ) &&
            audioEffectivePaused(
                focusPaused = false, noisyLatched = true,
            ) &&
            audioEffectivePaused(
                focusPaused = true, noisyLatched = true,
            )
    }
    check("becoming noisy: focus gain never clears the latch") {
        // GAIN clears the focus claim
        // (step 918); under a standing
        // latch the effective pause — the
        // only claim surfaces read —
        // stands, so nothing restarts
        // onto unapproved speakers.
        audioEffectivePaused(
            focusPaused = false, noisyLatched = true,
        ) &&
            activity.contains(
                "val wanted = !audioNoisyLatched &&",
            )
    }
    check("becoming noisy: receiver registered while resumed only") {
        activity.contains(
            "AudioManager.ACTION_AUDIO_BECOMING_NOISY",
        ) &&
            activity.contains("registerBecomingNoisy()") &&
            activity.contains("unregisterBecomingNoisy()") &&
            activity.contains("RECEIVER_NOT_EXPORTED") &&
            // Cold start creates nothing:
            // the receiver is nullable and
            // built on the first register.
            activity.contains(
                "private var becomingNoisyReceiver: " +
                    "BroadcastReceiver? = null",
            ) &&
            activity.contains(
                "if (becomingNoisyRegistered) return",
            )
    }
    check("becoming noisy: latch pushes effective pause everywhere") {
        activity.contains(
            "private fun applyBecomingNoisy()",
        ) &&
            activity.contains(
                "audioNoisyLatched = true",
            ) &&
            // Surfaces and both creation
            // seeds read the effective
            // claim, never the focus claim
            // alone.
            !activity.contains(
                "setAudioFocus(audioFocusDucked, " +
                    "audioFocusPaused)",
            ) &&
            activity.contains(
                "val paused = audioEffectivePaused(",
            )
    }
    check("becoming noisy: parcel plan reads effective pause") {
        activity.contains(
            "foreground = activityForeground &&",
        ) &&
            activity.contains(
                "!audioEffectivePaused(",
            ) &&
            // The latch abandons focus via
            // the one update, never a
            // parallel request path.
            activity.contains(
                "audioNoisyLatched = true\n" +
                    "        updateAudioFocus()",
            )
    }
    check("becoming noisy: wearer action clears, replug never") {
        activity.contains(
            "private fun clearBecomingNoisyLatch()",
        ) &&
            // Sound-settings change and the
            // media row are the wearer
            // clears; stopParcelMusic is the
            // fresh-region clear.
            activity.split("clearBecomingNoisyLatch()")
                .size - 1 >= 3 &&
            activity.contains(
                "audioNoisyLatched = false",
            ) &&
            // No replug/headset-plug
            // auto-resume path exists.
            !activity.contains("ACTION_HEADSET_PLUG")
    }
    check("becoming noisy: sounding reads standing claims") {
        activity.contains(
            "focusWanted = audioFocusWantedStanding",
        ) &&
            activity.contains(
                "previewActive = soundPreview.isActive",
            ) &&
            activity.contains(
                "BecomingNoisyAction.LATCH_PAUSE",
            )
    }
    networkStateChecks(seed)
}
