package app.linkpoint.quest.xr

import app.linkpoint.core.xr.XrProbeResult
import app.linkpoint.core.xr.XrRuntimeProbe

/**
 * The native OpenXR runtime probe for linkpoint-quest (M1 loader step).
 *
 * Pure Kotlin: the native side is behind [XrLoaderBridge], so the
 * mapping and the JNI wire format are verifiable on the JVM without
 * a Quest, a loader, or the NDK. The real bridge is
 * [JniXrLoaderBridge] (one JNI call, one probe); the harness uses a
 * fake bridge.
 *
 * One native probe call per run is the [QuestVrSession] rule, not
 * this class's: this probe runs its bridge on every [probe] call
 * and keeps the latest facts in [lastFacts], and the session's
 * caching wrapper is what guarantees a single call. Do not add a
 * second cache here — a reset + re-probe must see fresh facts.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The OpenXR eye-gaze extension (XR_EXT_eye_gaze_interaction, spec). */
const val EYE_GAZE_EXTENSION = "XR_EXT_eye_gaze_interaction"

/**
 * The Horizon OS eye-tracking runtime permission (Meta docs:
 * `com.oculus.permission.EYE_TRACKING`, declared in
 * AndroidManifest.xml; the OS prompt is separate from the
 * in-viewer toggle, see docs/EYE-TRACKING.md).
 */
const val EYE_TRACKING_PERMISSION = "com.oculus.permission.EYE_TRACKING"

/** The native probe's answer kind — mirrors the C++ ProbeKind. */
enum class XrLoaderKind {
    PRESENT,
    ABSENT,
    LOADER_MISSING,
    ERROR,
}

/**
 * One native loader probe call: runtime identity + the enumerated
 * instance extensions.
 *
 * [extensionsKnown] is false when enumeration never ran — then the
 * extension set is unknown, never "absent", and
 * [NativeXrProbe.eyeTrackingExtensionPresent] answers null.
 * [xrResult] is the native `XrResult` code when one ran, null when
 * no native call produced one — null means "no code reported",
 * never an invented one (the trunk seam's rule).
 */
data class XrLoaderFacts(
    val kind: XrLoaderKind,
    val runtimeName: String?,
    val systemName: String?,
    val extensions: Set<String>,
    val extensionsKnown: Boolean,
    val reason: String,
    val xrResult: Int?,
) {
    // The runtime / system names, extension
    // list whole and native reason word never
    // ride a toString (M6 step 519).
    override fun toString(): String =
        "XrLoaderFacts(kind=$kind, " +
            "runtimeName=<redacted:${runtimeName != null}>, " +
            "systemName=<redacted:${systemName != null}>, " +
            "extensions=<redacted:${extensions.size}>, " +
            "extensionsKnown=$extensionsKnown, " +
            "reason=<redacted>, xrResult=$xrResult)"
}

/** The probe surface the JNI bridge implements (`nativeProbeRaw`). */
fun interface XrLoaderBridge {
    fun probe(): XrLoaderFacts
}

/** The honest degrade: no native library, no probe — never a crash. */
object LoaderMissingXrBridge : XrLoaderBridge {
    override fun probe(): XrLoaderFacts = XrLoaderFacts(
        kind = XrLoaderKind.LOADER_MISSING,
        runtimeName = null,
        systemName = null,
        extensions = emptySet(),
        extensionsKnown = false,
        reason = "Native OpenXR loader library (quest_xr) is not linked on this build",
        xrResult = null,
    )
}

/**
 * Parses the JNI string array from `nativeProbeRaw()` (see
 * app/src/main/cpp/xr_probe_jni.cpp for the field order). Never
 * throws: a malformed array — wrong length, unknown kind, garbage
 * result code — degrades to loader-missing facts, never a crash
 * and never an invented capability.
 */
fun parseNativeProbe(raw: Array<String>): XrLoaderFacts {
    if (raw.size != 7) {
        return XrLoaderFacts(
            kind = XrLoaderKind.LOADER_MISSING,
            runtimeName = null,
            systemName = null,
            extensions = emptySet(),
            extensionsKnown = false,
            reason = "Malformed native probe result " +
                "(expected 7 fields, got ${raw.size})",
            xrResult = null,
        )
    }
    val kind = when (raw[0]) {
        "PRESENT" -> XrLoaderKind.PRESENT
        "ABSENT" -> XrLoaderKind.ABSENT
        "LOADER_MISSING" -> XrLoaderKind.LOADER_MISSING
        "ERROR" -> XrLoaderKind.ERROR
        else -> return XrLoaderFacts(
            kind = XrLoaderKind.ERROR,
            runtimeName = null,
            systemName = null,
            extensions = emptySet(),
            extensionsKnown = false,
            reason = "Unknown native probe kind '${raw[0]}'",
            xrResult = null,
        )
    }
    // A non-"1"/"0" extensions-known flag is wire no honest
    // native side sent (M6 step 582): it aliased false
    // (unknown) while the extension list beside it still
    // parsed. Refused on the malformed path, like a wrong
    // field count.
    val extensionsKnown = parseNativeFlagOrNull(raw[4])
        ?: return XrLoaderFacts(
            kind = XrLoaderKind.LOADER_MISSING,
            runtimeName = null,
            systemName = null,
            extensions = emptySet(),
            extensionsKnown = false,
            reason = "Malformed native probe result " +
                "(extensions-known flag)",
            xrResult = null,
        )
    val reason = raw[5].ifEmpty {
        if (kind == XrLoaderKind.PRESENT) "" else "Native probe reported $kind with no reason"
    }
    return XrLoaderFacts(
        kind = kind,
        runtimeName = raw[1].ifEmpty { null },
        systemName = raw[2].ifEmpty { null },
        extensions = raw[3].split(",").filter { it.isNotEmpty() }.toSet(),
        extensionsKnown = extensionsKnown,
        reason = reason,
        xrResult = parseNativeIntOrNull(raw[6]),
    )
}

/**
 * The trunk [XrRuntimeProbe] over a native loader bridge, plus the
 * eye-tracking facts the probe produced.
 *
 * Mapping onto the trunk contract (which has no error variant): a
 * native ERROR kind becomes [XrProbeResult.Absent] carrying the
 * real reason and the real `XrResult` code — the probe ran and
 * reported, so its code is kept; the session degrades to
 * NO_RUNTIME with that reason shown, never a fake session.
 * [permissionGranted] is the Horizon OS eye-tracking permission,
 * read by the activity and captured once per probe call, next to
 * the native facts — it is a platform fact, not a native one.
 */
class NativeXrProbe(
    private val bridge: XrLoaderBridge,
    private val permissionGranted: () -> Boolean? = { null },
) : XrRuntimeProbe {

    /** Facts from the latest probe call, null before the first probe. */
    var lastFacts: XrLoaderFacts? = null
        private set

    private var cachedPermission: Boolean? = null

    override fun probe(): XrProbeResult {
        val facts = bridge.probe()
        lastFacts = facts
        cachedPermission = permissionGranted()
        return when (facts.kind) {
            XrLoaderKind.PRESENT ->
                XrProbeResult.Present(facts.runtimeName ?: "OpenXR runtime")
            XrLoaderKind.ABSENT, XrLoaderKind.ERROR ->
                XrProbeResult.Absent(facts.reason, facts.xrResult)
            XrLoaderKind.LOADER_MISSING ->
                XrProbeResult.LoaderMissing(facts.reason)
        }
    }

    /**
     * Whether `XR_EXT_eye_gaze_interaction` was enumerated: true /
     * false when the extension list came from a real enumeration,
     * null when enumeration never ran (unknown — see
     * [XrLoaderFacts.extensionsKnown]).
     */
    fun eyeTrackingExtensionPresent(): Boolean? =
        lastFacts?.let {
            if (it.extensionsKnown) EYE_GAZE_EXTENSION in it.extensions else null
        }

    /** The OS eye-tracking permission captured at the last probe, null before it. */
    fun eyeTrackingPermissionGranted(): Boolean? = cachedPermission
}
