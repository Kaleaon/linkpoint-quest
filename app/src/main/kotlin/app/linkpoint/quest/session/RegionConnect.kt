package app.linkpoint.quest.session

import app.linkpoint.core.net.AgentControl
import app.linkpoint.core.net.Caps
import app.linkpoint.core.net.Circuit
import app.linkpoint.core.net.EventQueue
import app.linkpoint.core.net.GroupRoleChange
import app.linkpoint.core.net.GroupRoleUpdate
import app.linkpoint.core.net.Http
import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.MapBlockInfo
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Msg
import app.linkpoint.core.net.Outgoing
import app.linkpoint.core.net.Received
import app.linkpoint.core.net.SimEvent
import app.linkpoint.core.audio.SoundEvent
import app.linkpoint.core.image.TextureFetcher
import app.linkpoint.core.llsd.Llsd
import app.linkpoint.core.llsd.asLlsdMap
import app.linkpoint.core.model.AvatarClassifiedDetail
import app.linkpoint.core.model.InMemoryMuteCacheStore
import app.linkpoint.core.model.InventoryFolder
import app.linkpoint.core.model.InventoryItem
import app.linkpoint.core.model.MediaPlayback
import app.linkpoint.core.model.MuteCacheStore
import app.linkpoint.core.model.ParcelAccessEntry
import app.linkpoint.core.model.ParcelInfo
import app.linkpoint.core.model.TerrainInfo
import app.linkpoint.core.model.ParcelMedia
import app.linkpoint.core.model.PaymentValidator
import app.linkpoint.core.model.TaskInventoryItem
import app.linkpoint.core.scene.MaterialFetcher
import app.linkpoint.core.scene.MeshFetcher
import app.linkpoint.core.scene.ObjectDecoder
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaImplState
import app.linkpoint.quest.render.MediaFaceKey
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.tracking.PoseCalibration
import app.linkpoint.quest.login.LoginRegionFacts
import app.linkpoint.quest.xr.allowPublishOf
import app.linkpoint.quest.xr.applyMediaCommand
import app.linkpoint.quest.xr.DIR_CLASSIFIED_QUERY_CATEGORY
import app.linkpoint.quest.xr.DIR_CLASSIFIED_QUERY_FLAGS
import app.linkpoint.quest.xr.DIR_FIND_FLAGS_EVENTS
import app.linkpoint.quest.xr.DIR_FIND_FLAGS_GROUPS
import app.linkpoint.quest.xr.DIR_FIND_FLAGS_PEOPLE
import app.linkpoint.quest.xr.DIR_FIND_FLAGS_PLACES
import app.linkpoint.quest.xr.FRIEND_RIGHTS_ALL
import app.linkpoint.quest.xr.FriendRequestSend
import app.linkpoint.quest.xr.FriendSend
import app.linkpoint.quest.xr.FriendshipOfferEntry
import app.linkpoint.quest.xr.GroupChatLeave
import app.linkpoint.quest.xr.GroupChatOpen
import app.linkpoint.quest.xr.GroupInviteEntry
import app.linkpoint.quest.xr.GroupInviteSend
import app.linkpoint.quest.xr.GroupNoticeEntry
import app.linkpoint.quest.xr.GroupRoleRow
import app.linkpoint.quest.xr.ChatSessionInviteEntry
import app.linkpoint.quest.xr.ChatSessionEventReply
import app.linkpoint.quest.xr.ChatSessionStartReply
import app.linkpoint.quest.xr.ForceCloseChatSession
import app.linkpoint.quest.xr.chatSessionAcceptBody
import app.linkpoint.quest.xr.groupListingFromEvent
import app.linkpoint.quest.xr.parseChatSessionInvitation
import app.linkpoint.quest.xr.parseChatSessionEventReply
import app.linkpoint.quest.xr.parseChatSessionStartReply
import app.linkpoint.quest.xr.parseForceCloseChatSession
import app.linkpoint.quest.xr.parseDottedIpv4OrNull
import app.linkpoint.quest.xr.parseLoginUuidOrNull
import app.linkpoint.quest.xr.canonicalCapabilities
import app.linkpoint.quest.xr.parseSeedCapabilityOrNull
import app.linkpoint.quest.xr.InventoryOfferEntry
import app.linkpoint.quest.xr.InventoryGiveSend
import app.linkpoint.quest.xr.LANDMARK_ASSET_TYPE
import app.linkpoint.quest.xr.LURE_OFFER_MESSAGE
import app.linkpoint.quest.xr.Locomotion
import app.linkpoint.quest.xr.LocomotionIntent
import app.linkpoint.quest.xr.LureSend
import app.linkpoint.quest.xr.maturePublishOf
import app.linkpoint.quest.xr.MUTE_TYPE_GROUP
import app.linkpoint.quest.xr.MUTE_TYPE_OBJECT
import app.linkpoint.quest.xr.MUTE_TYPE_RESIDENT
import app.linkpoint.quest.xr.MuteListFetch
import app.linkpoint.quest.xr.MuteListFetchResult
import app.linkpoint.quest.xr.MuteListSeed
import app.linkpoint.quest.xr.TaskInventoryFetch
import app.linkpoint.quest.xr.TaskInventoryFetchResult
import app.linkpoint.quest.xr.NoticeAttachmentSend
import app.linkpoint.quest.xr.noticeAttachmentBucket
import app.linkpoint.quest.xr.sitResponseOutcome
import app.linkpoint.quest.xr.soundEventOf
import app.linkpoint.quest.xr.packEventSearchText
import app.linkpoint.quest.xr.PARCEL_ACCESS_ALLOWED
import app.linkpoint.quest.xr.ParcelAccessListEntry
import app.linkpoint.quest.xr.PARCEL_ACCESS_BANNED
import app.linkpoint.quest.xr.PARCEL_RETURN_OTHER
import app.linkpoint.quest.xr.PLACE_SEARCH_CATEGORY_ANY
import app.linkpoint.quest.xr.ObjectDragEvent
import app.linkpoint.quest.xr.ObjectTouchHit
import app.linkpoint.quest.xr.OfferSend
import app.linkpoint.quest.xr.AVATAR_NOTES_MAX_LENGTH
import app.linkpoint.quest.xr.OWN_PROFILE_ABOUT_MAX_LENGTH
import app.linkpoint.quest.xr.OWN_PROFILE_FIRST_LIFE_ABOUT_MAX_LENGTH
import app.linkpoint.quest.xr.OWN_PROFILE_URL_MAX_LENGTH
import app.linkpoint.quest.xr.ScriptDialogAnswer
import app.linkpoint.quest.xr.ScriptQuestionAnswer
import app.linkpoint.quest.xr.SitResponseOutcome
import app.linkpoint.quest.xr.SolvedFrame
import app.linkpoint.quest.xr.TAKE_COPY_DESTINATION
import app.linkpoint.quest.xr.TAKE_DESTINATION
import app.linkpoint.quest.xr.DELETE_DESTINATION
import app.linkpoint.quest.xr.RETURN_DESTINATION
import app.linkpoint.quest.xr.DUPLICATE_OFFSET
import app.linkpoint.quest.xr.TELEPORT_MAP_LOOKUP_TIMEOUT_MS
import app.linkpoint.quest.xr.TELEPORT_RETRY_DELAY_MS
import app.linkpoint.quest.xr.TYPING_NOTICE_TEXT
import app.linkpoint.quest.xr.TeleportFinishFacts
import app.linkpoint.quest.xr.TeleportLureEntry
import app.linkpoint.quest.xr.TeleportRequestSend
import app.linkpoint.quest.xr.TeleportRetryRequest
import app.linkpoint.quest.xr.TeleportRetryState
import app.linkpoint.quest.xr.noticeSendText
import app.linkpoint.quest.xr.TRANSACTION_FLAGS_DEST_GROUP
import app.linkpoint.quest.xr.VrOutfit
import app.linkpoint.quest.xr.ProfileEntry
import app.linkpoint.quest.xr.parseTeleportFinish
import app.linkpoint.quest.xr.parcelInfoOfEvent
import app.linkpoint.quest.xr.parcelMediaOfUpdate
import app.linkpoint.quest.xr.regionHandleFor
import java.io.IOException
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
    /**
     * M6 step 493 — the generated data-class
     * toString printed the circuit code, the
     * seed capability (a bearer address) and
     * the session id verbatim, against the
     * never-logged rule above, so any log,
     * status word or bug report interpolating
     * the facts leaked them
     * (docs/M6-REGION-SECRET-TOSTRING.md).
     * The three secrets stand redacted; host,
     * port and the (public) agent id stay for
     * diagnosis.
     */
    override fun toString(): String =
        "RegionFacts(simIp=$simIp, simPort=$simPort, " +
            "circuitCode=<redacted>, " +
            "seedCapability=<redacted>, " +
            "sessionId=<redacted>, agentId=$agentId)"

    companion object {
        /**
         * Build connect facts from the login binding's region
         * facts, or null when either UUID does not parse, the
         * simulator address is not canonical dotted IPv4, or
         * the port is not a real UDP port — the caller then
         * reports "no region" instead of connecting with a
         * made-up id or dialling a host the grid never named
         * (M6 step 586, docs/M6-SIM-IP-CANONICAL.md: the login
         * `sim_ip` / `sim_port` stood unchecked here, the
         * TeleportFinish port's step-564 twin).
         */
        fun fromLogin(region: LoginRegionFacts, agentId: String): RegionFacts? {
            val session = parseLoginUuidOrNull(region.sessionId) ?: return null
            val agent = parseLoginUuidOrNull(agentId) ?: return null
            val simIp = parseDottedIpv4OrNull(region.simIp) ?: return null
            if (region.simPort !in 1..65535) return null
            return RegionFacts(
                simIp = simIp,
                simPort = region.simPort,
                circuitCode = region.circuitCode,
                // M6 step 587: a non-canonical
                // login seed reads as the absent
                // "" (no caps fetch), never a
                // POST to an aliased endpoint;
                // the UDP connect stands.
                seedCapability = parseSeedCapabilityOrNull(
                    region.seedCapability,
                ) ?: "",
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
    /**
     * Terrain texturing parameters from the
     * RegionHandshake (M6 step 396 —
     * docs/M6-TERRAIN-HANDSHAKE.md), or null when
     * the handshake carried no terrain block.
     */
    val terrain: TerrainInfo? = null,
) {
    /** Region grid coordinates from the handle (the core model's derivation). */
    val gridX: Int get() = regionGridX(regionHandle)
    val gridY: Int get() = regionGridY(regionHandle)

    // The region name, handle and the wearer's
    // position / look direction never ride a
    // toString (M6 step 531) — where the wearer
    // stands is theirs, like the coarse feed's
    // positions (step 524) and a teleport
    // destination (step 526). Access level,
    // water height and terrain presence stay.
    override fun toString(): String =
        "RegionInfo(name=<redacted>, " +
            "simAccess=$simAccess, " +
            "waterHeight=$waterHeight, " +
            "regionHandle=<redacted>, " +
            "position=<redacted>, " +
            "lookAt=<redacted>, " +
            "terrain=${if (terrain != null) "<present>" else "null"})"
}

/** A region crossing the simulator announced (CrossedRegion). */
data class CrossedRegionFacts(
    val ip: String,
    val port: Int,
    val regionHandle: Long,
    val seedCapability: String,
    val position: FloatArray,
    val lookAt: FloatArray,
) {
    /**
     * M6 step 492 — the generated data-class
     * toString printed the seed capability
     * (a bearer <redacted>) verbatim, so any
     * log, status word or bug report
     * interpolating the crossing leaked it
     * (docs/M6-CROSSING-SECRET-TOSTRING.md).
     * The seed stands redacted; the rest
     * stays for diagnosis.
     */
    override fun toString(): String =
        "CrossedRegionFacts(ip=$ip, port=$port, " +
            "regionHandle=$regionHandle, " +
            "seedCapability=<redacted>, " +
            "position=${position.contentToString()}, " +
            "lookAt=${lookAt.contentToString()})"
}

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
    data class Failed(val reason: String) : RegionConnectResult {
        // The reason never rides a toString
        // (M6 step 534): it can carry grid /
        // simulator text (a kick reason);
        // its length stays for diagnosis.
        override fun toString(): String =
            "Failed(reason=<redacted:${reason.length}>)"
    }
}

/**
 * What a followed region crossing came back with, for the
 * status line (M2 follow-up — docs/M2-REGION-CROSSING.md):
 * the re-enter landed on the neighbour, or it failed and the
 * connection is dead. The initial connect never reports here —
 * the activity already handles its result directly.
 */
sealed interface RegionChange {
    /** The re-enter landed on the neighbour. */
    data class Crossed(val region: RegionInfo, val crossingCount: Int) : RegionChange
    /** The re-enter failed; [reason] is [RegionConnect.lastCrossingError]. */
    data class Failed(val reason: String) : RegionChange {
        // The reason never rides a toString
        // (M6 step 534), as on the connect
        // result; its length stays.
        override fun toString(): String =
            "Failed(reason=<redacted:${reason.length}>)"
    }
}

/**
 * What a region-name lookup came back with (M6 teleport,
 * step 19 — docs/M6-TELEPORT.md). Carries no token.
 */
sealed interface RegionLookup {
    /** The name matched a map block: the request's region handle. */
    data class Found(val regionHandle: Long) : RegionLookup
    /** The grid answered, but no block carries that name. */
    data object NoSuchRegion : RegionLookup
    /** The grid did not answer within the lookup timeout. */
    data object TimedOut : RegionLookup
    /** Not CONNECTED, or no circuit: the lookup never went out. */
    data object NotConnected : RegionLookup
}

/**
 * The status line after a followed crossing, in the activity's
 * voice ("Logged in as … — crossed into …"). A blank region
 * name never invents one — the line says "the next region".
 * A failed crossing says so and tells the wearer to log in
 * again (the connection is dead; there is no old region to
 * fall back to).
 */
fun regionChangeStatusText(avatarName: String, change: RegionChange): String =
    when (change) {
        is RegionChange.Crossed -> {
            val name = change.region.name.ifBlank { "the next region" }
            "Logged in as $avatarName — crossed into $name " +
                "(region ${change.region.regionHandle}) — crossing ${change.crossingCount}."
        }
        is RegionChange.Failed ->
            "Logged in as $avatarName — ${change.reason} (log in again to reconnect)."
    }

/**
 * The status line after a cross-region teleport lands (M6
 * teleport, step 20 — docs/M6-EVENT-QUEUE.md): the wearer is in
 * the destination now, and the flat line + the VR panel (through
 * the form snapshot) must name it, not the region the wearer
 * teleported from. A blank region name never invents one — the
 * line says "the next region".
 */
fun teleportArrivedStatusText(avatarName: String, region: RegionInfo): String {
    val name = region.name.ifBlank { "the next region" }
    return "Logged in as $avatarName — arrived in $name (region ${region.regionHandle})."
}

/**
 * The reason a KickUser disconnects with (M6 step 344 —
 * docs/M6-KICK-USER.md): the simulator's own words, or
 * the trunk's default when it sent none
 * (`ViewerSession`'s KickUser arm: `reason.ifBlank {
 * "You were disconnected by the simulator" }`). A
 * non-blank reason stands verbatim — it is the grid's
 * sentence, not ours to rewrite.
 */
fun kickReason(reason: String): String =
    reason.ifBlank { "You were disconnected by the simulator" }

/**
 * The status line after the simulator kicks the wearer
 * (M6 step 344): who they were logged in as, the kick's
 * reason, and the way back — the connection is dead, so
 * logging in again is the only route, the failed-
 * crossing line's shape.
 */
fun kickStatusText(avatarName: String, reason: String): String =
    "Logged in as $avatarName — ${kickReason(reason)} (log in again to reconnect)."

/**
 * How long [RegionConnect.logout] waits for the
 * LogoutReply before disconnecting anyway (M6 step
 * 345 — docs/M6-LOGOUT.md): the trunk's 5 s
 * (`ViewerSession.logout`'s `withTimeoutOrNull(5_000)`).
 * A simulator that never answers must not hold the
 * teardown hostage.
 */
const val LOGOUT_REPLY_TIMEOUT_MS: Long = 5_000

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
 * `enterSimulator` discipline, head `e5839404`); each landing
 * or failure is reported through [onRegionChanged] so the
 * activity's status line follows the crossing instead of
 * naming the region the wearer logged into; anything else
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
 * Once CONNECTED, the region's capabilities are fetched on the
 * same scope ([fetchCapsAndEnvironment]: the seed capability →
 * the caps map, stored as [capabilities] — the trunk's
 * `startCaps` after `enterSimulator` — then the environment
 * sample from the same map, so one seed POST serves both). The
 * caps map is the mesh and texture fetch's capability source:
 * [meshFetcher] reads [meshCapability] (`GetMesh2`, falling back
 * to `GetMesh`, the trunk `ViewerHost`'s rule) and
 * [textureFetcher] reads [textureCapability] (`GetTexture`) on
 * every request, so a fetcher created before the caps land simply
 * waits — and the display-name lookup reads
 * [displayNameCapability] (`GetDisplayNames`) the same way, and
 * the inventory fetch reads [inventoryCapability]
 * (`FetchInventoryDescendents2`) the same way. A failed caps fetch leaves the sky and the fetchers
 * alone — the connect still stands; the next connect
 * re-fetches. [disconnect] clears the caps and the fetchers
 * (with their caches — the next region's assets are not the old
 * region's), so a stale map never serves
 * a new region. A null [http] means no caps and no fetch at all
 * (the harness default — the activity passes the real client, so
 * on-device both always run).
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
 * [calibrationSource] is the activity's current pose
 * calibration (docs/M3-CALIBRATION.md): it shifts the body yaw
 * so the wearer's calibrated facing reads zero on the grid, and
 * the head-relative rotation is unchanged by it.
 *
 * What is NOT here yet: terrain rendering (LayerData
 * chunks are retained since M6 step 392 and decoded
 * into the session heightfield since step 394 —
 * docs/M6-TERRAIN-DECODER.md — but no mesh draws the
 * ground). Until a real
 * Quest runs it, everything is UNVERIFIED-ON-DEVICE.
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
    /** The clock the teleport retry's stale-failure window reads (epoch milliseconds; injected for the harness). */
    private val retryClock: () -> Long = { System.currentTimeMillis() },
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
    /**
     * The latest locomotion intent, when the frame loop is
     * running (the activity passes `{ frameLoop?.lastLocomotion }`
     * — null until Enter VR). Null means no movement input: every
     * update carries zero control flags and no snap-turn offset.
     * A stale intent (older than [Locomotion] freshness) sends no
     * movement flags, but its yaw offset is accumulated state and
     * is still applied — the avatar does not snap back when the
     * input goes quiet (docs/M4-TOUCH-LOCOMOTION.md).
     */
    private val locomotionSource: (() -> LocomotionIntent?)? = null,
    /**
     * The current pose calibration, when one has been taken (the
     * activity passes `{ poseCalibration }` — NONE until the
     * wearer taps CALIBRATE on the capture-settings view, and
     * cleared on Exit VR). Null means no calibration: the raw
     * yaw goes to the grid unchanged
     * (docs/M3-CALIBRATION.md).
     */
    private val calibrationSource: (() -> PoseCalibration?)? = null,
    /**
     * Called when a followed region crossing lands or fails
     * (the activity passes a lambda that rewrites its status
     * line — the flat one and, through the form snapshot, the
     * VR panel's — so the wearer sees the region they are
     * actually in, not the one they logged into). Null means
     * nobody listens: the crossing still re-enters, the status
     * line just keeps naming the old region (the harness
     * default). Invoked from the re-enter loop on the connect
     * scope — the activity posts to the UI thread itself.
     */
    private val onRegionChanged: ((RegionChange) -> Unit)? = null,
    /**
     * Called when the simulator kicks the wearer (M6 step
     * 344 — docs/M6-KICK-USER.md): the kick's reason
     * ([kickReason] applied), after the disconnect has
     * landed, so the activity's status line can name why
     * the connection died instead of the watchdog's
     * generic silence a minute later. Null means nobody
     * listens: the disconnect still lands and
     * [lastError] still carries the reason (the harness
     * default). Invoked on the circuit's collection
     * scope — the activity posts to the UI thread itself.
     */
    private val onKicked: ((String) -> Unit)? = null,
    /**
     * Called with each simulator chat line (M6 chat, step 1 —
     * docs/M6-CHAT.md): the decoded `Incoming
     * .ChatFromSimulator`, as the circuit delivers it. Null
     * means nobody listens: the line is dropped, the connect
     * itself is unaffected. Invoked on the circuit's collection
     * scope — the activity posts to the UI thread itself.
     */
    private val onChat: ((Incoming.ChatFromSimulator) -> Unit)? = null,
    /**
     * Called with each 1:1 instant message (M6 chat, step 3 —
     * docs/M6-CHAT.md): the decoded `Incoming
     * .InstantMessage`, as the circuit delivers it. Only
     * dialog-0 messages reach here as chat — the connect
     * delivers every ImprovedInstantMessage it decodes and the
     * listener's log decides what counts (group sessions,
     * offers and typing notices are not 1:1 chat). Null means
     * nobody listens: the message is dropped, the connect
     * itself is unaffected. Invoked on the circuit's collection
     * scope — the activity posts to the UI thread itself.
     */
    private val onInstantMessage: ((Incoming.InstantMessage) -> Unit)? = null,
    /**
     * Called with each group-session message (M6 chat, step 5 —
     * docs/M6-CHAT.md): the decoded `Incoming.InstantMessage`
     * with dialog [ImDialog.SESSION_SEND], as the circuit
     * delivers it. The connect delivers every
     * ImprovedInstantMessage to [onInstantMessage] as well — a
     * group line reaches both listeners, and each log decides
     * what counts (the 1:1 log ignores dialog 17, the group
     * log ignores everything else). Null means nobody listens:
     * the message is dropped, the connect itself is
     * unaffected. Invoked on the circuit's collection scope —
     * the activity posts to the UI thread itself.
     */
    private val onGroupMessage: ((Incoming.InstantMessage) -> Unit)? = null,
    /**
     * Called with each typing notice (M6 chat, step 7 —
     * docs/M6-CHAT.md): the decoded `Incoming.InstantMessage`
     * with dialog [ImDialog.TYPING_START] (41) or
     * [ImDialog.TYPING_STOP] (42), as the circuit delivers it.
     * The connect delivers every ImprovedInstantMessage to
     * [onInstantMessage] as well — a typing notice reaches
     * both listeners, and each log decides what counts (the
     * 1:1 log ignores dialogs 41/42, the typing presence
     * ignores everything else). Null means nobody listens:
     * the notice is dropped, the connect itself is
     * unaffected. Invoked on the circuit's collection scope —
     * the activity posts to the UI thread itself.
     */
    private val onTyping: ((Incoming.InstantMessage) -> Unit)? = null,
    /**
     * Called with each inventory offer (M6 chat, step 8 —
     * docs/M6-CHAT.md): the decoded `Incoming.InstantMessage`
     * with dialog [ImDialog.INVENTORY_OFFERED] (4, from
     * another resident) or [ImDialog.TASK_INVENTORY_OFFERED]
     * (9, from a scripted object), as the circuit delivers it.
     * The connect delivers every ImprovedInstantMessage to
     * [onInstantMessage] as well — an offer reaches both
     * listeners, and each log decides what counts (the 1:1 log
     * ignores dialogs 4/9, the offer log ignores everything
     * else). Null means nobody listens: the offer is dropped,
     * the connect itself is unaffected, and the connect never
     * answers an offer on its own. Invoked on the circuit's
     * collection scope — the activity posts to the UI thread
     * itself.
     */
    private val onInventoryOffer: ((Incoming.InstantMessage) -> Unit)? = null,
    /**
     * Called with each friendship offer (M6 chat, step 10 —
     * docs/M6-CHAT.md): the decoded `Incoming.InstantMessage`
     * with dialog [ImDialog.FRIENDSHIP_OFFERED] (38), as the
     * circuit delivers it. The connect delivers every
     * ImprovedInstantMessage to [onInstantMessage] as well —
     * an offer reaches both listeners, and each log decides
     * what counts (the 1:1 log ignores dialog 38, the friend
     * log ignores everything else). Null means nobody
     * listens: the offer is dropped, the connect itself is
     * unaffected, and the connect never answers an offer on
     * its own. Invoked on the circuit's collection scope —
     * the activity posts to the UI thread itself.
     */
    private val onFriendshipOffer: ((Incoming.InstantMessage) -> Unit)? = null,
    /**
     * Called with each friendship-offer answer (M6, step 80 —
     * docs/M6-FRIEND-OFFER.md): the decoded `Incoming
     * .InstantMessage` with dialog [ImDialog
     * .FRIENDSHIP_ACCEPTED] (39) or [ImDialog
     * .FRIENDSHIP_DECLINED] (40), as the circuit delivers it
     * — what the grid sends the offerer when an offer they
     * sent is answered. The connect delivers every
     * ImprovedInstantMessage to [onInstantMessage] as well —
     * an answer reaches both listeners, and each log decides
     * what counts (the 1:1 log ignores dialogs 39/40, the
     * answer model ignores everything else). Null means
     * nobody listens: the answer is dropped, the connect
     * itself is unaffected, and the connect never answers an
     * offer on its own. Invoked on the circuit's collection
     * scope — the activity posts to the UI thread itself.
     */
    private val onFriendshipAnswer: ((Incoming.InstantMessage) -> Unit)? = null,
    /**
     * Called with each people-directory reply (M6, step 104 —
     * docs/M6-FRIEND-ADD-BY-NAME.md): the decoded `Incoming
     * .DirPeopleReply` (DirPeopleReply, Low 36), as the circuit
     * delivers it — the answer to a [searchPeopleByName] the
     * activity sent, carrying the query id the search went out
     * under. The connect delivers every reply to the listener
     * and the listener matches the query id: a reply for a
     * search that already timed out or closed is dropped
     * there, never offered on. Null means nobody listens: the
     * reply is dropped, the connect itself is unaffected.
     * Invoked on the circuit's collection scope — the activity
     * posts to the UI thread itself.
     */
    private val onPeopleSearchResults: ((Incoming.DirPeopleReply) -> Unit)? = null,
    /**
     * Called with each group-directory reply (M6, step 117 —
     * docs/M6-GROUP-SEARCH.md): the decoded `Incoming
     * .DirGroupsReply` (DirGroupsReply, Low 38), as the circuit
     * delivers it — the answer to a [searchGroupsByName] the
     * activity sent, carrying the query id the search went out
     * under. The connect delivers every reply to the listener
     * and the listener matches the query id: a reply for a
     * search that already timed out or closed is dropped
     * there, never joined on. Null means nobody listens: the
     * reply is dropped, the connect itself is unaffected.
     * Invoked on the circuit's collection scope — the activity
     * posts to the UI thread itself.
     */
    private val onGroupSearchResults: ((Incoming.DirGroupsReply) -> Unit)? = null,
    /**
     * Called with each events-directory reply (M6, step 118 —
     * docs/M6-EVENT-SEARCH.md): the decoded `Incoming
     * .DirEventsReply` (DirEventsReply, Low 37), as the circuit
     * delivers it — the answer to a [searchEventsByName] the
     * activity sent, carrying the query id the search went out
     * under. The connect delivers every reply to the listener
     * and the listener matches the query id: a reply for a
     * search that already timed out or closed is dropped
     * there, never listed on. Null means nobody listens: the
     * reply is dropped, the connect itself is unaffected.
     * Invoked on the circuit's collection scope — the activity
     * posts to the UI thread itself.
     */
    private val onEventSearchResults: ((Incoming.DirEventsReply) -> Unit)? = null,
    /**
     * Called with each places-directory reply (M6, step 119 —
     * docs/M6-PLACE-SEARCH.md): the decoded `Incoming
     * .DirPlacesReply` (DirPlacesReply, Low 35), as the circuit
     * delivers it — the answer to a [searchPlacesByName] the
     * activity sent, carrying the query id the search went out
     * under. The connect delivers every reply to the listener
     * and the listener matches the query id: a reply for a
     * search that already timed out or closed is dropped
     * there, never listed on. Null means nobody listens: the
     * reply is dropped, the connect itself is unaffected.
     * Invoked on the circuit's collection scope — the activity
     * posts to the UI thread itself.
     */
    private val onPlaceSearchResults: ((Incoming.DirPlacesReply) -> Unit)? = null,
    /**
     * Called with each classifieds-directory reply (M6,
     * step 358 — docs/M6-CLASSIFIEDS-SEARCH.md): the
     * decoded `Incoming.DirClassifiedReply`
     * (DirClassifiedReply, Low 41), as the circuit
     * delivers it — the answer to a
     * [searchClassifiedsByText] the activity sent,
     * carrying the query id the search went out under.
     * The connect delivers every reply to the listener
     * and the listener matches the query id: a reply
     * for a search that already timed out or closed is
     * dropped there, never listed on. Null means nobody
     * listens: the reply is dropped, the connect itself
     * is unaffected. Invoked on the circuit's
     * collection scope — the activity posts to the UI
     * thread itself.
     */
    private val onClassifiedSearchResults: ((Incoming.DirClassifiedReply) -> Unit)? = null,
    /**
     * Called with each classified-detail reply (M6,
     * step 359 — docs/M6-CLASSIFIEDS-SEARCH.md): the
     * decoded `Incoming.ClassifiedInfoReply`
     * (ClassifiedInfoReply, Low 44), as the circuit
     * delivers it — the answer to a
     * [requestClassifiedInfo] the activity sent,
     * carrying the classified id the ask went out
     * for. The connect delivers every reply to the
     * listener and the listener matches the
     * classified id: a reply for a detail that
     * already timed out or closed is dropped there,
     * never painted on. Null means nobody listens:
     * the reply is dropped, the connect itself is
     * unaffected. Invoked on the circuit's
     * collection scope — the activity posts to the
     * UI thread itself.
     */
    private val onClassifiedInfo: ((Incoming.ClassifiedInfoReply) -> Unit)? = null,
    /**
     * Called with each parcel-info reply (M6, step 120 —
     * docs/M6-PLACE-TELEPORT.md): the decoded `Incoming
     * .ParcelInfoReply` (ParcelInfoReply, Low 55), as the
     * circuit delivers it — the answer to a [requestParcelInfo]
     * the activity sent, carrying the parcel id the ask went
     * out under. The connect delivers every reply to the
     * listener and the listener matches the parcel id: a reply
     * for an ask that already timed out or closed is dropped
     * there, never teleported on. Null means nobody listens:
     * the reply is dropped, the connect itself is unaffected.
     * Invoked on the circuit's collection scope — the activity
     * posts to the UI thread itself.
     */
    private val onParcelInfo: ((Incoming.ParcelInfoReply) -> Unit)? = null,
    /**
     * Called with each event-info reply (M6, step 121 —
     * docs/M6-EVENT-TELEPORT.md): the decoded `Incoming
     * .EventInfoReply` (EventInfoReply, Low 180), as the
     * circuit delivers it — the answer to a [requestEventInfo]
     * the activity sent, carrying the event id the ask went
     * out under. The connect delivers every reply to the
     * listener and the listener matches the event id: a reply
     * for an ask that already timed out or closed is dropped
     * there, never teleported on. Null means nobody listens:
     * the reply is dropped, the connect itself is unaffected.
     * Invoked on the circuit's collection scope — the activity
     * posts to the UI thread itself.
     */
    private val onEventInfo: ((Incoming.EventInfoReply) -> Unit)? = null,
    /**
     * Called with each teleport lure (M6, step 47 —
     * docs/M6-TELEPORT-LURE.md): the decoded `Incoming
     * .InstantMessage` with dialog [ImDialog.LURE_USER] (22),
     * as the circuit delivers it. The connect delivers every
     * ImprovedInstantMessage to [onInstantMessage] as well —
     * a lure reaches both listeners, and each log decides
     * what counts (the 1:1 log ignores dialog 22, the lure
     * log ignores everything else). Null means nobody
     * listens: the lure is dropped, the connect itself is
     * unaffected, and the connect never answers a lure on
     * its own. Invoked on the circuit's collection scope —
     * the activity posts to the UI thread itself.
     */
    private val onTeleportLure: ((Incoming.InstantMessage) -> Unit)? = null,
    /**
     * Called with each teleport request (M6, step 123 —
     * docs/M6-TELEPORT-REQUEST.md): the decoded `Incoming
     * .InstantMessage` with dialog [ImDialog.REQUEST_LURE]
     * (26), as the circuit delivers it. The connect delivers
     * every ImprovedInstantMessage to [onInstantMessage] as
     * well — a request reaches both listeners, and each log
     * decides what counts (the 1:1 log ignores dialog 26,
     * the request log ignores everything else). Null means
     * nobody listens: the request is dropped, the connect
     * itself is unaffected, and the connect never answers a
     * request on its own. Invoked on the circuit's
     * collection scope — the activity posts to the UI thread
     * itself.
     */
    private val onTeleportRequest: ((Incoming.InstantMessage) -> Unit)? = null,
    /**
     * Called with each group invitation (M6, step 51 —
     * docs/M6-GROUP-INVITES.md): the decoded `Incoming
     * .InstantMessage` with dialog [ImDialog.GROUP_INVITATION]
     * (3), as the circuit delivers it. The connect delivers
     * every ImprovedInstantMessage to [onInstantMessage] as
     * well — an invitation reaches both listeners, and each
     * log decides what counts (the 1:1 log ignores dialog 3,
     * the invite log ignores everything else). Null means
     * nobody listens: the invitation is dropped, the connect
     * itself is unaffected, and the connect never answers an
     * invitation on its own. Invoked on the circuit's
     * collection scope — the activity posts to the UI thread
     * itself.
     */
    private val onGroupInvite: ((Incoming.InstantMessage) -> Unit)? = null,
    /**
     * Called with each script dialog (M6 step 29 —
     * docs/M6-SCRIPT-DIALOG.md): the decoded `Incoming
     * .ScriptDialog` (an object's llDialog / llTextBox prompt),
     * as the circuit delivers it. Null means nobody listens:
     * the dialog is dropped, the connect itself is unaffected,
     * and the connect never answers a dialog on its own.
     * Invoked on the circuit's collection scope — the activity
     * posts to the UI thread itself.
     */
    private val onScriptDialog: ((Incoming.ScriptDialog) -> Unit)? = null,
    /**
     * Called with each script permission request (M6 step 30
     * — docs/M6-SCRIPT-QUESTION.md): the decoded `Incoming
     * .ScriptQuestion` (an object's llRequestPermissions
     * prompt), as the circuit delivers it. Null means nobody
     * listens: the request is dropped, the connect itself is
     * unaffected, and the connect never answers a question on
     * its own. Invoked on the circuit's collection scope —
     * the activity posts to the UI thread itself.
     */
    private val onScriptQuestion: ((Incoming.ScriptQuestion) -> Unit)? = null,
    /**
     * Called with each friends-presence notice (M6 friends
     * list, step 39 — docs/M6-FRIENDS-LIST.md): the decoded
     * `Incoming.OnlineStatus` (OnlineNotification, Low 322, /
     * OfflineNotification, Low 323), as the circuit delivers
     * it. The simulator sends one per online friend after
     * login, and one per friend who comes online / goes
     * offline afterwards — the listener's model merges the
     * named ids into the buddy list, and ids that are not
     * buddies are ignored there, never invented into
     * friends. Null means nobody listens: the notice is
     * dropped, the connect itself is unaffected. Invoked on
     * the circuit's collection scope — the activity posts to
     * the UI thread itself.
     */
    private val onOnlineStatus: ((Incoming.OnlineStatus) -> Unit)? = null,
    /**
     * Called when another resident ends the friendship with
     * us (M6 step 50 — docs/M6-FRIENDS-LIST.md): the decoded
     * `Incoming.FriendshipTerminated` (TerminateFriendship,
     * Low 300), as the circuit delivers it. The grid sends
     * it to the other viewer when a friendship ends — the
     * listener's model drops the ex-friend from the buddy
     * list, and ids that are not buddies are ignored there,
     * never invented into removals. Null means nobody
     * listens: the notice is dropped, the connect itself is
     * unaffected. Invoked on the circuit's collection scope —
     * the activity posts to the UI thread itself.
     */
    private val onFriendshipTerminated: ((Incoming.FriendshipTerminated) -> Unit)? = null,
    /**
     * Called with each friend-rights change (M6 step 88 —
     * docs/M6-FRIEND-RIGHTS.md): the decoded `Incoming
     * .FriendRightsChanged` (ChangeUserRights, Low 321), as
     * the circuit delivers it. The simulator sends it to the
     * granter as the echo of their GrantUserRights and to
     * the target when map/modify rights change — so the
     * listener's model applies each change to the buddy
     * list by the base's rule (a change naming a friend
     * updates the rights that friend holds over us; a
     * change naming us updates what we hold over the
     * granter), and changes naming ids that are not buddies
     * are ignored there, never invented into friends. Null
     * means nobody listens: the change is dropped, the
     * connect itself is unaffected. Invoked on the circuit's
     * collection scope — the activity posts to the UI thread
     * itself.
     */
    private val onFriendRightsChanged: ((Incoming.FriendRightsChanged) -> Unit)? = null,
    /**
     * Called with the grid's answer to leaving a group (M6
     * step 54 — docs/M6-GROUP-LEAVE.md): the decoded
     * `Incoming.LeaveGroupReply` (LeaveGroupReply, Low 348),
     * as the circuit delivers it. The simulator answers
     * every LeaveGroupRequest — success true when the
     * membership ended, false when it refused (a sole owner
     * cannot leave, per the wiki) — so the listener's model
     * drops the session only on success, and a reply for a
     * group nobody left is ignored there, never invented
     * into a leave. Null means nobody listens: the reply is
     * dropped, the connect itself is unaffected. Invoked on
     * the circuit's collection scope — the activity posts to
     * the UI thread itself.
     */
    private val onLeaveGroupReply: ((Incoming.LeaveGroupReply) -> Unit)? = null,
    /**
     * Called with the grid's answer to joining a group (M6
     * step 117 — docs/M6-GROUP-SEARCH.md): the decoded
     * `Incoming.GroupJoined` (JoinGroupReply, Low 344), as
     * the circuit delivers it. The simulator answers every
     * JoinGroupRequest — success true when the membership
     * began, false when it refused (a closed group, a
     * membership fee unpaid, the wearer at the group
     * limit) — so the listener's model names the outcome
     * and a reply for a group nobody joined is ignored
     * there, never invented into a join. The membership
     * itself gains the group only on the grid's next list,
     * never here — the base answers a successful join with
     * a system line and nothing else. Null means nobody
     * listens: the reply is dropped, the connect itself is
     * unaffected. Invoked on the circuit's collection scope
     * — the activity posts to the UI thread itself.
     */
    private val onGroupJoined: ((Incoming.GroupJoined) -> Unit)? = null,
    /**
     * Called with the grid's answer to ejecting a member
     * from a group (M6 step 69 —
     * docs/M6-GROUP-MEMBER-EJECT.md): the decoded
     * `Incoming.GroupMemberEjected`
     * (EjectGroupMemberReply, Low 346), as the circuit
     * delivers it. The simulator answers every
     * EjectGroupMemberRequest — success true when the
     * member left the group, false when it refused (the
     * wearer lacks the eject power, or the member owns the
     * group, per the wiki) — so the listener's model drops
     * the member only on success, and a reply for a group
     * with no eject in flight is ignored there, never
     * invented into an eject. Null means nobody listens:
     * the reply is dropped, the connect itself is
     * unaffected. Invoked on the circuit's collection scope
     * — the activity posts to the UI thread itself.
     */
    private val onGroupMemberEjected: ((Incoming.GroupMemberEjected) -> Unit)? = null,
    /**
     * Called with the grid's answer to inviting a resident
     * to a group (M6 step 151 —
     * docs/M6-GROUP-INVITE-SEND.md): the decoded
     * `Incoming.GroupInviteResponse` (InviteGroupResponse,
     * Low 350), as the circuit delivers it. The dataserver
     * answers every InviteGroupRequest — the invitation
     * recorded, with the group's membership fee and member
     * limit beside it — so the listener's model names the
     * confirmation and a reply for a group with no invite
     * in flight is ignored there, never invented into an
     * invite. Null means nobody listens: the reply is
     * dropped, the connect itself is unaffected. Invoked on
     * the circuit's collection scope — the activity posts
     * to the UI thread itself.
     */
    private val onInviteGroupResponse: ((Incoming.GroupInviteResponse) -> Unit)? = null,
    /**
     * Called with the wearer's group list (M6 chat, step 6 —
     * docs/M6-CHAT.md): the decoded `Incoming.AgentGroupData`
     * (AgentGroupDataUpdate), as the circuit delivers it. The
     * simulator sends it on login and whenever the list
     * changes; the listener names the group sessions from it
     * (the group's name, by group id). Null means nobody
     * listens: the update is dropped, the connect itself is
     * unaffected. Invoked on the circuit's collection scope —
     * the activity posts to the UI thread itself.
     */
    private val onAgentGroupData: ((Incoming.AgentGroupData) -> Unit)? = null,
    /**
     * Called with resolved group names (M6 step 371 —
     * docs/M6-LEGACY-NAMES.md): the UUIDGroupNameReply
     * merged into the display-name cache, group id to name.
     * The listener names the group sessions from it. Null
     * means nobody listens: the names still merge into the
     * cache. Invoked on the circuit's collection scope.
     */
    private val onGroupNames: ((Map<UUID, String>) -> Unit)? = null,
    /**
     * Called with the wearer's per-group profile-listing
     * flags (M6 step 65 — docs/M6-GROUP-LISTING.md): the
     * caps AgentGroupDataUpdate event's parallel
     * NewGroupData block, read the base's way
     * ([groupListingFromEvent]) — group id to the flag,
     * only for the groups the event names with a usable
     * flag. An event that carries no listing information
     * (the OpenSim form) never reaches here, so the
     * listener never has to tell "no info" from
     * "unlisted". Null means nobody listens: the event
     * is dropped, the connect itself is unaffected.
     * Invoked on the event queue's scope — the activity
     * posts to the UI thread itself.
     */
    private val onGroupListing: ((Map<UUID, Boolean>) -> Unit)? = null,
    /**
     * Called with each chat-session invitation
     * (M6 step 376 — docs/M6-CHAT-SESSION-INVITE.md):
     * the caps ChatterBoxInvitation event decoded
     * the base's way ([parseChatSessionInvitation],
     * IM and voice forms). An unparseable body
     * never reaches here. Null means nobody
     * listens: the invitation is dropped, the
     * connect itself is unaffected. Invoked on
     * the event queue's scope — the activity
     * posts to the UI thread itself.
     */
    private val onChatSessionInvite: ((ChatSessionInviteEntry) -> Unit)? = null,
    /**
     * Called with each chat-session start reply
     * (M6 step 378 — docs/M6-CHAT-SESSION-START-REPLY.md):
     * the caps ChatterBoxSessionStartReply event
     * decoded the base's way
     * ([parseChatSessionStartReply]). An
     * unparseable body never reaches here. Null
     * means nobody listens: the reply is dropped,
     * the connect itself is unaffected. Invoked
     * on the event queue's scope — the activity
     * posts to the UI thread itself.
     */
    private val onChatSessionStartReply: ((ChatSessionStartReply) -> Unit)? = null,
    /**
     * Called with each chat-session event reply
     * (M6 step 379 — docs/M6-CHAT-SESSION-EVENT-REPLY.md):
     * the caps ChatterBoxSessionEventReply event
     * decoded the base's way
     * ([parseChatSessionEventReply] — only a
     * literal-false success is a failure). The
     * listener re-joins a failed tracked member
     * group's session; a success changes nothing.
     * An unparseable body never reaches here. Null
     * means nobody listens: the reply is dropped,
     * the connect itself is unaffected. Invoked
     * on the event queue's scope — the activity
     * posts to the UI thread itself.
     */
    private val onChatSessionEventReply: ((ChatSessionEventReply) -> Unit)? = null,
    /**
     * Called with each force-closed chat session
     * (M6 step 379 — docs/M6-CHAT-SESSION-EVENT-REPLY.md):
     * the caps ForceCloseChatterBoxSession event
     * decoded the base's way
     * ([parseForceCloseChatSession] — session id
     * and reason). The listener forgets the
     * session and surfaces the reason. An
     * unparseable body never reaches here. Null
     * means nobody listens: the close is dropped,
     * the connect itself is unaffected. Invoked
     * on the event queue's scope — the activity
     * posts to the UI thread itself.
     */
    private val onForceCloseChatSession: ((ForceCloseChatSession) -> Unit)? = null,
    /**
     * Called with the wearer's worn clothing / body parts (M6
     * inventory, step 16 — docs/M6-INVENTORY.md): the decoded
     * `Incoming.AgentWearablesUpdate` (AgentWearablesUpdate,
     * Low 382), as the circuit delivers it. The simulator sends
     * it in answer to the wearables request the connect makes
     * on movement-complete, and again on every wearable change
     * — including the echo of our own AgentIsNowWearing — so
     * the listener's model replaces its set wholesale,
     * serial-guarded. Null means nobody listens: the update is
     * dropped, the connect itself is unaffected. Invoked on the
     * circuit's collection scope — the activity posts to the UI
     * thread itself.
     */
    private val onWearables: ((Incoming.AgentWearablesUpdate) -> Unit)? = null,
    /**
     * Called with each avatar-animation update (M6 sit, step 32 —
     * docs/M6-SIT.md): the decoded `Incoming.AvatarAnimation`
     * (AvatarAnimation, High 20), as the circuit delivers it. The
     * simulator sends it whenever an avatar's active animation
     * set changes — including our own avatar's, which is how the
     * shell learns whether a sit it asked for actually took: the
     * listener's model classifies the set through the trunk's
     * `AvatarAnimations` (SIT / SIT_GROUND ids) and confirms the
     * pose. Null means nobody listens: the update is dropped, the
     * connect itself is unaffected. Invoked on the circuit's
     * collection scope — the activity posts to the UI thread itself.
     */
    private val onAvatarAnimation: ((Incoming.AvatarAnimation) -> Unit)? = null,
    /**
     * Called with the outcome of an object-sit request
     * (M6 sit handshake, step 351 — docs/M6-SIT.md): the
     * decoded `Incoming.AvatarSitResponse` (High 21)
     * classified by `sitResponseOutcome` against the
     * pending target. CONFIRM means this connect already
     * answered with AgentSit (High 7) — the half of the
     * handshake this shell never sent, so an approved sit
     * never completed; REFUSED means the grid denied the
     * seat (null target) and the listener falls back to
     * standing. STALE replies never reach the listener.
     * Null means nobody listens: the handshake still runs,
     * only the report is dropped. Invoked on the
     * circuit's collection scope — the activity posts to
     * the UI thread itself.
     */
    private val onSitResponse: ((Incoming.AvatarSitResponse, SitResponseOutcome) -> Unit)? = null,
    /**
     * Called with a resident's profile (M6 profile view, step
     * 46 — docs/M6-PROFILE.md): the decoded `Incoming
     * .AvatarProperties` (AvatarPropertiesReply, Low 171), as
     * the circuit delivers it. The simulator sends it in answer
     * to the [requestProfile] this connect makes — the listener's
     * model caches it by avatar id, and a reply for an avatar
     * nobody asked about is cached all the same (the grid only
     * answers a request, so an unasked reply cannot arrive).
     * Null means nobody listens: the reply is dropped, the
     * connect itself is unaffected. Invoked on the circuit's
     * collection scope — the activity posts to the UI thread itself.
     */
    private val onProfile: ((Incoming.AvatarProperties) -> Unit)? = null,
    /**
     * Called with our private notes about a resident
     * (M6 avatar notes, step 349 —
     * docs/M6-AVATAR-NOTES.md): the decoded `Incoming
     * .AvatarNotesReply` (AvatarNotesReply, Low 176), as
     * the circuit delivers it. The simulator sends it in
     * answer to the [requestAvatarNotes] this connect
     * makes — the listener's model caches it by target
     * id, blank included (the grid's "no notes" is an
     * answer, not silence). Null means nobody listens:
     * the reply is dropped, the connect itself is
     * unaffected. Invoked on the circuit's collection
     * scope — the activity posts to the UI thread itself.
     */
    private val onAvatarNotes: ((Incoming.AvatarNotesReply) -> Unit)? = null,
    /**
     * Called with a resident's profile picks (M6
     * profile lists, step 380 — docs/M6-PROFILE-LISTS.md):
     * the decoded `Incoming.AvatarPicksReply`
     * (AvatarPicksReply, Low 178), as the circuit
     * delivers it. The simulator sends it in answer to
     * the [requestAvatarPicks] this connect makes — the
     * listener's model caches it by target id, empty
     * list included (the grid's "none listed" is an
     * answer, not silence). Null means nobody listens:
     * the reply is dropped, the connect itself is
     * unaffected. Invoked on the circuit's collection
     * scope — the activity posts to the UI thread itself.
     */
    private val onAvatarPicks: ((Incoming.AvatarPicksReply) -> Unit)? = null,
    /**
     * Called with a resident's profile classifieds (M6
     * profile lists, step 380): the decoded `Incoming
     * .AvatarClassifiedReply` (AvatarClassifiedReply,
     * Low 42) — [onAvatarPicks]'s mirror, answering
     * [requestAvatarClassifieds].
     */
    private val onAvatarClassifieds: ((Incoming.AvatarClassifiedReply) -> Unit)? = null,
    /**
     * Called with one profile pick in full (M6 pick
     * detail, step 381 — docs/M6-PICK-DETAIL.md): the
     * decoded `Incoming.PickInfoReply` (PickInfoReply,
     * Low 184), as the circuit delivers it. The
     * simulator sends it in answer to the
     * [requestPickInfo] this connect makes — the
     * listener matches it to the ask in flight by
     * pick id, so a late reply for a closed detail
     * drops. Null means nobody listens: the reply is
     * dropped, the connect itself is unaffected.
     * Invoked on the circuit's collection scope — the
     * activity posts to the UI thread itself.
     */
    private val onPickInfo: ((Incoming.PickInfoReply) -> Unit)? = null,
    /**
     * Called with an object's properties (M6 object
     * inspector, step 81 — docs/M6-OBJECT-INSPECT.md): the
     * decoded `Incoming.ObjectPropertiesFamily`
     * (ObjectPropertiesFamily, Medium 10), as the circuit
     * delivers it. The simulator sends it in answer to the
     * [requestObjectProperties] this connect makes — the
     * listener's model caches it by object id, and a reply
     * for an object nobody asked about is cached all the
     * same (the grid only answers a request, so an unasked
     * reply cannot arrive). Null means nobody listens: the
     * reply is dropped, the connect itself is unaffected.
     * Invoked on the circuit's collection scope — the
     * activity posts to the UI thread itself.
     */
    private val onObjectPropertiesFamily: ((Incoming.ObjectPropertiesFamily) -> Unit)? = null,
    /**
     * Called with full object properties (M6 step
     * 357): the decoded `Incoming.ObjectProperties`
     * (ObjectProperties, Medium 9), as the circuit
     * delivers it. The simulator sends it in answer
     * to the [selectObject] this connect makes — the
     * listener merges each record into its inspect
     * cache (the creator rides only here). Null
     * means nobody listens: the reply is dropped,
     * the connect itself is unaffected. Invoked on
     * the circuit's collection scope.
     */
    private val onObjectProperties: ((Incoming.ObjectProperties) -> Unit)? = null,
    /**
     * Called with an object's pay price (M6 object pay,
     * step 109 — docs/M6-OBJECT-PAY.md): the decoded
     * `Incoming.PayPriceReply` (PayPriceReply, Low 162), as
     * the circuit delivers it. The simulator sends it in
     * answer to the [requestObjectPayPrice] this connect
     * makes — the listener's model caches it by object id,
     * and a reply for an object nobody asked about is
     * cached all the same (the grid only answers a request,
     * so an unasked reply cannot arrive). Null means nobody
     * listens: the reply is dropped, the connect itself is
     * unaffected. Invoked on the circuit's collection scope
     * — the activity posts to the UI thread itself.
     */
    private val onPayPrice: ((Incoming.PayPriceReply) -> Unit)? = null,
    /**
     * Called with the region's estate covenant (M6 estate
     * covenant, step 354 — docs/M6-ESTATE-COVENANT.md):
     * the decoded `Incoming.EstateCovenantReply`
     * (EstateCovenantReply, Low 204), as the circuit
     * delivers it. The simulator sends it in answer to
     * the [requestEstateCovenant] this connect makes —
     * the listener's model replaces its record whole.
     * Null means nobody listens: the reply is dropped,
     * the connect itself is unaffected. Invoked on the
     * circuit's collection scope — the activity posts to
     * the UI thread itself.
     */
    private val onEstateCovenant: ((Incoming.EstateCovenantReply) -> Unit)? = null,
    /**
     * Called with one of the current parcel's access
     * lists (M6 parcel access, step 355 —
     * docs/M6-PARCEL-ACCESS.md): the decoded
     * `Incoming.ParcelAccessListReply`
     * (ParcelAccessListReply, Low 216), as the circuit
     * delivers it. The simulator sends one per list
     * asked — Allowed (flags 1) and Banned (flags 2)
     * answer separately — in answer to the
     * [requestParcelAccessLists] this connect makes.
     * Null means nobody listens: the reply is dropped,
     * the connect itself is unaffected. Invoked on the
     * circuit's collection scope — the activity posts
     * to the UI thread itself.
     */
    private val onParcelAccessList: ((Incoming.ParcelAccessListReply) -> Unit)? = null,
    /**
     * Called with a group's profile (M6 group-profile
     * lookup, step 52 — docs/M6-GROUP-PROFILE.md): the
     * decoded `Incoming.GroupProfileReply`
     * (GroupProfileReply, Low 352), as the circuit delivers
     * it. The simulator sends it in answer to the
     * [requestGroupProfile] this connect makes — the
     * listener's model caches the name by group id, and a
     * reply for a group nobody asked about is cached all the
     * same (the grid only answers a request, so an unasked
     * reply cannot arrive). Null means nobody listens: the
     * reply is dropped, the connect itself is unaffected.
     * Invoked on the circuit's collection scope — the
     * activity posts to the UI thread itself.
     */
    private val onGroupProfile: ((Incoming.GroupProfileReply) -> Unit)? = null,
    /**
     * Called with a group's notice list (M6 group notices,
     * step 57 — docs/M6-GROUP-NOTICES.md): the decoded
     * `Incoming.GroupNoticesListReply` (GroupNoticesListReply,
     * Low 59), as the circuit delivers it. The simulator
     * sends it in answer to the [requestGroupNotices] this
     * connect makes — the listener's model replaces that
     * group's list wholesale, and a reply for a group
     * nobody asked about replaces its list all the same
     * (the grid only answers a request, so an unasked
     * reply cannot arrive). Null means nobody listens: the
     * reply is dropped, the connect itself is unaffected.
     * Invoked on the circuit's collection scope — the
     * activity posts to the UI thread itself.
     */
    private val onGroupNoticesList: ((Incoming.GroupNoticesListReply) -> Unit)? = null,
    /**
     * Called with a group's member list (M6 group members,
     * step 66 — docs/M6-GROUP-MEMBERS.md): the decoded
     * `Incoming.GroupMembersData` (GroupMembersReply, Low
     * 367), as the circuit delivers it. The simulator sends
     * it in answer to the [requestGroupMembers] this connect
     * makes — the listener's model replaces that group's
     * list wholesale, and a reply for a group nobody asked
     * about replaces its list all the same (the grid only
     * answers a request, so an unasked reply cannot arrive).
     * Null means nobody listens: the reply is dropped, the
     * connect itself is unaffected. Invoked on the circuit's
     * collection scope — the activity posts to the UI thread
     * itself.
     */
    private val onGroupMembers: ((Incoming.GroupMembersData) -> Unit)? = null,
    /**
     * Called with a group's role list (M6 group roles,
     * step 70 — docs/M6-GROUP-ROLES.md): the decoded
     * `Incoming.GroupRolesData` (GroupRoleDataReply, Low
     * 372), as the circuit delivers it. The simulator sends
     * it in answer to the [requestGroupRoles] this connect
     * makes — the listener's model replaces that group's
     * list wholesale, and a reply for a group nobody asked
     * about replaces its list all the same (the grid only
     * answers a request, so an unasked reply cannot arrive).
     * Null means nobody listens: the reply is dropped, the
     * connect itself is unaffected. Invoked on the circuit's
     * collection scope — the activity posts to the UI thread
     * itself.
     */
    private val onGroupRoles: ((Incoming.GroupRolesData) -> Unit)? = null,
    /**
     * Called with our titles in one group (M6 group titles,
     * step 134 — docs/M6-GROUP-TITLE.md): the decoded
     * `Incoming.GroupTitlesData` (GroupTitlesReply, Low
     * 376), as the circuit delivers it. The simulator sends
     * it in answer to the [requestGroupTitles] this connect
     * makes — the listener's model replaces that group's
     * list wholesale, and a reply for a group nobody asked
     * about replaces its list all the same (the grid only
     * answers a request, so an unasked reply cannot arrive).
     * Null means nobody listens: the reply is dropped, the
     * connect itself is unaffected. Invoked on the circuit's
     * collection scope — the activity posts to the UI thread
     * itself.
     */
    private val onGroupTitles: ((Incoming.GroupTitlesData) -> Unit)? = null,
    /**
     * Called with a group notice as an instant message (M6
     * group notices, step 57 — docs/M6-GROUP-NOTICES.md):
     * the decoded `Incoming.InstantMessage` with dialog
     * [ImDialog.GROUP_NOTICE] (32, a fresh push from the
     * grid) or [ImDialog.GROUP_NOTICE_REQUESTED] (37,
     * answering our [requestGroupNotice]), as the circuit
     * delivers it. The 1:1 log ignores both dialogs — a
     * notice is never a 1:1 message — and the listener's
     * model parses the subject + body + attachment out of
     * the message + bucket through the trunk's
     * `parseGroupNoticePayload`. Dialogs 33/34 (what the
     * grid sends the wearer when a notice attachment is
     * accepted / declined) go nowhere: the shell takes no
     * attachments yet, and the flat viewer answers those
     * receipts in its own notice flow. Null means nobody
     * listens: the notice is dropped, the connect itself is
     * unaffected. Invoked on the circuit's collection scope
     * — the activity posts to the UI thread itself.
     */
    private val onGroupNotice: ((Incoming.InstantMessage) -> Unit)? = null,
    /**
     * Called with the wearer's L$ balance (M6 balance, step 48 —
     * docs/M6-BALANCE.md): the decoded `Incoming.MoneyBalance`
     * (MoneyBalanceReply, Low 314), as the circuit delivers it.
     * The simulator sends it in answer to the
     * [requestMoneyBalance] this connect makes with the connect
     * — and again whenever money moves, as a payment notice
     * carrying a TransactionInfo block: the listener's model
     * takes the balance from either shape, on success only,
     * and never invents a notice from the fields. Null means
     * nobody listens: the reply is dropped, the connect itself
     * is unaffected. Invoked on the circuit's collection scope —
     * the activity posts to the UI thread itself.
     */
    private val onMoneyBalance: ((Incoming.MoneyBalance) -> Unit)? = null,
    /**
     * Called when the simulator starts a teleport we asked for
     * (M6 teleport, step 19 — docs/M6-TELEPORT.md): the decoded
     * `Incoming.TeleportStart`, as the circuit delivers it. The
     * simulator sends it once the request is accepted; a failed
     * request reports through [onTeleportFailed] instead, never
     * here. Null means nobody listens: the start is dropped, the
     * connect itself is unaffected. Invoked on the circuit's
     * collection scope — the activity posts to the UI thread
     * itself.
     */
    private val onTeleportStart: ((Incoming.TeleportStart) -> Unit)? = null,
    /**
     * Called with the simulator's teleport progress (M6
     * teleport, step 19): the decoded `Incoming
     * .TeleportProgress`, carrying the simulator's own status
     * text. Null means nobody listens: the progress is dropped,
     * the connect itself is unaffected. Invoked on the circuit's
     * collection scope — the activity posts to the UI thread
     * itself.
     */
    private val onTeleportProgress: ((Incoming.TeleportProgress) -> Unit)? = null,
    /**
     * Called when the simulator refuses a teleport (M6 teleport,
     * step 19): the decoded `Incoming.TeleportFailed`, carrying
     * the reason. Null means nobody listens: the failure is
     * dropped, the connect itself is unaffected. Invoked on the
     * circuit's collection scope — the activity posts to the UI
     * thread itself.
     */
    private val onTeleportFailed: ((Incoming.TeleportFailed) -> Unit)? = null,
    /**
     * Called when a teleport lands inside the current region (M6
     * teleport, step 19): the decoded `Incoming.TeleportLocal`,
     * carrying the new position + look direction. The connect
     * itself moves the camera to that position and sends an
     * AgentUpdate at once (the flat viewer's TeleportLocal
     * handling), so the listener only has to report it. A
     * teleport to another region never arrives here — its
     * arrival is TeleportFinish over the event queue
     * (docs/M6-EVENT-QUEUE.md), re-entered through the crossing
     * machinery and reported through [onTeleportArrived]. Null
     * means nobody listens: the landing is dropped, the connect
     * itself is unaffected. Invoked on the circuit's collection
     * scope — the activity posts to the UI thread itself.
     */
    private val onTeleportLocal: ((Incoming.TeleportLocal) -> Unit)? = null,
    /**
     * Called when a teleport to another region lands (M6
     * teleport, step 20 — docs/M6-EVENT-QUEUE.md): the region
     * the TeleportFinish re-enter landed on. The connect itself
     * re-entered on the destination (the crossing machinery,
     * with the same session / agent / circuit code), so the
     * listener only has to report it — the activity rewrites
     * the teleport view's status ("ARRIVED IN <region>") and
     * the flat line. A failed arrival reports through
     * [onRegionChanged] instead (the connection is dead, the
     * same as a failed crossing), never here. Null means nobody
     * listens: the arrival is dropped from the status line, the
     * connect itself is unaffected. Invoked from the re-enter
     * loop on the connect scope — the activity posts to the UI
     * thread itself.
     */
    private val onTeleportArrived: ((RegionInfo) -> Unit)? = null,
    /**
     * Called when a failed teleport arrival is retried (M6
     * teleport, step 149 — docs/M6-TELEPORT-RETRY.md): the
     * re-enter back to the previous region connected and the
     * stored request went out again — the retry the base
     * keeps for OpenSim's stale presence. The listener only
     * has to report it — the activity rewrites the teleport
     * view's status ("RETRYING TELEPORT...") and the flat
     * line. Null means nobody listens: the retry still
     * re-sends, the status line just keeps naming the
     * failure. Invoked from the re-enter loop on the connect
     * scope — the activity posts to the UI thread itself.
     */
    private val onTeleportRetry: (() -> Unit)? = null,
    /**
     * Called with each coarse nearby update (M6 radar, step 28
     * — docs/M6-COARSE-NEARBY.md): the decoded `Incoming
     * .CoarseLocations` (CoarseLocationUpdate), as the circuit
     * delivers it. The simulator sends it periodically — the
     * whole region's residents, coarse positions — so the
     * listener's model replaces its list wholesale. Null
     * means nobody listens: the update is dropped, the
     * connect itself is unaffected. Invoked on the circuit's
     * collection scope — the activity posts to the UI thread
     * itself.
     */
    private val onCoarseLocations: ((Incoming.CoarseLocations) -> Unit)? = null,
    /**
     * How long a region-name lookup waits for the simulator's
     * MapBlockReply (the base's 15 s). Injected for the harness
     * — a live lookup never waits less.
     */
    private val mapLookupTimeoutMs: Long = TELEPORT_MAP_LOOKUP_TIMEOUT_MS,
    /**
     * The cached mute list (the last downloaded file text +
     * its CRC), so the seed fetch asks the simulator with
     * the right CRC instead of re-downloading every login
     * (M6 step 36 — docs/M6-MUTE-SEED.md). The activity
     * passes a SharedPreferences-backed store (its own
     * instance, one per login); the default is the
     * in-memory store (the harness default — the cache
     * then lives as long as this connect). Keyed by agent
     * id, so a second account never reads the first one's
     * list.
     */
    private val muteCacheStore: MuteCacheStore = InMemoryMuteCacheStore(),
    /**
     * Called with the grid's mute list once the seed fetch
     * completes it (M6 step 36): the full parsed list, with
     * the object ids that suppress dialogs / permission
     * requests. The activity passes a lambda that merges
     * it into this login's mute set (never a replace) and
     * drops the queued entries the newly-seeded objects
     * already sent. Null means nobody listens: the fetch
     * still runs and still caches, the seed is dropped.
     * Invoked on the circuit's collection scope — the
     * activity posts to the UI thread itself.
     */
    private val onMuteListSeeded: ((MuteListSeed) -> Unit)? = null,
    /**
     * Called with one object's contents once the task-inventory
     * fetch completes it (M6 step 189 —
     * docs/M6-TASK-INVENTORY.md): the object id the request
     * was asked for, and the parsed list — scripts first,
     * then by name, the parser's order. The activity passes
     * a lambda that merges it into this login's contents
     * cache. Null means nobody listens: the fetch still
     * runs, the list is dropped. Invoked on the circuit's
     * collection scope — the activity posts to the UI thread
     * itself.
     */
    private val onTaskInventory: ((UUID, List<TaskInventoryItem>) -> Unit)? = null,
    /**
     * Called when one object's contents fetch ends without a
     * list (M6 step 189): the object id the request was
     * asked for, and the fetch's failure — a gap, a
     * truncation, an abort, an empty filename. The activity
     * passes a lambda that marks the object failed, so the
     * view reads "COULD NOT LOAD" instead of "LOADING..."
     * forever. Null means nobody listens: the failure is
     * dropped. Invoked on the circuit's collection scope —
     * the activity posts to the UI thread itself.
     */
    private val onTaskInventoryFailed: ((UUID, String) -> Unit)? = null,
    /**
     * Called with a script's running answer (M6 script
     * reader badge, step 190 — docs/M6-SCRIPT-RUNNING.md):
     * the decoded `Incoming.ScriptRunningReply`
     * (ScriptRunningReply, Low 245), as the circuit
     * delivers it. The simulator sends it in answer to
     * the [requestScriptRunning] this connect makes — the
     * listener's activity applies it only when it names
     * the script the reader has open, so a late reply for
     * a closed reader changes nothing. Null means nobody
     * listens: the reply is dropped, the connect itself
     * is unaffected. Invoked on the circuit's collection
     * scope — the activity posts to the UI thread itself.
     */
    private val onScriptRunning: ((Incoming.ScriptRunningReply) -> Unit)? = null,
    /**
     * Called with each simulator sound event (M6 world sounds,
     * step 182 — docs/M6-WORLD-SOUND.md): the decoded
     * `Incoming.SoundTrigger` / `AttachedSound` /
     * `AttachedSoundGainChange` / `PreloadSound`, as the circuit
     * delivers it, mapped to the trunk's `SoundEvent` the flat
     * viewer's way — the listener's scene plays them. Null means
     * nobody listens: the event is dropped, the connect itself is
     * unaffected. Invoked on the circuit's collection scope — the
     * activity posts to the UI thread itself.
     */
    private val onSoundEvent: ((SoundEvent) -> Unit)? = null,
    /**
     * Called with the parcel the wearer stands in (M6 parcel
     * music, step 185 — docs/M6-PARCEL-MUSIC.md): the
     * `ParcelInfo` (music stream URL + media) from the caps
     * ParcelProperties event, the flat viewer's
     * `ViewerSession.onEvent` arm. The simulator sends it on
     * entering a region and whenever the parcel changes; the
     * listener's player plays the stream. Null means nobody
     * listens: the event is dropped, the connect itself is
     * unaffected. Invoked on the event queue's scope — the
     * activity posts to the UI thread itself.
     */
    private val onParcelProperties: ((ParcelInfo) -> Unit)? = null,
    /**
     * Called with the parcel media (M6 parcel music, step
     * 185): the `ParcelMedia` (or null when the parcel
     * carries none) — from the caps ParcelProperties
     * event's MediaData, or from a UDP ParcelMediaUpdate
     * (Low 420) after it. Null means nobody listens: the
     * update is dropped, the connect itself is unaffected.
     * Invoked on the event queue's / circuit's scope — the
     * activity posts to the UI thread itself.
     */
    private val onParcelMedia: ((ParcelMedia?) -> Unit)? = null,
    /**
     * Called with the parcel media's playback state (M6
     * parcel music, step 185): the `MediaPlayback` after
     * each ParcelMediaCommandMessage (Low 419) the circuit
     * delivers — STOP / PAUSE / PLAY / LOOP / TIME / UNLOAD
     * / LOOP_SET, the flat viewer's table. Null means nobody
     * listens: the command is dropped, the connect itself is
     * unaffected. Invoked on the circuit's collection scope
     * — the activity posts to the UI thread itself.
     */
    private val onMediaPlayback: ((MediaPlayback) -> Unit)? = null,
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

    /** The last failure reason, when the state is FAILED or DISCONNECTED by the watchdog or a kick. */
    var lastError: String? = null
        private set

    /**
     * The grid mute-list seed fetch (M6 step 36 —
     * docs/M6-MUTE-SEED.md): one request → one answer →
     * at most one Xfer download, fed from [onMessage]
     * on the collection scope. Reset when the circuit
     * closes, so a re-enter starts a fresh request
     * instead of waiting on a dead download.
     */
    private val muteListFetch = MuteListFetch()

    /**
     * One object's task-inventory fetch (M6 step 189 —
     * docs/M6-TASK-INVENTORY.md): one request → one reply →
     * at most one Xfer download, fed from [onMessage] on
     * the collection scope. Reset when the circuit closes,
     * so a re-enter starts a fresh request instead of
     * waiting on a dead download — and reset when the
     * wearer opens another object's contents while one is
     * in flight, so the abandoned download's stale packets
     * can never match the new download's id (the fetch's
     * counter keeps moving across the reset).
     * [taskInventoryObjectId] is the object the in-flight
     * request was asked for, so the completion (or the
     * failure) reaches the listener keyed by the right
     * object — set by [requestTaskInventory] before the
     * request goes out, so no packet can land before it.
     */
    private val taskInventoryFetch = TaskInventoryFetch()
    private var taskInventoryObjectId: UUID? = null

    /**
     * The region-name lookup waiting for the simulator's
     * MapBlockReply (M6 teleport, step 19): set by
     * [lookupRegionHandle] before it sends MapNameRequest, and
     * completed by the dispatch arm when the reply arrives. One
     * lookup at a time — a second lookup while one is in flight
     * replaces the waiter, and the first caller times out on its
     * own budget instead of ever reading the second lookup's
     * answer (the deferred is cleared only when it is still
     * ours). Null when no lookup is in flight.
     */
    @Volatile
    private var mapReply: CompletableDeferred<List<MapBlockInfo>>? = null

    /**
     * The region's capability map, once fetched after CONNECTED
     * (empty until then, and cleared on disconnect — a stale map
     * never serves a new region). The mesh fetch, the texture
     * fetch and the environment fetch all read it; it is fetched
     * once per connect, never per use.
     */
    var capabilities: Map<String, String> = emptyMap()
        private set

    /**
     * The parcel the wearer stands in (M6 parcel music,
     * step 185 — docs/M6-PARCEL-MUSIC.md): the music
     * stream URL + the media, from the caps
     * ParcelProperties event. Null until the first event
     * lands; cleared on disconnect, so a stale parcel's
     * stream never follows the wearer into a new region.
     * Read by the activity's parcel-music apply.
     */
    var parcelInfo: ParcelInfo? = null
        private set

    /**
     * The parcel media (M6 parcel music, step 185): the
     * parcel's media settings, from the ParcelProperties
     * event's MediaData or a later ParcelMediaUpdate
     * (Low 420). Null when the parcel carries no media;
     * cleared on disconnect with the parcel.
     */
    var parcelMedia: ParcelMedia? = null
        private set

    /**
     * The parcel media's playback state (M6 parcel music,
     * step 185): STOPPED until a ParcelMediaCommandMessage
     * (Low 419) says otherwise. Reset whenever the media
     * URL changes — the flat viewer's rule — and cleared
     * on disconnect with the parcel.
     */
    var mediaPlayback: MediaPlayback = MediaPlayback()
        private set

    /**
     * The mesh capability URL: `GetMesh2` when the region offers
     * it, else `GetMesh`, else null (the trunk `ViewerHost`'s
     * rule — the fetcher then returns null on every request).
     */
    val meshCapability: String? get() = capabilities["GetMesh2"] ?: capabilities["GetMesh"]

    /**
     * The trunk [MeshFetcher] over [meshCapability], created once
     * the caps land (null until then — the worn-mesh resolver
     * treats a null fetcher as "no capability yet", never as a
     * failure). Cleared on disconnect with its cache.
     */
    var meshFetcher: MeshFetcher? = null
        private set

    /**
     * The texture capability URL: `GetTexture` when the
     * region offers it, else null (the fetcher then returns
     * null on every request).
     */
    val textureCapability: String? get() = capabilities["GetTexture"]

    /**
     * The notecard capability URL: `ViewerAsset` when the
     * region offers it, else null (the notecard fetch then
     * throws, never a pretend body — the flat viewer's
     * `ViewerSession.fetchNotecardText` rule, M6 step 176).
     */
    val viewerAssetCapability: String? get() = capabilities["ViewerAsset"]

    /**
     * The trunk [TextureFetcher] over [textureCapability],
     * created once the caps land (null until then — the
     * baked-texture resolver treats a null fetcher as "no
     * capability yet", never as a failure). Cleared on
     * disconnect with its cache.
     */
    var textureFetcher: TextureFetcher? = null
        private set

    /**
     * The trunk [MaterialFetcher] over
     * [viewerAssetCapability] (M6 step 389 —
     * docs/M6-MATERIAL-FETCH.md), created once the
     * caps land (null until then — the session's
     * base-material hook stays unwired and faces
     * resolve override → sDefault, never a pretend
     * asset). Cleared on disconnect with its cache.
     */
    var materialFetcher: MaterialFetcher? = null
        private set

    /**
     * The object-media capability URL:
     * `ObjectMedia` when the region offers it,
     * else null (media entries then never
     * arrive and faces keep their diffuse
     * textures). It IS in the trunk's
     * [Caps.WANTED] list, so the seed fetch
     * already asks for it (M6 step 404 —
     * docs/M6-MEDIA-PLAYBACK.md).
     */
    val objectMediaCapability: String? get() = capabilities["ObjectMedia"]

    /**
     * The ObjectMedia fetch bookkeeping (M6
     * step 404): fetched / in-flight / retry
     * versions per object, so the session's
     * every-snapshot ask only fires genuinely
     * new media versions. Cleared with the
     * circuit — the versions were the old
     * region's.
     */
    val objectMediaTracker = ObjectMediaFetchTracker()

    /** ObjectMedia fetches started this circuit. */
    var objectMediaFetchesStarted: Int = 0
        private set

    /** ObjectMedia fetches landed and applied this circuit. */
    var objectMediaFetchesLanded: Int = 0
        private set

    /** ObjectMedia fetches failed (retry stands) this circuit. */
    var objectMediaFetchesFailed: Int = 0
        private set

    /**
     * Start the due ObjectMedia fetches among
     * [objects] (M6 step 404): the session
     * snapshot hook's target, wired when the
     * caps land. Each due request POSTs on the
     * connect scope and lands through
     * [ViewerSession.applyObjectMedia]; a
     * failure marks the retry, never the
     * fetched version. No HTTP client, no
     * capability, or not CONNECTED starts
     * nothing and marks nothing, so a later
     * connected snapshot still asks. Media
     * URLs are never logged here.
     */
    fun requestObjectMedia(objects: List<SimObject>) {
        if (state != RegionConnectState.CONNECTED) return
        val h = http ?: return
        val url = objectMediaCapability ?: return
        val nowMs = System.currentTimeMillis()
        for (request in objectMediaTracker.due(objects, nowMs)) {
            objectMediaTracker.markStarted(request)
            objectMediaFetchesStarted++
            val epoch = circuitEpoch
            scope.launch {
                val result = ObjectMediaFetch.fetch(h, url, request)
                if (!circuitLandingStands(
                        epoch, circuitEpoch,
                        state == RegionConnectState.CONNECTED,
                    )
                ) {
                    // Stale (M6 step 851): the
                    // circuit this fetch belonged
                    // to is gone; drop whole — the
                    // cleared tracker must not take
                    // the old region's landed /
                    // retry mark into the new one.
                    return@launch
                }
                if (result != null) {
                    objectMediaTracker.markLanded(result)
                    objectMediaFetchesLanded++
                    session.applyObjectMedia(
                        result.objectId, result.entries,
                        result.versionString,
                    )
                } else {
                    objectMediaTracker.markFailed(
                        request, System.currentTimeMillis(),
                    )
                    objectMediaFetchesFailed++
                }
            }
        }
    }

    /**
     * The media HEAD-probe bookkeeping (M6 step
     * 405 — docs/M6-MEDIA-HEAD-PROBE.md):
     * in-flight / retry / probed-unplayable per
     * face, so the session's every-snapshot ask
     * only HEADs genuinely due impls. Cleared
     * with the circuit — the media was the old
     * region's.
     */
    val mediaHeadProbeTracker = MediaHeadProbeTracker()

    /** The HEAD prober; the platform one unless a test stands in. */
    var mediaHeadProber: MediaHeadProber = UrlConnectionMediaHeadProber()

    /** Media HEAD probes started this circuit. */
    var mediaHeadProbesStarted: Int = 0
        private set

    /** Media HEAD probes that landed a Content-Type this circuit. */
    var mediaHeadProbesLanded: Int = 0
        private set

    /** Media HEAD probes that failed (retry stands) this circuit. */
    var mediaHeadProbesFailed: Int = 0
        private set

    /**
     * Start the due media HEAD probes among
     * [impls] (M6 step 405): the session
     * snapshot hook's target, wired when the
     * caps land. Each due probe HEADs on the
     * connect scope and lands through
     * [ViewerSession.applyMediaPlugin] with the
     * vendored Content-Type mapping; a type
     * with no plugin is remembered by the
     * tracker, a failure marks the retry. No
     * HTTP client (the harness default — no
     * network intended) or not CONNECTED starts
     * nothing and marks nothing. Media URLs
     * are never logged here.
     */
    fun requestMediaHeadProbes(
        impls: Map<MediaFaceKey, MediaImplState>,
    ) {
        if (state != RegionConnectState.CONNECTED) return
        http ?: return
        val nowMs = System.currentTimeMillis()
        for (request in mediaHeadProbeTracker.due(impls, nowMs)) {
            mediaHeadProbeTracker.markStarted(request)
            mediaHeadProbesStarted++
            val epoch = circuitEpoch
            scope.launch {
                val contentType =
                    mediaHeadProber.headContentType(request.url)
                if (!circuitLandingStands(
                        epoch, circuitEpoch,
                        state == RegionConnectState.CONNECTED,
                    )
                ) {
                    // Stale (M6 step 851): drop
                    // whole, as ObjectMedia above.
                    return@launch
                }
                if (contentType != null) {
                    val plugin = ObjectMediaPlayback
                        .resolvePlugin(request.url, contentType)
                    mediaHeadProbeTracker.markLanded(request, plugin)
                    mediaHeadProbesLanded++
                    session.applyMediaPlugin(
                        request.key, request.url, plugin,
                    )
                } else {
                    mediaHeadProbeTracker.markFailed(
                        request, System.currentTimeMillis(),
                    )
                    mediaHeadProbesFailed++
                }
            }
        }
    }

    /**
     * The object-media navigate capability
     * URL: `ObjectMediaNavigate` when the
     * region offers it, else null (accepted
     * navigations then stand locally, the sim
     * never told). It IS in the trunk's
     * [Caps.WANTED] list, so the seed fetch
     * already asks for it (M6 step 406 —
     * docs/M6-MEDIA-NAVIGATE.md).
     */
    val objectMediaNavigateCapability: String?
        get() = capabilities["ObjectMediaNavigate"]

    /**
     * The ObjectMediaNavigate POST bookkeeping
     * (M6 step 406): in-flight / retry per
     * face, so a repeat navigation to the
     * same URL never double-POSTs and a failed
     * POST retries only after 30 s. Cleared
     * with the circuit — the media was the
     * old region's.
     */
    val mediaNavigateTracker = MediaNavigateTracker()

    /**
     * Circuit epoch for blocking-HTTP landings
     * (M6 step 406 for navigate POSTs,
     * generalized step 851 —
     * docs/M6-CIRCUIT-LANDING.md): bumped when
     * a circuit closes, so a completion that
     * returns after a disconnect / re-enter is
     * stale and dropped whole — no counter, no
     * retry mark against the new region.
     * `state == CONNECTED` alone cannot judge
     * it: a re-enter reconnects inside this
     * same instance, so the old region's fetch
     * can return to a CONNECTED connect that
     * is no longer its region.
     */
    private var circuitEpoch: Int = 0

    /** ObjectMediaNavigate POSTs started this circuit. */
    var mediaNavigatePostsStarted: Int = 0
        private set

    /** ObjectMediaNavigate POSTs the sim accepted this circuit. */
    var mediaNavigatePostsLanded: Int = 0
        private set

    /** ObjectMediaNavigate POSTs that failed (retry stands) this circuit. */
    var mediaNavigatePostsFailed: Int = 0
        private set

    /** Navigations suppressed as duplicates / inside the retry window. */
    var mediaNavigatePostsSuppressed: Int = 0
        private set

    /**
     * POST one accepted media navigation (M6
     * step 406): the session hook's target,
     * wired when the caps land. The POST runs
     * on the connect scope through
     * [MediaNavigatePost] with the vendored
     * payload shape; the tracker's dedup /
     * retry discipline decides whether it goes
     * out at all. No HTTP client, no
     * capability, or not CONNECTED starts
     * nothing and marks nothing. A completion
     * from a dead circuit (epoch moved) is
     * dropped stale. Media URLs are never
     * logged here.
     */
    fun requestMediaNavigate(request: MediaNavigateRequest) {
        if (state != RegionConnectState.CONNECTED) return
        val h = http ?: return
        val url = objectMediaNavigateCapability ?: return
        if (!mediaNavigateTracker.tryStart(
                request, System.currentTimeMillis(),
            )
        ) {
            mediaNavigatePostsSuppressed++
            return
        }
        mediaNavigatePostsStarted++
        val epoch = circuitEpoch
        scope.launch {
            val ok = MediaNavigatePost.post(h, url, request)
            if (epoch != circuitEpoch ||
                state != RegionConnectState.CONNECTED
            ) {
                // Stale: the circuit this POST
                // belonged to is gone; its answer
                // says nothing about the new one.
                return@launch
            }
            if (ok) {
                mediaNavigateTracker.markLanded(request)
                mediaNavigatePostsLanded++
            } else {
                mediaNavigateTracker.markFailed(
                    request, System.currentTimeMillis(),
                )
                mediaNavigatePostsFailed++
            }
        }
    }

    /**
     * The media group-id request bookkeeping
     * (M6 step 408 —
     * docs/M6-MEDIA-GROUP-PERMS.md): one
     * properties request per media object
     * whose group bit could decide a perms
     * verdict, resolved by any properties
     * reply for it. Cleared with the circuit.
     */
    val mediaGroupIdTracker = MediaGroupIdTracker()

    /** Media group-id properties requests sent this circuit. */
    var mediaGroupIdRequestsStarted: Int = 0
        private set

    /**
     * Ask for the group ids media perms need
     * (M6 step 408): the session snapshot
     * hook's target, wired when the caps
     * land. Each due object gets one
     * RequestObjectPropertiesFamily (the
     * inspect pair's sender); the reply lands
     * ownership in the store and resolves the
     * tracker. Not CONNECTED starts nothing
     * and marks nothing.
     */
    fun requestMediaGroupIds(objects: List<SimObject>) {
        if (state != RegionConnectState.CONNECTED) return
        for (objectId in mediaGroupIdTracker.due(
            objects, session.agentUuid,
            System.currentTimeMillis(),
        )) {
            if (requestObjectProperties(objectId)) {
                mediaGroupIdTracker.markStarted(
                    objectId, System.currentTimeMillis(),
                )
                mediaGroupIdRequestsStarted++
            }
        }
    }

    /**
     * The display-names capability URL: `GetDisplayNames`
     * when the region offers it, else null (the lookup then
     * never POSTs and every plate keeps reading "Resident").
     * The seed fetch asks for it explicitly — it is not in
     * the trunk's [Caps.WANTED] list (docs/M5-SOCIAL.md).
     */
    val displayNameCapability: String? get() = capabilities["GetDisplayNames"]

    /**
     * The per-region display-name cache (M5 social, part 2):
     * resolved names + the ids already asked for, filled by
     * [resolveDisplayNames] from the activity's presence
     * listener and read by the world scene's names provider.
     * Cleared on disconnect with the caps map, so the next
     * region never plates the old region's names.
     */
    val displayNames = DisplayNameCache()

    /**
     * Resolve [ids] over the region's GetDisplayNames
     * capability, merging the answers into [displayNames]
     * and returning the names held after the merge. A null
     * client, no capability URL, or no unresolved ids is a
     * no-op — the plates stay as they are. Never throws
     * except on cancellation.
     */
    suspend fun resolveDisplayNames(ids: Set<UUID>): Map<UUID, String> {
        // M6 step 852: judged on the circuit epoch
        // (step 851), not state alone — a crossing
        // re-enter reconnects inside this instance,
        // so a fetch blocked in HTTP across it would
        // otherwise merge the old region's names into
        // the cleared cache and legacy-mark its
        // presence ids on the new region, where an
        // unanswered mark plates "Resident" for good
        // on a region with no GetDisplayNames.
        val epoch = circuitEpoch
        val held = displayNames.lookup(
            http, displayNameCapability, ids,
        ) {
            circuitLandingStands(
                epoch, circuitEpoch,
                state == RegionConnectState.CONNECTED,
            )
        }
        // The legacy fallback (M6 step 371,
        // docs/M6-LEGACY-NAMES.md): whatever the capability
        // left unresolved — everything, when the region
        // offers no GetDisplayNames — is asked once over
        // UUIDNameRequest (Low 235); the reply merges into
        // the same cache on the circuit scope. No circuit /
        // not CONNECTED sends nothing and marks nothing, so
        // a later connected call still asks.
        val c = circuit
        if (c != null && circuitLandingStands(
                epoch, circuitEpoch,
                state == RegionConnectState.CONNECTED,
            )
        ) {
            val missing = displayNames.markLegacyRequested(ids - held.keys)
            for (chunk in legacyNameChunks(missing)) {
                c.send(Messages.uuidNameRequest(chunk))
            }
        }
        return displayNames.names
    }

    /**
     * Ask the grid for [ids]' group names over
     * UUIDGroupNameRequest (Low 237, M6 step 371) — for
     * group sessions the wearer's own group list never
     * named. Each id is asked once per region; the reply
     * merges into [DisplayNameCache.groupNames] and reaches
     * the onGroupNames listener. Returns false — and marks
     * nothing — when not CONNECTED or with no circuit.
     */
    fun requestGroupNames(ids: Set<UUID>): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        val missing = displayNames.markGroupRequested(ids)
        for (chunk in legacyNameChunks(missing)) {
            c.send(Messages.uuidGroupNameRequest(chunk))
        }
        return true
    }

    /**
     * The inventory capability URL: `FetchInventoryDescendents2`
     * when the region offers it, else null. It IS in the trunk's
     * [Caps.WANTED] list, so the seed fetch asks for it — no
     * explicit ask needed, unlike GetDisplayNames.
     */
    val inventoryCapability: String? get() = capabilities["FetchInventoryDescendents2"]

    /**
     * The group-member capability URL: `GroupMemberData` when
     * the region offers it, else null. It IS in the trunk's
     * [Caps.WANTED] list, so the seed fetch asks for it — the
     * base prefers this path for a group's member list (M6,
     * step 68 — docs/M6-GROUP-MEMBER-DATA.md), and the UDP
     * GroupMembersRequest is only the fallback.
     */
    val groupMemberDataCapability: String? get() = capabilities["GroupMemberData"]

    /**
     * Fetch one group's member list over the region's
     * GroupMemberData capability (M6, step 68): the base's
     * large-group path — one LLSD POST carrying the group id
     * alone, answered with the whole list (no 255 cap) plus
     * the grid's total count. Returns null when not
     * CONNECTED, with no HTTP client, when the region does
     * not offer the capability, when the service answers
     * non-2xx, or when the reply does not parse. Never
     * throws except on cancellation — a failed fetch is a
     * null, and the caller retries it on the next open
     * (the display-names idiom, not the inventory fetch's
     * throwing one: a member list that never arrives reads
     * "COULD NOT LOAD", never a crash).
     */
    suspend fun fetchGroupMembersViaCaps(groupId: UUID): GroupMemberDataResult? {
        if (state != RegionConnectState.CONNECTED) return null
        val h = http ?: return null
        val url = groupMemberDataCapability ?: return null
        return GroupMemberData.fetch(h, url, groupId)
    }

    /**
     * Fetch one folder's contents (M6, step 13 —
     * docs/M6-INVENTORY.md): the subfolders + items over the
     * region's FetchInventoryDescendents2 capability, parsed by
     * [InventoryFetch] — the trunk `ViewerSession
     * .fetchInventoryFolder` wire, never re-derived. Throws
     * [IOException] when not CONNECTED, with no HTTP client,
     * or when the region does not offer the capability, and
     * when the service answers non-2xx. Returns null when the
     * reply carries no entry for [folderId] — the caller merges
     * nothing and the folder stays unloaded, so a later retry
     * still fetches.
     */
    @Throws(IOException::class)
    suspend fun fetchInventoryFolder(folderId: UUID): FolderContents? {
        if (state != RegionConnectState.CONNECTED) throw IOException("Not connected to a region")
        val h = http ?: throw IOException("No HTTP client for the inventory fetch")
        val url = inventoryCapability ?: throw IOException("This region does not offer inventory fetching")
        return InventoryFetch.fetch(h, url, folderId, agentId())
    }

    /**
     * Fetch one notecard's body text (M6, step 176 —
     * docs/M6-NOTECARD.md): one GET over the region's
     * `ViewerAsset` capability, the flat viewer's
     * `ViewerSession.fetchNotecardText` wire, never
     * re-derived. Throws [IOException] when not CONNECTED,
     * with no HTTP client, or when the region does not
     * offer the capability, and when the service answers
     * non-2xx (the fetch itself carries that wording).
     */
    @Throws(IOException::class)
    suspend fun fetchNotecardText(assetId: UUID): String {
        if (state != RegionConnectState.CONNECTED) throw IOException("Not connected to a region")
        val h = http ?: throw IOException("No HTTP client for the notecard fetch")
        val url = viewerAssetCapability ?: throw IOException("This region does not offer the ViewerAsset capability")
        return NotecardFetch.fetch(h, url, assetId)
    }

    /**
     * Fetch one LSL script's source text (M6, step 177 —
     * docs/M6-SCRIPT.md): one GET over the region's
     * `ViewerAsset` capability, the flat viewer's
     * `ViewerSession.fetchAssetText` wire for `assetType
     * == 10` (`?lsltext_id=<assetId>`), never re-derived.
     * Throws [IOException] when not CONNECTED, with no HTTP
     * client, or when the region does not offer the
     * capability, and when the service answers non-2xx (the
     * fetch itself carries that wording).
     */
    @Throws(IOException::class)
    suspend fun fetchScriptText(assetId: UUID): String {
        if (state != RegionConnectState.CONNECTED) throw IOException("Not connected to a region")
        val h = http ?: throw IOException("No HTTP client for the script fetch")
        val url = viewerAssetCapability ?: throw IOException("This region does not offer the ViewerAsset capability")
        return ScriptFetch.fetch(h, url, assetId)
    }

    /** AgentUpdates sent carrying a fresh solved pose (Layer 1 egress). */
    var agentUpdatesWithPose: Int = 0
        private set

    /** AgentUpdates sent idle (no pose source, stale pose, or a pose that cannot supply both rotations). */
    var agentUpdatesIdle: Int = 0
        private set

    /** AgentUpdates sent carrying non-zero movement control flags (M4 Touch locomotion). */
    var agentUpdatesWithMovement: Int = 0
        private set

    /**
     * AgentUpdates sent carrying a one-pulse sit/stand flag
     * (M6 sit, step 31 — docs/M6-SIT.md).
     */
    var agentUpdatesWithSitPulse: Int = 0
        private set

    /**
     * A sit/stand flag waiting for the next AgentUpdate (M6
     * sit, step 31): [sitOnGround] / [standUp] set it, the next
     * [sendAgentUpdate] consumes it, so it rides exactly one
     * update. Volatile: the activity sets it from the loop
     * thread (a panel click) while the region scope's update
     * loop reads it — a plain var would race the send.
     */
    @Volatile
    private var pendingSitFlags: Long = 0L

    /**
     * The object an AgentRequestSit is awaiting an
     * AvatarSitResponse for (M6 sit handshake, step 351),
     * or null while no object sit is pending. Set by
     * [requestSitOnObject] after the send, cleared by the
     * response, a ground sit / stand, or a disconnect —
     * a reply naming anything else is stale and confirms
     * nothing.
     */
    @Volatile
    private var pendingSitTargetId: UUID? = null

    private var circuit: RegionCircuit? = null
    private var collectJob: Job? = null
    private var lostJob: Job? = null
    private var updateJob: Job? = null
    private var watchdogJob: Job? = null
    /** The caps + environment job, when one is running (at most one). */
    private var capsJob: Job? = null
    /** The re-enter loop, when one is running (at most one). */
    private var reenterJob: Job? = null
    /** The event-queue long-poll, when one is running (at most one — M6 step 20). */
    private var eventQueueJob: Job? = null
    /**
     * The last event-queue failure, when the queue died (M6 step
     * 20): the trunk `EventQueue` reports it through its onError
     * after five consecutive failures, or when the queue is gone
     * (HTTP 404). Null while the queue runs or never started — a
     * dead queue means cross-region arrivals stop, so the
     * activity reads [eventQueueRunning] before promising one.
     */
    @Volatile
    var eventQueueError: String? = null
        private set
    /**
     * Whether the event queue is long-polling this region right
     * now (M6 step 20): true once the caps land with an
     * `EventQueueGet` URL and the poll starts, false before that
     * or after a disconnect / queue death. The activity reads it
     * when a cross-region teleport goes out — only a running
     * queue can bring the arrival back.
     */
    val eventQueueRunning: Boolean get() = eventQueueJob?.isActive == true
    /** The next re-enter for the re-enter loop (latest wins — the simulator only ever announces where we are now). */
    private var queuedReenter: QueuedReenter? = null

    /**
     * The last teleport request sent, with its one retry (M6
     * teleport, step 149 — docs/M6-TELEPORT-RETRY.md): the
     * base's `lastTeleportRequest` / `teleportRetriesLeft`.
     * Written on the send sites (the activity's thread) and
     * read on the re-enter loop + the circuit's collection
     * scope, so it is volatile like the other cross-thread
     * state — one swap carries the request and its retry
     * together. A same-region landing, a successful arrival
     * or a disconnect clears it; a new send overwrites it.
     */
    @Volatile
    private var teleportRetry: TeleportRetryState = TeleportRetryState.EMPTY

    /**
     * One queued re-enter: the destination ([facts]), whether it
     * came from a TeleportFinish rather than a CrossedRegion
     * ([teleport] — a teleport arrival reports through
     * [onTeleportArrived] and never counts as a crossing), and
     * the circuit code to enter with ([circuitCode] — the
     * TeleportFinish event's, the base's rule; null for a
     * crossing, which keeps the current circuit's code). A
     * retry return ([resendTeleport] — M6 step 149,
     * docs/M6-TELEPORT-RETRY.md) is the re-enter back to the
     * previous region after a failed teleport arrival: it
     * reports through [onTeleportRetry] once the stored
     * request goes out again, never as a crossing or an
     * arrival — the wearer never left the old region, from
     * their side.
     */
    private data class QueuedReenter(
        val facts: CrossedRegionFacts,
        val teleport: Boolean,
        val circuitCode: Int?,
        val resendTeleport: Boolean = false,
    ) {
        // M6 step 493: the nested facts redact
        // their seed (step 492), but the
        // generated toString still printed this
        // entry's own circuit code verbatim
        // (docs/M6-REGION-SECRET-TOSTRING.md).
        override fun toString(): String =
            "QueuedReenter(facts=$facts, " +
                "teleport=$teleport, " +
                "circuitCode=<redacted>, " +
                "resendTeleport=$resendTeleport)"
    }
    /** The camera position the next connect starts from (a crossing's position, or null for the region default). */
    private var startPosition: FloatArray? = null
    private var movementDone: CompletableDeferred<RegionConnectResult>? = null
    /**
     * The logout in flight (M6 step 345 —
     * docs/M6-LOGOUT.md): completed by the
     * LogoutReply arm, awaited by [logout] with the
     * trunk's 5 s budget. Null when no logout stands.
     */
    private var logoutDone: CompletableDeferred<Unit>? = null
    private var handshake: Incoming.RegionHandshake? = null
    private var facts: RegionFacts? = null
    private var cameraPosition = floatArrayOf(128f, 128f, 30f)

    /**
     * The avatar's region position (feet) the camera sits over —
     * a copy of [cameraPosition], for the frame loop's rig
     * placement (docs/M2-RIG-PLACEMENT.md). Read once per frame;
     * the loop thread reads it while the circuit's IO scope
     * writes it, so a copy (never the array itself) crosses the
     * thread. The 128/128/30 default is the region default, not
     * a measurement — the first AgentMovementComplete replaces
     * it, and `followOwnAvatar` keeps it on our avatar after.
     */
    fun avatarPosition(): FloatArray = cameraPosition.copyOf()

    private fun agentId(): UUID = facts!!.agentId
    private fun sessionId(): UUID = facts!!.sessionId
    private fun circuitCode(): Int = facts!!.circuitCode

    /**
     * Connect to the region in [facts]: open the circuit, run the
     * handshake, and start the live flow. Returns Connected with
     * the region once AgentMovementComplete arrives, or Failed
     * with the trunk's wording when the simulator does not answer
     * in time. A Failed connect leaves no circuit behind — retry
     * with a fresh call. [timeoutMs] is the handshake budget
     * (the full [handshakeTimeoutMs] by default); a TeleportFinish
     * re-enter with a retry standing passes the shortened
     * arrival budget instead (M6 step 149), so a connection
     * that is not going to work fails fast and the retry asks
     * again.
     */
    suspend fun connect(facts: RegionFacts, timeoutMs: Long = handshakeTimeoutMs): RegionConnectResult {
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

        val result = withTimeoutOrNull(timeoutMs) { done.await() }
        if (result == null) {
            val reason = "The simulator did not complete the handshake in " +
                "${timeoutMs / 1000.0} seconds".replace(".0 ", " ")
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
                capsJob = scope.launch { fetchCapsAndEnvironment() }
                // The grid mute list seeds this login's mute
                // set (M6 step 36 — docs/M6-MUTE-SEED.md): the
                // request goes out with the connect, like the
                // caps fetch — a re-enter re-requests with the
                // cached CRC, so the simulator usually answers
                // UseCachedMuteList instead of a download.
                requestMuteListSeed()
                // The wearer's L$ balance (M6 step 48 —
                // docs/M6-BALANCE.md): the request goes out
                // with the connect, like the mute seed — the
                // flat viewer's rule (the base's ViewerSession
                // asks at connect), so the status line reads
                // the balance once the reply lands, and a
                // re-enter re-requests it from the new sim.
                requestMoneyBalance()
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
     * Shed the fetchers' completed decoded caches under OS memory
     * pressure (M6 step 921 — docs/M6-MEMORY-TRIM.md): decoded
     * textures, meshes and materials go, the disk cache keeps the
     * raw payloads, and anything still on screen re-decodes on
     * its next request without hitting the network. The fetchers
     * themselves, the caps and the circuit all stand — this is a
     * cache shed, never a disconnect. Null fetchers (caps not yet
     * landed) shed nothing and create nothing.
     */
    fun trimMemory() {
        textureFetcher?.trimMemory()
        meshFetcher?.trimMemory()
        materialFetcher?.trimMemory()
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
        queuedReenter = null
        pendingCrossing = null
        lastCrossingError = null
        // A staged sit/stand pulse goes with it (M6 sit, step
        // 31): the next login's first update must not carry a
        // sit the wearer asked for in the old one.
        pendingSitFlags = 0L
        // A pending object-sit request goes with it too
        // (step 351): its reply belongs to the old circuit.
        pendingSitTargetId = null
        // A stored teleport request goes with it too (M6 step
        // 149): a fresh login starts with no retry standing,
        // so a teleport the wearer asked for in the old login
        // can never re-send itself into the new one.
        teleportRetry = TeleportRetryState.EMPTY
        closeCircuit()
        state = RegionConnectState.DISCONNECTED
    }

    /**
     * Log out gracefully (M6 step 345 —
     * docs/M6-LOGOUT.md): the trunk's `logout()` shape —
     * send LogoutRequest (Low 252, the vendored builder
     * this shell never called), wait for the
     * simulator's LogoutReply up to [timeoutMs] (the
     * trunk's 5 s), then [disconnect]. Without it the
     * avatar ghosts in-world until the simulator times
     * the dead circuit out, and a re-login's old session
     * lingers the same way. Only a CONNECTED session
     * has an agent in the region to log out; anything
     * else just disconnects, sending nothing — and
     * [disconnect] itself never sends one, so a kick,
     * the silence watchdog and a region re-enter (which
     * closes the circuit directly) stay logout-free.
     * A second call while one stands awaits the same
     * reply instead of sending twice. The wait rides
     * the circuit's collection scope, so the caller
     * must not be that scope's only thread.
     */
    suspend fun logout(timeoutMs: Long = LOGOUT_REPLY_TIMEOUT_MS) {
        val standing = logoutDone
        if (standing != null) {
            withTimeoutOrNull(timeoutMs) { standing.await() }
            disconnect()
            return
        }
        val c = circuit
        if (state != RegionConnectState.CONNECTED || c == null || facts == null) {
            disconnect()
            return
        }
        val done = CompletableDeferred<Unit>()
        logoutDone = done
        c.send(Messages.logoutRequest(agentId(), sessionId()))
        withTimeoutOrNull(timeoutMs) { done.await() }
        if (logoutDone === done) logoutDone = null
        disconnect()
    }

    private fun closeCircuit() {
        collectJob?.cancel()
        lostJob?.cancel()
        updateJob?.cancel()
        watchdogJob?.cancel()
        capsJob?.cancel()
        eventQueueJob?.cancel()
        collectJob = null
        lostJob = null
        updateJob = null
        watchdogJob = null
        capsJob = null
        eventQueueJob = null
        eventQueueError = null
        // The caps belong to this region's circuit: a disconnect
        // (or a re-enter teardown) drops them with the fetcher's
        // cache, so the next region never fetches on the old
        // region's URLs.
        meshFetcher?.clear()
        meshFetcher = null
        textureFetcher?.clear()
        textureFetcher = null
        session.baseMaterialFetch = null
        materialFetcher?.clear()
        materialFetcher = null
        // The ObjectMedia versions were this
        // region's (M6 step 404): the hook and
        // the tracker go with the circuit.
        session.objectMediaFetch = null
        objectMediaTracker.clear()
        // The media HEAD probes were this
        // region's too (M6 step 405).
        session.mediaHeadProbe = null
        mediaHeadProbeTracker.clear()
        // The media navigations were this
        // region's too (M6 step 406): hook and
        // tracker go.
        session.mediaNavigatePost = null
        mediaNavigateTracker.clear()
        // The circuit epoch moves (M6 steps
        // 406/851): every blocking-HTTP landing
        // still out from this circuit — caps /
        // environment, ObjectMedia, head probe,
        // navigate POST — completes stale and
        // drops whole instead of landing the
        // old region's answer on the new one.
        circuitEpoch++
        // The media group-id asks were this
        // region's too (M6 step 408).
        session.mediaGroupIdRequest = null
        mediaGroupIdTracker.clear()
        displayNames.clear()
        capabilities = emptyMap()
        // The parcel belongs to this region's circuit too
        // (M6 parcel music, step 185): a disconnect (or a
        // re-enter teardown) drops it with the playback
        // state, so the next region never plays the old
        // parcel's stream. The listeners are not invoked
        // here — the activity stops the player at its own
        // disconnect / region-change sites.
        parcelInfo = null
        parcelMedia = null
        mediaPlayback = MediaPlayback()
        // The mute-list fetch belongs to this circuit too (M6
        // step 36): a download in flight is dead with it, so
        // the next connect starts a fresh request instead of
        // waiting on packets that can never arrive. The cache
        // store is NOT reset — it is the point of the CRC.
        muteListFetch.reset()
        // A staged sit/stand pulse and a pending object-sit
        // request belong to this circuit too (M6 step 870
        // — docs/M6-REGION-TRANSIENT.md): disconnect()
        // already cleared both, but a region re-enter
        // closes the circuit directly, so a pulse staged
        // in the old region rode the new region's first
        // AgentUpdate and a pending target stood for a
        // reply only the old simulator could send. The
        // teleport retry is NOT cleared here — the retry
        // return leg rides this same teardown.
        pendingSitFlags = 0L
        pendingSitTargetId = null
        // The task-inventory fetch belongs to this circuit too
        // (M6 step 189): a download in flight is dead with it,
        // so the next connect starts a fresh request instead of
        // waiting on packets that can never arrive — and a
        // re-enter never reads the old circuit's contents.
        taskInventoryFetch.reset()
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
     * logging in again — except for a failed TELEPORT arrival
     * with a retry standing (M6 step 149,
     * docs/M6-TELEPORT-RETRY.md): the loop then re-enters
     * the previous region and re-sends the stored request
     * once, instead of ending the connection. A crossing that
     * arrives on a circuit already closing is dropped (its
     * collector is gone) — the trunk drops it the same way
     * when it cancels the old circuit's jobs.
     */
    private suspend fun reenterLoop() {
        while (true) {
            while (state == RegionConnectState.CONNECTING) delay(50)
            val queued = queuedReenter ?: return
            // A retry return runs from FAILED: the teleport
            // arrival just failed, so the state is not
            // CONNECTED — but the return leg is the retry
            // itself, not a stale crossing, so it proceeds.
            // Anything else queued while FAILED or
            // DISCONNECTED stays inert, as before.
            if (state != RegionConnectState.CONNECTED && !queued.resendTeleport) return
            queuedReenter = null
            val crossing = queued.facts
            val isTeleport = queued.teleport
            lastCrossingError = null
            // The retry's way back (M6 step 149): the region
            // + spot the teleport left, captured before the
            // new handshake overwrites them — a failed
            // arrival re-enters here first, then asks again.
            val previousFacts = facts
            val previousPosition = cameraPosition.copyOf()
            val previousLookAt = region?.lookAt?.copyOf() ?: floatArrayOf(0f, 1f, 0f)
            session.clearWorld()
            closeCircuit()
            state = RegionConnectState.DISCONNECTED
            startPosition = crossing.position.copyOf()
            val next = RegionFacts(
                simIp = crossing.ip,
                simPort = crossing.port,
                // A teleport enters with the event's circuit code
                // (the base's rule); a crossing keeps the current
                // circuit's code.
                circuitCode = queued.circuitCode ?: circuitCode(),
                seedCapability = crossing.seedCapability,
                sessionId = sessionId(),
                agentId = agentId(),
            )
            // A teleport arrival with a retry standing waits
            // only the shortened arrival budget (M6 step 149):
            // with a retry available, do not wait the full
            // handshake budget on a connection that is not
            // going to work. A retry return is a plain
            // re-enter, so it waits the full budget.
            val arrivalTimeout = if (isTeleport) {
                teleportRetry.arrivalTimeoutMs(handshakeTimeoutMs)
            } else {
                handshakeTimeoutMs
            }
            when (val result = connect(next, timeoutMs = arrivalTimeout)) {
                is RegionConnectResult.Connected -> {
                    // The status line follows the move: a crossing
                    // names the neighbour through onRegionChanged,
                    // a teleport arrival through onTeleportArrived
                    // (the wearer is in a new region now, and the
                    // flat line + the VR panel both say so — the
                    // activity's listener rewrites them). A
                    // teleport never counts as a crossing. A
                    // retry return is neither: the wearer is back
                    // where the teleport left them, so it re-sends
                    // the stored request and reports through
                    // onTeleportRetry instead.
                    if (isTeleport) {
                        teleportRetry = teleportRetry.withCleared()
                        onTeleportArrived?.invoke(result.region)
                    } else if (queued.resendTeleport) {
                        if (resendStoredTeleportRequest()) {
                            onTeleportRetry?.invoke()
                        }
                    } else {
                        onRegionChanged?.invoke(RegionChange.Crossed(result.region, crossingCount))
                    }
                    // Loop: a crossing may have queued while the
                    // handshake was in flight.
                }
                is RegionConnectResult.Failed -> {
                    // A failed teleport arrival with a retry
                    // standing asks again (M6 step 149): spend
                    // the retry, wait a beat for the old sim to
                    // settle, then re-enter the previous region
                    // — the re-send rides the return leg's
                    // connect, above. Anything else fails the
                    // way it always did.
                    if (isTeleport && teleportRetry.retryAvailable && previousFacts != null) {
                        teleportRetry = teleportRetry.withRetried(retryClock())
                        delay(TELEPORT_RETRY_DELAY_MS)
                        queuedReenter = QueuedReenter(
                            CrossedRegionFacts(
                                previousFacts.simIp,
                                previousFacts.simPort,
                                0L,
                                previousFacts.seedCapability,
                                previousPosition,
                                previousLookAt,
                            ),
                            teleport = false,
                            circuitCode = previousFacts.circuitCode,
                            resendTeleport = true,
                        )
                        continue
                    }
                    val reason = if (isTeleport) {
                        "Teleport arrival failed: ${result.reason}"
                    } else {
                        "Crossing into the next region failed: ${result.reason}"
                    }
                    lastCrossingError = reason
                    // The connection is dead — say so on the
                    // status line instead of leaving the old
                    // region's name standing.
                    onRegionChanged?.invoke(RegionChange.Failed(reason))
                    return
                }
            }
        }
    }

    /**
     * The caps + environment fetch after the connect (the trunk's
     * `startCaps`): one seed-capability POST serves both — the
     * caps map is stored ([capabilities]) and the mesh fetcher is
     * created over it, then the environment sample is fetched
     * from the same map. A null fetch (no caps, no ExtEnvironment,
     * a failed fetch, no day cycle) leaves the session's sky
     * alone; the fetch never applies after a disconnect — the job
     * is cancelled with the circuit, and the state checks here are
     * the second guard. A failed caps fetch leaves the fetcher
     * uncreated (the worn-mesh resolver reports PENDING, never a
     * failure) and the connect still stands.
     */
    private suspend fun fetchCapsAndEnvironment() {
        val h = http ?: return
        val f = facts ?: return
        // The circuit this fetch belongs to (M6
        // step 851): cancelling the caps job does
        // not interrupt a blocking HTTP call, so
        // the landings below judge the epoch as
        // well as the state.
        val epoch = circuitEpoch
        // Step 588: per-capability URLs kept
        // only in canonical form — a refused
        // URL is absent to every consumer
        // (docs/M6-CAPS-URL-CANONICAL.md).
        val caps = canonicalCapabilities(try {
            // GetDisplayNames is not in the trunk's WANTED list
            // (the trunk has no name lookup) — ask for it
            // explicitly so the map carries its URL for the
            // M5 social nameplates (docs/M5-SOCIAL.md).
            Caps.fetch(h, f.seedCapability, Caps.WANTED + "GetDisplayNames")
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            return
        })
        if (!circuitLandingStands(
                epoch, circuitEpoch,
                state == RegionConnectState.CONNECTED,
            )
        ) return
        capabilities = caps
        // The wearer's own display name (M6 step 142 —
        // docs/M6-OWN-NAMEPLATE.md): the own plate reads it
        // from the same cache the residents' plates read, so
        // resolve it once per region as soon as the caps
        // land — a lookup launched at connect would find no
        // capability URL yet and no-op, and the presence
        // listener only fires when someone is in range, so an
        // empty region would never ask for it. The cache
        // marks the id asked-for, so a later presence-driven
        // lookup for the same id is a no-op.
        scope.launch { resolveDisplayNames(setOf(f.agentId)) }
        meshFetcher = MeshFetcher(h, scope, { meshCapability })
        textureFetcher = TextureFetcher(h, scope, { textureCapability })
        // The base material fetch (M6 step 389): the
        // trunk MaterialFetcher over ViewerAsset
        // (`?material_id=`), wired into the session's
        // snapshot hook — asking requests the
        // download (cheap once started, the trunk's
        // call-every-frame discipline) and peeks the
        // cache, so an arrived asset rides the next
        // snapshot and rebuilds its drawn objects.
        materialFetcher = MaterialFetcher(h, scope, { viewerAssetCapability })
        session.baseMaterialFetch = { id ->
            materialFetcher?.let { fetcher ->
                fetcher.request(id)
                fetcher.peek(id)
            }
        }
        // The ObjectMedia fetch (M6 step 404):
        // the snapshot hook asks every frame and
        // the tracker folds it to genuinely new
        // media versions only.
        session.objectMediaFetch = { objects ->
            requestObjectMedia(objects)
        }
        // The media HEAD probe (M6 step 405):
        // the snapshot hook asks every frame and
        // the tracker folds it to due LOADING
        // impls still UNKNOWN only.
        session.mediaHeadProbe = { impls ->
            requestMediaHeadProbes(impls)
        }
        // The media navigation POST (M6 step
        // 406): each accepted navigation POSTs
        // to ObjectMediaNavigate; the tracker
        // folds duplicates and failures.
        session.mediaNavigatePost = { request ->
            requestMediaNavigate(request)
        }
        // The media group-id request (M6 step
        // 408): the snapshot hook asks every
        // frame and the tracker folds it to
        // media objects still missing a group
        // id their perms could need.
        session.mediaGroupIdRequest = { objects ->
            requestMediaGroupIds(objects)
        }
        // The event queue (M6 step 20 — docs/M6-EVENT-QUEUE.md):
        // the long-poll starts as soon as the caps land, BEFORE
        // the environment fetch — a region that offers no
        // ExtEnvironment still brings its TeleportFinish
        // arrivals back. A region with no EventQueueGet starts
        // no queue, and the teleport view keeps saying the
        // wearer logs in again after the move.
        startEventQueue(h, caps)
        val water = region?.waterHeight ?: 20f
        // M6 step 399: keep the day cycle, not just its
        // first sample — the session re-samples it at the
        // trunk's 1 Hz (docs/M6-ENVIRONMENT-RESAMPLE.md).
        val env = EnvironmentFetch.fetchResampler(
            h, caps, environmentClock(), System.nanoTime(), water,
        ) ?: return
        if (circuitLandingStands(
                epoch, circuitEpoch,
                state == RegionConnectState.CONNECTED,
            )
        ) session.applyEnvironment(env)
    }

    /**
     * Start the event-queue long-poll (M6 step 20): the vendored
     * trunk [EventQueue] over the region's `EventQueueGet`
     * capability, on its own job so the caps job can finish —
     * the poll runs until the circuit closes (a re-enter or a
     * disconnect cancels it, and the next region starts its
     * own). No capability URL means no queue. A dead queue
     * records [eventQueueError] and stops polling (the trunk's
     * rule: five consecutive failures, or a 404) — cross-region
     * arrivals stop with it, and the activity reads
     * [eventQueueRunning] before promising one.
     */
    private fun startEventQueue(h: Http, caps: Map<String, String>) {
        val url = caps["EventQueueGet"] ?: return
        eventQueueJob?.cancel()
        eventQueueError = null
        eventQueueJob = scope.launch {
            EventQueue(h, url).run(scope, ::onSimEvent) { error ->
                eventQueueError = error
            }
        }
    }

    /**
     * One event off the queue (M6 step 20): only TeleportFinish
     * is followed — a teleport to another region, re-entered
     * through the crossing machinery with the same session /
     * agent / circuit code (the base's `ViewerSession.onEvent`
     * rule) — and, since M6 step 65
     * (docs/M6-GROUP-LISTING.md), AgentGroupDataUpdate, whose
     * parallel NewGroupData block carries the per-group
     * profile-listing flags the notices toggle sends back.
     * Any other event is not this step's concern and is
     * ignored. A TeleportFinish with no usable Info block is
     * dropped — the session stays exactly where it is, never
     * re-entered on a guessed destination. An
     * AgentGroupDataUpdate that carries no listing
     * information (the OpenSim form) reports nothing — the
     * listener never has to tell "no info" from "unlisted".
     * The re-enter runs on its own job, never inline here:
     * the re-enter closes this region's circuit, and the
     * queue's poll belongs to it.
     * A teleport arrival never counts as a crossing
     * ([crossingCount] / [pendingCrossing] are the circuit's
     * CrossedRegion only) and never reports through
     * [onRegionChanged] — it reports through [onTeleportArrived].
     */
    private suspend fun onSimEvent(event: SimEvent) {
        when (event.message) {
            "TeleportFinish" -> {
                val code = facts?.circuitCode ?: return
                val finish = parseTeleportFinish(event.body, code) ?: return
                queuedReenter = QueuedReenter(
                    finish.toCrossedRegionFacts(), teleport = true, circuitCode = finish.circuitCode,
                )
                if (reenterJob?.isActive != true) {
                    reenterJob = scope.launch { reenterLoop() }
                }
            }
            "AgentGroupDataUpdate" -> {
                val listing = groupListingFromEvent(event.body)
                if (listing.isNotEmpty()) onGroupListing?.invoke(listing)
            }
            "ChatterBoxInvitation" -> {
                // A chat-session invitation (M6 step
                // 376): decoded the base's way and
                // handed to the listener, which
                // records it pending. An unparseable
                // body is dropped — never guessed.
                val invite = parseChatSessionInvitation(event.body) ?: return
                onChatSessionInvite?.invoke(invite)
            }
            "ChatterBoxSessionStartReply" -> {
                // The grid's answer to a chat-session
                // start (M6 step 378): decoded the
                // base's way and handed to the
                // listener, which confirms or refuses
                // the local session. An unparseable
                // body is dropped — never guessed.
                val reply = parseChatSessionStartReply(event.body) ?: return
                onChatSessionStartReply?.invoke(reply)
            }
            "ChatterBoxSessionEventReply" -> {
                // A session event's answer (M6 step
                // 379): decoded the base's way and
                // handed to the listener, which
                // re-joins on a failure the way the
                // base does. An unparseable body is
                // dropped — never guessed.
                val reply = parseChatSessionEventReply(event.body) ?: return
                onChatSessionEventReply?.invoke(reply)
            }
            "ForceCloseChatterBoxSession" -> {
                // The grid closed a chat session
                // outright (M6 step 379): decoded
                // the base's way, reason and all,
                // and handed to the listener, which
                // forgets the session. An
                // unparseable body is dropped —
                // never guessed.
                val close = parseForceCloseChatSession(event.body) ?: return
                onForceCloseChatSession?.invoke(close)
            }
            "ParcelProperties" -> {
                // The parcel the wearer stands in (M6 parcel
                // music, step 185 — docs/M6-PARCEL-MUSIC.md):
                // the flat viewer's `ViewerSession.onEvent`
                // arm — MusicURL + the MediaData block. A
                // media URL change resets the playback state
                // (the flat rule: a new stream starts
                // stopped, never mid-command); the parcel +
                // media go to their listeners, and the player
                // applies from the stored state.
                val info = parcelInfoOfEvent(event.body) ?: return
                val oldMediaUrl = parcelMedia?.url
                parcelInfo = info
                parcelMedia = info.media
                if (info.media == null || oldMediaUrl != info.media.url) {
                    mediaPlayback = MediaPlayback()
                    onMediaPlayback?.invoke(mediaPlayback)
                }
                onParcelProperties?.invoke(info)
                onParcelMedia?.invoke(info.media)
            }
        }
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
                    terrain = h?.let { terrainInfoFromHandshake(it) },
                )
                // The terrain parameters land in the
                // session with the region itself (step
                // 396): patches may already have arrived
                // under the composition fallback, and the
                // draw rebuilds when the info lands.
                session.applyTerrainHandshake(h, m.regionHandle)
                cameraPosition = m.position.copyOf()
                // Complete once: a duplicate movement-complete
                // (teleport echo) must not re-send the wearables.
                // The wearables request goes out BEFORE the
                // deferred completes: connect() returns as soon as
                // the deferred completes, so completing first let
                // the caller observe Connected before the request
                // was sent — a race the harness caught twice under
                // load (Dec 5, 2026). Connected now guarantees the
                // wearables request is already on the wire.
                if (movementDone?.isCompleted == false) {
                    sendAgentUpdate()
                    circuit?.send(Messages.agentWearablesRequest(agentId(), sessionId()))
                    movementDone?.complete(RegionConnectResult.Connected(info))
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
                    // M6 step 587: same canonical
                    // gate on the crossing seed.
                    seedCapability = parseSeedCapabilityOrNull(
                        m.seedCap,
                    ) ?: "",
                    position = m.position,
                    lookAt = m.lookAt,
                )
                pendingCrossing = crossing
                crossingCount++
                queuedReenter = QueuedReenter(crossing, teleport = false, circuitCode = null)
                if (reenterJob?.isActive != true) {
                    reenterJob = scope.launch { reenterLoop() }
                }
            }
            is Incoming.KickUser -> {
                // The simulator kicked us (M6 step 344 —
                // docs/M6-KICK-USER.md): the trunk's
                // KickUser arm — disconnect at once with
                // the simulator's reason, never wait out
                // the watchdog's minute of silence and
                // report a generic "stopped responding"
                // with the reason lost. Only a connecting
                // or connected session can be kicked; a
                // stale kick after a disconnect changes
                // nothing. A kick mid-handshake completes
                // the connect as Failed with the reason,
                // so connect() returns at once instead of
                // riding out the handshake timeout. The
                // listener fires after the disconnect
                // lands, so it reads DISCONNECTED.
                if (state == RegionConnectState.CONNECTING ||
                    state == RegionConnectState.CONNECTED
                ) {
                    val reason = kickReason(m.reason)
                    lastError = reason
                    if (movementDone?.isCompleted == false) {
                        movementDone?.complete(RegionConnectResult.Failed(reason))
                    }
                    disconnect()
                    onKicked?.invoke(reason)
                }
            }
            is Incoming.LogoutReply -> {
                // The simulator's logout answer (M6 step
                // 345 — docs/M6-LOGOUT.md): completes the
                // logout in flight, the trunk's arm. A
                // reply with no logout standing (stale, or
                // a duplicate) changes nothing.
                logoutDone?.complete(Unit)
            }
            is Incoming.ChatFromSimulator -> {
                // In-world chat (M6 chat, step 1 — docs/M6-CHAT.md):
                // the line goes to the listener (the activity's
                // chat log); the connect itself never answers
                // chat on its own, and a missing listener drops
                // the line without affecting the connection.
                onChat?.invoke(m)
            }
            is Incoming.InstantMessage -> {
                // Instant messages (M6 chat, step 3 —
                // docs/M6-CHAT.md): the message goes to the
                // listener (the activity's IM log); the connect
                // itself never answers an IM on its own, and a
                // missing listener drops the message without
                // affecting the connection. A group-session line
                // (M6 chat, step 5) goes to the group listener
                // too — the 1:1 log ignores dialog 17, the
                // group log ignores everything else, so each
                // listener is the filter for its own log.
                onInstantMessage?.invoke(m)
                if (m.dialog == ImDialog.SESSION_SEND) {
                    onGroupMessage?.invoke(m)
                }
                // Typing notices (M6 chat, step 7): dialogs
                // 41/42 go to the typing listener too — the 1:1
                // log ignores them, the typing presence ignores
                // everything else, so each listener is the filter
                // for its own model.
                if (m.dialog == ImDialog.TYPING_START || m.dialog == ImDialog.TYPING_STOP) {
                    onTyping?.invoke(m)
                }
                // Inventory offers (M6 chat, step 8): dialogs
                // 4/9 go to the offer listener too — the 1:1
                // log ignores them, the offer log ignores
                // everything else, so each listener is the filter
                // for its own model.
                if (m.dialog == ImDialog.INVENTORY_OFFERED || m.dialog == ImDialog.TASK_INVENTORY_OFFERED) {
                    onInventoryOffer?.invoke(m)
                }
                // Friendship offers (M6 chat, step 10): dialog
                // 38 goes to the friend listener too — the 1:1
                // log ignores it, the friend log ignores
                // everything else, so each listener is the filter
                // for its own model.
                if (m.dialog == ImDialog.FRIENDSHIP_OFFERED) {
                    onFriendshipOffer?.invoke(m)
                }
                // Friendship-offer answers (M6, step 80): dialogs
                // 39/40 go to the answer listener too — the 1:1
                // log ignores them, the answer model ignores
                // everything else, so each listener is the filter
                // for its own model. An answer is the grid's
                // reply to an offer we sent, never a new
                // arrival: it is not a chat line, not an offer,
                // and never lands in any log.
                if (m.dialog == ImDialog.FRIENDSHIP_ACCEPTED ||
                    m.dialog == ImDialog.FRIENDSHIP_DECLINED
                ) {
                    onFriendshipAnswer?.invoke(m)
                }
                // Teleport lures (M6, step 47): dialog 22 goes
                // to the lure listener too — the 1:1 log ignores
                // it, the lure log ignores everything else, so
                // each listener is the filter for its own model.
                // Dialogs 23/24 (ACCEPT_LURE / DENY_LURE — what
                // the grid sends the offerer) go nowhere: the
                // flat viewer ignores them, and this shell
                // follows it.
                if (m.dialog == ImDialog.LURE_USER) {
                    onTeleportLure?.invoke(m)
                }
                // Teleport requests (M6, step 123): dialog 26
                // goes to the request listener too — the 1:1
                // log ignores it, the request log ignores
                // everything else, so each listener is the
                // filter for its own model.
                if (m.dialog == ImDialog.REQUEST_LURE) {
                    onTeleportRequest?.invoke(m)
                }
                // Group invitations (M6, step 51): dialog 3 goes
                // to the invite listener too — the 1:1 log ignores
                // it, the invite log ignores everything else, so
                // each listener is the filter for its own model.
                // Dialogs 35/36 (GROUP_INVITATION_ACCEPT /
                // DECLINE — what the grid sends the inviter) go
                // nowhere: the flat viewer ignores them, and this
                // shell follows it.
                if (m.dialog == ImDialog.GROUP_INVITATION) {
                    onGroupInvite?.invoke(m)
                }
                // Group notices (M6, step 57): dialogs 32/37 go
                // to the notice listener too — the 1:1 log
                // ignores them, the notice store ignores
                // everything else, so each listener is the filter
                // for its own model. Dialog 32 is a fresh push
                // from the grid; dialog 37 answers our
                // GroupNoticeRequest. Dialogs 33/34 (the
                // attachment receipts) go nowhere: the shell
                // takes no attachments yet.
                if (m.dialog == ImDialog.GROUP_NOTICE || m.dialog == ImDialog.GROUP_NOTICE_REQUESTED) {
                    onGroupNotice?.invoke(m)
                }
            }
            is Incoming.ScriptDialog -> {
                // Script dialogs (M6 step 29 —
                // docs/M6-SCRIPT-DIALOG.md): the prompt goes to
                // the listener (the activity's dialog queue);
                // the connect itself never answers a dialog on
                // its own, and a missing listener drops the
                // dialog without affecting the connection.
                onScriptDialog?.invoke(m)
            }
            is Incoming.ScriptQuestion -> {
                // Script permission requests (M6 step 30 —
                // docs/M6-SCRIPT-QUESTION.md): the prompt goes
                // to the listener (the activity's question
                // queue); the connect itself never answers a
                // question on its own, and a missing listener
                // drops the request without affecting the
                // connection.
                onScriptQuestion?.invoke(m)
            }
            is Incoming.OnlineStatus -> {
                // Friends presence (M6 step 39 —
                // docs/M6-FRIENDS-LIST.md): the notice goes to
                // the listener (the activity's friends list);
                // the connect itself never answers a presence
                // notice, and a missing listener drops it
                // without affecting the connection.
                onOnlineStatus?.invoke(m)
            }
            is Incoming.FriendshipTerminated -> {
                // The other side ended the friendship (M6
                // step 50 — docs/M6-FRIENDS-LIST.md): the
                // notice goes to the listener (the activity's
                // friends list); the connect itself never
                // answers it, and a missing listener drops it
                // without affecting the connection.
                onFriendshipTerminated?.invoke(m)
            }
            is Incoming.FriendRightsChanged -> {
                // A friend-rights change (M6 step 88 —
                // docs/M6-FRIEND-RIGHTS.md): the change goes
                // to the listener (the activity's friends
                // list, which applies it by the base's rule);
                // the connect itself never answers it, and a
                // missing listener drops it without affecting
                // the connection.
                onFriendRightsChanged?.invoke(m)
            }
            is Incoming.LeaveGroupReply -> {
                // The grid's answer to leaving a group (M6
                // step 54 — docs/M6-GROUP-LEAVE.md): the
                // reply goes to the listener (the activity's
                // group view); the connect itself never
                // answers it, and a missing listener drops it
                // without affecting the connection.
                onLeaveGroupReply?.invoke(m)
            }
            is Incoming.GroupJoined -> {
                // The grid's answer to joining a group (M6
                // step 117 — docs/M6-GROUP-SEARCH.md): the
                // reply goes to the listener (the activity's
                // group-search view); the connect itself
                // never answers it, and a missing listener
                // drops it without affecting the connection.
                onGroupJoined?.invoke(m)
            }
            is Incoming.GroupMemberEjected -> {
                // The grid's answer to ejecting a member (M6
                // step 69 — docs/M6-GROUP-MEMBER-EJECT.md):
                // the reply goes to the listener (the
                // activity's members view); the connect
                // itself never answers it, and a missing
                // listener drops it without affecting the
                // connection.
                onGroupMemberEjected?.invoke(m)
            }
            is Incoming.GroupInviteResponse -> {
                // The grid's answer to inviting a resident (M6
                // step 151 — docs/M6-GROUP-INVITE-SEND.md):
                // the reply goes to the listener (the
                // activity's members view); the connect
                // itself never answers it, and a missing
                // listener drops it without affecting the
                // connection.
                onInviteGroupResponse?.invoke(m)
            }
            is Incoming.ReplyTaskInventory -> {
                // The simulator answered our contents request
                // (M6 step 189 — docs/M6-TASK-INVENTORY.md):
                // the reply names the contents file, and the
                // fetch starts its Xfer download; the list
                // lands when the last packet arrives (the
                // SendXferPacket arm below). A reply for a
                // request we never sent is ignored by the
                // fetch.
                deliverTaskFetch(taskInventoryFetch.onReplyTaskInventory(m))
            }
            is Incoming.ScriptRunningReply -> {
                // A script's running answer (M6 step 190 —
                // docs/M6-SCRIPT-RUNNING.md): the reply goes
                // to the listener (the activity's script
                // reader, which applies it only when it names
                // the open script); the connect itself never
                // answers a running state on its own, and a
                // missing listener drops the reply without
                // affecting the connection.
                onScriptRunning?.invoke(m)
            }
            is Incoming.MuteListUpdate -> {
                // The simulator announced a mute list file
                // (M6 step 36 — docs/M6-MUTE-SEED.md): start
                // its Xfer download; the seed lands when the
                // last packet arrives (the SendXferPacket arm
                // below). A second announcement while a
                // download runs is ignored by the fetch.
                deliverMuteFetch(muteListFetch.onMuteListUpdate(m.filename))
            }
            is Incoming.UseCachedMuteList -> {
                // The simulator confirmed our cached mute list
                // is current (M6 step 36): seed from it, no
                // download — the cache store holds the text +
                // CRC the request carried.
                deliverMuteFetch(muteListFetch.onUseCached(muteCacheStore.load(agentId())))
            }
            is Incoming.SendXferPacket -> {
                // One chunk of a download (M6 step 36, the
                // mute list; M6 step 189, an object's
                // contents): each fetch takes the chunks for
                // its own transfer and ignores the other's —
                // the two downloads never share an xfer id
                // (the contents request refuses while the
                // mute fetch runs), so a chunk can only ever
                // belong to one of them. A chunk for another
                // transfer is ignored, never appended.
                deliverMuteFetch(muteListFetch.onPacket(m))
                deliverTaskFetch(taskInventoryFetch.onPacket(m))
            }
            is Incoming.AbortXfer -> {
                // The simulator aborted a download (M6 step
                // 36, the mute list; M6 step 189, an object's
                // contents): the fetch ends without its list.
                // An abort for another transfer is ignored.
                deliverMuteFetch(muteListFetch.onAbort(m.xferId))
                deliverTaskFetch(taskInventoryFetch.onAbort(m.xferId))
            }
            is Incoming.GenericMessage -> {
                // A `GenericMessage "emptymutelist"` (M6 step
                // 36) says the grid's mute list is empty: seed
                // empty, so a mute removed on the flat viewer
                // never lingers in VR. Any other
                // GenericMessage method is not this step's
                // concern.
                if (m.method == MuteListFetch.EMPTY_LIST_METHOD) {
                    deliverMuteFetch(muteListFetch.onEmptyList())
                }
            }
            is Incoming.UuidNames -> {
                // The legacy name reply (M6 step 371): merges
                // into the display-name cache under its
                // asked-only discipline; the plates/friends
                // read the cache each frame, so no listener.
                displayNames.mergeLegacyNames(m.names)
            }
            is Incoming.UuidGroupNames -> {
                // The group-name reply (M6 step 371): merges
                // into the cache, then the listener names
                // the sessions.
                onGroupNames?.invoke(displayNames.mergeGroupNames(m.names))
            }
            is Incoming.AgentGroupData -> {
                // The wearer's group list (M6 chat, step 6 —
                // docs/M6-CHAT.md): the names go to the listener
                // (the activity's group log); the connect itself
                // never answers a group list on its own, and a
                // missing listener drops the update without
                // affecting the connection. The ids also land
                // in the session (M6 step 408) — media perms
                // test object group ids against them.
                session.applyAgentGroups(m.groups.map { it.id })
                onAgentGroupData?.invoke(m)
            }
            is Incoming.CoarseLocations -> {
                // The coarse nearby list (M6 radar, step 28 —
                // docs/M6-COARSE-NEARBY.md): the whole region's
                // residents, coarse positions, go to the listener
                // (the activity's coarse model); the connect
                // itself never answers one on its own, and a
                // missing listener drops the update without
                // affecting the connection.
                onCoarseLocations?.invoke(m)
            }
            is Incoming.AgentWearablesUpdate -> {
                // The wearer's worn clothing / body parts (M6
                // inventory, step 16 — docs/M6-INVENTORY.md):
                // the full set goes to the listener (the
                // activity's wearables model); the connect
                // itself never answers a wearables update on its
                // own, and a missing listener drops the update
                // without affecting the connection.
                onWearables?.invoke(m)
            }
            is Incoming.AvatarAnimation -> {
                // The active-animation echo (M6 sit, step 32 —
                // docs/M6-SIT.md): the set goes to the listener
                // (the activity's sit state, which confirms the
                // pose from it); the connect itself never answers
                // an animation on its own, and a missing listener
                // drops the update without affecting the
                // connection. The set also lands in the session
                // store's per-avatar state (M6 step 385 —
                // docs/M6-AVATAR-STATE-DISPATCH.md), which no
                // dispatch fed before; a zero-UUID message
                // touches neither.
                applyAvatarAnimationMessage(session.store, m)
                onAvatarAnimation?.invoke(m)
            }
            is Incoming.AvatarAppearance -> {
                // An avatar's authoritative appearance (M6
                // step 385 — docs/M6-AVATAR-STATE-DISPATCH.md):
                // decoded in the trunk and readable from the
                // store by the baked-texture / attachment-face
                // readers, but undispatched until now, so the
                // baked entry, visual params and hover height
                // were dropped on arrival. It lands in the
                // session store whole; nothing is sent back,
                // and a zero-UUID message touches nothing.
                applyAvatarAppearanceMessage(session.store, m)
            }
            is Incoming.GenericStreaming -> {
                // A GLTF material override (M6 step 386 —
                // docs/M6-GENERIC-STREAMING-DISPATCH.md):
                // GenericStreaming (High 31) sat decoded
                // in the trunk with parseOverridePayload +
                // SceneStore.applyOverride ready, but
                // undispatched until now, so every 0x4175
                // per-face override was dropped on
                // arrival. It lands in the session store
                // whole; other methods, empty or
                // unparseable payloads and local id 0
                // touch nothing, and nothing is sent back.
                applyGenericStreamingMessage(session.store, m)
            }
            is Incoming.SimulatorViewerTime -> {
                // The simulator's clock (M6 step 387 —
                // docs/M6-VIEWER-TIME.md):
                // SimulatorViewerTime (Low 150) sat
                // decoded in the trunk but undispatched
                // until now, so the space-time counter
                // was dropped on arrival. It lands on
                // the session anchored at arrival
                // wall-clock ms for dead-reckoning; the
                // sun fields are diagnostics only and
                // never feed environment sampling (the
                // EEP day cycle is wall-clock + day
                // offset), and nothing is sent back.
                session.applyViewerTime(m, retryClock())
            }
            is Incoming.TerrainLayer -> {
                // A LayerData terrain chunk (M6 step
                // 392 — docs/M6-TERRAIN-LAYER.md):
                // TerrainLayer (High 11) sat decoded
                // in the trunk but undispatched until
                // now, the last decoded type in the
                // else-drop. It lands in the session's
                // bounded retained-chunk store in
                // arrival order, anchored at arrival
                // wall-clock ms; since M6 step 394
                // (docs/M6-TERRAIN-DECODER.md) a
                // retained chunk also decodes into the
                // session heightfield via the vendored
                // trunk decoder. Nothing renders from
                // it yet, and nothing is sent back.
                session.applyTerrainLayer(m, retryClock())
            }
            is Incoming.AvatarSitResponse -> {
                // The object-sit handshake (M6 step 351 —
                // docs/M6-SIT.md): the grid's answer to our
                // AgentRequestSit. An approval naming the
                // pending target is answered with AgentSit
                // at once, completing the sit — the trunk's
                // confirmSit. The autopilot walk-to-sit is
                // not run: the target is the last grabbed
                // object, already in reach, and the grid is
                // the final arbiter if it is not. A refusal
                // (null target) and a stale reply send
                // nothing; only the refusal is reported.
                when (val outcome = sitResponseOutcome(pendingSitTargetId, m.targetId)) {
                    SitResponseOutcome.CONFIRM -> {
                        pendingSitTargetId = null
                        circuit?.send(Messages.agentSit(agentId(), sessionId()))
                        onSitResponse?.invoke(m, outcome)
                    }
                    SitResponseOutcome.REFUSED -> {
                        pendingSitTargetId = null
                        onSitResponse?.invoke(m, outcome)
                    }
                    SitResponseOutcome.STALE -> {}
                }
            }
            is Incoming.AvatarProperties -> {
                // A resident's profile (M6 profile view, step 46
                // — docs/M6-PROFILE.md): the reply goes to the
                // listener (the activity's profile cache); the
                // connect itself never answers a profile on its
                // own, and a missing listener drops the reply
                // without affecting the connection.
                onProfile?.invoke(m)
            }
            is Incoming.AvatarNotesReply -> {
                // Our private notes about a resident (M6
                // avatar notes, step 349 —
                // docs/M6-AVATAR-NOTES.md): the reply goes to
                // the listener (the activity's notes cache);
                // the connect itself never answers notes on
                // its own, and a missing listener drops the
                // reply without affecting the connection.
                onAvatarNotes?.invoke(m)
            }
            is Incoming.AvatarPicksReply -> {
                // A resident's profile picks (M6 profile
                // lists, step 380 — docs/M6-PROFILE-LISTS.md):
                // the reply goes to the listener (the
                // activity's lists cache); the connect
                // itself never answers picks on its own,
                // and a missing listener drops the reply
                // without affecting the connection.
                onAvatarPicks?.invoke(m)
            }
            is Incoming.AvatarClassifiedReply -> {
                // A resident's profile classifieds (M6
                // profile lists, step 380): the picks
                // arm's mirror.
                onAvatarClassifieds?.invoke(m)
            }
            is Incoming.PickInfoReply -> {
                // One profile pick in full (M6 pick
                // detail, step 381 — docs/M6-PICK-DETAIL.md):
                // the reply goes to the listener (the
                // activity's open pick); the connect
                // itself never answers a pick on its
                // own, and a missing listener drops the
                // reply without affecting the
                // connection.
                onPickInfo?.invoke(m)
            }
            is Incoming.ObjectPropertiesFamily -> {
                // An object's properties (M6 object inspector,
                // step 81 — docs/M6-OBJECT-INSPECT.md): the
                // reply goes to the listener (the activity's
                // inspect cache); the connect itself never
                // answers properties on its own, and a missing
                // listener drops the reply without affecting
                // the connection. Ownership also lands in the
                // store (M6 step 408) — this reply is where an
                // object's group id comes from — and resolves
                // any media group-id ask for it.
                session.store.applyObjectOwnership(
                    m.objectId,
                    m.ownerId.takeIf { it != UUID(0, 0) },
                    m.groupId.takeIf { it != UUID(0, 0) },
                )
                mediaGroupIdTracker.markResolved(m.objectId)
                onObjectPropertiesFamily?.invoke(m)
            }
            is Incoming.ObjectProperties -> {
                // Full properties (M6 step 357): the
                // select's answer goes to the listener
                // (the activity's inspect cache merge);
                // a missing listener drops it without
                // affecting the connection. Ownership
                // lands in the store too (M6 step 408),
                // like the Family reply.
                for (item in m.items) {
                    session.store.applyObjectOwnership(
                        item.objectId, item.ownerId, item.groupId,
                    )
                    mediaGroupIdTracker.markResolved(item.objectId)
                }
                onObjectProperties?.invoke(m)
            }
            is Incoming.PayPriceReply -> {
                // An object's pay price (M6 object pay, step
                // 109 — docs/M6-OBJECT-PAY.md): the reply goes
                // to the listener (the activity's inspect
                // cache); the connect itself never answers a
                // pay price on its own, and a missing listener
                // drops the reply without affecting the
                // connection.
                onPayPrice?.invoke(m)
            }
            is Incoming.EstateCovenantReply -> {
                // The region's estate covenant (M6 estate
                // covenant, step 354 —
                // docs/M6-ESTATE-COVENANT.md): the reply
                // goes to the listener (the activity's
                // covenant record); the connect itself
                // never answers a covenant on its own, and
                // a missing listener drops the reply
                // without affecting the connection.
                onEstateCovenant?.invoke(m)
            }
            is Incoming.ParcelAccessListReply -> {
                // One of the parcel's access lists (M6
                // parcel access, step 355 —
                // docs/M6-PARCEL-ACCESS.md): the reply
                // goes to the listener (the activity's
                // access record); the connect itself
                // never answers a list on its own, and
                // a missing listener drops the reply
                // without affecting the connection.
                onParcelAccessList?.invoke(m)
            }
            is Incoming.SoundTrigger,
            is Incoming.AttachedSound,
            is Incoming.AttachedSoundGainChange,
            is Incoming.PreloadSound -> {
                // World sounds (M6 step 182 —
                // docs/M6-WORLD-SOUND.md): the simulator's
                // sound events go to the listener (the
                // activity's world-sound scene), mapped the
                // flat viewer's way; the connect itself never
                // plays a sound on its own, and a missing
                // listener drops the event without affecting
                // the connection.
                soundEventOf(m)?.let { onSoundEvent?.invoke(it) }
            }
            is Incoming.ParcelMediaUpdate -> {
                // The parcel media, updated (M6 parcel music,
                // step 185 — docs/M6-PARCEL-MUSIC.md): the
                // flat viewer's `ViewerSession.onMessage` arm
                // — a blank URL with a zero media id unloads
                // the media, anything else replaces it. The
                // playback state is NOT reset here (the flat
                // rule resets it only on a ParcelProperties
                // media change); the listener's player
                // applies from the stored state.
                parcelMedia = parcelMediaOfUpdate(m)
                onParcelMedia?.invoke(parcelMedia)
            }
            is Incoming.ParcelMediaCommand -> {
                // The parcel media's playback command (M6
                // parcel music, step 185): the flat viewer's
                // command table — STOP / PAUSE / PLAY / LOOP
                // / TIME / UNLOAD / LOOP_SET. UNLOAD clears
                // the media with the state (the flat rule);
                // anything else leaves the media standing.
                // The listener's player applies from the
                // stored state.
                val result = applyMediaCommand(mediaPlayback, m.command, m.time)
                mediaPlayback = result.playback
                if (result.unload) {
                    parcelMedia = null
                    onParcelMedia?.invoke(null)
                }
                onMediaPlayback?.invoke(mediaPlayback)
            }
            is Incoming.GroupProfileReply -> {
                // A group's profile (M6 group-profile lookup,
                // step 52 — docs/M6-GROUP-PROFILE.md): the reply
                // goes to the listener (the activity's group-name
                // cache); the connect itself never answers a
                // profile on its own, and a missing listener
                // drops the reply without affecting the
                // connection.
                onGroupProfile?.invoke(m)
            }
            is Incoming.GroupNoticesListReply -> {
                // A group's notice list (M6 group notices, step
                // 57 — docs/M6-GROUP-NOTICES.md): the reply goes
                // to the listener (the activity's notice store);
                // the connect itself never answers a list on its
                // own, and a missing listener drops the reply
                // without affecting the connection.
                onGroupNoticesList?.invoke(m)
            }
            is Incoming.GroupMembersData -> {
                // A group's member list (M6 group members, step
                // 66 — docs/M6-GROUP-MEMBERS.md): the reply goes
                // to the listener (the activity's member store);
                // the connect itself never answers a list on its
                // own, and a missing listener drops the reply
                // without affecting the connection.
                onGroupMembers?.invoke(m)
            }
            is Incoming.GroupRolesData -> {
                // A group's role list (M6 group roles, step
                // 70 — docs/M6-GROUP-ROLES.md): the reply goes
                // to the listener (the activity's role store);
                // the connect itself never answers a list on its
                // own, and a missing listener drops the reply
                // without affecting the connection.
                onGroupRoles?.invoke(m)
            }
            is Incoming.GroupTitlesData -> {
                // Our titles in a group (M6 group titles, step
                // 134 — docs/M6-GROUP-TITLE.md): the reply goes
                // to the listener (the activity's titles store);
                // the connect itself never answers a list on its
                // own, and a missing listener drops the reply
                // without affecting the connection.
                onGroupTitles?.invoke(m)
            }
            is Incoming.DirPeopleReply -> {
                // A people-directory reply (M6 friend-add by
                // name, step 104 —
                // docs/M6-FRIEND-ADD-BY-NAME.md): the reply
                // goes to the listener (the activity's
                // friend-add flow, which matches the query id);
                // the connect itself never answers a search on
                // its own, and a missing listener drops the
                // reply without affecting the connection.
                onPeopleSearchResults?.invoke(m)
            }
            is Incoming.DirGroupsReply -> {
                // A group-directory reply (M6 group search,
                // step 117 — docs/M6-GROUP-SEARCH.md): the
                // reply goes to the listener (the activity's
                // group-search flow, which matches the query
                // id); the connect itself never answers a
                // search on its own, and a missing listener
                // drops the reply without affecting the
                // connection.
                onGroupSearchResults?.invoke(m)
            }
            is Incoming.DirEventsReply -> {
                // An events-directory reply (M6 event search,
                // step 118 — docs/M6-EVENT-SEARCH.md): the
                // reply goes to the listener (the activity's
                // event-search flow, which matches the query
                // id); the connect itself never answers a
                // search on its own, and a missing listener
                // drops the reply without affecting the
                // connection.
                onEventSearchResults?.invoke(m)
            }
            is Incoming.DirPlacesReply -> {
                // A places-directory reply (M6 place search,
                // step 119 — docs/M6-PLACE-SEARCH.md): the
                // reply goes to the listener (the activity's
                // place-search flow, which matches the query
                // id); the connect itself never answers a
                // search on its own, and a missing listener
                // drops the reply without affecting the
                // connection.
                onPlaceSearchResults?.invoke(m)
            }
            is Incoming.DirClassifiedReply -> {
                // A classifieds-directory reply (M6
                // classifieds search, step 358 —
                // docs/M6-CLASSIFIEDS-SEARCH.md): the
                // reply goes to the listener (the
                // activity's classifieds-search flow,
                // which matches the query id); the
                // connect itself never answers a search
                // on its own, and a missing listener
                // drops the reply without affecting the
                // connection.
                onClassifiedSearchResults?.invoke(m)
            }
            is Incoming.ClassifiedInfoReply -> {
                // A classified-detail reply (M6
                // classified detail, step 359 —
                // docs/M6-CLASSIFIEDS-SEARCH.md): the
                // reply goes to the listener (the
                // activity's classified-detail flow,
                // which matches the classified id);
                // the connect itself never answers a
                // detail ask on its own, and a missing
                // listener drops the reply without
                // affecting the connection.
                onClassifiedInfo?.invoke(m)
            }
            is Incoming.ParcelInfoReply -> {
                // A parcel-info reply (M6 place teleport,
                // step 120 — docs/M6-PLACE-TELEPORT.md): the
                // reply goes to the listener (the activity's
                // place-teleport flow, which matches the parcel
                // id); the connect itself never teleports on its
                // own, and a missing listener drops the reply
                // without affecting the connection.
                onParcelInfo?.invoke(m)
            }
            is Incoming.EventInfoReply -> {
                // An event-info reply (M6 event teleport,
                // step 121 — docs/M6-EVENT-TELEPORT.md): the
                // reply goes to the listener (the activity's
                // event-teleport flow, which matches the event
                // id); the connect itself never teleports on its
                // own, and a missing listener drops the reply
                // without affecting the connection.
                onEventInfo?.invoke(m)
            }
            is Incoming.MoneyBalance -> {
                // The wearer's L$ balance (M6 balance, step 48 —
                // docs/M6-BALANCE.md): the reply goes to the
                // listener (the activity's balance record); the
                // connect itself never answers a balance on its
                // own, and a missing listener drops the reply
                // without affecting the connection. A payment
                // notice rides the same reply shape — the
                // listener's model takes the balance from it
                // and keeps no notice.
                onMoneyBalance?.invoke(m)
            }
            is Incoming.MapBlocks -> {
                // The region-name lookup's answer (M6 teleport,
                // step 19 — docs/M6-TELEPORT.md): the blocks go
                // to the waiting lookup (the activity's
                // [lookupRegionHandle]); a reply with no lookup
                // in flight is dropped — the grid never sends
                // one unasked. Completing a finished deferred
                // is a no-op, so a duplicate reply cannot
                // re-answer a lookup that already timed out.
                mapReply?.complete(m.blocks)
            }
            is Incoming.TeleportStart -> {
                // The simulator accepted our teleport request
                // (M6 teleport, step 19): the start goes to the
                // listener (the activity's teleport status); a
                // missing listener drops it without affecting
                // the connection. A start after a retry (M6 step
                // 149) also closes the stale-failure window —
                // the new attempt is underway, so a later
                // failure is the new attempt's, never the
                // abandoned one's.
                teleportRetry = teleportRetry.withRetryStartSeen()
                onTeleportStart?.invoke(m)
            }
            is Incoming.TeleportProgress -> {
                // The simulator's teleport progress (M6
                // teleport, step 19): its own status text goes
                // to the listener; a missing listener drops it
                // without affecting the connection.
                onTeleportProgress?.invoke(m)
            }
            is Incoming.TeleportFailed -> {
                // The simulator refused our teleport (M6
                // teleport, step 19): the reason goes to the
                // listener; a missing listener drops it without
                // affecting the connection. A failure inside the
                // retry's stale window (M6 step 149) is the
                // abandoned attempt's, not the new one's —
                // OpenSim reports the old transfer as failed
                // before it starts the re-requested one — so
                // it is swallowed here and the window closes,
                // never reaching the status line as a failure
                // of the retry.
                if (teleportRetry.isStaleFailure(retryClock())) {
                    teleportRetry = teleportRetry.withRetryStartSeen()
                } else {
                    onTeleportFailed?.invoke(m)
                }
            }
            is Incoming.TeleportLocal -> {
                // The teleport landed inside the current region
                // (M6 teleport, step 19): the camera moves to
                // the new position at once and an AgentUpdate
                // goes out (the flat viewer's TeleportLocal
                // handling), so the simulator hears the new
                // spot without waiting for the next idle tick.
                // The session's own-avatar record catches up
                // from the object feed — the next loop tick's
                // followOwnAvatar reads it — so the camera may
                // sit on the sim's word for a tick, never on a
                // guess. The landing goes to the listener too.
                // The request completed (M6 step 149), so its
                // retry stands no longer — a later TeleportFinish
                // for the same move cannot re-send it.
                teleportRetry = teleportRetry.withCleared()
                cameraPosition = m.position.copyOf()
                sendAgentUpdate()
                onTeleportLocal?.invoke(m)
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
     * half-posed update, never a stale one. The M4 locomotion
     * intent rides the same update: a fresh intent's control
     * flags (thumbstick move, fly, jump latch) go on the wire,
     * and its snap-turn yaw offset turns the posed body yaw; a
     * stale intent sends zero flags but keeps its offset (see
     * the [locomotionSource] doc).
     */
    private fun sendAgentUpdate() {
        val c = circuit ?: return
        val frame = poseSource?.invoke()
        val intent = locomotionSource?.invoke()
        val freshIntent = intent?.takeIf { Locomotion.isFresh(it, poseClock()) }
        // The one-pulse sit/stand flag (M6 sit, step 31):
        // consumed here, so it rides exactly one AgentUpdate —
        // the simulator latches the transition on receipt, and
        // a lost unreliable packet means the sit did not happen
        // (the wearer taps again to retry). Consumed only once
        // a circuit exists to send on: with no circuit the flag
        // stands for the next send instead of vanishing.
        val onePulse = pendingSitFlags
        pendingSitFlags = 0L
        val controlFlags = (freshIntent?.controlFlags ?: 0L) or onePulse
        val yawOffset = intent?.yawOffsetRadians ?: 0f
        val calibration = calibrationSource?.invoke() ?: PoseCalibration.NONE
        val posed = if (frame != null && PoseAgentUpdate.isFresh(frame, poseClock())) {
            PoseAgentUpdate.agentUpdateWithPose(
                agentId(), sessionId(),
                cameraPosition[0], cameraPosition[1], cameraPosition[2],
                controlFlags = controlFlags,
                yawOffsetRadians = yawOffset,
                calibration = calibration,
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
                    controlFlags = controlFlags,
                ),
            )
            agentUpdatesIdle++
        }
        if (controlFlags != 0L) agentUpdatesWithMovement++
        if (onePulse != 0L) agentUpdatesWithSitPulse++
    }

    /**
     * Send one chat line (M6 chat, step 1 — docs/M6-CHAT.md):
     * a ChatFromViewer on the circuit (reliable, channel 0 =
     * public chat unless the caller says otherwise). Returns
     * false — and sends nothing — when not CONNECTED or with
     * no circuit: chat before the movement completes, or after
     * a disconnect, has nowhere to go. The caller owns the
     * text (the [ChatSend] parse) and the log echo (the
     * activity appends its own line; the simulator's echo is
     * deduped by the log).
     */
    fun sendChat(text: String, chatType: Int, channel: Int = 0): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.chatFromViewer(agentId(), sessionId(), text, chatType, channel))
        return true
    }

    /**
     * Grab a world object and hold it (M6 grab-and-hold / drag,
     * step 24 — docs/M6-OBJECT-DRAG.md): the ObjectGrab Lumiya's
     * TouchObjectFace sends, on the hit the frame loop's ray
     * found (the object's local id + the face the ray entered +
     * the hit's object-local position + raw / TE-transformed
     * face coordinates) — with the real grab offset this time
     * (the region-space offset from the object's position to the
     * grab point), not the touch's zero. The grab is held until
     * [releaseGrabbedObject]; a quick grab + release is the tap
     * (the script sees grab then degrab, as the step-23 tap did).
     * Returns false — and sends nothing — when not CONNECTED or
     * with no circuit: a grab before the movement completes, or
     * after a disconnect, has nowhere to go. The caller owns the
     * status report (the activity says GRABBED or NOT
     * CONNECTED); there is no log to echo into — the simulator
     * answers a grab through the object's script, if it has one.
     */
    fun grabObject(event: ObjectDragEvent.Grabbed): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        val agent = agentId()
        val session = sessionId()
        c.send(
            Messages.objectGrab(
                agent, session, event.hit.localId, event.hit.faceIndex,
                event.hit.objectLocalPoint, event.hit.uv, event.hit.st,
                grabOffset = event.grabOffsetInitial,
            ),
        )
        return true
    }

    /**
     * Move a grabbed object (M6 grab-and-hold / drag, step 24):
     * the ObjectGrabUpdate for the hold — the object's full id
     * (the template takes the full id, not the local id), the
     * grab's initial offset, the current grab position, and the
     * milliseconds since the last update, with the grab's
     * surface unchanged. Returns false — and sends nothing —
     * when not CONNECTED, with no circuit, or when the grab
     * never carried a full id (the snapshot object had none):
     * an update with no id to address is never sent. The caller
     * owns no status report for an update — the grab's own
     * report stands.
     */
    fun updateGrabbedObject(event: ObjectDragEvent.Moved): Boolean {
        val objectId = event.objectId ?: return false
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        val agent = agentId()
        val session = sessionId()
        c.send(
            Messages.objectGrabUpdate(
                agent, session, objectId, event.grabOffsetInitial,
                event.grabPosition, event.timeSinceLastMs,
                event.hit.faceIndex, event.hit.objectLocalPoint,
                event.hit.uv, event.hit.st,
            ),
        )
        return true
    }

    /**
     * Release a grabbed object (M6 grab-and-hold / drag, step
     * 24): the ObjectDeGrab with the grab's surface. Returns
     * false — and sends nothing — when not CONNECTED or with no
     * circuit. The caller owns the status report (the activity
     * says MOVED or TOUCHED, from the hold's update count, or
     * NOT CONNECTED).
     */
    fun releaseGrabbedObject(event: ObjectDragEvent.Released): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        val agent = agentId()
        val session = sessionId()
        c.send(
            Messages.objectDeGrab(
                agent, session, event.hit.localId, event.hit.faceIndex,
                event.hit.objectLocalPoint, event.hit.uv, event.hit.st,
            ),
        )
        return true
    }

    /**
     * Sit on the ground (M6 sit, step 31 — docs/M6-SIT.md):
     * the base's rule (ViewerSession.sitOnGround, U-55) — one
     * AgentUpdate carrying SIT_ON_GROUND. The flag is staged
     * here and rides the next update the idle loop sends (at
     * most a second away), so the call itself sends nothing
     * and returns true while CONNECTED even before the pulse
     * goes out. Returns false — and stages nothing — when not
     * CONNECTED or with no circuit: a sit before the movement
     * completes, or after a disconnect, has nowhere to go. A
     * tap while a pulse is already staged replaces it (the
     * latest request wins), and a tap after the pulse went out
     * re-stages it — the retry when a lost unreliable packet
     * means the sit did not happen.
     */
    fun sitOnGround(): Boolean {
        if (circuit == null) return false
        if (state != RegionConnectState.CONNECTED) return false
        pendingSitTargetId = null
        pendingSitFlags = AgentControl.SIT_ON_GROUND
        return true
    }

    /**
     * Stand up (M6 sit, step 31): the base's rule
     * (ViewerSession.standUp, U-55) — one AgentUpdate carrying
     * STAND_UP, staged the same way as [sitOnGround] (one
     * pulse, next update, latest request wins, re-tap retries).
     * Returns false — and stages nothing — when not CONNECTED
     * or with no circuit.
     */
    fun standUp(): Boolean {
        if (circuit == null) return false
        if (state != RegionConnectState.CONNECTED) return false
        pendingSitTargetId = null
        pendingSitFlags = AgentControl.STAND_UP
        return true
    }

    /**
     * Ask to sit on a specific object (M6 sit, step 31): the
     * base's rule (ViewerSession.requestSitOnObject, U-55) — a
     * reliable AgentRequestSit carrying the object's full id
     * (the drag step's Grabbed event carries it), sent at once
     * rather than staged on the idle update. Returns false —
     * and sends nothing — when not CONNECTED or with no
     * circuit: a sit request before the movement completes, or
     * after a disconnect, has nowhere to go.
     */
    fun requestSitOnObject(targetId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.agentRequestSit(agentId(), sessionId(), targetId))
        // The handshake's first half (step 351): remember
        // the target so the AvatarSitResponse can be
        // matched and answered with AgentSit. A re-tap
        // replaces the pending target, latest wins.
        pendingSitTargetId = targetId
        return true
    }

    /**
     * Set the grid-side always-run flag (M6 step 352 —
     * docs/M6-ALWAYS-RUN.md): the vendored trunk builder
     * `Messages.setAlwaysRun` (SetAlwaysRun, Low 88), reliable,
     * sent at once. Until this step the shell never sent it —
     * running was full thumbstick deflection only (the
     * FAST_AT / FAST_LEFT control flags). Returns false — and
     * sends nothing — when not CONNECTED or with no circuit,
     * so the caller records the new state only after a true:
     * a failed send never reads as running. There is no
     * readback message for the flag; the caller's session
     * state is the last value successfully sent this login.
     */
    fun setAlwaysRun(alwaysRun: Boolean): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.setAlwaysRun(agentId(), sessionId(), alwaysRun))
        return true
    }

    /**
     * Send one 1:1 instant message (M6 chat, step 3 —
     * docs/M6-CHAT.md): a reliable ImprovedInstantMessage,
     * dialog 0, on the deterministic session id for the two
     * agents (`Messages.imSessionId`), carrying our avatar name
     * as the fromName so the peer's viewer can show it.
     * Returns false — and sends nothing — when not CONNECTED
     * or with no circuit: an IM before the movement completes,
     * or after a disconnect, has nowhere to go. The caller owns
     * the text (the [ImSend] parse) and the log echo (the
     * activity appends its own line; a duplicate arriving back
     * is deduped by the log).
     */
    fun sendInstantMessage(toId: UUID, text: String, fromName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.instantMessage(agentId(), sessionId(), fromName, toId, text))
        return true
    }

    /**
     * Send one group-session message (M6 chat, step 5 —
     * docs/M6-CHAT.md): a reliable ImprovedInstantMessage,
     * dialog 17, on the group session id, addressed to the
     * group, carrying our avatar name as the fromName so the
     * other members' viewers can show it. The session id and
     * the group id are carried separately, never assumed
     * equal. Returns false — and sends nothing — when not
     * CONNECTED or with no circuit: a group send before the
     * movement completes, or after a disconnect, has nowhere
     * to go. The caller owns the text (the [GroupSend] parse)
     * and the log echo (the activity appends its own line; a
     * duplicate arriving back is deduped by the log).
     */
    fun sendGroupMessage(sessionId: UUID, groupId: UUID, text: String, fromName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.instantMessage(
                agentId(), sessionId(), fromName, groupId, text,
                dialog = ImDialog.SESSION_SEND, sessionIdForIm = sessionId,
            ),
        )
        return true
    }

    /**
     * Open (join) one group's chat session (M6 step
     * 374 — docs/M6-GROUP-CHAT-OPEN.md): a reliable
     * ImprovedInstantMessage, dialog 15
     * (SESSION_GROUP_START), empty text and bucket,
     * addressed to the group with the group id as
     * the IM session id — linkpoint-base's
     * `ViewerSession.openGroupChat` shape over the
     * vendored builder ([GroupChatOpen]). Until
     * this step a session only appeared when
     * another member spoke first; the wearer could
     * reply but never start. Returns false — and
     * sends nothing — when not CONNECTED or with
     * no circuit; the caller creates the local
     * session only when this returns true, so a
     * failed send never reads as an open chat.
     * The simulator's ChatterBoxSessionStartReply
     * caps event is dispatched to
     * [onChatSessionStartReply] (step 378), so
     * JOINED is claimed only on its success.
     */
    fun openGroupChat(groupId: UUID, fromName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(GroupChatOpen(groupId).toOutgoing(agentId(), sessionId(), fromName))
        return true
    }

    /**
     * Leave one group's chat session (M6 step
     * 375 — docs/M6-GROUP-CHAT-LEAVE.md): a
     * reliable ImprovedInstantMessage, dialog 18
     * (SESSION_LEAVE; linkpoint-base's
     * SESSION_DROP), empty text and bucket,
     * addressed to the group with the group id
     * as the IM session id — the base's
     * `ViewerSession.leaveGroupChat` shape over
     * the vendored builder ([GroupChatLeave]).
     * Membership is untouched: this ends the
     * conversation, not the group. Returns
     * false — and sends nothing — when not
     * CONNECTED or with no circuit; the caller
     * drops the local session only when this
     * returns true, so a failed send never
     * reads as a left chat. No reply is
     * dispatched here, so nothing claims the
     * grid confirmed.
     */
    fun leaveGroupChat(groupId: UUID, fromName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(GroupChatLeave(groupId).toOutgoing(agentId(), sessionId(), fromName))
        return true
    }

    /**
     * Announce that we started (or stopped) typing in a
     * 1:1 conversation (M6, step 78 —
     * docs/M6-TYPING-SEND.md): a reliable
     * ImprovedInstantMessage with dialog 41 (StartTyping)
     * / 42 (StopTyping) and the literal text "typing" —
     * the base's `ViewerSession.sendTyping` (F247.1), the
     * official viewer's `LLIMModel::sendTypingState`
     * shape, so the peer's viewer shows us typing the way
     * ours shows the peer typing (M6 step 7). The
     * deterministic session id for the two agents rides
     * the message, the same default `sendInstantMessage`
     * uses. Returns false — and sends nothing — when not
     * CONNECTED or with no circuit: a typing notice before
     * the movement completes, or after a disconnect, has
     * nowhere to go. Fire-and-forget: the grid drops
     * typing for offline recipients rather than storing
     * it, so there is nothing to confirm — the caller owns
     * the episode state ([VrTypingSend]), adopting the new
     * value only when this returns true for a start.
     */
    fun sendTyping(toId: UUID, fromName: String, typing: Boolean): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        val dialog = if (typing) ImDialog.TYPING_START else ImDialog.TYPING_STOP
        c.send(Messages.instantMessage(agentId(), sessionId(), fromName, toId, TYPING_NOTICE_TEXT, dialog = dialog))
        return true
    }

    /**
     * Announce that we started (or stopped) typing in a
     * group session (M6, step 78 —
     * docs/M6-TYPING-SEND.md): the session form of
     * [sendTyping] — the base's
     * `ViewerSession.sendSessionTyping`, addressing the
     * session the way its other traffic is addressed
     * (see [sendGroupMessage]), with the same "typing"
     * text and dialog 41 / 42. The session id and the
     * group id are carried separately, never assumed
     * equal. Returns false — and sends nothing — when not
     * CONNECTED or with no circuit, and the caller owns
     * the episode state the same way.
     */
    fun sendSessionTyping(sessionId: UUID, groupId: UUID, fromName: String, typing: Boolean): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        val dialog = if (typing) ImDialog.TYPING_START else ImDialog.TYPING_STOP
        c.send(
            Messages.instantMessage(
                agentId(), sessionId(), fromName, groupId, TYPING_NOTICE_TEXT,
                dialog = dialog, sessionIdForIm = sessionId,
            ),
        )
        return true
    }

    /**
     * Answer one inventory offer (M6 chat, step 8 —
     * docs/M6-CHAT.md): a reliable ImprovedInstantMessage to
     * the offerer (the resident, or the object for a task
     * offer) on the offer's session id, carrying the offer's
     * own binary bucket back — dialog 5 / 6 for a resident
     * offer, 10 / 11 for a task offer. Returns false — and
     * sends nothing — when not CONNECTED or with no circuit:
     * an answer before the movement completes, or after a
     * disconnect, has nowhere to go. The caller owns the
     * answer state (the activity marks the entry only after
     * this returns true, so a failed send never reads as
     * answered).
     */
    fun answerInventoryOffer(offer: InventoryOfferEntry, accept: Boolean, fromName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(OfferSend(offer, accept).toOutgoing(agentId(), sessionId(), fromName))
        return true
    }

    /**
     * Answer one friendship offer (M6 chat, step 10 —
     * docs/M6-CHAT.md): a reliable low-priority message on
     * the offer's session id as the transaction id —
     * AcceptFriendship (297) carrying [callingCardFolder],
     * or DeclineFriendship (298) carrying nothing but the
     * transaction. Not an ImprovedInstantMessage: dialogs
     * 39/40 are what the grid sends the offerer, not what we
     * send. [callingCardFolder] is the inventory folder the
     * calling card is filed in — the flat viewer's chain is
     * the folder with `typeDefault == 2`, then the inventory
     * root, then the zero UUID; the activity supplies the
     * inventory skeleton's resolution of it (M6 step 12,
     * docs/M6-INVENTORY.md), and the parameter default stays
     * the zero UUID for a caller with no inventory. Returns
     * false — and sends nothing — when not CONNECTED or with
     * no circuit: an answer before the movement completes, or
     * after a disconnect, has nowhere to go. The caller owns
     * the answer state (the activity marks the entry only
     * after this returns true, so a failed send never reads
     * as answered).
     */
    fun answerFriendshipOffer(
        offer: FriendshipOfferEntry,
        accept: Boolean,
        callingCardFolder: UUID = UUID(0, 0),
    ): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(FriendSend(offer, accept, callingCardFolder).toOutgoing(agentId(), sessionId()))
        return true
    }

    /**
     * Offer friendship to [toId] (M6, step 80 —
     * docs/M6-FRIEND-OFFER.md): a reliable ImprovedInstantMessage,
     * dialog 38, carrying [message] and our [fromName] — the
     * flat viewer's `ViewerSession.sendFriendRequest` sends
     * exactly this, with a fresh random UUID as the IM session
     * id (the transaction id the grid matches the answer to).
     * The answer arrives later as dialog 39 (accepted) / 40
     * (declined) on the [onFriendshipAnswer] listener. Returns
     * false — and sends nothing — when not CONNECTED, with no
     * circuit, or when [toId] is ourselves: an offer before the
     * movement completes, or after a disconnect, has nowhere to
     * go, and the base refuses befriending ourselves. The caller
     * owns the offer state (the activity says "REQUEST SENT"
     * only after this returns true, so a failed send never reads
     * as offered).
     */
    fun offerFriendship(toId: UUID, message: String, fromName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (toId == agentId()) return false
        c.send(FriendRequestSend(toId, message, fromName).toOutgoing(agentId(), sessionId()))
        return true
    }

    /**
     * End the friendship with [friendId] (M6 step 50 —
     * docs/M6-FRIENDS-LIST.md): a reliable TerminateFriendship
     * (Low 300) carrying the ex-friend's id — the base's
     * `ViewerSession.removeFriend` (U-16) sends exactly this,
     * and the grid deletes both sides and delivers the same
     * message to the other viewer. Returns false — and sends
     * nothing — when not CONNECTED or with no circuit: a
     * removal before the movement completes, or after a
     * disconnect, has nowhere to go. The caller owns the list
     * state (the activity drops the friend only after this
     * returns true, so a failed send never reads as removed)
     * and the not-a-friend guard (the base refuses an id that
     * is not a friend — there is no friendship to end — and
     * the activity holds the list, so it guards there).
     */
    fun removeFriend(friendId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.terminateFriendship(agentId(), sessionId(), friendId))
        return true
    }

    /**
     * Set the rights [friendId] holds over us to [rights]
     * (M6 step 88 — docs/M6-FRIEND-RIGHTS.md): a reliable
     * GrantUserRights (Low 320) carrying the friend's id +
     * the new bit set — the base's
     * `ViewerSession.setFriendRights` (U-16) sends exactly
     * this, one Rights block, the set replacing the old one
     * wholesale. The grid answers with a ChangeUserRights
     * echo (Low 321) on the [onFriendRightsChanged]
     * listener — the local copy does NOT change with the
     * send, and the caller records nothing until that echo
     * applies (the base's rule: LibreMetaverse's flow).
     * Returns false — and sends nothing — when not
     * CONNECTED, with no circuit, or when [rights] carries
     * a bit outside the named set: a removal before the
     * movement completes, or after a disconnect, has
     * nowhere to go, and an unknown bit is never a right.
     * The caller owns the editor state (the activity closes
     * the editor only after this returns true, so a failed
     * send never reads as applied).
     */
    fun setFriendRights(friendId: UUID, rights: Int): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (rights and FRIEND_RIGHTS_ALL.inv() != 0) return false
        c.send(Messages.grantUserRights(agentId(), sessionId(), friendId, rights))
        return true
    }

    /**
     * Leave the group [groupId] (M6 step 54 —
     * docs/M6-GROUP-LEAVE.md): a reliable LeaveGroupRequest
     * (Low 347 — the vendored trunk carried 393/394, which
     * the template leaves unassigned; corrected this step,
     * docs/SEAM.md) carrying the group id — the base's
     * `ViewerSession.leaveGroup` sends exactly this, and the
     * grid answers with LeaveGroupReply (Low 348). Returns
     * false — and sends nothing — when not CONNECTED or with
     * no circuit: a leave before the movement completes, or
     * after a disconnect, has nowhere to go. The caller owns
     * the session state (the activity drops the session only
     * when the reply answers success, so a refused leave
     * never reads as left — the base drops at once and
     * ignores the reply, the shell waits for it).
     */
    fun leaveGroup(groupId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.leaveGroupRequest(agentId(), sessionId(), groupId))
        return true
    }

    /**
     * Join the group [groupId] (M6 step 117 —
     * docs/M6-GROUP-SEARCH.md): a reliable
     * JoinGroupRequest (Low 343 — the vendored trunk
     * carried neither 343 nor 344; ported this step,
     * docs/SEAM.md) carrying the group id — the base's
     * `ViewerSession.joinGroup` sends exactly this, and
     * the grid answers with JoinGroupReply (Low 344).
     * Returns false — and sends nothing — when not
     * CONNECTED or with no circuit: a join before the
     * movement completes, or after a disconnect, has
     * nowhere to go. The caller owns the join state (the
     * activity marks the join in flight and names the
     * outcome only when the reply answers — the base
     * answers a successful join with a system line and
     * nothing else, and the membership itself gains the
     * group only on the grid's next list, so a refused
     * join never reads as joined).
     */
    fun joinGroup(groupId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.joinGroupRequest(agentId(), sessionId(), groupId))
        return true
    }

    /**
     * Eject [memberId] from the group [groupId] (M6 step 69
     * — docs/M6-GROUP-MEMBER-EJECT.md): a reliable
     * EjectGroupMemberRequest (Low 345 — the vendored trunk
     * carried neither 345 nor 346; ported this step,
     * docs/SEAM.md) carrying the group id + the one
     * ejectee — the base's `ViewerSession.ejectGroupMember`
     * sends exactly this, and the grid answers with
     * EjectGroupMemberReply (Low 346). Returns false — and
     * sends nothing — when not CONNECTED, with no circuit,
     * or when the member is ourselves: ejecting ourselves
     * is leaving's job (the step-47 lure's self-refusal,
     * the same shape — the connect knows its own agent id,
     * so the guard lives here, not in the caller). The
     * caller owns the member state (the activity drops the
     * member only when the reply answers success, so a
     * refused eject never reads as ejected — the base
     * drops at once and ignores the reply, the shell waits
     * for it).
     */
    fun ejectGroupMember(groupId: UUID, memberId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (memberId == agentId()) return false
        c.send(Messages.ejectGroupMemberRequest(agentId(), sessionId(), groupId, listOf(memberId)))
        return true
    }

    /**
     * Invite [inviteeId] into the group [groupId] (M6 step
     * 151 — docs/M6-GROUP-INVITE-SEND.md): a reliable
     * InviteGroupRequest (Low 349 — the vendored trunk
     * carried neither 349 nor 350; ported this step,
     * docs/SEAM.md) carrying the group id + the one invitee
     * with [roleId] as their starting role — the base's
     * `ViewerSession.inviteToGroup` sends exactly this, and
     * the grid answers with InviteGroupResponse (Low 350).
     * The role defaults to the zero UUID (Everyone), the
     * base's default: the invite carries no role choice this
     * step. Returns false — and sends nothing — when not
     * CONNECTED, with no circuit, or when the invitee is
     * ourselves: inviting ourselves is no invitation (the
     * step-80 offer's self-refusal, the same shape — the
     * connect knows its own agent id, so the guard lives
     * here, not in the caller). The caller owns the invite
     * state (the activity names the confirmation only when
     * the reply answers, so a send that never went out never
     * reads as invited — the base posts its "Group
     * invitation sent" only on the reply).
     */
    fun inviteToGroup(groupId: UUID, inviteeId: UUID, roleId: UUID = UUID(0, 0)): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (inviteeId == agentId()) return false
        c.send(Messages.inviteGroupRequest(agentId(), sessionId(), groupId, listOf(inviteeId to roleId)))
        return true
    }

    /**
     * Add [memberId] to — or remove them from — the role
     * [roleId] in the group [groupId] (M6 step 72 —
     * docs/M6-GROUP-ROLE-ASSIGN.md): a reliable
     * GroupRoleChanges (Low 342 — the vendored trunk
     * carried no 342 id and no builder; ported this step,
     * docs/SEAM.md) carrying the group id + the one
     * change — the base's
     * `ViewerSession.setGroupRoleMembership` sends exactly
     * this, one change at a time. There is no reply: the
     * grid never confirms a role change, so the caller
     * records the assignment when this returns true (the
     * step-38 delete rule), and a failed send changes
     * nothing. Returns false — and sends nothing — when
     * not CONNECTED or with no circuit: an assignment
     * before the movement completes, or after a
     * disconnect, has nowhere to go. Assigning ourselves
     * is allowed — a wearer may hold a role in their own
     * group — so there is no self-refusal here, unlike the
     * eject above; the grid refuses the send when the
     * wearer lacks the power, silently, since no reply
     * exists to carry the refusal.
     */
    fun assignGroupRole(groupId: UUID, roleId: UUID, memberId: UUID, add: Boolean): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.groupRoleChanges(agentId(), sessionId(), groupId, listOf(GroupRoleChange(roleId, memberId, add))))
        return true
    }

    /**
     * Rename the role [role] in the group [groupId] to
     * [newName] (M6 step 73 —
     * docs/M6-GROUP-ROLE-EDIT.md): a reliable
     * GroupRoleUpdate (Low 378 — the vendored trunk carried
     * no 378 id and no builder; ported this step,
     * docs/SEAM.md) carrying the one RoleData update with
     * RC_UPDATE_ALL (3) — the viewer's `sendRoleChanges`
     * sends the whole record with its change type, never a
     * name alone — so the role's current title, description
     * and powers ride beside the new name. There is no
     * reply: the grid never confirms a role update, so the
     * caller records the rename when this returns true (the
     * step-38 delete rule). Returns false — and sends
     * nothing — when not CONNECTED or with no circuit.
     * Renaming the Everyone role is refused here too (the
     * zero UUID — the viewer source's own rule): the grid
     * would never accept it, so no packet goes out for it.
     */
    fun renameGroupRole(groupId: UUID, role: GroupRoleRow, newName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (role.id == UUID(0, 0)) return false
        c.send(
            Messages.groupRoleUpdate(
                agentId(), sessionId(), groupId,
                listOf(
                    GroupRoleUpdate(
                        role.id, newName, role.description, role.title,
                        role.powers, GroupRoleUpdate.UPDATE_ALL,
                    ),
                ),
            ),
        )
        return true
    }

    /**
     * Edit the role [role]'s description in the group
     * [groupId] to [newDescription] (M6 step 75 —
     * docs/M6-GROUP-ROLE-DESC-TITLE.md): a reliable
     * GroupRoleUpdate (Low 378) carrying the one RoleData
     * update with RC_UPDATE_ALL (3) — the rename's rule:
     * the viewer's `sendRoleChanges` sends the whole
     * record with its change type, never a field alone, so
     * the role's current name, title and powers ride
     * beside the new description (the viewer would compute
     * RC_UPDATE_DATA (1) for a data-only change; the shell
     * follows Lumiya's `SetRoleProperties` and the step-73
     * rename instead, so one code path covers the name,
     * the description and the title). There is no reply:
     * the grid never confirms a role update, so the caller
     * records the edit when this returns true (the
     * step-38 delete rule). Returns false — and sends
     * nothing — when not CONNECTED, with no circuit, or
     * for the Everyone role (the zero UUID — the viewer
     * source's own rule).
     */
    fun editGroupRoleDescription(groupId: UUID, role: GroupRoleRow, newDescription: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (role.id == UUID(0, 0)) return false
        c.send(
            Messages.groupRoleUpdate(
                agentId(), sessionId(), groupId,
                listOf(
                    GroupRoleUpdate(
                        role.id, role.name, newDescription, role.title,
                        role.powers, GroupRoleUpdate.UPDATE_ALL,
                    ),
                ),
            ),
        )
        return true
    }

    /**
     * Edit the role [role]'s title in the group [groupId]
     * to [newTitle] (M6 step 75 —
     * docs/M6-GROUP-ROLE-DESC-TITLE.md): a reliable
     * GroupRoleUpdate (Low 378) carrying the one RoleData
     * update with RC_UPDATE_ALL (3) — the rename's rule,
     * the role's current name, description and powers
     * riding beside the new title. There is no reply, so
     * the caller records the edit when this returns true
     * (the step-38 delete rule). Returns false — and sends
     * nothing — when not CONNECTED, with no circuit, or
     * for the Everyone role (the zero UUID).
     */
    fun editGroupRoleTitle(groupId: UUID, role: GroupRoleRow, newTitle: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (role.id == UUID(0, 0)) return false
        c.send(
            Messages.groupRoleUpdate(
                agentId(), sessionId(), groupId,
                listOf(
                    GroupRoleUpdate(
                        role.id, role.name, role.description, newTitle,
                        role.powers, GroupRoleUpdate.UPDATE_ALL,
                    ),
                ),
            ),
        )
        return true
    }

    /**
     * Edit the role [role]'s powers in the group
     * [groupId] to [newPowers] (M6 step 76 —
     * docs/M6-GROUP-ROLE-POWERS-EDIT.md): a reliable
     * GroupRoleUpdate (Low 378) carrying the one RoleData
     * update with RC_UPDATE_ALL (3) — the rename's rule:
     * the viewer's `sendRoleChanges` sends the whole
     * record with its change type, never a field alone, so
     * the role's current name, description and title ride
     * beside the new mask (the viewer would compute
     * RC_UPDATE_POWERS (2) for a powers-only change; the
     * shell follows Lumiya's `SetRoleProperties` and the
     * step-73 rename instead, so one code path covers the
     * name, the description, the title and the powers).
     * There is no reply: the grid never confirms a role
     * update, so the caller records the edit when this
     * returns true (the step-38 delete rule). Returns
     * false — and sends nothing — when not CONNECTED or
     * with no circuit. The Everyone role is NOT refused
     * here: the stock viewer's role-properties panel
     * leaves the abilities editable for Everyone, so the
     * shell sends the edit and lets the grid enforce it
     * (the step-72 rule) — unlike the rename, the
     * description and the title, which the viewer locks
     * for Everyone and the shell refuses by id.
     */
    fun editGroupRolePowers(groupId: UUID, role: GroupRoleRow, newPowers: Long): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.groupRoleUpdate(
                agentId(), sessionId(), groupId,
                listOf(
                    GroupRoleUpdate(
                        role.id, role.name, role.description, role.title,
                        newPowers, GroupRoleUpdate.UPDATE_ALL,
                    ),
                ),
            ),
        )
        return true
    }

    /**
     * Delete the role [roleId] from the group [groupId] (M6
     * step 73 — docs/M6-GROUP-ROLE-EDIT.md): a reliable
     * GroupRoleUpdate (Low 378) carrying the one RoleData
     * update with RC_DELETE (5) — empty strings, zero
     * powers, the viewer source's `deleteRole` and Lumiya's
     * `DeleteRole` exactly. There is no reply, so the caller
     * drops the role from the record when this returns true
     * (the step-38 delete rule). Returns false — and sends
     * nothing — when not CONNECTED, with no circuit, or for
     * the Everyone role (the zero UUID): the grid holds
     * every member in it, and no delete of it can ever land.
     */
    fun deleteGroupRole(groupId: UUID, roleId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (roleId == UUID(0, 0)) return false
        c.send(
            Messages.groupRoleUpdate(
                agentId(), sessionId(), groupId,
                listOf(
                    GroupRoleUpdate(
                        roleId, "", "", "", 0L, GroupRoleUpdate.DELETE,
                    ),
                ),
            ),
        )
        return true
    }

    /**
     * Create the role [roleId] in the group [groupId] with
     * [name] and [powers] (M6 step 74 —
     * docs/M6-GROUP-ROLE-CREATE.md): a reliable
     * GroupRoleUpdate (Low 378) carrying the one RoleData
     * update with RC_CREATE (4) — the fresh id the caller
     * picked, the typed name, empty description and title,
     * and the picked powers mask, the viewer source's
     * `SetRoleProperties` shape for a new role. There is no
     * reply, so the caller adds the role to the record when
     * this returns true (the step-38 delete rule). Returns
     * false — and sends nothing — when not CONNECTED, with
     * no circuit, or for the zero UUID: that id is the
     * Everyone role, and a create must never claim it.
     */
    fun createGroupRole(groupId: UUID, roleId: UUID, name: String, powers: Long): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (roleId == UUID(0, 0)) return false
        c.send(
            Messages.groupRoleUpdate(
                agentId(), sessionId(), groupId,
                listOf(
                    GroupRoleUpdate(
                        roleId, name, "", "", powers, GroupRoleUpdate.CREATE,
                    ),
                ),
            ),
        )
        return true
    }

    /**
     * Make [groupId] our active group — the group tag
     * (M6 step 56 — docs/M6-GROUP-ACTIVATE.md): a reliable
     * ActivateGroup (Low 368 — the trunk builder, already
     * vendored byte-identical to linkpoint-base's, so no
     * SEAM entry is owed) carrying the group id inside
     * AgentData — the base's `ViewerSession.activateGroup`
     * sends exactly this. The zero UUID clears the tag
     * (Lumiya deactivates with `ActivateGroup(ZeroUUID)`).
     * There is no reply: the grid never confirms an
     * activation, so the caller records the tag when this
     * returns true. Returns false — and sends nothing —
     * when not CONNECTED or with no circuit: an activation
     * before the movement completes, or after a disconnect,
     * has nowhere to go.
     */
    fun activateGroup(groupId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.activateGroup(agentId(), sessionId(), groupId))
        return true
    }

    /**
     * Set whether [groupId]'s notices reach us (M6 step 64
     * — docs/M6-GROUP-NOTICE-TOGGLE.md): a reliable
     * SetGroupAcceptNotices (Low 370 — the builder ported
     * field-for-field from linkpoint-base, so no new SEAM
     * divergence beyond the port itself) carrying the group
     * id + the new acceptance + the profile-listing flag.
     * The base's `ViewerSession.setGroupAcceptNotices`
     * sends exactly this, and keeps its local copy in step
     * at send time — the caller records the flip when this
     * returns true, and the grid's next
     * AgentGroupDataUpdate confirms it.
     *
     * The listing flag is the caller's to carry: the
     * membership's per-group `listInProfile` (M6 step 65 —
     * docs/M6-GROUP-LISTING.md), defaulting to true, the
     * grid default, when the caps event never carried it.
     * Step 64 sent a hardcoded true because the shell held
     * no copy of the flag; the flag now rides from the
     * membership, so a group the wearer opted out of their
     * profile listing on the flat viewer is not re-listed
     * by toggling notices here. Returns false — and sends
     * nothing — when not CONNECTED or with no circuit.
     */
    fun setGroupAcceptNotices(groupId: UUID, acceptNotices: Boolean, listInProfile: Boolean = true): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.setGroupAcceptNotices(agentId(), sessionId(), groupId, acceptNotices, listInProfile))
        return true
    }

    /**
     * Offer [toId] a teleport to where we are (M6, step 47
     * — docs/M6-TELEPORT-LURE.md): a reliable StartLure
     * (Low 70) carrying [message] — the flat viewer's
     * `offerTeleport` sends exactly that, with its default
     * "Join me". The simulator turns it into a lure instant
     * message (dialog 22) for them; the answer comes back
     * over [answerTeleportLure] when they accept it. Returns
     * false — and sends nothing — when not CONNECTED, with
     * no circuit, or when [toId] is ourselves: an offer
     * before the movement completes, or after a disconnect,
     * has nowhere to go, and we do not lure ourselves. The
     * caller owns the offer state (the activity says "OFFER
     * SENT" only after this returns true, so a failed send
     * never reads as offered).
     */
    fun offerTeleport(toId: UUID, message: String = LURE_OFFER_MESSAGE): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (toId == agentId()) return false
        c.send(Messages.startLure(agentId(), sessionId(), toId, message))
        return true
    }

    /**
     * Ask [toId] to be teleported to where they are (M6,
     * step 123 — docs/M6-TELEPORT-REQUEST.md): a reliable
     * ImprovedInstantMessage with dialog [ImDialog
     * .REQUEST_LURE] (26) and the null UUID as its session
     * id, carrying [message] — the official viewer's
     * `teleport_request_callback` sends exactly that. The
     * message is the wearer's draft as-is (blank stays
     * blank — the prompt sends no default); [fromName] is
     * our display name, the way `sendInstantMessage` takes
     * it. Returns false — and sends nothing — when not
     * CONNECTED, with no circuit, or when [toId] is
     * ourselves: a request before the movement completes, or
     * after a disconnect, has nowhere to go, and we do not
     * ask ourselves. The caller owns the request state (the
     * activity says "REQUEST SENT" only after this returns
     * true, so a failed send never reads as sent).
     */
    fun requestTeleport(toId: UUID, message: String, fromName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (toId == agentId()) return false
        c.send(TeleportRequestSend(toId, message).toOutgoing(agentId(), sessionId(), fromName))
        return true
    }

    /**
     * Answer one teleport lure (M6, step 47 —
     * docs/M6-TELEPORT-LURE.md): an accept is a reliable
     * TeleportLureRequest (Low 71, flags 0) on the lure's
     * session id as the transaction id — the flat viewer's
     * `acceptOffer` sends exactly that — and the teleport
     * listeners (TeleportStart / Progress / Failed / Local,
     * plus the event queue's TeleportFinish) carry the move
     * from there. A decline sends NOTHING: the flat viewer's
     * `declineOffer` sends no message for a lure, so this
     * returns true without touching the circuit — the
     * decline is a local drop. Returns false — and sends
     * nothing — when not CONNECTED or with no circuit: an
     * answer before the movement completes, or after a
     * disconnect, has nowhere to go. The caller owns the
     * answer state (the activity marks the entry only after
     * this returns true, so a failed send never reads as
     * answered).
     */
    fun answerTeleportLure(lure: TeleportLureEntry, accept: Boolean): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        val outgoing = LureSend(lure, accept).toOutgoing(agentId(), sessionId()) ?: return true
        c.send(outgoing)
        // An accept stands for one retry (M6 step 149); a
        // decline sends nothing, so nothing stands for one.
        if (accept) teleportRetry = teleportRetry.withSent(TeleportRetryRequest.Lure(lure.sessionId))
        return true
    }

    /**
     * Answer one group invitation that arrived online (M6,
     * step 51 — docs/M6-GROUP-INVITES.md): a reliable
     * ImprovedInstantMessage to the group — dialog 35 accept /
     * 36 decline — on the invitation's session id as the
     * transaction id, carrying the literal from-name "name"
     * and text "message": the flat viewer's
     * `respondToGroupInvite` sends exactly that (a quirk
     * LibreMetaverse's handler copies), so this shell keeps
     * it. An offline invitation has no transaction id and no
     * IM answer — this returns false without sending, and the
     * caller answers it over the capability instead
     * ([answerOfflineGroupInvite]). Returns false — and sends
     * nothing — when not CONNECTED or with no circuit: an
     * answer before the movement completes, or after a
     * disconnect, has nowhere to go. The caller owns the
     * answer state (the activity marks the entry only after
     * this returns true, so a failed send never reads as
     * answered).
     */
    fun answerGroupInvite(invite: GroupInviteEntry, accept: Boolean): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        val outgoing = GroupInviteSend(invite, accept).toOutgoing(agentId(), sessionId()) ?: return false
        c.send(outgoing)
        return true
    }

    /**
     * Answer one group invitation that arrived offline (M6,
     * step 51 — docs/M6-GROUP-INVITES.md): the invitation
     * carries no transaction id, so its answer rides the
     * AcceptGroupInvite / DeclineGroupInvite capability — a
     * `{group: <group id>}` LLSD POST, the flat viewer's
     * `respondToGroupInvite` offline half (U-24). Returns true
     * when the capability answers 2xx with `success` not
     * false (a reply with no `success` key counts as a
     * success, the base's rule — only an explicit false
     * refuses). Returns false — and posts nothing — for an
     * online invitation (the IM is its answer, never this),
     * when not CONNECTED, with no HTTP client, or when the
     * region offers neither capability: the base surfaces
     * that failure as a notice, and this shell surfaces it as
     * the caller's "NOT SENT". A failed POST (non-2xx, a
     * `success: false` reply, a malformed reply, a transport
     * error) also returns false — never throws, except on
     * cancellation — so the entry stays PENDING and the wearer
     * can answer again. The caller owns the answer state (the
     * activity marks the entry only after this returns true).
     */
    suspend fun answerOfflineGroupInvite(invite: GroupInviteEntry, accept: Boolean): Boolean {
        if (invite.transactionId != null) return false
        if (state != RegionConnectState.CONNECTED) return false
        val h = http ?: return false
        val url = capabilities[if (accept) "AcceptGroupInvite" else "DeclineGroupInvite"] ?: return false
        return try {
            val body = Llsd.toXml(mapOf("group" to invite.groupId))
            val r = h.post(
                url, body.toByteArray(Charsets.UTF_8), "application/llsd+xml",
                mapOf("Accept" to "application/llsd+xml"), 30_000,
            )
            if (!r.ok) return false
            val result = Llsd.parseXml(r.body).asLlsdMap() ?: return false
            result["success"] != false
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Accept one chat-session invitation (M6
     * step 376 — docs/M6-CHAT-SESSION-INVITE.md):
     * the ChatSessionRequest capability POST of
     * {method: "accept invitation", session-id},
     * the base's `acceptGroupChatInvite` body
     * field for field. Returns true only when
     * the capability answers 2xx; false — and
     * posts nothing — when not CONNECTED, with
     * no HTTP client, or when the region offers
     * no ChatSessionRequest. A failed POST
     * (non-2xx, transport error) also returns
     * false, never throws except on
     * cancellation, so the invitation stays
     * pending and the wearer can tap again. The
     * caller owns the pending state (the
     * activity removes the invitation and
     * creates the local session only after this
     * returns true — send-first, where the base
     * removes first and notices the failure).
     */
    suspend fun acceptChatSessionInvite(invite: ChatSessionInviteEntry): Boolean {
        if (state != RegionConnectState.CONNECTED) return false
        val h = http ?: return false
        val url = capabilities["ChatSessionRequest"] ?: return false
        return try {
            val body = Llsd.toXml(chatSessionAcceptBody(invite.sessionId))
            val r = h.post(
                url, body.toByteArray(Charsets.UTF_8), "application/llsd+xml",
                mapOf("Accept" to "application/llsd+xml"), 30_000,
            )
            r.ok
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Answer one script dialog's button (M6 step 29 —
     * docs/M6-SCRIPT-DIALOG.md): a reliable ScriptDialogReply
     * (Low 191) carrying the button's index + label on the
     * dialog's channel — the simulator delivers the label to
     * the script as a listen event on that channel, from the
     * answering resident. A textbox dialog (no buttons) is
     * never answered here: its text rides `sendChat` on the
     * dialog's channel instead (chatType 1 — the base's rule,
     * docs/M6-SCRIPT-DIALOG.md). Returns false — and sends
     * nothing — when not CONNECTED or with no circuit: an
     * answer before the movement completes, or after a
     * disconnect, has nowhere to go. The caller owns the
     * answer state (the activity removes the dialog from its
     * queue only after this returns true, so a failed send
     * never reads as answered).
     */
    fun answerScriptDialog(answer: ScriptDialogAnswer): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.scriptDialogReply(
                agentId(), sessionId(), answer.objectId, answer.channel,
                answer.buttonIndex, answer.label,
            ),
        )
        return true
    }

    /**
     * Answer one script permission request (M6 step 30 —
     * docs/M6-SCRIPT-QUESTION.md): a reliable ScriptAnswerYes
     * (Low 189) carrying the granted permission bits on the
     * request's task + item ids — the full requested set for
     * a grant, zero for a denial. A denial is a reply, not
     * silence: the script's run_time_permissions event fires
     * with no permissions, and the script knows it was
     * refused instead of waiting forever (the base's rule:
     * base-seed ViewerSession.declineOffer sends
     * ScriptAnswerYes with ScriptPermission.NONE). Returns
     * false — and sends nothing — when not CONNECTED or with
     * no circuit: an answer before the movement completes,
     * or after a disconnect, has nowhere to go. The caller
     * owns the answer state (the activity removes the
     * request from its queue only after this returns true,
     * so a failed send never reads as answered).
     */
    fun answerScriptQuestion(answer: ScriptQuestionAnswer): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.scriptAnswerYes(
                agentId(), sessionId(), answer.taskId, answer.itemId,
                answer.questions,
            ),
        )
        return true
    }

    /**
     * Ask the dataserver for one resident's profile (M6
     * profile view, step 46 — docs/M6-PROFILE.md): a reliable
     * AvatarPropertiesRequest (Low 169) carrying our agent +
     * session ids and the avatar id. The reply arrives as
     * `Incoming.AvatarProperties` on the [onProfile]
     * listener — the caller owns the cache (the activity
     * marks the id loading before this returns, and failed
     * when it returns false, so a failed send never reads as
     * a profile still coming). Returns false — and sends
     * nothing — when not CONNECTED or with no circuit: a
     * request before the movement completes, or after a
     * disconnect, has nowhere to go.
     */
    fun requestProfile(avatarId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.avatarPropertiesRequest(
                agentId(), sessionId(), avatarId,
            ),
        )
        return true
    }

    /**
     * Ask the dataserver for our private notes about one
     * resident (M6 avatar notes, step 349 —
     * docs/M6-AVATAR-NOTES.md): a reliable GenericMessage
     * "avatarnotesrequest" carrying the avatar id as its
     * one parameter — the base's avatarNotesRequest
     * shape over the vendored genericMessage builder
     * (its str1 parameter carries the trailing NUL the
     * base appends by hand). The reply arrives as
     * `Incoming.AvatarNotesReply` on the [onAvatarNotes]
     * listener — the caller owns the cache (the activity
     * marks the id loading before this returns, and
     * failed when it returns false, so a failed send
     * never reads as notes still coming). Returns false
     * — and sends nothing — when not CONNECTED or with
     * no circuit.
     */
    fun requestAvatarNotes(avatarId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.genericMessage(
                agentId(), sessionId(), "avatarnotesrequest",
                listOf(avatarId.toString()),
            ),
        )
        return true
    }

    /**
     * Ask the dataserver for the picks one resident
     * lists in their profile (M6 profile lists, step
     * 380 — docs/M6-PROFILE-LISTS.md): a reliable
     * GenericMessage "avatarpicksrequest" carrying the
     * avatar id as its one parameter — the base's
     * avatarPicksRequest shape over the vendored
     * genericMessage builder (its str1 parameter
     * carries the trailing NUL the base appends by
     * hand), the notes request's shape. The reply
     * arrives as `Incoming.AvatarPicksReply` on the
     * [onAvatarPicks] listener — the caller owns the
     * cache (the activity marks the id loading before
     * this returns, and failed when it returns false,
     * so a failed send never reads as picks still
     * coming). Returns false — and sends nothing —
     * when not CONNECTED or with no circuit.
     */
    fun requestAvatarPicks(avatarId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.genericMessage(
                agentId(), sessionId(), "avatarpicksrequest",
                listOf(avatarId.toString()),
            ),
        )
        return true
    }

    /**
     * Ask the dataserver for the classifieds one
     * resident lists in their profile (M6 profile
     * lists, step 380): a reliable GenericMessage
     * "avatarclassifiedsrequest" — the base's
     * avatarClassifiedsRequest shape,
     * [requestAvatarPicks]'s mirror. The reply arrives
     * as `Incoming.AvatarClassifiedReply` on the
     * [onAvatarClassifieds] listener.
     */
    fun requestAvatarClassifieds(avatarId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.genericMessage(
                agentId(), sessionId(), "avatarclassifiedsrequest",
                listOf(avatarId.toString()),
            ),
        )
        return true
    }

    /**
     * Ask the dataserver for one profile pick in full
     * (M6 pick detail, step 381 —
     * docs/M6-PICK-DETAIL.md): a reliable
     * GenericMessage "pickinforequest" carrying the
     * creator id then the pick id — the base's
     * pickInfoRequest shape over the vendored
     * genericMessage builder (its str1 parameters
     * carry the trailing NUL the base appends by
     * hand), the list asks' shape. The reply arrives
     * as `Incoming.PickInfoReply` on the [onPickInfo]
     * listener — the caller owns the ask in flight
     * and matches the reply to it by pick id.
     * Returns false — and sends nothing — when not
     * CONNECTED or with no circuit.
     */
    fun requestPickInfo(creatorId: UUID, pickId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.genericMessage(
                agentId(), sessionId(), "pickinforequest",
                listOf(creatorId.toString(), pickId.toString()),
            ),
        )
        return true
    }

    /**
     * Store our private notes about one resident (M6
     * avatar notes, step 349 — docs/M6-AVATAR-NOTES.md):
     * a reliable AvatarNotesUpdate (Low 177) carrying
     * the target id and the notes text, trimmed to the
     * builder's Variable 2 cap. The dataserver sends no
     * reply to an update; the caller echoes the text
     * into its cache only after this returns true (the
     * base's stored-copy rule), so a failed send never
     * reads as saved. A blank text is a real edit — it
     * clears the notes. Returns false — and sends
     * nothing — when not CONNECTED or with no circuit.
     */
    fun updateAvatarNotes(avatarId: UUID, notes: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.avatarNotesUpdate(
                agentId(), sessionId(), avatarId,
                notes.take(AVATAR_NOTES_MAX_LENGTH),
            ),
        )
        return true
    }

    /**
     * Rewrite our own profile's about text (M6 own-profile
     * edit, step 86 — docs/M6-OWN-PROFILE-EDIT.md): a
     * reliable AvatarPropertiesUpdate (Low 174) carrying the
     * cached entry's whole record back — its image id,
     * first-life image id, first-life about text and profile
     * URL unchanged, the publish flags as the reply's Flags
     * word read them — with only the about text new. The
     * dataserver sends no reply to an update; the caller
     * re-requests the profile (the step-85 refresh) so the
     * panel shows the grid's record once it lands. Returns
     * false — and sends nothing — when not CONNECTED or with
     * no circuit.
     */
    fun updateOwnProfileAbout(entry: ProfileEntry, aboutText: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.avatarPropertiesUpdate(
                agentId(), sessionId(),
                entry.imageId, entry.flImageId,
                aboutText.take(OWN_PROFILE_ABOUT_MAX_LENGTH),
                entry.flAboutText,
                allowPublishOf(entry.flags), maturePublishOf(entry.flags),
                entry.profileUrl,
            ),
        )
        return true
    }

    /**
     * Rewrite our own profile's URL (M6 own-profile
     * edit, step 87 — docs/M6-OWN-PROFILE-URL.md): the
     * about edit's shape, on the URL instead of the about —
     * a reliable AvatarPropertiesUpdate (Low 174) carrying
     * the cached entry's whole record back — its image id,
     * first-life image id, about text and first-life about
     * text unchanged, the publish flags as the reply's Flags
     * word read them — with only the profile URL new. The
     * dataserver sends no reply to an update; the caller
     * re-requests the profile (the step-85 refresh) so the
     * panel shows the grid's record once it lands. Returns
     * false — and sends nothing — when not CONNECTED or with
     * no circuit.
     */
    fun updateOwnProfileUrl(entry: ProfileEntry, profileUrl: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.avatarPropertiesUpdate(
                agentId(), sessionId(),
                entry.imageId, entry.flImageId,
                entry.aboutText,
                entry.flAboutText,
                allowPublishOf(entry.flags), maturePublishOf(entry.flags),
                profileUrl.take(OWN_PROFILE_URL_MAX_LENGTH),
            ),
        )
        return true
    }

    /**
     * Rewrite our own first-life about text (M6 own-profile
     * edit, step 98 — docs/M6-OWN-PROFILE-FIRST-LIFE.md): the
     * about edit's shape, on the first-life about instead of
     * the profile about — a reliable AvatarPropertiesUpdate
     * (Low 174) carrying the cached entry's whole record back
     * — its image id, first-life image id, about text and
     * profile URL unchanged, the publish flags as the reply's
     * Flags word read them — with only the first-life about
     * text new. The first-life text is a Variable 1 field,
     * 254 in the builder (the profile about is Variable 2,
     * 4096), so the draft is trimmed to that cap here as well
     * as at the keyboard. The dataserver sends no reply to an
     * update; the caller re-requests the profile (the step-85
     * refresh) so the panel shows the grid's record once it
     * lands. Returns false — and sends nothing — when not
     * CONNECTED or with no circuit.
     */
    fun updateOwnProfileFirstLifeAbout(entry: ProfileEntry, flAboutText: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.avatarPropertiesUpdate(
                agentId(), sessionId(),
                entry.imageId, entry.flImageId,
                entry.aboutText,
                flAboutText.take(OWN_PROFILE_FIRST_LIFE_ABOUT_MAX_LENGTH),
                allowPublishOf(entry.flags), maturePublishOf(entry.flags),
                entry.profileUrl,
            ),
        )
        return true
    }

    /**
     * Flip our own publish flags (M6 own-profile edit, step
     * 99 — docs/M6-OWN-PROFILE-PUBLISH-FLAGS.md): the
     * about / URL / first-life edits' shape, on the Flags
     * word instead of a text field — a reliable
     * AvatarPropertiesUpdate (Low 174) carrying the cached
     * entry's whole record back — its image id, first-life
     * image id, about text, first-life about text and
     * profile URL unchanged — with only the two publish
     * booleans new, the caller's values, never the reply's
     * Flags word re-read (the caller composed the new word
     * already). The dataserver sends no reply to an update;
     * the caller re-requests the profile (the step-85
     * refresh) so the panel shows the grid's record once it
     * lands — and the caller updates the cached entry's
     * flags first, so the toggle flips the same frame (the
     * step-64 group-notice toggle's rule). Returns false —
     * and sends nothing — when not CONNECTED or with no
     * circuit.
     */
    fun updateOwnProfilePublishFlags(
        entry: ProfileEntry,
        allowPublish: Boolean,
        maturePublish: Boolean,
    ): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.avatarPropertiesUpdate(
                agentId(), sessionId(),
                entry.imageId, entry.flImageId,
                entry.aboutText,
                entry.flAboutText,
                allowPublish, maturePublish,
                entry.profileUrl,
            ),
        )
        return true
    }

    /**
     * Rewrite our own first-life picture (M6 own-profile
     * edit, step 100 — docs/M6-OWN-PROFILE-FIRST-LIFE-PICTURE.md):
     * the about / URL / first-life-about edits' shape, on
     * the first-life picture instead of a text field — a
     * reliable AvatarPropertiesUpdate (Low 174) carrying the
     * cached entry's whole record back — its image id, about
     * text, first-life about text and profile URL unchanged,
     * the publish flags as the reply's Flags word read them —
     * with only the first-life picture new, the picked
     * texture's asset id. The dataserver sends no reply to
     * an update; the caller re-requests the profile (the
     * step-85 refresh) so the panel shows the grid's record
     * once it lands — and the caller updates the cached
     * entry's picture id first, so the box fetches the new
     * picture the same frame (the step-99 publish-toggle
     * rule). Returns false — and sends nothing — when not
     * CONNECTED or with no circuit.
     */
    fun updateOwnProfileFirstLifePicture(entry: ProfileEntry, flImageId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.avatarPropertiesUpdate(
                agentId(), sessionId(),
                entry.imageId, flImageId,
                entry.aboutText,
                entry.flAboutText,
                allowPublishOf(entry.flags), maturePublishOf(entry.flags),
                entry.profileUrl,
            ),
        )
        return true
    }

    /**
     * Rewrite our own profile picture (M6 own-profile
     * edit, step 101 — docs/M6-OWN-PROFILE-PICTURE.md):
     * the first-life picture edit's shape, on the profile
     * picture instead of the first-life one — a reliable
     * AvatarPropertiesUpdate (Low 174) carrying the cached
     * entry's whole record back — its first-life picture,
     * about text, first-life about text and profile URL
     * unchanged, the publish flags as the reply's Flags
     * word read them — with only the profile picture new,
     * the picked texture's asset id. The dataserver sends
     * no reply to an update; the caller re-requests the
     * profile (the step-85 refresh) so the panel shows the
     * grid's record once it lands — and the caller updates
     * the cached entry's picture id first, so the box
     * fetches the new picture the same frame (the step-99
     * publish-toggle rule). Returns false — and sends
     * nothing — when not CONNECTED or with no circuit.
     */
    fun updateOwnProfilePicture(entry: ProfileEntry, imageId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.avatarPropertiesUpdate(
                agentId(), sessionId(),
                imageId, entry.flImageId,
                entry.aboutText,
                entry.flAboutText,
                allowPublishOf(entry.flags), maturePublishOf(entry.flags),
                entry.profileUrl,
            ),
        )
        return true
    }

    /**
     * Clear our own profile picture (M6 own-profile
     * edit, step 102 — docs/M6-OWN-PROFILE-PICTURE-CLEAR.md):
     * the step-101 update's shape, with the zero id —
     * the grid's own "no picture" — as the new profile
     * picture, the whole record back with only that field
     * new. The caller re-requests the profile so the
     * panel shows the grid's record once it lands, and
     * updates the cached entry's picture id first, so the
     * box reads NO PICTURE the same frame (the step-99
     * publish-toggle rule). Returns false — and sends
     * nothing — when not CONNECTED or with no circuit.
     */
    fun clearOwnProfilePicture(entry: ProfileEntry): Boolean =
        updateOwnProfilePicture(entry, UUID(0, 0))

    /**
     * Clear our own first-life picture (M6 own-profile
     * edit, step 102 — docs/M6-OWN-PROFILE-PICTURE-CLEAR.md):
     * the step-100 update's shape, with the zero id as
     * the new first-life picture, the whole record back
     * with only that field new. The caller re-requests
     * the profile and updates the cached entry's
     * first-life picture id first, the step-101 rule.
     * Returns false — and sends nothing — when not
     * CONNECTED or with no circuit.
     */
    fun clearOwnFirstLifePicture(entry: ProfileEntry): Boolean =
        updateOwnProfileFirstLifePicture(entry, UUID(0, 0))

    /**
     * Ask the simulator for one object's properties (M6
     * object inspector, step 81 —
     * docs/M6-OBJECT-INSPECT.md): a reliable
     * RequestObjectPropertiesFamily (Medium 5) carrying our
     * agent + session ids, request flags 0 (a plain request
     * — the flat viewer's `ViewerSession
     * .requestObjectProperties` sends 0), and the object id.
     * The reply arrives as `Incoming.ObjectPropertiesFamily`
     * on the [onObjectPropertiesFamily] listener — the caller
     * owns the cache (the activity marks the id loading
     * before this returns, and failed when it returns false,
     * so a failed send never reads as properties still
     * coming). Returns false — and sends nothing — when not
     * CONNECTED or with no circuit: a request before the
     * movement completes, or after a disconnect, has nowhere
     * to go.
     */
    fun requestObjectProperties(objectId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.requestObjectPropertiesFamily(
                agentId(), sessionId(), objectId,
            ),
        )
        return true
    }

    /**
     * Select one object by local id so the simulator
     * sends its full properties (M6 step 357): a
     * reliable ObjectSelect (Low 110), the trunk's
     * builder. The answer arrives as
     * `Incoming.ObjectProperties` on the
     * [onObjectProperties] listener — the creator
     * rides only there, the Family reply never
     * carries it. Send-first: returns false — and
     * sends nothing — when not CONNECTED, with no
     * circuit, or for a non-positive local id (no
     * object stands there; the builder would take
     * it, the grid would answer nothing, and the
     * caller would wait on a creator that never
     * comes).
     */
    fun selectObject(localId: Long): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (localId <= 0L) return false
        c.send(Messages.objectSelect(agentId(), sessionId(), listOf(localId)))
        return true
    }

    /**
     * Deselect one object (M6 step 357): a reliable
     * ObjectDeselect (Low 111), the select's pair —
     * the inspector closing, or moving to another
     * object, lets the grid stop treating the old
     * one as selected. Same refusals as
     * [selectObject]; a refused deselect is harmless
     * (the selection dies with the circuit anyway),
     * so callers never narrate it.
     */
    fun deselectObject(localId: Long): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (localId <= 0L) return false
        c.send(Messages.objectDeselect(agentId(), sessionId(), listOf(localId)))
        return true
    }

    /**
     * Ask the simulator for one object's pay price (M6
     * object pay, step 109 — docs/M6-OBJECT-PAY.md): a
     * reliable RequestPayPrice (Low 161) carrying the
     * object's id — one ObjectData block, the trunk's
     * builder, verified against the official viewer's
     * llfloaterpay.cpp. The reply arrives as
     * `Incoming.PayPriceReply` on the [onPayPrice]
     * listener — the caller owns the cache (the activity
     * caches it by object id). Returns false — and sends
     * nothing — when not CONNECTED or with no circuit: a
     * request before the movement completes, or after a
     * disconnect, has nowhere to go. The inspector's
     * refresh sends it alongside the properties request
     * (the trunk's `requestObjectPayPrice` sends both),
     * so a re-inspect re-asks the price too.
     */
    fun requestObjectPayPrice(objectId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.requestPayPrice(objectId))
        return true
    }

    /**
     * Ask the simulator for the region's estate covenant
     * (M6 estate covenant, step 354 —
     * docs/M6-ESTATE-COVENANT.md): a reliable
     * EstateCovenantRequest (Low 203) carrying our agent
     * + session ids, the vendored trunk builder the flat
     * viewer's `requestEstateCovenant` sends. The reply
     * arrives as `Incoming.EstateCovenantReply` on the
     * [onEstateCovenant] listener — the caller owns the
     * record (the activity marks it loading before this
     * returns, and failed when it returns false, so a
     * failed send never reads as a covenant still
     * coming). Returns false — and sends nothing — when
     * not CONNECTED or with no circuit.
     */
    fun requestEstateCovenant(): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.estateCovenantRequest(agentId(), sessionId()))
        return true
    }

    /**
     * Ask the simulator for both of parcel
     * [parcelLocalId]'s access lists (M6 parcel
     * access, step 355 — docs/M6-PARCEL-ACCESS.md):
     * two reliable ParcelAccessListRequests (Low
     * 215), Allowed (flags 1) then Banned (flags 2),
     * the vendored trunk builder the flat viewer's
     * parcel tools send. Each list answers separately
     * as `Incoming.ParcelAccessListReply` on the
     * [onParcelAccessList] listener — the caller owns
     * the record (the activity marks both pending
     * before this returns, and failed when it returns
     * false, so a failed send never reads as lists
     * still coming). Returns false — and sends
     * nothing — when not CONNECTED, with no circuit,
     * or with no parcel to ask for (a negative local
     * id is the ParcelProperties feed not having
     * named a parcel yet).
     */
    fun requestParcelAccessLists(parcelLocalId: Int): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (parcelLocalId < 0) return false
        c.send(
            Messages.parcelAccessListRequest(
                agentId(), sessionId(), parcelLocalId, PARCEL_ACCESS_ALLOWED,
            ),
        )
        c.send(
            Messages.parcelAccessListRequest(
                agentId(), sessionId(), parcelLocalId, PARCEL_ACCESS_BANNED,
            ),
        )
        return true
    }

    /**
     * Replace one of parcel [parcelLocalId]'s access
     * lists whole (M6 parcel access editing, step
     * 356 — docs/M6-PARCEL-ACCESS.md): one reliable
     * ParcelAccessListUpdate (Low 217), the vendored
     * trunk builder, carrying [entries] under
     * [flags] (1 Allowed, 2 Banned) with each
     * survivor's own time/flags intact. Send-first:
     * the caller keeps its standing lists untouched
     * and re-asks, so the grid's fresh reply — not
     * an optimistic local edit — is the truth, and a
     * refused edit reads back unchanged. Returns
     * false — and sends nothing — when not
     * CONNECTED, with no circuit, with no parcel
     * named, with flags neither list owns, or with
     * more entries than the wire's count byte holds
     * (the builder would silently truncate, and a
     * truncated replacement would drop residents
     * nobody removed).
     */
    fun updateParcelAccessList(
        parcelLocalId: Int,
        flags: Long,
        entries: List<ParcelAccessListEntry>,
    ): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (parcelLocalId < 0) return false
        if (flags != PARCEL_ACCESS_ALLOWED && flags != PARCEL_ACCESS_BANNED) {
            return false
        }
        if (entries.size > 255) return false
        c.send(
            Messages.parcelAccessListUpdate(
                agentId(), sessionId(), parcelLocalId, flags,
                entries.map {
                    ParcelAccessEntry(it.agentId, it.time, it.flags)
                },
            ),
        )
        return true
    }

    /**
     * Return other residents' objects from parcel
     * [parcelLocalId] (M6 parcel return, step 363
     * — docs/M6-PARCEL-ACCESS.md): one reliable
     * ParcelReturnObjects (Low 199), the vendored
     * trunk builder, returnType Other (8) with no
     * owner list — every non-owner object on the
     * parcel goes home. Send-first, nothing local
     * changes: the grid is the arbiter of whether
     * the wearer may return anything here (parcel
     * owner / estate rights), so the caller reads
     * RETURN SENT, never RETURNED. Owner / Group
     * return types deliberately never ride this
     * path. Returns false — and sends nothing —
     * when not CONNECTED, with no circuit, or with
     * no parcel named.
     */
    fun returnParcelOtherObjects(parcelLocalId: Int): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (parcelLocalId < 0) return false
        c.send(
            Messages.parcelReturnObjects(
                agentId(), sessionId(), parcelLocalId,
                PARCEL_RETURN_OTHER,
            ),
        )
        return true
    }

    /**
     * Ask the dataserver for one group's profile (M6
     * group-profile lookup, step 52 —
     * docs/M6-GROUP-PROFILE.md): a reliable
     * GroupProfileRequest (Low 351) carrying our agent +
     * session ids and the group id. The reply arrives as
     * `Incoming.GroupProfileReply` on the [onGroupProfile]
     * listener — the caller owns the cache (the activity
     * marks the id asked-for before this returns, and
     * un-marks it when it returns false, so a failed send
     * never reads as a profile still coming). Returns false
     * — and sends nothing — when not CONNECTED or with no
     * circuit: a request before the movement completes, or
     * after a disconnect, has nowhere to go.
     */
    fun requestGroupProfile(groupId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.groupProfileRequest(
                agentId(), sessionId(), groupId,
            ),
        )
        return true
    }

    /**
     * Ask the dataserver for one group's notice list (M6
     * group notices, step 57 — docs/M6-GROUP-NOTICES.md):
     * a reliable GroupNoticesListRequest (Low 58) carrying
     * our agent + session ids and the group id. The reply
     * arrives as `Incoming.GroupNoticesListReply` on the
     * [onGroupNoticesList] listener — the caller owns the
     * store (the activity asks once per view-open for a
     * group with no list, and re-asks when a push lands for
     * a group whose list it never fetched). Returns false —
     * and sends nothing — when not CONNECTED or with no
     * circuit: a request before the movement completes, or
     * after a disconnect, has nowhere to go.
     */
    fun requestGroupNotices(groupId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.groupNoticesListRequest(
                agentId(), sessionId(), groupId,
            ),
        )
        return true
    }

    /**
     * Ask the grid for one notice's full text (M6 group
     * notices, step 57 — docs/M6-GROUP-NOTICES.md): a
     * reliable GroupNoticeRequest (Low 60) carrying our
     * agent + session ids and the notice id. The answer
     * arrives as an instant message with dialog 37 on the
     * [onGroupNotice] listener — the caller owns the store
     * (the activity asks once per detail-open for a notice
     * with no body). Returns false — and sends nothing —
     * when not CONNECTED or with no circuit: a request
     * before the movement completes, or after a
     * disconnect, has nowhere to go.
     */
    fun requestGroupNotice(noticeId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.groupNoticeRequest(
                agentId(), sessionId(), noticeId,
            ),
        )
        return true
    }

    /**
     * Ask the dataserver for one group's member list (M6
     * group members, step 66 —
     * docs/M6-GROUP-MEMBERS.md): a reliable
     * GroupMembersRequest (Low 366) carrying our agent +
     * session ids, the group id, and a fresh request id
     * (so the reply can be matched to its request — the
     * base sends a random UUID the same way). The reply
     * arrives as `Incoming.GroupMembersData` on the
     * [onGroupMembers] listener — the caller owns the store
     * (the activity asks once per view-open for a group
     * with no list, and re-asks when a leave or a fresh
     * login drops it). This is the fallback path: when the
     * region offers the GroupMemberData capability the
     * activity asks through [fetchGroupMembersViaCaps]
     * instead (M6, step 68 —
     * docs/M6-GROUP-MEMBER-DATA.md) — the base's
     * preference, and the only path that lists a group
     * over 255 members whole. Returns false — and sends
     * nothing — when not CONNECTED or with no circuit: a
     * request before the movement completes, or after a
     * disconnect, has nowhere to go.
     */
    fun requestGroupMembers(groupId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.groupMembersRequest(
                agentId(), sessionId(), groupId, UUID.randomUUID(),
            ),
        )
        return true
    }

    /**
     * Ask the dataserver for one group's role list (M6
     * group roles, step 70 —
     * docs/M6-GROUP-ROLES.md): a reliable
     * GroupRoleDataRequest (Low 371) carrying our agent +
     * session ids, the group id, and a fresh request id
     * (so the reply can be matched to its request — the
     * base sends a random UUID the same way). The reply
     * arrives as `Incoming.GroupRolesData` on the
     * [onGroupRoles] listener — the caller owns the store
     * (the activity asks once per view-open for a group
     * with no list, and re-asks when a leave or a fresh
     * login drops it). There is no capability path for
     * roles — the UDP request is the only path. Returns
     * false — and sends nothing — when not CONNECTED or
     * with no circuit: a request before the movement
     * completes, or after a disconnect, has nowhere to go.
     */
    fun requestGroupRoles(groupId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.groupRoleDataRequest(
                agentId(), sessionId(), groupId, UUID.randomUUID(),
            ),
        )
        return true
    }

    /**
     * Ask the dataserver which of one group's titles are
     * ours and which is selected (M6 group titles, step
     * 134 — docs/M6-GROUP-TITLE.md): a reliable
     * GroupTitlesRequest (Low 375) carrying our agent +
     * session ids, the group id, and a fresh request id
     * (so the reply can be matched to its request — the
     * base sends a random UUID the same way). The reply
     * arrives as `Incoming.GroupTitlesData` on the
     * [onGroupTitles] listener — the caller owns the store
     * (the activity asks once per view-open for a group
     * with no list, and re-asks when a leave or a fresh
     * login drops it). Returns false — and sends nothing —
     * when not CONNECTED or with no circuit: a request
     * before the movement completes, or after a
     * disconnect, has nowhere to go.
     */
    fun requestGroupTitles(groupId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.groupTitlesRequest(
                agentId(), sessionId(), groupId, UUID.randomUUID(),
            ),
        )
        return true
    }

    /**
     * Choose which of our roles' titles we show in a group
     * (M6 group titles, step 134 —
     * docs/M6-GROUP-TITLE.md): a reliable GroupTitleUpdate
     * (Low 377 — the builder ported field-for-field from
     * linkpoint-base, so no new SEAM divergence beyond the
     * port itself) carrying the group id + the role whose
     * title shows. The base's
     * `ViewerSession.setGroupTitleRole` sends exactly this,
     * and keeps its local copy in step at send time — the
     * caller records the selection when this returns true,
     * and the grid's next GroupTitlesReply confirms it.
     * There is no reply to the update itself, only the next
     * reply. Returns false — and sends nothing — when not
     * CONNECTED or with no circuit: a title before the
     * movement completes, or after a disconnect, has
     * nowhere to go.
     */
    fun setGroupTitle(groupId: UUID, titleRoleId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.groupTitleUpdate(agentId(), sessionId(), groupId, titleRoleId))
        return true
    }

    /**
     * Search the people directory for [name] (M6 friend-add
     * by name, step 104 — docs/M6-FRIEND-ADD-BY-NAME.md):
     * a reliable DirFindQuery (Low 31) carrying our agent +
     * session ids, a fresh query id (so the reply can be
     * matched to its search — the base sends a random UUID
     * the same way), the typed name, flags PEOPLE = 1, and
     * query start 0 — the base's `ViewerSession.searchPeople`
     * sends exactly this. The reply arrives as `Incoming
     * .DirPeopleReply` on the [onPeopleSearchResults]
     * listener; the caller owns the match (the activity takes
     * the first hit whose full name equals the typed name,
     * case-insensitive — the base's `findUuidByName` rule).
     * Returns the query id the search went out under, or null
     * — and sends nothing — when not CONNECTED, with no
     * circuit, or when the name is blank: a search before the
     * movement completes, or after a disconnect, has nowhere
     * to go, and the base refuses an empty search text.
     */
    fun searchPeopleByName(name: String): UUID? {
        val c = circuit ?: return null
        if (state != RegionConnectState.CONNECTED) return null
        val trimmed = name.trim()
        if (trimmed.isBlank()) return null
        val queryId = UUID.randomUUID()
        c.send(
            Messages.dirFindQuery(
                agentId(), sessionId(), queryId, trimmed,
                DIR_FIND_FLAGS_PEOPLE, 0,
            ),
        )
        return queryId
    }

    /**
     * Search the group directory for [name] (M6 group
     * search, step 117 — docs/M6-GROUP-SEARCH.md): a
     * reliable DirFindQuery (Low 31) carrying our agent +
     * session ids, a fresh query id (so the reply can be
     * matched to its search — the base sends a random UUID
     * the same way), the typed name, flags GROUPS = 16, and
     * query start 0 — the same builder the people search
     * rides, only the flags differ (there is no per-kind
     * query message; the step-104 doc proved the run).
     * The reply arrives as `Incoming.DirGroupsReply` on
     * the [onGroupSearchResults] listener; the caller owns
     * the match (the activity takes the reply's rows as
     * the grid ordered them, in the grid's order).
     * Returns the query id the search went out under, or
     * null — and sends nothing — when not CONNECTED, with
     * no circuit, or when the name is blank: a search
     * before the movement completes, or after a
     * disconnect, has nowhere to go, and the base refuses
     * an empty search text.
     */
    fun searchGroupsByName(name: String): UUID? {
        val c = circuit ?: return null
        if (state != RegionConnectState.CONNECTED) return null
        val trimmed = name.trim()
        if (trimmed.isBlank()) return null
        val queryId = UUID.randomUUID()
        c.send(
            Messages.dirFindQuery(
                agentId(), sessionId(), queryId, trimmed,
                DIR_FIND_FLAGS_GROUPS, 0,
            ),
        )
        return queryId
    }

    /**
     * Search the events directory for [text] (M6 event
     * search, step 118 — docs/M6-EVENT-SEARCH.md; the
     * browse, step 128 — docs/M6-EVENT-BROWSE.md): a
     * reliable DirFindQuery (Low 31) carrying our agent +
     * session ids, a fresh query id (so the reply can be
     * matched to its search — the base sends a random UUID
     * the same way), the packed query text
     * "u|0|<text>" (in-progress and upcoming events, every
     * category — the base's `ViewerSession.searchEvents`
     * shape), flags DATE_EVENTS = 32 plus all maturities,
     * and query start 0 — the same builder the people and
     * group searches ride, only the flags and the packed
     * text differ. A blank text is a browse: the base
     * allows an empty text, so it packs as "u|0|" and
     * goes out like any search — a grid that requires a
     * query answers EVENTS_NO_QUERY, which the shell
     * surfaces as "NO QUERY" (M6 step 126), so a browse
     * the grid refuses is named, never silent. The reply
     * arrives as `Incoming.DirEventsReply` on the
     * [onEventSearchResults] listener; the caller owns
     * the match (the activity takes the reply's rows as
     * the grid ordered them, in the grid's order).
     * Returns the query id the search went out under, or
     * null — and sends nothing — when not CONNECTED or
     * with no circuit: a search before the movement
     * completes, or after a disconnect, has nowhere to go.
     */
    fun searchEventsByName(text: String): UUID? {
        val c = circuit ?: return null
        if (state != RegionConnectState.CONNECTED) return null
        val trimmed = text.trim()
        val queryId = UUID.randomUUID()
        c.send(
            Messages.dirFindQuery(
                agentId(), sessionId(), queryId, packEventSearchText(trimmed),
                DIR_FIND_FLAGS_EVENTS, 0,
            ),
        )
        return queryId
    }

    /**
     * Search the places directory for [text] (M6 place
     * search, step 119 — docs/M6-PLACE-SEARCH.md): a
     * reliable DirPlacesQuery (Low 33) carrying our agent +
     * session ids, a fresh query id (so the reply can be
     * matched to its search — the base sends a random UUID
     * the same way), the trimmed text, the base's
     * `searchPlaces` default flags (DWELL_SORT = 1024 plus
     * all maturities = 117441536), category ANY (-1, parcels
     * of every category), an empty SimName (queries by region
     * name are no longer supported in the official viewer),
     * and query start 0 — the base's `ViewerSession
     * .searchPlaces` shape, via the already-vendored
     * `dirPlacesQuery` builder (its body is field-for-field
     * the base's; only its default flags differ — the shell
     * passes the base's flags explicitly, so the default
     * never rides). A blank text is a browse: the base
     * allows an empty text, so it goes out like any search
     * — a grid that requires a query answers with a status
     * the shell already surfaces (M6 step 127),
     * SHORT_STRING reading "QUERY TOO SHORT", so a browse
     * the grid refuses is named, never silent. The reply
     * arrives as `Incoming.DirPlacesReply` on the
     * [onPlaceSearchResults] listener; the caller owns
     * the match (the activity takes the reply's rows as
     * the grid ordered them, in the grid's order).
     * Returns the query id the search went out under, or
     * null — and sends nothing — when not CONNECTED or
     * with no circuit: a search before the movement
     * completes, or after a disconnect, has nowhere to go.
     */
    fun searchPlacesByName(text: String): UUID? {
        val c = circuit ?: return null
        if (state != RegionConnectState.CONNECTED) return null
        val trimmed = text.trim()
        val queryId = UUID.randomUUID()
        c.send(
            Messages.dirPlacesQuery(
                agentId(), sessionId(), queryId, trimmed,
                DIR_FIND_FLAGS_PLACES.toLong(), PLACE_SEARCH_CATEGORY_ANY, "", 0,
            ),
        )
        return queryId
    }

    /**
     * Search the classifieds directory for [text] (M6
     * classifieds search, step 358 —
     * docs/M6-CLASSIFIEDS-SEARCH.md): a reliable
     * DirClassifiedQuery (Low 39) carrying our agent +
     * session ids, a fresh query id (so the reply can
     * be matched to its search), the trimmed text, the
     * vendored builder's flags and category named in
     * VrClassifiedSearch (0xE, every category), and
     * query start 0 — via the already-vendored
     * `dirClassifiedQuery` builder, passed explicitly
     * so no default rides silently. The reply arrives
     * as `Incoming.DirClassifiedReply` on the
     * [onClassifiedSearchResults] listener; the caller
     * owns the match (the activity takes the reply's
     * rows as the grid ordered them). Returns the query
     * id the search went out under, or null — and sends
     * nothing — when not CONNECTED, with no circuit, or
     * when the text is blank: a search before the
     * movement completes, or after a disconnect, has
     * nowhere to go, and no browse is claimed.
     */
    fun searchClassifiedsByText(text: String): UUID? {
        val c = circuit ?: return null
        if (state != RegionConnectState.CONNECTED) return null
        val trimmed = text.trim()
        if (trimmed.isBlank()) return null
        val queryId = UUID.randomUUID()
        c.send(
            Messages.dirClassifiedQuery(
                agentId(), sessionId(), queryId, trimmed,
                DIR_CLASSIFIED_QUERY_FLAGS, DIR_CLASSIFIED_QUERY_CATEGORY, 0,
            ),
        )
        return queryId
    }

    /**
     * Ask the dataserver for one classified's full
     * record by its id (M6 classified detail, step
     * 359 — docs/M6-CLASSIFIEDS-SEARCH.md): a
     * reliable ClassifiedInfoRequest (Low 43, the
     * vendored `classifiedInfoRequest` builder —
     * AgentData + the classified id), send-first.
     * The reply arrives as `Incoming
     * .ClassifiedInfoReply` on the
     * [onClassifiedInfo] listener; the caller owns
     * the match (the activity takes the record only
     * when its classified id is the one the ask went
     * out for). Returns false — and sends nothing —
     * when not CONNECTED or with no circuit: an ask
     * before the movement completes, or after a
     * disconnect, has nowhere to go.
     */
    fun requestClassifiedInfo(classifiedId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.classifiedInfoRequest(agentId(), sessionId(), classifiedId))
        return true
    }

    /**
     * Delete our own classified by its id (M6
     * classified delete, step 364 —
     * docs/M6-CLASSIFIEDS-SEARCH.md): a reliable
     * ClassifiedDelete (Low 46, the vendored
     * `classifiedDelete` builder — AgentData + the
     * classified id), send-first. The caller owns
     * the ownership proof (the activity arms only
     * when the record's creator is the wearer);
     * the grid arbitrates, so only the send is
     * claimed. Returns false — and sends nothing —
     * when not CONNECTED or with no circuit.
     */
    fun deleteClassified(classifiedId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.classifiedDelete(agentId(), sessionId(), classifiedId))
        return true
    }

    /**
     * Edit our own classified's name + description
     * (M6 classified edit, step 372 —
     * docs/M6-CLASSIFIED-EDIT.md): a reliable
     * ClassifiedInfoUpdate (the vendored
     * `classifiedInfoUpdate` builder), send-first.
     * The whole standing record echoes back
     * unchanged apart from [name] and [description]
     * — category, parcel, parent estate, snapshot,
     * global position, flags and the price for
     * listing exactly as the grid sent them, the
     * price echoed as-is, never a new price. The
     * caller owns the ownership proof (the activity
     * sends only when the record's creator is the
     * wearer, re-checked at the send tap); the grid
     * arbitrates, so only the send is claimed.
     * Returns false — and sends nothing — when not
     * CONNECTED or with no circuit.
     */
    fun updateClassified(
        detail: AvatarClassifiedDetail,
        name: String,
        description: String,
    ): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.classifiedInfoUpdate(
                agentId(), sessionId(), detail.classifiedId,
                category = detail.category.toLong(),
                name = name,
                desc = description,
                parcelId = detail.parcelId,
                parentEstate = detail.parentEstate,
                snapshotId = detail.snapshotId,
                posGlobalX = detail.posGlobalX,
                posGlobalY = detail.posGlobalY,
                posGlobalZ = detail.posGlobalZ,
                classifiedFlags = detail.flags,
                priceForListing = detail.priceForListing,
            ),
        )
        return true
    }

    /**
     * Ask the dataserver for one parcel's info by its id (M6,
     * step 120 — docs/M6-PLACE-TELEPORT.md): a reliable
     * ParcelInfoRequest (Low 54, the trunk's `parcelInfoRequest`
     * builder — AgentData + the parcel id, 48 body bytes), the
     * template's shape. The reply arrives as `Incoming
     * .ParcelInfoReply` on the [onParcelInfo] listener; the
     * caller owns the match (the activity takes the reply's
     * global position only when its ParcelID is the parcel the
     * ask went out for). Returns false — and sends nothing —
     * when not CONNECTED or with no circuit: an ask before the
     * movement completes, or after a disconnect, has nowhere
     * to go.
     */
    fun requestParcelInfo(parcelId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.parcelInfoRequest(agentId(), sessionId(), parcelId))
        return true
    }

    /**
     * Ask the dataserver for one event's info by its id (M6,
     * step 121 — docs/M6-EVENT-TELEPORT.md): a reliable
     * EventInfoRequest (Low 179, the trunk's `eventInfoRequest`
     * builder — AgentData + the event id as a U32, 36 body
     * bytes), the template's shape. The reply arrives as
     * `Incoming.EventInfoReply` on the [onEventInfo] listener;
     * the caller owns the match (the activity takes the reply's
     * global position only when its EventID is the event the
     * ask went out for). Returns false — and sends nothing —
     * when not CONNECTED or with no circuit: an ask before the
     * movement completes, or after a disconnect, has nowhere
     * to go.
     */
    fun requestEventInfo(eventId: Long): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.eventInfoRequest(agentId(), sessionId(), eventId))
        return true
    }

    /**
     * Post a notice to a group (M6, step 61 —
     * docs/M6-GROUP-NOTICE-SEND.md): the base's
     * `ViewerSession.sendGroupNotice` shape, field-for-field
     * — a reliable ImprovedInstantMessage to the group with
     * dialog 32, the text packed as `subject + "|" + body`
     * (both halves trimmed), the session id the zero UUID,
     * and an empty bucket when no attachment rides it. With
     * one (M6, step 62 — docs/M6-GROUP-NOTICE-ATTACH.md),
     * the bucket is the base's `{item_id, owner_id}` LLSD
     * ([noticeAttachmentBucket], our agent id as the owner)
     * — the same message, the same dialog, only the bucket
     * changes. The trunk's `instantMessage` builder already
     * carries the shape byte-identically (step 58 rides it
     * for dialogs 33/34), so no SEAM entry is owed. The
     * caller owns the draft and the confirmation (the grid's
     * dialog-32 push — or the list re-fetch after the send —
     * is what proves the notice landed; a send with nowhere
     * to go proves nothing). Returns false — and sends
     * nothing — when not CONNECTED, with no circuit, or when
     * the subject or the body is blank: a blank half would
     * pack a notice that reads as empty, and the base trims
     * both halves before packing, so whitespace-only is blank.
     */
    fun sendGroupNotice(
        groupId: UUID,
        subject: String,
        body: String,
        fromName: String,
        attachmentItemId: UUID? = null,
    ): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (subject.isBlank() || body.isBlank()) return false
        val bucket = if (attachmentItemId != null) {
            noticeAttachmentBucket(attachmentItemId, agentId())
        } else {
            ByteArray(0)
        }
        c.send(
            Messages.instantMessage(
                agentId(), sessionId(), fromName, groupId,
                noticeSendText(subject, body),
                dialog = ImDialog.GROUP_NOTICE,
                sessionIdForIm = UUID(0, 0),
                binaryBucket = bucket,
            ),
        )
        return true
    }

    /**
     * Answer one group notice's inventory attachment (M6,
     * step 58 — docs/M6-NOTICE-ATTACHMENT.md): a reliable
     * ImprovedInstantMessage to the notice's group on the
     * notice's id — dialog 33 with the destination folder's
     * id in the bucket on accept, 34 with an empty bucket on
     * decline — the base's `respondToGroupNoticeAttachment`
     * shape (U-24), via [NoticeAttachmentSend]. The caller
     * owns the answer state (the activity marks the entry
     * only after this returns true, so a failed send never
     * reads as answered) and the destination (resolved
     * through `noticeAttachmentDestination`; null on decline,
     * when the bucket stays empty — a null destination on
     * accept answers nothing, because the bucket would be
     * invented). Returns false — and sends nothing — when
     * not CONNECTED or with no circuit: an answer before
     * the movement completes, or after a disconnect, has
     * nowhere to go.
     */
    fun answerNoticeAttachment(
        notice: GroupNoticeEntry,
        accept: Boolean,
        destinationFolderId: UUID?,
        fromName: String,
    ): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (accept && destinationFolderId == null) return false
        c.send(NoticeAttachmentSend(notice, accept, destinationFolderId).toOutgoing(agentId(), sessionId(), fromName))
        return true
    }

    /**
     * Ask the dataserver for the wearer's L$ balance (M6
     * balance, step 48 — docs/M6-BALANCE.md): a reliable
     * MoneyBalanceRequest (Low 313) carrying our agent +
     * session ids and the zero UUID — the trunk's builder,
     * byte-identical to linkpoint-base's. The reply arrives
     * as `Incoming.MoneyBalance` on the [onMoneyBalance]
     * listener — the caller owns the record (the activity
     * keeps the balance until a successful reply replaces
     * it). Returns false — and sends nothing — when not
     * CONNECTED or with no circuit: a request before the
     * movement completes, or after a disconnect, has nowhere
     * to go. The connect itself calls this once per connect
     * (the flat viewer's rule — a re-enter re-requests), so
     * the public method is the manual refresh, the base's
     * `refreshBalance()`.
     */
    fun requestMoneyBalance(): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.moneyBalanceRequest(agentId(), sessionId()))
        return true
    }

    /**
     * Pay [amount] L$ to the resident [toId] as a gift (M6
     * pay, step 49 — docs/M6-PAY.md): a reliable
     * MoneyTransferRequest (Low 311) carrying
     * TRANS_GIFT (5001) — the base's
     * `ViewerSession.payResident`, which is
     * `transferMoney` with the gift type and no flags.
     * The trunk's builder carries the flags byte as 0
     * (TransactionFlags.NONE, the base's value for a
     * resident gift) and sanitizes the description, so
     * the bytes are the base's for an empty description.
     * The request is sent exactly once, never retried —
     * the base's money-safety contract: a retry cannot
     * tell a lost request from a lost confirmation, and
     * guessing wrong pays twice. The confirmation arrives
     * asynchronously as a MoneyBalanceReply carrying a
     * TransactionInfo block, on the [onMoneyBalance]
     * listener (the activity's pending-payment match).
     * Returns false — and sends nothing — when not
     * CONNECTED, with no circuit, when [amount] is not
     * positive, or when [toId] is the null id: the base's
     * `transferMoney` throws before a byte is sent for
     * those, and this shell answers false the same way.
     * Paying ourselves is NOT refused here — the base
     * allows it (the protocol allows it and the grid just
     * moves the money back) — the self-refusal lives in
     * the UI validation ([validatePayAmount]), never on
     * the wire. The caller owns the payment state (the
     * activity records the pending payment only after
     * this returns true, so a failed send never reads as
     * paid).
     */
    fun payResident(toId: UUID, amount: Int, description: String = ""): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (amount <= 0 || toId == UUID(0, 0)) return false
        c.send(
            Messages.moneyTransferRequest(
                agentId(), sessionId(), toId, amount,
                PaymentValidator.TRANS_GIFT, 0, description,
            ),
        )
        return true
    }

    /**
     * Pay [amount] L$ to the group [groupId] as a gift (M6
     * pay, step 59 — docs/M6-PAY-GROUP.md): the same
     * reliable MoneyTransferRequest (Low 311) carrying
     * TRANS_GIFT (5001) as [payResident], differing only
     * by the DEST_GROUP flag bit (2) — the base's
     * `ViewerSession.payGroup`, which is `transferMoney`
     * with the gift type and the DEST_GROUP flag. The
     * trunk's builder carries the flags byte (default 0,
     * the resident gift) — this call passes 2, so the
     * bytes are the base's for an empty description. The
     * same guards as [payResident] (not CONNECTED, no
     * circuit, non-positive amount, null destination —
     * false, sending nothing) and the same send-once
     * rule: the confirmation arrives asynchronously as a
     * MoneyBalanceReply carrying a TransactionInfo block,
     * on the [onMoneyBalance] listener (the activity's
     * pending-payment match, which carries the group
     * shape). The caller owns the payment state (the
     * activity records the pending payment only after
     * this returns true, so a failed send never reads as
     * paid).
     */
    fun payGroup(groupId: UUID, amount: Int, description: String = ""): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (amount <= 0 || groupId == UUID(0, 0)) return false
        c.send(
            Messages.moneyTransferRequest(
                agentId(), sessionId(), groupId, amount,
                PaymentValidator.TRANS_GIFT, TRANSACTION_FLAGS_DEST_GROUP, description,
            ),
        )
        return true
    }

    /**
     * Pay [amount] L$ to the object [objectId] (M6 object
     * pay, step 109 — docs/M6-OBJECT-PAY.md): a reliable
     * MoneyTransferRequest (Low 311) carrying
     * TRANS_PAY_OBJECT (5008) with flags 0 and the
     * description the root object's name — the base's
     * `ViewerSession.payObject`, verified against the
     * official viewer's llfloaterpay.cpp `give()`
     * (destination the object's UUID, type
     * TRANS_PAY_OBJECT, description the root object's
     * name). The same guards as [payResident] (not
     * CONNECTED, no circuit, non-positive amount, zero
     * destination — false, sending nothing) and the same
     * send-once rule: the confirmation arrives
     * asynchronously as a MoneyBalanceReply carrying a
     * TransactionInfo block, on the [onMoneyBalance]
     * listener (the activity's pending-object-payment
     * match — type 5008, source ourselves, destination
     * the object id, amount the sent amount). The caller
     * owns the payment state (the activity records the
     * pending object payment only after this returns true,
     * so a failed send never reads as paid).
     */
    fun payObject(objectId: UUID, amount: Int, objectName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (amount <= 0 || objectId == UUID(0, 0)) return false
        c.send(
            Messages.moneyTransferRequest(
                agentId(), sessionId(), objectId, amount,
                PaymentValidator.TRANS_PAY_OBJECT, 0, objectName,
            ),
        )
        return true
    }

    /**
     * Buy the object at [localId] for [salePrice] L$ (M6
     * object buy, step 95 — docs/M6-OBJECT-BUY.md): a
     * reliable ObjectBuy (Low 102) carrying our agent +
     * session ids, the active group id ([groupId], the
     * zero UUID when no group is active) and the
     * inventory root folder id ([categoryId], the zero
     * UUID when the inventory never loaded) — Lumiya's
     * `BuyObject` fills both the same way — then one
     * ObjectData block: the local id, the sale type and
     * the price. The trunk's builder is verified
     * field-for-field against Lumiya's `ObjectBuy.java`
     * PackPayload this step (AgentData AgentID /
     * SessionID / GroupID / CategoryID, count 1,
     * ObjectLocalID / SaleType / SalePrice — 74 body
     * bytes), so no SEAM entry is owed. The request is
     * sent exactly once, never retried — the base's
     * money-safety contract: a retry cannot tell a lost
     * request from a lost confirmation, and guessing
     * wrong pays twice. The confirmation arrives
     * asynchronously as a MoneyBalanceReply carrying a
     * TransactionInfo block, on the [onMoneyBalance]
     * listener (the activity's pending-buy match — type
     * OBJECT_SALE 5000, source ourselves, destination
     * the owner, amount the price). Returns false — and
     * sends nothing — when not CONNECTED, with no
     * circuit, or when [salePrice] is negative: a L$ 0
     * price is a free object and sends (ObjectBuy is
     * not a MoneyTransferRequest, so the transfer rule
     * that refuses a zero amount does not apply). The
     * caller owns the purchase state (the activity
     * records the pending buy only after this returns
     * true, so a failed send never reads as bought, and
     * resolves the local id fresh from the live snapshot
     * before calling — a tap's local id goes stale on a
     * region crossing).
     */
    fun buyObject(
        localId: Long,
        saleType: Int,
        salePrice: Int,
        groupId: UUID,
        categoryId: UUID,
    ): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (salePrice < 0) return false
        c.send(
            Messages.objectBuy(
                agentId(), sessionId(), localId, saleType, salePrice,
                categoryId = categoryId, groupId = groupId,
            ),
        )
        return true
    }

    /**
     * Take an object into our own inventory (M6 step 167 —
     * docs/M6-OBJECT-TAKE.md): a reliable DeRezObject
     * (Low 291) with destination 4 (Take to Inventory —
     * Lumiya's DRD_TAKE_INTO_AGENT_INVENTORY, verified
     * field-for-field against Lumiya's `SLAgentCircuit
     * .DerezObject`: the active group id, the zero-UUID
     * destination folder, a fresh random transaction id,
     * PacketCount 1, PacketNumber 0, one ObjectData block
     * carrying the object's LOCAL id). The caller owns
     * the take state (the activity records the pending
     * take only after this returns true, so a failed send
     * never reads as taken, and resolves the local id
     * fresh from the live snapshot before calling — a
     * tap's local id goes stale on a region crossing).
     * Returns false — and sends nothing — when not
     * CONNECTED or with no circuit.
     */
    fun takeObject(localId: Long, groupId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.deRezObject(
                agentId(), sessionId(), listOf(localId),
                destination = TAKE_DESTINATION, groupId = groupId,
            ),
        )
        return true
    }

    /**
     * Take a copy of an object into our own inventory (M6
     * step 168 — docs/M6-OBJECT-TAKE-COPY.md): a reliable
     * DeRezObject (Low 291) with destination 1 (Acquire to
     * Inventory — Lumiya's DRD_ACQUIRE_TO_AGENT_INVENTORY,
     * the destination its TakeCopy action sends, verified
     * against Lumiya's `ObjectDerezDialog$DerezAction` this
     * step: the active group id, the zero-UUID destination
     * folder, a fresh random transaction id, PacketCount 1,
     * PacketNumber 0, one ObjectData block carrying the
     * object's LOCAL id). The grid copies the object into
     * our inventory and leaves the original standing, so
     * there is no snapshot drop to confirm on — the caller
     * owns the take-copy state the take's way (the activity
     * resolves the local id fresh from the live snapshot
     * before calling — a tap's local id goes stale on a
     * region crossing). Returns false — and sends nothing
     * — when not CONNECTED or with no circuit.
     */
    fun takeCopyObject(localId: Long, groupId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.deRezObject(
                agentId(), sessionId(), listOf(localId),
                destination = TAKE_COPY_DESTINATION, groupId = groupId,
            ),
        )
        return true
    }

    /**
     * Delete an object into the trash (M6 step 169 —
     * docs/M6-OBJECT-DELETE.md): a reliable DeRezObject
     * (Low 291) with destination 6 (Trash — Lumiya's
     * DRD_TRASH, the destination its Delete action sends,
     * verified against Lumiya's
     * `ObjectDerezDialog$DerezAction` this step: the
     * active group id, the zero-UUID destination folder,
     * a fresh random transaction id, PacketCount 1,
     * PacketNumber 0, one ObjectData block carrying the
     * object's LOCAL id). The caller owns the delete state
     * the take's way (the activity records the pending
     * delete only after this returns true, so a failed
     * send never reads as deleted, and resolves the local
     * id fresh from the live snapshot before calling — a
     * tap's local id goes stale on a region crossing).
     * Returns false — and sends nothing — when not
     * CONNECTED or with no circuit.
     */
    fun deleteObject(localId: Long, groupId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.deRezObject(
                agentId(), sessionId(), listOf(localId),
                destination = DELETE_DESTINATION, groupId = groupId,
            ),
        )
        return true
    }

    /**
     * Return an object to its owner (M6 step 170 —
     * docs/M6-OBJECT-RETURN.md): a reliable DeRezObject
     * (Low 291) with destination 9 (Return to Owner —
     * Lumiya's DRD_RETURN_TO_OWNER, the destination its
     * `EDeRezDestination` enum carries — verified against
     * the enum this step; Lumiya's derez dialog carries
     * no Return action, so the dialog cannot pin it: the
     * active group id, the zero-UUID destination folder,
     * a fresh random transaction id, PacketCount 1,
     * PacketNumber 0, one ObjectData block carrying the
     * object's LOCAL id). The caller owns the return state
     * the take's way (the activity records the pending
     * return only after this returns true, so a failed
     * send never reads as returned, and resolves the local
     * id fresh from the live snapshot before calling — a
     * tap's local id goes stale on a region crossing).
     * Returns false — and sends nothing — when not
     * CONNECTED or with no circuit.
     */
    fun returnObject(localId: Long, groupId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.deRezObject(
                agentId(), sessionId(), listOf(localId),
                destination = RETURN_DESTINATION, groupId = groupId,
            ),
        )
        return true
    }

    /**
     * Duplicate an object in-world (M6 step 366 —
     * docs/M6-OBJECT-DUPLICATE.md): a reliable
     * ObjectDuplicate (Low 90) carrying the
     * object's LOCAL id, the active group id, and
     * [DUPLICATE_OFFSET] — one metre east of the
     * original, the offset the arm line named
     * before the confirm. The trunk builder sat
     * vendored with no caller in this shell, the
     * trunk or base until this step. The caller
     * proves ownership before arming and again at
     * confirm, and resolves the local id fresh
     * from the live snapshot — a tap's local id
     * goes stale on a region crossing. What the
     * grid copies is the grid's word (copy
     * permission and parcel rights are its to
     * enforce); nothing here claims a copy stands
     * afterwards, and no local echo is drawn — the
     * copy arrives as a new snapshot object.
     * Returns false — and sends nothing — when not
     * CONNECTED or with no circuit.
     */
    fun duplicateObject(localId: Long, groupId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.objectDuplicate(
                agentId(), sessionId(), listOf(localId),
                DUPLICATE_OFFSET, groupId = groupId,
            ),
        )
        return true
    }

    /**
     * Rename an object (M6 step 367 —
     * docs/M6-OBJECT-RENAME.md): a reliable
     * ObjectName (Low 107) carrying the object's
     * LOCAL id and the new [name] (trimmed and
     * capped by the caller; the builder caps at
     * 63 again). The trunk builder sat vendored
     * with no caller in this shell until this
     * step. The caller proves ownership before
     * arming and again at confirm, and resolves
     * the local id fresh from the live snapshot
     * — a tap's local id goes stale on a region
     * crossing. Whether the name changes is the
     * grid's word (modify permission is its to
     * enforce); nothing here claims the object
     * stands renamed afterwards, and no local
     * echo rewrites the inspector's NAME row —
     * REFRESH re-asks the truth. Returns false —
     * and sends nothing — when not CONNECTED or
     * with no circuit.
     */
    fun renameObject(localId: Long, name: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.objectName(agentId(), sessionId(), localId, name))
        return true
    }

    /**
     * Edit an object's description (M6 step 368 —
     * docs/M6-OBJECT-DESCRIPTION-EDIT.md): a
     * reliable ObjectDescription (Low 108)
     * carrying the object's LOCAL id and the new
     * [description] (trimmed and capped by the
     * caller; the builder caps at 127 again; an
     * empty description clears, a state the panel
     * already draws). The trunk builder sat
     * vendored with no caller in this shell until
     * this step. The caller proves ownership
     * before arming and again at confirm, and
     * resolves the local id fresh from the live
     * snapshot — a tap's local id goes stale on a
     * region crossing. Whether the description
     * changes is the grid's word (modify
     * permission is its to enforce); nothing here
     * claims it stands afterwards, and no local
     * echo rewrites the inspector's DESCRIPTION
     * rows — REFRESH re-asks the truth. Returns
     * false — and sends nothing — when not
     * CONNECTED or with no circuit.
     */
    fun setObjectDescription(localId: Long, description: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.objectDescription(agentId(), sessionId(), localId, description))
        return true
    }

    /**
     * Delink a linked object (M6 step 370 —
     * docs/M6-OBJECT-DELINK.md): a reliable
     * ObjectDelink (Low 116) carrying every
     * linkset member's LOCAL id, root first.
     * The trunk builder sat vendored with no
     * caller in this shell until this step. The
     * caller proves ownership and linkedness
     * before arming and again at confirm, and
     * resolves the ids fresh from the live
     * snapshot — a tap's local ids go stale on
     * a region crossing. Whether the prims
     * unlink is the grid's word (modify
     * permission is its to enforce); nothing
     * here claims they stand unlinked
     * afterwards, and no local echo splits the
     * snapshot — the prims arrive as separate
     * objects. Returns false — and sends
     * nothing — when not CONNECTED, with no
     * circuit, or outside 2..255 ids (the
     * builder's u8 count; one prim is not a
     * linkset).
     */
    fun delinkObject(localIds: List<Long>): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (localIds.size !in 2..255) return false
        c.send(Messages.objectDelink(agentId(), sessionId(), localIds))
        return true
    }

    /**
     * Mute one object on the grid (M6 step 35 —
     * docs/M6-MUTE.md): a reliable UpdateMuteListEntry
     * (Low 263) with muteType 2 (object — the trunk
     * builder's table), carrying the object's id + name
     * as the grid sent it. The simulator keeps the
     * record, so the mute stands on the flat viewer too
     * and across logins; the shell's local set
     * ([VrMute]) is what suppresses the dialogs and
     * questions in VR this login. Returns false — and
     * sends nothing — when not CONNECTED or with no
     * circuit. The caller owns the local record (the
     * activity mutes locally even when this returns
     * false — the suppression is local and immediate —
     * and the view's status names the unsynced mute).
     */
    fun muteObject(objectId: UUID, objectName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.updateMuteListEntry(
                agentId(), sessionId(), objectId, objectName,
                muteType = MUTE_TYPE_OBJECT,
            ),
        )
        return true
    }

    /**
     * Unmute one object on the grid (M6 step 37 —
     * docs/M6-MUTE-LIST.md): a reliable
     * RemoveMuteListEntry (Low 264) carrying the
     * object's id + the best-known name ("" when the
     * shell never learned one — the id is the key,
     * never an invented name). The simulator drops the
     * record, so the unmute stands on the flat viewer
     * too and across logins. Returns false — and sends
     * nothing — when not CONNECTED or with no circuit.
     * The caller owns the local record — and unlike a
     * mute, the local unmute waits for this send: a
     * failed send keeps the mute, because the grid
     * would re-seed it on the next login anyway and a
     * mute that silently returns reads as broken.
     */
    fun unmuteObject(objectId: UUID, objectName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.removeMuteListEntry(
                agentId(), sessionId(), objectId, objectName,
            ),
        )
        return true
    }

    /**
     * Mute one resident on the grid (M6 step 53 —
     * docs/M6-MUTE-RESIDENT.md): a reliable
     * UpdateMuteListEntry (Low 263) with muteType 1
     * (resident — the trunk builder's table),
     * carrying the resident's id + name as the grid
     * sent it. The simulator keeps the record, so the
     * mute stands on the flat viewer too and across
     * logins; the shell's local set ([VrMute]) is what
     * suppresses the resident's arrivals in VR this
     * login. Returns false — and sends nothing — when
     * not CONNECTED or with no circuit. The caller
     * owns the local record (the activity mutes
     * locally even when this returns false — the
     * suppression is local and immediate — and the
     * view's status names the unsynced mute).
     */
    fun muteResident(residentId: UUID, residentName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.updateMuteListEntry(
                agentId(), sessionId(), residentId, residentName,
                muteType = MUTE_TYPE_RESIDENT,
            ),
        )
        return true
    }

    /**
     * Unmute one resident on the grid (M6 step 53 —
     * docs/M6-MUTE-RESIDENT.md): a reliable
     * RemoveMuteListEntry (Low 264) carrying the
     * resident's id + the best-known name ("" when the
     * shell never learned one — the id is the key,
     * never an invented name). The simulator drops the
     * record, so the unmute stands on the flat viewer
     * too and across logins. Returns false — and sends
     * nothing — when not CONNECTED or with no circuit.
     * The caller owns the local record — and unlike a
     * mute, the local unmute waits for this send: a
     * failed send keeps the mute, because the grid
     * would re-seed it on the next login anyway and a
     * mute that silently returns reads as broken.
     */
    fun unmuteResident(residentId: UUID, residentName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.removeMuteListEntry(
                agentId(), sessionId(), residentId, residentName,
            ),
        )
        return true
    }

    /**
     * Mute one group on the grid (M6 step 63 —
     * docs/M6-MUTE-GROUP.md): a reliable
     * UpdateMuteListEntry (Low 263) with muteType 3
     * (group — the trunk builder's table),
     * carrying the group's id + name as the grid
     * sent it. The simulator keeps the record, so the
     * mute stands on the flat viewer too and across
     * logins; the shell's local set ([VrMute]) is what
     * suppresses the group's lines and notices in VR
     * this login. Returns false — and sends nothing —
     * when not CONNECTED or with no circuit. The caller
     * owns the local record (the activity mutes
     * locally even when this returns false — the
     * suppression is local and immediate — and the
     * view's status names the unsynced mute).
     */
    fun muteGroup(groupId: UUID, groupName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.updateMuteListEntry(
                agentId(), sessionId(), groupId, groupName,
                muteType = MUTE_TYPE_GROUP,
            ),
        )
        return true
    }

    /**
     * Unmute one group on the grid (M6 step 63 —
     * docs/M6-MUTE-GROUP.md): a reliable
     * RemoveMuteListEntry (Low 264) carrying the
     * group's id + the best-known name ("" when the
     * shell never learned one — the id is the key,
     * never an invented name). The simulator drops the
     * record, so the unmute stands on the flat viewer
     * too and across logins. Returns false — and sends
     * nothing — when not CONNECTED or with no circuit.
     * The caller owns the local record — and unlike a
     * mute, the local unmute waits for this send: a
     * failed send keeps the mute, because the grid
     * would re-seed it on the next login anyway and a
     * mute that silently returns reads as broken.
     */
    fun unmuteGroup(groupId: UUID, groupName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.removeMuteListEntry(
                agentId(), sessionId(), groupId, groupName,
            ),
        )
        return true
    }

    /**
     * Delete one inventory item on the grid (M6 step 38 —
     * docs/M6-INVENTORY.md): a reliable
     * RemoveInventoryItem (Low 270) carrying the item's id
     * — the flat viewer's own delete route (the base's
     * `UdpInventoryDataSource.deleteItem` sends exactly
     * this message), so the delete stands on the flat
     * viewer too and across logins. Returns false — and
     * sends nothing — when not CONNECTED or with no
     * circuit. The caller owns the local record — and
     * unlike a mute, the local delete waits for this send:
     * a failed send keeps the item, because the grid
     * would still hold it and a row that silently returns
     * reads as broken.
     */
    fun removeInventoryItem(itemId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.removeInventoryItem(agentId(), sessionId(), itemId))
        return true
    }

    /**
     * Delete one inventory folder on the grid (M6 step 347
     * — docs/M6-INVENTORY.md): a reliable
     * RemoveInventoryFolder (Low 276) carrying the folder's
     * id — the trunk builder, unused by this shell until
     * this step, the folder mirror of the item delete's
     * direct RemoveInventoryItem — so the delete stands on
     * the flat viewer too and across logins. The name never
     * rides the message: the delete is by id, so a rename
     * between the two taps cannot delete the wrong folder.
     * What the grid does with the folder's contents is the
     * grid's word; nothing here claims they are preserved
     * or trashed. Returns false — and sends nothing — when
     * not CONNECTED or with no circuit. The caller owns the
     * local record — and like an item delete, the local
     * drop waits for this send: a failed send keeps the
     * folder, because the grid would still hold it and a
     * row that silently returns reads as broken.
     */
    fun removeInventoryFolder(folderId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.removeInventoryFolder(agentId(), sessionId(), folderId))
        return true
    }

    /**
     * Empty the trash on the grid (M6 step 365 —
     * docs/M6-INVENTORY.md): a reliable
     * PurgeInventoryDescendents (Low 285) carrying
     * the trash folder's id — the trunk builder,
     * unused by this shell until this step, the
     * flat viewer's Empty Trash. The caller proves
     * the id is the skeleton's trash folder before
     * arming; this send trusts that proof the way
     * the folder delete trusts its protected-folder
     * check. What the grid drops is the grid's
     * word; nothing here claims the trash is empty
     * afterwards. Returns false — and sends
     * nothing — when not CONNECTED or with no
     * circuit. The caller owns the local record:
     * no optimistic clear, a re-fetch after a
     * successful send is the truth.
     */
    fun emptyTrash(trashFolderId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.purgeInventoryDescendents(agentId(), sessionId(), trashFolderId))
        return true
    }

    /**
     * Move one inventory item to another folder on the grid
     * (M6 step 40 — docs/M6-INVENTORY.md): a reliable
     * MoveInventoryItem (Low 268) carrying the item's id
     * and the destination folder's id — the flat viewer's
     * own move route (the base's
     * `UdpInventoryDataSource.moveItem` sends exactly this
     * message, and the flat viewer's `InventoryRepository`
     * falls back to it whenever the AIS capability is
     * absent), so the move stands on the flat viewer too
     * and across logins. The name never rides the message:
     * the move keeps the item's name, so a rename between
     * the pick and the tap cannot move the wrong item.
     * Returns false — and sends nothing — when not
     * CONNECTED or with no circuit. The caller owns the
     * local record — and like a delete, the local move
     * waits for this send: a failed send keeps the item
     * where it was, because the grid would still hold it
     * there and a row that silently returns reads as
     * broken.
     */
    fun moveInventoryItem(itemId: UUID, folderId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.moveInventoryItem(agentId(), sessionId(), itemId, folderId))
        return true
    }

    /**
     * Move one inventory folder under a new parent on the
     * grid (M6 step 346 — docs/M6-INVENTORY.md): a
     * reliable MoveInventoryFolder (Low 275) carrying the
     * folder's id and the new parent's id — the trunk
     * builder, unused by this shell until this step — so
     * the move stands on the flat viewer too and across
     * logins. The name never rides the message: the move
     * keeps the folder's name, so a rename between the
     * pick and the tap cannot move the wrong folder.
     * Returns false — and sends nothing — when not
     * CONNECTED or with no circuit. The caller owns the
     * local record — and like an item move, the local
     * move waits for this send: a failed send keeps the
     * folder where it was, because the grid would still
     * hold it there and a row that silently returns reads
     * as broken.
     */
    fun moveInventoryFolder(folderId: UUID, newParentId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.moveInventoryFolder(agentId(), sessionId(), folderId, newParentId))
        return true
    }

    /**
     * Copy one inventory item into another folder on the grid
     * (M6 step 44 — docs/M6-INVENTORY.md): a reliable
     * CopyInventoryItem (Low 269) carrying the item's id and
     * the destination folder's id — the flat viewer's own copy
     * route (the base's `UdpInventoryDataSource.copyItem`
     * sends exactly this message, and the flat viewer's
     * `InventoryRepository` always copies over UDP), so the
     * copy stands on the flat viewer too and across logins.
     * The old agent id is our own (only our own items are
     * ever copied) and the new name is empty, so the copy
     * keeps the item's name. Returns false — and sends
     * nothing — when not CONNECTED or with no circuit. The
     * caller owns the local record — and unlike a move, the
     * local record takes no echo here: the copy's new id
     * comes from the grid, so the caller re-fetches the
     * destination folder after a successful send instead
     * of inventing an id.
     */
    fun copyInventoryItem(itemId: UUID, folderId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.copyInventoryItem(agentId(), sessionId(), agentId(), itemId, folderId))
        return true
    }

    /**
     * Create a link to an inventory item or folder in
     * another folder on the grid (M6 step 348 —
     * docs/M6-INVENTORY.md): a reliable LinkInventoryItem
     * (Low 429) carrying the destination folder's id, the
     * target's id, and the link shape the base's
     * `ViewerSession.createInventoryLink` agrees on — an
     * item target links with asset type 24 and the
     * target's own inventory type, a folder target with
     * asset type 25 and inventory type 8 — plus the
     * target's name and description, so the link reads as
     * what it points at. The base sends exactly this
     * message over UDP whenever the AIS capability is
     * absent (`UdpInventoryDataSource.createLink`), so the
     * link stands on the flat viewer too and across
     * logins. Returns false — and sends nothing — when
     * not CONNECTED or with no circuit. The caller owns
     * the local record — and like a copy, the local
     * record takes no echo here: the link's new id comes
     * from the grid, so the caller re-fetches the
     * destination folder after a successful send instead
     * of inventing an id.
     */
    fun createInventoryLink(
        destinationFolderId: UUID,
        targetId: UUID,
        isFolderTarget: Boolean,
        targetInvType: Int,
        name: String,
        description: String,
    ): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.linkInventoryItem(
                agentId(), sessionId(), destinationFolderId, targetId,
                if (isFolderTarget) 25 else 24,
                if (isFolderTarget) 8 else targetInvType,
                name, description,
            ),
        )
        return true
    }

    /**
     * Give one inventory item to another resident on the
     * grid (M6 step 45 — docs/M6-INVENTORY.md): a reliable
     * ImprovedInstantMessage, dialog 4
     * (`ImDialog.INVENTORY_OFFERED`), to the recipient,
     * carrying the item's name as the text and `[S8
     * assetType][UUID itemId]` as the binary bucket — the
     * grid's own inventory-offer shape, the same bucket
     * the incoming-offer log parses, so the recipient's
     * viewer shows the gift exactly like one sent from the
     * flat viewer. The session id is the deterministic
     * `imSessionId(agentId, toId)` the builder supplies —
     * the same session the recipient's answer rides back
     * on. Returns false — and sends nothing — when not
     * CONNECTED or with no circuit. The caller owns the
     * local record — and like a copy, the local record
     * takes no echo here: the offer is an offer, the grid
     * decides the transfer, and a copyable item stays
     * while a no-copy one leaves — so the caller
     * re-fetches the item's folder after a successful send
     * instead of guessing which.
     */
    fun giveInventoryItem(item: InventoryItem, toId: UUID, fromName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(InventoryGiveSend(item, toId).toOutgoing(agentId(), sessionId(), fromName))
        return true
    }

    /**
     * Rename one inventory item on the grid (M6 step 41 —
     * docs/M6-INVENTORY.md): a reliable UpdateInventoryItem
     * (Low 266) carrying the item's full record with the new
     * name — the flat viewer's own rename route (the base's
     * `UdpInventoryDataSource.updateItem` sends exactly this
     * message, and the flat viewer's `InventoryRepository`
     * falls back to it whenever the AIS capability is absent),
     * so the rename stands on the flat viewer too and across
     * logins. Only a fetched item can be renamed this way:
     * the update writes the whole record, so the caller must
     * pass the item as the fetch carried it (permissions,
     * sale info, creation date — the fetch keeps them all, so
     * the write returns them unchanged); an item that was
     * never fetched has no honest packet — the base throws
     * instead of inventing one — and the activity only offers
     * rename on rows it shows, which are fetched. The shell
     * has no AIS3 client, so this is UDP-only; the base
     * would try the AIS3 PATCH first. Returns false — and
     * sends nothing — when not CONNECTED or with no circuit.
     * The caller owns the local record — and like a delete,
     * the local rename waits for this send: a failed send
     * keeps the old name, because the grid would still hold
     * it and a row that silently returns reads as broken.
     */
    fun renameInventoryItem(item: InventoryItem, newName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.updateInventoryItem(agentId(), sessionId(), listOf(item.copy(name = newName))))
        return true
    }

    /**
     * Rename one inventory folder on the grid (M6 step 43 —
     * docs/M6-INVENTORY.md): a reliable UpdateInventoryFolder
     * (Low 274) carrying the folder's id, its parent id, its
     * type and the new name — the flat viewer's own
     * folder-rename route (the base's
     * `UdpInventoryDataSource` sends exactly this message,
     * and the flat viewer's `InventoryRepository` falls back
     * to it whenever the AIS capability is absent), so the
     * folder stands renamed on the flat viewer too and across
     * logins. The write carries the folder's own type and
     * parent back unchanged — only the name moves — and a
     * folder with no parent on record sends the zero UUID,
     * which the grid reads as no parent. Returns false — and
     * sends nothing — when not CONNECTED or with no circuit.
     * The caller owns the local record — and like an item
     * rename, the local rename waits for this send: a failed
     * send keeps the old name, because the grid would still
     * hold it and a row that silently returns reads as broken.
     */
    fun renameInventoryFolder(folder: InventoryFolder, newName: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.updateInventoryFolder(
                agentId(), sessionId(), folder.id,
                folder.parentId ?: UUID(0, 0), newName, folder.typeDefault,
            ),
        )
        return true
    }

    /**
     * Create one inventory folder on the grid (M6 step 42 —
     * docs/M6-INVENTORY.md): a reliable CreateInventoryFolder
     * (Low 273) carrying the client-generated folder id, the
     * parent folder's id and the name, type -1 (no system
     * type) — the flat viewer's own create route (the base's
     * `UdpInventoryDataSource.createFolder` sends exactly
     * this message, and the flat viewer's
     * `InventoryRepository` falls back to it whenever the AIS
     * capability is absent), so the folder stands on the flat
     * viewer too and across logins. The id is generated by the
     * caller: the UDP path's contract is a client-generated id
     * (AIS3 assigns ids server-side instead, and the shell has
     * no AIS3 client), so the same id rides the packet and the
     * local echo. Returns false — and sends nothing — when not
     * CONNECTED or with no circuit. The caller owns the local
     * record — and like a delete, the local folder waits for
     * this send: a failed send creates nothing, because the
     * grid would still hold no folder and a row that appears
     * then vanishes reads as broken.
     */
    fun createInventoryFolder(folderId: UUID, parentId: UUID, name: String): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.createInventoryFolder(agentId(), sessionId(), folderId, parentId, name))
        return true
    }

    /**
     * Ask the simulator for the resident's mute list (M6
     * step 36 — docs/M6-MUTE-SEED.md): a reliable
     * `MuteListRequest` (Low 262) carrying the CRC of
     * the list we have cached (0 when we have none), so
     * the simulator answers `UseCachedMuteList` when
     * our copy is current, `MuteListUpdate` when a file
     * is ready to download, or a `GenericMessage`
     * `"emptymutelist"` when the list is empty. Called
     * once per connect (a re-enter re-requests). Sends
     * nothing when not CONNECTED or with no circuit.
     * Best-effort: no timeout, no retry — a simulator
     * that never answers leaves the local set as it is,
     * and the wearer can still mute in VR.
     */
    private fun requestMuteListSeed() {
        val c = circuit ?: return
        if (state != RegionConnectState.CONNECTED) return
        val cached = muteCacheStore.load(agentId())
        deliverMuteFetch(muteListFetch.request(agentId(), sessionId(), cached?.crc ?: 0L))
    }

    /**
     * Deliver one [MuteListFetchResult]: send its
     * outgoings on the circuit, and when it carries a
     * seed, save the list to the cache store (the raw
     * text + CRC, so the next login asks with the
     * right CRC) and hand the seed to the listener
     * (the activity merges it into this login's mute
     * set). A failed fetch carries neither — nothing
     * is saved, nothing is seeded.
     */
    private fun deliverMuteFetch(result: MuteListFetchResult) {
        val c = circuit
        result.sends.forEach { c?.send(it) }
        val seed = result.seed ?: return
        muteCacheStore.save(agentId(), seed.rawText, seed.crc)
        onMuteListSeeded?.invoke(seed)
    }

    /**
     * Ask the simulator for one object's contents (M6 step
     * 189 — docs/M6-TASK-INVENTORY.md): a reliable
     * `RequestTaskInventory` (Low 289) carrying the
     * object's local id. The reply arrives as
     * `Incoming.ReplyTaskInventory` on the dispatch arm,
     * and the list (or the failure) reaches the activity
     * on [onTaskInventory] / [onTaskInventoryFailed],
     * keyed by [objectId] — the caller owns the cache (the
     * activity caches it by object id). Returns false —
     * and sends nothing — when not CONNECTED or with no
     * circuit; when the mute seed's fetch is not idle (its
     * download owns the xfer ids the contents fetch would
     * take — the two counters both start at 1, so the
     * downloads must never run together); or when this
     * object's own fetch is already in flight (the view
     * is already loading — the caller shows it instead of
     * re-asking). A fetch in flight for ANOTHER object is
     * abandoned first (step 373: abandon() sends AbortXfer
     * for its download so the simulator stops
     * retransmitting it, and resets so its stale packets
     * can never match the new download's id — the counter
     * keeps moving across the reset), and the caller
     * marks that object failed, so its view retries on
     * reopen instead of reading LOADING... forever.
     */
    fun requestTaskInventory(objectId: UUID, localId: Long): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (muteListFetch.state != MuteListFetch.State.IDLE) return false
        if (taskInventoryFetch.state != TaskInventoryFetch.State.IDLE &&
            taskInventoryObjectId != objectId
        ) {
            deliverTaskFetch(taskInventoryFetch.abandon())
        }
        val result = taskInventoryFetch.request(agentId(), sessionId(), localId)
        if (result.sends.isEmpty()) return false
        taskInventoryObjectId = objectId
        deliverTaskFetch(result)
        return true
    }

    /**
     * Abandon the contents fetch in flight (M6 step
     * 847 — docs/M6-TASK-LANDMARK-TIMEOUT.md): the
     * activity's record clock aged the ask out, so
     * the fetch resets here too — a download in
     * flight gets its AbortXfer (step 373's
     * [TaskInventoryFetch.abandon]), an unanswered
     * request simply ends, and the object mark
     * clears. Without this the dead fetch would
     * still stand non-idle for the same object and
     * [requestTaskInventory] would refuse the retry
     * the timeout just un-wedged. No listener fires:
     * the activity already marked the object failed.
     * A late reply/download for the abandoned ask is
     * ignored by the fetch's own state/id guards.
     */
    fun abandonTaskInventory() {
        deliverTaskFetch(taskInventoryFetch.abandon())
        taskInventoryObjectId = null
    }

    /**
     * Copy one item out of an object's contents into the
     * wearer's inventory folder [folderId] (M6 step 199 —
     * docs/M6-TASK-COPY.md): a reliable
     * `MoveTaskInventory` (Low 288) carrying the folder,
     * the object's local id and the task item's id. The
     * caller gates on the item's copy permission
     * (`canCopyTaskItem`) — without it the same message
     * would MOVE the original out of the object, which
     * this path never does. The grid sends no
     * acknowledgement; the copied item arrives through
     * the ordinary inventory update path. Returns false
     * — and sends nothing — when not CONNECTED or with
     * no circuit.
     */
    fun copyTaskItem(folderId: UUID, localId: Long, itemId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.moveTaskInventory(
                agentId(), sessionId(), folderId, localId, itemId,
            ),
        )
        return true
    }

    /**
     * Move one no-copy item out of an object's contents
     * into the wearer's inventory folder [folderId] (M6
     * step 202 — docs/M6-TASK-MOVE.md): the same reliable
     * `MoveTaskInventory` (Low 288) [copyTaskItem] sends —
     * the grid copies a copy-permitted item and moves one
     * without, so the caller gates on the item being
     * movable (`canMoveTaskItem`: a known mask without
     * the COPY bit) and this path is the one that empties
     * the item out of the object, deliberately, behind
     * the MOVE arm and its destination picker. The grid
     * sends no acknowledgement; the moved item arrives
     * through the ordinary inventory update path.
     * Returns false — and sends nothing — when not
     * CONNECTED or with no circuit.
     */
    fun moveTaskItem(folderId: UUID, localId: Long, itemId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.moveTaskInventory(
                agentId(), sessionId(), folderId, localId, itemId,
            ),
        )
        return true
    }

    /**
     * Delete one item from an object's contents outright
     * (M6 step 203 — docs/M6-TASK-DELETE.md): a reliable
     * `RemoveTaskInventory` (Low 287) carrying the
     * object's local id and the task item's id — the
     * vendored trunk builder the flat viewer's contents
     * delete already sends. The caller owns the confirm
     * shape (the DELETE arm's two-tap mark); whether the
     * wearer may empty this object is the grid's modify
     * check, not an item mask. The grid sends no
     * acknowledgement; the contents list refreshes on
     * reopen. Returns false — and sends nothing — when
     * not CONNECTED or with no circuit.
     */
    fun deleteTaskItem(localId: Long, itemId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.removeTaskInventory(
                agentId(), sessionId(), localId, itemId,
            ),
        )
        return true
    }

    /**
     * Ask the simulator whether one script inside an object
     * is running (M6 step 190 — docs/M6-SCRIPT-RUNNING.md):
     * a reliable `GetScriptRunning` (Low 243) carrying our
     * agent + session ids and the object's + the script's
     * ids. The reply arrives as `Incoming.ScriptRunningReply`
     * on the [onScriptRunning] listener — the caller owns the
     * match (the activity applies it only when it names the
     * script the reader has open). Returns false — and sends
     * nothing — when not CONNECTED or with no circuit: a
     * request before the movement completes, or after a
     * disconnect, has nowhere to go. A failed send reads as
     * no badge, never as a stopped script.
     */
    fun requestScriptRunning(objectId: UUID, itemId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.getScriptRunning(
                agentId(), sessionId(), objectId, itemId,
            ),
        )
        return true
    }

    /**
     * Start or stop one script inside an object (M6 step
     * 191 — docs/M6-SCRIPT-TOGGLE.md): a reliable
     * `SetScriptRunning` (Low 244) carrying our agent +
     * session ids, the object's + the script's ids, and
     * the running value to set. The simulator answers
     * with `Incoming.ScriptRunningReply` on the
     * [onScriptRunning] listener — the caller owns the
     * match (the activity applies it only when it names
     * the script the reader has open) and the badge flips
     * on the reply, never on the send. Returns false —
     * and sends nothing — when not CONNECTED or with no
     * circuit. A failed send reads as no change, never as
     * the toggle having taken.
     */
    fun setScriptRunning(objectId: UUID, itemId: UUID, running: Boolean): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.setScriptRunning(
                agentId(), sessionId(), objectId, itemId, running,
            ),
        )
        return true
    }

    /**
     * Reset one script inside an object (M6 step 192 —
     * docs/M6-SCRIPT-RESET.md): a reliable `ScriptReset`
     * (Low 246) carrying our agent + session ids and the
     * object's + the script's ids. There is no reply to a
     * reset — the simulator restarts the script and the
     * caller re-asks `GetScriptRunning` for the fresh
     * answer, which lands on the [onScriptRunning]
     * listener. Returns false — and sends nothing — when
     * not CONNECTED or with no circuit. A failed send
     * reads as no change, never as the reset having taken.
     */
    fun resetScript(objectId: UUID, itemId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(
            Messages.scriptReset(
                agentId(), sessionId(), objectId, itemId,
            ),
        )
        return true
    }

    /**
     * Deliver one [TaskInventoryFetchResult]: send its
     * outgoings on the circuit, and when it carries a
     * list, hand it to the listener keyed by the object
     * the request was asked for (the activity caches it
     * by object id); when it carries a failure, hand
     * that to the failure listener instead, so the view
     * reads "COULD NOT LOAD" instead of "LOADING..."
     * forever. A result that carries neither sends
     * nothing more — a refused request, or a chunk for
     * another transfer.
     */
    private fun deliverTaskFetch(result: TaskInventoryFetchResult) {
        val c = circuit
        result.sends.forEach { c?.send(it) }
        val items = result.items
        if (items != null) {
            taskInventoryObjectId?.let { onTaskInventory?.invoke(it, items) }
            return
        }
        val failed = result.failed ?: return
        taskInventoryObjectId?.let { onTaskInventoryFailed?.invoke(it, failed) }
    }

    /**
     * Wear one inventory object as an attachment (M6
     * inventory, step 15 — docs/M6-INVENTORY.md): a reliable
     * RezSingleAttachmentFromInv (Low 395) carrying the item
     * id at [attachmentPt] — 0, the item's default point (its
     * last point, or the right hand when it has none — the
     * base's ViewerSession.rezAttachment doc; the trunk's
     * builder default). The caller owns the kind (only an
     * attachable object, `invType == 6` — [WearKind]) and the
     * worn record (the activity marks the item only after
     * this returns true, so a failed send never reads as
     * worn). Returns false — and sends nothing — when not
     * CONNECTED or with no circuit: a wear before the
     * movement completes, or after a disconnect, has nowhere
     * to go.
     */
    fun wearAttachment(item: InventoryItem, attachmentPt: Int = 0): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.rezSingleAttachmentFromInv(agentId(), sessionId(), item.id, attachmentPt = attachmentPt))
        return true
    }

    /**
     * Detach one of our attachments back into inventory (M6
     * inventory, step 15 — docs/M6-INVENTORY.md): a reliable
     * DetachAttachmentIntoInv (Low 397) by inventory item id
     * — the id this login rezzed ([VrWear]), or the one the
     * Current Outfit Folder resolved for an attachment worn
     * before this login ([VrOutfit], step 18), because the
     * simulator never sends the item id back (the base's
     * ViewerSession.detachAttachment doc). The caller owns the
     * worn record (the activity clears the item only after
     * this returns true). Returns false — and sends nothing —
     * when not CONNECTED or with no circuit.
     */
    fun detachAttachment(itemId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.detachAttachmentIntoInv(agentId(), itemId))
        return true
    }

    /**
     * Report the full worn clothing / body-part set to the
     * simulator (M6 inventory, step 16 —
     * docs/M6-INVENTORY.md): a reliable AgentIsNowWearing
     * (Low 383) carrying every worn (item, wearable type)
     * pair — the full set, never a delta, as the template
     * requires (AgentWearablesUpdate, Low 382, is NEVER sent
     * from viewer to sim). The caller owns the set (the
     * activity's [VrWearables], which the grid's echo
     * replaces) and marks it only after this returns true, so
     * a failed send never reads as worn. Returns false — and
     * sends nothing — when not CONNECTED or with no circuit:
     * a wear before the movement completes, or after a
     * disconnect, has nowhere to go.
     */
    fun sendWearables(wearables: List<Pair<UUID, Int>>): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.agentIsNowWearing(agentId(), sessionId(), wearables))
        return true
    }

    /**
     * Resolve a region name to its region handle (M6 teleport,
     * step 19): a MapNameRequest on the circuit, then the
     * simulator's MapBlockReply, matched case-insensitively
     * ([regionHandleFor] — the flat viewer's rule, first match
     * wins). The wait is bounded by [mapLookupTimeoutMs] (the
     * base's 15 s); a late reply completes a finished deferred
     * and is dropped, never read by a later lookup. Returns
     * [RegionLookup.NotConnected] — and sends nothing — when not
     * CONNECTED or with no circuit: a lookup before the movement
     * completes, or after a disconnect, has nowhere to go.
     */
    suspend fun lookupRegionHandle(name: String): RegionLookup {
        val c = circuit ?: return RegionLookup.NotConnected
        if (state != RegionConnectState.CONNECTED) return RegionLookup.NotConnected
        val waiter = CompletableDeferred<List<MapBlockInfo>>()
        mapReply = waiter
        c.send(Messages.mapNameRequest(agentId(), sessionId(), name.trim()))
        val blocks = try {
            withTimeoutOrNull(mapLookupTimeoutMs) { waiter.await() }
        } finally {
            if (mapReply === waiter) mapReply = null
        } ?: return RegionLookup.TimedOut
        val handle = regionHandleFor(blocks, name) ?: return RegionLookup.NoSuchRegion
        return RegionLookup.Found(handle)
    }

    /**
     * Re-send the stored teleport request on the current circuit
     * (M6 teleport, step 149 — docs/M6-TELEPORT-RETRY.md): the
     * retry's second half. The request rebuilds from its stored
     * parameters through the same trunk builders the send sites
     * use — the builders are deterministic given the agent +
     * session ids, so the rebuild is the same bytes the base
     * re-sends when it keeps the built message. Returns false —
     * and sends nothing — with no request standing, when not
     * CONNECTED, or with no circuit: the retry then has
     * nowhere to go, and the caller reports the failure
     * instead of claiming a retry went out.
     */
    private fun resendStoredTeleportRequest(): Boolean {
        val request = teleportRetry.lastRequest ?: return false
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        val outgoing = when (request) {
            is TeleportRetryRequest.Location ->
                Messages.teleportLocationRequest(agentId(), sessionId(), request.regionHandle, request.x, request.y, request.z)
            is TeleportRetryRequest.Home -> Messages.teleportHome(agentId(), sessionId())
            is TeleportRetryRequest.Landmark -> Messages.teleportLandmark(agentId(), sessionId(), request.itemId)
            is TeleportRetryRequest.Lure -> Messages.teleportLureRequest(agentId(), sessionId(), request.lureSessionId)
        }
        c.send(outgoing)
        return true
    }

    /**
     * Teleport to coordinates in a region (M6 teleport, step
     * 19): a reliable TeleportLocationRequest on the circuit,
     * carrying the region handle ([lookupRegionHandle] resolves
     * the name) and the position + a forward look direction (the
     * trunk builder's +Y look-at). Returns false — and sends
     * nothing — when not CONNECTED or with no circuit: a teleport
     * before the movement completes, or after a disconnect, has
     * nowhere to go. The simulator answers with TeleportStart /
     * TeleportProgress, then TeleportLocal (same region) or
     * TeleportFailed — a cross-region landing arrives as
     * TeleportFinish over the event queue, which re-enters on
     * the destination and reports through [onTeleportArrived]
     * (M6 step 20, docs/M6-EVENT-QUEUE.md).
     */
    fun teleportTo(regionHandle: Long, x: Float, y: Float, z: Float): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.teleportLocationRequest(agentId(), sessionId(), regionHandle, x, y, z))
        // The request stands for one retry (M6 step 149): a
        // TeleportFinish arrival that cannot be entered asks
        // for it again instead of asking for a fresh login.
        teleportRetry = teleportRetry.withSent(TeleportRetryRequest.Location(regionHandle, x, y, z))
        return true
    }

    /**
     * Teleport home (M6 teleport, step 19): a reliable
     * TeleportLandmarkRequest with the null landmark (the
     * trunk builder's "home" — the simulator reads the wearer's
     * home location from the account). Returns false — and sends
     * nothing — when not CONNECTED or with no circuit. The
     * simulator answers the same way as [teleportTo]: home is
     * usually another region, so its landing arrives as
     * TeleportFinish over the event queue, which re-enters on
     * the destination and reports through [onTeleportArrived]
     * (M6 step 20, docs/M6-EVENT-QUEUE.md).
     */
    fun teleportHome(): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.teleportHome(agentId(), sessionId()))
        // The request stands for one retry (M6 step 149).
        teleportRetry = teleportRetry.withSent(TeleportRetryRequest.Home)
        return true
    }

    /**
     * Teleport to a landmark (M6 teleport, step 21 —
     * docs/M6-TELEPORT.md): a reliable TeleportLandmarkRequest
     * carrying the landmark's inventory item id (the base's
     * rule — linkpoint-base `ViewerSession.teleportToLandmark`
     * sends the item id, and the flat PC viewer calls it with
     * `item.id`; the vendored trunk builder's "asset UUID"
     * wording is loose, the base governs — see
     * `app/linkpoint/quest/xr/VrLandmarks.kt`). Returns false
     * — and sends nothing — when not CONNECTED or with no
     * circuit. The simulator answers the same way as
     * [teleportTo]: a landmark is almost always another
     * region, so its landing arrives as TeleportFinish over
     * the event queue, which re-enters on the destination and
     * reports through [onTeleportArrived] (M6 step 20) — a
     * same-region landmark lands with TeleportLocal instead.
     */
    fun teleportLandmark(landmarkItemId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.teleportLandmark(agentId(), sessionId(), landmarkItemId))
        // The request stands for one retry (M6 step 149).
        teleportRetry = teleportRetry.withSent(TeleportRetryRequest.Landmark(landmarkItemId))
        return true
    }

    /**
     * Create a landmark at the agent's current position (M6
     * step 77 — docs/M6-LANDMARK-CREATE.md): a reliable
     * CreateInventoryItem (Low 305) with Type = AT_LANDMARK
     * (3) and InvType = IT_LANDMARK (3) into the Landmarks
     * folder, TransactionID all-zero — the simulator builds
     * the landmark asset from where the agent stands (the
     * base's `ViewerSession.createLandmark`, Lumiya's
     * DoCreateNewLandmark), so no asset data and no position
     * are sent. [landmarksFolderId] comes from the caller —
     * the activity resolves it from the inventory skeleton
     * (`VrInventory.folderByType(3)`), the same lookup the
     * picker lists from — because this connect owns no
     * inventory record of its own. Returns false — and sends
     * nothing — when not CONNECTED or with no circuit, or
     * with a blank name. The caller owns the local record —
     * and like a copy, the local record takes no echo here:
     * the landmark's new id comes from the grid, so the
     * caller re-fetches the Landmarks folder after a
     * successful send instead of inventing an id.
     */
    fun createLandmark(landmarksFolderId: UUID, name: String, description: String = ""): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        if (name.isBlank()) return false
        c.send(
            Messages.createInventoryItem(
                agentId(), sessionId(), landmarksFolderId, UUID(0, 0),
                0x7FFFFFFF, LANDMARK_ASSET_TYPE, LANDMARK_ASSET_TYPE, 0,
                name, description,
            ),
        )
        return true
    }

    /**
     * Start or stop one of our avatar's animations (M6
     * inventory, step 33 — docs/M6-ANIMATIONS.md): a reliable
     * AgentAnimation (High 5) carrying the animation asset id
     * — the inventory item's asset id, not the item id (the
     * trunk builder's shape, and the base's) — with `start`
     * true to play and false to stop. False when not
     * connected, so the caller's status can say so instead of
     * claiming the animation played. The simulator answers
     * through the AvatarAnimation echo (M6 step 32), which is
     * how the shell learns the animation is actually active —
     * this send only asks.
     */
    fun playAnimation(animationAssetId: UUID, start: Boolean = true): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.agentAnimation(agentId(), sessionId(), animationAssetId, start))
        return true
    }

    /**
     * M6, step 34 — activate one inventory gesture
     * (docs/M6-GESTURES.md): a reliable
     * `ActivateGestures` (Low 316) carrying the gesture
     * inventory item's id and its asset id — the trunk
     * builder's shape, a one-pair list — so the gesture
     * listens for its chat trigger. False when not
     * connected, so the caller's status can say so
     * instead of claiming the gesture activated. The grid
     * sends no gesture-active echo, so the caller keeps
     * its own active record — this send only asks.
     */
    fun activateGesture(itemId: UUID, assetId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.activateGestures(agentId(), sessionId(), listOf(itemId to assetId)))
        return true
    }

    /**
     * M6, step 34 — deactivate one inventory gesture
     * (docs/M6-GESTURES.md): a reliable
     * `DeactivateGestures` (Low 317) carrying the gesture
     * inventory item's id, so the gesture stops listening
     * for its chat trigger. False when not connected.
     */
    fun deactivateGesture(itemId: UUID): Boolean {
        val c = circuit ?: return false
        if (state != RegionConnectState.CONNECTED) return false
        c.send(Messages.deactivateGestures(agentId(), sessionId(), listOf(itemId)))
        return true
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
