package app.linkpoint.quest.render

import kotlin.math.atan

/**
 * Water plane planning (M6 step 397 —
 * docs/M6-WATER-PLANE.md): the pure half of the
 * water draw, split from the Filament upload
 * ([WaterDraw]) so the harness can check it.
 *
 * Geometry, wave tables, and the material
 * parameter contract follow the trunk's
 * `EnvironmentRenderer` (android-seed snapshot,
 * viewer/world/EnvironmentRenderer.kt) over the
 * trunk's compiled water material vendored
 * byte-identical (docs/SEAM.md): one quad centred
 * on the region (128, 128) reaching 1536 m each
 * way at z = 0 in the mesh, the vertex stage
 * moving it to `uWaterHeight`. The height is the
 * RegionHandshake water level the environment
 * fetch already carries ([WorldEnvironment]
 * waterHeight, RegionConnect's handshake value,
 * 20 only as that fetch's pre-handshake default —
 * the trunk's own default); the atmosphere and
 * water settings are the region environment
 * sample's, carried whole in
 * [WaterPlaneEnvironment] by
 * [WorldEnvironment.fromSample]. Nothing is
 * invented: an environment built by hand without
 * sample fields ([WorldEnvironment.water] null)
 * plans no water, and a non-finite height,
 * camera, time, or pixel angle plans none either
 * rather than feeding the shader garbage.
 *
 * Two honest differences from the trunk: the
 * trunk builds its water entity at renderer
 * init and updates it from a 1 Hz environment
 * resample, so a plane stands at the default
 * height before any region answers; here the
 * entity exists only while a real environment
 * stands, and camera/time refresh every frame
 * over the last applied sample (the shell's
 * environment is applied on fetch, not resampled
 * — day-cycle animation of the sample itself
 * stays the environment step's gap, recorded in
 * the doc). The pixel angle is not the trunk's
 * flat 60-degree viewport guess: it derives from
 * the eye's real projection and viewport height
 * ([waterPixelAngle]).
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Quad reach each way from the region centre (trunk buildWater). */
const val WATER_PLANE_HALF_EXTENT: Float = 1536f

/** Region centre the quad is centred on (trunk buildWater). */
const val WATER_PLANE_CENTER: Float = 128f

/** Wave tables (trunk EnvironmentRenderer init, WATER_WAVES). */
val WATER_FREQUENCY: FloatArray =
    floatArrayOf(17.951958f, 12.566371f, 8.975979f, 15.707963f)
val WATER_PHASE: FloatArray =
    floatArrayOf(1.73f, 0.64f, 1.27f, 0.9f)
val WATER_AMPLITUDE: FloatArray =
    floatArrayOf(0.5f, 0.5f, 0.3f, 0.4f)
val WATER_DIRECTION_01: FloatArray =
    floatArrayOf(1f, 0.3f, 0.4f, 0.75f)
val WATER_DIRECTION_23: FloatArray =
    floatArrayOf(-0.5f, 0.7f, 0.63f, -0.3f)

/** Normal scale (trunk EnvironmentRenderer init). */
const val WATER_NORMAL_SCALE: Float = 0.06f

/**
 * The environment-sample fields the water material
 * consumes, carried from `EnvSample` by
 * [WorldEnvironment.fromSample] following the
 * trunk `EnvironmentRenderer.update` mapping:
 * the atmosphere block (`atmosphere(waterMi, s)`),
 * the water fog/fresnel, and the light trio —
 * light colour and surface ambient are the sun
 * values by day and the moon values by night,
 * the surface ambient keeping the cloud-shadow
 * raise (`sunAmbient`) the scene ambient drops.
 */
class WaterPlaneEnvironment(
    val blueHorizon: FloatArray,
    val blueDensity: FloatArray,
    val ambient: FloatArray,
    val sunlight: FloatArray,
    val glow: FloatArray,
    val lightNorm: FloatArray,
    val hazeHorizon: Float,
    val hazeDensity: Float,
    val densityMultiplier: Float,
    val maxY: Float,
    val cloudShadow: Float,
    val sunUp: Boolean,
    val sunMoonGlow: Float,
    val fogColor: FloatArray,
    val fogDensity: Float,
    val fresnelScale: Float,
    val fresnelOffset: Float,
    val lightDir: FloatArray,
    val lightColor: FloatArray,
    val surfaceAmbient: FloatArray,
) {
    /** Content equality (arrays compare by reference otherwise). */
    fun contentEquals(other: WaterPlaneEnvironment?): Boolean {
        if (other == null) return false
        return blueHorizon.contentEquals(other.blueHorizon) &&
            blueDensity.contentEquals(other.blueDensity) &&
            ambient.contentEquals(other.ambient) &&
            sunlight.contentEquals(other.sunlight) &&
            glow.contentEquals(other.glow) &&
            lightNorm.contentEquals(other.lightNorm) &&
            hazeHorizon == other.hazeHorizon &&
            hazeDensity == other.hazeDensity &&
            densityMultiplier == other.densityMultiplier &&
            maxY == other.maxY &&
            cloudShadow == other.cloudShadow &&
            sunUp == other.sunUp &&
            sunMoonGlow == other.sunMoonGlow &&
            fogColor.contentEquals(other.fogColor) &&
            fogDensity == other.fogDensity &&
            fresnelScale == other.fresnelScale &&
            fresnelOffset == other.fresnelOffset &&
            lightDir.contentEquals(other.lightDir) &&
            lightColor.contentEquals(other.lightColor) &&
            surfaceAmbient.contentEquals(other.surfaceAmbient)
    }

    /** Every field finite (a shader fed NaN draws garbage). */
    fun allFinite(): Boolean {
        fun f(a: FloatArray) = a.size == 3 && a.all { it.isFinite() }
        return f(blueHorizon) && f(blueDensity) && f(ambient) &&
            f(sunlight) && f(glow) && f(lightNorm) &&
            hazeHorizon.isFinite() && hazeDensity.isFinite() &&
            densityMultiplier.isFinite() && maxY.isFinite() &&
            cloudShadow.isFinite() && sunMoonGlow.isFinite() &&
            f(fogColor) && fogDensity.isFinite() &&
            fresnelScale.isFinite() && fresnelOffset.isFinite() &&
            f(lightDir) && f(lightColor) && f(surfaceAmbient)
    }
}

/** One frame's water material parameters, planned pure. */
class WaterPlaneParams(
    val environment: WaterPlaneEnvironment,
    val waterHeight: Float,
    val camera: FloatArray,
    val timeSeconds: Float,
    val pixelAngle: Float,
)

/**
 * Plan one frame's water parameters, or null when
 * nothing honest stands to draw: no sample fields
 * on [env], or a non-finite height / camera /
 * time / pixel angle, or a non-positive pixel
 * angle (no viewport). [camera] is the eye
 * position in region space, as the trunk passes
 * its camera position.
 */
fun planWaterPlane(
    env: WorldEnvironment?,
    camera: FloatArray,
    timeSeconds: Float,
    pixelAngle: Float?,
): WaterPlaneParams? {
    val water = env?.water ?: return null
    if (!env.waterHeight.isFinite() || !water.allFinite()) return null
    if (camera.size != 3 || camera.any { !it.isFinite() }) return null
    if (!timeSeconds.isFinite() || timeSeconds < 0f) return null
    if (pixelAngle == null || !pixelAngle.isFinite() ||
        pixelAngle <= 0f
    ) {
        return null
    }
    return WaterPlaneParams(
        water, env.waterHeight, camera.copyOf(),
        timeSeconds, pixelAngle,
    )
}

/**
 * The vertical angle one viewport pixel subtends,
 * from the eye's row-major projection
 * (`projection[5]` is 1/tan(half vertical FOV) in
 * the rig's OpenGL-convention matrix) and the
 * viewport height in pixels — the Quest form of
 * the trunk's `toRadians(60) / viewportHeight`.
 * Null when the projection or height cannot
 * answer (no invented FOV).
 */
fun waterPixelAngle(
    projection: DoubleArray,
    viewportHeight: Int,
): Float? {
    if (projection.size < 16 || viewportHeight <= 0) return null
    val m5 = projection[5]
    if (!m5.isFinite() || m5 <= 0.0) return null
    val angle = 2.0 * atan(1.0 / m5) / viewportHeight
    return angle.toFloat().takeIf { it.isFinite() && it > 0f }
}

/**
 * Seconds since the water clock anchored, the
 * trunk's `now - envStart` shape: a frame time
 * before the anchor (predicted-time reset)
 * answers 0 and the caller re-anchors, never a
 * negative shader time.
 */
fun waterTimeSeconds(anchorNanos: Long, nowNanos: Long): Float {
    if (nowNanos <= anchorNanos) return 0f
    return ((nowNanos - anchorNanos) / 1e9).toFloat()
}
