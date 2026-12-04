package app.linkpoint.quest.xr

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
 * Pure Kotlin; the Android activity owns the platform probes.
 */
class QuestVrSession(
    runtimeProbe: XrRuntimeProbe,
    private val questProbe: QuestProbe,
    private val nativeSession: NativeXrSession? = null,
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
     * native session wired, returns the loader-missing facts.
     */
    fun attachNativeSession(): XrSessionAttachFacts {
        check(state == XrSessionState.READY) {
            "attachNativeSession() requires READY, was $state"
        }
        val facts = nativeSession?.attach()
            ?: LoaderMissingXrSessionBridge.attach()
        lastAttach = facts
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
     * Ends the session. With a native session wired, ends the native
     * session first (a native end failure throws, state stays
     * SESSION_RUNNING), then the trunk transition, then the native
     * detach — a detach failure after a clean end is recorded in
     * [lastSessionCall] and does not throw (the runtime session did
     * end; retry with [detachNativeSession]).
     */
    fun endSession() {
        val native = nativeSession
        if (native != null && native.attached) {
            val call = native.end()
            lastSessionCall = call
            check(call.ok) {
                "native end failed: ${call.reason}" +
                    (call.xrResult?.let { " (XrResult $it)" } ?: "") +
                    (call.vkResult?.let { " (VkResult $it)" } ?: "")
            }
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
        lastAttach = null
        lastSessionCall = null
    }
}
