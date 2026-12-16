package app.linkpoint.quest.session

import app.linkpoint.core.net.Incoming

/**
 * TerrainLayer (LayerData) dispatch + store (M6
 * step 392 — docs/M6-TERRAIN-LAYER.md).
 *
 * The gap: `TerrainLayer` (LayerData, High 11) was
 * the last decoded `Incoming` type with no
 * RegionConnect arm — the vendored trunk decodes it
 * whole (a U8 layer type plus a Variable-2 payload)
 * but every message fell into the else-drop, so the
 * shell retained no terrain data at all.
 *
 * What this is, honestly: a store, not a decoder.
 * (Step 392 believed no trunk decoder existed;
 * step 394 found and vendored it — see
 * TerrainHeightfield. This store remains the
 * retained stream that decoder replays.) LayerData
 * payloads are a stream of compressed patches per
 * layer type, not a whole heightfield per message,
 * so keeping only the latest chunk per type would
 * silently discard earlier patches and could never
 * reconstruct the terrain. Instead the store retains
 * the ordered chunk stream per raw layer type —
 * exactly as decoded, bytes copied — so the future
 * heightfield decoder can replay it in arrival
 * order. The raw type byte is carried uninterpreted:
 * no layer-type table exists in the trunk to name
 * land/water/wind/cloud from, and guessing one here
 * would be faking protocol knowledge.
 *
 * Retention is bounded ([maxRetainedBytes] across
 * all types): a long session's terrain updates must
 * not grow memory without limit on the headset.
 * Once the cap would be exceeded the store stops
 * retaining and sets [overflowed] — the retained
 * chunks stay an honest prefix of the stream, never
 * a silently holed middle — while the received
 * counters keep counting, so a reader can tell
 * "complete stream retained" from "prefix only".
 * Terrain is per-region, so the session clears the
 * store on clearWorld (crossing) and disconnect,
 * like the viewer-time clock; a stale region's
 * patches must never be replayed as the new one's.
 *
 * Nothing is sent back: LayerData is the grid
 * telling us, never a question to answer.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One retained LayerData chunk, in arrival order. */
data class TerrainLayerChunk(
    /** Raw U8 layer type as decoded, uninterpreted. */
    val type: Int,
    /** Payload bytes exactly as decoded (a copy). */
    val data: ByteArray,
    /** Global arrival sequence within the store, from 0. */
    val sequence: Long,
    /** Wall-clock ms when the message arrived. */
    val receivedAtMs: Long,
) {
    override fun equals(other: Any?): Boolean =
        other is TerrainLayerChunk && type == other.type &&
            data.contentEquals(other.data) &&
            sequence == other.sequence &&
            receivedAtMs == other.receivedAtMs

    override fun hashCode(): Int {
        var h = type
        h = 31 * h + data.contentHashCode()
        h = 31 * h + sequence.hashCode()
        h = 31 * h + receivedAtMs.hashCode()
        return h
    }
}

/**
 * Bounded ordered retention of one region's decoded
 * LayerData chunks, keyed by raw layer type. Pure:
 * no circuit, no decoder, no renderer — the harness
 * drives it directly.
 */
class TerrainLayerStore(
    /** Cap on retained payload bytes across all types. */
    val maxRetainedBytes: Int = DEFAULT_MAX_RETAINED_BYTES,
) {
    private val chunks = ArrayList<TerrainLayerChunk>()
    private var nextSequence = 0L

    /** Accepted messages, retained or past the cap. */
    var receivedMessages: Long = 0
        private set

    /** Accepted payload bytes, retained or past the cap. */
    var receivedBytes: Long = 0
        private set

    /** Payload bytes currently retained. */
    var retainedBytes: Int = 0
        private set

    /**
     * True once a chunk did not fit under the cap and
     * retention stopped: [chunksFor] is then a prefix
     * of the stream, not the whole of it.
     */
    var overflowed: Boolean = false
        private set

    /**
     * Bumps whenever the retained set changes, so a
     * future terrain renderer can tell a replay is
     * owed without diffing chunks.
     */
    var version: Long = 0
        private set

    /**
     * Land one decoded `TerrainLayer` anchored at
     * [receivedAtMs]. Returns false, store untouched,
     * for an empty payload (no patch in it) or a type
     * outside the U8 range the wire can carry (only
     * constructible by hand). An accepted chunk past
     * the retention cap still counts as received and
     * returns true, but is not retained and sets
     * [overflowed].
     */
    fun apply(message: Incoming.TerrainLayer, receivedAtMs: Long): Boolean {
        if (message.type !in 0..255) return false
        if (message.data.isEmpty()) return false
        receivedMessages++
        receivedBytes += message.data.size
        if (overflowed || retainedBytes + message.data.size > maxRetainedBytes) {
            overflowed = true
            return true
        }
        chunks += TerrainLayerChunk(
            type = message.type,
            data = message.data.copyOf(),
            sequence = nextSequence++,
            receivedAtMs = receivedAtMs,
        )
        retainedBytes += message.data.size
        version++
        return true
    }

    /** Raw layer types with at least one retained chunk. */
    fun types(): Set<Int> = chunks.mapTo(LinkedHashSet()) { it.type }

    /** Every retained chunk in arrival order (copies) — the decoder's replay stream. */
    fun chunks(): List<TerrainLayerChunk> =
        chunks.map { it.copy(data = it.data.copyOf()) }

    /** Retained chunks of [type] in arrival order (copies). */
    fun chunksFor(type: Int): List<TerrainLayerChunk> =
        chunks.filter { it.type == type }
            .map { it.copy(data = it.data.copyOf()) }

    /** The most recent retained chunk of [type], or null. */
    fun latestChunk(type: Int): TerrainLayerChunk? =
        chunks.lastOrNull { it.type == type }
            ?.let { it.copy(data = it.data.copyOf()) }

    /** Retained chunk count across all types. */
    val retainedChunks: Int get() = chunks.size

    /** Forget the region's stream whole (crossing / disconnect). */
    fun clear() {
        if (chunks.isEmpty() && receivedMessages == 0L && !overflowed) return
        chunks.clear()
        nextSequence = 0
        receivedMessages = 0
        receivedBytes = 0
        retainedBytes = 0
        overflowed = false
        version++
    }

    companion object {
        /**
         * 4 MiB of retained patches: far beyond one
         * region's initial LayerData burst, small
         * enough to hold on a headset indefinitely.
         */
        const val DEFAULT_MAX_RETAINED_BYTES: Int = 4 * 1024 * 1024
    }
}
