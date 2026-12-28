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
import app.linkpoint.quest.xr.xrPositionToAvatarLocal
import java.io.File

/**
 * ProbeHarness section 603 (M6 step 549)
 * lives in its own file, like sections
 * 332-602. UNVERIFIED-ON-DEVICE.
 *
 * CaptureSampler converted every sampled
 * position with an unchecked Double ->
 * Float narrowing: a wrong size threw, a
 * non-finite or past-Float-range entry
 * became a NaN/Infinity Vec3 claimed
 * TRACKED (body joints over the
 * estimator, wrist/grip targets, hand
 * joints), and a huge finite head
 * position fed Infinity into the torso
 * estimator. Degenerate positions now
 * name no place: the head fails the
 * sample, body joints keep the estimator,
 * wrist/hand fall back or absent, and a
 * hand needs every joint convertible.
 * Docs: docs/M6-CAPTURE-SAMPLER-POSITION.md.
 */
internal fun captureSamplerPositionChecks(
    seed: File,
) {
    // --- 603. M6, capture sampler
    // position, step 549
    // (docs/M6-CAPTURE-SAMPLER-POSITION.md).
    val identity = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
    val huge = doubleArrayOf(1e300, 1.2, -0.3)
    fun facts(
        bodyValid: Boolean = false,
        pelvisPosition: DoubleArray =
            doubleArrayOf(0.0, 0.9, 0.0),
        leftGripPosition: DoubleArray =
            doubleArrayOf(-0.3, 1.2, -0.3),
        leftWristJointPosition: DoubleArray? = null,
        leftFingerJointPosition: DoubleArray? = null,
        handsValid: Boolean = true,
    ): XrSampleFacts {
        fun controller(
            x: Double,
            gripPosition: DoubleArray,
        ): XrControllerSample {
            val grip = XrSamplePose(
                gripPosition, identity, true,
            )
            val aim = XrSamplePose(
                doubleArrayOf(x, 1.2, -0.3), identity, true,
            )
            return XrControllerSample(grip, aim, 0.5f, 0.25f)
        }
        fun hand(
            x: Double,
            wristJointPosition: DoubleArray?,
            fingerJointPosition: DoubleArray?,
        ): XrHandSample {
            val joints = (0 until HAND_JOINT_COUNT).map { j ->
                val k = j - 1
                val position = when {
                    j == 1 && wristJointPosition != null ->
                        wristJointPosition
                    j == 10 && fingerJointPosition != null ->
                        fingerJointPosition
                    else -> doubleArrayOf(
                        x, 1.2 - 0.02 * k, -0.3 - 0.02 * k,
                    )
                }
                XrHandJointSample(
                    position, handsValid, handsValid,
                )
            }
            return XrHandSample(
                handsValid, joints, identity, true,
            )
        }
        val bodyJoints = SAMPLE_BODY_JOINTS.associateWith { id ->
            XrBodyJointSample(
                if (id == JointId.PELVIS) pelvisPosition
                else doubleArrayOf(0.0, 0.9, 0.0),
                identity,
                bodyValid,
            )
        }
        return XrSampleFacts(
            XrSampleKind.OK, "", null, 123456789L,
            gaze = XrSamplePose(
                doubleArrayOf(0.0, 1.66, 0.0), identity, false,
            ),
            leftController = controller(-0.3, leftGripPosition),
            rightController = controller(
                0.3, doubleArrayOf(0.3, 1.2, -0.3),
            ),
            leftHand = hand(
                -0.3,
                leftWristJointPosition,
                leftFingerJointPosition,
            ),
            rightHand = hand(0.3, null, null),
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
        headPosition: DoubleArray = headPos,
    ) = sampler(f).sampleFrame(headPosition, identity, 1_000_000L)

    check("a degenerate sampled position names no place") {
        xrPositionToAvatarLocal(
            doubleArrayOf(1.0, 2.0),
        ) == null &&
            xrPositionToAvatarLocal(
                doubleArrayOf(1.0, 2.0, 3.0, 4.0),
            ) == null &&
            xrPositionToAvatarLocal(
                doubleArrayOf(Double.NaN, 0.0, 0.0),
            ) == null &&
            xrPositionToAvatarLocal(
                doubleArrayOf(
                    0.0, Double.POSITIVE_INFINITY, 0.0,
                ),
            ) == null &&
            xrPositionToAvatarLocal(
                doubleArrayOf(
                    0.0, 0.0, Double.NEGATIVE_INFINITY,
                ),
            ) == null &&
            xrPositionToAvatarLocal(huge) == null &&
            xrPositionToAvatarLocal(
                doubleArrayOf(-1e300, 0.0, 0.0),
            ) == null
    }
    check("ordinary and Float-boundary positions convert exactly") {
        val v = xrPositionToAvatarLocal(
            doubleArrayOf(1.0, 2.0, 3.0),
        )
        val edge = xrPositionToAvatarLocal(
            doubleArrayOf(
                Float.MAX_VALUE.toDouble(), 0.0, 0.0,
            ),
        )
        v != null && v.x == -3.0f && v.y == -1.0f &&
            v.z == 2.0f &&
            edge != null && edge.y == -Float.MAX_VALUE &&
            edge.y.isFinite()
    }
    check("a huge finite head position fails the sample, normal solves") {
        val s = sampler(facts())
        val failed = s.sampleFrame(
            doubleArrayOf(0.0, 1e300, 0.0), identity, 1_000_000L,
        )
        val ok = s.sampleFrame(headPos, identity, 2_000_000L)
        failed == null && s.samplesFailed == 1 &&
            ok != null && s.samplesOk == 1
    }
    check("a huge body pelvis position keeps the estimator") {
        val degenerate = solve(
            facts(bodyValid = true, pelvisPosition = huge),
        )
        val real = solve(facts(bodyValid = true))
        degenerate?.pose?.joints?.get(JointId.PELVIS)
            ?.provenance != Provenance.TRACKED &&
            real?.pose?.joints?.get(JointId.PELVIS)
                ?.provenance == Provenance.TRACKED
    }
    check("a degenerate wrist-joint position falls back to the grip") {
        val solved = solve(
            facts(leftWristJointPosition = huge),
        )
        solved?.pose?.leftHand != null &&
            solved.pose.joints[JointId.WRIST_LEFT]
                ?.provenance == Provenance.TRACKED
    }
    check("a degenerate grip position leaves hand and wrist absent") {
        val solved = solve(
            facts(
                handsValid = false,
                leftGripPosition = huge,
            ),
        )
        solved != null && solved.pose.leftHand == null &&
            solved.pose.joints[JointId.WRIST_LEFT] == null
    }
    check("one degenerate finger joint is never a partial hand") {
        // The wrist joint itself converts, so
        // the arm wrist stands TRACKED; the
        // hand must not: with the grip also
        // degenerate there is no fallback, so
        // a partial tracked hand would show.
        val solved = solve(
            facts(
                leftFingerJointPosition = huge,
                leftGripPosition = huge,
            ),
        )
        solved != null && solved.pose.leftHand == null &&
            solved.pose.joints[JointId.WRIST_LEFT]
                ?.provenance == Provenance.TRACKED
    }
    check("a large in-range grip position still drives the hand") {
        val solved = solve(
            facts(
                handsValid = false,
                leftGripPosition =
                    doubleArrayOf(-0.3, 1e18, -0.3),
            ),
        )
        solved?.pose?.leftHand != null &&
            solved.pose.joints[JointId.WRIST_LEFT]
                ?.provenance == Provenance.TRACKED
    }
}
