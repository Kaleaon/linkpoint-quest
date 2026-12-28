package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.Finger
import app.linkpoint.core.tracking.FingerBone
import app.linkpoint.core.tracking.HandPose
import app.linkpoint.core.tracking.HandSide
import app.linkpoint.core.tracking.JointPose
import app.linkpoint.core.tracking.Provenance
import app.linkpoint.core.tracking.TrackedPose
import app.linkpoint.quest.render.INDICATOR_EYE_APPEARANCE
import app.linkpoint.quest.render.INDICATOR_FACE_APPEARANCE
import app.linkpoint.quest.render.INDICATOR_HAND_APPEARANCE
import app.linkpoint.quest.xr.CaptureIndicatorKind
import app.linkpoint.quest.xr.SolvedFrame
import app.linkpoint.quest.xr.handCaptureLive
import app.linkpoint.quest.xr.planCaptureIndicator
import java.io.File
import kotlin.math.abs

/**
 * ProbeHarness section 967 (M6 step 913)
 * lives in its own file, like sections
 * 332-966. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 912 gave hand capture its
 * opt-in toggle, but the in-world capture
 * indicator still had eye/face dots only —
 * hands could capture with no glanceable
 * live signal. Fix: green HAND dot in a
 * fixed third slot, live only for TRACKED
 * fingers (controller curl never counts).
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-HAND-CAPTURE-INDICATOR.md.
 */
internal fun handCaptureIndicatorChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val head = doubleArrayOf(0.0, 1.66, 0.0)
    val identity = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
    fun frameWith(provenance: Provenance?): SolvedFrame {
        val hand = provenance?.let {
            HandPose(
                side = HandSide.LEFT,
                wrist = JointPose(Vec3.ZERO, Quat.IDENTITY, it),
                fingers = mapOf(
                    FingerBone(Finger.INDEX, 1) to
                        JointPose(Vec3.ZERO, Quat.IDENTITY, it),
                ),
            )
        }
        return SolvedFrame(
            TrackedPose(0L, emptyMap(), leftHand = hand),
            gaze = null,
            sampledAtNs = 0L,
        )
    }

    // --- 967. M6, hand capture indicator,
    // step 913 (docs/M6-HAND-CAPTURE-INDICATOR.md).
    check("hand indicator: doc exists") {
        File(seed, "docs/M6-HAND-CAPTURE-INDICATOR.md")
            .exists()
    }
    check("hand indicator: hand-only plan, one HAND dot") {
        val plan = planCaptureIndicator(
            head, identity, false, false, handLive = true,
        )!!
        plan.dots.size == 1 &&
            plan.dots[0].kind == CaptureIndicatorKind.HAND &&
            plan.describe() == "Hands live"
    }
    check("hand indicator: all live, eye-face-hand order") {
        val plan = planCaptureIndicator(
            head, identity, true, true, handLive = true,
        )!!
        plan.dots.map { it.kind } == listOf(
            CaptureIndicatorKind.EYE,
            CaptureIndicatorKind.FACE,
            CaptureIndicatorKind.HAND,
        ) && plan.describe() ==
            "Eye live · Face live · Hands live"
    }
    check("hand indicator: fixed third slot, 0.06 right of eye") {
        val all = planCaptureIndicator(
            head, identity, true, true, handLive = true,
        )!!.dots
        val alone = planCaptureIndicator(
            head, identity, false, false, handLive = true,
        )!!.dots[0]
        abs((all[2].center.x - all[0].center.x) - 0.06f) < 1e-6f &&
            abs(all[2].center.y - all[0].center.y) < 1e-6f &&
            abs(all[2].center.z - all[0].center.z) < 1e-6f &&
            alone.center == all[2].center
    }
    check("hand indicator: default handLive off, old plans stand") {
        val plan = planCaptureIndicator(
            head, identity, true, true,
        )!!
        plan.dots.size == 2 &&
            plan.describe() == "Eye live · Face live"
    }
    check("hand indicator: tracked fingers are live") {
        handCaptureLive(frameWith(Provenance.TRACKED), true)
    }
    check("hand indicator: controller curl is never live") {
        !handCaptureLive(frameWith(Provenance.IK_SOLVED), true) &&
            !handCaptureLive(frameWith(Provenance.ESTIMATED), true) &&
            !handCaptureLive(frameWith(null), true)
    }
    check("hand indicator: toggle off or no frame, never live") {
        !handCaptureLive(frameWith(Provenance.TRACKED), false) &&
            !handCaptureLive(null, true)
    }
    check("hand indicator: frame loop wiring") {
        val loop = read(
            "app/src/main/kotlin/app/linkpoint/" +
                "quest/xr/FrameLoop.kt",
        )
        loop.contains(
            "val handLive = handCaptureLive(solvedThisFrame, toggles.hand)",
        ) && loop.contains(
            "if (!eyeLive && !faceLive && !handLive && !bodyLive)",
        ) && loop.contains("handLive = handLive,")
    }
    check("hand indicator: scene slot and distinct colour") {
        val scene = read(
            "app/src/main/kotlin/app/linkpoint/" +
                "quest/render/SyncedWorldScene.kt",
        )
        scene.contains("indicatorHandEntity") &&
            scene.contains("INDICATOR_HAND_APPEARANCE") &&
            scene.contains("CaptureIndicatorKind.HAND") &&
            !INDICATOR_HAND_APPEARANCE.color.contentEquals(
                INDICATOR_EYE_APPEARANCE.color,
            ) && !INDICATOR_HAND_APPEARANCE.color.contentEquals(
                INDICATOR_FACE_APPEARANCE.color,
            )
    }
    bodyCaptureOptInChecks(seed)
}
