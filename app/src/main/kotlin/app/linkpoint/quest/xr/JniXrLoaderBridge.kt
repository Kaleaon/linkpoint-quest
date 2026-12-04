package app.linkpoint.quest.xr

/**
 * The JNI bridge for the native OpenXR probe: one native call
 * ([nativeProbeRaw]) per [probe], parsed by [parseNativeProbe].
 *
 * The library load is the failure point, not the call: if
 * `libquest_xr.so` is absent (a build without the native step, or a
 * device the .so never shipped to), [tryCreate] returns
 * [LoaderMissingXrBridge] and the session degrades to NO_RUNTIME
 * with an honest reason — the activity never crashes on load.
 * A missing entry point at call time degrades the same way.
 */
class JniXrLoaderBridge : XrLoaderBridge {

    override fun probe(): XrLoaderFacts {
        return try {
            parseNativeProbe(nativeProbeRaw())
        } catch (t: Throwable) {
            XrLoaderFacts(
                kind = XrLoaderKind.LOADER_MISSING,
                runtimeName = null,
                systemName = null,
                extensions = emptySet(),
                extensionsKnown = false,
                reason = "Native probe entry point unavailable: " +
                    (t.message ?: t::class.simpleName ?: "unknown error"),
                xrResult = null,
            )
        }
    }

    /**
     * One native probe call. Returns the String[7] documented in
     * app/src/main/cpp/xr_probe_jni.cpp (kind, runtimeName,
     * systemName, extensionsCsv, extensionsKnown, reason, xrResult).
     */
    private external fun nativeProbeRaw(): Array<String>

    companion object {
        /** Loads `libquest_xr.so` and returns the JNI bridge, or the loader-missing bridge. */
        fun tryCreate(): XrLoaderBridge = try {
            System.loadLibrary("quest_xr")
            JniXrLoaderBridge()
        } catch (t: Throwable) {
            LoaderMissingXrBridge
        }
    }
}
