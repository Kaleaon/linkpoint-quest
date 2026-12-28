package app.linkpoint.quest.audio

/**
 * M6 step 917 — the world-sound lifecycle
 * gate, pure decision half
 * (docs/M6-WORLD-SOUND-LIFECYCLE.md).
 *
 * Steps 915/916 gated parcel music/media
 * and the object-media decoders on the
 * activity foreground; the SoundPool
 * backend behind the inventory preview
 * (step 181, channel 0) and the world
 * sounds (step 182, channels 1+) still
 * played through an activity pause. The
 * scene tick is frame-driven and stops
 * with the frame loop, but a stream the
 * pool already started does not: a
 * looping attached sound (loop = -1)
 * sounds forever to an empty headset,
 * a one-shot preview/world sound plays
 * out, and the pool's async load-complete
 * can start a waiting channel while
 * backgrounded. Nothing paused any of it.
 *
 * The gate is per-stream, deliberately
 * not SoundPool.autoPause/autoResume:
 * autoResume restarts every stream
 * autoPause paused, including a one-shot
 * whose finish timer fired while paused
 * and whose channel the scene already
 * freed — an orphan nobody stops. The
 * gate instead claims each channel it
 * silences (a sounding stream is paused
 * in place; a channel still waiting for
 * its sample is claimed so its load
 * completing, or a play ordered, while
 * backgrounded defers instead of
 * sounding) and the foreground return
 * resumes/starts only what the gate
 * claimed. A commanded stop while
 * backgrounded removes the channel
 * whole, so the return never restarts
 * it; a one-shot that finished before
 * the pause is likewise gone and never
 * restarted. The one-shot finish timer
 * is suspended with its stream and
 * re-posted with the remaining time, so
 * a paused preview is not reported
 * finished under the gate.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** What one sound channel does on a foreground change. */
enum class SoundLifecycle {
    /** Leave the channel as it stands. */
    HOLD,

    /** Pause the sounding stream; the gate claims it. */
    PAUSE_STREAM,

    /** Resume the stream the gate paused. */
    RESUME_STREAM,

    /** Claim a waiting channel so its start defers. */
    DEFER_START,

    /** Start a deferred channel the gate claimed. */
    START_DEFERRED,
}

/**
 * One channel's answer to the activity
 * moving to [foreground]: backgrounding
 * pauses a sounding stream and claims a
 * channel still waiting for its sample
 * ([waitingForSample], no stream yet);
 * foregrounding resumes a gate-paused
 * stream and starts a gate-claimed
 * waiting channel. A channel the gate
 * does not claim — already claimed,
 * finished and removed, or never
 * started — holds either way, so a
 * return restarts nothing it did not
 * silence.
 */
fun soundLifecycle(
    foreground: Boolean,
    streamStarted: Boolean,
    gatePaused: Boolean,
    waitingForSample: Boolean,
): SoundLifecycle = when {
    !foreground -> when {
        gatePaused -> SoundLifecycle.HOLD
        streamStarted -> SoundLifecycle.PAUSE_STREAM
        waitingForSample -> SoundLifecycle.DEFER_START
        else -> SoundLifecycle.HOLD
    }
    !gatePaused -> SoundLifecycle.HOLD
    streamStarted -> SoundLifecycle.RESUME_STREAM
    waitingForSample -> SoundLifecycle.START_DEFERRED
    else -> SoundLifecycle.HOLD
}

/** The gate's claim after [action] runs. */
fun soundLifecycleGatePausedAfter(
    action: SoundLifecycle,
    gatePaused: Boolean,
): Boolean = when (action) {
    SoundLifecycle.PAUSE_STREAM,
    SoundLifecycle.DEFER_START -> true
    SoundLifecycle.RESUME_STREAM,
    SoundLifecycle.START_DEFERRED -> false
    SoundLifecycle.HOLD -> gatePaused
}

/**
 * Whether a start may sound now: a play
 * ordered, or a sample load completing,
 * while backgrounded defers under the
 * gate instead of sounding to an empty
 * headset; the foreground return starts
 * it (a loop then loops, a one-shot
 * plays whole — its finish timer starts
 * with it, never before).
 */
fun soundStartAllowed(foreground: Boolean): Boolean =
    foreground

/**
 * A one-shot's finish time left when the
 * gate suspends its timer at [nowMs]
 * against the [deadlineMs] it was posted
 * for — never negative: a stream paused
 * at its very end finishes on the return,
 * it does not gain time.
 */
fun soundFinishRemainingMs(
    deadlineMs: Long,
    nowMs: Long,
): Long = maxOf(0L, deadlineMs - nowMs)

/**
 * Whether a lifecycle change reaches the
 * backend at all: only once the lazy
 * backend exists — a cold start's first
 * onResume (or a pause before any sound)
 * must not create it just to gate
 * nothing, step 915's rule.
 */
fun soundLifecycleApply(
    backendStarted: Boolean,
): Boolean = backendStarted
