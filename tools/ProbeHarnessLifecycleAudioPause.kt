package app.linkpoint.quest.tools

import app.linkpoint.core.model.MediaPlayback
import app.linkpoint.core.model.MediaState
import app.linkpoint.core.model.ParcelInfo
import app.linkpoint.core.model.ParcelMedia
import app.linkpoint.quest.xr.UserMediaControl
import app.linkpoint.quest.xr.VrAudioSettings
import app.linkpoint.quest.xr.parcelMusicLifecycleReapply
import app.linkpoint.quest.xr.parcelMusicPlan
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 969 (M6 step 915)
 * lives in its own file, like sections
 * 332-968. UNVERIFIED-ON-DEVICE.
 *
 * Survey: QuestVrActivity overrode only
 * onDestroy — parcel music/media kept
 * sounding through an activity pause
 * (headset off, shell overlay), and a
 * parcel event while paused could
 * restart them. Fix: foreground gate in
 * parcelMusicPlan + onPause/onResume
 * re-apply. Shell-owned, no SEAM, no
 * wire. Docs: docs/M6-LIFECYCLE-AUDIO-PAUSE.md.
 */
internal fun lifecycleAudioPauseChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val musicUrl = "http://example.com/stream.mp3"
    val mediaUrl = "http://example.com/media.mp3"
    val media = ParcelMedia(
        mediaUrl,
        UUID.fromString(
            "11111111-2222-3333-4444-555555555555",
        ),
        false, "audio/mpeg", "", 0, 0, true,
    )
    val parcel = ParcelInfo(
        localId = 1, name = "Test Parcel",
        description = "", areaSqm = 1024,
        ownerId = null, maxPrims = null,
        totalPrims = null, musicUrl = musicUrl,
        mediaUrl = mediaUrl, media = media,
    )
    val playing = MediaPlayback(
        MediaState.PLAYING, 12.5f, false,
    )
    fun plan(
        foreground: Boolean,
        control: UserMediaControl =
            UserMediaControl.FOLLOW,
        lastSeek: Float = Float.NaN,
    ) = parcelMusicPlan(
        connected = true,
        settings = VrAudioSettings.DEFAULT,
        parcel = parcel,
        media = media,
        playback = playing,
        userMediaControl = control,
        lastSeekSeconds = lastSeek,
        foreground = foreground,
    )

    // --- 969. M6, lifecycle audio pause,
    // step 915 (docs/M6-LIFECYCLE-AUDIO-PAUSE.md).
    check("lifecycle audio: doc exists") {
        File(seed, "docs/M6-LIFECYCLE-AUDIO-PAUSE.md")
            .exists()
    }
    check("lifecycle audio: paused silences music") {
        val r = plan(foreground = false)
        r.plan.music.url == null && !r.plan.music.play
    }
    check("lifecycle audio: paused silences media") {
        val r = plan(foreground = false)
        r.plan.media.url == null && !r.plan.media.play &&
            r.plan.mediaSeekMs == null
    }
    check("lifecycle audio: paused seek clock stands") {
        // Step-479 rule: a position never asked
        // must not advance the clock.
        plan(foreground = false)
            .lastSeekSeconds.isNaN()
    }
    check("lifecycle audio: resume re-asks position") {
        val paused = plan(foreground = false)
        val resumed = plan(
            foreground = true,
            lastSeek = paused.lastSeekSeconds,
        )
        resumed.plan.mediaSeekMs == 12500 &&
            resumed.plan.music.play &&
            resumed.plan.media.play
    }
    check("lifecycle audio: foreground default plays") {
        // No foreground argument: pre-915
        // behaviour, positional callers stand.
        val r = parcelMusicPlan(
            true, VrAudioSettings.DEFAULT, parcel,
            media, playing, UserMediaControl.FOLLOW,
            Float.NaN,
        )
        r.plan.music.url == musicUrl &&
            r.plan.music.play && r.plan.media.play &&
            r.plan.mediaSeekMs == 12500
    }
    check("lifecycle audio: wearer PLAY cannot sound paused") {
        val r = plan(
            foreground = false,
            control = UserMediaControl.PLAY,
        )
        !r.plan.media.play && r.plan.media.url == null &&
            !r.plan.music.play
    }
    check("lifecycle audio: reapply truth table") {
        !parcelMusicLifecycleReapply(false, false) &&
            parcelMusicLifecycleReapply(true, false) &&
            parcelMusicLifecycleReapply(false, true) &&
            parcelMusicLifecycleReapply(true, true)
    }
    check("lifecycle audio: activity pause/resume wired") {
        activity.contains("override fun onPause()") &&
            activity.contains("override fun onResume()") &&
            activity.contains(
                "activityForeground = false",
            ) &&
            activity.contains(
                "activityForeground = true",
            )
    }
    check("lifecycle audio: foreground rides plan + feed") {
        activity.contains(
            "foreground = activityForeground",
        ) &&
            activity.contains(
                // Step 918: the focus pause
                // joins the foreground gate;
                // step 922: read through the
                // effective pause (focus or
                // the becoming-noisy latch).
                "musicOn = activityForeground &&"
            ) &&
            activity.contains(
                "parcelMusicLifecycleReapply(",
            )
    }
    mediaDecoderLifecycleChecks(seed)
}
