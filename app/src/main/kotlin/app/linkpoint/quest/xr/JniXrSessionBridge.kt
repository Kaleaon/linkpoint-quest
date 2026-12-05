package app.linkpoint.quest.xr

/**
 * The JNI bridge for the native OpenXR session attach: one native
 * call per operation ([attach], [begin], [end], [detach]), parsed
 * by [parseNativeAttach] / [parseNativeSessionCall].
 *
 * The library load is the failure point, not the call: if
 * `libquest_xr.so` is absent (a build without the native step, or a
 * device the .so never shipped to), [tryCreate] returns
 * [LoaderMissingXrSessionBridge] and the session reports the attach
 * as loader-missing honestly — the activity never crashes on load.
 * A missing entry point at call time degrades the same way. The
 * probe bridge ([JniXrLoaderBridge]) loads the same library;
 * `System.loadLibrary` is idempotent, so whichever bridge loads
 * first wins and the second is a no-op.
 */
class JniXrSessionBridge : XrSessionBridge {

    override fun attach(): XrSessionAttachFacts {
        return try {
            parseNativeAttach(nativeAttachRaw())
        } catch (t: Throwable) {
            XrSessionAttachFacts(
                kind = XrSessionAttachKind.LOADER_MISSING,
                runtimeName = null,
                systemName = null,
                reason = "Native attach entry point unavailable: " +
                    (t.message ?: t::class.simpleName ?: "unknown error"),
                xrResult = null,
                vkResult = null,
                viewConfig = "",
            )
        }
    }

    override fun begin(): XrSessionCallFacts = call("begin") { nativeBeginRaw() }

    override fun end(): XrSessionCallFacts = call("end") { nativeEndRaw() }

    override fun detach(): XrSessionCallFacts = call("detach") { nativeDetachRaw() }

    private inline fun call(
        op: String,
        raw: () -> Array<String>,
    ): XrSessionCallFacts {
        return try {
            parseNativeSessionCall(raw())
        } catch (t: Throwable) {
            XrSessionCallFacts(
                ok = false,
                reason = "Native $op entry point unavailable: " +
                    (t.message ?: t::class.simpleName ?: "unknown error"),
                xrResult = null,
                vkResult = null,
            )
        }
    }

    /**
     * One native attach call. Returns the String[15] documented in
     * app/src/main/cpp/xr_session_jni.cpp (kind, runtimeName,
     * systemName, reason, xrResult, vkResult, viewConfig, then the
     * six M3 capture flags + the two M5 face-tracking flags).
     */
    private external fun nativeAttachRaw(): Array<String>

    /** One native begin call. Returns the String[4] from xr_session_jni.cpp. */
    private external fun nativeBeginRaw(): Array<String>

    /** One native end call. Returns the String[4] from xr_session_jni.cpp. */
    private external fun nativeEndRaw(): Array<String>

    /** One native detach call. Returns the String[4] from xr_session_jni.cpp. */
    private external fun nativeDetachRaw(): Array<String>

    companion object {
        /** Loads `libquest_xr.so` and returns the JNI bridge, or the loader-missing bridge. */
        fun tryCreate(): XrSessionBridge = try {
            System.loadLibrary("quest_xr")
            JniXrSessionBridge()
        } catch (t: Throwable) {
            LoaderMissingXrSessionBridge
        }
    }
}
