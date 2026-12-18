package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.HandPose
import app.linkpoint.core.tracking.HandSide
import app.linkpoint.core.tracking.JointId
import app.linkpoint.core.tracking.JointPose
import app.linkpoint.core.tracking.Provenance
import app.linkpoint.core.tracking.TrackedPose
import app.linkpoint.quest.xr.BoneDrive
import app.linkpoint.quest.xr.LocalAvatarPose
import java.io.File

/**
 * ProbeHarness section 550 (M6 step 496)
 * lives in its own file, like sections
 * 332-549. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-495 redacted the login,
 * crossing, region, form, gaze and face
 * types. The solved pose types were still
 * exposed: JointPose's generated toString
 * printed its position and rotation (and
 * TrackedPose / HandPose nest it), and
 * BoneDrive / LocalAvatarPose printed the
 * driven rotations and pelvis placement —
 * against docs/TRACKING.md: pose data is
 * never logged or reported, treated like
 * credentials. All three now stand
 * redacted. No check claims a capture ran.
 * Docs: docs/M6-POSE-SECRET-TOSTRING.md.
 */
internal fun poseSecretToStringChecks(seed: File) {
    // --- 550. M6, pose secret toString,
    // step 496
    // (docs/M6-POSE-SECRET-TOSTRING.md).
    val joint = JointPose(
        Vec3(0.31415f, -0.27182f, 1.41421f),
        Quat(0.11111f, 0.22222f, 0.33333f, 0.88888f),
        Provenance.TRACKED,
    )
    check("joint word hides the transform") {
        val word = joint.toString()
        listOf("0.31415", "0.27182", "1.41421", "0.11111", "0.88888")
            .none { word.contains(it) }
    }
    check("joint word stands redacted, provenance stays") {
        joint.toString() ==
            "JointPose(position=<redacted>, " +
            "rotation=<redacted>, provenance=TRACKED)"
    }
    check("joint values still reach their fields") {
        joint.position.x == 0.31415f &&
            joint.rotation.w == 0.88888f &&
            joint.provenance == Provenance.TRACKED
    }
    check("tracked pose word hides the nested joint") {
        val pose = TrackedPose(
            1_000_000_000L,
            mapOf(JointId.HEAD to joint),
        )
        !pose.toString().contains("0.31415") &&
            pose.toString().contains("position=<redacted>")
    }
    check("hand pose word hides the nested wrist") {
        val hand = HandPose(HandSide.LEFT, joint, emptyMap())
        !hand.toString().contains("1.41421") &&
            hand.toString().contains("rotation=<redacted>")
    }
    val bone = BoneDrive(
        Quat(0.16180f, 0.57721f, 0.70710f, 0.99999f),
        Provenance.IK_SOLVED,
    )
    check("bone word hides the rotation") {
        val word = bone.toString()
        listOf("0.16180", "0.57721", "0.99999")
            .none { word.contains(it) }
    }
    check("bone word stands redacted, provenance stays") {
        bone.toString() ==
            "BoneDrive(rotation=<redacted>, provenance=IK_SOLVED)"
    }
    check("bone value still reaches its field") {
        bone.rotation.x == 0.16180f
    }
    val driven = LocalAvatarPose(
        bones = mapOf("mHead" to bone),
        rootPosition = Vec3(0.12345f, 0.23456f, 0.98765f),
        rootRotation = Quat(0.13579f, 0.24680f, 0.35791f, 0.86420f),
        eyesTracked = true,
        faceDriven = false,
        drivenAtNs = 2_000_000_000L,
    )
    check("driven pose word hides bones and root") {
        val word = driven.toString()
        listOf("0.16180", "0.12345", "0.98765", "0.13579", "0.86420")
            .none { word.contains(it) }
    }
    check("driven pose word stands redacted, flags stay") {
        val word = driven.toString()
        word.contains("bones=<redacted>") &&
            word.contains("rootPosition=<redacted>") &&
            word.contains("eyesTracked=true") &&
            word.contains("drivenAtNs=2000000000")
    }
    check("driven values still reach their fields") {
        driven.bone("mHead") == bone &&
            driven.rootPosition?.z == 0.98765f &&
            driven.bonesDriven == 1
    }
    check("all three words are overridden in source") {
        val tracking = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/core/tracking/TrackingTypes.kt",
        ).readText()
        val drive = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/LocalAvatarDrive.kt",
        ).readText()
        tracking.contains("JointPose(position=<redacted>") &&
            drive.contains("BoneDrive(rotation=<redacted>") &&
            drive.contains("LocalAvatarPose(bones=<redacted>")
    }
}
