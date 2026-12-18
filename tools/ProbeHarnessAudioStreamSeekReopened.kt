package app.linkpoint.quest.tools

import app.linkpoint.core.model.MediaPlayback
import app.linkpoint.core.model.MediaState
import app.linkpoint.core.model.ParcelMedia
import app.linkpoint.quest.xr.UserMediaControl
import app.linkpoint.quest.xr.VrAudioSettings
import app.linkpoint.quest.xr.parcelMediaSeekClock
import app.linkpoint.quest.xr.parcelMediaSeekDue
import app.linkpoint.quest.xr.parcelMusicPlan
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 534 (M6 step 480)
 * lives in its own file, like sections
 * 332-533. UNVERIFIED-ON-DEVICE.
 *
 * Step 479 froze the seek clock while
 * no stream stood, so a position
 * commanded while silenced was
 * re-asked — but the unchanged
 * position never was: music off and
 * on, disconnect and reconnect, or
 * UNLOAD and return release the
 * player, the reopened stream starts
 * from the beginning, and the frozen
 * clock read the standing time as
 * already asked. A new media address
 * at the same commanded time met the
 * same silence. No check claims a
 * player ran. Docs:
 * docs/M6-AUDIO-STREAM-SEEK-REOPENED.md.
 */
internal fun audioStreamSeekReopenedChecks(seed: File) {
    // --- 534. M6, audio stream seek
    // reopened, step 480
    // (docs/M6-AUDIO-STREAM-SEEK-REOPENED.md).
    check("same stream, same time: not due twice") {
        !parcelMediaSeekDue(
            streamStands = true, timeSeconds = 12.5f,
            lastSeekSeconds = 12.5f, sameStream = true,
        )
    }
    check("new stream, same time: due again") {
        parcelMediaSeekDue(
            streamStands = true, timeSeconds = 12.5f,
            lastSeekSeconds = 12.5f, sameStream = false,
        )
    }
    check("new stream, zero time: never due") {
        !parcelMediaSeekDue(
            streamStands = true, timeSeconds = 0f,
            lastSeekSeconds = 12.5f, sameStream = false,
        )
    }
    check("silenced new stream: never due") {
        !parcelMediaSeekDue(
            streamStands = false, timeSeconds = 12.5f,
            lastSeekSeconds = 12.5f, sameStream = false,
        )
    }
    check("clock stands at the time while the stream stands") {
        parcelMediaSeekClock(streamStands = true, timeSeconds = 12.5f) == 12.5f
    }
    check("clock resets when no stream stands") {
        parcelMediaSeekClock(streamStands = false, timeSeconds = 12.5f).isNaN()
    }
    val audio = ParcelMedia(
        "http://example.com/media.mp3", UUID(0L, 1L), false,
        "audio/mpeg", "", 0, 0, true,
    )
    val other = ParcelMedia(
        "http://example.com/other.mp3", UUID(0L, 2L), false,
        "audio/mpeg", "", 0, 0, true,
    )
    val playing = MediaPlayback(MediaState.PLAYING, 12.5f, false)
    val off = VrAudioSettings.DEFAULT.withMusicOn(false)
    fun plan(
        connected: Boolean,
        settings: VrAudioSettings,
        media: ParcelMedia?,
        playback: MediaPlayback,
        lastSeconds: Float,
        lastUrl: String?,
    ) = parcelMusicPlan(
        connected, settings, null, media, playback,
        UserMediaControl.FOLLOW, lastSeconds, lastUrl,
    )
    check("music off and on, same time: position asked again") {
        val first = plan(true, VrAudioSettings.DEFAULT, audio, playing, Float.NaN, null)
        val silenced = plan(
            true, off, audio, playing, first.lastSeekSeconds, first.lastSeekUrl,
        )
        val back = plan(
            true, VrAudioSettings.DEFAULT, audio, playing,
            silenced.lastSeekSeconds, silenced.lastSeekUrl,
        )
        first.plan.mediaSeekMs == 12500 && silenced.plan.mediaSeekMs == null &&
            silenced.lastSeekSeconds.isNaN() && silenced.lastSeekUrl == null &&
            back.plan.mediaSeekMs == 12500 && back.lastSeekUrl == audio.url
    }
    check("disconnect and reconnect, same time: asked again") {
        val first = plan(true, VrAudioSettings.DEFAULT, audio, playing, Float.NaN, null)
        val gone = plan(
            false, VrAudioSettings.DEFAULT, audio, playing,
            first.lastSeekSeconds, first.lastSeekUrl,
        )
        val back = plan(
            true, VrAudioSettings.DEFAULT, audio, playing,
            gone.lastSeekSeconds, gone.lastSeekUrl,
        )
        gone.plan.mediaSeekMs == null && back.plan.mediaSeekMs == 12500
    }
    check("new address, same time: asked of the fresh stream") {
        val first = plan(true, VrAudioSettings.DEFAULT, audio, playing, Float.NaN, null)
        val moved = plan(
            true, VrAudioSettings.DEFAULT, other, playing,
            first.lastSeekSeconds, first.lastSeekUrl,
        )
        moved.plan.mediaSeekMs == 12500 && moved.lastSeekUrl == other.url
    }
    check("same address standing throughout: asked once") {
        val first = plan(true, VrAudioSettings.DEFAULT, audio, playing, Float.NaN, null)
        val second = plan(
            true, VrAudioSettings.DEFAULT, audio, playing,
            first.lastSeekSeconds, first.lastSeekUrl,
        )
        first.plan.mediaSeekMs == 12500 && second.plan.mediaSeekMs == null &&
            second.lastSeekSeconds == 12.5f && second.lastSeekUrl == audio.url
    }
    check("media gone and returned, same time: asked again") {
        val first = plan(true, VrAudioSettings.DEFAULT, audio, playing, Float.NaN, null)
        val gone = plan(
            true, VrAudioSettings.DEFAULT, null, playing,
            first.lastSeekSeconds, first.lastSeekUrl,
        )
        val back = plan(
            true, VrAudioSettings.DEFAULT, audio, playing,
            gone.lastSeekSeconds, gone.lastSeekUrl,
        )
        gone.plan.mediaSeekMs == null && gone.lastSeekSeconds.isNaN() &&
            back.plan.mediaSeekMs == 12500
    }
    check("zero time after silence: no seek, clock stands at zero") {
        val stopped = MediaPlayback(MediaState.STOPPED, 0f, false)
        val back = plan(true, VrAudioSettings.DEFAULT, audio, stopped, Float.NaN, null)
        back.plan.mediaSeekMs == null && back.lastSeekSeconds == 0f &&
            back.lastSeekUrl == audio.url
    }
    check("plan and activity carry the clock's address") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/" +
                "VrParcelMusic.kt",
        ).readText()
        val activity = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/" +
                "QuestVrActivity.kt",
        ).readText()
        src.contains(
            "parcelMediaSeekDue(mediaStreamStands, " +
                "playback.timeSeconds, lastSeekSeconds, sameStream)",
        ) && src.contains(
            "val nextSeek = parcelMediaSeekClock(" +
                "mediaStreamStands, playback.timeSeconds)",
        ) && activity.contains(
            "lastSeekUrl = parcelMusicLastSeekUrl,",
        ) && activity.contains(
            "parcelMusicLastSeekUrl = result.lastSeekUrl",
        )
    }
}
