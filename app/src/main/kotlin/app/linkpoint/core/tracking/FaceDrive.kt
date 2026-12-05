package app.linkpoint.core.tracking

import app.linkpoint.core.scene.Quat
import app.linkpoint.quest.xr.BoneDrive
import kotlin.math.PI

/**
 * The M5 avatar face drive (docs/M5-FACE-DRIVE.md): the smoothed
 * face frame becomes the wearer's own Bento facial bones — the
 * pose other residents see in a mirror / self view, and the pose
 * the world scene draws the local avatar with (the skinned system
 * body consumes the same driven bone map through
 * [AvatarPoseBridge], so a face bone in the map moves the mesh).
 *
 * Pure Kotlin, no Android imports. The drive is a stateless
 * function over one [FaceWeights] + the frame's two region
 * confidences: the frame loop calls it (through
 * [app.linkpoint.quest.xr.LocalAvatarDrive]) after every good
 * face sample and keeps the latest driven pose in
 * `FrameLoop.lastDriven` for the scene and the status line.
 *
 * A Bento rig consumes *parent-relative* bone rotations, and the
 * face bones hang off `mFaceRoot` — except the jaw's children
 * (`mFaceLipLower*`, `mFaceChin`, `mFaceTeethLower`, all
 * parented to `mFaceJaw`) and `mFaceTongueTip` (parented to
 * `mFaceTongueBase`) — so every rotation here is relative to
 * the bone's Bento parent, exactly like the body drive. A bone
 * whose rotation is identity is omitted, never emitted as a
 * no-op: a neutral face drives no bones, and the status line's
 * bone count only grows for a face that actually moves.
 *
 * Axes (rig space: +X forward, +Y left, +Z up — docs/TRACKING.md):
 * pitch is about +Y ([pitchQuat], + tips +X up toward +Z), yaw
 * about +Z ([yawQuat], + turns +X toward +Y), roll about +X
 * ([rollQuat], + takes +Y toward +Z). The signs below were
 * derived from those definitions against the rig's rest offsets
 * (docs/M5-FACE-DRIVE.md) — a live Quest Pro proves whether a
 * brow rises or a jaw opens the right way round; the harness
 * pins the mapping, the device proves the sign.
 *
 * Angles are starting values to tune on-device, like the
 * sampler's smoothing alpha: a live face shows whether a smile
 * reads or a blink slams. Nothing here claims a blendshape the
 * weights do not cover — the drive only rotates bones, it never
 * morphs the mesh (the system body has no facial blendshapes;
 * a worn mesh attachment with its own morphs is a later chunk).
 *
 * Privacy is the same family as eye tracking (docs/EYE-TRACKING.md
 * rule 5, extended here by design): the drive only runs on a
 * valid, visual, TRACKED frame — an invalid frame, an audio
 * source, or a DEFAULT-provenance frame drives nothing, and the
 * weights are never logged or reported. The eye-look weights are
 * not gaze (docs/M5-FACE-TRACKING.md): no bone here reads them.
 * Blink joins the eye-bone drive — the lid bones rotate from
 * the same [FaceFrame] that drives the gaze eye bones, in the
 * same drive call — which is what EYE-TRACKING.md promised
 * for M5.
 *
 * Confidence gating (the drive decides what low confidence
 * means — docs/M5-FACE-SAMPLING.md): each region's angles scale
 * linearly with its confidence, so a region the runtime is
 * unsure about fades toward neutral instead of snapping or
 * freezing — upper-face confidence gates the brows and lids,
 * lower-face confidence gates the jaw, lips, cheeks and tongue.
 * A missing confidence (short array) gates its region to zero.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest Pro
 * runs it.
 */
object FaceDrive {

    /** Degrees → radians, for the max-angle table below. */
    private fun deg(degrees: Float): Float = degrees * (PI.toFloat() / 180f)

    /** A pure roll rotation about +X ([Quat] has no aroundX). */
    private fun rollQuat(roll: Float): Quat =
        Quat(kotlin.math.sin(roll / 2f), 0f, 0f, kotlin.math.cos(roll / 2f))

    // ---- Max angles (degrees, starting values — tune on-device). ----

    /** Brow raise, inner / centre / outer — pitch up. */
    private val BROW_RAISE_DEG = floatArrayOf(12f, 10f, 8f)

    /** Brow lower — pitch down, all three brow bones. */
    private const val BROW_LOWER_DEG = 8f

    /** Lid closure from EYES_CLOSED: upper lid down, lower lid up. */
    private const val LID_CLOSE_UPPER_DEG = 18f
    private const val LID_CLOSE_LOWER_DEG = 8f

    /** Lid tightener adds closure; upper lid raiser subtracts it. */
    private const val LID_TIGHTENER_DEG = 6f
    private const val LID_RAISER_DEG = 8f

    /** Lid closure clamps: a blink never over-rotates a lid. */
    private const val LID_CLOSE_MAX_DEG = 25f
    private const val LID_LIFT_MAX_DEG = 12f

    /** Jaw drop opens the jaw (pitch down); thrust pushes it forward. */
    private const val JAW_DROP_DEG = 25f
    private const val JAW_THRUST_DEG = 8f

    /** Jaw sideways — yaw, left positive. */
    private const val JAW_SIDEWAYS_DEG = 10f

    /** Smile rolls the lip corners up and out; pucker rolls them in. */
    private const val SMILE_ROLL_DEG = 15f
    private const val PUCKER_ROLL_DEG = 10f

    /** A frown (lip-corner depressor) rolls the corners down. */
    private const val FROWN_ROLL_DEG = 10f

    /** Lip-corner roll clamp — smile + pucker + frown never fight past this. */
    private const val LIP_CORNER_ROLL_MAX_DEG = 20f

    /** Pucker draws the lip centres together a little. */
    private const val PUCKER_LIP_DEG = 4f

    /** Cheek puff rolls the cheek bones outward. */
    private const val CHEEK_PUFF_DEG = 8f

    /** Chin raiser lifts the chin; nose wrinkler rolls the nose bones in. */
    private const val CHIN_RAISER_DEG = 6f
    private const val NOSE_WRINKLER_DEG = 6f

    /** Upper lip raiser lifts the upper lip; lower lip depressor drops the lower. */
    private const val UPPER_LIP_RAISER_DEG = 8f
    private const val LOWER_LIP_DEPRESSOR_DEG = 8f

    /** Tongue out pitches the tongue down-forward (an extension read as a rotation). */
    private const val TONGUE_BASE_DEG = 15f
    private const val TONGUE_TIP_DEG = 10f

    /** A rotation this small is identity — the bone is omitted. */
    private const val EPSILON_RAD = 1e-6f

    /**
     * Drive [weights] into Bento face-bone rotations, gated by
     * [confidences] (lower face [0], upper face [1], 0..1).
     * Returns an empty map when the frame must not drive: invalid,
     * audio-sourced, or DEFAULT provenance — the face stays
     * neutral, never guessed. Never throws for a well-formed
     * frame; a short confidences array gates its region to zero.
     */
    fun driveFace(weights: FaceWeights, confidences: FloatArray): Map<String, BoneDrive> {
        if (!weights.isValid) return emptyMap()
        if (weights.dataSource != FaceDataSource.VISUAL) return emptyMap()
        if (weights.provenance != Provenance.TRACKED) return emptyMap()
        val upper = confidences.getOrNull(1)?.coerceIn(0f, 1f) ?: 0f
        val lower = confidences.getOrNull(0)?.coerceIn(0f, 1f) ?: 0f
        if (upper <= 0f && lower <= 0f) return emptyMap()

        val state = weights.expressionState()
        val w = { e: FaceExpression -> weights.weight(e) }
        val bones = mutableMapOf<String, BoneDrive>()
        fun put(name: String, rotation: Quat) {
            val q = rotation.normalizedQuat()
            if (quatAngleBetween(q, Quat.IDENTITY) < EPSILON_RAD) return
            bones[name] = BoneDrive(q, weights.provenance)
        }

        // ---- Upper face: brows + lids (gated by upper confidence). ----
        if (upper > 0f) {
            val browRaise = state.browRaise * upper
            val browLower = state.browLower * upper
            val browNames = arrayOf(
                arrayOf("mFaceEyebrowInnerLeft", "mFaceEyebrowInnerRight"),
                arrayOf("mFaceEyebrowCenterLeft", "mFaceEyebrowCenterRight"),
                arrayOf("mFaceEyebrowOuterLeft", "mFaceEyebrowOuterRight"),
            )
            for (i in browNames.indices) {
                val angle = deg(BROW_RAISE_DEG[i] * browRaise - BROW_LOWER_DEG * browLower)
                put(browNames[i][0], pitchQuat(angle))
                put(browNames[i][1], pitchQuat(angle))
            }
            // Blink joins the eye-bone drive: the lids close from
            // EYES_CLOSED, tightened by LID_TIGHTENER, lifted back
            // by UPPER_LID_RAISER — net closure clamped, never
            // past the lid's travel.
            val close = clampF(
                LID_CLOSE_UPPER_DEG * state.eyesClosed +
                    LID_TIGHTENER_DEG * w(FaceExpression.LID_TIGHTENER_L) * 0.5f +
                    LID_TIGHTENER_DEG * w(FaceExpression.LID_TIGHTENER_R) * 0.5f -
                    LID_RAISER_DEG * w(FaceExpression.UPPER_LID_RAISER_L) * 0.5f -
                    LID_RAISER_DEG * w(FaceExpression.UPPER_LID_RAISER_R) * 0.5f,
                0f, LID_CLOSE_MAX_DEG,
            ) * upper
            val lift = clampF(
                LID_CLOSE_LOWER_DEG * state.eyesClosed +
                    2f * w(FaceExpression.LID_TIGHTENER_L) * 0.5f +
                    2f * w(FaceExpression.LID_TIGHTENER_R) * 0.5f,
                0f, LID_LIFT_MAX_DEG,
            ) * upper
            put("mFaceEyeLidUpperLeft", pitchQuat(deg(-close)))
            put("mFaceEyeLidUpperRight", pitchQuat(deg(-close)))
            put("mFaceEyeLidLowerLeft", pitchQuat(deg(lift)))
            put("mFaceEyeLidLowerRight", pitchQuat(deg(lift)))
        }

        // ---- Lower face: jaw + lips + cheeks + chin + nose + tongue. ----
        if (lower > 0f) {
            val jawPitch = deg(
                (-JAW_DROP_DEG * state.jawDrop + JAW_THRUST_DEG * w(FaceExpression.JAW_THRUST))
                    .coerceIn(-JAW_DROP_DEG, JAW_THRUST_DEG),
            ) * lower
            val jawYaw = deg(
                JAW_SIDEWAYS_DEG * (w(FaceExpression.JAW_SIDEWAYS_LEFT) - w(FaceExpression.JAW_SIDEWAYS_RIGHT)),
            ) * lower
            put("mFaceJaw", yawQuat(jawYaw) * pitchQuat(jawPitch))

            val smile = state.smile * lower
            val pucker = state.lipPucker * lower
            val depressorL = w(FaceExpression.LIP_CORNER_DEPRESSOR_L) * lower
            val depressorR = w(FaceExpression.LIP_CORNER_DEPRESSOR_R) * lower
            val cornerL = deg(
                (SMILE_ROLL_DEG * smile - PUCKER_ROLL_DEG * pucker - FROWN_ROLL_DEG * depressorL)
                    .coerceIn(-LIP_CORNER_ROLL_MAX_DEG, LIP_CORNER_ROLL_MAX_DEG),
            )
            val cornerR = deg(
                (-SMILE_ROLL_DEG * smile + PUCKER_ROLL_DEG * pucker + FROWN_ROLL_DEG * depressorR)
                    .coerceIn(-LIP_CORNER_ROLL_MAX_DEG, LIP_CORNER_ROLL_MAX_DEG),
            )
            put("mFaceLipCornerLeft", rollQuat(cornerL))
            put("mFaceLipCornerRight", rollQuat(cornerR))
            // Pucker draws the lip centres together; the raiser /
            // depressor lift and drop them. (smile / pucker already
            // carry the lower-confidence gate — do not apply it twice.)
            val upperLip = deg(
                (UPPER_LIP_RAISER_DEG * w(FaceExpression.UPPER_LIP_RAISER_L) * 0.5f +
                    UPPER_LIP_RAISER_DEG * w(FaceExpression.UPPER_LIP_RAISER_R) * 0.5f) * lower -
                    PUCKER_LIP_DEG * pucker,
            )
            val lowerLip = deg(
                (-LOWER_LIP_DEPRESSOR_DEG * w(FaceExpression.LOWER_LIP_DEPRESSOR_L) * 0.5f -
                    LOWER_LIP_DEPRESSOR_DEG * w(FaceExpression.LOWER_LIP_DEPRESSOR_R) * 0.5f) * lower +
                    PUCKER_LIP_DEG * pucker,
            )
            put("mFaceLipUpperCenter", pitchQuat(upperLip))
            put("mFaceLipUpperLeft", pitchQuat(upperLip))
            put("mFaceLipUpperRight", pitchQuat(upperLip))
            put("mFaceLipLowerCenter", pitchQuat(lowerLip))
            put("mFaceLipLowerLeft", pitchQuat(lowerLip))
            put("mFaceLipLowerRight", pitchQuat(lowerLip))

            val cheek = deg(CHEEK_PUFF_DEG * state.cheekPuff * lower)
            put("mFaceCheekUpperLeft", rollQuat(cheek))
            put("mFaceCheekLowerLeft", rollQuat(cheek))
            put("mFaceCheekUpperRight", rollQuat(-cheek))
            put("mFaceCheekLowerRight", rollQuat(-cheek))

            val chin = deg(CHIN_RAISER_DEG * w(FaceExpression.CHIN_RAISER_B) * lower)
            put("mFaceChin", pitchQuat(chin))
            val nose = deg(NOSE_WRINKLER_DEG * w(FaceExpression.NOSE_WRINKLER_L) * lower)
            put("mFaceNoseLeft", rollQuat(-nose))
            val noseR = deg(NOSE_WRINKLER_DEG * w(FaceExpression.NOSE_WRINKLER_R) * lower)
            put("mFaceNoseRight", rollQuat(noseR))

            val tongueBase = deg(-TONGUE_BASE_DEG * state.tongueOut * lower)
            val tongueTip = deg(-TONGUE_TIP_DEG * state.tongueOut * lower)
            put("mFaceTongueBase", pitchQuat(tongueBase))
            put("mFaceTongueTip", pitchQuat(tongueTip))
        }

        return bones
    }
}
