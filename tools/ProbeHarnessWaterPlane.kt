package app.linkpoint.quest.tools

import app.linkpoint.core.env.RegionEnvironment
import app.linkpoint.quest.render.WATER_AMPLITUDE
import app.linkpoint.quest.render.WATER_DIRECTION_01
import app.linkpoint.quest.render.WATER_DIRECTION_23
import app.linkpoint.quest.render.WATER_FREQUENCY
import app.linkpoint.quest.render.WATER_NORMAL_SCALE
import app.linkpoint.quest.render.WATER_PHASE
import app.linkpoint.quest.render.WATER_PLANE_CENTER
import app.linkpoint.quest.render.WATER_PLANE_HALF_EXTENT
import app.linkpoint.quest.render.WorldEnvironment
import app.linkpoint.quest.render.WorldSnapshot
import app.linkpoint.quest.render.WorldSync
import app.linkpoint.quest.render.planWaterPlane
import app.linkpoint.quest.render.waterPixelAngle
import app.linkpoint.quest.render.waterTimeSeconds
import java.io.File
import java.security.MessageDigest
import kotlin.math.PI
import kotlin.math.abs

/**
 * ProbeHarness section 451 (M6 step 397) lives in
 * its own file, like sections 332-450.
 * UNVERIFIED-ON-DEVICE.
 *
 * The water plane: the trunk water material
 * vendored byte-identical (SEAM pin below), the
 * environment sample's atmosphere/water fields
 * carried whole by WorldEnvironment.fromSample,
 * the pure planner refusing invented or
 * non-finite inputs, the pixel angle derived
 * from the eye projection, and the sync noticing
 * a water-only environment change. Docs:
 * docs/M6-WATER-PLANE.md.
 */
private fun waterPlaneBlobSha(bytes: ByteArray): String {
    val md = MessageDigest.getInstance("SHA-1")
    md.update("blob ${bytes.size}\u0000".toByteArray(Charsets.UTF_8))
    md.update(bytes)
    return md.digest().joinToString("") { "%02x".format(it) }
}

internal fun waterPlaneChecks(seed: File) {
    val sample = RegionEnvironment.FALLBACK.sample(0.0)
    fun env(height: Float = 20f) =
        WorldEnvironment.fromSample(sample, height)
    val head = floatArrayOf(128f, 128f, 30f)

    // --- 451. M6, water plane, step 397
    // (docs/M6-WATER-PLANE.md).
    check("vendored water.filamat blob sha") {
        val bytes = File(
            seed, "app/src/main/assets/materials/water.filamat",
        ).readBytes()
        waterPlaneBlobSha(bytes) ==
            "de78fd313cf504a499878fa073f263988f11bbd5"
    }
    check("trunk quad and wave tables whole") {
        WATER_PLANE_CENTER == 128f &&
            WATER_PLANE_HALF_EXTENT == 1536f &&
            WATER_FREQUENCY.contentEquals(
                floatArrayOf(
                    17.951958f, 12.566371f, 8.975979f, 15.707963f,
                ),
            ) &&
            WATER_PHASE.contentEquals(
                floatArrayOf(1.73f, 0.64f, 1.27f, 0.9f),
            ) &&
            WATER_AMPLITUDE.contentEquals(
                floatArrayOf(0.5f, 0.5f, 0.3f, 0.4f),
            ) &&
            WATER_DIRECTION_01.contentEquals(
                floatArrayOf(1f, 0.3f, 0.4f, 0.75f),
            ) &&
            WATER_DIRECTION_23.contentEquals(
                floatArrayOf(-0.5f, 0.7f, 0.63f, -0.3f),
            ) &&
            WATER_NORMAL_SCALE == 0.06f
    }
    check("fromSample carries the water fields whole") {
        val w = env().water!!
        fun eq(a: FloatArray, b: DoubleArray) =
            a.indices.all { a[it] == b[it].toFloat() }
        eq(w.blueHorizon, sample.sky.blueHorizon) &&
            eq(w.blueDensity, sample.sky.blueDensity) &&
            eq(w.ambient, sample.sky.ambient) &&
            eq(w.sunlight, sample.sky.sunlightColor) &&
            eq(w.glow, sample.sky.glow) &&
            eq(w.lightNorm, sample.state.lightDirection) &&
            w.hazeHorizon == sample.sky.hazeHorizon.toFloat() &&
            w.hazeDensity == sample.sky.hazeDensity.toFloat() &&
            w.densityMultiplier ==
            sample.sky.densityMultiplier.toFloat() &&
            w.maxY == sample.sky.maxY.toFloat() &&
            w.cloudShadow == sample.sky.cloudShadow.toFloat() &&
            w.sunUp == sample.state.sunUp &&
            w.sunMoonGlow ==
            sample.state.sunMoonGlowFactor.toFloat() &&
            eq(w.fogColor, sample.water.fogColor) &&
            w.fogDensity == sample.water.fogDensity.toFloat() &&
            w.fresnelScale ==
            sample.water.fresnelScale.toFloat() &&
            w.fresnelOffset ==
            sample.water.fresnelOffset.toFloat() &&
            eq(w.lightDir, sample.state.lightDirection)
    }
    check("surface ambient keeps the cloud-shadow raise") {
        val w = env().water!!
        val raised = if (sample.state.sunUp) {
            sample.state.sunAmbient
        } else {
            sample.state.moonAmbient
        }
        w.surfaceAmbient.indices.all {
            w.surfaceAmbient[it] == raised[it].toFloat()
        } && w.lightColor.indices.all {
            val c = if (sample.state.sunUp) {
                sample.state.sunDiffuse
            } else {
                sample.state.moonDiffuse
            }
            w.lightColor[it] == c[it].toFloat()
        }
    }
    check("plan carries height camera time pixel angle") {
        val camera = head.copyOf()
        val plan = planWaterPlane(env(17.5f), camera, 3.25f, 0.001f)!!
        camera[0] = 0f
        plan.waterHeight == 17.5f &&
            plan.camera.contentEquals(head) &&
            plan.timeSeconds == 3.25f &&
            plan.pixelAngle == 0.001f &&
            plan.environment.allFinite()
    }
    check("no sample fields plans no water") {
        val hand = WorldEnvironment(
            sky = floatArrayOf(0.36f, 0.56f, 0.86f),
            lightDir = floatArrayOf(0.4f, 0.3f, 0.85f),
            lightColor = floatArrayOf(0.8f, 0.78f, 0.72f),
            ambient = floatArrayOf(0.35f, 0.38f, 0.45f),
            waterHeight = 20f,
        )
        planWaterPlane(hand, head, 0f, 0.001f) == null &&
            planWaterPlane(null, head, 0f, 0.001f) == null
    }
    check("non-finite inputs plan no water") {
        planWaterPlane(env(Float.NaN), head, 0f, 0.001f) == null &&
            planWaterPlane(
                env(), floatArrayOf(0f, Float.NaN, 0f), 0f, 0.001f,
            ) == null &&
            planWaterPlane(env(), head, Float.NaN, 0.001f) == null &&
            planWaterPlane(env(), head, -1f, 0.001f) == null &&
            planWaterPlane(env(), head, 0f, null) == null &&
            planWaterPlane(env(), head, 0f, 0f) == null &&
            planWaterPlane(env(), head, 0f, Float.NaN) == null
    }
    check("pixel angle derives from the projection") {
        val proj = DoubleArray(16)
        proj[5] = 1.0
        val angle = waterPixelAngle(proj, 1000)!!
        abs(angle - (PI / 2 / 1000).toFloat()) < 1e-9f &&
            waterPixelAngle(proj, 0) == null &&
            waterPixelAngle(DoubleArray(16), 1000) == null &&
            waterPixelAngle(DoubleArray(4), 1000) == null
    }
    check("water clock never runs backwards") {
        waterTimeSeconds(1_000_000_000L, 3_500_000_000L) == 2.5f &&
            waterTimeSeconds(2_000_000_000L, 1_000_000_000L) == 0f &&
            waterTimeSeconds(1_000L, 1_000L) == 0f
    }
    check("sync notices a water-only environment change") {
        val sync = WorldSync()
        val first = sync.sync(
            WorldSnapshot(emptyList(), env(), 1L),
            head, 1_000_000_000L,
        )
        val changed = env()
        changed.water!!.fogColor[0] += 0.5f
        val second = sync.sync(
            WorldSnapshot(emptyList(), changed, 2L),
            head, 2_000_000_000L,
        )
        val third = sync.sync(
            WorldSnapshot(emptyList(), env(), 3L),
            head, 3_000_000_000L,
        )
        first.environmentChanged && second.environmentChanged &&
            third.environmentChanged
    }
    check("sync quiet when the water stands unchanged") {
        val sync = WorldSync()
        sync.sync(
            WorldSnapshot(emptyList(), env(), 1L),
            head, 1_000_000_000L,
        )
        val second = sync.sync(
            WorldSnapshot(emptyList(), env(), 2L),
            head, 2_000_000_000L,
        )
        !second.environmentChanged
    }
    check("water content equality sees every field") {
        val a = env().water!!
        val b = env().water!!
        val c = env().water!!
        c.fogColor[0] += 1f
        a.contentEquals(b) && !a.contentEquals(c) &&
            !a.contentEquals(null) && a.allFinite()
    }
}
