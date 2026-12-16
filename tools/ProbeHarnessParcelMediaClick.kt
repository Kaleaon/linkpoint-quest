package app.linkpoint.quest.tools

import app.linkpoint.core.model.MediaPlayback
import app.linkpoint.core.model.MediaState
import app.linkpoint.core.model.ParcelMedia
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.MediaEntry
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.session.MediaClickDelivery
import app.linkpoint.quest.session.MediaClickOutcome
import app.linkpoint.quest.session.PARCEL_MEDIA_KEY
import app.linkpoint.quest.session.ParcelMediaClickOutcome
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.decideParcelMediaClick
import app.linkpoint.quest.session.mediaClickPoint
import app.linkpoint.quest.xr.UserMediaControl
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 467 (M6 step 413)
 * lives in its own file, like sections
 * 332-466. UNVERIFIED-ON-DEVICE.
 *
 * Parcel-page click delivery: the pure
 * decision (live WEB page behind the struck
 * face only; first click focuses, focused
 * click delivers; loading / paused / video /
 * wrong face answer null, unconsumed), the
 * session forwarding under the synthetic key
 * through step 411's hook, focus surviving
 * snapshots and pause but not stop or a media
 * move, one focused surface across object
 * and parcel media, plus activity pins. No
 * check claims a page received a click —
 * dispatch is step 411's Android half.
 * Docs: docs/M6-PARCEL-MEDIA-CLICK.md.
 */
internal fun parcelMediaClickChecks(seed: File) {
    // --- 467. M6, parcel media click, step
    // 413 (docs/M6-PARCEL-MEDIA-CLICK.md).
    val mediaId = UUID(0, 4130)
    val page = ParcelMedia(
        "https://media.example/page", mediaId,
        false, "text/html", "", 512, 256, false,
    )
    val simPlaying = MediaPlayback(MediaState.PLAYING, 0f, false)
    val simStopped = MediaPlayback(MediaState.STOPPED, 0f, false)
    fun face(texture: UUID) = FaceAppearance(
        texture, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f,
    )
    val screen = SimObject(
        localId = 31L, fullId = UUID(0, 4131),
        position = Vec3(10f, 20f, 30f), rotation = Quat.IDENTITY,
        textures = TextureEntry(
            face(UUID(0, 4132)), mapOf(2 to face(mediaId)),
        ),
    )
    val billboard = SimObject(
        localId = 32L, fullId = UUID(0, 4133),
        position = Vec3(12f, 20f, 30f), rotation = Quat.IDENTITY,
        textures = TextureEntry(face(mediaId), emptyMap()),
    )
    val frame = ObjectMediaPlayback.MediaFrame(
        512, 256, 0, 0, 512, 256, ByteArray(512 * 256 * 4),
    )
    fun liveSession(): ViewerSession {
        val s = ViewerSession("Test Resident", UUID(0, 4134).toString())
        s.store.putForTest(screen)
        s.store.putForTest(billboard)
        s.applyParcelMedia(
            true, page, simPlaying, UserMediaControl.FOLLOW,
            true, 0.6f,
        )
        s.snapshot()
        s.submitMediaFrame(
            PARCEL_MEDIA_KEY.objectId, PARCEL_MEDIA_KEY.faceIndex,
            frame,
        )
        s.snapshot()
        return s
    }
    check("pure decide: first click focuses, focused click delivers") {
        val s = liveSession()
        val impl = s.mediaImpls[PARCEL_MEDIA_KEY]
        val first = decideParcelMediaClick(impl, mediaId)
        val second = decideParcelMediaClick(first?.impl, mediaId)
        impl != null &&
            first?.outcome == ParcelMediaClickOutcome.FOCUS_ONLY &&
            first.impl.focused &&
            second?.outcome == ParcelMediaClickOutcome.DELIVERED
    }
    check("pure decide: wrong face, video, loading, paused, stopped refuse") {
        val s = liveSession()
        val impl = s.mediaImpls[PARCEL_MEDIA_KEY]!!
        decideParcelMediaClick(impl, UUID(0, 4135)) == null &&
            decideParcelMediaClick(impl, null) == null &&
            decideParcelMediaClick(null, mediaId) == null &&
            decideParcelMediaClick(
                impl.copy(
                    plugin = ObjectMediaPlayback.MediaPlugin.VIDEO,
                ),
                mediaId,
            ) == null &&
            decideParcelMediaClick(
                impl.copy(
                    state = ObjectMediaPlayback
                        .MediaPlaybackState.LOADING,
                    needsNewTexture = true,
                ),
                mediaId,
            ) == null &&
            decideParcelMediaClick(
                impl.copy(
                    state = ObjectMediaPlayback
                        .MediaPlaybackState.PAUSED,
                ),
                mediaId,
            ) == null &&
            decideParcelMediaClick(
                impl.copy(
                    state = ObjectMediaPlayback
                        .MediaPlaybackState.STOPPED,
                ),
                mediaId,
            ) == null &&
            decideParcelMediaClick(
                impl.copy(failed = true), mediaId,
            ) == null
    }
    check("session: focus then delivered click forwards under parcel key") {
        val s = liveSession()
        val deliveries = ArrayList<MediaClickDelivery>()
        s.mediaTouchDelivery = { deliveries += it }
        val wrongFace = s.clickParcelMedia(
            screen.fullId!!, 0, 0.5f, 0.5f,
        )
        val first = s.clickParcelMedia(
            screen.fullId!!, 2, 0.25f, 0.75f,
        )
        val second = s.clickParcelMedia(
            screen.fullId!!, 2, 0.25f, 0.75f,
        )
        wrongFace == null &&
            first == ParcelMediaClickOutcome.FOCUS_ONLY &&
            second == ParcelMediaClickOutcome.DELIVERED &&
            deliveries.size == 1 &&
            deliveries.single().key == PARCEL_MEDIA_KEY &&
            deliveries.single().point == mediaClickPoint(
                0.25f, 0.75f, 512, 256,
            ) &&
            s.parcelMediaClicksFocusOnly == 1 &&
            s.parcelMediaClicksDelivered == 1 &&
            s.mediaClicksForwarded == 1
    }
    check("session: default-texture face is the same parcel page") {
        val s = liveSession()
        val deliveries = ArrayList<MediaClickDelivery>()
        s.mediaTouchDelivery = { deliveries += it }
        s.clickParcelMedia(billboard.fullId!!, 4, 0.5f, 0.5f)
        val second = s.clickParcelMedia(
            billboard.fullId!!, 4, 0.5f, 0.5f,
        )
        second == ParcelMediaClickOutcome.DELIVERED &&
            deliveries.singleOrNull()?.key == PARCEL_MEDIA_KEY
    }
    check("session: object click decides nothing on a parcel-only face") {
        val s = liveSession()
        // The activity's fallthrough rests on
        // this: no entry stands on the screen
        // prim, so clickMedia answers null and
        // the parcel decision gets the tap.
        s.clickMedia(screen.fullId!!, 2, 0.5f, 0.5f) == null
    }
    check("session: malformed hit delivers nothing to the page") {
        val s = liveSession()
        val deliveries = ArrayList<MediaClickDelivery>()
        s.mediaTouchDelivery = { deliveries += it }
        s.clickParcelMedia(screen.fullId!!, 2, 0.5f, 0.5f)
        val outcome = s.clickParcelMedia(
            screen.fullId!!, 2, Float.NaN, 0.5f,
        )
        outcome == ParcelMediaClickOutcome.DELIVERED &&
            deliveries.isEmpty() && s.mediaClicksForwarded == 0
    }
    check("focus survives snapshot and pause, paused click unconsumed") {
        val s = liveSession()
        s.clickParcelMedia(screen.fullId!!, 2, 0.5f, 0.5f)
        s.snapshot()
        val survives = s.mediaImpls[PARCEL_MEDIA_KEY]?.focused == true
        s.applyParcelMedia(
            true, page, simPlaying, UserMediaControl.PAUSE,
            true, 0.6f,
        )
        s.snapshot()
        val pausedClick = s.clickParcelMedia(
            screen.fullId!!, 2, 0.5f, 0.5f,
        )
        val pausedFocus =
            s.mediaImpls[PARCEL_MEDIA_KEY]?.focused == true
        s.applyParcelMedia(
            true, page, simPlaying, UserMediaControl.PLAY,
            true, 0.6f,
        )
        s.snapshot()
        val resumed = s.clickParcelMedia(
            screen.fullId!!, 2, 0.5f, 0.5f,
        )
        survives && pausedClick == null && pausedFocus &&
            resumed == ParcelMediaClickOutcome.DELIVERED
    }
    check("stop and media move drop parcel focus") {
        val s = liveSession()
        s.clickParcelMedia(screen.fullId!!, 2, 0.5f, 0.5f)
        s.applyParcelMedia(
            true, page, simStopped, UserMediaControl.FOLLOW,
            true, 0.6f,
        )
        s.snapshot()
        val stoppedFocus =
            s.mediaImpls[PARCEL_MEDIA_KEY]?.focused
        val stoppedClick = s.clickParcelMedia(
            screen.fullId!!, 2, 0.5f, 0.5f,
        )
        val s2 = liveSession()
        s2.clickParcelMedia(screen.fullId!!, 2, 0.5f, 0.5f)
        s2.applyParcelMedia(
            true,
            page.copy(url = "https://media.example/other"),
            simPlaying, UserMediaControl.FOLLOW, true, 0.6f,
        )
        s2.snapshot()
        stoppedFocus == false && stoppedClick == null &&
            s2.mediaImpls[PARCEL_MEDIA_KEY]?.focused == false
    }
    check("one focused surface: parcel focus unfocuses object media") {
        val objectId = UUID(0, 4136)
        val s = ViewerSession("Test Resident", UUID(0, 4134).toString())
        s.store.putForTest(screen)
        s.store.putForTest(
            SimObject(
                localId = 33L, fullId = objectId,
                position = Vec3(14f, 20f, 30f),
                rotation = Quat.IDENTITY,
                textures = TextureEntry(face(UUID(0, 4137)), emptyMap()),
                mediaTextureIds = listOf(UUID(0, 4138)),
                mediaEntries = listOf(
                    MediaEntry(
                        homeUrl = "https://media.example/home",
                        currentUrl = "https://media.example/home",
                        autoPlay = true, autoLoop = true,
                        widthPx = 640, heightPx = 360,
                        permsInteract = ObjectMediaPlayback.PERM_ALL,
                        permsControl = ObjectMediaPlayback.PERM_ALL,
                    ),
                ),
            ),
        )
        s.applyParcelMedia(
            true, page, simPlaying, UserMediaControl.FOLLOW,
            true, 0.6f,
        )
        s.snapshot()
        s.submitMediaFrame(
            PARCEL_MEDIA_KEY.objectId, PARCEL_MEDIA_KEY.faceIndex,
            frame,
        )
        s.snapshot()
        val objectClick = s.clickMedia(objectId, 0, 0.5f, 0.5f)
        val objectFocused = s.mediaImpls.values.any {
            it.focused && it.faceIndex == 0
        }
        val parcelClick = s.clickParcelMedia(
            screen.fullId!!, 2, 0.5f, 0.5f,
        )
        objectClick == MediaClickOutcome.FOCUS_ONLY &&
            objectFocused &&
            parcelClick == ParcelMediaClickOutcome.FOCUS_ONLY &&
            s.mediaImpls.count { it.value.focused } == 1 &&
            s.mediaImpls[PARCEL_MEDIA_KEY]?.focused == true
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt",
    ).readText()
    check("activity parcel click only when object media decided nothing") {
        activity.contains("viewerSession?.clickParcelMedia(") &&
            activity.contains("if (mediaOutcome == null)") &&
            activity.contains("PARCEL CLICK") &&
            activity.contains("PARCEL FOCUS")
    }
    check("parcel click urls unlogged") {
        !File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/session/" +
                "ParcelMediaVideo.kt",
        ).readText().contains("Log.")
    }
}
