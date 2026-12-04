package app.linkpoint.core.tracking

import kotlin.math.PI
import kotlin.math.abs

/**
 * The One-Euro filter (Casiez, Roussel & Vogel, CHI 2012) —
 * docs/TRACKING.md: it lands with the first live signal, because
 * it is the filter that keeps saccades alive while still damping
 * fixation jitter: a first-order low-pass whose cutoff rises with
 * the signal's speed, so slow movement is smoothed hard and fast
 * movement passes through almost untouched.
 *
 * Pure Kotlin, no Android imports. One filter per scalar signal;
 * angles pass `wrap = true` so a yaw crossing ±π filters across
 * the seam instead of swinging the long way round.
 *
 * The parameters are a starting point to tune on-device
 * (EYE-TRACKING.md: saccades pass through, fixations smooth):
 * [minCutoff] 1 Hz, [beta] 0.3, [dCutoff] 1 Hz for gaze. A beta
 * of 0 is a plain low-pass at [minCutoff]; larger betas open the
 * cutoff faster when the signal moves.
 */
class OneEuroFilter(
    private val minCutoff: Float = 1.0f,
    private val beta: Float = 0.0f,
    private val dCutoff: Float = 1.0f,
) {
    private var prevValue: Float? = null
    private var prevFiltered: Float? = null
    private var prevDx: Float = 0f
    private var prevTimestampNs: Long? = null

    /** Forget all state: the next sample seeds the filter again. */
    fun reset() {
        prevValue = null
        prevFiltered = null
        prevDx = 0f
        prevTimestampNs = null
    }

    /**
     * Filter [value] at [timestampNs]. The first sample (or a
     * sample at a non-increasing timestamp) seeds the filter and
     * passes through unfiltered — inventing a lag there would be
     * a lie about the signal's history.
     */
    fun filter(value: Float, timestampNs: Long, wrap: Boolean = false): Float {
        val prev = prevValue
        val prevF = prevFiltered
        val prevTs = prevTimestampNs
        if (prev == null || prevF == null || prevTs == null || timestampNs <= prevTs) {
            prevValue = value
            prevFiltered = value
            prevTimestampNs = timestampNs
            prevDx = 0f
            return value
        }
        val dt = (timestampNs - prevTs) / 1e9f
        // Speed estimate, low-passed at dCutoff so one noisy
        // sample cannot throw the cutoff open.
        val dx = if (wrap) wrapAngle(value - prev) else value - prev
        val dxRate = dx / dt
        val dxHat = prevDx + alpha(dCutoff, dt) * (dxRate - prevDx)
        // The cutoff follows the speed: slow signals get the
        // minimum, fast ones open up toward the raw signal.
        val cutoff = minCutoff + beta * abs(dxHat)
        val a = alpha(cutoff, dt)
        val delta = if (wrap) wrapAngle(value - prevF) else value - prevF
        var filtered = prevF + a * delta
        if (wrap) filtered = wrapAngle(filtered)
        prevValue = value
        prevFiltered = filtered
        prevTimestampNs = timestampNs
        prevDx = dxHat
        return filtered
    }

    private fun alpha(cutoff: Float, dt: Float): Float {
        val tau = 1f / (2f * PI.toFloat() * cutoff)
        return 1f / (1f + tau / dt)
    }
}
