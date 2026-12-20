package app.linkpoint.quest.session

import app.linkpoint.core.net.Incoming

/**
 * Simulator viewer time (M6 step 387 —
 * docs/M6-VIEWER-TIME.md).
 *
 * The gap: `SimulatorViewerTime` (Low 150) sat decoded
 * in the vendored trunk — the simulator's space-time
 * counter plus the sun's direction, phase and angular
 * velocity — but the region connect's message dispatch
 * had no arm for it, so every message fell into the
 * else-drop and the shell held no simulator clock at
 * all.
 *
 * This mirrors the trunk flat viewer's `ViewerTime`
 * (ViewerSession.kt): the message's fields plus the
 * wall-clock arrival anchor, [spaceTimeUsecAt]
 * dead-reckoning the counter by real elapsed time
 * between messages, and [sunPhaseToHours] converting
 * the sun phase for diagnostics. The official viewer
 * keeps only UsecSinceStart — SunPhase and SunDirection
 * are explicitly ignored there, and the EEP day cycle
 * comes from wall-clock + day offset, never from this
 * message — so nothing here feeds environment sampling;
 * the sun fields ride for diagnostics only.
 *
 * The counter is per-simulator: a stale anchor carried
 * across a region crossing would dead-reckon the old
 * sim's clock as the new one's, so the session clears
 * it on clearWorld and disconnect (unlike the
 * environment sample, which stands until replaced).
 * Nothing is sent back: simulator time is the grid
 * telling us, never a question to answer.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
data class VrViewerTime(
    val usecSinceStart: Long,
    val secPerDay: Long,
    val secPerYear: Long,
    val sunDirection: FloatArray,
    val sunPhase: Float,
    val sunAngVelocity: FloatArray,
    /** Wall-clock ms when the message arrived, the dead-reckoning anchor. */
    val receivedAtMs: Long,
) {
    /**
     * The space-time counter at [nowMs], dead-reckoned
     * from the last message, or null when no Long holds
     * it (M6 step 575 — docs/M6-VIEWER-TIME-OVERFLOW.md).
     * [usecSinceStart] is the grid's unbounded wire Long:
     * a counter near Long.MAX_VALUE wrapped to a huge
     * negative one millisecond after arrival, and the
     * elapsed-millis scaling and the anchor subtraction
     * wrapped the same way at their extremes — a guessed
     * counter where the session reader already has an
     * absent form (null before the first message). Exact
     * or absent now; ordinary counters bit-for-bit.
     */
    fun spaceTimeUsecAt(nowMs: Long): Long? = try {
        Math.addExact(
            usecSinceStart,
            Math.multiplyExact(
                Math.subtractExact(nowMs, receivedAtMs),
                1000L,
            ),
        )
    } catch (_: ArithmeticException) {
        null
    }

    companion object {
        /**
         * Sun phase (radians) as a clock hour, from the
         * official viewer's debug formula (the trunk's
         * `ViewerTime.sunPhaseToHours`): 0 rad = 06:00,
         * pi/2 = 12:00, pi = 18:00, 3pi/2 = 00:00.
         * Phases outside 0..2pi wrap.
         */
        fun sunPhaseToHours(phase: Float): Double {
            val twoPi = 2.0 * Math.PI
            return (((phase / twoPi + 0.25) % 1.0 + 1.0) % 1.0) * 24.0
        }
    }
}

/**
 * Land one decoded `SimulatorViewerTime` as a
 * [VrViewerTime] anchored at [receivedAtMs]. The trunk
 * decode always yields vec3 sun arrays; a short array
 * (only constructible by hand) reads its missing
 * components as 0 rather than crashing a reader, and
 * the arrays are copied so later mutation of the
 * message cannot rewrite the standing clock.
 */
fun viewerTimeFrom(
    message: Incoming.SimulatorViewerTime,
    receivedAtMs: Long,
): VrViewerTime = VrViewerTime(
    usecSinceStart = message.usecSinceStart,
    secPerDay = message.secPerDay,
    secPerYear = message.secPerYear,
    sunDirection = vec3OrZero(message.sunDirection),
    sunPhase = message.sunPhase,
    sunAngVelocity = vec3OrZero(message.sunAngVelocity),
    receivedAtMs = receivedAtMs,
)

private fun vec3OrZero(v: FloatArray): FloatArray =
    FloatArray(3) { i -> if (i < v.size) v[i] else 0f }
