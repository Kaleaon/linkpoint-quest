package app.linkpoint.quest.tools

import app.linkpoint.core.net.Incoming
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.VrViewerTime
import app.linkpoint.quest.session.viewerTimeFrom
import kotlin.math.PI
import kotlin.math.abs

/**
 * ProbeHarness section 441 (M6 step 387) lives in
 * its own file, like sections 332-440:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: SimulatorViewerTime (Low 150) sat decoded
 * in the trunk but RegionConnect had no dispatch arm
 * for it, so the simulator's space-time counter was
 * dropped on arrival. Now it lands on the session
 * through VrViewerTime, anchored at arrival for
 * dead-reckoning; sun fields diagnostics only.
 * Docs: docs/M6-VIEWER-TIME.md.
 */
internal fun viewerTimeChecks() {
    fun message(
        usec: Long = 1_000_000L,
        sunPhase: Float = 0f,
        sunDirection: FloatArray = floatArrayOf(0.1f, 0.2f, 0.3f),
        sunAngVelocity: FloatArray = floatArrayOf(0.01f, 0.02f, 0.03f),
    ) = Incoming.SimulatorViewerTime(
        usecSinceStart = usec,
        secPerDay = 14_400L,
        secPerYear = 5_256_000L,
        sunDirection = sunDirection,
        sunPhase = sunPhase,
        sunAngVelocity = sunAngVelocity,
    )
    // Circular: 23.9999996 and 0.0 are the same midnight.
    fun near(a: Double, b: Double): Boolean {
        val d = abs(a - b) % 24.0
        return minOf(d, 24.0 - d) < 1e-4
    }

    // --- 441. M6, SimulatorViewerTime dispatch,
    // step 387 (docs/M6-VIEWER-TIME.md).
    check("apply stores every field with the arrival anchor") {
        val session = ViewerSession("First Last", "00000000-0000-0000-0000-000000000001")
        session.applyViewerTime(message(sunPhase = 1.5f), 50_000L)
        val t = session.viewerTime
        t != null && t.usecSinceStart == 1_000_000L &&
            t.secPerDay == 14_400L && t.secPerYear == 5_256_000L &&
            t.sunDirection.contentEquals(floatArrayOf(0.1f, 0.2f, 0.3f)) &&
            t.sunPhase == 1.5f &&
            t.sunAngVelocity.contentEquals(floatArrayOf(0.01f, 0.02f, 0.03f)) &&
            t.receivedAtMs == 50_000L
    }
    check("space time at the anchor is the counter itself") {
        viewerTimeFrom(message(), 50_000L).spaceTimeUsecAt(50_000L) == 1_000_000L
    }
    check("space time dead-reckons by elapsed wall clock") {
        viewerTimeFrom(message(), 50_000L).spaceTimeUsecAt(51_500L) ==
            1_000_000L + 1_500_000L
    }
    check("session reader dead-reckons the standing clock") {
        val session = ViewerSession("First Last", "00000000-0000-0000-0000-000000000001")
        session.applyViewerTime(message(), 50_000L)
        session.spaceTimeUsecNow(52_000L) == 3_000_000L
    }
    check("reader is null before the first message") {
        val session = ViewerSession("First Last", "00000000-0000-0000-0000-000000000001")
        session.viewerTime == null && session.spaceTimeUsecNow(50_000L) == null
    }
    check("sun phase 0 is 06:00 sunrise") {
        near(VrViewerTime.sunPhaseToHours(0f), 6.0)
    }
    check("sun phase pi/2 is 12:00 noon") {
        near(VrViewerTime.sunPhaseToHours((PI / 2).toFloat()), 12.0)
    }
    check("sun phase pi is 18:00 sunset") {
        near(VrViewerTime.sunPhaseToHours(PI.toFloat()), 18.0)
    }
    check("sun phase 3pi/2 is 00:00 midnight") {
        near(VrViewerTime.sunPhaseToHours((3 * PI / 2).toFloat()), 0.0)
    }
    check("sun phase wraps past a full turn") {
        near(VrViewerTime.sunPhaseToHours((2 * PI).toFloat()), 6.0) &&
            near(VrViewerTime.sunPhaseToHours((2 * PI + PI / 2).toFloat()), 12.0)
    }
    check("negative sun phase wraps into the day") {
        near(VrViewerTime.sunPhaseToHours((-PI / 2).toFloat()), 0.0)
    }
    check("second message replaces and re-anchors") {
        val session = ViewerSession("First Last", "00000000-0000-0000-0000-000000000001")
        session.applyViewerTime(message(usec = 1_000_000L), 50_000L)
        session.applyViewerTime(message(usec = 9_000_000L), 60_000L)
        session.viewerTime?.receivedAtMs == 60_000L &&
            session.spaceTimeUsecNow(60_000L) == 9_000_000L &&
            session.spaceTimeUsecNow(61_000L) == 10_000_000L
    }
    check("clearWorld drops the old sim's clock") {
        val session = ViewerSession("First Last", "00000000-0000-0000-0000-000000000001")
        session.applyViewerTime(message(), 50_000L)
        session.clearWorld()
        session.viewerTime == null && session.spaceTimeUsecNow(51_000L) == null
    }
    check("disconnect drops the clock and refuses later ones") {
        val session = ViewerSession("First Last", "00000000-0000-0000-0000-000000000001")
        session.applyViewerTime(message(), 50_000L)
        session.disconnect()
        session.applyViewerTime(message(), 51_000L)
        session.viewerTime == null && session.spaceTimeUsecNow(51_000L) == null
    }
    check("short sun arrays read missing components as zero") {
        val t = viewerTimeFrom(
            message(
                sunDirection = floatArrayOf(0.5f),
                sunAngVelocity = FloatArray(0),
            ),
            50_000L,
        )
        t.sunDirection.contentEquals(floatArrayOf(0.5f, 0f, 0f)) &&
            t.sunAngVelocity.contentEquals(floatArrayOf(0f, 0f, 0f))
    }
    check("standing clock is copied from the message arrays") {
        val direction = floatArrayOf(0.1f, 0.2f, 0.3f)
        val t = viewerTimeFrom(message(sunDirection = direction), 50_000L)
        direction[0] = 9f
        t.sunDirection[0] == 0.1f
    }
}
