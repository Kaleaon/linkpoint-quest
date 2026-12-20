package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.PANEL_LASER_MAX_THICKNESS_M
import app.linkpoint.quest.xr.PANEL_LASER_THICKNESS_M
import app.linkpoint.quest.xr.PanelLaser
import app.linkpoint.quest.xr.laserThicknessFor
import app.linkpoint.quest.xr.planPanelLaser
import java.io.File
import kotlin.math.abs

/**
 * ProbeHarness section 592 (M6 step 538)
 * lives in its own file, like sections
 * 332-591. UNVERIFIED-ON-DEVICE.
 *
 * Step 537 scaled the hit marker with
 * strike distance, but the beam itself
 * stayed a fixed 5 mm: right on a near
 * panel, thinning to nothing on a far
 * object strike. It now grows with the
 * beam's length between the base
 * thickness and a cap, so the beam
 * keeps its apparent thickness.
 * Docs: docs/M6-LASER-THICKNESS-SCALE.md.
 */
internal fun laserThicknessScaleChecks(
    seed: File,
) {
    // --- 592. M6, laser thickness
    // scale, step 538
    // (docs/M6-LASER-THICKNESS-SCALE.md).
    fun near(a: Float?, b: Float) =
        a != null && abs(a - b) < 1e-6f
    check("beam keeps its base thickness at and under 1 m") {
        near(laserThicknessFor(1f), PANEL_LASER_THICKNESS_M) &&
            near(laserThicknessFor(0.25f), PANEL_LASER_THICKNESS_M)
    }
    check("beam thickens in proportion past 1 m") {
        near(laserThicknessFor(3f), 0.015f) &&
            near(laserThicknessFor(4f), 0.02f)
    }
    check("beam stops thickening at the cap") {
        near(
            laserThicknessFor(100f),
            PANEL_LASER_MAX_THICKNESS_M,
        ) && PANEL_LASER_MAX_THICKNESS_M >
            PANEL_LASER_THICKNESS_M
    }
    check("a bad length or base thickens nothing") {
        laserThicknessFor(0f) == null &&
            laserThicknessFor(-2f) == null &&
            laserThicknessFor(Float.NaN) == null &&
            laserThicknessFor(2f, 0f) == null &&
            laserThicknessFor(2f, Float.NaN) == null
    }
    check("a far beam plans thicker along its length") {
        val plan = planPanelLaser(
            PanelLaser(
                Vec3(0f, 1.2f, 0f),
                Vec3(0f, 1.2f, -4f),
                hit = true,
            ),
        )
        plan != null &&
            near(plan.scale.x, 4f) &&
            near(plan.scale.y, 0.02f) &&
            plan.scale.y == plan.scale.z &&
            plan.center.z == -2f
    }
    check("a near beam keeps the old 5 mm thickness") {
        val plan = planPanelLaser(
            PanelLaser(
                Vec3(0f, 0f, 0f),
                Vec3(0f, 0f, -0.5f),
                hit = true,
            ),
        )
        plan != null &&
            near(plan.scale.y, PANEL_LASER_THICKNESS_M) &&
            plan.scale.y == plan.scale.z
    }
    check("a degenerate, non-finite or badly-thick beam plans nothing") {
        val laser = PanelLaser(
            Vec3(0f, 0f, 0f),
            Vec3(0f, 0f, -1f),
            hit = true,
        )
        planPanelLaser(
            PanelLaser(Vec3(1f, 1f, 1f), Vec3(1f, 1f, 1f)),
        ) == null &&
            planPanelLaser(
                PanelLaser(
                    Vec3(Float.NaN, 0f, 0f),
                    Vec3(0f, 0f, -1f),
                ),
            ) == null &&
            planPanelLaser(laser, 0f) == null &&
            planPanelLaser(laser, Float.NaN) == null
    }
    val base = "app/src/main/kotlin/app/linkpoint/"
    val scene = File(
        seed,
        base + "quest/render/SyncedWorldScene.kt",
    ).readText()
    check("scene records the drawn beam thickness and resets it") {
        scene.contains("var laserThicknessM") &&
            scene.contains(
                "laserThicknessM = plan.scale.y",
            ) &&
            scene.contains("laserThicknessM = 0f")
    }
}
