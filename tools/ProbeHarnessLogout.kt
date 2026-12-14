package app.linkpoint.quest.tools

import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Msg
import app.linkpoint.core.net.Outgoing
import app.linkpoint.core.net.Received
import app.linkpoint.core.net.WireWriter
import app.linkpoint.quest.session.LOGOUT_REPLY_TIMEOUT_MS
import app.linkpoint.quest.session.RegionCircuit
import app.linkpoint.quest.session.RegionConnect
import app.linkpoint.quest.session.RegionConnectResult
import app.linkpoint.quest.session.RegionConnectState
import app.linkpoint.quest.session.RegionFacts
import app.linkpoint.quest.session.ViewerSession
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
 * ProbeHarness section 399 (M6 step 345) lives in its
 * own file, like sections 332-398: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: the outbound survey — which vendored
 * Messages builders does this shell never call? Most
 * of the 44 are honestly unused by the trunk too
 * (parcel/object editing, classifieds, estate), but
 * logoutRequest is one the trunk's ViewerSession
 * sends on every logout. This shell never sent it:
 * disconnect just closed the circuit, so the avatar
 * ghosted in-world until the simulator timed the
 * dead circuit out. Now logout() sends it and awaits
 * the LogoutReply, the trunk's shape.
 */
private class LogoutFakeCircuit(
    private val answerLogout: Boolean = true,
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
            Msg.CompleteAgentMovement -> emit(
                Msg.AgentMovementComplete,
                WireWriter()
                    .uuid(UUID.fromString("11111111-1111-1111-1111-111111111111"))
                    .uuid(UUID.fromString("22222222-2222-2222-2222-222222222222"))
                    .vec3(128f, 128f, 30f).vec3(1f, 0f, 0f)
                    .u64(987654321L).toByteArray(),
            )
            Msg.LogoutRequest -> if (answerLogout) {
                emit(Msg.LogoutReply, ByteArray(0))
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

    fun logoutRequests(): Int = sent.count { it.id == Msg.LogoutRequest }

    override fun close() {
        closed = true
    }
}

internal fun logoutChecks() {
    fun facts() = RegionFacts(
        "127.0.0.1", 9000, 12345, "http://127.0.0.1:9000/seed",
        UUID.fromString("22222222-2222-2222-2222-222222222222"),
        UUID.fromString("11111111-1111-1111-1111-111111111111"),
    )
    fun session() = ViewerSession(
        "Test Resident", "11111111-2222-3333-4444-555555555555",
    )
    fun connected(
        created: MutableList<LogoutFakeCircuit>,
        scope: CoroutineScope,
        answerLogout: Boolean = true,
    ): RegionConnect {
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ ->
                LogoutFakeCircuit(answerLogout).also { created += it }
            },
        )
        runBlocking { rc.connect(facts()) }
        return rc
    }

    // --- 399. M6, a graceful logout sends LogoutRequest
    // and awaits the reply, step 345 (docs/M6-LOGOUT.md).
    check("logout reply budget is the trunk's five seconds") {
        LOGOUT_REPLY_TIMEOUT_MS == 5_000L
    }
    check("logout while connected sends once and disconnects on the reply") {
        val created = mutableListOf<LogoutFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = connected(created, scope)
        val started = System.currentTimeMillis()
        runBlocking { rc.logout() }
        val elapsed = System.currentTimeMillis() - started
        val ok = created[0].logoutRequests() == 1 &&
            rc.state == RegionConnectState.DISCONNECTED &&
            created[0].closed && elapsed < 2_000
        scope.cancel()
        ok
    }
    check("the logout request carries this agent and session") {
        val created = mutableListOf<LogoutFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = connected(created, scope)
        runBlocking { rc.logout() }
        val sent = created[0].sent.first { it.id == Msg.LogoutRequest }
        val expected = Messages.logoutRequest(
            UUID.fromString("11111111-1111-1111-1111-111111111111"),
            UUID.fromString("22222222-2222-2222-2222-222222222222"),
        )
        val ok = sent.reliable && sent.body.contentEquals(expected.body)
        scope.cancel()
        ok
    }
    check("no reply: logout disconnects anyway at the budget") {
        val created = mutableListOf<LogoutFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = connected(created, scope, answerLogout = false)
        val started = System.currentTimeMillis()
        runBlocking { rc.logout(timeoutMs = 300) }
        val elapsed = System.currentTimeMillis() - started
        val ok = created[0].logoutRequests() == 1 &&
            rc.state == RegionConnectState.DISCONNECTED &&
            created[0].closed && elapsed >= 300 && elapsed < 3_000
        scope.cancel()
        ok
    }
    check("a plain disconnect sends no logout") {
        val created = mutableListOf<LogoutFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = connected(created, scope)
        rc.disconnect()
        val ok = created[0].logoutRequests() == 0 &&
            rc.state == RegionConnectState.DISCONNECTED &&
            created[0].closed
        scope.cancel()
        ok
    }
    check("logout after a disconnect sends nothing") {
        val created = mutableListOf<LogoutFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = connected(created, scope)
        rc.disconnect()
        runBlocking { rc.logout(timeoutMs = 300) }
        val ok = created[0].logoutRequests() == 0 &&
            rc.state == RegionConnectState.DISCONNECTED
        scope.cancel()
        ok
    }
    check("a kick sends no logout on its way out") {
        val created = mutableListOf<LogoutFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = connected(created, scope)
        created[0].kick("Logged in elsewhere")
        runBlocking { delay(300) }
        val ok = created[0].logoutRequests() == 0 &&
            rc.state == RegionConnectState.DISCONNECTED
        rc.disconnect(); scope.cancel()
        ok
    }
    check("a stale logout reply changes nothing") {
        val created = mutableListOf<LogoutFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = connected(created, scope)
        created[0].emit(Msg.LogoutReply, ByteArray(0))
        runBlocking { delay(300) }
        val ok = rc.state == RegionConnectState.CONNECTED &&
            !created[0].closed && created[0].logoutRequests() == 0
        rc.disconnect(); scope.cancel()
        ok
    }
    check("two logouts at once send one request") {
        val created = mutableListOf<LogoutFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = connected(created, scope, answerLogout = false)
        val done = runBlocking {
            val first = async(Dispatchers.Default) { rc.logout(timeoutMs = 2_000) }
            delay(200)
            val second = async(Dispatchers.Default) { rc.logout(timeoutMs = 2_000) }
            delay(200)
            created[0].emit(Msg.LogoutReply, ByteArray(0))
            withTimeoutOrNull(3_000) { first.await(); second.await(); true }
        }
        val ok = done == true && created[0].logoutRequests() == 1 &&
            rc.state == RegionConnectState.DISCONNECTED
        scope.cancel()
        ok
    }
    check("reconnect after logout connects and logs out clean") {
        val created = mutableListOf<LogoutFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = connected(created, scope)
        runBlocking { rc.logout() }
        val again = runBlocking { rc.connect(facts()) }
        runBlocking { rc.logout() }
        val ok = again is RegionConnectResult.Connected &&
            created.size == 2 &&
            created[0].logoutRequests() == 1 &&
            created[1].logoutRequests() == 1 &&
            rc.state == RegionConnectState.DISCONNECTED
        scope.cancel()
        ok
    }
}
