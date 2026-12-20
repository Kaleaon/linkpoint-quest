package app.linkpoint.quest.xr

/**
 * The native OpenXR quad-layer swapchain for linkpoint-quest (M2 VR
 * panels step).
 *
 * Pure Kotlin: the native side is behind [XrQuadBridge], so the
 * mapping and the JNI wire format are verifiable on the JVM without
 * a Quest, a loader, or the NDK. The real bridge is
 * [JniXrQuadBridge] (one JNI call per operation); the harness uses
 * a fake bridge.
 *
 * One swapchain for the login panel: the format is picked by native
 * code from the runtime's enumerated list (R8G8B8A8_SRGB, then
 * B8G8R8A8_SRGB, then the runtime's first offer — never invented),
 * at the panel's pixel size (1024×512 by default — see
 * [VrPanelGeometry]). The swapchain's images stay native: Kotlin
 * sees counts, the acquired index, and the swapchain handle value
 * ([swapchainHandle]) for the frame loop's `endFrame` quad layer —
 * never a `VkImage` object, and never ownership of one (the
 * runtime owns the images).
 *
 * The acquire / fill / release cycle is one call:
 * [acquireFilledImage] acquires the next image, waits for it
 * (bounded 1 s), fills it with the placeholder panel pixels, and
 * releases it — so the image the frame loop's layer references is
 * already released before `xrEndFrame`, the same
 * release-before-end discipline as the projection layers. A failed
 * acquire / wait / fill leaves the image released (or never
 * acquired) and reports the failure; the frame renders without
 * the panel instead of holding a wedged image.
 *
 * [acquireFilledImageWithPixels] is the same cycle with the
 * caller's pixels (M4 step 4 — the live login form's RGBA8,
 * width × height × 4, top row first): the native side uploads
 * them instead of generating the placeholder. A buffer of the
 * wrong size is rejected in Kotlin without a native call.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The native quad swapchain create's answer kind — mirrors the C++ QuadKind. */
enum class XrQuadKind {
    CREATED,
    ABSENT,
    LOADER_MISSING,
    ERROR,
}

/**
 * One native quad swapchain create call: the panel swapchain when
 * created, plus the failure facts when not.
 *
 * [xrResult] is the native `XrResult` code when an OpenXR call
 * produced one, null when none did — null means "no code
 * reported", never an invented one (the probe's rule).
 */
data class XrQuadFacts(
    val kind: XrQuadKind,
    val width: Int,
    val height: Int,
    val format: Long,
    val imageCount: Int,
    val reason: String,
    val xrResult: Int?,
) {
    // The native reason word never rides a
    // toString (M6 step 519).
    override fun toString(): String =
        "XrQuadFacts(kind=$kind, width=$width, " +
            "height=$height, format=$format, " +
            "imageCount=$imageCount, " +
            "reason=<redacted>, xrResult=$xrResult)"
}

/** One native acquire / destroy call: success or the honest failure. */
data class XrQuadCallFacts(
    val ok: Boolean,
    val reason: String,
    val imageIndex: Int?,
    val xrResult: Int?,
    val vkResult: Int?,
) {
    // The native reason word never rides a
    // toString (M6 step 519).
    override fun toString(): String =
        "XrQuadCallFacts(ok=$ok, " +
            "reason=<redacted>, imageIndex=$imageIndex, " +
            "xrResult=$xrResult, vkResult=$vkResult)"
}

/** The quad swapchain surface the JNI bridge implements. */
interface XrQuadBridge {
    fun create(width: Int, height: Int): XrQuadFacts
    fun destroy(): XrQuadCallFacts
    fun acquireFilledImage(): XrQuadCallFacts
    fun acquireFilledImageWithPixels(pixels: ByteArray): XrQuadCallFacts

    /**
     * The raw `XrSwapchain` handle of the created quad swapchain,
     * as a Long — or 0 when there is none (not created). 0 is
     * `XR_NULL_HANDLE`, never a real swapchain. The handle is for
     * the frame loop's `endFrame` quad layer only: it is handed to
     * the native endFrame, which builds the
     * `XrCompositionLayerQuad` from it. Kotlin never destroys it
     * or hands it to anything that would take ownership — the
     * runtime owns the swapchain.
     */
    fun swapchainHandle(): Long
}

/** The honest degrade: no native library, no quad swapchain — never a crash. */
object LoaderMissingXrQuadBridge : XrQuadBridge {
    override fun create(width: Int, height: Int): XrQuadFacts = XrQuadFacts(
        kind = XrQuadKind.LOADER_MISSING,
        width = 0,
        height = 0,
        format = 0L,
        imageCount = 0,
        reason = "Native OpenXR loader library (quest_xr) is not linked on this build",
        xrResult = null,
    )

    override fun destroy(): XrQuadCallFacts = XrQuadCallFacts(
        ok = true,
        reason = "",
        imageIndex = null,
        xrResult = null,
        vkResult = null,
    )

    override fun acquireFilledImage(): XrQuadCallFacts = XrQuadCallFacts(
        ok = false,
        reason = "No quad swapchain created — the loader stub never creates one",
        imageIndex = null,
        xrResult = null,
        vkResult = null,
    )

    override fun acquireFilledImageWithPixels(pixels: ByteArray): XrQuadCallFacts = XrQuadCallFacts(
        ok = false,
        reason = "No quad swapchain created — the loader stub never creates one",
        imageIndex = null,
        xrResult = null,
        vkResult = null,
    )

    override fun swapchainHandle(): Long = 0L
}

/**
 * Parses the JNI string array from `nativeCreateRaw()` (see
 * app/src/main/cpp/xr_quad_jni.cpp for the field order). Never
 * throws: a malformed array — too short, unknown kind, numbers
 * that do not parse or are not positive — degrades to
 * loader-missing facts, never a crash and never an invented
 * swapchain.
 */
fun parseNativeQuad(raw: Array<String>): XrQuadFacts {
    if (raw.size != 7) {
        return XrQuadFacts(
            kind = XrQuadKind.LOADER_MISSING,
            width = 0,
            height = 0,
            format = 0L,
            imageCount = 0,
            reason = "Malformed native quad result " +
                "(expected 7 fields, got ${raw.size})",
            xrResult = null,
        )
    }
    val kind = when (raw[0]) {
        "CREATED" -> XrQuadKind.CREATED
        "ABSENT" -> XrQuadKind.ABSENT
        "LOADER_MISSING" -> XrQuadKind.LOADER_MISSING
        "ERROR" -> XrQuadKind.ERROR
        else -> return XrQuadFacts(
            kind = XrQuadKind.ERROR,
            width = 0,
            height = 0,
            format = 0L,
            imageCount = 0,
            reason = "Unknown native quad kind '${raw[0]}'",
            xrResult = null,
        )
    }
    val width = raw[3].toIntOrNull()
    val height = raw[4].toIntOrNull()
    val format = raw[5].toLongOrNull()
    val imageCount = raw[6].toIntOrNull()
    if (kind == XrQuadKind.CREATED &&
        (width == null || height == null || format == null || imageCount == null ||
            width <= 0 || height <= 0 || format <= 0 || imageCount <= 0)
    ) {
        return XrQuadFacts(
            kind = XrQuadKind.LOADER_MISSING,
            width = 0,
            height = 0,
            format = 0L,
            imageCount = 0,
            reason = "Malformed native quad result " +
                "(created quad has unparsable or non-positive fields)",
            xrResult = null,
        )
    }
    val reason = raw[1].ifEmpty {
        if (kind == XrQuadKind.CREATED) "" else "Native quad reported $kind with no reason"
    }
    return XrQuadFacts(
        kind = kind,
        width = width ?: 0,
        height = height ?: 0,
        format = format ?: 0L,
        imageCount = imageCount ?: 0,
        reason = reason,
        xrResult = raw[2].ifEmpty { null }?.toIntOrNull(),
    )
}

/**
 * Parses the JNI string array from `nativeAcquireFilledImageRaw()` /
 * `nativeDestroyRaw()` (see app/src/main/cpp/xr_quad_jni.cpp).
 * Never throws: a malformed array degrades to a failed call with a
 * reason, never a crash. Only acquire reports an image index; the
 * destroy carries null. [vkResult] is the native `VkResult` code
 * when a Vulkan call produced one, null otherwise.
 */
fun parseNativeQuadCall(raw: Array<String>): XrQuadCallFacts {
    if (raw.size != 5) {
        return XrQuadCallFacts(
            ok = false,
            reason = "Malformed native quad call result " +
                "(expected 5 fields, got ${raw.size})",
            imageIndex = null,
            xrResult = null,
            vkResult = null,
        )
    }
    // A negative image index on an OK call is wire no honest
    // native side sent (M6 step 556): the JNI prints "" when
    // there is no index and the runtime's index is uint32.
    // Refused as a malformed failed call before it reaches the
    // quad layer; ERROR facts and destroy's null index are
    // unchanged.
    val okImageIndex = raw[2].ifEmpty { null }?.toIntOrNull()
    if (raw[0] == "OK" && okImageIndex != null && okImageIndex < 0) {
        return XrQuadCallFacts(
            ok = false,
            reason = "Malformed native quad call result " +
                "(negative image index)",
            imageIndex = null,
            xrResult = null,
            vkResult = null,
        )
    }
    return when (raw[0]) {
        "OK" -> XrQuadCallFacts(
            ok = true,
            reason = "",
            imageIndex = okImageIndex,
            xrResult = raw[3].ifEmpty { null }?.toIntOrNull(),
            vkResult = raw[4].ifEmpty { null }?.toIntOrNull(),
        )
        "ERROR" -> XrQuadCallFacts(
            ok = false,
            reason = raw[1].ifEmpty { "Native quad call failed with no reason" },
            imageIndex = raw[2].ifEmpty { null }?.toIntOrNull(),
            xrResult = raw[3].ifEmpty { null }?.toIntOrNull(),
            vkResult = raw[4].ifEmpty { null }?.toIntOrNull(),
        )
        else -> XrQuadCallFacts(
            ok = false,
            reason = "Unknown native quad call kind '${raw[0]}'",
            imageIndex = null,
            xrResult = null,
            vkResult = null,
        )
    }
}

/**
 * The native quad swapchain behind a bridge, with the last facts
 * kept for the activity to report. One call per operation — the
 * native side owns the single-swapchain state, so this class adds
 * no cache beyond the guards below: a retry after a failure
 * re-runs the native call.
 *
 * Caller-bug guards (same discipline as the frame loop): a second
 * create while created, or an acquire without a created swapchain,
 * are rejected in Kotlin without a native call — the fake bridge
 * in the harness counts calls, so a guard failure shows up as zero
 * calls.
 */
class NativeXrQuad(private val bridge: XrQuadBridge) {

    /** Facts from the latest create call, null before the first create. */
    var lastCreate: XrQuadFacts? = null
        private set

    /** Facts from the latest acquire / destroy call, null before the first. */
    var lastCall: XrQuadCallFacts? = null
        private set

    /** Whether the native side reports a created quad swapchain. */
    var created: Boolean = false
        private set

    /** The created swapchain's pixel size (0×0 when not created). */
    var width: Int = 0
        private set

    /** The created swapchain's pixel height (0×0 when not created). */
    var height: Int = 0
        private set

    /** The created swapchain's format (0 when not created). */
    var format: Long = 0L
        private set

    /** How many images the runtime gave the swapchain (0 when not created). */
    var imageCount: Int = 0
        private set

    fun create(width: Int, height: Int): XrQuadFacts {
        if (created) {
            val facts = XrQuadFacts(
                kind = XrQuadKind.ERROR,
                width = this.width,
                height = this.height,
                format = format,
                imageCount = imageCount,
                reason = "Quad swapchain is already created",
                xrResult = null,
            )
            lastCreate = facts
            return facts
        }
        val facts = bridge.create(width, height)
        lastCreate = facts
        if (facts.kind == XrQuadKind.CREATED) {
            created = true
            this.width = facts.width
            this.height = facts.height
            format = facts.format
            imageCount = facts.imageCount
        }
        return facts
    }

    fun destroy(): XrQuadCallFacts {
        val facts = bridge.destroy()
        lastCall = facts
        if (facts.ok) {
            created = false
            width = 0
            height = 0
            format = 0L
            imageCount = 0
        }
        return facts
    }

    /**
     * Acquires one filled quad image and returns its index in
     * [XrQuadCallFacts.imageIndex] — or the failure facts when no
     * image could be acquired / filled. Rejected in Kotlin without
     * a native call when no quad swapchain is created.
     */
    fun acquireFilledImage(): XrQuadCallFacts {
        if (!created) {
            val facts = XrQuadCallFacts(
                ok = false,
                reason = "No quad swapchain created — create it first",
                imageIndex = null,
                xrResult = null,
                vkResult = null,
            )
            lastCall = facts
            return facts
        }
        val facts = bridge.acquireFilledImage()
        lastCall = facts
        return facts
    }

    /**
     * Acquires one quad image filled with the caller's RGBA8
     * pixels (width × height × 4, top row first — the live login
     * form's, from [renderLoginFormPixels]) and returns its index
     * — or the failure facts. Rejected in Kotlin without a native
     * call when no quad swapchain is created, or when the buffer
     * is not exactly the swapchain's size (a short buffer would
     * upload a torn image; a long one would read past the
     * staging buffer — neither is uploaded).
     */
    fun acquireFilledImageWithPixels(pixels: ByteArray): XrQuadCallFacts {
        if (!created) {
            val facts = XrQuadCallFacts(
                ok = false,
                reason = "No quad swapchain created — create it first",
                imageIndex = null,
                xrResult = null,
                vkResult = null,
            )
            lastCall = facts
            return facts
        }
        // Long, so a wrapping extent cannot read as a
        // small one (M6 step 561,
        // docs/M6-NATIVE-PIXEL-COUNT.md): in Int, a
        // created 65536x65536 quad expected zero bytes,
        // so an empty buffer passed to the native
        // upload; the first extent past Int.MAX_VALUE
        // bytes wrapped negative and no buffer could
        // ever match the true size.
        val expected = width.toLong() * height * 4
        if (pixels.size.toLong() != expected) {
            val facts = XrQuadCallFacts(
                ok = false,
                reason = "Panel pixel buffer is ${pixels.size} bytes, " +
                    "expected $expected for ${width}x$height",
                imageIndex = null,
                xrResult = null,
                vkResult = null,
            )
            lastCall = facts
            return facts
        }
        val facts = bridge.acquireFilledImageWithPixels(pixels)
        lastCall = facts
        return facts
    }

    /**
     * The raw `XrSwapchain` handle of the created quad swapchain,
     * or 0 when there is none (not created). The handle is stable
     * for the swapchain's lifetime; it is for the frame loop's
     * `endFrame` quad layer only — Kotlin never destroys it.
     */
    fun swapchainHandle(): Long {
        if (!created) return 0L
        return bridge.swapchainHandle()
    }
}
