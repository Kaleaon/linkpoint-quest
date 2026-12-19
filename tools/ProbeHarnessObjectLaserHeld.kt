package app.linkpoint.quest.tools

import app.linkpoint.quest.render.HIGHLIGHT_HELD_APPEARANCE
import app.linkpoint.quest.render.LASER_APPEARANCE
import app.linkpoint.quest.render.highlightAppearanceFor
import app.linkpoint.quest.render.laserAppearanceFor
import java.io.File

/**
 * ProbeHarness section 583 (M6 step 529)
 * lives in its own file, like sections
 * 332-582. UNVERIFIED-ON-DEVICE.
 *
 * Step 528 turned the held outline
 * amber, but the beam ending on it
 * stayed teal, so beam and outline
 * disagreed about the grab. The
 * laser wears the held amber while
 * a grab is held and the panel teal
 * otherwise; the scene rebuilds the
 * beam entity when the held state
 * flips. No check claims a beam drew
 * on a headset. Docs:
 * docs/M6-OBJECT-LASER-HELD.md.
 */
internal fun objectLaserHeldChecks(
    seed: File,
) {
    // --- 583. M6, held laser colour,
    // step 529
    // (docs/M6-OBJECT-LASER-HELD.md).
    check("hover and panel keep the teal beam") {
        laserAppearanceFor(false) ===
            LASER_APPEARANCE
    }
    check("held wears the outline amber") {
        laserAppearanceFor(true) ===
            HIGHLIGHT_HELD_APPEARANCE &&
            laserAppearanceFor(true) ===
                highlightAppearanceFor(true)
    }
    check("held beam differs from hover beam") {
        !laserAppearanceFor(true).color
            .contentEquals(
                laserAppearanceFor(false).color,
            )
    }
    check("both beams are opaque") {
        laserAppearanceFor(true).color[3] == 1f &&
            laserAppearanceFor(false).color[3] == 1f
    }
    val scene = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/render/SyncedWorldScene.kt",
    ).readText()
    check("the beam reads held from the highlight plan") {
        scene.contains(
            "highlightPlan?.held == true",
        )
    }
    check("a held flip rebuilds the beam") {
        scene.contains(
            "laserHeld != held || laserGroundPlane != groundPlane || laserHit != hit)) clearLaser()",
        ) && scene.contains(
            "materials.face(laserAppearanceFor(held, groundPlane, hit)",
        )
    }
    check("the drawn beam records its held state") {
        scene.contains("laserHeld = held")
    }
    check("clearing resets the held beam") {
        scene.contains("laserHeld = false")
    }
}
