package app.linkpoint.quest.xr

import app.linkpoint.core.model.CachedMuteList
import app.linkpoint.core.model.MuteEntry
import app.linkpoint.core.model.MuteListCodec
import app.linkpoint.core.model.MuteType
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Outgoing
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

/**
 * M6 parity, step 36 — the grid mute-list seed fetch
 * (docs/M6-MUTE-SEED.md).
 *
 * Pure Kotlin, no Android imports: the state machine
 * that re-seeds this login's mute set ([VrMute]) from
 * the simulator's own mute list, so a mute made on
 * the flat viewer also suppresses in VR — the step-35
 * follow-up. The flow, all of it the trunk's wire
 * (vendored `Messages` builders + decodes):
 *
 * - `request` sends `MuteListRequest` (Low 262,
 *   reliable) carrying the CRC of the list we have
 *   cached (`MuteListCodec.crc32`, 0 when we have
 *   none). The simulator answers one of three ways:
 *   - `UseCachedMuteList` (Low 319): our copy is
 *     current — seed from the cache, no download.
 *   - `MuteListUpdate` (Low 318): a file is ready —
 *     `requestXfer` (Low 156, `LL_PATH_CACHE`) starts
 *     the download, and `SendXferPacket` (High 18)
 *     chunks carry it, each confirmed
 *     (`ConfirmXferPacket`, High 19, unreliable).
 *   - a `GenericMessage` with method
 *     `"emptymutelist"`: the list is empty — seed
 *     empty.
 * - Packet 0 prefixes a 4-byte S32 total size (the
 *   trunk's `sendXferPacket` builder is the mirror);
 *   the last packet carries the EOF bit
 *   (`0x80000000`). Completion parses the bytes as
 *   the pipe-delimited mute file
 *   (`MuteListCodec.parse`) and seeds the object-type
 *   entries — and, since M6 step 53
 *   (docs/M6-MUTE-RESIDENT.md), the resident-type
 *   entries too. Group / by-name entries are parsed
 *   (and cached, in the raw text) but never suppress
 *   anything: this step mutes objects and residents
 *   only, the step-35 + step-53 scope.
 *
 * Honesty rules, all harness-checked:
 * - The xfer id is ours: an incrementing counter
 *   from 1, one per download. A packet for another
 *   id — another transfer's, or a stale download's —
 *   is ignored, never appended.
 * - Packets arrive in order on the circuit. A
 *   duplicate is re-confirmed, never appended
 *   twice; a gap fails the fetch (no seed, no
 *   partial list) and a later request starts clean.
 * - The download completes only when the EOF packet
 *   lands with exactly the announced size — a
 *   truncated file fails, never seeds half a list.
 * - A simulator abort fails the fetch the same way.
 * - The seed never unmutes: the caller merges it
 *   (`VrMute.withSeeded`) — a mute made in VR
 *   before the seed lands survives it.
 * - Best-effort, no timeout, no retry: a simulator
 *   that never answers the request leaves the local
 *   set as it is — the wearer can still mute in VR.
 *   A second request while one is in flight sends
 *   nothing; a second `MuteListUpdate` while a
 *   download runs is ignored (the in-flight file
 *   is already the newer list in the common case).
 * - A shell guard, not a protocol value: a list
 *   larger than 1 MiB fails instead of growing
 *   memory without bound.
 *
 * Step 373 (docs/M6-XFER-ABORT.md): a download this
 * fetch abandons mid-transfer — a gap, a first packet
 * with no size prefix, an out-of-range size, an
 * overrun, the 1 MiB guard — now sends the vendored
 * `Messages.abortXfer` (AbortXfer, Low 157, reliable)
 * for its xfer id instead of leaving the simulator
 * retransmitting unconfirmed packets until its retry
 * window ends the transfer. The rule is exact: abort
 * rides every abandonment where the final packet was
 * NOT confirmed; a truncated EOF is confirmed first
 * and then failed, so no abort follows it — the
 * simulator already finished. A simulator abort is
 * never echoed back. The contents fetch
 * ([TaskInventoryFetch]) shares the rule and the
 * helper below.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * The Result word our AbortXfer carries (step 373):
 * the message layout (message_template.msg / the SL
 * wiki's AbortXfer page) is XferID + Result with no
 * code table vendored anywhere in this tree, and no
 * code is claimed here — 0, rather than an invented
 * reason. The simulator ends the transfer on the id;
 * nothing in this shell reads a Result back (the
 * inbound arm keys on the id alone).
 */
const val XFER_ABORT_RESULT: Int = 0

/** The AbortXfer send for an abandoned download (step 373) — reliable, [XFER_ABORT_RESULT]. */
fun xferAbortSend(xferId: Long): Outgoing =
    Messages.abortXfer(xferId, XFER_ABORT_RESULT)

/** The grid's mute list, reduced to what VR suppresses: the object-type and resident-type entries. */
data class MuteListSeed(
    /** The object ids that suppress dialogs / permission requests ([VrMute]). */
    val objectIds: Set<UUID>,
    /** The resident ids that suppress their IMs, offers, lures and typing ([VrMute], M6 step 53). */
    val residentIds: Set<UUID> = emptySet(),
    /** The group ids that suppress their lines and notices ([VrMute], M6 step 63). */
    val groupIds: Set<UUID> = emptySet(),
    /** The full parsed list — every type — as the file carries it. */
    val entries: List<MuteEntry>,
    /** The `LLCRC` of the file bytes, for the next `MuteListRequest`. */
    val crc: Long,
    /** The file text as downloaded, for the cache store. */
    val rawText: String,
) {
    // The muted names and the raw list text never
    // ride a toString (M6 step 512).
    override fun toString(): String =
        "MuteListSeed(objectIds=<redacted:${objectIds.size}>, " +
            "residentIds=<redacted:${residentIds.size}>, " +
            "groupIds=<redacted:${groupIds.size}>, " +
            "entries=<redacted:${entries.size}>, crc=$crc, " +
            "rawText=<redacted>)"
}

/**
 * One step of the fetch: the outgoings to send on
 * the circuit, and — when the step completes the
 * seed — the seed itself. `failed` names a fetch
 * that ended without a seed (the caller sends
 * nothing more for it; a later request starts
 * clean).
 */
data class MuteListFetchResult(
    val sends: List<Outgoing> = emptyList(),
    val seed: MuteListSeed? = null,
    val failed: String? = null,
) {
    // The mute-list seed and failure text never
    // ride a toString (M6 step 512).
    override fun toString(): String =
        "MuteListFetchResult(sends=<redacted:${sends.size}>, " +
            "seed=${if (seed == null) null else "<redacted>"}, " +
            "failed=${if (failed == null) null else "<redacted>"})"
}

/**
 * The mute-list seed fetch: one request → one
 * answer → at most one download. Single-threaded
 * by construction — the region connect feeds it
 * from its message-collection scope only.
 */
class MuteListFetch {
    /** The fetch's phase: idle, waiting for the simulator's answer, or downloading. */
    enum class State { IDLE, REQUESTED, DOWNLOADING }

    companion object {
        /** The `GenericMessage` method the simulator sends when the mute list is empty. */
        const val EMPTY_LIST_METHOD: String = "emptymutelist"

        /**
         * Shell guard on a downloaded mute list (not a
         * protocol value): a list is a small text file;
         * anything larger is a broken or hostile
         * simulator, and the fetch fails instead of
         * growing memory without bound.
         */
        const val MAX_MUTE_LIST_BYTES: Int = 1_048_576
    }

    var state: State = State.IDLE
        private set

    /** The xfer id the next download takes (one per download, from 1). */
    private var nextXferId: Long = 1L

    /** The xfer id of the download in flight, 0 when none. */
    private var downloadXferId: Long = 0L

    /** The total size packet 0 announced, null until it lands. */
    private var expectedSize: Int? = null

    /** The next packet number the download accepts. */
    private var nextPacket: Int = 0

    /** The file bytes so far (packet 0's size prefix stripped). */
    private val received = ByteArrayOutputStream()

    /**
     * Ask the simulator for the mute list: a reliable
     * `MuteListRequest` carrying [cachedCrc] — the CRC
     * of the list we have cached, 0 when we have none.
     * Sends nothing when a request (or a download) is
     * already in flight — the simulator answers once.
     */
    fun request(agentId: UUID, sessionId: UUID, cachedCrc: Long): MuteListFetchResult {
        if (state != State.IDLE) return MuteListFetchResult()
        state = State.REQUESTED
        return MuteListFetchResult(
            sends = listOf(Messages.muteListRequest(agentId, sessionId, cachedCrc)),
        )
    }

    /**
     * The simulator announced a mute list file: start
     * its Xfer download (`RequestXfer`,
     * `LL_PATH_CACHE`). Ignored while a download runs
     * — the in-flight file is already the newer list
     * in the common case. A blank filename fails the
     * fetch: there is nothing to download.
     */
    fun onMuteListUpdate(filename: String): MuteListFetchResult {
        if (state == State.DOWNLOADING) return MuteListFetchResult()
        if (filename.isBlank()) {
            state = State.IDLE
            return MuteListFetchResult(failed = "simulator announced an empty mute list filename")
        }
        val xferId = nextXferId++
        downloadXferId = xferId
        expectedSize = null
        nextPacket = 0
        received.reset()
        state = State.DOWNLOADING
        return MuteListFetchResult(sends = listOf(Messages.requestXfer(xferId, filename)))
    }

    /**
     * The simulator confirmed our cached list is
     * current: seed from it, no download. With no
     * cache — the simulator's CRC is 0, the list is
     * empty — seed empty. Only meaningful as the
     * answer to our request; a stray confirmation
     * otherwise is ignored.
     */
    fun onUseCached(cached: CachedMuteList?): MuteListFetchResult {
        if (state != State.REQUESTED) return MuteListFetchResult()
        state = State.IDLE
        return MuteListFetchResult(seed = seedFrom(cached?.rawText ?: "", cached?.crc ?: 0L))
    }

    /**
     * The simulator says the list is empty
     * (`GenericMessage "emptymutelist"`): seed empty.
     * Only meaningful as the answer to our request; a
     * stray announcement otherwise is ignored.
     */
    fun onEmptyList(): MuteListFetchResult {
        if (state != State.REQUESTED) return MuteListFetchResult()
        state = State.IDLE
        return MuteListFetchResult(seed = seedFrom("", 0L))
    }

    /**
     * One Xfer chunk. A packet for another transfer —
     * or when no download runs — is ignored. A
     * duplicate is re-confirmed, never appended
     * twice. A gap fails the fetch: no seed, no
     * partial list, and a later request starts clean;
     * step 373 sends AbortXfer for the abandoned
     * download, as every unconfirmed abandonment in
     * this method does. The EOF packet
     * completes the seed only when the bytes landed
     * match the size packet 0 announced.
     */
    fun onPacket(packet: Incoming.SendXferPacket): MuteListFetchResult {
        if (state != State.DOWNLOADING || packet.xferId != downloadXferId) {
            return MuteListFetchResult()
        }
        if (packet.packetNum < nextPacket) {
            // Duplicate (a retransmit we already confirmed):
            // confirm again, append nothing.
            return MuteListFetchResult(
                sends = listOf(Messages.confirmXferPacket(packet.xferId, packet.packetNum.toLong())),
            )
        }
        if (packet.packetNum > nextPacket) {
            state = State.IDLE
            return MuteListFetchResult(
                sends = listOf(xferAbortSend(downloadXferId)),
                failed = "out-of-order Xfer packet ${packet.packetNum} (expected $nextPacket)",
            )
        }
        var data = packet.data
        if (nextPacket == 0) {
            if (data.size < 4) {
                state = State.IDLE
                return MuteListFetchResult(
                    sends = listOf(xferAbortSend(downloadXferId)),
                    failed = "first Xfer packet has no size prefix",
                )
            }
            val size = ByteBuffer.wrap(data, 0, 4).order(ByteOrder.LITTLE_ENDIAN).int
            if (size < 0 || size > MAX_MUTE_LIST_BYTES) {
                state = State.IDLE
                return MuteListFetchResult(
                    sends = listOf(xferAbortSend(downloadXferId)),
                    failed = "mute list size $size is out of range",
                )
            }
            expectedSize = size
            data = data.copyOfRange(4, data.size)
        }
        received.write(data)
        val total = received.size()
        val expected = expectedSize
        if (expected != null && total > expected) {
            state = State.IDLE
            return MuteListFetchResult(
                sends = listOf(xferAbortSend(downloadXferId)),
                failed = "mute list overran its announced size",
            )
        }
        if (total > MAX_MUTE_LIST_BYTES) {
            state = State.IDLE
            return MuteListFetchResult(
                sends = listOf(xferAbortSend(downloadXferId)),
                failed = "mute list exceeds $MAX_MUTE_LIST_BYTES bytes",
            )
        }
        val sends = listOf(Messages.confirmXferPacket(packet.xferId, packet.packetNum.toLong()))
        nextPacket++
        if (!packet.isLastPacket) return MuteListFetchResult(sends = sends)
        if (expected != null && total != expected) {
            state = State.IDLE
            return MuteListFetchResult(
                sends = sends,
                failed = "truncated mute list: $total of $expected bytes",
            )
        }
        val bytes = received.toByteArray()
        val text = String(bytes, Charsets.UTF_8)
        state = State.IDLE
        return MuteListFetchResult(
            sends = sends,
            seed = seedFrom(text, MuteListCodec.crc32(bytes)),
        )
    }

    /**
     * The simulator aborted the download: the fetch
     * ends without a seed. An abort for another
     * transfer — or when no download runs — is
     * ignored.
     */
    fun onAbort(xferId: Long): MuteListFetchResult {
        if (state != State.DOWNLOADING || xferId != downloadXferId) {
            return MuteListFetchResult()
        }
        state = State.IDLE
        return MuteListFetchResult(failed = "simulator aborted the mute list download")
    }

    /**
     * Forget an in-flight request or download (the
     * circuit is gone — a disconnect or a re-enter
     * teardown — so no answer can arrive for it). A
     * later request starts clean.
     */
    fun reset() {
        state = State.IDLE
        downloadXferId = 0L
        expectedSize = null
        nextPacket = 0
        received.reset()
    }

    /** Build the seed from one file's text + CRC: the object-type, resident-type and group-type entries suppress. */
    private fun seedFrom(rawText: String, crc: Long): MuteListSeed {
        val entries = MuteListCodec.parse(rawText)
        return MuteListSeed(
            objectIds = entries
                .filter { it.type == MuteType.OBJECT }
                .map { it.id }
                .toSet(),
            residentIds = entries
                .filter { it.type == MuteType.AGENT }
                .map { it.id }
                .toSet(),
            groupIds = entries
                .filter { it.type == MuteType.GROUP }
                .map { it.id }
                .toSet(),
            entries = entries,
            crc = crc,
            rawText = rawText,
        )
    }
}
