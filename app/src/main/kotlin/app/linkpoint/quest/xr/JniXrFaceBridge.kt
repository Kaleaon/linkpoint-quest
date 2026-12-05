package app.linkpoint.quest.xr

import app.linkpoint.core.tracking.FaceDataSource
import app.linkpoint.core.tracking.FaceExpression

/**
 * The JNI bridge for the native per-frame face tracking sampling:
 * one native call per operation ([create], [sample], [destroy]),
 * parsed by [parseNativeFaceCreate] / [parseNativeFaceSample].
 *
 * The library load is the failure point, not the call: if
 * `libquest_xr.so` is absent (a build without the native step, or a
 * device the .so never shipped to), [tryCreate] returns
 * [LoaderMissingXrFaceBridge] and the tracker reports
 * loader-missing honestly — the activity never crashes on load. A
 * missing entry point at call time degrades the same way. The
 * probe bridge ([JniXrLoaderBridge]) loads the same library;
 * `System.loadLibrary` is idempotent, so whichever bridge loads
 * first wins and the second is a no-op.
 */
class JniXrFaceBridge : XrFaceBridge {

    override fun create(): XrFaceCreateFacts = try {
        parseNativeFaceCreate(nativeCreateRaw())
    } catch (t: Throwable) {
        XrFaceCreateFacts(
            kind = XrFaceKind.LOADER_MISSING,
            reason = "Native face tracker create entry point unavailable: " +
                (t.message ?: t::class.simpleName ?: "unknown error"),
            xrResult = null,
            faceEnabled = null,
            faceCreated = null,
            dataSource = null,
        )
    }

    override fun sample(displayTimeNs: Long): XrFaceSampleFacts = try {
        parseNativeFaceSample(nativeSampleRaw(displayTimeNs))
    } catch (t: Throwable) {
        XrFaceSampleFacts(
            kind = XrFaceKind.LOADER_MISSING,
            reason = "Native face sample entry point unavailable: " +
                (t.message ?: t::class.simpleName ?: "unknown error"),
            xrResult = null,
            timestampNs = 0L,
            valid = false,
            dataSource = FaceDataSource.VISUAL,
            weights = FloatArray(FaceExpression.COUNT),
            confidences = FloatArray(FaceSample.CONFIDENCE_COUNT),
        )
    }

    override fun destroy(): XrFrameCallFacts = try {
        parseNativeFrameCall(nativeDestroyRaw())
    } catch (t: Throwable) {
        XrFrameCallFacts(
            ok = false,
            reason = "Native face tracker destroy entry point unavailable: " +
                (t.message ?: t::class.simpleName ?: "unknown error"),
            xrResult = null,
        )
    }

    /** One native face-tracker-create call. Returns the String[5] from xr_face_jni.cpp. */
    private external fun nativeCreateRaw(): Array<String>

    /** One native face-tracker-destroy call. Returns the String[3] from xr_face_jni.cpp. */
    private external fun nativeDestroyRaw(): Array<String>

    /** One native per-frame face sample call. Returns the String[78] from xr_face_jni.cpp. */
    private external fun nativeSampleRaw(displayTimeNs: Long): Array<String>

    companion object {
        /** Loads `libquest_xr.so` and returns the JNI bridge, or the loader-missing bridge. */
        fun tryCreate(): XrFaceBridge = try {
            System.loadLibrary("quest_xr")
            JniXrFaceBridge()
        } catch (t: Throwable) {
            LoaderMissingXrFaceBridge
        }
    }
}
