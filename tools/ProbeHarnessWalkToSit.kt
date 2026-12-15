package app.linkpoint.quest.tools

import app.linkpoint.core.net.AgentControl
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.FOLLOW_RUN_M
import app.linkpoint.quest.xr.FOLLOW_STALE_MS
import app.linkpoint.quest.xr.SitPanelState
import app.linkpoint.quest.xr.VrSitState
import app.linkpoint.quest.xr.WALK_TO_SIT_ARRIVE_M
import app.linkpoint.quest.xr.WalkToSitOutcome
import app.linkpoint.quest.xr.renderSitPanelPixels
import app.linkpoint.quest.xr.startWalkToSit
import app.linkpoint.quest.xr.walkToSitButtonLabel
import app.linkpoint.quest.xr.walkToSitDistance
import app.linkpoint.quest.xr.walkToSitEndedStatus
import app.linkpoint.quest.xr.walkToSitLine
import app.linkpoint.quest.xr.walkToSitNeeded
import app.linkpoint.quest.xr.walkToSitStatus
import app.linkpoint.quest.xr.walkToSitTick
import java.util.UUID
import kotlin.math.abs

/**
 * ProbeHarness section 423 (M6 step 369) lives in
 * its own file, like sections 332-422:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: SIT ON OBJECT fired AgentRequestSit from
 * wherever the wearer stood; the stock viewer's sit
 * autopilot walks to the seat first. Now a far tap
 * walks (follow steering), arrival sends the same
 * request, stick/second tap cancels, a vanished
 * object ends it lost, unknown distance keeps the
 * immediate request.
 */
internal fun walkToSitChecks() {
    val objectId = UUID.randomUUID()
    val here = Vec3(128f, 128f, 30f)
    val chair = Vec3(138f, 128f, 30f)

    // --- 423. M6, autopilot walk-to-sit, step 369
    // (docs/M6-WALK-TO-SIT.md).
    check("far seat needs the walk, near seat sits at once") {
        walkToSitNeeded(here, chair) &&
            !walkToSitNeeded(here, Vec3(129f, 128f, 30f)) &&
            !walkToSitNeeded(here, Vec3(128f + WALK_TO_SIT_ARRIVE_M, 128f, 30f))
    }
    check("unknown distance never walks - request goes out as before") {
        !walkToSitNeeded(null, chair) && !walkToSitNeeded(here, null) &&
            !walkToSitNeeded(here, Vec3(Float.NaN, 0f, 0f)) &&
            walkToSitDistance(null, chair) == null
    }
    check("distance is horizontal - height never blocks the sit") {
        walkToSitDistance(here, Vec3(129f, 128f, 90f)) == 1f
    }
    check("tick walks toward the seat with AT_POS only inside run range") {
        val state = startWalkToSit(objectId, 42L, chair, 1_000L)
        val tick = walkToSitTick(state, here, 0f, chair, false, 1_100L)
        tick.outcome == WalkToSitOutcome.WALKING && !tick.running &&
            tick.control?.controlFlags == AgentControl.AT_POS &&
            abs((tick.control?.yawOffsetRadians ?: 9f)) < 0.001f &&
            tick.state?.updatedAtMs == 1_100L
    }
    check("tick runs past the follow run distance") {
        val far = Vec3(128f + FOLLOW_RUN_M + 5f, 128f, 30f)
        val state = startWalkToSit(objectId, 42L, far, 1_000L)
        val tick = walkToSitTick(state, here, 0f, far, false, 1_100L)
        tick.outcome == WalkToSitOutcome.WALKING && tick.running &&
            tick.control?.controlFlags == (AgentControl.AT_POS or AgentControl.FAST_AT)
    }
    check("arrival inside the circle ends the walk for the sit send") {
        val state = startWalkToSit(objectId, 42L, chair, 1_000L)
        val tick = walkToSitTick(state, Vec3(136.5f, 128f, 30f), 0f, chair, false, 1_100L)
        tick.outcome == WalkToSitOutcome.ARRIVED && tick.state == null && tick.control == null
    }
    check("stick deflection cancels at once") {
        val state = startWalkToSit(objectId, 42L, chair, 1_000L)
        val tick = walkToSitTick(state, here, 0f, chair, true, 1_100L)
        tick.outcome == WalkToSitOutcome.CANCELLED && tick.state == null && tick.control == null
    }
    check("no pose or position waits, state stands") {
        val state = startWalkToSit(objectId, 42L, chair, 1_000L)
        val tick = walkToSitTick(state, null, null, chair, false, 1_100L)
        tick.outcome == WalkToSitOutcome.WAITING && tick.state != null && tick.control == null
    }
    check("vanished object goes lost past the stale window, no sit") {
        val state = startWalkToSit(objectId, 42L, chair, 1_000L)
        val tick = walkToSitTick(state, here, 0f, null, false, 1_000L + FOLLOW_STALE_MS + 1)
        tick.outcome == WalkToSitOutcome.LOST && tick.state == null && tick.control == null
    }
    check("fresh position refreshes the stamp - a moving seat is followed") {
        val state = startWalkToSit(objectId, 42L, chair, 1_000L)
        val moved = Vec3(140f, 128f, 30f)
        val tick = walkToSitTick(state, here, 0f, moved, false, 1_000L + FOLLOW_STALE_MS + 1)
        tick.outcome == WalkToSitOutcome.WALKING && tick.state?.position == moved
    }
    check("status and ended lines name the seat and the stop") {
        walkToSitStatus(42L) == "WALKING TO OBJECT 42 - TAP SIT TO STOP" &&
            walkToSitEndedStatus(WalkToSitOutcome.CANCELLED) == "WALK TO SIT STOPPED" &&
            walkToSitEndedStatus(WalkToSitOutcome.LOST) == "OBJECT GONE - WALK TO SIT ENDED"
    }
    check("button reads STOP WALK only for the walked-to object") {
        val state = startWalkToSit(objectId, 42L, chair, 1_000L)
        walkToSitButtonLabel(state, 42L) == "STOP WALK 42" &&
            walkToSitButtonLabel(state, 7L) == null &&
            walkToSitButtonLabel(null, 42L) == null
    }
    check("flat line names the walk, waiting beats running") {
        val state = startWalkToSit(objectId, 42L, chair, 1_000L)
        walkToSitLine(null) == "" &&
            walkToSitLine(state) == " — Walking to sit on object 42" &&
            walkToSitLine(state, waiting = true, running = true)
                .endsWith("(waiting)") &&
            walkToSitLine(state, running = true).endsWith("(running)")
    }
    check("sit panel renders with a walk standing") {
        val state = startWalkToSit(objectId, 42L, chair, 1_000L)
        val pixels = renderSitPanelPixels(
            SitPanelState(
                sit = VrSitState.EMPTY.withTouchedObject(objectId, 42L),
                walkToSit = state,
                status = walkToSitStatus(42L),
            ),
            1024, 512,
        )
        pixels.size == 1024 * 512 * 4
    }
}
