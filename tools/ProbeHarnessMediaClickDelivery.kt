package app.linkpoint.quest.tools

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
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.mediaClickDeliveryFor
import app.linkpoint.quest.session.mediaClickPoint
import java.io.File
import java.util.UUID
import kotlin.math.abs

/**
 * ProbeHarness section 465 (M6 step 411)
 * lives in its own file, like sections
 * 332-464. UNVERIFIED-ON-DEVICE.
 *
 * Focused-face click delivery: the pure
 * st -> page-point mapping (fractional
 * wrap over TE repeats, v against page y,
 * edge pixels, malformed hits refused),
 * the DELIVERED-only gate, the session
 * forwarding a delivered click with its
 * hit point and nothing for focus-only /
 * refused, plus source pins that the
 * Android source dispatches down+up into
 * the standing WebView under its guards
 * and the activity calls clickMedia from
 * the grab. No check claims a page
 * received a click — dispatch is Android-
 * compile-verified only.
 * Docs: docs/M6-MEDIA-CLICK-DELIVERY.md.
 */
internal fun mediaClickDeliveryChecks(seed: File) {
    // --- 465. M6, media click delivery,
    // step 411 (docs/M6-MEDIA-CLICK-DELIVERY.md).
    fun near(a: Float, b: Float): Boolean = abs(a - b) < 0.01f
    check("click point centre and edges") {
        val centre = mediaClickPoint(0.5f, 0.5f, 640, 360)
        val lowLeft = mediaClickPoint(0f, 0f, 640, 360)
        val topRight = mediaClickPoint(0.999f, 0.999f, 640, 360)
        centre != null && near(centre.xPx, 319.5f) &&
            near(centre.yPx, 179.5f) &&
            lowLeft != null && lowLeft.xPx == 0f &&
            lowLeft.yPx == 359f &&
            topRight != null && near(topRight.xPx, 638.36f) &&
            near(topRight.yPx, 0.36f)
    }
    check("click point wraps TE repeats and negative offsets") {
        val tiled = mediaClickPoint(2.25f, 1.75f, 640, 360)
        val plain = mediaClickPoint(0.25f, 0.75f, 640, 360)
        val negative = mediaClickPoint(-0.75f, -0.25f, 640, 360)
        tiled != null && tiled == plain &&
            negative != null && negative == plain
    }
    check("click point refuses malformed hits") {
        mediaClickPoint(Float.NaN, 0.5f, 640, 360) == null &&
            mediaClickPoint(0.5f, Float.POSITIVE_INFINITY, 640, 360) == null &&
            mediaClickPoint(0.5f, 0.5f, 0, 360) == null &&
            mediaClickPoint(0.5f, 0.5f, 640, -1) == null
    }
    val key = MediaFaceKey(UUID(0, 4110), 2)
    check("only delivered clicks owe a delivery") {
        val delivered = mediaClickDeliveryFor(
            MediaClickOutcome.DELIVERED, key,
            "https://media.example/home",
            0.5f, 0.5f, 640, 360,
        )
        delivered != null && delivered.key == key &&
            delivered.url == "https://media.example/home" &&
            mediaClickDeliveryFor(
                MediaClickOutcome.FOCUS_ONLY, key,
                "https://media.example/home",
                0.5f, 0.5f, 640, 360,
            ) == null &&
            mediaClickDeliveryFor(
                MediaClickOutcome.REFUSED_PERMS, key,
                "https://media.example/home",
                0.5f, 0.5f, 640, 360,
            ) == null &&
            mediaClickDeliveryFor(
                MediaClickOutcome.DELIVERED, key,
                "https://media.example/home",
                Float.NaN, 0.5f, 640, 360,
            ) == null
    }
    val objectId = UUID(0, 4111)
    fun sessionWith(permsInteract: Int): ViewerSession {
        val session = ViewerSession("Test Resident", objectId.toString())
        session.store.putForTest(
            SimObject(
                localId = 11L, fullId = objectId,
                position = Vec3(10f, 20f, 30f),
                rotation = Quat.IDENTITY,
                textures = TextureEntry(
                    FaceAppearance(
                        UUID(0, 4112),
                        floatArrayOf(1f, 1f, 1f, 1f),
                        1f, 1f, 0f,
                    ),
                    emptyMap(),
                ),
                mediaTextureIds = listOf(UUID(0, 4113)),
                mediaEntries = listOf(
                    MediaEntry(
                        homeUrl = "https://media.example/home",
                        currentUrl = "https://media.example/home",
                        autoPlay = true, autoLoop = true,
                        widthPx = 640, heightPx = 360,
                        permsInteract = permsInteract,
                        permsControl = ObjectMediaPlayback.PERM_ALL,
                    ),
                ),
            ),
        )
        session.snapshot()
        // M6 step 414: a delivered press only
        // begins its touch on a live page, so
        // the impl takes a real frame first
        // (PLAYING, face switched).
        session.applyMediaPlugin(
            MediaFaceKey(objectId, 0),
            "https://media.example/home",
            ObjectMediaPlayback.MediaPlugin.WEB,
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
    check("session forwards delivered click, focus-only nothing") {
        val session = sessionWith(ObjectMediaPlayback.PERM_ALL)
        val deliveries = ArrayList<MediaClickDelivery>()
        session.mediaTouchDelivery = { deliveries += it }
        val first = session.clickMedia(objectId, 0, 0.25f, 0.75f)
        val second = session.clickMedia(objectId, 0, 0.25f, 0.75f)
        first == MediaClickOutcome.FOCUS_ONLY &&
            second == MediaClickOutcome.DELIVERED &&
            deliveries.size == 1 &&
            session.mediaClicksForwarded == 1 &&
            deliveries.single().key ==
            MediaFaceKey(objectId, 0) &&
            // Mapped against the impl's texture
            // size — the size the decoder lays
            // the page out at (step 410).
            session.mediaImpls.values.single().let { impl ->
                deliveries.single().point == mediaClickPoint(
                    0.25f, 0.75f,
                    impl.textureWidth, impl.textureHeight,
                )
            }
    }
    check("session refused click forwards nothing, takes no focus") {
        val session = sessionWith(ObjectMediaPlayback.PERM_OWNER)
        val deliveries = ArrayList<MediaClickDelivery>()
        session.mediaTouchDelivery = { deliveries += it }
        val outcome = session.clickMedia(objectId, 0, 0.5f, 0.5f)
        outcome == MediaClickOutcome.REFUSED_PERMS &&
            deliveries.isEmpty() &&
            session.mediaClicksForwarded == 0 &&
            session.mediaImpls.values.none { it.focused }
    }
    check("session delivered click without hit point forwards nothing") {
        val session = sessionWith(ObjectMediaPlayback.PERM_ALL)
        val deliveries = ArrayList<MediaClickDelivery>()
        session.mediaTouchDelivery = { deliveries += it }
        session.clickMedia(objectId, 0)
        val second = session.clickMedia(objectId, 0)
        second == MediaClickOutcome.DELIVERED &&
            deliveries.isEmpty() &&
            session.mediaClicksForwarded == 0
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("platform dispatches down up into standing webview") {
        // M6 step 414: one phase dispatch
        // replaces the down+up pair.
        platform.contains("override fun deliverTouch") &&
            platform.contains("MotionEvent.ACTION_DOWN") &&
            platform.contains("MotionEvent.ACTION_MOVE") &&
            platform.contains("MotionEvent.ACTION_UP") &&
            platform.contains("MotionEvent.ACTION_CANCEL") &&
            platform.contains("dispatchTouchEvent(event)")
    }
    check("platform drops stale loading paused clicks, urls unlogged") {
        platform.contains("decoder.url != delivery.url") &&
            // Step 916: the guard reads the
            // effectively-paused word (commanded
            // or lifecycle gate).
            platform.contains("mediaDecoderEffectivelyPaused(") &&
            !platform.contains("Log.")
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity grab decides click, hook wired, tap consumed") {
        activity.contains("viewerSession?.clickMedia(") &&
            activity.contains("event.hit.st.x, event.hit.st.y") &&
            activity.contains("mediaTouchDelivery = { delivery ->") &&
            activity.contains("deliverTouch(delivery)") &&
            activity.contains("mediaTapLocalId")
    }
}
