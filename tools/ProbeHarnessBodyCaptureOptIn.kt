package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.CapabilityState
import app.linkpoint.core.tracking.CaptureToggles
import app.linkpoint.core.tracking.JointId
import app.linkpoint.core.tracking.JointPose
import app.linkpoint.core.tracking.Provenance
import app.linkpoint.core.tracking.TrackedPose
import app.linkpoint.core.tracking.TrackingCapabilities
import app.linkpoint.quest.render.INDICATOR_BODY_APPEARANCE
import app.linkpoint.quest.render.INDICATOR_HAND_APPEARANCE
import app.linkpoint.quest.xr.CaptureIndicatorKind
import app.linkpoint.quest.xr.CaptureSettingsItem
import app.linkpoint.quest.xr.CaptureSettingsLayout
import app.linkpoint.quest.xr.SolvedFrame
import app.linkpoint.quest.xr.bodyCaptureLive
import app.linkpoint.quest.xr.capturePermissionFor
import app.linkpoint.quest.xr.planCaptureIndicator
import app.linkpoint.quest.xr.shouldRequestCapturePermission
import app.linkpoint.quest.xr.toggleBody
import java.io.File
import kotlin.math.abs

/**
 * ProbeHarness section 968 (M6 step 914)
 * lives in its own file, like sections
 * 332-967. UNVERIFIED-ON-DEVICE.
 *
 * Survey: body tracking was genuinely
 * captured (xrLocateBodyJointsFB feeding
 * the solver unconditionally) with no
 * toggle row and no indicator dot —
 * always-on against TRACKING.md
 * opt-in-twice. Fix: BODY row +
 * default-off toggle gating the native
 * locate and the solver, violet fourth
 * indicator slot. Permission stays
 * install-time, unrequested.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-BODY-CAPTURE-OPT-IN.md.
 */
internal fun bodyCaptureOptInChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    fun countIn(text: String, needle: String): Int =
        text.split(needle).size - 1
    val head = doubleArrayOf(0.0, 1.66, 0.0)
    val identity = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
    fun frameWith(
        joint: JointId,
        provenance: Provenance,
    ): SolvedFrame = SolvedFrame(
        TrackedPose(
            0L,
            mapOf(
                joint to JointPose(
                    Vec3.ZERO, Quat.IDENTITY, provenance,
                ),
            ),
        ),
        gaze = null,
        sampledAtNs = 0L,
    )

    // --- 968. M6, body capture opt-in,
    // step 914 (docs/M6-BODY-CAPTURE-OPT-IN.md).
    check("body opt-in: doc exists") {
        File(seed, "docs/M6-BODY-CAPTURE-OPT-IN.md")
            .exists()
    }
    check("body opt-in: no runtime permission") {
        capturePermissionFor(CaptureSettingsItem.BODY) ==
            null &&
            !shouldRequestCapturePermission(
                CaptureSettingsItem.BODY,
                CapabilityState.PERMISSION_DENIED,
            ) &&
            !read(
                "app/src/main/kotlin/app/linkpoint/" +
                    "quest/xr/CapturePermissionRequest.kt",
            ).contains("BODY_TRACKING_PERMISSION")
    }
    check("body opt-in: default off, prefs") {
        !CaptureToggles.DEFAULT.body &&
            CaptureToggles.ALL_ON.body &&
            !CaptureToggles.fromPrefs(emptyMap()).body &&
            CaptureToggles.fromPrefs(
                mapOf(CaptureToggles.PREFS_BODY to true),
            ).body &&
            CaptureToggles(body = true).toPrefs()[
                CaptureToggles.PREFS_BODY
            ] == true &&
            CaptureToggles.DEFAULT.describe()
                .endsWith("Body off")
    }
    check("body opt-in: effective needs PRESENT") {
        fun caps(body: CapabilityState) =
            TrackingCapabilities(
                bodyTracking = body,
                handTracking = CapabilityState.ABSENT,
                controllers = CapabilityState.ABSENT,
                eyeTracking = CapabilityState.ABSENT,
                faceTracking = CapabilityState.ABSENT,
            )
        val on = CaptureToggles(body = true)
        on.effective(caps(CapabilityState.PRESENT)).body &&
            !on.effective(caps(CapabilityState.ABSENT)).body &&
            !on.effective(
                caps(CapabilityState.PERMISSION_DENIED),
            ).body
    }
    check("body opt-in: toggle refused, separate") {
        toggleBody(
            CaptureToggles.DEFAULT, CapabilityState.ABSENT,
        ) == CaptureToggles.DEFAULT &&
            toggleBody(
                CaptureToggles.DEFAULT,
                CapabilityState.PERMISSION_DENIED,
            ) == CaptureToggles.DEFAULT &&
            toggleBody(
                CaptureToggles.DEFAULT,
                CapabilityState.PRESENT,
            ) == CaptureToggles(body = true)
    }
    check("body opt-in: row layout and label") {
        val body = CaptureSettingsLayout.bodyRow
        body.y > CaptureSettingsLayout.handRow.y &&
            body.y + body.h <=
            CaptureSettingsLayout.calibrateRow.y &&
            CaptureSettingsLayout.itemAt(
                body.x + body.w / 2f, body.y + body.h / 2f,
            ) == CaptureSettingsItem.BODY &&
            CaptureSettingsLayout.label(
                CaptureSettingsItem.BODY,
            ) == "BODY"
    }
    check("body opt-in: activity wiring") {
        activity.contains("bodyCapability = caps.bodyTracking") &&
            activity.contains(
                "CaptureSettingsItem.BODY -> toggleBody(before, caps.bodyTracking)",
            ) &&
            countIn(activity, "CaptureToggles.PREFS_BODY") == 3 &&
            activity.contains(
                "CaptureSettingsItem.BODY -> caps.bodyTracking",
            )
    }
    check("body opt-in: sampler and native gates") {
        val sampler = read(
            "app/src/main/kotlin/app/linkpoint/" +
                "quest/xr/CaptureSampler.kt",
        )
        val loop = read(
            "app/src/main/kotlin/app/linkpoint/" +
                "quest/xr/FrameLoop.kt",
        )
        val cpp = read("app/src/main/cpp/xr_sample.cpp")
        val jni = read("app/src/main/cpp/xr_sample_jni.cpp")
        loop.contains("captureBody = toggles.body") &&
            sampler.contains("if (!captureBody) return null") &&
            sampler.contains(
                "nativeSample.sample(displayTimeNs, captureEye, captureHands, captureBody)",
            ) &&
            cpp.contains("sample_body && g_sample.body_created") &&
            jni.contains("sample_body == JNI_TRUE")
    }
    check("body opt-in: indicator fourth slot") {
        val all = planCaptureIndicator(
            head, identity, true, true,
            handLive = true, bodyLive = true,
        )!!
        val alone = planCaptureIndicator(
            head, identity, false, false, bodyLive = true,
        )!!.dots[0]
        all.dots.map { it.kind } == listOf(
            CaptureIndicatorKind.EYE,
            CaptureIndicatorKind.FACE,
            CaptureIndicatorKind.HAND,
            CaptureIndicatorKind.BODY,
        ) && all.describe() ==
            "Eye live · Face live · Hands live · Body live" &&
            abs(
                (all.dots[3].center.x - all.dots[0].center.x) -
                    0.09f,
            ) < 1e-6f &&
            alone.center == all.dots[3].center &&
            !INDICATOR_BODY_APPEARANCE.color.contentEquals(
                INDICATOR_HAND_APPEARANCE.color,
            )
    }
    check("body opt-in: live needs tracked torso") {
        val loop = read(
            "app/src/main/kotlin/app/linkpoint/" +
                "quest/xr/FrameLoop.kt",
        )
        val scene = read(
            "app/src/main/kotlin/app/linkpoint/" +
                "quest/render/SyncedWorldScene.kt",
        )
        bodyCaptureLive(
            frameWith(JointId.CHEST, Provenance.TRACKED), true,
        ) &&
            !bodyCaptureLive(
                frameWith(JointId.CHEST, Provenance.ESTIMATED),
                true,
            ) &&
            !bodyCaptureLive(
                frameWith(JointId.HEAD, Provenance.TRACKED), true,
            ) &&
            !bodyCaptureLive(
                frameWith(JointId.CHEST, Provenance.TRACKED),
                false,
            ) &&
            !bodyCaptureLive(null, true) &&
            loop.contains(
                "val bodyLive = bodyCaptureLive(solvedThisFrame, toggles.body)",
            ) &&
            scene.contains("indicatorBodyEntity") &&
            scene.contains("CaptureIndicatorKind.BODY")
    }
    lifecycleAudioPauseChecks(seed)
}
