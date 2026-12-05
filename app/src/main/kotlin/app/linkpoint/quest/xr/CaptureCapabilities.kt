package app.linkpoint.quest.xr

import app.linkpoint.core.tracking.CapabilityState
import app.linkpoint.core.tracking.TrackingCapabilities
import app.linkpoint.core.tracking.resolveCapability

/**
 * The M3 capture capabilities (docs/M3-CAPTURE.md): the three-state
 * tracking facts resolved at session attach, from the native
 * attach facts (which capture extensions the instance enabled +
 * the runtime's system-properties support flags) and the Horizon
 * OS permissions read by the activity at attach time.
 *
 * Pure Kotlin, no Android imports — the activity owns the
 * permission reads; this file only decides what the facts mean.
 * The resolution mirrors the eye-tracking probe
 * (QuestProbe.resolveEyeTracking) through the core helper
 * ([resolveCapability]): absent hardware, a missing extension and
 * a refused permission are different facts, and an unknown fact
 * is ABSENT, never PRESENT.
 *
 * Controllers are the one source this resolver cannot settle:
 * Touch presence is a runtime interaction-profile fact, probed
 * when the action sets are created (the per-frame sampling chunk,
 * next) — until then they resolve ABSENT with an "unknown"
 * wording, never PRESENT on a guess. Eye / hand / body / face
 * resolve fully here.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The OpenXR hand-tracking extension (XR_EXT_hand_tracking, spec). */
const val HAND_TRACKING_EXTENSION = "XR_EXT_hand_tracking"

/** The OpenXR body-tracking extension (XR_FB_body_tracking, Meta). */
const val BODY_TRACKING_EXTENSION = "XR_FB_body_tracking"

/**
 * The OpenXR face-tracking extension (XR_FB_face_tracking2, Meta —
 * the v2 70-weight API; the v1 63-weight XR_FB_face_tracking is not
 * enabled by this shell, docs/M5-FACE-TRACKING.md).
 */
const val FACE_TRACKING_EXTENSION = "XR_FB_face_tracking2"

/**
 * The Horizon OS hand-tracking runtime permission (Meta docs:
 * `com.oculus.permission.HAND_TRACKING`, declared in
 * AndroidManifest.xml).
 */
const val HAND_TRACKING_PERMISSION = "com.oculus.permission.HAND_TRACKING"

/**
 * The Horizon OS body-tracking permission (Meta docs:
 * `com.oculus.permission.BODY_TRACKING`, declared in
 * AndroidManifest.xml; an install-time permission, so it is
 * granted automatically once declared — the resolver still
 * treats a refused answer as PERMISSION_DENIED, because the OS
 * is the authority, not the assumption).
 */
const val BODY_TRACKING_PERMISSION = "com.oculus.permission.BODY_TRACKING"

/**
 * The Horizon OS face-tracking permission (Meta docs:
 * `com.oculus.permission.FACE_TRACKING`, declared in
 * AndroidManifest.xml). A runtime permission like eye tracking —
 * the OS prompt is separate from the in-viewer toggle
 * (docs/M5-FACE-TRACKING.md). The feature spelling in the manifest
 * (`oculus.software.face_tracking`) is Meta's face-tracking setup
 * spelling, advisory, unverified on-device — same honesty as the
 * hand/body spellings (docs/M3-CAPTURE.md).
 */
const val FACE_TRACKING_PERMISSION = "com.oculus.permission.FACE_TRACKING"

/**
 * Headsets this shell knows by model string. The check is a
 * substring match so "Quest 3S" is covered by "quest 3" and
 * firmware suffixes do not matter. An unknown model never claims
 * hardware — it reports absent.
 */
fun isKnownQuestModel(model: String): Boolean {
    val m = model.trim().lowercase()
    return "quest 2" in m || "quest 3" in m || "quest pro" in m
}

/**
 * Hand tracking hardware: every Quest ships the inside-out
 * cameras hand tracking needs, so any known Quest model passes
 * the hardware gate — the runtime's extension enumeration +
 * `supportsHandTracking` flag is the final truth, and a headset
 * whose runtime does not offer the extension still reports ABSENT.
 */
fun hasHandTrackingHardware(model: String): Boolean = isKnownQuestModel(model)

/**
 * Body tracking hardware: Meta's body-tracking doc
 * (XR_FB_body_tracking) reconstructs the body skeleton from the
 * headset + hands/controllers, so it "works on these older
 * headsets as well" — Quest 2 included. Any known Quest model
 * passes the hardware gate; the runtime's
 * `supportsBodyTracking` flag is the final truth.
 */
fun hasBodyTrackingHardware(model: String): Boolean = isKnownQuestModel(model)

/**
 * Face tracking hardware: Quest Pro only — the face-tracking
 * cameras are Pro hardware, the same gate as eye tracking
 * (docs/EYE-TRACKING.md hardware table). Quest 2/3/3S have no
 * face cameras; the runtime's `supportsVisualFaceTracking` flag
 * is the final truth on a Pro.
 */
fun hasFaceTrackingHardware(model: String): Boolean = hasEyeTrackingHardware(model)

/** The Horizon OS capture permissions, read by the activity at attach time. Null = not read / unknown. */
data class CapturePermissions(
    val eyeTracking: Boolean? = null,
    val handTracking: Boolean? = null,
    val bodyTracking: Boolean? = null,
    val faceTracking: Boolean? = null,
)

/**
 * One capture source's extension fact, from the attach facts:
 * whether the extension was enabled on the instance and whether
 * the runtime reported it supported. Returns the
 * [resolveCapability] inputs — the extension-present flag plus a
 * precise absent-detail when the default "was not enumerated"
 * wording would be wrong.
 *
 * [enabled] null means the attach reported no capture facts at
 * all (a failed attach, or a build without the native step);
 * [supported] null with the extension enabled means the support
 * flag itself is missing — both are "unknown", never PRESENT.
 */
private fun extensionFact(
    enabled: Boolean?,
    supported: Boolean?,
    extension: String,
    feature: String,
): Pair<Boolean?, String?> = when {
    enabled == null -> null to
        "$feature support is unknown — the attach reported no capture facts"
    enabled == false -> false to null
    supported == false -> false to
        "$extension is offered by the runtime but it reports $feature unsupported on this headset"
    supported == true -> true to null
    else -> null to
        "$feature support is unknown — the attach reported the extension enabled but no support fact"
}

/**
 * Resolves the full [TrackingCapabilities] from the headset
 * model, the attach facts and the OS permissions. Pure; tested.
 * Controllers always resolve ABSENT-unknown here — see the file
 * doc: their probe is the action-set chunk, not the attach.
 */
fun resolveTrackingCapabilities(
    model: String,
    attach: XrSessionAttachFacts,
    permissions: CapturePermissions,
): TrackingCapabilities {
    val (eyePresent, eyeDetail) = extensionFact(
        attach.eyeGazeEnabled, attach.eyeGazeSupported,
        EYE_GAZE_EXTENSION, "eye tracking",
    )
    val (eyeTracking, _) = resolveCapability(
        "eye tracking", hasEyeTrackingHardware(model),
        EYE_GAZE_EXTENSION, eyePresent, permissions.eyeTracking, eyeDetail,
    )
    val (handPresent, handDetail) = extensionFact(
        attach.handTrackingEnabled, attach.handTrackingSupported,
        HAND_TRACKING_EXTENSION, "hand tracking",
    )
    val (handTracking, _) = resolveCapability(
        "hand tracking", hasHandTrackingHardware(model),
        HAND_TRACKING_EXTENSION, handPresent, permissions.handTracking, handDetail,
    )
    val (bodyPresent, bodyDetail) = extensionFact(
        attach.bodyTrackingEnabled, attach.bodyTrackingSupported,
        BODY_TRACKING_EXTENSION, "body tracking",
    )
    val (bodyTracking, _) = resolveCapability(
        "body tracking", hasBodyTrackingHardware(model),
        BODY_TRACKING_EXTENSION, bodyPresent, permissions.bodyTracking, bodyDetail,
    )
    val (facePresent, faceDetail) = extensionFact(
        attach.faceTrackingEnabled, attach.faceTrackingSupported,
        FACE_TRACKING_EXTENSION, "face tracking",
    )
    val (faceTracking, _) = resolveCapability(
        "face tracking", hasFaceTrackingHardware(model),
        FACE_TRACKING_EXTENSION, facePresent, permissions.faceTracking, faceDetail,
    )
    val (controllers, _) = resolveCapability(
        "controllers", true, null, null, null,
    )
    return TrackingCapabilities(
        bodyTracking = bodyTracking,
        handTracking = handTracking,
        controllers = controllers,
        eyeTracking = eyeTracking,
        faceTracking = faceTracking,
    )
}
