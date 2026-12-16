package app.linkpoint.quest.session

import app.linkpoint.core.terrain.Heightmap
import app.linkpoint.core.terrain.TerrainDecoder

/**
 * Terrain heightfield model (M6 step 394 —
 * docs/M6-TERRAIN-DECODER.md).
 *
 * Step 392 retained the region's LayerData chunk
 * stream ([TerrainLayerStore]) but decoded none of
 * it, on the survey claim that no trunk decoder
 * existed. That claim was wrong: the trunk has one
 * (`core/terrain/TerrainDecoder.kt` + `BitReader.kt`,
 * with the 256x256 [Heightmap] in the same file),
 * and the flat viewer's session already feeds it
 * (`TerrainDecoder.decode(m.data).patches.forEach(
 * heightmap::put)`, damaged packets caught and
 * dropped). This step vendors those two files
 * byte-identical (pins in docs/SEAM.md) and wires
 * the retained stream into them; no decoder constant
 * is re-derived here.
 *
 * The invariant this model keeps: the heightfield
 * is always exactly the decode of the store's
 * retained prefix, in arrival order. A chunk is
 * decoded incrementally only when the store retained
 * it; a chunk past the retention cap is counted by
 * the store but never decoded here, so the
 * heightfield can never silently claim terrain from
 * a stream whose middle was dropped. [replay]
 * rebuilds from the retained stream whole and must
 * agree with the incremental path.
 *
 * Honesty counters: a chunk the decoder rejects
 * (truncated, unsupported patch size, patch outside
 * the region) counts as [damagedChunks] and
 * contributes nothing — the decoder throws rather
 * than returning the patches before the damage, so
 * a damaged chunk's earlier patches are lost with
 * it, exactly as in the trunk. A chunk whose
 * payload header names a non-land layer decodes to
 * zero patches and counts as [nonLandChunks]; the
 * payload's own type byte governs, as in the trunk,
 * not the message's outer type byte.
 * [isCompleteTerrain] is true only when every patch
 * arrived AND the retained stream is whole (not
 * overflowed, no damaged chunk): a full grid built
 * from a prefix is still a prefix.
 *
 * Per-region like the store: the session clears it
 * on clearWorld and disconnect. Nothing is sent
 * back; nothing renders from it yet.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
class TerrainHeightfield {
    /** The decoded 256x256 height samples. */
    val heightmap = Heightmap()

    /** Retained chunks fed to the decoder. */
    var decodedChunks: Long = 0
        private set

    /** Patches applied to [heightmap]. */
    var decodedPatches: Long = 0
        private set

    /** Chunks the decoder rejected whole. */
    var damagedChunks: Long = 0
        private set

    /** Chunks whose payload header is not land. */
    var nonLandChunks: Long = 0
        private set

    /**
     * True while the store's retained stream is a
     * prefix only (its cap was exceeded): the
     * heightfield then describes part of the
     * region's terrain history, never the whole.
     */
    var streamOverflowed: Boolean = false
        private set

    /** Patches present in the grid, 0..256. */
    val patchCount: Int get() = heightmap.patchCount

    /** Every patch present, stream whole, none damaged. */
    val isCompleteTerrain: Boolean
        get() = heightmap.isComplete && !streamOverflowed &&
            damagedChunks == 0L

    /** Height at a region position, or null if unarrived. */
    fun heightAt(x: Float, y: Float): Float? = heightmap.at(x, y)

    /**
     * Decode one retained chunk into the heightfield.
     * Callers must pass only chunks the store retained
     * (see the class invariant); [streamOverflowed]
     * mirrors the store's state after that chunk.
     */
    fun applyRetained(chunk: TerrainLayerChunk, storeOverflowed: Boolean) {
        streamOverflowed = storeOverflowed
        decodeInto(chunk.data)
    }

    /**
     * A chunk arrived past the retention cap: counted
     * by the store, not retained, deliberately not
     * decoded — but the heightfield must now read as
     * a prefix only.
     */
    fun noteStreamOverflowed() {
        streamOverflowed = true
    }

    /**
     * Rebuild whole from the store's retained stream
     * in arrival order, discarding current heights.
     * Must agree with the incremental path over the
     * same retained prefix.
     */
    fun replay(store: TerrainLayerStore) {
        heightmap.clear()
        decodedChunks = 0
        decodedPatches = 0
        damagedChunks = 0
        nonLandChunks = 0
        streamOverflowed = store.overflowed
        for (chunk in store.chunks()) decodeInto(chunk.data)
    }

    private fun decodeInto(data: ByteArray) {
        decodedChunks++
        val group = try {
            TerrainDecoder.decode(data)
        } catch (_: IllegalArgumentException) {
            damagedChunks++
            return
        }
        if (group.type != TerrainDecoder.LAYER_LAND) {
            nonLandChunks++
            return
        }
        for (patch in group.patches) {
            heightmap.put(patch)
            decodedPatches++
        }
    }

    /** Forget the region's terrain whole (crossing / disconnect). */
    fun clear() {
        heightmap.clear()
        decodedChunks = 0
        decodedPatches = 0
        damagedChunks = 0
        nonLandChunks = 0
        streamOverflowed = false
    }
}
