package app.linkpoint.quest.render

import android.content.Context
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.viewer.world.Geometry
import app.linkpoint.viewer.world.GpuFace
import com.google.android.filament.Box
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.RenderableManager
import com.google.android.filament.Scene
import com.google.android.filament.Skybox

/** Supplies the latest world snapshot, or null when no region is known yet. */
fun interface WorldSnapshotProvider {
    fun snapshot(): WorldSnapshot?
}

/**
 * The world scene behind [FilamentWorldScene]: the trunk
 * `WorldRenderer`'s object + environment sync, as far as this
 * shell can drive it today.
 *
 * Each frame the renderer calls [update] once (on the LEFT eye)
 * with the head position; the scene pulls the latest snapshot
 * from its [WorldSnapshotProvider], runs the pure [WorldSync]
 * over it, and applies the plan — new objects are built from the
 * trunk's prim geometry ([PrimVolume] via [Geometry.upload]) with
 * the trunk's face appearances ([WorldMaterials.face]), moved
 * objects get a new transform, and gone objects are destroyed.
 * The environment (sky colour + light) applies when it changes.
 * With no snapshot — no session feed yet — the scene is exactly
 * the sky the placeholder painted: the trunk `Lighting` sky
 * (0.36, 0.56, 0.86), nothing else, and no fake world.
 *
 * The session feed (a `ViewerSession` → scene snapshot provider)
 * is the next M2 chunk; until it lands the provider is null and
 * this scene draws the sky. Terrain, the water plane, the sky
 * dome, textures, mesh/sculpt fetching, and the avatar body are
 * follow-ups (docs/M2-WORLD-SYNC.md) — the sync counts them as
 * pending / skipped rather than inventing them.
 */
class SyncedWorldScene(
    private val engine: Engine,
    context: Context,
    private val provider: WorldSnapshotProvider? = null,
) : FilamentWorldScene {

    private val materials = WorldMaterials(engine, context)
    private val lighting = Lighting()
    private val sync = WorldSync()

    private val skybox: Skybox = Skybox.Builder()
        .color(lighting.sky[0], lighting.sky[1], lighting.sky[2], 1f)
        .build(engine)

    override val scene: Scene = engine.createScene().also {
        it.skybox = skybox
    }

    private class FilamentDrawn(
        val entity: Int,
        val faces: List<GpuFace>,
        val apps: List<FaceAppearance?>,
        var transform: FloatArray,
    )

    private val drawn = HashMap<Long, FilamentDrawn>()
    private val tm get() = engine.transformManager
    private val rm get() = engine.renderableManager

    /** The last sync's stats (sky-only until a snapshot arrives). */
    var stats: WorldStats = WorldStats()
        private set

    /** Whether the scene has been destroyed. */
    var destroyed: Boolean = false
        private set

    override fun update(dtSeconds: Float, nowNanos: Long, headPosition: DoubleArray) {
        if (destroyed) return
        val snapshot = provider?.snapshot() ?: return
        // The rig's triples are doubles; the scene types are floats.
        val head = FloatArray(3) { headPosition[it].toFloat() }
        val plan = sync.sync(snapshot, head, nowNanos)
        stats = plan.stats
        if (!plan.synced) return
        if (plan.environmentChanged && plan.environment != null) {
            val env = plan.environment
            lighting.sky = env.sky.copyOf()
            lighting.lightDir = env.lightDir.copyOf()
            lighting.lightColor = env.lightColor.copyOf()
            lighting.ambient = env.ambient.copyOf()
            lighting.waterHeight = env.waterHeight
            skybox.setColor(lighting.sky[0], lighting.sky[1], lighting.sky[2], 1f)
            materials.relight(lighting)
        }
        for (localId in plan.destroys) destroyDrawn(localId)
        for (create in plan.creates) buildDrawn(create)
        for (update in plan.updates) {
            val d = drawn[update.localId] ?: continue
            tm.setTransform(tm.getInstance(d.entity), update.transform)
            d.transform = update.transform
        }
    }

    /**
     * Builds one object's renderable, mirroring the trunk's
     * `buildDrawn`: one entity, one primitive per face, the
     * face's appearance (or the white / avatar fallback), the
     * union bounding box, culling on, no shadows — and the
     * plan's transform applied at once, so the object never
     * renders a frame at the origin.
     */
    private fun buildDrawn(create: SyncCreate) {
        val obj = create.obj
        val faces = create.faces.faces.map { Geometry.upload(engine, it) }
        if (faces.isEmpty()) return
        val entity = EntityManager.get().create()
        tm.create(entity)
        val b = RenderableManager.Builder(faces.size)
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var minZ = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var maxZ = -Float.MAX_VALUE
        val apps = ArrayList<FaceAppearance?>()
        for ((i, f) in faces.withIndex()) {
            val rawApp = faceAppearance(obj, f.faceIndex)
            apps += rawApp
            val app = rawApp ?: if (obj.isAvatar) AVATAR_APPEARANCE else WHITE_APPEARANCE
            b.geometry(i, RenderableManager.PrimitiveType.TRIANGLES, f.vb, f.ib, 0, f.indexCount)
            b.material(i, materials.face(app, null, app.color[3] < 0.99f, lighting))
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
        b.culling(true).castShadows(false).receiveShadows(false)
        b.build(engine, entity)
        scene.addEntity(entity)
        tm.setTransform(tm.getInstance(entity), create.transform)
        drawn[obj.localId] = FilamentDrawn(entity, faces, apps, create.transform)
    }

    private fun destroyDrawn(localId: Long) {
        val d = drawn.remove(localId) ?: return
        // Filament 1.81.0's Scene removes by `remove(int)` — there
        // is no `removeEntity` (the trunk's head `destroyDrawn`
        // calls `d.owner.remove(d.entity)` the same way).
        scene.remove(d.entity)
        for (f in d.faces) f.destroy(engine)
        engine.destroyEntity(d.entity)
        EntityManager.get().destroy(d.entity)
    }

    override fun destroy() {
        if (destroyed) return
        destroyed = true
        for (localId in drawn.keys.toList()) destroyDrawn(localId)
        materials.destroy()
        engine.destroySkybox(skybox)
        engine.destroyScene(scene)
    }
}
