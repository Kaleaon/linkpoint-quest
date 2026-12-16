package app.linkpoint.quest.tools

import app.linkpoint.core.net.Incoming
import app.linkpoint.core.terrain.BitWriter
import app.linkpoint.core.terrain.TerrainDecoder
import app.linkpoint.quest.session.TerrainHeightfield
import app.linkpoint.quest.session.TerrainLayerStore
import app.linkpoint.quest.session.ViewerSession
import java.io.File
import java.security.MessageDigest
import kotlin.math.abs

/**
 * ProbeHarness section 448 (M6 step 394) lives in
 * its own file, like sections 332-447:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * Step 392 retained the LayerData stream believing
 * no trunk decoder existed; the trunk has one
 * (TerrainDecoder + BitReader + Heightmap). This
 * step vendors it byte-identical (SEAM pins below)
 * and decodes the retained prefix into the
 * session heightfield. Vectors are built with the
 * vendored BitWriter in the decoder's own format:
 * a flat patch is a header plus an immediate
 * end-of-block coefficient run, so every height is
 * dcOffset + range/2 exactly (prequant 10).
 * Docs: docs/M6-TERRAIN-DECODER.md.
 */
private fun terrainBlobSha(bytes: ByteArray): String {
    val md = MessageDigest.getInstance("SHA-1")
    md.update("blob ${bytes.size}\u0000".toByteArray(Charsets.UTF_8))
    md.update(bytes)
    return md.digest().joinToString("") { "%02x".format(it) }
}

internal fun terrainDecoderChecks(seed: File) {
    fun session() =
        ViewerSession("First Last", "00000000-0000-0000-0000-000000000001")

    /** One flat land patch: heights all dc + range/2. */
    fun flatLayer(px: Int, py: Int, dc: Float, range: Int): ByteArray {
        val w = BitWriter()
        w.bits(264, 16); w.bits(16, 8); w.bits(TerrainDecoder.LAYER_LAND, 8)
        w.bits(0x80, 8) // prequant 10, wordBits 2
        w.float(dc); w.bits(range, 16); w.bits((px shl 5) or py, 10)
        w.bits(2, 2) // "10": end of block, all coefficients zero
        w.bits(97, 8) // end of patches
        return w.toByteArray()
    }
    fun land(data: ByteArray) = Incoming.TerrainLayer(TerrainDecoder.LAYER_LAND, data)

    // --- 448. M6, terrain heightfield decoder,
    // step 394 (docs/M6-TERRAIN-DECODER.md).
    check("vendored BitReader blob sha") {
        val bytes = File(seed,
            "app/src/main/kotlin/app/linkpoint/core/terrain/BitReader.kt").readBytes()
        terrainBlobSha(bytes) == "ca8d0bb11975bc92ba484a7041426eef1c27c530"
    }
    check("vendored TerrainDecoder blob sha") {
        val bytes = File(seed,
            "app/src/main/kotlin/app/linkpoint/core/terrain/TerrainDecoder.kt").readBytes()
        terrainBlobSha(bytes) == "12a6cffd5c0c8bafbb9e11b6b774e2394ee63569"
    }
    check("flat patch decodes to dc + range/2 whole") {
        val g = TerrainDecoder.decode(flatLayer(3, 5, 20f, 2))
        g.type == TerrainDecoder.LAYER_LAND && g.patches.size == 1 &&
            g.patches[0].x == 3 && g.patches[0].y == 5 &&
            g.patches[0].heights.all { abs(it - 21f) < 1e-4f }
    }
    check("session heightfield lands a retained chunk") {
        val s = session()
        val ok = s.applyTerrainLayer(land(flatLayer(1, 1, 29f, 2)), 1L)
        ok && s.terrainHeightfield.patchCount == 1 &&
            s.terrainHeightfield.decodedChunks == 1L &&
            s.terrainHeightfield.decodedPatches == 1L &&
            abs((s.terrainHeightfield.heightAt(20f, 20f) ?: -1f) - 30f) < 1e-4f &&
            s.terrainHeightfield.heightAt(5f, 5f) == null &&
            !s.terrainHeightfield.isCompleteTerrain
    }
    check("later patch for the same cell overwrites in order") {
        val s = session()
        s.applyTerrainLayer(land(flatLayer(0, 0, 10f, 2)), 1L)
        s.applyTerrainLayer(land(flatLayer(0, 0, 40f, 2)), 2L)
        s.terrainHeightfield.patchCount == 1 &&
            abs((s.terrainHeightfield.heightAt(0f, 0f) ?: -1f) - 41f) < 1e-4f
    }
    check("non-land payload decodes to no patches, counted") {
        val w = BitWriter()
        w.bits(264, 16); w.bits(16, 8); w.bits(0x57, 8); w.bits(97, 8)
        val s = session()
        s.applyTerrainLayer(Incoming.TerrainLayer(0x57, w.toByteArray()), 1L)
        s.terrainHeightfield.patchCount == 0 &&
            s.terrainHeightfield.nonLandChunks == 1L &&
            s.terrainHeightfield.damagedChunks == 0L
    }
    check("truncated chunk is damaged, prior terrain kept") {
        val s = session()
        s.applyTerrainLayer(land(flatLayer(0, 0, 10f, 2)), 1L)
        s.applyTerrainLayer(land(byteArrayOf(1, 2)), 2L)
        s.terrainHeightfield.damagedChunks == 1L &&
            s.terrainHeightfield.patchCount == 1 &&
            abs((s.terrainHeightfield.heightAt(0f, 0f) ?: -1f) - 11f) < 1e-4f &&
            !s.terrainHeightfield.isCompleteTerrain
    }
    check("unsupported patch size is damaged, not faked") {
        val w = BitWriter()
        w.bits(264, 16); w.bits(32, 8); w.bits(TerrainDecoder.LAYER_LAND, 8)
        val s = session()
        s.applyTerrainLayer(land(w.toByteArray()), 1L)
        s.terrainHeightfield.damagedChunks == 1L &&
            s.terrainHeightfield.patchCount == 0
    }
    check("replay of the retained stream agrees with incremental") {
        val s = session()
        s.applyTerrainLayer(land(flatLayer(0, 0, 10f, 2)), 1L)
        s.applyTerrainLayer(land(flatLayer(2, 3, 20f, 4)), 2L)
        s.applyTerrainLayer(land(byteArrayOf(1, 2)), 3L)
        val replayed = TerrainHeightfield()
        replayed.replay(s.terrainLayers)
        replayed.patchCount == s.terrainHeightfield.patchCount &&
            replayed.decodedPatches == s.terrainHeightfield.decodedPatches &&
            replayed.damagedChunks == 1L &&
            replayed.heightmap.heights.contentEquals(
                s.terrainHeightfield.heightmap.heights)
    }
    check("replay of an empty store is an empty heightfield") {
        val hf = TerrainHeightfield()
        hf.replay(TerrainLayerStore())
        hf.patchCount == 0 && hf.decodedChunks == 0L &&
            hf.heightAt(0f, 0f) == null && !hf.isCompleteTerrain
    }
    check("overflowed stream replays as a prefix, never complete") {
        val store = TerrainLayerStore(maxRetainedBytes = flatLayer(0, 0, 10f, 2).size)
        store.apply(land(flatLayer(0, 0, 10f, 2)), 1L)
        store.apply(land(flatLayer(1, 0, 20f, 2)), 2L)
        val hf = TerrainHeightfield()
        hf.replay(store)
        store.overflowed && hf.streamOverflowed &&
            hf.patchCount == 1 && store.retainedChunks == 1 &&
            !hf.isCompleteTerrain
    }
    check("full grid from an overflowed stream is not complete terrain") {
        val hf = TerrainHeightfield()
        // Fill every patch directly, then mark the stream
        // a prefix: completeness must still refuse.
        for (py in 0 until 16) for (px in 0 until 16) {
            val store = TerrainLayerStore()
            store.apply(land(flatLayer(px, py, 10f, 2)), 1L)
            hf.applyRetained(store.chunks()[0], storeOverflowed = false)
        }
        val fullButWhole = hf.isCompleteTerrain
        hf.noteStreamOverflowed()
        fullButWhole && hf.patchCount == 256 && !hf.isCompleteTerrain
    }
    check("clearWorld drops the heightfield with the stream") {
        val s = session()
        s.applyTerrainLayer(land(flatLayer(0, 0, 10f, 2)), 1L)
        s.clearWorld()
        s.terrainHeightfield.patchCount == 0 &&
            s.terrainHeightfield.decodedChunks == 0L &&
            s.terrainHeightfield.heightAt(0f, 0f) == null
    }
    check("disconnect drops the heightfield and refuses later chunks") {
        val s = session()
        s.applyTerrainLayer(land(flatLayer(0, 0, 10f, 2)), 1L)
        s.disconnect()
        val ok = s.applyTerrainLayer(land(flatLayer(1, 1, 20f, 2)), 2L)
        !ok && s.terrainHeightfield.patchCount == 0 &&
            s.terrainHeightfield.decodedChunks == 0L
    }
    check("empty payload never reaches the decoder") {
        val s = session()
        val ok = s.applyTerrainLayer(
            Incoming.TerrainLayer(TerrainDecoder.LAYER_LAND, ByteArray(0)), 1L)
        !ok && s.terrainHeightfield.decodedChunks == 0L &&
            s.terrainHeightfield.damagedChunks == 0L
    }
    check("copyMatrix is the trunk zig-zag permutation") {
        val m = TerrainDecoder.copyMatrix
        m.sorted() == (0 until 256).toList() &&
            m[0] == 0 && m[1] == 1 && m[16] == 2
    }
}
