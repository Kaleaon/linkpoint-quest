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
import app.linkpoint.quest.session.MEDIA_FIELD_PROBE_JS
import app.linkpoint.quest.session.MediaFieldKind
import app.linkpoint.quest.session.MediaKeyAction
import app.linkpoint.quest.session.MediaKeyDelivery
import app.linkpoint.quest.session.MediaKeyTarget
import app.linkpoint.quest.session.PARCEL_MEDIA_KEY
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.mediaFieldKind
import app.linkpoint.quest.session.mediaKeyActionFor
import app.linkpoint.quest.session.mediaKeyboardShouldOpen
import app.linkpoint.quest.xr.LoginFormField
import app.linkpoint.quest.xr.LoginFormLayout
import app.linkpoint.quest.xr.UserMediaControl
import app.linkpoint.quest.xr.VrKeyboardEdit
import app.linkpoint.quest.xr.VrKeyboardState
import app.linkpoint.quest.xr.renderKeyboardPixels
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 469 (M6 step 415)
 * lives in its own file, like sections
 * 332-468. UNVERIFIED-ON-DEVICE.
 *
 * Keyboard into a focused media page:
 * the probe answer parse (text kinds
 * open, password masked, everything
 * else opens nothing), the probe script
 * never reading a value, edit -> key
 * action (DONE sends nothing), the
 * open decision (focused live page
 * only, panel never hijacked), the
 * session forwarding for object +
 * parcel pages with refusals counted
 * honestly, the masked mirror render,
 * plus activity/platform pins. No check
 * claims a page field received a key —
 * dispatch is Android-compile-verified
 * only. Docs: docs/M6-MEDIA-KEYBOARD.md.
 */
internal fun mediaKeyboardChecks(seed: File) {
    // --- 469. M6, media keyboard, step
    // 415 (docs/M6-MEDIA-KEYBOARD.md).
    check("probe parse: quoted text kinds open as TEXT") {
        mediaFieldKind("\"text\"") == MediaFieldKind.TEXT &&
            mediaFieldKind("text") == MediaFieldKind.TEXT &&
            mediaFieldKind(" \"TEXT\" ") == MediaFieldKind.TEXT
    }
    check("probe parse: password masked, textarea, editable") {
        mediaFieldKind("\"password\"") ==
            MediaFieldKind.PASSWORD &&
            MediaFieldKind.PASSWORD.masked &&
            !MediaFieldKind.TEXT.masked &&
            mediaFieldKind("\"textarea\"") ==
            MediaFieldKind.TEXTAREA &&
            mediaFieldKind("\"contenteditable\"") ==
            MediaFieldKind.CONTENT_EDITABLE
    }
    check("probe parse: no field answers open nothing") {
        mediaFieldKind(null) == null &&
            mediaFieldKind("") == null &&
            mediaFieldKind("\"\"") == null &&
            mediaFieldKind("null") == null &&
            mediaFieldKind("\"button\"") == null &&
            mediaFieldKind("\"checkbox\"") == null &&
            mediaFieldKind("\"select\"") == null &&
            mediaFieldKind("garbage") == null
    }
    check("probe script reads kind only, never a value") {
        MEDIA_FIELD_PROBE_JS.contains("activeElement") &&
            MEDIA_FIELD_PROBE_JS.contains("readOnly") &&
            MEDIA_FIELD_PROBE_JS.contains("disabled") &&
            MEDIA_FIELD_PROBE_JS.contains("isContentEditable") &&
            !MEDIA_FIELD_PROBE_JS.contains(".value")
    }
    check("edit mapping: keys forward, DONE sends nothing") {
        mediaKeyActionFor(VrKeyboardEdit.Char('a')) ==
            MediaKeyAction.Char('a') &&
            mediaKeyActionFor(VrKeyboardEdit.Backspace) ==
            MediaKeyAction.Backspace &&
            mediaKeyActionFor(VrKeyboardEdit.CursorLeft) ==
            MediaKeyAction.CursorLeft &&
            mediaKeyActionFor(VrKeyboardEdit.CursorRight) ==
            MediaKeyAction.CursorRight &&
            mediaKeyActionFor(VrKeyboardEdit.Done) == null
    }
    val key = MediaFaceKey(UUID(0, 4150), 0)
    val target = MediaKeyTarget(key, "https://media.example/p")
    check("open decision: focused live page, panel free only") {
        mediaKeyboardShouldOpen(
            MediaFieldKind.TEXT, key,
            "https://media.example/p", target, false,
        ) && !mediaKeyboardShouldOpen(
            null, key, "https://media.example/p", target, false,
        ) && !mediaKeyboardShouldOpen(
            MediaFieldKind.TEXT, key,
            "https://media.example/other", target, false,
        ) && !mediaKeyboardShouldOpen(
            MediaFieldKind.TEXT,
            MediaFaceKey(UUID(0, 4151), 0),
            "https://media.example/p", target, false,
        ) && !mediaKeyboardShouldOpen(
            MediaFieldKind.TEXT, key,
            "https://media.example/p", null, false,
        ) && !mediaKeyboardShouldOpen(
            MediaFieldKind.TEXT, key,
            "https://media.example/p", target, true,
        )
    }

    // Session fixture: one live object-media
    // face, the section-468 shape.
    val objectId = UUID(0, 4152)
    fun objectSession(live: Boolean): ViewerSession {
        val s = ViewerSession("Test Resident", objectId.toString())
        s.store.putForTest(
            SimObject(
                localId = 41L, fullId = objectId,
                position = Vec3(10f, 20f, 30f),
                rotation = Quat.IDENTITY,
                textures = TextureEntry(
                    FaceAppearance(
                        UUID(0, 4153),
                        floatArrayOf(1f, 1f, 1f, 1f),
                        1f, 1f, 0f,
                    ),
                    emptyMap(),
                ),
                mediaTextureIds = listOf(UUID(0, 4154)),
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
    check("session typing forwards to focused live page only") {
        val s = objectSession(live = true)
        val deliveries = ArrayList<MediaKeyDelivery>()
        s.mediaKeyDelivery = { deliveries += it }
        val unfocused = s.typeMediaKey(MediaKeyAction.Char('x'))
        s.clickMedia(objectId, 0, 0.5f, 0.5f)
        val focused = s.focusedMediaPage()
        val typed = s.typeMediaKey(MediaKeyAction.Char('h'))
        val back = s.typeMediaKey(MediaKeyAction.Backspace)
        !unfocused && deliveries.size == 2 &&
            focused?.key == MediaFaceKey(objectId, 0) &&
            focused.url == "https://media.example/home" &&
            typed && back &&
            deliveries[0].action == MediaKeyAction.Char('h') &&
            deliveries[1].action == MediaKeyAction.Backspace &&
            deliveries.all {
                it.url == "https://media.example/home"
            } && s.mediaKeysForwarded == 2
    }
    check("session typing refuses non-live, hookless, dead") {
        val loading = objectSession(live = false)
        val deliveries = ArrayList<MediaKeyDelivery>()
        loading.mediaKeyDelivery = { deliveries += it }
        loading.clickMedia(objectId, 0, 0.5f, 0.5f)
        val nonLive = loading.typeMediaKey(
            MediaKeyAction.Char('x'),
        )
        val hookless = objectSession(live = true)
        hookless.clickMedia(objectId, 0, 0.5f, 0.5f)
        val noHook = hookless.typeMediaKey(
            MediaKeyAction.Char('x'),
        )
        val dead = objectSession(live = true)
        dead.mediaKeyDelivery = { deliveries += it }
        dead.clickMedia(objectId, 0, 0.5f, 0.5f)
        dead.disconnect()
        val afterDeath = dead.typeMediaKey(
            MediaKeyAction.Char('x'),
        )
        !nonLive && !noHook && !afterDeath &&
            deliveries.isEmpty() &&
            loading.focusedMediaPage() == null
    }
    check("session parcel page types under synthetic key") {
        val mediaId = UUID(0, 4155)
        val screen = SimObject(
            localId = 42L, fullId = UUID(0, 4156),
            position = Vec3(10f, 20f, 30f),
            rotation = Quat.IDENTITY,
            textures = TextureEntry(
                FaceAppearance(
                    UUID(0, 4157),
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
        val s = ViewerSession("Test Resident", UUID(0, 4158).toString())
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
        val deliveries = ArrayList<MediaKeyDelivery>()
        s.mediaKeyDelivery = { deliveries += it }
        s.clickParcelMedia(screen.fullId!!, 2, 0.5f, 0.5f)
        val typed = s.typeMediaKey(MediaKeyAction.Char('q'))
        typed && deliveries.single().key == PARCEL_MEDIA_KEY &&
            deliveries.single().url ==
            "https://media.example/page" &&
            s.mediaKeysForwarded == 1
    }
    check("media field labelled, no form rect, mirror masks") {
        val plain = renderKeyboardPixels(
            VrKeyboardState(
                field = LoginFormField.MEDIA_PAGE,
                value = "secret", cursor = 6,
            ),
            1024, 512,
        )
        val masked = renderKeyboardPixels(
            VrKeyboardState(
                field = LoginFormField.MEDIA_PAGE,
                value = "secret", cursor = 6, masked = true,
            ),
            1024, 512,
        )
        LoginFormLayout.label(LoginFormField.MEDIA_PAGE) ==
            "MEDIA PAGE" &&
            LoginFormLayout.rect(LoginFormField.MEDIA_PAGE).w == 0f &&
            LoginFormField.MEDIA_PAGE !in
            LoginFormLayout.formFields &&
            !plain.contentEquals(masked)
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt",
    ).readText()
    check("activity opens on probe, types page-first, done hides") {
        activity.contains("onMediaFieldFocus") &&
            activity.contains("mediaKeyboardShouldOpen") &&
            activity.contains("typeMediaKey(action)") &&
            activity.contains("MEDIA KEYBOARD") &&
            activity.contains("MEDIA PAGE GONE") &&
            activity.contains("mediaKeyDelivery = { delivery ->")
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("platform probes on up, real key events, urls unlogged") {
        platform.contains("evaluateJavascript") &&
            platform.contains("MEDIA_FIELD_PROBE_JS") &&
            platform.contains("KeyCharacterMap") &&
            platform.contains("KEYCODE_DEL") &&
            platform.contains("dispatchKeyEvent") &&
            !platform.contains("Log.") &&
            !File(
                seed,
                "app/src/main/kotlin/app/linkpoint/quest/session/" +
                    "MediaKeyboard.kt",
            ).readText().contains("Log.")
    }
}
