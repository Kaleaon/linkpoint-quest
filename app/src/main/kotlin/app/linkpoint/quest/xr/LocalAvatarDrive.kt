package app.linkpoint.quest.xr

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.AvatarKinematics
import app.linkpoint.core.tracking.CaptureToggles
import app.linkpoint.core.tracking.FaceDrive
import app.linkpoint.core.tracking.JointId
import app.linkpoint.core.tracking.Provenance
import app.linkpoint.core.tracking.pitchQuat
import app.linkpoint.core.tracking.weakestOf
import app.linkpoint.core.tracking.yawQuat

/**
 * The M3 local avatar drive (docs/M3-LOCAL-DRIVE.md): the solved
 * frame becomes the wearer's own Bento avatar — the pose other
 * residents see in a mirror / self view, and the pose the world
 * scene will draw the local avatar with once avatar mesh
 * rendering lands (the mesh is a later chunk; this chunk is the
 * drive mapping + the frame-loop wiring that keeps it current).
 *
 * Pure Kotlin, no Android imports. The drive is a stateless
 * function over one [SolvedFrame]: the frame loop calls it after
 * every good sample and keeps the latest driven pose in
 * `FrameLoop.lastDriven` for the scene and the status line.
 *
 * A Bento rig consumes *parent-relative* bone rotations, while a
 * [TrackedPose] carries *absolute* (avatar-local) joint rotations
 * — so every driven bone is the parent's absolute rotation
 * inverted onto the joint's: `parent⁻¹ * joint`. The pelvis is
 * the root, so its bone rotation is its absolute rotation and
 * its position is the avatar root the scene places the avatar
 * with. A bone whose joint — or whose parent — is absent from
 * the pose is omitted, never filled here: the caller fills the
 * pose first (`fillMissing`) when it wants a complete skeleton.
 *
 * Provenance (docs/TRACKING.md — never upgraded): a bone's
 * rotation is derived from two absolute rotations, so it carries
 * the weaker of the joint's and the parent's provenance. The eye
 * bones carry TRACKED when a gaze sample drove them and DEFAULT
 * (identity, head-gaze) when there was no gaze — the eyes are
 * never faked.
 *
 * Gaze (docs/EYE-TRACKING.md): the eye bones rotate from the
 * solved gaze yaw/pitch, re-clamped here to natural eye rotation
 * (±25° yaw, ±15° pitch) so no caller can over-rotate an eye
 * even if a future feed skips the sampler's clamp. The gaze is
 * already in head space, so the eye rotation is head-relative
 * by construction: yaw about +Z, then pitch about +Y.
 *
 * Fingers pass through from the solved hand poses: both mappers
 * emit per-joint *bend* rotations (relative, what a Bento rig
 * consumes), so the drive carries them under their Bento names
 * unchanged, provenance intact. The hand's wrist is the same
 * joint the arm chain already drives — the arm chain owns the
 * wrist bone; the hand pose's wrist orientation is not driven
 * twice.
 *
 * The face rides the same call (docs/M5-FACE-DRIVE.md): when
 * the frame loop hands the latest face frame, [FaceDrive]
 * maps it into the Bento facial bones (blink joins the eye-bone
 * drive here — the lid bones rotate from the same face frame
 * that drives the gaze eye bones) and they merge into the bone
 * map, provenance TRACKED. No face frame — or a frame the drive
 * refuses (invalid, audio, DEFAULT) — drives no face bones:
 * the face stays neutral, never guessed. The face bones flow
 * through [AvatarPoseBridge] onto the rig like any other bone,
 * so the skinned system body moves with them.
 *
 * A joint, parent, or finger rotation that names no rotation —
 * zero or under the step-543 norm floor, or non-finite — omits
 * its bone, exactly like an absent joint (M6 step 547,
 * docs/M6-LOCAL-DRIVE-QUAT.md): the trunk's `normalizedQuat`
 * mapped those to an invented identity (and a huge finite entry
 * overflowed its Float norm to a zero quaternion), driven at the
 * joint's own provenance. Non-unit rotations are normalised in
 * Double through the shared step-543 normaliser. A non-finite
 * gaze likewise drives no eye: identity, DEFAULT, not tracked —
 * the head-gaze fallback, never a faked tracked eye. A
 * non-finite pelvis position places no root.
 *
 * The toggles (docs/M5-CAPTURE-TOGGLE.md) gate the two capture
 * outputs here: the eye bones drive only when [CaptureToggles.eyeBones]
 * is on (off = identity eyes, DEFAULT provenance — the head-gaze
 * fallback, eyes neutral), and the face bones merge only when
 * [CaptureToggles.face] is on (off = no face bones at all, the
 * face stays neutral). The LookAt toggle does not change this
 * call — LookAt is grid egress, not a local bone. The default
 * [CaptureToggles.ALL_ON] keeps the old behaviour for callers
 * that predate the toggle; the frame loop passes the wearer's
 * effective toggles.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One driven bone: its parent-relative rotation + how it was determined. */
data class BoneDrive(val rotation: Quat, val provenance: Provenance) {
    /**
     * Pose data is never logged or reported
     * (docs/TRACKING.md, treated like
     * credentials), so the generated
     * toString — which printed the driven
     * rotation verbatim, and rides inside
     * every LocalAvatarPose word — is
     * overridden. The rotation stands
     * redacted; the provenance stays. The
     * fields themselves are untouched.
     */
    override fun toString(): String =
        "BoneDrive(rotation=<redacted>, provenance=$provenance)"
}

/**
 * One driven local avatar: the Bento bone map the scene draws
 * with, the avatar root (pelvis) placement, and whether the
 * eyes are really tracking this frame.
 */
data class LocalAvatarPose(
    /** Bento bone name → driven rotation. Absent bones are not driven. */
    val bones: Map<String, BoneDrive>,
    /** Pelvis position (avatar-local), null when the pose has no pelvis. */
    val rootPosition: Vec3?,
    /** Pelvis absolute rotation, null when the pose has no pelvis. */
    val rootRotation: Quat?,
    /** True when a gaze sample drove the eye bones; false is head-gaze (eyes identity). */
    val eyesTracked: Boolean,
    /** True when a face frame drove facial bones this drive; false is a neutral face. */
    val faceDriven: Boolean,
    /** The solved frame's timestamp — the drive is dated by its input. */
    val drivenAtNs: Long,
) {
    /**
     * Pose data is never logged or reported
     * (docs/TRACKING.md, treated like
     * credentials), so the generated
     * toString — which printed the bone map
     * and the pelvis placement verbatim —
     * is overridden. The bones and root
     * transform stand redacted; the live
     * flags and timestamp stay. The fields
     * themselves are untouched.
     */
    override fun toString(): String =
        "LocalAvatarPose(bones=<redacted>, " +
            "rootPosition=<redacted>, rootRotation=<redacted>, " +
            "eyesTracked=$eyesTracked, faceDriven=$faceDriven, " +
            "drivenAtNs=$drivenAtNs)"

    fun bone(name: String): BoneDrive? = bones[name]

    /** Bones in the map — the count the status line reports. */
    val bonesDriven: Int get() = bones.size
}

/**
 * How long a driven pose may stand without a fresh solved
 * frame before it expires (M6 step 841,
 * docs/M6-DRIVEN-POSE-EXPIRY.md). The drive only runs on a
 * solved frame, so a capture feed that fails for good used
 * to leave the local avatar frozen mid-pose forever — eyes
 * still claiming tracked, the status line still counting
 * its bones. Half a second matches the face frame's, the
 * object drag's and the panel pointer's windows: brief
 * dropouts keep the pose, a lost feed clears it.
 */
const val DRIVEN_POSE_MAX_SAMPLE_GAP_NS: Long = 500_000_000L

/**
 * True when [pose] is older than
 * [DRIVEN_POSE_MAX_SAMPLE_GAP_NS] at [nowNs] (M6 step 841),
 * or when the clock ran backwards and its age cannot be
 * known. No pose standing is never expired. The pose is
 * dated by its solved frame ([LocalAvatarPose.drivenAtNs]),
 * so a drive that keeps failing on fresh samples expires
 * the same way a dead capture feed does.
 */
fun drivenPoseExpired(pose: LocalAvatarPose?, nowNs: Long): Boolean {
    if (pose == null) return false
    val ageNs = nowNs - pose.drivenAtNs
    return ageNs !in 0..DRIVEN_POSE_MAX_SAMPLE_GAP_NS
}

object LocalAvatarDrive {

    /** The Bento eye bones (docs/EYE-TRACKING.md). */
    const val EYE_LEFT_BONE = "mEyeLeft"
    const val EYE_RIGHT_BONE = "mEyeRight"

    /**
     * The Bento parent of each joint lives in one canonical copy:
     * [AvatarKinematics.BENTO_PARENT]. The pelvis has no parent —
     * it is the avatar root. Every other joint's bone rotation is
     * its parent's absolute rotation inverted onto its own.
     */
    private val PARENT: Map<JointId, JointId> = AvatarKinematics.BENTO_PARENT

    /**
     * [rotation] as a unit quaternion, or null when it names no
     * rotation (zero / under-floor / non-finite — step 547).
     * The shared step-543 normaliser works in Double, so a huge
     * finite entry normalises instead of overflowing a Float
     * norm to infinity and collapsing to a zero quaternion.
     */
    private fun usableRotation(rotation: Quat): Quat? =
        normalizedPanelQuat(
            doubleArrayOf(
                rotation.x.toDouble(), rotation.y.toDouble(),
                rotation.z.toDouble(), rotation.w.toDouble(),
            ),
        )

    /**
     * Drive [frame] into Bento bones, plus the face frame's
     * facial bones when [face] is given (docs/M5-FACE-DRIVE.md)
     * and the toggles allow it (docs/M5-CAPTURE-TOGGLE.md).
     * Never throws for a well-formed frame — an empty pose drives
     * only the (identity) eyes — but the frame loop still guards
     * the call, because a drive failure must never fail a frame.
     */
    fun drive(
        frame: SolvedFrame,
        face: FaceFrame? = null,
        toggles: CaptureToggles = CaptureToggles.ALL_ON,
    ): LocalAvatarPose {
        val joints = frame.pose.joints
        val bones = mutableMapOf<String, BoneDrive>()

        val pelvis = joints[JointId.PELVIS]
        val pelvisRotation = pelvis?.let { usableRotation(it.rotation) }
        if (pelvis != null && pelvisRotation != null) {
            bones[JointId.PELVIS.bentoName] =
                BoneDrive(pelvisRotation, pelvis.provenance)
        }
        for ((id, parentId) in PARENT) {
            val joint = joints[id] ?: continue
            val parent = joints[parentId] ?: continue
            val jointRotation = usableRotation(joint.rotation) ?: continue
            val parentRotation = usableRotation(parent.rotation) ?: continue
            val relative = usableRotation(parentRotation.inverse() * jointRotation)
                ?: continue
            bones[id.bentoName] = BoneDrive(
                relative,
                weakestOf(joint.provenance, parent.provenance),
            )
        }

        // The gaze eye bones (docs/EYE-TRACKING.md), gated by the
        // eye-bones toggle (docs/M5-CAPTURE-TOGGLE.md): off is the
        // head-gaze fallback — identity eyes, DEFAULT provenance —
        // never a driven eye from a sample the wearer did not
        // opt into. The clamp still applies when on, so no caller
        // can over-rotate an eye even if a future feed skips the
        // sampler's clamp.
        val gaze = frame.gaze?.takeIf { it.yaw.isFinite() && it.pitch.isFinite() }
        val eyesTracked = gaze != null && toggles.eyeBones
        val eyeRotation = if (gaze != null && toggles.eyeBones) {
            val yaw = gaze.yaw.coerceIn(-GAZE_MAX_YAW_RAD, GAZE_MAX_YAW_RAD)
            val pitch = gaze.pitch.coerceIn(-GAZE_MAX_PITCH_RAD, GAZE_MAX_PITCH_RAD)
            usableRotation(yawQuat(yaw) * pitchQuat(pitch)) ?: Quat.IDENTITY
        } else {
            Quat.IDENTITY
        }
        val eyeProvenance = if (eyesTracked) Provenance.TRACKED else Provenance.DEFAULT
        bones[EYE_LEFT_BONE] = BoneDrive(eyeRotation, eyeProvenance)
        bones[EYE_RIGHT_BONE] = BoneDrive(eyeRotation, eyeProvenance)

        for (hand in listOfNotNull(frame.pose.leftHand, frame.pose.rightHand)) {
            for ((fingerBone, pose) in hand.fingers) {
                val bend = usableRotation(pose.rotation) ?: continue
                bones[fingerBone.bentoName(hand.side)] =
                    BoneDrive(bend, pose.provenance)
            }
        }

        // The face: the latest face frame's facial bones merge
        // into the same map — a refused frame drives nothing, so
        // the face stays neutral — and only when the face toggle
        // is on (docs/M5-CAPTURE-TOGGLE.md): off drives no face
        // bones at all, whatever frame the loop hands in. Face
        // bone names never collide with body bones.
        val faceBones = if (face != null && toggles.face) {
            FaceDrive.driveFace(face.weights, face.confidences)
        } else {
            emptyMap()
        }
        bones.putAll(faceBones)

        return LocalAvatarPose(
            bones = bones,
            rootPosition = pelvis?.position?.takeIf {
                it.x.isFinite() && it.y.isFinite() && it.z.isFinite()
            },
            rootRotation = pelvisRotation,
            eyesTracked = eyesTracked,
            faceDriven = faceBones.isNotEmpty(),
            drivenAtNs = frame.sampledAtNs,
        )
    }
}
