package app.linkpoint.quest.session

import app.linkpoint.core.model.MediaPlayback
import app.linkpoint.core.model.MediaState
import app.linkpoint.core.model.ParcelMedia
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaImplState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlaybackState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlugin
import app.linkpoint.core.scene.SimObject
import app.linkpoint.quest.render.MediaFaceKey
import app.linkpoint.quest.xr.ParcelVideoState
import app.linkpoint.quest.xr.UserMediaControl
import app.linkpoint.quest.xr.mediaWantedByControl
import app.linkpoint.quest.xr.parcelMediaPlugin
import app.linkpoint.quest.xr.parcelVideoMedia
import java.util.UUID

/**
 * M6 step 412 — the parcel video caller
 * (docs/M6-PARCEL-VIDEO.md).
 *
 * Parcel media that is not audio-only used to read
 * VIDEO - NOT PLAYED: the parcel music player
 * sounds audio, and nothing fed the step-410
 * decoder source the parcel's video/page. This
 * file is the pure decision half of that caller:
 * the parcel media stands as ONE impl in the
 * session's media registry under [PARCEL_MEDIA_KEY]
 * (a synthetic key — parcel media is not an object
 * face; face index -1 can never be one), so the
 * step-409 decoder manager, the step-405 HEAD
 * probe, the frame seam, and the bounded failure
 * retry all serve it unchanged. Its
 * `mediaTextureId` is the parcel media's own
 * [ParcelMedia.mediaId] — the texture the media
 * replaces — so decoded frames upload under that
 * id and faces whose TextureEntry texture is that
 * id switch to them ([parcelMediaFaces]).
 *
 * Honesty rules, recorded not faked:
 * - Audio-only parcel media never stands here:
 *   the parcel music player owns it (no
 *   double-play). [parcelVideoMedia] is the one
 *   candidate rule, shared with the MEDIA row.
 * - Starting a decoder never makes the impl
 *   PLAYING and never switches a face: LOADING
 *   until a real frame lands through
 *   `ViewerSession.submitMediaFrame`, exactly the
 *   object-media rule. A pause wanted before the
 *   first frame rides `previousState` (the
 *   vendored no-source memory), so the decoder
 *   starts paused and the first frame lands
 *   PAUSED, face switched, playback waiting.
 * - The simulator's playback state and the
 *   wearer's [UserMediaControl] decide wanting,
 *   the same rule the audio plan reads; the music
 *   toggle gates parcel media whole in this shell
 *   (the audio plan's rule — whether the official
 *   viewer separates parcel video from the music
 *   toggle is not pinned in the vendored code).
 * - A failed impl (retry budget out) stands
 *   FAILED until the media moves or the wearer
 *   presses PLAY ([restartFailed]) — the step-409
 *   retirement rule, not a silent retry loop.
 * - URLs are user content: nothing here logs.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * The parcel impl's registry key: a synthetic
 * object id no simulator object carries, face
 * index -1 (no real face is negative). Decoder
 * commands, frames, failures, and HEAD-probe
 * answers for parcel media all ride this key.
 */
val PARCEL_MEDIA_KEY: MediaFaceKey =
    MediaFaceKey(UUID(0L, 412L), -1)

/**
 * M6 step 482 — a parcel video seek
 * to zero is due (docs/M6-PARCEL-
 * VIDEO-SEEK-TO-ZERO.md), the twin
 * of step 481's audio rule. The
 * session's seek gate required a
 * commanded time past zero, while
 * the command table clamps TIME at
 * zero and STOP resets the time to
 * zero, so a TIME to the start, or
 * STOP after a nonzero TIME, asked
 * for a rewind that never reached
 * the decoder — yet the seek clock
 * still advanced to zero, so it was
 * never re-asked and the video
 * played on (or resumed on PLAY)
 * from where it stood. The pure
 * rule: a nonzero time is due when
 * distinct from the last asked, as
 * before; zero is due only on the
 * same stream (same address) whose
 * clock last stood nonzero — the
 * stream asked away from the start
 * is the one asked back. A fresh
 * stream at zero (clock NaN, or a
 * new address) already stands at
 * the start, and zero asked twice
 * is asked once, so those seek
 * nothing. Negative and NaN times
 * are never due. Nothing is sent
 * to the sim.
 */
fun parcelVideoSeekDue(
    streamStands: Boolean,
    timeSeconds: Float,
    lastSeekSeconds: Float,
    sameStream: Boolean = true,
    stopRewind: Boolean = false,
): Boolean = streamStands && when {
    // M6 step 483: a new address at
    // the same commanded time is a
    // fresh decoder standing at the
    // beginning — due like any other
    // distinct time (docs/M6-PARCEL-
    // VIDEO-SEEK-REOPENED.md).
    timeSeconds > 0f ->
        !sameStream ||
            timeSeconds != lastSeekSeconds
    timeSeconds == 0f ->
        sameStream && (lastSeekSeconds > 0f ||
            // M6 step 484: the STOP
            // transition after playing
            // from a commanded zero is
            // the rewind ask, the audio
            // rule's twin; a fresh
            // decoder (clock NaN) already
            // stands at zero
            // (docs/M6-PARCEL-MEDIA-STOP-REWIND.md).
            (stopRewind && lastSeekSeconds == 0f))
    else -> false
}

/**
 * M6 step 483 — a reopened parcel
 * video stream is asked its
 * position again (docs/M6-PARCEL-
 * VIDEO-SEEK-REOPENED.md), the
 * twins steps 479–480 closed for
 * audio. The session asked — and
 * advanced its seek clock —
 * whether or not a video stream
 * stood: music off, disconnected,
 * or no candidate drops the impl
 * and releases the decoder, so a
 * position commanded then reached
 * no decoder, and the unchanged
 * position was never re-asked when
 * the stream returned — the fresh
 * decoder started from the
 * beginning, out of step with the
 * parcel, until a new time was
 * commanded. The pure rules mirror
 * audio's: a seek is due only
 * while the stream stands
 * (connected, music on, a video
 * candidate present — the same
 * condition that stands the impl),
 * and the clock resets to its
 * first-standing NaN whenever no
 * stream stands, so the returning
 * stream is asked whatever time
 * then stands. A stream standing
 * throughout still asks each
 * position once. Nothing is sent
 * to the sim.
 */
fun parcelVideoSeekClock(
    streamStands: Boolean,
    timeSeconds: Float,
): Float = if (streamStands) timeSeconds else Float.NaN

/**
 * Step the standing parcel impl over the parcel
 * feed. Returns the impl that stands now, or null
 * when no candidate stands (no media, audio-only,
 * no screen, music off, disconnected — the caller
 * folds those into [media]/[musicOn] before
 * asking; a null answer stops the decoder through
 * the manager's reconcile, faces revert).
 *
 * [previous] is the impl standing from the last
 * snapshot: a frame already landed (PLAYING /
 * PAUSED with the texture created), a resolved
 * plugin from the HEAD probe, a saved seek, and a
 * failure retirement all survive while the media
 * (URL + media id) stands; a media move starts a
 * fresh impl. [seekSeconds] is a simulator TIME
 * seek not yet carried (null when none is due);
 * it rides `previousTime` so a decoder that has
 * not started yet seeks on load, while a live one
 * is seeked by the session directly.
 */
fun stepParcelMediaImpl(
    previous: MediaImplState?,
    media: ParcelMedia?,
    playback: MediaPlayback,
    control: UserMediaControl,
    musicOn: Boolean,
    seekSeconds: Float? = null,
    restartFailed: Boolean = false,
): MediaImplState? {
    val candidate = parcelVideoMedia(media) ?: return null
    if (!musicOn) return null
    val mediaId = candidate.mediaId ?: return null
    val standing = previous?.takeIf {
        it.mediaTextureId == mediaId &&
            it.currentUrl == candidate.url
    }
    if (standing != null && standing.failed && !restartFailed) {
        return standing
    }
    val wantedPlaying = mediaWantedByControl(
        control, playback.state == MediaState.PLAYING,
    )
    val wantedPaused = !wantedPlaying &&
        (control == UserMediaControl.PAUSE ||
            (control == UserMediaControl.FOLLOW &&
                playback.state == MediaState.PAUSED))
    val declaredPlugin = parcelMediaPlugin(candidate)
    // A HEAD-probe answer survives while the media
    // stands; a declared type outranks it (the
    // parcel moved its type under the same URL).
    val plugin = when {
        declaredPlugin != MediaPlugin.UNKNOWN -> declaredPlugin
        standing != null -> standing.plugin
        else -> MediaPlugin.UNKNOWN
    }
    val (textureWidth, textureHeight) =
        ObjectMediaPlayback.resolveTextureSize(
            candidate.width, candidate.height, 0, 0,
            lowPriority = false,
        )
    val frameLanded = standing != null &&
        !standing.needsNewTexture &&
        (standing.state == MediaPlaybackState.PLAYING ||
            standing.state == MediaPlaybackState.PAUSED)
    val state = when {
        wantedPlaying ->
            if (frameLanded) {
                MediaPlaybackState.PLAYING
            } else {
                MediaPlaybackState.LOADING
            }
        wantedPaused ->
            if (frameLanded) {
                MediaPlaybackState.PAUSED
            } else {
                MediaPlaybackState.LOADING
            }
        else -> MediaPlaybackState.STOPPED
    }
    return MediaImplState(
        objectId = PARCEL_MEDIA_KEY.objectId,
        faceIndex = PARCEL_MEDIA_KEY.faceIndex,
        mediaTextureId = mediaId,
        homeUrl = candidate.url,
        currentUrl = candidate.url,
        state = state,
        previousState = if (
            wantedPaused && !frameLanded
        ) {
            MediaPlaybackState.PAUSED
        } else {
            null
        },
        previousTime = seekSeconds
            ?: standing?.previousTime ?: 0f,
        autoLoop = playback.loop || candidate.loop,
        widthPx = candidate.width,
        heightPx = candidate.height,
        textureWidth = textureWidth,
        textureHeight = textureHeight,
        plugin = plugin,
        hasSource = standing?.hasSource ?: false,
        needsNewTexture = standing?.needsNewTexture ?: true,
        // M6 step 413: focus survives the step
        // while the switched frame stands
        // (PLAYING, or PAUSED keeping it);
        // loading / stopped / failed drops it,
        // so a later page never inherits a
        // focus the wearer gave an earlier one.
        focused = standing?.focused == true &&
            frameLanded &&
            (wantedPlaying || wantedPaused),
        failed = false,
        backgroundColorArgb = standing?.backgroundColorArgb
            ?: 0xFFFFFFFF.toInt(),
    )
}

/**
 * The MEDIA row's parcel-video state for the
 * standing [impl] (null = no candidate stands).
 * PLAYING only once a frame has landed — the impl
 * state itself carries that, so the row can never
 * claim playback the decoder has not produced.
 */
fun parcelVideoStateOf(
    impl: MediaImplState?,
): ParcelVideoState = when {
    impl == null -> ParcelVideoState.NONE
    impl.failed -> ParcelVideoState.FAILED
    impl.state == MediaPlaybackState.PLAYING ->
        ParcelVideoState.PLAYING
    impl.state == MediaPlaybackState.PAUSED ->
        ParcelVideoState.PAUSED
    impl.state == MediaPlaybackState.LOADING ->
        ParcelVideoState.LOADING
    else -> ParcelVideoState.STOPPED
}

/**
 * Whether the parcel impl's faces show the media
 * texture: a frame has landed (PLAYING, or PAUSED
 * with the texture created — pause keeps the last
 * frame on the face, the object-media rule).
 * LOADING / STOPPED / FAILED faces keep their own
 * TextureEntry texture (the placeholder the media
 * id names as an asset).
 */
fun parcelMediaFaceSwitched(impl: MediaImplState?): Boolean =
    impl != null && !impl.failed &&
        (impl.state == MediaPlaybackState.PLAYING ||
            (impl.state == MediaPlaybackState.PAUSED &&
                !impl.needsNewTexture))

/**
 * The faces parcel media replaces: every non-avatar
 * object's faces whose TextureEntry texture is
 * [mediaId], as (local id, face index) — the
 * playing-faces shape the scene switches on. An
 * explicit face names itself; a default texture
 * equal to [mediaId] covers every face the
 * geometry may draw, answered as the whole
 * TextureEntry face range (0..31 — indices past an
 * object's real faces switch nothing). Whether the
 * official viewer also replaces material BASE_COLOR
 * slots naming the media id is not pinned in the
 * vendored code; the TextureEntry texture is the
 * documented replacement surface
 * ([ParcelMedia.mediaId]) and the one read here.
 */
fun parcelMediaFaces(
    objects: List<SimObject>,
    mediaId: UUID,
): Set<Pair<Long, Int>> {
    val faces = HashSet<Pair<Long, Int>>()
    for (o in objects) {
        if (o.isAvatar) continue
        val te = o.textures ?: continue
        if (te.default.textureId == mediaId) {
            for (face in 0..31) faces += o.localId to face
        }
        for (face in te.explicitFaces) {
            if (te.face(face).textureId == mediaId) {
                faces += o.localId to face
            }
        }
    }
    return faces
}

/**
 * M6 step 413 — parcel-page click delivery
 * (docs/M6-PARCEL-MEDIA-CLICK.md).
 *
 * Step 412 stood the parcel page as one impl
 * under [PARCEL_MEDIA_KEY] and switched faces
 * whose TextureEntry texture is the media id,
 * but a click on such a face decided nothing:
 * `clickMedia` looks up an object-media entry
 * the parcel screen prim does not carry. The
 * grab hit already names the struck object,
 * face, and TE-transformed st, so the parcel
 * impl is reachable from it — the face's TE
 * texture is the media id exactly when
 * [parcelMediaFaces] switches that face.
 *
 * Honesty rules, recorded not faked:
 * - Only a live page takes a click: plugin
 *   WEB, state PLAYING, face switched (a real
 *   frame landed). LOADING (placeholder still
 *   showing), PAUSED (the step-411 source
 *   drops clicks into a frozen page), STOPPED,
 *   FAILED, and VIDEO (no page) answer null —
 *   the tap is not consumed and the inspector
 *   path stands, never a click claimed into a
 *   page that cannot receive it.
 * - Parcel media carries no MediaEntry, so
 *   there is no perms_interact to gate on and
 *   no first_click_interact to read; neither
 *   is invented. The shell's recorded choice
 *   mirrors the object rule's conservative
 *   half: the first click focuses the parcel
 *   page (one focused media surface at a
 *   time, the step-407 invariant) and only a
 *   click on the already-focused page
 *   delivers. Whether the official viewer
 *   makes parcel pages clickable at all is
 *   not pinned in the vendored code.
 * - Delivery itself is step 411's unchanged:
 *   the session forwards a [MediaClickDelivery]
 *   under [PARCEL_MEDIA_KEY] through the same
 *   hook, and the Android source's guards
 *   (standing WEB decoder, URL pinned, page
 *   finished, not paused) apply as they stand.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** One decided parcel-page click. */
enum class ParcelMediaClickOutcome {
    /** The mouseDown reaches the parcel page. */
    DELIVERED,
    /** The click only focused the parcel page. */
    FOCUS_ONLY,
}

/** The parcel impl after a click + its outcome. */
data class ParcelMediaClickDecision(
    val impl: MediaImplState,
    val outcome: ParcelMediaClickOutcome,
) {
    // The parcel media impl and its addresses never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "ParcelMediaClickDecision(impl=<redacted>, " +
            "outcome=$outcome)"
}

/**
 * Decide one wearer click on a face whose
 * TextureEntry texture is [faceTextureId]
 * against the standing parcel [impl], or null
 * when the click is not the parcel page's to
 * take (not a parcel face, or no live page
 * stands behind it).
 */
fun decideParcelMediaClick(
    impl: MediaImplState?,
    faceTextureId: UUID?,
): ParcelMediaClickDecision? {
    if (impl == null || faceTextureId == null) return null
    if (faceTextureId != impl.mediaTextureId) return null
    if (impl.plugin != MediaPlugin.WEB) return null
    if (impl.state != MediaPlaybackState.PLAYING) return null
    if (!parcelMediaFaceSwitched(impl)) return null
    return ParcelMediaClickDecision(
        impl.copy(focused = true),
        if (impl.focused) {
            ParcelMediaClickOutcome.DELIVERED
        } else {
            ParcelMediaClickOutcome.FOCUS_ONLY
        },
    )
}
