package app.linkpoint.quest.audio

/**
 * M6 step 922 — the audio
 * becoming-noisy contract, pure
 * decision half
 * (docs/M6-AUDIO-BECOMING-NOISY.md).
 *
 * Steps 915-920 gated every sounding
 * surface on the activity foreground
 * and on Android audio focus, but
 * nothing listened for
 * ACTION_AUDIO_BECOMING_NOISY: wired
 * headphones unplugged or a Bluetooth
 * headset dropping mid-stream routed
 * parcel music, looping world sounds
 * and sounding media prims straight
 * to the Quest's built-in speakers at
 * headphone volume, and kept them
 * there. The platform contract for
 * long-form audio is pause, and no
 * auto-resume on replug — the route
 * changed under the wearer, and only
 * the wearer's own audio action
 * (a sound-settings change, the
 * media row) or a fresh region/login
 * says the speakers may sound again.
 *
 * The latch is its own claim, beside
 * the focus gate's, not folded into
 * it: a focus GAIN resumes only what
 * focus paused, so it must never
 * clear a noisy pause the wearer
 * never approved resuming. The two
 * claims meet in one effective pause
 * the surfaces read. While latched
 * nothing wants focus either — a
 * silent viewer must not keep other
 * apps ducked — so the standing
 * request abandons and re-asks when
 * the latch clears.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** What the shell does on becoming-noisy. */
enum class BecomingNoisyAction {
    /** Leave the surfaces as they stand. */
    HOLD,

    /** Silence and latch; no auto-resume. */
    LATCH_PAUSE,
}

/**
 * Whether anything long-form is
 * sounding (or standing to sound)
 * when the route drops: a surface
 * wants the standing focus request
 * (parcel streams, a looping world
 * sound, a sounding media prim —
 * steps 918-920, ducked or
 * focus-paused included: the route
 * changed under a pause too, and a
 * later focus GAIN must not restart
 * audio onto speakers the wearer
 * never approved), or the wearer's
 * sound preview is loading/playing.
 * A lone one-shot world sound is
 * transient and deliberately not
 * counted — it finishes on the new
 * route, and a chirp must not latch
 * the parcel music silent.
 */
fun becomingNoisySounding(
    focusWanted: Boolean,
    previewActive: Boolean,
): Boolean = focusWanted || previewActive

/**
 * One becoming-noisy event's answer.
 * Only sounding audio latches: an
 * unplug with nothing playing holds,
 * so music the wearer walks into
 * later starts on the speakers the
 * way it always would have. A second
 * event under a standing latch holds
 * — already silent, already the
 * wearer's to clear.
 */
fun becomingNoisyAction(
    sounding: Boolean,
    latched: Boolean,
): BecomingNoisyAction =
    if (sounding && !latched) {
        BecomingNoisyAction.LATCH_PAUSE
    } else {
        BecomingNoisyAction.HOLD
    }

/**
 * The one pause claim the sounding
 * surfaces read: the focus gate's
 * pause (steps 918-920) or the
 * becoming-noisy latch, either
 * silences, and both must clear
 * before anything the gate claimed
 * resumes. A focus GAIN clearing
 * [focusPaused] under a standing
 * latch therefore restarts nothing.
 */
fun audioEffectivePaused(
    focusPaused: Boolean,
    noisyLatched: Boolean,
): Boolean = focusPaused || noisyLatched
