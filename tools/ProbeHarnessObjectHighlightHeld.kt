package app.linkpoint.quest.tools

import app.linkpoint.quest.render.HIGHLIGHT_APPEARANCE
import app.linkpoint.quest.render.HIGHLIGHT_HELD_APPEARANCE
import app.linkpoint.quest.render.INDICATOR_FACE_APPEARANCE
import app.linkpoint.quest.render.LASER_APPEARANCE
import app.linkpoint.quest.render.highlightAppearanceFor
import java.io.File

/**
 * ProbeHarness section 582 (M6 step 528)
 * lives in its own file, like sections
 * 332-581. UNVERIFIED-ON-DEVICE.
 *
 * The step-25 highlight doc named a
 * held-state colour as a later step:
 * hover and hold wore the same teal,
 * so the outline said which object
 * but not whether it was grabbed.
 * Held is amber now (the face
 * indicator's colour), hover stays
 * the laser's teal, and the scene
 * rebuilds the edge entities when
 * the held state flips. No check
 * claims an outline drew on a
 * headset. Docs:
 * docs/M6-OBJECT-HIGHLIGHT-HELD.md.
 */
internal fun objectHighlightHeldChecks(
    seed: File,
) {
    // --- 582. M6, held highlight
    // colour, step 528
    // (docs/M6-OBJECT-HIGHLIGHT-HELD.md).
    check("hover keeps the laser teal") {
        highlightAppearanceFor(false) ===
            HIGHLIGHT_APPEARANCE &&
            HIGHLIGHT_APPEARANCE.color
                .contentEquals(LASER_APPEARANCE.color)
    }
    check("held wears amber") {
        highlightAppearanceFor(true) ===
            HIGHLIGHT_HELD_APPEARANCE &&
            HIGHLIGHT_HELD_APPEARANCE.color
                .contentEquals(
                    INDICATOR_FACE_APPEARANCE.color,
                )
    }
    check("hover and held differ at a glance") {
        !HIGHLIGHT_APPEARANCE.color.contentEquals(
            HIGHLIGHT_HELD_APPEARANCE.color,
        )
    }
    check("both outlines are opaque") {
        HIGHLIGHT_APPEARANCE.color[3] == 1f &&
            HIGHLIGHT_HELD_APPEARANCE.color[3] == 1f
    }
    check("neither outline is fullbright") {
        !HIGHLIGHT_APPEARANCE.fullbright &&
            !HIGHLIGHT_HELD_APPEARANCE.fullbright
    }
    val scene = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/render/SyncedWorldScene.kt",
    ).readText()
    check("a held flip rebuilds the edges") {
        scene.contains(
            "highlightHeld != plan.held",
        ) && scene.contains(
            "rebuildHighlightEntities(" +
                "plan.edges.size, cube, plan.held, plan.groundPlane)",
        )
    }
    check("the rebuild picks by held state") {
        scene.contains(
            "materials.face(" +
                "highlightAppearanceFor(held, groundPlane)",
        )
    }
    check("clearing still drops the outline") {
        scene.contains("highlightHeld = false") &&
            scene.contains("highlightEntities.clear()")
    }
}
