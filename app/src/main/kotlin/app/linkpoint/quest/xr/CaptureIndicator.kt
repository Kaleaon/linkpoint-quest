package app.linkpoint.quest.xr

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.JointId
import app.linkpoint.core.tracking.Provenance

/**
 * M5 persistent in-world capture indicator — the glanceable
 * capture state after login (docs/M5-CAPTURE-INDICATOR.md).
 *
 * Pure Kotlin, no Android imports: the frame loop mirrors one
 * [CaptureIndicatorPlan] per rendered frame, and the world scene
 * draws it as small head-locked dots in the lower-right of the
 * view. A dot shows only for a capture source that is actually
 * live this frame — eye live means the eye-bones toggle is on
 * AND the solved frame carries a real gaze (a dropped gaze is
 * head-gaze, never live); face live means the face toggle is on
 * AND a face frame stands; hands live (M6 step 913) means the
 * hand toggle is on AND a solved hand carries TRACKED fingers
 * (controller curl is IK_SOLVED, never live). No dots means
 * nothing is capturing:
 * the indicator never implies a source is live when it is not,
 * and it never shows a source the headset does not have (the
 * toggles already force those off — docs/M5-CAPTURE-TOGGLE.md).
 *
 * Placement: head-locked, like the login panel
 * ([placePanelInFrontOfHead]) — the dots sit
 * [CAPTURE_INDICATOR_DISTANCE_M] in front of the head, offset to
 * the lower-right, and their rotation IS the head orientation, so
 * each dot's +Z faces the wearer and the flat square reads
 * unmirrored. The eye dot is the anchor; the face dot sits
 * [CAPTURE_INDICATOR_DOT_GAP_M] to its right, the hand dot
 * another gap right of the face dot — fixed slots, so a dot
 * never moves when another source drops. The panel shows
 * the capture state while it is up; the activity gates the
 * indicator on login, so the dots only draw in-world after the
 * panel hides.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Which capture source one indicator dot stands for. */
enum class CaptureIndicatorKind {
    EYE,
    FACE,
    HAND,
    BODY,
}

/** One dot: centre + rotation + scale for the shared unit cube, and which source it stands for. */
data class CaptureIndicatorDot(
    val center: Vec3,
    val rotation: Quat,
    val scale: Vec3,
    val kind: CaptureIndicatorKind,
) {
    // The dot's head-locked centre and rotation
    // never ride a toString (M6 step 518).
    override fun toString(): String =
        "CaptureIndicatorDot(center=<redacted>, " +
            "rotation=<redacted>, scale=<redacted>, " +
            "kind=$kind)"
}

/** The indicator plan for one frame: the dots to draw, in eye-then-face-then-hand order. Empty means nothing is live. */
data class CaptureIndicatorPlan(
    val dots: List<CaptureIndicatorDot>,
    /** Norm of the head quaternion as reported, before normalising (M6 step 542). */
    val headQuatNorm: Double = 1.0,
) {
    // The dots whole never ride a toString
    // (M6 step 518); the norm neither (step 542).
    override fun toString(): String =
        "CaptureIndicatorPlan(dots=<redacted:${dots.size}>, " +
            "headQuatNorm=<redacted>)"

    /** "Eye live", "Eye live · Face live · Hands live", … — or "Capture off" when no dot is live. */
    fun describe(): String =
        if (dots.isEmpty()) {
            "Capture off"
        } else {
            dots.joinToString(" · ") { dot ->
                when (dot.kind) {
                    CaptureIndicatorKind.EYE -> "Eye live"
                    CaptureIndicatorKind.FACE -> "Face live"
                    CaptureIndicatorKind.HAND -> "Hands live"
                    CaptureIndicatorKind.BODY -> "Body live"
                }
            }
        }
}

/** How far in front of the head the dots sit (0.9 m — inside the panel's depth, clear of the world). */
const val CAPTURE_INDICATOR_DISTANCE_M: Float = 0.9f

/** How far right of the head's forward axis the eye dot sits (lower-right of view). */
const val CAPTURE_INDICATOR_RIGHT_M: Float = 0.30f

/** How far below the head's forward axis the dots sit. */
const val CAPTURE_INDICATOR_DOWN_M: Float = 0.22f

/** One dot's edge in metres (12 mm — a glanceable dot, not a panel). */
const val CAPTURE_INDICATOR_DOT_SIZE_M: Float = 0.012f

/** The face dot's offset right of the eye dot; the hand dot sits twice this right of the eye dot. */
const val CAPTURE_INDICATOR_DOT_GAP_M: Float = 0.03f

/**
 * Smallest head-quaternion norm that still names a rotation
 * (M6 step 542, docs/M6-CAPTURE-INDICATOR-QUAT.md). Below it
 * the pose is degenerate — no direction stands — and the plan
 * is null rather than dots collapsed onto the head.
 */
const val CAPTURE_INDICATOR_MIN_QUAT_NORM: Double = 1e-6

/**
 * Plans the indicator for one frame from the located head pose.
 * [headPosition] is xyz, [headOrientation] xyzw, both in the
 * LOCAL reference space, as `locateViews` reports them. Returns
 * null for a malformed pose (wrong array sizes, a non-finite
 * entry, a degenerate quaternion whose norm is under
 * [CAPTURE_INDICATOR_MIN_QUAT_NORM]) — never throws, because
 * the frame loop must never die on a bad pose; a frame with no
 * plan draws nothing. A non-unit quaternion is normalised
 * first (step 542), so the dot offsets are the stated metres
 * whatever scale the runtime reported; the reported norm rides
 * the plan. An empty plan (no live source) is a real plan, not
 * a null — the scene clears the dots, and the status line can
 * still say "Capture off".
 */
fun planCaptureIndicator(
    headPosition: DoubleArray,
    headOrientation: DoubleArray,
    eyeLive: Boolean,
    faceLive: Boolean,
    handLive: Boolean = false,
    bodyLive: Boolean = false,
): CaptureIndicatorPlan? {
    if (headPosition.size != 3 || headOrientation.size != 4) return null
    // M6 step 568: a finite head position
    // past the Float range narrowed to
    // infinity and the dots anchored there.
    if (!headPosition.all { it.isFinite() && it.toFloat().isFinite() } ||
        !headOrientation.all { it.isFinite() }
    ) return null
    // Normalise by the largest component first, so a huge but
    // finite quaternion cannot overflow its own norm (step 542).
    val maxAbs = headOrientation.maxOf { kotlin.math.abs(it) }
    if (maxAbs == 0.0) return null
    val scaled = DoubleArray(4) { headOrientation[it] / maxAbs }
    val scaledNorm = kotlin.math.sqrt(scaled.sumOf { it * it })
    val headQuatNorm = maxAbs * scaledNorm
    if (!headQuatNorm.isFinite() || headQuatNorm < CAPTURE_INDICATOR_MIN_QUAT_NORM) return null
    val headQuat = Quat(
        (scaled[0] / scaledNorm).toFloat(),
        (scaled[1] / scaledNorm).toFloat(),
        (scaled[2] / scaledNorm).toFloat(),
        (scaled[3] / scaledNorm).toFloat(),
    )
    val head = Vec3(
        headPosition[0].toFloat(),
        headPosition[1].toFloat(),
        headPosition[2].toFloat(),
    )
    val forward = headQuat.rotate(Vec3(0f, 0f, -1f))
    val right = headQuat.rotate(Vec3(1f, 0f, 0f))
    val up = headQuat.rotate(Vec3(0f, 1f, 0f))
    val anchor = head + forward * CAPTURE_INDICATOR_DISTANCE_M +
        right * CAPTURE_INDICATOR_RIGHT_M - up * CAPTURE_INDICATOR_DOWN_M
    // A dot is a flat square facing the wearer: the cube's +Z is
    // the head's forward, so its z scale is thin.
    val scale = Vec3(
        CAPTURE_INDICATOR_DOT_SIZE_M,
        CAPTURE_INDICATOR_DOT_SIZE_M,
        CAPTURE_INDICATOR_DOT_SIZE_M * 0.25f,
    )
    val dots = ArrayList<CaptureIndicatorDot>(4)
    if (eyeLive) {
        dots += CaptureIndicatorDot(anchor, headQuat, scale, CaptureIndicatorKind.EYE)
    }
    if (faceLive) {
        dots += CaptureIndicatorDot(
            anchor + right * CAPTURE_INDICATOR_DOT_GAP_M,
            headQuat, scale, CaptureIndicatorKind.FACE,
        )
    }
    if (handLive) {
        dots += CaptureIndicatorDot(
            anchor + right * (CAPTURE_INDICATOR_DOT_GAP_M * 2f),
            headQuat, scale, CaptureIndicatorKind.HAND,
        )
    }
    if (bodyLive) {
        dots += CaptureIndicatorDot(
            anchor + right * (CAPTURE_INDICATOR_DOT_GAP_M * 3f),
            headQuat, scale, CaptureIndicatorKind.BODY,
        )
    }
    return CaptureIndicatorPlan(dots, headQuatNorm)
}

/**
 * Whether hand capture is actually live this frame (M6 step
 * 913): the hand toggle is on AND at least one solved hand
 * carries TRACKED finger bones. Controller-curl hands are
 * IK_SOLVED and never count — the dot must not claim hand
 * capture while the avatar's fingers are a template. A null
 * frame (no sample this frame) is never live.
 */
fun handCaptureLive(frame: SolvedFrame?, handToggleOn: Boolean): Boolean {
    if (!handToggleOn || frame == null) return false
    val pose = frame.pose
    return listOfNotNull(pose.leftHand, pose.rightHand).any { hand ->
        hand.fingers.values.any { it.provenance == Provenance.TRACKED }
    }
}

/**
 * Whether body capture is actually live this frame (M6 step
 * 914): the body toggle is on AND a solved torso-chain joint
 * carries TRACKED provenance — only the FB body joints write
 * those; the estimator writes ESTIMATED. HEAD is excluded:
 * the estimator's head is TRACKED from the head pose alone,
 * so it would claim body capture that never happened. A
 * null frame is never live.
 */
fun bodyCaptureLive(frame: SolvedFrame?, bodyToggleOn: Boolean): Boolean {
    if (!bodyToggleOn || frame == null) return false
    return listOf(
        JointId.PELVIS, JointId.TORSO, JointId.CHEST,
        JointId.NECK, JointId.COLLAR_LEFT, JointId.COLLAR_RIGHT,
    ).any { frame.pose.joint(it)?.provenance == Provenance.TRACKED }
}
