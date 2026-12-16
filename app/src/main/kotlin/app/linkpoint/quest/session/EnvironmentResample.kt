package app.linkpoint.quest.session

import app.linkpoint.core.env.RegionEnvironment
import app.linkpoint.quest.render.WorldEnvironment

/**
 * The trunk's environment resample throttle: its
 * `WorldRenderer.syncEnvironment` re-samples the retained day
 * cycle at most once per 1_000_000_000 ns (1 Hz), so the
 * sun/moon move with the cycle between fetches. The cadence is
 * the trunk's, not invented here (docs/M6-ENVIRONMENT-RESAMPLE.md).
 */
const val ENVIRONMENT_RESAMPLE_INTERVAL_NS: Long = 1_000_000_000L

/**
 * The retained day cycle behind the applied environment (M6
 * step 399): the fetch used to sample once and drop the
 * [RegionEnvironment], freezing the sky at connect time. The
 * trunk keeps the cycle in its session and re-samples it in
 * `syncEnvironment` under the 1 Hz throttle above; this is
 * that shape for the Quest shell — pure, so the harness
 * drives it with injected clocks.
 *
 * [current] returns the standing sample, re-sampling first
 * when the throttle interval has elapsed since the last
 * sample. The water height is the region's from the
 * RegionHandshake, carried whole across resamples (the
 * trunk's `syncEnvironment` reads it from the region, never
 * the sample). A non-finite clock reading never resamples —
 * the standing sample keeps drawing rather than a NaN sky —
 * and a monotonic clock running backwards simply has not
 * reached the interval yet. UNVERIFIED-ON-DEVICE.
 */
class EnvironmentResampler(
    private val cycle: RegionEnvironment,
    private val waterHeight: Float,
    sampledAtSeconds: Double,
    sampledAtNanos: Long,
) {
    /** The standing sample; replaced whole on each resample. */
    var current: WorldEnvironment =
        WorldEnvironment.fromSample(cycle.sample(sampledAtSeconds), waterHeight)
        private set

    private var lastSampleNanos: Long = sampledAtNanos

    /** How many resamples have landed since construction. */
    var resamples: Int = 0
        private set

    /**
     * The environment to draw at [nowSeconds] (wall clock, the
     * day cycle's own time base — the trunk samples at
     * `System.currentTimeMillis() / 1000.0`), throttled on the
     * monotonic [nowNanos] so a wall-clock jump cannot spin
     * the resample.
     */
    fun current(nowSeconds: Double, nowNanos: Long): WorldEnvironment {
        if (!nowSeconds.isFinite()) return current
        if (nowNanos - lastSampleNanos < ENVIRONMENT_RESAMPLE_INTERVAL_NS) {
            return current
        }
        lastSampleNanos = nowNanos
        resamples++
        current = WorldEnvironment.fromSample(
            cycle.sample(nowSeconds), waterHeight,
        )
        return current
    }
}
