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
import app.linkpoint.quest.xr.InventoryLink
import app.linkpoint.quest.xr.InventoryLinkTap
import app.linkpoint.quest.xr.InventoryPanelHit
import app.linkpoint.quest.xr.InventoryPanelLayout
import app.linkpoint.quest.xr.LinkPendingKind
import app.linkpoint.quest.xr.VrInventory
import app.linkpoint.quest.xr.linkFolderTargets
import app.linkpoint.quest.xr.linkItemTargets
import app.linkpoint.quest.xr.validateFolderLink
import app.linkpoint.quest.xr.validateItemLink
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.runBlocking

/**
 * ProbeHarness section 402 (M6 step 348) lives in its
 * own file, like sections 332-401: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: the outbound-builder survey's remaining
 * trunk-used builder — Messages.linkInventoryItem
 * (Low 429) sat unused while the base's
 * createInventoryLink sends it over UDP; links could
 * be worn from VR but never made there. Now the LINK
 * arm picks an item or folder row and the destination
 * picker sends the link, item shape 24/target invType,
 * folder shape 25/8.
 */
private class InventoryLinkFakeCircuit : RegionCircuit {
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

internal fun inventoryLinkChecks() {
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
    val linkA = id(202)
    // Root
    //   Alpha -> Beta -> Gamma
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
                InventoryItem(itemA, alpha, "A Thing", 6, 6, "desc", null),
                InventoryItem(linkA, alpha, "A Link", 24, 6, "", itemA),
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

    // --- 402. M6, creating inventory links from VR,
    // step 348 (docs/M6-INVENTORY.md).
    check("an item tap while disarmed wears; armed it picks with ITEM kind") {
        val inv = inventory()
        val item = inv.state.items.getValue(alpha).first { it.id == itemA }
        val (still, disarmedTap) = InventoryLink.EMPTY.tap(item)
        val armed = InventoryLink.EMPTY.toggleArmed()
        val (pending, tap) = armed.tap(item)
        still == InventoryLink.EMPTY &&
            disarmedTap is InventoryLinkTap.NotArmed &&
            tap is InventoryLinkTap.Picked &&
            (tap as InventoryLinkTap.Picked).targetId == itemA &&
            pending.pendingId == itemA &&
            pending.pendingKind == LinkPendingKind.ITEM
    }
    check("an item that is already a link refuses, arm and pending standing") {
        val inv = inventory()
        val items = inv.state.items.getValue(alpha)
        val armed = InventoryLink.EMPTY.toggleArmed()
        val (pending, _) = armed.tap(items.first { it.id == itemA })
        val (next, tap) = pending.tap(items.first { it.id == linkA })
        val folderLink = InventoryItem(id(203), alpha, "F Link", 25, 8, "", beta)
        val (_, tap25) = pending.tap(folderLink)
        tap is InventoryLinkTap.Refused &&
            (tap as InventoryLinkTap.Refused).reason == "ALREADY A LINK" &&
            tap25 is InventoryLinkTap.Refused &&
            next == pending &&
            validateItemLink(items.first { it.id == linkA }) == "ALREADY A LINK" &&
            validateItemLink(items.first { it.id == itemA }) == null
    }
    check("a folder tap picks with FOLDER kind; protected picks, root refuses") {
        val inv = inventory()
        val armed = InventoryLink.EMPTY.toggleArmed()
        val (pending, tap) = armed.tapFolder(inv.folders.getValue(alpha), false)
        val (_, systemTap) = armed.tapFolder(inv.folders.getValue(system), false)
        val (nextRoot, rootTap) = pending.tapFolder(inv.folders.getValue(root), true)
        tap is InventoryLinkTap.Picked &&
            pending.pendingId == alpha &&
            pending.pendingKind == LinkPendingKind.FOLDER &&
            systemTap is InventoryLinkTap.Picked &&
            rootTap is InventoryLinkTap.Refused &&
            (rootTap as InventoryLinkTap.Refused).reason == "CANNOT LINK ROOT" &&
            nextRoot == pending
    }
    check("re-targeting across kinds replaces the pick and its kind") {
        val inv = inventory()
        val item = inv.state.items.getValue(alpha).first { it.id == itemA }
        val armed = InventoryLink.EMPTY.toggleArmed()
        val (itemPending, _) = armed.tap(item)
        val (folderPending, _) =
            itemPending.tapFolder(inv.folders.getValue(delta), false)
        val (itemAgain, _) = folderPending.tap(item)
        folderPending.pendingId == delta &&
            folderPending.pendingKind == LinkPendingKind.FOLDER &&
            itemAgain.pendingId == itemA &&
            itemAgain.pendingKind == LinkPendingKind.ITEM
    }
    check("item targets list every folder including its own and the root") {
        val rows = linkItemTargets(inventory())
        val ids = rows.map { it.folderId }.toSet()
        ids == setOf(root, alpha, beta, gamma, delta, system) &&
            rows.first { it.folderId == root }.label == "INVENTORY"
    }
    check("folder targets drop itself and known descendants, keep the parent") {
        val rows = linkFolderTargets(inventory(), alpha)
        val ids = rows.map { it.folderId }.toSet()
        ids == setOf(root, delta, system) &&
            linkFolderTargets(inventory(), id(999)).map { it.folderId }
                .toSet() == setOf(root, alpha, beta, gamma, delta, system)
    }
    check("validateFolderLink refuses root, itself and descendants; allows parent") {
        val inv = inventory()
        val folder = inv.folders.getValue(alpha)
        validateFolderLink(inv, inv.folders.getValue(root), delta) ==
            "CANNOT LINK ROOT" &&
            validateFolderLink(inv, folder, alpha) ==
            "CANNOT LINK INTO ITSELF" &&
            validateFolderLink(inv, folder, gamma) ==
            "CANNOT LINK INTO ITS OWN FOLDER" &&
            validateFolderLink(inv, folder, root) == null &&
            validateFolderLink(inv, folder, delta) == null
    }
    check("clearing or re-arming drops the pending mark and its kind") {
        val inv = inventory()
        val armed = InventoryLink.EMPTY.toggleArmed()
        val (pending, _) = armed.tapFolder(inv.folders.getValue(alpha), false)
        val backed = pending.clearPending()
        val rearmed = pending.toggleArmed().toggleArmed()
        backed.armed && backed.pendingId == null &&
            backed.pendingKind == LinkPendingKind.ITEM &&
            rearmed.armed && rearmed.pendingId == null &&
            rearmed.pendingKind == LinkPendingKind.ITEM &&
            pending.disarm() == InventoryLink.EMPTY
    }
    check("the LINK button hit-tests in the band, clear of its neighbours") {
        val link = InventoryPanelLayout.linkButton
        val cx = link.x + link.w / 2
        val cy = link.y + link.h / 2
        InventoryPanelLayout.hitAt(cx, cy) == InventoryPanelHit.Link &&
            InventoryPanelLayout.hitAt(
                InventoryPanelLayout.giveButton.x +
                    InventoryPanelLayout.giveButton.w / 2, cy,
            ) == InventoryPanelHit.Give &&
            InventoryPanelLayout.hitAt(
                InventoryPanelLayout.newFolderButton.x +
                    InventoryPanelLayout.newFolderButton.w / 2, cy,
            ) == InventoryPanelHit.NewFolder &&
            InventoryPanelLayout.hitAt(
                InventoryPanelLayout.renameButton.x +
                    InventoryPanelLayout.renameButton.w / 2, cy,
            ) == InventoryPanelHit.Rename
    }
    check("createInventoryLink sends reliable LinkInventoryItem, item and folder shapes") {
        val created = mutableListOf<InventoryLinkFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = RegionConnect(session(), scope, { _, _, _ ->
            InventoryLinkFakeCircuit().also { created += it }
        })
        val result = runBlocking { rc.connect(facts()) }
        val sentItem = rc.createInventoryLink(delta, itemA, false, 6, "A Thing", "desc")
        val sentFolder = rc.createInventoryLink(delta, alpha, true, 8, "Alpha", "")
        val msgs = created[0].sent.filter { it.id == Msg.LinkInventoryItem }
        fun fields(msg: Outgoing): List<Any?> {
            val r = WireReader(msg.body)
            // AgentData, callback, destination, transaction,
            // target, asset type, inv type, name, description.
            r.uuid(); r.uuid(); r.u32()
            val dest = r.uuid(); r.uuid()
            return listOf(dest, r.uuid(), r.u8(), r.u8(), r.str1(), r.str1())
        }
        val ok = result is RegionConnectResult.Connected &&
            sentItem && sentFolder && msgs.size == 2 &&
            msgs.all { it.reliable } &&
            fields(msgs[0]) == listOf(delta, itemA, 24, 6, "A Thing", "desc") &&
            fields(msgs[1]) == listOf(delta, alpha, 25, 8, "Alpha", "")
        rc.disconnect(); scope.cancel()
        // Before connect: nothing sent, false returned; the
        // builder itself is Low 429 reliable.
        val scope2 = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc2 = RegionConnect(session(), scope2, { _, _, _ ->
            InventoryLinkFakeCircuit()
        })
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        val sessionId = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val out = Messages.linkInventoryItem(
            agent, sessionId, delta, itemA, 24, 6, "A Thing", "desc",
        )
        val ok2 = !rc2.createInventoryLink(delta, itemA, false, 6, "A Thing", "desc") &&
            out.id == Msg.LinkInventoryItem && out.reliable
        scope2.cancel()
        ok && ok2
    }
}
