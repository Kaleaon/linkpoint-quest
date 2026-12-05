package app.linkpoint.quest.xr

/**
 * The JNI bridge for the native OpenXR swapchains: one native call
 * per operation ([create], [destroy], [acquire], [wait], [release],
 * [imageHandle]), parsed by [parseNativeSwapchains] /
 * [parseNativeSwapchainCall].
 *
 * The library load is the failure point, not the call: if
 * `libquest_xr.so` is absent (a build without the native step, or a
 * device the .so never shipped to), [tryCreate] returns
 * [LoaderMissingXrSwapchainBridge] and the create reports
 * loader-missing honestly — the activity never crashes on load.
 * A missing entry point at call time degrades the same way. The
 * probe and session bridges ([JniXrLoaderBridge] /
 * [JniXrSessionBridge]) load the same library;
 * `System.loadLibrary` is idempotent, so whichever bridge loads
 * first wins and the rest are no-ops.
 */
class JniXrSwapchainBridge : XrSwapchainBridge {

    override fun create(): XrSwapchainFacts {
        return try {
            parseNativeSwapchains(nativeCreateRaw())
        } catch (t: Throwable) {
            XrSwapchainFacts(
                kind = XrSwapchainKind.LOADER_MISSING,
                views = emptyList(),
                reason = "Native swapchain entry point unavailable: " +
                    (t.message ?: t::class.simpleName ?: "unknown error"),
                xrResult = null,
            )
        }
    }

    override fun destroy(): XrSwapchainCallFacts = call("destroy") { nativeDestroyRaw() }

    override fun acquire(viewIndex: Int): XrSwapchainCallFacts =
        call("acquire") { nativeAcquireRaw(viewIndex) }

    override fun wait(viewIndex: Int): XrSwapchainCallFacts =
        call("wait") { nativeWaitRaw(viewIndex) }

    override fun release(viewIndex: Int): XrSwapchainCallFacts =
        call("release") { nativeReleaseRaw(viewIndex) }

    override fun imageHandle(viewIndex: Int, imageIndex: Int): Long {
        return try {
            nativeImageHandleRaw(viewIndex, imageIndex)
        } catch (t: Throwable) {
            0L
        }
    }

    override fun swapchainHandle(viewIndex: Int): Long {
        return try {
            nativeSwapchainHandleRaw(viewIndex)
        } catch (t: Throwable) {
            0L
        }
    }

    private inline fun call(
        op: String,
        raw: () -> Array<String>,
    ): XrSwapchainCallFacts {
        return try {
            parseNativeSwapchainCall(raw())
        } catch (t: Throwable) {
            XrSwapchainCallFacts(
                ok = false,
                reason = "Native $op entry point unavailable: " +
                    (t.message ?: t::class.simpleName ?: "unknown error"),
                imageIndex = null,
                xrResult = null,
            )
        }
    }

    /**
     * One native create call. Returns the String[4 + 4 * viewCount]
     * documented in app/src/main/cpp/xr_swapchain_jni.cpp (kind,
     * reason, xrResult, viewCount, then width / height / format /
     * imageCount per view).
     */
    private external fun nativeCreateRaw(): Array<String>

    /** One native acquire call. Returns the String[4] from xr_swapchain_jni.cpp. */
    private external fun nativeAcquireRaw(viewIndex: Int): Array<String>

    /** One native wait call. Returns the String[4] from xr_swapchain_jni.cpp. */
    private external fun nativeWaitRaw(viewIndex: Int): Array<String>

    /** One native release call. Returns the String[4] from xr_swapchain_jni.cpp. */
    private external fun nativeReleaseRaw(viewIndex: Int): Array<String>

    /** One native destroy call. Returns the String[4] from xr_swapchain_jni.cpp. */
    private external fun nativeDestroyRaw(): Array<String>

    /**
     * One native image-handle call. Returns the raw `VkImage`
     * handle for the enumerated swapchain image, or 0 when there is
     * none — see app/src/main/cpp/xr_swapchain_jni.cpp.
     */
    private external fun nativeImageHandleRaw(viewIndex: Int, imageIndex: Int): Long

    /**
     * One native swapchain-handle call. Returns the raw
     * `XrSwapchain` handle for the created view, or 0 when there is
     * none — see app/src/main/cpp/xr_swapchain_jni.cpp.
     */
    private external fun nativeSwapchainHandleRaw(viewIndex: Int): Long

    companion object {
        /** Loads `libquest_xr.so` and returns the JNI bridge, or the loader-missing bridge. */
        fun tryCreate(): XrSwapchainBridge = try {
            System.loadLibrary("quest_xr")
            JniXrSwapchainBridge()
        } catch (t: Throwable) {
            LoaderMissingXrSwapchainBridge
        }
    }
}
