package app.linkpoint.quest.tools

import app.linkpoint.core.net.Incoming
import app.linkpoint.quest.session.TerrainLayerStore
import app.linkpoint.quest.session.ViewerSession

/**
 * ProbeHarness section 446 (M6 step 392) lives in
 * its own file, like sections 332-445:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: TerrainLayer (LayerData, High 11) was
 * the last decoded Incoming type with no
 * RegionConnect arm, so every terrain chunk fell
 * into the else-drop. Now it lands in the session's
 * bounded retained-chunk store in arrival order;
 * no heightfield decoder exists in the trunk and
 * none is faked. Docs: docs/M6-TERRAIN-LAYER.md.
 */
internal fun terrainLayerChecks() {
    fun layer(type: Int, vararg bytes: Int) =
        Incoming.TerrainLayer(type, ByteArray(bytes.size) { bytes[it].toByte() })
    fun session() =
        ViewerSession("First Last", "00000000-0000-0000-0000-000000000001")

    // --- 446. M6, TerrainLayer dispatch + store,
    // step 392 (docs/M6-TERRAIN-LAYER.md).
    check("apply retains the chunk whole with its anchor") {
        val store = TerrainLayerStore()
        val ok = store.apply(layer(0x4C, 1, 2, 3), 50_000L)
        val chunk = store.latestChunk(0x4C)
        ok && chunk != null && chunk.type == 0x4C &&
            chunk.data.contentEquals(byteArrayOf(1, 2, 3)) &&
            chunk.sequence == 0L && chunk.receivedAtMs == 50_000L &&
            store.receivedMessages == 1L && store.receivedBytes == 3L &&
            store.retainedBytes == 3 && store.retainedChunks == 1 &&
            !store.overflowed
    }
    check("chunks of one type keep arrival order") {
        val store = TerrainLayerStore()
        store.apply(layer(0x4C, 1), 1L)
        store.apply(layer(0x4C, 2, 2), 2L)
        store.apply(layer(0x4C, 3, 3, 3), 3L)
        val chunks = store.chunksFor(0x4C)
        chunks.map { it.sequence } == listOf(0L, 1L, 2L) &&
            chunks.map { it.data.size } == listOf(1, 2, 3) &&
            chunks.map { it.receivedAtMs } == listOf(1L, 2L, 3L)
    }
    check("types are kept apart and listed in arrival order") {
        val store = TerrainLayerStore()
        store.apply(layer(0x57, 9), 1L)
        store.apply(layer(0x4C, 1), 2L)
        store.apply(layer(0x57, 8, 8), 3L)
        store.types() == setOf(0x57, 0x4C) &&
            store.chunksFor(0x57).map { it.sequence } == listOf(0L, 2L) &&
            store.chunksFor(0x4C).map { it.sequence } == listOf(1L) &&
            store.latestChunk(0x57)?.data?.contentEquals(byteArrayOf(8, 8)) == true
    }
    check("unknown type reads empty, not a crash") {
        val store = TerrainLayerStore()
        store.apply(layer(0x4C, 1), 1L)
        store.chunksFor(0x39).isEmpty() && store.latestChunk(0x39) == null
    }
    check("empty payload touches nothing") {
        val store = TerrainLayerStore()
        val ok = store.apply(Incoming.TerrainLayer(0x4C, ByteArray(0)), 1L)
        !ok && store.receivedMessages == 0L && store.retainedChunks == 0 &&
            store.version == 0L && store.types().isEmpty()
    }
    check("type outside the U8 wire range touches nothing") {
        val store = TerrainLayerStore()
        !store.apply(layer(256, 1), 1L) && !store.apply(layer(-1, 1), 1L) &&
            store.receivedMessages == 0L && store.retainedChunks == 0
    }
    check("retained bytes are copied from the message") {
        val store = TerrainLayerStore()
        val data = byteArrayOf(1, 2, 3)
        store.apply(Incoming.TerrainLayer(0x4C, data), 1L)
        data[0] = 9
        store.latestChunk(0x4C)?.data?.contentEquals(byteArrayOf(1, 2, 3)) == true
    }
    check("readers get copies, not the retained bytes") {
        val store = TerrainLayerStore()
        store.apply(layer(0x4C, 1, 2), 1L)
        store.chunksFor(0x4C)[0].data[0] = 9
        store.latestChunk(0x4C)!!.data[1] = 9
        store.latestChunk(0x4C)?.data?.contentEquals(byteArrayOf(1, 2)) == true
    }
    check("version bumps per retained chunk") {
        val store = TerrainLayerStore()
        val v0 = store.version
        store.apply(layer(0x4C, 1), 1L)
        store.apply(layer(0x57, 2), 2L)
        store.version == v0 + 2
    }
    check("chunk past the cap counts but is not retained") {
        val store = TerrainLayerStore(maxRetainedBytes = 4)
        store.apply(layer(0x4C, 1, 2, 3), 1L)
        val ok = store.apply(layer(0x4C, 4, 5), 2L)
        ok && store.overflowed && store.retainedBytes == 3 &&
            store.retainedChunks == 1 && store.receivedMessages == 2L &&
            store.receivedBytes == 5L &&
            store.latestChunk(0x4C)?.data?.contentEquals(byteArrayOf(1, 2, 3)) == true
    }
    check("after overflow the retained prefix never gains holes") {
        val store = TerrainLayerStore(maxRetainedBytes = 4)
        store.apply(layer(0x4C, 1, 2, 3), 1L)
        store.apply(layer(0x4C, 4, 5), 2L)
        // A later 1-byte chunk would fit the cap alone,
        // but retaining it would hole the stream.
        store.apply(layer(0x4C, 6), 3L)
        store.retainedChunks == 1 && store.receivedMessages == 3L &&
            store.chunksFor(0x4C).map { it.sequence } == listOf(0L)
    }
    check("chunk exactly filling the cap is retained") {
        val store = TerrainLayerStore(maxRetainedBytes = 4)
        store.apply(layer(0x4C, 1, 2), 1L)
        store.apply(layer(0x57, 3, 4), 2L)
        !store.overflowed && store.retainedBytes == 4 &&
            store.retainedChunks == 2
    }
    check("clear forgets the stream and its counters") {
        val store = TerrainLayerStore(maxRetainedBytes = 2)
        store.apply(layer(0x4C, 1, 2, 3), 1L)
        val v = store.version
        store.clear()
        store.retainedChunks == 0 && store.retainedBytes == 0 &&
            store.receivedMessages == 0L && store.receivedBytes == 0L &&
            !store.overflowed && store.types().isEmpty() &&
            store.version == v + 1
    }
    check("clear on an untouched store does not bump version") {
        val store = TerrainLayerStore()
        store.clear()
        store.version == 0L
    }
    check("after clear the stream restarts at sequence zero") {
        val store = TerrainLayerStore()
        store.apply(layer(0x4C, 1), 1L)
        store.clear()
        store.apply(layer(0x57, 2), 2L)
        store.latestChunk(0x57)?.sequence == 0L &&
            store.types() == setOf(0x57)
    }
    check("session lands chunks in its terrain store") {
        val s = session()
        val ok = s.applyTerrainLayer(layer(0x4C, 1, 2), 50_000L)
        ok && s.terrainLayers.retainedChunks == 1 &&
            s.terrainLayers.latestChunk(0x4C)?.receivedAtMs == 50_000L
    }
    check("clearWorld drops the old region's terrain") {
        val s = session()
        s.applyTerrainLayer(layer(0x4C, 1), 1L)
        s.clearWorld()
        s.terrainLayers.retainedChunks == 0 &&
            s.terrainLayers.receivedMessages == 0L
    }
    check("disconnect drops terrain and refuses later chunks") {
        val s = session()
        s.applyTerrainLayer(layer(0x4C, 1), 1L)
        s.disconnect()
        val ok = s.applyTerrainLayer(layer(0x4C, 2), 2L)
        !ok && s.terrainLayers.retainedChunks == 0 &&
            s.terrainLayers.receivedMessages == 0L
    }
}
