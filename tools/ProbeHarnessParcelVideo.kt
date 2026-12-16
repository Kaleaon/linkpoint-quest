package app.linkpoint.quest.tools

import app.linkpoint.core.model.MediaPlayback
import app.linkpoint.core.model.MediaState
import app.linkpoint.core.model.ParcelMedia
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.render.PrimTextureFeed
import app.linkpoint.quest.render.WorldSync
import app.linkpoint.quest.render.primTextureFeed
import app.linkpoint.quest.render.resolvedFaceAppearance
import app.linkpoint.quest.session.MediaDecoderCommand
import app.linkpoint.quest.session.PARCEL_MEDIA_KEY
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.parcelMediaFaces
import app.linkpoint.quest.session.stepParcelMediaImpl
import app.linkpoint.quest.xr.ParcelVideoState
import app.linkpoint.quest.xr.UserMediaControl
import app.linkpoint.quest.xr.mediaRowActionLabel
import app.linkpoint.quest.xr.mediaRowStatus
import app.linkpoint.quest.xr.parcelMediaPlugin
import app.linkpoint.quest.xr.parcelVideoMedia
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 466 (M6 step 412) lives
 * in its own file, like sections 332-465.
 * UNVERIFIED-ON-DEVICE.
 *
 * Parcel video/page through the step-410 decoder
 * source: the candidate/plugin rules (audio stays
 * the music player's), the impl step over the
 * simulator state + wearer control, the session
 * merge (Start ordered, no face switch and no
 * PLAYING before a real frame, frames upload
 * under the media id, pause keeps the frame, stop
 * reverts, seek/volume/loop, HEAD-probe plugin,
 * bounded failure + PLAY restart, music-off and
 * clear stop), the face scan, and the render
 * resolution pins. No check claims a decoder ran
 * — frames are submitted by hand at the seam.
 * Docs: docs/M6-PARCEL-VIDEO.md.
 */
internal fun parcelVideoChecks(seed: File) {
    // --- 466. M6, parcel video, step 412
    // (docs/M6-PARCEL-VIDEO.md).
    val mediaId = UUID(0, 4120)
    val video = ParcelMedia(
        "https://media.example/movie.mp4", mediaId,
        false, "video/mp4", "", 512, 256, false,
    )
    val page = ParcelMedia(
        "https://media.example/page", mediaId,
        false, "text/html", "", 512, 256, false,
    )
    val audio = ParcelMedia(
        "https://media.example/radio.mp3", mediaId,
        false, "audio/mpeg", "", 0, 0, false,
    )
    check("parcel video candidate: video and page stand, audio and screenless do not") {
        parcelVideoMedia(video) == video &&
            parcelVideoMedia(page) == page &&
            parcelVideoMedia(audio) == null &&
            parcelVideoMedia(video.copy(mediaId = null)) == null &&
            parcelVideoMedia(video.copy(url = "")) == null &&
            parcelVideoMedia(video.copy(width = 4096)) == null &&
            parcelVideoMedia(null) == null
    }
    check("parcel plugin: declared type wins, unknown http waits, no guess") {
        parcelMediaPlugin(video) ==
            ObjectMediaPlayback.MediaPlugin.VIDEO &&
            parcelMediaPlugin(page) ==
            ObjectMediaPlayback.MediaPlugin.WEB &&
            parcelMediaPlugin(video.copy(type = "")) ==
            ObjectMediaPlayback.MediaPlugin.UNKNOWN &&
            parcelMediaPlugin(video.copy(type = "image/png")) ==
            ObjectMediaPlayback.MediaPlugin.UNKNOWN &&
            parcelMediaPlugin(
                video.copy(type = "", url = "data:text/html,x"),
            ) == ObjectMediaPlayback.MediaPlugin.WEB
    }
    val simPlaying = MediaPlayback(MediaState.PLAYING, 0f, false)
    val simStopped = MediaPlayback(MediaState.STOPPED, 0f, false)
    val simPaused = MediaPlayback(MediaState.PAUSED, 0f, false)
    check("media row: video loads before frame, plays after, no screen named") {
        mediaRowStatus(video, simStopped, UserMediaControl.FOLLOW) ==
            "STOPPED" &&
            mediaRowStatus(video, simPlaying, UserMediaControl.FOLLOW) ==
            "LOADING VIDEO..." &&
            mediaRowStatus(
                video, simPlaying, UserMediaControl.FOLLOW,
                ParcelVideoState.PLAYING,
            ) == "PLAYING" &&
            mediaRowStatus(
                video, simPlaying, UserMediaControl.PAUSE,
                ParcelVideoState.PAUSED,
            ) == "PAUSED" &&
            mediaRowStatus(
                video, simPlaying, UserMediaControl.FOLLOW,
                ParcelVideoState.FAILED,
            ) == "COULD NOT PLAY" &&
            mediaRowStatus(
                video.copy(mediaId = null), simPlaying,
                UserMediaControl.FOLLOW,
            ) == "VIDEO - NOT PLAYED" &&
            mediaRowActionLabel(video, simStopped, UserMediaControl.FOLLOW) ==
            "PLAY" &&
            mediaRowActionLabel(video, simPlaying, UserMediaControl.FOLLOW) ==
            "PAUSE"
    }
    check("parcel impl step: wanted loads, pause-before-frame remembers, music off drops") {
        val loading = stepParcelMediaImpl(
            null, video, simPlaying, UserMediaControl.FOLLOW, true,
        )
        val pausedFirst = stepParcelMediaImpl(
            null, video, simPaused, UserMediaControl.FOLLOW, true,
        )
        val stopped = stepParcelMediaImpl(
            null, video, simStopped, UserMediaControl.FOLLOW, true,
        )
        loading?.state ==
            ObjectMediaPlayback.MediaPlaybackState.LOADING &&
            loading.mediaTextureId == mediaId &&
            loading.plugin == ObjectMediaPlayback.MediaPlugin.VIDEO &&
            pausedFirst?.state ==
            ObjectMediaPlayback.MediaPlaybackState.LOADING &&
            pausedFirst.previousState ==
            ObjectMediaPlayback.MediaPlaybackState.PAUSED &&
            stopped?.state ==
            ObjectMediaPlayback.MediaPlaybackState.STOPPED &&
            stepParcelMediaImpl(
                null, video, simPlaying, UserMediaControl.FOLLOW, false,
            ) == null &&
            stepParcelMediaImpl(
                null, audio, simPlaying, UserMediaControl.FOLLOW, true,
            ) == null
    }
    fun face(texture: UUID) = FaceAppearance(
        texture, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f,
    )
    val screen = SimObject(
        localId = 21L, fullId = UUID(0, 4121),
        position = Vec3(10f, 20f, 30f), rotation = Quat.IDENTITY,
        textures = TextureEntry(
            face(UUID(0, 4122)), mapOf(2 to face(mediaId)),
        ),
    )
    val billboard = SimObject(
        localId = 22L, fullId = UUID(0, 4123),
        position = Vec3(12f, 20f, 30f), rotation = Quat.IDENTITY,
        textures = TextureEntry(face(mediaId), emptyMap()),
    )
    check("parcel faces: explicit face and default texture both replace") {
        val faces = parcelMediaFaces(listOf(screen, billboard), mediaId)
        (21L to 2) in faces && (21L to 0) !in faces &&
            (22L to 0) in faces && (22L to 5) in faces
    }
    fun session(): ViewerSession {
        val s = ViewerSession("Test Resident", UUID(0, 4124).toString())
        s.store.putForTest(screen)
        s.store.putForTest(billboard)
        return s
    }
    fun feed(
        s: ViewerSession,
        media: ParcelMedia?,
        playback: MediaPlayback,
        control: UserMediaControl = UserMediaControl.FOLLOW,
        musicOn: Boolean = true,
        volume: Float = 0.6f,
    ) = s.applyParcelMedia(true, media, playback, control, musicOn, volume)
    val frame = ObjectMediaPlayback.MediaFrame(
        512, 256, 0, 0, 512, 256, ByteArray(512 * 256 * 4),
    )
    check("session orders parcel decoder, no switch or PLAYING before frame") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, video, simPlaying)
        val snap = s.snapshot()
        val start = commands.filterIsInstance<
            MediaDecoderCommand.Start>().singleOrNull()
        start?.key == PARCEL_MEDIA_KEY &&
            start.plugin == ObjectMediaPlayback.MediaPlugin.VIDEO &&
            start.volume == 0.6f &&
            s.parcelVideoState() == ParcelVideoState.LOADING &&
            snap != null && snap.mediaPlayingFaces.isEmpty() &&
            snap.parcelMediaTextureId == null
    }
    check("frame lands PLAYING, faces switch, upload under media id") {
        val s = session()
        feed(s, video, simPlaying)
        s.snapshot()
        val submitted = s.submitMediaFrame(
            PARCEL_MEDIA_KEY.objectId, PARCEL_MEDIA_KEY.faceIndex, frame,
        )
        val snap = s.snapshot()
        submitted &&
            s.parcelVideoState() == ParcelVideoState.PLAYING &&
            snap != null &&
            (21L to 2) in snap.mediaPlayingFaces &&
            (22L to 0) in snap.mediaPlayingFaces &&
            snap.parcelMediaTextureId == mediaId &&
            snap.mediaFrames.singleOrNull()?.mediaTextureId == mediaId
    }
    check("pause keeps frame on faces, resume and stop follow control and sim") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, video, simPlaying)
        s.snapshot()
        s.submitMediaFrame(
            PARCEL_MEDIA_KEY.objectId, PARCEL_MEDIA_KEY.faceIndex, frame,
        )
        feed(s, video, simPlaying, UserMediaControl.PAUSE)
        val pausedSnap = s.snapshot()
        val pausedOk = s.parcelVideoState() == ParcelVideoState.PAUSED &&
            pausedSnap != null &&
            (21L to 2) in pausedSnap.mediaPlayingFaces &&
            commands.any { it is MediaDecoderCommand.Pause }
        feed(s, video, simPlaying, UserMediaControl.PLAY)
        s.snapshot()
        val resumedOk = s.parcelVideoState() == ParcelVideoState.PLAYING &&
            commands.any { it is MediaDecoderCommand.Resume }
        feed(s, video, simStopped)
        val stoppedSnap = s.snapshot()
        pausedOk && resumedOk &&
            s.parcelVideoState() == ParcelVideoState.STOPPED &&
            stoppedSnap != null &&
            stoppedSnap.mediaPlayingFaces.isEmpty() &&
            stoppedSnap.parcelMediaTextureId == null &&
            commands.any { it is MediaDecoderCommand.Stop }
    }
    check("audio parcel media never becomes a decoder impl") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, audio, simPlaying)
        s.snapshot()
        commands.isEmpty() &&
            PARCEL_MEDIA_KEY !in s.mediaImpls &&
            s.parcelVideoState() == ParcelVideoState.NONE
    }
    check("page plays WEB, unknown type waits for HEAD probe plugin") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, page, simPlaying)
        s.snapshot()
        val webStart = commands.filterIsInstance<
            MediaDecoderCommand.Start>().singleOrNull()
        val s2 = session()
        val commands2 = ArrayList<MediaDecoderCommand>()
        s2.mediaDecoderCommands = { commands2 += it }
        var probed = false
        s2.mediaHeadProbe = { impls ->
            if (PARCEL_MEDIA_KEY in impls) probed = true
        }
        feed(s2, video.copy(type = ""), simPlaying)
        s2.snapshot()
        val waiting = commands2.isEmpty() && probed &&
            s2.parcelVideoState() == ParcelVideoState.LOADING
        s2.applyMediaPlugin(
            PARCEL_MEDIA_KEY, video.url,
            ObjectMediaPlayback.MediaPlugin.VIDEO,
        )
        s2.snapshot()
        webStart?.plugin == ObjectMediaPlayback.MediaPlugin.WEB &&
            waiting && commands2.any {
                it is MediaDecoderCommand.Start
            }
    }
    check("seek and volume reach live decoder, loop move restarts it") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, video, simPlaying)
        s.snapshot()
        commands.clear()
        feed(s, video, MediaPlayback(MediaState.PLAYING, 12f, false))
        s.snapshot()
        val seekOk = commands.any {
            it is MediaDecoderCommand.Seek && it.seconds == 12f
        }
        commands.clear()
        feed(
            s, video, MediaPlayback(MediaState.PLAYING, 12f, false),
            volume = 0.3f,
        )
        s.snapshot()
        val volumeOk = commands.any {
            it is MediaDecoderCommand.SetVolume && it.volume == 0.3f
        }
        commands.clear()
        feed(s, video, MediaPlayback(MediaState.PLAYING, 12f, true))
        s.snapshot()
        seekOk && volumeOk &&
            commands.any { it is MediaDecoderCommand.Stop } &&
            commands.any {
                it is MediaDecoderCommand.Start && it.autoLoop
            }
    }
    check("decoder failure is bounded, PLAY over failed restarts") {
        val s = session()
        var now = 0L
        s.mediaDecoderClockMs = { now }
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, video, simPlaying)
        s.snapshot()
        repeat(3) {
            s.reportMediaDecoderFailure(
                PARCEL_MEDIA_KEY.objectId,
                PARCEL_MEDIA_KEY.faceIndex, video.url,
            )
            now += 31_000L
            s.snapshot()
        }
        val failed = s.parcelVideoState() == ParcelVideoState.FAILED
        commands.clear()
        feed(s, video, simPlaying, UserMediaControl.PAUSE)
        s.snapshot()
        feed(s, video, simPlaying, UserMediaControl.PLAY)
        s.snapshot()
        failed && commands.any {
            it is MediaDecoderCommand.Start
        } && s.parcelVideoState() == ParcelVideoState.LOADING
    }
    check("music off and world clear stop the parcel decoder") {
        val s = session()
        val commands = ArrayList<MediaDecoderCommand>()
        s.mediaDecoderCommands = { commands += it }
        feed(s, video, simPlaying)
        s.snapshot()
        commands.clear()
        feed(s, video, simPlaying, musicOn = false)
        s.snapshot()
        val musicOffOk = commands.any {
            it is MediaDecoderCommand.Stop
        } && PARCEL_MEDIA_KEY !in s.mediaImpls
        feed(s, video, simPlaying)
        s.snapshot()
        commands.clear()
        s.clearWorld()
        s.snapshot()
        musicOffOk && commands.any {
            it is MediaDecoderCommand.Stop
        } && s.parcelVideoState() == ParcelVideoState.NONE
    }
    check("render resolution feeds parcel face resident-only, signature folds id") {
        val resolved = resolvedFaceAppearance(
            screen, 2, null,
            mediaPlaying = true, parcelMediaTextureId = mediaId,
        )
        val feed = primTextureFeed(resolved.appearance, mediaId)
        val sync = WorldSync()
        val faces = setOf(21L to 2)
        resolved.appearance?.textureId == mediaId &&
            feed == PrimTextureFeed.Media(mediaId) &&
            sync.signature(screen, null, emptyMap(), faces, mediaId) !=
            sync.signature(screen, null, emptyMap(), faces, UUID(0, 4125))
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt",
    ).readText()
    check("activity feeds parcel media, row reads decoder state, urls unlogged") {
        activity.contains("viewerSession?.applyParcelMedia(") &&
            activity.contains("parcelVideoState()") &&
            activity.contains("parcelVideoMedia(media) == null") &&
            !File(
                seed,
                "app/src/main/kotlin/app/linkpoint/quest/session/" +
                    "ParcelMediaVideo.kt",
            ).readText().contains("Log.")
    }
}
