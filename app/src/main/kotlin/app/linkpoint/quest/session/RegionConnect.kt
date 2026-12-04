package app.linkpoint.quest.session

import app.linkpoint.core.net.Circuit
import app.linkpoint.core.net.Http
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Msg
import app.linkpoint.core.net.Outgoing
import app.linkpoint.core.net.Received
import app.linkpoint.core.scene.ObjectDecoder
import app.linkpoint.quest.login.LoginRegionFacts
import app.linkpoint.quest.xr.SolvedFrame
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The region facts a login reply carries: where the simulator
 * listens and the token that proves we belong there. The circuit
 * code and session id are session tokens, not credentials — they
 * are never logged, never put in a status string, and only ever
 * sent to the simulator they came from.
 */
data class RegionFacts(
    /** Simulator host from the login reply (`sim_ip`). */
    val simIp: String,
    /** Simulator UDP port from the login reply (`sim_port`). */
    val simPort: Int,
    /** Circuit code from the login reply (`circuit_code`). */
    val circuitCode: Int,
    /** Seed capability URL from the login reply (`seed_capability`). */
    val seedCapability: String,
    /** Session id from the login reply (`session_id`). */
    val sessionId: UUID,
    /** Agent id from the login reply (`agent_id`). */
    val agentId: UUID,
) {
    companion object {
        /**
         * Build connect facts from the login binding's region
         * facts, or null when either UUID does not parse — the
         * caller then reports "no region" instead of connecting
         * with a made-up id.
         */
        fun fromLogin(region: LoginRegionFacts, agentId: String): RegionFacts? {
            val session = runCatching { UUID.fromString(region.sessionId) }.getOrNull() ?: return null
            val agent = runCatching { UUID.fromString(agentId) }.getOrNull() ?: return null
            return RegionFacts(
                simIp = region.simIp,
                simPort = region.simPort,
                circuitCode = region.circuitCode,
                seedCapability = region.seedCapability,
                sessionId = session,
                agentId = agent,
            )
        }
    }
}

/** The region we are in, once the handshake completes. */
data class RegionInfo(
    /** Region name from the RegionHandshake ("" when no handshake arrived). */
    val name: String,
    /** Simulator access level from the RegionHandshake (0 when none arrived). */
    val simAccess: Int,
    /**
     * Water height from the RegionHandshake; 20 m when no
     * handshake arrived — the Second Life default, not a
     * measurement.
     */
    val waterHeight: Float,
    /** Region handle from AgentMovementComplete. */
    val regionHandle: Long,
    /** Our position from AgentMovementComplete. */
    val position: FloatArray,
    /** Our look direction from AgentMovementComplete. */
    val lookAt: FloatArray,
)

/** A region crossing the simulator announced (CrossedRegion). */
data class CrossedRegionFacts(
    val ip: String,
    val port: Int,
    val regionHandle: Long,
    val seedCapability: String,
    val position: FloatArray,
    val lookAt: FloatArray,
)

/** Lifecycle of the region connection behind the world feed. */
enum class RegionConnectState {
    /** Never connected (or failed and not retried). */
    IDLE,
    /** Handshake in flight: UseCircuitCode sent, movement not complete. */
    CONNECTING,
    /** AgentMovementComplete received; the live flow runs. */
    CONNECTED,
    /** The handshake failed (timeout / no answer). Retry with a fresh [connect]. */
    FAILED,
    /** Disconnected: the circuit is closed, the store keeps its last world. */
    DISCONNECTED,
}

/** What a [RegionConnect.connect] call came back with. Carries no token. */
sealed interface RegionConnectResult {
    data class Connected(val region: RegionInfo) : RegionConnectResult
    data class Failed(val reason: String) : RegionConnectResult
}

/**
 * The circuit surface [RegionConnect] needs. The real circuit is
 * the vendored trunk [Circuit] (see [CircuitRegionAdapter]); the
 * harness drives a fake behind the same interface, so the
 * handshake is testable without a simulator or a socket.
 */
interface RegionCircuit {
    fun start()
    fun send(msg: Outgoing)
    val messages: SharedFlow<Received>
    val lost: SharedFlow<Int>
    val lastReceivedAt: Long
    fun close()
}

/** The vendored trunk [Circuit] behind the [RegionCircuit] seam. */
class CircuitRegionAdapter(private val circuit: Circuit) : RegionCircuit {
    override fun start() = circuit.start()
    override fun send(msg: Outgoing) = circuit.send(msg)
    override val messages: SharedFlow<Received> get() = circuit.messages
    override val lost: SharedFlow<Int> get() = circuit.lost
    override val lastReceivedAt: Long get() = circuit.lastReceivedAt
    override fun close() = circuit.close()
}

/**
 * The region connect (M2 step): login reply → region handshake →
 * [Circuit] → live [Received] flow into the [ViewerSession].
 *
 * The discipline is the trunk's `enterSimulator`
 * (`Linkpoint-Android`, `core/.../ViewerSession.kt`, head
 * `e5839404` — read-only reference, not vendored; see
 * docs/SEAM.md): subscribe to the circuit's messages UNDISPATCHED
 * before sending anything, then `UseCircuitCode` →
 * `CompleteAgentMovement` → idle `AgentUpdate`, and wait for
 * `AgentMovementComplete` (30 s, the trunk's
 * `handshakeTimeoutMs`). A `RegionHandshake` is answered with
 * `RegionHandshakeReply` + `AgentThrottle`; on movement complete
 * the connect sends another `AgentUpdate` plus
 * `AgentWearablesRequest` and starts the heartbeat loop (idle
 * `AgentUpdate` every second, the trunk's `agentUpdateLoop`) and
 * the watchdog (5 s checks, 60 s of silence ends the session,
 * the trunk's `watchdog`).
 *
 * Object messages go straight to the session (the trunk's
 * `onMessage`): the store's `process` answer is honoured —
 * objects announced by id only are requested in full
 * (`RequestMultipleObjects`, chunked at 255). Everything else is
 * decoded with the vendored `Messages.parse`: a `CrossedRegion`
 * is recorded as [pendingCrossing] and re-entered on the
 * neighbour (see [reenterLoop] — the trunk's `onMessage` +
 * `enterSimulator` discipline, head `e5839404`); anything else
 * is not this step's concern and is ignored.
 *
 * The circuit is opened on the calling scope's dispatcher; the
 * activity passes its IO scope. [connect] is suspending and
 * single-caller: a second call while CONNECTING or CONNECTED
 * returns Failed. [disconnect] closes the circuit and is
 * idempotent; it does not clear the session's store — the
 * activity owns the session and decides whether the last-known
 * world stays drawn. [disconnect] also cancels an in-flight
 * re-enter, so a disconnect never resurrects the connection.
 *
 * Once CONNECTED, the region's environment is fetched on the
 * same scope ([EnvironmentFetch]: the seed capability →
 * ExtEnvironment → `ViewerSession.applyEnvironment`) — the
 * trunk's `startCaps` after `enterSimulator`. The fetch is
 * fire-and-forget: [connect] returns as soon as movement
 * completes, and a failed fetch leaves the session's sky
 * alone. [disconnect] cancels the in-flight fetch, so a stale
 * environment never lands after the region is gone. A null
 * [http] means no fetch at all (the harness default — the
 * activity passes the real client, so on-device the fetch
 * always runs).
 *
 * Grid egress Layer 1 (docs/M3-EGRESS-LAYER1.md): the idle
 * AgentUpdate carries the solved pose when one is fresh — the
 * body rotation is the torso's yaw, the head rotation the head
 * joint's rotation relative to the body ([PoseAgentUpdate]).
 * [poseSource] is the activity's `frameLoop?.lastSolved` (null
 * until Enter VR runs, so connects before VR stay idle); a
 * stale pose, or a pose that cannot supply both rotations,
 * sends the trunk's idle update instead — never a half-posed
 * one. The gaze does NOT ride this path; LookAt waits on the
 * base gaze→LookAt surface (still owed — see the doc).
 *
 * What is NOT here yet: terrain. Until a real Quest runs it, everything is
 * UNVERIFIED-ON-DEVICE.
 */
class RegionConnect(
    private val session: ViewerSession,
    private val scope: CoroutineScope,
    private val circuitFactory: (CoroutineScope, String, Int) -> RegionCircuit =
        { s, h, p -> CircuitRegionAdapter(Circuit.to(s, h, p)) },
    private val handshakeTimeoutMs: Long = 30_000,
    private val agentUpdateIntervalMs: Long = 1_000,
    private val watchdogIntervalMs: Long = 5_000,
    private val silenceTimeoutMs: Long = 60_000,
    /** The HTTP client the environment fetch uses; null means no fetch (the harness default — the activity passes `UrlConnectionHttp`). */
    private val http: Http? = null,
    /** The clock the environment fetch samples the day cycle at (injected for the harness). */
    private val environmentClock: () -> Double = { System.currentTimeMillis() / 1000.0 },
    /**
     * The latest solved pose, when the frame loop is running
     * (the activity passes `{ frameLoop?.lastSolved }` — null
     * until Enter VR, so a connect before VR stays idle). Null
     * means no pose egress at all: every update is the trunk's
     * idle one.
     */
    private val poseSource: (() -> SolvedFrame?)? = null,
    /** The clock the pose freshness check reads (injected for the harness). */
    private val poseClock: () -> Long = { System.nanoTime() },
) {
    /** The connection state; CONNECTED only after movement completes. */
    var state: RegionConnectState = RegionConnectState.IDLE
        private set

    /** The region, once the handshake completes. */
    var region: RegionInfo? = null
        private set

    /** The last region crossing the simulator announced, if any. */
    var pendingCrossing: CrossedRegionFacts? = null
        private set

    /**
     * How many region crossings the simulator has announced on
     * this connection (lifetime count — a disconnect does not
     * erase it; the activity creates a fresh [RegionConnect]
     * per login).
     */
    var crossingCount: Int = 0
        private set

    /** The last re-enter failure, when a crossing could not be followed. */
    var lastCrossingError: String? = null
        private set

    /** The last failure reason, when the state is FAILED or DISCONNECTED by the watchdog. */
    var lastError: String? = null
        private set

    /** AgentUpdates sent carrying a fresh solved pose (Layer 1 egress). */
    var agentUpdatesWithPose: Int = 0
        private set

    /** AgentUpdates sent idle (no pose source, stale pose, or a pose that cannot supply both rotations). */
    var agentUpdatesIdle: Int = 0
        private set

    private var circuit: RegionCircuit? = null
    private var collectJob: Job? = null
    private var lostJob: Job? = null
    private var updateJob: Job? = null
    private var watchdogJob: Job? = null
    private var environmentJob: Job? = null
    /** The re-enter loop, when one is running (at most one). */
    private var reenterJob: Job? = null
    /** The next crossing for the re-enter loop (latest wins — the simulator only ever announces where we are now). */
    private var queuedCrossing: CrossedRegionFacts? = null
    /** The camera position the next connect starts from (a crossing's position, or null for the region default). */
    private var startPosition: FloatArray? = null
    private var movementDone: CompletableDeferred<RegionConnectResult>? = null
    private var handshake: Incoming.RegionHandshake? = null
    private var facts: RegionFacts? = null
    private var cameraPosition = floatArrayOf(128f, 128f, 30f)

    private fun agentId(): UUID = facts!!.agentId
    private fun sessionId(): UUID = facts!!.sessionId
    private fun circuitCode(): Int = facts!!.circuitCode

    /**
     * Connect to the region in [facts]: open the circuit, run the
     * handshake, and start the live flow. Returns Connected with
     * the region once AgentMovementComplete arrives, or Failed
     * with the trunk's wording when the simulator does not answer
     * in time. A Failed connect leaves no circuit behind — retry
     * with a fresh call.
     */
    suspend fun connect(facts: RegionFacts): RegionConnectResult {
        if (state == RegionConnectState.CONNECTING || state == RegionConnectState.CONNECTED) {
            return RegionConnectResult.Failed("Already connected to a region")
        }
        this.facts = facts
        state = RegionConnectState.CONNECTING
        lastError = null
        region = null
        handshake = null
        // A re-enter starts at the crossing's position (the
        // trunk's `enterSimulator(initialPosition)`); a first
        // connect starts at the region default. Consumed here so
        // a later connect never reuses a stale position.
        cameraPosition = startPosition?.copyOf() ?: floatArrayOf(128f, 128f, 30f)
        startPosition = null

        val c = circuitFactory(scope, facts.simIp, facts.simPort)
        circuit = c
        c.start()
        val done = CompletableDeferred<RegionConnectResult>()
        movementDone = done
        // UNDISPATCHED: the flows do not replay, so subscribe
        // before the first packet can arrive (the trunk's rule).
        collectJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            c.messages.collect { onMessage(it) }
        }
        lostJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            c.lost.collect {
                if (it == Msg.UseCircuitCode) {
                    done.complete(
                        RegionConnectResult.Failed("The simulator did not answer the circuit request"),
                    )
                }
            }
        }
        c.send(Messages.useCircuitCode(facts.circuitCode, facts.sessionId, facts.agentId))
        c.send(Messages.completeAgentMovement(facts.agentId, facts.sessionId, facts.circuitCode))
        sendAgentUpdate()

        val result = withTimeoutOrNull(handshakeTimeoutMs) { done.await() }
        if (result == null) {
            val reason = "The simulator did not complete the handshake in " +
                "${handshakeTimeoutMs / 1000.0} seconds".replace(".0 ", " ")
            closeCircuit()
            if (state == RegionConnectState.CONNECTING) {
                state = RegionConnectState.FAILED
                lastError = reason
            }
            movementDone = null
            return RegionConnectResult.Failed(reason)
        }
        if (state != RegionConnectState.CONNECTING) {
            // Disconnected while the handshake was in flight.
            closeCircuit()
            movementDone = null
            return RegionConnectResult.Failed(lastError ?: "Disconnected while connecting")
        }
        return when (result) {
            is RegionConnectResult.Connected -> {
                state = RegionConnectState.CONNECTED
                region = result.region
                movementDone = null
                updateJob = scope.launch { agentUpdateLoop() }
                watchdogJob = scope.launch { watchdog() }
                environmentJob = scope.launch { fetchEnvironment() }
                result
            }
            is RegionConnectResult.Failed -> {
                closeCircuit()
                state = RegionConnectState.FAILED
                lastError = result.reason
                movementDone = null
                result
            }
        }
    }

    /**
     * Disconnect: stop the loops, close the circuit, forget the
     * region. Idempotent; safe to call from the watchdog itself.
     * Cancels an in-flight re-enter first, so a disconnect never
     * resurrects the connection. A connect still awaiting its
     * handshake is left to time out on its own (bounded by
     * [handshakeTimeoutMs]) — it finds the circuit already closed
     * and reports Failed, never CONNECTED.
     */
    fun disconnect() {
        // The re-enter window matters here: between the loop's
        // closeCircuit and its next connect the state is
        // DISCONNECTED with no circuit, yet a re-enter is in
        // flight — an early return then would let it resurrect
        // the connection after the caller asked to stop.
        if (state == RegionConnectState.DISCONNECTED && circuit == null &&
            reenterJob?.isActive != true
        ) return
        reenterJob?.cancel()
        reenterJob = null
        queuedCrossing = null
        pendingCrossing = null
        lastCrossingError = null
        closeCircuit()
        state = RegionConnectState.DISCONNECTED
    }

    private fun closeCircuit() {
        collectJob?.cancel()
        lostJob?.cancel()
        updateJob?.cancel()
        watchdogJob?.cancel()
        environmentJob?.cancel()
        collectJob = null
        lostJob = null
        updateJob = null
        watchdogJob = null
        environmentJob = null
        circuit?.close()
        circuit = null
    }

    /**
     * The CrossedRegion auto re-enter (the trunk's
     * `onMessage` → `enterSimulator` discipline, head
     * `e5839404`): follow the queued crossing onto the
     * neighbour with the same session / agent / circuit code,
     * starting at the crossing's position, then loop — a
     * crossing that arrived while the handshake was in flight
     * is re-entered once the region is CONNECTED.
     *
     * The loop waits out a handshake in flight instead of
     * tearing it down (the trunk's `switchLock` serializes the
     * same way); a crossing that arrives while the state is
     * FAILED or DISCONNECTED is left queued and inert — the
     * next crossing overwrites the slot, so nothing stale is
     * ever followed. The old region's objects are forgotten
     * BEFORE the new circuit starts (the trunk's
     * `enterSimulator` clears the scene first, so the new
     * region's stream is never wiped by a later clear); the
     * environment stands until the new region's fetch replaces
     * it.
     *
     * A failed re-enter ends the connection (state FAILED,
     * [lastCrossingError] carries the trunk's wording) with no
     * circuit left behind — unlike the trunk, the shell closes
     * the old circuit before the new handshake, so there is no
     * old circuit to fall back to; the activity re-connects by
     * logging in again. A crossing that arrives on a circuit
     * already closing is dropped (its collector is gone) — the
     * trunk drops it the same way when it cancels the old
     * circuit's jobs.
     */
    private suspend fun reenterLoop() {
        while (true) {
            while (state == RegionConnectState.CONNECTING) delay(50)
            if (state != RegionConnectState.CONNECTED) return
            val crossing = queuedCrossing ?: return
            queuedCrossing = null
            lastCrossingError = null
            session.clearWorld()
            closeCircuit()
            state = RegionConnectState.DISCONNECTED
            startPosition = crossing.position.copyOf()
            val next = RegionFacts(
                simIp = crossing.ip,
                simPort = crossing.port,
                circuitCode = circuitCode(),
                seedCapability = crossing.seedCapability,
                sessionId = sessionId(),
                agentId = agentId(),
            )
            when (val result = connect(next)) {
                is RegionConnectResult.Connected -> {
                    // Loop: a crossing may have queued while the
                    // handshake was in flight.
                }
                is RegionConnectResult.Failed -> {
                    lastCrossingError =
                        "Crossing into the next region failed: ${result.reason}"
                    return
                }
            }
        }
    }

    /**
     * The caps environment fetch after the connect (the trunk's
     * `startCaps`): seed capability → environment sample →
     * `ViewerSession.applyEnvironment`, with the water height
     * from the RegionHandshake. A null fetch (no ExtEnvironment,
     * a failed fetch, no day cycle) leaves the session's sky
     * alone; the fetch never applies after a disconnect — the
     * job is cancelled with the circuit, and the state check
     * here is the second guard.
     */
    private suspend fun fetchEnvironment() {
        val h = http ?: return
        val f = facts ?: return
        val water = region?.waterHeight ?: 20f
        val env = EnvironmentFetch.fetch(h, f.seedCapability, environmentClock(), water) ?: return
        if (state == RegionConnectState.CONNECTED) session.applyEnvironment(env)
    }

    /**
     * One raw simulator message, as the circuit emits it. Object
     * messages feed the session (unknown ids are requested in
     * full); the handshake messages drive the connect; a region
     * crossing is recorded and re-entered on the neighbour (see
     * [reenterLoop]); anything else is ignored — the connect step
     * never chats, teleports, or answers dialogs on its own.
     */
    private fun onMessage(rx: Received) {
        if (rx.id in ObjectDecoder.MESSAGE_IDS) {
            val need = session.process(rx)
            for (chunk in need.chunked(255)) {
                circuit?.send(Messages.requestMultipleObjects(agentId(), sessionId(), chunk))
            }
            return
        }
        when (val m = Messages.parse(rx.id, rx.body)) {
            is Incoming.RegionHandshake -> {
                handshake = m
                circuit?.send(Messages.regionHandshakeReply(agentId(), sessionId()))
                circuit?.send(Messages.agentThrottle(agentId(), sessionId(), circuitCode()))
            }
            is Incoming.AgentMovementComplete -> {
                if (state != RegionConnectState.CONNECTING) return
                val h = handshake
                val info = RegionInfo(
                    name = h?.regionName ?: "",
                    simAccess = h?.simAccess ?: 0,
                    waterHeight = h?.waterHeight ?: 20f,
                    regionHandle = m.regionHandle,
                    position = m.position,
                    lookAt = m.lookAt,
                )
                cameraPosition = m.position.copyOf()
                // Complete once: a duplicate movement-complete
                // (teleport echo) must not re-send the wearables.
                if (movementDone?.complete(RegionConnectResult.Connected(info)) == true) {
                    sendAgentUpdate()
                    circuit?.send(Messages.agentWearablesRequest(agentId(), sessionId()))
                }
            }
            is Incoming.CrossedRegion -> {
                // The simulator moved us to the neighbour: record
                // the crossing and follow it. The re-enter runs on
                // its own job (the trunk's `scope.launch` around
                // `enterSimulator`) — never inline here, because
                // the re-enter closes this circuit, and this
                // message is being collected on it.
                val crossing = CrossedRegionFacts(
                    ip = m.ip,
                    port = m.port,
                    regionHandle = m.regionHandle,
                    seedCapability = m.seedCap,
                    position = m.position,
                    lookAt = m.lookAt,
                )
                pendingCrossing = crossing
                crossingCount++
                queuedCrossing = crossing
                if (reenterJob?.isActive != true) {
                    reenterJob = scope.launch { reenterLoop() }
                }
            }
            else -> { /* not the connect step's concern */ }
        }
    }

    /** Keep the camera at our avatar so the simulator streams the objects around us. */
    private fun followOwnAvatar() {
        val me = session.ownAvatar() ?: return
        cameraPosition = floatArrayOf(me.position.x, me.position.y, me.position.z)
    }

    /**
     * The idle AgentUpdate the simulator needs to keep us alive
     * in the region — carrying the solved pose when one is fresh
     * (Layer 1 egress: body rotation from the torso yaw, head
     * rotation relative to the body), the trunk's idle update
     * otherwise. A stale pose, a pose without a torso or a head,
     * or no pose source at all all send idle — never a
     * half-posed update, never a stale one.
     */
    private fun sendAgentUpdate() {
        val c = circuit ?: return
        val frame = poseSource?.invoke()
        val posed = if (frame != null && PoseAgentUpdate.isFresh(frame, poseClock())) {
            PoseAgentUpdate.agentUpdateWithPose(
                agentId(), sessionId(),
                cameraPosition[0], cameraPosition[1], cameraPosition[2],
                pose = frame.pose,
            )
        } else {
            null
        }
        if (posed != null) {
            c.send(posed)
            agentUpdatesWithPose++
        } else {
            c.send(
                Messages.agentUpdate(
                    agentId(), sessionId(),
                    cameraPosition[0], cameraPosition[1], cameraPosition[2],
                ),
            )
            agentUpdatesIdle++
        }
    }

    /** The trunk's agentUpdateLoop: an idle update every second while connected. */
    private suspend fun agentUpdateLoop() {
        while (scope.isActive) {
            followOwnAvatar()
            sendAgentUpdate()
            delay(agentUpdateIntervalMs)
        }
    }

    /** The trunk's watchdog: silence past the timeout ends the session. */
    private suspend fun watchdog() {
        while (scope.isActive) {
            delay(watchdogIntervalMs)
            val c = circuit ?: continue
            if (state == RegionConnectState.CONNECTED &&
                System.currentTimeMillis() - c.lastReceivedAt > silenceTimeoutMs
            ) {
                lastError = "The simulator stopped responding"
                disconnect()
                return
            }
        }
    }
}
