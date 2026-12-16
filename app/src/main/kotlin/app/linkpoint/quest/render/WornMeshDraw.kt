package app.linkpoint.quest.render

import app.linkpoint.core.scene.AvatarPose
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.MeshSkinner
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.session.AttachmentFace
import app.linkpoint.viewer.world.Geometry
import app.linkpoint.viewer.world.GpuFace
import app.linkpoint.viewer.world.GpuTexture
import com.google.android.filament.Box
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.MaterialInstance
import com.google.android.filament.RenderableManager
import com.google.android.filament.Scene
import com.google.android.filament.Texture

/**
 * Draws the wearer's ready worn-mesh attachments (docs/M3-MESH-DRAW.md):
 * the [WornMeshDrawPlan] plan's entries become one Filament
 * entity each, one primitive per decoded face, placed at the
 * entry's driven-pose anchor.
 *
 * Upload follows the trunk `WorldRenderer`'s `facesFor`
 * discipline — `meshes.request` → `meshes.peek` → each decoded
 * face via `Geometry.upload`, rigged faces via
 * `Geometry.uploadRigged` (`BONE_INDICES` / `BONE_WEIGHTS`)
 * with `RenderableManager.Builder.skinning(boneCount)` and a
 * per-frame `MeshSkinner.palette` →
 * `setBonesAsMatrices`, exactly like the system body
 * ([SkinnedAvatarMesh]) but with the mesh's own skin. A face
 * whose skin joints are absent draws unrigged at the anchor
 * transform; a mesh with no skin at all is a rigid attachment.
 * Materials are the caller's, one unshared instance per face
 * (docs/M3-ATTACHMENT-TEXTURES.md): the face's appearance
 * comes from the attachment object's TextureEntry (the
 * trunk's `faceApp` rule — the explicit face, else the
 * entry default), and its texture is the resolved id from
 * the plan's face map, uploaded through the trunk's
 * `GpuTextures` by the scene. A face with no resolved
 * texture wears the avatar placeholder appearance; a face
 * the resolver marked hidden is not uploaded at all.
 * Textures arrive after the placeholder, change on
 * re-texture or re-bake, and a preview mip is promoted in
 * place — so the instances are caller-owned, destroyed
 * with the entity on rebuild, never the shared cache's
 * (see [WorldMaterials.unsharedFace]). Since M6 step 393
 * the bound texture's alpha presence rides with it
 * ([GpuTexture.hasAlpha]) and decides the face's blend
 * at build ([attachmentFaceBlend]): colour alpha or a
 * texture carrying alpha blends, so sheer and
 * alpha-layered (Bakes-on-Mesh) faces stop drawing
 * opaque. The rebuild-on-texture-change rule below is
 * what makes a build-time decision sufficient — arrival,
 * promotion and eviction all rebuild the entry.
 *
 * Entries are tracked by local id: an entry that leaves the
 * plan is destroyed, one whose asset id changed is rebuilt,
 * one whose face map or uploaded textures changed is rebuilt
 * too (a texture landing, a preview mip promoted in place,
 * a re-texture — the same rebuild rule the system body
 * uses), and a surviving entry keeps its uploaded faces
 * while its transform (and, when rigged, its bone matrices)
 * follow the live pose every frame. A null pose hides every
 * attachment (the plan is empty without a bridged pose). This path does
 * no I/O; if it throws, the renderer's eye render fails that
 * eye (counted) and the loop continues.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
class WornMeshDraw(
    private val engine: Engine,
    private val scene: Scene,
    private val materialFor: (faceIndex: Int, app: FaceAppearance, texture: Texture?, blend: Boolean) -> MaterialInstance,
) {
    private val tm get() = engine.transformManager
    private val rm get() = engine.renderableManager

    private class Drawn(
        val entity: Int,
        val faces: List<GpuFace>,
        val assetId: java.util.UUID,
        val boneCount: Int,
        var bones: FloatArray,
        /** The resolved per-face map the entity was built with (placeholder when empty). */
        val faceMap: Map<Int, AttachmentFace>,
        /** The uploaded textures per face index the entity was built with (alpha presence included). */
        val textures: Map<Int, GpuTexture>,
        /** Faces blending on texture alpha beyond their colour choice (step 393). */
        val textureAlphaBlendFaces: Int,
        /** The material instances the entity was built with — owned here, destroyed on rebuild. */
        val materials: List<MaterialInstance>,
    )

    private val drawn = HashMap<Long, Drawn>()

    /** Attachments currently drawn. */
    val drawnCount: Int get() = drawn.size

    /** Drawn attachment faces blending on texture alpha beyond colour (step 393). */
    val textureAlphaBlendFaces: Int get() = drawn.values.sumOf { it.textureAlphaBlendFaces }

    /**
     * Draw [plan] for [pose] (the bridged pose, or null when
     * there is no driven frame — then every attachment hides).
     * [textures] are the uploaded textures per
     * attachment local id, per decoded face index (the scene
     * resolves them from the plan's ids through
     * `GpuTextures`, alpha presence included for the
     * step-393 blend decision). Rebuilds only what changed; per-frame
     * work is the transform + the rigged bone matrices.
     */
    fun update(
        plan: List<DrawnAttachment>,
        pose: AvatarPose?,
        textures: Map<Long, Map<Int, GpuTexture>> = emptyMap(),
    ) {
        if (pose == null) {
            clearAll()
            return
        }
        val wanted = plan.associateBy { it.entry.localId }
        for (localId in drawn.keys.toList()) {
            val want = wanted[localId]
            if (want == null || want.entry.assetId != drawn[localId]?.assetId) {
                destroyOne(localId)
            }
        }
        for (d in plan) {
            val cur = drawn[d.entry.localId]
            val tex = textures[d.entry.localId].orEmpty()
            if (cur == null || cur.faceMap != d.faceTextures || cur.textures != tex) {
                if (cur != null) destroyOne(d.entry.localId)
                build(d, pose, tex) ?: continue
            } else {
                applyTransform(cur, d)
                if (d.rigged) applyBones(cur, d, pose)
            }
        }
    }

    private fun build(d: DrawnAttachment, pose: AvatarPose, textures: Map<Int, GpuTexture>): Drawn? {
        val decoded = d.entry.decoded ?: return null
        // Hidden faces (the resolver's IMG_INVISIBLE) are not
        // uploaded at all — they have no primitive, so the
        // entity never draws them.
        val wanted = decoded.faces.filter { d.faceTextures[it.faceIndex]?.hidden != true }
        val faces = wanted.map { face ->
            if (faceIsRigged(face, decoded.skin)) {
                Geometry.uploadRigged(engine, face, (decoded.skin?.jointNames?.size ?: 1) - 1)
            } else {
                Geometry.upload(engine, face)
            }
        }
        if (faces.isEmpty()) return null
        val e = EntityManager.get().create()
        tm.create(e)
        val b = RenderableManager.Builder(faces.size)
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var minZ = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var maxZ = -Float.MAX_VALUE
        val instances = ArrayList<MaterialInstance>(faces.size)
        var textureAlphaBlendFaces = 0
        for ((i, f) in faces.withIndex()) {
            b.geometry(i, RenderableManager.PrimitiveType.TRIANGLES, f.vb, f.ib, 0, f.indexCount)
            val app = d.faceTextures[f.faceIndex]?.appearance ?: AVATAR_APPEARANCE
            val bound = textures[f.faceIndex]
            val blend = attachmentFaceBlend(app.color[3], bound?.hasAlpha)
            if (blend && app.color[3] >= 0.99f) textureAlphaBlendFaces++
            val mi = materialFor(f.faceIndex, app, bound?.texture, blend)
            instances += mi
            b.material(i, mi)
            val bx = f.bounds
            val ctr = bx.center
            val h = bx.halfExtent
            minX = minOf(minX, ctr[0] - h[0])
            minY = minOf(minY, ctr[1] - h[1])
            minZ = minOf(minZ, ctr[2] - h[2])
            maxX = maxOf(maxX, ctr[0] + h[0])
            maxY = maxOf(maxY, ctr[1] + h[1])
            maxZ = maxOf(maxZ, ctr[2] + h[2])
        }
        b.boundingBox(
            Box(
                (minX + maxX) / 2, (minY + maxY) / 2, (minZ + maxZ) / 2,
                (maxX - minX) / 2, (maxY - minY) / 2, (maxZ - minZ) / 2,
            ),
        )
        if (d.rigged) b.skinning(d.boneCount)
        b.culling(true).castShadows(false).receiveShadows(false)
        b.build(engine, e)
        scene.addEntity(e)
        val out = Drawn(e, faces, d.entry.assetId, d.boneCount, FloatArray(0), d.faceTextures, textures, textureAlphaBlendFaces, instances)
        drawn[d.entry.localId] = out
        applyTransform(out, d)
        if (d.rigged) applyBones(out, d, pose)
        return out
    }

    private fun applyTransform(cur: Drawn, d: DrawnAttachment) {
        val p = d.worldPosition
        val q = d.worldRotation
        val s = d.scale
        tm.setTransform(
            tm.getInstance(cur.entity),
            Geometry.transform(p.x, p.y, p.z, q.x, q.y, q.z, q.w, s, s, s),
        )
    }

    private fun applyBones(cur: Drawn, d: DrawnAttachment, pose: AvatarPose) {
        val palette = attachmentPalette(d, pose) ?: return
        if (cur.bones.size != d.boneCount * 16) cur.bones = FloatArray(d.boneCount * 16)
        MeshSkinner.flattenPalette(palette, cur.bones)
        rm.setBonesAsMatrices(cur.entity, cur.bones, d.boneCount, 0)
    }

    private fun destroyOne(localId: Long) {
        val cur = drawn.remove(localId) ?: return
        for (mi in cur.materials) engine.destroyMaterialInstance(mi)
        scene.remove(cur.entity)
        for (f in cur.faces) f.destroy(engine)
        engine.destroyEntity(cur.entity)
        EntityManager.get().destroy(cur.entity)
    }

    private fun clearAll() {
        for (localId in drawn.keys.toList()) destroyOne(localId)
    }

    fun destroy() {
        clearAll()
    }
}
