package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.StereoFrustum
import java.io.File
import kotlin.math.abs

/**
 * ProbeHarness section 604 (M6 step 550)
 * lives in its own file, like sections
 * 332-603. UNVERIFIED-ON-DEVICE.
 *
 * StereoFrustum checked its inputs finite
 * but never its recovery: a tiny positive
 * m[0]/m[5] overflowed the width/height
 * to Infinity, a huge centre term
 * overflowed the centre, and the
 * empty-frustum check passed infinite
 * planes to Filament; finite planes past
 * Float range narrowed to Infinity there.
 * Recovered size, centres and planes must
 * now be finite and in Float range.
 * Docs: docs/M6-STEREO-FRUSTUM-PLANES.md.
 */
internal fun stereoFrustumPlanesChecks(
    seed: File,
) {
    // --- 604. M6, stereo frustum planes,
    // step 550
    // (docs/M6-STEREO-FRUSTUM-PLANES.md).
    fun matrix(
        m0: Double = 1.0,
        m2: Double = 0.0,
        m5: Double = 1.0,
        m6: Double = 0.0,
    ): DoubleArray {
        val m = DoubleArray(16)
        m[0] = m0
        m[2] = m2
        m[5] = m5
        m[6] = m6
        m[10] = -1.0
        m[11] = -1.0
        return m
    }
    fun rejects(
        m: DoubleArray,
        near: Double = 0.05,
        far: Double = 512.0,
    ): Boolean = try {
        StereoFrustum.fromProjection(m, near, far)
        false
    } catch (e: IllegalArgumentException) {
        true
    }
    check("tiny frustum scale recovers no infinite size") {
        rejects(matrix(m0 = 1e-320)) &&
            rejects(matrix(m5 = 1e-320))
    }
    check("huge frustum centre term recovers no infinite centre") {
        // Width/height 10 m at near 5: the
        // centre product itself overflows.
        rejects(matrix(m2 = 1e308), near = 5.0, far = 512.0) &&
            rejects(matrix(m6 = -1e308), near = 5.0, far = 512.0)
    }
    check("finite planes past Float range are refused") {
        // Width 1e39 m: finite in Double,
        // Infinity once Filament narrows it.
        rejects(matrix(m0 = 1e-40)) &&
            rejects(matrix(m5 = 1e-40))
    }
    check("near and far past Float range are refused") {
        // The planes themselves would be
        // small; near/far ride the same
        // Filament call and narrow there.
        rejects(
            matrix(m0 = 1e39, m5 = 1e39),
            near = 1e39,
            far = 2e39,
        )
    }
    check("underflowed frustum size names no frustum") {
        rejects(
            matrix(m0 = 1e308),
            near = 1e-308,
            far = 512.0,
        ) && rejects(
            matrix(m5 = 1e308),
            near = 1e-308,
            far = 512.0,
        )
    }
    check("ordinary frustum recovery is exact") {
        val planes = StereoFrustum.fromProjection(
            matrix(m0 = 2.0, m2 = 0.5, m5 = 4.0, m6 = -0.25),
            0.0625,
            512.0,
        )
        planes.left == -0.015625 &&
            planes.right == 0.046875 &&
            planes.bottom == -0.01953125 &&
            planes.top == 0.01171875
    }
    check("large planes inside Float range still recover") {
        val planes = StereoFrustum.fromProjection(
            matrix(m0 = 1e-38, m5 = 1e-38),
            0.05,
            512.0,
        )
        abs(planes.left + 5e36) < 1e22 &&
            abs(planes.right - 5e36) < 1e22 &&
            abs(planes.bottom + 5e36) < 1e22 &&
            abs(planes.top - 5e36) < 1e22 &&
            abs(planes.right) < Float.MAX_VALUE.toDouble()
    }
    check("centre term that swallows the size is refused") {
        // Centre 1e15 m is finite and in
        // range, but the 1e-293 m width is
        // lost in the addition: left and
        // right collapse to one plane, an
        // empty frustum, never a valid one.
        rejects(matrix(m0 = 1e292, m2 = 1e308))
    }
}
