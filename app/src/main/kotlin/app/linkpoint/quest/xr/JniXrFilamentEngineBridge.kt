package app.linkpoint.quest.xr

/**
 * The JNI bridge for the native Filament Engine: one native call
 * per operation ([createEngine], [destroyEngine],
 * [createSwapchain], [acquiredIndex]), parsed by
 * [parseNativeFilamentEngine] / [parseNativeFilamentEngineCall] /
 * [parseNativeFilamentEngineSwapchain].
 *
 * The library load is the failure point, not the call: if
 * `libquest_xr.so` is absent (a build without the native step, or a
 * device the .so never shipped to), [tryCreate] returns
 * [LoaderMissingXrFilamentEngineBridge] and the create reports
 * loader-missing honestly — the activity never crashes on load.
 * A missing entry point at call time degrades the same way. The
 * platform, probe, session, swapchain, copy, frame, and sample
 * bridges load the same library; `System.loadLibrary` is
 * idempotent, so whichever bridge loads first wins and the rest
 * are no-ops.
 */
class JniXrFilamentEngineBridge : XrFilamentEngineBridge {

    override fun createEngine(): XrFilamentEngineFacts {
        return try {
            parseNativeFilamentEngine(nativeCreateEngineRaw())
        } catch (t: Throwable) {
            XrFilamentEngineFacts(
                kind = XrFilamentEngineKind.LOADER_MISSING,
                reason = "Native Filament Engine entry point unavailable: " +
                    (t.message ?: t::class.simpleName ?: "unknown error"),
                xrResult = null,
                enginePtr = 0L,
            )
        }
    }

    override fun destroyEngine(enginePtr: Long): XrFilamentEngineCallFacts {
        return try {
            parseNativeFilamentEngineCall(nativeDestroyEngineRaw(enginePtr))
        } catch (t: Throwable) {
            XrFilamentEngineCallFacts(
                ok = false,
                reason = "Native Filament Engine destroy entry point unavailable: " +
                    (t.message ?: t::class.simpleName ?: "unknown error"),
            )
        }
    }

    override fun createSwapchain(
        enginePtr: Long,
        xrSwapchainHandle: Long,
    ): XrFilamentEngineSwapchainFacts {
        return try {
            parseNativeFilamentEngineSwapchain(
                nativeCreateEngineSwapChainRaw(enginePtr, xrSwapchainHandle),
            )
        } catch (t: Throwable) {
            XrFilamentEngineSwapchainFacts(
                kind = XrFilamentEngineKind.LOADER_MISSING,
                reason = "Native Filament Engine SwapChain entry point unavailable: " +
                    (t.message ?: t::class.simpleName ?: "unknown error"),
                swapchainPtr = 0L,
            )
        }
    }

    override fun acquiredIndex(viewIndex: Int): Int {
        return try {
            nativeAcquiredIndexRaw(viewIndex)
        } catch (t: Throwable) {
            -1
        }
    }

    /**
     * One native Engine create call. Returns the String[4]
     * documented in app/src/main/cpp/xr_filament_jni.cpp (kind,
     * reason, xrResult, engine pointer).
     */
    private external fun nativeCreateEngineRaw(): Array<String>

    /** One native Engine destroy call. Returns the String[3] from xr_filament_jni.cpp. */
    private external fun nativeDestroyEngineRaw(enginePtr: Long): Array<String>

    /**
     * One native Engine SwapChain create call. Returns the String[4]
     * documented in app/src/main/cpp/xr_filament_jni.cpp (kind,
     * reason, xrResult, swapchain pointer).
     */
    private external fun nativeCreateEngineSwapChainRaw(
        enginePtr: Long,
        xrSwapchainHandle: Long,
    ): Array<String>

    /**
     * One native acquired-index call. Returns the platform's last
     * acquired image index for the view, or -1 when none — see
     * app/src/main/cpp/xr_filament_jni.cpp.
     */
    private external fun nativeAcquiredIndexRaw(viewIndex: Int): Int

    companion object {
        /** Loads `libquest_xr.so` and returns the JNI bridge, or the loader-missing bridge. */
        fun tryCreate(): XrFilamentEngineBridge = try {
            System.loadLibrary("quest_xr")
            JniXrFilamentEngineBridge()
        } catch (t: Throwable) {
            LoaderMissingXrFilamentEngineBridge
        }
    }
}
