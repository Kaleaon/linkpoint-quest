package app.linkpoint.quest.tools

import app.linkpoint.core.env.RegionEnvironment
import app.linkpoint.quest.render.SKY_DISC_RADIUS_SCALE
import app.linkpoint.quest.render.SKY_DOME_BOUND_HALF_EXTENT
import app.linkpoint.quest.render.SKY_DOME_PRIORITY
import app.linkpoint.quest.render.SKY_DOME_SUBDIVISIONS
import app.linkpoint.quest.render.WorldEnvironment
import app.linkpoint.quest.render.WorldSnapshot
import app.linkpoint.quest.render.WorldSync
import app.linkpoint.quest.render.planSkyDome
import app.linkpoint.quest.render.skyDomeGeometry
import java.io.File
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * ProbeHarness section 452 (M6 step 398) lives in
 * its own file, like sections 332-451.
 * UNVERIFIED-ON-DEVICE.
 *
 * The sky dome: the trunk sky material vendored
 * byte-identical (SEAM pin below), the
 * environment sample's atmosphere and sun/moon
 * fields carried whole by
 * WorldEnvironment.fromSample, the pure planner
 * refusing invented or non-finite inputs, the
 * trunk icosphere geometry whole (counts, unit
 * radii, inward winding), and the sync noticing
 * a sky-only environment change. Docs:
 * docs/M6-SKY-DOME.md.
 */
private fun skyDomeBlobSha(bytes: ByteArray): String {
    val md = MessageDigest.getInstance("SHA-1")
    md.update("blob ${bytes.size}\u0000".toByteArray(Charsets.UTF_8))
    md.update(bytes)
    return md.digest().joinToString("") { "%02x".format(it) }
}

internal fun skyDomeChecks(seed: File) {
    val sample = RegionEnvironment.FALLBACK.sample(0.0)
    fun env() = WorldEnvironment.fromSample(sample, 20f)
    val head = floatArrayOf(128f, 128f, 30f)

    // --- 452. M6, sky dome, step 398
    // (docs/M6-SKY-DOME.md).
    check("vendored sky.filamat blob sha") {
        val bytes = File(
            seed, "app/src/main/assets/materials/sky.filamat",
        ).readBytes()
        skyDomeBlobSha(bytes) ==
            "302249f68990ceb64b7b8a63ff79214a82686ff6"
    }
    check("trunk dome constants whole") {
        SKY_DOME_SUBDIVISIONS == 2 &&
            SKY_DOME_BOUND_HALF_EXTENT == 1.0e6f &&
            SKY_DOME_PRIORITY == 0 &&
            SKY_DISC_RADIUS_SCALE == 0.0095
    }
    check("fromSample carries the sky fields whole") {
        val s = env().skyDome!!
        fun eq(a: FloatArray, b: DoubleArray) =
            a.indices.all { a[it] == b[it].toFloat() }
        eq(s.blueHorizon, sample.sky.blueHorizon) &&
            eq(s.blueDensity, sample.sky.blueDensity) &&
            eq(s.ambient, sample.sky.ambient) &&
            eq(s.sunlight, sample.sky.sunlightColor) &&
            eq(s.glow, sample.sky.glow) &&
            eq(s.lightNorm, sample.state.lightDirection) &&
            s.hazeHorizon == sample.sky.hazeHorizon.toFloat() &&
            s.hazeDensity == sample.sky.hazeDensity.toFloat() &&
            s.densityMultiplier ==
            sample.sky.densityMultiplier.toFloat() &&
            s.maxY == sample.sky.maxY.toFloat() &&
            s.cloudShadow == sample.sky.cloudShadow.toFloat() &&
            s.sunUp == sample.state.sunUp &&
            s.sunMoonGlow ==
            sample.state.sunMoonGlowFactor.toFloat() &&
            eq(s.sunDir, sample.state.sunDirection) &&
            eq(s.moonDir, sample.state.moonDirection) &&
            s.moonBrightness ==
            sample.sky.moonBrightness.toFloat() &&
            s.moonUp == sample.state.moonUp
    }
    check("disc radii are the trunk 0.0095 scale") {
        val s = env().skyDome!!
        s.sunRadius ==
            (0.0095 * sample.sky.sunScale).toFloat() &&
            s.moonRadius ==
            (0.0095 * sample.sky.moonScale).toFloat()
    }
    check("icosphere counts and unit radii") {
        val (verts, idx) = skyDomeGeometry()
        verts.size == 162 * 3 && idx.size == 320 * 3 &&
            idx.all { it in 0 until 162 } &&
            (0 until 162).all { i ->
                val x = verts[i * 3].toDouble()
                val y = verts[i * 3 + 1].toDouble()
                val z = verts[i * 3 + 2].toDouble()
                abs(sqrt(x * x + y * y + z * z) - 1.0) < 1e-6
            }
    }
    check("icosphere wound inward") {
        val (verts, idx) = skyDomeGeometry()
        fun v(i: Int) = DoubleArray(3) { verts[i * 3 + it].toDouble() }
        (0 until idx.size step 3).all { f ->
            val a = v(idx[f])
            val b = v(idx[f + 1])
            val c = v(idx[f + 2])
            val ux = b[0] - a[0]
            val uy = b[1] - a[1]
            val uz = b[2] - a[2]
            val vx = c[0] - a[0]
            val vy = c[1] - a[1]
            val vz = c[2] - a[2]
            val nx = uy * vz - uz * vy
            val ny = uz * vx - ux * vz
            val nz = ux * vy - uy * vx
            val cx = (a[0] + b[0] + c[0]) / 3
            val cy = (a[1] + b[1] + c[1]) / 3
            val cz = (a[2] + b[2] + c[2]) / 3
            nx * cx + ny * cy + nz * cz < 0
        }
    }
    check("plan stands on a real sample") {
        val plan = planSkyDome(env())
        plan != null && plan.allFinite() &&
            plan.contentEquals(env().skyDome)
    }
    check("no sample fields plans no dome") {
        val hand = WorldEnvironment(
            sky = floatArrayOf(0.36f, 0.56f, 0.86f),
            lightDir = floatArrayOf(0.4f, 0.3f, 0.85f),
            lightColor = floatArrayOf(0.8f, 0.78f, 0.72f),
            ambient = floatArrayOf(0.35f, 0.38f, 0.45f),
            waterHeight = 20f,
        )
        planSkyDome(hand) == null && planSkyDome(null) == null
    }
    check("non-finite fields plan no dome") {
        val bad = env()
        bad.skyDome!!.sunDir[0] = Float.NaN
        val badRadius = env()
        badRadius.skyDome!!.moonDir[1] = Float.POSITIVE_INFINITY
        planSkyDome(bad) == null &&
            planSkyDome(badRadius) == null
    }
    check("sync notices a sky-only environment change") {
        val sync = WorldSync()
        val first = sync.sync(
            WorldSnapshot(emptyList(), env(), 1L),
            head, 1_000_000_000L,
        )
        val changed = env()
        changed.skyDome!!.glow[0] += 0.5f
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
    check("sync quiet when the sky stands unchanged") {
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
    check("sky content equality sees every field") {
        val a = env().skyDome!!
        val b = env().skyDome!!
        val c = env().skyDome!!
        c.sunDir[0] += 1f
        a.contentEquals(b) && !a.contentEquals(c) &&
            !a.contentEquals(null) && a.allFinite()
    }
}
