package app.linkpoint.quest.tools

import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.MediaEntry
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlaybackState
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.session.MediaControlAction
import app.linkpoint.quest.session.MediaControlOutcome
import app.linkpoint.quest.session.MediaControlsStyle
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.mediaControlStatusLine
import app.linkpoint.quest.session.mediaFaceControls
import app.linkpoint.quest.session.mediaVolumeStatusLine
import app.linkpoint.quest.session.mediaVolumeStepped
import app.linkpoint.quest.xr.MediaControlsPanelHit
import app.linkpoint.quest.xr.MediaControlsPanelLayout
import app.linkpoint.quest.xr.MediaControlsPanelRow
import app.linkpoint.quest.xr.MediaControlsPanelState
import app.linkpoint.quest.xr.ObjectInspectPanelLayout
import app.linkpoint.quest.xr.ObjectInspectPanelHit
import app.linkpoint.quest.xr.ObjectInspectPanelState
import app.linkpoint.quest.xr.renderMediaControlsPanelPixels
import app.linkpoint.quest.xr.renderObjectInspectPanelPixels
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 471 (M6 step 417)
 * lives in its own file, like sections
 * 332-470. UNVERIFIED-ON-DEVICE.
 *
 * The media controls panel — the caller
 * step 407's controlMedia waited for:
 * the pure rows/status/volume-step
 * model, the panel layout + hit test
 * (MINI draws no STOP, the row cut, BACK),
 * the inspector MEDIA button, a session
 * end-to-end (rows -> panel hit ->
 * controlMedia / setMediaVolume), the
 * renders, plus activity pins. No check
 * claims a decoder ran.
 * Docs: docs/M6-MEDIA-CONTROLS-PANEL.md.
 */
internal fun mediaControlsPanelChecks(seed: File) {
    // --- 471. M6, media controls panel,
    // step 417 (docs/M6-MEDIA-CONTROLS-PANEL.md).
    val objectId = UUID(0, 4170)
    val mediaId = UUID(0, 4171)
    val mediaId2 = UUID(0, 4172)
    fun entry(controls: Int = 0) = MediaEntry(
        homeUrl = "https://media.example/home",
        currentUrl = "https://media.example/home",
        autoPlay = true, autoLoop = true,
        widthPx = 640, heightPx = 360,
        controls = controls,
    )
    fun impl(face: Int, state: MediaPlaybackState) =
        ObjectMediaPlayback.newImpl(objectId, face, mediaId, entry())
            .copy(state = state, needsNewTexture = false)

    check("rows only where entry and impl both stand, face order") {
        val rows = mediaFaceControls(
            listOf(entry(), null, entry(controls = 1), entry()),
            mapOf(
                0 to impl(0, MediaPlaybackState.PLAYING),
                1 to impl(1, MediaPlaybackState.PLAYING),
                2 to impl(2, MediaPlaybackState.PAUSED),
            ),
            mapOf(2 to 0.3f),
        )
        rows.map { it.faceIndex } == listOf(0, 2) &&
            rows[0].style == MediaControlsStyle.STANDARD &&
            rows[0].volume == 1f &&
            rows[1].style == MediaControlsStyle.MINI &&
            rows[1].volume == 0.3f &&
            rows[1].state == MediaPlaybackState.PAUSED
    }
    check("volume steps land on clean tenths, clamped, NaN refused") {
        mediaVolumeStepped(1f, -1) == 0.9f &&
            mediaVolumeStepped(0.95f, 1) == 1f &&
            mediaVolumeStepped(0f, -1) == 0f &&
            mediaVolumeStepped(0.30000004f, 1) == 0.4f &&
            mediaVolumeStepped(Float.NaN, 1) == null &&
            mediaVolumeStepped(Float.POSITIVE_INFINITY, -1) == null
    }
    check("status lines report the decision, PLAY never PLAYING") {
        mediaControlStatusLine(
            0, MediaControlAction.PLAY,
            MediaControlOutcome.APPLIED, MediaPlaybackState.IDLE,
        ) == "FACE 0 LOADING" &&
            mediaControlStatusLine(
                2, MediaControlAction.PLAY,
                MediaControlOutcome.APPLIED, MediaPlaybackState.PAUSED,
            ) == "FACE 2 RESUMING" &&
            mediaControlStatusLine(
                0, MediaControlAction.PAUSE,
                MediaControlOutcome.REFUSED_PERMS,
                MediaPlaybackState.PLAYING,
            ) == "FACE 0 NO CONTROL PERM" &&
            mediaControlStatusLine(
                0, MediaControlAction.STOP, null, null,
            ) == "FACE 0 MEDIA GONE" &&
            mediaControlStatusLine(
                1, MediaControlAction.PLAY,
                MediaControlOutcome.NOOP, MediaPlaybackState.PLAYING,
            ) == "FACE 1 ALREADY PLAYING" &&
            mediaVolumeStatusLine(0, 0.8f) == "FACE 0 VOLUME 80%" &&
            mediaVolumeStatusLine(0, null) == "FACE 0 MEDIA GONE"
    }
    val panelRows = listOf(
        MediaControlsPanelRow(0, "PLAYING", false, 100, true),
        MediaControlsPanelRow(2, "PAUSED", true, 30, false),
    )
    fun centre(row: Int, slot: Int): Pair<Float, Float> {
        val r = MediaControlsPanelLayout.buttonRect(row, slot)
        return (r.x + r.w / 2f) to (r.y + r.h / 2f)
    }
    check("panel hits map buttons to faces, MINI stop slot empty") {
        val play = centre(0, MediaControlsPanelLayout.SLOT_PLAY)
        val stop = centre(0, MediaControlsPanelLayout.SLOT_STOP)
        val miniStop = centre(1, MediaControlsPanelLayout.SLOT_STOP)
        val volUp = centre(1, MediaControlsPanelLayout.SLOT_VOL_UP)
        MediaControlsPanelLayout.hitAt(play.first, play.second, panelRows) ==
            MediaControlsPanelHit.Play(0) &&
            MediaControlsPanelLayout.hitAt(stop.first, stop.second, panelRows) ==
            MediaControlsPanelHit.Stop(0) &&
            MediaControlsPanelLayout.hitAt(
                miniStop.first, miniStop.second, panelRows,
            ) == null &&
            MediaControlsPanelLayout.hitAt(volUp.first, volUp.second, panelRows) ==
            MediaControlsPanelHit.VolumeUp(2) &&
            MediaControlsPanelLayout.hitAt(0.5f, 0.808f, panelRows) ==
            MediaControlsPanelHit.Back &&
            MediaControlsPanelLayout.hitAt(Float.NaN, 0.5f, panelRows) == null &&
            MediaControlsPanelLayout.hitAt(0.5f, 0.05f, panelRows) == null
    }
    check("rows past the eight-row cut hit nothing") {
        val many = (0..9).map {
            MediaControlsPanelRow(it, "IDLE", false, 100, false)
        }
        val ninth = centre(8, MediaControlsPanelLayout.SLOT_PLAY)
        MediaControlsPanelLayout.hitAt(ninth.first, ninth.second, many) ==
            null
    }
    check("inspector MEDIA button hits only while media stands") {
        val r = ObjectInspectPanelLayout.mediaButton
        val u = r.x + r.w / 2f
        val v = r.y + r.h / 2f
        ObjectInspectPanelLayout.hitAt(u, v, mediaVisible = true) ==
            ObjectInspectPanelHit.Media &&
            ObjectInspectPanelLayout.hitAt(u, v) == null
    }
    check("session rows drive controlMedia and volume end to end") {
        val session = ViewerSession("Test Resident", objectId.toString())
        session.store.putForTest(
            SimObject(
                localId = 7L, fullId = objectId,
                position = Vec3(10f, 20f, 30f), rotation = Quat.IDENTITY,
                textures = TextureEntry(
                    FaceAppearance(
                        UUID(0, 4173),
                        floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f,
                    ),
                    emptyMap(),
                ),
                mediaTextureIds = listOf(mediaId, mediaId2),
                mediaEntries = listOf(entry(), entry(controls = 1)),
            ),
        )
        session.snapshot()
        val rows = session.mediaControlRows(objectId)
        val gone = session.mediaControlRows(UUID(0, 4179))
        // The panel's own path: hit -> action
        // -> session, volume step -> session.
        val pause = centre(0, MediaControlsPanelLayout.SLOT_PAUSE)
        val hit = MediaControlsPanelLayout.hitAt(
            pause.first, pause.second,
            rows.map {
                MediaControlsPanelRow(
                    it.faceIndex, it.state.name,
                    it.style == MediaControlsStyle.MINI,
                    (it.volume * 100f).toInt(), it.focused,
                )
            },
        )
        val outcome = (hit as? MediaControlsPanelHit.Pause)?.let {
            session.controlMedia(objectId, it.faceIndex, MediaControlAction.PAUSE)
        }
        val stepped = mediaVolumeStepped(session.mediaVolume(objectId, 1), -1)
        val standing = stepped?.let { session.setMediaVolume(objectId, 1, it) }
        rows.map { it.faceIndex } == listOf(0, 1) && gone.isEmpty() &&
            outcome == MediaControlOutcome.APPLIED &&
            standing == 0.9f &&
            session.mediaControlRows(objectId)[1].volume == 0.9f
    }
    check("panel renders rows, MINI stop slot stays background") {
        val pixels = renderMediaControlsPanelPixels(
            MediaControlsPanelState("Screen", panelRows, status = "FACE 0 PAUSED"),
            1024, 512,
        )
        val stop = MediaControlsPanelLayout.buttonRect(
            1, MediaControlsPanelLayout.SLOT_STOP,
        )
        val sx = ((stop.x + stop.w / 2f) * 1024).toInt()
        val sy = ((stop.y + stop.h / 2f) * 512).toInt()
        val play = MediaControlsPanelLayout.buttonRect(
            1, MediaControlsPanelLayout.SLOT_PLAY,
        )
        val px = ((play.x + play.w / 2f) * 1024).toInt()
        val py = ((play.y + play.h / 2f) * 512).toInt()
        fun pxAt(x: Int, y: Int): Int {
            val i = (y * 1024 + x) * 4
            return (pixels[i].toInt() and 0xFF) or
                ((pixels[i + 1].toInt() and 0xFF) shl 8) or
                ((pixels[i + 2].toInt() and 0xFF) shl 16)
        }
        pixels.size == 1024 * 512 * 4 && pxAt(px, py) != pxAt(sx, sy)
    }
    check("inspector renders MEDIA only while mediaVisible") {
        val entry = app.linkpoint.quest.xr.ObjectInspectEntry(
            objectId = objectId, ownerId = UUID(0, 4174),
            groupId = UUID(0, 0), name = "Screen", description = "",
        )
        val shown = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(entry = entry, mediaVisible = true),
            1024, 512,
        )
        val hidden = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(entry = entry, mediaVisible = false),
            1024, 512,
        )
        !shown.contentEquals(hidden)
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt",
    ).readText()
    check("activity wires panel taps to controlMedia and volume") {
        activity.contains("session.controlMedia(id, face, action)") &&
            activity.contains("session.setMediaVolume(id, face, it)") &&
            activity.contains("ObjectInspectPanelHit.Media ->") &&
            activity.contains("closeMediaControlsView()")
    }
}
