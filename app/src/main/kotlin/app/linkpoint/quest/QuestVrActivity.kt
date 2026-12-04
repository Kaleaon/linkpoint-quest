package app.linkpoint.quest

import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import app.linkpoint.core.net.UrlConnectionHttp
import app.linkpoint.core.xr.NoRuntimeXrProbe
import app.linkpoint.core.xr.XrProbeResult
import app.linkpoint.core.xr.XrRuntimeProbe
import app.linkpoint.core.xr.XrSessionState
import app.linkpoint.quest.login.CoreLogin
import app.linkpoint.quest.login.CoreLoginResult
import app.linkpoint.quest.login.NotLinkedCoreLogin
import app.linkpoint.quest.login.QuestLoginRequest
import app.linkpoint.quest.login.TrunkCoreLogin
import app.linkpoint.quest.login.loadQuestMfaHash
import app.linkpoint.quest.login.questDeviceId
import app.linkpoint.quest.login.saveQuestMfaHash
import app.linkpoint.quest.login.validateLoginRequest
import app.linkpoint.quest.render.EyeCopyPipeline
import app.linkpoint.quest.render.FilamentStereoRenderer
import app.linkpoint.quest.render.SyncedWorldScene
import app.linkpoint.quest.session.RegionConnect
import app.linkpoint.quest.session.RegionConnectResult
import app.linkpoint.quest.session.RegionFacts
import app.linkpoint.quest.session.ViewerSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import app.linkpoint.quest.xr.AndroidQuestProbe
import app.linkpoint.quest.xr.BODY_TRACKING_PERMISSION
import app.linkpoint.quest.xr.CapturePermissions
import app.linkpoint.quest.xr.EYE_TRACKING_PERMISSION
import app.linkpoint.quest.xr.CaptureSampler
import app.linkpoint.quest.xr.FrameLoop
import app.linkpoint.quest.xr.HAND_TRACKING_PERMISSION
import app.linkpoint.quest.xr.JniXrCopyBridge
import app.linkpoint.quest.xr.JniXrFilamentPlatformBridge
import app.linkpoint.quest.xr.JniXrFrameBridge
import app.linkpoint.quest.xr.JniXrLoaderBridge
import app.linkpoint.quest.xr.JniXrSampleBridge
import app.linkpoint.quest.xr.JniXrSessionBridge
import app.linkpoint.quest.xr.JniXrSwapchainBridge
import app.linkpoint.quest.xr.NativeXrCopy
import app.linkpoint.quest.xr.NativeXrFrame
import app.linkpoint.quest.xr.NativeXrFilamentPlatform
import app.linkpoint.quest.xr.NativeXrProbe
import app.linkpoint.quest.xr.NativeXrSample
import app.linkpoint.quest.xr.NativeXrSession
import app.linkpoint.quest.xr.NativeXrSwapchain
import app.linkpoint.quest.xr.QuestProbe
import app.linkpoint.quest.xr.QuestVrSession
import app.linkpoint.quest.xr.StereoFrameDriver
import app.linkpoint.quest.xr.SwapchainEyeImagesAdapter
import app.linkpoint.quest.xr.SwapchainLayout
import app.linkpoint.quest.xr.XrFilamentPlatformKind
import app.linkpoint.quest.xr.XrSampleKind
import app.linkpoint.quest.xr.XrSessionAttachKind
import app.linkpoint.quest.xr.XrSwapchainFacts
import app.linkpoint.quest.xr.XrSwapchainKind

/**
 * M1 VR activity skeleton for linkpoint-quest.
 *
 * What it does today: probes the headset (model + eye-tracking
 * capability as present / absent / permission-denied) and the OpenXR
 * runtime, shows the honest result in a flat panel, and offers the
 * login form, which calls the shared core login flow through
 * [CoreLogin]. With no runtime the panel says so and the flat login
 * stays usable — never a crash, never a fake session (the trunk
 * oracle's probe contract).
 *
 * What it does NOT do yet: the zero-copy path (Filament on the
 * XR session's Vulkan device, replacing the host-staging copy).
 * VR panels for the login form are still flat-only. The frame
 * loop (this M2 step) drives the renderer per frame on its own
 * thread: `xrWaitFrame` / `xrBeginFrame` / `xrLocateViews` /
 * `xrEndFrame` through [FrameLoop], with the copy pipeline
 * landing each eye's pixels into its acquired swapchain image.
 * The session feed (M2) wires a [ViewerSession] from a
 * successful login into the renderer: the scene draws the
 * region's objects from the session's snapshots, and the sky
 * until a snapshot arrives. The region connect (M2) opens the
 * simulator circuit from the login reply's region facts right
 * after login, so the session's store fills with live objects —
 * the handshake (UseCircuitCode → CompleteAgentMovement →
 * AgentMovementComplete) and the heartbeat + watchdog run on the
 * activity's IO scope. Until a real Quest runs it, everything is
 * still UNVERIFIED-ON-DEVICE.
 *
 * The login form calls the real grid login through [TrunkCoreLogin]
 * (vendored trunk `LoginClient.login` over `UrlConnectionHttp`) on a
 * worker thread, with the per-install device id and the shell's own
 * version — see `login/TrunkCoreLogin.kt`.
 *
 * No Compose here on purpose: the skeleton uses only platform views
 * so it verifies with `kotlinc` against `android.jar` on the dev VM
 * (Gradle does not run there).
 */
class QuestVrActivity : Activity() {

    /** The real binding (M1 login step); [NotLinkedCoreLogin] is the stand-in if it is ever unwired. */
    var coreLogin: CoreLogin = NotLinkedCoreLogin

    /**
     * The native OpenXR runtime probe (M1 loader step): one JNI
     * call enumerates extensions + creates an instance for the
     * runtime name. If `libquest_xr.so` is absent the bridge
     * degrades to loader-missing and the session reports
     * NO_RUNTIME honestly — never a crash on load.
     */
    var nativeProbe: NativeXrProbe = NativeXrProbe(
        JniXrLoaderBridge.tryCreate(),
    ) { eyeTrackingPermissionGranted(this) }

    /** The eye-tracking facts come from the one native probe call above. */
    var questProbe: QuestProbe = AndroidQuestProbe(
        extensionPresent = { nativeProbe.eyeTrackingExtensionPresent() },
        permissionGranted = { nativeProbe.eyeTrackingPermissionGranted() },
    )

    /** The native probe is the runtime probe; [NoRuntimeXrProbe] is the fallback if it is ever unwired. */
    var runtimeProbe: XrRuntimeProbe = nativeProbe

    /**
     * The native session attach (M2 attach step): instance + Vulkan
     * + xrCreateSession behind the JNI bridge. If `libquest_xr.so`
     * is absent the bridge degrades to loader-missing and the attach
     * reports it honestly — never a crash on load.
     */
    var nativeSession: NativeXrSession = NativeXrSession(
        JniXrSessionBridge.tryCreate(),
    )

    /**
     * The native swapchains (M2 swapchain step): one swapchain per
     * `PRIMARY_STEREO` view, created between the attach and the
     * begin. If `libquest_xr.so` is absent the bridge degrades to
     * loader-missing and the create reports it honestly — the
     * activity never crashes on load.
     */
    var nativeSwapchain: NativeXrSwapchain = NativeXrSwapchain(
        JniXrSwapchainBridge.tryCreate(),
    )

    /**
     * The native copy (M2 copy step): the Filament read-back bytes
     * into the acquired swapchain images, behind the JNI bridge.
     * If `libquest_xr.so` is absent the bridge degrades to
     * loader-missing and the copy reports it honestly — the
     * activity never crashes on load.
     */
    var nativeCopy: NativeXrCopy = NativeXrCopy(
        JniXrCopyBridge.tryCreate(),
    )

    /**
     * The native frame loop (M2 frame-loop step): `xrWaitFrame` /
     * `xrBeginFrame` / `xrLocateViews` / `xrEndFrame` plus the
     * LOCAL + VIEW reference spaces, behind the JNI bridge. If
     * `libquest_xr.so` is absent the bridge degrades to
     * loader-missing and the loop reports it honestly — the
     * activity never crashes on load.
     */
    var nativeFrame: NativeXrFrame = NativeXrFrame(
        JniXrFrameBridge.tryCreate(),
    )

    /**
     * The native per-frame capture sampling (M3 sampling step):
     * action sets for the eye-gaze pose + Touch controllers, hand
     * trackers, the body tracker. Created best-effort on Enter VR
     * after the frame spaces (a failure never aborts Enter VR —
     * the frame loop renders without a sampler then) and
     * destroyed by the session end. If `libquest_xr.so` is absent
     * the bridge degrades to loader-missing and the create reports
     * it honestly.
     */
    var nativeSample: NativeXrSample = NativeXrSample(
        JniXrSampleBridge.tryCreate(),
    )

    /**
     * The native Filament Vulkan platform (M2 zero-copy step, part
     * 1): the platform object built on the attached session's Vulkan
     * handles, for the Engine step to render straight into the XR
     * swapchain images. Created best-effort on Enter VR after the
     * swapchains — the copy path still renders if it is unavailable,
     * so a failure never aborts Enter VR — and destroyed on Exit VR
     * before the session ends (it borrows the session's handles).
     * If `libquest_xr.so` is absent the bridge degrades to
     * loader-missing and the create reports it honestly.
     */
    var nativeFilamentPlatform: NativeXrFilamentPlatform = NativeXrFilamentPlatform(
        JniXrFilamentPlatformBridge.tryCreate(),
    )

    /**
     * The grid session behind the world feed (M2 session-feed
     * step): created from a successful login, owns the scene
     * store, and hands the renderer its snapshot provider.
     * Null before login; the renderer gets a null provider
     * then and draws the sky.
     */
    var viewerSession: ViewerSession? = null
        private set

    /**
     * The region connection (M2 region-connect step): opened from
     * the login reply's region facts, feeding live simulator
     * messages into [viewerSession]. Null before login; the
     * renderer keeps drawing from the session's snapshots either
     * way (sky until the circuit delivers objects).
     */
    var regionConnect: RegionConnect? = null
        private set

    /** The scope the region connect runs on (IO: sockets + handshake waits). */
    private val regionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * The Filament stereo renderer (M2 renderer step): created on
     * Enter VR after the swapchains, destroyed on Exit VR. Null
     * outside a VR session. The renderer owns its Vulkan engine
     * and the synced world scene — see
     * `render/FilamentStereoRenderer.kt` and docs/M2-FILAMENT.md.
     * The frame loop drives it per frame; until a real Quest
     * runs it, everything is UNVERIFIED-ON-DEVICE.
     */
    var renderer: FilamentStereoRenderer? = null
        private set

    /**
     * The per-frame copy pipeline (M2 copy step): created on Enter
     * VR with the renderer, destroyed (nulled) on Exit VR. Null
     * outside a VR session. It wires the renderer's read-back to
     * the native copy through the driver's copy hook — the frame
     * loop calls it every rendered frame.
     */
    var copyPipeline: EyeCopyPipeline? = null
        private set

    /**
     * The frame loop (M2 frame-loop step): created on Enter VR
     * after the session begins, runs on its own thread until Exit
     * VR asks it to stop. Null outside a VR session.
     */
    var frameLoop: FrameLoop? = null
        private set

    /** The stereo frame driver the loop drives; null outside a VR session. */
    var frameDriver: StereoFrameDriver? = null
        private set

    /** The loop's worker thread; null outside a VR session. */
    var frameLoopThread: Thread? = null
        private set

    private lateinit var session: QuestVrSession
    private lateinit var statusView: TextView
    private lateinit var vrButton: Button
    private lateinit var vrStatusView: TextView
    private lateinit var userField: EditText
    private lateinit var passwordField: EditText
    private lateinit var gridField: EditText
    private lateinit var startField: EditText
    private lateinit var mfaField: EditText
    private lateinit var tosBox: CheckBox
    private lateinit var criticalBox: CheckBox
    private lateinit var loginButton: Button
    private lateinit var loginStatusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // The real M1 login binding: trunk LoginClient over plain
        // java.net HTTP, per-install device id, this shell's version.
        coreLogin = TrunkCoreLogin(
            http = UrlConnectionHttp(),
            deviceId = questDeviceId(this),
            viewerVersion = QuestBuildInfo.VERSION_NAME,
            loadMfaHash = { loadQuestMfaHash(this) },
            saveMfaHash = { saveQuestMfaHash(this, it) },
        )

        session = QuestVrSession(
            runtimeProbe, questProbe, nativeSession, nativeSwapchain, nativeFrame,
            nativeSample,
            // The M3 capture permissions, read live at attach time
            // (the OS permission can be granted between probe and
            // attach; the resolver treats a null as unknown).
            capturePermissions = {
                CapturePermissions(
                    eyeTracking = eyeTrackingPermissionGranted(this),
                    handTracking = handTrackingPermissionGranted(this),
                    bodyTracking = bodyTrackingPermissionGranted(this),
                )
            },
        )
        session.probeRuntime()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        statusView = TextView(this).apply { textSize = 18f }
        root.addView(statusView, fullWidth())
        vrButton = Button(this).apply {
            text = "Enter VR"
            setOnClickListener { onVrClicked() }
        }
        root.addView(vrButton, fullWidth())
        vrStatusView = TextView(this).apply { setPadding(0, 8, 0, 0) }
        root.addView(vrStatusView, fullWidth())
        root.addView(TextView(this).apply {
            text = "Log in"
            textSize = 22f
            setPadding(0, 32, 0, 8)
        }, fullWidth())

        userField = EditText(this).apply { hint = "Avatar name (First Last)" }
        root.addView(userField, fullWidth())
        passwordField = EditText(this).apply {
            hint = "Password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        root.addView(passwordField, fullWidth())
        gridField = EditText(this).apply {
            hint = "Grid (agni, aditi, osgrid, kitely)"
            setText("agni")
        }
        root.addView(gridField, fullWidth())
        startField = EditText(this).apply {
            hint = "Start (last, home, or uri:Region&x&y&z)"
            setText("last")
        }
        root.addView(startField, fullWidth())
        mfaField = EditText(this).apply {
            hint = "MFA code (only if the grid asks for one)"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        root.addView(mfaField, fullWidth())
        tosBox = CheckBox(this).apply { text = "I accept the Terms of Service" }
        root.addView(tosBox, fullWidth())
        criticalBox = CheckBox(this).apply { text = "I have read the grid's critical message" }
        root.addView(criticalBox, fullWidth())

        loginButton = Button(this).apply {
            text = "Log in"
            setOnClickListener { onLoginClicked() }
        }
        root.addView(loginButton, fullWidth())
        loginStatusView = TextView(this).apply { setPadding(0, 16, 0, 0) }
        root.addView(loginStatusView, fullWidth())

        setContentView(root)
        renderStatus()
    }

    override fun onDestroy() {
        // The circuit must not outlive the activity: stop the
        // loops, close the socket, drop the scope.
        regionConnect?.disconnect()
        regionScope.cancel()
        super.onDestroy()
    }

    private fun fullWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
    )

    /**
     * The Horizon OS eye-tracking permission, read at probe time.
     * `checkSelfPermission` returns DENIED for an undeclared or
     * unknown permission, which is the honest "not granted" answer
     * on a headset without the permission — and on Quest 2/3/3S the
     * hardware check in `resolveEyeTracking` fires first anyway, so
     * a denied permission there never misreports as
     * PERMISSION_DENIED. The OS prompt itself is an M3 item (the
     * user grants it in Settings / on first eye-tracking use).
     */
    private fun eyeTrackingPermissionGranted(activity: Activity): Boolean =
        activity.checkSelfPermission(EYE_TRACKING_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * The Horizon OS hand-tracking permission, read at attach time
     * (M3 capture seams). Same `checkSelfPermission` discipline
     * as eye tracking; the in-viewer toggle is a later M3 item and
     * the OS permission alone never starts capture.
     */
    private fun handTrackingPermissionGranted(activity: Activity): Boolean =
        activity.checkSelfPermission(HAND_TRACKING_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * The Horizon OS body-tracking permission, read at attach time
     * (M3 capture seams). Meta documents it as an install-time
     * permission (granted automatically once declared), so this
     * normally reads granted — the resolver still asks the OS
     * rather than assuming, because the OS is the authority.
     */
    private fun bodyTrackingPermissionGranted(activity: Activity): Boolean =
        activity.checkSelfPermission(BODY_TRACKING_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED

    /** The probe result, as plain lines. Unknown values show "—", never invented. */
    private fun renderStatus() {
        val report = session.report
        val lines = StringBuilder()
        lines.append("Headset: ")
        if (report == null) {
            lines.append("—\n")
        } else {
            lines.append("${report.headsetModel} (${report.manufacturer})\n")
        }
        lines.append("XR session: ${session.state}")
        when (val runtime = report?.runtime) {
            is XrProbeResult.Present -> lines.append(" — ${runtime.runtimeName}\n")
            is XrProbeResult.Absent -> lines.append(" — ${runtime.reason}\n")
            is XrProbeResult.LoaderMissing -> lines.append(" — ${runtime.reason}\n")
            null -> {
                if (session.state == XrSessionState.ERROR) {
                    lines.append(" — probe failed: ${session.lastError?.message ?: "—"}\n")
                } else {
                    lines.append("\n")
                }
            }
        }
        if (report == null) {
            lines.append("Eye tracking: —\n")
        } else {
            lines.append("Eye tracking: ${report.eyeTracking}\n${report.eyeTrackingDetail}\n")
        }
        // The M3 capture capabilities, resolved at attach time from
        // the attach facts + OS permissions — shown only once a
        // session is attached, so the pre-attach NONE (all ABSENT)
        // never reads as a probed answer.
        if (session.nativeAttached) {
            val caps = session.captureCapabilities
            lines.append(
                "Capture: eyes ${caps.eyeTracking} · hands ${caps.handTracking} · " +
                    "body ${caps.bodyTracking} · controllers ${caps.controllers} " +
                    "(controllers probed at action-set creation, next chunk)\n",
            )
        }
        if (session.state == XrSessionState.NO_RUNTIME) {
            lines.append("\nNo XR runtime found on this device — flat login below. " +
                "Stereo in-world (M2) needs a runtime.")
        }
        statusView.text = lines.toString().trimEnd()
        statusView.gravity = Gravity.START
        renderVrStatus()
    }

    /** The native VR session line + the Enter/Exit VR button state. */
    private fun renderVrStatus() {
        vrButton.text = when (session.state) {
            XrSessionState.SESSION_RUNNING -> "Exit VR"
            else -> "Enter VR"
        }
        vrButton.isEnabled = session.state == XrSessionState.READY ||
            session.state == XrSessionState.SESSION_RUNNING
        val attach = session.lastAttach
        val swapchain = session.lastSwapchain
        vrStatusView.text = when {
            session.state == XrSessionState.SESSION_RUNNING ->
                "VR session running" +
                    (attach?.systemName?.let { " on $it" } ?: "") +
                    swapchainLine(swapchain) +
                    platformLine() +
                    rendererLine() +
                    loopLine()
            swapchain != null && swapchain.kind != XrSwapchainKind.CREATED ->
                "VR swapchains failed: ${swapchain.reason}" +
                    (swapchain.xrResult?.let { " (XrResult $it)" } ?: "")
            attach == null -> "VR session not attached yet."
            attach.kind == XrSessionAttachKind.ATTACHED ->
                "VR session attached" +
                    (attach.systemName?.let { " on $it" } ?: "") +
                    " (${attach.viewConfig}) — not begun."
            else -> "VR attach failed: ${attach.reason}" +
                (attach.xrResult?.let { " (XrResult $it)" } ?: "") +
                (attach.vkResult?.let { " (VkResult $it)" } ?: "")
        }
    }

    /** " — loop 12 rendered, 0 skipped, 0 empty, 0 failed" or "" when no loop. */
    private fun loopLine(): String {
        val loop = frameLoop ?: return ""
        return " — loop ${loop.framesRendered} rendered" +
            ", ${loop.framesSkipped} skipped" +
            ", ${loop.framesEmpty} empty" +
            ", ${loop.framesFailed} failed" +
            (loop.stopReason?.let { " (stopped: $it)" } ?: "")
    }

    /**
     * " — Filament platform ready (zero-copy, XR Vulkan device)" when
     * the platform was created, " — Filament platform unavailable:
     * <reason> (copy path in use)" when the best-effort create
     * failed, or "" before any create attempt.
     */
    private fun platformLine(): String {
        val facts = nativeFilamentPlatform.lastCreate ?: return ""
        return if (facts.kind == XrFilamentPlatformKind.READY) {
            " — Filament platform ready (zero-copy, XR Vulkan device)"
        } else {
            " — Filament platform unavailable: ${facts.reason} (copy path in use)"
        }
    }

    /** " — renderer ready (Filament 1.81.0, Vulkan, sky scene)" or "" when none. */
    private fun rendererLine(): String {
        val r = renderer ?: return ""
        return " — renderer ready (Filament 1.81.0, Vulkan, sky scene" +
            ", ${r.eyesRendered} eyes rendered)" +
            copyLine()
    }

    /** " — copy ready (N copied, M failed)" or "" when no pipeline. */
    private fun copyLine(): String {
        val p = copyPipeline ?: return ""
        return " — copy ready (${p.copiesSucceeded} copied" +
            ", ${p.copiesFailed} failed, ${p.copiesSkipped} skipped)"
    }

    /** " — swapchains 2× 2064×2208 (format 100)" or "" when none were created. */
    private fun swapchainLine(swapchain: XrSwapchainFacts?): String {
        val views = swapchain?.views
        if (swapchain?.kind != XrSwapchainKind.CREATED || views.isNullOrEmpty()) return ""
        return " — swapchains ${views.size}× ${views[0].width}×${views[0].height}" +
            " (format ${views[0].format})"
    }

    /**
     * Enter / exit VR. The attach + swapchains + Filament platform
     * (best-effort, zero-copy part 1 — a platform failure never
     * aborts Enter VR; the copy path still renders) + renderer +
     * copy pipeline + begin + frame spaces + loop thread run on a
     * worker thread (xrCreateSession can block); every failure is
     * shown with its real reason and native code, never a fake
     * session. A failed swapchain create detaches the session
     * again (see QuestVrSession), so Enter VR retries cleanly —
     * and a failed renderer create destroys the swapchains and
     * detaches too, for the same reason; a failed frame-spaces
     * create destroys the renderer, the swapchains, and the
     * session too. Exit VR stops the loop thread first (bounded
     * join — a thread stuck in xrWaitFrame reports, but never
     * blocks the exit), destroys the frame spaces, then the
     * Filament platform, then ends the session, then drops the
     * copy pipeline and destroys the renderer.
     */
    private fun onVrClicked() {
        vrButton.isEnabled = false
        Thread {
            val message = try {
                if (session.state == XrSessionState.SESSION_RUNNING) {
                    frameLoop?.requestStop()
                    frameLoopThread?.join(5000)
                    val loopStopped = frameLoopThread?.isAlive != true
                    frameLoop = null
                    frameLoopThread = null
                    frameDriver = null
                    val spaces = session.destroyFrameSpaces()
                    // The Filament platform borrows the session's
                    // Vulkan handles, so it is destroyed before the
                    // session ends (and before the renderer, which
                    // owns its own engine). A destroy failure is
                    // reported below like the other teardown steps.
                    val platformCall = nativeFilamentPlatform.destroy()
                    session.endSession()
                    copyPipeline = null
                    renderer?.destroy()
                    renderer = null
                    val swapchainCall = session.lastSwapchainCall
                    val call = session.lastSessionCall
                    if (!loopStopped) {
                        "VR session ended, but the frame loop thread did not stop."
                    } else if (!spaces.ok) {
                        "VR session ended, but frame spaces destroy failed: ${spaces.reason}"
                    } else if (!platformCall.ok) {
                        "VR session ended, but Filament platform destroy failed: ${platformCall.reason}"
                    } else if (swapchainCall != null && !swapchainCall.ok) {
                        "VR session ended, but swapchain destroy failed: ${swapchainCall.reason}"
                    } else if (call != null && !call.ok) {
                        "VR session ended, but detach failed: ${call.reason}"
                    } else {
                        "VR session ended."
                    }
                } else {
                    val attach = session.attachNativeSession()
                    if (attach.kind != XrSessionAttachKind.ATTACHED) {
                        "VR attach failed: ${attach.reason}"
                    } else {
                        val swapchains = session.createSwapchains()
                        if (swapchains.kind != XrSwapchainKind.CREATED) {
                            "VR swapchains failed: ${swapchains.reason}" +
                                (swapchains.xrResult?.let { " (XrResult $it)" } ?: "")
                        } else {
                            // The Filament platform (zero-copy part
                            // 1): best-effort — the copy path still
                            // renders if it is unavailable, so a
                            // failure never aborts Enter VR. The
                            // status line reports it (platformLine).
                            nativeFilamentPlatform.create()
                            val firstView = swapchains.views[0]
                            var rendererError: String? = null
                            val createdRenderer = try {
                                FilamentStereoRenderer(
                                    // The session feed's provider
                                    // when logged in; null before
                                    // login, and the scene draws
                                    // the sky until a snapshot
                                    // arrives (docs/M2-SESSION-FEED.md).
                                    worldSceneFactory = { engine -> SyncedWorldScene(engine, applicationContext, viewerSession?.snapshotProvider) },
                                    swapchainWidth = firstView.width,
                                    swapchainHeight = firstView.height,
                                    layout = SwapchainLayout.PER_EYE,
                                    // The copy pipeline reads the
                                    // targets back — the renderer
                                    // must issue readPixels per eye.
                                    readbackEnabled = true,
                                )
                            } catch (t: Throwable) {
                                rendererError = t.message
                                    ?: t::class.simpleName ?: "unknown error"
                                null
                            }
                            if (createdRenderer == null) {
                                session.destroySwapchains()
                                session.detachNativeSession()
                                "VR renderer failed: $rendererError"
                            } else {
                                renderer = createdRenderer
                                copyPipeline = EyeCopyPipeline(
                                    readback = createdRenderer,
                                    swapchain = nativeSwapchain,
                                    copy = nativeCopy,
                                )
                                session.beginSession()
                                val spaces = session.createFrameSpaces()
                                if (!spaces.ok) {
                                    copyPipeline = null
                                    createdRenderer.destroy()
                                    renderer = null
                                    session.destroySwapchains()
                                    session.detachNativeSession()
                                    "VR frame spaces failed: ${spaces.reason}" +
                                        (spaces.xrResult?.let { " (XrResult $it)" } ?: "")
                                } else {
                                    // The M3 capture (per-frame
                                    // sampling): best-effort — a
                                    // failed create never aborts
                                    // Enter VR, the loop renders
                                    // without a sampler then (the
                                    // status line says which).
                                    val captureFacts = session.createCapture()
                                    val captureSampler =
                                        if (captureFacts.kind == XrSampleKind.OK) {
                                            CaptureSampler(nativeSample)
                                        } else {
                                            null
                                        }
                                    val driver = StereoFrameDriver(
                                        { session.state },
                                        firstView.width,
                                        firstView.height,
                                        SwapchainLayout.PER_EYE,
                                    )
                                    frameDriver = driver
                                    val loop = FrameLoop(
                                        nativeFrame,
                                        driver,
                                        createdRenderer,
                                        SwapchainEyeImagesAdapter(nativeSwapchain),
                                        copyPipeline,
                                        captureSampler,
                                    )
                                    frameLoop = loop
                                    val loopThread = Thread { loop.run() }
                                    loopThread.isDaemon = true
                                    loopThread.start()
                                    frameLoopThread = loopThread
                                    "VR session running on ${attach.systemName ?: "headset"}." +
                                        if (captureSampler != null) {
                                            " Capture live."
                                        } else {
                                            " Capture unavailable: ${captureFacts.reason}"
                                        }
                                }
                            }
                        }
                    }
                }
            } catch (t: Throwable) {
                t.message ?: "VR session failed: ${t::class.simpleName}"
            }
            runOnUiThread {
                vrStatusView.text = message
                renderStatus()
            }
        }.start()
    }

    private fun onLoginClicked() {
        val request = QuestLoginRequest(
            gridKey = gridField.text.toString().trim().ifEmpty { "agni" },
            username = userField.text.toString(),
            password = passwordField.text.toString(),
            start = startField.text.toString().trim().ifEmpty { "last" },
            agreeToTos = tosBox.isChecked,
            readCritical = criticalBox.isChecked,
            mfaToken = mfaField.text.toString().trim(),
        )
        val problem = validateLoginRequest(request)
        if (problem != null) {
            loginStatusView.text = problem
            return
        }
        loginButton.isEnabled = false
        loginStatusView.text = "Logging in…"
        Thread {
            val result = try {
                coreLogin.login(request)
            } catch (t: Throwable) {
                CoreLoginResult.Failed(t.message ?: "Login failed")
            } finally {
                // The password and the single-use MFA code never linger
                // in the fields after an attempt.
                runOnUiThread {
                    passwordField.setText("")
                    mfaField.setText("")
                }
            }
            runOnUiThread {
                loginButton.isEnabled = true
                loginStatusView.text = when (result) {
                    is CoreLoginResult.LoggedIn -> {
                        // The session feed starts here: the login
                        // facts become the grid session whose
                        // snapshots the renderer draws — and the
                        // region connect opens the simulator
                        // circuit from the reply's region facts, so
                        // live objects start flowing into it.
                        regionConnect?.disconnect()
                        viewerSession = ViewerSession(result.avatarName, result.agentId)
                        val facts = result.region?.let { RegionFacts.fromLogin(it, result.agentId) }
                        if (facts == null) {
                            "Logged in as ${result.avatarName} — world feed ready " +
                                "(no region connected yet; objects arrive with the sim circuit)."
                        } else {
                            // The pose source is the frame loop's
                            // latest solved frame (null until Enter
                            // VR runs) — Layer 1 egress: the idle
                            // AgentUpdate carries the solved
                            // head/torso at grid rate once VR is
                            // running (docs/M3-EGRESS-LAYER1.md).
                            val rc = RegionConnect(
                                viewerSession!!, regionScope,
                                http = UrlConnectionHttp(),
                                poseSource = { frameLoop?.lastSolved },
                            )
                            regionConnect = rc
                            regionScope.launch {
                                when (val connected = rc.connect(facts)) {
                                    is RegionConnectResult.Connected ->
                                        runOnUiThread {
                                            loginStatusView.text =
                                                "Logged in as ${result.avatarName} — connected to " +
                                                    connected.region.name +
                                                    " (region ${connected.region.regionHandle})."
                                        }
                                    is RegionConnectResult.Failed ->
                                        runOnUiThread {
                                            loginStatusView.text =
                                                "Logged in as ${result.avatarName} — region connect failed: " +
                                                    connected.reason +
                                                    " (the world feed stays empty; try logging in again)."
                                        }
                                }
                            }
                            "Logged in as ${result.avatarName} — connecting to the region…"
                        }
                    }
                    is CoreLoginResult.Refused ->
                        result.message + if (result.mfaRequired) {
                            " Enter the code from your authenticator app."
                        } else {
                            ""
                        }
                    CoreLoginResult.NotLinked ->
                        "Core login is not linked yet — the linkpoint-base Android " +
                        "binding lands in the next M1 step. Nothing was sent."
                    is CoreLoginResult.Failed -> result.message
                }
            }
        }.start()
    }
}
