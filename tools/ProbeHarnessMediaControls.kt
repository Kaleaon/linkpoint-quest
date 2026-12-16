package app.linkpoint.quest.tools

import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.MediaEntry
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaFrame
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaImplState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlaybackState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlugin
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.session.MediaClickOutcome
import app.linkpoint.quest.session.MediaControlAction
import app.linkpoint.quest.session.MediaControlCommand
import app.linkpoint.quest.session.MediaControlOutcome
import app.linkpoint.quest.session.MediaControlsStyle
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.clampMediaVolume
import app.linkpoint.quest.session.decideMediaClick
import app.linkpoint.quest.session.decideMediaControl
import app.linkpoint.quest.session.mediaControlsStyle
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 461 (M6 step 407) lives
 * in its own file, like sections 332-460.
 * UNVERIFIED-ON-DEVICE.
 *
 * Media controls + first-click: the pure
 * decisions (PLAY loads/resumes but never
 * fakes PLAYING, PAUSE/STOP/SEEK through the
 * vendored helpers with their no-source
 * memory, perms_control/perms_interact
 * gates, first-click focus/deliver, volume
 * clamp, controls style) and the session
 * entry points (decoder-command hook,
 * counters, one focused face, a pause saved
 * before the first frame landing PAUSED).
 * No check claims a decoder ran — there is
 * no source yet. Docs: docs/M6-MEDIA-CONTROLS.md.
 */
internal fun mediaControlsChecks(seed: File) {
    val objectId = UUID(0, 4070)
    val mediaId = UUID(0, 4071)
    val mediaId2 = UUID(0, 4072)
    val diffuseId = UUID(0, 4073)
    fun entry(
        controls: Int = 0,
        firstClick: Boolean = false,
        permsInteract: Int = ObjectMediaPlayback.PERM_ALL,
        permsControl: Int = ObjectMediaPlayback.PERM_ALL,
    ) = MediaEntry(
        homeUrl = "https://media.example/home",
        currentUrl = "https://media.example/home",
        autoPlay = true, autoLoop = true,
        widthPx = 640, heightPx = 360,
        controls = controls,
        firstClickInteract = firstClick,
        permsInteract = permsInteract,
        permsControl = permsControl,
    )
    fun impl(
        state: MediaPlaybackState = MediaPlaybackState.PLAYING,
        current: String = "https://media.example/home",
        hasSource: Boolean = true,
        focused: Boolean = false,
    ): MediaImplState = ObjectMediaPlayback.newImpl(
        objectId, 0, mediaId, entry(),
    ).copy(
        currentUrl = current, state = state,
        plugin = MediaPlugin.WEB, hasSource = hasSource,
        focused = focused,
        // A standing PLAYING/PAUSED impl has
        // had its first frame (step 409's
        // resume guard reads this).
        needsNewTexture = false,
    )
    fun sessionWith(entries: List<MediaEntry?>): ViewerSession {
        val session = ViewerSession("Test Resident", objectId.toString())
        session.store.putForTest(
            SimObject(
                localId = 7L, fullId = objectId,
                position = Vec3(10f, 20f, 30f), rotation = Quat.IDENTITY,
                textures = TextureEntry(
                    FaceAppearance(
                        diffuseId, floatArrayOf(1f, 1f, 1f, 1f),
                        1f, 1f, 0f,
                    ),
                    emptyMap(),
                ),
                mediaTextureIds = listOf(mediaId, mediaId2),
                mediaEntries = entries,
            ),
        )
        session.snapshot()
        return session
    }

    // --- 461. M6, media controls, step 407
    // (docs/M6-MEDIA-CONTROLS.md).
    check("controls style resolves standard mini unknown") {
        mediaControlsStyle(entry(controls = 0)) ==
            MediaControlsStyle.STANDARD &&
            mediaControlsStyle(entry(controls = 1)) ==
            MediaControlsStyle.MINI &&
            mediaControlsStyle(entry(controls = 7)) ==
            MediaControlsStyle.STANDARD
    }
    check("play on idle loads but never fakes playing") {
        val d = decideMediaControl(
            entry(), impl(MediaPlaybackState.IDLE, current = "", hasSource = false),
            MediaControlAction.PLAY, isOwner = false, isGroupMember = false,
        )
        val noUrl = decideMediaControl(
            MediaEntry(), impl(MediaPlaybackState.IDLE, current = "", hasSource = false),
            MediaControlAction.PLAY, isOwner = false, isGroupMember = false,
        )
        d.outcome == MediaControlOutcome.APPLIED &&
            d.impl.state == MediaPlaybackState.LOADING &&
            !d.impl.hasSource &&
            d.impl.currentUrl == "https://media.example/home" &&
            noUrl.outcome == MediaControlOutcome.NO_URL
    }
    check("play resumes paused and noops playing loading") {
        val resumed = decideMediaControl(
            entry(), impl(MediaPlaybackState.PAUSED),
            MediaControlAction.PLAY, isOwner = false, isGroupMember = false,
        )
        val remembered = decideMediaControl(
            entry(),
            impl(MediaPlaybackState.LOADING, hasSource = false)
                .copy(previousState = MediaPlaybackState.PAUSED),
            MediaControlAction.PLAY, isOwner = false, isGroupMember = false,
        )
        // PAUSED-with-source resumes PLAYING; a
        // loading impl is already on its way
        // (its saved pause is the frame's to
        // honour, not PLAY's to clear blindly
        // is recorded — here it noops whole).
        resumed.outcome == MediaControlOutcome.APPLIED &&
            resumed.impl.state == MediaPlaybackState.PLAYING &&
            remembered.outcome == MediaControlOutcome.NOOP &&
            decideMediaControl(
                entry(), impl(), MediaControlAction.PLAY,
                isOwner = false, isGroupMember = false,
            ).outcome == MediaControlOutcome.NOOP
    }
    check("perms control gates owner group anyone") {
        val ownerOnly = entry(
            permsControl = ObjectMediaPlayback.PERM_OWNER,
        )
        val groupOnly = entry(
            permsControl = ObjectMediaPlayback.PERM_GROUP,
        )
        decideMediaControl(
            ownerOnly, impl(), MediaControlAction.PAUSE,
            isOwner = false, isGroupMember = true,
        ).outcome == MediaControlOutcome.REFUSED_PERMS &&
            decideMediaControl(
                ownerOnly, impl(), MediaControlAction.PAUSE,
                isOwner = true, isGroupMember = false,
            ).outcome == MediaControlOutcome.APPLIED &&
            decideMediaControl(
                groupOnly, impl(), MediaControlAction.PAUSE,
                isOwner = false, isGroupMember = true,
            ).outcome == MediaControlOutcome.APPLIED &&
            decideMediaControl(
                groupOnly, impl(), MediaControlAction.PAUSE,
                isOwner = false, isGroupMember = false,
            ).outcome == MediaControlOutcome.REFUSED_PERMS
    }
    check("pause stop seek through vendored helpers") {
        val paused = decideMediaControl(
            entry(), impl(), MediaControlAction.PAUSE,
            isOwner = false, isGroupMember = false,
        )
        val remembered = decideMediaControl(
            entry(),
            impl(MediaPlaybackState.LOADING, hasSource = false),
            MediaControlAction.PAUSE,
            isOwner = false, isGroupMember = false,
        )
        val stopped = decideMediaControl(
            entry(), impl(), MediaControlAction.STOP,
            isOwner = false, isGroupMember = false,
        )
        val sought = decideMediaControl(
            entry(), impl(), MediaControlAction.SEEK, seekSeconds = 12.5f,
            isOwner = false, isGroupMember = false,
        )
        paused.impl.state == MediaPlaybackState.PAUSED &&
            remembered.impl.previousState ==
            MediaPlaybackState.PAUSED &&
            remembered.impl.state == MediaPlaybackState.LOADING &&
            stopped.impl.state == MediaPlaybackState.STOPPED &&
            stopped.impl.hasSource &&
            sought.impl.previousTime == 12.5f &&
            decideMediaControl(
                entry(), impl(MediaPlaybackState.IDLE, hasSource = false),
                MediaControlAction.PAUSE,
                isOwner = false, isGroupMember = false,
            ).outcome == MediaControlOutcome.NOOP &&
            decideMediaControl(
                entry(), impl(), MediaControlAction.SEEK,
                seekSeconds = -1f,
                isOwner = false, isGroupMember = false,
            ).outcome == MediaControlOutcome.INVALID_VALUE &&
            decideMediaControl(
                entry(), impl(), MediaControlAction.SEEK,
                seekSeconds = Float.NaN,
                isOwner = false, isGroupMember = false,
            ).outcome == MediaControlOutcome.INVALID_VALUE
    }
    check("first click focuses then delivers") {
        val first = decideMediaClick(
            entry(), impl(), settingAllows = true,
            isOwner = false, isGroupMember = false,
        )
        val second = decideMediaClick(
            entry(), first.impl, settingAllows = true,
            isOwner = false, isGroupMember = false,
        )
        first.outcome == MediaClickOutcome.FOCUS_ONLY &&
            first.impl.focused &&
            second.outcome == MediaClickOutcome.DELIVERED
    }
    check("first click interact needs entry and setting") {
        decideMediaClick(
            entry(firstClick = true), impl(), settingAllows = true,
            isOwner = false, isGroupMember = false,
        ).outcome == MediaClickOutcome.DELIVERED &&
            decideMediaClick(
                entry(firstClick = true), impl(), settingAllows = false,
                isOwner = false, isGroupMember = false,
            ).outcome == MediaClickOutcome.FOCUS_ONLY &&
            decideMediaClick(
                entry(firstClick = false), impl(), settingAllows = true,
                isOwner = false, isGroupMember = false,
            ).outcome == MediaClickOutcome.FOCUS_ONLY
    }
    check("click perms refuse takes no focus") {
        val d = decideMediaClick(
            entry(permsInteract = ObjectMediaPlayback.PERM_OWNER),
            impl(), settingAllows = true,
            isOwner = false, isGroupMember = true,
        )
        d.outcome == MediaClickOutcome.REFUSED_PERMS && !d.impl.focused
    }
    check("volume clamps and refuses nan") {
        clampMediaVolume(0.5f) == 0.5f &&
            clampMediaVolume(2f) == 1f &&
            clampMediaVolume(-1f) == 0f &&
            clampMediaVolume(Float.NaN) == null
    }
    check("session control hook counters and volume") {
        val session = sessionWith(listOf(entry()))
        val commands = ArrayList<MediaControlCommand>()
        session.mediaControlCommand = { commands += it }
        // Auto-play left the impl LOADING, no
        // source: PAUSE is remembered.
        val paused = session.controlMedia(
            objectId, 0, MediaControlAction.PAUSE,
        )
        val volume = session.setMediaVolume(objectId, 0, 1.5f)
        val nan = session.setMediaVolume(objectId, 0, Float.NaN)
        paused == MediaControlOutcome.APPLIED &&
            session.mediaControlsApplied == 1 &&
            commands.size == 2 &&
            commands[0].action == MediaControlAction.PAUSE &&
            commands[1].action == MediaControlAction.VOLUME &&
            commands[1].value == 1f &&
            volume == 1f && nan == null &&
            session.mediaVolume(objectId, 0) == 1f &&
            session.mediaVolume(objectId, 1) == 1f
    }
    check("session refused control counts and queues nothing") {
        val session = sessionWith(
            listOf(
                entry(
                    permsControl = ObjectMediaPlayback.PERM_OWNER,
                ),
            ),
        )
        val commands = ArrayList<MediaControlCommand>()
        session.mediaControlCommand = { commands += it }
        // The session agent is not the object
        // owner (ownerId unset), so owner-only
        // control refuses.
        val outcome = session.controlMedia(
            objectId, 0, MediaControlAction.STOP,
        )
        outcome == MediaControlOutcome.REFUSED_PERMS &&
            session.mediaControlsRefused == 1 &&
            session.mediaControlsApplied == 0 &&
            commands.isEmpty() &&
            session.controlMedia(
                UUID(0, 9999), 0, MediaControlAction.STOP,
            ) == null
    }
    check("session one focused face and counters") {
        val session = sessionWith(listOf(entry(), entry()))
        val first = session.clickMedia(objectId, 0)
        val second = session.clickMedia(objectId, 1)
        val third = session.clickMedia(objectId, 1)
        first == MediaClickOutcome.FOCUS_ONLY &&
            second == MediaClickOutcome.FOCUS_ONLY &&
            third == MediaClickOutcome.DELIVERED &&
            session.mediaClicksFocusOnly == 2 &&
            session.mediaClicksDelivered == 1 &&
            session.mediaImpls.values.count { it.focused } == 1 &&
            session.mediaImpls.entries
                .single { it.value.focused }.key.faceIndex == 1
    }
    check("pause before first frame lands paused") {
        val session = sessionWith(listOf(entry()))
        session.controlMedia(objectId, 0, MediaControlAction.PAUSE)
        val frame = MediaFrame(64, 64, 0, 0, 2, 2, ByteArray(16))
        val accepted = session.submitMediaFrame(objectId, 0, frame)
        val impl = session.mediaImpls.values.single()
        val snapshot = session.snapshot()
        accepted &&
            impl.state == MediaPlaybackState.PAUSED &&
            impl.previousState == null &&
            snapshot != null &&
            // Step 412: the landed frame switches
            // the face even though playback waits
            // PAUSED (submitMediaFrame's rule).
            snapshot.mediaPlayingFaces == setOf(7L to 0) &&
            session.mediaImpls.values.single().state ==
            MediaPlaybackState.PAUSED
    }
}
