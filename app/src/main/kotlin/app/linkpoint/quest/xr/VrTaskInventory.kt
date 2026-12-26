package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryItem
import app.linkpoint.core.model.TaskInventoryItem
import app.linkpoint.core.model.TaskInventoryParser
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Outgoing
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.math.max

/**
 * M6 parity, step 189 — one object's task inventory from VR
 * (docs/M6-TASK-INVENTORY.md).
 *
 * Pure Kotlin, no Android imports: an object's contents —
 * the scripts and notecards (and everything else) inside
 * it — as the grid sends them, over the trunk's
 * `RequestTaskInventory` (Low 289) / `ReplyTaskInventory`
 * (Low 290) pair and the Xfer download the reply names,
 * parsed by the vendored trunk's `TaskInventoryParser`.
 * The inspector (M6 step 81) shows the object's
 * properties; this is the step that opens the object
 * itself — a tap on a script row reads the script in the
 * step-177 reader, a tap on a notecard row reads the card
 * in the step-176 reader, a tap on a texture row previews
 * the picture in the step-180 preview (step 193), a tap
 * on a sound row plays the sound in the step-181 preview
 * (step 194), a tap on an animation row plays or stops it
 * the step-33 way (step 195), a tap on a calling-card row
 * opens the resident's profile the step-179 way (step
 * 197), and every other kind answers
 * "NOT READABLE"
 * on the view's status line instead of opening a reader
 * it cannot fill.
 *
 * The flow, all of it the trunk's wire (vendored
 * `Messages` builders + decodes + parser):
 *
 * - `request` sends `RequestTaskInventory` (Low 289,
 *   reliable) carrying the object's local id — the
 *   activity resolves it from the world snapshot the
 *   take flow's way (`snapshotProvider.snapshot()
 *   .objects.firstOrNull { it.fullId == objectId }
 *   ?.localId`), so an object the snapshot lost reads
 *   "OBJECT GONE" instead of a request for an id the
 *   grid would not recognise.
 * - The simulator answers `ReplyTaskInventory` (Low
 *   290): the task id, a serial, and the filename of
 *   the task-inventory file. `onReplyTaskInventory`
 *   starts its Xfer download (`RequestXfer`, Low 156,
 *   `LL_PATH_CACHE`) — the mute seed's shape (M6 step
 *   36), and Lumiya's `SLTaskInventories` does exactly
 *   this: the reply's filename goes to its xfer
 *   manager.
 * - `SendXferPacket` (High 18) chunks carry the file,
 *   each confirmed (`ConfirmXferPacket`, High 19,
 *   unreliable). Packet 0 prefixes a 4-byte S32 total
 *   size; the last packet carries the EOF bit
 *   (`0x80000000`). Completion parses the bytes as the
 *   `taskinventory` text (`TaskInventoryParser.parse`)
 *   — `inv_item` blocks, scripts first then by name
 *   (the parser's order, not this file's).
 *
 * Honesty rules, all harness-checked, the mute seed's
 * discipline carried over:
 * - The xfer id is ours: an incrementing counter
 *   from 1, one per download. A packet for another
 *   id — another transfer's, or a stale download's —
 *   is ignored, never appended.
 * - Packets arrive in order on the circuit. A
 *   duplicate is re-confirmed, never appended
 *   twice; a gap fails the fetch (no contents, no
 *   partial list) and a later request starts clean.
 * - The download completes only when the EOF packet
 *   lands with exactly the announced size — a
 *   truncated file fails, never lists half an object.
 * - A simulator abort fails the fetch the same way.
 * - Best-effort, no retry: a simulator that never
 *   answers the request ages out on the record clock
 *   (M6 step 847 — [VrTaskContents
 *   .expireAskIfTimedOut]), marking the object failed
 *   so REFRESH / reopen can ask again instead of
 *   reading LOADING... for the login. A second
 *   request while one is in
 *   flight sends nothing (the connect resets an
 *   in-flight fetch for another object first — the
 *   reset keeps the counter moving, so the abandoned
 *   download's stale packets can never match the new
 *   download's id).
 * - A shell guard, not a protocol value: a file
 *   larger than 1 MiB fails instead of growing
 *   memory without bound.
 * - The fetch never shares an xfer id with the mute
 *   seed's download: the connect refuses a contents
 *   request while the mute fetch is not idle, so the
 *   two downloads can never run with the same id
 *   (each fetch counts from 1). The mute seed runs
 *   once per connect, before any inspect can happen,
 *   so the refusal is a sub-second window the wearer
 *   retries with one more tap.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many contents rows the panel shows per page — the lists' nine rows. */
const val TASK_CONTENTS_PANEL_VISIBLE_ROWS: Int = 9

/** One step of the fetch: the outgoings to send on the circuit, and — when the step completes the list — the contents itself. `failed` names a fetch that ended without a list (the caller sends nothing more for it; a later request starts clean). */
data class TaskInventoryFetchResult(
    val sends: List<Outgoing> = emptyList(),
    val items: List<TaskInventoryItem>? = null,
    val failed: String? = null,
) {
    // The contents items and failure text
    // never ride a toString (M6 step 511).
    override fun toString(): String =
        "TaskInventoryFetchResult(" +
            "sends=<redacted:${sends.size}>, " +
            "items=${items?.let { "<redacted:${it.size}>" }}, " +
            "failed=${if (failed == null) null else "<redacted>"})"
}

/**
 * One object's task-inventory fetch: one request → one
 * reply → at most one download. Single-threaded by
 * construction — the region connect feeds it from its
 * message-collection scope only.
 */
class TaskInventoryFetch {
    /** The fetch's phase: idle, waiting for the simulator's reply, or downloading. */
    enum class State { IDLE, REQUESTED, DOWNLOADING }

    companion object {
        /**
         * Shell guard on a downloaded task-inventory file
         * (not a protocol value): a contents list is a
         * small text file; anything larger is a broken or
         * hostile simulator, and the fetch fails instead of
         * growing memory without bound — the mute seed's
         * 1 MiB guard, the same shape.
         */
        const val MAX_TASK_INVENTORY_BYTES: Int = 1_048_576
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
     * Ask the simulator for one object's contents: a
     * reliable `RequestTaskInventory` carrying [localId].
     * Sends nothing when a request (or a download) is
     * already in flight — the simulator answers once.
     */
    fun request(agentId: UUID, sessionId: UUID, localId: Long): TaskInventoryFetchResult {
        if (state != State.IDLE) return TaskInventoryFetchResult()
        state = State.REQUESTED
        return TaskInventoryFetchResult(
            sends = listOf(Messages.requestTaskInventory(agentId, sessionId, localId)),
        )
    }

    /**
     * The simulator answered with the contents file's
     * name: start its Xfer download (`RequestXfer`,
     * `LL_PATH_CACHE`). Ignored while a download runs —
     * the in-flight file is already the newer list in
     * the common case. A blank filename fails the fetch:
     * there is nothing to download. Only meaningful as
     * the answer to our request; a stray reply otherwise
     * is ignored.
     */
    fun onReplyTaskInventory(reply: Incoming.ReplyTaskInventory): TaskInventoryFetchResult {
        if (state != State.REQUESTED) return TaskInventoryFetchResult()
        if (reply.filename.isBlank()) {
            state = State.IDLE
            return TaskInventoryFetchResult(failed = "simulator announced an empty contents filename")
        }
        val xferId = nextXferId++
        downloadXferId = xferId
        expectedSize = null
        nextPacket = 0
        received.reset()
        state = State.DOWNLOADING
        return TaskInventoryFetchResult(sends = listOf(Messages.requestXfer(xferId, reply.filename)))
    }

    /**
     * One Xfer chunk. A packet for another transfer —
     * or when no download runs — is ignored. A
     * duplicate is re-confirmed, never appended
     * twice. A gap fails the fetch: no contents, no
     * partial list, and a later request starts clean;
     * step 373 (docs/M6-XFER-ABORT.md) sends AbortXfer
     * for the abandoned download, as every unconfirmed
     * abandonment in this method does — the mute
     * fetch's rule, shared. The EOF packet
     * completes the list only when the bytes landed
     * match the size packet 0 announced.
     */
    fun onPacket(packet: Incoming.SendXferPacket): TaskInventoryFetchResult {
        if (state != State.DOWNLOADING || packet.xferId != downloadXferId) {
            return TaskInventoryFetchResult()
        }
        if (packet.packetNum < nextPacket) {
            // Duplicate (a retransmit we already confirmed):
            // confirm again, append nothing.
            return TaskInventoryFetchResult(
                sends = listOf(Messages.confirmXferPacket(packet.xferId, packet.packetNum.toLong())),
            )
        }
        if (packet.packetNum > nextPacket) {
            state = State.IDLE
            return TaskInventoryFetchResult(
                sends = listOf(xferAbortSend(downloadXferId)),
                failed = "out-of-order Xfer packet ${packet.packetNum} (expected $nextPacket)",
            )
        }
        var data = packet.data
        if (nextPacket == 0) {
            if (data.size < 4) {
                state = State.IDLE
                return TaskInventoryFetchResult(
                    sends = listOf(xferAbortSend(downloadXferId)),
                    failed = "first Xfer packet has no size prefix",
                )
            }
            val size = ByteBuffer.wrap(data, 0, 4).order(ByteOrder.LITTLE_ENDIAN).int
            if (size < 0 || size > MAX_TASK_INVENTORY_BYTES) {
                state = State.IDLE
                return TaskInventoryFetchResult(
                    sends = listOf(xferAbortSend(downloadXferId)),
                    failed = "contents size $size is out of range",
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
            return TaskInventoryFetchResult(
                sends = listOf(xferAbortSend(downloadXferId)),
                failed = "contents overran its announced size",
            )
        }
        if (total > MAX_TASK_INVENTORY_BYTES) {
            state = State.IDLE
            return TaskInventoryFetchResult(
                sends = listOf(xferAbortSend(downloadXferId)),
                failed = "contents exceeds $MAX_TASK_INVENTORY_BYTES bytes",
            )
        }
        val sends = listOf(Messages.confirmXferPacket(packet.xferId, packet.packetNum.toLong()))
        nextPacket++
        if (!packet.isLastPacket) return TaskInventoryFetchResult(sends = sends)
        if (expected != null && total != expected) {
            state = State.IDLE
            return TaskInventoryFetchResult(
                sends = sends,
                failed = "truncated contents: $total of $expected bytes",
            )
        }
        val bytes = received.toByteArray()
        val text = String(bytes, Charsets.UTF_8)
        state = State.IDLE
        return TaskInventoryFetchResult(
            sends = sends,
            items = TaskInventoryParser.parse(text),
        )
    }

    /**
     * The simulator aborted the download: the fetch
     * ends without a list. An abort for another
     * transfer — or when no download runs — is
     * ignored.
     */
    fun onAbort(xferId: Long): TaskInventoryFetchResult {
        if (state != State.DOWNLOADING || xferId != downloadXferId) {
            return TaskInventoryFetchResult()
        }
        state = State.IDLE
        return TaskInventoryFetchResult(failed = "simulator aborted the contents download")
    }

    /**
     * Forget an in-flight request or download (the
     * circuit is gone — a disconnect or a re-enter
     * teardown — so no answer can arrive for it, or
     * the wearer opened another object's contents and
     * this download is abandoned). A later request
     * starts clean. The xfer-id counter is NOT reset:
     * it keeps moving, so the abandoned download's
     * stale packets can never match the next
     * download's id.
     */
    fun reset() {
        state = State.IDLE
        downloadXferId = 0L
        expectedSize = null
        nextPacket = 0
        received.reset()
    }

    /**
     * Abandon an in-flight fetch while the circuit
     * still stands (step 373 — the wearer opened
     * another object's contents): a download in
     * flight gets its AbortXfer send so the simulator
     * stops retransmitting it; a request not yet
     * answered has no xfer to abort and sends nothing.
     * Either way the fetch resets, counter unmoved
     * back — the abandoned download's stale packets
     * can never match the next download's id. The
     * circuit-teardown path keeps [reset]: there is
     * no circuit left to abort on.
     */
    fun abandon(): TaskInventoryFetchResult {
        val sends = if (state == State.DOWNLOADING) {
            listOf(xferAbortSend(downloadXferId))
        } else {
            emptyList()
        }
        reset()
        return TaskInventoryFetchResult(sends = sends)
    }
}

/**
 * One object's contents this login, keyed by object id —
 * an immutable value, so one volatile write swaps the
 * whole cache (the profile discipline): the region scope
 * writes it (the task-inventory listener) while the loop
 * thread reads it (the pixels provider) and the loop
 * thread writes it too (opening a contents view marks it
 * loading) — no torn reads. [loading] is the ids with a
 * request in flight; [failed] the ids whose last request
 * failed (a failed id retries when the wearer reopens the
 * view — [markLoading] clears the failure, so a retry is
 * never stuck on a stale error). A fresh login starts
 * empty.
 */
data class VrTaskContents(
    val items: Map<UUID, List<TaskInventoryItem>> = emptyMap(),
    val loading: Set<UUID> = emptySet(),
    val failed: Set<UUID> = emptySet(),
) {
    // The cached contents (item names /
    // descriptions) never ride a toString
    // (M6 step 511).
    override fun toString(): String =
        "VrTaskContents(items=<redacted:${items.size}>, " +
            "loading=$loading, failed=$failed)"

    companion object {
        val EMPTY = VrTaskContents()
    }

    /** The cached contents for [id], or null when none arrived yet. */
    fun itemsFor(id: UUID): List<TaskInventoryItem>? = items[id]

    /** True while a request for [id] is in flight. */
    fun isLoading(id: UUID): Boolean = id in loading

    /** True when [id]'s last request failed (and no retry is in flight). */
    fun hasFailed(id: UUID): Boolean = id in failed

    /**
     * Mark [id] loading — a fresh request, or a retry after a
     * failure (the failure clears, so the retry is never stuck
     * on the old error). A cached list stands: a re-request
     * never drops the contents the wearer already saw.
     */
    fun markLoading(id: UUID): VrTaskContents =
        copy(loading = loading + id, failed = failed - id)

    /**
     * Mark [id] failed — the request had nowhere to go (not
     * connected) — and no longer loading, so the view reads
     * "COULD NOT LOAD" instead of "LOADING..." forever. A
     * cached list stands: a failed re-request never drops the
     * contents the wearer already saw.
     */
    fun markFailed(id: UUID): VrTaskContents =
        copy(loading = loading - id, failed = failed + id)

    /** Record [items] for [id], clearing its loading mark (and any failure — the answer arrived). */
    fun withItems(id: UUID, items: List<TaskInventoryItem>): VrTaskContents =
        copy(
            items = this.items + (id to items),
            loading = loading - id,
            failed = failed - id,
        )

    /**
     * The ask aged out (M6 step 847 —
     * docs/M6-TASK-LANDMARK-TIMEOUT.md): this fetch had
     * no clock at all, so an unanswered
     * RequestTaskInventory (or a download that stalls
     * mid-xfer) stood loading for the login — REFRESH
     * is a no-op while a fetch is in flight and
     * reopening the same object just shows the wedge,
     * so only opening another object ever escaped it.
     * Past the record window ([recordRequestExpired],
     * backwards clock included) a still-loading [id]
     * marks failed — a cached list kept on show — so
     * REFRESH / reopen comes back; inside the window,
     * with no ask outstanding, for another object, or
     * once answered, nothing changes. The activity
     * abandons the connect's fetch beside this, so a
     * retry for the same object is not refused by the
     * dead download still standing there.
     */
    fun expireAskIfTimedOut(
        id: UUID?,
        requestedAtMs: Long,
        nowMs: Long,
    ): VrTaskContents =
        if (id != null && id in loading &&
            recordRequestExpired(requestedAtMs, nowMs)
        ) {
            markFailed(id)
        } else {
            this
        }
}

/**
 * The contents status line when the fetch ages out
 * (M6 step 847): the first ask narrates nothing on
 * the status line (the rows read LOADING...) and a
 * refresh's REFRESHING... is derived in the pixels
 * provider, never stored — so a blank line, or a
 * stored loading narration, is this ask's own and
 * names the miss ([RECORD_STATUS_NO_ANSWER], an
 * error). Anything else stands: a copy/move/delete
 * confirmation or instruction over the re-ask is
 * never wiped by the timeout (step 845's rule), and
 * a request still inside its window keeps its line.
 */
fun taskContentsStatusAfterTimeout(
    currentText: String,
    currentError: Boolean,
    requestedAtMs: Long,
    nowMs: Long,
): Pair<String, Boolean> =
    if (recordRequestExpired(requestedAtMs, nowMs) &&
        (currentText.isBlank() ||
            currentText == RECORD_STATUS_LOADING ||
            currentText == RECORD_STATUS_REFRESHING)
    ) {
        RECORD_STATUS_NO_ANSWER to true
    } else {
        currentText to currentError
    }

/**
 * The row's text: "NAME (TYPE)" — the trunk's
 * `TaskInventoryItem.typeLabel` ("LSL Script",
 * "Notecard", "Texture" ...), the inventory row's shape
 * in the task inventory's own words (the inventory label
 * reads "Script" where this one reads "LSL Script" — the
 * parser's label, not a second table). A blank name reads
 * as the type label alone — never as a blank row — the
 * inventory row's discipline. An animation the echo
 * reports active reads " (PLAYING)" after it (step 196,
 * [isTaskAnimationPlaying]). The item picked for a
 * contents copy reads " (COPY?)" after that (step 201,
 * [isTaskCopyPending]) — the inventory row's step-44
 * mark, so the pick standing behind the destination
 * picker (or after BACK from it) is visible on the row
 * itself, not only implied by the lit COPY arm.
 */
fun taskContentsRowLine(
    item: TaskInventoryItem,
    playingAnimationIds: Set<UUID> = emptySet(),
    pendingCopyId: UUID? = null,
    pendingMoveId: UUID? = null,
    pendingDeleteId: UUID? = null,
): String {
    val base = if (item.name.isBlank()) item.typeLabel else "${item.name} (${item.typeLabel})"
    val playing = if (isTaskAnimationPlaying(item, playingAnimationIds)) "$base (PLAYING)" else base
    val copying = if (isTaskCopyPending(item, pendingCopyId)) "$playing (COPY?)" else playing
    val moving = if (isTaskMovePending(item, pendingMoveId)) "$copying (MOVE?)" else copying
    return if (isTaskDeletePending(item, pendingDeleteId)) "$moving (DELETE?)" else moving
}

/**
 * Whether [item] is the contents-move pick standing
 * (step 202 — docs/M6-TASK-MOVE.md): its item id is the
 * picked one, [isTaskCopyPending]'s rule for the move
 * arm. Keyed on the item id alone; no pick (null) marks
 * nothing. The mark names the pick, never a completed
 * move: it clears with the pick (a successful send,
 * disarming MOVE, open / close, a fresh login).
 */
fun isTaskMovePending(item: TaskInventoryItem, pendingMoveId: UUID?): Boolean =
    pendingMoveId != null && item.itemId == pendingMoveId

/**
 * Whether [item] is the contents-copy pick standing
 * (step 201 — docs/M6-TASK-COPY-PICK-MARK.md): its item
 * id is the picked one. Keyed on the item id alone, the
 * inventory row's pendingCopyId rule — a different item
 * sharing a name or an asset never marks, and no pick
 * (null) marks nothing. The mark names the pick, never
 * a completed copy: it clears with the pick (a
 * successful send, disarming COPY, open / close, a
 * fresh login).
 */
fun isTaskCopyPending(item: TaskInventoryItem, pendingCopyId: UUID?): Boolean =
    pendingCopyId != null && item.itemId == pendingCopyId

/**
 * Whether [item]'s row carries the " (PLAYING)" mark
 * (step 196 — docs/M6-TASK-ANIMATION-PLAYING.md): only a
 * playable animation ([isTaskAnimationItem]) whose asset
 * id the simulator's AvatarAnimation echo currently
 * reports active — the inventory row's step-33 rule, the
 * grid's word, never the tap's, so a refused play never
 * reads as playing and a stop clears the mark on the
 * echo. A non-animation item that happens to share the
 * asset id never marks, and neither does an assetless
 * animation (it could never have played).
 */
fun isTaskAnimationPlaying(item: TaskInventoryItem, playingAnimationIds: Set<UUID>): Boolean =
    isTaskAnimationItem(item) && item.assetId in playingAnimationIds

/**
 * Whether a tap on [item] opens a reader: a script opens
 * the step-177 reader, a notecard the step-176 reader.
 * A texture does not open a reader — it opens the
 * step-180 preview instead ([isTaskTextureItem]) — and a
 * sound does not open a reader either — it plays the
 * step-181 preview instead ([isTaskSoundItem]) — an
 * animation does not open a reader either — it plays or
 * stops the step-33 way ([isTaskAnimationItem]) — and a
 * calling card does not open a reader either — it opens
 * the resident's profile ([isTaskCallingCardItem]) — and
 * a snapshot does not open a reader either — it opens
 * the step-187 preview ([isTaskSnapshotItem]) — and
 * every other kind answers "NOT READABLE" on the view's
 * status line: an object, a landmark or a setting has no
 * reader to open.
 */
fun isTaskItemReadable(item: TaskInventoryItem): Boolean =
    item.isScript || item.isNotecard

/**
 * Whether a tap on [item] opens the texture preview — a
 * texture, asset type 0, keyed on the asset type alone,
 * never the folder: the step-180 rule, the same shape as
 * [app.linkpoint.quest.xr.isTextureItem] for inventory
 * items, so a misfiled texture inside an object previews
 * exactly like one in the inventory. The preview needs
 * only the asset id, which [taskItemToInventoryItem]
 * carries across.
 */
fun isTaskTextureItem(item: TaskInventoryItem): Boolean =
    item.assetType == TEXTURE_ASSET_TYPE

/**
 * Whether a tap on [item] plays the sound preview — a
 * sound, asset type 1, keyed on the asset type alone,
 * never the folder: the step-181 rule, the same shape as
 * [app.linkpoint.quest.xr.isSoundItem] for inventory
 * items, so a misfiled sound inside an object plays
 * exactly like one in the inventory. The preview needs
 * only the asset id, which [taskItemToInventoryItem]
 * carries across — and the status sink is the contents
 * view's own ([isTaskSoundItem] is the kind rule; the
 * activity owns which line the preview writes to).
 */
fun isTaskSoundItem(item: TaskInventoryItem): Boolean =
    item.assetType == SOUND_ASSET_TYPE

/**
 * Whether a tap on [item] plays or stops an animation —
 * an animation, asset type 20, with a real asset id,
 * keyed on the asset type alone, never the folder: the
 * step-33 rule, the same shape as [animationEntryOf] for
 * inventory items, so a misfiled animation inside an
 * object plays exactly like one in the inventory. The
 * asset id is required here (unlike the texture and
 * sound kinds, whose previews refuse a missing asset
 * themselves): `AgentAnimation` carries the asset id
 * and nothing else, so an animation with no asset id
 * could never play — its row stays dim and answers "NOT
 * READABLE" instead of drawing bright for a tap that
 * sends nothing.
 */
fun isTaskAnimationItem(item: TaskInventoryItem): Boolean =
    item.assetType == ANIMATION_ASSET_TYPE && item.assetId != null

/**
 * Whether a tap on [item] opens a resident's profile — a
 * calling card, asset type 2, keyed on the asset type
 * alone, never the folder: the step-179 rule, the same
 * shape as [isCallingCardItem] for inventory items, so a
 * misfiled card inside an object opens its resident
 * exactly like one in the inventory. The profile needs
 * only the asset id (the resident's id,
 * [callingCardPeerIdOf] on the bridged item), which
 * [taskItemToInventoryItem] carries across — no inventory
 * item is needed, unlike a gesture or a landmark, whose
 * wire carries the inventory item id a task item does
 * not have. A card with no asset id still claims the
 * tap: the open refuses "NO RESIDENT" on the contents
 * view's own line, the texture/sound shape, rather than
 * the row answering the generic "NOT READABLE".
 */
fun isTaskCallingCardItem(item: TaskInventoryItem): Boolean =
    item.assetType == CALLING_CARD_ASSET_TYPE

/**
 * Whether a tap on [item] opens the snapshot preview — a
 * snapshot, asset type 15, keyed on the asset type alone,
 * never the folder: the step-187 rule, the same shape as
 * [isSnapshotItem] for inventory items, so a snapshot
 * inside an object previews exactly like one in the
 * inventory. The preview needs only the asset id, which
 * [taskItemToInventoryItem] carries across — no inventory
 * item is needed, unlike a gesture or a landmark, whose
 * wire carries the inventory item id a task item does
 * not have. A snapshot with no asset id still claims the
 * tap: the open refuses "NO ASSET ID" on the preview's
 * own line, the texture shape, rather than the row
 * answering the generic "NOT READABLE". A texture (type
 * 0) is never a snapshot: the kinds stay disjoint even
 * though they share the preview panel.
 */
fun isTaskSnapshotItem(item: TaskInventoryItem): Boolean =
    item.assetType == SNAPSHOT_ASSET_TYPE

/**
 * Whether a tap on [item] opens anything at all: a reader
 * for a script or a notecard, the preview for a texture,
 * the preview for a sound, play/stop for an animation,
 * a resident's profile for a calling card, the preview
 * for a snapshot.
 * Every other kind answers "NOT READABLE" — the row
 * draws bright exactly while this is true, so the
 * wearer sees what opens before tapping.
 */
fun taskContentsRowOpens(item: TaskInventoryItem): Boolean =
    isTaskItemReadable(item) || isTaskTextureItem(item) || isTaskSoundItem(item) ||
        isTaskAnimationItem(item) || isTaskCallingCardItem(item) || isTaskSnapshotItem(item)

/**
 * Whether [item] may be copied out of the object into the
 * wearer's inventory (step 199 —
 * docs/M6-TASK-COPY.md): the item's owner mask carries
 * the COPY bit ([ObjectPermBits.COPY]). The gate is the
 * safety rule, not a courtesy: `MoveTaskInventory`
 * copies a copy-permitted item and MOVES one without —
 * the original leaves the object — so a no-copy item is
 * refused here and never sent, and the wearer is told
 * why instead of silently emptying someone's prim. A
 * mask the grid sent as zero refuses too: unknown is not
 * permission.
 */
fun canCopyTaskItem(item: TaskInventoryItem): Boolean =
    item.ownerMask and ObjectPermBits.COPY != 0L

/**
 * The status line for a copy tap on [item] once the send
 * has gone out — "COPIED <name>" (the type label when
 * the name is blank, the row line's discipline), or the
 * refusal when the item may not be copied. The grid
 * sends no acknowledgement for MoveTaskInventory, so
 * the line names the request, never a confirmed arrival
 * — the inventory copy's step-44 honesty.
 */
fun taskCopyStatus(item: TaskInventoryItem): String =
    if (canCopyTaskItem(item)) {
        "COPIED ${item.name.ifBlank { item.typeLabel }}"
    } else {
        "NO COPY PERM"
    }

/**
 * What a tap on a contents row means while the COPY arm
 * is latched (step 200 — docs/M6-TASK-COPY-DESTINATION.md):
 * the destination-folder picker opens for a copyable
 * item, or the tap refuses before any picker — a no-copy
 * item, or no inventory skeleton to copy into.
 */
sealed interface TaskCopyPick {
    /** The item may not be copied — "NO COPY PERM", nothing sent, no picker. */
    object NoCopyPerm : TaskCopyPick
    /** No inventory root stands — "NO INVENTORY", nothing sent, no picker. */
    object NoInventory : TaskCopyPick
    /** The item is picked; the folder picker opens for it. */
    data class Picked(val item: TaskInventoryItem) : TaskCopyPick {
        // The item name / description never
        // rides a toString (M6 step 511).
        override fun toString(): String =
            "Picked(itemId=${item.itemId}, item=<redacted>)"
    }
}

/**
 * One armed row tap, gated (step 200): the copy-permission
 * gate first — a no-copy item refuses even when no
 * inventory stands either, because the perm is the safety
 * rule ([canCopyTaskItem]) — then the inventory root: a
 * skeleton that names none refuses instead of opening a
 * picker with nowhere honest to send. Only a copyable
 * item with a root standing is [TaskCopyPick.Picked].
 */
fun taskCopyPick(item: TaskInventoryItem, inventoryRootId: UUID?): TaskCopyPick =
    when {
        !canCopyTaskItem(item) -> TaskCopyPick.NoCopyPerm
        inventoryRootId == null -> TaskCopyPick.NoInventory
        else -> TaskCopyPick.Picked(item)
    }

/**
 * The destination folders for a contents copy (step 200):
 * every folder the shell knows and the inventory root
 * itself (reading "INVENTORY") — the inventory copy
 * picker's list ([copyFolders]) unchanged, because a task
 * item sits in no inventory folder, so nothing is ever
 * excluded: the root step 199 copied into stays pickable,
 * and any other folder is one tap instead of a copy to
 * the root plus a move.
 */
fun taskCopyFolders(inventory: VrInventory): List<MoveFolderRow> =
    copyFolders(inventory)

/** The longest task-destination-filter query the keyboard takes (step 228 — docs/M6-TASK-DESTINATION-FILTER.md): the longest entry name, the copy-folder filter's cap. */
const val TASK_DESTINATION_FILTER_MAX_LENGTH: Int = 63

/**
 * The destination rows narrowed to [query] (step
 * 228): the task move/copy destination picker
 * already pages nine rows a page (step 200) but
 * had no filter, so finding one folder among many
 * meant paging through all of it. A blank query
 * is the identity — the whole list, the sorted
 * order untouched, the root included exactly as
 * [taskCopyFolders] listed it. Otherwise the
 * query is trimmed and matched case-insensitively
 * as a substring of exactly what the row
 * displays: the label — the name, with the parent
 * riding a shared name ("NAME — in PARENT", so
 * "in parent" narrows too) and the root reading
 * "INVENTORY". The folder id is never a haystack.
 * Order preserved. Purely local: no wire, no
 * re-fetch.
 */
fun taskDestinationFilter(
    rows: List<MoveFolderRow>,
    query: String,
): List<MoveFolderRow> {
    val needle = query.trim()
    if (needle.isEmpty()) return rows
    return rows.filter { row -> row.label.contains(needle, ignoreCase = true) }
}

/** What a tap on the FILTER button means (step 228). */
sealed interface TaskDestinationFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : TaskDestinationFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : TaskDestinationFilterTap
}

/**
 * One FILTER tap, gated (step 228): with no query
 * standing the keyboard opens (draft blank); with
 * one standing the tap clears it and the whole
 * list returns — the arms' toggle, so clearing
 * never means backspacing a query away. DONE on
 * the keyboard with a blank draft clears the same
 * way ([taskDestinationFilterApply]).
 */
fun taskDestinationFilterTap(query: String): TaskDestinationFilterTap =
    if (query.isBlank()) TaskDestinationFilterTap.OpenKeyboard
    else TaskDestinationFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 228):
 * the draft trimmed, capped at
 * [TASK_DESTINATION_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun taskDestinationFilterApply(draft: String): String =
    draft.trim().take(TASK_DESTINATION_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 228) — the query and the match count against
 * the whole listed list; a blank query (the
 * clear) reads empty.
 */
fun taskDestinationFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * The task destination picker's title: [base]
 * ("MOVE TO" while a move pick stands, "COPY TO"
 * otherwise — the pending verb titles the one
 * picker, steps 200/202), with its page when
 * there is more than one — the step-200 shape.
 * Filtered (step 228), the count is matches
 * against the listed list — "(3/40)", even at
 * zero matches — before the page, so a filtered
 * list never reads as the whole picker, whichever
 * verb stands. The counts' longest realistic
 * form, "(255/255) (29/29)", is 18 chars after
 * either base, inside the title's 42-character
 * clip at 1024 wide. The renderer calls the
 * shared [moveFolderTitle] with a blank query
 * for every mode but the move, copy and task
 * destination pickers, so their titles stay
 * exact.
 */
fun taskDestinationTitle(
    base: String,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String = moveFolderTitle(base, page, pageCount, filterQuery, matchedCount, listedCount)

/** One hit of the task destination picker with its filter — a folder row (by visible index), FILTER, or a footer button (step 228). */
sealed interface TaskDestinationFilterHit {
    /** A tap on the [index]-th visible folder row — sends the picked contents item there, by the pending verb. */
    data class FolderRow(val index: Int) : TaskDestinationFilterHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : TaskDestinationFilterHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : TaskDestinationFilterHit
    /** BACK — closes the picker back to the contents view. */
    object Back : TaskDestinationFilterHit
    /** FILTER — opens the keyboard for a query, or clears the standing one (M6, step 228). */
    object Filter : TaskDestinationFilterHit
}

/**
 * The task destination picker's own hit test
 * (step 228) — the shared-renderer trap avoided
 * by construction: the rows and footer are shared
 * with the move, copy, notice-attachment and
 * picture pickers, but FILTER is this picker's
 * own here, so [MoveFolderPanelLayout.hitAt] and
 * [MoveFolderHit] stay untouched and the
 * notice-attachment / picture pickers keep their
 * exact hits (the free band stays no-hit for
 * them). Here the FILTER rect is checked first
 * and every other hit maps from the shared test,
 * so the lists still can never drift.
 */
object TaskDestinationFilterPanelLayout {
    /**
     * FILTER — full width in the free band between
     * the rows and the footer (M6, step 228): the
     * rows end at y 0.586 and the footer sits at
     * y 0.7656, so the band at y 0.6641..0.75 sits
     * in the gap with room either side, wholly
     * free before this step.
     */
    val filterButton = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)

    /**
     * The picker hit at a click's UV, or null when
     * the click lands on no hit (title, gaps,
     * status line). A non-finite UV is no hit,
     * never a crash — the shared test's rule,
     * kept here before the FILTER check.
     */
    fun hitAt(u: Float, v: Float): TaskDestinationFilterHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (filterButton.contains(u, v)) return TaskDestinationFilterHit.Filter
        return when (val hit = MoveFolderPanelLayout.hitAt(u, v)) {
            null -> null
            MoveFolderHit.Back -> TaskDestinationFilterHit.Back
            MoveFolderHit.Prev -> TaskDestinationFilterHit.Prev
            MoveFolderHit.Next -> TaskDestinationFilterHit.Next
            is MoveFolderHit.FolderRow -> TaskDestinationFilterHit.FolderRow(hit.index)
        }
    }
}

/**
 * Whether [item] may be moved out of the object into the
 * wearer's inventory (step 202 — docs/M6-TASK-MOVE.md):
 * a known owner mask (non-zero) without the COPY bit.
 * `MoveTaskInventory` copies a copy-permitted item and
 * MOVES one without — the original leaves the object —
 * so the move arm is exactly the complement of the copy
 * arm ([canCopyTaskItem]), never an overlap: a copyable
 * item under MOVE would copy and leave the original
 * standing while the status claimed a move. A zero mask
 * refuses too: unknown is not permission, the copy
 * gate's rule — the shell cannot tell a no-copy item
 * from an unreported one, so it sends neither way.
 */
fun canMoveTaskItem(item: TaskInventoryItem): Boolean =
    item.ownerMask != 0L && !canCopyTaskItem(item)

/**
 * The status line for a move tap on [item] once the send
 * has gone out — "MOVED <name>" (the type label when
 * the name is blank, the row line's discipline), or the
 * refusal: "USE COPY" for a copyable item (the send
 * would copy, not move), "NO MOVE PERM" for a zero mask
 * (unknown). The grid sends no acknowledgement for
 * MoveTaskInventory, so the line names the request,
 * never a confirmed arrival — [taskCopyStatus]'s honesty.
 */
fun taskMoveStatus(item: TaskInventoryItem): String =
    when {
        canMoveTaskItem(item) -> "MOVED ${item.name.ifBlank { item.typeLabel }}"
        canCopyTaskItem(item) -> "USE COPY"
        else -> "NO MOVE PERM"
    }

/**
 * What a tap on a contents row means while the MOVE arm
 * is latched (step 202): the destination-folder picker
 * opens for a movable item — the picker is the confirm
 * shape the step-199 doc asked for, its title and status
 * naming that the item leaves the object — or the tap
 * refuses before any picker.
 */
sealed interface TaskMovePick {
    /** The item is copyable — "USE COPY", nothing sent, no picker: the send would copy, not move. */
    object UseCopy : TaskMovePick
    /** A zero owner mask — "NO MOVE PERM", nothing sent, no picker: unknown is not permission. */
    object NoMovePerm : TaskMovePick
    /** No inventory root stands — "NO INVENTORY", nothing sent, no picker. */
    object NoInventory : TaskMovePick
    /** The item is picked; the folder picker opens for it. */
    data class Picked(val item: TaskInventoryItem) : TaskMovePick {
        // The item name / description never
        // rides a toString (M6 step 511).
        override fun toString(): String =
            "Picked(itemId=${item.itemId}, item=<redacted>)"
    }
}

/**
 * One armed row tap, gated (step 202): the permission
 * gates first — copyable refuses "USE COPY" and a zero
 * mask refuses "NO MOVE PERM", both even when no
 * inventory stands either, because the perm is the
 * safety rule ([canMoveTaskItem]) — then the inventory
 * root, [taskCopyPick]'s order. Only a movable item with
 * a root standing is [TaskMovePick.Picked].
 */
fun taskMovePick(item: TaskInventoryItem, inventoryRootId: UUID?): TaskMovePick =
    when {
        canCopyTaskItem(item) -> TaskMovePick.UseCopy
        !canMoveTaskItem(item) -> TaskMovePick.NoMovePerm
        inventoryRootId == null -> TaskMovePick.NoInventory
        else -> TaskMovePick.Picked(item)
    }

/**
 * Whether [item] is the contents-delete mark standing
 * (step 203 — docs/M6-TASK-DELETE.md): its item id is
 * the marked one, [isTaskCopyPending]'s rule. Keyed on
 * the item id alone; no mark (null) marks nothing. The
 * mark is the confirm shape: only a second tap on this
 * exact row sends the delete.
 */
fun isTaskDeletePending(item: TaskInventoryItem, pendingDeleteId: UUID?): Boolean =
    pendingDeleteId != null && item.itemId == pendingDeleteId

/** What a tap on a contents row means while the DELETE arm is latched (step 203). */
sealed interface TaskDeleteTap {
    /** First tap (or a tap on a different row): mark it, send nothing. */
    data class Marked(val item: TaskInventoryItem) : TaskDeleteTap {
        // The item name / description never
        // rides a toString (M6 step 511).
        override fun toString(): String =
            "Marked(itemId=${item.itemId}, item=<redacted>)"
    }
    /** Second tap on the marked row: the confirm — send the delete. */
    data class Confirmed(val item: TaskInventoryItem) : TaskDeleteTap {
        // The item name / description never
        // rides a toString (M6 step 511).
        override fun toString(): String =
            "Confirmed(itemId=${item.itemId}, item=<redacted>)"
    }
}

/**
 * One armed row tap, gated (step 203): the inventory
 * delete's two-tap confirm (step 38) for contents —
 * deleting is destructive and `RemoveTaskInventory`
 * carries no undo, so one tap only marks the row
 * "(DELETE?)" and a second tap on that same row
 * confirms; a tap on a different row re-targets the
 * mark instead of deleting either. There is no
 * item-perm gate: whether the wearer may empty this
 * object is the object's modify permission, which the
 * grid enforces — the flat viewer's contents delete
 * sends ungated the same way, and an item's own masks
 * (copy / modify / transfer) govern what its next
 * owner may do, not whether its owner may remove it.
 */
fun taskDeleteTap(item: TaskInventoryItem, pendingDeleteId: UUID?): TaskDeleteTap =
    if (isTaskDeletePending(item, pendingDeleteId)) TaskDeleteTap.Confirmed(item)
    else TaskDeleteTap.Marked(item)

/** The status line while [item] stands marked: the confirm instruction, naming the item. */
fun taskDeleteConfirmStatus(item: TaskInventoryItem): String =
    "TAP AGAIN TO DELETE ${item.name.ifBlank { item.typeLabel }}"

/**
 * The status line once the delete send has gone out —
 * "DELETED <name>" (the type label when the name is
 * blank). The grid sends no acknowledgement for
 * RemoveTaskInventory, so the line names the request,
 * never a confirmed removal — [taskCopyStatus]'s
 * honesty; the row stands until the reopen refresh.
 */
fun taskDeleteStatus(item: TaskInventoryItem): String =
    "DELETED ${item.name.ifBlank { item.typeLabel }}"

/**
 * What a REFRESH tap on the contents view means (step
 * 204 — docs/M6-TASK-REFRESH.md): re-ask the grid for
 * the open object's contents in place, instead of
 * BACK + reopen — the route a copy / move / delete
 * (steps 199-203) needs, since those sends get no
 * acknowledgement and the row stands until a refresh.
 */
sealed interface TaskContentsRefresh {
    /** No contents view stands — nothing to refresh, send nothing. */
    object NoObject : TaskContentsRefresh
    /** This object's fetch is already in flight — the view is already refreshing; re-asking would be refused by the fetch and must never mark the list failed. */
    object AlreadyLoading : TaskContentsRefresh
    /** Re-ask for [objectId]'s contents; the cached list stands while it flies. */
    data class Ready(val objectId: UUID) : TaskContentsRefresh
}

/**
 * One REFRESH tap, gated (step 204): no open object
 * refuses, a fetch already in flight for this same
 * object is a no-op (never a second request, never a
 * failure mark — [TaskInventoryFetch.request] refuses
 * a non-idle fetch, and the open path's early return
 * is the precedent), and anything else — including a
 * fetch in flight for another object, which the
 * connect abandons — is [TaskContentsRefresh.Ready].
 */
fun taskContentsRefresh(objectId: UUID?, fetchObjectId: UUID?): TaskContentsRefresh =
    when {
        objectId == null -> TaskContentsRefresh.NoObject
        fetchObjectId == objectId -> TaskContentsRefresh.AlreadyLoading
        else -> TaskContentsRefresh.Ready(objectId)
    }

/**
 * The longest contents-filter query the keyboard takes
 * (step 205 — docs/M6-TASK-FILTER.md): the longest item
 * name, the people-search cap's shape — a query longer
 * than any name or type label could never match, so the
 * draft is trimmed to it as it is typed.
 */
const val TASK_CONTENTS_FILTER_MAX_LENGTH: Int = 63

/**
 * The contents list narrowed to [query] (step 205): a
 * prim can hold far more than nine rows a page, and
 * paging was the only way to find an item. A blank
 * query is the identity — the whole list, the parser's
 * order untouched. Otherwise the query is trimmed and
 * matched case-insensitively as a substring of the
 * item's name OR its type label ("script" finds every
 * LSL Script whatever it is called), order preserved.
 * Purely local: no wire, no re-request — the filter
 * narrows the list the grid already sent, and a refresh
 * (step 204) re-narrows the new list the same way.
 */
fun taskContentsFilter(items: List<TaskInventoryItem>, query: String): List<TaskInventoryItem> {
    val needle = query.trim()
    if (needle.isEmpty()) return items
    return items.filter {
        it.name.contains(needle, ignoreCase = true) ||
            it.typeLabel.contains(needle, ignoreCase = true)
    }
}

/** What a tap on the FILTER button means (step 205). */
sealed interface TaskContentsFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : TaskContentsFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : TaskContentsFilterTap
}

/**
 * One FILTER tap, gated (step 205): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole list
 * returns — the COPY / MOVE / DELETE arms' toggle, so
 * clearing never means backspacing a query away.
 * DONE on the keyboard with a blank draft clears the
 * same way ([taskContentsFilterApply]).
 */
fun taskContentsFilterTap(query: String): TaskContentsFilterTap =
    if (query.isBlank()) TaskContentsFilterTap.OpenKeyboard else TaskContentsFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 205): the
 * draft trimmed, capped at [TASK_CONTENTS_FILTER_MAX_LENGTH]
 * — a blank draft applies blank, which is the clear.
 * The applied query is what the panel carries and the
 * status names, never the raw draft's padding.
 */
fun taskContentsFilterApply(draft: String): String =
    draft.trim().take(TASK_CONTENTS_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 205) —
 * the query and the match count against the whole
 * list, so a narrowed list never reads as the object's
 * whole contents; a blank query (the clear) reads
 * empty, the arms' disarm shape. The title carries
 * the standing count pair while the query stands.
 */
fun taskContentsFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * The inventory item the readers take, built from one
 * task item: the readers ([openScript] / [openNotecard])
 * ride the item's id + asset id only, so a task item
 * opens exactly like an inventory item — the id is the
 * task item's id, so a late fetch still guards on the
 * open view, and the asset id is the script's or the
 * card's asset, so the ViewerAsset GET fetches the same
 * bytes the inventory row would have.
 */
fun taskItemToInventoryItem(item: TaskInventoryItem): InventoryItem =
    InventoryItem(
        id = item.itemId,
        parentId = item.parentId,
        name = item.name,
        assetType = item.assetType,
        invType = item.invType,
        description = item.description,
        assetId = item.assetId,
    )

/** How many pages [items] need at nine rows a page — at least one, so an empty list still has a page to draw "NO CONTENTS" on. */
fun taskContentsPageCount(items: List<TaskInventoryItem>): Int {
    val count = (items.size + TASK_CONTENTS_PANEL_VISIBLE_ROWS - 1) / TASK_CONTENTS_PANEL_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The items on one page — the page clamped into range,
 * so a stale page (a view left open across a list reply
 * that shrank the list, or a tap racing a page turn)
 * never reads past the end. The list is the parser's
 * order — scripts first, then by name — so the readable
 * rows sit at the top of the first page.
 */
fun taskContentsPageRows(items: List<TaskInventoryItem>, page: Int): List<TaskInventoryItem> {
    val count = taskContentsPageCount(items)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * TASK_CONTENTS_PANEL_VISIBLE_ROWS
    val to = minOf(from + TASK_CONTENTS_PANEL_VISIBLE_ROWS, items.size)
    if (from >= items.size) return emptyList()
    return items.subList(from, to)
}

/** One page back — a no-op on the first page. */
fun taskContentsPageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/** One page forward — a no-op on the last page. */
fun taskContentsPageDown(page: Int, itemCount: Int): Int {
    val count = maxOf(1, (itemCount + TASK_CONTENTS_PANEL_VISIBLE_ROWS - 1) / TASK_CONTENTS_PANEL_VISIBLE_ROWS)
    return (page + 1).coerceAtMost(count - 1)
}
