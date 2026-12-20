package app.linkpoint.quest.tools

import app.linkpoint.core.model.MediaPlayback
import app.linkpoint.core.model.MediaState
import app.linkpoint.core.model.ParcelMedia
import app.linkpoint.quest.xr.UserMediaControl
import app.linkpoint.quest.xr.VrAudioSettings
import app.linkpoint.quest.xr.applyMediaCommand
import app.linkpoint.quest.xr.parcelMediaSeekDue
import app.linkpoint.quest.xr.parcelMusicPlan
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 535 (M6 step 481)
 * lives in its own file, like sections
 * 332-534. UNVERIFIED-ON-DEVICE.
 *
 * Steps 478-480 held, froze and
 * re-asked the parcel media seek —
 * but survey found zero never sought:
 * the due rule required a time past
 * zero, so a TIME command to the
 * start, or STOP resetting the time
 * after a nonzero TIME, was dropped
 * while the seek clock still advanced
 * to zero and never re-asked it. The
 * media played on from where it
 * stood instead of rewinding. No
 * check claims a player ran. Docs:
 * docs/M6-AUDIO-STREAM-SEEK-TO-ZERO.md.
 */
internal fun audioStreamSeekToZeroChecks(seed: File) {
    // --- 535. M6, audio stream seek
    // to zero, step 481
    // (docs/M6-AUDIO-STREAM-SEEK-TO-ZERO.md).
    check("same stream, zero after a nonzero time: due") {
        parcelMediaSeekDue(
            streamStands = true, timeSeconds = 0f,
            lastSeekSeconds = 30f, sameStream = true,
        )
    }
    check("same stream, zero asked twice: not due twice") {
        !parcelMediaSeekDue(
            streamStands = true, timeSeconds = 0f,
            lastSeekSeconds = 0f, sameStream = true,
        )
    }
    check("first standing at zero: fresh stream seeks nothing") {
        !parcelMediaSeekDue(
            streamStands = true, timeSeconds = 0f,
            lastSeekSeconds = Float.NaN, sameStream = true,
        )
    }
    check("new address at zero: fresh stream seeks nothing") {
        !parcelMediaSeekDue(
            streamStands = true, timeSeconds = 0f,
            lastSeekSeconds = 30f, sameStream = false,
        )
    }
    check("silenced stream at zero: never due") {
        !parcelMediaSeekDue(
            streamStands = false, timeSeconds = 0f,
            lastSeekSeconds = 30f, sameStream = true,
        )
    }
    check("negative time: never due") {
        !parcelMediaSeekDue(
            streamStands = true, timeSeconds = -5f,
            lastSeekSeconds = 30f, sameStream = true,
        )
    }
    check("nonzero rule unchanged: distinct due, same not") {
        parcelMediaSeekDue(
            streamStands = true, timeSeconds = 12.5f,
            lastSeekSeconds = 30f, sameStream = true,
        ) && !parcelMediaSeekDue(
            streamStands = true, timeSeconds = 30f,
            lastSeekSeconds = 30f, sameStream = true,
        )
    }
    val audio = ParcelMedia(
        "http://example.com/media.mp3", UUID(0L, 1L), false,
        "audio/mpeg", "", 0, 0, true,
    )
    fun plan(
        connected: Boolean,
        settings: VrAudioSettings,
        playback: MediaPlayback,
        lastSeconds: Float,
        lastUrl: String?,
    ) = parcelMusicPlan(
        connected, settings, null, audio, playback,
        UserMediaControl.FOLLOW, lastSeconds, lastUrl,
    )
    check("TIME to zero rewinds once, then stands") {
        val at30 = MediaPlayback(MediaState.PLAYING, 30f, false)
        val first = plan(true, VrAudioSettings.DEFAULT, at30, Float.NaN, null)
        val rewound = applyMediaCommand(at30, 6L, 0f).playback
        val second = plan(
            true, VrAudioSettings.DEFAULT, rewound,
            first.lastSeekSeconds, first.lastSeekUrl,
        )
        val third = plan(
            true, VrAudioSettings.DEFAULT, rewound,
            second.lastSeekSeconds, second.lastSeekUrl,
        )
        first.plan.mediaSeekMs == 30000 && second.plan.mediaSeekMs == 0 &&
            second.lastSeekSeconds == 0f && third.plan.mediaSeekMs == null
    }
    check("STOP after a nonzero TIME rewinds") {
        val at30 = MediaPlayback(MediaState.PLAYING, 30f, false)
        val first = plan(true, VrAudioSettings.DEFAULT, at30, Float.NaN, null)
        val stopped = applyMediaCommand(at30, 0L, 0f).playback
        val second = plan(
            true, VrAudioSettings.DEFAULT, stopped,
            first.lastSeekSeconds, first.lastSeekUrl,
        )
        stopped.state == MediaState.STOPPED && second.plan.mediaSeekMs == 0 &&
            !second.plan.media.play
    }
    check("zero commanded while silenced: reopened stream needs no seek") {
        val at30 = MediaPlayback(MediaState.PLAYING, 30f, false)
        val first = plan(true, VrAudioSettings.DEFAULT, at30, Float.NaN, null)
        val off = VrAudioSettings.DEFAULT.withMusicOn(false)
        val silenced = plan(
            true, off, MediaPlayback(MediaState.PLAYING, 0f, false),
            first.lastSeekSeconds, first.lastSeekUrl,
        )
        val back = plan(
            true, VrAudioSettings.DEFAULT,
            MediaPlayback(MediaState.PLAYING, 0f, false),
            silenced.lastSeekSeconds, silenced.lastSeekUrl,
        )
        silenced.plan.mediaSeekMs == null && silenced.lastSeekSeconds.isNaN() &&
            back.plan.mediaSeekMs == null && back.lastSeekSeconds == 0f
    }
    check("zero then nonzero again: both asked") {
        val atZero = plan(
            true, VrAudioSettings.DEFAULT,
            MediaPlayback(MediaState.PLAYING, 0f, false), 30f, audio.url,
        )
        val at12 = plan(
            true, VrAudioSettings.DEFAULT,
            MediaPlayback(MediaState.PLAYING, 12.5f, false),
            atZero.lastSeekSeconds, atZero.lastSeekUrl,
        )
        atZero.plan.mediaSeekMs == 0 && at12.plan.mediaSeekMs == 12500
    }
    check("plan emits the zero seek in milliseconds") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/" +
                "VrParcelMusic.kt",
        ).readText()
        src.contains("timeSeconds == 0f ->") &&
            src.contains("sameStream && (lastSeekSeconds > 0f ||") &&
            src.contains("playback.timeSeconds * 1000f") &&
            src.contains("ms.toInt()")
    }
    check("player takes the zero seek through the held path") {
        val player = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/audio/" +
                "ParcelMusicPlayer.kt",
        ).readText()
        val stream = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/audio/" +
                "StreamPlayer.kt",
        ).readText()
        player.contains("plan.mediaSeekMs?.let { media.seekTo(it) }") &&
            stream.contains("pendingSeekMs = ms.coerceAtLeast(0)") &&
            stream.contains("player?.seekTo(ms.coerceAtLeast(0))")
    }
}
