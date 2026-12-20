package app.linkpoint.quest.xr

/**
 * The native Filament Engine for linkpoint-quest (M2 zero-copy
 * step, part 2).
 *
 * Pure Kotlin: the native side is behind [XrFilamentEngineBridge],
 * so the mapping and the JNI wire format are verifiable on the JVM
 * without a Quest, a loader, or the NDK. The real bridge is
 * [JniXrFilamentEngineBridge] (one JNI call per operation); the
 * harness uses a fake bridge.
 *
 * Part 2: the Engine is built on the created platform
 * ([NativeXrFilamentPlatform]) — same Vulkan device as the XR
 * session — so the renderer draws straight into the runtime's
 * swapchain images instead of the host-staging copy. The Engine
 * pointer the native side returns is wrapped into a Java
 * [com.google.android.filament.Engine] by
 * [app.linkpoint.quest.render.FilamentEngineFactory] (reflection
 * over the Java API's private constructor — 1.81.0 offers no
 * public custom-platform path; see docs/M2-ZEROCOPY-PART2.md).
 * The Java Engine object owns the native Engine's lifetime once
 * wrapped: the renderer destroys through it, and the native
 * destroy below is only for the build failure path (an Engine
 * created but never wrapped).
 *
 * Single-copy rule (docs/M2-ZEROCOPY-PART2.md): the Engine is
 * created by the code in libfilament-jni.so, never by a second
 * statically linked Filament copy — the Java renderer and world
 * scene create entities through the JNI copy's EntityManager
 * singleton, and an Engine from another copy would look those
 * entities up in a different singleton.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The native Engine create's answer kind — mirrors the C++ FilamentEngineKind. */
enum class XrFilamentEngineKind {
    READY,
    ABSENT,
    LOADER_MISSING,
    ERROR,
}

/**
 * One native Engine create call: whether the Engine exists, plus
 * the failure facts when not, plus the native pointer when it
 * does ([enginePtr], 0 when not created — a raw
 * `filament::Engine*`, never dereferenced from Kotlin; it is
 * only handed to [FilamentEngineFactory] and back to the native
 * destroy on the failure path).
 *
 * [xrResult] is the native `XrResult` code when an OpenXR call
 * produced one, null when none did — the Engine create makes no
 * OpenXR call, so this is null today.
 */
data class XrFilamentEngineFacts(
    val kind: XrFilamentEngineKind,
    val reason: String,
    val xrResult: Int?,
    val enginePtr: Long,
) {
    // The native reason word and raw engine
    // pointer never ride a toString
    // (M6 step 519).
    override fun toString(): String =
        "XrFilamentEngineFacts(kind=$kind, " +
            "reason=<redacted>, xrResult=$xrResult, " +
            "enginePtr=<redacted>)"
}

/** One native Engine destroy call: success or the honest failure. */
data class XrFilamentEngineCallFacts(
    val ok: Boolean,
    val reason: String,
) {
    // The native reason word never rides a
    // toString (M6 step 519).
    override fun toString(): String =
        "XrFilamentEngineCallFacts(ok=$ok, " +
            "reason=<redacted>)"
}

/**
 * One native Engine SwapChain create call: whether the SwapChain
 * exists, plus the failure facts when not, plus the native
 * pointer when it does ([swapchainPtr], 0 when not created — a
 * raw `filament::SwapChain*`, only handed to
 * [com.google.android.filament.SwapChain.wrap]).
 */
data class XrFilamentEngineSwapchainFacts(
    val kind: XrFilamentEngineKind,
    val reason: String,
    val swapchainPtr: Long,
) {
    // The native reason word and raw swapchain
    // pointer never ride a toString
    // (M6 step 519).
    override fun toString(): String =
        "XrFilamentEngineSwapchainFacts(kind=$kind, " +
            "reason=<redacted>, swapchainPtr=<redacted>)"
}

/** The Engine surface the JNI bridge implements. */
interface XrFilamentEngineBridge {
    fun createEngine(): XrFilamentEngineFacts
    fun destroyEngine(enginePtr: Long): XrFilamentEngineCallFacts
    fun createSwapchain(enginePtr: Long, xrSwapchainHandle: Long): XrFilamentEngineSwapchainFacts
    fun acquiredIndex(viewIndex: Int): Int
}

/** The honest degrade: no native library, no Engine — never a crash. */
object LoaderMissingXrFilamentEngineBridge : XrFilamentEngineBridge {
    override fun createEngine(): XrFilamentEngineFacts = XrFilamentEngineFacts(
        kind = XrFilamentEngineKind.LOADER_MISSING,
        reason = "Native OpenXR loader library (quest_xr) is not linked on this build",
        xrResult = null,
        enginePtr = 0L,
    )

    override fun destroyEngine(enginePtr: Long): XrFilamentEngineCallFacts =
        XrFilamentEngineCallFacts(ok = true, reason = "")

    override fun createSwapchain(
        enginePtr: Long,
        xrSwapchainHandle: Long,
    ): XrFilamentEngineSwapchainFacts = XrFilamentEngineSwapchainFacts(
        kind = XrFilamentEngineKind.LOADER_MISSING,
        reason = "Native OpenXR loader library (quest_xr) is not linked on this build",
        swapchainPtr = 0L,
    )

    override fun acquiredIndex(viewIndex: Int): Int = -1
}

/**
 * Parses the JNI string array from `nativeCreateEngineRaw()` (see
 * app/src/main/cpp/xr_filament_jni.cpp for the field order). Never
 * throws: a malformed array — too short, unknown kind, a bad code
 * or pointer — degrades to loader-missing facts, never a crash
 * and never an invented Engine.
 */
fun parseNativeFilamentEngine(raw: Array<String>): XrFilamentEngineFacts {
    if (raw.size != 4) {
        return XrFilamentEngineFacts(
            kind = XrFilamentEngineKind.LOADER_MISSING,
            reason = "Malformed native Filament Engine result " +
                "(expected 4 fields, got ${raw.size})",
            xrResult = null,
            enginePtr = 0L,
        )
    }
    val kind = when (raw[0]) {
        "READY" -> XrFilamentEngineKind.READY
        "ABSENT" -> XrFilamentEngineKind.ABSENT
        "LOADER_MISSING" -> XrFilamentEngineKind.LOADER_MISSING
        "ERROR" -> XrFilamentEngineKind.ERROR
        else -> return XrFilamentEngineFacts(
            kind = XrFilamentEngineKind.ERROR,
            reason = "Unknown native Filament Engine kind '${raw[0]}'",
            xrResult = null,
            enginePtr = 0L,
        )
    }
    val reason = raw[1].ifEmpty {
        if (kind == XrFilamentEngineKind.READY) "" else "Native Filament Engine reported $kind with no reason"
    }
    val enginePtr = parseNativeLongOrNull(raw[3])
    // The native side prints the pointer as an
    // unsigned decimal (std::to_string of the
    // uint64_t handle), so a negative value is a
    // wire value no honest native side sent
    // (M6 step 555). READY with one would hand
    // a wild address to the Filament Engine
    // wrap downstream; refuse it on the same
    // path as the null pointer.
    if (kind == XrFilamentEngineKind.READY && (enginePtr == null || enginePtr <= 0L)) {
        return XrFilamentEngineFacts(
            kind = XrFilamentEngineKind.ERROR,
            reason = "Native Filament Engine reported READY with no Engine pointer",
            xrResult = null,
            enginePtr = 0L,
        )
    }
    return XrFilamentEngineFacts(
        kind = kind,
        reason = reason,
        xrResult = parseNativeIntOrNull(raw[2]),
        enginePtr = enginePtr ?: 0L,
    )
}

/**
 * Parses the JNI string array from `nativeDestroyEngineRaw()` (see
 * app/src/main/cpp/xr_filament_jni.cpp). Never throws: a malformed
 * array degrades to a failed call with a reason, never a crash.
 */
fun parseNativeFilamentEngineCall(raw: Array<String>): XrFilamentEngineCallFacts {
    if (raw.size != 3) {
        return XrFilamentEngineCallFacts(
            ok = false,
            reason = "Malformed native Filament Engine call result " +
                "(expected 3 fields, got ${raw.size})",
        )
    }
    return when (raw[0]) {
        "OK" -> XrFilamentEngineCallFacts(ok = true, reason = "")
        "ERROR" -> XrFilamentEngineCallFacts(
            ok = false,
            reason = raw[1].ifEmpty { "Native Filament Engine call failed with no reason" },
        )
        else -> XrFilamentEngineCallFacts(
            ok = false,
            reason = "Unknown native Filament Engine call kind '${raw[0]}'",
        )
    }
}

/**
 * Parses the JNI string array from
 * `nativeCreateEngineSwapChainRaw()` (see
 * app/src/main/cpp/xr_filament_jni.cpp for the field order). Never
 * throws: a malformed array degrades to loader-missing facts,
 * never a crash and never an invented SwapChain.
 */
fun parseNativeFilamentEngineSwapchain(raw: Array<String>): XrFilamentEngineSwapchainFacts {
    if (raw.size != 4) {
        return XrFilamentEngineSwapchainFacts(
            kind = XrFilamentEngineKind.LOADER_MISSING,
            reason = "Malformed native Filament Engine SwapChain result " +
                "(expected 4 fields, got ${raw.size})",
            swapchainPtr = 0L,
        )
    }
    val kind = when (raw[0]) {
        "READY" -> XrFilamentEngineKind.READY
        "ABSENT" -> XrFilamentEngineKind.ABSENT
        "LOADER_MISSING" -> XrFilamentEngineKind.LOADER_MISSING
        "ERROR" -> XrFilamentEngineKind.ERROR
        else -> return XrFilamentEngineSwapchainFacts(
            kind = XrFilamentEngineKind.ERROR,
            reason = "Unknown native Filament Engine SwapChain kind '${raw[0]}'",
            swapchainPtr = 0L,
        )
    }
    val reason = raw[1].ifEmpty {
        if (kind == XrFilamentEngineKind.READY) "" else "Native Filament Engine SwapChain reported $kind with no reason"
    }
    val swapchainPtr = parseNativeLongOrNull(raw[3])
    // Same unsigned-decimal wire as the Engine
    // pointer above (M6 step 555): a negative
    // SwapChain pointer is malformed, never a
    // READY fact for SwapChain.wrap downstream.
    if (kind == XrFilamentEngineKind.READY && (swapchainPtr == null || swapchainPtr <= 0L)) {
        return XrFilamentEngineSwapchainFacts(
            kind = XrFilamentEngineKind.ERROR,
            reason = "Native Filament Engine SwapChain reported READY with no SwapChain pointer",
            swapchainPtr = 0L,
        )
    }
    return XrFilamentEngineSwapchainFacts(
        kind = kind,
        reason = reason,
        swapchainPtr = swapchainPtr ?: 0L,
    )
}

/**
 * The native Filament Engine behind a bridge, with the last facts
 * kept for the activity to report. One call per operation — the
 * native side owns the single-Engine state, so this class adds no
 * cache: a retry after a failure re-runs the native call.
 *
 * Ownership: [createEngine] hands the caller a native pointer;
 * once the caller wraps it into a Java Engine (see
 * [app.linkpoint.quest.render.FilamentEngineFactory]) the Java
 * object owns the lifetime and this class's [destroyEngine] must
 * NOT be called on it. [destroyEngine] is only for the build
 * failure path (an Engine created but never wrapped).
 */
class NativeXrFilamentEngine(private val bridge: XrFilamentEngineBridge) {

    /** Facts from the latest create call, null before the first create. */
    var lastCreate: XrFilamentEngineFacts? = null
        private set

    /** Facts from the latest destroy call, null before the first. */
    var lastCall: XrFilamentEngineCallFacts? = null
        private set

    /** Whether the native side reports a created Engine. */
    var ready: Boolean = false
        private set

    fun createEngine(): XrFilamentEngineFacts {
        val facts = bridge.createEngine()
        lastCreate = facts
        ready = facts.kind == XrFilamentEngineKind.READY
        return facts
    }

    fun destroyEngine(enginePtr: Long): XrFilamentEngineCallFacts {
        val facts = bridge.destroyEngine(enginePtr)
        lastCall = facts
        if (facts.ok) {
            ready = false
        }
        return facts
    }

    fun createSwapchain(
        enginePtr: Long,
        xrSwapchainHandle: Long,
    ): XrFilamentEngineSwapchainFacts {
        return bridge.createSwapchain(enginePtr, xrSwapchainHandle)
    }

    /**
     * The image index the platform last acquired for the view, or
     * -1 when none (no platform, no acquire yet, or the view is
     * out of range). The frame loop reads it after the eye
     * renders and hands it to `xrEndFrame`.
     */
    fun acquiredIndex(viewIndex: Int): Int = bridge.acquiredIndex(viewIndex)
}
