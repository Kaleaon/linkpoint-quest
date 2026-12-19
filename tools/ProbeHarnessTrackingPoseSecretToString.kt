package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.ArmPose
import app.linkpoint.core.tracking.AvatarKinematics
import app.linkpoint.core.tracking.Finger
import app.linkpoint.core.tracking.FingerBone
import app.linkpoint.core.tracking.HandPose
import app.linkpoint.core.tracking.HandSide
import app.linkpoint.core.tracking.JointId
import app.linkpoint.core.tracking.JointPose
import app.linkpoint.core.tracking.PoseCalibration
import app.linkpoint.core.tracking.Provenance
import app.linkpoint.core.tracking.TorsoEstimator
import app.linkpoint.core.tracking.TrackedPose
import app.linkpoint.core.tracking.TrackingCapabilities
import app.linkpoint.core.tracking.TwoBoneResult
import java.io.File

/**
 * ProbeHarness section 587 (M6 step 533)
 * lives in its own file, like sections
 * 332-586. UNVERIFIED-ON-DEVICE.
 *
 * Step 496 redacted JointPose itself,
 * but the core tracking pose containers
 * still used generated toStrings: the
 * two-bone result printed its positions
 * through the vendored Vec3 word, and
 * the arm / hand / tracked / torso words
 * nested their joints whole (the torso
 * also printed body yaw and crouch), the
 * proxy part printed its transform, and
 * the calibration printed the wearer's
 * facing at the CALIBRATE tap.
 * Docs: docs/M6-TRACKING-POSE-SECRET-TOSTRING.md.
 */
internal fun trackingPoseSecretToStringChecks(
    seed: File,
) {
    // --- 587. M6, tracking pose secret
    // toString, step 533
    // (docs/M6-TRACKING-POSE-SECRET-TOSTRING.md).
    val joint = JointPose(
        Vec3(533.25f, 533.5f, 533.75f),
        Quat(0.53325f, 0f, 0f, 1f),
        Provenance.TRACKED,
    )
    val twoBone = TwoBoneResult(
        Vec3(533.25f, 0f, 0f),
        Vec3(0f, 533.5f, 0f),
        Vec3(0f, 0f, 533.75f),
        reachedTarget = true,
        clampedDistance = 0.533f,
    )
    check("two-bone word hides positions, reach stays") {
        val word = twoBone.toString()
        !word.contains("533.25") &&
            !word.contains("533.5") &&
            !word.contains("533.75") &&
            word.contains("root=<redacted>") &&
            word.contains("middle=<redacted>") &&
            word.contains("end=<redacted>") &&
            word.contains("reachedTarget=true") &&
            word.contains("clampedDistance=0.533") &&
            twoBone.middle.y == 533.5f
    }
    val arm = ArmPose(joint, joint, joint, reachedTarget = false)
    check("arm word hides joints, reach stays") {
        val word = arm.toString()
        !word.contains("533.25") &&
            word == "ArmPose(shoulder=<redacted>, " +
            "elbow=<redacted>, wrist=<redacted>, " +
            "reachedTarget=false)" &&
            arm.wrist == joint
    }
    val hand = HandPose(
        HandSide.LEFT,
        joint,
        mapOf(FingerBone(Finger.INDEX, 1) to joint),
        mapOf(Finger.INDEX to joint),
    )
    check("hand word hides joints, side and counts stay") {
        val word = hand.toString()
        !word.contains("533.25") &&
            word.contains("side=LEFT") &&
            word.contains("wrist=<redacted>") &&
            word.contains("fingers=1") &&
            word.contains("tips=1") &&
            hand.finger(Finger.INDEX, 1) == joint
    }
    val tracked = TrackedPose(
        533_000_000L,
        mapOf(JointId.HEAD to joint),
        leftHand = hand,
    )
    check("tracked word hides joints, timestamp stays") {
        val word = tracked.toString()
        !word.contains("533.25") &&
            word.contains("timestampNanos=533000000") &&
            word.contains("joints=1") &&
            word.contains("leftHand=true") &&
            word.contains("rightHand=false") &&
            tracked.joint(JointId.HEAD) == joint
    }
    val torso = TorsoEstimator.TorsoPose(
        joint, joint, joint, joint, joint,
        bodyYaw = 0.53325f,
        crouch = 0.5335f,
    )
    check("torso word hides joints, yaw and crouch") {
        val word = torso.toString()
        !word.contains("533.25") &&
            !word.contains("0.53325") &&
            !word.contains("0.5335") &&
            word.contains("head=<redacted>") &&
            word.contains("bodyYaw=<redacted>") &&
            word.contains("crouch=<redacted>") &&
            torso.bodyYaw == 0.53325f
    }
    val part = AvatarKinematics.ProxyPart(
        Vec3(533.25f, 0f, 0f),
        Quat(0.53325f, 0f, 0f, 1f),
        Vec3(0.5335f, 0.5335f, 533.75f),
        AvatarKinematics.ProxyPartKind.LIMB,
    )
    check("proxy part word hides transform, kind stays") {
        val word = part.toString()
        !word.contains("533.25") &&
            !word.contains("0.53325") &&
            !word.contains("533.75") &&
            word.contains("center=<redacted>") &&
            word.contains("rotation=<redacted>") &&
            word.contains("scale=<redacted>") &&
            word.contains("kind=LIMB") &&
            part.center.x == 533.25f
    }
    check("calibration word hides facing, isSet stays") {
        val calibration = PoseCalibration(0.53325f)
        val word = calibration.toString()
        !word.contains("0.53325") &&
            word.contains("yawOffsetRadians=<redacted>") &&
            word.contains("isSet=true") &&
            calibration.yawOffsetRadians == 0.53325f &&
            // Judged public: capability enums
            // carry no wearer data and stay
            // printable whole.
            TrackingCapabilities.NONE.toString()
                .contains("bodyTracking=ABSENT")
    }
    check("all seven overrides stand in source") {
        val base = "app/src/main/kotlin/app/linkpoint/" +
            "core/tracking/"
        fun overrides(path: String): Int =
            File(seed, path).readText()
                .split("override fun toString").size - 1
        // TrackingTypes: step 496's JointPose
        // plus TrackedPose. TwoBoneIk: the
        // result and the arm. The rest one
        // each.
        overrides(base + "TrackingTypes.kt") == 2 &&
            overrides(base + "TwoBoneIk.kt") == 2 &&
            overrides(base + "HandMapper.kt") == 1 &&
            overrides(base + "TorsoEstimator.kt") == 1 &&
            overrides(base + "AvatarKinematics.kt") == 1 &&
            overrides(base + "PoseCalibration.kt") == 1
    }
}
