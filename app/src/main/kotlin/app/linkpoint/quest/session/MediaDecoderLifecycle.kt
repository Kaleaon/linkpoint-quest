package app.linkpoint.quest.session

/**
 * M6 step 916 — the object-media decoder
 * lifecycle gate, pure decision half
 * (docs/M6-MEDIA-DECODER-LIFECYCLE.md).
 *
 * Step 915 gated parcel music/media on the
 * activity foreground; the object-media
 * decoders behind
 * `AndroidMediaDecoderSource` (a WebView
 * per WEB face, a MediaPlayer per VIDEO
 * face) still played through an activity
 * pause — headset off or a shell overlay
 * left pages animating and video sounding
 * to an empty headset, and a decoder
 * ordered while paused started playing
 * at once.
 *
 * The gate is a second, shell-owned pause
 * layered over the commanded one
 * (`Standing.paused`, the grid/wearer
 * word): it never rewrites the commanded
 * state, so resume restores only what the
 * gate itself paused — media the grid or
 * the wearer had paused or stopped (an
 * ended player counts: starting it would
 * replay it) is never started by a
 * foreground return. A commanded Resume
 * landing while backgrounded clears the
 * commanded pause but not the gate, so
 * the foreground return is what starts
 * it; a commanded Pause landing while
 * gate-paused stands, and the gate's
 * claim is dropped when the commanded
 * Resume that follows it runs in the
 * foreground.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** What one decoder does on a foreground change. */
enum class MediaDecoderLifecycle {
    /** Leave the platform decoder as it stands. */
    HOLD,

    /** Pause the platform decoder; the gate claims it. */
    PAUSE,

    /** Start the platform decoder the gate paused. */
    RESUME,
}

/**
 * One decoder's answer to the activity
 * moving to [foreground]: backgrounding
 * pauses only a decoder that is actually
 * playing (not commanded-paused, not
 * already gate-paused, not ended);
 * foregrounding resumes only a decoder
 * the gate paused that the grid/wearer
 * still wants playing and that has not
 * ended under it.
 */
fun mediaDecoderLifecycle(
    foreground: Boolean,
    commandedPaused: Boolean,
    gatePaused: Boolean,
    ended: Boolean = false,
): MediaDecoderLifecycle = when {
    !foreground ->
        if (!commandedPaused && !gatePaused && !ended) {
            MediaDecoderLifecycle.PAUSE
        } else {
            MediaDecoderLifecycle.HOLD
        }
    gatePaused && !commandedPaused && !ended ->
        MediaDecoderLifecycle.RESUME
    else -> MediaDecoderLifecycle.HOLD
}

/** The gate's claim after [action] runs. */
fun mediaDecoderGatePausedAfter(
    action: MediaDecoderLifecycle,
    gatePaused: Boolean,
): Boolean = when (action) {
    MediaDecoderLifecycle.PAUSE -> true
    MediaDecoderLifecycle.RESUME -> false
    MediaDecoderLifecycle.HOLD -> gatePaused
}

/**
 * Whether the platform decoder stands
 * paused for either reason — the capture
 * loop and the input guards read this,
 * while reports keep carrying the
 * commanded word alone.
 */
fun mediaDecoderEffectivelyPaused(
    commandedPaused: Boolean,
    gatePaused: Boolean,
): Boolean = commandedPaused || gatePaused

/**
 * Whether a lifecycle change reaches the
 * decoder source at all: only once the
 * lazy source exists — a cold start's
 * first onResume (or a pause before any
 * media) must not create it just to gate
 * nothing, step 915's rule for the
 * parcel player.
 */
fun mediaDecoderLifecycleApply(
    sourceStarted: Boolean,
): Boolean = sourceStarted
