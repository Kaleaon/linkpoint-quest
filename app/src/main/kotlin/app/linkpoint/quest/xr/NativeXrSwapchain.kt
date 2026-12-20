package app.linkpoint.quest.xr

import app.linkpoint.core.xr.XrCameraRig

/**
 * The native OpenXR swapchains for linkpoint-quest (M2 swapchain step).
 *
 * Pure Kotlin: the native side is behind [XrSwapchainBridge], so the
 * mapping and the JNI wire format are verifiable on the JVM without
 * a Quest, a loader, or the NDK. The real bridge is
 * [JniXrSwapchainBridge] (one JNI call per operation); the harness
 * uses a fake bridge.
 *
 * One swapchain per view of the `PRIMARY_STEREO` view configuration
 * (view 0 is the left eye, view 1 the right, per the OpenXR spec —
 * the view count is whatever the runtime reports, never hardcoded).
 * The format is picked by native code from the runtime's enumerated
 * list (R8G8B8A8_SRGB, then B8G8R8A8_SRGB, then the runtime's first
 * offer — never invented), at the runtime's recommended size and
 * sample count. The images stay native: Kotlin sees counts, acquire
 * indices, and the image handle value ([imageHandle]) for the
 * Filament renderer's copy step — never a `VkImage` object, and
 * never ownership of one (the runtime owns the images).
 *
 * The acquire / wait / release cycle wraps the stereo frame
 * driver's per-eye renders: [SwapchainEyeImagesAdapter] adapts this
 * class to the driver's [SwapchainEyeImages] hook, so each eye's
 * render draws into its own acquired image and releases it after.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The native swapchain create's answer kind — mirrors the C++ SwapchainKind. */
enum class XrSwapchainKind {
    CREATED,
    ABSENT,
    LOADER_MISSING,
    ERROR,
}

/**
 * One view's swapchain: the runtime's recommended image size, the
 * format native code picked from the runtime's list (a `VkFormat`
 * value as a Long), and how many images the runtime gave us.
 */
data class XrSwapchainView(
    val width: Int,
    val height: Int,
    val format: Long,
    val imageCount: Int,
)

/**
 * One native swapchain create call: the per-view swapchains when
 * created, plus the failure facts when not.
 *
 * [xrResult] is the native `XrResult` code when an OpenXR call
 * produced one, null when none did — null means "no code
 * reported", never an invented one (the probe's rule).
 */
data class XrSwapchainFacts(
    val kind: XrSwapchainKind,
    val views: List<XrSwapchainView>,
    val reason: String,
    val xrResult: Int?,
) {
    // The views whole and native reason word
    // never ride a toString (M6 step 519).
    override fun toString(): String =
        "XrSwapchainFacts(kind=$kind, " +
            "views=<redacted:${views.size}>, " +
            "reason=<redacted>, xrResult=$xrResult)"
}

/** One acquired swapchain image: which view it belongs to, which image index. */
data class XrSwapchainImage(
    val viewIndex: Int,
    val imageIndex: Int,
)

/** One native acquire / wait / release / destroy call: success or the honest failure. */
data class XrSwapchainCallFacts(
    val ok: Boolean,
    val reason: String,
    val imageIndex: Int?,
    val xrResult: Int?,
) {
    // The native reason word never rides a
    // toString (M6 step 519).
    override fun toString(): String =
        "XrSwapchainCallFacts(ok=$ok, " +
            "reason=<redacted>, imageIndex=$imageIndex, " +
            "xrResult=$xrResult)"
}

/** The swapchain surface the JNI bridge implements. */
interface XrSwapchainBridge {
    fun create(): XrSwapchainFacts
    fun destroy(): XrSwapchainCallFacts
    fun acquire(viewIndex: Int): XrSwapchainCallFacts
    fun wait(viewIndex: Int): XrSwapchainCallFacts
    fun release(viewIndex: Int): XrSwapchainCallFacts

    /**
     * The raw `VkImage` handle of one enumerated swapchain image, as
     * a Long — or 0 when there is none (no swapchains created, or the
     * view / image index is out of range). 0 is `VK_NULL_HANDLE`,
     * never a real image. The handle is for the Filament renderer's
     * native copy step only (docs/M2-FILAMENT.md); Kotlin never
     * destroys it or hands it to anything that would take ownership.
     */
    fun imageHandle(viewIndex: Int, imageIndex: Int): Long

    /**
     * The raw `XrSwapchain` handle of one created view, as a Long —
     * or 0 when there is none (no swapchains created, or the view
     * index is out of range). 0 is `XR_NULL_HANDLE`, never a real
     * swapchain. The handle is for the zero-copy Engine step only
     * (docs/M2-ZEROCOPY-PART2.md): it is handed to
     * `Engine::createSwapChain` as the platform's nativeWindow
     * token. Kotlin never destroys it or hands it to anything
     * that would take ownership — the runtime owns the swapchain.
     */
    fun swapchainHandle(viewIndex: Int): Long
}

/** The honest degrade: no native library, no swapchains — never a crash. */
object LoaderMissingXrSwapchainBridge : XrSwapchainBridge {
    override fun create(): XrSwapchainFacts = XrSwapchainFacts(
        kind = XrSwapchainKind.LOADER_MISSING,
        views = emptyList(),
        reason = "Native OpenXR loader library (quest_xr) is not linked on this build",
        xrResult = null,
    )

    override fun destroy(): XrSwapchainCallFacts = XrSwapchainCallFacts(
        ok = true,
        reason = "",
        imageIndex = null,
        xrResult = null,
    )

    override fun acquire(viewIndex: Int): XrSwapchainCallFacts = XrSwapchainCallFacts(
        ok = false,
        reason = "No swapchains created — the loader stub never creates them",
        imageIndex = null,
        xrResult = null,
    )

    override fun wait(viewIndex: Int): XrSwapchainCallFacts = acquire(viewIndex)

    override fun release(viewIndex: Int): XrSwapchainCallFacts = acquire(viewIndex)

    override fun imageHandle(viewIndex: Int, imageIndex: Int): Long = 0L

    override fun swapchainHandle(viewIndex: Int): Long = 0L
}

/**
 * Parses the JNI string array from `nativeCreateRaw()` (see
 * app/src/main/cpp/xr_swapchain_jni.cpp for the field order). Never
 * throws: a malformed array — too short, unknown kind, a bad view
 * count, a view whose numbers do not parse or are not positive —
 * degrades to loader-missing facts, never a crash and never an
 * invented swapchain.
 */
fun parseNativeSwapchains(raw: Array<String>): XrSwapchainFacts {
    if (raw.size < 4) {
        return XrSwapchainFacts(
            kind = XrSwapchainKind.LOADER_MISSING,
            views = emptyList(),
            reason = "Malformed native swapchain result " +
                "(expected at least 4 fields, got ${raw.size})",
            xrResult = null,
        )
    }
    val kind = when (raw[0]) {
        "CREATED" -> XrSwapchainKind.CREATED
        "ABSENT" -> XrSwapchainKind.ABSENT
        "LOADER_MISSING" -> XrSwapchainKind.LOADER_MISSING
        "ERROR" -> XrSwapchainKind.ERROR
        else -> return XrSwapchainFacts(
            kind = XrSwapchainKind.ERROR,
            views = emptyList(),
            reason = "Unknown native swapchain kind '${raw[0]}'",
            xrResult = null,
        )
    }
    val viewCount = raw[3].toIntOrNull()
    // The size match is Long arithmetic (M6 step 558): in Int,
    // 4 + 4 * viewCount wraps — a count of 2^30 made it 4 again,
    // so a 4-field array passed as a billion views and the
    // ArrayList sizing / per-view reads below crashed a parser
    // that promises never to throw. Ordinary counts are
    // unchanged; an overflowing one now refuses here.
    if (viewCount == null || viewCount < 0 ||
        raw.size.toLong() != 4L + 4L * viewCount
    ) {
        return XrSwapchainFacts(
            kind = XrSwapchainKind.LOADER_MISSING,
            views = emptyList(),
            reason = "Malformed native swapchain result " +
                "(view count ${raw[3]} does not match ${raw.size} fields)",
            xrResult = null,
        )
    }
    val views = ArrayList<XrSwapchainView>(viewCount)
    for (i in 0 until viewCount) {
        val base = 4 + 4 * i
        val width = raw[base].toIntOrNull()
        val height = raw[base + 1].toIntOrNull()
        val format = raw[base + 2].toLongOrNull()
        val imageCount = raw[base + 3].toIntOrNull()
        if (width == null || height == null || format == null || imageCount == null ||
            width <= 0 || height <= 0 || format <= 0 || imageCount <= 0
        ) {
            return XrSwapchainFacts(
                kind = XrSwapchainKind.LOADER_MISSING,
                views = emptyList(),
                reason = "Malformed native swapchain result " +
                    "(view $i has unparsable or non-positive fields)",
                xrResult = null,
            )
        }
        views += XrSwapchainView(width, height, format, imageCount)
    }
    val reason = raw[1].ifEmpty {
        if (kind == XrSwapchainKind.CREATED) "" else "Native swapchain reported $kind with no reason"
    }
    return XrSwapchainFacts(
        kind = kind,
        views = views,
        reason = reason,
        xrResult = raw[2].ifEmpty { null }?.toIntOrNull(),
    )
}

/**
 * Parses the JNI string array from `nativeAcquireRaw()` /
 * `nativeWaitRaw()` / `nativeReleaseRaw()` / `nativeDestroyRaw()`
 * (see app/src/main/cpp/xr_swapchain_jni.cpp). Never throws: a
 * malformed array degrades to a failed call with a reason, never a
 * crash. Only acquire reports an image index; the other calls
 * carry null.
 */
fun parseNativeSwapchainCall(raw: Array<String>): XrSwapchainCallFacts {
    if (raw.size != 4) {
        return XrSwapchainCallFacts(
            ok = false,
            reason = "Malformed native swapchain call result " +
                "(expected 4 fields, got ${raw.size})",
            imageIndex = null,
            xrResult = null,
        )
    }
    // A negative image index on an OK call is wire no honest
    // native side sent (M6 step 556): the JNI prints "" when
    // there is no index and the runtime's index is uint32, so a
    // negative stands as no image at all. Refused as a malformed
    // failed call before it reaches the copy/endFrame paths;
    // ERROR facts and the null index of wait/release/destroy
    // are unchanged.
    val okImageIndex = raw[2].ifEmpty { null }?.toIntOrNull()
    if (raw[0] == "OK" && okImageIndex != null && okImageIndex < 0) {
        return XrSwapchainCallFacts(
            ok = false,
            reason = "Malformed native swapchain call result " +
                "(negative image index)",
            imageIndex = null,
            xrResult = null,
        )
    }
    return when (raw[0]) {
        "OK" -> XrSwapchainCallFacts(
            ok = true,
            reason = "",
            imageIndex = okImageIndex,
            xrResult = raw[3].ifEmpty { null }?.toIntOrNull(),
        )
        "ERROR" -> XrSwapchainCallFacts(
            ok = false,
            reason = raw[1].ifEmpty { "Native swapchain call failed with no reason" },
            imageIndex = raw[2].ifEmpty { null }?.toIntOrNull(),
            xrResult = raw[3].ifEmpty { null }?.toIntOrNull(),
        )
        else -> XrSwapchainCallFacts(
            ok = false,
            reason = "Unknown native swapchain call kind '${raw[0]}'",
            imageIndex = null,
            xrResult = null,
        )
    }
}

/**
 * The native swapchains behind a bridge, with the last facts kept
 * for the activity to report. One call per operation — the native
 * side owns the single-set state, so this class adds no cache: a
 * retry after a failure re-runs the native call.
 */
class NativeXrSwapchain(private val bridge: XrSwapchainBridge) {

    /** Facts from the latest create call, null before the first create. */
    var lastCreate: XrSwapchainFacts? = null
        private set

    /** Facts from the latest acquire / wait / release / destroy call, null before the first. */
    var lastCall: XrSwapchainCallFacts? = null
        private set

    /** Whether the native side reports a created swapchain set. */
    var created: Boolean = false
        private set

    /** The created views (empty when not created). */
    var views: List<XrSwapchainView> = emptyList()
        private set

    fun create(): XrSwapchainFacts {
        val facts = bridge.create()
        lastCreate = facts
        created = facts.kind == XrSwapchainKind.CREATED
        views = if (created) facts.views else emptyList()
        return facts
    }

    fun destroy(): XrSwapchainCallFacts {
        val facts = bridge.destroy()
        lastCall = facts
        if (facts.ok) {
            created = false
            views = emptyList()
        }
        return facts
    }

    fun acquire(viewIndex: Int): XrSwapchainCallFacts {
        val facts = bridge.acquire(viewIndex)
        lastCall = facts
        return facts
    }

    fun wait(viewIndex: Int): XrSwapchainCallFacts {
        val facts = bridge.wait(viewIndex)
        lastCall = facts
        return facts
    }

    fun release(viewIndex: Int): XrSwapchainCallFacts {
        val facts = bridge.release(viewIndex)
        lastCall = facts
        return facts
    }

    /**
     * The raw `VkImage` handle of one enumerated swapchain image, or
     * 0 when there is none (not created, or the view / image index
     * is out of range). The handle is stable for the swapchain's
     * lifetime; it is for the Filament renderer's native copy step
     * only — Kotlin never destroys it. A negative index is a
     * caller bug and returns 0, never a native call.
     */
    fun imageHandle(viewIndex: Int, imageIndex: Int): Long {
        if (!created || viewIndex < 0 || viewIndex >= views.size ||
            imageIndex < 0 || imageIndex >= views[viewIndex].imageCount
        ) {
            return 0L
        }
        return bridge.imageHandle(viewIndex, imageIndex)
    }

    /**
     * The raw `XrSwapchain` handle of one created view, or 0 when
     * there is none (not created, or the view index is out of
     * range). The handle is stable for the swapchain's lifetime;
     * it is for the zero-copy Engine step only — Kotlin never
     * destroys it. A negative index is a caller bug and returns
     * 0, never a native call.
     */
    fun swapchainHandle(viewIndex: Int): Long {
        if (!created || viewIndex < 0 || viewIndex >= views.size) {
            return 0L
        }
        return bridge.swapchainHandle(viewIndex)
    }
}

/**
 * Adapts the native swapchains to the stereo frame driver's
 * per-eye hook ([SwapchainEyeImages]): view 0 is the left eye,
 * view 1 the right (the OpenXR `PRIMARY_STEREO` view order).
 * [acquireEye] acquires and waits, returning the image index; a
 * failed acquire or wait throws `IllegalStateException` with the
 * native reason and code, so the driver counts the frame failed
 * instead of rendering into an image it does not own. [releaseEye]
 * releases the image; a failed release throws the same way. The
 * view index is derived from the eye, never from a caller's
 * number, so the two eyes can never be swapped by mistake.
 */
class SwapchainEyeImagesAdapter(private val swapchain: NativeXrSwapchain) :
    SwapchainEyeImages {

    override fun acquireEye(eye: XrCameraRig.XrEye): Int {
        val viewIndex = viewIndexFor(eye)
        val acquired = swapchain.acquire(viewIndex)
        check(acquired.ok) {
            "swapchain acquire failed for $eye: ${acquired.reason}" +
                (acquired.xrResult?.let { " (XrResult $it)" } ?: "")
        }
        val waited = swapchain.wait(viewIndex)
        if (!waited.ok) {
            // A failed wait keeps the image acquired (native
            // contract) — release it here, so a wait timeout does
            // not wedge the view's next acquire.
            swapchain.release(viewIndex)
            throw IllegalStateException(
                "swapchain wait failed for $eye: ${waited.reason}" +
                    (waited.xrResult?.let { " (XrResult $it)" } ?: ""),
            )
        }
        return checkNotNull(acquired.imageIndex) {
            "swapchain acquire succeeded for $eye with no image index"
        }
    }

    override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {
        val released = swapchain.release(viewIndexFor(eye))
        check(released.ok) {
            "swapchain release failed for $eye: ${released.reason}" +
                (released.xrResult?.let { " (XrResult $it)" } ?: "")
        }
    }

    private fun viewIndexFor(eye: XrCameraRig.XrEye): Int = when (eye) {
        XrCameraRig.XrEye.LEFT -> 0
        XrCameraRig.XrEye.RIGHT -> 1
    }
}
