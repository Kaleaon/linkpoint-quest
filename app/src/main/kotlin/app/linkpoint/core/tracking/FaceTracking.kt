package app.linkpoint.core.tracking

/**
 * Face tracking model for M5 (docs/M5-FACE-TRACKING.md): the 70
 * `XR_FB_face_tracking2` blendshape weights, in the SDK's
 * `XrFaceExpression2FB` order, reduced to the expression channels
 * the avatar drive will consume.
 *
 * Pure Kotlin, no Android imports — the sampler feeds raw weights
 * in (step 2), the local avatar drive reads expression channels
 * out (step 3), and the host harness tests everything in between.
 *
 * Privacy is part of the model, not a comment on top of it:
 * weights are consumed immediately and never stored beyond the
 * frame that smooths them (see [FaceWeights.smoothedFrom]), and
 * they are never logged or reported — the same redaction rule as
 * gaze (docs/EYE-TRACKING.md rule 5 extends here by design).
 *
 * The one honesty rule this file enforces: **the eye-look weights
 * are not gaze.** `XrFaceExpression2FB` carries EYES_LOOK_* weights
 * (the face tracker's guess at where the eyes point), but the gaze
 * signal is the eye-gaze interaction profile, sampled and clamped
 * by the M3 path — a face weight must never be presented as gaze,
 * so no channel here reads them and [FaceExpressionState] has no
 * gaze field at all. A check in ProbeHarness section 40 pins this:
 * setting only the eye-look weights moves no channel.
 *
 * Visual vs audio: the v2 extension offers two data sources —
 * camera (`VISUAL`) and microphone (`AUDIO`, face motion inferred
 * from speech). This shell only ever wants the camera: audio
 * weights are labelled [FaceDataSource.AUDIO] wherever they appear
 * so the sampler (step 2) can refuse them, never silently blend
 * them into a visual face.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest Pro
 * runs it.
 */

/**
 * One of the 70 `XR_FB_face_tracking2` blendshapes, in the SDK's
 * `XrFaceExpression2FB` order (openxr.h 1.1.65). [index] is the wire
 * index — never reorder, never renumber: the sampler copies the
 * runtime's weight array position-for-position.
 */
enum class FaceExpression(val index: Int) {
    BROW_LOWERER_L(0),
    BROW_LOWERER_R(1),
    CHEEK_PUFF_L(2),
    CHEEK_PUFF_R(3),
    CHEEK_RAISER_L(4),
    CHEEK_RAISER_R(5),
    CHEEK_SUCK_L(6),
    CHEEK_SUCK_R(7),
    CHIN_RAISER_B(8),
    CHIN_RAISER_T(9),
    DIMPLER_L(10),
    DIMPLER_R(11),
    EYES_CLOSED_L(12),
    EYES_CLOSED_R(13),
    EYES_LOOK_DOWN_L(14),
    EYES_LOOK_DOWN_R(15),
    EYES_LOOK_LEFT_L(16),
    EYES_LOOK_LEFT_R(17),
    EYES_LOOK_RIGHT_L(18),
    EYES_LOOK_RIGHT_R(19),
    EYES_LOOK_UP_L(20),
    EYES_LOOK_UP_R(21),
    INNER_BROW_RAISER_L(22),
    INNER_BROW_RAISER_R(23),
    JAW_DROP(24),
    JAW_SIDEWAYS_LEFT(25),
    JAW_SIDEWAYS_RIGHT(26),
    JAW_THRUST(27),
    LID_TIGHTENER_L(28),
    LID_TIGHTENER_R(29),
    LIP_CORNER_DEPRESSOR_L(30),
    LIP_CORNER_DEPRESSOR_R(31),
    LIP_CORNER_PULLER_L(32),
    LIP_CORNER_PULLER_R(33),
    LIP_FUNNELER_LB(34),
    LIP_FUNNELER_LT(35),
    LIP_FUNNELER_RB(36),
    LIP_FUNNELER_RT(37),
    LIP_PRESSOR_L(38),
    LIP_PRESSOR_R(39),
    LIP_PUCKER_L(40),
    LIP_PUCKER_R(41),
    LIP_STRETCHER_L(42),
    LIP_STRETCHER_R(43),
    LIP_SUCK_LB(44),
    LIP_SUCK_LT(45),
    LIP_SUCK_RB(46),
    LIP_SUCK_RT(47),
    LIP_TIGHTENER_L(48),
    LIP_TIGHTENER_R(49),
    LIPS_TOWARD(50),
    LOWER_LIP_DEPRESSOR_L(51),
    LOWER_LIP_DEPRESSOR_R(52),
    MOUTH_LEFT(53),
    MOUTH_RIGHT(54),
    NOSE_WRINKLER_L(55),
    NOSE_WRINKLER_R(56),
    OUTER_BROW_RAISER_L(57),
    OUTER_BROW_RAISER_R(58),
    UPPER_LID_RAISER_L(59),
    UPPER_LID_RAISER_R(60),
    UPPER_LIP_RAISER_L(61),
    UPPER_LIP_RAISER_R(62),
    TONGUE_TIP_INTERDENTAL(63),
    TONGUE_TIP_ALVEOLAR(64),
    TONGUE_FRONT_DORSAL_PALATE(65),
    TONGUE_MID_DORSAL_PALATE(66),
    TONGUE_BACK_DORSAL_VELAR(67),
    TONGUE_OUT(68),
    TONGUE_RETREAT(69),
    ;

    companion object {
        /** `XR_FACE_EXPRESSION2_COUNT_FB` — the v2 weight count. */
        const val COUNT = 70

        /** The expression at wire [index], or null outside 0..69. */
        fun byIndex(index: Int): FaceExpression? =
            entries.firstOrNull { it.index == index }
    }
}

/** Where a face-weights sample came from (v2 data source). */
enum class FaceDataSource {
    /** The headset's face cameras — the only source this shell uses. */
    VISUAL,

    /** Microphone-inferred face motion — labelled, never blended into a visual face. */
    AUDIO,
}

/**
 * One frame's face: the 70 clamped weights plus the honest record
 * of how they were determined. [isValid] is the runtime's
 * `XrFaceExpressionWeights2FB.isValid` — an invalid frame still
 * parses (the weights are whatever the runtime left in the array)
 * but carries [Provenance.DEFAULT] and must be dropped by the
 * sampler, never driven. [provenance] is TRACKED only for a valid
 * frame; smoothing caps it (see [smoothedFrom]).
 *
 * A plain class, not a data class: the weights are a [FloatArray]
 * and value equality has to be content equality.
 */
class FaceWeights(
    val weights: FloatArray,
    val isValid: Boolean,
    val dataSource: FaceDataSource,
    val provenance: Provenance,
) {
    init {
        require(weights.size == FaceExpression.COUNT) {
            "FaceWeights needs exactly ${FaceExpression.COUNT} weights, got ${weights.size}"
        }
    }

    /** The weight for one blendshape, already clamped to 0..1. */
    fun weight(expression: FaceExpression): Float = weights[expression.index]

    /**
     * The expression channels the avatar drive consumes: each the
     * mean of its left/right pair (single weights stand alone),
     * clamped 0..1. The eye-look weights feed no channel — see the
     * file doc: they are not gaze.
     */
    fun expressionState(): FaceExpressionState {
        fun mean(vararg expressions: FaceExpression): Float {
            var sum = 0f
            for (e in expressions) sum += weights[e.index]
            return clampF(sum / expressions.size, 0f, 1f)
        }
        return FaceExpressionState(
            browRaise = mean(
                FaceExpression.INNER_BROW_RAISER_L, FaceExpression.INNER_BROW_RAISER_R,
                FaceExpression.OUTER_BROW_RAISER_L, FaceExpression.OUTER_BROW_RAISER_R,
            ),
            browLower = mean(FaceExpression.BROW_LOWERER_L, FaceExpression.BROW_LOWERER_R),
            eyesClosed = mean(FaceExpression.EYES_CLOSED_L, FaceExpression.EYES_CLOSED_R),
            jawDrop = clampF(weights[FaceExpression.JAW_DROP.index], 0f, 1f),
            smile = mean(FaceExpression.LIP_CORNER_PULLER_L, FaceExpression.LIP_CORNER_PULLER_R),
            lipPucker = mean(FaceExpression.LIP_PUCKER_L, FaceExpression.LIP_PUCKER_R),
            cheekPuff = mean(FaceExpression.CHEEK_PUFF_L, FaceExpression.CHEEK_PUFF_R),
            tongueOut = clampF(weights[FaceExpression.TONGUE_OUT.index], 0f, 1f),
        )
    }

    /**
     * Per-weight exponential smoothing toward [previous] (the older
     * snapshot), mirroring [TrackedPose.smoothedFrom]: the result
     * blends previous toward this by [alpha] (0 = previous, 1 =
     * this). Provenance is the weaker of the two — a blend of a
     * measurement with a default is partly a default — and validity
     * requires both frames valid. A source change (visual ↔ audio)
     * does not blend at all: the new frame is returned as-is, so
     * microphone-inferred motion never leaks into a camera face.
     */
    fun smoothedFrom(previous: FaceWeights, alpha: Float): FaceWeights {
        if (previous.dataSource != dataSource) return this
        val a = alpha.coerceIn(0f, 1f)
        val blended = FloatArray(FaceExpression.COUNT) { i ->
            clampF(previous.weights[i] + (weights[i] - previous.weights[i]) * a, 0f, 1f)
        }
        return FaceWeights(
            blended,
            isValid = isValid && previous.isValid,
            dataSource = dataSource,
            provenance = provenance.cappedBy(previous.provenance),
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FaceWeights) return false
        return weights.contentEquals(other.weights) &&
            isValid == other.isValid &&
            dataSource == other.dataSource &&
            provenance == other.provenance
    }

    override fun hashCode(): Int {
        var result = weights.contentHashCode()
        result = 31 * result + isValid.hashCode()
        result = 31 * result + dataSource.hashCode()
        result = 31 * result + provenance.hashCode()
        return result
    }

    /**
     * M6 step 497 — this word used to print
     * the smile channel verbatim, so any log,
     * status word or bug report interpolating
     * a face leaked part of the wearer's
     * expression. Face weights are never
     * logged or reported — the same redaction
     * rule as gaze (this file's doc;
     * docs/M6-FACE-WEIGHTS-SECRET-TOSTRING.md).
     * The weights stand redacted; validity,
     * source and provenance stay.
     */
    override fun toString(): String =
        "FaceWeights(valid=$isValid, source=$dataSource, " +
            "provenance=$provenance, weights=<redacted>)"

    companion object {
        /** A neutral face: all weights zero, valid, visual, DEFAULT provenance. */
        val NEUTRAL = FaceWeights(
            FloatArray(FaceExpression.COUNT),
            isValid = true,
            dataSource = FaceDataSource.VISUAL,
            provenance = Provenance.DEFAULT,
        )

        /**
         * Builds [FaceWeights] from the runtime's raw weight array:
         * exactly 70 weights, each clamped to 0..1 (the spec says
         * 0..1; a runtime value outside it is clamped, never
         * trusted). Returns null when the array is the wrong size —
         * a short array is a malformed sample, never a partial face.
         * An invalid frame ([isValid] false) still builds, with
         * DEFAULT provenance, so the caller can see it and drop it.
         */
        fun fromRaw(
            raw: FloatArray,
            isValid: Boolean,
            dataSource: FaceDataSource,
        ): FaceWeights? {
            if (raw.size != FaceExpression.COUNT) return null
            return FaceWeights(
                FloatArray(FaceExpression.COUNT) { i -> clampF(raw[i], 0f, 1f) },
                isValid = isValid,
                dataSource = dataSource,
                provenance = if (isValid) Provenance.TRACKED else Provenance.DEFAULT,
            )
        }
    }
}

/**
 * The expression channels the avatar drive consumes, each 0..1.
 * Deliberately small: the full 70-weight vector stays in
 * [FaceWeights] for the drive to read directly when it needs a
 * blendshape the channels do not cover. There is no gaze field
 * here — the eye-look weights are not gaze (see the file doc).
 */
data class FaceExpressionState(
    val browRaise: Float,
    val browLower: Float,
    val eyesClosed: Float,
    val jawDrop: Float,
    val smile: Float,
    val lipPucker: Float,
    val cheekPuff: Float,
    val tongueOut: Float,
) {
    /**
     * M6 step 495 — the generated data-class
     * toString printed every expression
     * channel verbatim, so any log, status
     * word or bug report interpolating a
     * state leaked the wearer's face. Face
     * weights are never logged or reported —
     * the same redaction rule as gaze (this
     * file's doc;
     * docs/M6-GAZE-FACE-SECRET-TOSTRING.md).
     * The channels stand redacted; the fields
     * themselves are untouched.
     */
    override fun toString(): String =
        "FaceExpressionState(browRaise=<redacted>, " +
            "browLower=<redacted>, eyesClosed=<redacted>, " +
            "jawDrop=<redacted>, smile=<redacted>, " +
            "lipPucker=<redacted>, cheekPuff=<redacted>, " +
            "tongueOut=<redacted>)"

    companion object {
        val NEUTRAL = FaceExpressionState(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
    }
}
