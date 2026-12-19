package app.linkpoint.core.tracking

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3

/** Which hand — [side] matches the arm convention (+1 = left, toward avatar-local +Y). */
enum class HandSide(val side: Float) {
    LEFT(1f),
    RIGHT(-1f),
}

/** The five fingers, in XR hand-tracking order. */
enum class Finger {
    THUMB,
    INDEX,
    MIDDLE,
    RING,
    PINKY,
}

/**
 * One Bento finger bone: [finger] + [segment] (1 = proximal …
 * 3 = distal). Bento names are `mHand<Finger><segment><Side>`
 * (e.g. `mHandIndex2Left`).
 */
data class FingerBone(val finger: Finger, val segment: Int) {
    fun bentoName(side: HandSide): String {
        val f = when (finger) {
            Finger.THUMB -> "Thumb"
            Finger.INDEX -> "Index"
            Finger.MIDDLE -> "Middle"
            Finger.RING -> "Ring"
            Finger.PINKY -> "Pinky"
        }
        val s = if (side == HandSide.LEFT) "Left" else "Right"
        return "mHand$f$segment$s"
    }

    companion object {
        /** All fifteen finger bones of one hand. */
        val ALL: List<FingerBone> = Finger.entries.flatMap { f -> (1..3).map { FingerBone(f, it) } }
    }
}

/**
 * One hand's solved pose: the wrist plus every Bento finger bone.
 * Finger-bone rotations are *bend* rotations — the flexion at
 * that joint relative to the previous segment — because that is
 * what a Bento rig consumes; positions are avatar-local.
 */
data class HandPose(
    val side: HandSide,
    val wrist: JointPose,
    val fingers: Map<FingerBone, JointPose>,
    /** Fingertip poses (position + last segment's bend), same provenance as the fingers. */
    val tips: Map<Finger, JointPose> = emptyMap(),
) {
    /**
     * Pose data is never logged or reported
     * (docs/TRACKING.md, treated like
     * credentials), so the generated
     * toString — which nested the wrist
     * and every finger and tip word whole
     * — is overridden. The joints stand
     * redacted behind their counts; the
     * side, which is not pose data, stays.
     * The fields themselves are untouched.
     */
    override fun toString(): String =
        "HandPose(side=$side, wrist=<redacted>, " +
            "fingers=${fingers.size}, tips=${tips.size})"

    fun finger(finger: Finger, segment: Int): JointPose? = fingers[FingerBone(finger, segment)]
    fun tip(finger: Finger): JointPose? = tips[finger]
}

/**
 * Hand-joint → Bento mapping (docs/TRACKING.md), two sources:
 *
 *  - **Hand tracking** (`XR_EXT_hand_tracking`, 26 joints): each
 *    finger bone's bend is the direction change between the
 *    segments either side of its joint — measured, TRACKED.
 *  - **Controllers**: no finger joints exist, so trigger / grip
 *    drive a forward-kinematics template hand — index follows
 *    the trigger, the rest follow the grip, thumb partially.
 *    Modelled, IK_SOLVED, and never presented as tracking.
 */
object HandMapper {

    /** Joint count of the XR_EXT_hand_tracking joint set. */
    const val XR_HAND_JOINT_COUNT = 26

    // XR_EXT_hand_tracking joint indices (XrHandJointEXT).
    const val XR_PALM = 0
    const val XR_WRIST = 1
    const val XR_THUMB_METACARPAL = 2
    const val XR_INDEX_METACARPAL = 6
    const val XR_MIDDLE_METACARPAL = 11
    const val XR_RING_METACARPAL = 16
    const val XR_PINKY_METACARPAL = 21

    /** First joint index of each finger's chain (metacarpal). */
    fun xrChainStart(finger: Finger): Int = when (finger) {
        Finger.THUMB -> XR_THUMB_METACARPAL
        Finger.INDEX -> XR_INDEX_METACARPAL
        Finger.MIDDLE -> XR_MIDDLE_METACARPAL
        Finger.RING -> XR_RING_METACARPAL
        Finger.PINKY -> XR_PINKY_METACARPAL
    }

    /** Joints per chain: thumb has no intermediate, fingers have one more. */
    fun xrChainLength(finger: Finger): Int = if (finger == Finger.THUMB) 4 else 5

    /**
     * Map a 26-joint hand-tracking sample onto Bento finger
     * bones. [jointPositions] are avatar-local positions in
     * XR_EXT_hand_tracking order; [wristRotation] is the tracked
     * wrist orientation (the runtime reports joint orientations
     * too — the shell passes the wrist's). Everything returned
     * is TRACKED: this is a retarget of measured joints, not a
     * solve. A short joint list is a caller bug and throws.
     */
    fun fromHandTracking(
        side: HandSide,
        jointPositions: List<Vec3>,
        wristRotation: Quat,
    ): HandPose {
        require(jointPositions.size >= XR_HAND_JOINT_COUNT) {
            "hand tracking needs $XR_HAND_JOINT_COUNT joints, got ${jointPositions.size}"
        }
        val fingers = mutableMapOf<FingerBone, JointPose>()
        val tips = mutableMapOf<Finger, JointPose>()
        for (finger in Finger.entries) {
            val start = xrChainStart(finger)
            val points = (0 until xrChainLength(finger)).map { jointPositions[start + it] }
            var lastBend = Quat.IDENTITY
            // Bone k sits at chain point k (proximal = 1) and its
            // bend is the direction change across that joint.
            // Fingers have 5 chain points → 3 measured bends; the
            // thumb has 4 → 2 measured bends, and its third bone
            // sits at the tip with no measured bend of its own.
            val bendSegments = minOf(3, points.size - 2)
            for (segment in 1..bendSegments) {
                val base = points[segment]
                val inDir = (points[segment] - points[segment - 1])
                val outDir = (points[segment + 1] - points[segment])
                val bend = if (inDir.length() < 1e-7f || outDir.length() < 1e-7f) {
                    Quat.IDENTITY
                } else {
                    quatFromTo(inDir, outDir)
                }
                lastBend = bend
                fingers[FingerBone(finger, segment)] =
                    JointPose(base, bend, Provenance.TRACKED)
            }
            if (bendSegments < 3) {
                fingers[FingerBone(finger, 3)] =
                    JointPose(points.last(), Quat.IDENTITY, Provenance.TRACKED)
            }
            tips[finger] = JointPose(points.last(), lastBend, Provenance.TRACKED)
        }
        return HandPose(
            side = side,
            wrist = JointPose(jointPositions[XR_WRIST], wristRotation, Provenance.TRACKED),
            fingers = fingers,
            tips = tips,
        )
    }

    /** Total curl (radians across all three segments) at full trigger / grip. */
    const val MAX_CURL_RAD = 1.9f

    // Per-segment share of the total curl: proximal bends most.
    private val SEGMENT_CURL_SHARE = floatArrayOf(0.45f, 0.35f, 0.20f)

    // Template hand (wrist-local, metres): fingers along +X, back
    // of the hand toward +Z, bases spread along Y. Approximations
    // for the controller fallback only — tracked hands never use
    // these numbers.
    private data class FingerTemplate(
        val base: Vec3,
        val segmentLengths: FloatArray,
        val fanYaw: Float,
    )

    private fun template(side: HandSide, finger: Finger): FingerTemplate {
        val s = side.side
        return when (finger) {
            Finger.THUMB -> FingerTemplate(
                Vec3(0.030f, s * 0.042f, -0.008f),
                floatArrayOf(0.035f, 0.030f, 0.025f),
                s * 0.7f,
            )
            Finger.INDEX -> FingerTemplate(
                Vec3(0.082f, s * 0.030f, 0f),
                floatArrayOf(0.040f, 0.025f, 0.020f),
                s * 0.06f,
            )
            Finger.MIDDLE -> FingerTemplate(
                Vec3(0.088f, s * 0.010f, 0f),
                floatArrayOf(0.045f, 0.028f, 0.022f),
                s * 0.02f,
            )
            Finger.RING -> FingerTemplate(
                Vec3(0.082f, -s * 0.010f, 0f),
                floatArrayOf(0.040f, 0.025f, 0.020f),
                -s * 0.02f,
            )
            Finger.PINKY -> FingerTemplate(
                Vec3(0.070f, -s * 0.028f, 0f),
                floatArrayOf(0.032f, 0.018f, 0.016f),
                -s * 0.06f,
            )
        }
    }

    /**
     * Controller fallback: build a hand from [wrist] (the tracked
     * grip pose — its provenance passes through) plus trigger /
     * grip curl in 0..1. Index follows [trigger], middle / ring /
     * pinky follow [grip], thumb follows [grip] at 70%. The
     * template is solved by forward kinematics in wrist space;
     * finger bones come out IK_SOLVED, honestly.
     */
    fun fromControllerCurl(
        side: HandSide,
        wrist: JointPose,
        trigger: Float,
        grip: Float,
    ): HandPose {
        val triggerCurl = clampF(trigger, 0f, 1f) * MAX_CURL_RAD
        val gripCurl = clampF(grip, 0f, 1f) * MAX_CURL_RAD
        val fingers = mutableMapOf<FingerBone, JointPose>()
        val tips = mutableMapOf<Finger, JointPose>()
        for (finger in Finger.entries) {
            val totalCurl = when (finger) {
                Finger.INDEX -> triggerCurl
                Finger.THUMB -> gripCurl * 0.7f
                else -> gripCurl
            }
            val tmpl = template(side, finger)
            // Forward kinematics in the hand's planar fan: the
            // chain starts along the fan direction and each
            // segment pitches toward the palm (−Z local) by its
            // share of the curl. Bone rotations are the per-joint
            // bend (relative, like the tracked mapper emits);
            // positions come from the cumulative chain.
            var dir = yawQuat(tmpl.fanYaw).rotate(Vec3(1f, 0f, 0f))
            var localPos = tmpl.base
            for (segment in 1..3) {
                val bend = pitchQuat(-(totalCurl * SEGMENT_CURL_SHARE[segment - 1]))
                val worldPos = wrist.position + wrist.rotation.rotate(localPos)
                // The bend itself is the bone's rotation (relative,
                // like the tracked mapper emits) — the world rotation
                // of the segment is wrist * bend, but a Bento rig
                // consumes the relative bend, so that is what is
                // stored. (Fixed Dec 4, 2026: this used to store
                // wrist * bend — the wrist-relative world rotation —
                // which is neither a relative bend nor the
                // accumulated world rotation, and the first consumer
                // of finger rotations, the local avatar drive, caught
                // it. No harness check asserted the old value.)
                fingers[FingerBone(finger, segment)] =
                    JointPose(worldPos, bend.normalizedQuat(), Provenance.IK_SOLVED)
                dir = bend.rotate(dir)
                localPos += dir * tmpl.segmentLengths[segment - 1]
            }
            tips[finger] = JointPose(
                wrist.position + wrist.rotation.rotate(localPos),
                wrist.rotation,
                Provenance.IK_SOLVED,
            )
        }
        return HandPose(side = side, wrist = wrist, fingers = fingers, tips = tips)
    }
}
