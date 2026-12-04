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
 * Pure Kotlin; the Android activity owns the platform probes.
 */
class QuestVrSession(
    runtimeProbe: XrRuntimeProbe,
    private val questProbe: QuestProbe,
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

    fun beginSession() = controller.beginSession()

    fun endSession() = controller.endSession()

    /** Resets the session and drops the cached probe result and report. */
    fun reset() {
        controller.reset()
        cachedRuntime = null
        report = null
    }
}
