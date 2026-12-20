package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.PANEL_POINTER_MIN_QUAT_NORM
import app.linkpoint.quest.xr.PanelPointer
import app.linkpoint.quest.xr.VrPanelGeometry
import app.linkpoint.quest.xr.VrPanelPose
import app.linkpoint.quest.xr.XrControllerSample
import app.linkpoint.quest.xr.XrSamplePose
import app.linkpoint.quest.xr.panelRayHit
import java.io.File
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * ProbeHarness section 597 (M6 step 543)
 * lives in its own file, like sections
 * 332-596. UNVERIFIED-ON-DEVICE.
 *
 * The panel pointer refused a malformed
 * aim/panel pose but took both
 * quaternions as reported: a zero
 * quaternion rotates as identity in the
 * trunk math, inventing a forward aim
 * (a hover, even a click, nobody pointed)
 * or an identity-facing panel, and a
 * non-unit one distorts the ray and the
 * hit UV. Degenerate now hits nothing
 * and draws no laser; non-unit is
 * normalised. Docs:
 * docs/M6-PANEL-POINTER-QUAT.md.
 */
internal fun panelPointerQuatChecks(
    seed: File,
) {
    // --- 597. M6, panel pointer
    // quaternion, step 543
    // (docs/M6-PANEL-POINTER-QUAT.md).
    val identity = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
    val panel = VrPanelPose(
        doubleArrayOf(0.0, 0.0, -1.2), identity,
    )
    fun aim(
        orientation: DoubleArray,
        y: Double = 0.0,
    ) = XrSamplePose(
        doubleArrayOf(0.0, y, 0.0), orientation, true,
    )
    fun hit(orientation: DoubleArray, y: Double = 0.0) =
        panelRayHit(aim(orientation, y), panel, VrPanelGeometry.DEFAULT)
    check("a zero aim quaternion hits nothing") {
        hit(doubleArrayOf(0.0, 0.0, 0.0, 0.0)) == null &&
            hit(identity) != null
    }
    check("an aim under the norm floor hits nothing") {
        val tiny = PANEL_POINTER_MIN_QUAT_NORM / 2
        hit(doubleArrayOf(0.0, 0.0, 0.0, tiny)) == null &&
            PANEL_POINTER_MIN_QUAT_NORM > 0.0
    }
    check("a zero panel quaternion hits nothing") {
        panelRayHit(
            aim(identity),
            VrPanelPose(
                doubleArrayOf(0.0, 0.0, -1.2),
                doubleArrayOf(0.0, 0.0, 0.0, 0.0),
            ),
            VrPanelGeometry.DEFAULT,
        ) == null
    }
    check("a scaled or negated aim hits as identity does") {
        hit(doubleArrayOf(0.0, 0.0, 0.0, 2.0)) == hit(identity) &&
            hit(doubleArrayOf(0.0, 0.0, 0.0, 0.25)) == hit(identity) &&
            hit(doubleArrayOf(0.0, 0.0, 0.0, -1.0)) == hit(identity)
    }
    check("a scaled panel hits as the unit panel does") {
        panelRayHit(
            aim(identity),
            VrPanelPose(
                doubleArrayOf(0.0, 0.0, -1.2),
                doubleArrayOf(0.0, 0.0, 0.0, 3.0),
            ),
            VrPanelGeometry.DEFAULT,
        ) == hit(identity)
    }
    check("a scaled turn aims as the unit turn does") {
        // Pitched down at the panel centre from 0.6 m above.
        val half = -atan2(0.6, 1.2) / 2
        val unit = doubleArrayOf(sin(half), 0.0, 0.0, cos(half))
        val scaled = DoubleArray(4) { unit[it] * 3.0 }
        hit(scaled, y = 0.6) == hit(unit, y = 0.6) &&
            hit(unit, y = 0.6) != null
    }
    check("a huge finite quaternion does not overflow its norm") {
        hit(doubleArrayOf(0.0, 0.0, 0.0, 1e200)) == hit(identity) &&
            panelRayHit(
                aim(identity),
                VrPanelPose(
                    doubleArrayOf(0.0, 0.0, -1.2),
                    doubleArrayOf(0.0, 0.0, 0.0, 1e200),
                ),
                VrPanelGeometry.DEFAULT,
            ) == hit(identity)
    }
    check("a degenerate aim hovers nothing and draws no laser") {
        val controller = XrControllerSample(
            XrSamplePose.INVALID,
            aim(doubleArrayOf(0.0, 0.0, 0.0, 0.0)),
            1f, 0f,
        )
        val state = PanelPointer().step(
            controller, controller,
            doubleArrayOf(0.0, 0.0, 0.0), identity,
            VrPanelGeometry.DEFAULT, 1_000_000_000L,
        )
        !state.hovering && state.hit == null &&
            state.laser == null && state.clicks == 0
    }
}
