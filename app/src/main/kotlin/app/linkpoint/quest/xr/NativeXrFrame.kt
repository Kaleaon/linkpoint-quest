package app.linkpoint.quest.xr

import app.linkpoint.core.xr.XrCameraRig

/**
 * The native OpenXR frame loop for linkpoint-quest (M2 frame-loop step).
 *
 * Pure Kotlin: the native side is behind [XrFrameBridge], so the
 * mapping and the JNI wire format are verifiable on the JVM without
 * a Quest, a loader, or the NDK. The real bridge is
 * [JniXrFrameBridge] (one JNI call per operation); the harness
 * uses a fake bridge.
 *
 * One frame, in order, per the OpenXR 1.x spec: `xrWaitFrame`
 * (predicted display time + shouldRender) -> `xrBeginFrame` ->
 * `xrLocateViews` (head pose + per-eye poses + FOVs, in the LOCAL
 * reference space) -> the stereo frame driver renders both eyes
 * through the swapchain images -> `xrEndFrame` (projection layer
 * with the acquired image indices, or an empty frame when
 * shouldRender is false or the frame was skipped). The
 * `xrPollEvent` drain runs once per iteration and reports the
 * latest session state, so the loop stops when the runtime says
 * STOPPING / EXITING / LOSS_PENDING instead of waiting forever.
 * The LOCAL + VIEW reference spaces are created once per VR
 * session ([createSpaces]) and destroyed with it.
 *
 * The located views are exactly 2 (PRIMARY_STEREO, view 0 LEFT,
 * view 1 RIGHT) — a runtime that reports any other count is an
 * error, never a half-built frame. Poses whose position or
 * orientation is not valid are reported as such, never faked:
 * the frame loop skips the frame instead of rendering from a
 * pose the runtime did not stand behind.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The native frame loop's answer kind — mirrors the C++ FrameKind. */
enum class XrFrameKind {
    OK,
    ABSENT,
    LOADER_MISSING,
    ERROR,
}

/** The session states the frame loop acts on — mirrors the C++ FrameSessionState. */
enum class XrFrameSessionState {
    NONE,
    IDLE,
    READY,
    SYNCHRONIZED,
    VISIBLE,
    FOCUSED,
    STOPPING,
    EXITING,
    LOSS_PENDING,
}

/** One native frame-loop call: success or the honest failure. */
data class XrFrameCallFacts(
    val ok: Boolean,
    val reason: String,
    val xrResult: Int?,
) {
    // The native reason word never rides a
    // toString (M6 step 519).
    override fun toString(): String =
        "XrFrameCallFacts(ok=$ok, " +
            "reason=<redacted>, xrResult=$xrResult)"
}

/** One native `xrWaitFrame` call: whether to render, and the predicted display time. */
data class XrFrameWaitFacts(
    val kind: XrFrameKind,
    val shouldRender: Boolean,
    val predictedDisplayTimeNs: Long,
    val predictedDisplayPeriodNs: Long,
    val reason: String,
    val xrResult: Int?,
) {
    // The native reason word never rides a
    // toString (M6 step 519).
    override fun toString(): String =
        "XrFrameWaitFacts(kind=$kind, " +
            "shouldRender=$shouldRender, " +
            "predictedDisplayTimeNs=$predictedDisplayTimeNs, " +
            "predictedDisplayPeriodNs=$predictedDisplayPeriodNs, " +
            "reason=<redacted>, xrResult=$xrResult)"
}

/** One located view: pose + FOV + validity, as the runtime reported it. */
data class XrFrameView(
    val position: DoubleArray,
    val orientation: DoubleArray,
    val fov: XrCameraRig.XrFov,
    val positionValid: Boolean,
    val orientationValid: Boolean,
) {
    // The located pose and FOV angles never
    // ride a toString (M6 step 518).
    override fun toString(): String =
        "XrFrameView(position=<redacted>, " +
            "orientation=<redacted>, fov=<redacted>, " +
            "positionValid=$positionValid, " +
            "orientationValid=$orientationValid)"
}

/** One native `xrLocateViews` (+ head pose) call. */
data class XrFrameViewsFacts(
    val kind: XrFrameKind,
    val headPosition: DoubleArray,
    val headOrientation: DoubleArray,
    val headPositionValid: Boolean,
    val headOrientationValid: Boolean,
    /** Exactly 2 entries (LEFT then RIGHT) when [kind] is OK, empty otherwise. */
    val views: List<XrFrameView>,
    val reason: String,
    val xrResult: Int?,
) {
    // The head pose, located views whole and
    // reason never ride a toString (M6 step 518).
    override fun toString(): String =
        "XrFrameViewsFacts(kind=$kind, " +
            "headPosition=<redacted>, " +
            "headOrientation=<redacted>, " +
            "headPositionValid=$headPositionValid, " +
            "headOrientationValid=$headOrientationValid, " +
            "views=<redacted:${views.size}>, " +
            "reason=<redacted>, xrResult=$xrResult)"
}

/** One native `xrPollEvent` drain: the latest session state seen, if any. */
data class XrFrameEventsFacts(
    val kind: XrFrameKind,
    val state: XrFrameSessionState,
    val stateChanged: Boolean,
    val reason: String,
    val xrResult: Int?,
) {
    // The native reason word never rides a
    // toString (M6 step 519).
    override fun toString(): String =
        "XrFrameEventsFacts(kind=$kind, state=$state, " +
            "stateChanged=$stateChanged, " +
            "reason=<redacted>, xrResult=$xrResult)"
}

/**
 * One quad layer for `endFrame`: the login panel's quad swapchain
 * image (already acquired, filled, and released by the quad
 * module), its pose in the LOCAL reference space ([position] xyz +
 * [orientation] xyzw, as `placePanelInFrontOfHead` builds it), and
 * its physical size in metres. Null means the frame has no panel.
 * The native side validates the image index against the quad
 * swapchain's facts, never against a number the caller invented.
 */
data class XrFrameQuadLayer(
    val imageIndex: Int,
    val position: DoubleArray,
    val orientation: DoubleArray,
    val widthM: Double,
    val heightM: Double,
) {
    // The panel pose never rides a toString
    // (M6 step 532) — it is placed in front
    // of the wearer's head, so it carries
    // the head pose; image index and size
    // stay.
    override fun toString(): String =
        "XrFrameQuadLayer(imageIndex=$imageIndex, " +
            "position=<redacted>, " +
            "orientation=<redacted>, " +
            "widthM=$widthM, heightM=$heightM)"
}

/** The frame-loop surface the JNI bridge implements. */
interface XrFrameBridge {
    fun createSpaces(): XrFrameCallFacts
    fun destroySpaces(): XrFrameCallFacts
    fun waitFrame(): XrFrameWaitFacts
    fun beginFrame(): XrFrameCallFacts
    fun locateViews(displayTimeNs: Long): XrFrameViewsFacts
    fun endFrame(
        leftImageIndex: Int,
        rightImageIndex: Int,
        hasLayers: Boolean,
        quad: XrFrameQuadLayer? = null,
    ): XrFrameCallFacts
    fun pollEvents(): XrFrameEventsFacts
}

/** The honest degrade: no native library, no frame loop — never a crash. */
object LoaderMissingXrFrameBridge : XrFrameBridge {
    private const val REASON =
        "Native OpenXR loader library (quest_xr) is not linked on this build"

    override fun createSpaces(): XrFrameCallFacts = XrFrameCallFacts(false, REASON, null)

    override fun destroySpaces(): XrFrameCallFacts = XrFrameCallFacts(true, "", null)

    override fun waitFrame(): XrFrameWaitFacts = XrFrameWaitFacts(
        kind = XrFrameKind.LOADER_MISSING,
        shouldRender = false,
        predictedDisplayTimeNs = 0L,
        predictedDisplayPeriodNs = 0L,
        reason = REASON,
        xrResult = null,
    )

    override fun beginFrame(): XrFrameCallFacts = XrFrameCallFacts(false, REASON, null)

    override fun locateViews(displayTimeNs: Long): XrFrameViewsFacts = XrFrameViewsFacts(
        kind = XrFrameKind.LOADER_MISSING,
        headPosition = doubleArrayOf(0.0, 0.0, 0.0),
        headOrientation = doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        headPositionValid = false,
        headOrientationValid = false,
        views = emptyList(),
        reason = REASON,
        xrResult = null,
    )

    override fun endFrame(
        leftImageIndex: Int,
        rightImageIndex: Int,
        hasLayers: Boolean,
        quad: XrFrameQuadLayer?,
    ): XrFrameCallFacts = XrFrameCallFacts(false, REASON, null)

    override fun pollEvents(): XrFrameEventsFacts = XrFrameEventsFacts(
        kind = XrFrameKind.LOADER_MISSING,
        state = XrFrameSessionState.NONE,
        stateChanged = false,
        reason = REASON,
        xrResult = null,
    )
}

/**
 * Parses the JNI string array from `nativeWaitFrameRaw()` (see
 * app/src/main/cpp/xr_frame_jni.cpp for the field order). Never
 * throws: a malformed array — wrong length, unknown kind, garbage
 * numbers — degrades to loader-missing facts, never a crash and
 * never an invented frame.
 */
fun parseNativeFrameWait(raw: Array<String>): XrFrameWaitFacts {
    if (raw.size != 6) {
        return XrFrameWaitFacts(
            kind = XrFrameKind.LOADER_MISSING,
            shouldRender = false,
            predictedDisplayTimeNs = 0L,
            predictedDisplayPeriodNs = 0L,
            reason = "Malformed native frame wait result " +
                "(expected 6 fields, got ${raw.size})",
            xrResult = null,
        )
    }
    val kind = when (raw[0]) {
        "OK" -> XrFrameKind.OK
        "ABSENT" -> XrFrameKind.ABSENT
        "LOADER_MISSING" -> XrFrameKind.LOADER_MISSING
        "ERROR" -> XrFrameKind.ERROR
        else -> return XrFrameWaitFacts(
            kind = XrFrameKind.ERROR,
            shouldRender = false,
            predictedDisplayTimeNs = 0L,
            predictedDisplayPeriodNs = 0L,
            reason = "Unknown native frame wait kind '${raw[0]}'",
            xrResult = null,
        )
    }
    val displayTime = parseNativeLongOrNull(raw[2])
    val displayPeriod = parseNativeLongOrNull(raw[3])
    // A non-"1"/"0" should-render flag is wire no honest
    // native side sent (M6 step 582): it aliased false, a
    // real not-render. Refused on the same malformed path
    // as unparsable numbers.
    val shouldRender = parseNativeFlagOrNull(raw[1])
    // A negative display time or period on an OK wait is wire no
    // honest runtime sent (M6 step 556): XrTime is a monotonic
    // nanosecond clock and the period is a duration; zero is the
    // documented "none" value and stays legal. Refused on the
    // same malformed path as unparsable numbers, before the
    // negative time reaches locateViews / sampling / Filament
    // (StereoFrame even requires it >= 0). Non-OK facts unchanged.
    if (displayTime == null || displayPeriod == null ||
        shouldRender == null ||
        (kind == XrFrameKind.OK && (displayTime < 0 || displayPeriod < 0))
    ) {
        return XrFrameWaitFacts(
            kind = XrFrameKind.LOADER_MISSING,
            shouldRender = false,
            predictedDisplayTimeNs = 0L,
            predictedDisplayPeriodNs = 0L,
            reason = "Malformed native frame wait result " +
                "(unparsable display time or period)",
            xrResult = null,
        )
    }
    val reason = raw[4].ifEmpty {
        if (kind == XrFrameKind.OK) "" else "Native frame wait reported $kind with no reason"
    }
    return XrFrameWaitFacts(
        kind = kind,
        shouldRender = shouldRender,
        predictedDisplayTimeNs = displayTime,
        predictedDisplayPeriodNs = displayPeriod,
        reason = reason,
        xrResult = parseNativeIntOrNull(raw[5]),
    )
}

/**
 * Parses the JNI string array from `nativeCreateSpacesRaw()` /
 * `nativeDestroySpacesRaw()` / `nativeBeginFrameRaw()` /
 * `nativeEndFrameRaw()` (see app/src/main/cpp/xr_frame_jni.cpp).
 * Never throws: a malformed array degrades to a failed call with
 * a reason, never a crash.
 */
fun parseNativeFrameCall(raw: Array<String>): XrFrameCallFacts {
    if (raw.size != 3) {
        return XrFrameCallFacts(
            ok = false,
            reason = "Malformed native frame call result " +
                "(expected 3 fields, got ${raw.size})",
            xrResult = null,
        )
    }
    return when (raw[0]) {
        "OK" -> XrFrameCallFacts(
            ok = true,
            reason = "",
            xrResult = parseNativeIntOrNull(raw[2]),
        )
        "ERROR", "LOADER_MISSING" -> XrFrameCallFacts(
            ok = false,
            reason = raw[1].ifEmpty { "Native frame call failed with no reason" },
            xrResult = parseNativeIntOrNull(raw[2]),
        )
        else -> XrFrameCallFacts(
            ok = false,
            reason = "Unknown native frame call kind '${raw[0]}'",
            xrResult = null,
        )
    }
}

/**
 * Parses the JNI string array from `nativeLocateViewsRaw()` (see
 * app/src/main/cpp/xr_frame_jni.cpp for the field order). Never
 * throws: a malformed array — wrong length, unknown kind, a view
 * count that is not 2, garbage numbers — degrades to error facts
 * with no views, never a crash and never an invented pose.
 * Non-finite numbers are garbage here (M6 step 552): the native
 * fields are OpenXR floats widened to Double, so a "NaN" /
 * "Infinity" spelling, an overflowing exponent ("1e999"), or a
 * finite value past Float range is a wire value no honest native
 * side sent, and the whole frame is refused rather than parsed
 * into OK facts carrying a pose/FOV nobody stood behind.
 */
fun parseNativeFrameViews(raw: Array<String>): XrFrameViewsFacts {
    fun malformed(reason: String) = XrFrameViewsFacts(
        kind = XrFrameKind.ERROR,
        headPosition = doubleArrayOf(0.0, 0.0, 0.0),
        headOrientation = doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        headPositionValid = false,
        headOrientationValid = false,
        views = emptyList(),
        reason = reason,
        xrResult = null,
    )
    if (raw.size < 4) {
        return malformed(
            "Malformed native frame views result " +
                "(expected at least 4 fields, got ${raw.size})",
        )
    }
    val kind = when (raw[0]) {
        "OK" -> XrFrameKind.OK
        "ABSENT" -> XrFrameKind.ABSENT
        "LOADER_MISSING" -> XrFrameKind.LOADER_MISSING
        "ERROR" -> XrFrameKind.ERROR
        else -> return malformed("Unknown native frame views kind '${raw[0]}'")
    }
    if (kind != XrFrameKind.OK) {
        return XrFrameViewsFacts(
            kind = kind,
            headPosition = doubleArrayOf(0.0, 0.0, 0.0),
            headOrientation = doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            headPositionValid = false,
            headOrientationValid = false,
            views = emptyList(),
            reason = raw[1].ifEmpty { "Native frame views reported $kind with no reason" },
            xrResult = parseNativeIntOrNull(raw[2]),
        )
    }
    val viewCount = parseNativeIntOrNull(raw[3])
    if (viewCount != 2 || raw.size != 12 + 12 * 2) {
        return malformed(
            "Malformed native frame views result " +
                "(view count ${raw[3]} does not match ${raw.size} fields — expected 2 views)",
        )
    }
    // toDoubleOrNull alone accepts the "NaN" / "Infinity"
    // spellings and overflowing exponents ("1e999" parses to
    // Infinity), and a huge finite value (1e39) would narrow
    // to Infinity in the Float consumers downstream. The
    // native fields start as OpenXR floats, so anything
    // non-finite or past Float range refuses the frame
    // (M6 step 552); ordinary values pass through untouched.
    fun num(index: Int): Double? =
        parseNativeDoubleOrNull(raw[index])?.takeIf {
            it.isFinite() &&
                it >= -Float.MAX_VALUE.toDouble() &&
                it <= Float.MAX_VALUE.toDouble()
        }
    val headPosition = doubleArrayOf(
        num(4) ?: return malformed("Malformed native frame views result (head position)"),
        num(5) ?: return malformed("Malformed native frame views result (head position)"),
        num(6) ?: return malformed("Malformed native frame views result (head position)"),
    )
    val headOrientation = doubleArrayOf(
        num(7) ?: return malformed("Malformed native frame views result (head orientation)"),
        num(8) ?: return malformed("Malformed native frame views result (head orientation)"),
        num(9) ?: return malformed("Malformed native frame views result (head orientation)"),
        num(10) ?: return malformed("Malformed native frame views result (head orientation)"),
    )
    // The JNI builds the flag fields from two booleans
    // (bit0 position valid, bit1 orientation valid), so an
    // honest value is 0..3. Outside that range is wire no
    // native side sent — and a negative like -1 has every
    // bit set, which would invent a valid pose nobody
    // stood behind (M6 step 557).
    val headFlags = parseNativeIntOrNull(raw[11])?.takeIf { it in 0..3 }
        ?: return malformed("Malformed native frame views result (head flags)")
    val views = ArrayList<XrFrameView>(2)
    for (i in 0 until 2) {
        val base = 12 + 12 * i
        val position = doubleArrayOf(
            num(base) ?: return malformed("Malformed native frame views result (view $i position)"),
            num(base + 1) ?: return malformed("Malformed native frame views result (view $i position)"),
            num(base + 2) ?: return malformed("Malformed native frame views result (view $i position)"),
        )
        val orientation = doubleArrayOf(
            num(base + 3) ?: return malformed("Malformed native frame views result (view $i orientation)"),
            num(base + 4) ?: return malformed("Malformed native frame views result (view $i orientation)"),
            num(base + 5) ?: return malformed("Malformed native frame views result (view $i orientation)"),
            num(base + 6) ?: return malformed("Malformed native frame views result (view $i orientation)"),
        )
        val fov = XrCameraRig.XrFov(
            angleLeft = num(base + 7) ?: return malformed("Malformed native frame views result (view $i fov)"),
            angleRight = num(base + 8) ?: return malformed("Malformed native frame views result (view $i fov)"),
            angleUp = num(base + 9) ?: return malformed("Malformed native frame views result (view $i fov)"),
            angleDown = num(base + 10) ?: return malformed("Malformed native frame views result (view $i fov)"),
        )
        val flags = parseNativeIntOrNull(raw[base + 11])?.takeIf { it in 0..3 }
            ?: return malformed("Malformed native frame views result (view $i flags)")
        views += XrFrameView(
            position = position,
            orientation = orientation,
            fov = fov,
            positionValid = (flags and 1) != 0,
            orientationValid = (flags and 2) != 0,
        )
    }
    return XrFrameViewsFacts(
        kind = kind,
        headPosition = headPosition,
        headOrientation = headOrientation,
        headPositionValid = (headFlags and 1) != 0,
        headOrientationValid = (headFlags and 2) != 0,
        views = views,
        reason = raw[1],
        xrResult = parseNativeIntOrNull(raw[2]),
    )
}

/**
 * Parses the JNI string array from `nativePollEventsRaw()` (see
 * app/src/main/cpp/xr_frame_jni.cpp for the field order). Never
 * throws: a malformed array — wrong length, unknown kind or
 * state — degrades to an error with no state change, never a
 * crash and never an invented session state.
 */
fun parseNativeFrameEvents(raw: Array<String>): XrFrameEventsFacts {
    if (raw.size != 4) {
        return XrFrameEventsFacts(
            kind = XrFrameKind.ERROR,
            state = XrFrameSessionState.NONE,
            stateChanged = false,
            reason = "Malformed native frame events result " +
                "(expected 4 fields, got ${raw.size})",
            xrResult = null,
        )
    }
    val kind = when (raw[0]) {
        "OK" -> XrFrameKind.OK
        "ABSENT" -> XrFrameKind.ABSENT
        "LOADER_MISSING" -> XrFrameKind.LOADER_MISSING
        "ERROR" -> XrFrameKind.ERROR
        else -> return XrFrameEventsFacts(
            kind = XrFrameKind.ERROR,
            state = XrFrameSessionState.NONE,
            stateChanged = false,
            reason = "Unknown native frame events kind '${raw[0]}'",
            xrResult = null,
        )
    }
    if (kind != XrFrameKind.OK) {
        return XrFrameEventsFacts(
            kind = kind,
            state = XrFrameSessionState.NONE,
            stateChanged = false,
            reason = raw[2].ifEmpty { "Native frame events reported $kind with no reason" },
            xrResult = parseNativeIntOrNull(raw[3]),
        )
    }
    val state = when (raw[1]) {
        "NONE" -> XrFrameSessionState.NONE
        "IDLE" -> XrFrameSessionState.IDLE
        "READY" -> XrFrameSessionState.READY
        "SYNCHRONIZED" -> XrFrameSessionState.SYNCHRONIZED
        "VISIBLE" -> XrFrameSessionState.VISIBLE
        "FOCUSED" -> XrFrameSessionState.FOCUSED
        "STOPPING" -> XrFrameSessionState.STOPPING
        "EXITING" -> XrFrameSessionState.EXITING
        "LOSS_PENDING" -> XrFrameSessionState.LOSS_PENDING
        else -> return XrFrameEventsFacts(
            kind = XrFrameKind.ERROR,
            state = XrFrameSessionState.NONE,
            stateChanged = false,
            reason = "Unknown native frame session state '${raw[1]}'",
            xrResult = null,
        )
    }
    return XrFrameEventsFacts(
        kind = kind,
        state = state,
        stateChanged = state != XrFrameSessionState.NONE,
        reason = raw[2],
        xrResult = parseNativeIntOrNull(raw[3]),
    )
}

/**
 * The native frame loop behind a bridge, with the last facts kept
 * for the activity to report. One call per operation — the native
 * side owns the single-loop state, so this class adds no cache
 * beyond the guards below: a retry after a failure re-runs the
 * native call.
 *
 * Caller-bug guards (same discipline as the copy step): a wait /
 * begin / locate / end without created spaces, an end without a
 * begun frame, or a second create while created are rejected in
 * Kotlin without a native call — the fake bridge in the harness
 * counts calls, so a guard failure shows up as zero calls.
 */
class NativeXrFrame(private val bridge: XrFrameBridge) {

    /** Facts from the latest create / destroy spaces call, null before the first. */
    var lastSpaces: XrFrameCallFacts? = null
        private set

    /** Facts from the latest wait call, null before the first wait. */
    var lastWait: XrFrameWaitFacts? = null
        private set

    /** Facts from the latest begin / end call, null before the first. */
    var lastCall: XrFrameCallFacts? = null
        private set

    /** Facts from the latest locate call, null before the first locate. */
    var lastLocate: XrFrameViewsFacts? = null
        private set

    /** Facts from the latest poll-events call, null before the first poll. */
    var lastEvents: XrFrameEventsFacts? = null
        private set

    /** Whether the native side reports created frame spaces. */
    var spacesCreated: Boolean = false
        private set

    /** Whether a frame is currently begun (wait + begin ran, end has not). */
    var frameBegun: Boolean = false
        private set

    fun createSpaces(): XrFrameCallFacts {
        if (spacesCreated) {
            val facts = XrFrameCallFacts(
                ok = false,
                reason = "Frame spaces are already created",
                xrResult = null,
            )
            lastSpaces = facts
            return facts
        }
        val facts = bridge.createSpaces()
        lastSpaces = facts
        if (facts.ok) spacesCreated = true
        return facts
    }

    fun destroySpaces(): XrFrameCallFacts {
        val facts = bridge.destroySpaces()
        lastSpaces = facts
        if (facts.ok) {
            spacesCreated = false
            frameBegun = false
        }
        return facts
    }

    fun waitFrame(): XrFrameWaitFacts {
        if (!spacesCreated) {
            val facts = XrFrameWaitFacts(
                kind = XrFrameKind.ERROR,
                shouldRender = false,
                predictedDisplayTimeNs = 0L,
                predictedDisplayPeriodNs = 0L,
                reason = "No frame spaces created — create them first",
                xrResult = null,
            )
            lastWait = facts
            return facts
        }
        val facts = bridge.waitFrame()
        lastWait = facts
        return facts
    }

    fun beginFrame(): XrFrameCallFacts {
        if (!spacesCreated) {
            val facts = XrFrameCallFacts(
                ok = false,
                reason = "No frame spaces created — create them first",
                xrResult = null,
            )
            lastCall = facts
            return facts
        }
        if (frameBegun) {
            val facts = XrFrameCallFacts(
                ok = false,
                reason = "Frame is already begun — end it first",
                xrResult = null,
            )
            lastCall = facts
            return facts
        }
        val facts = bridge.beginFrame()
        lastCall = facts
        if (facts.ok) frameBegun = true
        return facts
    }

    fun locateViews(displayTimeNs: Long): XrFrameViewsFacts {
        if (!spacesCreated || !frameBegun) {
            val facts = XrFrameViewsFacts(
                kind = XrFrameKind.ERROR,
                headPosition = doubleArrayOf(0.0, 0.0, 0.0),
                headOrientation = doubleArrayOf(0.0, 0.0, 0.0, 1.0),
                headPositionValid = false,
                headOrientationValid = false,
                views = emptyList(),
                reason = if (!spacesCreated) {
                    "No frame spaces created — create them first"
                } else {
                    "No frame begun — begin the frame first"
                },
                xrResult = null,
            )
            lastLocate = facts
            return facts
        }
        val facts = bridge.locateViews(displayTimeNs)
        lastLocate = facts
        return facts
    }

    fun endFrame(
        leftImageIndex: Int,
        rightImageIndex: Int,
        hasLayers: Boolean,
        quad: XrFrameQuadLayer? = null,
    ): XrFrameCallFacts {
        if (!frameBegun) {
            val facts = XrFrameCallFacts(
                ok = false,
                reason = "No frame begun — begin the frame first",
                xrResult = null,
            )
            lastCall = facts
            return facts
        }
        val facts = bridge.endFrame(leftImageIndex, rightImageIndex, hasLayers, quad)
        lastCall = facts
        if (facts.ok) frameBegun = false
        return facts
    }

    fun pollEvents(): XrFrameEventsFacts {
        val facts = bridge.pollEvents()
        lastEvents = facts
        return facts
    }
}
