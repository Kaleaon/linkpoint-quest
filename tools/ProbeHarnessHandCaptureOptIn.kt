package app.linkpoint.quest.tools

import app.linkpoint.core.tracking.CapabilityState
import app.linkpoint.core.tracking.CaptureToggles
import app.linkpoint.core.tracking.TrackingCapabilities
import app.linkpoint.quest.xr.CaptureSettingsItem
import app.linkpoint.quest.xr.CaptureSettingsLayout
import app.linkpoint.quest.xr.HAND_TRACKING_PERMISSION
import app.linkpoint.quest.xr.capturePermissionFor
import app.linkpoint.quest.xr.shouldRequestCapturePermission
import app.linkpoint.quest.xr.toggleHand
import java.io.File

/**
 * ProbeHarness section 966 (M6 step 912)
 * lives in its own file, like sections
 * 332-965. UNVERIFIED-ON-DEVICE.
 *
 * Survey: hand tracking had no capture row
 * and no toggle — permission never requested,
 * and granted hands captured always-on,
 * against TRACKING.md opt-in-twice. Fix:
 * HANDS row + default-off toggle gating the
 * native locate and the solver, denied row
 * fires the OS prompt (step 911 model).
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-HAND-CAPTURE-OPT-IN.md.
 */
internal fun handCaptureOptInChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    fun countIn(text: String, needle: String): Int =
        text.split(needle).size - 1

    // --- 966. M6, hand capture opt-in,
    // step 912 (docs/M6-HAND-CAPTURE-OPT-IN.md).
    check("hand opt-in: doc exists") {
        File(seed, "docs/M6-HAND-CAPTURE-OPT-IN.md")
            .exists()
    }
    check("hand opt-in: permission mapping") {
        capturePermissionFor(CaptureSettingsItem.HAND) ==
            HAND_TRACKING_PERMISSION &&
            shouldRequestCapturePermission(
                CaptureSettingsItem.HAND,
                CapabilityState.PERMISSION_DENIED,
            ) &&
            !shouldRequestCapturePermission(
                CaptureSettingsItem.HAND,
                CapabilityState.ABSENT,
            ) &&
            !shouldRequestCapturePermission(
                CaptureSettingsItem.HAND,
                CapabilityState.PRESENT,
            )
    }
    check("hand opt-in: default off, prefs") {
        !CaptureToggles.DEFAULT.hand &&
            CaptureToggles.ALL_ON.hand &&
            !CaptureToggles.fromPrefs(emptyMap()).hand &&
            CaptureToggles.fromPrefs(
                mapOf(CaptureToggles.PREFS_HAND to true),
            ).hand &&
            CaptureToggles(hand = true).toPrefs()[
                CaptureToggles.PREFS_HAND
            ] == true
    }
    check("hand opt-in: effective needs PRESENT") {
        fun caps(hand: CapabilityState) =
            TrackingCapabilities(
                bodyTracking = CapabilityState.ABSENT,
                handTracking = hand,
                controllers = CapabilityState.ABSENT,
                eyeTracking = CapabilityState.ABSENT,
                faceTracking = CapabilityState.ABSENT,
            )
        val on = CaptureToggles(hand = true)
        on.effective(caps(CapabilityState.PRESENT)).hand &&
            !on.effective(caps(CapabilityState.ABSENT)).hand &&
            !on.effective(
                caps(CapabilityState.PERMISSION_DENIED),
            ).hand
    }
    check("hand opt-in: toggle refused, separate") {
        toggleHand(
            CaptureToggles.DEFAULT, CapabilityState.ABSENT,
        ) == CaptureToggles.DEFAULT &&
            toggleHand(
                CaptureToggles.DEFAULT,
                CapabilityState.PERMISSION_DENIED,
            ) == CaptureToggles.DEFAULT &&
            toggleHand(
                CaptureToggles.DEFAULT,
                CapabilityState.PRESENT,
            ) == CaptureToggles(hand = true)
    }
    check("hand opt-in: row layout and label") {
        val hand = CaptureSettingsLayout.handRow
        hand.y > CaptureSettingsLayout.faceRow.y &&
            hand.y + hand.h <=
            CaptureSettingsLayout.calibrateRow.y &&
            CaptureSettingsLayout.itemAt(
                hand.x + hand.w / 2f, hand.y + hand.h / 2f,
            ) == CaptureSettingsItem.HAND &&
            CaptureSettingsLayout.label(
                CaptureSettingsItem.HAND,
            ) == "HANDS"
    }
    check("hand opt-in: activity wiring") {
        activity.contains("handCapability = caps.handTracking") &&
            activity.contains(
                "CaptureSettingsItem.HAND -> toggleHand(before, caps.handTracking)",
            ) &&
            countIn(activity, "CaptureToggles.PREFS_HAND") == 3 &&
            activity.contains(
                "CaptureSettingsItem.HAND -> caps.handTracking",
            )
    }
    check("hand opt-in: grant settles hand") {
        val session = read(
            "app/src/main/kotlin/app/linkpoint/" +
                "quest/xr/QuestVrSession.kt",
        )
        session.contains("CaptureSettingsItem.HAND ->") &&
            session.contains("handTracking = capabilityAfterCapturePermission(") &&
            activity.contains("noteCapturePermissionGranted(item)")
    }
    check("hand opt-in: sampler gate") {
        val sampler = read(
            "app/src/main/kotlin/app/linkpoint/" +
                "quest/xr/CaptureSampler.kt",
        )
        val loop = read(
            "app/src/main/kotlin/app/linkpoint/" +
                "quest/xr/FrameLoop.kt",
        )
        loop.contains("captureHands = toggles.hand") &&
            countIn(sampler, "captureHands && hand.valid") == 2 &&
            sampler.contains(
                "nativeSample.sample(displayTimeNs, captureEye, captureHands, captureBody)",
            )
    }
    check("hand opt-in: native locate skipped") {
        val cpp = read("app/src/main/cpp/xr_sample.cpp")
        val jni = read("app/src/main/cpp/xr_sample_jni.cpp")
        cpp.contains("sample_hands && g_sample.hand_created") &&
            jni.contains("sample_hands == JNI_TRUE") &&
            !read(
                "app/src/main/kotlin/app/linkpoint/" +
                    "quest/xr/CapturePermissionRequest.kt",
            ).contains("BODY_TRACKING_PERMISSION")
    }
    handCaptureIndicatorChecks(seed)
}
