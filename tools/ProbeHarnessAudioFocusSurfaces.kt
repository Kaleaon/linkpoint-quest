package app.linkpoint.quest.tools

import app.linkpoint.quest.audio.audioFocusGateOpen
import app.linkpoint.quest.audio.audioFocusVolume
import java.io.File

/**
 * ProbeHarness section 973 (M6 step 919)
 * lives in its own file, like sections
 * 332-972. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 918 gated only the parcel
 * streams on audio focus; the SoundPool
 * world/preview sounds and the
 * object-media decoders ignored a duck
 * or focus pause entirely. Fix: both
 * yield under the same gate, combined
 * with the step-916/917 lifecycle gate.
 * Shell-owned, no SEAM, no wire. Docs:
 * docs/M6-AUDIO-FOCUS-SURFACES.md.
 */
internal fun audioFocusSurfacesChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val backend = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/audio/AndroidSoundBackend.kt",
    )
    val source = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/media/AndroidMediaDecoderSource.kt",
    )
    val contract = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/session/MediaDecoder.kt",
    )

    // --- 973. M6, world sound + object
    // media under the audio-focus gate,
    // step 919
    // (docs/M6-AUDIO-FOCUS-SURFACES.md).
    check("focus surfaces: doc exists") {
        File(seed, "docs/M6-AUDIO-FOCUS-SURFACES.md")
            .exists()
    }
    check("focus surfaces: combined gate truth table") {
        audioFocusGateOpen(
            foreground = true, focusPaused = false,
        ) &&
            !audioFocusGateOpen(
                foreground = true, focusPaused = true,
            ) &&
            !audioFocusGateOpen(
                foreground = false, focusPaused = false,
            ) &&
            !audioFocusGateOpen(
                foreground = false, focusPaused = true,
            )
    }
    check("focus surfaces: duck scales, zero stays zero") {
        audioFocusVolume(0.8f, ducked = true) ==
            0.8f * 0.2f &&
            audioFocusVolume(0.8f, ducked = false) == 0.8f &&
            audioFocusVolume(0f, ducked = true) == 0f
    }
    check("focus surfaces: sound pool ducks commanded volumes") {
        backend.contains("fun setAudioFocus(") &&
            backend.contains(
                "audioFocusVolume(c.left, focusDucked)",
            ) &&
            backend.contains(
                "audioFocusVolume(c.right, focusDucked)",
            ) &&
            // Commanded volumes stored
            // unducked: setVolume keeps the
            // wearer's word, pool reads scaled.
            backend.contains("c.left = left; c.right = right")
    }
    check("focus surfaces: sound start defers under focus pause") {
        backend.contains(
            "soundStartAllowed(audioFocusGateOpen(" +
                "activityForeground, focusPaused))",
        ) &&
            backend.contains("private fun applyGateLocked()")
    }
    check("focus surfaces: decoder contract default drops") {
        contract.contains(
            "fun setAudioFocus(ducked: Boolean, " +
                "paused: Boolean) {}",
        )
    }
    check("focus surfaces: video duck stores commanded volume") {
        source.contains("var commandedVolume: Float? = null") &&
            source.contains("decoder.commandedVolume = clamped") &&
            source.contains(
                "audioFocusVolume(volume, focusDucked)",
            ) &&
            // WEB has no volume verb: the
            // duck branch is VIDEO-only.
            source.contains("if (decoder is VideoStanding)")
    }
    check("focus surfaces: decoder gate is combined") {
        source.contains("private fun gateOpen(): Boolean") &&
            source.contains(
                "audioFocusGateOpen(activityForeground, focusPaused)",
            ) &&
            source.contains("decoder.gatePaused = !gateOpen()") &&
            source.contains("if (!gateOpen())") &&
            !source.contains("decoder.gatePaused = !activityForeground")
    }
    check("focus surfaces: activity pushes claims, creates nothing") {
        activity.contains("private fun applyAudioFocusToSurfaces()") &&
            activity.contains(
                "soundBackend?.setAudioFocus(",
            ) &&
            activity.contains(
                "mediaDecoderSource?.setAudioFocus(",
            ) &&
            // Seeded at creation, both
            // surfaces (step 922: with the
            // effective pause claim).
            activity.split(
                "created.setAudioFocus(",
            ).size - 1 >= 2
    }
    check("focus surfaces: cleared claims release surfaces") {
        // Listener, plan re-apply (delayed
        // pause / unwanted clear) and
        // stopParcelMusic all push the
        // standing claims, so no surface
        // stands ducked/paused after the
        // request is abandoned.
        activity.split("applyAudioFocusToSurfaces()")
            .size - 1 >= 4
    }
    audioFocusStandaloneChecks(seed)
}
