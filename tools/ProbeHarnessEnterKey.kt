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
import app.linkpoint.quest.render.MediaFaceKey
import app.linkpoint.quest.session.MediaKeyAction
import app.linkpoint.quest.session.MediaKeyDelivery
import app.linkpoint.quest.session.PARCEL_MEDIA_KEY
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.mediaKeyActionFor
import app.linkpoint.quest.xr.LoginFormField
import app.linkpoint.quest.xr.UserMediaControl
import app.linkpoint.quest.xr.VrKeyboard
import app.linkpoint.quest.xr.VrKeyboardEdit
import app.linkpoint.quest.xr.VrKeyboardKeyKind
import app.linkpoint.quest.xr.VrKeyboardLayout
import app.linkpoint.quest.xr.VrKeyboardState
import app.linkpoint.quest.xr.applyKeyboardEdit
import app.linkpoint.quest.xr.renderKeyboardPixels
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 470 (M6 step 416)
 * lives in its own file, like sections
 * 332-469. UNVERIFIED-ON-DEVICE.
 *
 * The ENTER key: bottom-row layout on
 * both pages (ENTER col 8, DONE narrows
 * to col 9, SPACE keeps three columns),
 * press -> Enter edit with shift/page
 * untouched, no panel text change, the
 * media mapping to a real ENTER action
 * with DONE still sending nothing, the
 * session forwarding ENTER to the
 * focused live page (object + parcel)
 * and refusing unfocused, the teal
 * render, plus activity/platform pins.
 * No check claims a page field received
 * the key — dispatch is
 * Android-compile-verified only.
 * Docs: docs/M6-ENTER-KEY.md.
 */
internal fun enterKeyChecks(seed: File) {
    // --- 470. M6, ENTER key, step 416
    // (docs/M6-ENTER-KEY.md).
    val enter = VrKeyboardLayout.keys.first {
        it.kind == VrKeyboardKeyKind.ENTER
    }
    val symEnter = VrKeyboardLayout.symbolKeys.first {
        it.kind == VrKeyboardKeyKind.ENTER
    }
    val done = VrKeyboardLayout.keys.first { it.label == "DONE" }
    val space = VrKeyboardLayout.keys.first { it.label == "SPACE" }
    val at = VrKeyboardLayout.keys.first { it.char == '@' }
    val q = VrKeyboardLayout.keys.first { it.char == 'q' }
    check("ENTER sits col 8 both pages, DONE one column, SPACE still three") {
        enter.label == "ENTER" && enter.char == null &&
            enter.rect == symEnter.rect &&
            enter.rect.x > at.rect.x &&
            done.rect.x > enter.rect.x &&
            done.rect.w == q.rect.w &&
            enter.rect.w == q.rect.w &&
            space.rect.w > 3f * q.rect.w &&
            space.rect.w < 4f * q.rect.w &&
            enter.rect.y == done.rect.y &&
            enter.rect.y == space.rect.y
    }
    check("bottom row keys never overlap and stay on the panel") {
        val bottom = VrKeyboardLayout.keys.filter { it.rect.y > 0.78f }
        bottom.size == 8 && bottom.all {
            it.rect.x >= 0f && it.rect.x + it.rect.w <= 1f
        } && bottom.zipWithNext().all { (a, b) ->
            a.rect.x + a.rect.w <= b.rect.x
        }
    }
    check("keyAt hits ENTER and DONE centres on both pages") {
        fun centre(k: app.linkpoint.quest.xr.VrKeyboardKey) =
            (k.rect.x + k.rect.w / 2f) to (k.rect.y + k.rect.h / 2f)
        val (eu, ev) = centre(enter)
        val (du, dv) = centre(done)
        VrKeyboardLayout.keyAt(eu, ev) == enter &&
            VrKeyboardLayout.keyAt(eu, ev, true) == symEnter &&
            VrKeyboardLayout.keyAt(du, dv) == done
    }
    check("press ENTER is the Enter edit, shift and page untouched") {
        val kb = VrKeyboard()
        kb.press(VrKeyboardLayout.keys.first { it.label == "SHIFT" })
        val edit = kb.press(enter)
        edit == VrKeyboardEdit.Enter && kb.shift && !kb.symbols &&
            kb.press(q) == VrKeyboardEdit.Char('Q') && !kb.shift
    }
    check("ENTER changes no panel text at a cursor or the end") {
        applyKeyboardEdit("abc", 1, VrKeyboardEdit.Enter) == null &&
            applyKeyboardEdit("abc", VrKeyboardEdit.Enter) == null &&
            applyKeyboardEdit("", 0, VrKeyboardEdit.Enter) == null
    }
    check("media mapping: ENTER forwards, DONE still sends nothing") {
        mediaKeyActionFor(VrKeyboardEdit.Enter) ==
            MediaKeyAction.Enter &&
            mediaKeyActionFor(VrKeyboardEdit.Done) == null
    }
    check("ENTER key wears the teal fill and draws its label") {
        val pixels = renderKeyboardPixels(
            VrKeyboardState(LoginFormField.MEDIA_PAGE), 1024, 512,
        )
        val x0 = (enter.rect.x * 1024).toInt()
        val y0 = (enter.rect.y * 512).toInt()
        val w = (enter.rect.w * 1024).toInt()
        val h = (enter.rect.h * 512).toInt()
        fun px(x: Int, y: Int): Int {
            val i = (y * 1024 + x) * 4
            return (pixels[i].toInt() and 0xFF) shl 16 or
                ((pixels[i + 1].toInt() and 0xFF) shl 8) or
                (pixels[i + 2].toInt() and 0xFF)
        }
        // Teal BUTTON_FILL corner (45,212,191)
        // and label pixels inside the key that
        // are not the fill.
        var labelPx = 0
        for (y in y0 until y0 + h) {
            for (x in x0 until x0 + w) {
                if (px(x, y) != 0x2DD4BF) labelPx++
            }
        }
        px(x0 + 3, y0 + 3) == 0x2DD4BF && labelPx > 100
    }

    // Session fixture: the section-469
    // live object-media face shape.
    val objectId = UUID(0, 4160)
    fun objectSession(): ViewerSession {
        val s = ViewerSession("Test Resident", objectId.toString())
        s.store.putForTest(
            SimObject(
                localId = 41L, fullId = objectId,
                position = Vec3(10f, 20f, 30f),
                rotation = Quat.IDENTITY,
                textures = TextureEntry(
                    FaceAppearance(
                        UUID(0, 4161),
                        floatArrayOf(1f, 1f, 1f, 1f),
                        1f, 1f, 0f,
                    ),
                    emptyMap(),
                ),
                mediaTextureIds = listOf(UUID(0, 4162)),
                mediaEntries = listOf(
                    app.linkpoint.core.scene.MediaEntry(
                        homeUrl = "https://media.example/home",
                        currentUrl = "https://media.example/home",
                        autoPlay = true, autoLoop = true,
                        widthPx = 640, heightPx = 360,
                        permsInteract =
                            ObjectMediaPlayback.PERM_ALL,
                        permsControl =
                            ObjectMediaPlayback.PERM_ALL,
                    ),
                ),
            ),
        )
        s.snapshot()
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
        return s
    }
    check("session ENTER forwards to focused live page only") {
        val s = objectSession()
        val deliveries = ArrayList<MediaKeyDelivery>()
        s.mediaKeyDelivery = { deliveries += it }
        val unfocused = s.typeMediaKey(MediaKeyAction.Enter)
        s.clickMedia(objectId, 0, 0.5f, 0.5f)
        val focused = s.typeMediaKey(MediaKeyAction.Enter)
        !unfocused && focused && deliveries.size == 1 &&
            deliveries[0].action == MediaKeyAction.Enter &&
            deliveries[0].url == "https://media.example/home" &&
            s.mediaKeysForwarded == 1
    }
    check("session parcel page ENTER under synthetic key") {
        val mediaId = UUID(0, 4163)
        val screen = SimObject(
            localId = 42L, fullId = UUID(0, 4164),
            position = Vec3(10f, 20f, 30f),
            rotation = Quat.IDENTITY,
            textures = TextureEntry(
                FaceAppearance(
                    UUID(0, 4165),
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
        val s = ViewerSession("Test Resident", UUID(0, 4166).toString())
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
        val sent = s.typeMediaKey(MediaKeyAction.Enter)
        sent && deliveries.single().key == PARCEL_MEDIA_KEY &&
            deliveries.single().action == MediaKeyAction.Enter
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt",
    ).readText()
    check("activity routes ENTER page-first, panel drafts no-op") {
        activity.contains("VrKeyboardEdit.Enter -> {") &&
            activity.contains("typeMediaKey(action)")
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("platform dispatches KEYCODE_ENTER, urls unlogged") {
        platform.contains("MediaKeyAction.Enter ->") &&
            platform.contains("keyPair(KeyEvent.KEYCODE_ENTER)") &&
            !platform.contains("Log.")
    }
}
