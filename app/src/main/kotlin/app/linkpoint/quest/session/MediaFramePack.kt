package app.linkpoint.quest.session

import app.linkpoint.core.scene.ObjectMediaPlayback.MediaFrame
import kotlin.math.roundToInt

/**
 * M6 step 409 — media frame packing
 * (docs/M6-MEDIA-DECODER.md).
 *
 * The frame seam (`ViewerSession
 * .submitMediaFrame`, step 404) takes the
 * vendored [MediaFrame]: RGBA8, row-major,
 * top-left origin, dirty rect inside the
 * impl's power-of-two texture. The platform
 * decoders do not produce that shape: a
 * WebView drawn to a Bitmap yields ARGB
 * ints, a MediaPlayer feeding an
 * ImageReader yields YUV_420_888 planes with
 * row/pixel strides. This file is the pure
 * conversion both platform halves share, so
 * the Android step only has to obtain pixels
 * — the packing, stride handling, colour
 * conversion and validation are decided and
 * harness-checked here.
 *
 * Whole-frame packing only: the dirty rect
 * is the full decoded image at the texture
 * origin. Dirty-rect diffing against the
 * previous frame is a later optimisation
 * (the vendored model carries the rect; the
 * upload already honours it) — a full upload
 * per frame is correct, just not minimal,
 * and is recorded as such rather than
 * presented as the viewer's dirty-rect
 * discipline. The image must fit inside the
 * texture; an oversize image is refused
 * (null), never silently cropped or scaled
 * — the platform half sizes its decoder to
 * the impl's texture and a mismatch is a
 * bug to surface, not paper over. The V
 * orientation stays the vendored model's
 * flagged unknown: Bitmap and ImageReader
 * rows are both top-first, so frames pack
 * top-left origin as [MediaFrame] documents,
 * and a device run confirms the edge.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/**
 * Pack ARGB [pixels] (a Bitmap's
 * `getPixels` shape: row-major, [width] x
 * [height], alpha in the top byte) into a
 * [MediaFrame] for a [textureWidth] x
 * [textureHeight] media texture, or null
 * when the shape cannot stand (non-positive
 * dimensions, a short pixel array, an image
 * larger than its texture).
 */
/**
 * The pixel count of a [width] x [height]
 * image, or null when its RGBA8 byte
 * count cannot stand in an Int (M6 step
 * 559). The size arithmetic is Long: in
 * Int, 65536 x 65536 wrapped to zero
 * pixels — an empty array passed the
 * short-array check and an empty rgba
 * shipped under a huge dirty rect — and
 * a count past Int.MAX_VALUE / 4 wrapped
 * the byte count negative, throwing from
 * a packer whose contract is to refuse
 * with null.
 */
private fun mediaPixelCount(
    width: Int,
    height: Int,
): Int? {
    val count = width.toLong() * height.toLong()
    if (count > Int.MAX_VALUE / 4) return null
    return count.toInt()
}

fun packArgbMediaFrame(
    pixels: IntArray,
    width: Int,
    height: Int,
    textureWidth: Int,
    textureHeight: Int,
): MediaFrame? {
    if (width <= 0 || height <= 0) return null
    if (width > textureWidth || height > textureHeight) {
        return null
    }
    val pixelCount = mediaPixelCount(width, height)
        ?: return null
    if (pixels.size < pixelCount) return null
    val rgba = ByteArray(pixelCount * 4)
    var out = 0
    for (i in 0 until pixelCount) {
        val argb = pixels[i]
        rgba[out++] = (argb shr 16).toByte()
        rgba[out++] = (argb shr 8).toByte()
        rgba[out++] = argb.toByte()
        rgba[out++] = (argb shr 24).toByte()
    }
    return MediaFrame(
        textureWidth, textureHeight,
        0, 0, width, height, rgba,
    )
}

/**
 * One YUV_420_888 plane as an ImageReader
 * hands it over: the bytes plus the row and
 * pixel strides (chroma planes commonly
 * interleave, pixelStride 2, and rows pad
 * past the image width). The platform half
 * copies each plane's buffer into [bytes]
 * whole; strides address into it.
 */
data class MediaYuvPlane(
    val bytes: ByteArray,
    val rowStride: Int,
    val pixelStride: Int,
) {
    override fun equals(other: Any?): Boolean =
        other is MediaYuvPlane &&
            rowStride == other.rowStride &&
            pixelStride == other.pixelStride &&
            bytes.contentEquals(other.bytes)

    override fun hashCode(): Int =
        31 * (31 * bytes.contentHashCode() + rowStride) +
            pixelStride
}

/**
 * Whether [plane] can address a [width] x
 * [height] sample grid: positive strides
 * and the last sample inside the bytes.
 */
private fun planeFits(
    plane: MediaYuvPlane,
    width: Int,
    height: Int,
): Boolean {
    if (width <= 0 || height <= 0 ||
        plane.rowStride <= 0 || plane.pixelStride <= 0
    ) {
        return false
    }
    // Long arithmetic (M6 step 559): in
    // Int, a rowStride near Int.MAX_VALUE
    // wrapped the last-sample offset
    // negative, the fit check passed, and
    // the packing loop then indexed past
    // the plane — a crash where the
    // contract is a null refusal. With
    // the true offset inside the bytes,
    // every row/column index the loop
    // forms is bounded by it and fits Int.
    val last = (height - 1).toLong() * plane.rowStride +
        (width - 1).toLong() * plane.pixelStride
    return last < plane.bytes.size
}

/**
 * Pack YUV_420_888 [y]/[u]/[v] planes (an
 * ImageReader frame: luma at [width] x
 * [height], chroma subsampled 2x2) into a
 * [MediaFrame] for a [textureWidth] x
 * [textureHeight] media texture, or null
 * when the shape cannot stand. Colour is
 * BT.601 limited range — the range
 * MediaPlayer/ImageReader video carries —
 * converted per pixel and clamped; alpha is
 * opaque (video has no alpha channel to
 * honour). Odd dimensions are fine: the
 * last column/row shares the edge chroma
 * sample, as the format itself does.
 */
fun packYuv420MediaFrame(
    y: MediaYuvPlane,
    u: MediaYuvPlane,
    v: MediaYuvPlane,
    width: Int,
    height: Int,
    textureWidth: Int,
    textureHeight: Int,
): MediaFrame? {
    if (width <= 0 || height <= 0) return null
    if (width > textureWidth || height > textureHeight) {
        return null
    }
    val pixelCount = mediaPixelCount(width, height)
        ?: return null
    // Halving without the +1 (M6 step
    // 559): (width + 1) wrapped negative
    // at Int.MAX_VALUE.
    val chromaWidth = width / 2 + width % 2
    val chromaHeight = height / 2 + height % 2
    if (!planeFits(y, width, height) ||
        !planeFits(u, chromaWidth, chromaHeight) ||
        !planeFits(v, chromaWidth, chromaHeight)
    ) {
        return null
    }
    val rgba = ByteArray(pixelCount * 4)
    var out = 0
    for (row in 0 until height) {
        val yRow = row * y.rowStride
        val cRow = (row / 2) * u.rowStride
        val vRow = (row / 2) * v.rowStride
        for (col in 0 until width) {
            val luma = y.bytes[
                yRow + col * y.pixelStride
            ].toInt() and 0xFF
            val cb = u.bytes[
                cRow + (col / 2) * u.pixelStride
            ].toInt() and 0xFF
            val cr = v.bytes[
                vRow + (col / 2) * v.pixelStride
            ].toInt() and 0xFF
            val yy = 1.164f * (luma - 16)
            val r = yy + 1.596f * (cr - 128)
            val g = yy - 0.813f * (cr - 128) -
                0.391f * (cb - 128)
            val b = yy + 2.018f * (cb - 128)
            rgba[out++] = r.roundToInt()
                .coerceIn(0, 255).toByte()
            rgba[out++] = g.roundToInt()
                .coerceIn(0, 255).toByte()
            rgba[out++] = b.roundToInt()
                .coerceIn(0, 255).toByte()
            rgba[out++] = 0xFF.toByte()
        }
    }
    return MediaFrame(
        textureWidth, textureHeight,
        0, 0, width, height, rgba,
    )
}
