package app.linkpoint.quest.tools

import app.linkpoint.quest.audio.audioFocusAnyWanted
import app.linkpoint.quest.audio.audioFocusLoopingSoundWorthy
import app.linkpoint.quest.audio.audioFocusMediaSounding
import app.linkpoint.quest.audio.audioFocusStandaloneWanted
import java.io.File

/**
 * ProbeHarness section 974 (M6 step 920)
 * lives in its own file, like sections
 * 332-973. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 918-919 gated every
 * surface on audio focus, but only the
 * parcel streams asked for it — a
 * looping world sound or sounding media
 * prim with no parcel audio held no
 * focus. Fix: those long-form surfaces
 * hold the one standing AUDIOFOCUS_GAIN
 * request themselves; one-shots and the
 * preview never ask. Shell-owned, no
 * SEAM, no wire. Docs:
 * docs/M6-AUDIO-FOCUS-STANDALONE.md.
 */
internal fun audioFocusStandaloneChecks(seed: File) {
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

    // --- 974. M6, standalone audio-focus
    // request, step 920
    // (docs/M6-AUDIO-FOCUS-STANDALONE.md).
    check("focus standalone: doc exists") {
        File(seed, "docs/M6-AUDIO-FOCUS-STANDALONE.md")
            .exists()
    }
    check("focus standalone: wanted rule") {
        audioFocusStandaloneWanted(
            connected = true, foreground = true,
            loopingSound = true, soundingMedia = false,
        ) &&
            audioFocusStandaloneWanted(
                connected = true, foreground = true,
                loopingSound = false, soundingMedia = true,
            ) &&
            !audioFocusStandaloneWanted(
                connected = true, foreground = true,
                loopingSound = false, soundingMedia = false,
            ) &&
            !audioFocusStandaloneWanted(
                connected = false, foreground = true,
                loopingSound = true, soundingMedia = true,
            ) &&
            !audioFocusStandaloneWanted(
                connected = true, foreground = false,
                loopingSound = true, soundingMedia = true,
            )
    }
    check("focus standalone: any holder wants") {
        audioFocusAnyWanted(
            parcelWanted = true, standaloneWanted = false,
        ) &&
            audioFocusAnyWanted(
                parcelWanted = false, standaloneWanted = true,
            ) &&
            audioFocusAnyWanted(
                parcelWanted = true, standaloneWanted = true,
            ) &&
            !audioFocusAnyWanted(
                parcelWanted = false, standaloneWanted = false,
            )
    }
    check("focus standalone: looping worthy, one-shot not") {
        audioFocusLoopingSoundWorthy(
            loop = true, left = 0.5f, right = 0f,
        ) &&
            audioFocusLoopingSoundWorthy(
                loop = true, left = 0f, right = 0.5f,
            ) &&
            // A one-shot — world trigger or
            // preview — never asks, however
            // loud; a silent loop neither.
            !audioFocusLoopingSoundWorthy(
                loop = false, left = 1f, right = 1f,
            ) &&
            !audioFocusLoopingSoundWorthy(
                loop = true, left = 0f, right = 0f,
            )
    }
    check("focus standalone: media sounding rule") {
        audioFocusMediaSounding(
            commandedPaused = false, ended = false,
            commandedVolume = 0.8f,
        ) &&
            // WEB has no volume word: a page
            // may carry unmeasurable audio.
            audioFocusMediaSounding(
                commandedPaused = false, ended = false,
                commandedVolume = null,
            ) &&
            !audioFocusMediaSounding(
                commandedPaused = true, ended = false,
                commandedVolume = 0.8f,
            ) &&
            !audioFocusMediaSounding(
                commandedPaused = false, ended = true,
                commandedVolume = 0.8f,
            ) &&
            !audioFocusMediaSounding(
                commandedPaused = false, ended = false,
                commandedVolume = 0f,
            )
    }
    check("focus standalone: backend query + callback") {
        backend.contains("fun hasLoopingChannel()") &&
            backend.contains(
                "audioFocusLoopingSoundWorthy(" +
                    "it.loop, it.left, it.right)",
            ) &&
            backend.contains("var onChannelsChanged") &&
            // Play, stop, release and the
            // finish timer all re-ask.
            backend.split("onChannelsChanged()")
                .size - 1 >= 4
    }
    check("focus standalone: decoder query + callback") {
        source.contains("fun hasSoundingDecoder()") &&
            source.contains("audioFocusMediaSounding(") &&
            // The parcel decoder is step
            // 918's holder, not standalone.
            source.contains(
                "decoder.key != PARCEL_MEDIA_KEY",
            ) &&
            source.contains("var onSoundingChanged") &&
            source.split("onSoundingChanged()")
                .size - 1 >= 4
    }
    check("focus standalone: one update, triggers create nothing") {
        activity.contains("private fun updateAudioFocus()") &&
            activity.contains("private fun refreshAudioFocus()") &&
            activity.contains(
                "soundBackend\n                        " +
                    "?.hasLoopingChannel() ?: false",
            ) &&
            activity.contains(
                "mediaDecoderSource\n                        " +
                    "?.hasSoundingDecoder() ?: false",
            ) &&
            activity.contains("created.onChannelsChanged = {") &&
            activity.contains("created.onSoundingChanged = {")
    }
    check("focus standalone: latch stands, poll is no-op") {
        activity.contains(
            "private var audioFocusWantedStanding",
        ) &&
            activity.contains(
                "if (wanted == audioFocusWantedStanding &&",
            ) &&
            // A standing pause claim never
            // re-asks (permanent-loss latch).
            activity.contains(
                "if (!audioFocusPaused) requestAudioFocus()",
            ) &&
            // The tick poll + lifecycle
            // triggers ride refresh.
            activity.split("refreshAudioFocus()")
                .size - 1 >= 5
    }
    check("focus standalone: abandon when none, no leak") {
        // Unwanted abandons + clears both
        // claims in the one update; stop
        // and destroy abandon outright.
        activity.contains("audioFocusWantedStanding = wanted") &&
            activity.contains(
                "audioFocusWantedStanding = false",
            ) &&
            activity.split("abandonAudioFocus()")
                .size - 1 >= 4 &&
            // A destroyed activity's release
            // callbacks create no player.
            activity.contains("!isDestroyed")
    }
    memoryTrimChecks(seed)
}
