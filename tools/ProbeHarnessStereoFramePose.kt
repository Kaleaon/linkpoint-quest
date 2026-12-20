package app.linkpoint.quest.tools

import app.linkpoint.core.xr.XrCameraRig
import app.linkpoint.core.xr.XrSessionState
import app.linkpoint.quest.xr.StereoEyePose
import app.linkpoint.quest.xr.StereoFrameDriver
import app.linkpoint.quest.xr.StereoHeadPose
import java.io.File
import kotlin.math.abs

/**
 * ProbeHarness section 605 (M6 step 551)
 * lives in its own file, like sections
 * 332-604. UNVERIFIED-ON-DEVICE.
 *
 * StereoFrame checked finiteness only:
 * a zero head/eye quaternion reached the
 * rig, whose rotate maps it to identity
 * (an invented forward frame), a huge
 * finite one overflowed the rig's norm
 * to the same identity, positions past
 * Float range narrowed to Infinity in
 * Filament, and a pair of past-90° FOV
 * angles passed the rig's tan() wrap as
 * a backwards frustum. Degenerate poses
 * and invalid FOVs are now refused at
 * the driver boundary; ordinary inputs
 * build bit-for-bit as before.
 * Docs: docs/M6-STEREO-FRAME-POSE.md.
 */
internal fun stereoFramePoseChecks(
    seed: File,
) {
    // --- 605. M6, stereo frame pose/FOV,
    // step 551
    // (docs/M6-STEREO-FRAME-POSE.md).
    val fov = XrCameraRig.XrFov(-0.8, 0.8, 0.8, -0.8)
    val identity = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
    fun pose(
        position: DoubleArray = doubleArrayOf(0.0, 0.0, 0.0),
        orientation: DoubleArray = identity,
        leftFov: XrCameraRig.XrFov = fov,
        rightFov: XrCameraRig.XrFov = fov,
        leftEye: StereoEyePose? = null,
        rightEye: StereoEyePose? = null,
    ) = StereoHeadPose(
        position, orientation, leftFov, rightFov,
        leftEye, rightEye,
    )
    fun eyePose(
        position: DoubleArray = doubleArrayOf(0.0, 0.0, 0.0),
        orientation: DoubleArray = identity,
    ) = StereoEyePose(position, orientation)
    fun skipped(p: StereoHeadPose): Boolean {
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024,
        )
        return driver.beginFrame(p) == null &&
            driver.framesSkipped == 1 &&
            driver.framesRendered == 0
    }
    fun built(p: StereoHeadPose) = StereoFrameDriver(
        { XrSessionState.SESSION_RUNNING }, 2048, 1024,
    ).beginFrame(p)
    check("degenerate head quaternion names no frame") {
        // Zero and under the 1e-6 floor, on
        // the IPD fallback and with valid
        // per-eye poses standing.
        skipped(pose(orientation = doubleArrayOf(0.0, 0.0, 0.0, 0.0))) &&
            skipped(pose(orientation = doubleArrayOf(0.0, 0.0, 0.0, 1e-7))) &&
            skipped(
                pose(
                    orientation = doubleArrayOf(0.0, 0.0, 0.0, 0.0),
                    leftEye = eyePose(),
                    rightEye = eyePose(),
                ),
            )
    }
    check("degenerate eye quaternion names no frame") {
        skipped(
            pose(
                leftEye = eyePose(
                    orientation = doubleArrayOf(0.0, 0.0, 0.0, 0.0),
                ),
                rightEye = eyePose(),
            ),
        ) && skipped(
            pose(
                leftEye = eyePose(),
                rightEye = eyePose(
                    orientation = doubleArrayOf(1e-7, 0.0, 0.0, 0.0),
                ),
            ),
        )
    }
    check("huge finite quaternion rotates, never identity by overflow") {
        // 1e200 identity-direction and a
        // 1e200 +90°-about-Z: forward +X,
        // then +Y — the rig's own norm
        // would overflow both to identity.
        val straight = built(
            pose(
                orientation = doubleArrayOf(0.0, 0.0, 0.0, 1e200),
            ),
        )
        val turned = built(
            pose(
                leftEye = eyePose(
                    orientation = doubleArrayOf(0.0, 0.0, 1e200, 1e200),
                ),
                rightEye = eyePose(
                    orientation = doubleArrayOf(0.0, 0.0, 1e200, 1e200),
                ),
            ),
        )
        straight != null && turned != null &&
            abs(straight.left.view.target[0] - 1.0) < 1e-12 &&
            abs(straight.left.view.target[1] + 0.032) < 1e-12 &&
            abs(turned.left.view.target[0]) < 1e-12 &&
            abs(turned.left.view.target[1] - 1.0) < 1e-12
    }
    check("non-unit quaternion above the floor still frames") {
        val scaled = built(
            pose(orientation = doubleArrayOf(0.0, 0.0, 0.0, 2.0)),
        )
        val tiny = built(
            pose(orientation = doubleArrayOf(0.0, 0.0, 0.0, 1e-3)),
        )
        scaled != null && tiny != null &&
            scaled.left.view.target.contentEquals(
                doubleArrayOf(1.0, -0.032, 0.0),
            ) && tiny.left.view.target.contentEquals(
                doubleArrayOf(1.0, -0.032, 0.0),
            )
    }
    check("inverted or empty FOV names no frame") {
        skipped(
            pose(
                leftFov = XrCameraRig.XrFov(0.8, -0.8, 0.8, -0.8),
            ),
        ) && skipped(
            pose(
                rightFov = XrCameraRig.XrFov(-0.8, 0.8, -0.8, 0.8),
            ),
        ) && skipped(
            pose(
                leftFov = XrCameraRig.XrFov(0.5, 0.5, 0.8, -0.8),
            ),
        )
    }
    check("past-90-degree FOV names no frame") {
        // 100°/170° pairs: tan() wraps, so
        // the rig's non-empty check passed
        // these as a backwards frustum.
        // Exactly 90° names no plane either.
        skipped(
            pose(
                leftFov = XrCameraRig.XrFov(1.75, 2.97, 0.8, -0.8),
            ),
        ) && skipped(
            pose(
                rightFov = XrCameraRig.XrFov(-0.8, 0.8, 2.97, 1.75),
            ),
        ) && skipped(
            pose(
                leftFov = XrCameraRig.XrFov(
                    -0.8, Math.PI / 2.0, 0.8, -0.8,
                ),
            ),
        )
    }
    check("non-finite FOV and past-Float-range positions name no frame") {
        skipped(
            pose(
                leftFov = XrCameraRig.XrFov(
                    -0.8, Double.POSITIVE_INFINITY, 0.8, -0.8,
                ),
            ),
        ) && skipped(
            pose(position = doubleArrayOf(1e39, 0.0, 0.0)),
        ) && skipped(
            pose(
                leftEye = eyePose(
                    position = doubleArrayOf(0.0, -1e39, 0.0),
                ),
                rightEye = eyePose(),
            ),
        )
    }
    check("ordinary frame is bit-for-bit the rig's") {
        val frame = built(pose())
        val wide = built(
            pose(
                position = doubleArrayOf(1e30, 0.0, 0.0),
                leftFov = XrCameraRig.XrFov(-1.5, 1.5, 1.5, -1.5),
                rightFov = XrCameraRig.XrFov(-1.5, 1.5, 1.5, -1.5),
            ),
        )
        frame != null && wide != null &&
            frame.left.view.eye.contentEquals(
                doubleArrayOf(0.0, -0.032, 0.0),
            ) && frame.left.view.target.contentEquals(
                doubleArrayOf(1.0, -0.032, 0.0),
            ) && frame.left.projection.contentEquals(
                XrCameraRig.fovToProjection(fov, 0.05, 512.0),
            )
    }
}
