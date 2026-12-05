package app.linkpoint.core.tracking

import app.linkpoint.core.scene.AvatarPose
import app.linkpoint.core.scene.AvatarRig
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3

/**
 * The driven pose as the trunk [AvatarPose] the mesh skinner
 * consumes (docs/M3-AVATAR-MESH.md): the bridge between the
 * quest shell's driven Bento bone map
 * (`LocalAvatarPose.bones`, parent-relative rotations) and the
 * trunk's [AvatarRig] skeleton + [AvatarBodyMesh] system body.
 *
 * Space: [AvatarRig] space — pelvis-relative, unscaled
 * (`REST_HEIGHT` 1.90 m), +X forward, +Y left, +Z up. The shape
 * scale does NOT live in the bone matrices: the palette is
 * identity at rest (the harness checks it), and the scene
 * applies the shape scale once, on the mesh entity transform.
 * That keeps the skinner's contract (`MeshSkinner.palette`:
 * jointWorld × inverseBind × bindShape) exact — the trunk's
 * inverse-bind matrices are authored in unscaled rig space.
 *
 * Pelvis placement: the live pelvis height rides on the
 * *standing* mesh pelvis height, plus the tracked crouch/stand
 * delta — the drive's root position is the live pelvis in shape
 * metres, so the delta is `(root.z - shape.pelvisHeight)` in
 * shape metres, converted to rig metres by the height scale.
 * Standing still, the delta is zero and the mesh feet sit on
 * the floor; crouching drops the pelvis by the tracked amount.
 * The horizontal pelvis offset passes through the same scale.
 *
 * Rotations compose straight onto the rig's parents: the drive's
 * parent table and the rig's agree on every driven joint
 * (pelvis, torso, chest, neck, head, collars, shoulders,
 * elbows, wrists, hips, knees, ankles). Joints the drive does
 * not carry (spine segments, skull, fingers' parents, face
 * bones, wings, tail, collision volumes) keep identity local
 * rotations at their rest offsets — never filled with a
 * rotation the tracker did not measure. The eye bones are
 * head-relative in the drive (docs/M3-LOCAL-DRIVE.md), so they
 * compose onto mHead like any other joint; the finger bends are
 * the per-joint bends `HandMapper` promises.
 *
 * Pure Kotlin, no Android imports. The scene
 * (`SyncedWorldScene`) owns the Filament entities; this file
 * only computes numbers.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
object AvatarPoseBridge {

    /**
     * The bridged pose, or null when the driven pose cannot be
     * anchored (no pelvis position, or no pelvis bone — the same
     * rule as the kinematics: an unanchorable pose draws
     * nothing, never a guessed body).
     */
    fun avatarPoseFromDriven(
        rotations: Map<String, Quat>,
        rootPosition: Vec3?,
        shape: AvatarShape = AvatarShape(),
    ): BridgedPose? {
        if (rootPosition == null) return null
        if ("mPelvis" !in rotations) return null
        val heightScale = shape.totalHeight / AvatarRig.REST_HEIGHT
        val standPelvisZ = AvatarRig.SOLE_TO_PELVIS
        val crouchDelta = (rootPosition.z - shape.pelvisHeight) / heightScale
        val pelvisPos = Vec3(
            rootPosition.x / heightScale,
            rootPosition.y / heightScale,
            standPelvisZ + crouchDelta,
        )
        val positions = Array(AvatarRig.JOINTS.size) { Vec3.ZERO }
        val rots = Array(AvatarRig.JOINTS.size) { Quat.IDENTITY }
        val matrices = Array(AvatarRig.JOINTS.size) { FloatArray(16) }
        for ((i, def) in AvatarRig.JOINTS.withIndex()) {
            val localRot = rotations[def.name]?.normalizedQuat() ?: Quat.IDENTITY
            val parentIdx = def.parent?.let { AvatarRig.JOINT_INDEX[it] }
            val pos: Vec3
            val rot: Quat
            if (parentIdx == null) {
                pos = pelvisPos
                rot = localRot
            } else {
                val pPos = positions[parentIdx]
                val pRot = rots[parentIdx]
                pos = pPos + pRot.rotate(def.pos)
                rot = (pRot * localRot).normalizedQuat()
            }
            positions[i] = pos
            rots[i] = rot
            composeTRS(pos, rot, matrices[i])
        }
        return BridgedPose(
            AvatarPose(heightScale, pelvisPos.z, positions, rots, matrices),
            heightScale,
        )
    }

    /** Column-major T * R (unit scale) — the same formula as [AvatarRig]'s internal composeTRS. */
    internal fun composeTRS(p: Vec3, q: Quat, out: FloatArray) {
        val xx = q.x * q.x; val yy = q.y * q.y; val zz = q.z * q.z
        val xy = q.x * q.y; val xz = q.x * q.z; val yz = q.y * q.z
        val wx = q.w * q.x; val wy = q.w * q.y; val wz = q.w * q.z
        out[0] = 1f - 2f * (yy + zz); out[1] = 2f * (xy + wz); out[2] = 2f * (xz - wy); out[3] = 0f
        out[4] = 2f * (xy - wz); out[5] = 1f - 2f * (xx + zz); out[6] = 2f * (yz + wx); out[7] = 0f
        out[8] = 2f * (xz + wy); out[9] = 2f * (yz - wx); out[10] = 1f - 2f * (xx + yy); out[11] = 0f
        out[12] = p.x; out[13] = p.y; out[14] = p.z; out[15] = 1f
    }
}

/** A driven pose in trunk rig space, with the shape scale the scene applies on the entity. */
data class BridgedPose(
    val pose: AvatarPose,
    /** Shape total height / [AvatarRig.REST_HEIGHT] — the entity-transform scale. */
    val heightScale: Float,
) {
    /** Head joint position in rig space (unscaled). */
    val headPosition: Vec3 get() = pose.jointPosition("mHead")

    /**
     * The entity translation that lands the skinned mesh's head
     * on the rig head position: the mesh is drawn scaled by
     * [heightScale] about the avatar origin, so the head's world
     * position is `anchor + heightScale * headPosition`.
     */
    fun anchorFor(rigHeadPosition: Vec3): Vec3 =
        rigHeadPosition - headPosition * heightScale
}
