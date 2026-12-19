package app.linkpoint.quest.xr

import app.linkpoint.core.xr.XrProbeResult

/**
 * Headset model + eye-tracking capability probe for linkpoint-quest (M1).
 *
 * Pure Kotlin, no Android imports, no native code — the Android half
 * ([AndroidQuestProbe]) only supplies the model string and the two
 * nullable facts the native loader would report. Capability is a
 * three-state fact, never a guess: PRESENT / ABSENT / PERMISSION_DENIED
 * (docs/EYE-TRACKING.md: absent hardware, a missing extension and a
 * refused permission are different facts and the UI says which one).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
enum class EyeTrackingCapability {
    PRESENT,
    ABSENT,
    PERMISSION_DENIED,
}

/** One probe run: headset identity, runtime result, eye-tracking fact. */
data class QuestProbeReport(
    val headsetModel: String,
    val manufacturer: String,
    val runtime: XrProbeResult,
    val eyeTracking: EyeTrackingCapability,
    /** The user-facing reason for [eyeTracking] — shown verbatim in the UI. */
    val eyeTrackingDetail: String,
) {
    // The headset identity, runtime word and
    // detail never ride a toString (M6 step 518).
    override fun toString(): String =
        "QuestProbeReport(headsetModel=<redacted>, " +
            "manufacturer=<redacted>, " +
            "runtime=<redacted>, " +
            "eyeTracking=$eyeTracking, " +
            "eyeTrackingDetail=<redacted>)"
}

/**
 * The probe surface the platform half implements: given the runtime
 * result, report the headset. The session calls it once per probe run,
 * with the same runtime result the session state machine consumed.
 */
fun interface QuestProbe {
    fun probe(runtime: XrProbeResult): QuestProbeReport
}

/**
 * Headsets with eye-tracking cameras, per the pinned hardware table
 * (docs/EYE-TRACKING.md). Quest Pro is the only one. An unknown model
 * never claims hardware — it reports absent.
 */
fun hasEyeTrackingHardware(model: String): Boolean =
    model.trim().contains("quest pro", ignoreCase = true)

/**
 * The capability decision table. [extensionPresent] is whether the
 * runtime enumerated `XR_EXT_eye_gaze_interaction`; [permissionGranted]
 * is the Horizon OS eye-tracking permission. Either may be null when
 * the native probe has not run — null is "unknown", never a silent
 * yes or no, and it resolves to ABSENT with a detail that says so.
 */
fun resolveEyeTracking(
    model: String,
    runtimePresent: Boolean,
    extensionPresent: Boolean?,
    permissionGranted: Boolean?,
): Pair<EyeTrackingCapability, String> {
    val m = model.trim()
    if (m.isEmpty()) {
        return EyeTrackingCapability.ABSENT to
            "Headset model unknown — eye-tracking hardware cannot be confirmed"
    }
    if (!hasEyeTrackingHardware(m)) {
        return EyeTrackingCapability.ABSENT to
            "$m has no eye-tracking cameras — head-gaze fallback applies"
    }
    if (!runtimePresent) {
        return EyeTrackingCapability.ABSENT to
            "Eye-tracking probe did not run — no OpenXR runtime answered on this device"
    }
    if (extensionPresent == false) {
        return EyeTrackingCapability.ABSENT to
            "XR_EXT_eye_gaze_interaction was not enumerated by the runtime on $m"
    }
    if (permissionGranted == false) {
        return EyeTrackingCapability.PERMISSION_DENIED to
            "Eye tracking is present on $m but the OS eye-tracking permission is off"
    }
    if (extensionPresent == true && permissionGranted == true) {
        return EyeTrackingCapability.PRESENT to
            "Eye tracking live on $m (XR_EXT_eye_gaze_interaction, OS permission granted)"
    }
    return EyeTrackingCapability.ABSENT to
        "Eye-tracking probe incomplete — the native OpenXR loader is not linked yet " +
        "(M1 skeleton); capability undetermined until the runtime probe runs"
}

/** Assemble a report from the platform half's facts. Pure; tested. */
fun buildReport(
    model: String,
    manufacturer: String,
    runtime: XrProbeResult,
    extensionPresent: Boolean?,
    permissionGranted: Boolean?,
): QuestProbeReport {
    val runtimePresent = runtime is XrProbeResult.Present
    val (capability, detail) = resolveEyeTracking(
        model, runtimePresent, extensionPresent, permissionGranted,
    )
    return QuestProbeReport(
        headsetModel = model.trim().ifEmpty { "—" },
        manufacturer = manufacturer.trim().ifEmpty { "—" },
        runtime = runtime,
        eyeTracking = capability,
        eyeTrackingDetail = detail,
    )
}
