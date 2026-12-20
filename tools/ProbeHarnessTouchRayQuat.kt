package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.ObjectTouchRay
import app.linkpoint.quest.xr.RigPlacement
import app.linkpoint.quest.xr.XrSamplePose
import app.linkpoint.quest.xr.regionTouchRay
import java.io.File
import kotlin.math.abs

/**
 * ProbeHarness section 600 (M6 step 546)
 * lives in its own file, like sections
 * 332-599. UNVERIFIED-ON-DEVICE.
 *
 * regionTouchRay checked only finiteness:
 * a zero aim quaternion read as a valid
 * forward ray (object grab/touch + laser
 * from a facing nobody reported), a huge
 * finite aim entry or aim position
 * overflowed through Float to infinity
 * and still read valid. Degenerate aim
 * now reads invalid, non-unit is
 * normalised in Double, and a position
 * past the Float range or a non-finite
 * rig placement is invalid. Docs:
 * docs/M6-TOUCH-RAY-QUAT.md.
 */
internal fun touchRayQuatChecks(
    seed: File,
) {
    // --- 600. M6, touch ray
    // quaternion, step 546
    // (docs/M6-TOUCH-RAY-QUAT.md).
    val rig = RigPlacement(Vec3(128f, 128f, 30f), 0f)
    val identity = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
    fun aim(
        position: DoubleArray = doubleArrayOf(0.3, 1.2, -0.3),
        orientation: DoubleArray = identity,
        valid: Boolean = true,
    ) = XrSamplePose(position, orientation, valid)
    fun sameRay(a: ObjectTouchRay, b: ObjectTouchRay): Boolean =
        a.valid && b.valid &&
            abs(a.origin.x - b.origin.x) < 1e-6f &&
            abs(a.origin.y - b.origin.y) < 1e-6f &&
            abs(a.origin.z - b.origin.z) < 1e-6f &&
            abs(a.direction.x - b.direction.x) < 1e-6f &&
            abs(a.direction.y - b.direction.y) < 1e-6f &&
            abs(a.direction.z - b.direction.z) < 1e-6f
    check("a zero aim quaternion is an invalid touch ray") {
        !regionTouchRay(
            aim(orientation = doubleArrayOf(0.0, 0.0, 0.0, 0.0)), rig,
        ).valid && regionTouchRay(aim(), rig).valid
    }
    check("an under-floor or non-finite aim quaternion is invalid") {
        !regionTouchRay(
            aim(orientation = doubleArrayOf(0.0, 0.0, 0.0, 5e-7)), rig,
        ).valid && !regionTouchRay(
            aim(orientation = doubleArrayOf(0.0, 0.0, 0.0, Double.NaN)), rig,
        ).valid && !regionTouchRay(
            aim(
                orientation = doubleArrayOf(
                    0.0, 0.0, Double.POSITIVE_INFINITY, 1.0,
                ),
            ),
            rig,
        ).valid
    }
    check("a scaled aim quaternion rays as identity does") {
        val placed = regionTouchRay(aim(), rig)
        sameRay(
            regionTouchRay(
                aim(orientation = doubleArrayOf(0.0, 0.0, 0.0, 2.0)), rig,
            ),
            placed,
        ) && sameRay(
            regionTouchRay(
                aim(orientation = doubleArrayOf(0.0, 0.0, 0.0, 0.25)), rig,
            ),
            placed,
        )
    }
    check("a huge finite aim quaternion rays without overflowing") {
        val ray = regionTouchRay(
            aim(orientation = doubleArrayOf(0.0, 0.0, 0.0, 1e200)), rig,
        )
        ray.direction.x.isFinite() && ray.direction.y.isFinite() &&
            ray.direction.z.isFinite() &&
            sameRay(ray, regionTouchRay(aim(), rig))
    }
    check("an aim position past the Float range is invalid") {
        !regionTouchRay(
            aim(position = doubleArrayOf(1e200, 1.2, -0.3)), rig,
        ).valid && !regionTouchRay(
            aim(position = doubleArrayOf(0.3, Double.NaN, -0.3)), rig,
        ).valid
    }
    check("a scaled rotated aim rays as the unit rotation does") {
        val unit = regionTouchRay(
            aim(
                orientation = doubleArrayOf(
                    0.0, 0.7071067811865476, 0.0, 0.7071067811865476,
                ),
            ),
            rig,
        )
        val scaled = regionTouchRay(
            aim(
                orientation = doubleArrayOf(
                    0.0, 2.1213203435596424, 0.0, 2.1213203435596424,
                ),
            ),
            rig,
        )
        unit.valid &&
            (abs(unit.direction.x - 1f) > 0.1f ||
                abs(unit.direction.y) > 0.1f) &&
            sameRay(scaled, unit)
    }
    check("a non-finite rig placement is an invalid touch ray") {
        !regionTouchRay(
            aim(), RigPlacement(Vec3(128f, 128f, 30f), Float.NaN),
        ).valid && !regionTouchRay(
            aim(),
            RigPlacement(Vec3(Float.POSITIVE_INFINITY, 128f, 30f), 0f),
        ).valid
    }
    check("wrong aim sizes and an invalid aim stay invalid") {
        !regionTouchRay(
            aim(position = doubleArrayOf(0.3, 1.2)), rig,
        ).valid && !regionTouchRay(
            aim(orientation = doubleArrayOf(0.0, 0.0, 1.0)), rig,
        ).valid && !regionTouchRay(aim(valid = false), rig).valid &&
            !regionTouchRay(XrSamplePose.INVALID, rig).valid
    }
}
