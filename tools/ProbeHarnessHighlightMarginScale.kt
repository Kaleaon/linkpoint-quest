package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.OBJECT_HIGHLIGHT_MARGIN_M
import app.linkpoint.quest.xr.OBJECT_HIGHLIGHT_MAX_MARGIN_M
import app.linkpoint.quest.xr.OBJECT_HIGHLIGHT_MAX_THICKNESS_M
import app.linkpoint.quest.xr.OBJECT_HIGHLIGHT_THICKNESS_M
import app.linkpoint.quest.xr.ObjectDrag
import app.linkpoint.quest.xr.ObjectTouchRay
import app.linkpoint.quest.xr.highlightEdgesFor
import app.linkpoint.quest.xr.highlightMarginFor
import app.linkpoint.quest.xr.planObjectHighlight
import java.io.File
import kotlin.math.abs

/**
 * ProbeHarness section 595 (M6 step 541)
 * lives in its own file, like sections
 * 332-594. UNVERIFIED-ON-DEVICE.
 *
 * Step 539 thickened the struck object's
 * outline with distance (to a 5 cm cap)
 * but the margin stayed a fixed 15 mm,
 * so a capped edge centred 15 mm off
 * the face sank 10 mm into the object.
 * The margin now keeps its base ratio
 * to the thickness. Docs:
 * docs/M6-HIGHLIGHT-MARGIN-SCALE.md.
 */
internal fun highlightMarginScaleChecks(
    seed: File,
) {
    // --- 595. M6, highlight margin
    // scale, step 541
    // (docs/M6-HIGHLIGHT-MARGIN-SCALE.md).
    fun near(a: Float?, b: Float) =
        a != null && abs(a - b) < 1e-6f
    val box = SimObject(
        localId = 541L, fullId = null,
        position = Vec3(130f, 127.7f, 31.2f),
        rotation = Quat.IDENTITY,
        scale = Vec3(1f, 1f, 1f),
    )
    check("outline keeps its base margin at base thickness") {
        near(
            highlightMarginFor(OBJECT_HIGHLIGHT_THICKNESS_M),
            OBJECT_HIGHLIGHT_MARGIN_M,
        ) && near(highlightMarginFor(0.005f), OBJECT_HIGHLIGHT_MARGIN_M)
    }
    check("margin grows in proportion to the thickness") {
        near(highlightMarginFor(0.02f), 0.03f) &&
            near(highlightMarginFor(0.04f), 0.06f)
    }
    check("margin stops growing at the cap") {
        near(
            highlightMarginFor(OBJECT_HIGHLIGHT_MAX_THICKNESS_M),
            OBJECT_HIGHLIGHT_MAX_MARGIN_M,
        ) && near(highlightMarginFor(0.5f), OBJECT_HIGHLIGHT_MAX_MARGIN_M) &&
            OBJECT_HIGHLIGHT_MAX_MARGIN_M > OBJECT_HIGHLIGHT_MARGIN_M
    }
    check("a bad thickness margins nothing") {
        highlightMarginFor(0f) == null &&
            highlightMarginFor(-0.01f) == null &&
            highlightMarginFor(Float.NaN) == null &&
            highlightMarginFor(Float.POSITIVE_INFINITY) == null
    }
    check("thick edges stand clear of the faces") {
        // 4 cm edges: margin 6 cm, so the unit box's
        // half is 0.56 and each edge is 1.12 long; the
        // edge's inner side clears the face by 4 cm.
        val edges = highlightEdgesFor(box, 0.04f)
        edges?.size == 12 && edges.all {
            abs(it.scale.x - 1.12f) < 1e-4f
        } && edges.any {
            abs(it.center.y - (127.7f + 0.56f)) < 1e-4f &&
                abs(it.center.z - (31.2f + 0.56f)) < 1e-4f
        }
    }
    check("a badly-margined outline plans nothing") {
        highlightEdgesFor(box, 0.02f, 0f) == null &&
            highlightEdgesFor(box, 0.02f, -0.01f) == null &&
            highlightEdgesFor(box, 0.02f, Float.NaN) == null
    }
    check("the plan scales its margin by the strike distance") {
        // Origin 4.5 m from the box centre, so the face
        // strike is 4 m out: 4 cm edges, 6 cm margin.
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(
            Vec3(125.5f, 127.7f, 31.2f), Vec3(1f, 0f, 0f), true,
        )
        val state = drag.step(ray, ray, 0f, 0f, listOf(box), 1_000_000L)
        val plan = planObjectHighlight(state, listOf(box))
        plan != null && near(plan.thicknessM, 0.04f) &&
            near(plan.marginM, 0.06f) &&
            plan.edges.all { abs(it.scale.x - 1.12f) < 1e-4f } &&
            !plan.toString().contains("0.06")
    }
    val base = "app/src/main/kotlin/app/linkpoint/"
    val scene = File(
        seed,
        base + "quest/render/SyncedWorldScene.kt",
    ).readText()
    check("scene records the drawn outline margin and resets it") {
        scene.contains("var highlightMarginM") &&
            scene.contains(
                "highlightMarginM = plan.marginM",
            ) &&
            scene.contains("highlightMarginM = 0f")
    }
}
