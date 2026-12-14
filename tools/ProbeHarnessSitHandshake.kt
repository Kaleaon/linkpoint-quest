package app.linkpoint.quest.tools

import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Messages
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
import app.linkpoint.quest.xr.SIT_REFUSED_STATUS
import app.linkpoint.quest.xr.SitPose
import app.linkpoint.quest.xr.SitResponseOutcome
import app.linkpoint.quest.xr.VrSitState
import app.linkpoint.quest.xr.sitResponseOutcome
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.runBlocking

/**
 * ProbeHarness section 405 (M6 step 351) lives in its
 * own file, like sections 332-404: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: SIT ON OBJECT sent AgentRequestSit (High 6)
 * and stopped — AvatarSitResponse (High 21) had no Msg
 * id, no decode, and no dispatch arm, and the vendored
 * Messages.agentSit (High 7) builder was never called,
 * so the grid's approval was dropped and the sit never
 * completed; a refusal likewise left the view claiming
 * the seat. The trunk answers an approval with AgentSit
 * and reports a refusal; now this shell does too.
 */
private class SitFakeCircuit : RegionCircuit {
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

    fun sitResponse(targetId: UUID, autoPilot: Boolean = false) = emit(
        Msg.AvatarSitResponse,
        WireWriter().uuid(targetId).bool(autoPilot)
            .vec3(128f, 129f, 30.5f).vec3(0f, 0f, 0f)
            .vec3(0f, -2f, 1f).vec3(0f, 2f, 0f)
            .bool(false).toByteArray(),
    )

    override fun close() {
        closed = true
    }
}

internal fun sitHandshakeChecks() {
    fun facts() = RegionFacts(
        "127.0.0.1", 9000, 12345, "http://127.0.0.1:9000/seed",
        UUID.fromString("22222222-2222-2222-2222-222222222222"),
        UUID.fromString("11111111-1111-1111-1111-111111111111"),
    )
    fun session() = ViewerSession(
        "Test Resident", "11111111-2222-3333-4444-555555555555",
    )
    val chair = UUID.fromString("44444444-4444-4444-4444-444444444444")
    val other = UUID.fromString("55555555-5555-5555-5555-555555555555")

    // --- 405. M6, the object-sit handshake completes,
    // step 351 (docs/M6-SIT.md).
    check("sit outcome: approval naming the pending target confirms") {
        sitResponseOutcome(chair, chair) == SitResponseOutcome.CONFIRM
    }
    check("sit outcome: null target refuses, pending or not") {
        sitResponseOutcome(chair, UUID(0L, 0L)) == SitResponseOutcome.REFUSED &&
            sitResponseOutcome(null, UUID(0L, 0L)) == SitResponseOutcome.REFUSED
    }
    check("sit outcome: unsolicited or mismatched approval is stale") {
        sitResponseOutcome(null, chair) == SitResponseOutcome.STALE &&
            sitResponseOutcome(chair, other) == SitResponseOutcome.STALE
    }
    check("AvatarSitResponse decodes target, autopilot, transform and offsets") {
        val parsed = Messages.parse(
            Msg.AvatarSitResponse,
            WireWriter().uuid(chair).bool(true)
                .vec3(1f, 2f, 3f).vec3(0f, 0f, 0f)
                .vec3(0f, -2f, 1f).vec3(0f, 2f, 0f)
                .bool(true).toByteArray(),
        )
        parsed is Incoming.AvatarSitResponse &&
            parsed.targetId == chair && parsed.autoPilot &&
            parsed.sitPosition.x == 1f && parsed.sitPosition.z == 3f &&
            parsed.sitRotation.w == 1f &&
            parsed.cameraEyeOffset.y == -2f &&
            parsed.cameraAtOffset.y == 2f && parsed.forceMouselook
    }
    check("refused sit falls back to standing, target stands for retry") {
        val state = VrSitState.EMPTY.withTouchedObject(chair, 77L)
            .afterSitOnObject(chair, 77L).withSitRefused(1234L)
        state.pose == SitPose.STANDING &&
            state.sittingObjectId == null &&
            state.confirmedPose == SitPose.STANDING &&
            state.confirmedAtMs == 1234L &&
            state.touchedObjectId == chair &&
            SIT_REFUSED_STATUS == "UNABLE TO SIT ON OBJECT"
    }
    check("approval answers with AgentSit, once, and reports CONFIRM") {
        val created = mutableListOf<SitFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val outcomes = mutableListOf<SitResponseOutcome>()
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> SitFakeCircuit().also { created += it } },
            onSitResponse = { _, outcome -> outcomes += outcome },
        )
        val result = runBlocking { rc.connect(facts()) }
        val asked = rc.requestSitOnObject(chair)
        created[0].sitResponse(chair)
        runBlocking { delay(300) }
        created[0].sitResponse(chair)
        runBlocking { delay(300) }
        val ok = result is RegionConnectResult.Connected && asked &&
            created[0].sent.count { it.id == Msg.AgentRequestSit } == 1 &&
            created[0].sent.count { it.id == Msg.AgentSit } == 1 &&
            outcomes == listOf(SitResponseOutcome.CONFIRM)
        rc.disconnect(); scope.cancel()
        ok
    }
    check("refusal sends no AgentSit and reports REFUSED") {
        val created = mutableListOf<SitFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val outcomes = mutableListOf<SitResponseOutcome>()
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> SitFakeCircuit().also { created += it } },
            onSitResponse = { _, outcome -> outcomes += outcome },
        )
        runBlocking { rc.connect(facts()) }
        rc.requestSitOnObject(chair)
        created[0].sitResponse(UUID(0L, 0L))
        runBlocking { delay(300) }
        val ok = created[0].sent.none { it.id == Msg.AgentSit } &&
            outcomes == listOf(SitResponseOutcome.REFUSED) &&
            rc.state == RegionConnectState.CONNECTED
        rc.disconnect(); scope.cancel()
        ok
    }
    check("mismatched approval confirms nothing, pending request stands") {
        val created = mutableListOf<SitFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val outcomes = mutableListOf<SitResponseOutcome>()
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> SitFakeCircuit().also { created += it } },
            onSitResponse = { _, outcome -> outcomes += outcome },
        )
        runBlocking { rc.connect(facts()) }
        rc.requestSitOnObject(chair)
        created[0].sitResponse(other)
        runBlocking { delay(300) }
        val staleOk = created[0].sent.none { it.id == Msg.AgentSit } &&
            outcomes.isEmpty()
        created[0].sitResponse(chair)
        runBlocking { delay(300) }
        val ok = staleOk &&
            created[0].sent.count { it.id == Msg.AgentSit } == 1 &&
            outcomes == listOf(SitResponseOutcome.CONFIRM)
        rc.disconnect(); scope.cancel()
        ok
    }
    check("standing up cancels the pending sit: a late approval is stale") {
        val created = mutableListOf<SitFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val outcomes = mutableListOf<SitResponseOutcome>()
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> SitFakeCircuit().also { created += it } },
            onSitResponse = { _, outcome -> outcomes += outcome },
        )
        runBlocking { rc.connect(facts()) }
        rc.requestSitOnObject(chair)
        rc.standUp()
        created[0].sitResponse(chair)
        runBlocking { delay(300) }
        val ok = created[0].sent.none { it.id == Msg.AgentSit } &&
            outcomes.isEmpty()
        rc.disconnect(); scope.cancel()
        ok
    }
    check("no request, no AgentSit: an unsolicited approval is dropped") {
        val created = mutableListOf<SitFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val outcomes = mutableListOf<SitResponseOutcome>()
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> SitFakeCircuit().also { created += it } },
            onSitResponse = { _, outcome -> outcomes += outcome },
        )
        val result = runBlocking { rc.connect(facts()) }
        created[0].sitResponse(chair)
        runBlocking { delay(300) }
        val ok = result is RegionConnectResult.Connected &&
            created[0].sent.none { it.id == Msg.AgentSit } &&
            created[0].sent.none { it.id == Msg.AgentRequestSit } &&
            outcomes.isEmpty() &&
            rc.state == RegionConnectState.CONNECTED
        rc.disconnect(); scope.cancel()
        ok
    }
}
