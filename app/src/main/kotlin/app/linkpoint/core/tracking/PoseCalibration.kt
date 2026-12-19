package app.linkpoint.core.tracking

import app.linkpoint.core.scene.Quat
import kotlin.math.roundToInt

/**
 * M3 pose calibration (docs/M3-CALIBRATION.md): re-basing the
 * grid-facing yaw onto the wearer's body.
 *
 * The problem: the solved pose's yaw is relative to the runtime's
 * LOCAL play-space origin (docs/M3-SAMPLING.md) — the grid sees
 * the wearer's turns relative to wherever the headset thinks
 * forward is, not relative to the wearer's body or the avatar's
 * facing. Until this step landed, the avatar's grid-facing yaw
 * was whatever the play space said at login.
 *
 * The fix: the wearer faces their chosen forward and taps
 * CALIBRATE (a row on the capture-settings view,
 * docs/M5-CAPTURE-TOGGLE.md). That moment's head yaw becomes
 * grid-forward: the calibration is the offset that brings it to
 * zero, and every grid-facing body yaw after that is the raw yaw
 * plus the offset. The local avatar's bones are NOT calibrated
 * — the mesh head is pinned to the tracked head, so the bones
 * keep the raw pose; only the grid egress
 * ([PoseAgentUpdate] via [RegionConnect]) applies the offset
 * to the body yaw. Since the rig placement landed
 * (docs/M2-RIG-PLACEMENT.md) the body is drawn in region space,
 * so its *entity rotation* carries the whole frame offset
 * (snap-turn + calibration) — the same rotation as the camera —
 * while the bones stay raw.
 *
 * The head rotation relative to the body is invariant under
 * calibration: rotating the whole avatar by the offset moves
 * the body yaw and the head's world direction by the same
 * amount, so the relative rotation is unchanged — the egress
 * computes it against the uncalibrated yaw and only the body
 * yaw carries the offset (see the harness checks).
 *
 * A calibration belongs to one VR session: the LOCAL origin is
 * re-established each time VR starts, so the activity clears it
 * on Exit VR (the offset from a previous session would face the
 * avatar wrong). It is never persisted — a stored offset would
 * outlive the play space it was measured against.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
data class PoseCalibration(val yawOffsetRadians: Float) {

    /**
     * Pose data is never logged or reported
     * (docs/TRACKING.md, treated like
     * credentials), so the generated
     * toString — which printed the offset
     * verbatim, and the offset is the
     * wearer's facing at the CALIBRATE tap
     * — is overridden. The value stands
     * redacted; whether a calibration is
     * set, which is not pose data, stays.
     * The field itself is untouched.
     */
    override fun toString(): String =
        "PoseCalibration(yawOffsetRadians=<redacted>, " +
            "isSet=$isSet)"

    /** True once a calibration has been taken (a zero offset is "not set"). */
    val isSet: Boolean get() = yawOffsetRadians != 0f

    /** The calibrated yaw: the raw yaw shifted so the calibrated facing reads zero. */
    fun apply(yawRadians: Float): Float = wrapAngle(yawRadians + yawOffsetRadians)

    /** The offset in whole degrees, for the status line ("SET -37 DEG" — the panel font has no degree glyph). */
    fun degrees(): Int = Math.toDegrees(yawOffsetRadians.toDouble()).roundToInt()

    companion object {
        /** No calibration — the raw yaw goes to the grid unchanged. */
        val NONE = PoseCalibration(0f)

        /**
         * The calibration for a head yaw: the offset that brings
         * that facing to zero. [headYawRadians] is the wearer's
         * head yaw at the moment they tap CALIBRATE.
         */
        fun calibrate(headYawRadians: Float): PoseCalibration =
            PoseCalibration(wrapAngle(-headYawRadians))

        /** The calibration for a head rotation (its yaw). */
        fun fromHead(head: Quat): PoseCalibration = calibrate(yawOf(head))
    }
}
