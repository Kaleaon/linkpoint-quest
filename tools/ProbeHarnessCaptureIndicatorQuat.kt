package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.CAPTURE_INDICATOR_MIN_QUAT_NORM
import app.linkpoint.quest.xr.planCaptureIndicator
import java.io.File
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * ProbeHarness section 596 (M6 step 542)
 * lives in its own file, like sections
 * 332-595. UNVERIFIED-ON-DEVICE.
 *
 * The capture indicator refused a
 * malformed head pose but took the head
 * quaternion as reported: a zero
 * quaternion collapsed both dots onto
 * the head, and a non-unit one scaled
 * every dot offset by its norm. A
 * degenerate quaternion now plans
 * nothing and a non-unit one is
 * normalised. Docs:
 * docs/M6-CAPTURE-INDICATOR-QUAT.md.
 */
internal fun captureIndicatorQuatChecks(
    seed: File,
) {
    // --- 596. M6, capture indicator
    // quaternion, step 542
    // (docs/M6-CAPTURE-INDICATOR-QUAT.md).
    val head = doubleArrayOf(0.0, 1.66, 0.0)
    val identity = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
    fun centerOf(quat: DoubleArray) =
        planCaptureIndicator(head, quat, true, true)
            ?.dots?.firstOrNull()?.center
    check("a zero head quaternion plans no indicator") {
        planCaptureIndicator(
            head, doubleArrayOf(0.0, 0.0, 0.0, 0.0), true, true,
        ) == null
    }
    check("a quaternion under the norm floor plans nothing") {
        val tiny = CAPTURE_INDICATOR_MIN_QUAT_NORM / 2
        planCaptureIndicator(
            head, doubleArrayOf(0.0, 0.0, 0.0, tiny), true, true,
        ) == null && CAPTURE_INDICATOR_MIN_QUAT_NORM > 0.0
    }
    check("a scaled identity places the dots as identity does") {
        centerOf(doubleArrayOf(0.0, 0.0, 0.0, 2.0)) ==
            centerOf(identity) &&
            centerOf(doubleArrayOf(0.0, 0.0, 0.0, 0.25)) ==
            centerOf(identity)
    }
    check("a scaled turn places the dots as the unit turn does") {
        val s = sqrt(0.5)
        centerOf(doubleArrayOf(0.0, 3.0 * s, 0.0, 3.0 * s)) ==
            centerOf(doubleArrayOf(0.0, s, 0.0, s))
    }
    check("a negated quaternion is the same rotation") {
        centerOf(doubleArrayOf(0.0, 0.0, 0.0, -1.0)) ==
            centerOf(identity)
    }
    check("a huge finite quaternion does not overflow its norm") {
        centerOf(doubleArrayOf(0.0, 0.0, 0.0, 1e200)) ==
            centerOf(identity)
    }
    check("the plan carries the reported norm, redacted") {
        val plan = planCaptureIndicator(
            head, doubleArrayOf(0.0, 0.0, 0.0, 2.0), true, false,
        )
        plan != null && abs(plan.headQuatNorm - 2.0) < 1e-12 &&
            !plan.toString().contains("2.0")
    }
    val base = "app/src/main/kotlin/app/linkpoint/"
    val scene = File(
        seed,
        base + "quest/render/SyncedWorldScene.kt",
    ).readText()
    check("scene records the indicator norm and resets it") {
        scene.contains("var captureIndicatorHeadQuatNorm") &&
            scene.contains(
                "captureIndicatorHeadQuatNorm = plan?.headQuatNorm ?: 0.0",
            )
    }
}
