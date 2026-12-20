package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.OBJECT_HIGHLIGHT_MAX_THICKNESS_M
import app.linkpoint.quest.xr.OBJECT_HIGHLIGHT_THICKNESS_M
import app.linkpoint.quest.xr.ObjectDrag
import app.linkpoint.quest.xr.ObjectTouchRay
import app.linkpoint.quest.xr.highlightEdgesFor
import app.linkpoint.quest.xr.highlightThicknessFor
import app.linkpoint.quest.xr.planObjectHighlight
import java.io.File
import kotlin.math.abs

/**
 * ProbeHarness section 593 (M6 step 539)
 * lives in its own file, like sections
 * 332-592. UNVERIFIED-ON-DEVICE.
 *
 * Steps 537-538 scaled the laser's hit
 * marker and beam with strike distance,
 * but the struck object's outline stayed
 * a fixed 10 mm: right up close,
 * thinning to nothing across the region.
 * It now grows with the hit distance
 * between the base thickness and a cap.
 * Docs: docs/M6-HIGHLIGHT-THICKNESS-SCALE.md.
 */
internal fun highlightThicknessScaleChecks(
    seed: File,
) {
    // --- 593. M6, highlight thickness
    // scale, step 539
    // (docs/M6-HIGHLIGHT-THICKNESS-SCALE.md).
    fun near(a: Float?, b: Float) =
        a != null && abs(a - b) < 1e-6f
    val box = SimObject(
        localId = 539L, fullId = null,
        position = Vec3(130f, 127.7f, 31.2f),
        rotation = Quat.IDENTITY,
        scale = Vec3(1f, 1f, 1f),
    )
    check("outline keeps its base thickness at and under 1 m") {
        near(highlightThicknessFor(1f), OBJECT_HIGHLIGHT_THICKNESS_M) &&
            near(highlightThicknessFor(0.25f), OBJECT_HIGHLIGHT_THICKNESS_M)
    }
    check("outline thickens in proportion past 1 m") {
        near(highlightThicknessFor(3f), 0.03f) &&
            near(highlightThicknessFor(4f), 0.04f)
    }
    check("outline stops thickening at the cap") {
        near(
            highlightThicknessFor(100f),
            OBJECT_HIGHLIGHT_MAX_THICKNESS_M,
        ) && OBJECT_HIGHLIGHT_MAX_THICKNESS_M >
            OBJECT_HIGHLIGHT_THICKNESS_M
    }
    check("a bad distance or base thickens nothing") {
        highlightThicknessFor(0f) == null &&
            highlightThicknessFor(-2f) == null &&
            highlightThicknessFor(Float.NaN) == null &&
            highlightThicknessFor(2f, 0f) == null &&
            highlightThicknessFor(2f, Float.NaN) == null
    }
    check("edges carry the thickness they are given") {
        val edges = highlightEdgesFor(box, 0.03f)
        edges?.size == 12 && edges.all {
            near(it.scale.y, 0.03f) && it.scale.y == it.scale.z
        }
    }
    check("a badly-thick outline plans nothing") {
        highlightEdgesFor(box, 0f) == null &&
            highlightEdgesFor(box, -0.01f) == null &&
            highlightEdgesFor(box, Float.NaN) == null
    }
    check("the plan scales its edges by the strike distance") {
        // Origin 4.5 m from the box centre, so the face
        // strike is 4 m out: edges 4 cm thick.
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(
            Vec3(125.5f, 127.7f, 31.2f), Vec3(1f, 0f, 0f), true,
        )
        val state = drag.step(ray, ray, 0f, 0f, listOf(box), 1_000_000L)
        val plan = planObjectHighlight(state, listOf(box))
        plan != null && near(plan.thicknessM, 0.04f) &&
            plan.edges.all { near(it.scale.y, 0.04f) } &&
            !plan.toString().contains("0.04")
    }
    val base = "app/src/main/kotlin/app/linkpoint/"
    val scene = File(
        seed,
        base + "quest/render/SyncedWorldScene.kt",
    ).readText()
    check("scene records the drawn outline thickness and resets it") {
        scene.contains("var highlightThicknessM") &&
            scene.contains(
                "highlightThicknessM = plan.thicknessM",
            ) &&
            scene.contains("highlightThicknessM = 0f")
    }
}
