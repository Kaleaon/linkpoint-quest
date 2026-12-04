package app.linkpoint.quest.xr

/**
 * The JNI bridge for the native Filament Vulkan platform: one
 * native call per operation ([create], [destroy]), parsed by
 * [parseNativeFilamentPlatform] / [parseNativeFilamentPlatformCall].
 *
 * The library load is the failure point, not the call: if
 * `libquest_xr.so` is absent (a build without the native step, or a
 * device the .so never shipped to), [tryCreate] returns
 * [LoaderMissingXrFilamentPlatformBridge] and the create reports
 * loader-missing honestly — the activity never crashes on load.
 * A missing entry point at call time degrades the same way. The
 * probe, session, swapchain, copy, and frame bridges load the same
 * library; `System.loadLibrary` is idempotent, so whichever bridge
 * loads first wins and the rest are no-ops.
 */
class JniXrFilamentPlatformBridge : XrFilamentPlatformBridge {

    override fun create(): XrFilamentPlatformFacts {
        return try {
            parseNativeFilamentPlatform(nativeCreateRaw())
        } catch (t: Throwable) {
            XrFilamentPlatformFacts(
                kind = XrFilamentPlatformKind.LOADER_MISSING,
                reason = "Native Filament platform entry point unavailable: " +
                    (t.message ?: t::class.simpleName ?: "unknown error"),
                xrResult = null,
            )
        }
    }

    override fun destroy(): XrFilamentPlatformCallFacts {
        return try {
            parseNativeFilamentPlatformCall(nativeDestroyRaw())
        } catch (t: Throwable) {
            XrFilamentPlatformCallFacts(
                ok = false,
                reason = "Native Filament platform destroy entry point unavailable: " +
                    (t.message ?: t::class.simpleName ?: "unknown error"),
            )
        }
    }

    /**
     * One native create call. Returns the String[3] documented in
     * app/src/main/cpp/xr_filament_jni.cpp (kind, reason, xrResult).
     */
    private external fun nativeCreateRaw(): Array<String>

    /** One native destroy call. Returns the String[3] from xr_filament_jni.cpp. */
    private external fun nativeDestroyRaw(): Array<String>

    companion object {
        /** Loads `libquest_xr.so` and returns the JNI bridge, or the loader-missing bridge. */
        fun tryCreate(): XrFilamentPlatformBridge = try {
            System.loadLibrary("quest_xr")
            JniXrFilamentPlatformBridge()
        } catch (t: Throwable) {
            LoaderMissingXrFilamentPlatformBridge
        }
    }
}
