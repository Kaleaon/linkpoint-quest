package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.LoginFormField
import app.linkpoint.quest.xr.LoginFormState
import app.linkpoint.quest.xr.VrKeyboardState
import app.linkpoint.quest.xr.nameplatePixelSize
import app.linkpoint.quest.xr.panelPixelBuffer
import app.linkpoint.quest.xr.renderKeyboardPixels
import app.linkpoint.quest.xr.renderLoginFormPixels
import app.linkpoint.quest.xr.renderNameplatePixels
import java.io.File

/**
 * ProbeHarness section 616 (M6 step 562)
 * lives in its own file, like sections
 * 332-615. UNVERIFIED-ON-DEVICE.
 *
 * Every panel rasterizer allocated its
 * RGBA8 buffer as ByteArray(width *
 * height * 4) in Int arithmetic: a
 * 65536 x 65536 extent wrapped to a
 * zero-length array the drawing
 * primitives indexed past, and the first
 * extent past Int.MAX_VALUE bytes wrapped
 * negative. All 55 sites route through
 * panelPixelBuffer now, whose Long byte
 * count refuses on the existing require
 * path before allocating; ordinary
 * extents are bit-for-bit.
 * Docs: docs/M6-PANEL-PIXEL-ALLOCATION.md.
 */
private fun refuses(block: () -> ByteArray): String? =
    try {
        block()
        null
    } catch (e: IllegalArgumentException) {
        e.message
    }

internal fun panelPixelAllocationChecks(
    seed: File,
) {
    // --- 616. M6, panel pixel allocation,
    // step 562
    // (docs/M6-PANEL-PIXEL-ALLOCATION.md).
    check("ordinary panel extents allocate exact RGBA8") {
        panelPixelBuffer(64, 32).size == 64 * 32 * 4 &&
            panelPixelBuffer(1, 1).size == 4 &&
            renderKeyboardPixels(
                VrKeyboardState(LoginFormField.USERNAME), 64, 32,
            ).size == 64 * 32 * 4
    }
    check("wrapping 65536x65536 keyboard refuses, true byte count named") {
        val message = refuses {
            renderKeyboardPixels(
                VrKeyboardState(LoginFormField.USERNAME), 65536, 65536,
            )
        }
        message != null && "17179869184" in message
    }
    check("wrapping 65536x65536 login form refuses") {
        val message = refuses {
            renderLoginFormPixels(LoginFormState(), 65536, 65536)
        }
        message != null && "17179869184" in message
    }
    check("first extent past Int.MAX_VALUE bytes refuses before allocating") {
        val message = refuses { panelPixelBuffer(536870912, 1) }
        message != null && "2147483648" in message
    }
    check("non-positive width refuses with the standing message") {
        val zero = refuses { panelPixelBuffer(0, 32) }
        val negative = refuses { panelPixelBuffer(-64, 32) }
        zero != null && "width must be positive" in zero &&
            negative != null && "width must be positive" in negative
    }
    check("non-positive height refuses with the standing message") {
        val zero = refuses { panelPixelBuffer(64, 0) }
        val negative = refuses { panelPixelBuffer(64, -32) }
        zero != null && "height must be positive" in zero &&
            negative != null && "height must be positive" in negative
    }
    check("nameplate allocation still matches its pixel size") {
        val plate = renderNameplatePixels("Resident", "Group")
        val (width, height) = nameplatePixelSize("Resident", "Group")
        plate.width == width && plate.height == height &&
            plate.pixels.size == width * height * 4
    }
    check("no Int-sized panel allocation remains in the shell") {
        val xr = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr",
        )
        val offenders = xr.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter {
                "ByteArray(width * height * 4)" in it.readText() &&
                    it.name != "PanelPixels.kt"
            }
            .map { it.name }
            .toList()
        offenders.isEmpty()
    }
}
