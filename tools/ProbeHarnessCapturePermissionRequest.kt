package app.linkpoint.quest.tools

import app.linkpoint.core.tracking.CapabilityState
import app.linkpoint.quest.xr.CAPTURE_PERMISSION_REQUEST_CODE
import app.linkpoint.quest.xr.CaptureSettingsItem
import app.linkpoint.quest.xr.EYE_TRACKING_PERMISSION
import app.linkpoint.quest.xr.FACE_TRACKING_PERMISSION
import app.linkpoint.quest.xr.capabilityAfterCapturePermission
import app.linkpoint.quest.xr.capturePermissionFor
import app.linkpoint.quest.xr.shouldRequestCapturePermission
import java.io.File

/**
 * ProbeHarness section 965 (M6 step 911)
 * lives in its own file, like sections
 * 332-964. UNVERIFIED-ON-DEVICE.
 *
 * Survey: the manifest declares the eye/face
 * runtime permissions and the attach probe
 * reads them, but nothing ever called
 * requestPermissions — a fresh install stayed
 * PERMISSION_DENIED forever and the capture
 * view only pointed at Horizon OS settings.
 * Fix: a tap on a denied eye/face row fires
 * the OS prompt for that source; a grant
 * settles PRESENT and applies the tap, a
 * refusal changes nothing. Shell-owned, no
 * SEAM, no wire.
 * Docs: docs/M6-CAPTURE-PERMISSION-REQUEST.md.
 */
internal fun capturePermissionRequestChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/CapturePermissionRequest.kt",
    )
    fun countIn(text: String, needle: String): Int =
        text.split(needle).size - 1

    // --- 965. M6, capture permission request,
    // step 911 (docs/M6-CAPTURE-PERMISSION-REQUEST.md).
    check("capture permission: doc referenced") {
        countIn(
            model,
            "docs/M6-CAPTURE-PERMISSION-REQUEST.md",
        ) >= 1 &&
            countIn(
                activity,
                "docs/M6-CAPTURE-PERMISSION-REQUEST.md",
            ) >= 1 &&
            File(
                seed,
                "docs/M6-CAPTURE-PERMISSION-REQUEST.md",
            ).exists()
    }
    check("capture permission: row mapping") {
        capturePermissionFor(
            CaptureSettingsItem.EYE_BONES,
        ) == EYE_TRACKING_PERMISSION &&
            capturePermissionFor(
                CaptureSettingsItem.EYE_LOOK_AT,
            ) == EYE_TRACKING_PERMISSION &&
            capturePermissionFor(
                CaptureSettingsItem.FACE,
            ) == FACE_TRACKING_PERMISSION &&
            capturePermissionFor(
                CaptureSettingsItem.CALIBRATE,
            ) == null &&
            capturePermissionFor(
                CaptureSettingsItem.DONE,
            ) == null
    }
    check("capture permission: only denied prompts") {
        shouldRequestCapturePermission(
            CaptureSettingsItem.EYE_BONES,
            CapabilityState.PERMISSION_DENIED,
        ) &&
            shouldRequestCapturePermission(
                CaptureSettingsItem.FACE,
                CapabilityState.PERMISSION_DENIED,
            ) &&
            !shouldRequestCapturePermission(
                CaptureSettingsItem.EYE_BONES,
                CapabilityState.ABSENT,
            ) &&
            !shouldRequestCapturePermission(
                CaptureSettingsItem.FACE,
                CapabilityState.PRESENT,
            ) &&
            !shouldRequestCapturePermission(
                CaptureSettingsItem.CALIBRATE,
                CapabilityState.PERMISSION_DENIED,
            )
    }
    check("capture permission: grant settles present") {
        capabilityAfterCapturePermission(
            CapabilityState.PERMISSION_DENIED,
            granted = true,
        ) == CapabilityState.PRESENT
    }
    check("capture permission: refusal untouched") {
        capabilityAfterCapturePermission(
            CapabilityState.PERMISSION_DENIED,
            granted = false,
        ) == CapabilityState.PERMISSION_DENIED &&
            capabilityAfterCapturePermission(
                CapabilityState.ABSENT,
                granted = true,
            ) == CapabilityState.ABSENT &&
            capabilityAfterCapturePermission(
                CapabilityState.PRESENT,
                granted = false,
            ) == CapabilityState.PRESENT
    }
    check("capture permission: activity asks once") {
        countIn(activity, "requestPermissions(") == 1 &&
            CAPTURE_PERMISSION_REQUEST_CODE == 911 &&
            countIn(
                activity,
                "CAPTURE_PERMISSION_REQUEST_CODE",
            ) >= 2
    }
    check("capture permission: result applies tap") {
        countIn(
            activity, "onRequestPermissionsResult",
        ) == 2 &&
            countIn(
                activity,
                "pendingCapturePermissionItem = null",
            ) == 1 &&
            activity.contains(
                "noteCapturePermissionGranted(",
            ) &&
            activity.contains("saveCaptureToggles(after)")
    }
    check("capture permission: cancelled is refusal") {
        activity.contains(
            "grantResults.firstOrNull() ==",
        ) &&
            activity.contains(
                "\"ENABLE IT IN HORIZON OS SETTINGS\"",
            )
    }
    check("capture permission: prompt wording") {
        activity.contains(
            "\"ALLOW IT IN THE HORIZON OS PROMPT\"",
        ) &&
            activity.contains(
                "\"NOT AVAILABLE ON THIS HEADSET\"",
            )
    }
    check("capture permission: hand requested, body not") {
        model.contains("HAND_TRACKING_PERMISSION") &&
            !model.contains("BODY_TRACKING_PERMISSION")
    }
    handCaptureOptInChecks(seed)
}
