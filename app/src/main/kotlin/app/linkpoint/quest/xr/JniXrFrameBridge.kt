package app.linkpoint.quest.xr

/**
 * The JNI bridge for the native OpenXR frame loop: one native call
 * per operation ([createSpaces], [destroySpaces], [waitFrame],
 * [beginFrame], [locateViews], [endFrame], [pollEvents]), parsed by
 * [parseNativeFrameCall] / [parseNativeFrameWait] /
 * [parseNativeFrameViews] / [parseNativeFrameEvents].
 *
 * The library load is the failure point, not the call: if
 * `libquest_xr.so` is absent (a build without the native step, or a
 * device the .so never shipped to), [tryCreate] returns
 * [LoaderMissingXrFrameBridge] and the frame loop reports
 * loader-missing honestly — the activity never crashes on load. A
 * missing entry point at call time degrades the same way. The
 * probe bridge ([JniXrLoaderBridge]) loads the same library;
 * `System.loadLibrary` is idempotent, so whichever bridge loads
 * first wins and the second is a no-op.
 */
class JniXrFrameBridge : XrFrameBridge {

    override fun createSpaces(): XrFrameCallFacts = call("create spaces") { nativeCreateSpacesRaw() }

    override fun destroySpaces(): XrFrameCallFacts = call("destroy spaces") { nativeDestroySpacesRaw() }

    override fun waitFrame(): XrFrameWaitFacts = try {
        parseNativeFrameWait(nativeWaitFrameRaw())
    } catch (t: Throwable) {
        XrFrameWaitFacts(
            kind = XrFrameKind.LOADER_MISSING,
            shouldRender = false,
            predictedDisplayTimeNs = 0L,
            predictedDisplayPeriodNs = 0L,
            reason = "Native wait frame entry point unavailable: " +
                (t.message ?: t::class.simpleName ?: "unknown error"),
            xrResult = null,
        )
    }

    override fun beginFrame(): XrFrameCallFacts = call("begin frame") { nativeBeginFrameRaw() }

    override fun locateViews(displayTimeNs: Long): XrFrameViewsFacts = try {
        parseNativeFrameViews(nativeLocateViewsRaw(displayTimeNs))
    } catch (t: Throwable) {
        XrFrameViewsFacts(
            kind = XrFrameKind.LOADER_MISSING,
            headPosition = doubleArrayOf(0.0, 0.0, 0.0),
            headOrientation = doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            headPositionValid = false,
            headOrientationValid = false,
            views = emptyList(),
            reason = "Native locate views entry point unavailable: " +
                (t.message ?: t::class.simpleName ?: "unknown error"),
            xrResult = null,
        )
    }

    override fun endFrame(
        leftImageIndex: Int,
        rightImageIndex: Int,
        hasLayers: Boolean,
        quad: XrFrameQuadLayer?,
    ): XrFrameCallFacts = call("end frame") {
        nativeEndFrameRaw(
            leftImageIndex,
            rightImageIndex,
            hasLayers,
            quad?.imageIndex ?: -1,
            quad?.let {
                doubleArrayOf(
                    it.position[0], it.position[1], it.position[2],
                    it.orientation[0], it.orientation[1],
                    it.orientation[2], it.orientation[3],
                )
            },
            quad?.widthM ?: 0.0,
            quad?.heightM ?: 0.0,
        )
    }

    override fun pollEvents(): XrFrameEventsFacts = try {
        parseNativeFrameEvents(nativePollEventsRaw())
    } catch (t: Throwable) {
        XrFrameEventsFacts(
            kind = XrFrameKind.LOADER_MISSING,
            state = XrFrameSessionState.NONE,
            stateChanged = false,
            reason = "Native poll events entry point unavailable: " +
                (t.message ?: t::class.simpleName ?: "unknown error"),
            xrResult = null,
        )
    }

    private inline fun call(
        op: String,
        raw: () -> Array<String>,
    ): XrFrameCallFacts {
        return try {
            parseNativeFrameCall(raw())
        } catch (t: Throwable) {
            XrFrameCallFacts(
                ok = false,
                reason = "Native $op entry point unavailable: " +
                    (t.message ?: t::class.simpleName ?: "unknown error"),
                xrResult = null,
            )
        }
    }

    /** One native create-spaces call. Returns the String[3] from xr_frame_jni.cpp. */
    private external fun nativeCreateSpacesRaw(): Array<String>

    /** One native destroy-spaces call. Returns the String[3] from xr_frame_jni.cpp. */
    private external fun nativeDestroySpacesRaw(): Array<String>

    /** One native wait-frame call. Returns the String[6] from xr_frame_jni.cpp. */
    private external fun nativeWaitFrameRaw(): Array<String>

    /** One native begin-frame call. Returns the String[3] from xr_frame_jni.cpp. */
    private external fun nativeBeginFrameRaw(): Array<String>

    /** One native locate-views call. Returns the String[12 + 12 * viewCount] from xr_frame_jni.cpp. */
    private external fun nativeLocateViewsRaw(displayTimeNs: Long): Array<String>

    /** One native end-frame call. Returns the String[3] from xr_frame_jni.cpp. */
    private external fun nativeEndFrameRaw(
        leftImageIndex: Int,
        rightImageIndex: Int,
        hasLayers: Boolean,
        quadImageIndex: Int,
        quadPose: DoubleArray?,
        quadWidthM: Double,
        quadHeightM: Double,
    ): Array<String>

    /** One native poll-events call. Returns the String[4] from xr_frame_jni.cpp. */
    private external fun nativePollEventsRaw(): Array<String>

    companion object {
        /** Loads `libquest_xr.so` and returns the JNI bridge, or the loader-missing bridge. */
        fun tryCreate(): XrFrameBridge = try {
            System.loadLibrary("quest_xr")
            JniXrFrameBridge()
        } catch (t: Throwable) {
            LoaderMissingXrFrameBridge
        }
    }
}
