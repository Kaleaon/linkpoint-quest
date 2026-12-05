package app.linkpoint.quest.xr

/**
 * The JNI bridge for the native OpenXR quad-layer swapchain: one
 * native call per operation ([create], [destroy],
 * [acquireFilledImage], [acquireFilledImageWithPixels],
 * [swapchainHandle]), parsed by
 * [parseNativeQuad] / [parseNativeQuadCall].
 *
 * The library load is the failure point, not the call: if
 * `libquest_xr.so` is absent (a build without the native step, or a
 * device the .so never shipped to), [tryCreate] returns
 * [LoaderMissingXrQuadBridge] and the create reports loader-missing
 * honestly — the activity never crashes on load. A missing entry
 * point at call time degrades the same way. The probe and session
 * bridges ([JniXrLoaderBridge] / [JniXrSessionBridge]) load the
 * same library; `System.loadLibrary` is idempotent, so whichever
 * bridge loads first wins and the rest are no-ops.
 */
class JniXrQuadBridge : XrQuadBridge {

    override fun create(width: Int, height: Int): XrQuadFacts {
        return try {
            parseNativeQuad(nativeCreateRaw(width, height))
        } catch (t: Throwable) {
            XrQuadFacts(
                kind = XrQuadKind.LOADER_MISSING,
                width = 0,
                height = 0,
                format = 0L,
                imageCount = 0,
                reason = "Native quad entry point unavailable: " +
                    (t.message ?: t::class.simpleName ?: "unknown error"),
                xrResult = null,
            )
        }
    }

    override fun destroy(): XrQuadCallFacts = call("destroy") { nativeDestroyRaw() }

    override fun acquireFilledImage(): XrQuadCallFacts =
        call("acquire filled image") { nativeAcquireFilledImageRaw() }

    override fun acquireFilledImageWithPixels(pixels: ByteArray): XrQuadCallFacts =
        call("acquire filled image with pixels") {
            nativeAcquireFilledImageWithPixelsRaw(pixels)
        }

    override fun swapchainHandle(): Long {
        return try {
            nativeSwapchainHandleRaw()
        } catch (t: Throwable) {
            0L
        }
    }

    private inline fun call(
        op: String,
        raw: () -> Array<String>,
    ): XrQuadCallFacts {
        return try {
            parseNativeQuadCall(raw())
        } catch (t: Throwable) {
            XrQuadCallFacts(
                ok = false,
                reason = "Native $op entry point unavailable: " +
                    (t.message ?: t::class.simpleName ?: "unknown error"),
                imageIndex = null,
                xrResult = null,
                vkResult = null,
            )
        }
    }

    /**
     * One native create call. Returns the String[7] documented in
     * app/src/main/cpp/xr_quad_jni.cpp (kind, reason, xrResult,
     * width, height, format, imageCount).
     */
    private external fun nativeCreateRaw(width: Int, height: Int): Array<String>

    /** One native destroy call. Returns the String[5] from xr_quad_jni.cpp. */
    private external fun nativeDestroyRaw(): Array<String>

    /** One native acquire-fill-release call. Returns the String[5] from xr_quad_jni.cpp. */
    private external fun nativeAcquireFilledImageRaw(): Array<String>

    /**
     * One native acquire-fill-release call with the caller's
     * pixels (RGBA8, width × height × 4, top row first — the live
     * login form's). Returns the String[5] from xr_quad_jni.cpp.
     */
    private external fun nativeAcquireFilledImageWithPixelsRaw(pixels: ByteArray): Array<String>

    /**
     * One native swapchain-handle call. Returns the raw
     * `XrSwapchain` handle for the created quad swapchain, or 0
     * when there is none — see app/src/main/cpp/xr_quad_jni.cpp.
     */
    private external fun nativeSwapchainHandleRaw(): Long

    companion object {
        /** Loads `libquest_xr.so` and returns the JNI bridge, or the loader-missing bridge. */
        fun tryCreate(): XrQuadBridge = try {
            System.loadLibrary("quest_xr")
            JniXrQuadBridge()
        } catch (t: Throwable) {
            LoaderMissingXrQuadBridge
        }
    }
}
