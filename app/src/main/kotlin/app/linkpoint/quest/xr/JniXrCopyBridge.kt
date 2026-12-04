package app.linkpoint.quest.xr

import java.nio.ByteBuffer

/**
 * The JNI bridge for the native copy: one native call per copy,
 * parsed by [parseNativeCopy].
 *
 * The library load is the failure point, not the call: if
 * `libquest_xr.so` is absent (a build without the native step, or a
 * device the .so never shipped to), [tryCreate] returns
 * [LoaderMissingXrCopyBridge] and the copy reports loader-missing
 * honestly — the activity never crashes on load. A missing entry
 * point at call time degrades the same way. The probe, session,
 * and swapchain bridges ([JniXrLoaderBridge] /
 * [JniXrSessionBridge] / [JniXrSwapchainBridge]) load the same
 * library; `System.loadLibrary` is idempotent, so whichever
 * bridge loads first wins and the rest are no-ops.
 */
class JniXrCopyBridge : XrCopyBridge {

    override fun copy(
        viewIndex: Int,
        imageIndex: Int,
        pixels: ByteBuffer,
        width: Int,
        height: Int,
        dstFormat: Long,
    ): XrCopyFacts {
        return try {
            parseNativeCopy(
                nativeCopyRaw(viewIndex, imageIndex, pixels, width, height, dstFormat),
            )
        } catch (t: Throwable) {
            XrCopyFacts(
                ok = false,
                kind = XrCopyKind.LOADER_MISSING,
                reason = "Native copy entry point unavailable: " +
                    (t.message ?: t::class.simpleName ?: "unknown error"),
                vkResult = null,
            )
        }
    }

    /**
     * One native copy call. Returns the String[3] from
     * app/src/main/cpp/xr_copy_jni.cpp (kind, reason, vkResult).
     */
    private external fun nativeCopyRaw(
        viewIndex: Int,
        imageIndex: Int,
        pixels: ByteBuffer,
        width: Int,
        height: Int,
        dstFormat: Long,
    ): Array<String>

    companion object {
        /** Loads `libquest_xr.so` and returns the JNI bridge, or the loader-missing bridge. */
        fun tryCreate(): XrCopyBridge = try {
            System.loadLibrary("quest_xr")
            JniXrCopyBridge()
        } catch (t: Throwable) {
            LoaderMissingXrCopyBridge
        }
    }
}
