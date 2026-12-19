package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.LASER_HIT_MARKER_MAX_SIZE_M
import app.linkpoint.quest.xr.LASER_HIT_MARKER_SIZE_M
import app.linkpoint.quest.xr.PanelLaser
import app.linkpoint.quest.xr.laserHitMarkerSizeFor
import app.linkpoint.quest.xr.planLaserHitMarker
import java.io.File
import kotlin.math.abs

/**
 * ProbeHarness section 591 (M6 step 537)
 * lives in its own file, like sections
 * 332-590. UNVERIFIED-ON-DEVICE.
 *
 * Step 536's hit marker was a fixed
 * 2 cm cube: right on a near panel,
 * invisible on a far object strike.
 * It now grows with the beam's length
 * between the base size and a cap, so
 * the dot keeps its apparent size.
 * Docs: docs/M6-LASER-HIT-MARKER-SCALE.md.
 */
internal fun laserHitMarkerScaleChecks(
    seed: File,
) {
    // --- 591. M6, laser hit marker
    // scale, step 537
    // (docs/M6-LASER-HIT-MARKER-SCALE.md).
    fun near(a: Float?, b: Float) =
        a != null && abs(a - b) < 1e-6f
    check("marker keeps its base size at and under 1 m") {
        near(laserHitMarkerSizeFor(1f), LASER_HIT_MARKER_SIZE_M) &&
            near(laserHitMarkerSizeFor(0.25f), LASER_HIT_MARKER_SIZE_M)
    }
    check("marker grows in proportion past 1 m") {
        near(laserHitMarkerSizeFor(3f), 0.06f) &&
            near(laserHitMarkerSizeFor(5f), 0.10f)
    }
    check("marker stops growing at the cap") {
        near(
            laserHitMarkerSizeFor(100f),
            LASER_HIT_MARKER_MAX_SIZE_M,
        ) && LASER_HIT_MARKER_MAX_SIZE_M >
            LASER_HIT_MARKER_SIZE_M
    }
    check("a bad distance or base sizes nothing") {
        laserHitMarkerSizeFor(0f) == null &&
            laserHitMarkerSizeFor(-2f) == null &&
            laserHitMarkerSizeFor(Float.NaN) == null &&
            laserHitMarkerSizeFor(2f, 0f) == null &&
            laserHitMarkerSizeFor(2f, Float.NaN) == null
    }
    check("a far strike plans a bigger cube on the point") {
        val plan = planLaserHitMarker(
            PanelLaser(
                Vec3(0f, 1.2f, 0f),
                Vec3(0f, 1.2f, -5f),
                hit = true,
            ),
        )
        plan != null &&
            near(plan.scale.x, 0.10f) &&
            plan.scale.x == plan.scale.y &&
            plan.scale.y == plan.scale.z &&
            plan.center.z == -5f
    }
    check("a near strike keeps the step-536 dot") {
        val plan = planLaserHitMarker(
            PanelLaser(
                Vec3(0f, 0f, 0f),
                Vec3(0f, 0f, -0.5f),
                hit = true,
            ),
        )
        plan != null &&
            near(plan.scale.x, LASER_HIT_MARKER_SIZE_M)
    }
    check("a degenerate or non-finite beam gets no marker") {
        planLaserHitMarker(
            PanelLaser(
                Vec3(1f, 1f, 1f),
                Vec3(1f, 1f, 1f),
                hit = true,
            ),
        ) == null &&
            planLaserHitMarker(
                PanelLaser(
                    Vec3(Float.NaN, 0f, 0f),
                    Vec3(0f, 0f, -1f),
                    hit = true,
                ),
            ) == null
    }
    val base = "app/src/main/kotlin/app/linkpoint/"
    val scene = File(
        seed,
        base + "quest/render/SyncedWorldScene.kt",
    ).readText()
    check("scene records the drawn marker size and resets it") {
        scene.contains("var laserHitMarkerSizeM") &&
            scene.contains(
                "laserHitMarkerSizeM = markerPlan.scale.x",
            ) &&
            scene.contains("laserHitMarkerSizeM = 0f")
    }
}
