package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.render.HIGHLIGHT_GROUND_APPEARANCE
import app.linkpoint.quest.render.HIGHLIGHT_HELD_APPEARANCE
import app.linkpoint.quest.render.LASER_APPEARANCE
import app.linkpoint.quest.render.LASER_NO_HIT_APPEARANCE
import app.linkpoint.quest.render.laserAppearanceFor
import app.linkpoint.quest.xr.PanelLaser
import app.linkpoint.quest.xr.objectTouchLaser
import java.io.File

/**
 * ProbeHarness section 589 (M6 step 535)
 * lives in its own file, like sections
 * 332-588. UNVERIFIED-ON-DEVICE.
 *
 * The toString survey is exhausted for
 * quest-owned types (every remaining
 * generated word is an id/flag arm or
 * tap, a fixed label, an array identity,
 * or a container nesting an already
 * redacted word), so this step takes
 * the next parity gap in the steps
 * 528-530 line: the laser wore the
 * striking teal even at max length,
 * when it had struck no panel or
 * object. A no-hit beam now wears dim
 * grey; striking stays teal, held
 * amber, ground-plane violet. Docs:
 * docs/M6-LASER-NO-HIT-COLOUR.md.
 */
internal fun laserNoHitColourChecks(
    seed: File,
) {
    // --- 589. M6, laser no-hit colour,
    // step 535
    // (docs/M6-LASER-NO-HIT-COLOUR.md).
    check("a beam striking nothing is dim grey") {
        laserAppearanceFor(false, false, false) ===
            LASER_NO_HIT_APPEARANCE
    }
    check("a striking beam stays teal") {
        laserAppearanceFor(false, false, true) ===
            LASER_APPEARANCE &&
            laserAppearanceFor(false, true, true) ===
                LASER_APPEARANCE
    }
    check("held colours win over no-hit") {
        laserAppearanceFor(true, false, false) ===
            HIGHLIGHT_HELD_APPEARANCE &&
            laserAppearanceFor(true, true, false) ===
                HIGHLIGHT_GROUND_APPEARANCE
    }
    check("grey differs from teal amber violet, opaque") {
        !LASER_NO_HIT_APPEARANCE.color
            .contentEquals(LASER_APPEARANCE.color) &&
            !LASER_NO_HIT_APPEARANCE.color
                .contentEquals(
                    HIGHLIGHT_HELD_APPEARANCE.color,
                ) &&
            !LASER_NO_HIT_APPEARANCE.color
                .contentEquals(
                    HIGHLIGHT_GROUND_APPEARANCE.color,
                ) &&
            LASER_NO_HIT_APPEARANCE.color[3] == 1f
    }
    check("object touch laser carries its strike") {
        val hit = objectTouchLaser(
            Vec3(0.3f, 1.2f, -0.3f),
            Vec3(0f, 0f, -1f), 1.2f,
        )
        val free = objectTouchLaser(
            Vec3(0.3f, 1.2f, -0.3f),
            Vec3(0f, 0f, -1f), null,
        )
        hit?.hit == true && free?.hit == false &&
            hit.end.z == -1.5f && free.end.z == -3.3f
    }
    check("laser word hides endpoints, flag stays") {
        val laser = PanelLaser(
            Vec3(535.25f, 0f, 0f),
            Vec3(0f, 535.5f, 0f),
        )
        !laser.hit &&
            laser.toString() ==
            "PanelLaser(start=<redacted>, " +
            "end=<redacted>, hit=false)"
    }
    val base = "app/src/main/kotlin/app/linkpoint/"
    check("panel strike and placement carry the flag") {
        File(seed, base + "quest/xr/PanelPointer.kt")
            .readText()
            .contains("PanelLaser(start, hit.point, hit = true)") &&
            File(seed, base + "quest/xr/VrRigPlacement.kt")
                .readText()
                .contains("hit = laser.hit,")
    }
    val scene = File(
        seed,
        base + "quest/render/SyncedWorldScene.kt",
    ).readText()
    check("a strike flip rebuilds, recorded and reset") {
        scene.contains("laserHit != hit)) clearLaser()") &&
            scene.contains(
                "laserAppearanceFor(held, groundPlane, hit)",
            ) &&
            scene.contains("laserHit = hit") &&
            scene.contains("laserHit = false")
    }
}
