package app.linkpoint.quest.render

import app.linkpoint.core.model.TerrainInfo
import app.linkpoint.core.terrain.Heightmap
import app.linkpoint.core.terrain.TerrainComposition
import app.linkpoint.quest.session.TerrainHeightfield
import app.linkpoint.quest.session.terrainDetailIds
import app.linkpoint.viewer.world.GpuTextures
import app.linkpoint.viewer.world.Geometry
import app.linkpoint.viewer.world.GpuFace
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.MaterialInstance
import com.google.android.filament.RenderableManager
import com.google.android.filament.Scene
import com.google.android.filament.Texture
import com.google.android.filament.TextureSampler
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * The region's ground in the world scene (M6 step
 * 395 — docs/M6-TERRAIN-RENDER.md): the Filament
 * half of the terrain draw, over the pure
 * [planTerrainMesh]. Upload, composition texture,
 * material parameters, and the rebuild throttle
 * follow the trunk's `TerrainRenderer`
 * (android-seed snapshot, viewer/world/Terrain.kt)
 * with the trunk's compiled terrain material
 * vendored byte-identical (docs/SEAM.md).
 *
 * Since step 396 (docs/M6-TERRAIN-HANDSHAKE.md)
 * [update] receives the real RegionHandshake
 * [TerrainInfo] + grid coordinates: the
 * composition composes from the region's corner
 * start heights / ranges, and the four detail
 * textures bind through the scene's [GpuTextures]
 * as they download (fallback colour per layer
 * until then, `uDetailUse` naming which layers
 * are real). The binding reconciles every frame
 * like the prim texture feed (step 390) — asking
 * marks a detail texture used so the LRU never
 * evicts the ground's own layers, a crossing's
 * new ids rebind, an evicted layer unbinds to its
 * fallback and re-fetches — and
 * [onTextureDestroyed] rebinds ahead of a
 * promotion/eviction destroy, so the instance
 * never samples a destroyed texture. A handshake
 * with no terrain block keeps the trunk's no-info
 * fallback whole. Incomplete terrain draws with
 * holes (the planner
 * emits no quad over unarrived patches); an empty
 * heightfield — before the first patch, after a
 * crossing clear, after disconnect — removes the
 * entity whole rather than leaving the old region's
 * ground standing.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
class TerrainDraw(
    private val engine: Engine,
    private val scene: Scene,
    private val materials: WorldMaterials,
) {
    private var entity = 0
    private var face: GpuFace? = null
    private var composition: Texture? = null
    private val instance: MaterialInstance =
        materials.terrain.createInstance()
    private val clampSampler = TextureSampler(
        TextureSampler.MinFilter.LINEAR,
        TextureSampler.MagFilter.LINEAR,
        TextureSampler.WrapMode.CLAMP_TO_EDGE,
    )
    private var shownVersion = -1
    private var shownCompositionKey: List<Any?>? = null
    private var compositionShown = false
    private var lastBuild = 0L
    private val boundDetail = arrayOfNulls<Texture>(4)

    /** Patches in the mesh currently drawn; 0 while nothing draws. */
    var drawnPatchCount: Int = 0
        private set

    /** Whether the drawn mesh claimed complete terrain (step 394 rule). */
    var drawnCompleteTerrain: Boolean = false
        private set

    /** True while the terrain entity is in the scene. */
    val drawn: Boolean get() = entity != 0

    /** Detail layers currently bound to a real texture; the rest wear fallback colours. */
    val boundDetailCount: Int get() = boundDetail.count { it != null }

    init {
        instance.setParameter("uComposition", materials.white, clampSampler)
        for (i in 0..3) {
            instance.setParameter("uDetail$i", materials.white, materials.sampler)
            val c = TerrainComposition.FALLBACK_COLORS[i]
            instance.setParameter("uFallback$i", c[0], c[1], c[2])
        }
        instance.setParameter("uDetailUse", 0f, 0f, 0f, 0f)
        instance.setParameter(
            "uTileScale", 256f / TerrainComposition.DETAIL_TILE_METRES,
        )
    }

    fun setLight(l: Lighting, centerX: Float, centerY: Float, centerZ: Float) {
        // The material lights from a point; put it far
        // away along the sun direction (the trunk's rule).
        instance.setParameter(
            "uLightPos",
            centerX + l.lightDir[0] * 5000f,
            centerY + l.lightDir[1] * 5000f,
            centerZ + l.lightDir[2] * 5000f,
        )
        instance.setParameter(
            "uLightColor", l.lightColor[0], l.lightColor[1], l.lightColor[2],
        )
        instance.setParameter(
            "uAmbientColor", l.ambient[0], l.ambient[1], l.ambient[2],
        )
    }

    /**
     * Rebuild the mesh and composition texture when
     * new patches have arrived (at most about once a
     * second while streaming, immediately once whole);
     * remove the draw whole when no patch stands.
     */
    fun update(
        heightfield: TerrainHeightfield?,
        info: TerrainInfo?,
        gridX: Int,
        gridY: Int,
        nowNanos: Long,
        gpuTextures: GpuTextures? = null,
    ) {
        // Detail binding reconciles even with no
        // ground drawn: the handshake usually lands
        // before the patches, so the layers download
        // while the mesh streams in — and a crossing
        // (info null) unbinds the old region's layers
        // the same frame the ground clears.
        updateDetail(info, gpuTextures)
        if (heightfield == null || heightfield.patchCount == 0) {
            clear()
            return
        }
        val key = terrainCompositionKey(info, gridX, gridY)
        if (!terrainRebuildDue(
                shownVersion, heightfield, lastBuild, nowNanos,
                compositionChanged = compositionShown && key != shownCompositionKey,
            )
        ) {
            return
        }
        shownCompositionKey = key
        compositionShown = true
        val plan = planTerrainMesh(heightfield, info, gridX, gridY) ?: run {
            clear()
            return
        }
        shownVersion = heightfield.heightmap.version
        lastBuild = nowNanos
        drawnPatchCount = plan.patchCount
        drawnCompleteTerrain = plan.completeTerrain

        val n = Heightmap.SIZE
        composition?.let { engine.destroyTexture(it) }
        val tex = Texture.Builder().width(n).height(n).levels(1)
            .sampler(Texture.Sampler.SAMPLER_2D)
            .format(Texture.InternalFormat.R8).build(engine)
        val buf = ByteBuffer.allocateDirect(plan.compositionBytes.size)
            .order(ByteOrder.nativeOrder())
            .put(plan.compositionBytes).also { it.flip() }
        tex.setImage(
            engine, 0,
            Texture.PixelBufferDescriptor(
                buf, Texture.Format.R, Texture.Type.UBYTE,
            ),
        )
        composition = tex
        instance.setParameter("uComposition", tex, clampSampler)

        val newFace = Geometry.upload(engine, plan.face)
        val old = face
        val oldEntity = entity
        val e = EntityManager.get().create()
        RenderableManager.Builder(1)
            .boundingBox(newFace.bounds)
            .geometry(
                0, RenderableManager.PrimitiveType.TRIANGLES,
                newFace.vb, newFace.ib, 0, newFace.indexCount,
            )
            .material(0, instance).culling(false).build(engine, e)
        scene.addEntity(e)
        entity = e
        face = newFace
        if (oldEntity != 0) {
            scene.remove(oldEntity)
            engine.destroyEntity(oldEntity)
            EntityManager.get().destroy(oldEntity)
        }
        old?.destroy(engine)
    }

    /**
     * Reconcile the four detail layers with [info]
     * (step 396), the trunk `updateDetail` contract
     * made per-frame: a layer binds its downloaded
     * texture, keeps its fallback colour while the
     * download runs (or forever, for a zero id),
     * and unbinds when the region or the texture
     * goes away. Without [gpuTextures] (no
     * GetTexture cap yet) every layer stays on its
     * fallback — never a failure.
     */
    private fun updateDetail(info: TerrainInfo?, gpuTextures: GpuTextures?) {
        val ids = terrainDetailIds(info)
        var changed = false
        for (i in 0..3) {
            val id = ids[i]
            val desired = if (id != null && gpuTextures != null) {
                gpuTextures.get(id)?.texture
            } else {
                null
            }
            if (boundDetail[i] !== desired) {
                boundDetail[i] = desired
                instance.setParameter(
                    "uDetail$i", desired ?: materials.white, materials.sampler,
                )
                changed = true
            }
        }
        if (changed) applyDetailUse()
    }

    private fun applyDetailUse() {
        instance.setParameter(
            "uDetailUse",
            if (boundDetail[0] != null) 1f else 0f,
            if (boundDetail[1] != null) 1f else 0f,
            if (boundDetail[2] != null) 1f else 0f,
            if (boundDetail[3] != null) 1f else 0f,
        )
    }

    /**
     * A bound detail texture is about to be
     * destroyed (preview promotion hands the
     * replacement, eviction hands null): rebind
     * before the destroy lands, the step-390 rule,
     * so no frame samples a destroyed texture. The
     * next [update] reconciles from the fresh
     * references either way.
     */
    fun onTextureDestroyed(old: Texture, replacement: Texture?) {
        var changed = false
        for (i in 0..3) {
            if (boundDetail[i] === old) {
                boundDetail[i] = replacement
                instance.setParameter(
                    "uDetail$i", replacement ?: materials.white,
                    materials.sampler,
                )
                changed = true
            }
        }
        if (changed) applyDetailUse()
    }

    /** Remove the ground whole (crossing clear / disconnect / no session). */
    fun clear() {
        if (entity != 0) {
            scene.remove(entity)
            engine.destroyEntity(entity)
            EntityManager.get().destroy(entity)
            entity = 0
        }
        face?.destroy(engine)
        face = null
        composition?.let { engine.destroyTexture(it) }
        composition = null
        shownVersion = -1
        shownCompositionKey = null
        compositionShown = false
        drawnPatchCount = 0
        drawnCompleteTerrain = false
    }

    fun destroy() {
        clear()
        engine.destroyMaterialInstance(instance)
    }
}
