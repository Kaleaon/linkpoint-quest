package app.linkpoint.quest.tools

import app.linkpoint.core.model.MediaPlayback
import app.linkpoint.core.model.MediaState
import app.linkpoint.core.model.ParcelMedia
import app.linkpoint.quest.session.MediaDecoderCommand
import app.linkpoint.quest.session.PARCEL_MEDIA_KEY
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.parcelVideoSeekDue
import app.linkpoint.quest.xr.UserMediaControl
import app.linkpoint.quest.xr.VrAudioSettings
import app.linkpoint.quest.xr.applyMediaCommand
import app.linkpoint.quest.xr.parcelMediaSeekDue
import app.linkpoint.quest.xr.parcelMediaStopRewind
import app.linkpoint.quest.xr.parcelMusicPlan
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 538 (M6 step 484)
 * lives in its own file, like sections
 * 332-537. UNVERIFIED-ON-DEVICE.
 *
 * Steps 481-483 rewound a zero
 * commanded after a nonzero TIME,
 * but a STOP after playing from
 * zero with no TIME ever commanded
 * asked nothing: the commanded
 * time stood at zero the whole
 * play, the seek clock read zero
 * as already asked, and PLAY
 * resumed where the player or
 * decoder stood instead of
 * restarting. The state transition
 * is the ask. No check claims a
 * player or decoder ran. Docs:
 * docs/M6-PARCEL-MEDIA-STOP-REWIND.md.
 */
internal fun parcelMediaStopRewindChecks(seed: File) {
    // --- 538. M6, parcel media STOP
    // rewind, step 484
    // (docs/M6-PARCEL-MEDIA-STOP-REWIND.md).
    val playing0 = MediaPlayback(MediaState.PLAYING, 0f, false)
    val paused0 = MediaPlayback(MediaState.PAUSED, 0f, false)
    val stopped0 = MediaPlayback(MediaState.STOPPED, 0f, false)
    check("STOP after playing or pausing at zero: a rewind") {
        parcelMediaStopRewind(MediaState.PLAYING, stopped0) &&
            parcelMediaStopRewind(MediaState.PAUSED, stopped0)
    }
    check("no transition, no rewind: stopped, playing, nonzero") {
        !parcelMediaStopRewind(MediaState.STOPPED, stopped0) &&
            !parcelMediaStopRewind(MediaState.PLAYING, playing0) &&
            !parcelMediaStopRewind(
                MediaState.PLAYING,
                MediaPlayback(MediaState.STOPPED, 30f, false),
            )
    }
    check("audio: STOP rewind due at a zero clock") {
        parcelMediaSeekDue(true, 0f, 0f, stopRewind = true)
    }
    check("audio: zero clock without the transition seeks nothing") {
        !parcelMediaSeekDue(true, 0f, 0f) &&
            !parcelMediaSeekDue(true, 0f, 0f, stopRewind = false)
    }
    check("audio: fresh, new-address and silenced STOPs seek nothing") {
        !parcelMediaSeekDue(true, 0f, Float.NaN, stopRewind = true) &&
            !parcelMediaSeekDue(
                true, 0f, 0f, sameStream = false, stopRewind = true,
            ) &&
            !parcelMediaSeekDue(false, 0f, 0f, stopRewind = true)
    }
    check("video: STOP rewind due at a zero clock, twin guards hold") {
        parcelVideoSeekDue(true, 0f, 0f, stopRewind = true) &&
            !parcelVideoSeekDue(true, 0f, 0f) &&
            !parcelVideoSeekDue(true, 0f, Float.NaN, stopRewind = true) &&
            !parcelVideoSeekDue(
                true, 0f, 0f, sameStream = false, stopRewind = true,
            ) &&
            !parcelVideoSeekDue(false, 0f, 0f, stopRewind = true)
    }
    val audio = ParcelMedia(
        "http://example.com/media.mp3", UUID(0L, 4840L), false,
        "audio/mpeg", "", 0, 0, true,
    )
    fun plan(
        playback: MediaPlayback,
        lastSeconds: Float,
        lastUrl: String?,
        lastState: MediaState,
        settings: VrAudioSettings = VrAudioSettings.DEFAULT,
    ) = parcelMusicPlan(
        true, settings, null, audio, playback,
        UserMediaControl.FOLLOW, lastSeconds, lastUrl, lastState,
    )
    check("audio plan: play from zero, STOP rewinds once, PLAY restarts") {
        val first = plan(playing0, Float.NaN, null, MediaState.STOPPED)
        val stopped = applyMediaCommand(playing0, 0L, 0f).playback
        val second = plan(
            stopped, first.lastSeekSeconds, first.lastSeekUrl,
            first.lastPlaybackState,
        )
        val third = plan(
            stopped, second.lastSeekSeconds, second.lastSeekUrl,
            second.lastPlaybackState,
        )
        val replay = plan(
            playing0, third.lastSeekSeconds, third.lastSeekUrl,
            third.lastPlaybackState,
        )
        first.plan.mediaSeekMs == null &&
            first.lastPlaybackState == MediaState.PLAYING &&
            second.plan.mediaSeekMs == 0 && !second.plan.media.play &&
            third.plan.mediaSeekMs == null &&
            replay.plan.mediaSeekMs == null && replay.plan.media.play
    }
    check("audio plan: STOP after pausing from zero rewinds") {
        val first = plan(paused0, Float.NaN, null, MediaState.PLAYING)
        val second = plan(
            stopped0, first.lastSeekSeconds, first.lastSeekUrl,
            first.lastPlaybackState,
        )
        first.plan.mediaSeekMs == null && second.plan.mediaSeekMs == 0
    }
    check("audio plan: STOP while silenced, return needs no seek") {
        val first = plan(playing0, Float.NaN, null, MediaState.STOPPED)
        val off = VrAudioSettings.DEFAULT.withMusicOn(false)
        val silenced = plan(
            stopped0, first.lastSeekSeconds, first.lastSeekUrl,
            first.lastPlaybackState, off,
        )
        val back = plan(
            stopped0, silenced.lastSeekSeconds, silenced.lastSeekUrl,
            silenced.lastPlaybackState,
        )
        silenced.plan.mediaSeekMs == null &&
            silenced.lastSeekSeconds.isNaN() &&
            back.plan.mediaSeekMs == null && back.lastSeekSeconds == 0f
    }
    val video = ParcelMedia(
        "https://media.example/movie.mp4", UUID(0, 4841),
        false, "video/mp4", "", 512, 256, false,
    )
    fun session(): ViewerSession =
        ViewerSession("Test Resident", UUID(0, 4842).toString())
    fun feed(s: ViewerSession, playback: MediaPlayback) =
        s.applyParcelMedia(
            true, video, playback,
            UserMediaControl.FOLLOW, true, 0.6f,
        )
    check("video session: STOP after playing from zero seeks zero") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, playing0)
        s.snapshot()
        commands.clear()
        feed(s, stopped0)
        s.snapshot()
        commands.any {
            it is MediaDecoderCommand.Seek &&
                it.key == PARCEL_MEDIA_KEY && it.seconds == 0f
        }
    }
    check("video session: a second STOP asks nothing again") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, playing0)
        s.snapshot()
        feed(s, stopped0)
        s.snapshot()
        commands.clear()
        feed(s, stopped0)
        s.snapshot()
        commands.none { it is MediaDecoderCommand.Seek }
    }
    check("activity carries the state and each command's playback") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/" +
                "QuestVrActivity.kt",
        ).readText()
        src.contains("parcelMusicLastPlaybackState") &&
            src.contains("applyParcelMusic(playback)") &&
            src.contains("commandedPlayback: MediaPlayback? = null")
    }
    check("session reads the feed's previous state for the rewind") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/session/" +
                "ViewerSession.kt",
        ).readText()
        src.contains("val previousPlaybackState = parcelPlaybackFeed.state") &&
            src.contains("parcelMediaStopRewind(")
    }
}
