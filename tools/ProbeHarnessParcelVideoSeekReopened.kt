package app.linkpoint.quest.tools

import app.linkpoint.core.model.MediaPlayback
import app.linkpoint.core.model.MediaState
import app.linkpoint.core.model.ParcelMedia
import app.linkpoint.quest.session.MediaDecoderCommand
import app.linkpoint.quest.session.PARCEL_MEDIA_KEY
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.parcelVideoSeekClock
import app.linkpoint.quest.session.parcelVideoSeekDue
import app.linkpoint.quest.xr.UserMediaControl
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 537 (M6 step 483)
 * lives in its own file, like sections
 * 332-536. UNVERIFIED-ON-DEVICE.
 *
 * Steps 479-480 let a silenced or
 * reopened parcel audio stream be
 * asked its position again; the
 * parcel-video seek still asked —
 * and advanced its clock — whether
 * or not a video stream stood.
 * Music off, disconnected, or no
 * candidate drops the impl and
 * releases the decoder, so the
 * unchanged position was never
 * re-asked on return and the fresh
 * decoder started from the
 * beginning; a new address at the
 * same time met the same silence.
 * No check claims a decoder ran.
 * Docs: docs/M6-PARCEL-VIDEO-SEEK-REOPENED.md.
 */
internal fun parcelVideoSeekReopenedChecks(seed: File) {
    // --- 537. M6, parcel video seek
    // reopened, step 483
    // (docs/M6-PARCEL-VIDEO-SEEK-REOPENED.md).
    check("silenced: a commanded time is not due") {
        !parcelVideoSeekDue(
            streamStands = false, 30f, Float.NaN,
        )
    }
    check("reopened: clock reset, standing time due again") {
        parcelVideoSeekDue(
            streamStands = true, 30f, Float.NaN,
        )
    }
    check("new address at the same time: due on its decoder") {
        parcelVideoSeekDue(
            true, 30f, 30f, sameStream = false,
        )
    }
    check("standing throughout: distinct due, same asked once") {
        parcelVideoSeekDue(true, 12.5f, 30f) &&
            !parcelVideoSeekDue(true, 30f, 30f)
    }
    check("clock stands only while the stream stands") {
        parcelVideoSeekClock(true, 12.5f) == 12.5f &&
            parcelVideoSeekClock(false, 12.5f).isNaN()
    }
    check("zero: silenced rewind held, standing rewind due") {
        !parcelVideoSeekDue(false, 0f, 30f) &&
            parcelVideoSeekDue(true, 0f, 30f)
    }
    val mediaId = UUID(0, 4830)
    val video = ParcelMedia(
        "https://media.example/movie.mp4", mediaId,
        false, "video/mp4", "", 512, 256, false,
    )
    fun session(): ViewerSession =
        ViewerSession("Test Resident", UUID(0, 4831).toString())
    fun feed(
        s: ViewerSession,
        media: ParcelMedia?,
        playback: MediaPlayback,
        connected: Boolean = true,
        musicOn: Boolean = true,
    ) = s.applyParcelMedia(
        connected, media, playback,
        UserMediaControl.FOLLOW, musicOn, 0.6f,
    )
    val at0 = MediaPlayback(MediaState.PLAYING, 0f, false)
    val at30 = MediaPlayback(MediaState.PLAYING, 30f, false)
    fun startsAt30(
        commands: List<MediaDecoderCommand>,
    ): Boolean = commands.any {
        it is MediaDecoderCommand.Start &&
            it.key == PARCEL_MEDIA_KEY &&
            it.seekSeconds == 30f
    }
    check("music off and on, unchanged time: asked again") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, video, at30)
        s.snapshot()
        feed(s, video, at30, musicOn = false)
        s.snapshot()
        commands.clear()
        feed(s, video, at30)
        s.snapshot()
        startsAt30(commands) && commands.none {
            it is MediaDecoderCommand.Seek
        }
    }
    check("TIME while music off: asked when the stream returns") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, video, at0)
        s.snapshot()
        commands.clear()
        feed(s, video, at30, musicOn = false)
        s.snapshot()
        val silenced = commands.none {
            it is MediaDecoderCommand.Seek ||
                it is MediaDecoderCommand.Start
        }
        commands.clear()
        feed(s, video, at30)
        s.snapshot()
        silenced && startsAt30(commands)
    }
    check("disconnected and back, unchanged time: asked again") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, video, at30)
        s.snapshot()
        feed(s, video, at30, connected = false)
        s.snapshot()
        commands.clear()
        feed(s, video, at30)
        s.snapshot()
        startsAt30(commands)
    }
    check("candidate gone and back, unchanged time: asked again") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, video, at30)
        s.snapshot()
        feed(s, null, at30)
        s.snapshot()
        commands.clear()
        feed(s, video, at30)
        s.snapshot()
        startsAt30(commands)
    }
    check("new address at the same time: Start carries the seek") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, video, at30)
        s.snapshot()
        commands.clear()
        feed(
            s,
            video.copy(url = "https://media.example/other.mp4"),
            at30,
        )
        s.snapshot()
        startsAt30(commands) && commands.none {
            it is MediaDecoderCommand.Seek
        }
    }
    check("pending seek dropped with the fallen stream") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, video, at30)
        feed(s, video, at0, musicOn = false)
        feed(s, video, at0)
        s.snapshot()
        commands.any {
            it is MediaDecoderCommand.Start &&
                it.seekSeconds == 0f
        } && commands.none {
            it is MediaDecoderCommand.Seek
        }
    }
    check("session gates the seek on the standing stream") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/session/" +
                "ViewerSession.kt",
        ).readText()
        val rule = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/session/" +
                "ParcelMediaVideo.kt",
        ).readText()
        src.contains("val streamStands = connected && musicOn") &&
            src.contains("parcelVideoSeekClock(") &&
            rule.contains("fun parcelVideoSeekClock(")
    }
}
