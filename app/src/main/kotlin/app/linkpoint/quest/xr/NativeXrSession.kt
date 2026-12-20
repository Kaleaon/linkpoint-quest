package app.linkpoint.quest.xr

/**
 * The native OpenXR session attach for linkpoint-quest (M2 attach step).
 *
 * Pure Kotlin: the native side is behind [XrSessionBridge], so the
 * mapping and the JNI wire format are verifiable on the JVM without
 * a Quest, a loader, or the NDK. The real bridge is
 * [JniXrSessionBridge] (one JNI call per operation); the harness
 * uses a fake bridge.
 *
 * The attach is the native session: instance (with
 * `XR_KHR_vulkan_enable2` + the capture extensions the runtime
 * offers — eye gaze, hand tracking, body tracking, face tracking
 * (M5, see docs/M5-FACE-TRACKING.md)) + Vulkan instance/device through the
 * loader's enable2 helpers + `xrCreateSession` with a Vulkan
 * graphics binding. Begin binds `PRIMARY_STEREO`; the swapchain
 * and the frame loop are the next M2 steps. One session at a time,
 * native-side: a second attach without a detach is an error, never
 * a second instance.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The native attach's answer kind — mirrors the C++ AttachKind. */
enum class XrSessionAttachKind {
    ATTACHED,
    ABSENT,
    LOADER_MISSING,
    ERROR,
}

/**
 * One native session-attach call: runtime identity + the failure
 * facts when it did not attach.
 *
 * [xrResult] is the native `XrResult` code when an OpenXR call
 * produced one, null when none did; [vkResult] is the native
 * `VkResult` when a Vulkan call produced one, null otherwise —
 * null means "no code reported", never an invented one (the probe's
 * rule, extended to Vulkan). [viewConfig] is the view
 * configuration begin binds (`PRIMARY_STEREO`), empty when not
 * attached.
 *
 * The M3 capture facts (docs/M3-CAPTURE.md): whether each capture
 * extension was enabled on the instance (`*Enabled`) and whether
 * the runtime reported it supported (`*Supported`) — null when
 * the attach never reported capture facts (a failed attach, or a
 * build without the native step). Null is "unknown", never false:
 * an unreported extension is not a missing one.
 */
data class XrSessionAttachFacts(
    val kind: XrSessionAttachKind,
    val runtimeName: String?,
    val systemName: String?,
    val reason: String,
    val xrResult: Int?,
    val vkResult: Int?,
    val viewConfig: String,
    val eyeGazeEnabled: Boolean? = null,
    val handTrackingEnabled: Boolean? = null,
    val bodyTrackingEnabled: Boolean? = null,
    val eyeGazeSupported: Boolean? = null,
    val handTrackingSupported: Boolean? = null,
    val bodyTrackingSupported: Boolean? = null,
    val faceTrackingEnabled: Boolean? = null,
    val faceTrackingSupported: Boolean? = null,
) {
    // The runtime / system names, native reason
    // and view-config words never ride a
    // toString (M6 step 519).
    override fun toString(): String =
        "XrSessionAttachFacts(kind=$kind, " +
            "runtimeName=<redacted:${runtimeName != null}>, " +
            "systemName=<redacted:${systemName != null}>, " +
            "reason=<redacted>, xrResult=$xrResult, " +
            "vkResult=$vkResult, viewConfig=<redacted>, " +
            "eyeGazeEnabled=$eyeGazeEnabled, " +
            "handTrackingEnabled=$handTrackingEnabled, " +
            "bodyTrackingEnabled=$bodyTrackingEnabled, " +
            "eyeGazeSupported=$eyeGazeSupported, " +
            "handTrackingSupported=$handTrackingSupported, " +
            "bodyTrackingSupported=$bodyTrackingSupported, " +
            "faceTrackingEnabled=$faceTrackingEnabled, " +
            "faceTrackingSupported=$faceTrackingSupported)"
}

/** One native begin / end / detach call: success or the honest failure. */
data class XrSessionCallFacts(
    val ok: Boolean,
    val reason: String,
    val xrResult: Int?,
    val vkResult: Int?,
) {
    // The native reason word never rides a
    // toString (M6 step 519).
    override fun toString(): String =
        "XrSessionCallFacts(ok=$ok, " +
            "reason=<redacted>, xrResult=$xrResult, " +
            "vkResult=$vkResult)"
}

/** The session-attach surface the JNI bridge implements. */
interface XrSessionBridge {
    fun attach(): XrSessionAttachFacts
    fun begin(): XrSessionCallFacts
    fun end(): XrSessionCallFacts
    fun detach(): XrSessionCallFacts
}

/** The honest degrade: no native library, no session — never a crash. */
object LoaderMissingXrSessionBridge : XrSessionBridge {
    override fun attach(): XrSessionAttachFacts = XrSessionAttachFacts(
        kind = XrSessionAttachKind.LOADER_MISSING,
        runtimeName = null,
        systemName = null,
        reason = "Native OpenXR loader library (quest_xr) is not linked on this build",
        xrResult = null,
        vkResult = null,
        viewConfig = "",
    )

    override fun begin(): XrSessionCallFacts = XrSessionCallFacts(
        ok = false,
        reason = "No OpenXR session attached — the loader stub never attaches",
        xrResult = null,
        vkResult = null,
    )

    override fun end(): XrSessionCallFacts = begin()

    override fun detach(): XrSessionCallFacts = XrSessionCallFacts(
        ok = true,
        reason = "",
        xrResult = null,
        vkResult = null,
    )
}

/**
 * Parses the JNI string array from `nativeAttachRaw()` (see
 * app/src/main/cpp/xr_session_jni.cpp for the field order). Never
 * throws: a malformed array — wrong length, unknown kind, garbage
 * result code — degrades to loader-missing facts, never a crash
 * and never an invented capability. The capture flags are "1" /
 * "0" / "" (unknown) exactly (M6 step 583): anything else is
 * malformed, never aliased to the documented unknown.
 */
fun parseNativeAttach(raw: Array<String>): XrSessionAttachFacts {
    if (raw.size != 15) {
        return XrSessionAttachFacts(
            kind = XrSessionAttachKind.LOADER_MISSING,
            runtimeName = null,
            systemName = null,
            reason = "Malformed native attach result " +
                "(expected 15 fields, got ${raw.size})",
            xrResult = null,
            vkResult = null,
            viewConfig = "",
        )
    }
    val kind = when (raw[0]) {
        "ATTACHED" -> XrSessionAttachKind.ATTACHED
        "ABSENT" -> XrSessionAttachKind.ABSENT
        "LOADER_MISSING" -> XrSessionAttachKind.LOADER_MISSING
        "ERROR" -> XrSessionAttachKind.ERROR
        else -> return XrSessionAttachFacts(
            kind = XrSessionAttachKind.ERROR,
            runtimeName = null,
            systemName = null,
            reason = "Unknown native attach kind '${raw[0]}'",
            xrResult = null,
            vkResult = null,
            viewConfig = "",
        )
    }
    // A capture flag outside "1" / "0" / "" is wire no honest
    // native side sent (M6 step 583): it aliased the documented
    // unknown. Refused on the malformed path, like a wrong
    // field count.
    val captureFlags = (7..14).map {
        parseNativeTriStateFlagOrNull(raw[it])
    }
    if (captureFlags.any { it == null }) {
        return XrSessionAttachFacts(
            kind = XrSessionAttachKind.LOADER_MISSING,
            runtimeName = null,
            systemName = null,
            reason = "Malformed native attach result " +
                "(capture flag)",
            xrResult = null,
            vkResult = null,
            viewConfig = "",
        )
    }
    val reason = raw[3].ifEmpty {
        if (kind == XrSessionAttachKind.ATTACHED) "" else "Native attach reported $kind with no reason"
    }
    return XrSessionAttachFacts(
        kind = kind,
        runtimeName = raw[1].ifEmpty { null },
        systemName = raw[2].ifEmpty { null },
        reason = reason,
        xrResult = parseNativeIntOrNull(raw[4]),
        vkResult = parseNativeIntOrNull(raw[5]),
        viewConfig = raw[6],
        eyeGazeEnabled = captureFlags[0]?.value,
        handTrackingEnabled = captureFlags[1]?.value,
        bodyTrackingEnabled = captureFlags[2]?.value,
        eyeGazeSupported = captureFlags[3]?.value,
        handTrackingSupported = captureFlags[4]?.value,
        bodyTrackingSupported = captureFlags[5]?.value,
        faceTrackingEnabled = captureFlags[6]?.value,
        faceTrackingSupported = captureFlags[7]?.value,
    )
}

/**
 * Parses the JNI string array from `nativeBeginRaw()` /
 * `nativeEndRaw()` / `nativeDetachRaw()` (see
 * app/src/main/cpp/xr_session_jni.cpp). Never throws: a malformed
 * array degrades to a failed call with a reason, never a crash.
 */
fun parseNativeSessionCall(raw: Array<String>): XrSessionCallFacts {
    if (raw.size != 4) {
        return XrSessionCallFacts(
            ok = false,
            reason = "Malformed native session call result " +
                "(expected 4 fields, got ${raw.size})",
            xrResult = null,
            vkResult = null,
        )
    }
    return when (raw[0]) {
        "OK" -> XrSessionCallFacts(
            ok = true,
            reason = "",
            xrResult = parseNativeIntOrNull(raw[2]),
            vkResult = parseNativeIntOrNull(raw[3]),
        )
        "ERROR" -> XrSessionCallFacts(
            ok = false,
            reason = raw[1].ifEmpty { "Native session call failed with no reason" },
            xrResult = parseNativeIntOrNull(raw[2]),
            vkResult = parseNativeIntOrNull(raw[3]),
        )
        else -> XrSessionCallFacts(
            ok = false,
            reason = "Unknown native session call kind '${raw[0]}'",
            xrResult = null,
            vkResult = null,
        )
    }
}

/**
 * The native session attach behind a bridge, with the last facts
 * kept for the activity to report. One call per operation — the
 * native side owns the single-session state, so this class adds no
 * cache: a retry after a failure re-runs the native call.
 */
class NativeXrSession(private val bridge: XrSessionBridge) {

    /** Facts from the latest attach call, null before the first attach. */
    var lastAttach: XrSessionAttachFacts? = null
        private set

    /** Facts from the latest begin / end / detach call, null before the first. */
    var lastCall: XrSessionCallFacts? = null
        private set

    /** Whether the native side reports an attached session. */
    var attached: Boolean = false
        private set

    /** Whether the attached session is begun (PRIMARY_STEREO bound). */
    var begun: Boolean = false
        private set

    fun attach(): XrSessionAttachFacts {
        val facts = bridge.attach()
        lastAttach = facts
        attached = facts.kind == XrSessionAttachKind.ATTACHED
        if (!attached) begun = false
        return facts
    }

    fun begin(): XrSessionCallFacts {
        val facts = bridge.begin()
        lastCall = facts
        if (facts.ok) begun = true
        return facts
    }

    fun end(): XrSessionCallFacts {
        val facts = bridge.end()
        lastCall = facts
        if (facts.ok) begun = false
        return facts
    }

    fun detach(): XrSessionCallFacts {
        val facts = bridge.detach()
        lastCall = facts
        if (facts.ok) {
            attached = false
            begun = false
        }
        return facts
    }
}
