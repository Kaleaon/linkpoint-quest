package app.linkpoint.quest.tools

import app.linkpoint.core.model.TerrainInfo
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.terrain.BitWriter
import app.linkpoint.core.terrain.TerrainDecoder
import app.linkpoint.core.terrain.TerrainPatch
import app.linkpoint.quest.render.planTerrainMesh
import app.linkpoint.quest.render.terrainRebuildDue
import app.linkpoint.quest.session.TerrainHeightfield
import app.linkpoint.quest.session.ViewerSession
import java.io.File
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.sqrt
import java.util.UUID

/**
 * ProbeHarness section 449 (M6 step 395) lives in
 * its own file, like sections 332-448.
 * UNVERIFIED-ON-DEVICE.
 *
 * Terrain mesh/render over the step-394
 * heightfield: TerrainComposition + the compiled
 * terrain material vendored byte-identical (SEAM
 * pins below), the pure planner emitting vertices
 * only where patches arrived and quads only where
 * all four corners arrived (holes, never invented
 * flat ground), composition fallback while the
 * RegionHandshake terrain fields stay unread, and
 * the trunk rebuild throttle. Docs:
 * docs/M6-TERRAIN-RENDER.md.
 */
private fun terrainRenderBlobSha(bytes: ByteArray): String {
    val md = MessageDigest.getInstance("SHA-1")
    md.update("blob ${bytes.size}\u0000".toByteArray(Charsets.UTF_8))
    md.update(bytes)
    return md.digest().joinToString("") { "%02x".format(it) }
}

internal fun terrainRenderChecks(seed: File) {
    fun session() =
        ViewerSession("First Last", "00000000-0000-0000-0000-000000000001")

    /** One flat land patch: heights all dc + range/2. */
    fun flatLayer(px: Int, py: Int, dc: Float, range: Int): ByteArray {
        val w = BitWriter()
        w.bits(264, 16); w.bits(16, 8); w.bits(TerrainDecoder.LAYER_LAND, 8)
        w.bits(0x80, 8)
        w.float(dc); w.bits(range, 16); w.bits((px shl 5) or py, 10)
        w.bits(2, 2)
        w.bits(97, 8)
        return w.toByteArray()
    }
    fun land(data: ByteArray) =
        Incoming.TerrainLayer(TerrainDecoder.LAYER_LAND, data)

    // --- 449. M6, terrain mesh/render, step 395
    // (docs/M6-TERRAIN-RENDER.md).
    check("vendored TerrainComposition blob sha") {
        val bytes = File(seed,
            "app/src/main/kotlin/app/linkpoint/core/terrain/TerrainComposition.kt")
            .readBytes()
        terrainRenderBlobSha(bytes) ==
            "558de230de7634d114ee1ace37b54b8670a77be1"
    }
    check("vendored terrain.filamat blob sha") {
        val bytes = File(seed,
            "app/src/main/assets/materials/terrain.filamat").readBytes()
        terrainRenderBlobSha(bytes) ==
            "e72241a8572dceb22ad0078ce8275b0fa04ad0de"
    }
    check("empty heightfield plans no mesh") {
        planTerrainMesh(TerrainHeightfield(), null, 0, 0) == null
    }
    check("one flat patch plans its samples and quads only") {
        val s = session()
        s.applyTerrainLayer(land(flatLayer(0, 0, 20f, 2)), 1L)
        val plan = planTerrainMesh(s.terrainHeightfield, null, 0, 0)!!
        plan.patchCount == 1 && !plan.completeTerrain &&
            plan.face.vertexCount == 256 && plan.quadCount == 225 &&
            plan.face.indices.size == 225 * 6 &&
            plan.face.indices.all { it in 0 until 256 } &&
            plan.face.positions.indices.step(3).all {
                abs(plan.face.positions[it + 2] - 21f) < 1e-4f
            } &&
            plan.face.normals.indices.step(3).all {
                abs(plan.face.normals[it]) < 1e-6f &&
                    abs(plan.face.normals[it + 2] - 1f) < 1e-6f
            }
    }
    check("no-info composition is the trunk fallback, marked") {
        val s = session()
        s.applyTerrainLayer(land(flatLayer(0, 0, 20f, 2)), 1L)
        val plan = planTerrainMesh(s.terrainHeightfield, null, 0, 0)!!
        // Flat 1.5 of 0..3 -> byte round(127.5) = 128.
        plan.compositionIsFallback &&
            plan.compositionBytes.size == 256 * 256 &&
            plan.compositionBytes.all { it == 128.toByte() }
    }
    check("adjacent patches share the seam quads") {
        val s = session()
        s.applyTerrainLayer(land(flatLayer(0, 0, 20f, 2)), 1L)
        s.applyTerrainLayer(land(flatLayer(1, 0, 20f, 2)), 2L)
        val plan = planTerrainMesh(s.terrainHeightfield, null, 0, 0)!!
        // 32x16 samples: 31x15 quads, seam included.
        plan.face.vertexCount == 512 && plan.quadCount == 31 * 15
    }
    check("separated patches leave a hole, no bridging quads") {
        val s = session()
        s.applyTerrainLayer(land(flatLayer(0, 0, 20f, 2)), 1L)
        s.applyTerrainLayer(land(flatLayer(2, 0, 20f, 2)), 2L)
        val plan = planTerrainMesh(s.terrainHeightfield, null, 0, 0)!!
        plan.face.vertexCount == 512 && plan.quadCount == 450 &&
            !plan.completeTerrain
    }
    check("slope normals lean against the gradient") {
        val hf = TerrainHeightfield()
        // Height rises 1 m per metre eastward.
        hf.heightmap.put(TerrainPatch(0, 0,
            FloatArray(256) { (it % 16).toFloat() }))
        val plan = planTerrainMesh(hf, null, 0, 0)!!
        // Interior vertex (8,8) is index 8*16+8 in patch order.
        val k = (8 * 16 + 8) * 3
        val inv = 1f / sqrt(2f)
        abs(plan.face.normals[k] + inv) < 1e-5f &&
            abs(plan.face.normals[k + 1]) < 1e-6f &&
            abs(plan.face.normals[k + 2] - inv) < 1e-5f
    }
    check("full grid plans the whole mesh and claims complete") {
        val hf = TerrainHeightfield()
        for (py in 0 until 16) for (px in 0 until 16) {
            hf.heightmap.put(TerrainPatch(px, py, FloatArray(256) { 25f }))
        }
        // Direct puts bypass the stream counters; the
        // completeness claim here is the grid's — the
        // overflowed case below pins the stream rule.
        val plan = planTerrainMesh(hf, null, 0, 0)!!
        plan.face.vertexCount == 256 * 256 &&
            plan.quadCount == 255 * 255 && plan.completeTerrain
    }
    check("full grid from an overflowed stream does not claim complete") {
        val hf = TerrainHeightfield()
        for (py in 0 until 16) for (px in 0 until 16) {
            hf.heightmap.put(TerrainPatch(px, py, FloatArray(256) { 25f }))
        }
        hf.noteStreamOverflowed()
        val plan = planTerrainMesh(hf, null, 0, 0)!!
        plan.quadCount == 255 * 255 && !plan.completeTerrain
    }
    check("handshake info composes real values, deterministically") {
        val hf = TerrainHeightfield()
        for (py in 0 until 16) for (px in 0 until 16) {
            hf.heightmap.put(TerrainPatch(px, py, FloatArray(256) { 25f }))
        }
        val info = TerrainInfo(
            List(4) { UUID(0L, 0L) },
            floatArrayOf(0f, 0f, 0f, 0f),
            floatArrayOf(40f, 40f, 40f, 40f),
        )
        val a = planTerrainMesh(hf, info, 1000, 1000)!!
        val b = planTerrainMesh(hf, info, 1000, 1000)!!
        !a.compositionIsFallback &&
            a.compositionBytes.contentEquals(b.compositionBytes) &&
            a.compositionBytes.any { it != 128.toByte() }
    }
    check("rebuild throttle: version, interval, completeness, empty") {
        val s = session()
        val hf = s.terrainHeightfield
        val emptyDue = terrainRebuildDue(-1, hf, 0L, 10_000_000_000L)
        s.applyTerrainLayer(land(flatLayer(0, 0, 20f, 2)), 1L)
        val v = hf.heightmap.version
        val sameVersion = terrainRebuildDue(v, hf, 0L, 10_000_000_000L)
        val throttled = terrainRebuildDue(v - 1, hf, 5_000_000_000L, 5_500_000_000L)
        val afterInterval = terrainRebuildDue(v - 1, hf, 5_000_000_000L, 6_000_000_000L)
        // Whole grid rebuilds immediately, throttle or not.
        for (py in 0 until 16) for (px in 0 until 16) {
            hf.heightmap.put(TerrainPatch(px, py, FloatArray(256) { 25f }))
        }
        val completeNow = terrainRebuildDue(
            hf.heightmap.version - 1, hf, 5_000_000_000L, 5_100_000_000L)
        !emptyDue && !sameVersion && !throttled && afterInterval && completeNow
    }
}
