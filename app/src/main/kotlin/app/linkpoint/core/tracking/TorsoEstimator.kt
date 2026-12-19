package app.linkpoint.core.tracking

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import kotlin.math.exp

/**
 * The torso estimator (docs/TRACKING.md): when body tracking is
 * absent — the normal Quest 2 / 3 / 3S case — the pelvis, chest
 * and neck are *modelled* from the one thing that is always
 * tracked, the head. Everything it emits is [Provenance.ESTIMATED]
 * and stays that way; the head passes through TRACKED.
 *
 * Inputs are in avatar-local tracking space: z-up, floor at z = 0,
 * the avatar root at the origin facing +X at calibration. The
 * shell converts the runtime's head pose into this space (the
 * frame loop's LOCAL space, re-based at the avatar's position);
 * the estimator never sees raw OpenXR spaces.
 *
 * Body yaw is stateful: the body follows the head's yaw with a
 * lag (people turn their head first, then their shoulders), and
 * untwists faster when the head has turned far or is turning
 * fast — the generative-body behaviour the spec pins, kept to
 * first-order lag + threshold so it stays host-testable.
 */
class TorsoEstimator(private val shape: AvatarShape) {

    /** Current body yaw (radians, avatar-local). Null until the first sample seeds it. */
    var bodyYaw: Float? = null
        private set

    /** Crouch fraction of the last estimate: 0 standing, 1 fully crouched. */
    var crouch: Float = 0f
        private set

    fun reset() {
        bodyYaw = null
        crouch = 0f
    }

    /** The torso joints of one estimate, ready to merge into a [TrackedPose]. */
    data class TorsoPose(
        val pelvis: JointPose,
        val torso: JointPose,
        val chest: JointPose,
        val neck: JointPose,
        val head: JointPose,
        val bodyYaw: Float,
        val crouch: Float,
    ) {
        /**
         * Pose data is never logged or
         * reported (docs/TRACKING.md,
         * treated like credentials), so
         * the generated toString — which
         * nested the five joint words
         * whole and printed the wearer's
         * body yaw and crouch verbatim —
         * is overridden. Everything here
         * is pose, so everything stands
         * redacted. The fields themselves
         * are untouched.
         */
        override fun toString(): String =
            "TorsoPose(pelvis=<redacted>, " +
                "torso=<redacted>, chest=<redacted>, " +
                "neck=<redacted>, head=<redacted>, " +
                "bodyYaw=<redacted>, crouch=<redacted>)"
    }

    /**
     * Estimate one frame. [headPosition] / [headRotation] are the
     * tracked head in avatar-local space; [dtSeconds] the frame
     * delta; [headYawVelocity] the head's yaw rate (rad/s) when
     * the caller tracks it — it only ever speeds the untwist.
     */
    fun estimate(
        headPosition: Vec3,
        headRotation: Quat,
        dtSeconds: Float,
        headYawVelocity: Float = 0f,
    ): TorsoPose {
        val headYaw = yawOf(headRotation)
        val headPitch = pitchOf(headRotation)

        // --- body yaw: lagged follow + untwist -------------------
        val current = bodyYaw
        val newYaw: Float = if (current == null || dtSeconds <= 0f) {
            // First sample (or a timeless call) seeds the body
            // under the head — inventing a twist here would be a lie.
            if (current == null) headYaw else current
        } else {
            val error = wrapAngle(headYaw - current)
            // Base follow: ~0.35 s time constant. Beyond ~50° of
            // twist, or while the head is swinging fast, the body
            // catches up several times faster (un-twist).
            val twisting = kotlin.math.abs(error) > 0.9f || kotlin.math.abs(headYawVelocity) > 1.2f
            val tau = if (twisting) 0.08f else 0.35f
            val k = 1f - exp(-dtSeconds / tau)
            current + error * k
        }
        bodyYaw = newYaw

        // --- pelvis height: head height minus the head→pelvis drop,
        // clamped so the legs never over-extend or fold through the
        // floor. A head below standing eye height is a crouch (or a
        // shorter wearer — calibration owns that distinction; the
        // estimator reports the geometry it sees).
        val standPelvis = shape.pelvisHeight
        val drop = shape.eyeHeight - standPelvis
        val pelvisZ = clampF(headPosition.z - drop, standPelvis * 0.25f, standPelvis)
        val crouchNow = clampF(1f - pelvisZ / standPelvis, 0f, 1f)
        crouch = crouchNow

        // The pelvis sits almost under the head, trailing it
        // slightly — full head XY would swing the hips with every
        // glance; none would detach them from the body.
        val pelvisPos = Vec3(headPosition.x * 0.85f, headPosition.y * 0.85f, pelvisZ)
        val pelvisRot = yawQuat(newYaw)

        // --- spine: chest leans with a damped share of head pitch,
        // plus a forward hunch as the crouch deepens.
        val chestPitch = headPitch * 0.45f - crouchNow * 0.35f
        val chestRot = (yawQuat(newYaw) * pitchQuat(chestPitch)).normalizedQuat()
        val spineDir = chestRot.rotate(Vec3(0f, 0f, 1f))
        val torsoPos = pelvisPos + spineDir * (shape.pelvisToChest * 0.5f)
        val chestPos = pelvisPos + spineDir * shape.pelvisToChest
        val neckPos = chestPos + spineDir * shape.chestToNeck

        fun estimated(pos: Vec3, rot: Quat) = JointPose(pos, rot, Provenance.ESTIMATED)
        return TorsoPose(
            pelvis = estimated(pelvisPos, pelvisRot),
            torso = estimated(torsoPos, chestRot),
            chest = estimated(chestPos, chestRot),
            neck = estimated(neckPos, chestRot),
            // The head is the measured input: position as given
            // (the joint offset above is for the skeleton's head
            // bone; the tracked sample itself is what egress and
            // LookAt consume, so the pose carries the sample).
            head = JointPose(headPosition, headRotation, Provenance.TRACKED),
            bodyYaw = newYaw,
            crouch = crouchNow,
        )
    }

    /**
     * Shoulder (collar-end) positions for the arm solver, from an
     * estimated chest: out along the chest's left axis by half the
     * shoulder width, up most of the chest→neck span. Provenance
     * is the chest's — ESTIMATED in every current path.
     */
    fun shoulderPosition(chest: JointPose, side: Float): Vec3 {
        val left = chest.rotation.rotate(Vec3(0f, 1f, 0f))
        val up = chest.rotation.rotate(Vec3(0f, 0f, 1f))
        return chest.position + left * (side * shape.shoulderWidth * 0.5f) +
            up * (shape.chestToNeck * 0.75f)
    }

    /**
     * Stance legs for a pelvis with no body tracking: ankles
     * planted under the hips on the floor, knees solved forward
     * with the same two-bone chain as the arms. When the pelvis is
     * too low for the legs to reach the floor under the hips
     * (deep crouch), the ankles slide back — a crouch is feet
     * under the body, knees ahead of them. All ESTIMATED.
     *
     * Returns (hip, knee, ankle) joint poses for one side;
     * [side] is +1 left, −1 right.
     */
    fun estimateLeg(pelvis: JointPose, side: Float): Triple<JointPose, JointPose, JointPose> {
        val left = pelvis.rotation.rotate(Vec3(0f, 1f, 0f))
        val forward = pelvis.rotation.rotate(Vec3(1f, 0f, 0f))
        val hipPos = pelvis.position + left * (side * shape.hipWidth * 0.5f) + Vec3(0f, 0f, -0.03f)
        // How much leg is spare when the ankle is directly below
        // the hip: negative means the floor is out of reach there.
        val dropNeeded = hipPos.z
        val legLength = shape.thighLength + shape.shinLength
        val backSlide = if (dropNeeded >= legLength) 0f else (legLength - dropNeeded) * 0.35f
        val anklePos = Vec3(hipPos.x, hipPos.y, 0f) - forward * backSlide
        val solved = TwoBoneIk.solve(
            root = hipPos,
            target = anklePos,
            length1 = shape.thighLength,
            length2 = shape.shinLength,
            pole = forward,
        )
        fun estimated(pos: Vec3, rot: Quat) = JointPose(pos, rot, Provenance.ESTIMATED)
        val hip = estimated(hipPos, pelvis.rotation)
        val knee = estimated(
            solved.middle,
            aimRotation(solved.end - solved.middle, Vec3(0f, 0f, 1f)),
        )
        val ankle = estimated(solved.end, pelvis.rotation)
        return Triple(hip, knee, ankle)
    }
}
