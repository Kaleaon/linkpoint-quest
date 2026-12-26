package app.linkpoint.quest.xr

import app.linkpoint.core.scene.Vec3
import java.util.UUID
import kotlin.math.sqrt

/**
 * M6 parity, step 369 — autopilot walk-to-sit
 * (docs/M6-WALK-TO-SIT.md).
 *
 * Pure Kotlin, no Android imports: tapping SIT ON OBJECT
 * for a touched object that stands farther than
 * [WALK_TO_SIT_ARRIVE_M] away no longer fires
 * AgentRequestSit from across the parcel and hopes — the
 * avatar walks to the object first, steering with the
 * follow autopilot's own bearing/flags ([followControlFor],
 * step 124: AT_POS, FAST_AT past [FOLLOW_RUN_M], body
 * facing the target, head free), and the sit request goes
 * out only on arrival, through the same send the near tap
 * always used. This is the wearer-initiated half of the
 * stock viewer's sit autopilot; the grid-set AutoPilot
 * flag on AvatarSitResponse (step 351's named remainder)
 * still confirms at once — by then this walk has already
 * put the avatar in reach, and the grid stays the final
 * arbiter.
 *
 * The target's position is refreshed from the scene store
 * every tick (the activity reads the object's world
 * transform), so a moving seat is walked to where it is,
 * not where it was touched; a target unseen for
 * [FOLLOW_STALE_MS] ends the walk LOST instead of walking
 * at a stale fix — the follow's rule. A stick deflection
 * cancels at once (the wearer takes the avatar back), a
 * second SIT tap cancels too, and starting a follow (or
 * this walk) cancels the other autopilot: one steering
 * owner at a time. Distances are horizontal, like the
 * follow's. An unknown distance at tap time (object not
 * in the store, no region position yet) keeps the old
 * behaviour — the request goes out at once and the grid
 * decides — never a walk at an invented fix.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real
 * Quest runs it.
 */

/** Walk until within this many horizontal metres of the seat — the follow autopilot's arrive circle. */
const val WALK_TO_SIT_ARRIVE_M: Float = FOLLOW_ARRIVE_M

/** One walk-to-sit: the seat's ids + last known region position, stamped. Immutable — one swap carries it. */
data class WalkToSitState(
    val targetId: UUID,
    val localId: Long,
    val position: Vec3,
    val updatedAtMs: Long,
) {
    // The seat position never rides a toString
    // (M6 step 523); ids and stamp stay.
    override fun toString(): String =
        "WalkToSitState(targetId=$targetId, " +
            "localId=$localId, " +
            "position=<redacted>, " +
            "updatedAtMs=$updatedAtMs)"
}

/** One tick's outcome kind. */
enum class WalkToSitOutcome {
    /** Steering this frame — control carries the flags + yaw offset. */
    WALKING,

    /** No steerable fix yet (no pose / no region position / no fresh target) — standing, state stands. */
    WAITING,

    /** Within [WALK_TO_SIT_ARRIVE_M] — the walk ends; the caller sends the sit request now. */
    ARRIVED,

    /** Target unseen past [FOLLOW_STALE_MS] — the walk ends, no sit request. */
    LOST,

    /** The wearer took the stick back — the walk ends, no sit request. */
    CANCELLED,
}

/** One tick's outcome: the next state (null once ended), this frame's steering, the kind, whether it runs. */
data class WalkToSitTick(
    val state: WalkToSitState?,
    val control: FollowControl?,
    val outcome: WalkToSitOutcome,
    val running: Boolean = false,
)

/** Start walking to [targetId] at [position] — stamped now. The caller owns the position; nowhere to steer to never starts. */
fun startWalkToSit(targetId: UUID, localId: Long, position: Vec3, nowMs: Long): WalkToSitState =
    WalkToSitState(targetId, localId, position, nowMs)

private fun Vec3.finite(): Boolean = x.isFinite() && y.isFinite() && z.isFinite()

/** Horizontal distance between two region positions, or null when either is missing/non-finite. */
fun walkToSitDistance(ourPosition: Vec3?, targetPosition: Vec3?): Float? {
    if (ourPosition == null || targetPosition == null) return null
    if (!ourPosition.finite() || !targetPosition.finite()) return null
    val dx = targetPosition.x - ourPosition.x
    val dy = targetPosition.y - ourPosition.y
    val distance = sqrt(dx * dx + dy * dy)
    return if (distance.isFinite()) distance else null
}

/**
 * Whether a SIT tap should walk first: only on a known
 * distance past the arrive circle. Unknown reads false —
 * the request goes out at once, the pre-step-369 shape.
 */
fun walkToSitNeeded(ourPosition: Vec3?, targetPosition: Vec3?): Boolean =
    (walkToSitDistance(ourPosition, targetPosition) ?: 0f) > WALK_TO_SIT_ARRIVE_M

/**
 * One walk-to-sit tick, the follow tick's discipline:
 * stick cancels; a fresh target position refreshes the
 * stamp; no pose/position waits; a stale target is lost;
 * inside the arrive circle the walk ends ARRIVED (the
 * caller sends AgentRequestSit); past [FOLLOW_RUN_M] it
 * runs. Never throws on garbage input.
 */
fun walkToSitTick(
    state: WalkToSitState,
    ourPosition: Vec3?,
    ourYaw: Float?,
    targetPosition: Vec3?,
    stickMoving: Boolean,
    nowMs: Long,
): WalkToSitTick {
    if (stickMoving) return WalkToSitTick(null, null, WalkToSitOutcome.CANCELLED)
    val refreshed = if (targetPosition != null && targetPosition.finite()) {
        state.copy(position = targetPosition, updatedAtMs = nowMs)
    } else {
        state
    }
    // Step 844: staleness before waiting, as in the
    // follow tick — a vanished seat used to wait
    // forever while our pose/position was missing,
    // and a backwards clock never aged the stamp.
    // A fresh finite fix above re-stamps to now, so
    // a seat the snapshot still carries never
    // expires while we wait for a pose.
    val ageMs = nowMs - refreshed.updatedAtMs
    if (ageMs < 0L || ageMs > FOLLOW_STALE_MS) {
        return WalkToSitTick(null, null, WalkToSitOutcome.LOST)
    }
    if (ourPosition == null || ourYaw == null || !ourPosition.finite() || !ourYaw.isFinite() ||
        !refreshed.position.finite()
    ) {
        return WalkToSitTick(refreshed, null, WalkToSitOutcome.WAITING)
    }
    val distance = walkToSitDistance(ourPosition, refreshed.position)
        ?: return WalkToSitTick(refreshed, null, WalkToSitOutcome.WAITING)
    if (distance <= WALK_TO_SIT_ARRIVE_M) {
        return WalkToSitTick(null, null, WalkToSitOutcome.ARRIVED)
    }
    val running = distance > FOLLOW_RUN_M
    return WalkToSitTick(
        refreshed,
        followControlFor(ourPosition, ourYaw, refreshed.position, running),
        WalkToSitOutcome.WALKING,
        running = running,
    )
}

/** The sit view's status while the walk stands — names the seat and the stop. */
fun walkToSitStatus(localId: Long): String = "WALKING TO OBJECT $localId - TAP SIT TO STOP"

/** The status when the walk ends without a seat: stopped by hand/stick, or the object went away. */
fun walkToSitEndedStatus(outcome: WalkToSitOutcome): String = when (outcome) {
    WalkToSitOutcome.LOST -> "OBJECT GONE - WALK TO SIT ENDED"
    else -> "WALK TO SIT STOPPED"
}

/**
 * The SIT ON OBJECT button's label while a walk stands
 * for the touched object: STOP WALK <id> — the tap that
 * cancels names itself. Null while no walk stands for it
 * (the plain object label stands).
 */
fun walkToSitButtonLabel(state: WalkToSitState?, touchedLocalId: Long?): String? =
    if (state != null && state.localId == touchedLocalId) "STOP WALK ${state.localId}" else null

/**
 * The flat status line's walk-to-sit part: "" while no
 * walk stands, else " — Walking to sit on object <id>"
 * with the follow's (waiting)/(running) suffixes.
 */
fun walkToSitLine(state: WalkToSitState?, waiting: Boolean = false, running: Boolean = false): String {
    val walk = state ?: return ""
    return " — Walking to sit on object ${walk.localId}" +
        if (waiting) " (waiting)" else if (running) " (running)" else ""
}
