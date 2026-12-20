package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.Finger
import app.linkpoint.core.tracking.FingerBone
import app.linkpoint.core.tracking.HandPose
import app.linkpoint.core.tracking.HandSide
import app.linkpoint.core.tracking.JointId
import app.linkpoint.core.tracking.JointPose
import app.linkpoint.core.tracking.Provenance
import app.linkpoint.core.tracking.TrackedPose
import app.linkpoint.core.tracking.quatAngleBetween
import app.linkpoint.core.tracking.yawQuat
import app.linkpoint.quest.xr.GazePose
import app.linkpoint.quest.xr.LocalAvatarDrive
import app.linkpoint.quest.xr.SolvedFrame
import java.io.File
import kotlin.math.PI

/**
 * ProbeHarness section 601 (M6 step 547)
 * lives in its own file, like sections
 * 332-600. UNVERIFIED-ON-DEVICE.
 *
 * LocalAvatarDrive fed every joint,
 * parent, and finger rotation through
 * the trunk's normalizedQuat: a zero or
 * non-finite rotation became an invented
 * identity driven at the joint's own
 * provenance, a huge finite entry
 * overflowed the Float norm and
 * collapsed to a zero quaternion, and a
 * non-finite gaze still claimed tracked
 * eyes. Degenerate rotations now omit
 * their bone, non-unit rotations
 * normalise in Double, and a non-finite
 * gaze is the head-gaze fallback. Docs:
 * docs/M6-LOCAL-DRIVE-QUAT.md.
 */
internal fun localDriveQuatChecks(
    seed: File,
) {
    // --- 601. M6, local drive
    // quaternion, step 547
    // (docs/M6-LOCAL-DRIVE-QUAT.md).
    fun joint(
        rot: Quat,
        pos: Vec3 = Vec3(0f, 0f, 0.9f),
    ) = JointPose(pos, rot, Provenance.TRACKED)
    fun frame(
        joints: Map<JointId, JointPose>,
        gaze: GazePose? = null,
        leftHand: HandPose? = null,
    ) = SolvedFrame(
        TrackedPose(1_000_000_000L, joints, leftHand, null),
        gaze, 1_000_000_000L,
    )
    val zero = Quat(0f, 0f, 0f, 0f)
    check("a zero pelvis rotation drives no pelvis bone or root rotation") {
        val driven = LocalAvatarDrive.drive(
            frame(mapOf(JointId.PELVIS to joint(zero))),
        )
        val identity = LocalAvatarDrive.drive(
            frame(mapOf(JointId.PELVIS to joint(Quat.IDENTITY))),
        )
        driven.bone("mPelvis") == null && driven.rootRotation == null &&
            driven.rootPosition == Vec3(0f, 0f, 0.9f) &&
            identity.bone("mPelvis")?.rotation == Quat.IDENTITY &&
            identity.rootRotation == Quat.IDENTITY
    }
    check("an under-floor or non-finite joint rotation omits the bone") {
        fun headDriven(rot: Quat) = LocalAvatarDrive.drive(
            frame(
                mapOf(
                    JointId.NECK to joint(Quat.IDENTITY),
                    JointId.HEAD to joint(rot),
                ),
            ),
        ).bone("mHead")
        headDriven(Quat(0f, 0f, 0f, 5e-7f)) == null &&
            headDriven(Quat(0f, 0f, 0f, Float.NaN)) == null &&
            headDriven(Quat(0f, 0f, Float.POSITIVE_INFINITY, 1f)) == null &&
            headDriven(Quat.IDENTITY) != null
    }
    check("a degenerate parent rotation omits the child bone") {
        val driven = LocalAvatarDrive.drive(
            frame(
                mapOf(
                    JointId.NECK to joint(zero),
                    JointId.HEAD to joint(yawQuat((PI / 2).toFloat())),
                ),
            ),
        )
        driven.bone("mHead") == null
    }
    check("scaled joint rotations drive as the unit rotations do") {
        val driven = LocalAvatarDrive.drive(
            frame(
                mapOf(
                    JointId.PELVIS to joint(Quat(0f, 0f, 0f, 2f)),
                    JointId.TORSO to joint(Quat(0f, 0f, 0f, 0.25f)),
                    JointId.NECK to joint(Quat.IDENTITY),
                    JointId.HEAD to joint(
                        Quat(0f, 0f, 2.1213203f, 2.1213203f),
                    ),
                ),
            ),
        )
        driven.bone("mPelvis")?.rotation == Quat.IDENTITY &&
            driven.bone("mTorso")?.rotation == Quat.IDENTITY &&
            quatAngleBetween(
                driven.bone("mHead")!!.rotation,
                yawQuat((PI / 2).toFloat()),
            ) < 1e-3f
    }
    check("a huge finite joint rotation drives without overflowing") {
        val driven = LocalAvatarDrive.drive(
            frame(
                mapOf(
                    JointId.PELVIS to joint(Quat(0f, 0f, 0f, 1e30f)),
                    JointId.NECK to joint(Quat.IDENTITY),
                    JointId.HEAD to joint(Quat(0f, 0f, 1e30f, 1e30f)),
                ),
            ),
        )
        driven.bone("mPelvis")?.rotation == Quat.IDENTITY &&
            driven.rootRotation == Quat.IDENTITY &&
            quatAngleBetween(
                driven.bone("mHead")!!.rotation,
                yawQuat((PI / 2).toFloat()),
            ) < 1e-3f
    }
    check("a non-finite gaze is the head-gaze fallback, never tracked") {
        fun eyes(gaze: GazePose) =
            LocalAvatarDrive.drive(frame(emptyMap(), gaze))
        val nan = eyes(GazePose(Float.NaN, 0f))
        val inf = eyes(GazePose(0f, Float.POSITIVE_INFINITY))
        val finite = eyes(GazePose(0.1f, 0.05f))
        !nan.eyesTracked && !inf.eyesTracked &&
            nan.bone("mEyeLeft")?.rotation == Quat.IDENTITY &&
            nan.bone("mEyeLeft")?.provenance == Provenance.DEFAULT &&
            inf.bone("mEyeRight")?.provenance == Provenance.DEFAULT &&
            finite.eyesTracked &&
            finite.bone("mEyeLeft")?.provenance == Provenance.TRACKED
    }
    check("a degenerate finger bend is omitted, a scaled bend drives") {
        val hand = HandPose(
            HandSide.LEFT,
            joint(Quat.IDENTITY),
            mapOf(
                FingerBone(Finger.INDEX, 1) to joint(zero),
                FingerBone(Finger.INDEX, 2) to joint(Quat(0f, 0f, 0f, 2f)),
            ),
        )
        val driven = LocalAvatarDrive.drive(frame(emptyMap(), leftHand = hand))
        driven.bone("mHandIndex1Left") == null &&
            driven.bone("mHandIndex2Left")?.rotation == Quat.IDENTITY &&
            driven.bone("mHandIndex2Left")?.provenance == Provenance.TRACKED
    }
    check("a non-finite pelvis position places no root") {
        val driven = LocalAvatarDrive.drive(
            frame(
                mapOf(
                    JointId.PELVIS to joint(
                        Quat.IDENTITY, Vec3(Float.NaN, 0f, 0.9f),
                    ),
                ),
            ),
        )
        val empty = LocalAvatarDrive.drive(frame(emptyMap()))
        driven.rootPosition == null &&
            driven.bone("mPelvis")?.rotation == Quat.IDENTITY &&
            empty.bonesDriven == 2 && empty.rootPosition == null &&
            empty.rootRotation == null
    }
}
