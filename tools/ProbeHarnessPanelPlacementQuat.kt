package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.QuadImageSource
import app.linkpoint.quest.xr.VrPanelController
import app.linkpoint.quest.xr.VrPanelGeometry
import app.linkpoint.quest.xr.placePanelInFrontOfHead
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * ProbeHarness section 598 (M6 step 544)
 * lives in its own file, like sections
 * 332-597. UNVERIFIED-ON-DEVICE.
 *
 * Panel placement took the head
 * quaternion as reported: a zero one
 * rotated as identity (an invented
 * forward panel, its zero orientation
 * riding to the native quad layer), a
 * non-unit one distorted the forward
 * and the submitted orientation, a
 * huge finite one overflowed through
 * Float, and a non-finite position
 * placed a NaN centre. Degenerate and
 * non-finite now throw (the placement's
 * standing refusal), non-unit is
 * normalised, and the controller turns
 * the throw into a skipped frame that
 * acquires nothing. Docs:
 * docs/M6-PANEL-PLACEMENT-QUAT.md.
 */
internal fun panelPlacementQuatChecks(
    seed: File,
) {
    // --- 598. M6, panel placement
    // quaternion, step 544
    // (docs/M6-PANEL-PLACEMENT-QUAT.md).
    val origin = doubleArrayOf(0.0, 0.0, 0.0)
    val identity = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
    fun place(
        position: DoubleArray = origin,
        orientation: DoubleArray = identity,
    ) = placePanelInFrontOfHead(
        position, orientation, VrPanelGeometry.DEFAULT,
    )
    fun throws(block: () -> Unit): Boolean = try {
        block()
        false
    } catch (_: IllegalArgumentException) {
        true
    }
    fun samePose(
        a: app.linkpoint.quest.xr.VrPanelPose,
        b: app.linkpoint.quest.xr.VrPanelPose,
    ) = a.position.indices.all {
        abs(a.position[it] - b.position[it]) < 1e-6
    } && a.orientation.indices.all {
        abs(a.orientation[it] - b.orientation[it]) < 1e-6
    }
    check("a zero head quaternion places no panel") {
        throws { place(orientation = doubleArrayOf(0.0, 0.0, 0.0, 0.0)) } &&
            !throws { place() }
    }
    check("a head quaternion under the norm floor places no panel") {
        throws { place(orientation = doubleArrayOf(0.0, 0.0, 0.0, 5e-7)) }
    }
    check("a non-finite head pose places no panel") {
        throws {
            place(orientation = doubleArrayOf(0.0, 0.0, 0.0, Double.NaN))
        } && throws {
            place(position = doubleArrayOf(Double.POSITIVE_INFINITY, 0.0, 0.0))
        } && throws {
            place(position = doubleArrayOf(0.0, Double.NaN, 0.0))
        }
    }
    check("a scaled or negated head quaternion places as identity") {
        samePose(place(orientation = doubleArrayOf(0.0, 0.0, 0.0, 2.0)), place()) &&
            samePose(place(orientation = doubleArrayOf(0.0, 0.0, 0.0, 0.25)), place()) &&
            // Negated is the same rotation: same centre, the
            // orientation's sign is the runtime's own.
            place(orientation = doubleArrayOf(0.0, 0.0, 0.0, -3.0))
                .position.indices.all {
                    abs(
                        place(orientation = doubleArrayOf(0.0, 0.0, 0.0, -3.0))
                            .position[it] - place().position[it],
                    ) < 1e-6
                }
    }
    check("a scaled turn places as the unit turn does") {
        val half = 0.4
        val unit = doubleArrayOf(0.0, sin(half), 0.0, cos(half))
        val scaled = DoubleArray(4) { unit[it] * 3.0 }
        samePose(place(orientation = scaled), place(orientation = unit))
    }
    check("a huge finite head quaternion does not overflow") {
        samePose(
            place(orientation = doubleArrayOf(0.0, 0.0, 0.0, 1e200)),
            place(),
        )
    }
    check("the placed orientation is unit length") {
        val pose = place(orientation = doubleArrayOf(0.0, 0.0, 0.0, 7.0))
        val norm = kotlin.math.sqrt(
            pose.orientation.sumOf { it * it },
        )
        abs(norm - 1.0) < 1e-6
    }
    check("a degenerate head pose skips the frame, acquiring nothing") {
        var calls = 0
        val source = object : QuadImageSource {
            override fun acquireFilledImage(): Int? {
                calls++
                return 0
            }
        }
        val panel = VrPanelController(VrPanelGeometry.DEFAULT, source)
        panel.show()
        val layer = panel.layerForFrame(
            origin, doubleArrayOf(0.0, 0.0, 0.0, 0.0),
        )
        layer == null && calls == 0 &&
            panel.framesPanelFailed == 1 &&
            panel.framesPanelShown == 0 &&
            panel.layerForFrame(origin, identity) != null &&
            calls == 1 && panel.framesPanelShown == 1
    }
}
