package app.linkpoint.quest.tools

import app.linkpoint.core.net.Msg
import app.linkpoint.core.net.Outgoing
import app.linkpoint.core.net.Received
import app.linkpoint.core.net.WireWriter
import app.linkpoint.quest.session.RegionCircuit
import app.linkpoint.quest.session.RegionConnect
import app.linkpoint.quest.session.RegionConnectResult
import app.linkpoint.quest.session.RegionConnectState
import app.linkpoint.quest.session.RegionFacts
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.kickReason
import app.linkpoint.quest.session.kickStatusText
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * ProbeHarness section 398 (M6 step 344) lives in its
 * own file, like sections 332-397: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: Incoming.KickUser was decoded by the
 * vendored Messages.parse but RegionConnect.onMessage
 * had no arm for it, so a simulator kick (duplicate
 * login, region restart, estate ban) was ignored —
 * the session stayed CONNECTED, agent updates kept
 * riding a dead circuit, and a minute later the
 * watchdog reported a generic "stopped responding"
 * with the grid's reason lost. The trunk disconnects
 * at once with the reason; now this shell does too.
 */
private class KickFakeCircuit(
    private val answerMovement: Boolean = true,
) : RegionCircuit {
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
            Msg.CompleteAgentMovement -> if (answerMovement) {
                emit(
                    Msg.AgentMovementComplete,
                    WireWriter()
                        .uuid(UUID.fromString("11111111-1111-1111-1111-111111111111"))
                        .uuid(UUID.fromString("22222222-2222-2222-2222-222222222222"))
                        .vec3(128f, 128f, 30f).vec3(1f, 0f, 0f)
                        .u64(987654321L).toByteArray(),
                )
            }
            else -> {}
        }
    }

    fun emit(id: Int, body: ByteArray) {
        lastReceivedAt = System.currentTimeMillis()
        _messages.tryEmit(Received(id, body))
    }

    fun kick(reason: String) = emit(
        Msg.KickUser,
        WireWriter().bytes(ByteArray(6))
            .uuid(UUID.fromString("11111111-1111-1111-1111-111111111111"))
            .uuid(UUID.fromString("22222222-2222-2222-2222-222222222222"))
            .str2(reason).toByteArray(),
    )

    override fun close() {
        closed = true
    }
}

internal fun kickUserChecks() {
    fun facts() = RegionFacts(
        "127.0.0.1", 9000, 12345, "http://127.0.0.1:9000/seed",
        UUID.fromString("22222222-2222-2222-2222-222222222222"),
        UUID.fromString("11111111-1111-1111-1111-111111111111"),
    )
    fun session() = ViewerSession(
        "Test Resident", "11111111-2222-3333-4444-555555555555",
    )

    // --- 398. M6, a simulator kick disconnects with
    // the reason, step 344 (docs/M6-KICK-USER.md).
    check("kick reason defaults only when blank") {
        kickReason("Logged in elsewhere") == "Logged in elsewhere" &&
            kickReason("") == "You were disconnected by the simulator" &&
            kickReason("   ") == "You were disconnected by the simulator"
    }
    check("kick status line names avatar, reason and the way back") {
        kickStatusText("Test Resident", "Region restarting") ==
            "Logged in as Test Resident — Region restarting " +
            "(log in again to reconnect)." &&
            kickStatusText("Test Resident", "") ==
            "Logged in as Test Resident — You were disconnected " +
            "by the simulator (log in again to reconnect)."
    }
    check("kick while connected disconnects at once") {
        val created = mutableListOf<KickFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val kicked = mutableListOf<String>()
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> KickFakeCircuit().also { created += it } },
            onKicked = { kicked += it },
        )
        val result = runBlocking { rc.connect(facts()) }
        created[0].kick("Logged in elsewhere")
        runBlocking { delay(300) }
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.DISCONNECTED
        rc.disconnect(); scope.cancel()
        ok
    }
    check("kick reason lands in lastError and the listener, once") {
        val created = mutableListOf<KickFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val kicked = mutableListOf<String>()
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> KickFakeCircuit().also { created += it } },
            onKicked = { kicked += it },
        )
        runBlocking { rc.connect(facts()) }
        created[0].kick("Logged in elsewhere")
        runBlocking { delay(300) }
        val ok = rc.lastError == "Logged in elsewhere" &&
            kicked == listOf("Logged in elsewhere")
        rc.disconnect(); scope.cancel()
        ok
    }
    check("kick closes the circuit") {
        val created = mutableListOf<KickFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> KickFakeCircuit().also { created += it } },
        )
        runBlocking { rc.connect(facts()) }
        created[0].kick("Estate ban")
        runBlocking { delay(300) }
        val ok = created[0].closed &&
            rc.state == RegionConnectState.DISCONNECTED &&
            rc.lastError == "Estate ban"
        rc.disconnect(); scope.cancel()
        ok
    }
    check("blank kick reason disconnects with the trunk default") {
        val created = mutableListOf<KickFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val kicked = mutableListOf<String>()
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> KickFakeCircuit().also { created += it } },
            onKicked = { kicked += it },
        )
        runBlocking { rc.connect(facts()) }
        created[0].kick("")
        runBlocking { delay(300) }
        val ok = rc.state == RegionConnectState.DISCONNECTED &&
            rc.lastError == "You were disconnected by the simulator" &&
            kicked == listOf("You were disconnected by the simulator")
        rc.disconnect(); scope.cancel()
        ok
    }
    check("kick mid-handshake fails the connect with the reason") {
        val created = mutableListOf<KickFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val kicked = mutableListOf<String>()
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ ->
                KickFakeCircuit(answerMovement = false).also { created += it }
            },
            handshakeTimeoutMs = 10_000,
            onKicked = { kicked += it },
        )
        val result = runBlocking {
            val pending = async(Dispatchers.Default) { rc.connect(facts()) }
            delay(300)
            created[0].kick("Region restarting")
            withTimeoutOrNull(3_000) { pending.await() }
        }
        val ok = result is RegionConnectResult.Failed &&
            result.reason == "Region restarting" &&
            rc.state == RegionConnectState.DISCONNECTED &&
            kicked == listOf("Region restarting")
        rc.disconnect(); scope.cancel()
        ok
    }
    check("a second kick after the disconnect changes nothing") {
        val created = mutableListOf<KickFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val kicked = mutableListOf<String>()
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> KickFakeCircuit().also { created += it } },
            onKicked = { kicked += it },
        )
        runBlocking { rc.connect(facts()) }
        created[0].kick("First reason")
        runBlocking { delay(300) }
        created[0].kick("Second reason")
        runBlocking { delay(300) }
        val ok = kicked == listOf("First reason") &&
            rc.lastError == "First reason" &&
            rc.state == RegionConnectState.DISCONNECTED
        rc.disconnect(); scope.cancel()
        ok
    }
    check("reconnect after a kick connects clean") {
        val created = mutableListOf<KickFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> KickFakeCircuit().also { created += it } },
        )
        runBlocking { rc.connect(facts()) }
        created[0].kick("Logged in elsewhere")
        runBlocking { delay(300) }
        val again = runBlocking { rc.connect(facts()) }
        val ok = again is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.CONNECTED &&
            rc.lastError == null && created.size == 2
        rc.disconnect(); scope.cancel()
        ok
    }
    check("no kick, no disconnect: a live session stands") {
        val created = mutableListOf<KickFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val kicked = mutableListOf<String>()
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> KickFakeCircuit().also { created += it } },
            onKicked = { kicked += it },
        )
        val result = runBlocking { rc.connect(facts()) }
        runBlocking { delay(300) }
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.CONNECTED &&
            kicked.isEmpty() && rc.lastError == null &&
            !created[0].closed
        rc.disconnect(); scope.cancel()
        ok
    }
}
