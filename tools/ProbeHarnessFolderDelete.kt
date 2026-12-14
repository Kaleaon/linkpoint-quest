package app.linkpoint.quest.tools

import app.linkpoint.core.model.InventoryFolder
import app.linkpoint.core.model.InventoryItem
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Msg
import app.linkpoint.core.net.Outgoing
import app.linkpoint.core.net.Received
import app.linkpoint.core.net.WireReader
import app.linkpoint.core.net.WireWriter
import app.linkpoint.quest.session.FolderContents
import app.linkpoint.quest.session.RegionCircuit
import app.linkpoint.quest.session.RegionConnect
import app.linkpoint.quest.session.RegionConnectResult
import app.linkpoint.quest.session.RegionFacts
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.xr.DeletePendingKind
import app.linkpoint.quest.xr.InventoryDelete
import app.linkpoint.quest.xr.InventoryDeleteTap
import app.linkpoint.quest.xr.VrInventory
import app.linkpoint.quest.xr.validateFolderDelete
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.runBlocking

/**
 * ProbeHarness section 401 (M6 step 347) lives in its
 * own file, like sections 332-400: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 346 moved folders and left folder
 * delete named. Messages.removeInventoryFolder
 * (Low 276) existed unused; the DELETE arm covered
 * item rows only, so deleting a folder meant leaving
 * VR. Now the same arm marks a folder row pending
 * instead of opening it, a second tap confirms, and
 * protected system folders and the root refuse.
 */
private class FolderDeleteFakeCircuit : RegionCircuit {
    val sent = java.util.concurrent.CopyOnWriteArrayList<Outgoing>()
    private val _messages = MutableSharedFlow<Received>(extraBufferCapacity = 64)
    override val messages: SharedFlow<Received> = _messages
    private val _lost = MutableSharedFlow<Int>(extraBufferCapacity = 16)
    override val lost: SharedFlow<Int> = _lost
    @Volatile override var lastReceivedAt: Long = System.currentTimeMillis()
    @Volatile var closed = false

    override fun start() {}

    override fun send(msg: Outgoing) {
        sent += msg
        when (msg.id) {
            Msg.UseCircuitCode -> emit(
                Msg.RegionHandshake,
                WireWriter().u32(0L).u8(0).str1("Test Region")
                    .uuid(UUID.fromString("33333333-3333-3333-3333-333333333333"))
                    .bool(false).f32(20f).toByteArray(),
            )
            Msg.CompleteAgentMovement -> emit(
                Msg.AgentMovementComplete,
                WireWriter()
                    .uuid(UUID.fromString("11111111-1111-1111-1111-111111111111"))
                    .uuid(UUID.fromString("22222222-2222-2222-2222-222222222222"))
                    .vec3(128f, 128f, 30f).vec3(1f, 0f, 0f)
                    .u64(987654321L).toByteArray(),
            )
            else -> {}
        }
    }

    fun emit(id: Int, body: ByteArray) {
        lastReceivedAt = System.currentTimeMillis()
        _messages.tryEmit(Received(id, body))
    }

    override fun close() {
        closed = true
    }
}

internal fun folderDeleteChecks() {
    fun id(n: Int): UUID = UUID.fromString(
        "00000000-0000-4000-8000-%012d".format(n),
    )
    val root = id(100)
    val alpha = id(101)
    val beta = id(102)
    val gamma = id(103)
    val delta = id(104)
    val system = id(106)
    val itemA = id(201)
    val itemB = id(202)
    val itemD = id(203)
    // Root
    //   Alpha (deleting) -> Beta -> Gamma
    //   Delta
    //   Trash (system, typeDefault 14)
    fun inventory(): VrInventory = VrInventory.fromLogin(
        root.toString(),
        listOf(
            InventoryFolder(root, null, "My Inventory", -1, 1),
            InventoryFolder(alpha, root, "Alpha", -1, 1),
            InventoryFolder(beta, alpha, "Beta", -1, 1),
            InventoryFolder(gamma, beta, "Gamma", -1, 1),
            InventoryFolder(delta, root, "Delta", -1, 1),
            InventoryFolder(system, root, "Trash", 14, 1),
        ),
    ).withContents(
        FolderContents(
            alpha,
            items = listOf(
                InventoryItem(itemA, alpha, "A Thing", 6, 6, "", null),
            ),
        ),
    ).withContents(
        FolderContents(
            beta,
            items = listOf(
                InventoryItem(itemB, beta, "B Thing", 6, 6, "", null),
            ),
        ),
    ).withContents(
        FolderContents(
            delta,
            items = listOf(
                InventoryItem(itemD, delta, "D Thing", 6, 6, "", null),
            ),
        ),
    )
    fun facts() = RegionFacts(
        "127.0.0.1", 9000, 12345, "http://127.0.0.1:9000/seed",
        UUID.fromString("22222222-2222-2222-2222-222222222222"),
        UUID.fromString("11111111-1111-1111-1111-111111111111"),
    )
    fun session() = ViewerSession(
        "Test Resident", "11111111-2222-3333-4444-555555555555",
    )

    // --- 401. M6, deleting inventory folders from VR,
    // step 347 (docs/M6-INVENTORY.md).
    check("a folder tap while disarmed opens; armed it marks pending with FOLDER kind") {
        val inv = inventory()
        val folder = inv.folders.getValue(alpha)
        val (still, disarmedTap) = InventoryDelete.EMPTY.tapFolder(folder, false)
        val armed = InventoryDelete.EMPTY.toggleArmed()
        val (pending, tap) = armed.tapFolder(folder, false)
        still == InventoryDelete.EMPTY &&
            disarmedTap is InventoryDeleteTap.NotArmed &&
            tap is InventoryDeleteTap.FirstTap &&
            (tap as InventoryDeleteTap.FirstTap).itemId == alpha &&
            pending.pendingId == alpha &&
            pending.pendingKind == DeletePendingKind.FOLDER
    }
    check("a second tap on the pending folder confirms; a different folder re-targets") {
        val inv = inventory()
        val armed = InventoryDelete.EMPTY.toggleArmed()
        val (pending, _) = armed.tapFolder(inv.folders.getValue(alpha), false)
        val (still, confirm) = pending.tapFolder(inv.folders.getValue(alpha), false)
        val (retargeted, retargetTap) =
            pending.tapFolder(inv.folders.getValue(delta), false)
        confirm is InventoryDeleteTap.Confirm &&
            (confirm as InventoryDeleteTap.Confirm).itemId == alpha &&
            still == pending &&
            retargetTap is InventoryDeleteTap.FirstTap &&
            retargeted.pendingId == delta &&
            retargeted.pendingKind == DeletePendingKind.FOLDER
    }
    check("a protected folder and the root refuse, arm and pending standing") {
        val inv = inventory()
        val armed = InventoryDelete.EMPTY.toggleArmed()
        val (pending, _) = armed.tapFolder(inv.folders.getValue(alpha), false)
        val (nextSystem, systemTap) =
            pending.tapFolder(inv.folders.getValue(system), false)
        val (nextRoot, rootTap) =
            pending.tapFolder(inv.folders.getValue(root), true)
        systemTap is InventoryDeleteTap.Refused &&
            (systemTap as InventoryDeleteTap.Refused).reason == "PROTECTED FOLDER" &&
            rootTap is InventoryDeleteTap.Refused &&
            (rootTap as InventoryDeleteTap.Refused).reason == "CANNOT DELETE ROOT" &&
            nextSystem == pending && nextRoot == pending
    }
    check("the pending kind never cross-confirms: item and folder re-target each other") {
        val inv = inventory()
        val armed = InventoryDelete.EMPTY.toggleArmed()
        // The same UUID as item then folder (and back) is a
        // re-target, never a confirm of the other kind.
        val (itemPending, _) = armed.tap(alpha)
        val (folderPending, folderTap) =
            itemPending.tapFolder(inv.folders.getValue(alpha), false)
        val (itemAgain, itemTap) = folderPending.tap(alpha)
        folderTap is InventoryDeleteTap.FirstTap &&
            folderPending.pendingKind == DeletePendingKind.FOLDER &&
            itemTap is InventoryDeleteTap.FirstTap &&
            itemAgain.pendingId == alpha &&
            itemAgain.pendingKind == DeletePendingKind.ITEM
    }
    check("validateFolderDelete refuses protected and root; allows a plain folder") {
        val inv = inventory()
        validateFolderDelete(inv.folders.getValue(system), false) ==
            "PROTECTED FOLDER" &&
            validateFolderDelete(inv.folders.getValue(root), true) ==
            "CANNOT DELETE ROOT" &&
            validateFolderDelete(inv.folders.getValue(alpha), false) == null
    }
    check("withoutFolder drops the folder, known descendants, their items and loaded marks") {
        val inv = inventory()
        val dropped = inv.withoutFolder(alpha)
        alpha !in dropped.folders && beta !in dropped.folders &&
            gamma !in dropped.folders &&
            delta in dropped.folders && system in dropped.folders &&
            root in dropped.folders &&
            alpha !in dropped.state.items && beta !in dropped.state.items &&
            dropped.state.items[delta]?.map { it.id } == listOf(itemD) &&
            alpha !in dropped.state.loaded && beta !in dropped.state.loaded &&
            delta in dropped.state.loaded
    }
    check("withoutFolder changes nothing for unknown, root or protected folders") {
        val inv = inventory()
        inv.withoutFolder(id(999)) == inv &&
            inv.withoutFolder(root) == inv &&
            inv.withoutFolder(system) == inv
    }
    check("clearing or re-arming drops the folder pending mark and its kind") {
        val inv = inventory()
        val armed = InventoryDelete.EMPTY.toggleArmed()
        val (pending, _) = armed.tapFolder(inv.folders.getValue(alpha), false)
        val backed = pending.clearPending()
        val rearmed = pending.toggleArmed().toggleArmed()
        backed.armed && backed.pendingId == null &&
            backed.pendingKind == DeletePendingKind.ITEM &&
            rearmed.armed && rearmed.pendingId == null &&
            rearmed.pendingKind == DeletePendingKind.ITEM &&
            pending.disarm() == InventoryDelete.EMPTY
    }
    check("removeInventoryFolder sends a reliable RemoveInventoryFolder with the folder id") {
        val created = mutableListOf<FolderDeleteFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = RegionConnect(session(), scope, { _, _, _ ->
            FolderDeleteFakeCircuit().also { created += it }
        })
        val result = runBlocking { rc.connect(facts()) }
        val sent = rc.removeInventoryFolder(alpha)
        val msg = created[0].sent.firstOrNull { it.id == Msg.RemoveInventoryFolder }
        val r = msg?.let { WireReader(it.body) }
        // AgentData (agent, then session), count 1, the
        // folder id.
        val ok = result is RegionConnectResult.Connected && sent &&
            msg != null && msg.reliable &&
            r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.u8() == 1 && r?.uuid() == alpha
        rc.disconnect(); scope.cancel()
        ok
    }
    check("removeInventoryFolder before connect sends nothing; builder writes count 1") {
        val created = mutableListOf<FolderDeleteFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = RegionConnect(session(), scope, { _, _, _ ->
            FolderDeleteFakeCircuit().also { created += it }
        })
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        val sessionId = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val out = Messages.removeInventoryFolder(agent, sessionId, alpha)
        // 16 + 16 agent/session, 1 count, 16 folder id.
        val ok = !rc.removeInventoryFolder(alpha) && created.isEmpty() &&
            out.id == Msg.RemoveInventoryFolder && out.reliable &&
            out.body.size == 49 && out.body[32] == 1.toByte()
        scope.cancel()
        ok
    }
}
