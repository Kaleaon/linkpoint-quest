package app.linkpoint.quest.session

import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Outgoing
import app.linkpoint.core.net.WireWriter
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.tracking.JointId
import app.linkpoint.core.tracking.PoseCalibration
import app.linkpoint.core.tracking.TrackedPose
import app.linkpoint.core.tracking.normalizedQuat
import app.linkpoint.core.tracking.yawOf
import app.linkpoint.core.tracking.yawQuat
import app.linkpoint.quest.xr.SolvedFrame
import java.util.UUID

/**
 * Grid egress Layer 1 — the shell half (docs/M3-EGRESS-LAYER1.md,
 * spec: tracking-spec.md chunk 2): the solved pose rides the
 * region connection's AgentUpdate path at grid rate.
 *
 * What this is: the [RegionConnect] idle update (one AgentUpdate
 * per second, the trunk's `agentUpdateLoop`) carries the solved
 * torso + head instead of standing still — the body rotation is
 * the torso's yaw, the head rotation is the head joint's rotation
 * relative to the body. That is the whole of the SL protocol's
 * per-frame avatar signal: other residents see our avatar turn
 * its body and head with the wearer.
 *
 * What this is NOT: the gaze → LookAt half. The gaze rides the
 * base gaze→LookAt surface (linkpoint-base commonMain first, per
 * docs/EYE-TRACKING.md) — that surface is still owed, and the
 * base tree this job can reach is diverged from remote main (no
 * remote configured, local work-queue commits unpushed), so it
 * cannot land from here; see the doc. Gaze is never folded into
 * the head rotation here — eyes move relative to the head, the
 * head rotation is the head pose only.
 *
 * The camera position / axes in the update are unchanged from
 * the trunk's idle update (camera at the avatar, fixed +X/+Y/+Z
 * axes) — the camera drives the simulator's interest list, not
 * the avatar, and changing it is a streaming-behaviour change
 * for a later chunk, not this one.
 *
 * The vendored [Messages.agentUpdate] is NOT edited — the seam
 * stays byte-identical to the trunk (docs/SEAM.md). This builder
 * writes the same wire field order (agentData, body quat, head
 * quat, state, camera position, camera axes, far, control flags,
 * flags) with the posed rotations in the two quat slots.
 *
 * Wire honesty: the simulator sends only x, y, z per quaternion
 * and derives w as +sqrt(1 − x² − y² − z²) (see
 * `Quat.fromPacked`) — so a transmitted quaternion must have
 * w ≥ 0. [wireQuat] normalises and negates the whole quaternion
 * when w < 0 (the same rotation, the representable sign).
 *
 * Space: avatar-local, z-up, +X facing — the [TrackedPose]
 * convention (docs/TRACKING.md). The body rotation is a pure
 * yaw about +Z; the head rotation is relative to it, per the
 * SL protocol (AgentUpdate HeadRotation is relative to the
 * body rotation — the vendored builder's identity head quat
 * with a body yaw says the same thing).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
object PoseAgentUpdate {

    /** A solved pose older than this is stale — the update falls back to idle. */
    const val POSE_MAX_AGE_NS: Long = 2_000_000_000L

    /**
     * How far in the future a pose's timestamp may sit and still
     * count as fresh: the runtime's predicted display time runs
     * about a frame ahead of the sample, so a pose dated a few
     * tens of ms ahead is normal. Anything further ahead is a
     * clock-domain bug, not a pose.
     */
    const val POSE_FUTURE_SKEW_NS: Long = 250_000_000L

    /**
     * Freshness for a solved frame at [nowNs] (both in the
     * runtime's monotonic nanosecond clock — the same domain as
     * `System.nanoTime()` on Android, which is what
     * [RegionConnect] passes as its clock).
     */
    fun isFresh(frame: SolvedFrame, nowNs: Long, maxAgeNs: Long = POSE_MAX_AGE_NS): Boolean {
        val age = nowNs - frame.sampledAtNs
        return age >= -POSE_FUTURE_SKEW_NS && age <= maxAgeNs
    }

    /**
     * The body yaw of a solved pose: the CHEST joint's yaw, the
     * torso estimator's lagged head-yaw follow (docs/TRACKING.md)
     * — falling back to TORSO, then PELVIS, when the chest is
     * absent. Null when no torso joint is present at all.
     */
    fun bodyYawOf(pose: TrackedPose): Float? {
        val torso = pose.joint(JointId.CHEST)
            ?: pose.joint(JointId.TORSO)
            ?: pose.joint(JointId.PELVIS)
            ?: return null
        return yawOf(torso.rotation)
    }

    /**
     * The head rotation relative to the body yaw: the HEAD joint's
     * rotation with the body yaw removed. Null when the pose has
     * no HEAD joint.
     */
    fun headRelativeOf(pose: TrackedPose, bodyYaw: Float): Quat? {
        val head = pose.joint(JointId.HEAD) ?: return null
        return (yawQuat(-bodyYaw) * head.rotation).normalizedQuat().withPositiveW()
    }

    /**
     * The (body yaw, head-relative rotation) a solved pose
     * carries, or null when the pose cannot supply both — a pose
     * without a torso or without a head sends idle, never a
     * half-posed update. [yawOffsetRadians] is the M4 snap-turn
     * offset (docs/M4-TOUCH-LOCOMOTION.md): it turns the body
     * yaw, and the head rotation is relative to the turned body
     * — the head's world direction does not change when the
     * wearer snap-turns without turning their head.
     * [calibration] is the M3 pose calibration
     * (docs/M3-CALIBRATION.md): it shifts the body yaw so the
     * wearer's calibrated facing reads zero on the grid. The
     * head-relative rotation is computed against the
     * uncalibrated yaw (raw + snap-turn) — calibration rotates
     * the whole avatar by the same amount, so the relative
     * rotation is invariant and must not move with it.
     */
    fun poseRotations(
        pose: TrackedPose,
        yawOffsetRadians: Float = 0f,
        calibration: PoseCalibration = PoseCalibration.NONE,
    ): Pair<Float, Quat>? {
        val rawYaw = bodyYawOf(pose) ?: return null
        val yaw = Messages.wrapAngle(rawYaw + yawOffsetRadians + calibration.yawOffsetRadians)
        val head = headRelativeOf(pose, Messages.wrapAngle(rawYaw + yawOffsetRadians)) ?: return null
        return yaw to head
    }

    /**
     * The x, y, z of [q] as the wire carries them: normalised,
     * with w forced non-negative (negating the whole quaternion
     * when w < 0 — the same rotation, the representable sign).
     */
    fun wireQuat(q: Quat): FloatArray {
        val n = q.normalizedQuat().withPositiveW()
        return floatArrayOf(n.x, n.y, n.z)
    }

    /** The same rotation with w ≥ 0 (negated whole when w < 0). */
    private fun Quat.withPositiveW(): Quat =
        if (w < 0f) Quat(-x, -y, -z, -w) else this

    /**
     * An AgentUpdate carrying the solved pose: body rotation from
     * the torso yaw, head rotation from the head joint relative
     * to the body — the same wire field order as the vendored
     * [Messages.agentUpdate], which this does not replace for
     * the idle path. Null when the pose cannot supply both
     * rotations (the caller sends idle then). [yawOffsetRadians]
     * is the M4 snap-turn offset, applied to the body yaw (see
     * [poseRotations]); [calibration] is the M3 pose calibration,
     * applied to the body yaw the same way (the head-relative
     * rotation is invariant under it — see [poseRotations]).
     */
    fun agentUpdateWithPose(
        agentId: UUID,
        sessionId: UUID,
        cameraX: Float = 0f,
        cameraY: Float = 0f,
        cameraZ: Float = 0f,
        farMeters: Float = 128f,
        controlFlags: Long = 0,
        yawOffsetRadians: Float = 0f,
        calibration: PoseCalibration = PoseCalibration.NONE,
        pose: TrackedPose,
    ): Outgoing? {
        val (bodyYaw, headRelative) = poseRotations(pose, yawOffsetRadians, calibration) ?: return null
        val bodyZ = kotlin.math.sin(Messages.wrapAngle(bodyYaw) / 2f)
        val head = wireQuat(headRelative)
        val w = WireWriter().uuid(agentId).uuid(sessionId)
            .quat(0f, 0f, bodyZ) // body rotation about Z; w is implied and positive in [-pi, pi]
            .quat(head[0], head[1], head[2]) // head rotation, relative to the body
            .u8(0) // state
            .vec3(cameraX, cameraY, cameraZ) // camera centre: the simulator sends objects near here
            .vec3(1f, 0f, 0f).vec3(0f, 1f, 0f).vec3(0f, 0f, 1f)
            .f32(farMeters).u32(controlFlags).u8(0)
        return Outgoing(app.linkpoint.core.net.Msg.AgentUpdate, w.toByteArray(), false)
    }
}
