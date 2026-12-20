package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.CapabilityState
import app.linkpoint.core.tracking.JointId
import app.linkpoint.core.tracking.JointPose
import app.linkpoint.core.tracking.PoseCalibration
import app.linkpoint.core.tracking.Provenance
import app.linkpoint.core.tracking.TrackedPose
import app.linkpoint.core.xr.XrCameraRig
import app.linkpoint.core.xr.XrProbeResult
import app.linkpoint.quest.xr.CaptureIndicatorDot
import app.linkpoint.quest.xr.CaptureIndicatorKind
import app.linkpoint.quest.xr.CaptureIndicatorPlan
import app.linkpoint.quest.xr.CaptureSettingsState
import app.linkpoint.quest.xr.EyeTrackingCapability
import app.linkpoint.quest.xr.GazePose
import app.linkpoint.quest.xr.LocomotionIntent
import app.linkpoint.quest.xr.LoginFormHover
import app.linkpoint.quest.xr.PanelClick
import app.linkpoint.quest.xr.PanelLaser
import app.linkpoint.quest.xr.PanelLaserPlan
import app.linkpoint.quest.xr.PanelPointerHand
import app.linkpoint.quest.xr.PanelPointerState
import app.linkpoint.quest.xr.PanelRayHit
import app.linkpoint.quest.xr.QuestProbeReport
import app.linkpoint.quest.xr.RigPlacement
import app.linkpoint.quest.xr.SolvedFrame
import app.linkpoint.quest.xr.StereoHeadPose
import app.linkpoint.quest.xr.TouchHand
import app.linkpoint.quest.xr.XrBodyJointSample
import app.linkpoint.quest.xr.XrBodySample
import app.linkpoint.quest.xr.XrControllerSample
import app.linkpoint.quest.xr.XrFrameKind
import app.linkpoint.quest.xr.XrFrameView
import app.linkpoint.quest.xr.XrFrameViewsFacts
import app.linkpoint.quest.xr.XrHandJointSample
import app.linkpoint.quest.xr.XrHandSample
import app.linkpoint.quest.xr.XrSampleFacts
import app.linkpoint.quest.xr.XrSampleKind
import app.linkpoint.quest.xr.XrSamplePose
import java.io.File

/**
 * ProbeHarness section 572 (M6 step 518)
 * lives in its own file, like sections
 * 332-571. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-517 redacted the login,
 * capture, keyboard, conversation,
 * stored-log, script-dialog, friendship,
 * teleport, offer, group, classified,
 * membership, title, group-search,
 * profile, search, notes, notecard,
 * inventory, landmark, history,
 * saved-account, radar, mute-list,
 * object-inspect, pay, transactions,
 * objects, parcel, estate, media, wear,
 * outfit, animation, gesture, worn-mesh,
 * attachment-texture and render-plan
 * types. The xr / scene-draw types still
 * exposed their values: the solved
 * frame's pose and gaze, the capture
 * settings' calibration yaw and status,
 * the indicator dots' centres, the panel
 * hit / click UVs and laser endpoints,
 * the controller / hand / body sample
 * whole, the head pose's FOV angles, the
 * located views, the stick axes and yaw
 * offset, the rig's region position, and
 * the probe report's headset identity.
 * All now stand redacted; the fields
 * still carry the real values. No check
 * claims a frame was drawn on a headset.
 * Docs: docs/M6-XR-SCENE-SECRET-TOSTRING.md.
 */
internal fun xrSceneSecretToStringChecks(
    seed: File,
) {
    // --- 572. M6, xr / scene-draw secret
    // toString, step 518
    // (docs/M6-XR-SCENE-SECRET-TOSTRING.md).
    val secret = Vec3(518.25f, 518.5f, 518.75f)
    val secretQuat = Quat(0.51825f, 0f, 0f, 1f)
    val solved = SolvedFrame(
        pose = TrackedPose(
            timestampNanos = 518L,
            joints = mapOf(
                JointId.HEAD to JointPose(
                    secret, secretQuat,
                    Provenance.TRACKED,
                ),
            ),
        ),
        gaze = GazePose(0.51825f, 0.5185f),
        sampledAtNs = 518L,
    )
    check("solved frame word hides pose and gaze") {
        val word = solved.toString()
        !word.contains("518.25") &&
            word.contains("pose=<redacted:1>") &&
            word.contains("gaze=<redacted:true>") &&
            word.contains("sampledAtNs=518") &&
            solved.pose.joints.size == 1 &&
            solved.gaze?.yaw == 0.51825f
    }
    val settings = CaptureSettingsState(
        eyeCapability = CapabilityState.PRESENT,
        calibration = PoseCalibration(0.51825f),
        hover = LoginFormHover(0.51825f, 0.5185f),
        status = "secret status word",
        statusError = true,
    )
    check("capture settings word hides yaw and status") {
        val word = settings.toString()
        !word.contains("secret") &&
            !word.contains("0.51825") &&
            word.contains("calibration=<redacted>") &&
            word.contains("hover=<redacted:true>") &&
            word.contains("status=<redacted>") &&
            word.contains("statusError=true") &&
            settings.status == "secret status word"
    }
    val dot = CaptureIndicatorDot(
        center = secret,
        rotation = secretQuat,
        scale = secret,
        kind = CaptureIndicatorKind.EYE,
    )
    val indicator = CaptureIndicatorPlan(listOf(dot))
    check("indicator words hide dot centres") {
        !dot.toString().contains("518.25") &&
            dot.toString().contains("kind=EYE") &&
            indicator.toString() ==
            "CaptureIndicatorPlan(dots=<redacted:1>, " +
            "headQuatNorm=<redacted>)" &&
            indicator.dots.single() == dot
    }
    val hit = PanelRayHit(0.51825f, 0.5185f, 1.518f, secret)
    val click = PanelClick(
        0.51825f, 0.5185f, PanelPointerHand.RIGHT, 518L,
    )
    val laser = PanelLaser(secret, secret)
    val pointer = PanelPointerState(
        hovering = true,
        hand = PanelPointerHand.RIGHT,
        hit = hit,
        laser = laser,
        lastClick = click,
        clicks = 3,
        sampledAtNs = 518L,
    )
    val laserPlan = PanelLaserPlan(secret, secretQuat, secret)
    check("panel pointer words hide hit and laser") {
        val words = listOf(
            hit, click, laser, pointer, laserPlan,
        ).toString()
        !words.contains("518.25") &&
            !words.contains("0.51825") &&
            hit.toString().contains("point=<redacted>") &&
            click.toString().contains("hand=RIGHT") &&
            pointer.toString()
                .contains("hit=<redacted:true>") &&
            pointer.toString().contains("clicks=3") &&
            pointer.hit == hit
    }
    val controller = XrControllerSample(
        grip = XrSamplePose(
            doubleArrayOf(518.25, 0.0, 0.0),
            doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            true,
        ),
        aim = XrSamplePose.INVALID,
        trigger = 0.51825f,
        gripValue = 0.5185f,
        thumbstickX = 0.51875f,
        thumbstickY = -0.51825f,
        buttons = 5,
    )
    check("controller word hides floats and axes") {
        val word = controller.toString()
        !word.contains("0.51825") &&
            word.contains("trigger=<redacted>") &&
            word.contains("thumbstickX=<redacted>") &&
            word.contains("buttons=5") &&
            controller.trigger == 0.51825f
    }
    val hand = XrHandSample(
        valid = true,
        joints = listOf(
            XrHandJointSample(
                doubleArrayOf(518.25, 0.0, 0.0),
                true, true,
            ),
        ),
        wristOrientation = doubleArrayOf(0.51825, 0.0, 0.0, 1.0),
        wristOrientationValid = true,
    )
    val body = XrBodySample(
        valid = true,
        joints = mapOf(
            JointId.PELVIS to XrBodyJointSample(
                doubleArrayOf(518.25, 0.0, 0.0),
                doubleArrayOf(0.0, 0.0, 0.0, 1.0),
                true,
            ),
        ),
    )
    check("hand and body words hide joints whole") {
        hand.toString().contains("joints=<redacted:1>") &&
            hand.toString().contains("valid=true") &&
            body.toString() ==
            "XrBodySample(valid=true, joints=<redacted:1>)" &&
            hand.joints.size == 1 && body.joints.size == 1
    }
    val facts = XrSampleFacts(
        kind = XrSampleKind.OK,
        reason = "secret reason word",
        xrResult = 0,
        timestampNs = 518L,
        gaze = controller.grip,
        leftController = controller,
        rightController = controller,
        leftHand = hand,
        rightHand = hand,
        body = body,
    )
    check("sample facts word hides sample whole") {
        val word = facts.toString()
        !word.contains("secret") &&
            !word.contains("0.51825") &&
            word.contains("kind=OK") &&
            word.contains("reason=<redacted>") &&
            word.contains("body=<redacted>") &&
            facts.leftController == controller
    }
    val fov = XrCameraRig.XrFov(
        -0.51825, 0.51825, 0.5185, -0.5185,
    )
    val headPose = StereoHeadPose(
        position = doubleArrayOf(518.25, 0.0, 0.0),
        orientation = doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        leftFov = fov,
        rightFov = fov,
        predictedDisplayTimeNs = 518L,
    )
    check("head pose word hides pose and FOV") {
        val word = headPose.toString()
        !word.contains("0.51825") &&
            word.contains("leftFov=<redacted>") &&
            word.contains("leftEyePose=<redacted:false>") &&
            word.contains("predictedDisplayTimeNs=518") &&
            headPose.leftFov == fov
    }
    val view = XrFrameView(
        position = doubleArrayOf(518.25, 0.0, 0.0),
        orientation = doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        fov = fov,
        positionValid = true,
        orientationValid = true,
    )
    val views = XrFrameViewsFacts(
        kind = XrFrameKind.OK,
        headPosition = doubleArrayOf(518.25, 0.0, 0.0),
        headOrientation = doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        headPositionValid = true,
        headOrientationValid = true,
        views = listOf(view, view),
        reason = "secret reason word",
        xrResult = 0,
    )
    check("located view words hide pose and FOV") {
        val words = listOf(view, views).toString()
        !words.contains("secret") &&
            !words.contains("0.51825") &&
            view.toString().contains("fov=<redacted>") &&
            views.toString().contains("views=<redacted:2>") &&
            views.views.size == 2
    }
    val touch = TouchHand(0.51825f, -0.5185f, 5)
    val intent = LocomotionIntent(
        controlFlags = 518L,
        yawOffsetRadians = 0.51825f,
        flying = true,
        jumpPressed = false,
        moveMagnitude = 0.5185f,
        sampledAtNs = 518L,
    )
    check("touch and intent words hide axes and yaw") {
        val words = listOf(touch, intent).toString()
        !words.contains("0.51825") &&
            touch.toString().contains("buttons=5") &&
            intent.toString()
                .contains("yawOffsetRadians=<redacted>") &&
            intent.toString().contains("flying=true") &&
            intent.yawOffsetRadians == 0.51825f
    }
    val rig = RigPlacement(secret, 0.51825f)
    check("rig placement word hides region position") {
        val word = rig.toString()
        !word.contains("518.25") &&
            word == "RigPlacement(" +
            "avatarPosition=<redacted>, " +
            "frameOffsetRadians=<redacted>)" &&
            rig.avatarPosition == secret
    }
    val report = QuestProbeReport(
        headsetModel = "Secret Headset 518",
        manufacturer = "Secret Maker",
        runtime = XrProbeResult.Present("Secret Runtime"),
        eyeTracking = EyeTrackingCapability.PRESENT,
        eyeTrackingDetail = "secret detail word",
    )
    check("probe report word hides headset identity") {
        val word = report.toString()
        !word.contains("Secret") &&
            !word.contains("secret") &&
            word.contains("headsetModel=<redacted>") &&
            word.contains("eyeTracking=PRESENT") &&
            report.headsetModel == "Secret Headset 518"
    }
    check("a list of the words hides every value") {
        val word = listOf(
            solved, settings, dot, indicator, hit, click,
            laser, pointer, laserPlan, controller, hand,
            body, facts, headPose, view, views, touch,
            intent, rig, report,
        ).toString()
        !word.contains("secret") &&
            !word.contains("Secret") &&
            !word.contains("518.25") &&
            !word.contains("0.51825")
    }
    check("all twenty words are overridden") {
        val base = "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/"
        fun overrides(path: String): Int =
            File(seed, path).readText()
                .split("override fun toString").size - 1
        // CaptureSampler also carries GazePose's
        // step-495 override; TouchLocomotion also
        // carries TouchState's step-524 override.
        overrides(base + "CaptureSampler.kt") == 2 &&
            overrides(base + "CaptureSettings.kt") == 1 &&
            overrides(base + "CaptureIndicator.kt") == 2 &&
            overrides(base + "PanelPointer.kt") == 5 &&
            overrides(base + "NativeXrSample.kt") == 8 &&
            overrides(base + "StereoFrame.kt") == 4 &&
            overrides(base + "NativeXrFrame.kt") == 6 &&
            overrides(base + "TouchLocomotion.kt") == 3 &&
            overrides(base + "VrRigPlacement.kt") == 1 &&
            overrides(base + "QuestProbe.kt") == 1
    }
}
