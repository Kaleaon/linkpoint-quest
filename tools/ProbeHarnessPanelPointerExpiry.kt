package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.PANEL_POINTER_MAX_SAMPLE_GAP_NS
import app.linkpoint.quest.xr.PanelPointer
import app.linkpoint.quest.xr.VrPanelGeometry
import app.linkpoint.quest.xr.XrControllerSample
import app.linkpoint.quest.xr.XrSamplePose
import java.io.File

/**
 * ProbeHarness section 894 (M6 step 840)
 * lives in its own file, like sections
 * 332-893. UNVERIFIED-ON-DEVICE.
 *
 * Survey: continuing steps 838/839's
 * stale-capture audit. The panel pointer
 * only steps on a solved capture frame,
 * so a capture feed that failed for good
 * left its hover + laser standing
 * forever — the scene drew the frozen
 * beam, the panel kept the hover
 * highlight, and the status line kept
 * naming a hover nobody sampled. Pose,
 * locomotion, face and drag already had
 * freshness windows; the pointer had
 * none. Step 840 expires a standing
 * pointer state after
 * PANEL_POINTER_MAX_SAMPLE_GAP_NS
 * without a fresh sample. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-PANEL-POINTER-EXPIRY.md.
 */
private fun expiryPointerController(trigger: Float = 0f): XrControllerSample =
    XrControllerSample(
        XrSamplePose.INVALID,
        XrSamplePose(
            doubleArrayOf(0.0, 0.0, 0.0),
            doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            true,
        ),
        trigger, 0f,
    )

private fun expiryPointerStep(
    pointer: PanelPointer,
    rightTrigger: Float,
    atNs: Long,
) = pointer.step(
    expiryPointerController(),
    expiryPointerController(rightTrigger),
    doubleArrayOf(0.0, 0.0, 0.0),
    doubleArrayOf(0.0, 0.0, 0.0, 1.0),
    VrPanelGeometry.DEFAULT,
    atNs,
)

internal fun panelPointerExpiryChecks(seed: File) {
    // --- 894. M6, panel pointer expiry, step 840
    // (docs/M6-PANEL-POINTER-EXPIRY.md).
    check("pointer expiry: the sample-gap window is half a second") {
        PANEL_POINTER_MAX_SAMPLE_GAP_NS == 500_000_000L
    }
    check("pointer expiry: a brief dropout keeps the hover, boundary included") {
        val pointer = PanelPointer()
        expiryPointerStep(pointer, 0f, 1_000_000_000L)
        !pointer.expireStale(
            1_000_000_000L + PANEL_POINTER_MAX_SAMPLE_GAP_NS,
        ) && pointer.lastState?.hovering == true &&
            pointer.lastState?.laser != null && pointer.statesExpired == 0
    }
    check("pointer expiry: a lost feed clears hover and laser, click record stands") {
        val pointer = PanelPointer()
        expiryPointerStep(pointer, 1f, 1_000_000_000L)
        val clicked = pointer.clicks == 1 && pointer.lastClick != null
        val expired = pointer.expireStale(
            1_000_000_001L + PANEL_POINTER_MAX_SAMPLE_GAP_NS,
        )
        clicked && expired && pointer.lastState == null &&
            pointer.statesExpired == 1 && pointer.clicks == 1 &&
            pointer.lastClick != null
    }
    check("pointer expiry: expiring before any step is a no-op") {
        val pointer = PanelPointer()
        !pointer.expireStale(5_000_000_000L) &&
            pointer.lastState == null && pointer.statesExpired == 0
    }
    check("pointer expiry: a clock that ran backwards expires the state") {
        val pointer = PanelPointer()
        expiryPointerStep(pointer, 0f, 1_000_000_000L)
        pointer.expireStale(999_999_999L) &&
            pointer.lastState == null && pointer.statesExpired == 1
    }
    check("pointer expiry: a fresh step refreshes the window") {
        val pointer = PanelPointer()
        expiryPointerStep(pointer, 0f, 1_000_000_000L)
        expiryPointerStep(pointer, 0f, 1_400_000_000L)
        val kept = pointer.expireStale(1_800_000_000L)
        val dropped = pointer.expireStale(1_900_000_001L)
        !kept && dropped && pointer.statesExpired == 1
    }
    check("pointer expiry: a trigger still held after expiry does not re-click") {
        val pointer = PanelPointer()
        expiryPointerStep(pointer, 1f, 1_000_000_000L)
        pointer.expireStale(2_000_000_000L)
        val heldOn = expiryPointerStep(pointer, 1f, 2_100_000_000L)
        expiryPointerStep(pointer, 0f, 2_200_000_000L)
        val fresh = expiryPointerStep(pointer, 1f, 2_300_000_000L)
        heldOn.clicks == 1 && fresh.clicks == 2
    }
    check("pointer expiry: an idle pointer is never expired") {
        val pointer = PanelPointer()
        expiryPointerStep(pointer, 0f, 1_000_000_000L)
        pointer.idle(
            expiryPointerController(), expiryPointerController(),
        )
        !pointer.expireStale(3_000_000_000L) &&
            pointer.lastState == null && pointer.statesExpired == 0
    }
    check("pointer expiry: the sampler drops its mirror with the state") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/CaptureSampler.kt",
        ).readText()
        src.contains("fun expireStalePointer(nowNs: Long): Boolean") &&
            src.contains("if (!pointer.expireStale(nowNs)) return false") &&
            src.contains("lastPointer = null")
    }
    check("pointer expiry: the frame loop expires on a failed capture sample") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/FrameLoop.kt",
        ).readText()
        val expire = src.indexOf(
            "capture.expireStalePointer(wait.predictedDisplayTimeNs)",
        )
        val face = src.indexOf("// 6c. Face sampling")
        expire >= 0 && face > expire &&
            src.contains("framesPanelPointerExpired++") &&
            src.contains("lastPanelPointer = null")
    }
}
