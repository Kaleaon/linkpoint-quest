package app.linkpoint.quest.xr

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.CaptureToggles
import app.linkpoint.core.xr.XrCameraRig
import app.linkpoint.quest.render.WorldSnapshot

/**
 * The M2 frame loop — pure Kotlin, no Android imports, no native
 * code, no Filament imports.
 *
 * What it is: the per-frame driver that turns the native frame
 * loop ([NativeXrFrame]) + the stereo frame driver
 * ([StereoFrameDriver]) into rendered frames on the headset. One
 * iteration, in the order the OpenXR 1.x spec wants:
 *
 *   poll events -> wait -> begin -> (shouldRender? locate -> build
 *   pose -> driver renders both eyes through the swapchain ->
 *   copy -> release) -> end (with the projection layer, or empty
 *   when the frame was skipped or shouldRender was false).
 *
 * What it is NOT: the session attach, the swapchain creation, or
 * the renderer. The native frame loop ([NativeXrFrame]) owns the
 * `xrWaitFrame` / `xrBeginFrame` / `xrLocateViews` / `xrEndFrame`
 * calls and the reference spaces; the driver owns the per-eye
 * frames and the swapchain acquire / release cycle; the renderer
 * owns the Filament work. This class only sequences them and
 * counts what happened.
 *
 * Failure discipline (the loop runs on its own thread, so one bad
 * frame must never kill VR):
 * - A session-state event (STOPPING / EXITING / LOSS_PENDING), a
 *   failed wait / begin / end, or [requestStop] stops the loop
 *   ([FrameLoopResult.STOPPED], reason in [stopReason]).
 * - A failed locate, an invalid pose, a skipped driver frame, or
 *   a renderer / copy throw ends the frame empty (begin + end
 *   with no layers, so the runtime keeps its pacing), counts the
 *   frame failed or skipped, and the loop continues to the next
 *   frame — the next wait re-paces it, so a failing frame can
 *   never spin hot.
 * - The swapchain images are released by the driver before
 *   `endFrame` runs (the spec requires release before end), and
 *   the layer's image indices come from a recording adapter
 *   around the swapchain hook — the loop never asks the driver
 *   for them, it records what the driver acquired.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One frame-loop iteration's outcome. */
enum class FrameLoopResult {
    /** Both eyes rendered and the projection layer submitted. */
    RENDERED,

    /** The frame was skipped (invalid pose, or the driver skipped it) — empty frame submitted. */
    SKIPPED,

    /** The runtime asked for no render this tick — empty frame submitted. */
    EMPTY,

    /** A per-frame failure (locate, render, copy) — empty frame submitted, loop continues. */
    FAILED,

    /** The loop stopped (state event, session-level failure, or [FrameLoop.requestStop]). */
    STOPPED,
}

/** The session states that stop the loop. */
private val STOPPING_STATES = setOf(
    XrFrameSessionState.STOPPING,
    XrFrameSessionState.EXITING,
    XrFrameSessionState.LOSS_PENDING,
)

/**
 * The frame loop.
 *
 * [frame] is the native frame loop, [driver] the stereo frame
 * driver, [renderer] the eye renderer (Filament), [swapchain] the
 * acquire / wait / release hook, [copy] the per-frame copy into
 * the swapchain images (null when the renderer draws straight
 * into them — the zero-copy path, see [zeroCopy]), [capture]
 * the M3 per-frame capture feed (null when unwired — the loop
 * renders exactly as before, with no sampling), [face] the M5
 * per-frame face feed (null when unwired — the loop renders
 * exactly as before, with no face sampling). Every solved frame is
 * also driven into the local avatar's Bento bones
 * ([LocalAvatarDrive], `lastDriven`) — with the fresh face frame
 * when one was sampled this iteration, so the driven pose's
 * facial bones move the same frame the face was sampled — and a
 * drive failure never fails the frame, it is counted and the
 * previous driven pose stands.
 *
 * [zeroCopy] is the zero-copy mode: when non-null, the loop
 * renders through [StereoFrameDriver.renderFrameZeroCopy] — no
 * adapter acquire / release and no copy — and the layer's image
 * indices come from the renderer's acquired indices (the
 * platform acquired them inside the Filament `beginFrame`). The
 * [swapchain] hook is then unused for the frame (it is still
 * passed, for the copy path's construction). When null, the
 * copy path runs exactly as before.
 *
 * [panel] is the M2 VR panel (the login form's quad layer, null
 * when unwired — the loop renders exactly as before, with no
 * panel). On a rendered frame the loop asks the panel for its
 * layer from the frame's head pose and hands it to `endFrame`
 * with the projection layer; a hidden panel or a failed panel
 * acquire submits no quad layer, and the frame still renders —
 * a panel failure never fails the frame.
 *
 * [onPanelClick] is the M4 step 4 panel-click delivery: when the
 * sampler's pointer fires a new click, the loop hands it here
 * (loop thread) — the activity wires it to the form's fields.
 * Null when unwired — clicks are then only mirrored in
 * [lastPanelPointer], as before. A handler failure never fails
 * the frame: it is counted ([panelClickFailures]) and the loop
 * continues.
 *
 * Lifecycle: `run()` on a worker thread (it blocks in
 * `xrWaitFrame` between frames), `requestStop()` from the UI
 * thread to end it. `run(maxFrames)` runs at most that many
 * iterations — the harness uses it for deterministic checks.
 * Counters are written by the loop thread only; the activity
 * reads them for the status line.
 */
class FrameLoop(
    private val frame: NativeXrFrame,
    private val driver: StereoFrameDriver,
    private val renderer: StereoEyeRenderer,
    private val swapchain: SwapchainEyeImages,
    private val copy: StereoFrameCopy? = null,
    private val capture: CaptureSampler? = null,
    private val face: FaceSampler? = null,
    private val zeroCopy: ZeroCopyImageIndices? = null,
    private val panel: VrPanelController? = null,
    private val onPanelClick: ((PanelClick) -> Unit)? = null,
    /**
     * The M6 step 2 chat-panel toggle delivery: when the
     * sampler's Y edge fires a new press, the loop hands it here
     * (loop thread) — the activity toggles the chat panel. Null
     * when unwired — presses are then only mirrored in
     * [chatTogglesDelivered]'s count, as the clicks are. A
     * handler failure never fails the frame: it is counted
     * ([chatToggleFailures]) and the loop continues.
     */
    private val onChatToggle: (() -> Unit)? = null,
    /**
     * The M6 step 27 radar-panel toggle delivery: when the
     * sampler's X edge fires a new press, the loop hands it here
     * (loop thread) — the activity toggles the radar panel. Null
     * when unwired — presses are then only mirrored in
     * [radarTogglesDelivered]'s count, as the clicks are. A
     * handler failure never fails the frame: it is counted
     * ([radarToggleFailures]) and the loop continues.
     */
    private val onRadarToggle: (() -> Unit)? = null,
    /**
     * The M6 step 91 per-frame tick (docs/M6-RECORD-TIMEOUT.md):
     * called once per iteration, before any sampling, so a record
     * request whose reply never comes times out on the frame it
     * ages out — the activity checks its pending profile /
     * inspector requests against the clock. Null when unwired.
     * A handler failure never fails the frame: it is counted
     * ([frameTickFailures]) and the loop continues.
     */
    private val onFrameTick: (() -> Unit)? = null,
    /**
     * The wearer's effective capture toggles (docs/M5-CAPTURE-TOGGLE.md):
     * read once per iteration, so a flip takes effect the same
     * frame it happens. Null means no policy — every output on
     * ([CaptureToggles.ALL_ON]), the behaviour callers that
     * predate the toggle keep. The activity passes a provider
     * that resolves the stored toggles against the probed
     * capabilities.
     */
    private val togglesProvider: (() -> CaptureToggles)? = null,
    /**
     * The rig's placement in the region (M2 follow-up,
     * docs/M2-RIG-PLACEMENT.md): read once per iteration, after
     * the capture sample, so the snap-turn offset is this
     * frame's. Null means no placement — the camera stays on
     * the raw LOCAL pose, the pre-placement behaviour (before
     * login, when there is no region connect yet, and the world
     * is sky-only anyway). A non-null placement moves the render
     * camera into region space; the sampler, the panel quad
     * layer, and the indicator plan's input all stay LOCAL, and
     * the indicator plan itself is placed before mirroring.
     */
    private val rigPlacementProvider: (() -> RigPlacement?)? = null,
    /**
     * The latest world snapshot for the object-touch ray (M6
     * step 23, docs/M6-OBJECT-TOUCH.md): read once per
     * iteration, after the capture sample, so the touch ray is
     * this frame's. Null means no world — the touch never steps
     * (before login, when there is no region connect yet, and
     * the scene is sky-only anyway).
     */
    private val snapshotProvider: (() -> WorldSnapshot?)? = null,
    /**
     * The M6 step 24 object-drag delivery: when the drag model
     * emits a new event — a grab on the trigger's press edge, a
     * move while the trigger is held, a release on the trigger's
     * fall or when a panel opens (no panel up) — the loop hands
     * it here (loop thread), and the activity sends it on the
     * region connect. Null when unwired — events are then only
     * mirrored in [lastObjectDrag]. A handler failure never
     * fails the frame: it is counted ([objectDragFailures])
     * and the loop continues.
     */
    private val onObjectDrag: ((ObjectDragEvent) -> Unit)? = null,
) {
    /** Frames fully rendered and submitted with a layer. */
    var framesRendered: Int = 0
        private set

    /** Frames skipped (invalid pose or driver skip) — empty frame submitted. */
    var framesSkipped: Int = 0
        private set

    /** Frames the runtime asked not to render — empty frame submitted. */
    var framesEmpty: Int = 0
        private set

    /** Frames that failed (locate, render, copy) — empty frame submitted, loop continued. */
    var framesFailed: Int = 0
        private set

    /** Iterations run (every [runOnce] call, whatever its outcome). */
    var iterations: Int = 0
        private set

    /** Frames the capture sampler solved into a pose (M3 sampling). */
    var framesSampled: Int = 0
        private set

    /** Frames the capture sample failed on — the frame rendered on from the previous pose. */
    var framesSampleFailed: Int = 0
        private set

    /** Frames the face sampler sampled into a face frame (M5 sampling). */
    var framesFaceSampled: Int = 0
        private set

    /** Frames the face sample failed on — the frame rendered on from the previous face. */
    var framesFaceSampleFailed: Int = 0
        private set

    /** Standing faces dropped by the freshness window (M6 step 838). */
    var framesFaceExpired: Int = 0
        private set

    /** Held grabs dropped by the sample-gap expiry (M6 step 839). */
    var framesObjectDragExpired: Int = 0
        private set

    /** Panel-pointer states dropped by the sample-gap expiry (M6 step 840). */
    var framesPanelPointerExpired: Int = 0
        private set

    /** Driven poses dropped by the sample-gap expiry (M6 step 841). */
    var framesDrivenExpired: Int = 0
        private set

    /** Locomotion transients dropped by the sample-gap expiry (M6 step 868). */
    var framesLocomotionExpired: Int = 0
        private set

    /**
     * The latest driven local-avatar pose, null before the first
     * driven frame. Volatile: the activity reads it for the status
     * line (and the world scene will read it for the local avatar)
     * while the loop thread writes it.
     */
    @Volatile
    var lastDriven: LocalAvatarPose? = null
        private set

    /** Frames whose solved pose was driven into local-avatar bones. */
    var framesDriven: Int = 0
        private set

    /** Frames whose drive failed — the frame rendered on from the previous driven pose. */
    var framesDriveFailed: Int = 0
        private set

    /** The latest drive failure's reason, null when none has failed. */
    var lastDriveFailure: String? = null
        private set

    /**
     * The latest face frame, null before the first good sample.
     * Volatile: the activity reads it for the status line (and the
     * avatar face drive will read it) while the loop thread writes
     * it (M5 face sampling).
     */
    @Volatile
    var lastFace: FaceFrame? = null
        private set

    /**
     * The latest solved pose, null before the first good sample.
     * Volatile: the region connect reads it from its own
     * coroutine while the loop thread writes it (Layer 1 egress).
     */
    @Volatile
    var lastSolved: SolvedFrame? = null
        private set

    /**
     * The latest locomotion intent, null before the first good
     * sample. Volatile: the region connect reads it from its own
     * coroutine while the loop thread writes it (M4 Touch
     * locomotion — the intent's control flags ride the
     * AgentUpdate; its yaw offset is accumulated state, so a
     * stale intent keeps the last offset).
     */
    @Volatile
    var lastLocomotion: LocomotionIntent? = null
        private set

    /**
     * The latest capture-indicator plan, null before the first
     * rendered frame. Volatile: the world scene reads it while the
     * loop thread writes it (M5 step 5 — the persistent in-world
     * capture indicator). An empty plan means nothing is live.
     */
    @Volatile
    var lastCaptureIndicator: CaptureIndicatorPlan? = null
        private set

    /**
     * The latest panel-pointer state, null before the first good
     * sample or while no panel is up. Volatile: the activity reads
     * it for the status line (and the world scene for the laser)
     * while the loop thread writes it (M4 panel interaction).
     */
    @Volatile
    var lastPanelPointer: PanelPointerState? = null
        private set

    /**
     * The rig placement the render camera used this frame, null
     * before the first placed frame (or while no placement is
     * wired — before login). Volatile: the world scene reads it
     * while the loop thread writes it (M2 rig placement — the
     * laser is drawn in the same space as the camera).
     */
    @Volatile
    var lastRigPlacement: RigPlacement? = null
        private set

    /**
     * The latest object-drag state, null before the first
     * stepped frame or while a panel is up. Volatile: the
     * activity reads it for the status line (and the world scene
     * for the laser, via [lastObjectTouchLaser]) while the loop
     * thread writes it (M6 step 24 — grab-and-hold / drag).
     */
    @Volatile
    var lastObjectDrag: ObjectDragState? = null
        private set

    /**
     * The latest object-touch laser in LOCAL space, null when no
     * touch ray stands. Volatile: the world scene reads it while
     * the loop thread writes it (M6 step 23, extended by step
     * 24's drag). Built from the LOCAL aim pose + the hit
     * distance — the placement is rigid, so the distance is the
     * same in both spaces; while a grab is held the distance is
     * the drag point's, so the beam follows the held object.
     */
    @Volatile
    var lastObjectTouchLaser: PanelLaser? = null
        private set

    /**
     * The latest object-touch highlight in region space, null
     * when nothing is struck (or while a panel is up). Volatile:
     * the world scene reads it while the loop thread writes it
     * (M6 step 25 — the touch highlight). Planned from the
     * snapshot each frame, so it follows a dragged object as
     * the sim moves it under the hand.
     */
    @Volatile
    var lastObjectHighlight: ObjectHighlightPlan? = null
        private set

    /** The object-drag model (hover + grab-and-hold on world objects) — one per loop (M6 step 24). */
    val objectDrag: ObjectDrag = ObjectDrag()

    /** Object-drag events delivered to [onObjectDrag] so far (M6 step 24). */
    var objectDragEventsDelivered: Int = 0
        private set

    /** Object-drag handler failures — the frame rendered on, the event was lost, never a crash. */
    var objectDragFailures: Int = 0
        private set

    /** The latest object-drag handler failure's reason, null when none has failed. */
    var lastObjectDragFailure: String? = null
        private set

    /** Drag events seen so far — the dispatch fires once per new event, never twice for a mirrored state. */
    private var lastSeenObjectDragEvents: Int = 0

    /** Panel clicks delivered to [onPanelClick] so far (M4 step 4). */
    var panelClicksDelivered: Int = 0
        private set

    /** Panel-click handler failures — the frame rendered on, the click was lost, never a crash. */
    var panelClickFailures: Int = 0
        private set

    /** The latest panel-click handler failure's reason, null when none has failed. */
    var lastPanelClickFailure: String? = null
        private set

    /** Clicks seen so far — the dispatch fires once per new click, never twice for a mirrored state. */
    private var lastSeenPanelClicks: Int = 0

    /** Chat-panel toggles delivered to [onChatToggle] so far (M6 step 2). */
    var chatTogglesDelivered: Int = 0
        private set

    /** Chat-toggle handler failures — the frame rendered on, the toggle was lost, never a crash. */
    var chatToggleFailures: Int = 0
        private set

    /** The latest chat-toggle handler failure's reason, null when none has failed. */
    var lastChatToggleFailure: String? = null
        private set

    /** Y presses seen so far — the dispatch fires once per new press, never twice for a mirrored state. */
    private var lastSeenChatTogglePresses: Int = 0

    /** Radar-panel toggles delivered to [onRadarToggle] so far (M6 step 27). */
    var radarTogglesDelivered: Int = 0
        private set

    /** Radar-toggle handler failures — the frame rendered on, the toggle was lost, never a crash. */
    var radarToggleFailures: Int = 0
        private set

    /** The latest radar-toggle handler failure's reason, null when none has failed. */
    var lastRadarToggleFailure: String? = null
        private set

    /** X presses seen so far — the dispatch fires once per new press, never twice for a mirrored state. */
    private var lastSeenRadarTogglePresses: Int = 0

    /** Per-frame ticks delivered to [onFrameTick] so far (M6 step 91). */
    var frameTicksDelivered: Int = 0
        private set

    /** Frame-tick handler failures — the frame rendered on, the tick was lost, never a crash. */
    var frameTickFailures: Int = 0
        private set

    /** The latest frame-tick handler failure's reason, null when none has failed. */
    var lastFrameTickFailure: String? = null
        private set

    /** The latest per-frame failure's reason, null when none has failed. */
    var lastFailure: String? = null
        private set

    /** Why the loop stopped, null when it has not stopped (or was stopped by request). */
    var stopReason: String? = null
        private set

    @Volatile
    private var stopRequested: Boolean = false

    /** Asks the loop to stop after the current iteration. Safe from any thread. */
    fun requestStop() {
        stopRequested = true
    }

    /**
     * Runs iterations until the loop stops ([FrameLoopResult.STOPPED]),
     * [requestStop] is called, or [maxFrames] iterations have run.
     * Returns the last iteration's result. Never throws for a
     * per-frame failure — those are counted, not raised; a
     * programming error (a null the loop itself caused) still
     * throws, because that is a bug, not a frame.
     */
    fun run(maxFrames: Int = Int.MAX_VALUE): FrameLoopResult {
        require(maxFrames >= 0) { "maxFrames must be >= 0, was $maxFrames" }
        var last: FrameLoopResult = FrameLoopResult.STOPPED
        var ran = 0
        while (ran < maxFrames) {
            last = runOnce()
            ran++
            if (last == FrameLoopResult.STOPPED) break
        }
        return last
    }

    /**
     * One iteration: poll -> wait -> begin -> locate -> render ->
     * end. See the class doc for the failure discipline. Returns
     * the iteration's outcome.
     */
    fun runOnce(): FrameLoopResult {
        iterations++
        if (stopRequested) {
            return stopped(null)
        }

        // 1. Session-state events first: a STOPPING runtime stops
        // the loop before it waits for a frame that will not come.
        val events = frame.pollEvents()
        if (events.kind != XrFrameKind.OK) {
            return stopped("event poll failed: ${events.reason}")
        }
        if (events.stateChanged && events.state in STOPPING_STATES) {
            return stopped("runtime session state ${events.state}")
        }

        // 2. Wait for the frame's predicted display time.
        val wait = frame.waitFrame()
        if (wait.kind != XrFrameKind.OK) {
            return stopped("wait failed: ${wait.reason}")
        }

        // 3. Begin the frame — every waited frame is begun and
        // ended, rendered or not, so the runtime keeps pacing.
        val begun = frame.beginFrame()
        if (!begun.ok) {
            return stopped("begin failed: ${begun.reason}")
        }

        // 4. No render this tick: end the frame empty.
        if (!wait.shouldRender) {
            val ended = frame.endFrame(-1, -1, false)
            if (!ended.ok) {
                return stopped("end failed: ${ended.reason}")
            }
            framesEmpty++
            return FrameLoopResult.EMPTY
        }

        // 5. Locate the head pose + both views for this frame.
        val located = frame.locateViews(wait.predictedDisplayTimeNs)
        if (located.kind != XrFrameKind.OK) {
            lastFailure = "locate failed: ${located.reason}"
            framesFailed++
            return endEmpty(FrameLoopResult.FAILED)
        }
        if (!located.headPositionValid || !located.headOrientationValid ||
            located.views.any { !it.positionValid || !it.orientationValid }
        ) {
            framesSkipped++
            return endEmpty(FrameLoopResult.SKIPPED)
        }

        // 6. Build the driver's head pose from the located views
        // (view 0 LEFT, view 1 RIGHT — the PRIMARY_STEREO order
        // the parser already enforces) and let the driver build
        // the frame. A null frame is a skip, not a failure.
        val pose = StereoHeadPose(
            position = located.headPosition,
            orientation = located.headOrientation,
            leftFov = located.views[0].fov,
            rightFov = located.views[1].fov,
            leftEyePose = StereoEyePose(
                located.views[0].position, located.views[0].orientation,
            ),
            rightEyePose = StereoEyePose(
                located.views[1].position, located.views[1].orientation,
            ),
            predictedDisplayTimeNs = wait.predictedDisplayTimeNs,
        )

        // 6b. Capture sampling (M3): the head pose + the native
        // sample become the solved pose for this frame. It runs
        // before the driver builds the frame — even on a frame the
        // driver then skips, so the torso estimator keeps following
        // the head across skipped frames and the body never jumps
        // when rendering resumes. A failed sample never fails the
        // frame: it is counted and the previous pose stands. The
        // drive itself runs after the face sample (6d), so the
        // driven pose uses the fresh face, not last frame's.
        //
        // The per-frame tick (M6 step 91,
        // docs/M6-RECORD-TIMEOUT.md) runs before the sampling, so
        // a record request whose reply never comes times out on
        // the frame it ages out, not on the next sample's
        // schedule. A handler failure never fails the frame: it
        // is counted and the tick is lost.
        if (onFrameTick != null) {
            try {
                onFrameTick()
                frameTicksDelivered++
            } catch (t: Throwable) {
                frameTickFailures++
                lastFrameTickFailure =
                    "frame tick handler failed: " +
                        (t.message ?: t::class.simpleName)
            }
        }
        //
        // The capture toggles (M5 step 4) are read once per
        // iteration, before any sampling, so a flip takes effect
        // the same frame: the eye toggles gate the gaze in the
        // sampler (either one on captures it — bones drive the
        // local eyes, LookAt feeds the grid — and both off skips
        // the native eye-gaze action entirely,
        // docs/M5-EYE-GAZE-SKIP.md), the face toggle gates the
        // face sample below, and both gate the drive at 6d. No
        // provider means no policy — every output on.
        val toggles = togglesProvider?.invoke() ?: CaptureToggles.ALL_ON
        var solvedThisFrame: SolvedFrame? = null
        if (capture != null) {
            val solved = capture.sampleFrame(
                pose.position, pose.orientation, wait.predictedDisplayTimeNs,
                captureEye = toggles.capturesEye,
                captureHands = toggles.hand,
                captureBody = toggles.body,
            )
            if (solved != null) {
                framesSampled++
                lastSolved = solved
                solvedThisFrame = solved
                // M4 Touch locomotion: the sampler's latest intent
                // rides the region connect's AgentUpdate (control
                // flags) + the posed body yaw (snap-turn offset).
                lastLocomotion = capture.lastLocomotion
                // M4 panel interaction: the sampler's latest
                // pointer state rides the activity's status line
                // (hover UV + clicks) + the world scene's laser.
                lastPanelPointer = capture.lastPointer
                // M4 step 4: a new click is delivered to the
                // activity's form handler (loop thread) — once per
                // click, never twice for a state the loop merely
                // mirrors again. A handler failure never fails the
                // frame: it is counted and the click is lost.
                val pointer = capture.lastPointer
                if (pointer != null && pointer.clicks > lastSeenPanelClicks) {
                    lastSeenPanelClicks = pointer.clicks
                    val click = pointer.lastClick
                    if (click != null && onPanelClick != null) {
                        try {
                            onPanelClick(click)
                            panelClicksDelivered++
                        } catch (t: Throwable) {
                            panelClickFailures++
                            lastPanelClickFailure =
                                "panel click handler failed: " +
                                    (t.message ?: t::class.simpleName)
                        }
                    }
                }
                // M6 step 2: a new Y press toggles the chat panel
                // — once per press, never twice for a state the
                // loop merely mirrors again (a held Y fires
                // nothing). A handler failure never fails the
                // frame: it is counted and the toggle is lost.
                // The toggle is not panel-gated: it is how a
                // hidden panel comes back, so it fires whether
                // the panel is up or not.
                if (capture.lastChatTogglePresses > lastSeenChatTogglePresses) {
                    lastSeenChatTogglePresses = capture.lastChatTogglePresses
                    if (onChatToggle != null) {
                        try {
                            onChatToggle()
                            chatTogglesDelivered++
                        } catch (t: Throwable) {
                            chatToggleFailures++
                            lastChatToggleFailure =
                                "chat toggle handler failed: " +
                                    (t.message ?: t::class.simpleName)
                        }
                    }
                }
                // M6 step 27: a new X press toggles the radar
                // panel — once per press, never twice for a state
                // the loop merely mirrors again (a held X fires
                // nothing). A handler failure never fails the
                // frame: it is counted and the toggle is lost.
                // The toggle is not panel-gated: it is how a
                // hidden panel comes back, so it fires whether
                // the panel is up or not.
                if (capture.lastRadarTogglePresses > lastSeenRadarTogglePresses) {
                    lastSeenRadarTogglePresses = capture.lastRadarTogglePresses
                    if (onRadarToggle != null) {
                        try {
                            onRadarToggle()
                            radarTogglesDelivered++
                        } catch (t: Throwable) {
                            radarToggleFailures++
                            lastRadarToggleFailure =
                                "radar toggle handler failed: " +
                                    (t.message ?: t::class.simpleName)
                        }
                    }
                }
            } else {
                framesSampleFailed++
            }
        }

        // 6b2. Rig placement (M2 follow-up,
        // docs/M2-RIG-PLACEMENT.md): the placement for this frame
        // — read after the capture sample, so the snap-turn offset
        // it carries is this frame's. The render camera is built
        // from the placed pose below; the sampler already ran on
        // the LOCAL pose, the panel quad layer still takes the
        // LOCAL pose at the end, and the indicator plan is
        // planned from the LOCAL pose and placed at 6e. A null
        // placement (or a placement that cannot place this pose)
        // renders the verbatim LOCAL pose — the pre-placement
        // behaviour, never a crash and never a guessed pose.
        val rigPlacement = rigPlacementProvider?.invoke()
        lastRigPlacement = rigPlacement
        val renderPose = if (rigPlacement != null) {
            placeHeadPose(pose, rigPlacement) ?: pose
        } else {
            pose
        }

        // 6b3. Object drag (M6 step 24, docs/M6-OBJECT-DRAG.md):
        // the controllers' aim rays, placed into region space,
        // against the snapshot's objects — but only while no
        // panel is up (the panel pointer owns the trigger while
        // a panel is shown; the press edge is the in-world grab).
        // The controllers' grip values ride along: a squeezed
        // grip swaps the drag to the ground plane (M6 step 26,
        // docs/M6-GROUND-DRAG.md). A fresh capture sample is
        // from it — and a null placement or snapshot idles the
        // model, releasing a held grab, so a press held through
        // a login / panel show grabs nothing when the world
        // returns. The laser is built from the LOCAL aim pose +
        // the hit distance (the placement is rigid, so the
        // distance is the same in both spaces) — while a grab is
        // held the distance is the drag point's, so the beam
        // follows the held object; the scene places it like the
        // panel laser. A handler failure never fails the frame:
        // it is counted and the event is lost.
        if (solvedThisFrame != null && capture != null) {
            val controllers = capture.lastControllers
            if (controllers != null) {
                if (capture.lastPointer == null && rigPlacement != null) {
                    val snapshot = snapshotProvider?.invoke()
                    if (snapshot != null) {
                        val leftRay = regionTouchRay(controllers.first.aim, rigPlacement)
                        val rightRay = regionTouchRay(controllers.second.aim, rigPlacement)
                        val state = objectDrag.step(
                            leftRay, rightRay,
                            controllers.first.trigger, controllers.second.trigger,
                            snapshot.objects, wait.predictedDisplayTimeNs,
                            controllers.first.gripValue, controllers.second.gripValue,
                        )
                        lastObjectDrag = state
                        // 6b3a. Touch highlight (M6 step 25,
                        // docs/M6-OBJECT-HIGHLIGHT.md): the struck
                        // object's outline, planned from this
                        // frame's snapshot — it follows a dragged
                        // object as the sim moves it, and clears
                        // when the object leaves the snapshot.
                        lastObjectHighlight = planObjectHighlight(state, snapshot.objects)
                        val pointing = if (state.hand == PanelPointerHand.LEFT) {
                            controllers.first
                        } else {
                            controllers.second
                        }
                        val laserDistance = if (state.held) {
                            state.dragDistanceM
                        } else if (state.hovering && state.hit != null) {
                            state.hit.distanceM
                        } else {
                            null
                        }
                        lastObjectTouchLaser = if (state.hovering && state.hit != null) {
                            aimLaser(pointing.aim, laserDistance)
                        } else {
                            val fallback = when {
                                controllers.second.aim.valid -> controllers.second
                                controllers.first.aim.valid -> controllers.first
                                else -> null
                            }
                            fallback?.let { aimLaser(it.aim, null) }
                        }
                        deliverDragEvent(state)
                    } else {
                        deliverDragRelease(
                            objectDrag.idle(
                                controllers.first.trigger, controllers.second.trigger,
                                wait.predictedDisplayTimeNs,
                            ),
                        )
                        lastObjectDrag = null
                        lastObjectTouchLaser = null
                        lastObjectHighlight = null
                    }
                } else {
                    deliverDragRelease(
                        objectDrag.idle(
                            controllers.first.trigger, controllers.second.trigger,
                            wait.predictedDisplayTimeNs,
                        ),
                    )
                    lastObjectDrag = null
                    lastObjectTouchLaser = null
                    lastObjectHighlight = null
                }
            }
        } else if (capture != null) {
            // M6 step 839: the capture sample failed, so the
            // drag did not step — a brief dropout keeps the
            // hold, but past the sample-gap window the grab
            // expires as cancelled and the sim gets its
            // ObjectDeGrab instead of holding a grab whose
            // trigger release can never be seen. The laser +
            // highlight mirrors clear with the state.
            val release = objectDrag.expireStale(wait.predictedDisplayTimeNs)
            if (release != null) framesObjectDragExpired++
            deliverDragRelease(release)
            if (objectDrag.lastState == null) {
                lastObjectDrag = null
                lastObjectTouchLaser = null
                lastObjectHighlight = null
            }
            // M6 step 840: the same failed sample starves the
            // panel pointer — past the sample-gap window its
            // hover + laser expire and the mirror clears, so
            // the scene laser, the panel hover highlight and
            // the status line stop claiming a point the feed
            // no longer reports.
            if (capture.expireStalePointer(wait.predictedDisplayTimeNs)) {
                framesPanelPointerExpired++
                lastPanelPointer = null
            }
            // M6 step 868: the same failed sample starves
            // the locomotion intent — past the sample-gap
            // window its transient half (move flags, flying
            // claim, jump latch, move magnitude) expires
            // and the mirror re-reads the cleared intent,
            // so the status line and the follow merge stop
            // reading a stick nobody sampled. The snap-turn
            // offset stands (docs/M6-MIRROR-EXPIRY.md).
            if (capture.expireStaleLocomotion(wait.predictedDisplayTimeNs)) {
                framesLocomotionExpired++
                lastLocomotion = capture.lastLocomotion
            }
        }

        // 6c. Face sampling (M5): the face tracker + the smoother
        // become the face frame for this frame. It runs after the
        // capture sample and before the driver builds the frame —
        // even on a frame the driver then skips, so the face never
        // jumps when rendering resumes. A failed sample never fails
        // the frame: it is counted and the previous face stands
        // inside its freshness window (M6 step 838).
        // The face toggle gates the sample itself
        // (docs/M5-CAPTURE-TOGGLE.md): off means the tracker is
        // not read at all this frame, and any in-flight face is
        // dropped — so nothing stale can drive the face while the
        // toggle is off. Not a failure: nothing is counted.
        if (face != null && toggles.face) {
            val faceFrame = face.sampleFrame(wait.predictedDisplayTimeNs)
            if (faceFrame != null) {
                framesFaceSampled++
                lastFace = faceFrame
            } else {
                framesFaceSampleFailed++
                // M6 step 838: a failed sample may keep the
                // previous face only inside its freshness
                // window — past it the face expires here, so
                // the drive below returns to neutral and the
                // capture indicator stops claiming face-live
                // for a face the cameras lost.
                if (face.expireStale(wait.predictedDisplayTimeNs)) {
                    framesFaceExpired++
                    lastFace = null
                }
            }
        } else if (!toggles.face) {
            lastFace = null
        }

        // 6d. M3 local avatar drive (+ M5 face drive): the solved
        // frame becomes the wearer's own Bento avatar, driven
        // with the fresh face frame when one was sampled this
        // iteration (otherwise the previous face stands, as the
        // sampler keeps it). A drive failure never fails the
        // frame — it is counted and the previous driven pose stands.
        // The toggles gate the drive too (docs/M5-CAPTURE-TOGGLE.md):
        // an eye toggle off leaves the eyes identity, a face toggle
        // off leaves the face neutral, the same frame the flip lands.
        if (solvedThisFrame != null) {
            try {
                lastDriven = LocalAvatarDrive.drive(solvedThisFrame, lastFace, toggles)
                framesDriven++
            } catch (t: Throwable) {
                lastDriveFailure =
                    "avatar drive failed: ${t.message ?: t::class.simpleName}"
                framesDriveFailed++
            }
        }

        // M6 step 841: a driven pose the feed stopped feeding
        // expires past the sample-gap window — the scene stops
        // drawing the frozen avatar and the status line stops
        // counting its bones (eyes included). It runs after
        // the drive, so a drive that keeps failing on fresh
        // samples expires the same way a dead capture feed
        // does; a successful drive this frame is dated now
        // and never expires. The solved mirror expires with
        // it on a failed sample, so calibration and the other
        // local readers stop reading a head nobody sampled.
        if (solvedThisFrame == null &&
            capture?.expireStaleSolved(wait.predictedDisplayTimeNs) == true
        ) {
            lastSolved = null
        }
        if (drivenPoseExpired(lastDriven, wait.predictedDisplayTimeNs)) {
            lastDriven = null
            framesDrivenExpired++
        }

        // 6e. Capture indicator (M5 step 5): what is actually
        // driving the avatar this frame — eye live means the eye
        // toggle is on AND the solved frame carries a real gaze
        // (a dropped gaze is head-gaze, never live); face live
        // means the face toggle is on AND a face frame stands;
        // hands live (M6 step 913) means the hand toggle is on
        // AND a solved hand carries TRACKED fingers (controller
        // curl never counts).
        // The plan is head-locked from this frame's located head
        // pose (LOCAL — the plan's math is LOCAL-convention, so
        // it is planned from the LOCAL pose and then placed into
        // region space, like the laser, so the dots stay
        // head-locked once the camera is placed); a malformed
        // pose plans nothing and the previous plan stands —
        // unless nothing is live, when the mirror clears to
        // the empty plan even on a malformed pose (M6 step
        // 867, docs/M6-MIRROR-LANDING.md): a toggle flipped
        // off stops the claim the same frame, malformed
        // pose or not, so the dots and the status line
        // never claim a capture the wearer just ended. It is
        // mirrored even on a frame the driver then skips, so the
        // dots never flicker on a skipped frame.
        val eyeLive = toggles.eyeBones && solvedThisFrame?.gaze != null
        val faceLive = toggles.face && lastFace != null
        val handLive = handCaptureLive(solvedThisFrame, toggles.hand)
        val bodyLive = bodyCaptureLive(solvedThisFrame, toggles.body)
        lastCaptureIndicator = if (!eyeLive && !faceLive && !handLive && !bodyLive) {
            CaptureIndicatorPlan(emptyList())
        } else {
            planCaptureIndicator(
                pose.position, pose.orientation,
                eyeLive = eyeLive,
                faceLive = faceLive,
                handLive = handLive,
                bodyLive = bodyLive,
            )?.let { plan ->
                if (rigPlacement != null) placeCaptureIndicatorPlan(plan, rigPlacement) else plan
            } ?: lastCaptureIndicator
        }

        val stereoFrame = driver.beginFrame(renderPose)
        if (stereoFrame == null) {
            framesSkipped++
            return endEmpty(FrameLoopResult.SKIPPED)
        }

        // 7. Render both eyes and submit the layer. In zero-copy
        // mode the driver renders straight into the XR swapchain
        // images (the platform acquired them inside the Filament
        // beginFrame) and returns the indices — no adapter acquire
        // / release and no copy run. In copy mode the recording
        // swapchain remembers the acquired indices for the layer
        // and the copy lands the pixels. A renderer or copy throw
        // ends the frame empty; in zero-copy mode the driver has
        // already presented / released the images in the
        // renderer's endFrame. Either way, a visible panel's quad
        // layer rides the same endFrame call (its image was
        // already acquired, filled, and released by the panel) —
        // and a panel that cannot acquire submits nothing, so the
        // frame still renders without it.
        if (zeroCopy != null) {
            val indices = try {
                driver.renderFrameZeroCopy(stereoFrame, renderer, zeroCopy)
            } catch (t: Throwable) {
                lastFailure = "render failed: ${t.message ?: t::class.simpleName}"
                framesFailed++
                return endEmpty(FrameLoopResult.FAILED)
            }
            val leftIndex = indices[XrCameraRig.XrEye.LEFT]
            val rightIndex = indices[XrCameraRig.XrEye.RIGHT]
            if (leftIndex == null || rightIndex == null) {
                lastFailure = "rendered frame has no acquired image index"
                framesFailed++
                return endEmpty(FrameLoopResult.FAILED)
            }
            val ended = frame.endFrame(
                leftIndex, rightIndex, true,
                quadLayerForFrame(pose),
            )
            if (!ended.ok) {
                lastFailure = "end failed: ${ended.reason}"
                framesFailed++
                return stopped("end failed: ${ended.reason}")
            }
            framesRendered++
            return FrameLoopResult.RENDERED
        }
        val recording = RecordingSwapchainImages(swapchain)
        try {
            driver.renderFrame(stereoFrame, renderer, recording, copy)
        } catch (t: Throwable) {
            lastFailure = "render failed: ${t.message ?: t::class.simpleName}"
            framesFailed++
            return endEmpty(FrameLoopResult.FAILED)
        }

        // 8. Submit the layer with the acquired image indices.
        // Both eyes were acquired on a rendered frame; a missing
        // index is a loop bug, not a frame to submit.
        val leftIndex = recording.leftImageIndex
        val rightIndex = recording.rightImageIndex
        if (leftIndex == null || rightIndex == null) {
            lastFailure = "rendered frame has no acquired image index"
            framesFailed++
            return endEmpty(FrameLoopResult.FAILED)
        }
        val ended = frame.endFrame(
            leftIndex, rightIndex, true,
            quadLayerForFrame(pose),
        )
        if (!ended.ok) {
            lastFailure = "end failed: ${ended.reason}"
            framesFailed++
            return stopped("end failed: ${ended.reason}")
        }
        framesRendered++
        return FrameLoopResult.RENDERED
    }

    /**
     * The object-touch laser in LOCAL space for one aim pose
     * (M6 step 23): from the aim position along the aim
     * direction (-Z, the OpenXR aim convention) to the hit
     * distance, or to max length when nothing is hit. Null for
     * a malformed aim — the scene draws nothing rather than a
     * beam from a guessed pose.
     */
    /**
     * Delivers the drag model's newest event once, when the step
     * emitted one (M6 step 24). The event is marked seen even
     * when unwired — it is then only mirrored in
     * [lastObjectDrag], as the tap was.
     */
    private fun deliverDragEvent(state: ObjectDragState) {
        if (state.events <= lastSeenObjectDragEvents) return
        lastSeenObjectDragEvents = state.events
        val event = state.lastEvent ?: return
        if (onObjectDrag == null) return
        try {
            onObjectDrag(event)
            objectDragEventsDelivered++
        } catch (t: Throwable) {
            objectDragFailures++
            lastObjectDragFailure =
                "object drag handler failed: " + (t.message ?: t::class.simpleName)
        }
    }

    /**
     * Delivers an idle release (a panel opening cancelled the
     * hold), when one fired (M6 step 24). Marked seen even when
     * unwired, so a later step never re-delivers it.
     */
    private fun deliverDragRelease(release: ObjectDragEvent.Released?) {
        if (release == null) return
        lastSeenObjectDragEvents = objectDrag.events
        if (onObjectDrag == null) return
        try {
            onObjectDrag(release)
            objectDragEventsDelivered++
        } catch (t: Throwable) {
            objectDragFailures++
            lastObjectDragFailure =
                "object drag handler failed: " + (t.message ?: t::class.simpleName)
        }
    }

    private fun aimLaser(aim: XrSamplePose, hitDistanceM: Float?): PanelLaser? {
        if (!aim.valid) return null
        if (aim.position.size != 3 || aim.orientation.size != 4) return null
        // M6 step 568: a finite aim past the
        // Float range narrowed to an infinity
        // laser start / NaN direction.
        if (!aim.position.all { it.isFinite() && it.toFloat().isFinite() } ||
            !aim.orientation.all { it.isFinite() && it.toFloat().isFinite() }
        ) return null
        val start = Vec3(
            aim.position[0].toFloat(), aim.position[1].toFloat(), aim.position[2].toFloat(),
        )
        val direction = Quat(
            aim.orientation[0].toFloat(), aim.orientation[1].toFloat(),
            aim.orientation[2].toFloat(), aim.orientation[3].toFloat(),
        ).rotate(Vec3(0f, 0f, -1f)).normalized()
        return objectTouchLaser(start, direction, hitDistanceM)
    }

    /**
     * The panel's quad layer for this frame, or null when no panel
     * is wired, the panel is hidden, or its image could not be
     * acquired. The layer's pose comes from the frame's head pose;
     * the image index from the panel's acquire-fill-release call.
     */
    private fun quadLayerForFrame(pose: StereoHeadPose): XrFrameQuadLayer? {
        val layer = panel?.layerForFrame(pose.position, pose.orientation)
            ?: return null
        return XrFrameQuadLayer(
            imageIndex = layer.imageIndex,
            position = layer.pose.position,
            orientation = layer.pose.orientation,
            widthM = layer.widthM,
            heightM = layer.heightM,
        )
    }

    /**
     * Ends the current frame with no layers (skipped / failed /
     * unrendered frame) and returns [result] when the end
     * succeeded. A failed end stops the loop — the session is gone
     * or the runtime refused the frame — and returns STOPPED.
     */
    private fun endEmpty(result: FrameLoopResult): FrameLoopResult {
        val ended = frame.endFrame(-1, -1, false)
        if (!ended.ok) {
            return stopped("end failed: ${ended.reason}")
        }
        return result
    }

    private fun stopped(reason: String?): FrameLoopResult {
        stopReason = reason
        return FrameLoopResult.STOPPED
    }

    /**
     * Records the image index each eye's acquire returned, so the
     * loop can hand them to `endFrame` after the driver releases
     * the images. Delegates everything else to [delegate].
     */
    private class RecordingSwapchainImages(
        private val delegate: SwapchainEyeImages,
    ) : SwapchainEyeImages {
        var leftImageIndex: Int? = null
            private set
        var rightImageIndex: Int? = null
            private set

        override fun acquireEye(eye: XrCameraRig.XrEye): Int {
            val index = delegate.acquireEye(eye)
            when (eye) {
                XrCameraRig.XrEye.LEFT -> leftImageIndex = index
                XrCameraRig.XrEye.RIGHT -> rightImageIndex = index
            }
            return index
        }

        override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {
            delegate.releaseEye(eye, imageIndex)
        }
    }
}
