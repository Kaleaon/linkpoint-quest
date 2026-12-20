package app.linkpoint.quest.tools

import app.linkpoint.quest.render.eyeReadbackBuffer
import app.linkpoint.quest.render.eyeReadbackCapacity
import java.io.File

/**
 * ProbeHarness section 617 (M6 step 563)
 * lives in its own file, like sections
 * 332-616. UNVERIFIED-ON-DEVICE.
 *
 * The stereo renderer's per-eye read-back
 * buffers were sized as
 * ByteBuffer.allocateDirect(width * height
 * * 4) in Int arithmetic over the native
 * swapchain view's extents: a 65536 x
 * 65536 extent wrapped to a zero-capacity
 * buffer readPixels then filled at the
 * full extent, 40000 x 40000 to an
 * undersized positive one, and the first
 * extent past Int.MAX_VALUE bytes wrapped
 * negative. Both buffers route through
 * eyeReadbackBuffer now, whose Long byte
 * count refuses on the require path before
 * allocating; ordinary extents are
 * bit-for-bit.
 * Docs: docs/M6-EYE-READBACK-BUFFER.md.
 */
private fun readbackRefuses(block: () -> Any): String? =
    try {
        block()
        null
    } catch (e: IllegalArgumentException) {
        e.message
    }

internal fun eyeReadbackBufferChecks(
    seed: File,
) {
    // --- 617. M6, eye readback buffer,
    // step 563
    // (docs/M6-EYE-READBACK-BUFFER.md).
    check("ordinary eye extents size exact RGBA8 direct buffers") {
        val buffer = eyeReadbackBuffer(64, 32)
        buffer.isDirect && buffer.capacity() == 64 * 32 * 4 &&
            eyeReadbackCapacity(1, 1) == 4 &&
            eyeReadbackCapacity(2064, 2208) == 2064 * 2208 * 4
    }
    check("largest in-range capacity is exact, no allocation needed") {
        eyeReadbackCapacity(536870911, 1) == 2147483644
    }
    check("wrapping 65536x65536 refuses, true byte count named") {
        val message = readbackRefuses {
            eyeReadbackBuffer(65536, 65536)
        }
        message != null && "17179869184" in message
    }
    check("undersized-positive wrap 40000x40000 refuses") {
        val message = readbackRefuses {
            eyeReadbackCapacity(40000, 40000)
        }
        message != null && "6400000000" in message
    }
    check("first extent past Int.MAX_VALUE bytes refuses before allocating") {
        val message = readbackRefuses {
            eyeReadbackCapacity(536870912, 1)
        }
        message != null && "2147483648" in message
    }
    check("non-positive width refuses") {
        val zero = readbackRefuses { eyeReadbackCapacity(0, 32) }
        val negative = readbackRefuses { eyeReadbackCapacity(-64, 32) }
        zero != null && "width must be positive" in zero &&
            negative != null && "width must be positive" in negative
    }
    check("non-positive height refuses") {
        val zero = readbackRefuses { eyeReadbackCapacity(64, 0) }
        val negative = readbackRefuses { eyeReadbackCapacity(64, -32) }
        zero != null && "height must be positive" in zero &&
            negative != null && "height must be positive" in negative
    }
    check("no Int-sized readback allocation remains in the renderer") {
        val renderer = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/render/" +
                "FilamentStereoRenderer.kt",
        ).readText()
        "allocateDirect(eyeTargetSize" !in renderer &&
            renderer.split("eyeReadbackBuffer(eyeTargetSize").size == 3
    }
}
