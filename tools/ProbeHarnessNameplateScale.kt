package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.NAMEPLATE_HEIGHT_M
import app.linkpoint.quest.xr.NAMEPLATE_MAX_SCALE
import app.linkpoint.quest.xr.NAMEPLATE_SCALE_REFERENCE_M
import app.linkpoint.quest.xr.Resident
import app.linkpoint.quest.xr.nameplateScaleFor
import app.linkpoint.quest.xr.ownPlateFor
import app.linkpoint.quest.xr.plateFor
import java.io.File
import java.util.UUID
import kotlin.math.abs

/**
 * ProbeHarness section 594 (M6 step 540)
 * lives in its own file, like sections
 * 332-593. UNVERIFIED-ON-DEVICE.
 *
 * Steps 537-539 scaled the laser marker,
 * beam and outline with distance, but a
 * resident's nameplate stayed a fixed
 * 14 cm tall out to its 32 m range,
 * unreadable long before the edge. It
 * now grows with distance between the
 * base size and a cap. The wearer's own
 * plate is not scaled. Docs:
 * docs/M6-NAMEPLATE-SCALE.md.
 */
internal fun nameplateScaleChecks(
    seed: File,
) {
    // --- 594. M6, nameplate scale,
    // step 540
    // (docs/M6-NAMEPLATE-SCALE.md).
    fun near(a: Float, b: Float) =
        abs(a - b) < 1e-6f
    val head = Vec3(0f, 1.15f, 0f)
    fun plateAt(z: Float, name: String = "Test Resident") =
        plateFor(
            Resident(
                UUID.fromString(
                    "55555555-5555-5555-5555-555555555555",
                ),
                Vec3(0f, 0f, z), z, name, true,
            ),
            head,
        )
    check("plate keeps its base scale at and under the reference") {
        near(nameplateScaleFor(1f), 1f) &&
            near(
                nameplateScaleFor(NAMEPLATE_SCALE_REFERENCE_M),
                1f,
            )
    }
    check("plate grows in proportion past the reference") {
        near(nameplateScaleFor(12f), 2f) &&
            near(nameplateScaleFor(15f), 2.5f)
    }
    check("plate stops growing at the cap") {
        near(nameplateScaleFor(18f), NAMEPLATE_MAX_SCALE) &&
            near(nameplateScaleFor(32f), NAMEPLATE_MAX_SCALE) &&
            NAMEPLATE_MAX_SCALE > 1f
    }
    check("a bad distance scales nothing") {
        near(nameplateScaleFor(0f), 1f) &&
            near(nameplateScaleFor(-3f), 1f) &&
            near(nameplateScaleFor(Float.NaN), 1f) &&
            near(nameplateScaleFor(Float.POSITIVE_INFINITY), 1f)
    }
    check("a far resident's plate scales both dimensions, aspect held") {
        val nearPlate = plateAt(5f)
        val farPlate = plateAt(12f)
        near(farPlate.scale, 2f) &&
            near(farPlate.heightM, NAMEPLATE_HEIGHT_M * 2f) &&
            near(farPlate.widthM, nearPlate.widthM * 2f) &&
            near(
                farPlate.widthM / farPlate.heightM,
                nearPlate.widthM / nearPlate.heightM,
            )
    }
    check("a near resident's plate is unchanged, a long far name scales its fitted size") {
        val nearPlate = plateAt(5f)
        val longFar = plateAt(12f, "A".repeat(31))
        val longNear = plateAt(5f, "A".repeat(31))
        near(nearPlate.scale, 1f) &&
            nearPlate.heightM == NAMEPLATE_HEIGHT_M &&
            near(longFar.heightM, longNear.heightM * 2f) &&
            near(longFar.widthM, longNear.widthM * 2f)
    }
    check("the own plate is unscaled and the size never rides a toString") {
        val own = ownPlateFor(
            UUID.fromString("66666666-6666-6666-6666-666666666666"),
            Vec3(10f, 20f, 30f), Vec3(10f, 21.7f, 30f),
            "Pyn", "Officer",
        )
        val farPlate = plateAt(12f)
        near(own.scale, 1f) &&
            own.heightM == NAMEPLATE_HEIGHT_M &&
            farPlate.toString().contains("scale=<redacted>") &&
            farPlate.toString().contains("widthM=<redacted>") &&
            !farPlate.toString().contains(farPlate.widthM.toString())
    }
    val base = "app/src/main/kotlin/app/linkpoint/"
    val scene = File(
        seed,
        base + "quest/render/SyncedWorldScene.kt",
    ).readText()
    check("scene records the largest drawn plate scale and resets it") {
        scene.contains("var nameplateMaxScale") &&
            scene.contains(
                "nameplateMaxScale = wanted.values.maxOfOrNull",
            ) &&
            scene.contains("nameplateMaxScale = 0f") &&
            scene.contains("plate.widthM, plate.heightM, 1f")
    }
}
