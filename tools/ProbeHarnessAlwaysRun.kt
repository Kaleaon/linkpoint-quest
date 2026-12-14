package app.linkpoint.quest.tools

import app.linkpoint.core.net.AgentControl
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Msg
import app.linkpoint.core.net.Outgoing
import app.linkpoint.core.net.Received
import app.linkpoint.core.net.WireWriter
import app.linkpoint.quest.session.RegionCircuit
import app.linkpoint.quest.session.RegionConnect
import app.linkpoint.quest.session.RegionConnectResult
import app.linkpoint.quest.session.RegionFacts
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.xr.Locomotion
import app.linkpoint.quest.xr.SitPanelHit
import app.linkpoint.quest.xr.SitPanelLayout
import app.linkpoint.quest.xr.SitPanelState
import app.linkpoint.quest.xr.TouchHand
import app.linkpoint.quest.xr.TouchState
import app.linkpoint.quest.xr.VrAlwaysRun
import app.linkpoint.quest.xr.renderSitPanelPixels
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.runBlocking

/**
 * ProbeHarness section 406 (M6 step 352) lives in its
 * own file, like sections 332-405: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: Messages.setAlwaysRun (SetAlwaysRun, Low 88)
 * sat vendored and never sent — running was full
 * thumbstick deflection only (FAST_AT / FAST_LEFT past
 * the run threshold), and the stock viewers' always-run
 * toggle had no surface here. Now the sit view carries
 * an ALWAYS RUN row: send-first, session-only (grid
 * state with no readback, never persisted or silently
 * re-sent on a fresh login).
 */
private class AlwaysRunFakeCircuit : RegionCircuit {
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

internal fun alwaysRunChecks() {
    fun facts() = RegionFacts(
        "127.0.0.1", 9000, 12345, "http://127.0.0.1:9000/seed",
        UUID.fromString("22222222-2222-2222-2222-222222222222"),
        UUID.fromString("11111111-1111-1111-1111-111111111111"),
    )
    fun session() = ViewerSession(
        "Test Resident", "11111111-2222-3333-4444-555555555555",
    )

    // --- 406. M6, the always-run toggle, step 352
    // (docs/M6-ALWAYS-RUN.md).
    check("always run starts off, label names it, next tap sends on") {
        val state = VrAlwaysRun.EMPTY
        !state.enabled && state.buttonLabel == "ALWAYS RUN: OFF" && state.next
    }
    check("always run records only the sent state, status names it whole") {
        val on = VrAlwaysRun.EMPTY.afterSuccessfulSend(true)
        on.enabled && on.buttonLabel == "ALWAYS RUN: ON" && !on.next &&
            on.statusLineFor(true) == "ALWAYS RUN ON - WALKING RUNS" &&
            on.statusLineFor(false) == "ALWAYS RUN OFF - WALKING WALKS" &&
            on.afterSuccessfulSend(false) == VrAlwaysRun.EMPTY
    }
    check("always run layout: the row hits, gaps and a bad UV miss, rect agrees") {
        SitPanelLayout.itemAt(0.5f, 0.6133f) == SitPanelHit.AlwaysRun &&
            SitPanelLayout.rect(SitPanelHit.AlwaysRun) == SitPanelLayout.alwaysRunButton &&
            SitPanelLayout.itemAt(0.5f, 0.543f) == null &&
            SitPanelLayout.itemAt(0.5f, 0.6953f) == null &&
            SitPanelLayout.itemAt(Float.NaN, 0.6133f) == null
    }
    check("always run render draws the row teal and ON differs from OFF in its band") {
        val off = renderSitPanelPixels(SitPanelState(), 1024, 512)
        val on = renderSitPanelPixels(
            SitPanelState(alwaysRun = VrAlwaysRun(true)), 1024, 512,
        )
        val bandDiffers = (288..340).any { y ->
            (0 until 1024).any { x ->
                val i = (y * 1024 + x) * 4
                off[i] != on[i] || off[i + 1] != on[i + 1] || off[i + 2] != on[i + 2]
            }
        }
        off.size == 1024 * 512 * 4 && bandDiffers &&
            SitPanelState().alwaysRun == VrAlwaysRun.EMPTY &&
            SitPanelState(alwaysRun = VrAlwaysRun(true)) != SitPanelState()
    }
    check("setAlwaysRun wire: Low 88 id, reliable, agent+session+bool body") {
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        val sess = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val on = Messages.setAlwaysRun(agent, sess, true)
        val off = Messages.setAlwaysRun(agent, sess, false)
        on.id == Msg.SetAlwaysRun && on.reliable &&
            on.body.size == 33 && on.body[32].toInt() == 1 &&
            off.body.size == 33 && off.body[32].toInt() == 0 &&
            on.body.copyOf(32).contentEquals(off.body.copyOf(32))
    }
    check("always run send refuses before connect and sends nothing") {
        val created = mutableListOf<AlwaysRunFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> AlwaysRunFakeCircuit().also { created += it } },
        )
        val refused = !rc.setAlwaysRun(true) && created.isEmpty()
        rc.disconnect(); scope.cancel()
        refused
    }
    check("always run toggle sends on then off, one reliable message each") {
        val created = mutableListOf<AlwaysRunFakeCircuit>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> AlwaysRunFakeCircuit().also { created += it } },
        )
        val result = runBlocking { rc.connect(facts()) }
        val sentOn = rc.setAlwaysRun(true)
        val sentOff = rc.setAlwaysRun(false)
        val msgs = created[0].sent.filter { it.id == Msg.SetAlwaysRun }
        val ok = result is RegionConnectResult.Connected && sentOn && sentOff &&
            msgs.size == 2 && msgs.all { it.reliable } &&
            msgs[0].body[32].toInt() == 1 && msgs[1].body[32].toInt() == 0
        rc.disconnect(); scope.cancel()
        ok
    }
    check("always run leaves local locomotion flags alone: full deflection still FAST") {
        val full = Locomotion().step(
            TouchState(TouchHand(0f, 1f, 0), TouchHand(0f, 0f, 0), 0L), 0L,
        )
        (full.controlFlags and AgentControl.AT_POS) != 0L &&
            (full.controlFlags and AgentControl.FAST_AT) != 0L
    }
    check("always run is grid-side only: half deflection sends no local FAST flag") {
        val half = Locomotion().step(
            TouchState(TouchHand(0f, 0.5f, 0), TouchHand(0f, 0f, 0), 0L), 0L,
        )
        (half.controlFlags and AgentControl.AT_POS) != 0L &&
            (half.controlFlags and AgentControl.FAST_AT) == 0L &&
            (half.controlFlags and AgentControl.FAST_LEFT) == 0L
    }
    check("always run row clears neither sit hit: toggle and object still land") {
        SitPanelLayout.itemAt(0.5f, 0.332f) == SitPanelHit.Toggle &&
            SitPanelLayout.itemAt(0.5f, 0.4727f) == SitPanelHit.SitObject &&
            SitPanelLayout.itemAt(0.5f, 0.8085f) == SitPanelHit.Back
    }
}
