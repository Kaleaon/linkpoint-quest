package app.linkpoint.quest.tools

import app.linkpoint.core.tracking.JointId
import app.linkpoint.core.tracking.Provenance
import app.linkpoint.quest.xr.CaptureSampler
import app.linkpoint.quest.xr.HAND_JOINT_COUNT
import app.linkpoint.quest.xr.NativeXrSample
import app.linkpoint.quest.xr.SAMPLE_BODY_JOINTS
import app.linkpoint.quest.xr.XrBodyJointSample
import app.linkpoint.quest.xr.XrBodySample
import app.linkpoint.quest.xr.XrControllerSample
import app.linkpoint.quest.xr.XrFrameCallFacts
import app.linkpoint.quest.xr.XrHandJointSample
import app.linkpoint.quest.xr.XrHandSample
import app.linkpoint.quest.xr.XrSampleBridge
import app.linkpoint.quest.xr.XrSampleCreateFacts
import app.linkpoint.quest.xr.XrSampleFacts
import app.linkpoint.quest.xr.XrSampleKind
import app.linkpoint.quest.xr.XrSamplePose
import app.linkpoint.quest.xr.xrOrientationToAvatarLocal
import java.io.File

/**
 * ProbeHarness section 602 (M6 step 548)
 * lives in its own file, like sections
 * 332-601. UNVERIFIED-ON-DEVICE.
 *
 * CaptureSampler converted every sampled
 * orientation through the trunk's
 * normalizedQuat: a zero or non-finite
 * head / body / wrist / grip / gaze
 * orientation became an invented identity
 * at TRACKED provenance (or tracked gaze),
 * a huge finite entry overflowed the
 * Float norm to a zero quaternion, and
 * the hand's wristOrientationValid flag
 * was ignored outright. Degenerate
 * orientations now name no rotation:
 * the head fails the sample, body joints
 * keep the estimator, wrist/hand fall
 * back or absent, gaze is head-gaze.
 * Docs: docs/M6-CAPTURE-SAMPLER-QUAT.md.
 */
internal fun captureSamplerQuatChecks(
    seed: File,
) {
    // --- 602. M6, capture sampler
    // quaternion, step 548
    // (docs/M6-CAPTURE-SAMPLER-QUAT.md).
    val identity = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
    val zero = doubleArrayOf(0.0, 0.0, 0.0, 0.0)
    fun facts(
        gazeOrientation: DoubleArray = identity,
        gazeValid: Boolean = false,
        bodyValid: Boolean = false,
        pelvisOrientation: DoubleArray = identity,
        leftWristOrientation: DoubleArray = identity,
        leftWristOrientationValid: Boolean = true,
        leftGripOrientation: DoubleArray = identity,
        handsValid: Boolean = true,
    ): XrSampleFacts {
        fun controller(
            x: Double,
            gripOrientation: DoubleArray,
        ): XrControllerSample {
            val grip = XrSamplePose(
                doubleArrayOf(x, 1.2, -0.3), gripOrientation, true,
            )
            val aim = XrSamplePose(
                doubleArrayOf(x, 1.2, -0.3), identity, true,
            )
            return XrControllerSample(grip, aim, 0.5f, 0.25f)
        }
        fun hand(
            x: Double,
            wristOrientation: DoubleArray,
            wristOrientationValid: Boolean,
        ): XrHandSample {
            val joints = (0 until HAND_JOINT_COUNT).map { j ->
                val k = j - 1
                XrHandJointSample(
                    doubleArrayOf(x, 1.2 - 0.02 * k, -0.3 - 0.02 * k),
                    handsValid, handsValid,
                )
            }
            return XrHandSample(
                handsValid, joints,
                wristOrientation, wristOrientationValid,
            )
        }
        val bodyJoints = SAMPLE_BODY_JOINTS.associateWith { id ->
            XrBodyJointSample(
                doubleArrayOf(0.0, 0.9, 0.0),
                if (id == JointId.PELVIS) pelvisOrientation else identity,
                bodyValid,
            )
        }
        return XrSampleFacts(
            XrSampleKind.OK, "", null, 123456789L,
            gaze = XrSamplePose(
                doubleArrayOf(0.0, 1.66, 0.0), gazeOrientation, gazeValid,
            ),
            leftController = controller(-0.3, leftGripOrientation),
            rightController = controller(0.3, identity),
            leftHand = hand(
                -0.3, leftWristOrientation, leftWristOrientationValid,
            ),
            rightHand = hand(0.3, identity, true),
            body = XrBodySample(bodyValid, bodyJoints),
        )
    }
    fun sampler(f: XrSampleFacts): CaptureSampler {
        val bridge = object : XrSampleBridge {
            override fun create() = XrSampleCreateFacts(
                XrSampleKind.OK, "", null,
                true, true, true, true, "default",
            )
            override fun sample(
                displayTimeNs: Long,
                sampleEye: Boolean,
                sampleHands: Boolean,
                sampleBody: Boolean,
            ) = f
            override fun destroy() =
                XrFrameCallFacts(true, "", null)
        }
        val native = NativeXrSample(bridge)
        native.create()
        return CaptureSampler(native)
    }
    val headPos = doubleArrayOf(0.0, 1.66, 0.0)
    fun solve(
        f: XrSampleFacts,
        headOrientation: DoubleArray = identity,
    ) = sampler(f).sampleFrame(headPos, headOrientation, 1_000_000L)

    check("a degenerate sampled orientation names no rotation") {
        xrOrientationToAvatarLocal(zero) == null &&
            xrOrientationToAvatarLocal(
                doubleArrayOf(0.0, 0.0, 0.0, 5e-7),
            ) == null &&
            xrOrientationToAvatarLocal(
                doubleArrayOf(0.0, 0.0, 0.0, Double.NaN),
            ) == null &&
            xrOrientationToAvatarLocal(
                doubleArrayOf(
                    0.0, 0.0, Double.POSITIVE_INFINITY, 1.0,
                ),
            ) == null &&
            xrOrientationToAvatarLocal(
                doubleArrayOf(0.0, 0.0, 1.0),
            ) == null
    }
    check("scaled and huge sampled orientations convert as unit") {
        val unit = xrOrientationToAvatarLocal(identity)
        unit != null &&
            xrOrientationToAvatarLocal(
                doubleArrayOf(0.0, 0.0, 0.0, 2.0),
            ) == unit &&
            xrOrientationToAvatarLocal(
                doubleArrayOf(0.0, 0.0, 0.0, 0.25),
            ) == unit &&
            xrOrientationToAvatarLocal(
                doubleArrayOf(0.0, 0.0, 0.0, 1e200),
            ) == unit
    }
    check("a zero head orientation fails the sample, identity solves") {
        val s = sampler(facts())
        val failed = s.sampleFrame(headPos, zero, 1_000_000L)
        val ok = s.sampleFrame(headPos, identity, 2_000_000L)
        failed == null && s.samplesFailed == 1 &&
            ok != null && s.samplesOk == 1
    }
    check("a valid-flagged zero gaze is head-gaze fallback") {
        val degenerate = solve(
            facts(gazeOrientation = zero, gazeValid = true),
        )
        val real = solve(
            facts(gazeOrientation = identity, gazeValid = true),
        )
        degenerate != null && degenerate.gaze == null &&
            real != null && real.gaze != null
    }
    check("a zero body pelvis orientation keeps the estimator") {
        val degenerate = solve(
            facts(bodyValid = true, pelvisOrientation = zero),
        )
        val real = solve(facts(bodyValid = true))
        degenerate?.pose?.joints?.get(JointId.PELVIS)
            ?.provenance != Provenance.TRACKED &&
            real?.pose?.joints?.get(JointId.PELVIS)
                ?.provenance == Provenance.TRACKED
    }
    check("a zero or invalid-flagged wrist falls back to the grip") {
        val zeroWrist = solve(
            facts(leftWristOrientation = zero),
        )
        val flaggedInvalid = solve(
            facts(leftWristOrientationValid = false),
        )
        zeroWrist?.pose?.leftHand != null &&
            flaggedInvalid?.pose?.leftHand != null
    }
    check("zero wrist and zero grip leave hand and wrist absent") {
        val solved = solve(
            facts(
                leftWristOrientation = zero,
                leftGripOrientation = zero,
            ),
        )
        solved != null && solved.pose.leftHand == null &&
            solved.pose.joints[JointId.WRIST_LEFT] == null
    }
    check("a huge finite grip orientation still drives the hand") {
        val solved = solve(
            facts(
                handsValid = false,
                leftGripOrientation =
                    doubleArrayOf(0.0, 0.0, 0.0, 1e200),
            ),
        )
        solved?.pose?.leftHand != null &&
            solved.pose.joints[JointId.WRIST_LEFT]
                ?.provenance == Provenance.TRACKED
    }
}
