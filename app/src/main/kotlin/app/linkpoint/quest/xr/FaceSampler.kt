package app.linkpoint.quest.xr

import app.linkpoint.core.tracking.FaceDataSource
import app.linkpoint.core.tracking.FaceWeights

/**
 * The M5 face feed (docs/M5-FACE-SAMPLING.md): one native face
 * sample per frame becomes one smoothed [FaceFrame] — the first
 * live face signal the core face model (docs/M5-FACE-TRACKING.md)
 * has ever consumed.
 *
 * Pure Kotlin, no Android imports. The sampler is created once
 * per VR session (after the face tracker is created) and owns the
 * smoothing state: the previous frame's [FaceWeights], blended
 * toward each new valid frame by [smoothingAlpha]. The frame loop
 * calls [sampleFrame] after the capture sample; a failed sample
 * never fails the frame — it is counted, the previous face stands,
 * and the loop renders on.
 *
 * Feed rules (per sampled frame):
 *
 * - **Invalid frame:** the runtime's `isValid` is false — the
 *   face cameras lost the face this frame. The sample is dropped
 *   (counted as failed) and the previous face stands; the
 *   smoother is NOT reset, so the next valid frame blends from
 *   the last good face instead of jumping from neutral.
 * - **Audio data:** the tracker never requests it, but a runtime
 *   that answers a sample with the audio source is refused —
 *   counted as failed, never blended into a visual face
 *   (docs/M5-FACE-TRACKING.md rule 2). The weights are never
 *   stored beyond the frame that smooths them, and never logged
 *   or reported — the same redaction rule as gaze.
 * - **Smoothing:** [FaceWeights.smoothedFrom] blends the previous
 *   frame toward the new one by [smoothingAlpha] (0 = previous,
 *   1 = new). Provenance is capped by the weaker of the two, and
 *   a source change does not blend at all — the new frame is
 *   returned as-is (audio can never leak in through a blend, and
 *   the refusal above means a source change never reaches the
 *   blend in practice). The default alpha (0.5) is a starting
 *   value to tune on-device: a live face shows whether it lags
 *   or jitters.
 * - **Confidences:** the runtime's two region confidences (lower
 *   face, upper face) ride the frame untouched — the avatar drive
 *   (step 3) decides what a low-confidence region means; this
 *   feed never thresholds them away.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest Pro
 * runs it.
 */

/** One sampled face frame: the smoothed weights + confidences the avatar drive consumes. */
data class FaceFrame(
    val weights: FaceWeights,
    /** The runtime's region confidences (lower face, upper face), 0..1, unthresholded. */
    val confidences: FloatArray,
    val sampledAtNs: Long,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FaceFrame) return false
        return weights == other.weights &&
            confidences.contentEquals(other.confidences) &&
            sampledAtNs == other.sampledAtNs
    }

    override fun hashCode(): Int {
        var result = weights.hashCode()
        result = 31 * result + confidences.contentHashCode()
        result = 31 * result + sampledAtNs.hashCode()
        return result
    }

    /**
     * M6 step 497 — the generated data-class
     * toString nested the weights word (which
     * printed the smile channel until this
     * step). Face weights are never logged
     * or reported (this file's doc;
     * docs/M6-FACE-WEIGHTS-SECRET-TOSTRING.md).
     * Weights and confidences stand redacted;
     * the timestamp stays.
     */
    override fun toString(): String =
        "FaceFrame(weights=<redacted>, " +
            "confidences=<redacted>, sampledAtNs=$sampledAtNs)"
}

/**
 * The per-frame face feed.
 *
 * [nativeFace] is the native face tracker (created);
 * [smoothingAlpha] is the exponential blend toward each new valid
 * frame (0 = hold the previous face, 1 = take the new frame
 * unsmoothed).
 */
class FaceSampler(
    private val nativeFace: NativeXrFace,
    private val smoothingAlpha: Float = 0.5f,
) {
    /** The latest sampled face frame, null before the first good sample. */
    var lastFace: FaceFrame? = null
        private set

    /** Faces sampled into a frame. */
    var samplesOk: Int = 0
        private set

    /** Samples that failed (native error, invalid frame, audio data) — the frame rendered on. */
    var samplesFailed: Int = 0
        private set

    /** The latest sample failure's reason, null when none has failed. */
    var lastFailure: String? = null
        private set

    private var previous: FaceWeights? = null

    /** Forget the smoothing state — the counters stand. */
    fun reset() {
        previous = null
        lastFace = null
    }

    /**
     * Sample the face tracker at [displayTimeNs] and smooth one
     * face frame from it. Never throws: a failed sample, an
     * invalid frame, or audio data is counted and returns null —
     * the previous face stands.
     */
    fun sampleFrame(displayTimeNs: Long): FaceFrame? {
        try {
            val facts = nativeFace.sample(displayTimeNs)
            if (facts.kind != XrFaceKind.OK) {
                return failed("face sample failed: ${facts.reason}")
            }
            if (facts.dataSource != FaceDataSource.VISUAL) {
                // The tracker never requests audio; a runtime that
                // answers with it is refused, never blended.
                return failed("face sample refused: audio data source")
            }
            if (!facts.valid) {
                return failed("face sample invalid this frame")
            }
            val weights = FaceWeights.fromRaw(facts.weights, true, FaceDataSource.VISUAL)
                ?: return failed("face sample malformed: wrong weight count")
            val smoothed = previous?.let { weights.smoothedFrom(it, smoothingAlpha) } ?: weights
            previous = smoothed
            samplesOk++
            val frame = FaceFrame(
                weights = smoothed,
                confidences = facts.confidences.copyOf(),
                sampledAtNs = displayTimeNs,
            )
            lastFace = frame
            return frame
        } catch (t: Throwable) {
            return failed("face sampler failed: ${t.message ?: t::class.simpleName}")
        }
    }

    private fun failed(reason: String): FaceFrame? {
        lastFailure = reason
        samplesFailed++
        return null
    }
}
