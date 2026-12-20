package app.linkpoint.quest.render

import app.linkpoint.core.xr.XrCameraRig
import app.linkpoint.quest.xr.NativeXrCopy
import app.linkpoint.quest.xr.NativeXrSwapchain
import app.linkpoint.quest.xr.StereoFrame
import app.linkpoint.quest.xr.StereoFrameCopy
import app.linkpoint.quest.xr.XrSwapchainImage
import java.nio.ByteBuffer

/**
 * Delivers one eye's read-back pixels once the Filament frame has
 * ended. Implemented by [FilamentStereoRenderer]: after both eyes
 * of a frame render, it waits on a Fence for the `readPixels`
 * read-backs to land, then invokes [onEyePixels] once per eye that
 * actually rendered (LEFT then RIGHT). Returns true when at least
 * one eye's pixels were delivered, false when the frame rendered
 * nothing to copy (e.g. `beginFrame` opened no frame) — the caller
 * then copies nothing and counts the frame skipped, never a fake
 * copy. Throws when the read-back fence fails: the pixels are not
 * ready, so there is nothing honest to copy.
 */
fun interface EyeReadbackSource {
    fun finishFrame(
        onEyePixels: (XrCameraRig.XrEye, ByteBuffer, Int, Int) -> Unit,
    ): Boolean
}

/**
 * The RGBA8 byte capacity of one eye's read-back
 * buffer (M6 step 563,
 * docs/M6-EYE-READBACK-BUFFER.md). The renderer
 * sized both buffers as
 * `ByteBuffer.allocateDirect(width * height * 4)`
 * in Int arithmetic over the native swapchain
 * view's extents: a 65536x65536 extent wrapped to
 * a zero-capacity buffer (40000x40000 to an
 * undersized positive one) that `readPixels` then
 * filled at the full extent, and the first extent
 * past Int.MAX_VALUE bytes wrapped negative. The
 * byte count is Long here and refuses on the
 * require path before any allocation; ordinary
 * extents size exactly what they did.
 */
internal fun eyeReadbackCapacity(width: Int, height: Int): Int {
    require(width > 0) { "eye readback width must be positive, was $width" }
    require(height > 0) { "eye readback height must be positive, was $height" }
    val bytes = width.toLong() * height.toLong() * 4L
    require(bytes <= Int.MAX_VALUE) {
        "eye readback buffer too large: ${width}x$height needs $bytes bytes"
    }
    return bytes.toInt()
}

/** One eye's direct RGBA8 read-back buffer, sized by [eyeReadbackCapacity]. */
internal fun eyeReadbackBuffer(width: Int, height: Int): ByteBuffer =
    ByteBuffer.allocateDirect(eyeReadbackCapacity(width, height))

/**
 * The per-frame copy from Filament's offscreen targets into the
 * acquired OpenXR swapchain images (M2 copy step), implementing the
 * stereo frame driver's [StereoFrameCopy] hook.
 *
 * What it does, per frame: after the driver renders both eyes, it
 * asks the [readback] source for each eye's pixels (a direct
 * ByteBuffer of RGBA8 bytes, the Filament target's read-back
 * order), looks up the eye's swapchain view for its format, and
 * hands the buffer to the native copy ([NativeXrCopy]) with the
 * view + image indices the driver acquired. The native side
 * uploads the bytes into the runtime's image on the XR session's
 * Vulkan device (staging buffer + layout transitions, R<->B
 * swizzle when the runtime picked B8G8R8A8_SRGB — see
 * docs/M2-COPY.md).
 *
 * Failure discipline: a copy failure for one eye never hides the
 * other eye — both eyes are always attempted, the failures are
 * collected, and only then does the frame throw (so the driver
 * counts it failed and still releases both images). A frame with
 * no read-back pixels (the renderer skipped both eyes) is a
 * skipped copy, not a failure: the images release un-copied and
 * the headset shows the runtime's cleared content for that frame.
 * The pipeline never invents pixels and never copies a buffer it
 * did not get from the read-back source.
 *
 * This is the interim copy path: `Renderer.readPixels` is
 * documented for debugging and testing and "will impact
 * performance significantly" (Filament 1.81.0 `Renderer.java`) —
 * a full read-back + upload per eye per frame. The zero-copy
 * replacement (Filament rendering on the XR session's Vulkan
 * device) is the follow-up; it replaces this pipeline, not the
 * driver's copy hook (docs/M2-COPY.md).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
class EyeCopyPipeline(
    private val readback: EyeReadbackSource,
    private val swapchain: NativeXrSwapchain,
    private val copy: NativeXrCopy,
) : StereoFrameCopy {

    /** Eyes successfully copied into a swapchain image. */
    var copiesSucceeded: Int = 0
        private set

    /** Eyes whose copy failed (the frame then throws). */
    var copiesFailed: Int = 0
        private set

    /** Frames with no read-back pixels to copy (both eyes skipped). */
    var copiesSkipped: Int = 0
        private set

    /** The latest copy failure's reason, null when none has failed. */
    var lastFailure: String? = null
        private set

    override fun copyFrame(
        frame: StereoFrame,
        images: Map<XrCameraRig.XrEye, XrSwapchainImage>,
    ) {
        val failures = mutableListOf<String>()
        var delivered = false
        readback.finishFrame { eye, pixels, width, height ->
            delivered = true
            val image = images[eye]
            if (image == null) {
                copiesFailed++
                failures += "no swapchain image for $eye"
                return@finishFrame
            }
            val view = swapchain.views.getOrNull(image.viewIndex)
            if (view == null) {
                copiesFailed++
                failures += "no swapchain view ${image.viewIndex} for $eye"
                return@finishFrame
            }
            val facts = copy.copy(
                image.viewIndex, image.imageIndex,
                pixels, width, height, view.format,
            )
            if (facts.ok) {
                copiesSucceeded++
            } else {
                copiesFailed++
                failures += "copy failed for $eye: ${facts.reason}" +
                    (facts.vkResult?.let { " (VkResult $it)" } ?: "")
            }
        }
        if (!delivered) {
            copiesSkipped++
            return
        }
        if (failures.isNotEmpty()) {
            lastFailure = failures.joinToString("; ")
            throw IllegalStateException(lastFailure)
        }
    }
}
