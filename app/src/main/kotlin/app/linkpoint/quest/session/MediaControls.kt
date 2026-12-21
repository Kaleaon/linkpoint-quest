package app.linkpoint.quest.session

import app.linkpoint.core.scene.MediaEntry
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaImplState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlaybackState
import app.linkpoint.quest.render.MediaFaceKey
import app.linkpoint.quest.render.objectMediaEntryUrlOrNull

/**
 * M6 step 407 — media controls + first-click
 * (docs/M6-MEDIA-CONTROLS.md).
 *
 * Survey: the vendored trunk model already
 * pins the control contract
 * ([ObjectMediaPlayback] play/pause/start/
 * stop/seek + `firstClickShouldInteract`,
 * viewer cf58687) and the entry carries
 * `controls` (0 STANDARD, 1 MINI),
 * `first_click_interact`, `perms_interact`
 * and `perms_control` — but nothing in this
 * shell could pause, stop, seek, set volume
 * or deliver a first click: `focused` was
 * never set, `perms_control` never read,
 * and the decoder chunk would have had no
 * session entry point to report a wearer's
 * control tap or face click into. This file
 * is that entry point's pure half: the
 * decisions, with the session applying them
 * to the impl registry.
 *
 * Honesty rules, recorded not faked:
 * - PLAY never makes an impl PLAYING and
 *   never sets `hasSource` — only a decoded
 *   frame does that (step 404). PLAY on an
 *   idle/stopped impl loads its current (else
 *   effective entry) URL through the
 *   vendored `navigateTo`, exactly as an
 *   auto-play navigate does; PLAY on a paused
 *   impl resumes through the vendored
 *   `start`. The vendored `play` (init source
 *   + load + PLAYING in one) is the decoder
 *   chunk's to call when a source exists.
 * - PAUSE/STOP/SEEK go through the vendored
 *   helpers whole, including their
 *   no-source-yet memory: pause/start/seek
 *   with no source save `previousState`/
 *   `previousTime` for the decoder to resume
 *   on load. A pause saved before the first
 *   frame lands PAUSED, not PLAYING
 *   (`ViewerSession.submitMediaFrame`).
 * - Control actions gate on `perms_control`,
 *   clicks on `perms_interact`, both through
 *   the vendored PERM_* bit check (the bits
 *   are one layout, `llmediaentry.h:326-336`;
 *   the vendored helper is named for
 *   interact, the check is the same).
 *   Group membership still has no object
 *   group id to test (step 406), so callers
 *   pass false unless they know better —
 *   that can only refuse, never allow.
 * - Volume is viewer-local (no entry field
 *   carries it): clamped 0..1, NaN refused,
 *   default full. The default is this
 *   shell's choice, not a pinned viewer
 *   value, and no perms gate applies — it
 *   changes only what this wearer hears.
 * - A click the perms refuse takes no focus
 *   either; a permitted click always focuses
 *   its face (the session unfocuses the
 *   rest — one focused media face, the
 *   trunk's first-click model) and delivers
 *   the mouseDown only when the vendored
 *   `firstClickShouldInteract` allows.
 * - `controls` values other than 0/1 resolve
 *   STANDARD; which buttons each style draws
 *   is the panel chunk's, unpinned here.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One wearer control action on a media face. */
enum class MediaControlAction { PLAY, PAUSE, STOP, SEEK, VOLUME }

/** What one control action decided. */
enum class MediaControlOutcome {
    /** Applied to the impl; the decoder command is owed. */
    APPLIED,

    /** `perms_control` refuses this actor; impl untouched. */
    REFUSED_PERMS,

    /** Nothing to do in the impl's current state; impl untouched. */
    NOOP,

    /** PLAY with no URL anywhere to load; impl untouched. */
    NO_URL,

    /** A seek/volume value that cannot stand (NaN, negative seek). */
    INVALID_VALUE,
}

/** One control decision: the impl that now stands + the outcome. */
data class MediaControlDecision(
    val impl: MediaImplState,
    val outcome: MediaControlOutcome,
) {
    // The impl's addresses never ride a toString
    // (M6 step 514).
    override fun toString(): String =
        "MediaControlDecision(impl=<redacted>, " +
            "outcome=$outcome)"
}

/**
 * One owed decoder command (the session's
 * `mediaControlCommand` hook): the face, the
 * action, and its value — seek seconds for
 * SEEK, 0..1 for VOLUME, null otherwise.
 * The decoder chunk applies it to the live
 * source when one exists; until it lands
 * the impl state above is the whole effect.
 */
data class MediaControlCommand(
    val key: MediaFaceKey,
    val action: MediaControlAction,
    val value: Float? = null,
)

/** The entry's controls style (`LLMediaEntry` 0 STANDARD, 1 MINI). */
enum class MediaControlsStyle { STANDARD, MINI }

/** Resolve [MediaEntry.controls]; unknown values read STANDARD. */
fun mediaControlsStyle(entry: MediaEntry): MediaControlsStyle =
    if (entry.controls == 1) MediaControlsStyle.MINI
    else MediaControlsStyle.STANDARD

/** Default viewer-local media volume: full (this shell's choice, unpinned). */
const val MEDIA_VOLUME_DEFAULT: Float = 1f

/**
 * Clamp a viewer-local volume to 0..1, or
 * null when it cannot stand (NaN — a slider
 * that produced NaN must not silently mute
 * or blast).
 */
fun clampMediaVolume(volume: Float): Float? =
    if (volume.isNaN()) null else volume.coerceIn(0f, 1f)

/** One decoder-reported playback position (M6 step 419). */
data class MediaDecoderPosition(
    /** The URL the decoder stands on; a report for another URL is stale. */
    val url: String,
    val positionSeconds: Float,
    /** Null when the decoder does not know it (a live stream). */
    val durationSeconds: Float?,
) {
    // The decoder's address never rides a toString
    // (M6 step 514).
    override fun toString(): String =
        "MediaDecoderPosition(url=<redacted>, " +
            "positionSeconds=$positionSeconds, " +
            "durationSeconds=$durationSeconds)"
}

/**
 * Sanitize one platform position report
 * (M6 step 419 — docs/M6-MEDIA-SEEK.md):
 * a blank URL or a negative position
 * refuses whole; a non-positive duration
 * is unknown, not zero-length; a position
 * past a known duration clamps to it.
 * Only a decoder that reports position
 * (MediaPlayer VIDEO) ever produces one —
 * a WEB page has none and none is invented.
 */
fun mediaDecoderPosition(
    url: String,
    positionMs: Int,
    durationMs: Int,
): MediaDecoderPosition? {
    if (url.isBlank() || positionMs < 0) return null
    val duration = if (durationMs > 0) durationMs / 1000f else null
    val position = positionMs / 1000f
    return MediaDecoderPosition(
        url,
        if (duration != null) position.coerceAtMost(duration)
        else position,
        duration,
    )
}

/** One panel seek step (M6 step 419): ten seconds, this shell's choice. */
const val MEDIA_SEEK_STEP_SECONDS: Float = 10f

/**
 * The absolute target one relative seek
 * lands on (M6 step 419): [position]
 * moved by [deltaSeconds], clamped to
 * zero and to a known duration. A
 * non-finite or zero delta answers null.
 */
fun mediaSeekTarget(
    position: MediaDecoderPosition,
    deltaSeconds: Float,
): Float? {
    if (!deltaSeconds.isFinite() || deltaSeconds == 0f) return null
    var target = position.positionSeconds + deltaSeconds
    if (target < 0f) target = 0f
    position.durationSeconds?.let {
        if (target > it) target = it
    }
    return target
}

/** "0:42/1:30", or "0:42" with no known duration (M6 step 419). */
fun mediaPositionLabel(position: MediaDecoderPosition): String {
    fun clock(seconds: Float): String {
        val whole = seconds.toInt().coerceAtLeast(0)
        val mins = whole / 60
        val secs = whole % 60
        return "$mins:" + secs.toString().padStart(2, '0')
    }
    val at = clock(position.positionSeconds)
    val total = position.durationSeconds ?: return at
    return "$at/${clock(total)}"
}

/** One relative seek's answer (M6 step 419). */
data class MediaSeekDecision(
    /** The session outcome, null when no position stands to seek from. */
    val outcome: MediaControlOutcome?,
    /** The absolute target ordered, null when nothing was ordered. */
    val targetSeconds: Float?,
)

/**
 * The panel status line for one seek tap
 * (M6 step 419): APPLIED names the target
 * ordered, never a landing claimed before
 * the decoder reports the new position.
 */
fun mediaSeekStatusLine(
    faceIndex: Int,
    decision: MediaSeekDecision,
): String = when (decision.outcome) {
    null -> "FACE $faceIndex NO POSITION"
    MediaControlOutcome.APPLIED -> {
        val target = decision.targetSeconds
        if (target == null) {
            "FACE $faceIndex SEEKING"
        } else {
            "FACE $faceIndex SEEK " + mediaPositionLabel(
                MediaDecoderPosition("x", target, null),
            )
        }
    }
    MediaControlOutcome.REFUSED_PERMS ->
        "FACE $faceIndex NO CONTROL PERM"
    MediaControlOutcome.NO_URL ->
        "FACE $faceIndex NO MEDIA URL"
    MediaControlOutcome.INVALID_VALUE ->
        "FACE $faceIndex BAD VALUE"
    MediaControlOutcome.NOOP -> "FACE $faceIndex NO CHANGE"
}

/**
 * Decide one control [action] on [impl]
 * against the standing [entry]. SEEK reads
 * [seekSeconds] (finite, >= 0); VOLUME is
 * not decided here (viewer-local, see
 * [clampMediaVolume]) and answers NOOP so a
 * stray call changes nothing.
 */
fun decideMediaControl(
    entry: MediaEntry,
    impl: MediaImplState,
    action: MediaControlAction,
    seekSeconds: Float = 0f,
    isOwner: Boolean,
    isGroupMember: Boolean,
): MediaControlDecision {
    if (!ObjectMediaPlayback.permitsInteract(
            entry.permsControl, isOwner, isGroupMember,
        )
    ) {
        return MediaControlDecision(
            impl, MediaControlOutcome.REFUSED_PERMS,
        )
    }
    return when (action) {
        MediaControlAction.PLAY -> when (impl.state) {
            MediaPlaybackState.PLAYING, MediaPlaybackState.LOADING ->
                MediaControlDecision(impl, MediaControlOutcome.NOOP)
            MediaPlaybackState.PAUSED -> MediaControlDecision(
                // M6 step 409: a pause saved after
                // the decoder was ordered but
                // before its first frame
                // (needsNewTexture still standing)
                // resumes LOADING, never PLAYING —
                // only a frame makes PLAYING.
                if (impl.needsNewTexture) {
                    impl.copy(
                        state = MediaPlaybackState.LOADING,
                        previousState = null,
                    )
                } else {
                    ObjectMediaPlayback.start(impl)
                },
                MediaControlOutcome.APPLIED,
            )
            MediaPlaybackState.IDLE, MediaPlaybackState.STOPPED -> {
                val url = impl.currentUrl.ifEmpty {
                    ObjectMediaPlayback.effectiveUrl(entry)
                }
                if (url.isEmpty() ||
                    objectMediaEntryUrlOrNull(url) == null
                ) {
                    // No URL, or a refused entry URL
                    // (step 590): a manual PLAY loads
                    // no more than auto-play does.
                    MediaControlDecision(
                        impl, MediaControlOutcome.NO_URL,
                    )
                } else {
                    // Load, never fake playing: the
                    // first decoded frame is what
                    // makes PLAYING (step 404). A
                    // changed http URL drops a stale
                    // plugin so the HEAD probe
                    // re-arms, step 406's rule.
                    val plugin = ObjectMediaPlayback
                        .resolvePlugin(url, null)
                    var next = ObjectMediaPlayback
                        .navigateTo(impl, url, plugin)
                    if (plugin ==
                        ObjectMediaPlayback.MediaPlugin.UNKNOWN &&
                        url != impl.currentUrl &&
                        next.plugin !=
                        ObjectMediaPlayback.MediaPlugin.UNKNOWN
                    ) {
                        next = next.copy(
                            plugin = ObjectMediaPlayback
                                .MediaPlugin.UNKNOWN,
                            needsNewTexture = true,
                        )
                    }
                    MediaControlDecision(
                        next, MediaControlOutcome.APPLIED,
                    )
                }
            }
        }
        MediaControlAction.PAUSE -> when {
            impl.state == MediaPlaybackState.PAUSED ||
                impl.previousState ==
                MediaPlaybackState.PAUSED ->
                MediaControlDecision(impl, MediaControlOutcome.NOOP)
            impl.state == MediaPlaybackState.PLAYING ||
                impl.state == MediaPlaybackState.LOADING ->
                MediaControlDecision(
                    ObjectMediaPlayback.pause(impl),
                    MediaControlOutcome.APPLIED,
                )
            else ->
                MediaControlDecision(impl, MediaControlOutcome.NOOP)
        }
        MediaControlAction.STOP ->
            if (impl.state == MediaPlaybackState.IDLE ||
                impl.state == MediaPlaybackState.STOPPED
            ) {
                MediaControlDecision(impl, MediaControlOutcome.NOOP)
            } else {
                MediaControlDecision(
                    ObjectMediaPlayback.stop(impl),
                    MediaControlOutcome.APPLIED,
                )
            }
        MediaControlAction.SEEK ->
            if (!seekSeconds.isFinite() || seekSeconds < 0f) {
                MediaControlDecision(
                    impl, MediaControlOutcome.INVALID_VALUE,
                )
            } else {
                MediaControlDecision(
                    ObjectMediaPlayback.seek(impl, seekSeconds),
                    MediaControlOutcome.APPLIED,
                )
            }
        MediaControlAction.VOLUME ->
            MediaControlDecision(impl, MediaControlOutcome.NOOP)
    }
}

/** What one wearer click on a media face decided. */
enum class MediaClickOutcome {
    /** The mouseDown reaches the media (focused, or first-click allowed). */
    DELIVERED,

    /** The click only focused the face; the mouseDown is swallowed. */
    FOCUS_ONLY,

    /** `perms_interact` refuses this actor; no focus, no delivery. */
    REFUSED_PERMS,
}

/** One click decision: the impl that now stands + the outcome. */
data class MediaClickDecision(
    val impl: MediaImplState,
    val outcome: MediaClickOutcome,
) {
    // The impl's addresses never ride a toString
    // (M6 step 514).
    override fun toString(): String =
        "MediaClickDecision(impl=<redacted>, " +
            "outcome=$outcome)"
}

/**
 * Decide one wearer click on [impl]'s face
 * against the standing [entry]: refused
 * outright when `perms_interact` denies the
 * actor; otherwise the face takes focus and
 * the mouseDown delivers only when the
 * vendored first-click rule allows (already
 * focused, or the entry's
 * `first_click_interact` AND the shell's
 * [settingAllows] verdict both stand).
 */
fun decideMediaClick(
    entry: MediaEntry,
    impl: MediaImplState,
    settingAllows: Boolean,
    isOwner: Boolean,
    isGroupMember: Boolean,
): MediaClickDecision {
    if (!ObjectMediaPlayback.permitsInteract(
            entry.permsInteract, isOwner, isGroupMember,
        )
    ) {
        return MediaClickDecision(
            impl, MediaClickOutcome.REFUSED_PERMS,
        )
    }
    val deliver = ObjectMediaPlayback.firstClickShouldInteract(
        impl.focused, entry.firstClickInteract, settingAllows,
    )
    return MediaClickDecision(
        impl.copy(focused = true),
        if (deliver) MediaClickOutcome.DELIVERED
        else MediaClickOutcome.FOCUS_ONLY,
    )
}

/**
 * One media face as the controls panel
 * shows it (M6 step 417 —
 * docs/M6-MEDIA-CONTROLS-PANEL.md): the
 * face, its playback state, the entry's
 * controls style, the viewer-local volume
 * standing, and whether it holds focus or
 * stands failed. Built only for a face
 * whose entry AND impl both stand — a
 * face with an entry but no impl yet has
 * nothing to control, and the panel never
 * invents one.
 */
data class MediaFaceControls(
    val faceIndex: Int,
    val state: MediaPlaybackState,
    val style: MediaControlsStyle,
    val volume: Float,
    val focused: Boolean,
    val failed: Boolean,
    /** The decoder-reported position (M6 step 419), null when none stands. */
    val position: MediaDecoderPosition? = null,
    /**
     * The decoder-reported history (M6
     * step 422), null when none stands
     * (every VIDEO face, always) — the
     * BACK/FWD buttons draw only from
     * its can-go words.
     */
    val history: MediaDecoderHistory? = null,
) {
    // The position and history addresses never
    // ride a toString (M6 step 514).
    override fun toString(): String =
        "MediaFaceControls(faceIndex=$faceIndex, " +
            "state=$state, style=$style, " +
            "volume=$volume, focused=$focused, " +
            "failed=$failed, " +
            "position=" +
            "${if (position == null) null else "<redacted>"}, " +
            "history=" +
            "${if (history == null) null else "<redacted>"})"
}

/**
 * The control rows for one object (M6 step
 * 417): one per face whose entry and impl
 * both stand, in face order. [impls] and
 * [volumes] key by face index; a face
 * with no volume standing reads the full
 * default, [ViewerSession.mediaVolume]'s
 * rule.
 */
fun mediaFaceControls(
    entries: List<MediaEntry?>,
    impls: Map<Int, MediaImplState>,
    volumes: Map<Int, Float>,
    positions: Map<Int, MediaDecoderPosition> = emptyMap(),
    histories: Map<Int, MediaDecoderHistory> = emptyMap(),
): List<MediaFaceControls> =
    entries.mapIndexedNotNull { face, entry ->
        val impl = impls[face] ?: return@mapIndexedNotNull null
        if (entry == null) return@mapIndexedNotNull null
        MediaFaceControls(
            faceIndex = face,
            state = impl.state,
            style = mediaControlsStyle(entry),
            volume = volumes[face] ?: MEDIA_VOLUME_DEFAULT,
            focused = impl.focused,
            failed = impl.failed,
            // A position reported for another
            // URL is a replaced decoder's: it
            // never rides the new impl's row.
            position = positions[face]
                ?.takeIf { it.url == impl.currentUrl },
            // A history reported for another
            // URL is a replaced decoder's: it
            // never rides the new impl's row.
            history = histories[face]
                ?.takeIf { it.url == impl.currentUrl },
        )
    }

/** One volume step on the panel (M6 step 417): the audio rows' 0.1 tap. */
const val MEDIA_VOLUME_STEP: Float = 0.1f

/**
 * The volume one panel step lands on (M6
 * step 417): [current] moved by [steps]
 * whole [MEDIA_VOLUME_STEP]s, clamped
 * 0..1 through [clampMediaVolume] — a NaN
 * current answers null, never a guess.
 * Rounded to whole steps so repeated taps
 * land on clean tenths, not float dust.
 */
fun mediaVolumeStepped(current: Float, steps: Int): Float? {
    if (!current.isFinite()) return null
    // M6 step 571: the tenths rode Int —
    // a finite current past ~2.1e8 saturated
    // round().toInt() and a step up then
    // wrapped past Int.MAX_VALUE to a huge
    // negative, so stepping up silenced the
    // face; a huge step count wrapped the
    // same way from an ordinary current.
    // Tenths count in Long (Double past the
    // Float tenths range, where the landing
    // clamps by sign), so the clamp decides
    // the landing, never the wrap
    // (docs/M6-TENTHS-SATURATION.md).
    val scaled = current * 10f
    if (!scaled.isFinite() ||
        scaled >= 2147483648f || scaled <= -2147483648f
    ) {
        return clampMediaVolume(
            ((kotlin.math.round(current.toDouble() * 10.0) +
                steps) / 10.0).toFloat(),
        )
    }
    val tenths = kotlin.math.round(scaled).toLong() + steps
    return clampMediaVolume((tenths / 10.0).toFloat())
}

/**
 * The panel status line for one control
 * tap (M6 step 417): what the session
 * decided, in the panel's words. A null
 * outcome (disconnected, or the face left
 * under the open panel) reads MEDIA GONE —
 * never a success the session did not
 * report. PLAY applied reads LOADING /
 * RESUMING by the state it left, never
 * PLAYING: only a decoded frame makes
 * PLAYING (step 407's honesty rule).
 */
fun mediaControlStatusLine(
    faceIndex: Int,
    action: MediaControlAction,
    outcome: MediaControlOutcome?,
    stateBefore: MediaPlaybackState?,
): String = when (outcome) {
    null -> "FACE $faceIndex MEDIA GONE"
    MediaControlOutcome.REFUSED_PERMS ->
        "FACE $faceIndex NO CONTROL PERM"
    MediaControlOutcome.NO_URL ->
        "FACE $faceIndex NO MEDIA URL"
    MediaControlOutcome.INVALID_VALUE ->
        "FACE $faceIndex BAD VALUE"
    MediaControlOutcome.NOOP -> when (action) {
        MediaControlAction.PLAY ->
            "FACE $faceIndex ALREADY ${stateBefore?.name ?: "PLAYING"}"
        MediaControlAction.PAUSE ->
            "FACE $faceIndex NOT PLAYING"
        MediaControlAction.STOP ->
            "FACE $faceIndex ALREADY STOPPED"
        else -> "FACE $faceIndex NO CHANGE"
    }
    MediaControlOutcome.APPLIED -> when (action) {
        MediaControlAction.PLAY ->
            if (stateBefore == MediaPlaybackState.PAUSED) {
                "FACE $faceIndex RESUMING"
            } else {
                "FACE $faceIndex LOADING"
            }
        MediaControlAction.PAUSE -> "FACE $faceIndex PAUSED"
        MediaControlAction.STOP -> "FACE $faceIndex STOPPED"
        MediaControlAction.SEEK -> "FACE $faceIndex SEEKING"
        MediaControlAction.VOLUME -> "FACE $faceIndex VOLUME SET"
    }
}

/** The panel status line for one volume step (M6 step 417). */
fun mediaVolumeStatusLine(faceIndex: Int, volume: Float?): String =
    if (volume == null) {
        "FACE $faceIndex MEDIA GONE"
    } else {
        "FACE $faceIndex VOLUME ${(volume * 100f).toInt()}%"
    }
