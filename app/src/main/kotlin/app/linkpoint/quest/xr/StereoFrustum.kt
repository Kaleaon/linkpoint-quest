package app.linkpoint.quest.xr

/**
 * The asymmetric frustum behind a rig projection matrix, recovered
 * for Filament (`docs/M2-FILAMENT.md`).
 *
 * The stereo frame driver hands the renderer a projection matrix
 * from the vendored [app.linkpoint.core.xr.XrCameraRig]
 * (`fovToProjection`: row-major 4x4, OpenGL clip convention).
 * Filament's `Camera.setProjection(Projection, left, right, bottom,
 * top, near, far)` takes the frustum planes, not the matrix — so
 * this file inverts the rig's own `frustum()` construction exactly,
 * with no re-derived constants:
 *
 *   m[0] = 2n/(right-left),  m[2] = (right+left)/(right-left)
 *   m[5] = 2n/(top-bottom),  m[6] = (top+bottom)/(top-bottom)
 *
 * hence `right-left = 2n/m[0]`, `right+left = m[2]*(right-left)`,
 * and the same for top/bottom. `near` / `far` are the driver's own
 * planes ([StereoFrameContract.NEAR_METERS] /
 * [StereoFrameContract.FAR_METERS]) — the same values the driver
 * used to build the matrix, so the recovery is exact, not an
 * approximation. A matrix that is not a rig frustum (wrong size,
 * non-finite, non-positive `m[0]` / `m[5]`, empty frustum) throws
 * `IllegalArgumentException` — the renderer never guesses planes.
 *
 * Pure Kotlin, no Android imports, no Filament imports: the
 * harness checks the round-trip against the rig.
 */
object StereoFrustum {

    /** One eye's frustum planes at the near plane, in metres. */
    data class FrustumPlanes(
        val left: Double,
        val right: Double,
        val bottom: Double,
        val top: Double,
    )

    /**
     * Recovers the frustum planes behind the rig's row-major 4x4
     * projection [projection] (as built by
     * `XrCameraRig.fovToProjection` with the same [near] / [far]).
     * Throws `IllegalArgumentException` when the matrix is not a
     * usable rig frustum.
     */
    fun fromProjection(
        projection: DoubleArray,
        near: Double,
        far: Double,
    ): FrustumPlanes {
        require(projection.size == 16) {
            "projection matrix must have 16 components, was ${projection.size}"
        }
        require(projection.all { it.isFinite() }) {
            "non-finite projection matrix"
        }
        require(near > 0.0 && near.isFinite() && far > near && far.isFinite()) {
            "need 0 < near < far"
        }
        val m0 = projection[0]
        val m5 = projection[5]
        require(m0 > 0.0 && m5 > 0.0) {
            "projection matrix has non-positive scale (m[0]=$m0, m[5]=$m5)"
        }
        val width = 2.0 * near / m0
        val height = 2.0 * near / m5
        val horizontalCenter = projection[2] * width
        val verticalCenter = projection[6] * height
        val left = (horizontalCenter - width) / 2.0
        val right = (horizontalCenter + width) / 2.0
        val bottom = (verticalCenter - height) / 2.0
        val top = (verticalCenter + height) / 2.0
        require(right > left && top > bottom) {
            "projection matrix spans an empty frustum"
        }
        return FrustumPlanes(left, right, bottom, top)
    }
}
