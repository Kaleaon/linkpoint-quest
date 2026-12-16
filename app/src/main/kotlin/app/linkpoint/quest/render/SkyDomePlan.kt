package app.linkpoint.quest.render

import kotlin.math.sqrt

/**
 * Sky dome planning (M6 step 398 —
 * docs/M6-SKY-DOME.md): the pure half of the sky
 * draw, split from the Filament upload
 * ([SkyDraw]) so the harness can check it.
 *
 * Geometry and the material parameter contract
 * follow the trunk's `EnvironmentRenderer`
 * (android-seed snapshot,
 * viewer/world/EnvironmentRenderer.kt) over the
 * trunk's compiled sky material vendored
 * byte-identical (docs/SEAM.md): a unit
 * icosphere subdivided twice, triangles wound
 * inward as seen from inside the dome, bounding
 * box half-extent 1.0e6, priority 0, culling off.
 * The atmosphere and sun/moon settings are the
 * region environment sample's, carried whole in
 * [SkyDomeEnvironment] by
 * [WorldEnvironment.fromSample]. Nothing is
 * invented: an environment built by hand without
 * sample fields ([WorldEnvironment.skyDome]
 * null) plans no dome, and a non-finite field
 * plans none either rather than feeding the
 * shader garbage. The flat skybox colour stays
 * as the clear colour behind the dome, exactly
 * as the trunk keeps its horizon colour for
 * pixels the dome does not cover.
 *
 * One honest difference from the trunk: the
 * trunk builds its sky entity at renderer init
 * and updates it from a 1 Hz environment
 * resample, so a dome stands before any region
 * answers; here the entity exists only while a
 * real environment stands, over the last
 * applied sample (the shell's environment is
 * applied on fetch, not resampled — day-cycle
 * animation of the sample itself stays the
 * environment step's gap, recorded in the doc).
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Icosphere subdivisions (trunk buildSky: icosphere(2)). */
const val SKY_DOME_SUBDIVISIONS: Int = 2

/** Bounding-box half extent (trunk buildSky Box). */
const val SKY_DOME_BOUND_HALF_EXTENT: Float = 1.0e6f

/** Render priority (trunk buildSky priority(0)). */
const val SKY_DOME_PRIORITY: Int = 0

/** Sun/moon disc radius scale (trunk update: 0.0095 * scale). */
const val SKY_DISC_RADIUS_SCALE: Double = 0.0095

/**
 * The environment-sample fields the sky material
 * consumes, carried from `EnvSample` by
 * [WorldEnvironment.fromSample] following the
 * trunk `EnvironmentRenderer.update` mapping:
 * the atmosphere block (`atmosphere(skyMi, s)`)
 * plus the sun/moon directions, disc radii
 * (0.0095 * sun/moon scale), moon brightness,
 * and the moon-up flag.
 */
class SkyDomeEnvironment(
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
    val sunDir: FloatArray,
    val moonDir: FloatArray,
    val sunRadius: Float,
    val moonRadius: Float,
    val moonBrightness: Float,
    val moonUp: Boolean,
) {
    /** Content equality (arrays compare by reference otherwise). */
    fun contentEquals(other: SkyDomeEnvironment?): Boolean {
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
            sunDir.contentEquals(other.sunDir) &&
            moonDir.contentEquals(other.moonDir) &&
            sunRadius == other.sunRadius &&
            moonRadius == other.moonRadius &&
            moonBrightness == other.moonBrightness &&
            moonUp == other.moonUp
    }

    /** Every field finite (a shader fed NaN draws garbage). */
    fun allFinite(): Boolean {
        fun f(a: FloatArray) = a.size == 3 && a.all { it.isFinite() }
        return f(blueHorizon) && f(blueDensity) && f(ambient) &&
            f(sunlight) && f(glow) && f(lightNorm) &&
            hazeHorizon.isFinite() && hazeDensity.isFinite() &&
            densityMultiplier.isFinite() && maxY.isFinite() &&
            cloudShadow.isFinite() && sunMoonGlow.isFinite() &&
            f(sunDir) && f(moonDir) &&
            sunRadius.isFinite() && moonRadius.isFinite() &&
            moonBrightness.isFinite()
    }
}

/**
 * Plan the sky dome for [env], or null when
 * nothing honest stands to draw: no sample
 * fields on [env], or a non-finite field.
 */
fun planSkyDome(env: WorldEnvironment?): SkyDomeEnvironment? {
    val sky = env?.skyDome ?: return null
    if (!sky.allFinite()) return null
    return sky
}

/**
 * Unit icosphere (20 * 4^n faces) with triangles
 * wound inward, as seen from inside the dome —
 * the trunk `EnvironmentRenderer.icosphere`
 * whole, pure so the harness can check the
 * counts, unit radii, and winding.
 */
fun skyDomeGeometry(
    subdivisions: Int = SKY_DOME_SUBDIVISIONS,
): Pair<FloatArray, IntArray> {
    val t = (1 + sqrt(5.0)) / 2
    val seed = listOf(
        doubleArrayOf(-1.0, t, 0.0), doubleArrayOf(1.0, t, 0.0),
        doubleArrayOf(-1.0, -t, 0.0), doubleArrayOf(1.0, -t, 0.0),
        doubleArrayOf(0.0, -1.0, t), doubleArrayOf(0.0, 1.0, t),
        doubleArrayOf(0.0, -1.0, -t), doubleArrayOf(0.0, 1.0, -t),
        doubleArrayOf(t, 0.0, -1.0), doubleArrayOf(t, 0.0, 1.0),
        doubleArrayOf(-t, 0.0, -1.0), doubleArrayOf(-t, 0.0, 1.0),
    )
    fun norm(v: DoubleArray): DoubleArray {
        val l = sqrt(v.sumOf { it * it })
        return DoubleArray(3) { v[it] / l }
    }
    val verts = ArrayList(seed.map(::norm))
    var faces = listOf(
        intArrayOf(0, 11, 5), intArrayOf(0, 5, 1),
        intArrayOf(0, 1, 7), intArrayOf(0, 7, 10),
        intArrayOf(0, 10, 11), intArrayOf(1, 5, 9),
        intArrayOf(5, 11, 4), intArrayOf(11, 10, 2),
        intArrayOf(10, 7, 6), intArrayOf(7, 1, 8),
        intArrayOf(3, 9, 4), intArrayOf(3, 4, 2),
        intArrayOf(3, 2, 6), intArrayOf(3, 6, 8),
        intArrayOf(3, 8, 9), intArrayOf(4, 9, 5),
        intArrayOf(2, 4, 11), intArrayOf(6, 2, 10),
        intArrayOf(8, 6, 7), intArrayOf(9, 8, 1),
    )
    repeat(subdivisions) {
        val cache = HashMap<Long, Int>()
        fun mid(a: Int, b: Int): Int {
            val key = if (a < b) {
                a.toLong() * 100000 + b
            } else {
                b.toLong() * 100000 + a
            }
            return cache.getOrPut(key) {
                verts.add(
                    norm(
                        DoubleArray(3) {
                            (verts[a][it] + verts[b][it]) / 2
                        },
                    ),
                )
                verts.size - 1
            }
        }
        val next = ArrayList<IntArray>()
        for ((a, b, c) in faces.map { Triple(it[0], it[1], it[2]) }) {
            val ab = mid(a, b)
            val bc = mid(b, c)
            val ca = mid(c, a)
            next += intArrayOf(a, ab, ca)
            next += intArrayOf(b, bc, ab)
            next += intArrayOf(c, ca, bc)
            next += intArrayOf(ab, bc, ca)
        }
        faces = next
    }
    val out = FloatArray(verts.size * 3) {
        verts[it / 3][it % 3].toFloat()
    }
    val idx = IntArray(faces.size * 3)
    for ((i, f) in faces.withIndex()) {
        idx[i * 3] = f[0]
        idx[i * 3 + 1] = f[2]
        idx[i * 3 + 2] = f[1]
    }
    return out to idx
}
