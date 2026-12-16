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
import app.linkpoint.quest.render.MediaFaceKey
import app.linkpoint.quest.session.MediaClickDelivery
import app.linkpoint.quest.session.MediaClickOutcome
import app.linkpoint.quest.session.MediaControlAction
import app.linkpoint.quest.session.MediaDragScroll
import app.linkpoint.quest.session.MediaTouchPhase
import app.linkpoint.quest.session.PARCEL_MEDIA_KEY
import app.linkpoint.quest.session.ParcelMediaClickOutcome
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.mediaClickPoint
import app.linkpoint.quest.session.mediaPageLive
import app.linkpoint.quest.xr.ObjectDrag
import app.linkpoint.quest.xr.ObjectDragEvent
import app.linkpoint.quest.xr.ObjectTouchRay
import app.linkpoint.quest.xr.UserMediaControl
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 468 (M6 step 414)
 * lives in its own file, like sections
 * 332-467. UNVERIFIED-ON-DEVICE.
 *
 * Drag-scroll into a focused page: the
 * pure gesture (DOWN held, threshold so a
 * tap stays a click, MOVE past it, UP /
 * CANCEL at the last point, malformed
 * refused, wrap mapping, one touch at a
 * time), the live-page gate, the session
 * wiring for object + parcel pages
 * (begin/move/end, off-face stands,
 * snapshot keeps it, pause cancels it,
 * non-live begins nothing), the drag
 * machine's fresh currentHit + cancelled
 * release, plus activity/source pins.
 * No check claims a page scrolled —
 * dispatch is Android-compile-verified
 * only. Docs: docs/M6-MEDIA-DRAG-SCROLL.md.
 */
internal fun mediaDragScrollChecks(seed: File) {
    // --- 468. M6, media drag-scroll, step
    // 414 (docs/M6-MEDIA-DRAG-SCROLL.md).
    val key = MediaFaceKey(UUID(0, 4140), 0)
    val struck = UUID(0, 4141)
    check("pure tap stays a click: down, jitter, up at down point") {
        val drag = MediaDragScroll()
        val down = drag.begin(
            key, struck, 0, "https://media.example/p",
            0.5f, 0.5f, 640, 360,
        ) {}
        // ~3 px of jitter: under the threshold.
        val jitter = drag.move(0.505f, 0.5f)
        val up = drag.end(cancel = false)
        down?.phase == MediaTouchPhase.DOWN &&
            jitter == null && !drag.active &&
            up?.phase == MediaTouchPhase.UP &&
            up.point == down.point &&
            drag.end(cancel = false) == null
    }
    check("pure drag: threshold crossing moves, up at last point") {
        val drag = MediaDragScroll()
        drag.begin(
            key, struck, 0, "https://media.example/p",
            0.5f, 0.5f, 640, 360,
        ) {}
        val under = drag.move(0.51f, 0.5f)
        val cross = drag.move(0.6f, 0.5f)
        val again = drag.move(0.6f, 0.5f)
        val more = drag.move(0.6f, 0.4f)
        val up = drag.end(cancel = false)
        under == null &&
            cross?.phase == MediaTouchPhase.MOVE &&
            cross.point == mediaClickPoint(0.6f, 0.5f, 640, 360) &&
            again == null &&
            more?.phase == MediaTouchPhase.MOVE &&
            up?.phase == MediaTouchPhase.UP &&
            up.point == more.point &&
            up.url == "https://media.example/p"
    }
    check("pure malformed refused, wrap maps, cancel ends") {
        val drag = MediaDragScroll()
        val badBegin = drag.begin(
            key, struck, 0, "https://media.example/p",
            Float.NaN, 0.5f, 640, 360,
        ) {}
        val down = drag.begin(
            key, struck, 0, "https://media.example/p",
            2.25f, 1.75f, 640, 360,
        ) {}
        val badMove = drag.move(Float.POSITIVE_INFINITY, 0.5f)
        val stillActive = drag.active
        val cancel = drag.end(cancel = true)
        badBegin == null &&
            down?.point == mediaClickPoint(0.25f, 0.75f, 640, 360) &&
            badMove == null && stillActive &&
            cancel?.phase == MediaTouchPhase.CANCEL &&
            !drag.active
    }
    check("pure one touch at a time: new begin cancels old first") {
        val drag = MediaDragScroll()
        val order = ArrayList<MediaTouchPhase>()
        drag.begin(
            key, struck, 0, "https://media.example/a",
            0.5f, 0.5f, 640, 360,
        ) { order += it.phase }
        val down = drag.begin(
            MediaFaceKey(UUID(0, 4142), 1), struck, 1,
            "https://media.example/b",
            0.5f, 0.5f, 640, 360,
        ) { order += it.phase }
        order == listOf(MediaTouchPhase.CANCEL) &&
            down?.phase == MediaTouchPhase.DOWN &&
            drag.pinnedUrl() == "https://media.example/b"
    }

    // Session fixtures: one object-media face
    // and one parcel screen, both live.
    val objectId = UUID(0, 4143)
    fun objectSession(live: Boolean): ViewerSession {
        val s = ViewerSession("Test Resident", objectId.toString())
        s.store.putForTest(
            SimObject(
                localId = 41L, fullId = objectId,
                position = Vec3(10f, 20f, 30f),
                rotation = Quat.IDENTITY,
                textures = TextureEntry(
                    FaceAppearance(
                        UUID(0, 4144),
                        floatArrayOf(1f, 1f, 1f, 1f),
                        1f, 1f, 0f,
                    ),
                    emptyMap(),
                ),
                mediaTextureIds = listOf(UUID(0, 4145)),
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
        s.snapshot()
        if (live) {
            s.applyMediaPlugin(
                MediaFaceKey(objectId, 0),
                "https://media.example/home",
                ObjectMediaPlayback.MediaPlugin.WEB,
            )
            s.submitMediaFrame(
                objectId, 0,
                ObjectMediaPlayback.MediaFrame(
                    640, 360, 0, 0, 640, 360,
                    ByteArray(640 * 360 * 4),
                ),
            )
            s.snapshot()
        }
        return s
    }
    check("live gate: web playing frame-landed only") {
        val impl = objectSession(live = true)
            .mediaImpls.values.single()
        mediaPageLive(impl) &&
            !mediaPageLive(null) &&
            !mediaPageLive(
                impl.copy(
                    plugin = ObjectMediaPlayback.MediaPlugin.VIDEO,
                ),
            ) &&
            !mediaPageLive(
                impl.copy(
                    state = ObjectMediaPlayback
                        .MediaPlaybackState.PAUSED,
                ),
            ) &&
            !mediaPageLive(impl.copy(needsNewTexture = true)) &&
            !mediaPageLive(impl.copy(failed = true))
    }
    check("session object drag: down move up, counters, off-face stands") {
        val s = objectSession(live = true)
        val deliveries = ArrayList<MediaClickDelivery>()
        s.mediaTouchDelivery = { deliveries += it }
        val focus = s.clickMedia(objectId, 0, 0.5f, 0.5f)
        val focusBegan = s.mediaTouchActive
        val delivered = s.clickMedia(objectId, 0, 0.5f, 0.5f)
        val began = s.mediaTouchActive
        val under = s.moveMediaTouch(objectId, 0, 0.51f, 0.5f)
        val underForwarded = deliveries.size
        val offFace = s.moveMediaTouch(objectId, 0, null, null)
        val wrongFace = s.moveMediaTouch(objectId, 3, 0.9f, 0.5f)
        val cross = s.moveMediaTouch(objectId, 0, 0.7f, 0.5f)
        val dragging = s.mediaTouchDragging
        val ended = s.endMediaTouch()
        focus == MediaClickOutcome.FOCUS_ONLY && !focusBegan &&
            delivered == MediaClickOutcome.DELIVERED && began &&
            under && underForwarded == 1 &&
            offFace && wrongFace && cross && dragging && ended &&
            deliveries.map { it.phase } == listOf(
                MediaTouchPhase.DOWN,
                MediaTouchPhase.MOVE,
                MediaTouchPhase.UP,
            ) &&
            s.mediaClicksForwarded == 1 &&
            s.mediaDragMovesForwarded == 1 &&
            s.mediaTouchUpsForwarded == 1 &&
            !s.mediaTouchActive
    }
    check("session non-live delivered press begins nothing") {
        val s = objectSession(live = false)
        val deliveries = ArrayList<MediaClickDelivery>()
        s.mediaTouchDelivery = { deliveries += it }
        s.clickMedia(objectId, 0, 0.5f, 0.5f)
        val delivered = s.clickMedia(objectId, 0, 0.5f, 0.5f)
        delivered == MediaClickOutcome.DELIVERED &&
            deliveries.isEmpty() && !s.mediaTouchActive &&
            s.mediaClicksForwarded == 0
    }
    check("session snapshot keeps drag, pause cancels it") {
        val s = objectSession(live = true)
        val deliveries = ArrayList<MediaClickDelivery>()
        s.mediaTouchDelivery = { deliveries += it }
        s.clickMedia(objectId, 0, 0.5f, 0.5f)
        s.clickMedia(objectId, 0, 0.5f, 0.5f)
        s.snapshot()
        val kept = s.mediaTouchActive
        val moved = s.moveMediaTouch(objectId, 0, 0.7f, 0.5f)
        s.controlMedia(objectId, 0, MediaControlAction.PAUSE)
        s.snapshot()
        kept && moved && !s.mediaTouchActive &&
            deliveries.last().phase == MediaTouchPhase.CANCEL &&
            s.mediaTouchCancelsForwarded == 1
    }
    check("session parcel drag under synthetic key") {
        val mediaId = UUID(0, 4146)
        val screen = SimObject(
            localId = 42L, fullId = UUID(0, 4147),
            position = Vec3(10f, 20f, 30f),
            rotation = Quat.IDENTITY,
            textures = TextureEntry(
                FaceAppearance(
                    UUID(0, 4148),
                    floatArrayOf(1f, 1f, 1f, 1f),
                    1f, 1f, 0f,
                ),
                mapOf(
                    2 to FaceAppearance(
                        mediaId,
                        floatArrayOf(1f, 1f, 1f, 1f),
                        1f, 1f, 0f,
                    ),
                ),
            ),
        )
        val s = ViewerSession("Test Resident", UUID(0, 4149).toString())
        s.store.putForTest(screen)
        s.applyParcelMedia(
            true,
            ParcelMedia(
                "https://media.example/page", mediaId,
                false, "text/html", "", 512, 256, false,
            ),
            MediaPlayback(MediaState.PLAYING, 0f, false),
            UserMediaControl.FOLLOW, true, 0.6f,
        )
        s.snapshot()
        s.submitMediaFrame(
            PARCEL_MEDIA_KEY.objectId, PARCEL_MEDIA_KEY.faceIndex,
            ObjectMediaPlayback.MediaFrame(
                512, 256, 0, 0, 512, 256,
                ByteArray(512 * 256 * 4),
            ),
        )
        s.snapshot()
        val deliveries = ArrayList<MediaClickDelivery>()
        s.mediaTouchDelivery = { deliveries += it }
        val focus = s.clickParcelMedia(screen.fullId!!, 2, 0.5f, 0.5f)
        val delivered =
            s.clickParcelMedia(screen.fullId!!, 2, 0.5f, 0.5f)
        val parcel = s.mediaTouchParcel
        val moved = s.moveMediaTouch(screen.fullId, 2, 0.5f, 0.2f)
        val ended = s.endMediaTouch(cancel = true)
        focus == ParcelMediaClickOutcome.FOCUS_ONLY &&
            delivered == ParcelMediaClickOutcome.DELIVERED &&
            parcel && moved && ended &&
            deliveries.map { it.phase } == listOf(
                MediaTouchPhase.DOWN,
                MediaTouchPhase.MOVE,
                MediaTouchPhase.CANCEL,
            ) &&
            deliveries.all { it.key == PARCEL_MEDIA_KEY }
    }
    check("drag machine carries fresh currentHit, idle release cancels") {
        val box = SimObject(
            localId = 43L, fullId = UUID(0, 4150),
            position = Vec3(10f, 0f, 0f),
            rotation = Quat.IDENTITY,
            scale = Vec3(1f, 1f, 1f),
        )
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(Vec3(8f, 0f, 0f), Vec3(1f, 0f, 0f), true)
        drag.step(ray, ray, 0f, 1f, listOf(box), 1_000_000L)
        val movedRay = ObjectTouchRay(
            Vec3(8f, 0.2f, 0f), Vec3(1f, 0f, 0f), true,
        )
        val state = drag.step(
            movedRay, movedRay, 0f, 1f, listOf(box), 2_000_000L,
        )
        val update = state.lastEvent as? ObjectDragEvent.Moved
        val release = drag.idle(0f, 1f, 3_000_000L)
        update?.currentHit?.localId == 43L &&
            update.currentHit?.faceIndex == update.hit.faceIndex &&
            update.currentHit?.st != update.hit.st &&
            release?.cancelled == true
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt",
    ).readText()
    check("activity drag-scrolls instead of object drag, labels it") {
        activity.contains("moveMediaTouch(") &&
            activity.contains("event.currentHit") &&
            activity.contains("mediaTouchLocalId") &&
            activity.contains("MEDIA DRAG") &&
            activity.contains("PARCEL DRAG") &&
            activity.contains("cancel = event.cancelled")
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("platform phases guarded, down time rides, urls unlogged") {
        platform.contains("MediaTouchPhase.MOVE") &&
            platform.contains("decoder.touchDownMs") &&
            platform.contains("MotionEvent.ACTION_CANCEL") &&
            !platform.contains("Log.") &&
            !File(
                seed,
                "app/src/main/kotlin/app/linkpoint/quest/session/" +
                    "MediaDragScroll.kt",
            ).readText().contains("Log.")
    }
}
