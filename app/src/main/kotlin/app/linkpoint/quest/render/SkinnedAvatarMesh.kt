package app.linkpoint.quest.render

import app.linkpoint.core.scene.AvatarBodyMesh
import app.linkpoint.core.scene.MeshSkinner
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.BridgedPose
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
 * The wearer's system avatar body, GPU-skinned from the driven
 * pose (docs/M3-AVATAR-MESH.md): the trunk's procedural
 * [AvatarBodyMesh] (four faces, one rig) uploaded once with
 * [Geometry.uploadRigged] (`BONE_INDICES` / `BONE_WEIGHTS`),
 * one Filament entity with one primitive per face and
 * `RenderableManager.Builder.skinning(boneCount)`, and per-frame
 * bone matrices from [MeshSkinner.palette] flattened for
 * `setBonesAsMatrices`.
 *
 * The mesh is drawn in rig-local space (pelvis-relative,
 * unscaled — the trunk's bind space) with the shape scale on
 * the entity transform, so the bone palette is identity at
 * rest and the entity carries the avatar's height. The scene
 * passes the anchor that lands the mesh head on the rig head
 * position ([BridgedPose.anchorFor]); the avatar faces
 * play-space +X, the same frame the pose proxy uses — unless
 * the scene turns it ([rotation], the M4 snap-turn offset,
 * docs/M4-TOUCH-LOCOMOTION.md step 2), in which case the
 * anchor is the turned anchor and the head stays pinned to
 * the tracked head while the body turns beneath it. The bone
 * palette is untouched by the turn: it lives in rig space,
 * and the entity transform maps rig space to world, so the
 * rotation composes on the entity, not in the bones.
 *
 * Materials are the caller's: one [MaterialInstance] per face,
 * owned by this mesh (created through [materialFor] on each
 * build, destroyed with the entity on rebuild — the baked
 * textures arrive after the placeholder, change on re-bake, and
 * a preview mip is promoted in place, so the instances are
 * caller-owned, never the shared cache's: see
 * [WorldMaterials.unsharedFace]). Until the baked textures land
 * the faces wear the placeholder skin tone (docs/M3-BAKED-TEXTURES.md).
 * Since M6 step 393 a bound baked texture carrying alpha
 * blends its face ([bakedFaceBlend] — an alpha layer bakes
 * its cut-out into the baked alpha), decided at build; the
 * rebuild-on-texture-change rule below covers arrival,
 * promotion, eviction and re-bake.
 * Faces upload lazily on the first posed frame and are destroyed
 * with the entity; a frame with no driven pose hides the mesh
 * (the entity is destroyed, rebuilt when a pose returns).
 * This path does no I/O; if it throws, the renderer's eye
 * render fails that eye (counted) and the loop continues.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
class SkinnedAvatarMesh(
    private val engine: Engine,
    private val scene: Scene,
    private val materialFor: (faceIndex: Int, texture: Texture?, blend: Boolean) -> MaterialInstance,
) {
    private val tm get() = engine.transformManager
    private val rm get() = engine.renderableManager

    /** Bone count: one per trunk rig joint (158 — under Filament's 256-bone limit; the harness checks). */
    private val boneCount: Int = AvatarBodyMesh.SKIN.jointNames.size

    private var entity: Int? = null
    private var faces: List<GpuFace> = emptyList()
    private var bones: FloatArray = FloatArray(0)

    /** The hidden-face set the current entity was built with (BoM auto-hide — docs/M3-MESH-DRAW.md). */
    private var builtHiddenFaces: Set<Int> = emptySet()

    /** The per-face uploaded textures the current entity was built with, by face index. */
    private var builtFaceTextures: Map<Int, GpuTexture> = emptyMap()

    /** Built faces blending on baked texture alpha (step 393); 0 while hidden. */
    var textureAlphaBlendFaces: Int = 0
        private set

    /** The material instances the current entity was built with — owned here, destroyed on rebuild. */
    private var builtMaterials: List<MaterialInstance> = emptyList()

    /** True while the skinned body entity is in the scene. */
    var drawn: Boolean = false
        private set

    /**
     * Draw the body for [bridged] at [anchor] (the translation
     * that lands the mesh head on the rig head position), or
     * hide it when [bridged] is null. Bone matrices are
     * recomputed every call — the pose changes every frame.
     *
     * [rotation] turns the body in place (the M4 snap-turn
     * offset, docs/M4-TOUCH-LOCOMOTION.md step 2): the scene
     * passes the turned anchor with it, so the mesh head stays
     * on the tracked head while the body turns beneath it. A
     * turn never rebuilds the entity — the rotation rides the
     * per-frame entity transform, and the bone palette (rig
     * space) is untouched by it.
     *
     * [hiddenFaceIndices] are the [AvatarBodyMesh.FACES]
     * indices a ready worn mesh covers (Bakes on Mesh
     * auto-hide): those faces are not built, so a mesh head
     * never shows the system head face poking through it.
     * A change in the set rebuilds the entity (four faces —
     * cheap, and it happens only when an attachment finishes
     * loading or leaves).
     *
     * [faceTextures] are the uploaded textures per face index
     * (the baked textures, docs/M3-BAKED-TEXTURES.md, alpha
     * presence included for the step-393 blend decision) — a face
     * without one wears the placeholder skin tone. A change
     * in the map (a texture landing, a preview mip promoted
     * in place, a re-bake) rebuilds the entity with the new
     * textures, so no frame renders a face bound to a
     * destroyed texture.
     */
    fun update(
        bridged: BridgedPose?,
        anchor: Vec3,
        hiddenFaceIndices: Set<Int> = emptySet(),
        faceTextures: Map<Int, GpuTexture> = emptyMap(),
        rotation: Quat = Quat.IDENTITY,
    ) {
        if (bridged == null) {
            if (entity != null) clear()
            return
        }
        if (entity == null || builtHiddenFaces != hiddenFaceIndices || builtFaceTextures != faceTextures) {
            clear()
            build(hiddenFaceIndices, faceTextures)
        }
        val e = entity ?: return
        val palette = MeshSkinner.palette(AvatarBodyMesh.SKIN, bridged.pose)
        if (bones.size != boneCount * 16) bones = FloatArray(boneCount * 16)
        MeshSkinner.flattenPalette(palette, bones)
        rm.setBonesAsMatrices(e, bones, boneCount, 0)
        val s = bridged.heightScale
        tm.setTransform(
            tm.getInstance(e),
            Geometry.transform(anchor.x, anchor.y, anchor.z, rotation.x, rotation.y, rotation.z, rotation.w, s, s, s),
        )
        drawn = true
    }

    private fun build(hiddenFaceIndices: Set<Int> = emptySet(), faceTextures: Map<Int, GpuTexture> = emptyMap()) {
        val skin = AvatarBodyMesh.SKIN
        val uploaded = AvatarBodyMesh.FACES.mapIndexedNotNull { i, face ->
            if (i in hiddenFaceIndices) null else Geometry.uploadRigged(engine, face, skin.jointNames.size - 1)
        }
        // Record the set even when nothing is left to build (a
        // fully mesh-covered body draws no system face at all) so the
        // next frame does not rebuild the empty entity again.
        builtHiddenFaces = hiddenFaceIndices
        builtFaceTextures = faceTextures
        textureAlphaBlendFaces = 0
        if (uploaded.isEmpty()) return
        val e = EntityManager.get().create()
        tm.create(e)
        val b = RenderableManager.Builder(uploaded.size)
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var minZ = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var maxZ = -Float.MAX_VALUE
        val instances = ArrayList<MaterialInstance>(uploaded.size)
        for ((i, f) in uploaded.withIndex()) {
            b.geometry(i, RenderableManager.PrimitiveType.TRIANGLES, f.vb, f.ib, 0, f.indexCount)
            val bound = faceTextures[f.faceIndex]
            val blend = bakedFaceBlend(bound?.hasAlpha)
            if (blend) textureAlphaBlendFaces++
            val mi = materialFor(f.faceIndex, bound?.texture, blend)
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
        // GPU skinning: one bone matrix per rig joint, set every
        // frame with setBonesAsMatrices (see update).
        b.skinning(boneCount)
        b.culling(true).castShadows(false).receiveShadows(false)
        b.build(engine, e)
        scene.addEntity(e)
        entity = e
        faces = uploaded
        builtMaterials = instances
    }

    /** Removes the entity, its uploaded faces, and its owned material instances. */
    private fun clear() {
        for (mi in builtMaterials) engine.destroyMaterialInstance(mi)
        builtMaterials = emptyList()
        textureAlphaBlendFaces = 0
        val e = entity ?: return
        scene.remove(e)
        for (f in faces) f.destroy(engine)
        faces = emptyList()
        engine.destroyEntity(e)
        EntityManager.get().destroy(e)
        entity = null
        drawn = false
    }

    fun destroy() {
        clear()
    }
}
