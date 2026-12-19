package app.linkpoint.quest.xr

/**
 * The native Filament Vulkan platform for linkpoint-quest (M2
 * zero-copy step, part 1).
 *
 * Pure Kotlin: the native side is behind [XrFilamentPlatformBridge],
 * so the mapping and the JNI wire format are verifiable on the JVM
 * without a Quest, a loader, or the NDK. The real bridge is
 * [JniXrFilamentPlatformBridge] (one JNI call per operation); the
 * harness uses a fake bridge.
 *
 * Part 1 only: this creates the platform object from the attached
 * XR session's Vulkan handles (the same instance / device / queue
 * the swapchain images belong to — two devices never share a
 * VkImage) and maps Filament's swapchain calls onto the XR
 * swapchains. It does NOT create a Filament Engine — that is the
 * follow-up step, which rewires the renderer onto the platform and
 * retires the copy path. Until then the live render path is still
 * the copy (docs/M2-COPY.md); the activity creates this platform
 * best-effort after the swapchains and reports it on its status
 * line, so a platform failure never breaks VR.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The native platform create's answer kind — mirrors the C++ FilamentPlatformKind. */
enum class XrFilamentPlatformKind {
    READY,
    ABSENT,
    LOADER_MISSING,
    ERROR,
}

/**
 * One native platform create call: whether the platform exists,
 * plus the failure facts when not.
 *
 * [xrResult] is the native `XrResult` code when an OpenXR call
 * produced one, null when none did — null means "no code
 * reported", never an invented one (the probe's rule). The
 * platform create makes no OpenXR call, so this is null today.
 */
data class XrFilamentPlatformFacts(
    val kind: XrFilamentPlatformKind,
    val reason: String,
    val xrResult: Int?,
) {
    // The native reason word never rides a
    // toString (M6 step 519).
    override fun toString(): String =
        "XrFilamentPlatformFacts(kind=$kind, " +
            "reason=<redacted>, xrResult=$xrResult)"
}

/** One native platform destroy call: success or the honest failure. */
data class XrFilamentPlatformCallFacts(
    val ok: Boolean,
    val reason: String,
) {
    // The native reason word never rides a
    // toString (M6 step 519).
    override fun toString(): String =
        "XrFilamentPlatformCallFacts(ok=$ok, " +
            "reason=<redacted>)"
}

/** The platform surface the JNI bridge implements. */
interface XrFilamentPlatformBridge {
    fun create(): XrFilamentPlatformFacts
    fun destroy(): XrFilamentPlatformCallFacts
}

/** The honest degrade: no native library, no platform — never a crash. */
object LoaderMissingXrFilamentPlatformBridge : XrFilamentPlatformBridge {
    override fun create(): XrFilamentPlatformFacts = XrFilamentPlatformFacts(
        kind = XrFilamentPlatformKind.LOADER_MISSING,
        reason = "Native OpenXR loader library (quest_xr) is not linked on this build",
        xrResult = null,
    )

    override fun destroy(): XrFilamentPlatformCallFacts = XrFilamentPlatformCallFacts(
        ok = true,
        reason = "",
    )
}

/**
 * Parses the JNI string array from `nativeCreateRaw()` (see
 * app/src/main/cpp/xr_filament_jni.cpp for the field order). Never
 * throws: a malformed array — too short, unknown kind, a bad code —
 * degrades to loader-missing facts, never a crash and never an
 * invented platform.
 */
fun parseNativeFilamentPlatform(raw: Array<String>): XrFilamentPlatformFacts {
    if (raw.size != 3) {
        return XrFilamentPlatformFacts(
            kind = XrFilamentPlatformKind.LOADER_MISSING,
            reason = "Malformed native Filament platform result " +
                "(expected 3 fields, got ${raw.size})",
            xrResult = null,
        )
    }
    val kind = when (raw[0]) {
        "READY" -> XrFilamentPlatformKind.READY
        "ABSENT" -> XrFilamentPlatformKind.ABSENT
        "LOADER_MISSING" -> XrFilamentPlatformKind.LOADER_MISSING
        "ERROR" -> XrFilamentPlatformKind.ERROR
        else -> return XrFilamentPlatformFacts(
            kind = XrFilamentPlatformKind.ERROR,
            reason = "Unknown native Filament platform kind '${raw[0]}'",
            xrResult = null,
        )
    }
    val reason = raw[1].ifEmpty {
        if (kind == XrFilamentPlatformKind.READY) "" else "Native Filament platform reported $kind with no reason"
    }
    return XrFilamentPlatformFacts(
        kind = kind,
        reason = reason,
        xrResult = raw[2].ifEmpty { null }?.toIntOrNull(),
    )
}

/**
 * Parses the JNI string array from `nativeDestroyRaw()` (see
 * app/src/main/cpp/xr_filament_jni.cpp). Never throws: a malformed
 * array degrades to a failed call with a reason, never a crash.
 */
fun parseNativeFilamentPlatformCall(raw: Array<String>): XrFilamentPlatformCallFacts {
    if (raw.size != 3) {
        return XrFilamentPlatformCallFacts(
            ok = false,
            reason = "Malformed native Filament platform call result " +
                "(expected 3 fields, got ${raw.size})",
        )
    }
    return when (raw[0]) {
        "OK" -> XrFilamentPlatformCallFacts(ok = true, reason = "")
        "ERROR" -> XrFilamentPlatformCallFacts(
            ok = false,
            reason = raw[1].ifEmpty { "Native Filament platform call failed with no reason" },
        )
        else -> XrFilamentPlatformCallFacts(
            ok = false,
            reason = "Unknown native Filament platform call kind '${raw[0]}'",
        )
    }
}

/**
 * The native Filament platform behind a bridge, with the last facts
 * kept for the activity to report. One call per operation — the
 * native side owns the single-platform state, so this class adds no
 * cache: a retry after a failure re-runs the native call.
 */
class NativeXrFilamentPlatform(private val bridge: XrFilamentPlatformBridge) {

    /** Facts from the latest create call, null before the first create. */
    var lastCreate: XrFilamentPlatformFacts? = null
        private set

    /** Facts from the latest destroy call, null before the first. */
    var lastCall: XrFilamentPlatformCallFacts? = null
        private set

    /** Whether the native side reports a created platform. */
    var ready: Boolean = false
        private set

    fun create(): XrFilamentPlatformFacts {
        val facts = bridge.create()
        lastCreate = facts
        ready = facts.kind == XrFilamentPlatformKind.READY
        return facts
    }

    fun destroy(): XrFilamentPlatformCallFacts {
        val facts = bridge.destroy()
        lastCall = facts
        if (facts.ok) {
            ready = false
        }
        return facts
    }
}
