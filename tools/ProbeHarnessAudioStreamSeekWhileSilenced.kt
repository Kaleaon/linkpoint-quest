package app.linkpoint.quest.tools

import app.linkpoint.core.model.MediaPlayback
import app.linkpoint.core.model.MediaState
import app.linkpoint.core.model.ParcelMedia
import app.linkpoint.quest.xr.UserMediaControl
import app.linkpoint.quest.xr.VrAudioSettings
import app.linkpoint.quest.xr.parcelMediaSeekDue
import app.linkpoint.quest.xr.parcelMusicPlan
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 533 (M6 step 479)
 * lives in its own file, like sections
 * 332-532. UNVERIFIED-ON-DEVICE.
 *
 * The plan asked the media seek — and
 * advanced its seek clock — while no
 * media stream stood (music off or
 * disconnected releases the player), so
 * step 478 dropped the seek yet the
 * position was never re-asked when the
 * stream stood again and the media
 * restarted from the beginning. No
 * check claims a player ran. Docs:
 * docs/M6-AUDIO-STREAM-SEEK-WHILE-SILENCED.md.
 */
internal fun audioStreamSeekWhileSilencedChecks(seed: File) {
    // --- 533. M6, audio stream seek
    // while silenced, step 479
    // (docs/M6-AUDIO-STREAM-SEEK-WHILE-SILENCED.md).
    check("standing stream, distinct time past zero: seek due") {
        parcelMediaSeekDue(streamStands = true, timeSeconds = 12.5f, lastSeekSeconds = Float.NaN)
    }
    check("silenced stream: seek never due") {
        !parcelMediaSeekDue(streamStands = false, timeSeconds = 12.5f, lastSeekSeconds = Float.NaN)
    }
    check("standing stream, same time: not due twice") {
        !parcelMediaSeekDue(streamStands = true, timeSeconds = 12.5f, lastSeekSeconds = 12.5f)
    }
    check("standing stream, zero time: never due") {
        !parcelMediaSeekDue(streamStands = true, timeSeconds = 0f, lastSeekSeconds = Float.NaN)
    }
    val audio = ParcelMedia(
        "http://example.com/media.mp3", UUID(0L, 1L), false,
        "audio/mpeg", "", 0, 0, true,
    )
    val playing = MediaPlayback(MediaState.PLAYING, 12.5f, false)
    val off = VrAudioSettings.DEFAULT.withMusicOn(false)
    check("music off: no seek asked, clock not advanced") {
        val result = parcelMusicPlan(
            true, off, null, audio, playing, UserMediaControl.FOLLOW, Float.NaN,
        )
        result.plan.mediaSeekMs == null && result.lastSeekSeconds.isNaN()
    }
    check("disconnected: no seek asked, clock not advanced") {
        val result = parcelMusicPlan(
            false, VrAudioSettings.DEFAULT, null, audio, playing,
            UserMediaControl.FOLLOW, Float.NaN,
        )
        result.plan.mediaSeekMs == null && result.lastSeekSeconds.isNaN()
    }
    check("music back on: the silenced position is asked") {
        val silenced = parcelMusicPlan(
            true, off, null, audio, playing, UserMediaControl.FOLLOW, Float.NaN,
        )
        val back = parcelMusicPlan(
            true, VrAudioSettings.DEFAULT, null, audio, playing,
            UserMediaControl.FOLLOW, silenced.lastSeekSeconds,
        )
        back.plan.mediaSeekMs == 12500 && back.lastSeekSeconds == 12.5f
    }
    check("reconnected: the silenced position is asked") {
        val silenced = parcelMusicPlan(
            false, VrAudioSettings.DEFAULT, null, audio, playing,
            UserMediaControl.FOLLOW, Float.NaN,
        )
        val back = parcelMusicPlan(
            true, VrAudioSettings.DEFAULT, null, audio, playing,
            UserMediaControl.FOLLOW, silenced.lastSeekSeconds,
        )
        back.plan.mediaSeekMs == 12500 && back.lastSeekSeconds == 12.5f
    }
    check("standing stream still asks once, then stands") {
        val first = parcelMusicPlan(
            true, VrAudioSettings.DEFAULT, null, audio, playing,
            UserMediaControl.FOLLOW, Float.NaN,
        )
        val second = parcelMusicPlan(
            true, VrAudioSettings.DEFAULT, null, audio, playing,
            UserMediaControl.FOLLOW, first.lastSeekSeconds,
        )
        first.plan.mediaSeekMs == 12500 && second.plan.mediaSeekMs == null &&
            second.lastSeekSeconds == 12.5f
    }
    check("wearer PAUSE hold still takes the seek") {
        val held = parcelMusicPlan(
            true, VrAudioSettings.DEFAULT, null, audio, playing,
            UserMediaControl.PAUSE, Float.NaN,
        )
        held.plan.mediaSeekMs == 12500 && held.lastSeekSeconds == 12.5f
    }
    check("no audio media: clock reset, step 480") {
        val result = parcelMusicPlan(
            true, VrAudioSettings.DEFAULT, null, null, playing,
            UserMediaControl.FOLLOW, 3f,
        )
        result.plan.mediaSeekMs == null && result.lastSeekSeconds.isNaN()
    }
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/xr/" +
            "VrParcelMusic.kt",
    ).readText()
    check("plan asks the seek rule of the standing stream once") {
        src.split(
            "mediaStreamStands, playback.timeSeconds, " +
                "lastSeekSeconds, sameStream,",
        ).size - 1 == 1 &&
            src.contains(
                // Step 915: foreground joined the
                // standing condition.
                "val mediaStreamStands = foreground && " +
                    "connected && settings.musicOn && " +
                    "audio != null",
            )
    }
    check("clock resets while no stream stands, step 480") {
        src.contains(
            "val nextSeek = parcelMediaSeekClock(" +
                "mediaStreamStands, playback.timeSeconds)",
        )
    }
}
