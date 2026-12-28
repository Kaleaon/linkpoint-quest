package app.linkpoint.quest.xr

import app.linkpoint.core.tracking.CapabilityState

/**
 * The runtime-permission request behind the capture rows
 * (M6 step 911, docs/M6-CAPTURE-PERMISSION-REQUEST.md).
 *
 * The manifest declares the Horizon OS eye/face runtime
 * permissions and the attach probe reads them, but nothing
 * ever asked: a fresh install therefore resolved both
 * sources PERMISSION_DENIED forever, and the capture view
 * could only tell the wearer to go find Horizon OS
 * settings. The tap on a denied row is the wearer's
 * explicit opt-in intent, so that tap now fires the OS
 * prompt for exactly that source's permission — never at
 * startup, never for a source the headset lacks, and
 * never as a substitute for the in-viewer toggle (the
 * toggle flips only after the OS grants, applying the
 * tap the wearer already made).
 *
 * Pure Kotlin, no Android imports — the activity owns
 * `requestPermissions` / `onRequestPermissionsResult`;
 * this file only decides what a tap and a result mean.
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Request code for the capture permission prompt. */
const val CAPTURE_PERMISSION_REQUEST_CODE = 911

/**
 * The Horizon OS runtime permission behind a capture row,
 * or null for rows with none (CALIBRATE / DONE). Hand
 * tracking joined in M6 step 912, when it gained its own
 * capture row + toggle (docs/M6-HAND-CAPTURE-OPT-IN.md) —
 * before that it was deliberately not requested here.
 * Body tracking (M6 step 914) gained its row + toggle
 * too, but its permission is install-time, so it is
 * deliberately not requested here: a denied BODY row
 * points at Horizon OS settings instead.
 */
fun capturePermissionFor(item: CaptureSettingsItem): String? =
    when (item) {
        CaptureSettingsItem.EYE_BONES,
        CaptureSettingsItem.EYE_LOOK_AT -> EYE_TRACKING_PERMISSION
        CaptureSettingsItem.FACE -> FACE_TRACKING_PERMISSION
        CaptureSettingsItem.HAND -> HAND_TRACKING_PERMISSION
        CaptureSettingsItem.BODY,
        CaptureSettingsItem.CALIBRATE,
        CaptureSettingsItem.DONE -> null
    }

/**
 * Whether a tap on [item] should fire the OS prompt:
 * only when the source exists on this headset and the
 * sole blocker is the refused permission. ABSENT never
 * prompts (no cameras to grant), PRESENT needs none.
 */
fun shouldRequestCapturePermission(
    item: CaptureSettingsItem,
    capability: CapabilityState,
): Boolean =
    capturePermissionFor(item) != null &&
        capability == CapabilityState.PERMISSION_DENIED

/**
 * The capability after the OS answers. PERMISSION_DENIED
 * already proved hardware + extension present at attach,
 * so a grant settles PRESENT; a refusal (or a cancelled
 * prompt) leaves the state exactly as it was. Any other
 * state is untouched — a late result can never invent
 * hardware the probe did not find.
 */
fun capabilityAfterCapturePermission(
    capability: CapabilityState,
    granted: Boolean,
): CapabilityState =
    if (granted &&
        capability == CapabilityState.PERMISSION_DENIED
    ) {
        CapabilityState.PRESENT
    } else {
        capability
    }
