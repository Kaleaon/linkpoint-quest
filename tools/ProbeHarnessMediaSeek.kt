package app.linkpoint.quest.tools

import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.MediaEntry
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlaybackState
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.render.MediaFaceKey
import app.linkpoint.quest.session.MediaControlOutcome
import app.linkpoint.quest.session.MediaDecoderCommand
import app.linkpoint.quest.session.MediaSeekDecision
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.mediaDecoderPosition
import app.linkpoint.quest.session.mediaPositionLabel
import app.linkpoint.quest.session.mediaSeekStatusLine
import app.linkpoint.quest.session.mediaSeekTarget
import app.linkpoint.quest.xr.MediaControlsPanelHit
import app.linkpoint.quest.xr.MediaControlsPanelLayout
import app.linkpoint.quest.xr.MediaControlsPanelRow
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 473 (M6 step 419)
 * lives in its own file, like sections
 * 332-472. UNVERIFIED-ON-DEVICE.
 *
 * Seek once a decoder reports position:
 * the pure sanitize/target/label/status
 * rules, a session end-to-end (live VIDEO
 * face -> position report -> relative
 * seek through controlMedia's perms gate
 * -> decoder Seek command, standing
 * position moving only on the next
 * report; no position / WEB / stale URL /
 * refused perms all seek nothing), the
 * panel seek slots drawn only over a
 * reported position, plus platform /
 * activity pins. No check claims a
 * MediaPlayer ran.
 * Docs: docs/M6-MEDIA-SEEK.md.
 */
internal fun mediaSeekChecks(seed: File) {
    // --- 473. M6, media seek, step 419
    // (docs/M6-MEDIA-SEEK.md).
    val url = "https://media.example/movie.mp4"
    check("position sanitize: unknown duration, clamp, refuse") {
        val live = mediaDecoderPosition(url, 42_000, -1)
        val clamped = mediaDecoderPosition(url, 99_000, 90_000)
        live?.positionSeconds == 42f &&
            live.durationSeconds == null &&
            clamped?.positionSeconds == 90f &&
            clamped.durationSeconds == 90f &&
            mediaDecoderPosition("", 0, 90_000) == null &&
            mediaDecoderPosition(url, -1, 90_000) == null &&
            mediaDecoderPosition(url, 0, 0)?.durationSeconds ==
            null
    }
    check("seek target clamps to zero and duration") {
        val pos = mediaDecoderPosition(url, 42_000, 90_000)!!
        val live = mediaDecoderPosition(url, 42_000, -1)!!
        mediaSeekTarget(pos, 10f) == 52f &&
            mediaSeekTarget(pos, -60f) == 0f &&
            mediaSeekTarget(pos, 600f) == 90f &&
            mediaSeekTarget(live, 600f) == 642f &&
            mediaSeekTarget(pos, 0f) == null &&
            mediaSeekTarget(pos, Float.NaN) == null
    }
    check("position label and seek status name the target") {
        mediaPositionLabel(
            mediaDecoderPosition(url, 42_000, 90_000)!!,
        ) == "0:42/1:30" &&
            mediaPositionLabel(
                mediaDecoderPosition(url, 3_725_000, -1)!!,
            ) == "62:05" &&
            mediaSeekStatusLine(
                0,
                MediaSeekDecision(
                    MediaControlOutcome.APPLIED, 52f,
                ),
            ) == "FACE 0 SEEK 0:52" &&
            mediaSeekStatusLine(
                1, MediaSeekDecision(null, null),
            ) == "FACE 1 NO POSITION" &&
            mediaSeekStatusLine(
                2,
                MediaSeekDecision(
                    MediaControlOutcome.REFUSED_PERMS, 52f,
                ),
            ) == "FACE 2 NO CONTROL PERM"
    }

    val objectId = UUID(0, 4190)
    fun liveSession(
        permsControl: Int,
        plugin: ObjectMediaPlayback.MediaPlugin,
    ): ViewerSession {
        val session = ViewerSession(
            "Test Resident", objectId.toString(),
        )
        session.store.putForTest(
            SimObject(
                localId = 7L, fullId = objectId,
                position = Vec3(10f, 20f, 30f),
                rotation = Quat.IDENTITY,
                textures = TextureEntry(
                    FaceAppearance(
                        UUID(0, 4191),
                        floatArrayOf(1f, 1f, 1f, 1f),
                        1f, 1f, 0f,
                    ),
                    emptyMap(),
                ),
                mediaTextureIds = listOf(UUID(0, 4192)),
                mediaEntries = listOf(
                    MediaEntry(
                        homeUrl = url, currentUrl = url,
                        autoPlay = true, autoLoop = false,
                        widthPx = 640, heightPx = 360,
                        permsControl = permsControl,
                    ),
                ),
            ),
        )
        session.snapshot()
        session.applyMediaPlugin(
            MediaFaceKey(objectId, 0), url, plugin,
        )
        session.submitMediaFrame(
            objectId, 0,
            ObjectMediaPlayback.MediaFrame(
                640, 360, 0, 0, 640, 360,
                ByteArray(640 * 360 * 4),
            ),
        )
        session.snapshot()
        return session
    }

    check("reported position seeks the live decoder") {
        val session = liveSession(
            ObjectMediaPlayback.PERM_ALL,
            ObjectMediaPlayback.MediaPlugin.VIDEO,
        )
        val commands = ArrayList<MediaDecoderCommand>()
        session.mediaDecoderCommands = { commands += it }
        val reported = session.reportMediaPosition(
            objectId, 0, url, 42_000, 90_000,
        )
        val rowBefore = session.mediaControlRows(objectId)
            .single()
        val decision = session.seekMediaBy(objectId, 0, 10f)
        session.snapshot()
        val impl = session.mediaImpls
            .getValue(MediaFaceKey(objectId, 0))
        reported &&
            rowBefore.position?.positionSeconds == 42f &&
            decision.outcome == MediaControlOutcome.APPLIED &&
            decision.targetSeconds == 52f &&
            commands.any {
                it is MediaDecoderCommand.Seek &&
                    it.key == MediaFaceKey(objectId, 0) &&
                    it.seconds == 52f
            } &&
            impl.state == MediaPlaybackState.PLAYING &&
            // The standing position moves only
            // when the decoder next reports.
            session.mediaPosition(objectId, 0)
                ?.positionSeconds == 42f &&
            session.reportMediaPosition(
                objectId, 0, url, 52_000, 90_000,
            ) &&
            session.mediaPosition(objectId, 0)
                ?.positionSeconds == 52f
    }
    check("no position, WEB and stale URL seek nothing") {
        val video = liveSession(
            ObjectMediaPlayback.PERM_ALL,
            ObjectMediaPlayback.MediaPlugin.VIDEO,
        )
        val web = liveSession(
            ObjectMediaPlayback.PERM_ALL,
            ObjectMediaPlayback.MediaPlugin.WEB,
        )
        video.seekMediaBy(objectId, 0, 10f) ==
            MediaSeekDecision(null, null) &&
            !video.reportMediaPosition(
                objectId, 0,
                "https://media.example/other.mp4",
                1_000, 90_000,
            ) &&
            !web.reportMediaPosition(
                objectId, 0, url, 1_000, 90_000,
            ) &&
            web.seekMediaBy(objectId, 0, 10f).outcome == null &&
            web.mediaControlRows(objectId).single()
                .position == null
    }
    check("perms_control refuses the seek whole") {
        val session = liveSession(
            0, ObjectMediaPlayback.MediaPlugin.VIDEO,
        )
        val commands = ArrayList<MediaDecoderCommand>()
        session.mediaDecoderCommands = { commands += it }
        session.reportMediaPosition(
            objectId, 0, url, 42_000, 90_000,
        )
        val decision = session.seekMediaBy(objectId, 0, 10f)
        session.snapshot()
        decision.outcome ==
            MediaControlOutcome.REFUSED_PERMS &&
            commands.none {
                it is MediaDecoderCommand.Seek
            }
    }
    check("stop and failure retire the standing position") {
        val session = liveSession(
            ObjectMediaPlayback.PERM_ALL,
            ObjectMediaPlayback.MediaPlugin.VIDEO,
        )
        session.reportMediaPosition(
            objectId, 0, url, 42_000, 90_000,
        )
        val stopped = session.controlMedia(
            objectId, 0,
            app.linkpoint.quest.session
                .MediaControlAction.STOP,
        )
        stopped == MediaControlOutcome.APPLIED &&
            session.mediaPosition(objectId, 0) == null &&
            session.seekMediaBy(objectId, 0, 10f).outcome ==
            null
    }
    check("panel seek slots only over a reported position") {
        val rows = listOf(
            MediaControlsPanelRow(
                faceIndex = 0, stateLabel = "PLAYING",
                mini = false, volumePercent = 100,
                focused = false, positionLabel = "0:42/1:30",
            ),
            MediaControlsPanelRow(
                faceIndex = 1, stateLabel = "PLAYING",
                mini = false, volumePercent = 100,
                focused = false,
            ),
        )
        fun centre(row: Int, slot: Int): Pair<Float, Float> {
            val r = MediaControlsPanelLayout.buttonRect(row, slot)
            return (r.x + r.w / 2) to (r.y + r.h / 2)
        }
        val back = centre(
            0, MediaControlsPanelLayout.SLOT_SEEK_BACK,
        )
        val fwd = centre(
            0, MediaControlsPanelLayout.SLOT_SEEK_FORWARD,
        )
        val noPos = centre(
            1, MediaControlsPanelLayout.SLOT_SEEK_FORWARD,
        )
        MediaControlsPanelLayout.hitAt(
            back.first, back.second, rows,
        ) == MediaControlsPanelHit.SeekBack(0) &&
            MediaControlsPanelLayout.hitAt(
                fwd.first, fwd.second, rows,
            ) == MediaControlsPanelHit.SeekForward(0) &&
            MediaControlsPanelLayout.hitAt(
                noPos.first, noPos.second, rows,
            ) == null
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("platform reports MediaPlayer position, never WebView") {
        platform.contains("onPosition(") &&
            platform.contains("player.currentPosition") &&
            platform.contains("setOnSeekCompleteListener") &&
            platform.contains("reportPosition(decoder)")
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity wires position report and seek taps") {
        activity.contains("reportMediaPosition(") &&
            activity.contains("seekMediaBy(") &&
            activity.contains("MediaControlsPanelHit.SeekBack") &&
            activity.contains("mediaSeekStatusLine(")
    }
}
