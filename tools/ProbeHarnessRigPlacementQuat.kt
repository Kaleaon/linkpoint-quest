package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.xr.XrCameraRig
import app.linkpoint.quest.xr.RigPlacement
import app.linkpoint.quest.xr.StereoEyePose
import app.linkpoint.quest.xr.StereoHeadPose
import app.linkpoint.quest.xr.placeHeadPose
import app.linkpoint.quest.xr.placeRotationInRegion
import java.io.File
import kotlin.math.abs

/**
 * ProbeHarness section 599 (M6 step 545)
 * lives in its own file, like sections
 * 332-598. UNVERIFIED-ON-DEVICE.
 *
 * Rig placement checked only finiteness:
 * a zero head quaternion placed as an
 * invented identity facing, a non-unit
 * one distorted the basis change, and a
 * huge finite entry overflowed through
 * Float to infinity on its way to the
 * camera. Degenerate head/eye poses now
 * refuse placement (the caller renders
 * the verbatim LOCAL pose), non-unit is
 * normalised, and a degenerate rotation
 * stays where it was. Docs:
 * docs/M6-RIG-PLACEMENT-QUAT.md.
 */
internal fun rigPlacementQuatChecks(
    seed: File,
) {
    // --- 599. M6, rig placement
    // quaternion, step 545
    // (docs/M6-RIG-PLACEMENT-QUAT.md).
    val rig = RigPlacement(Vec3(128f, 128f, 30f), 0f)
    val identity = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
    fun headPose(
        position: DoubleArray = doubleArrayOf(0.0, 1.6, 0.0),
        orientation: DoubleArray = identity,
        leftEye: StereoEyePose? = StereoEyePose(
            doubleArrayOf(-0.032, 1.6, 0.0), identity,
        ),
        rightEye: StereoEyePose? = StereoEyePose(
            doubleArrayOf(0.032, 1.6, 0.0), identity,
        ),
    ) = StereoHeadPose(
        position = position,
        orientation = orientation,
        leftFov = XrCameraRig.XrFov(-0.8, 0.8, 0.8, -0.8),
        rightFov = XrCameraRig.XrFov(-0.8, 0.8, 0.8, -0.8),
        leftEyePose = leftEye,
        rightEyePose = rightEye,
        predictedDisplayTimeNs = 123456789L,
    )
    fun sameOrientation(
        a: StereoHeadPose?,
        b: StereoHeadPose?,
    ): Boolean = a != null && b != null &&
        a.orientation.indices.all {
            abs(a.orientation[it] - b.orientation[it]) < 1e-6
        }
    check("a zero head quaternion refuses rig placement") {
        placeHeadPose(
            headPose(orientation = doubleArrayOf(0.0, 0.0, 0.0, 0.0)), rig,
        ) == null && placeHeadPose(headPose(), rig) != null
    }
    check("an under-floor head or zero eye quaternion refuses placement") {
        placeHeadPose(
            headPose(orientation = doubleArrayOf(0.0, 0.0, 0.0, 5e-7)), rig,
        ) == null && placeHeadPose(
            headPose(
                leftEye = StereoEyePose(
                    doubleArrayOf(-0.032, 1.6, 0.0),
                    doubleArrayOf(0.0, 0.0, 0.0, 0.0),
                ),
            ),
            rig,
        ) == null
    }
    check("a scaled head quaternion places as identity does") {
        val placed = placeHeadPose(headPose(), rig)
        sameOrientation(
            placeHeadPose(
                headPose(orientation = doubleArrayOf(0.0, 0.0, 0.0, 2.0)), rig,
            ),
            placed,
        ) && sameOrientation(
            placeHeadPose(
                headPose(orientation = doubleArrayOf(0.0, 0.0, 0.0, 0.25)), rig,
            ),
            placed,
        )
    }
    check("a huge finite head quaternion places without overflowing") {
        val placed = placeHeadPose(
            headPose(orientation = doubleArrayOf(0.0, 0.0, 0.0, 1e200)), rig,
        )
        placed != null &&
            placed.orientation.all { it.isFinite() } &&
            sameOrientation(placed, placeHeadPose(headPose(), rig))
    }
    check("a position past the Float range refuses placement") {
        placeHeadPose(
            headPose(position = doubleArrayOf(1e200, 1.6, 0.0)), rig,
        ) == null && placeHeadPose(
            headPose(
                rightEye = StereoEyePose(
                    doubleArrayOf(0.032, 1e200, 0.0), identity,
                ),
            ),
            rig,
        ) == null
    }
    check("a degenerate rotation stays where it was") {
        val zero = placeRotationInRegion(Quat(0f, 0f, 0f, 0f), rig)
        val nan = placeRotationInRegion(Quat(0f, 0f, 0f, Float.NaN), rig)
        zero.x == 0f && zero.y == 0f && zero.z == 0f && zero.w == 0f &&
            nan.w.isNaN()
    }
    check("a scaled rotation places as the unit rotation does") {
        val unit = placeRotationInRegion(Quat(0f, 0f, 0f, 1f), rig)
        val scaled = placeRotationInRegion(Quat(0f, 0f, 0f, 3f), rig)
        val a = unit.rotate(Vec3(1f, 0f, 0f))
        val b = scaled.rotate(Vec3(1f, 0f, 0f))
        abs(a.x - b.x) < 1e-6f && abs(a.y - b.y) < 1e-6f &&
            abs(a.z - b.z) < 1e-6f
    }
    check("a huge rotation places as identity; a bad offset leaves it") {
        val huge = placeRotationInRegion(Quat(0f, 0f, 0f, 1e38f), rig)
        val forward = huge.rotate(Vec3(1f, 0f, 0f))
        val untouched = placeRotationInRegion(
            Quat(0f, 0f, 0f, 2f),
            RigPlacement(Vec3(128f, 128f, 30f), Float.NaN),
        )
        abs(forward.x - 1f) < 1e-6f && abs(forward.y) < 1e-6f &&
            abs(forward.z) < 1e-6f && untouched.w == 2f
    }
}
