package app.linkpoint.quest.tools

import app.linkpoint.core.scene.MediaEntry
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaImplState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlaybackState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlugin
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.render.MediaFaceKey
import app.linkpoint.quest.render.planMediaImpls
import app.linkpoint.quest.session.MediaHeadProbeRequest
import app.linkpoint.quest.session.MediaHeadProbeTracker
import app.linkpoint.quest.session.MediaHeadProber
import app.linkpoint.quest.session.ViewerSession
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 459 (M6 step 405) lives
 * in its own file, like sections 332-458.
 * UNVERIFIED-ON-DEVICE.
 *
 * The media HEAD probe: which LOADING impls owe
 * a probe, the Content-Type → plugin mapping
 * (the vendored resolver, never a URL guess),
 * unplayable-type memory, failure retry, and
 * the session apply (stale answers dropped,
 * plugin survives the plan step). The network
 * is faked through the MediaHeadProber seam —
 * no check here claims a real HEAD ran.
 * Docs: docs/M6-MEDIA-HEAD-PROBE.md.
 */
internal fun mediaHeadProbeChecks(seed: File) {
    val objectId = UUID(0, 4050)
    val mediaId = UUID(0, 4051)
    val diffuseId = UUID(0, 4052)
    fun entry(url: String) = MediaEntry(
        homeUrl = url, currentUrl = url, autoPlay = true,
        autoLoop = true, widthPx = 640, heightPx = 360,
    )
    fun impl(
        url: String = "https://media.example/watch?v=secret",
        state: MediaPlaybackState = MediaPlaybackState.LOADING,
        plugin: MediaPlugin = MediaPlugin.UNKNOWN,
        face: Int = 0,
    ): MediaImplState = ObjectMediaPlayback.newImpl(
        objectId, face, mediaId, entry(url),
    ).copy(currentUrl = url, state = state, plugin = plugin)
    fun key(face: Int = 0) = MediaFaceKey(objectId, face)

    // --- 459. M6, media HEAD probe, step 405
    // (docs/M6-MEDIA-HEAD-PROBE.md).
    check("probe due only for loading unknown http impls") {
        val tracker = MediaHeadProbeTracker()
        val due = tracker.due(
            mapOf(
                key(0) to impl(face = 0),
                key(1) to impl(face = 1, state = MediaPlaybackState.IDLE),
                key(2) to impl(face = 2, plugin = MediaPlugin.WEB),
                key(3) to impl(face = 3, url = "data:text/html,hi"),
                key(4) to impl(face = 4, url = "libvlc://stream.example/x"),
                key(5) to impl(
                    face = 5, state = MediaPlaybackState.PLAYING,
                ),
            ),
            nowMs = 0,
        )
        due.size == 1 && due[0].key == key(0) &&
            due[0].url.startsWith("https://")
    }
    check("in-flight probe never re-fires, limit caps the burst") {
        val tracker = MediaHeadProbeTracker()
        val impls = (0 until 12).associate {
            key(it) to impl(face = it)
        }
        val first = tracker.due(impls, 0)
        tracker.markStarted(first[0])
        val whileFlying = tracker.due(
            mapOf(first[0].key to impls.getValue(first[0].key)), 0,
        )
        first.size == MediaHeadProbeTracker.MAX_PROBES_PER_SNAPSHOT &&
            whileFlying.isEmpty() && tracker.inFlightCount == 1
    }
    check("content type maps through the vendored resolver") {
        ObjectMediaPlayback.resolvePlugin(
            "https://m.example/a", "text/html; charset=utf-8",
        ) == MediaPlugin.WEB &&
            ObjectMediaPlayback.resolvePlugin(
                "https://m.example/a", "video/mp4",
            ) == MediaPlugin.VIDEO &&
            ObjectMediaPlayback.resolvePlugin(
                "https://m.example/a", "audio/mpeg",
            ) == MediaPlugin.VIDEO &&
            ObjectMediaPlayback.resolvePlugin(
                "https://m.example/a", "image/png",
            ) == MediaPlugin.UNKNOWN &&
            ObjectMediaPlayback.resolvePlugin(
                "https://m.example/a", "application/octet-stream",
            ) == MediaPlugin.UNKNOWN
    }
    check("unplayable type remembered per url, url change re-arms") {
        val tracker = MediaHeadProbeTracker()
        val standing = impl()
        val request = tracker.due(mapOf(key() to standing), 0).single()
        tracker.markStarted(request)
        tracker.markLanded(request, MediaPlugin.UNKNOWN)
        val sameUrl = tracker.due(mapOf(key() to standing), 0)
        val newUrl = tracker.due(
            mapOf(key() to impl(url = "https://media.example/other")), 0,
        )
        sameUrl.isEmpty() && newUrl.size == 1 &&
            tracker.unplayableCount == 1
    }
    check("failed probe retries after the delay") {
        val tracker = MediaHeadProbeTracker()
        val standing = impl()
        val request = tracker.due(mapOf(key() to standing), 0).single()
        tracker.markStarted(request)
        tracker.markFailed(request, nowMs = 0)
        tracker.due(
            mapOf(key() to standing),
            MediaHeadProbeTracker.RETRY_MS - 1,
        ).isEmpty() &&
            tracker.due(
                mapOf(key() to standing),
                MediaHeadProbeTracker.RETRY_MS,
            ).size == 1
    }
    check("prober seam answers content type or null") {
        val prober = MediaHeadProber { url ->
            if (url.contains("video")) "video/mp4" else null
        }
        runBlocking {
            prober.headContentType("https://m.example/video") ==
                "video/mp4" &&
                prober.headContentType("https://m.example/gone") == null
        }
    }
    check("session applies plugin, stale and unknown dropped") {
        val session = ViewerSession("Test Resident", objectId.toString())
        val obj = SimObject(
            localId = 7L, fullId = objectId,
            position = Vec3(10f, 20f, 30f), rotation = Quat.IDENTITY,
            textures = TextureEntry(
                FaceAppearance(
                    diffuseId, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f,
                ),
                emptyMap(),
            ),
            mediaTextureIds = listOf(mediaId),
            mediaEntries = listOf(entry("https://media.example/watch")),
            mediaVersion = "x-mv:100/${UUID(0, 4053)}",
        )
        session.store.putForTest(obj)
        session.snapshot()
        val before = session.mediaImpls.getValue(key())
        val stale = session.applyMediaPlugin(
            key(), "https://media.example/elsewhere", MediaPlugin.WEB,
        )
        val unknown = session.applyMediaPlugin(
            key(), before.currentUrl, MediaPlugin.UNKNOWN,
        )
        val applied = session.applyMediaPlugin(
            key(), before.currentUrl, MediaPlugin.VIDEO,
        )
        val after = session.mediaImpls.getValue(key())
        before.state == MediaPlaybackState.LOADING &&
            before.plugin == MediaPlugin.UNKNOWN &&
            !stale && !unknown && applied &&
            after.plugin == MediaPlugin.VIDEO &&
            after.needsNewTexture &&
            after.state == MediaPlaybackState.LOADING
    }
    check("probed plugin survives the plan step") {
        val obj = SimObject(
            localId = 7L, fullId = objectId,
            position = Vec3(10f, 20f, 30f), rotation = Quat.IDENTITY,
            textures = TextureEntry(
                FaceAppearance(
                    diffuseId, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f,
                ),
                emptyMap(),
            ),
            mediaTextureIds = listOf(mediaId),
            mediaEntries = listOf(entry("https://media.example/watch")),
        )
        val probed = impl(
            url = "https://media.example/watch",
            plugin = MediaPlugin.VIDEO,
        )
        val plan = planMediaImpls(
            listOf(obj), mapOf(key() to probed), true, true,
        )
        plan.impls.getValue(key()).plugin == MediaPlugin.VIDEO &&
            plan.playingFaces.isEmpty()
    }
    check("snapshot asks the probe hook with the registry") {
        val session = ViewerSession("Test Resident", objectId.toString())
        var asked: Map<MediaFaceKey, MediaImplState>? = null
        session.mediaHeadProbe = { asked = it }
        session.store.putForTest(
            SimObject(
                localId = 7L, fullId = objectId,
                position = Vec3(10f, 20f, 30f), rotation = Quat.IDENTITY,
                textures = TextureEntry(
                    FaceAppearance(
                        diffuseId, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f,
                    ),
                    emptyMap(),
                ),
                mediaTextureIds = listOf(mediaId),
                mediaEntries = listOf(
                    entry("https://media.example/watch"),
                ),
            ),
        )
        session.snapshot()
        val tracker = MediaHeadProbeTracker()
        asked != null &&
            tracker.due(asked!!, 0).size == 1 &&
            File(
                seed,
                "app/src/main/kotlin/app/linkpoint/quest/session/" +
                    "RegionConnect.kt",
            ).readText().contains("session.mediaHeadProbe")
    }
    check("clear forgets in-flight retry and unplayable") {
        val tracker = MediaHeadProbeTracker()
        val standing = impl()
        val request: MediaHeadProbeRequest =
            tracker.due(mapOf(key() to standing), 0).single()
        tracker.markStarted(request)
        tracker.markLanded(request, MediaPlugin.UNKNOWN)
        tracker.clear()
        tracker.unplayableCount == 0 &&
            tracker.inFlightCount == 0 &&
            tracker.due(mapOf(key() to standing), 0).size == 1
    }
}
