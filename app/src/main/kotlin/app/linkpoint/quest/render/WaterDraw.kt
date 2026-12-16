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
 * The region's water surface in the world scene
 * (M6 step 397 — docs/M6-WATER-PLANE.md): the
 * Filament half of the water draw, over the pure
 * [planWaterPlane]. Quad, wave tables, and the
 * material parameter contract follow the trunk's
 * `EnvironmentRenderer` (android-seed snapshot,
 * viewer/world/EnvironmentRenderer.kt) with the
 * trunk's compiled water material vendored
 * byte-identical (docs/SEAM.md).
 *
 * The entity exists only while a real environment
 * stands: [update] with no sample fields (before
 * the fetch lands, after disconnect, a hand-built
 * environment) removes it whole rather than
 * leaving a plane at an invented height — the
 * trunk builds its entity at init, this shell
 * does not fake the region before it answers.
 * Camera and time refresh every frame; the
 * atmosphere/water parameters ride the last
 * applied sample.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
class WaterDraw(
    private val engine: Engine,
    private val scene: Scene,
    materials: WorldMaterials,
) {
    private val instance: MaterialInstance =
        materials.water.createInstance()
    private var entity = 0
    private var vb: VertexBuffer? = null
    private var ib: IndexBuffer? = null

    /** Height of the plane currently drawn; null while nothing draws. */
    var drawnWaterHeight: Float? = null
        private set

    /** True while the water entity is in the scene. */
    val drawn: Boolean get() = entity != 0

    init {
        // Wave tables from the web renderer, as the
        // trunk sets them at init (WATER_WAVES).
        instance.setParameter(
            "uFrequency",
            WATER_FREQUENCY[0], WATER_FREQUENCY[1],
            WATER_FREQUENCY[2], WATER_FREQUENCY[3],
        )
        instance.setParameter(
            "uPhase",
            WATER_PHASE[0], WATER_PHASE[1],
            WATER_PHASE[2], WATER_PHASE[3],
        )
        instance.setParameter(
            "uAmplitude",
            WATER_AMPLITUDE[0], WATER_AMPLITUDE[1],
            WATER_AMPLITUDE[2], WATER_AMPLITUDE[3],
        )
        instance.setParameter(
            "uDirection01",
            WATER_DIRECTION_01[0], WATER_DIRECTION_01[1],
            WATER_DIRECTION_01[2], WATER_DIRECTION_01[3],
        )
        instance.setParameter(
            "uDirection23",
            WATER_DIRECTION_23[0], WATER_DIRECTION_23[1],
            WATER_DIRECTION_23[2], WATER_DIRECTION_23[3],
        )
        instance.setParameter("uNormalScale", WATER_NORMAL_SCALE)
        instance.setParameter("uSunUp", 1f)
    }

    /**
     * Apply one frame's planned parameters, building
     * the quad on the first real environment and
     * removing it whole when [params] is null
     * (nothing honest to draw).
     */
    fun update(params: WaterPlaneParams?) {
        if (params == null) {
            clear()
            return
        }
        if (entity == 0) build()
        val w = params.environment
        fun v(name: String, a: FloatArray) {
            instance.setParameter(name, a[0], a[1], a[2])
        }
        v("uBlueHorizon", w.blueHorizon)
        v("uBlueDensity", w.blueDensity)
        v("uAmbient", w.ambient)
        v("uSunlight", w.sunlight)
        v("uGlow", w.glow)
        v("uLightNorm", w.lightNorm)
        instance.setParameter("uHazeHorizon", w.hazeHorizon)
        instance.setParameter("uHazeDensity", w.hazeDensity)
        instance.setParameter(
            "uDensityMultiplier", w.densityMultiplier,
        )
        instance.setParameter("uMaxY", w.maxY)
        instance.setParameter("uCloudShadow", w.cloudShadow)
        instance.setParameter("uSunUp", if (w.sunUp) 1f else 0f)
        instance.setParameter("uSunMoonGlow", w.sunMoonGlow)
        v("uFogColor", w.fogColor)
        instance.setParameter("uFogDensity", w.fogDensity)
        instance.setParameter("uFresnelScale", w.fresnelScale)
        instance.setParameter("uFresnelOffset", w.fresnelOffset)
        v("uLightDir", w.lightDir)
        v("uLightColor", w.lightColor)
        v("uSurfaceAmbient", w.surfaceAmbient)
        v("uCameraPos", params.camera)
        instance.setParameter("uTime", params.timeSeconds)
        instance.setParameter("uPixelAngle", params.pixelAngle)
        instance.setParameter("uWaterHeight", params.waterHeight)
        drawnWaterHeight = params.waterHeight
    }

    /** The trunk buildWater quad: z = 0, vertex stage lifts it. */
    private fun build() {
        val lo = WATER_PLANE_CENTER - WATER_PLANE_HALF_EXTENT
        val hi = WATER_PLANE_CENTER + WATER_PLANE_HALF_EXTENT
        val vertexBuffer = VertexBuffer.Builder()
            .bufferCount(1).vertexCount(4)
            .attribute(
                VertexBuffer.VertexAttribute.POSITION, 0,
                VertexBuffer.AttributeType.FLOAT3, 0, 12,
            ).build(engine)
        val vd = ByteBuffer.allocateDirect(48)
            .order(ByteOrder.nativeOrder())
        for ((x, y) in listOf(lo to lo, hi to lo, hi to hi, lo to hi)) {
            vd.putFloat(x).putFloat(y).putFloat(0f)
        }
        vd.flip()
        vertexBuffer.setBufferAt(engine, 0, vd)
        val indexBuffer = IndexBuffer.Builder()
            .indexCount(6)
            .bufferType(IndexBuffer.Builder.IndexType.USHORT)
            .build(engine)
        val id = ByteBuffer.allocateDirect(12)
            .order(ByteOrder.nativeOrder())
        for (i in shortArrayOf(0, 1, 2, 0, 2, 3)) id.putShort(i)
        id.flip()
        indexBuffer.setBuffer(engine, id)
        val e = EntityManager.get().create()
        RenderableManager.Builder(1)
            .boundingBox(
                Box(
                    WATER_PLANE_CENTER, WATER_PLANE_CENTER, 0f,
                    WATER_PLANE_HALF_EXTENT,
                    WATER_PLANE_HALF_EXTENT, 1f,
                ),
            )
            .geometry(
                0, RenderableManager.PrimitiveType.TRIANGLES,
                vertexBuffer, indexBuffer, 0, 6,
            ).material(0, instance)
            .culling(false).castShadows(false)
            .receiveShadows(false).build(engine, e)
        scene.addEntity(e)
        entity = e
        vb = vertexBuffer
        ib = indexBuffer
    }

    /** Remove the plane whole (no environment / disconnect). */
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
        drawnWaterHeight = null
    }

    fun destroy() {
        clear()
        engine.destroyMaterialInstance(instance)
    }
}
