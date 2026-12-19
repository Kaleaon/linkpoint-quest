package app.linkpoint.core.tracking

import app.linkpoint.core.scene.MeshFace
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.BoneDrive

/**
 * Avatar forward kinematics + pose-proxy plan (docs/M3-AVATAR-PROXY.md):
 * the first chunk of avatar mesh rendering from the driven bones.
 *
 * A real skinned Bento mesh is still owed — it needs the avatar's
 * mesh asset fetched from the grid (no mesh fetcher exists in the
 * shell yet) and Filament skinning over it (`Geometry.uploadRigged`
 * + `setBonesAsMatrices`). What lands here is the foundation that
 * mesh needs anyway plus the visible step that consumes it now:
 *
 * 1. [forwardKinematics] turns a driven bone map (parent-relative
 *    rotations, docs/M3-LOCAL-DRIVE.md) into world-space
 *    (avatar-local) joint transforms — the joint world matrices
 *    a skinned mesh consumes as bone matrices.
 * 2. [proxyParts] turns those joint transforms into a renderable
 *    plan — one small box per joint, one stretched box per limb —
 *    so the wearer's driven pose is visible in-world (the pose
 *    mannequin) before the real mesh lands. The proxy is labelled
 *    as what it is; it is not the avatar.
 *
 * Pure Kotlin, no Android imports. The scene (`SyncedWorldScene`)
 * owns the Filament entities; this file only computes numbers.
 *
 * Space: avatar-local, z-up (the tracking package's convention,
 * docs/TRACKING.md): +X is the avatar's facing, +Y its left, +Z
 * up. Origin is the pelvis rest position on the ground plane
 * (z = 0 is the floor under the avatar). The scene anchors the
 * plan onto the rig head position ([anchorOffset]); the avatar's
 * yaw in this space is the play-space yaw (the sampler solves in
 * the runtime's LOCAL space), so no yaw calibration is invented
 * here — the ground/root calibration is still owed
 * (docs/M3-LOCAL-DRIVE.md).
 *
 * Honest absence, the same rule as the drive: a joint whose bone
 * — or whose every ancestor bone — is absent from the map is
 * omitted, never filled. A joint whose *direct* parent bone is
 * absent but a higher ancestor is present is still placed: the
 * missing link contributes identity (its rest offset still
 * positions the joint), so an elbow still drives when the
 * collar-less sampler omits the shoulder — the common case
 * without body tracking. Its rotation is the driven bone
 * rotation composed onto the nearest present ancestor; its
 * provenance is the bone's own (never upgraded).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
object AvatarKinematics {

    /**
     * The Bento parent of each joint — the single canonical copy
     * of the skeleton topology. `LocalAvatarDrive` drives against
     * this table; the kinematics walks it. The pelvis has no
     * parent — it is the avatar root.
     */
    val BENTO_PARENT: Map<JointId, JointId> = mapOf(
        JointId.TORSO to JointId.PELVIS,
        JointId.CHEST to JointId.TORSO,
        JointId.NECK to JointId.CHEST,
        JointId.HEAD to JointId.NECK,
        JointId.COLLAR_LEFT to JointId.CHEST,
        JointId.COLLAR_RIGHT to JointId.CHEST,
        JointId.SHOULDER_LEFT to JointId.COLLAR_LEFT,
        JointId.SHOULDER_RIGHT to JointId.COLLAR_RIGHT,
        JointId.ELBOW_LEFT to JointId.SHOULDER_LEFT,
        JointId.ELBOW_RIGHT to JointId.SHOULDER_RIGHT,
        JointId.WRIST_LEFT to JointId.ELBOW_LEFT,
        JointId.WRIST_RIGHT to JointId.ELBOW_RIGHT,
        JointId.HIP_LEFT to JointId.PELVIS,
        JointId.HIP_RIGHT to JointId.PELVIS,
        JointId.KNEE_LEFT to JointId.HIP_LEFT,
        JointId.KNEE_RIGHT to JointId.HIP_RIGHT,
        JointId.ANKLE_LEFT to JointId.KNEE_LEFT,
        JointId.ANKLE_RIGHT to JointId.KNEE_RIGHT,
    )

    /** Parents always precede their children — the walk order. */
    private val WALK_ORDER: List<JointId> = listOf(
        JointId.PELVIS,
        JointId.TORSO, JointId.CHEST, JointId.NECK, JointId.HEAD,
        JointId.COLLAR_LEFT, JointId.COLLAR_RIGHT,
        JointId.SHOULDER_LEFT, JointId.SHOULDER_RIGHT,
        JointId.ELBOW_LEFT, JointId.ELBOW_RIGHT,
        JointId.WRIST_LEFT, JointId.WRIST_RIGHT,
        JointId.HIP_LEFT, JointId.HIP_RIGHT,
        JointId.KNEE_LEFT, JointId.KNEE_RIGHT,
        JointId.ANKLE_LEFT, JointId.ANKLE_RIGHT,
    )

    /**
     * World-space (avatar-local) joint transforms for a driven
     * bone map. [bones] is keyed by Bento bone name (the drive's
     * map); [rootPosition] is the pelvis position the drive
     * reports (null when the pose has no pelvis — then the map is
     * unanchorable and the result is empty). A joint is placed
     * from its nearest present ancestor: its world rotation is
     * the ancestor's world rotation composed with its own driven
     * (parent-relative) bone rotation, and its world position is
     * the ancestor's position plus the ancestor's rotation
     * applied to the rest-pose offset between the two joints.
     * The pelvis world rotation is its bone rotation, its world
     * position is [rootPosition].
     */
    fun forwardKinematics(
        bones: Map<String, BoneDrive>,
        rootPosition: Vec3?,
        shape: AvatarShape = AvatarShape(),
    ): Map<JointId, JointPose> {
        val world = mutableMapOf<JointId, JointPose>()
        if (rootPosition == null) return world
        val rest = TrackedPose.restPose(shape)
        for (id in WALK_ORDER) {
            val bone = bones[id.bentoName] ?: continue
            if (id == JointId.PELVIS) {
                world[id] = JointPose(
                    rootPosition,
                    bone.rotation.normalizedQuat(),
                    bone.provenance,
                )
                continue
            }
            // Nearest present ancestor — the direct parent when it
            // is driven, else the next driven joint up the chain.
            // A missing link contributes identity: the joint keeps
            // its own driven rotation and its rest offset through
            // the gap. No present ancestor at all (no pelvis bone)
            // means the joint cannot be anchored — omit it.
            var ancestorId: JointId? = BENTO_PARENT[id]
            while (ancestorId != null && ancestorId !in world) {
                ancestorId = BENTO_PARENT[ancestorId]
            }
            val ancestor = ancestorId?.let { world[it] } ?: continue
            val restOffset = rest[id]!!.position - rest[ancestorId]!!.position
            world[id] = JointPose(
                ancestor.position + ancestor.rotation.rotate(restOffset),
                (ancestor.rotation * bone.rotation).normalizedQuat(),
                bone.provenance,
            )
        }
        return world
    }

    /** One proxy piece: a unit cube placed, oriented and scaled. */
    enum class ProxyPartKind { JOINT, LIMB }

    data class ProxyPart(
        val center: Vec3,
        val rotation: Quat,
        val scale: Vec3,
        val kind: ProxyPartKind,
    ) {
        /**
         * Pose data is never logged or
         * reported (docs/TRACKING.md,
         * treated like credentials), so
         * the generated toString — which
         * printed the part's centre,
         * rotation and scale verbatim
         * through the vendored Vec3 / Quat
         * words, and a limb's scale carries
         * its solved length — is
         * overridden. The transform stands
         * redacted; the kind, which is not
         * pose data, stays. The fields
         * themselves are untouched.
         */
        override fun toString(): String =
            "ProxyPart(center=<redacted>, " +
                "rotation=<redacted>, scale=<redacted>, " +
                "kind=$kind)"
    }

    /** Proxy radii (metres) — mannequin sizing, not anatomy. */
    private fun jointRadius(id: JointId): Float = when (id) {
        JointId.HEAD -> 0.10f
        JointId.CHEST -> 0.13f
        JointId.PELVIS -> 0.12f
        JointId.TORSO -> 0.11f
        JointId.NECK -> 0.06f
        else -> 0.045f
    }

    private fun limbRadius(parentId: JointId): Float = when (parentId) {
        JointId.PELVIS, JointId.TORSO, JointId.CHEST, JointId.NECK -> 0.05f
        else -> 0.035f
    }

    /**
     * The renderable proxy plan for an FK map: one [ProxyPartKind.JOINT]
     * box per joint (centred on the joint, sized by [jointRadius])
     * and one [ProxyPartKind.LIMB] box per parent→child pair both
     * present (a unit cube stretched along the segment — its long
     * axis is +Z rotated onto the segment direction, its length is
     * the joint distance). Parts are avatar-local; the scene adds
     * the [anchorOffset] translation. The eye bones carry rotations
     * only (no joint position in the pose), so they have no proxy
     * part — the head box stands for them. A degenerate
     * (near-zero-length) segment is skipped, never drawn.
     */
    fun proxyParts(
        fk: Map<JointId, JointPose>,
    ): List<ProxyPart> {
        val parts = ArrayList<ProxyPart>()
        for (id in WALK_ORDER) {
            val joint = fk[id] ?: continue
            val r = jointRadius(id)
            parts += ProxyPart(joint.position, joint.rotation, Vec3(2 * r, 2 * r, 2 * r), ProxyPartKind.JOINT)
        }
        for ((child, parent) in BENTO_PARENT) {
            val a = fk[parent] ?: continue
            val b = fk[child] ?: continue
            val delta = b.position - a.position
            val len = delta.length()
            if (len < 1e-4f) continue
            val dir = delta * (1f / len)
            val r = limbRadius(parent)
            parts += ProxyPart(
                (a.position + b.position) * 0.5f,
                quatFromTo(Vec3(0f, 0f, 1f), dir),
                Vec3(2 * r, 2 * r, len),
                ProxyPartKind.LIMB,
            )
        }
        return parts
    }

    /**
     * The translation that lands the FK head onto the rig head
     * position: the scene adds it to every proxy part centre.
     * The rig reports the LEFT eye position, not the head joint
     * centre, so the proxy hangs a few centimetres (the eye
     * offset) from truth — the head-centre anchor is a follow-up.
     */
    fun anchorOffset(headPosition: Vec3, fkHeadPosition: Vec3): Vec3 =
        headPosition - fkHeadPosition

    /**
     * A unit cube centred on the origin (faces at ±0.5), 24
     * vertices with face normals, UVs 0..1 per face, 36 indices.
     * Triangle winding is outward: every triangle's
     * `(b-a) × (c-a)` points along its face normal (checked by
     * the harness). The scene scales one uploaded copy per proxy
     * part — no per-part geometry is built.
     */
    fun unitCubeFace(): MeshFace {
        // Per face: 4 corners in (a, b, c, d) order with triangles
        // (a, b, c) + (a, c, d); the corner order is chosen so the
        // cross product points along the outward normal.
        val faces = arrayOf(
            // +X
            arrayOf(floatArrayOf(0.5f, -0.5f, -0.5f), floatArrayOf(0.5f, 0.5f, -0.5f), floatArrayOf(0.5f, 0.5f, 0.5f), floatArrayOf(0.5f, -0.5f, 0.5f)),
            // -X
            arrayOf(floatArrayOf(-0.5f, 0.5f, -0.5f), floatArrayOf(-0.5f, -0.5f, -0.5f), floatArrayOf(-0.5f, -0.5f, 0.5f), floatArrayOf(-0.5f, 0.5f, 0.5f)),
            // +Y
            arrayOf(floatArrayOf(0.5f, 0.5f, -0.5f), floatArrayOf(-0.5f, 0.5f, -0.5f), floatArrayOf(-0.5f, 0.5f, 0.5f), floatArrayOf(0.5f, 0.5f, 0.5f)),
            // -Y
            arrayOf(floatArrayOf(-0.5f, -0.5f, -0.5f), floatArrayOf(0.5f, -0.5f, -0.5f), floatArrayOf(0.5f, -0.5f, 0.5f), floatArrayOf(-0.5f, -0.5f, 0.5f)),
            // +Z
            arrayOf(floatArrayOf(-0.5f, -0.5f, 0.5f), floatArrayOf(0.5f, -0.5f, 0.5f), floatArrayOf(0.5f, 0.5f, 0.5f), floatArrayOf(-0.5f, 0.5f, 0.5f)),
            // -Z
            arrayOf(floatArrayOf(0.5f, -0.5f, -0.5f), floatArrayOf(-0.5f, -0.5f, -0.5f), floatArrayOf(-0.5f, 0.5f, -0.5f), floatArrayOf(0.5f, 0.5f, -0.5f)),
        )
        val normals = arrayOf(
            floatArrayOf(1f, 0f, 0f), floatArrayOf(-1f, 0f, 0f),
            floatArrayOf(0f, 1f, 0f), floatArrayOf(0f, -1f, 0f),
            floatArrayOf(0f, 0f, 1f), floatArrayOf(0f, 0f, -1f),
        )
        val positions = FloatArray(24 * 3)
        val normalArr = FloatArray(24 * 3)
        val uvs = FloatArray(24 * 2)
        val indices = IntArray(36)
        val faceUv = arrayOf(
            floatArrayOf(0f, 0f), floatArrayOf(1f, 0f),
            floatArrayOf(1f, 1f), floatArrayOf(0f, 1f),
        )
        for (f in faces.indices) {
            for (v in 0 until 4) {
                val base = (f * 4 + v) * 3
                positions[base] = faces[f][v][0]
                positions[base + 1] = faces[f][v][1]
                positions[base + 2] = faces[f][v][2]
                normalArr[base] = normals[f][0]
                normalArr[base + 1] = normals[f][1]
                normalArr[base + 2] = normals[f][2]
                val uvBase = (f * 4 + v) * 2
                uvs[uvBase] = faceUv[v][0]
                uvs[uvBase + 1] = faceUv[v][1]
            }
            val ib = f * 6
            val vb = f * 4
            indices[ib] = vb; indices[ib + 1] = vb + 1; indices[ib + 2] = vb + 2
            indices[ib + 3] = vb; indices[ib + 4] = vb + 2; indices[ib + 5] = vb + 3
        }
        return MeshFace(0, positions, normalArr, uvs, indices)
    }
}
