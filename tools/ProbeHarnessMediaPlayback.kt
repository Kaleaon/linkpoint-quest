package app.linkpoint.quest.tools

import app.linkpoint.core.llsd.Llsd
import app.linkpoint.core.net.Caps
import app.linkpoint.core.net.Http
import app.linkpoint.core.net.HttpResponse
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.MediaEntry
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaFrame
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlaybackState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlugin
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.render.MediaFaceKey
import app.linkpoint.quest.render.mediaFaceSignature
import app.linkpoint.quest.render.planMediaImpls
import app.linkpoint.quest.render.resolvedFaceAppearance
import app.linkpoint.quest.session.ObjectMediaFetch
import app.linkpoint.quest.session.ObjectMediaFetchRequest
import app.linkpoint.quest.session.ObjectMediaFetchResult
import app.linkpoint.quest.session.ObjectMediaFetchTracker
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.redactedMediaUrl
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 458 (M6 step 404) lives
 * in its own file, like sections 332-457.
 * UNVERIFIED-ON-DEVICE.
 *
 * Object-media playback resolution: the
 * ObjectMedia capability fetch (due-version
 * tracker, payload, stale-reply drop), the
 * impl-registry plan (auto-play three-way AND,
 * oversize rejection, plugin resolution), the
 * playing-only face switch, and the session
 * frame seam. No decoder exists yet, so no
 * check here claims a frame decoded — the
 * submitted frame is synthetic, standing in
 * for the decoder chunk.
 * Docs: docs/M6-MEDIA-PLAYBACK.md.
 */
internal fun mediaPlaybackChecks(seed: File) {
    val objectId = UUID(0, 404)
    val updateId = UUID(0, 405)
    val mediaId = UUID(0, 406)
    val diffuseId = UUID(0, 407)
    fun versionString(v: Long) = "x-mv:$v/$updateId"
    fun prim(
        localId: Long = 7L,
        fullId: UUID? = objectId,
        mediaVersion: String? = null,
        entries: List<MediaEntry?> = emptyList(),
        mediaIds: List<UUID> = emptyList(),
    ) = SimObject(
        localId = localId,
        fullId = fullId,
        position = Vec3(10f, 20f, 30f),
        rotation = Quat.IDENTITY,
        textures = TextureEntry(
            FaceAppearance(
                diffuseId, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f,
            ),
            emptyMap(),
        ),
        mediaTextureIds = mediaIds,
        mediaEntries = entries,
        mediaVersion = mediaVersion,
    )
    fun entry(
        url: String = "https://media.example/watch?v=secret",
        autoPlay: Boolean = true,
        widthPx: Int = 640,
        heightPx: Int = 360,
    ) = MediaEntry(
        homeUrl = url, currentUrl = url, autoPlay = autoPlay,
        autoLoop = true, widthPx = widthPx, heightPx = heightPx,
    )

    // --- 458. M6, media playback, step 404
    // (docs/M6-MEDIA-PLAYBACK.md).
    check("fetch due only for a parseable announced version") {
        val tracker = ObjectMediaFetchTracker()
        val due = tracker.due(
            listOf(
                prim(mediaVersion = versionString(100)),
                prim(localId = 8, fullId = UUID(0, 408),
                    mediaVersion = "https://not-a-version.example/"),
                prim(localId = 9, fullId = null,
                    mediaVersion = versionString(100)),
                prim(localId = 10, fullId = UUID(0, 409)),
            ),
            nowMs = 0,
        )
        due.size == 1 && due[0].objectId == objectId &&
            due[0].version.version == 100L
    }
    check("in-flight and landed versions never re-fetch") {
        val tracker = ObjectMediaFetchTracker()
        val obj = prim(mediaVersion = versionString(100))
        val request = tracker.due(listOf(obj), 0).single()
        tracker.markStarted(request)
        val whileFlying = tracker.due(listOf(obj), 0)
        tracker.markLanded(
            ObjectMediaFetchResult(
                objectId, listOf(entry()), versionString(100),
                request.version,
            ),
        )
        val afterLanding = tracker.due(listOf(obj), 0)
        val newer = tracker.due(
            listOf(prim(mediaVersion = versionString(101))), 0,
        )
        whileFlying.isEmpty() && afterLanding.isEmpty() &&
            newer.size == 1 && tracker.fetchedCount == 1
    }
    check("failed fetch retries after the delay, limit caps the burst") {
        val tracker = ObjectMediaFetchTracker()
        val objects = (0 until 12).map {
            prim(
                localId = 100L + it, fullId = UUID(0, 500L + it),
                mediaVersion = versionString(100),
            )
        }
        val first = tracker.due(objects, 0)
        tracker.markStarted(first[0])
        tracker.markFailed(first[0], nowMs = 0)
        val retryEarly = tracker.due(
            listOf(objects[0]), ObjectMediaFetchTracker.RETRY_MS - 1,
        )
        val retryDue = tracker.due(
            listOf(objects[0]), ObjectMediaFetchTracker.RETRY_MS,
        )
        first.size == ObjectMediaFetchTracker.MAX_FETCHES_PER_SNAPSHOT &&
            retryEarly.isEmpty() && retryDue.size == 1
    }
    check("fetch posts the trunk payload and parses per-face entries") {
        var postedBody = ""
        var postedUrl = ""
        val reply = Llsd.toXml(
            mapOf(
                "object_media_data" to listOf(
                    mapOf(
                        "home_url" to "https://media.example/a",
                        "current_url" to "https://media.example/a",
                        "auto_play" to true,
                        "auto_loop" to true,
                        "width_pixels" to 640,
                        "height_pixels" to 360,
                    ),
                    null,
                ),
                "media_version" to versionString(100),
            ),
        )
        val http = object : Http {
            override suspend fun get(
                url: String, headers: Map<String, String>, timeoutMs: Int,
            ) = HttpResponse(405, ByteArray(0))

            override suspend fun post(
                url: String, body: ByteArray, contentType: String,
                headers: Map<String, String>, timeoutMs: Int,
            ): HttpResponse {
                postedUrl = url
                postedBody = body.toString(Charsets.UTF_8)
                return HttpResponse(200, reply.toByteArray(Charsets.UTF_8))
            }
        }
        val tracker = ObjectMediaFetchTracker()
        val request = tracker.due(
            listOf(prim(mediaVersion = versionString(100))), 0,
        ).single()
        val result = runBlocking {
            ObjectMediaFetch.fetch(http, "https://cap.example/media", request)
        }
        postedUrl == "https://cap.example/media" &&
            postedBody.contains("object_id") &&
            postedBody.contains("media_version") &&
            result != null && result.entries.size == 2 &&
            result.entries[0]?.autoPlay == true &&
            result.entries[0]?.widthPx == 640 &&
            result.entries[1] == null &&
            result.version.version == 100L
    }
    check("stale reply and non-2xx are dropped, never applied") {
        fun httpWith(status: Int, version: Long) = object : Http {
            override suspend fun get(
                url: String, headers: Map<String, String>, timeoutMs: Int,
            ) = HttpResponse(405, ByteArray(0))

            override suspend fun post(
                url: String, body: ByteArray, contentType: String,
                headers: Map<String, String>, timeoutMs: Int,
            ): HttpResponse {
                val reply = Llsd.toXml(
                    mapOf(
                        "object_media_data" to listOf(
                            mapOf("home_url" to "https://media.example/a"),
                        ),
                        "media_version" to versionString(version),
                    ),
                )
                return HttpResponse(status, reply.toByteArray(Charsets.UTF_8))
            }
        }
        val tracker = ObjectMediaFetchTracker()
        val request = tracker.due(
            listOf(prim(mediaVersion = versionString(100))), 0,
        ).single()
        val stale = runBlocking {
            ObjectMediaFetch.fetch(httpWith(200, 99), "https://cap.example/m", request)
        }
        val failed = runBlocking {
            ObjectMediaFetch.fetch(httpWith(500, 100), "https://cap.example/m", request)
        }
        stale == null && failed == null
    }
    check("auto-play is the three-way AND, http plugin stays unknown") {
        val obj = prim(entries = listOf(entry()), mediaIds = listOf(mediaId))
        val playing = planMediaImpls(listOf(obj), emptyMap(), true, true)
        val parcelOff = planMediaImpls(listOf(obj), emptyMap(), false, true)
        val tentativeOff = planMediaImpls(listOf(obj), emptyMap(), true, false)
        val entryOff = planMediaImpls(
            listOf(prim(
                entries = listOf(entry(autoPlay = false)),
                mediaIds = listOf(mediaId),
            )),
            emptyMap(), true, true,
        )
        val impl = playing.impls.getValue(MediaFaceKey(objectId, 0))
        impl.state == MediaPlaybackState.LOADING &&
            impl.currentUrl == entry().currentUrl &&
            impl.plugin == MediaPlugin.UNKNOWN &&
            impl.textureWidth == 1024 && impl.textureHeight == 512 &&
            playing.playingFaces.isEmpty() &&
            parcelOff.impls.values.single().state ==
                MediaPlaybackState.IDLE &&
            tentativeOff.impls.values.single().state ==
                MediaPlaybackState.IDLE &&
            entryOff.impls.values.single().state ==
                MediaPlaybackState.IDLE
    }
    check("oversize entry rejected, no-url entry unloads, data is web") {
        val good = prim(entries = listOf(entry()), mediaIds = listOf(mediaId))
        val standing = planMediaImpls(listOf(good), emptyMap(), true, true)
        val oversize = prim(
            entries = listOf(entry(widthPx = 4096)),
            mediaIds = listOf(mediaId),
        )
        val kept = planMediaImpls(
            listOf(oversize), standing.impls, true, true,
        )
        val refused = planMediaImpls(
            listOf(oversize), emptyMap(), true, true,
        )
        val unloaded = planMediaImpls(
            listOf(prim(
                entries = listOf(MediaEntry()),
                mediaIds = listOf(mediaId),
            )),
            standing.impls, true, true,
        )
        val web = planMediaImpls(
            listOf(prim(
                entries = listOf(entry(url = "data:text/html,hi")),
                mediaIds = listOf(mediaId),
            )),
            emptyMap(), true, true,
        )
        kept.impls.values.single().widthPx == 640 &&
            refused.impls.isEmpty() && refused.refusedEntries == 1 &&
            unloaded.impls.isEmpty() &&
            web.impls.values.single().plugin == MediaPlugin.WEB
    }
    check("face switches to media only while playing, legacy included") {
        val obj = prim(entries = listOf(entry()), mediaIds = listOf(mediaId))
        val idle = resolvedFaceAppearance(obj, 0, null, mediaPlaying = false)
        val playing = resolvedFaceAppearance(obj, 0, null, mediaPlaying = true)
        idle.appearance?.textureId == diffuseId &&
            idle.textureAlphaBlends &&
            playing.appearance?.textureId == mediaId &&
            !playing.textureAlphaBlends
    }
    check("signature folds playing faces only") {
        val obj = prim(entries = listOf(entry()), mediaIds = listOf(mediaId))
        mediaFaceSignature(obj, emptySet()) == 0 &&
            mediaFaceSignature(obj, setOf(7L to 0)) != 0 &&
            mediaFaceSignature(obj, setOf(8L to 0)) == 0
    }
    check("session plans impls, first frame plays, queue drains") {
        val session = ViewerSession("Test Resident", objectId.toString())
        var hookObjects = 0
        session.objectMediaFetch = { hookObjects = it.size }
        session.store.putForTest(prim(mediaVersion = versionString(100)))
        session.snapshot()
        session.applyObjectMedia(
            objectId, listOf(entry()), versionString(100),
        )
        val before = session.snapshot()!!
        val frame = MediaFrame(1024, 512, 0, 0, 2, 2, ByteArray(16))
        val invalid = MediaFrame(1024, 512, 0, 0, 2, 2, ByteArray(3))
        val accepted = session.submitMediaFrame(objectId, 0, frame)
        val refusedInvalid = session.submitMediaFrame(objectId, 0, invalid)
        val after = session.snapshot()!!
        val drained = session.snapshot()!!
        hookObjects == 1 &&
            before.mediaPlayingFaces.isEmpty() &&
            session.lastMediaPlan?.loadingCount == 0 &&
            accepted && !refusedInvalid &&
            after.mediaPlayingFaces == setOf(7L to 0) &&
            after.mediaFrames.size == 1 &&
            after.mediaFrames[0].clearFirst &&
            after.mediaFrames[0].mediaTextureId != diffuseId &&
            drained.mediaFrames.isEmpty()
    }
    check("clearWorld drops impls and queued frames") {
        val session = ViewerSession("Test Resident", objectId.toString())
        session.store.putForTest(prim(mediaVersion = versionString(100)))
        session.applyObjectMedia(
            objectId, listOf(entry()), versionString(100),
        )
        session.snapshot()
        val hadImpl = session.mediaImpls.isNotEmpty()
        session.clearWorld()
        hadImpl && session.mediaImpls.isEmpty() &&
            session.lastMediaPlan == null &&
            !session.submitMediaFrame(
                objectId, 0,
                MediaFrame(64, 64, 0, 0, 1, 1, ByteArray(4)),
            )
    }
    check("media url redaction keeps scheme and host only") {
        redactedMediaUrl("https://user:pass@media.example:8443/watch?v=secret#t") ==
            "https://media.example:8443/(media)" &&
            redactedMediaUrl("data:text/html,secret") == "data:(media)" &&
            redactedMediaUrl("") == "(media)" &&
            Caps.WANTED.contains("ObjectMedia") &&
            File(
                seed,
                "app/src/main/kotlin/app/linkpoint/quest/session/" +
                    "RegionConnect.kt",
            ).readText().contains("session.objectMediaFetch")
    }
}
