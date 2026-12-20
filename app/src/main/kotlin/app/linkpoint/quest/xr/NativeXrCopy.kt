package app.linkpoint.quest.xr

import java.nio.ByteBuffer

/**
 * The native copy from Filament's offscreen targets into the
 * acquired OpenXR swapchain images (M2 copy step).
 *
 * Pure Kotlin: the native side is behind [XrCopyBridge], so the
 * mapping and the JNI wire format are verifiable on the JVM without
 * a Quest, a loader, or the NDK. The real bridge is
 * [JniXrCopyBridge] (one JNI call per copy); the harness uses a
 * fake bridge.
 *
 * One copy per eye, per frame: the Filament renderer reads the
 * eye's offscreen target back with `Renderer.readPixels` into a
 * direct ByteBuffer ([EyeCopyPipeline] in `render/` drives this),
 * and this class hands those RGBA8 bytes to native code, which
 * uploads them into the acquired swapchain image on the XR
 * session's Vulkan device — layout transitions + a buffer->image
 * copy, R<->B swizzle when the runtime picked B8G8R8A8_SRGB (the
 * native side decides that from the destination format; Kotlin
 * never swizzles). The destination format is the swapchain view's
 * format (`XrSwapchainView.format`), never a number Kotlin
 * invented — a mismatch is a caller bug and the copy fails
 * honestly instead of writing misinterpreted bytes.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The native copy's answer kind — mirrors the C++ CopyKind. */
enum class XrCopyKind {
    COPIED,
    ABSENT,
    LOADER_MISSING,
    ERROR,
}

/**
 * One native copy call: success or the honest failure.
 *
 * [ok] is true only for COPIED. [vkResult] is the native
 * `VkResult` code when a Vulkan call produced one, null when none
 * did — null means "no code reported", never an invented one (the
 * probe's rule).
 */
data class XrCopyFacts(
    val ok: Boolean,
    val kind: XrCopyKind,
    val reason: String,
    val vkResult: Int?,
) {
    // The native reason word never rides a
    // toString (M6 step 519).
    override fun toString(): String =
        "XrCopyFacts(ok=$ok, kind=$kind, " +
            "reason=<redacted>, vkResult=$vkResult)"
}

/** The copy surface the JNI bridge implements. */
interface XrCopyBridge {
    /**
     * Copies one eye's RGBA8 pixels into one acquired swapchain
     * image. [pixels] must be a direct ByteBuffer holding at least
     * `width * height * 4` bytes; [dstFormat] is the swapchain
     * view's format (a `VkFormat` value as a Long).
     */
    fun copy(
        viewIndex: Int,
        imageIndex: Int,
        pixels: ByteBuffer,
        width: Int,
        height: Int,
        dstFormat: Long,
    ): XrCopyFacts
}

/** The honest degrade: no native library, no copy — never a crash. */
object LoaderMissingXrCopyBridge : XrCopyBridge {
    override fun copy(
        viewIndex: Int,
        imageIndex: Int,
        pixels: ByteBuffer,
        width: Int,
        height: Int,
        dstFormat: Long,
    ): XrCopyFacts = XrCopyFacts(
        ok = false,
        kind = XrCopyKind.LOADER_MISSING,
        reason = "Native OpenXR loader library (quest_xr) is not linked on this build",
        vkResult = null,
    )
}

/**
 * Parses the JNI string array from `nativeCopyRaw()` (see
 * app/src/main/cpp/xr_copy_jni.cpp for the field order). Never
 * throws: a malformed array — too short / too long, unknown kind,
 * an unparsable VkResult — degrades to loader-missing facts,
 * never a crash and never an invented copy.
 */
fun parseNativeCopy(raw: Array<String>): XrCopyFacts {
    if (raw.size != 3) {
        return XrCopyFacts(
            ok = false,
            kind = XrCopyKind.LOADER_MISSING,
            reason = "Malformed native copy result " +
                "(expected 3 fields, got ${raw.size})",
            vkResult = null,
        )
    }
    val kind = when (raw[0]) {
        "COPIED" -> XrCopyKind.COPIED
        "ABSENT" -> XrCopyKind.ABSENT
        "LOADER_MISSING" -> XrCopyKind.LOADER_MISSING
        "ERROR" -> XrCopyKind.ERROR
        else -> return XrCopyFacts(
            ok = false,
            kind = XrCopyKind.ERROR,
            reason = "Unknown native copy kind '${raw[0]}'",
            vkResult = null,
        )
    }
    val reason = raw[1].ifEmpty {
        if (kind == XrCopyKind.COPIED) "" else "Native copy reported $kind with no reason"
    }
    return XrCopyFacts(
        ok = kind == XrCopyKind.COPIED,
        kind = kind,
        reason = reason,
        vkResult = raw[2].ifEmpty { null }?.toIntOrNull(),
    )
}

/**
 * The native copy behind a bridge, with the last facts kept for
 * the activity to report. One call per copy — the native side owns
 * the single copy state, so this class adds no cache: a retry
 * after a failure re-runs the native call.
 */
class NativeXrCopy(private val bridge: XrCopyBridge) {

    /** Facts from the latest copy call, null before the first copy. */
    var lastCopy: XrCopyFacts? = null
        private set

    /**
     * Copies one eye's pixels into one acquired swapchain image.
     * Caller bugs — a negative view / image index, a non-direct
     * buffer, a buffer too small for the extent — fail here
     * without a native call, so the native side never sees them.
     */
    fun copy(
        viewIndex: Int,
        imageIndex: Int,
        pixels: ByteBuffer,
        width: Int,
        height: Int,
        dstFormat: Long,
    ): XrCopyFacts {
        val facts = when {
            viewIndex < 0 || imageIndex < 0 -> XrCopyFacts(
                ok = false,
                kind = XrCopyKind.ERROR,
                reason = "Copy view / image index must not be negative",
                vkResult = null,
            )
            width <= 0 || height <= 0 -> XrCopyFacts(
                ok = false,
                kind = XrCopyKind.ERROR,
                reason = "Copy extent must be non-empty",
                vkResult = null,
            )
            !pixels.isDirect -> XrCopyFacts(
                ok = false,
                kind = XrCopyKind.ERROR,
                reason = "Copy pixels must be a direct ByteBuffer",
                vkResult = null,
            )
            // Long, so a wrapping extent cannot read as a
            // small one (M6 step 561,
            // docs/M6-NATIVE-PIXEL-COUNT.md): in Int,
            // 65536x65536x4 wrapped to zero and a short
            // buffer passed to the native upload; the
            // first extent past Int.MAX_VALUE bytes
            // wrapped negative and passed too.
            pixels.capacity().toLong() < width.toLong() * height * 4 -> XrCopyFacts(
                ok = false,
                kind = XrCopyKind.ERROR,
                reason = "Copy pixels buffer is too small for the extent " +
                    "(needs ${width.toLong() * height * 4} bytes, " +
                    "has ${pixels.capacity()})",
                vkResult = null,
            )
            else -> bridge.copy(viewIndex, imageIndex, pixels, width, height, dstFormat)
        }
        lastCopy = facts
        return facts
    }
}
