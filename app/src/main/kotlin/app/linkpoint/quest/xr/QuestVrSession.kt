package app.linkpoint.quest.xr

import app.linkpoint.core.tracking.CapabilityState
import app.linkpoint.core.tracking.TrackingCapabilities
import app.linkpoint.core.xr.XrProbeResult
import app.linkpoint.core.xr.XrRuntimeProbe
import app.linkpoint.core.xr.XrSessionController
import app.linkpoint.core.xr.XrSessionState

/**
 * The M1 VR session: the trunk's [XrSessionController] graph
 * (`IDLE -> PROBING -> READY | NO_RUNTIME | ERROR`, …) plus the Quest
 * probe report, from ONE native runtime probe call.
 *
 * The controller consumes a probe internally and never exposes the
 * result, so this wrapper gives it a probe that caches the result on
 * first call: the controller's single `probe()` call populates the
 * cache, and the same result is then handed to the [QuestProbe]. One
 * `probeRuntime()` = one native probe call, and both consumers agree
 * on the answer.
 *
 * If the native probe throws, the trunk's rule applies: the controller
 * latches ERROR (with [lastError]) and no report is built — a thrown
 * probe is reported as a failure, never papered over with an invented
 * runtime result. The activity shows [lastError] in that case.
 *
 * M2 attach: [nativeSession] (null when the native step is unwired,
 * e.g. the harness) owns the real OpenXR session behind the trunk
 * graph. [attachNativeSession] runs after probing (READY); a failed
 * attach leaves the state READY and the failure in [lastAttach], so
 * the activity can report it and the user can retry. [beginSession]
 * requires an attached native session when one is wired, and runs
 * the native begin first — if it fails, the state stays READY and
 * the failure throws, so SESSION_RUNNING never claims a session
 * the runtime did not begin. [endSession] ends the native session,
 * moves the graph to SESSION_STOPPED, then detaches (destroying
 * the native session); a detach failure after a successful end is
 * recorded in [lastSessionCall], not hidden, and the activity can
 * retry it with [detachNativeSession].
 *
 * M2 swapchain: [nativeSwapchain] (null when unwired) owns the
 * per-view swapchains behind the same graph. [createSwapchains]
 * runs after the attach (READY) and before the begin; a failed
 * create detaches the native session, so the state stays READY and
 * Enter VR retries cleanly from scratch. [endSession] destroys
 * the swapchains after the native end and before the detach — a
 * destroy failure is recorded in [lastSwapchainCall], not hidden,
 * and does not stop the end (the session did end).
 *
 * M2 frame loop: [nativeFrame] (null when unwired) owns the
 * per-frame `xrWaitFrame` / `xrBeginFrame` / `xrLocateViews` /
 * `xrEndFrame` calls plus the LOCAL + VIEW reference spaces
 * behind the same graph. [createFrameSpaces] runs after the
 * begin (SESSION_RUNNING); a failed create destroys the
 * renderer, the swapchains and the session again, so the state
 * stays READY and Enter VR retries cleanly from scratch (the
 * activity does that cleanup). [destroyFrameSpaces] runs before
 * the end, on the loop thread's stop — a destroy failure is
 * recorded in [lastFrameCall], not hidden, and does not stop the
 * end (the native session cleanup destroys any spaces still
 * standing).
 *
 * M3 capture seams: a successful attach resolves the tracking
 * capabilities ([captureCapabilities]) from the probe report's
 * headset model + the attach facts + the Horizon OS permissions
 * ([capturePermissions], read by the activity at attach time).
 * Before the first successful attach they are
 * [TrackingCapabilities.NONE] — all ABSENT, never a guess — and
 * [reset] clears them again. A failed attach leaves the previous
 * capabilities untouched (NONE on the first run).
 *
 * M3 per-frame sampling: [nativeSample] (null when unwired) owns
 * the native capture behind the same graph. [createCapture] runs
 * after the begin (SESSION_RUNNING); a failed create leaves the
 * capture uncreated and the session running — capture is
 * best-effort, never a reason to abort VR. A successful create
 * settles the controllers capability (the attach could not: Touch
 * presence is a runtime interaction-profile fact, probed when the
 * action sets are created). [destroyCapture] runs in [endSession]
 * before the native end, so no action space / tracker outlives
 * its session; a destroy failure is recorded in
 * [lastCaptureDestroy], not hidden.
 *
 * M5 per-frame face sampling: [nativeFace] (null when unwired)
 * owns the native face tracker behind the same graph.
 * [createFaceTracker] runs after the begin (SESSION_RUNNING); a
 * failed create leaves the tracker uncreated and the session
 * running — face tracking is best-effort, never a reason to abort
 * VR. [destroyFaceTracker] runs in [endSession] before the native
 * end, so no tracker outlives its session; a destroy failure is
 * recorded in [lastFaceTrackerDestroy], not hidden.
 *
 * Pure Kotlin; the Android activity owns the platform probes.
 */
class QuestVrSession(
    runtimeProbe: XrRuntimeProbe,
    private val questProbe: QuestProbe,
    private val nativeSession: NativeXrSession? = null,
    private val nativeSwapchain: NativeXrSwapchain? = null,
    private val nativeFrame: NativeXrFrame? = null,
    private val nativeSample: NativeXrSample? = null,
    private val nativeQuad: NativeXrQuad? = null,
    private val nativeFace: NativeXrFace? = null,
    private val capturePermissions: () -> CapturePermissions = { CapturePermissions() },
) {
    private var cachedRuntime: XrProbeResult? = null

    private val controller = XrSessionController(
        XrRuntimeProbe {
            cachedRuntime ?: runtimeProbe.probe().also { cachedRuntime = it }
        },
    )

    /** The trunk session state. */
    val state: XrSessionState get() = controller.state

    /** Runtime name from the last successful probe, null before / after reset. */
    val runtimeName: String? get() = controller.runtimeName

    /** The probe exception that put the session in ERROR, if any. */
    val lastError: Throwable? get() = controller.lastError

    /**
     * The tracking capabilities resolved at the last successful
     * attach (M3 capture seams) — [TrackingCapabilities.NONE]
     * before the first successful attach and after [reset].
     */
    var captureCapabilities: TrackingCapabilities = TrackingCapabilities.NONE
        private set

    /**
     * Settles one capture source after the wearer grants
     * its Horizon OS runtime permission in the prompt the
     * capture view fired (M6 step 911,
     * docs/M6-CAPTURE-PERMISSION-REQUEST.md): only a
     * PERMISSION_DENIED source moves, to PRESENT — the
     * denied state already proved hardware + extension at
     * attach, so no re-probe is owed. [item] picks the
     * source (M6 step 912 added HAND beside eye/face);
     * CALIBRATE / DONE settle nothing.
     */
    fun noteCapturePermissionGranted(item: CaptureSettingsItem) {
        captureCapabilities = when (item) {
            CaptureSettingsItem.EYE_BONES,
            CaptureSettingsItem.EYE_LOOK_AT ->
                captureCapabilities.copy(
                    eyeTracking = capabilityAfterCapturePermission(
                        captureCapabilities.eyeTracking, granted = true,
                    ),
                )
            CaptureSettingsItem.FACE ->
                captureCapabilities.copy(
                    faceTracking = capabilityAfterCapturePermission(
                        captureCapabilities.faceTracking, granted = true,
                    ),
                )
            CaptureSettingsItem.HAND ->
                captureCapabilities.copy(
                    handTracking = capabilityAfterCapturePermission(
                        captureCapabilities.handTracking, granted = true,
                    ),
                )
            CaptureSettingsItem.BODY,
            CaptureSettingsItem.CALIBRATE,
            CaptureSettingsItem.DONE -> captureCapabilities
        }
    }

    /** The headset + eye-tracking report from the last probe, null before probing or when the probe threw. */
    var report: QuestProbeReport? = null
        private set

    /** Whether the native session is attached (false when unwired). */
    val nativeAttached: Boolean get() = nativeSession?.attached == true

    /** Whether the attached native session is begun (false when unwired). */
    val nativeBegun: Boolean get() = nativeSession?.begun == true

    /** Facts from the latest attach attempt, null before the first. */
    var lastAttach: XrSessionAttachFacts? = null
        private set

    /** Facts from the latest native begin / end / detach call, null before the first. */
    var lastSessionCall: XrSessionCallFacts? = null
        private set

    /** Whether the native swapchains are created (false when unwired). */
    val swapchainsCreated: Boolean get() = nativeSwapchain?.created == true

    /** The created swapchain views (empty when unwired or not created). */
    val swapchainViews: List<XrSwapchainView> get() = nativeSwapchain?.views ?: emptyList()

    /** Facts from the latest swapchain create attempt, null before the first. */
    var lastSwapchain: XrSwapchainFacts? = null
        private set

    /** Facts from the latest swapchain acquire / wait / release / destroy call, null before the first. */
    var lastSwapchainCall: XrSwapchainCallFacts? = null
        private set

    /** Whether the native quad swapchain is created (false when unwired). */
    val quadCreated: Boolean get() = nativeQuad?.created == true

    /** Facts from the latest quad swapchain create attempt, null before the first. */
    var lastQuad: XrQuadFacts? = null
        private set

    /** Facts from the latest quad acquire / destroy call, null before the first. */
    var lastQuadCall: XrQuadCallFacts? = null
        private set

    /** Whether the native frame spaces are created (false when unwired). */
    val frameSpacesCreated: Boolean get() = nativeFrame?.spacesCreated == true

    /** Whether the native capture is created (false when unwired). */
    val captureCreated: Boolean get() = nativeSample?.created == true

    /** Facts from the latest capture create attempt, null before the first. */
    var lastCapture: XrSampleCreateFacts? = null
        private set

    /** Facts from the latest capture destroy call, null before the first. */
    var lastCaptureDestroy: XrFrameCallFacts? = null
        private set

    /** Whether the native face tracker is created (false when unwired). */
    val faceTrackerCreated: Boolean get() = nativeFace?.created == true

    /** Facts from the latest face-tracker create attempt, null before the first. */
    var lastFaceTracker: XrFaceCreateFacts? = null
        private set

    /** Facts from the latest face-tracker destroy call, null before the first. */
    var lastFaceTrackerDestroy: XrFrameCallFacts? = null
        private set

    /** Facts from the latest frame-spaces create / destroy call, null before the first. */
    var lastFrameCall: XrFrameCallFacts? = null
        private set

    /**
     * Runs the runtime probe once and builds the Quest report from its
     * result. Requires IDLE (the trunk graph); throws
     * IllegalStateException otherwise.
     */
    fun probeRuntime() {
        report = null
        cachedRuntime = null
        controller.probeRuntime()
        val result = cachedRuntime
        if (result != null) {
            report = questProbe.probe(result)
        }
    }

    /**
     * Attaches the native OpenXR session (instance + Vulkan +
     * xrCreateSession). Requires READY; returns the attach facts —
     * a failure leaves the state READY with the reason in
     * [lastAttach], so the caller can report it and retry. With no
     * native session wired, returns the loader-missing facts. A
     * successful attach resolves the M3 tracking capabilities
     * ([captureCapabilities]) from the probe report's headset
     * model + the attach facts + the OS permissions — the model
     * comes from the report, so an attach before any probe leaves
     * the capabilities at NONE rather than resolving from a
     * missing model.
     */
    fun attachNativeSession(): XrSessionAttachFacts {
        check(state == XrSessionState.READY) {
            "attachNativeSession() requires READY, was $state"
        }
        val facts = nativeSession?.attach()
            ?: LoaderMissingXrSessionBridge.attach()
        lastAttach = facts
        val model = report?.headsetModel
        if (facts.kind == XrSessionAttachKind.ATTACHED && model != null) {
            captureCapabilities = resolveTrackingCapabilities(
                model, facts, capturePermissions(),
            )
        }
        return facts
    }

    /**
     * Creates the native swapchains (one per `PRIMARY_STEREO`
     * view). Requires READY — run after [attachNativeSession] and
     * before [beginSession]. A failed create detaches the native
     * session, so the state stays READY and the caller can report
     * the failure and retry Enter VR from scratch. With no native
     * swapchain wired, returns the loader-missing facts.
     */
    fun createSwapchains(): XrSwapchainFacts {
        check(state == XrSessionState.READY) {
            "createSwapchains() requires READY, was $state"
        }
        val facts = nativeSwapchain?.create()
            ?: LoaderMissingXrSwapchainBridge.create()
        lastSwapchain = facts
        if (facts.kind != XrSwapchainKind.CREATED && nativeSession?.attached == true) {
            lastSessionCall = nativeSession.detach()
        }
        return facts
    }

    /**
     * Destroys the native swapchains; a no-op when not created or
     * unwired. Returns the destroy facts — a failure is recorded
     * in [lastSwapchainCall], not hidden.
     */
    fun destroySwapchains(): XrSwapchainCallFacts {
        val call = nativeSwapchain?.destroy()
            ?: LoaderMissingXrSwapchainBridge.destroy()
        lastSwapchainCall = call
        return call
    }

    /**
     * Creates the native quad swapchain for the login panel (the
     * M2 VR panel), at the panel geometry's pixel size. Requires
     * READY — run after [attachNativeSession] and before
     * [beginSession], next to [createSwapchains]. Unlike a failed
     * projection swapchain create, a failed quad create does NOT
     * detach the session: the panel is best-effort (the flat login
     * form is still there), so the state stays READY and the
     * caller proceeds without a panel. With no native quad wired,
     * returns the loader-missing facts.
     */
    fun createQuadSwapchain(): XrQuadFacts {
        check(state == XrSessionState.READY) {
            "createQuadSwapchain() requires READY, was $state"
        }
        val geometry = VrPanelGeometry.DEFAULT
        val facts = nativeQuad?.create(geometry.pixelWidth, geometry.pixelHeight)
            ?: LoaderMissingXrQuadBridge.create(
                geometry.pixelWidth, geometry.pixelHeight,
            )
        lastQuad = facts
        return facts
    }

    /**
     * Destroys the native quad swapchain; a no-op when not created
     * or unwired. Returns the destroy facts — a failure is
     * recorded in [lastQuadCall], not hidden.
     */
    fun destroyQuadSwapchain(): XrQuadCallFacts {
        val call = nativeQuad?.destroy()
            ?: LoaderMissingXrQuadBridge.destroy()
        lastQuadCall = call
        return call
    }

    /**
     * Creates the native frame spaces (LOCAL + VIEW reference
     * spaces for the frame loop's locate calls). Requires
     * SESSION_RUNNING — run after [beginSession]. With no native
     * frame loop wired, returns the loader-missing facts.
     */
    fun createFrameSpaces(): XrFrameCallFacts {
        check(state == XrSessionState.SESSION_RUNNING) {
            "createFrameSpaces() requires SESSION_RUNNING, was $state"
        }
        val facts = nativeFrame?.createSpaces()
            ?: LoaderMissingXrFrameBridge.createSpaces()
        lastFrameCall = facts
        return facts
    }

    /**
     * Destroys the native frame spaces; a no-op when not created
     * or unwired. Returns the destroy facts — a failure is
     * recorded in [lastFrameCall], not hidden.
     */
    fun destroyFrameSpaces(): XrFrameCallFacts {
        val facts = nativeFrame?.destroySpaces()
            ?: LoaderMissingXrFrameBridge.destroySpaces()
        lastFrameCall = facts
        return facts
    }

    /**
     * Creates the native capture (action sets + hand / body
     * trackers + the sampler's LOCAL space). Requires
     * SESSION_RUNNING — run after [beginSession]. With no native
     * sampler wired, returns the loader-missing facts. A failed
     * create leaves the session running — capture is best-effort
     * and never aborts VR. A successful create settles the
     * controllers capability from the create facts (the attach
     * could not: Touch presence is the action-set chunk's probe):
     * created → PRESENT, attempted-but-failed → ABSENT, not
     * attempted → the attach's ABSENT-unknown stands.
     */
    fun createCapture(): XrSampleCreateFacts {
        check(state == XrSessionState.SESSION_RUNNING) {
            "createCapture() requires SESSION_RUNNING, was $state"
        }
        val facts = nativeSample?.create()
            ?: LoaderMissingXrSampleBridge.create()
        lastCapture = facts
        if (facts.kind == XrSampleKind.OK) {
            when (facts.controllersCreated) {
                true -> captureCapabilities = captureCapabilities.copy(
                    controllers = CapabilityState.PRESENT,
                )
                false -> captureCapabilities = captureCapabilities.copy(
                    controllers = CapabilityState.ABSENT,
                )
                null -> Unit
            }
        }
        return facts
    }

    /**
     * Destroys the native capture; a no-op when not created or
     * unwired. Returns the destroy facts — a failure is recorded
     * in [lastCaptureDestroy], not hidden.
     */
    fun destroyCapture(): XrFrameCallFacts {
        val facts = nativeSample?.destroy()
            ?: LoaderMissingXrSampleBridge.destroy()
        lastCaptureDestroy = facts
        return facts
    }

    /**
     * Creates the native face tracker (visual data source only).
     * Requires SESSION_RUNNING — run after [beginSession]. With
     * no native face tracker wired, returns the loader-missing
     * facts. A failed create leaves the session running — face
     * tracking is best-effort and never aborts VR. The tracker is
     * only created when the attach enabled face tracking; on a
     * headset without it the facts say so (faceCreated null) and
     * the caller builds no face sampler.
     */
    fun createFaceTracker(): XrFaceCreateFacts {
        check(state == XrSessionState.SESSION_RUNNING) {
            "createFaceTracker() requires SESSION_RUNNING, was $state"
        }
        val facts = nativeFace?.create()
            ?: LoaderMissingXrFaceBridge.create()
        lastFaceTracker = facts
        return facts
    }

    /**
     * Destroys the native face tracker; a no-op when not created
     * or unwired. Returns the destroy facts — a failure is
     * recorded in [lastFaceTrackerDestroy], not hidden.
     */
    fun destroyFaceTracker(): XrFrameCallFacts {
        val facts = nativeFace?.destroy()
            ?: LoaderMissingXrFaceBridge.destroy()
        lastFaceTrackerDestroy = facts
        return facts
    }

    /**
     * Begins the session. With a native session wired, requires it
     * attached and runs the native begin first: a native begin
     * failure throws IllegalStateException (state stays READY) and
     * the facts land in [lastSessionCall]. Without one, this is the
     * trunk transition only (the harness / flat path).
     */
    fun beginSession() {
        val native = nativeSession
        if (native != null) {
            check(native.attached) {
                "beginSession() requires an attached native session — attach first"
            }
            val call = native.begin()
            lastSessionCall = call
            check(call.ok) {
                "native begin failed: ${call.reason}" +
                    (call.xrResult?.let { " (XrResult $it)" } ?: "") +
                    (call.vkResult?.let { " (VkResult $it)" } ?: "")
            }
        }
        controller.beginSession()
    }

    /**
     * Ends the session. With a native session wired, destroys the
     * native face tracker first, then the native capture (a
     * destroy failure after a clean run is recorded in
     * [lastFaceTrackerDestroy] / [lastCaptureDestroy] and does not
     * throw — the session cleanup destroys any tracker / capture
     * still standing), then ends the native session (a native end
     * failure throws, state stays SESSION_RUNNING), then destroys
     * the native swapchains — a destroy failure after a clean end
     * is recorded in [lastSwapchainCall] and does not throw (the
     * session did end; the native session cleanup destroys any
     * swapchains still standing) — then the trunk transition, then
     * the native detach. A detach failure after a clean end is
     * recorded in [lastSessionCall] and does not throw (the
     * runtime session did end; retry with [detachNativeSession]).
     */
    fun endSession() {
        val native = nativeSession
        if (nativeFace?.created == true) {
            destroyFaceTracker()
        }
        if (nativeSample?.created == true) {
            destroyCapture()
        }
        if (native != null && native.attached) {
            val call = native.end()
            lastSessionCall = call
            check(call.ok) {
                "native end failed: ${call.reason}" +
                    (call.xrResult?.let { " (XrResult $it)" } ?: "") +
                    (call.vkResult?.let { " (VkResult $it)" } ?: "")
            }
        }
        if (nativeSwapchain?.created == true) {
            destroySwapchains()
        }
        if (nativeQuad?.created == true) {
            destroyQuadSwapchain()
        }
        controller.endSession()
        if (native != null && native.attached) {
            lastSessionCall = native.detach()
        }
    }

    /** Retries the native detach after a failed one; a no-op when detached or unwired. */
    fun detachNativeSession(): XrSessionCallFacts {
        val call = nativeSession?.detach()
            ?: LoaderMissingXrSessionBridge.detach()
        lastSessionCall = call
        return call
    }

    /** Resets the session and drops the cached probe result and report. */
    fun reset() {
        controller.reset()
        cachedRuntime = null
        report = null
        captureCapabilities = TrackingCapabilities.NONE
        lastAttach = null
        lastSessionCall = null
        lastSwapchain = null
        lastSwapchainCall = null
        lastQuad = null
        lastQuadCall = null
        lastFrameCall = null
        lastCapture = null
        lastCaptureDestroy = null
        lastFaceTracker = null
        lastFaceTrackerDestroy = null
    }
}
