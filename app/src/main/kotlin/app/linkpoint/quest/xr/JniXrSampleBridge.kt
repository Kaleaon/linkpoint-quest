package app.linkpoint.quest.xr

/**
 * The JNI bridge for the native per-frame capture sampling: one
 * native call per operation ([create], [sample], [destroy]),
 * parsed by [parseNativeSampleCreate] / [parseNativeSample].
 *
 * The library load is the failure point, not the call: if
 * `libquest_xr.so` is absent (a build without the native step, or a
 * device the .so never shipped to), [tryCreate] returns
 * [LoaderMissingXrSampleBridge] and the sampler reports
 * loader-missing honestly — the activity never crashes on load. A
 * missing entry point at call time degrades the same way. The
 * probe bridge ([JniXrLoaderBridge]) loads the same library;
 * `System.loadLibrary` is idempotent, so whichever bridge loads
 * first wins and the second is a no-op.
 */
class JniXrSampleBridge : XrSampleBridge {

    override fun create(): XrSampleCreateFacts = try {
        parseNativeSampleCreate(nativeCreateRaw())
    } catch (t: Throwable) {
        XrSampleCreateFacts(
            kind = XrSampleKind.LOADER_MISSING,
            reason = "Native capture create entry point unavailable: " +
                (t.message ?: t::class.simpleName ?: "unknown error"),
            xrResult = null,
            eyeCreated = null,
            handCreated = null,
            bodyCreated = null,
            controllersCreated = null,
            bodyJointSet = null,
        )
    }

    override fun sample(displayTimeNs: Long, sampleEye: Boolean, sampleHands: Boolean, sampleBody: Boolean): XrSampleFacts = try {
        parseNativeSample(nativeSampleRaw(displayTimeNs, sampleEye, sampleHands, sampleBody))
    } catch (t: Throwable) {
        XrSampleFacts(
            kind = XrSampleKind.LOADER_MISSING,
            reason = "Native sample entry point unavailable: " +
                (t.message ?: t::class.simpleName ?: "unknown error"),
            xrResult = null,
            timestampNs = 0L,
            gaze = XrSamplePose.INVALID,
            leftController = XrControllerSample.INVALID,
            rightController = XrControllerSample.INVALID,
            leftHand = XrHandSample.INVALID,
            rightHand = XrHandSample.INVALID,
            body = XrBodySample.INVALID,
        )
    }

    override fun destroy(): XrFrameCallFacts = try {
        parseNativeFrameCall(nativeDestroyRaw())
    } catch (t: Throwable) {
        XrFrameCallFacts(
            ok = false,
            reason = "Native capture destroy entry point unavailable: " +
                (t.message ?: t::class.simpleName ?: "unknown error"),
            xrResult = null,
        )
    }

    /** One native capture-create call. Returns the String[8] from xr_sample_jni.cpp. */
    private external fun nativeCreateRaw(): Array<String>

    /** One native capture-destroy call. Returns the String[3] from xr_sample_jni.cpp. */
    private external fun nativeDestroyRaw(): Array<String>

    /** One native per-frame sample call. Returns the String[377] from xr_sample_jni.cpp. */
    private external fun nativeSampleRaw(displayTimeNs: Long, sampleEye: Boolean, sampleHands: Boolean, sampleBody: Boolean): Array<String>

    companion object {
        /** Loads `libquest_xr.so` and returns the JNI bridge, or the loader-missing bridge. */
        fun tryCreate(): XrSampleBridge = try {
            System.loadLibrary("quest_xr")
            JniXrSampleBridge()
        } catch (t: Throwable) {
            LoaderMissingXrSampleBridge
        }
    }
}
