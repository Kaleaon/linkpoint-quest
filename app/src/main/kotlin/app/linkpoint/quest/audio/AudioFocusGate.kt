package app.linkpoint.quest.audio

/**
 * M6 step 918 — the parcel-stream audio
 * focus gate, pure decision half
 * (docs/M6-AUDIO-FOCUS.md).
 *
 * Steps 915-917 gated every sounding
 * surface on the activity foreground,
 * but nothing in the shell ever asked
 * Android for audio focus: no
 * AudioManager, no focus request, no
 * listener. Parcel music/media (the
 * long-form streams) therefore played
 * over whatever else took the headset's
 * audio — a shell overlay, another app,
 * a call — and nothing ducked or paused
 * it, and other apps got no signal to
 * yield to it either.
 *
 * The gate is the platform contract for
 * music: request AUDIOFOCUS_GAIN while
 * a parcel stream is wanted in the
 * foreground, duck on
 * LOSS_TRANSIENT_CAN_DUCK, pause on
 * LOSS_TRANSIENT (resume on GAIN),
 * pause and release on permanent LOSS
 * (the latch stands until the streams
 * stop being wanted — music off,
 * disconnect, background — so a parcel
 * event cannot restart music over the
 * app that took focus for good). A
 * denied/delayed request pauses the
 * same way until the delayed GAIN.
 * The change codes mirror AudioManager's
 * so this half stays pure and the
 * harness needs no Android.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** AudioManager.AUDIOFOCUS_GAIN. */
const val AUDIO_FOCUS_GAIN: Int = 1

/** AudioManager.AUDIOFOCUS_LOSS. */
const val AUDIO_FOCUS_LOSS: Int = -1

/** AudioManager.AUDIOFOCUS_LOSS_TRANSIENT. */
const val AUDIO_FOCUS_LOSS_TRANSIENT: Int = -2

/** AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK. */
const val AUDIO_FOCUS_LOSS_TRANSIENT_CAN_DUCK: Int = -3

/** The ducked fraction of the wearer's music volume. */
const val AUDIO_FOCUS_DUCK_FACTOR: Float = 0.2f

/** What the parcel streams do on a focus change. */
enum class AudioFocusAction {
    /** Leave the streams as they stand. */
    HOLD,

    /** Lower to the duck factor; keep playing. */
    DUCK,

    /** Restore the wearer's volume. */
    UNDUCK,

    /** Silence; a later GAIN resumes. */
    PAUSE,

    /** Silence and abandon the request; no GAIN is owed. */
    PAUSE_AND_RELEASE,

    /** Sound again after a focus pause. */
    RESUME,
}

/**
 * One focus change's answer, given the
 * gate's standing [ducked] / [paused]
 * claims. A duck offer while paused is
 * already silent, so it holds; a gain
 * unducks only what the gate ducked and
 * resumes only what it paused, so a
 * stream the wearer stopped under a
 * focus loss is never restarted by it.
 * Unknown codes hold.
 */
fun audioFocusAction(
    change: Int,
    ducked: Boolean,
    paused: Boolean,
): AudioFocusAction = when (change) {
    AUDIO_FOCUS_LOSS_TRANSIENT_CAN_DUCK ->
        if (paused || ducked) {
            AudioFocusAction.HOLD
        } else {
            AudioFocusAction.DUCK
        }
    AUDIO_FOCUS_LOSS_TRANSIENT ->
        if (paused) {
            AudioFocusAction.HOLD
        } else {
            AudioFocusAction.PAUSE
        }
    AUDIO_FOCUS_LOSS ->
        if (paused) {
            AudioFocusAction.HOLD
        } else {
            AudioFocusAction.PAUSE_AND_RELEASE
        }
    AUDIO_FOCUS_GAIN -> when {
        paused -> AudioFocusAction.RESUME
        ducked -> AudioFocusAction.UNDUCK
        else -> AudioFocusAction.HOLD
    }
    else -> AudioFocusAction.HOLD
}

/** The duck claim after [action] runs. */
fun audioFocusDuckedAfter(
    action: AudioFocusAction,
    ducked: Boolean,
): Boolean = when (action) {
    AudioFocusAction.DUCK -> true
    AudioFocusAction.UNDUCK,
    AudioFocusAction.PAUSE,
    AudioFocusAction.PAUSE_AND_RELEASE,
    AudioFocusAction.RESUME -> false
    AudioFocusAction.HOLD -> ducked
}

/** The pause claim after [action] runs. */
fun audioFocusPausedAfter(
    action: AudioFocusAction,
    paused: Boolean,
): Boolean = when (action) {
    AudioFocusAction.PAUSE,
    AudioFocusAction.PAUSE_AND_RELEASE -> true
    AudioFocusAction.RESUME -> false
    AudioFocusAction.DUCK,
    AudioFocusAction.UNDUCK,
    AudioFocusAction.HOLD -> paused
}

/**
 * Whether the focus request stands
 * after [action]: a permanent loss
 * abandons it (no GAIN callback is
 * owed), every other action keeps the
 * request the shell already holds.
 */
fun audioFocusHeldAfter(
    action: AudioFocusAction,
    held: Boolean,
): Boolean = when (action) {
    AudioFocusAction.PAUSE_AND_RELEASE -> false
    else -> held
}

/**
 * Whether a parcel stream wants focus
 * at all: connected, music on, in the
 * foreground, and the parcel actually
 * carries audio (a music address or a
 * media impl). Not wanted abandons the
 * request and clears both claims, so
 * toggling music off and on, a fresh
 * login, or a return from the
 * background asks afresh — and a cold
 * start, with nothing wanted, requests
 * nothing.
 */
fun audioFocusWanted(
    connected: Boolean,
    musicOn: Boolean,
    foreground: Boolean,
    hasParcelAudio: Boolean,
): Boolean =
    connected && musicOn && foreground && hasParcelAudio

/**
 * Whether a non-parcel surface wants
 * focus on its own (M6 step 920 —
 * docs/M6-AUDIO-FOCUS-STANDALONE.md):
 * a looping world sound or a sounding
 * object-media decoder, connected and
 * in the foreground. Both are
 * long-form, indefinite surfaces, so
 * they ask with the same
 * AUDIOFOCUS_GAIN the parcel streams
 * use; one-shot world sounds and the
 * sound preview are transient and
 * deliberately do not ask — a chirp
 * must not pause another app's music
 * (they still duck/pause under the
 * gate when something else holds it).
 * The parcel music toggle does not
 * gate this: it is the parcel
 * streams' word, not the world's.
 */
fun audioFocusStandaloneWanted(
    connected: Boolean,
    foreground: Boolean,
    loopingSound: Boolean,
    soundingMedia: Boolean,
): Boolean =
    connected && foreground &&
        (loopingSound || soundingMedia)

/**
 * Whether any surface wants the one
 * standing focus request: the parcel
 * streams (step 918) or a standalone
 * surface (step 920). One request,
 * one listener, one pair of claims —
 * the holder is whichever surface is
 * sounding, and the request is
 * abandoned only when none is.
 */
fun audioFocusAnyWanted(
    parcelWanted: Boolean,
    standaloneWanted: Boolean,
): Boolean = parcelWanted || standaloneWanted

/**
 * Whether one SoundPool channel is
 * focus-worthy on its own: looping
 * (indefinite) and commanded audible
 * on at least one side. A one-shot —
 * world trigger or preview — never
 * is, however loud.
 */
fun audioFocusLoopingSoundWorthy(
    loop: Boolean,
    left: Float,
    right: Float,
): Boolean = loop && (left > 0f || right > 0f)

/**
 * Whether one object-media decoder
 * counts as sounding for focus: not
 * commanded paused, not ended, and
 * not commanded to zero volume. A
 * null [commandedVolume] is the
 * decoder's own default (WEB has no
 * volume word at all) and counts as
 * sounding — a page may carry audio
 * the shell cannot measure, and
 * asking is the honest side. The
 * gate's own pause claim is not read
 * here: a decoder the focus gate
 * silenced still wants the request
 * held, or abandoning would clear
 * the claim and restart it over the
 * app that took focus.
 */
fun audioFocusMediaSounding(
    commandedPaused: Boolean,
    ended: Boolean,
    commandedVolume: Float?,
): Boolean =
    !commandedPaused && !ended &&
        (commandedVolume == null ||
            commandedVolume > 0f)

/**
 * Whether a non-parcel sounding surface
 * (M6 step 919 — world sound/preview,
 * object-media decoders) may sound at
 * all: the step-916/917 lifecycle gate
 * and this focus gate are one combined
 * gate, open only in the foreground
 * with no focus pause claimed. Either
 * closing silences; both must clear
 * before anything the gate claimed
 * resumes, so a focus gain while
 * backgrounded (or a foreground return
 * under a focus pause) restarts
 * nothing.
 */
fun audioFocusGateOpen(
    foreground: Boolean,
    focusPaused: Boolean,
): Boolean = foreground && !focusPaused

/**
 * The volume a stream sounds at: the
 * wearer's [volume] clamped to 0..1,
 * scaled by the duck factor while the
 * gate ducks. Zero stays zero — ducking
 * never makes a silent stream sound.
 */
fun audioFocusVolume(
    volume: Float,
    ducked: Boolean,
): Float {
    val clamped = volume.coerceIn(0f, 1f)
    return if (ducked) {
        clamped * AUDIO_FOCUS_DUCK_FACTOR
    } else {
        clamped
    }
}
