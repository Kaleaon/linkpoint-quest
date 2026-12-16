package app.linkpoint.quest.tools

import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.MediaEntry
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaImplState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlaybackState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlugin
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.render.MediaFaceKey
import app.linkpoint.quest.session.MediaControlAction
import app.linkpoint.quest.session.MediaControlCommand
import app.linkpoint.quest.session.MediaDecoderCommand
import app.linkpoint.quest.session.MediaDecoderManager
import app.linkpoint.quest.session.MediaDecoderStopReason
import app.linkpoint.quest.session.MediaYuvPlane
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.packArgbMediaFrame
import app.linkpoint.quest.session.packYuv420MediaFrame
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 463 (M6 step 409)
 * lives in its own file, like sections
 * 332-462. UNVERIFIED-ON-DEVICE.
 *
 * Media decoder seam: the manager's
 * reconcile (desired gating, cap priority,
 * replace/stop, pause/volume sync), control
 * translation, failure retry/exhaustion,
 * frame-proves-decoder, the session wiring
 * (snapshot delivery, hasSource, failure
 * retirement, PLAY restart, world-clear /
 * disconnect stops), and frame packing
 * (ARGB + YUV420 strides/colour/refusals).
 * No check claims a decoder ran — the
 * platform source is the next step.
 * Docs: docs/M6-MEDIA-DECODER.md.
 */
internal fun mediaDecoderChecks(seed: File) {
    val objectId = UUID(0, 4090)
    val mediaId = UUID(0, 4091)
    val diffuseId = UUID(0, 4092)
    val url = "https://media.example/home"
    fun entry() = MediaEntry(
        homeUrl = url, currentUrl = url,
        autoPlay = true, autoLoop = true,
        widthPx = 640, heightPx = 360,
    )
    fun impl(
        state: MediaPlaybackState =
            MediaPlaybackState.LOADING,
        current: String = url,
        plugin: MediaPlugin = MediaPlugin.WEB,
        focused: Boolean = false,
        face: Int = 0,
        id: UUID = objectId,
    ): MediaImplState = ObjectMediaPlayback.newImpl(
        id, face, mediaId, entry(),
    ).copy(
        currentUrl = current, state = state,
        plugin = plugin, focused = focused,
    )
    fun key(face: Int = 0, id: UUID = objectId) =
        MediaFaceKey(id, face)
    fun sessionWith(): ViewerSession {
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
                        diffuseId,
                        floatArrayOf(1f, 1f, 1f, 1f),
                        1f, 1f, 0f,
                    ),
                    emptyMap(),
                ),
                mediaTextureIds = listOf(mediaId),
                mediaEntries = listOf(entry()),
            ),
        )
        session.snapshot()
        return session
    }

    // --- 463. M6, media decoder, step 409
    // (docs/M6-MEDIA-DECODER.md).
    check("decoder starts only desired impls") {
        val manager = MediaDecoderManager()
        val none = manager.reconcile(
            mapOf(
                key(0) to impl(
                    plugin = MediaPlugin.UNKNOWN,
                ),
                key(1) to impl(
                    state = MediaPlaybackState.IDLE,
                ),
                key(2) to impl(
                    state = MediaPlaybackState.STOPPED,
                ),
                key(3) to impl(current = ""),
                key(4) to impl().copy(failed = true),
            ),
            nowMs = 1_000L,
        ) { 1f }
        val one = manager.reconcile(
            mapOf(key() to impl().copy(
                previousState =
                    MediaPlaybackState.PAUSED,
                previousTime = 12.5f,
            )),
            nowMs = 1_000L,
        ) { 0.5f }
        val start = one.commands.single()
            as MediaDecoderCommand.Start
        none.commands.isEmpty() &&
            start.url == url &&
            start.plugin == MediaPlugin.WEB &&
            start.textureWidth == 1024 &&
            start.textureHeight == 512 &&
            start.autoLoop && start.volume == 0.5f &&
            start.seekSeconds == 12.5f &&
            start.startPaused &&
            manager.liveCount == 1 &&
            // A settled registry orders nothing.
            manager.reconcile(
                mapOf(key() to impl().copy(
                    previousState =
                        MediaPlaybackState.PAUSED,
                )),
                nowMs = 2_000L,
            ) { 0.5f }.commands.isEmpty()
    }
    check("decoder replace stop and pause volume sync") {
        val manager = MediaDecoderManager()
        manager.reconcile(
            mapOf(key() to impl()), 0L,
        ) { 1f }
        val moved = manager.reconcile(
            mapOf(key() to impl(
                current = "https://media.example/next",
            )),
            1_000L,
        ) { 1f }
        val synced = manager.reconcile(
            mapOf(key() to impl(
                current = "https://media.example/next",
                state = MediaPlaybackState.PAUSED,
            )),
            2_000L,
        ) { 0.25f }
        val resumed = manager.reconcile(
            mapOf(key() to impl(
                current = "https://media.example/next",
                state = MediaPlaybackState.PLAYING,
            )),
            3_000L,
        ) { 0.25f }
        val gone = manager.reconcile(
            emptyMap(), 4_000L,
        ) { 1f }
        moved.commands.size == 2 &&
            (moved.commands[0]
                as MediaDecoderCommand.Stop).reason ==
            MediaDecoderStopReason.REPLACED &&
            moved.commands[1] is
                MediaDecoderCommand.Start &&
            synced.commands == listOf(
                MediaDecoderCommand.Pause(key()),
                MediaDecoderCommand.SetVolume(key(), 0.25f),
            ) &&
            resumed.commands == listOf(
                MediaDecoderCommand.Resume(key()),
            ) &&
            gone.commands == listOf(
                MediaDecoderCommand.Stop(
                    key(),
                    MediaDecoderStopReason.UNLOADED,
                ),
            ) &&
            manager.liveCount == 0
    }
    check("decoder cap keeps focused playing first") {
        val manager = MediaDecoderManager()
        val impls = (0 until 6).associate { i ->
            key(i, UUID(0, 4200L + i)) to impl(
                face = i, id = UUID(0, 4200L + i),
                state = if (i == 5) {
                    MediaPlaybackState.PLAYING
                } else {
                    MediaPlaybackState.LOADING
                },
                focused = i == 4,
            )
        }
        val result = manager.reconcile(impls, 0L) { 1f }
        val started = result.commands
            .filterIsInstance<MediaDecoderCommand.Start>()
            .map { it.key.faceIndex }
        result.commands.size ==
            MediaDecoderManager.MAX_CONCURRENT &&
            result.pendingOverCap == 2 &&
            // Focused (4) and playing (5) win
            // slots over plain loading faces.
            4 in started && 5 in started &&
            manager.liveCount ==
            MediaDecoderManager.MAX_CONCURRENT
    }
    check("decoder control translation live only") {
        val manager = MediaDecoderManager()
        val noLive = manager.applyControl(
            MediaControlCommand(
                key(), MediaControlAction.SEEK, 5f,
            ),
        )
        manager.reconcile(mapOf(key() to impl()), 0L) { 1f }
        val pause = manager.applyControl(
            MediaControlCommand(
                key(), MediaControlAction.PAUSE,
            ),
        )
        val pauseAgain = manager.applyControl(
            MediaControlCommand(
                key(), MediaControlAction.PAUSE,
            ),
        )
        val seek = manager.applyControl(
            MediaControlCommand(
                key(), MediaControlAction.SEEK, 5f,
            ),
        )
        val volume = manager.applyControl(
            MediaControlCommand(
                key(), MediaControlAction.VOLUME, 0.5f,
            ),
        )
        val play = manager.applyControl(
            MediaControlCommand(
                key(), MediaControlAction.PLAY,
            ),
        )
        val stop = manager.applyControl(
            MediaControlCommand(
                key(), MediaControlAction.STOP,
            ),
        )
        noLive.isEmpty() &&
            pause == listOf(MediaDecoderCommand.Pause(key())) &&
            pauseAgain.isEmpty() &&
            seek == listOf(
                MediaDecoderCommand.Seek(key(), 5f),
            ) &&
            volume == listOf(
                MediaDecoderCommand.SetVolume(key(), 0.5f),
            ) &&
            // PLAY resumes through reconcile.
            play.isEmpty() &&
            stop == listOf(
                MediaDecoderCommand.Stop(
                    key(),
                    MediaDecoderStopReason.USER_STOP,
                ),
            ) &&
            manager.liveCount == 0
    }
    check("decoder failure retry stale and frame clears") {
        val manager = MediaDecoderManager()
        val impls = mapOf(key() to impl())
        manager.reconcile(impls, 0L) { 1f }
        val stale = manager.markFailed(
            key(), "https://media.example/other", 0L,
        )
        val first = manager.markFailed(key(), url, 0L)
        val inside = manager.reconcile(impls, 1_000L) { 1f }
        val after = manager.reconcile(
            impls, MediaDecoderManager.RETRY_MS,
        ) { 1f }
        val framed = manager.markFrame(
            key(), url, MediaDecoderManager.RETRY_MS,
        )
        val again = manager.markFailed(
            key(), url, MediaDecoderManager.RETRY_MS,
        )
        stale == null &&
            first?.count == 1 && first.exhausted == false &&
            inside.commands.isEmpty() &&
            inside.pendingRetry == 1 &&
            after.commands.single() is
                MediaDecoderCommand.Start &&
            framed &&
            // The frame cleared the budget.
            again?.count == 1
    }
    check("decoder failure budget exhausts") {
        val manager = MediaDecoderManager()
        val impls = mapOf(key() to impl())
        var now = 0L
        var last: Boolean? = null
        repeat(MediaDecoderManager.MAX_FAILURES) {
            manager.reconcile(impls, now) { 1f }
            last = manager.markFailed(key(), url, now)
                ?.exhausted
            now += MediaDecoderManager.RETRY_MS
        }
        val settled = manager.reconcile(impls, now) { 1f }
        last == true &&
            settled.commands.isEmpty() &&
            settled.exhausted == listOf(key()) &&
            manager.liveCount == 0
    }
    check("session snapshot orders start never playing") {
        val session = sessionWith()
        var now = 10_000L
        session.mediaDecoderClockMs = { now }
        val delivered = ArrayList<MediaDecoderCommand>()
        session.mediaDecoderCommands = { delivered += it }
        // Plugin still UNKNOWN: nothing ordered.
        session.snapshot()
        val beforePlugin = delivered.isEmpty()
        val applied = session.applyMediaPlugin(
            key(), url, MediaPlugin.WEB,
        )
        session.snapshot()
        val standing = session.mediaImpls.getValue(key())
        beforePlugin && applied &&
            delivered.single() is
                MediaDecoderCommand.Start &&
            session.mediaDecodersLive == 1 &&
            session.mediaDecoderStarts == 1 &&
            standing.hasSource &&
            // Ordered is not playing.
            standing.state ==
            MediaPlaybackState.LOADING
    }
    check("session pause play frame through decoder") {
        val session = sessionWith()
        session.mediaDecoderClockMs = { 10_000L }
        val delivered = ArrayList<MediaDecoderCommand>()
        session.mediaDecoderCommands = { delivered += it }
        session.applyMediaPlugin(key(), url, MediaPlugin.WEB)
        session.snapshot()
        session.controlMedia(
            objectId, 0, MediaControlAction.PAUSE,
        )
        session.snapshot()
        val paused = session.mediaImpls.getValue(key())
        session.controlMedia(
            objectId, 0, MediaControlAction.PLAY,
        )
        session.snapshot()
        val resumed = session.mediaImpls.getValue(key())
        val frame = packArgbMediaFrame(
            intArrayOf(
                0xFF112233.toInt(), 0x80445566.toInt(),
            ),
            2, 1,
            resumed.textureWidth, resumed.textureHeight,
        )!!
        val accepted = session.submitMediaFrame(
            objectId, 0, frame,
        )
        val playing = session.mediaImpls.getValue(key())
        paused.state == MediaPlaybackState.PAUSED &&
            // PLAY before a frame resumes
            // LOADING, never fakes PLAYING.
            resumed.state == MediaPlaybackState.LOADING &&
            delivered.any {
                it is MediaDecoderCommand.Pause
            } &&
            delivered.any {
                it is MediaDecoderCommand.Resume
            } &&
            accepted &&
            playing.state == MediaPlaybackState.PLAYING
    }
    check("session failure retires and play restarts") {
        val session = sessionWith()
        var now = 0L
        session.mediaDecoderClockMs = { now }
        val delivered = ArrayList<MediaDecoderCommand>()
        session.mediaDecoderCommands = { delivered += it }
        session.applyMediaPlugin(key(), url, MediaPlugin.WEB)
        repeat(MediaDecoderManager.MAX_FAILURES) {
            session.snapshot()
            session.reportMediaDecoderFailure(
                objectId, 0, url,
            )
            now += MediaDecoderManager.RETRY_MS
        }
        val retired = session.mediaImpls.getValue(key())
        session.snapshot()
        val startsBeforePlay = session.mediaDecoderStarts
        session.controlMedia(
            objectId, 0, MediaControlAction.PLAY,
        )
        session.snapshot()
        val restarted = session.mediaImpls.getValue(key())
        retired.failed &&
            retired.state == MediaPlaybackState.IDLE &&
            !retired.hasSource &&
            session.mediaDecoderFailures ==
            MediaDecoderManager.MAX_FAILURES &&
            session.mediaDecoderExhausted == 1 &&
            session.mediaDecodersLive == 1 &&
            session.mediaDecoderStarts ==
            startsBeforePlay + 1 &&
            !restarted.failed &&
            restarted.state ==
            MediaPlaybackState.LOADING
    }
    check("session clear and disconnect stop decoders") {
        val session = sessionWith()
        session.mediaDecoderClockMs = { 0L }
        val delivered = ArrayList<MediaDecoderCommand>()
        session.mediaDecoderCommands = { delivered += it }
        session.applyMediaPlugin(key(), url, MediaPlugin.WEB)
        session.snapshot()
        session.clearWorld()
        val queuedOnly = delivered.none {
            it is MediaDecoderCommand.Stop
        }
        session.snapshot()
        val clearedStop = delivered.filterIsInstance<
            MediaDecoderCommand.Stop
        >().single()
        // Rebuild a live decoder, then
        // disconnect delivers its stop directly.
        val session2 = sessionWith()
        session2.mediaDecoderClockMs = { 0L }
        val delivered2 = ArrayList<MediaDecoderCommand>()
        session2.mediaDecoderCommands = { delivered2 += it }
        session2.applyMediaPlugin(key(), url, MediaPlugin.WEB)
        session2.snapshot()
        session2.disconnect()
        queuedOnly &&
            clearedStop.reason ==
            MediaDecoderStopReason.SESSION_END &&
            session.mediaDecodersLive == 0 &&
            delivered2.any {
                it is MediaDecoderCommand.Stop &&
                    it.reason ==
                    MediaDecoderStopReason.SESSION_END
            } &&
            session2.mediaDecoderCommands == null &&
            session2.mediaHeadProbe == null
    }
    check("argb frame packs exact rgba") {
        val frame = packArgbMediaFrame(
            intArrayOf(
                0xFF112233.toInt(), 0x80445566.toInt(),
                0x00000000, 0xFFFFFFFF.toInt(),
            ),
            2, 2, 64, 64,
        )
        frame != null && frame.isValid &&
            frame.dirtyWidth == 2 &&
            frame.dirtyHeight == 2 &&
            frame.rgba.contentEquals(
                byteArrayOf(
                    0x11, 0x22, 0x33, 0xFF.toByte(),
                    0x44, 0x55, 0x66, 0x80.toByte(),
                    0, 0, 0, 0,
                    0xFF.toByte(), 0xFF.toByte(),
                    0xFF.toByte(), 0xFF.toByte(),
                ),
            )
    }
    check("argb frame refuses bad shapes") {
        packArgbMediaFrame(
            intArrayOf(0), 2, 2, 64, 64,
        ) == null &&
            packArgbMediaFrame(
                IntArray(4), 0, 2, 64, 64,
            ) == null &&
            packArgbMediaFrame(
                IntArray(128 * 2), 128, 2, 64, 64,
            ) == null
    }
    check("yuv frame packs colour with strides") {
        // 2x2, luma row padded to stride 4,
        // chroma interleaved pixelStride 2.
        // BT.601 limited red: Y=81 U=90 V=240.
        val y = MediaYuvPlane(
            byteArrayOf(81, 81, 0, 0, 81, 81, 0, 0),
            rowStride = 4, pixelStride = 1,
        )
        val u = MediaYuvPlane(
            byteArrayOf(90, 0), rowStride = 2,
            pixelStride = 2,
        )
        val v = MediaYuvPlane(
            byteArrayOf(240.toByte(), 0), rowStride = 2,
            pixelStride = 2,
        )
        val frame = packYuv420MediaFrame(
            y, u, v, 2, 2, 64, 64,
        )
        val black = packYuv420MediaFrame(
            MediaYuvPlane(byteArrayOf(16), 1, 1),
            MediaYuvPlane(byteArrayOf(128.toByte()), 1, 1),
            MediaYuvPlane(byteArrayOf(128.toByte()), 1, 1),
            1, 1, 64, 64,
        )
        val white = packYuv420MediaFrame(
            MediaYuvPlane(
                byteArrayOf(235.toByte()), 1, 1,
            ),
            MediaYuvPlane(byteArrayOf(128.toByte()), 1, 1),
            MediaYuvPlane(byteArrayOf(128.toByte()), 1, 1),
            1, 1, 64, 64,
        )
        frame != null && frame.isValid &&
            frame.rgba.contentEquals(
                byteArrayOf(
                    254.toByte(), 0, 0, 0xFF.toByte(),
                    254.toByte(), 0, 0, 0xFF.toByte(),
                    254.toByte(), 0, 0, 0xFF.toByte(),
                    254.toByte(), 0, 0, 0xFF.toByte(),
                ),
            ) &&
            black!!.rgba.contentEquals(
                byteArrayOf(0, 0, 0, 0xFF.toByte()),
            ) &&
            white!!.rgba.contentEquals(
                byteArrayOf(
                    0xFF.toByte(), 0xFF.toByte(),
                    0xFF.toByte(), 0xFF.toByte(),
                ),
            )
    }
    check("yuv frame refuses bad shapes") {
        val plane = MediaYuvPlane(
            byteArrayOf(16, 16, 16, 16), 2, 1,
        )
        packYuv420MediaFrame(
            plane, plane, plane, 4, 4, 64, 64,
        ) == null &&
            packYuv420MediaFrame(
                plane, plane, plane, 2, 2, 1, 64,
            ) == null &&
            packYuv420MediaFrame(
                MediaYuvPlane(byteArrayOf(16), 0, 1),
                plane, plane, 1, 1, 64, 64,
            ) == null
    }
    check("decoder seam stands in session source") {
        val session = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/" +
                "quest/session/ViewerSession.kt",
        ).readText()
        session.contains("mediaDecoderCommands") &&
            session.contains("reportMediaDecoderFailure") &&
            File(
                seed,
                "app/src/main/kotlin/app/linkpoint/" +
                    "quest/session/MediaDecoder.kt",
            ).exists() &&
            File(
                seed,
                "app/src/main/kotlin/app/linkpoint/" +
                    "quest/session/MediaFramePack.kt",
            ).exists()
    }
}
