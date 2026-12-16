package app.linkpoint.quest.render

import com.google.android.filament.Box
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndexBuffer
import com.google.android.filament.MaterialInstance
import com.google.android.filament.RenderableManager
import com.google.android.filament.Scene
import com.google.android.filament.VertexBuffer
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * The region's sky dome in the world scene
 * (M6 step 398 — docs/M6-SKY-DOME.md): the
 * Filament half of the sky draw, over the pure
 * [planSkyDome] / [skyDomeGeometry]. Icosphere,
 * bounding box, priority, and the material
 * parameter contract follow the trunk's
 * `EnvironmentRenderer` (android-seed snapshot,
 * viewer/world/EnvironmentRenderer.kt) with the
 * trunk's compiled sky material vendored
 * byte-identical (docs/SEAM.md).
 *
 * The entity exists only while a real environment
 * stands: [update] with no sample fields (before
 * the fetch lands, after disconnect, a hand-built
 * environment) removes it whole rather than
 * leaving a dome under an invented atmosphere —
 * the trunk builds its entity at init, this shell
 * does not fake the region before it answers.
 * The flat skybox colour stays behind it as the
 * clear colour, as in the trunk.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
class SkyDraw(
    private val engine: Engine,
    private val scene: Scene,
    materials: WorldMaterials,
) {
    private val instance: MaterialInstance =
        materials.sky.createInstance()
    private var entity = 0
    private var vb: VertexBuffer? = null
    private var ib: IndexBuffer? = null

    /** True while the sky entity is in the scene. */
    val drawn: Boolean get() = entity != 0

    /**
     * Apply the planned environment, building the
     * dome on the first real environment and
     * removing it whole when [sky] is null
     * (nothing honest to draw).
     */
    fun update(sky: SkyDomeEnvironment?) {
        if (sky == null) {
            clear()
            return
        }
        if (entity == 0) build()
        fun v(name: String, a: FloatArray) {
            instance.setParameter(name, a[0], a[1], a[2])
        }
        v("uBlueHorizon", sky.blueHorizon)
        v("uBlueDensity", sky.blueDensity)
        v("uAmbient", sky.ambient)
        v("uSunlight", sky.sunlight)
        v("uGlow", sky.glow)
        v("uLightNorm", sky.lightNorm)
        instance.setParameter("uHazeHorizon", sky.hazeHorizon)
        instance.setParameter("uHazeDensity", sky.hazeDensity)
        instance.setParameter(
            "uDensityMultiplier", sky.densityMultiplier,
        )
        instance.setParameter("uMaxY", sky.maxY)
        instance.setParameter("uCloudShadow", sky.cloudShadow)
        instance.setParameter("uSunUp", if (sky.sunUp) 1f else 0f)
        instance.setParameter("uSunMoonGlow", sky.sunMoonGlow)
        v("uSunDir", sky.sunDir)
        v("uMoonDir", sky.moonDir)
        instance.setParameter("uSunRadius", sky.sunRadius)
        instance.setParameter("uMoonRadius", sky.moonRadius)
        instance.setParameter(
            "uMoonBrightness", sky.moonBrightness,
        )
        instance.setParameter("uMoonUp", if (sky.moonUp) 1f else 0f)
    }

    /** The trunk buildSky dome: unit icosphere, wound inward. */
    private fun build() {
        val (verts, idx) = skyDomeGeometry()
        val vertexBuffer = VertexBuffer.Builder()
            .bufferCount(1).vertexCount(verts.size / 3)
            .attribute(
                VertexBuffer.VertexAttribute.POSITION, 0,
                VertexBuffer.AttributeType.FLOAT3, 0, 12,
            ).build(engine)
        val vd = ByteBuffer.allocateDirect(verts.size * 4)
            .order(ByteOrder.nativeOrder())
            .also { b ->
                verts.forEach { b.putFloat(it) }
                b.flip()
            }
        vertexBuffer.setBufferAt(engine, 0, vd)
        val indexBuffer = IndexBuffer.Builder()
            .indexCount(idx.size)
            .bufferType(IndexBuffer.Builder.IndexType.USHORT)
            .build(engine)
        val id = ByteBuffer.allocateDirect(idx.size * 2)
            .order(ByteOrder.nativeOrder())
            .also { b ->
                idx.forEach { b.putShort(it.toShort()) }
                b.flip()
            }
        indexBuffer.setBuffer(engine, id)
        val e = EntityManager.get().create()
        RenderableManager.Builder(1)
            .boundingBox(
                Box(
                    0f, 0f, 0f,
                    SKY_DOME_BOUND_HALF_EXTENT,
                    SKY_DOME_BOUND_HALF_EXTENT,
                    SKY_DOME_BOUND_HALF_EXTENT,
                ),
            )
            .geometry(
                0, RenderableManager.PrimitiveType.TRIANGLES,
                vertexBuffer, indexBuffer, 0, idx.size,
            ).material(0, instance)
            .culling(false).priority(SKY_DOME_PRIORITY)
            .castShadows(false)
            .receiveShadows(false).build(engine, e)
        scene.addEntity(e)
        entity = e
        vb = vertexBuffer
        ib = indexBuffer
    }

    /** Remove the dome whole (no environment / disconnect). */
    fun clear() {
        if (entity != 0) {
            scene.remove(entity)
            engine.destroyEntity(entity)
            EntityManager.get().destroy(entity)
            entity = 0
        }
        vb?.let { engine.destroyVertexBuffer(it) }
        vb = null
        ib?.let { engine.destroyIndexBuffer(it) }
        ib = null
    }

    fun destroy() {
        clear()
        engine.destroyMaterialInstance(instance)
    }
}
