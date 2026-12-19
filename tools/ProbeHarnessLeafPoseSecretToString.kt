package app.linkpoint.quest.tools

import app.linkpoint.core.xr.XrCameraRig
import app.linkpoint.quest.xr.StereoEyeFrame
import app.linkpoint.quest.xr.StereoEyePose
import app.linkpoint.quest.xr.StereoFrame
import app.linkpoint.quest.xr.StereoViewport
import app.linkpoint.quest.xr.XrBodyJointSample
import app.linkpoint.quest.xr.XrFrameQuadLayer
import app.linkpoint.quest.xr.XrHandJointSample
import app.linkpoint.quest.xr.XrSamplePose
import java.io.File

/**
 * ProbeHarness section 586 (M6 step 532)
 * lives in its own file, like sections
 * 332-585. UNVERIFIED-ON-DEVICE.
 *
 * Step 518 redacted the capture parents
 * whole (controller / hand / body sample,
 * sample facts, head pose, located views)
 * but left the leaf pose words generated:
 * the gaze / grip / aim pose itself, one
 * hand joint, one body joint, one eye
 * pose, the eye frame and stereo frame,
 * and the panel quad layer whose pose is
 * placed in front of the wearer's head.
 * Docs: docs/M6-LEAF-POSE-SECRET-TOSTRING.md.
 */
internal fun leafPoseSecretToStringChecks(
    seed: File,
) {
    // --- 586. M6, leaf pose secret
    // toString, step 532
    // (docs/M6-LEAF-POSE-SECRET-TOSTRING.md).
    val pose = XrSamplePose(
        doubleArrayOf(532.25, 532.5, 532.75),
        doubleArrayOf(0.53225, 0.0, 0.0, 1.0),
        true,
    )
    check("sample pose word hides pose, valid stays") {
        val word = pose.toString()
        !word.contains("532.25") &&
            !word.contains("0.53225") &&
            word.contains("position=<redacted>") &&
            word.contains("orientation=<redacted>") &&
            word.contains("valid=true") &&
            pose.position[0] == 532.25 && pose.valid
    }
    val handJoint = XrHandJointSample(
        doubleArrayOf(532.25, 0.0, 0.0), true, false,
    )
    check("hand joint word hides position") {
        val word = handJoint.toString()
        !word.contains("532.25") &&
            word.contains("position=<redacted>") &&
            word.contains("positionValid=true") &&
            word.contains("orientationValid=false") &&
            handJoint.position[0] == 532.25
    }
    val bodyJoint = XrBodyJointSample(
        doubleArrayOf(532.25, 0.0, 0.0),
        doubleArrayOf(0.53225, 0.0, 0.0, 1.0),
        true,
    )
    check("body joint word hides pose") {
        val word = bodyJoint.toString()
        !word.contains("532.25") &&
            !word.contains("0.53225") &&
            word.contains("position=<redacted>") &&
            word.contains("valid=true") &&
            bodyJoint.orientation[0] == 0.53225
    }
    val eyePose = StereoEyePose(
        doubleArrayOf(532.25, 0.0, 0.0),
        doubleArrayOf(0.53225, 0.0, 0.0, 1.0),
    )
    check("eye pose word hides pose") {
        val word = eyePose.toString()
        !word.contains("532.25") &&
            word == "StereoEyePose(" +
            "position=<redacted>, " +
            "orientation=<redacted>)" &&
            eyePose.position[0] == 532.25
    }
    val eyeFrame = StereoEyeFrame(
        eye = XrCameraRig.XrEye.LEFT,
        view = XrCameraRig.EyeView(
            doubleArrayOf(532.25, 0.0, 0.0),
            doubleArrayOf(533.25, 0.0, 0.0),
            doubleArrayOf(0.0, 0.0, 1.0),
        ),
        projection = doubleArrayOf(0.53225),
        viewport = StereoViewport(0, 0, 532, 532),
    )
    check("eye frame word hides view, viewport stays") {
        val word = eyeFrame.toString()
        !word.contains("532.25") &&
            !word.contains("0.53225") &&
            word.contains("eye=LEFT") &&
            word.contains("view=<redacted>") &&
            word.contains("projection=<redacted>") &&
            word.contains("width=532") &&
            eyeFrame.view.eye[0] == 532.25
    }
    val frame = StereoFrame(eyeFrame, eyeFrame, 532L, 0.75)
    check("stereo frame word hides eyes, scale stays") {
        val word = frame.toString()
        !word.contains("532.25") &&
            word.contains("left=<redacted>") &&
            word.contains("right=<redacted>") &&
            word.contains("predictedDisplayTimeNs=532") &&
            word.contains("renderScale=0.75") &&
            frame.left == eyeFrame
    }
    val quad = XrFrameQuadLayer(
        imageIndex = 2,
        position = doubleArrayOf(532.25, 0.0, 0.0),
        orientation = doubleArrayOf(0.53225, 0.0, 0.0, 1.0),
        widthM = 0.9,
        heightM = 0.45,
    )
    check("quad layer word hides panel pose, size stays") {
        val word = quad.toString()
        !word.contains("532.25") &&
            !word.contains("0.53225") &&
            word.contains("imageIndex=2") &&
            word.contains("position=<redacted>") &&
            word.contains("widthM=0.9") &&
            quad.position[0] == 532.25
    }
    check("all seven overrides stand in source") {
        val base = "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/"
        fun overrides(path: String): Int =
            File(seed, path).readText()
                .split("override fun toString").size - 1
        // NativeXrSample: step 518's five plus
        // the three leaf poses. StereoFrame:
        // step 518's head pose plus eye pose /
        // eye frame / frame. NativeXrFrame:
        // steps 518/519's five plus the quad.
        overrides(base + "NativeXrSample.kt") == 8 &&
            overrides(base + "StereoFrame.kt") == 4 &&
            overrides(base + "NativeXrFrame.kt") == 6
    }
}
