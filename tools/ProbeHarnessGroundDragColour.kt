package app.linkpoint.quest.tools

import app.linkpoint.quest.render.HIGHLIGHT_APPEARANCE
import app.linkpoint.quest.render.HIGHLIGHT_GROUND_APPEARANCE
import app.linkpoint.quest.render.HIGHLIGHT_HELD_APPEARANCE
import app.linkpoint.quest.render.LASER_APPEARANCE
import app.linkpoint.quest.render.highlightAppearanceFor
import app.linkpoint.quest.render.laserAppearanceFor
import java.io.File

/**
 * ProbeHarness section 584 (M6 step 530)
 * lives in its own file, like sections
 * 332-583. UNVERIFIED-ON-DEVICE.
 *
 * Steps 528/529 made a held grab amber
 * on outline and beam, but a grip-engaged
 * ground-plane drag (step 26) read the
 * same amber as a viewer-plane drag —
 * the plane mode showed only on the
 * status line. A held ground-plane grab
 * now wears violet on both; hover and
 * panel stay teal, viewer-plane held
 * stays amber. No check claims a beam
 * drew on a headset. Docs:
 * docs/M6-GROUND-DRAG-COLOUR.md.
 */
internal fun groundDragColourChecks(
    seed: File,
) {
    // --- 584. M6, ground-plane drag
    // colour, step 530
    // (docs/M6-GROUND-DRAG-COLOUR.md).
    check("held ground-plane outline is violet") {
        highlightAppearanceFor(true, true) ===
            HIGHLIGHT_GROUND_APPEARANCE
    }
    check("held ground-plane beam shares the violet") {
        laserAppearanceFor(true, true) ===
            HIGHLIGHT_GROUND_APPEARANCE &&
            laserAppearanceFor(true, true) ===
                highlightAppearanceFor(true, true)
    }
    check("viewer-plane held stays amber") {
        highlightAppearanceFor(true, false) ===
            HIGHLIGHT_HELD_APPEARANCE &&
            laserAppearanceFor(true, false) ===
                HIGHLIGHT_HELD_APPEARANCE
    }
    check("ground flag alone never recolours hover or panel") {
        highlightAppearanceFor(false, true) ===
            HIGHLIGHT_APPEARANCE &&
            laserAppearanceFor(false, true) ===
                LASER_APPEARANCE
    }
    check("violet differs from amber and teal, opaque") {
        !HIGHLIGHT_GROUND_APPEARANCE.color
            .contentEquals(HIGHLIGHT_HELD_APPEARANCE.color) &&
            !HIGHLIGHT_GROUND_APPEARANCE.color
                .contentEquals(HIGHLIGHT_APPEARANCE.color) &&
            HIGHLIGHT_GROUND_APPEARANCE.color[3] == 1f
    }
    val highlight = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/VrObjectHighlight.kt",
    ).readText()
    check("the plan carries ground-plane only while held") {
        highlight.contains(
            "groundPlane = state.held && state.groundPlane",
        )
    }
    val scene = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/render/SyncedWorldScene.kt",
    ).readText()
    check("a ground-plane flip rebuilds beam and outline") {
        scene.contains(
            "laserGroundPlane != groundPlane || laserHit != hit)) clearLaser()",
        ) && scene.contains(
            "highlightGroundPlane != plan.groundPlane",
        )
    }
    check("drawn ground-plane state is recorded and reset") {
        scene.contains("laserGroundPlane = groundPlane") &&
            scene.contains("highlightGroundPlane = plan.groundPlane") &&
            scene.contains("laserGroundPlane = false") &&
            scene.contains("highlightGroundPlane = false")
    }
}
