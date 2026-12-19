package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.LASER_HIT_MARKER_SIZE_M
import app.linkpoint.quest.xr.PANEL_LASER_THICKNESS_M
import app.linkpoint.quest.xr.PanelLaser
import app.linkpoint.quest.xr.planLaserHitMarker
import java.io.File

/**
 * ProbeHarness section 590 (M6 step 536)
 * lives in its own file, like sections
 * 332-589. UNVERIFIED-ON-DEVICE.
 *
 * Steps 528-535 coloured the beam by
 * state — held amber, ground-plane
 * violet, striking teal, striking
 * nothing dim grey — but nothing marked
 * where a striking beam lands; the eye
 * had to follow the beam to its end.
 * A small cube now sits on the strike
 * point in the beam's own colour, and
 * only there: no strike, no marker.
 * Docs: docs/M6-LASER-HIT-MARKER.md.
 */
internal fun laserHitMarkerChecks(
    seed: File,
) {
    // --- 590. M6, laser hit marker,
    // step 536
    // (docs/M6-LASER-HIT-MARKER.md).
    check("a striking beam marks its strike point") {
        val plan = planLaserHitMarker(
            PanelLaser(
                Vec3(0f, 1.2f, 0f),
                Vec3(0.5f, 1.1f, -1.5f),
                hit = true,
            ),
        )
        plan != null &&
            plan.center.x == 0.5f &&
            plan.center.y == 1.1f &&
            plan.center.z == -1.5f
    }
    check("a beam striking nothing gets no marker") {
        planLaserHitMarker(
            PanelLaser(
                Vec3(0f, 1.2f, 0f),
                Vec3(0f, 1.2f, -3f),
            ),
        ) == null
    }
    check("marker is a cube wider than the beam") {
        val plan = planLaserHitMarker(
            PanelLaser(
                Vec3(0f, 0f, 0f),
                Vec3(0f, 0f, -1f),
                hit = true,
            ),
        )
        plan != null &&
            plan.scale.x == LASER_HIT_MARKER_SIZE_M &&
            plan.scale.y == LASER_HIT_MARKER_SIZE_M &&
            plan.scale.z == LASER_HIT_MARKER_SIZE_M &&
            LASER_HIT_MARKER_SIZE_M >
            PANEL_LASER_THICKNESS_M
    }
    check("marker rotation is identity") {
        val plan = planLaserHitMarker(
            PanelLaser(
                Vec3(0f, 0f, 0f),
                Vec3(1f, 2f, 3f),
                hit = true,
            ),
        )
        plan != null &&
            plan.rotation.x == 0f &&
            plan.rotation.y == 0f &&
            plan.rotation.z == 0f &&
            plan.rotation.w == 1f
    }
    check("a non-finite strike gets no marker") {
        planLaserHitMarker(
            PanelLaser(
                Vec3(0f, 0f, 0f),
                Vec3(Float.NaN, 0f, -1f),
                hit = true,
            ),
        ) == null &&
            planLaserHitMarker(
                PanelLaser(
                    Vec3(0f, 0f, 0f),
                    Vec3(0f, Float.POSITIVE_INFINITY, -1f),
                    hit = true,
                ),
            ) == null
    }
    check("a non-positive size gets no marker") {
        val laser = PanelLaser(
            Vec3(0f, 0f, 0f),
            Vec3(0f, 0f, -1f),
            hit = true,
        )
        planLaserHitMarker(laser, 0f) == null &&
            planLaserHitMarker(laser, -0.02f) == null &&
            planLaserHitMarker(laser, Float.NaN) == null &&
            planLaserHitMarker(laser, 0.05f)?.scale?.x == 0.05f
    }
    val base = "app/src/main/kotlin/app/linkpoint/"
    val scene = File(
        seed,
        base + "quest/render/SyncedWorldScene.kt",
    ).readText()
    check("scene draws marker in the beam colour") {
        scene.contains("planLaserHitMarker(it)") &&
            scene.contains("laserHitMarkerEntity = created") &&
            scene.contains("val laserHitMarkerDrawn")
    }
    check("marker clears with the beam and on no-hit") {
        scene.contains("clearLaserHitMarker()") &&
            scene.indexOf("private fun clearLaser()") <
            scene.indexOf(
                "clearLaserHitMarker()",
                scene.indexOf("private fun clearLaser()"),
            ) &&
            scene.contains("laserHitMarkerEntity = null")
    }
}
