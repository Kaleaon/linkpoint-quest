package app.linkpoint.quest.tools

import app.linkpoint.core.model.MediaPlayback
import app.linkpoint.core.model.MediaState
import app.linkpoint.core.model.ParcelMedia
import app.linkpoint.quest.session.MediaDecoderCommand
import app.linkpoint.quest.session.PARCEL_MEDIA_KEY
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.parcelVideoSeekDue
import app.linkpoint.quest.xr.UserMediaControl
import app.linkpoint.quest.xr.applyMediaCommand
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 536 (M6 step 482)
 * lives in its own file, like sections
 * 332-535. UNVERIFIED-ON-DEVICE.
 *
 * Step 481 let the parcel audio seek
 * to zero; its parcel-video twin in
 * ViewerSession still required a time
 * past zero, so a TIME to the start,
 * or STOP resetting the time after a
 * nonzero TIME, never reached the
 * decoder while the seek clock still
 * advanced to zero and never re-asked
 * it. The video played on from where
 * it stood instead of rewinding. No
 * check claims a decoder ran. Docs:
 * docs/M6-PARCEL-VIDEO-SEEK-TO-ZERO.md.
 */
internal fun parcelVideoSeekToZeroChecks(seed: File) {
    // --- 536. M6, parcel video seek
    // to zero, step 482
    // (docs/M6-PARCEL-VIDEO-SEEK-TO-ZERO.md).
    check("same stream, zero after a nonzero time: due") {
        parcelVideoSeekDue(true, 0f, 30f, sameStream = true)
    }
    check("same stream, zero asked twice: not due twice") {
        !parcelVideoSeekDue(true, 0f, 0f, sameStream = true)
    }
    check("first standing at zero: fresh stream seeks nothing") {
        !parcelVideoSeekDue(true, 0f, Float.NaN, sameStream = true)
    }
    check("new address at zero: fresh stream seeks nothing") {
        !parcelVideoSeekDue(true, 0f, 30f, sameStream = false)
    }
    check("negative and NaN times: never due") {
        !parcelVideoSeekDue(true, -5f, 30f) &&
            !parcelVideoSeekDue(true, Float.NaN, 30f)
    }
    check("nonzero rule unchanged: distinct due, same not") {
        parcelVideoSeekDue(true, 12.5f, 30f) &&
            !parcelVideoSeekDue(true, 30f, 30f)
    }
    val mediaId = UUID(0, 4820)
    val video = ParcelMedia(
        "https://media.example/movie.mp4", mediaId,
        false, "video/mp4", "", 512, 256, false,
    )
    fun session(): ViewerSession =
        ViewerSession("Test Resident", UUID(0, 4821).toString())
    fun feed(
        s: ViewerSession,
        media: ParcelMedia?,
        playback: MediaPlayback,
    ) = s.applyParcelMedia(
        true, media, playback,
        UserMediaControl.FOLLOW, true, 0.6f,
    )
    val playing = MediaPlayback(MediaState.PLAYING, 0f, false)
    val at30 = MediaPlayback(MediaState.PLAYING, 30f, false)
    check("live decoder: TIME to zero rewinds once, then stands") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, video, playing)
        s.snapshot()
        commands.clear()
        feed(s, video, at30)
        s.snapshot()
        val sought30 = commands.any {
            it is MediaDecoderCommand.Seek &&
                it.key == PARCEL_MEDIA_KEY && it.seconds == 30f
        }
        commands.clear()
        feed(s, video, applyMediaCommand(at30, 6L, 0f).playback)
        s.snapshot()
        val rewound = commands.count {
            it is MediaDecoderCommand.Seek && it.seconds == 0f
        } == 1
        commands.clear()
        feed(s, video, playing)
        s.snapshot()
        sought30 && rewound && commands.none {
            it is MediaDecoderCommand.Seek
        }
    }
    check("live decoder: STOP after a nonzero TIME rewinds") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, video, at30)
        s.snapshot()
        commands.clear()
        feed(s, video, applyMediaCommand(at30, 0L, 0f).playback)
        s.snapshot()
        commands.any {
            it is MediaDecoderCommand.Seek && it.seconds == 0f
        }
    }
    check("fresh video at zero: no seek ordered") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, video, playing)
        s.snapshot()
        commands.none { it is MediaDecoderCommand.Seek } &&
            commands.any {
                it is MediaDecoderCommand.Start &&
                    it.seekSeconds == 0f
            }
    }
    check("new address at zero after a nonzero time: no rewind") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, video, at30)
        s.snapshot()
        commands.clear()
        feed(
            s,
            video.copy(url = "https://media.example/other.mp4"),
            playing,
        )
        s.snapshot()
        commands.none {
            it is MediaDecoderCommand.Seek && it.seconds == 0f
        }
    }
    check("pending seek: zero replaces a held nonzero before Start") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, video, at30)
        feed(s, video, playing)
        s.snapshot()
        commands.any {
            it is MediaDecoderCommand.Start &&
                it.key == PARCEL_MEDIA_KEY &&
                it.seekSeconds == 0f
        } && commands.none {
            it is MediaDecoderCommand.Seek
        }
    }
    check("zero then nonzero again: both asked") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, video, at30)
        s.snapshot()
        commands.clear()
        feed(s, video, playing)
        s.snapshot()
        feed(
            s, video,
            MediaPlayback(MediaState.PLAYING, 12.5f, false),
        )
        s.snapshot()
        val seeks = commands.filterIsInstance<
            MediaDecoderCommand.Seek>().map { it.seconds }
        seeks == listOf(0f, 12.5f)
    }
    check("session asks the pure rule, clock carries its address") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/session/" +
                "ViewerSession.kt",
        ).readText()
        src.contains("parcelVideoSeekDue(") &&
            src.contains("candidate.url == parcelLastSeekUrl") &&
            src.contains("parcelLastSeekUrl = candidate.url") &&
            !src.contains("playback.timeSeconds > 0f")
    }
}
