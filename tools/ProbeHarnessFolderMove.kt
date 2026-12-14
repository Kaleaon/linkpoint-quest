package app.linkpoint.quest.tools

import app.linkpoint.core.model.InventoryFolder
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Msg
import app.linkpoint.core.net.Outgoing
import app.linkpoint.core.net.Received
import app.linkpoint.core.net.WireReader
import app.linkpoint.core.net.WireWriter
import app.linkpoint.quest.session.RegionCircuit
import app.linkpoint.quest.session.RegionConnect
import app.linkpoint.quest.session.RegionConnectResult
import app.linkpoint.quest.session.RegionFacts
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.xr.InventoryMove
import app.linkpoint.quest.xr.InventoryMoveTap
import app.linkpoint.quest.xr.MovePendingKind
import app.linkpoint.quest.xr.VrInventory
import app.linkpoint.quest.xr.moveFolderTargets
import app.linkpoint.quest.xr.validateFolderMove
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.runBlocking

/**
 * ProbeHarness section 400 (M6 step 346) lives in its
 * own file, like sections 332-399: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: the step-345 outbound survey named folder
 * move/delete as real but larger. This step is the
 * move half: Messages.moveInventoryFolder (Low 275)
 * existed unused; the MOVE arm covered item rows only,
 * so reorganising folders meant leaving VR. Now the
 * same arm picks a folder row up and the same picker
 * lists its destinations — itself, its parent and its
 * known descendants never offered. Delete stays a
 * later step.
 */
private class FolderMoveFakeCircuit : RegionCircuit {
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

internal fun folderMoveChecks() {
    fun id(n: Int): UUID = UUID.fromString(
        "00000000-0000-4000-8000-%012d".format(n),
    )
    val root = id(100)
    val alpha = id(101)
    val beta = id(102)
    val gamma = id(103)
    val delta = id(104)
    val elsewhere = id(105)
    val system = id(106)
    // Root
    //   Alpha (moving) -> Beta -> Gamma
    //   Delta -> Elsewhere
    //   Objects (system, typeDefault 6)
    fun inventory(): VrInventory = VrInventory.fromLogin(
        root.toString(),
        listOf(
            InventoryFolder(root, null, "My Inventory", -1, 1),
            InventoryFolder(alpha, root, "Alpha", -1, 1),
            InventoryFolder(beta, alpha, "Beta", -1, 1),
            InventoryFolder(gamma, beta, "Gamma", -1, 1),
            InventoryFolder(delta, root, "Delta", -1, 1),
            InventoryFolder(elsewhere, delta, "Elsewhere", -1, 1),
            InventoryFolder(system, root, "Objects", 6, 1),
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

    // --- 400. M6, moving inventory folders from VR,
    // step 346 (docs/M6-INVENTORY.md).
    check("a folder tap while disarmed opens; armed it picks with FOLDER kind") {
        val inv = inventory()
        val folder = inv.folders.getValue(alpha)
        val (still, disarmedTap) = InventoryMove.EMPTY.tapFolder(folder, false)
        val armed = InventoryMove.EMPTY.toggleArmed()
        val (picked, tap) = armed.tapFolder(folder, false)
        val (retargeted, _) = picked.tap(id(200))
        still == InventoryMove.EMPTY &&
            disarmedTap is InventoryMoveTap.NotArmed &&
            tap is InventoryMoveTap.Picked &&
            (tap as InventoryMoveTap.Picked).itemId == alpha &&
            picked.pendingId == alpha &&
            picked.pendingKind == MovePendingKind.FOLDER &&
            retargeted.pendingId == id(200) &&
            retargeted.pendingKind == MovePendingKind.ITEM
    }
    check("a protected folder and the root refuse the pick, arm standing") {
        val inv = inventory()
        val armed = InventoryMove.EMPTY.toggleArmed()
        val (nextSystem, systemTap) = armed.tapFolder(inv.folders.getValue(system), false)
        val (nextRoot, rootTap) = armed.tapFolder(inv.folders.getValue(root), true)
        systemTap is InventoryMoveTap.Refused &&
            (systemTap as InventoryMoveTap.Refused).reason == "PROTECTED FOLDER" &&
            rootTap is InventoryMoveTap.Refused &&
            (rootTap as InventoryMoveTap.Refused).reason == "CANNOT MOVE ROOT" &&
            nextSystem.armed && nextSystem.pendingId == null &&
            nextRoot.armed && nextRoot.pendingId == null
    }
    check("moveFolderTargets never offers itself, its parent or known descendants") {
        val rows = moveFolderTargets(inventory(), alpha)
        rows.map { it.label } == listOf("Delta", "Elsewhere", "Objects") &&
            rows.none { it.folderId in setOf(alpha, root, beta, gamma) }
    }
    check("moveFolderTargets offers the root when the parent is elsewhere; unknown excludes only itself") {
        val inv = inventory()
        val rows = moveFolderTargets(inv, elsewhere)
        val unknown = moveFolderTargets(inv, id(999))
        rows.firstOrNull { it.folderId == root }?.label == "INVENTORY" &&
            rows.none { it.folderId == elsewhere || it.folderId == delta } &&
            unknown.none { it.folderId == id(999) } &&
            unknown.any { it.folderId == alpha }
    }
    check("validateFolderMove refuses protected, root, itself, descendant and parent; allows a sibling") {
        val inv = inventory()
        validateFolderMove(inv, inv.folders.getValue(system), delta) == "PROTECTED FOLDER" &&
            validateFolderMove(inv, inv.folders.getValue(root), delta) == "CANNOT MOVE ROOT" &&
            validateFolderMove(inv, inv.folders.getValue(alpha), alpha) ==
            "CANNOT MOVE INTO ITSELF" &&
            validateFolderMove(inv, inv.folders.getValue(alpha), gamma) ==
            "CANNOT MOVE INTO ITS OWN FOLDER" &&
            validateFolderMove(inv, inv.folders.getValue(alpha), root) == "ALREADY THERE" &&
            validateFolderMove(inv, inv.folders.getValue(alpha), delta) == null
    }
    check("withMovedFolder reparents; unknown, same parent, itself and descendant change nothing") {
        val inv = inventory()
        val moved = inv.withMovedFolder(alpha, delta)
        moved.folders[alpha]?.parentId == delta &&
            moved.folders[beta]?.parentId == alpha &&
            inv.withMovedFolder(id(999), delta) == inv &&
            inv.withMovedFolder(alpha, root) == inv &&
            inv.withMovedFolder(alpha, alpha) == inv &&
            inv.withMovedFolder(alpha, gamma) == inv
    }
    check("clearing or re-arming drops the folder pick and its kind") {
        val inv = inventory()
        val armed = InventoryMove.EMPTY.toggleArmed()
        val (picked, _) = armed.tapFolder(inv.folders.getValue(alpha), false)
        val backed = picked.clearPending()
        val rearmed = picked.toggleArmed().toggleArmed()
        backed.armed && backed.pendingId == null &&
            backed.pendingKind == MovePendingKind.ITEM &&
            rearmed.armed && rearmed.pendingId == null &&
            rearmed.pendingKind == MovePendingKind.ITEM &&
            picked.disarm() == InventoryMove.EMPTY
    }
    check("moveInventoryFolder sends a reliable MoveInventoryFolder with folder and new parent") {
        val created = mutableListOf<FolderMoveFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = RegionConnect(session(), scope, { _, _, _ ->
            FolderMoveFakeCircuit().also { created += it }
        })
        val result = runBlocking { rc.connect(facts()) }
        val sent = rc.moveInventoryFolder(alpha, delta)
        val msg = created[0].sent.firstOrNull { it.id == Msg.MoveInventoryFolder }
        val r = msg?.let { WireReader(it.body) }
        // AgentData (agent, then session), Stamp, count 1,
        // the folder id, the new parent id.
        val ok = result is RegionConnectResult.Connected && sent &&
            msg != null && msg.reliable &&
            r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.u8() == 1 && r?.u8() == 1 && r?.uuid() == alpha &&
            r?.uuid() == delta
        rc.disconnect(); scope.cancel()
        ok
    }
    check("moveInventoryFolder before connect sends nothing") {
        val created = mutableListOf<FolderMoveFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = RegionConnect(session(), scope, { _, _, _ ->
            FolderMoveFakeCircuit().also { created += it }
        })
        val ok = !rc.moveInventoryFolder(alpha, delta) && created.isEmpty()
        scope.cancel()
        ok
    }
    check("Messages.moveInventoryFolder writes Stamp true at the template's byte") {
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        val sessionId = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val out = Messages.moveInventoryFolder(agent, sessionId, alpha, delta)
        // 16 + 16 agent/session, 1 Stamp, 1 count, 16 + 16
        // folder/new parent.
        out.id == Msg.MoveInventoryFolder && out.reliable &&
            out.body.size == 66 && out.body[32] == 1.toByte()
    }
}
