package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.NAMEPLATE_HEIGHT_M
import app.linkpoint.quest.xr.NAMEPLATE_MAX_TEXT_CHARS
import app.linkpoint.quest.xr.NAMEPLATE_WHOLE_TEXT_CHARS
import app.linkpoint.quest.xr.Resident
import app.linkpoint.quest.xr.nameplatePixelSize
import app.linkpoint.quest.xr.nameplateWorldSize
import app.linkpoint.quest.xr.ownNameplateLines
import app.linkpoint.quest.xr.ownPlateFor
import app.linkpoint.quest.xr.plateFor
import app.linkpoint.quest.xr.renderNameplatePixels
import java.util.UUID
import kotlin.math.abs

/**
 * ProbeHarness section 386 (M6 step 332) lives in its
 * own file, like sections 332-385: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun nameplateFitChecks() {
    // --- 386. M6, nameplates fit whole display
    // names, step 332 (docs/M6-NAMEPLATE-FIT.md).
    // Resident + own plates cut text at 15 chars,
    // losing a grid display name's tail (up to 31).
    // Now text stands whole to 31; the width holds
    // at today's 15-char plate width and the height
    // shrinks in proportion past 15, so names of 15
    // or fewer size exactly as before. VrRadar's
    // 15-char name use is untouched (next survey).
    // No wire/trunk/SEAM. One-line raster: 15 chars
    // = 372x44 px, 16 = 396, 31 = 756; two-line
    // height 76 px.
    val head = Vec3(0f, 1.66f, 0f)
    fun residentPlate(name: String) = plateFor(
        Resident(
            UUID.fromString("55555555-5555-5555-5555-555555555555"),
            Vec3(0f, 0f, 5f), 5f, name, true,
        ),
        head,
    )
    fun close(a: Float, b: Float) = abs(a - b) < 0.0001f
    check("nameplate fit: a 31-char display name stands whole, width capped, height shrunk") {
        val name = "ABCDEFGHIJKLMNOPQRSTUVWXYZABCDE"
        val plate = residentPlate(name)
        plate.text == name &&
            close(plate.widthM, residentPlate("A".repeat(15)).widthM) &&
            close(plate.heightM, NAMEPLATE_HEIGHT_M * 372f / 756f) &&
            plate.heightM < NAMEPLATE_HEIGHT_M
    }
    check("nameplate fit: names of 15 or fewer size exactly as before") {
        val fifteen = residentPlate("A".repeat(15))
        val short = residentPlate("Test Resident")
        fifteen.heightM == NAMEPLATE_HEIGHT_M &&
            close(fifteen.widthM, NAMEPLATE_HEIGHT_M * 372f / 44f) &&
            short.heightM == NAMEPLATE_HEIGHT_M &&
            close(short.widthM, NAMEPLATE_HEIGHT_M * 324f / 44f)
    }
    check("nameplate fit: the 15/16 boundary holds width and starts the shrink") {
        val fifteen = residentPlate("A".repeat(15))
        val sixteen = residentPlate("A".repeat(16))
        sixteen.text.length == 16 &&
            close(sixteen.widthM, fifteen.widthM) &&
            close(sixteen.heightM, NAMEPLATE_HEIGHT_M * 372f / 396f)
    }
    check("nameplate fit: text past 31 chars clips only at that floor") {
        residentPlate("A".repeat(40)).text.length == NAMEPLATE_WHOLE_TEXT_CHARS &&
            NAMEPLATE_WHOLE_TEXT_CHARS == 31 &&
            NAMEPLATE_MAX_TEXT_CHARS == 15
    }
    check("nameplate fit: own plate lines stand whole to 31, clip only past it") {
        ownNameplateLines("A".repeat(31), "B".repeat(31)) ==
            ("A".repeat(31) to "B".repeat(31)) &&
            ownNameplateLines("A".repeat(40), "B".repeat(40)) ==
            ("A".repeat(31) to "B".repeat(31))
    }
    check("nameplate fit: a long own two-line plate caps at its own 15-char width") {
        val id = UUID.fromString("66666666-6666-6666-6666-666666666666")
        val anchor = Vec3(10f, 20f, 30f)
        val ownHead = Vec3(10f, 21.7f, 30f)
        val long = ownPlateFor(id, anchor, ownHead, "A".repeat(31), "Officer")
        val cap = ownPlateFor(id, anchor, ownHead, "A".repeat(15), "Officer")
        long.text.length == 31 && long.subText == "Officer" &&
            close(long.widthM, cap.widthM) &&
            close(cap.widthM, NAMEPLATE_HEIGHT_M * 372f / 76f) &&
            close(long.heightM, NAMEPLATE_HEIGHT_M * 372f / 756f)
    }
    check("nameplate fit: a short own two-line plate is unchanged at full height") {
        val id = UUID.fromString("66666666-6666-6666-6666-666666666666")
        val plate = ownPlateFor(
            id, Vec3(10f, 20f, 30f), Vec3(10f, 21.7f, 30f), "Pyn", "Officer",
        )
        val (pixelWidth, pixelHeight) = nameplatePixelSize("Pyn", "Officer")
        plate.heightM == NAMEPLATE_HEIGHT_M &&
            close(plate.widthM, NAMEPLATE_HEIGHT_M * pixelWidth / pixelHeight)
    }
    check("nameplate fit: the 31-char raster holds the tail glyphs") {
        val raster = renderNameplatePixels("ABCDEFGHIJKLMNOPQRSTUVWXYZABCDE")
        var tail = 0
        for (y in 0 until raster.height) {
            for (x in raster.width - 32 until raster.width - 8) {
                val o = (y * raster.width + x) * 4
                if ((raster.pixels[o].toInt() and 0xFF) == 235) tail++
            }
        }
        raster.width == 756 && raster.height == 44 && tail > 0
    }
    check("nameplate fit: height shrinks in proportion as the name grows past 15") {
        val h16 = residentPlate("A".repeat(16)).heightM
        val h24 = residentPlate("A".repeat(24)).heightM
        val h31 = residentPlate("A".repeat(31)).heightM
        h16 > h24 && h24 > h31 &&
            close(h31 / h16, 396f / 756f)
    }
    check("nameplate fit: world size keeps the raster aspect at every length") {
        listOf(1, 8, 15, 16, 24, 31).all { n ->
            val text = "A".repeat(n)
            val (widthM, heightM) = nameplateWorldSize(text)
            val (pixelWidth, pixelHeight) = nameplatePixelSize(text)
            close(widthM / heightM, pixelWidth.toFloat() / pixelHeight) &&
                widthM <= NAMEPLATE_HEIGHT_M * 372f / 44f + 0.0001f
        }
    }
}
