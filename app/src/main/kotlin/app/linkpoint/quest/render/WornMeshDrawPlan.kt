package app.linkpoint.quest.render

import app.linkpoint.core.scene.AvatarBodyMesh
import app.linkpoint.core.scene.AvatarPose
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.AvatarTurn
import app.linkpoint.quest.session.AttachmentFace
import app.linkpoint.quest.session.AttachmentFaceTextureState
import app.linkpoint.quest.session.WornMeshEntry
import app.linkpoint.quest.session.WornMeshState
import app.linkpoint.quest.session.WornMeshStatus

/**
 * One worn mesh attachment ready to draw (docs/M3-MESH-DRAW.md):
 * a READY entry whose decoded mesh and driven-pose anchor both
 * exist, placed in world space. Pure — no Filament here, so the
 * host harness can check the selection and the placement math;
 * [WornMeshDraw] consumes the plan and owns the GPU entities.
 *
 * Placement follows the system body ([SkinnedAvatarMesh]): the
 * entry's anchor is in rig space (pelvis-relative, unscaled),
 * so the world position is `avatarAnchor + anchorPosition *
 * heightScale` with the same scale on the entity transform, and
 * the rotation is the anchor rotation untouched. The M4
 * snap-turn offset (docs/M4-TOUCH-LOCOMOTION.md, step 2) turns
 * both — the world position rotates about the tracked head's
 * vertical line and the rotation pre-multiplies by the yaw —
 * so an attachment turns with the body it is worn on, and the
 * bone palette (rig space, from the unturned pose) stays valid
 * because the entity transform carries the turn.
 */
data class DrawnAttachment(
    val entry: WornMeshEntry,
    /** World position of the attachment's rig-space anchor. */
    val worldPosition: Vec3,
    /** World rotation of the attachment (the anchor rotation). */
    val worldRotation: Quat,
    /** Entity-transform scale (the bridged pose's height scale). */
    val scale: Float,
    /** True when the decoded mesh carries a skin to GPU-skin. */
    val rigged: Boolean,
    /** Bone count for `setBonesAsMatrices` (0 when unrigged). */
    val boneCount: Int,
    /**
     * Resolved per-face appearance + texture id, by decoded
     * face index (docs/M3-ATTACHMENT-TEXTURES.md) — empty
     * when the resolver has not run for this entry, in which
     * case the draw falls back to the avatar placeholder
     * appearance with no texture. A face whose [AttachmentFace]
     * is hidden never draws.
     */
    val faceTextures: Map<Int, AttachmentFace> = emptyMap(),
) {
    // The worn entry, world pose and face
    // textures never ride a toString
    // (M6 step 516).
    override fun toString(): String =
        "DrawnAttachment(entry=<redacted>, " +
            "worldPosition=<redacted>, " +
            "worldRotation=<redacted>, " +
            "scale=$scale, rigged=$rigged, " +
            "boneCount=$boneCount, " +
            "faceTextures=" +
            "<redacted:${faceTextures.size}>)"
}

/**
 * Plan this frame's worn-mesh draw from the resolver state.
 * Only READY entries with a decoded mesh AND an anchor draw:
 * a PENDING entry has nothing to upload, a FAILED entry stays
 * undrawn, and an entry with no anchor (no driven pose yet)
 * has nowhere to go — it is skipped, never placed at the
 * origin. A null [avatarAnchor] (no bridged pose) plans
 * nothing, so the draw clears until a pose exists. The plan
 * keeps the state's order (sorted by local id). [faceState]
 * (docs/M3-ATTACHMENT-TEXTURES.md) carries the resolved
 * per-face appearance + texture id for each entry; null (the
 * resolver has not run) plans every face with the placeholder.
 *
 * [yawOffsetRadians] + [turnPivot] turn the plan by the M4
 * snap-turn offset (docs/M4-TOUCH-LOCOMOTION.md, step 2): each
 * entry's world position rotates about the vertical line
 * through the pivot (the tracked head position — the same
 * pivot the system body turns on, so head and attachments
 * turn together) and its world rotation pre-multiplies by the
 * yaw. A zero offset, or a null pivot, plans the entry
 * unturned — the pivot is what the plan cannot invent.
 */
fun planWornMeshDraw(
    state: WornMeshState,
    avatarAnchor: Vec3?,
    heightScale: Float,
    faceState: AttachmentFaceTextureState? = null,
    yawOffsetRadians: Float = 0f,
    turnPivot: Vec3? = null,
): List<DrawnAttachment> {
    if (avatarAnchor == null) return emptyList()
    val turning = yawOffsetRadians != 0f && turnPivot != null
    val out = ArrayList<DrawnAttachment>()
    for (e in state.entries) {
        if (e.status != WornMeshStatus.READY) continue
        val decoded = e.decoded ?: continue
        val pos = e.anchorPosition ?: continue
        val rot = e.anchorRotation ?: continue
        val skin = decoded.skin
        val worldPosition = avatarAnchor + pos * heightScale
        out += DrawnAttachment(
            entry = e,
            worldPosition = if (turning) AvatarTurn.rotateAboutVertical(worldPosition, turnPivot!!, yawOffsetRadians) else worldPosition,
            worldRotation = if (turning) AvatarTurn.rotateRotation(rot, yawOffsetRadians) else rot,
            scale = heightScale,
            rigged = decoded.hasSkin && skin != null,
            boneCount = skin?.jointNames?.size ?: 0,
            faceTextures = faceState?.faces?.get(e.localId).orEmpty(),
        )
    }
    return out
}

/**
 * Map BoM hidden classic slots (`AvatarTextureSlots.*_BAKED`)
 * to the system-body face indices ([AvatarBodyMesh.FACES])
 * they hide. Only the four baked slots the body carries map
 * anywhere (head 8 → face 0, upper 9 → face 1, lower 10 →
 * face 2, eyes 11 → face 3); other slots (skirt, hair, aux)
 * have no body face and map to nothing — the body has no
 * skirt or hair face to hide.
 */
fun hiddenBodyFaceIndices(hiddenSlots: Set<Int>): Set<Int> {
    if (hiddenSlots.isEmpty()) return emptySet()
    val out = HashSet<Int>()
    for ((faceIndex, slot) in AvatarBodyMesh.FACE_TO_BAKED_SLOT.withIndex()) {
        if (slot in hiddenSlots) out += faceIndex
    }
    return out
}

/** Face upload discipline for one decoded face (mirrors the trunk `WorldRenderer`'s `facesFor`). */
fun faceIsRigged(face: app.linkpoint.core.scene.MeshFace, skin: app.linkpoint.core.scene.LlMesh.MeshSkin?): Boolean =
    face.isRigged && skin != null

/** The bone palette for one drawn attachment, or null when it is unrigged. */
fun attachmentPalette(
    drawn: DrawnAttachment,
    pose: AvatarPose,
): Array<FloatArray>? {
    val skin = drawn.entry.decoded?.skin ?: return null
    if (!drawn.rigged) return null
    return app.linkpoint.core.scene.MeshSkinner.palette(skin, pose)
}
