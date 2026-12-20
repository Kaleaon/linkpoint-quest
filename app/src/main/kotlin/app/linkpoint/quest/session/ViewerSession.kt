package app.linkpoint.quest.session

import app.linkpoint.core.model.MediaPlayback
import app.linkpoint.core.model.ParcelMedia
import app.linkpoint.core.model.TerrainInfo
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Received
import app.linkpoint.core.scene.GltfMaterial
import app.linkpoint.core.scene.MaterialOverride
import app.linkpoint.core.scene.MediaEntry
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaFrame
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaImplState
import app.linkpoint.core.scene.SceneStore
import app.linkpoint.core.scene.SimObject
import app.linkpoint.quest.render.MediaFaceKey
import app.linkpoint.quest.render.MediaFrameUpload
import app.linkpoint.quest.render.MediaPlaybackPlan
import app.linkpoint.quest.render.MediaSelfNavigation
import app.linkpoint.quest.render.WorldEnvironment
import app.linkpoint.quest.render.WorldSnapshot
import app.linkpoint.quest.render.WorldSnapshotProvider
import app.linkpoint.quest.render.arrivedBaseMaterials
import app.linkpoint.quest.render.planMediaImpls
import app.linkpoint.quest.xr.ParcelVideoState
import app.linkpoint.quest.xr.UserMediaControl
import app.linkpoint.quest.xr.parcelMediaStopRewind
import app.linkpoint.quest.xr.parcelVideoMedia
import app.linkpoint.quest.xr.parseLoginUuidOrNull
import java.util.UUID

/** Lifecycle of the grid session behind the world feed. */
enum class ViewerSessionState {
    /** Logged in; the store accepts simulator messages. */
    CONNECTED,
    /** Disconnected; the store is cleared and the provider is null. */
    DISCONNECTED,
}

/**
 * The grid session behind the world feed (M2 session-feed step).
 *
 * Created from a successful core login ([avatarName] / [agentId]
 * from `CoreLoginResult.LoggedIn`), owns the trunk [SceneStore]
 * (the region's objects as the simulator described them), and
 * exposes the [WorldSnapshotProvider] the renderer pulls once
 * per frame on the LEFT eye.
 *
 * The feed path today: [process] takes raw simulator messages
 * ([Received], as the trunk's `Circuit.messages` flow emits
 * them) and applies them to the store through the trunk's
 * [ObjectDecoder]; the provider resolves each object's world
 * transform through the store (linkset parents composed, per
 * the trunk's `syncObjects` discipline — see [WorldSnapshot]'s
 * contract) and hands the renderer a [WorldSnapshot] at the
 * store's version.
 *
 * What is NOT here yet: the sim circuit itself (no UDP socket
 * is opened — `Circuit` is vendored, the region connect /
 * handshake that drives it lands with the region-connect step),
 * the region environment sample (applied via [applyEnvironment]
 * when the environment fetch lands), and the texture / mesh
 * fetchers (the sync counts those as pending, per
 * docs/M2-WORLD-SYNC.md). Until the circuit lands, the store
 * only changes when the harness or a future feed calls
 * [process] — the scene draws the sky, never a faked world.
 *
 * No credentials live here: the session id / circuit code from
 * the login reply are the region-connect step's, not this
 * session's; the agent id is a UUID string, not a secret.
 */
class ViewerSession(
    /** Avatar name from the login reply ("First Last"). */
    val avatarName: String,
    /** Agent UUID string from the login reply. */
    val agentId: String,
) {
    /** The region's objects, as the trunk's store holds them. */
    val store = SceneStore()

    /** The session state; CONNECTED from creation until [disconnect]. */
    var state: ViewerSessionState = ViewerSessionState.CONNECTED
        private set

    /** The agent id as a UUID, or null when the login reply's id does not parse. */
    val agentUuid: UUID? = parseLoginUuidOrNull(agentId)

    /** The region environment sample, when one has been applied. */
    var environment: WorldEnvironment? = null
        private set

    /**
     * The snapshot provider the renderer pulls: a snapshot while
     * CONNECTED, null after [disconnect] (the activity passes a
     * null provider before login, so the scene draws the sky).
     */
    val snapshotProvider: WorldSnapshotProvider = WorldSnapshotProvider { snapshot() }

    /**
     * The retained day cycle behind [environment] (M6 step
     * 399 — docs/M6-ENVIRONMENT-RESAMPLE.md), when the
     * environment came from a fetch: [snapshot] re-samples it
     * at the trunk's 1 Hz so the sun/moon move between
     * fetches. A hand-built environment has no cycle and
     * stands as applied. Stands across [clearWorld] with the
     * environment until the new region's fetch replaces it;
     * dropped on [disconnect].
     */
    var environmentResampler: EnvironmentResampler? = null
        private set

    /**
     * The clocks the resample reads (injected for the
     * harness): wall-clock seconds for the day cycle's own
     * time base, monotonic nanos for the 1 Hz throttle.
     */
    var environmentClockSeconds: () -> Double =
        { System.currentTimeMillis() / 1000.0 }
    var environmentClockNanos: () -> Long = { System.nanoTime() }

    /** Apply the region's environment sample (sky / light / water). */
    fun applyEnvironment(env: WorldEnvironment) {
        if (state != ViewerSessionState.CONNECTED) return
        environment = env
        environmentResampler = null
    }

    /**
     * Apply a fetched environment with its day cycle kept
     * (M6 step 399): the standing sample applies at once and
     * [snapshot] re-samples the cycle at 1 Hz from here.
     */
    fun applyEnvironment(resampler: EnvironmentResampler) {
        if (state != ViewerSessionState.CONNECTED) return
        environmentResampler = resampler
        environment = resampler.current
    }

    /**
     * The simulator's viewer time (M6 step 387 —
     * docs/M6-VIEWER-TIME.md), when one has arrived:
     * the space-time counter anchored at its arrival,
     * sun fields for diagnostics only. Per-simulator,
     * so [clearWorld] and [disconnect] drop it — a
     * stale anchor would dead-reckon the old sim's
     * clock as the new one's. (The environment sample
     * stands across a crossing until replaced; a clock
     * cannot.)
     */
    var viewerTime: VrViewerTime? = null
        private set

    /**
     * Land one SimulatorViewerTime, anchored at
     * [receivedAtMs] wall-clock ms. A second message
     * replaces the first wholesale and re-anchors.
     * Ignored after [disconnect].
     */
    fun applyViewerTime(
        message: Incoming.SimulatorViewerTime,
        receivedAtMs: Long,
    ) {
        if (state != ViewerSessionState.CONNECTED) return
        viewerTime = viewerTimeFrom(message, receivedAtMs)
    }

    /**
     * The space-time counter dead-reckoned to [nowMs],
     * or null before the first SimulatorViewerTime (or
     * after a crossing cleared it).
     */
    fun spaceTimeUsecNow(nowMs: Long): Long? =
        viewerTime?.spaceTimeUsecAt(nowMs)

    /**
     * The region's retained LayerData stream (M6
     * step 392 — docs/M6-TERRAIN-LAYER.md): decoded
     * terrain chunks in arrival order, bounded.
     * Per-region, so [clearWorld] and [disconnect]
     * drop it — a stale region's patches must never
     * replay as the new one's.
     */
    val terrainLayers = TerrainLayerStore()

    /**
     * The region's decoded heightfield (M6 step 394
     * — docs/M6-TERRAIN-DECODER.md): the vendored
     * trunk decoder over [terrainLayers]' retained
     * prefix, in arrival order. A chunk past the
     * retention cap is never decoded, so the grid
     * never claims terrain from a holed stream;
     * [TerrainHeightfield.isCompleteTerrain] carries
     * the overflow/damage caveat. Cleared with the
     * store on [clearWorld] and [disconnect].
     */
    val terrainHeightfield = TerrainHeightfield()

    /**
     * The region's terrain texturing parameters
     * (M6 step 396 — docs/M6-TERRAIN-HANDSHAKE.md):
     * the RegionHandshake detail ids + corner start
     * heights / height ranges as a real
     * [TerrainInfo], or null when the handshake
     * carried no terrain block (the composition
     * fallback then stands). Per-region like the
     * heightfield: [clearWorld] and [disconnect]
     * drop it, so the old region's detail textures
     * never colour the new region's ground.
     */
    var terrainInfo: TerrainInfo? = null
        private set

    /** Grid coordinates the composition noise offsets by; 0,0 until movement completes. */
    var terrainGridX: Int = 0
        private set
    var terrainGridY: Int = 0
        private set

    /**
     * Land the entered region's terrain parameters,
     * from its RegionHandshake + the movement-
     * complete handle (the grid coordinates derive
     * from the handle, the core model's rule). A
     * handshake with no terrain block lands null
     * info with real grid coordinates — honest
     * absence, not the previous region's values.
     * Ignored after [disconnect].
     */
    fun applyTerrainHandshake(
        message: Incoming.RegionHandshake?,
        regionHandle: Long,
    ) {
        if (state != ViewerSessionState.CONNECTED) return
        terrainInfo = message?.let { terrainInfoFromHandshake(it) }
        terrainGridX = regionGridX(regionHandle)
        terrainGridY = regionGridY(regionHandle)
    }

    /**
     * Land one TerrainLayer anchored at
     * [receivedAtMs] wall-clock ms: retain it in
     * [terrainLayers], and decode it into
     * [terrainHeightfield] only if the store retained
     * it. Returns the store's answer (false: empty
     * payload or a type the wire cannot carry).
     * Ignored after [disconnect].
     */
    fun applyTerrainLayer(
        message: Incoming.TerrainLayer,
        receivedAtMs: Long,
    ): Boolean {
        if (state != ViewerSessionState.CONNECTED) return false
        val retainedBefore = terrainLayers.retainedChunks
        val accepted = terrainLayers.apply(message, receivedAtMs)
        if (accepted && terrainLayers.retainedChunks > retainedBefore) {
            val chunk = terrainLayers.chunks().last()
            terrainHeightfield.applyRetained(chunk, terrainLayers.overflowed)
        } else if (accepted) {
            terrainHeightfield.noteStreamOverflowed()
        }
        return accepted
    }

    /**
     * The object-media impl registry (M6 step
     * 404 — docs/M6-MEDIA-PLAYBACK.md): one
     * [MediaImplState] per (object, face) with
     * fetched media, stepped by [snapshot]
     * through [planMediaImpls]. Per-region like
     * the terrain: [clearWorld] and [disconnect]
     * drop it, so the old region's media never
     * plays into the new one.
     */
    var mediaImpls: Map<MediaFaceKey, MediaImplState> = emptyMap()
        private set

    /** The last media plan [snapshot] stepped; null before the first. */
    var lastMediaPlan: MediaPlaybackPlan? = null
        private set

    /**
     * The two auto-play settings of the trunk's
     * three-way AND (`ParcelMediaAutoPlayEnable`
     * + `MediaTentativeAutoPlay`, settings.xml
     * defaults both on). This shell has no
     * settings rows for them yet; they stand at
     * the trunk defaults as named values a
     * settings chunk can flip. The entry's own
     * auto_play still gates every impl.
     */
    var parcelMediaAutoPlayEnabled: Boolean = true
    var tentativeMediaAutoPlay: Boolean = true

    /**
     * The ObjectMedia fetch hook (M6 step 404):
     * asked with the snapshot objects on every
     * [snapshot], it starts fetches for due
     * media versions (the tracker's discipline
     * makes the every-frame ask cheap).
     * RegionConnect wires it when the caps land
     * and clears it with the circuit; null (no
     * caps yet, or the harness) means media
     * entries never arrive and faces keep their
     * diffuse textures, as before.
     */
    var objectMediaFetch: ((List<SimObject>) -> Unit)? = null

    /**
     * The media HEAD-probe hook (M6 step 405 —
     * docs/M6-MEDIA-HEAD-PROBE.md): asked with
     * the impl registry on every [snapshot]
     * after the plan steps, it starts HEAD
     * probes for LOADING impls whose plugin is
     * still UNKNOWN on an http/https URL (the
     * tracker's discipline makes the
     * every-frame ask cheap). RegionConnect
     * wires it when the caps land and clears it
     * with the circuit; null (no caps yet, or
     * the harness) means plugins stay UNKNOWN
     * and the decoder chunk would have nothing
     * to start — never a guessed plugin.
     */
    var mediaHeadProbe: ((Map<MediaFaceKey, MediaImplState>) -> Unit)? = null

    /**
     * The ObjectMediaNavigate POST hook (M6
     * step 406 — docs/M6-MEDIA-NAVIGATE.md):
     * [navigateMedia] hands each accepted
     * navigation here for the capability POST.
     * RegionConnect wires it when the caps
     * land and clears it with the circuit;
     * null (no caps yet, or the harness) means
     * the navigation stands locally and the
     * sim is never told — recorded, not
     * hidden: without the POST no echo comes
     * and other residents keep seeing the old
     * URL.
     */
    var mediaNavigatePost: ((MediaNavigateRequest) -> Unit)? = null

    /**
     * The media decoder-command hook (M6 step
     * 407 — docs/M6-MEDIA-CONTROLS.md):
     * [controlMedia] / [setMediaVolume] hand
     * each applied action here for the live
     * decoder source. The decoder chunk wires
     * it when it lands; null (today, or the
     * harness) means the impl state is the
     * whole effect — recorded, not hidden:
     * nothing is playing to command yet.
     */
    var mediaControlCommand: ((MediaControlCommand) -> Unit)? = null

    /**
     * The media decoder manager (M6 step 409
     * — docs/M6-MEDIA-DECODER.md): reconciles
     * the impl registry against the decoder
     * sessions ordered so far on every
     * [snapshot]. Per-region like the
     * registry: [clearWorld] and [disconnect]
     * stop every decoder.
     */
    private val mediaDecoderManager = MediaDecoderManager()

    /**
     * The media decoder-command hook (M6 step
     * 409): each snapshot's decoder commands
     * (start/stop/pause/resume/seek/volume,
     * wearer controls translated in) are
     * handed here for the platform frame
     * source. The Android half wires it when
     * it lands; null (today, or the harness)
     * means commands are ordered and counted
     * but no decoder runs — recorded, not
     * hidden: impls sit LOADING, no face
     * switches, nothing is faked as playing.
     * A command list is only handed over when
     * non-empty.
     */
    var mediaDecoderCommands:
        ((List<MediaDecoderCommand>) -> Unit)? = null

    /**
     * The decoder manager's clock (injected
     * for the harness, like the environment
     * clocks): wall-clock millis for failure
     * retry timing.
     */
    var mediaDecoderClockMs: () -> Long =
        { System.currentTimeMillis() }

    /** Decoder commands ordered but not yet handed to the hook. */
    private val pendingMediaDecoderCommands =
        ArrayList<MediaDecoderCommand>()

    /** Decoders ordered live / pending over the cap / pending retry. */
    val mediaDecodersLive: Int
        get() = mediaDecoderManager.liveCount
    var mediaDecodersPendingOverCap: Int = 0
        private set
    var mediaDecodersPendingRetry: Int = 0
        private set

    /** Decoder starts / stops ordered, failures reported, impls retired. */
    var mediaDecoderStarts: Int = 0
        private set
    var mediaDecoderStops: Int = 0
        private set
    var mediaDecoderFailures: Int = 0
        private set
    var mediaDecoderExhausted: Int = 0
        private set

    /**
     * The wearer's group ids (M6 step 408 —
     * docs/M6-MEDIA-GROUP-PERMS.md), from
     * AgentGroupDataUpdate: media perms test
     * the object's group id against this set.
     * Membership is the agent's, not the
     * region's, so it stands across
     * [clearWorld] until the new region's
     * AgentGroupDataUpdate replaces it whole;
     * dropped on [disconnect]. Empty until
     * the first update lands — group-only
     * media refuses until then, never the
     * reverse.
     */
    var agentGroupIds: Set<UUID> = emptySet()
        private set

    /**
     * Land one AgentGroupDataUpdate's group
     * ids (M6 step 408): replaces the set
     * whole, the update's own semantics; the
     * null UUID never stands as a group.
     * Ignored after [disconnect].
     */
    fun applyAgentGroups(groupIds: Collection<UUID>) {
        if (state != ViewerSessionState.CONNECTED) return
        agentGroupIds = groupIds.filter {
            it.mostSignificantBits != 0L ||
                it.leastSignificantBits != 0L
        }.toSet()
    }

    /**
     * The media group-id request hook (M6
     * step 408): asked with the snapshot
     * objects on every [snapshot], it starts
     * a properties request for media objects
     * whose group bit could decide a perms
     * verdict but whose group id is not yet
     * known ([mediaObjectNeedsGroupId]; the
     * tracker's discipline makes the
     * every-frame ask cheap). RegionConnect
     * wires it when the caps land and clears
     * it with the circuit; null (no caps yet,
     * or the harness) means group ids arrive
     * only via inspect/area-search replies.
     */
    var mediaGroupIdRequest: ((List<SimObject>) -> Unit)? = null

    /**
     * The shell's first-click setting verdict
     * (M6 step 407): the vendored
     * `firstClickShouldInteract` ANDs it with
     * the entry's `first_click_interact`. No
     * settings row exists yet; it stands true
     * as a named value a settings chunk can
     * flip, like the auto-play flags above.
     */
    var mediaFirstClickSettingAllows: Boolean = true

    /** Viewer-local per-face media volumes (M6 step 407); absent = default. */
    private val mediaVolumes = HashMap<MediaFaceKey, Float>()

    /**
     * Decoder-reported per-face positions
     * (M6 step 419); absent = no decoder has
     * reported one (every WEB face, always).
     */
    private val mediaPositions =
        HashMap<MediaFaceKey, MediaDecoderPosition>()

    /**
     * Decoder-reported per-face histories
     * (M6 step 422); absent = no WEB
     * decoder has reported one (every
     * VIDEO face, always).
     */
    private val mediaHistories =
        HashMap<MediaFaceKey, MediaDecoderHistory>()

    /**
     * The media history-move hook (M6
     * step 422): a GO_IN_PLACE history
     * move is handed here for the live
     * decoder source to `goBack` /
     * `goForward` after its own fresh
     * re-gate. Null (the harness, or no
     * source wired) means such a move
     * refuses as HISTORY UNKNOWN —
     * nothing is claimed to have gone
     * anywhere.
     */
    var mediaHistoryMove:
        ((MediaFaceKey, String, MediaHistoryDirection) -> Unit)? =
        null

    /** History moves ordered in place / reported to the gate (M6 step 422). */
    var mediaHistoryMovesInPlace: Int = 0
        private set
    var mediaHistoryMovesReported: Int = 0
        private set

    /** Control actions applied / refused by perms (M6 step 407). */
    var mediaControlsApplied: Int = 0
        private set
    var mediaControlsRefused: Int = 0
        private set

    /** Clicks delivered to media / swallowed as focus-only (M6 step 407). */
    var mediaClicksDelivered: Int = 0
        private set
    var mediaClicksFocusOnly: Int = 0
        private set

    /**
     * The media click-delivery hook (M6 step
     * 411): a DELIVERED click with a standing
     * hit point is handed here for the live
     * decoder source to dispatch into the
     * page. Null (the harness, or no source
     * wired) means the decision and focus
     * stand but nothing reaches a page —
     * recorded, not hidden, and counted apart
     * in [mediaClicksForwarded].
     */
    var mediaTouchDelivery: ((MediaClickDelivery) -> Unit)? = null

    /** Delivered presses (DOWN) handed to [mediaTouchDelivery] (M6 step 411). */
    var mediaClicksForwarded: Int = 0
        private set

    /**
     * The standing wearer touch into a
     * focused page (M6 step 414 —
     * docs/M6-MEDIA-DRAG-SCROLL.md): begun
     * by a DELIVERED press on a live WEB
     * page (object or parcel), moved by
     * the held pointer, ended by the
     * release. One at a time, like the
     * grab that carries it.
     */
    private val mediaDrag = MediaDragScroll()

    /** True while a media touch stands: the hold belongs to the page, not the object drag. */
    val mediaTouchActive: Boolean get() = mediaDrag.active

    /** True once the standing touch crossed the drag threshold. */
    val mediaTouchDragging: Boolean get() = mediaDrag.dragging

    /** True when the standing touch is the parcel page's. */
    val mediaTouchParcel: Boolean
        get() = mediaDrag.activeKey == PARCEL_MEDIA_KEY

    /** Drag MOVE / final UP / CANCEL deliveries handed to the hook (M6 step 414). */
    var mediaDragMovesForwarded: Int = 0
        private set
    var mediaTouchUpsForwarded: Int = 0
        private set
    var mediaTouchCancelsForwarded: Int = 0
        private set

    /**
     * Parcel-page clicks delivered / swallowed
     * as focus-only (M6 step 413); forwarded
     * deliveries count in [mediaClicksForwarded]
     * with the object-media ones — one hook,
     * one count of what reached a page.
     */
    var parcelMediaClicksDelivered: Int = 0
        private set
    var parcelMediaClicksFocusOnly: Int = 0
        private set

    /**
     * The media key-delivery hook (M6 step
     * 415 — docs/M6-MEDIA-KEYBOARD.md): one
     * VR-keyboard action for the focused
     * live page is handed here for the
     * decoder source to dispatch as a real
     * KeyEvent. Null (the harness, or no
     * source wired) means typing reaches
     * no page and [typeMediaKey] answers
     * false — recorded, not hidden.
     */
    var mediaKeyDelivery: ((MediaKeyDelivery) -> Unit)? = null

    /** Key actions handed to [mediaKeyDelivery] (M6 step 415). */
    var mediaKeysForwarded: Int = 0
        private set

    /**
     * The parcel media feed (M6 step 412 — docs/
     * M6-PARCEL-VIDEO.md): the activity hands the
     * parcel media + simulator playback + wearer
     * control + music settings here on every parcel
     * apply (the same feed the parcel music plan
     * reads), and [snapshot] steps the parcel impl
     * from it into the registry under
     * [PARCEL_MEDIA_KEY]. Audio-only media stands
     * in the feed but never becomes an impl — the
     * parcel music player owns it. Per-region:
     * [clearWorld] and [disconnect] drop the feed
     * with the impls.
     */
    private var parcelMediaFeed: ParcelMedia? = null
    private var parcelPlaybackFeed: MediaPlayback = MediaPlayback()
    private var parcelControlFeed: UserMediaControl =
        UserMediaControl.FOLLOW
    private var parcelMusicOnFeed: Boolean = false
    private var parcelMusicVolumeFeed: Float = 0f
    private var parcelConnectedFeed: Boolean = false

    /** A simulator TIME seek not yet carried by a Start. */
    private var parcelPendingSeekSeconds: Float? = null

    /** The last TIME value seen — a seek fires once per distinct target. */
    private var parcelLastSeekSeconds: Float = Float.NaN

    /**
     * The address the seek clock was asked of (M6
     * step 482): a zero rewind is due only on the
     * stream that was asked away from the start —
     * a fresh address already stands at zero.
     * User content, held only to compare, never
     * logged.
     */
    private var parcelLastSeekUrl: String? = null

    /** The wearer pressed PLAY over a failed parcel impl: restart it once. */
    private var parcelRestartFailed: Boolean = false

    /**
     * Land one parcel media feed (M6 step 412).
     * A distinct simulator TIME target seeks a live
     * parcel decoder at once and otherwise rides
     * the impl's `previousTime` into its Start; a
     * control move to PLAY over a failed impl arms
     * its one restart. Ignored after [disconnect].
     * URLs are never logged.
     */
    fun applyParcelMedia(
        connected: Boolean,
        media: ParcelMedia?,
        playback: MediaPlayback,
        control: UserMediaControl,
        musicOn: Boolean,
        musicVolume: Float,
    ) {
        if (state != ViewerSessionState.CONNECTED) return
        if (control == UserMediaControl.PLAY &&
            parcelControlFeed != UserMediaControl.PLAY &&
            mediaImpls[PARCEL_MEDIA_KEY]?.failed == true
        ) {
            parcelRestartFailed = true
        }
        // M6 step 484: the feed's standing
        // state before this apply — a STOP
        // landing after PLAYING / PAUSED at
        // a commanded zero rewinds the
        // decoder the clock alone would
        // leave standing where it played to
        // (docs/M6-PARCEL-MEDIA-STOP-REWIND.md).
        val previousPlaybackState = parcelPlaybackFeed.state
        parcelConnectedFeed = connected
        parcelMediaFeed = media
        parcelPlaybackFeed = playback
        parcelControlFeed = control
        parcelMusicOnFeed = musicOn
        parcelMusicVolumeFeed = musicVolume.coerceIn(0f, 1f)
        val candidate = parcelVideoMedia(media)
        // M6 step 483: the seek is asked
        // — and its clock advanced —
        // only while the video stream
        // stands (connected, music on,
        // a candidate present, the same
        // condition that stands the
        // impl in snapshot). Music off,
        // disconnected, or no candidate
        // drops the impl and releases
        // the decoder; a position
        // commanded then, or the
        // unchanged position on return,
        // was never re-asked and the
        // fresh decoder started from
        // the beginning. The clock
        // resets while no stream
        // stands, a pending seek the
        // fallen (or replaced) stream
        // never carried is dropped
        // with it, and a new address
        // at the same time is due on
        // its fresh decoder
        // (docs/M6-PARCEL-VIDEO-SEEK-REOPENED.md).
        val streamStands = connected && musicOn &&
            candidate != null
        val sameStream = parcelLastSeekUrl == null ||
            (candidate != null &&
                candidate.url == parcelLastSeekUrl)
        if (!streamStands || !sameStream) {
            parcelPendingSeekSeconds = null
        }
        if (candidate != null &&
            parcelVideoSeekDue(
                streamStands,
                playback.timeSeconds,
                parcelLastSeekSeconds,
                sameStream,
                parcelMediaStopRewind(
                    previousPlaybackState, playback,
                ),
            )
        ) {
            parcelPendingSeekSeconds = playback.timeSeconds
            // A live seek only reaches the
            // decoder standing on this
            // candidate; a replaced
            // address's seek rides the
            // pending seek into its Start
            // instead of seeking the old
            // decoder on its way out.
            val live = if (
                mediaImpls[PARCEL_MEDIA_KEY]
                    ?.currentUrl == candidate.url
            ) {
                mediaDecoderManager.applyControl(
                    MediaControlCommand(
                        PARCEL_MEDIA_KEY,
                        MediaControlAction.SEEK,
                        playback.timeSeconds,
                    ),
                )
            } else {
                emptyList()
            }
            if (live.isNotEmpty()) {
                queueMediaDecoderCommands(live)
                parcelPendingSeekSeconds = null
            }
        }
        parcelLastSeekSeconds = parcelVideoSeekClock(
            streamStands, playback.timeSeconds,
        )
        if (streamStands && candidate != null) {
            parcelLastSeekUrl = candidate.url
        } else {
            parcelLastSeekUrl = null
        }
    }

    /** The parcel video state for the MEDIA row (M6 step 412). */
    fun parcelVideoState(): ParcelVideoState =
        parcelVideoStateOf(mediaImpls[PARCEL_MEDIA_KEY])

    /** Drop the parcel feed whole (region change / disconnect). */
    private fun clearParcelMediaFeed() {
        parcelMediaFeed = null
        parcelPlaybackFeed = MediaPlayback()
        parcelControlFeed = UserMediaControl.FOLLOW
        parcelMusicOnFeed = false
        parcelMusicVolumeFeed = 0f
        parcelConnectedFeed = false
        parcelPendingSeekSeconds = null
        parcelLastSeekSeconds = Float.NaN
        parcelLastSeekUrl = null
        parcelRestartFailed = false
    }

    /**
     * Navigations this viewer made whose sim
     * echo has not landed (M6 step 406): the
     * plan step reads them so the standing
     * entry does not navigate the impl
     * straight back; [snapshot] prunes each
     * once its entry moves. Per-region like
     * the registry.
     */
    private val mediaSelfNavigated =
        HashMap<MediaFaceKey, MediaSelfNavigation>()

    /** Self-navigations still awaiting the sim's echo. */
    val mediaSelfNavigatedCount: Int get() = mediaSelfNavigated.size

    /** Decoded media frames waiting for the scene's GPU upload. */
    private val mediaFrameQueue = ArrayDeque<MediaFrameUpload>()

    /** Media frames dropped because the queue was full (decoder outrunning the scene). */
    var mediaFramesDropped: Int = 0
        private set

    /**
     * Queue decoder commands for the hook and
     * fold their bookkeeping into the impls:
     * a Start marks the impl's source as
     * standing (so the vendored pause/start
     * memory semantics are real — never
     * PLAYING, only a frame does that), a
     * Stop clears it. Delivery drains on the
     * next [snapshot], one delivery point on
     * the snapshot thread; [disconnect]
     * delivers directly, its last chance.
     */
    private fun queueMediaDecoderCommands(
        commands: List<MediaDecoderCommand>,
    ) {
        if (commands.isEmpty()) return
        for (command in commands) {
            when (command) {
                is MediaDecoderCommand.Start -> {
                    mediaDecoderStarts++
                    mediaImpls[command.key]?.let { impl ->
                        if (!impl.hasSource) {
                            mediaImpls = mediaImpls +
                                (command.key to
                                    impl.copy(hasSource = true))
                        }
                    }
                }
                is MediaDecoderCommand.Stop -> {
                    mediaDecoderStops++
                    mediaImpls[command.key]?.let { impl ->
                        if (impl.hasSource) {
                            mediaImpls = mediaImpls +
                                (command.key to
                                    impl.copy(hasSource = false))
                        }
                    }
                }
                else -> Unit
            }
        }
        pendingMediaDecoderCommands += commands
    }

    /** Hand every queued decoder command to the hook, if wired. */
    private fun deliverMediaDecoderCommands() {
        if (pendingMediaDecoderCommands.isEmpty()) return
        val commands = pendingMediaDecoderCommands.toList()
        pendingMediaDecoderCommands.clear()
        mediaDecoderCommands?.invoke(commands)
    }

    /**
     * One decoder death reported by the
     * platform frame source (M6 step 409):
     * the decoder for the face on [url] died.
     * [MediaDecoderManager.markFailed] bounds
     * the retry; when the budget runs out the
     * impl retires through the vendored
     * `onPluginExited` + failed and nothing
     * restarts it until the entry moves or
     * the wearer presses PLAY. A stale report
     * (no live decoder on that URL) or a
     * disconnected session answers false and
     * retires nothing. URLs are never logged.
     */
    fun reportMediaDecoderFailure(
        objectId: UUID,
        faceIndex: Int,
        url: String,
    ): Boolean {
        if (state != ViewerSessionState.CONNECTED) return false
        val key = MediaFaceKey(objectId, faceIndex)
        val failure = mediaDecoderManager.markFailed(
            key, url, mediaDecoderClockMs(),
        ) ?: return false
        mediaDecoderFailures++
        // The dead decoder's position stands
        // for nothing (M6 step 419), and
        // neither does its history (step 422).
        mediaPositions.remove(key)
        mediaHistories.remove(key)
        if (failure.exhausted) {
            mediaDecoderExhausted++
            mediaImpls[key]?.let { impl ->
                mediaImpls = mediaImpls + (key to
                    ObjectMediaPlayback.onPluginExited(impl)
                        .copy(failed = true))
            }
        } else {
            // The source is gone until the retry
            // starts a new one.
            mediaImpls[key]?.let { impl ->
                if (impl.hasSource) {
                    mediaImpls = mediaImpls +
                        (key to impl.copy(hasSource = false))
                }
            }
        }
        return true
    }

    /**
     * Land one ObjectMedia capability answer
     * (M6 step 404): the store rebuilds the
     * object's per-face media texture ids
     * (stable across re-fetches) and entries,
     * and bumps its version so the next
     * snapshot plans the impls. Ignored after
     * [disconnect].
     */
    fun applyObjectMedia(
        objectId: UUID,
        entries: List<MediaEntry?>,
        versionString: String,
    ) {
        if (state != ViewerSessionState.CONNECTED) return
        store.applyObjectMedia(objectId, entries, versionString)
    }

    /**
     * Land one HEAD-probe answer (M6 step 405):
     * the impl standing for [key] takes
     * [plugin] — which decoder the frame source
     * must start for it — when it is still on
     * the probed [url]. A stale answer (the
     * impl navigated, unloaded, or left with
     * the region meanwhile), an UNKNOWN plugin
     * (a type with no decoder — the tracker
     * remembers it, the impl is untouched), or
     * a disconnected session applies nothing
     * and answers false. A plugin change needs
     * a new texture, the trunk's navigateTo
     * rule: the old frame (none yet, by
     * construction — only LOADING impls probe)
     * never shows through the new decoder.
     * The plan step preserves a standing
     * plugin the scheme alone cannot resolve,
     * so the answer survives later snapshots.
     */
    fun applyMediaPlugin(
        key: MediaFaceKey,
        url: String,
        plugin: ObjectMediaPlayback.MediaPlugin,
    ): Boolean {
        if (state != ViewerSessionState.CONNECTED) return false
        if (plugin == ObjectMediaPlayback.MediaPlugin.UNKNOWN) return false
        val impl = mediaImpls[key] ?: return false
        if (impl.currentUrl != url) return false
        if (impl.plugin == plugin) return true
        mediaImpls = mediaImpls + (key to impl.copy(
            plugin = plugin,
            needsNewTexture = true,
        ))
        return true
    }

    /**
     * One user navigation of a media face (M6
     * step 406 — docs/M6-MEDIA-NAVIGATE.md):
     * the decoder chunk reports the URL the
     * wearer navigated to (a clicked link, a
     * redirect the page itself made), and
     * [decideMediaNavigate] applies the
     * trunk's rule against the standing entry
     * and impl — allowed navigations load
     * through `navigateTo` (LOADING; only a
     * decoded frame makes PLAYING) and queue
     * the ObjectMediaNavigate POST through
     * [mediaNavigatePost]; blocked ones
     * (whitelist or `perms_interact`) bounce
     * back to the current URL, else the home
     * URL, else fail + unload, and POST
     * nothing. Ownership and group membership
     * are read off the standing object
     * (`ownerId` vs the agent id, `groupId`
     * vs [agentGroupIds] — M6 step 408); an
     * unknown group id is not membership.
     * Returns the
     * outcome, or null when disconnected or
     * no entry/impl stands for the face
     * (nothing to navigate). The accepted /
     * bounced URL is remembered as a
     * self-navigation so the next plan step
     * does not revert it before the sim's
     * echo lands.
     */
    fun navigateMedia(
        objectId: UUID,
        faceIndex: Int,
        candidateUrl: String,
    ): MediaNavigateOutcome? {
        if (state != ViewerSessionState.CONNECTED) return null
        val key = MediaFaceKey(objectId, faceIndex)
        val impl = mediaImpls[key] ?: return null
        val obj = store.findByFullId(objectId) ?: return null
        val entry = obj.mediaEntries.getOrNull(faceIndex) ?: return null
        val isOwner = agentUuid != null && obj.ownerId == agentUuid
        val isGroupMember =
            mediaGroupMember(obj.groupId, agentGroupIds)
        val decision = decideMediaNavigate(
            entry, impl, candidateUrl, isOwner, isGroupMember,
        )
        // M6 step 409: a fresh navigation is a
        // fresh attempt — a retired (failed)
        // impl's decoder may start again.
        mediaImpls = mediaImpls + (key to
            if (decision.outcome ==
                MediaNavigateOutcome.FAILED
            ) {
                decision.impl
            } else {
                decision.impl.copy(failed = false)
            })
        val entryUrl = ObjectMediaPlayback.effectiveUrl(entry)
        when (decision.outcome) {
            MediaNavigateOutcome.ACCEPTED -> {
                // The old decoder's position dies
                // with its URL (M6 step 419), and
                // its history with its decoder
                // (step 422 — the replacement
                // starts a fresh list).
                mediaPositions.remove(key)
                mediaHistories.remove(key)
                mediaSelfNavigated[key] = MediaSelfNavigation(
                    decision.postUrl!!, entryUrl,
                )
                mediaNavigatePost?.invoke(
                    MediaNavigateRequest(key, decision.postUrl),
                )
            }
            MediaNavigateOutcome.BOUNCED -> {
                mediaSelfNavigated[key] = MediaSelfNavigation(
                    decision.bounceUrl!!, entryUrl,
                )
            }
            MediaNavigateOutcome.FAILED -> {
                mediaPositions.remove(key)
                mediaHistories.remove(key)
                mediaSelfNavigated.remove(key)
            }
        }
        return decision.outcome
    }

    /**
     * One wearer control action on a media
     * face (M6 step 407 —
     * docs/M6-MEDIA-CONTROLS.md): PLAY loads
     * or resumes, PAUSE/STOP/SEEK go through
     * the vendored helpers, all gated on the
     * entry's `perms_control` by
     * [decideMediaControl]. An applied action
     * queues its decoder command through
     * [mediaControlCommand]; PLAY never makes
     * PLAYING — only a decoded frame does.
     * Ownership and group membership read
     * off the standing object (M6 step 408).
     * Returns the outcome, or null when
     * disconnected or no entry/impl stands.
     */
    fun controlMedia(
        objectId: UUID,
        faceIndex: Int,
        action: MediaControlAction,
        seekSeconds: Float = 0f,
    ): MediaControlOutcome? {
        if (state != ViewerSessionState.CONNECTED) return null
        val key = MediaFaceKey(objectId, faceIndex)
        val impl = mediaImpls[key] ?: return null
        val obj = store.findByFullId(objectId) ?: return null
        val entry = obj.mediaEntries.getOrNull(faceIndex) ?: return null
        val isOwner = agentUuid != null && obj.ownerId == agentUuid
        val isGroupMember =
            mediaGroupMember(obj.groupId, agentGroupIds)
        val decision = decideMediaControl(
            entry, impl, action, seekSeconds, isOwner, isGroupMember,
        )
        when (decision.outcome) {
            MediaControlOutcome.APPLIED -> {
                // A stopped decoder reports no
                // position (M6 step 419) and
                // keeps no history (step 422).
                if (action == MediaControlAction.STOP) {
                    mediaPositions.remove(key)
                    mediaHistories.remove(key)
                }
                // M6 step 409: PLAY is a fresh
                // attempt for a retired impl.
                mediaImpls = mediaImpls + (key to
                    if (action == MediaControlAction.PLAY) {
                        decision.impl.copy(failed = false)
                    } else {
                        decision.impl
                    })
                mediaControlsApplied++
                val command = MediaControlCommand(
                    key, action,
                    if (action == MediaControlAction.SEEK) {
                        seekSeconds
                    } else {
                        null
                    },
                )
                mediaControlCommand?.invoke(command)
                // M6 step 409: the live decoder
                // takes the action too (pause /
                // stop / seek now; play resumes or
                // starts through the snapshot
                // reconcile, one start path).
                queueMediaDecoderCommands(
                    mediaDecoderManager.applyControl(command),
                )
            }
            MediaControlOutcome.REFUSED_PERMS ->
                mediaControlsRefused++
            else -> Unit
        }
        return decision.outcome
    }

    /** Forward one touch phase to the hook, counted by phase. */
    private fun forwardMediaTouch(delivery: MediaClickDelivery) {
        if (mediaTouchDelivery == null) return
        when (delivery.phase) {
            MediaTouchPhase.DOWN -> mediaClicksForwarded++
            MediaTouchPhase.MOVE -> mediaDragMovesForwarded++
            MediaTouchPhase.UP -> mediaTouchUpsForwarded++
            MediaTouchPhase.CANCEL ->
                mediaTouchCancelsForwarded++
        }
        mediaTouchDelivery?.invoke(delivery)
    }

    /**
     * Begin the held touch a DELIVERED press
     * owes a live page (M6 step 414): DOWN
     * forwards at once and stands until
     * [moveMediaTouch] / [endMediaTouch].
     * A face that is not a live WEB page
     * (VIDEO, loading, paused, failed)
     * begins nothing — steps 411/413
     * forwarded a down+up the source then
     * dropped under its own guards; now
     * nothing is claimed and the object
     * drag stands. No hook wired: nothing
     * begins either, so a hold is never
     * suppressed for a page nobody can
     * reach.
     */
    private fun beginMediaTouch(
        key: MediaFaceKey,
        struckObjectId: UUID,
        struckFaceIndex: Int,
        impl: MediaImplState,
        stU: Float,
        stV: Float,
    ) {
        if (mediaTouchDelivery == null) return
        if (!mediaPageLive(impl)) return
        val down = mediaDrag.begin(
            key, struckObjectId, struckFaceIndex,
            impl.currentUrl, stU, stV,
            impl.textureWidth, impl.textureHeight,
        ) { cancel -> forwardMediaTouch(cancel) } ?: return
        forwardMediaTouch(down)
    }

    /**
     * One held-pointer update for the
     * standing media touch (M6 step 414):
     * the caller passes the fresh hit's st
     * only while the pointer still strikes
     * the same face; null st (pointer off
     * the face, or on another object) moves
     * nothing and the touch stands. A page
     * that died, lost focus, or moved URL
     * under the hold cancels the touch
     * whole. Answers true while the touch
     * stands — the caller suppresses the
     * object-drag update for the hold.
     */
    fun moveMediaTouch(
        objectId: UUID?,
        faceIndex: Int,
        stU: Float?,
        stV: Float?,
    ): Boolean {
        if (!mediaDrag.active) return false
        if (objectId != mediaDrag.struckObjectId ||
            faceIndex != mediaDrag.struckFaceIndex
        ) {
            return true
        }
        val impl = mediaDrag.activeKey?.let { mediaImpls[it] }
        if (!mediaPageLive(impl) || impl?.focused != true ||
            impl.currentUrl != mediaDrag.pinnedUrl()
        ) {
            endMediaTouch(cancel = true)
            return false
        }
        if (stU != null && stV != null) {
            mediaDrag.move(stU, stV)?.let { move ->
                forwardMediaTouch(move)
            }
        }
        return true
    }

    /**
     * End the standing media touch (M6 step
     * 414): UP on the trigger release (a
     * hold under the threshold is the tap
     * click steps 411/413 delivered),
     * CANCEL when the hold is taken away
     * (panel opening, page death,
     * disconnect). Answers whether a touch
     * stood.
     */
    fun endMediaTouch(cancel: Boolean = false): Boolean {
        val end = mediaDrag.end(cancel) ?: return false
        forwardMediaTouch(end)
        return true
    }

    /**
     * One wearer click on a media face (M6
     * step 407): [decideMediaClick] gates on
     * `perms_interact`, focuses the face
     * (unfocusing every other media face —
     * one focused face at a time), and
     * delivers the mouseDown only when the
     * vendored first-click rule allows. A
     * DELIVERED click carrying the hit's
     * TE-transformed ([stU], [stV]) forwards
     * through [mediaTouchDelivery] into the
     * live page (M6 step 411); FOCUS_ONLY and
     * REFUSED_PERMS forward nothing, and a
     * click with no hit point (null st)
     * decides and focuses but reaches no
     * page. Returns the outcome, or null when
     * disconnected or no entry/impl stands.
     */
    fun clickMedia(
        objectId: UUID,
        faceIndex: Int,
        stU: Float? = null,
        stV: Float? = null,
    ): MediaClickOutcome? {
        if (state != ViewerSessionState.CONNECTED) return null
        val key = MediaFaceKey(objectId, faceIndex)
        val impl = mediaImpls[key] ?: return null
        val obj = store.findByFullId(objectId) ?: return null
        val entry = obj.mediaEntries.getOrNull(faceIndex) ?: return null
        val isOwner = agentUuid != null && obj.ownerId == agentUuid
        val isGroupMember =
            mediaGroupMember(obj.groupId, agentGroupIds)
        val decision = decideMediaClick(
            entry, impl, mediaFirstClickSettingAllows,
            isOwner, isGroupMember,
        )
        when (decision.outcome) {
            MediaClickOutcome.DELIVERED -> mediaClicksDelivered++
            MediaClickOutcome.FOCUS_ONLY -> mediaClicksFocusOnly++
            MediaClickOutcome.REFUSED_PERMS -> return decision.outcome
        }
        mediaImpls = mediaImpls.mapValues { (k, v) ->
            when {
                k == key -> decision.impl
                v.focused -> v.copy(focused = false)
                else -> v
            }
        }
        // M6 steps 411/414: a delivered press
        // with a hit point begins the held
        // touch on the live page (DOWN now,
        // MOVE/UP as the hold plays out);
        // FOCUS_ONLY and REFUSED_PERMS begin
        // nothing, and a face that is not a
        // live WEB page begins nothing either.
        if (decision.outcome == MediaClickOutcome.DELIVERED &&
            stU != null && stV != null
        ) {
            beginMediaTouch(
                key, objectId, faceIndex, impl, stU, stV,
            )
        }
        return decision.outcome
    }

    /**
     * One wearer click on a face that may show
     * the parcel page (M6 step 413 —
     * docs/M6-PARCEL-MEDIA-CLICK.md): the struck
     * face's TextureEntry texture is read from
     * the store and [decideParcelMediaClick]
     * answers only for a live parcel page
     * behind that face (WEB, PLAYING, frame
     * landed). The first click focuses the
     * parcel page, unfocusing every object-media
     * face (one focused surface at a time); a
     * click on the focused page forwards
     * through [mediaTouchDelivery] under
     * [PARCEL_MEDIA_KEY] exactly as step 411
     * forwards an object face's. Returns null
     * when the tap is not the parcel page's —
     * the caller leaves it unconsumed.
     */
    fun clickParcelMedia(
        objectId: UUID,
        faceIndex: Int,
        stU: Float,
        stV: Float,
    ): ParcelMediaClickOutcome? {
        if (state != ViewerSessionState.CONNECTED) return null
        val impl = mediaImpls[PARCEL_MEDIA_KEY] ?: return null
        val obj = store.findByFullId(objectId) ?: return null
        if (obj.isAvatar) return null
        val faceTextureId =
            obj.textures?.face(faceIndex)?.textureId
        val decision = decideParcelMediaClick(
            impl, faceTextureId,
        ) ?: return null
        when (decision.outcome) {
            ParcelMediaClickOutcome.DELIVERED ->
                parcelMediaClicksDelivered++
            ParcelMediaClickOutcome.FOCUS_ONLY ->
                parcelMediaClicksFocusOnly++
        }
        mediaImpls = mediaImpls.mapValues { (k, v) ->
            when {
                k == PARCEL_MEDIA_KEY -> decision.impl
                v.focused -> v.copy(focused = false)
                else -> v
            }
        }
        if (decision.outcome ==
            ParcelMediaClickOutcome.DELIVERED
        ) {
            // M6 step 414: the parcel page takes
            // the same held touch under its
            // synthetic key; the struck prim is
            // remembered for move validation.
            beginMediaTouch(
                PARCEL_MEDIA_KEY, objectId, faceIndex,
                impl, stU, stV,
            )
        }
        return decision.outcome
    }

    /**
     * The focused live page a key would
     * land on (M6 step 415): the one impl
     * standing focused (steps 407/413 keep
     * one focused surface at a time) while
     * it is a live WEB page — a focused
     * VIDEO, loading, paused or failed
     * face takes no keys, and neither does
     * an unfocused page, however live.
     */
    fun focusedMediaPage(): MediaKeyTarget? {
        if (state != ViewerSessionState.CONNECTED) return null
        val (key, impl) = mediaImpls.entries
            .firstOrNull { it.value.focused } ?: return null
        if (!mediaPageLive(impl)) return null
        return MediaKeyTarget(key, impl.currentUrl)
    }

    /**
     * Type one keyboard action into the
     * focused live page (M6 step 415):
     * forwards through [mediaKeyDelivery]
     * with the page's URL pinned, counted.
     * Answers false — forwarding nothing —
     * when disconnected, no hook stands,
     * or no focused live page stands, so
     * the caller never mirrors a keystroke
     * no page received.
     */
    fun typeMediaKey(action: MediaKeyAction): Boolean {
        val hook = mediaKeyDelivery ?: return false
        val target = focusedMediaPage() ?: return false
        mediaKeysForwarded++
        hook(
            MediaKeyDelivery(target.key, target.url, action),
        )
        return true
    }

    /** The viewer-local volume standing for a media face (M6 step 407). */
    fun mediaVolume(objectId: UUID, faceIndex: Int): Float =
        mediaVolumes[MediaFaceKey(objectId, faceIndex)]
            ?: MEDIA_VOLUME_DEFAULT

    /**
     * The control rows for one object's
     * media faces (M6 step 417 —
     * docs/M6-MEDIA-CONTROLS-PANEL.md): one
     * per face whose entry and impl both
     * stand, empty when the object is gone
     * or carries no media — the inspector's
     * MEDIA button and its panel read this,
     * so the button never shows for a face
     * [controlMedia] would answer null on.
     */
    fun mediaControlRows(objectId: UUID): List<MediaFaceControls> {
        val obj = store.findByFullId(objectId) ?: return emptyList()
        val impls = HashMap<Int, MediaImplState>()
        val volumes = HashMap<Int, Float>()
        val positions = HashMap<Int, MediaDecoderPosition>()
        val histories = HashMap<Int, MediaDecoderHistory>()
        for ((key, impl) in mediaImpls) {
            if (key.objectId == objectId) {
                impls[key.faceIndex] = impl
                mediaVolumes[key]?.let { volumes[key.faceIndex] = it }
                mediaPositions[key]?.let {
                    positions[key.faceIndex] = it
                }
                mediaHistories[key]?.let {
                    histories[key.faceIndex] = it
                }
            }
        }
        return mediaFaceControls(
            obj.mediaEntries, impls, volumes, positions,
            histories,
        )
    }

    /**
     * One decoder position report (M6 step
     * 419 — docs/M6-MEDIA-SEEK.md): accepted
     * only for the standing VIDEO impl on
     * the reported URL while it plays or
     * stands paused — a WEB face, a replaced
     * decoder, a stopped/loading impl and a
     * disconnected session all refuse, so a
     * position is never invented or carried
     * across URLs. Returns whether it stood.
     */
    fun reportMediaPosition(
        objectId: UUID,
        faceIndex: Int,
        url: String,
        positionMs: Int,
        durationMs: Int,
    ): Boolean {
        if (state != ViewerSessionState.CONNECTED) return false
        val key = MediaFaceKey(objectId, faceIndex)
        val impl = mediaImpls[key] ?: return false
        if (impl.currentUrl != url) return false
        if (impl.plugin !=
            ObjectMediaPlayback.MediaPlugin.VIDEO
        ) {
            return false
        }
        if (impl.state !=
            ObjectMediaPlayback.MediaPlaybackState.PLAYING &&
            impl.state !=
            ObjectMediaPlayback.MediaPlaybackState.PAUSED
        ) {
            return false
        }
        val position = mediaDecoderPosition(
            url, positionMs, durationMs,
        ) ?: return false
        mediaPositions[key] = position
        return true
    }

    /** The standing reported position for a face (M6 step 419), if any. */
    fun mediaPosition(
        objectId: UUID,
        faceIndex: Int,
    ): MediaDecoderPosition? =
        mediaPositions[MediaFaceKey(objectId, faceIndex)]

    /**
     * One relative seek (M6 step 419): from
     * the decoder-reported position only —
     * no position, no seek, nothing invented
     * — through [controlMedia]'s SEEK, so
     * `perms_control` gates it exactly like
     * PLAY/PAUSE/STOP. The standing position
     * moves only when the decoder next
     * reports (a frame, the seek-complete,
     * or the pause), never on the order.
     */
    fun seekMediaBy(
        objectId: UUID,
        faceIndex: Int,
        deltaSeconds: Float,
    ): MediaSeekDecision {
        val key = MediaFaceKey(objectId, faceIndex)
        val impl = mediaImpls[key]
            ?: return MediaSeekDecision(null, null)
        val position = mediaPositions[key]
            ?.takeIf { it.url == impl.currentUrl }
            ?: return MediaSeekDecision(null, null)
        val target = mediaSeekTarget(position, deltaSeconds)
            ?: return MediaSeekDecision(
                MediaControlOutcome.INVALID_VALUE, null,
            )
        val outcome = controlMedia(
            objectId, faceIndex,
            MediaControlAction.SEEK, target,
        )
        return MediaSeekDecision(outcome, target)
    }

    /**
     * One decoder history report (M6 step
     * 422 — docs/M6-MEDIA-HISTORY.md):
     * accepted only for the standing WEB
     * impl on the reported URL while it
     * plays or stands paused — a VIDEO
     * face, a replaced decoder, a
     * stopped/loading impl and a
     * disconnected session all refuse, so
     * a history is never invented or
     * carried across URLs. The parcel
     * page reports under its synthetic
     * key too; no panel moves it yet
     * (recorded in the doc). Returns
     * whether it stood.
     */
    fun reportMediaHistory(
        objectId: UUID,
        faceIndex: Int,
        url: String,
        canGoBack: Boolean,
        canGoForward: Boolean,
        backUrl: String?,
        forwardUrl: String?,
    ): Boolean {
        if (state != ViewerSessionState.CONNECTED) return false
        val key = MediaFaceKey(objectId, faceIndex)
        val impl = mediaImpls[key] ?: return false
        if (impl.currentUrl != url) return false
        if (impl.plugin !=
            ObjectMediaPlayback.MediaPlugin.WEB
        ) {
            return false
        }
        if (impl.state !=
            ObjectMediaPlayback.MediaPlaybackState.PLAYING &&
            impl.state !=
            ObjectMediaPlayback.MediaPlaybackState.PAUSED
        ) {
            return false
        }
        val history = mediaDecoderHistory(
            url, canGoBack, canGoForward, backUrl, forwardUrl,
        ) ?: return false
        mediaHistories[key] = history
        return true
    }

    /** The standing reported history for a face (M6 step 422), if any. */
    fun mediaHistory(
        objectId: UUID,
        faceIndex: Int,
    ): MediaDecoderHistory? =
        mediaHistories[MediaFaceKey(objectId, faceIndex)]

    /**
     * One back/forward history move (M6
     * step 422): the reported target is
     * gated by [mediaHistoryMove] BEFORE
     * the platform is told anything, so
     * a refused move leaves the page
     * standing. A different object
     * document reports through
     * [navigateMedia] — whitelist /
     * `perms_interact` / bounce /
     * ObjectMediaNavigate POST, step
     * 406's whole gate — and only its
     * decision moves the impl (accepted
     * replaces the decoder and its list;
     * bounced leaves the page and its
     * history standing). The standing
     * document goes in place through
     * [mediaHistoryMove]'s hook, whose
     * source re-gates on its fresh list.
     * No history, an unnamed target and
     * a blocked target move nothing.
     */
    fun moveMediaHistory(
        objectId: UUID,
        faceIndex: Int,
        direction: MediaHistoryDirection,
    ): MediaHistoryDecision {
        if (state != ViewerSessionState.CONNECTED) {
            return MediaHistoryDecision(null)
        }
        val key = MediaFaceKey(objectId, faceIndex)
        val impl = mediaImpls[key]
            ?: return MediaHistoryDecision(null)
        val obj = store.findByFullId(objectId)
            ?: return MediaHistoryDecision(null)
        if (obj.mediaEntries.getOrNull(faceIndex) == null) {
            return MediaHistoryDecision(null)
        }
        val history = mediaHistories[key]
        val paused = impl.state ==
            ObjectMediaPlayback.MediaPlaybackState.PAUSED ||
            impl.previousState ==
            ObjectMediaPlayback.MediaPlaybackState.PAUSED
        val move = mediaHistoryMove(
            impl.currentUrl, history, direction,
            objectMedia = true, paused = paused,
        )
        val target = history?.target(direction)
        return when (move) {
            MediaHistoryMove.GO_IN_PLACE -> {
                val hook = mediaHistoryMove
                    ?: return MediaHistoryDecision(
                        MediaHistoryMove.UNKNOWN_TARGET, target,
                    )
                mediaHistoryMovesInPlace++
                hook(key, impl.currentUrl, direction)
                MediaHistoryDecision(move, target)
            }
            MediaHistoryMove.REPORT_TO_SESSION -> {
                mediaHistoryMovesReported++
                val outcome = navigateMedia(
                    objectId, faceIndex, target!!,
                )
                MediaHistoryDecision(move, target, outcome)
            }
            else -> MediaHistoryDecision(move, target)
        }
    }

    /**
     * Set a media face's viewer-local volume
     * (M6 step 407): clamped 0..1, NaN
     * refused, no perms gate (it changes only
     * what this wearer hears). An applied set
     * queues its decoder command. Returns
     * the volume now standing, or null when
     * disconnected, no impl stands, or the
     * value cannot stand.
     */
    fun setMediaVolume(
        objectId: UUID,
        faceIndex: Int,
        volume: Float,
    ): Float? {
        if (state != ViewerSessionState.CONNECTED) return null
        val key = MediaFaceKey(objectId, faceIndex)
        if (key !in mediaImpls) return null
        val clamped = clampMediaVolume(volume) ?: return null
        mediaVolumes[key] = clamped
        val command = MediaControlCommand(
            key, MediaControlAction.VOLUME, clamped,
        )
        mediaControlCommand?.invoke(command)
        // M6 step 409: a live decoder hears it
        // now; a future Start carries the
        // standing volume.
        queueMediaDecoderCommands(
            mediaDecoderManager.applyControl(command),
        )
        return clamped
    }

    /**
     * Submit one decoded media frame (M6 step
     * 404 — the seam the trunk's
     * `ViewerSession.submitMediaFrame` names):
     * the decoder chunk (WebView / MediaPlayer)
     * calls this per frame; the first frame
     * moves the impl LOADING → PLAYING
     * ([ObjectMediaPlayback.onFrameArrived]),
     * which is what switches the face to its
     * media texture on the next snapshot, and
     * the frame queues for the scene's
     * `GpuTextures.updateMediaFrame` upload.
     * Returns false — queuing nothing — when
     * disconnected, when no impl stands for the
     * face, or when the frame is invalid. The
     * queue is bounded: a decoder outrunning
     * the scene drops its oldest frames (counted
     * in [mediaFramesDropped]) rather than
     * growing without bound.
     */
    fun submitMediaFrame(
        objectId: UUID,
        faceIndex: Int,
        frame: MediaFrame,
    ): Boolean {
        if (state != ViewerSessionState.CONNECTED) return false
        if (!frame.isValid) return false
        val key = MediaFaceKey(objectId, faceIndex)
        val impl = mediaImpls[key] ?: return false
        val clearFirst = impl.needsNewTexture
        // M6 step 407: a pause saved before the
        // first frame (the vendored pause's
        // no-source memory) resumes as PAUSED,
        // not PLAYING — the frame still uploads,
        // the face still switches, playback
        // waits for the wearer's PLAY.
        val arrived = ObjectMediaPlayback.onFrameArrived(impl)
        val resumed = if (
            impl.previousState ==
            ObjectMediaPlayback.MediaPlaybackState.PAUSED &&
            arrived.state ==
            ObjectMediaPlayback.MediaPlaybackState.PLAYING
        ) {
            arrived.copy(
                state = ObjectMediaPlayback
                    .MediaPlaybackState.PAUSED,
                previousState = null,
            )
        } else {
            arrived
        }
        mediaImpls = mediaImpls + (key to ObjectMediaPlayback
            .onTextureCreated(resumed))
        // M6 step 409: a frame proves the
        // decoder; its failure budget clears.
        mediaDecoderManager.markFrame(
            key, impl.currentUrl, mediaDecoderClockMs(),
        )
        if (mediaFrameQueue.size >= MAX_QUEUED_MEDIA_FRAMES) {
            mediaFrameQueue.removeFirst()
            mediaFramesDropped++
        }
        mediaFrameQueue.addLast(
            MediaFrameUpload(
                impl.mediaTextureId, frame,
                impl.backgroundColorArgb, clearFirst,
            ),
        )
        return true
    }

    /**
     * Feed one raw simulator message into the store. Returns the
     * local ids the viewer should request in full (the store's
     * answer — motion for an unknown object, cached ids never
     * seen). Ignored after [disconnect]: a dead session takes no
     * more world.
     */
    fun process(rx: Received): List<Long> {
        if (state != ViewerSessionState.CONNECTED) return emptyList()
        return store.process(rx)
    }

    /**
     * The latest snapshot for the renderer, or null when
     * disconnected. Objects are listed with their WORLD
     * transforms resolved (linkset parents composed); an object
     * whose parent chain is broken (parent not yet seen) is left
     * out until its parent arrives — it has no placeable
     * position, and the sync must never draw it parent-relative.
     * The snapshot carries the store's version, so the sync
     * re-runs when the world changes.
     */
    fun snapshot(): WorldSnapshot? {
        if (state != ViewerSessionState.CONNECTED) return null
        val objects = ArrayList<SimObject>()
        for (o in store.snapshot()) {
            if (o.parentId == 0L) {
                objects += o
                continue
            }
            val (pos, rot) = store.worldTransform(o) ?: continue
            objects += o.copy(position = pos, rotation = rot)
        }
        // M6 step 388: the cached GLTF material
        // overrides ride the snapshot, so the sync
        // rebuilds a drawn object when they land or
        // clear and the scene resolves faces through
        // them. Objects with none stay out of the map.
        val overrides = HashMap<Long, Map<Int, MaterialOverride>>()
        for (o in objects) {
            store.overridesFor(o.localId)?.let { overrides[o.localId] = it }
        }
        // M6 step 389: the arrived base materials
        // ride the snapshot beside the overrides, so
        // a base asset landing rebuilds its drawn
        // objects and faces resolve through it.
        // Asking the hook is what starts each fetch.
        val baseMaterials = baseMaterialFetch
            ?.let { arrivedBaseMaterials(objects, it) }
            ?: emptyMap()
        // M6 step 399: the day cycle re-samples at the
        // trunk's 1 Hz, so the snapshot's environment moves
        // with the sun between fetches; the sync's content
        // change-check notices it on its next run.
        environmentResampler?.let { resampler ->
            environment = resampler.current(
                environmentClockSeconds(), environmentClockNanos(),
            )
        }
        // M6 step 404: ask the fetch hook for due
        // ObjectMedia versions (cheap every frame —
        // the tracker folds fetched/in-flight/retry),
        // step the impl registry over the fetched
        // entries, and drain the decoded-frame queue
        // for the scene's GPU upload.
        objectMediaFetch?.invoke(objects)
        // M6 step 408: ask the group-id hook
        // for media objects whose group bit
        // could decide a perms verdict (cheap
        // every frame — the tracker folds
        // asked/resolved/retry).
        mediaGroupIdRequest?.invoke(objects)
        // M6 step 406: prune self-navigations
        // whose entry has moved — to our URL
        // (the sim's echo landed) or anywhere
        // else (someone else navigated, or the
        // entry unloaded) — and protect the
        // rest from the plan navigating back.
        if (mediaSelfNavigated.isNotEmpty()) {
            val byId = objects.associateBy { it.fullId }
            mediaSelfNavigated.entries.removeAll { (key, self) ->
                val entry = byId[key.objectId]
                    ?.mediaEntries?.getOrNull(key.faceIndex)
                entry == null ||
                    ObjectMediaPlayback.effectiveUrl(entry) != self.entryUrl
            }
        }
        // M6 step 412: the parcel impl standing
        // from the last snapshot (frame, plugin,
        // failure all ride it) steps over the
        // parcel feed and merges into the registry
        // the plan rebuilt from objects alone.
        val parcelPrevious = mediaImpls[PARCEL_MEDIA_KEY]
        val mediaPlan = planMediaImpls(
            objects, mediaImpls,
            parcelMediaAutoPlayEnabled, tentativeMediaAutoPlay,
            mediaSelfNavigated,
        )
        val parcelImpl = stepParcelMediaImpl(
            previous = parcelPrevious,
            media = if (parcelConnectedFeed) {
                parcelMediaFeed
            } else {
                null
            },
            playback = parcelPlaybackFeed,
            control = parcelControlFeed,
            musicOn = parcelMusicOnFeed,
            seekSeconds = parcelPendingSeekSeconds,
            restartFailed = parcelRestartFailed,
        )
        parcelRestartFailed = false
        mediaImpls = if (parcelImpl != null) {
            mediaPlan.impls + (PARCEL_MEDIA_KEY to parcelImpl)
        } else {
            mediaPlan.impls
        }
        // M6 step 414: a touch whose page
        // died, lost focus, or moved URL
        // under the hold cancels whole — the
        // page must not keep a press this
        // shell no longer stands behind.
        if (mediaDrag.active) {
            val impl = mediaDrag.activeKey?.let { mediaImpls[it] }
            if (!mediaPageLive(impl) ||
                impl?.focused != true ||
                impl.currentUrl != mediaDrag.pinnedUrl()
            ) {
                endMediaTouch(cancel = true)
            }
        }
        val parcelSwitched = parcelMediaFaceSwitched(parcelImpl)
        val playingFaces = if (parcelSwitched && parcelImpl != null) {
            mediaPlan.playingFaces +
                parcelMediaFaces(
                    objects, parcelImpl.mediaTextureId,
                )
        } else {
            mediaPlan.playingFaces
        }
        lastMediaPlan = mediaPlan.copy(
            impls = mediaImpls,
            playingFaces = playingFaces,
        )
        // M6 step 405: ask the HEAD-probe hook
        // for LOADING impls still UNKNOWN (cheap
        // every frame — the tracker folds
        // in-flight/retry/unplayable).
        mediaHeadProbe?.invoke(mediaImpls)
        // M6 step 409: reconcile the decoder
        // sessions against the registry that
        // stands now (cheap every frame — a
        // settled registry orders nothing) and
        // deliver every queued command. An
        // impl whose failure budget ran out
        // retires here if the failure report
        // did not already retire it.
        val decoderReconcile = mediaDecoderManager.reconcile(
            mediaImpls, mediaDecoderClockMs(),
        ) { key ->
            // Step 412: parcel video sounds at the
            // music volume, the parcel media rule.
            if (key == PARCEL_MEDIA_KEY) {
                parcelMusicVolumeFeed
            } else {
                mediaVolumes[key] ?: MEDIA_VOLUME_DEFAULT
            }
        }
        mediaDecodersPendingOverCap =
            decoderReconcile.pendingOverCap
        mediaDecodersPendingRetry =
            decoderReconcile.pendingRetry
        for (key in decoderReconcile.exhausted) {
            mediaImpls[key]?.let { impl ->
                if (!impl.failed) {
                    mediaDecoderExhausted++
                    mediaImpls = mediaImpls + (key to
                        ObjectMediaPlayback
                            .onPluginExited(impl)
                            .copy(failed = true))
                }
            }
        }
        queueMediaDecoderCommands(decoderReconcile.commands)
        // A Start ordered this snapshot carries the
        // pending seek; it must not re-seek a later
        // restart to the same stale TIME.
        if (decoderReconcile.commands.any {
                it is MediaDecoderCommand.Start &&
                    it.key == PARCEL_MEDIA_KEY
            }
        ) {
            parcelPendingSeekSeconds = null
            mediaImpls[PARCEL_MEDIA_KEY]?.let { impl ->
                if (impl.previousTime != 0f) {
                    mediaImpls = mediaImpls +
                        (PARCEL_MEDIA_KEY to
                            impl.copy(previousTime = 0f))
                }
            }
        }
        deliverMediaDecoderCommands()
        val mediaFrames = mediaFrameQueue.toList()
        mediaFrameQueue.clear()
        return WorldSnapshot(
            objects, environment, store.version, overrides, baseMaterials,
            playingFaces, mediaFrames,
            parcelMediaTextureId = if (parcelSwitched) {
                parcelImpl?.mediaTextureId
            } else {
                null
            },
        )
    }

    /**
     * The base-material fetch hook (M6 step 389):
     * asked once per distinct material id in each
     * snapshot, it requests the download and answers
     * the arrived asset or null while pending/failed.
     * RegionConnect wires it to the trunk
     * MaterialFetcher when the caps land and clears
     * it with the circuit; null (no caps yet, or the
     * harness) means no base asset ever arrives and
     * faces resolve override → sDefault, as before.
     */
    var baseMaterialFetch: ((UUID) -> GltfMaterial?)? = null

    /** Our own avatar object, when the simulator has described it. */
    fun ownAvatar(): SimObject? =
        agentUuid?.let { store.findByFullId(it) }

    /**
     * The region changed: forget the old region's objects. The
     * session stays CONNECTED and the environment stands until
     * the new region's fetch replaces it — the trunk's
     * `enterSimulator` clears the scene before the new circuit
     * starts, and its `startCaps` re-fetches the environment
     * after the handshake. Called by [RegionConnect] at the
     * start of a CrossedRegion re-enter, never by the renderer.
     * The viewer time drops too: it is the old sim's clock.
     * The retained LayerData stream drops with it: it is the
     * old region's terrain patches.
     */
    fun clearWorld() {
        store.clear()
        viewerTime = null
        terrainLayers.clear()
        terrainHeightfield.clear()
        terrainInfo = null
        terrainGridX = 0
        terrainGridY = 0
        // The media impls were the old region's
        // objects (M6 step 404): drop them and
        // any queued frames with the world.
        // M6 step 409: the old region's
        // decoders stop with its media; the
        // stops deliver on the next snapshot.
        // M6 step 414: the old region's page
        // releases its press before its
        // decoder stops.
        endMediaTouch(cancel = true)
        queueMediaDecoderCommands(
            mediaDecoderManager.stopAll(),
        )
        mediaImpls = emptyMap()
        lastMediaPlan = null
        mediaFrameQueue.clear()
        mediaSelfNavigated.clear()
        mediaVolumes.clear()
        mediaPositions.clear()
        mediaHistories.clear()
        mediaDecodersPendingOverCap = 0
        mediaDecodersPendingRetry = 0
        // Step 412: the parcel feed was the old
        // region's media; the new parcel re-feeds.
        clearParcelMediaFeed()
    }

    /**
     * Disconnect: the store is cleared, the environment,
     * viewer time and retained LayerData dropped, and the
     * provider goes null. The session cannot be
     * re-connected — log in again for a new one.
     */
    fun disconnect() {
        if (state == ViewerSessionState.DISCONNECTED) return
        state = ViewerSessionState.DISCONNECTED
        baseMaterialFetch = null
        objectMediaFetch = null
        store.clear()
        environment = null
        environmentResampler = null
        viewerTime = null
        terrainLayers.clear()
        terrainHeightfield.clear()
        terrainInfo = null
        terrainGridX = 0
        terrainGridY = 0
        // M6 step 414: the page releases its
        // press before its decoder stops.
        endMediaTouch(cancel = true)
        // M6 step 409: stop every decoder and
        // deliver directly — no snapshot
        // follows a disconnect to drain the
        // queue.
        queueMediaDecoderCommands(
            mediaDecoderManager.stopAll(),
        )
        deliverMediaDecoderCommands()
        mediaDecoderCommands = null
        mediaImpls = emptyMap()
        lastMediaPlan = null
        mediaFrameQueue.clear()
        mediaSelfNavigated.clear()
        mediaNavigatePost = null
        mediaVolumes.clear()
        mediaPositions.clear()
        mediaHistories.clear()
        mediaControlCommand = null
        mediaTouchDelivery = null
        mediaKeyDelivery = null
        mediaHistoryMove = null
        clearParcelMediaFeed()
        mediaHeadProbe = null
        mediaGroupIdRequest = null
        agentGroupIds = emptySet()
    }

    companion object {
        /** Decoded media frames queued for the scene before the oldest drops. */
        const val MAX_QUEUED_MEDIA_FRAMES = 64
    }
}
