package app.linkpoint.quest.xr

import app.linkpoint.core.net.AgentControl
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.wrapAngle
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * M6 parity, step 124 — follow a resident from VR
 * (docs/M6-FOLLOW.md).
 *
 * Pure Kotlin, no Android imports: the flat viewer's
 * RadarTeleportDialog Follow action — the wearer's avatar walks
 * after a resident — rebuilt as an autopilot state, not a lure.
 * A lure asks the other resident to come here (M6 step 47) or
 * asks to be teleported there (M6 step 123); follow walks there
 * under our own power, steering toward the target's live
 * position every frame until we arrive, the target is lost, or
 * the wearer takes the stick back.
 *
 * The steering: the target's bearing (region +X east, +Y north
 * — the radar's north-up convention, the same atan2 the
 * [yawOf] convention reads) becomes a yaw offset the posed
 * AgentUpdate carries on top of the snap-turn offset, so the
 * avatar's body faces the target exactly, and AT_POS walks it
 * forward along that facing. The offset is recomputed from the
 * current body yaw every tick, so a head turn never fights it —
 * the head stays free to look around while the body walks at
 * the target, the snap-turn's contract (the head's world
 * direction does not change when the body turns). The local
 * avatar mesh turns with it: the scene's yaw-offset provider
 * carries the same follow offset (M4 step 2's AvatarTurn), so
 * the wearer sees their own body face the walk direction. The
 * rig placement does NOT carry it — the render camera follows
 * the head, not the body, so the world never rotates under a
 * still head.
 *
 * The target's position comes from the feeds the radar already
 * reads — the presence snapshot inside 32 m first, the coarse
 * feed region-wide second — so a resident anywhere in the
 * region is followable, not only a nearby one. The tick
 * refreshes the target's position from the feeds each frame, so
 * a walking target stays ahead of us; a target unseen for
 * [FOLLOW_STALE_MS] is lost, and the follow ends instead of
 * walking at a stale fix.
 *
 * Walk close, run far: inside [FOLLOW_RUN_M] the control
 * carries AT_POS only and the avatar walks, so the approach
 * to the 2 m arrive circle stays smooth instead of
 * overshooting and oscillating; past it the control adds
 * FAST_AT and the avatar runs at roughly twice walk speed,
 * closing a walking target's lead instead of trailing them
 * at a fixed distance (a resident walking away at walk
 * speed never gets caught by a walker). No strafe — the
 * body always faces the target. [FOLLOW_RUN_M] is a
 * starting value to tune on-device. Distances are
 * horizontal, like the radar's: a resident on a sky platform
 * above reads by their ground distance, and the follow stops
 * at the same 2 m the flat viewer's autopilot stops at, not
 * under them.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Stop within this many horizontal metres of the target — the flat viewer's autopilot stop. */
const val FOLLOW_ARRIVE_M: Float = 2f

/** A target unseen for this long is lost — the follow ends instead of walking at a stale fix. */
const val FOLLOW_STALE_MS: Long = 10_000L

/** The follow's walk control flags: AT_POS only. */
val FOLLOW_CONTROL_FLAGS: Long = AgentControl.AT_POS

/**
 * The follow's run control flags: AT_POS + FAST_AT — past
 * [FOLLOW_RUN_M] the avatar runs after the target instead
 * of walking, so a resident walking away at walk speed does
 * not stay ahead of the follow forever.
 */
val FOLLOW_RUN_CONTROL_FLAGS: Long = AgentControl.AT_POS or AgentControl.FAST_AT

/**
 * Past this horizontal distance the follow runs instead of
 * walking: 10 m. Inside it the avatar walks, so the approach
 * to the 2 m arrive circle stays smooth; past it the avatar
 * runs at roughly twice walk speed, closing a walking
 * target's lead. A starting value to tune on-device.
 */
const val FOLLOW_RUN_M: Float = 10f

/** The autopilot's state: idle, walking, arrived, or lost. */
enum class FollowStatus {
    /** No follow — nothing steers, nothing walks. */
    IDLE,

    /** Walking after the target — the tick steers every frame. */
    FOLLOWING,

    /** Within [FOLLOW_ARRIVE_M] of the target — standing, not steering, until they move on. */
    ARRIVED,

    /** Unseen for [FOLLOW_STALE_MS] — ended, until the wearer taps FOLLOW again. */
    LOST,
}

/** The resident being followed: their id + name + last known region position, stamped. */
data class FollowTarget(
    val agentId: UUID,
    val displayName: String,
    val position: Vec3,
    val updatedAtMs: Long,
) {
    // The followed resident's name and position
    // never ride a toString (M6 step 524).
    override fun toString(): String =
        "FollowTarget(agentId=$agentId, " +
            "displayName=<redacted>, " +
            "position=<redacted>, " +
            "updatedAtMs=$updatedAtMs)"
}

/** One follow: its target (null while idle) + its status. An immutable value — one swap carries it. */
data class FollowState(
    val target: FollowTarget? = null,
    val status: FollowStatus = FollowStatus.IDLE,
) {
    // The follow target whole never rides a
    // toString (M6 step 524).
    override fun toString(): String =
        "FollowState(target=<redacted:${target != null}>, " +
            "status=$status)"

    companion object {
        val IDLE = FollowState()
    }
}

/** One tick's steering: the control flags + the yaw offset the posed update carries. */
data class FollowControl(
    val controlFlags: Long,
    val yawOffsetRadians: Float,
) {
    // The steering yaw never rides a toString
    // (M6 step 524).
    override fun toString(): String =
        "FollowControl(controlFlags=$controlFlags, " +
            "yawOffsetRadians=<redacted>)"
}

/** One tick's outcome: the next state, the steering for this frame (null while not walking), whether the tick is waiting for a steerable fix (no solved pose or no region position yet), and whether this frame runs (past [FOLLOW_RUN_M]) — false while waiting, arrived, or lost. */
data class FollowTick(
    val state: FollowState,
    val control: FollowControl?,
    val waiting: Boolean = false,
    val running: Boolean = false,
) {
    // The follow state and steering whole never
    // ride a toString (M6 step 524).
    override fun toString(): String =
        "FollowTick(state=<redacted>, " +
            "control=<redacted:${control != null}>, " +
            "waiting=$waiting, running=$running)"
}

/**
 * Start following [agentId] from [position] at [nowMs]: the
 * target stamped now, FOLLOWING. The caller owns the position
 * — a start with nowhere to steer to is refused there, never
 * here (the tick's LOST would end it at once anyway).
 */
fun startFollow(agentId: UUID, displayName: String, position: Vec3, nowMs: Long): FollowState =
    FollowState(FollowTarget(agentId, displayName, position, nowMs), FollowStatus.FOLLOWING)

/**
 * The steering for one frame: the target's bearing from our
 * position becomes the yaw offset that turns our body yaw
 * onto it, and the walk/run flags move forward along that
 * facing. [ourYaw] is the body yaw the update would carry
 * without follow (torso yaw + snap-turn + calibration) — the
 * offset is the bearing minus that yaw, wrapped to (-π, π],
 * so the body faces the target exactly. [running] carries
 * FAST_AT on top of AT_POS; the tick sets it past
 * [FOLLOW_RUN_M]. Horizontal only: the target's height never
 * steers us.
 */
fun followControlFor(
    ourPosition: Vec3,
    ourYaw: Float,
    targetPosition: Vec3,
    running: Boolean = false,
): FollowControl {
    val bearing = atan2(
        (targetPosition.y - ourPosition.y).toDouble(),
        (targetPosition.x - ourPosition.x).toDouble(),
    ).toFloat()
    return FollowControl(
        if (running) FOLLOW_RUN_CONTROL_FLAGS else FOLLOW_CONTROL_FLAGS,
        wrapAngle(bearing - ourYaw),
    )
}

private fun Vec3.isFinite(): Boolean = x.isFinite() && y.isFinite() && z.isFinite()

/**
 * One follow tick: the state machine + the steering for this
 * frame. [ourPosition] is our region position (null before the
 * region connect lands it), [ourYaw] our body yaw without
 * follow (null before the first solved pose), [targetPosition]
 * the target's latest known position from the feeds (null
 * while neither feed carries them), [stickMoving] true while
 * the left thumbstick is deflected past its dead zone.
 * [nowMs] is the wall clock (the activity's ticks read
 * `System.currentTimeMillis()`).
 *
 * - Idle stays idle; a lost follow stays lost until the
 *   wearer taps FOLLOW again (a reappearing target never
 *   resurrects it).
 * - A stick deflection ends the follow at once — the wearer
 *   takes the avatar back, the same take-over the drag's
 *   cancel has. A snap-turn does not cancel: the offset is
 *   recomputed from the new yaw, so the body re-aims.
 * - A position update refreshes the target's stamp; without
 *   one the stamp ages, and past [FOLLOW_STALE_MS] the
 *   follow is LOST — never a walk at a stale fix.
 * - Without a pose or a region position there is nothing to
 *   steer with: the state stands, the control is null, and
 *   [FollowTick.waiting] says so — the wearer sees the
 *   follow waiting, not walking.
 * - Within [FOLLOW_ARRIVE_M] the follow is ARRIVED and
 *   stands still; if the target walks on past it, the next
 *   tick walks after them again — arrival is a pause, not an
 *   end. Past [FOLLOW_RUN_M] the tick runs (FAST_AT on top
 *   of AT_POS) so a walking target does not stay ahead of
 *   the follow; inside it the tick walks. Never throws: a
 *   non-finite position waits, never a steering at a garbage
 *   bearing.
 */
fun followTick(
    state: FollowState,
    ourPosition: Vec3?,
    ourYaw: Float?,
    targetPosition: Vec3?,
    stickMoving: Boolean,
    nowMs: Long,
): FollowTick {
    val target = state.target ?: return FollowTick(FollowState.IDLE, null)
    if (state.status == FollowStatus.IDLE) return FollowTick(FollowState.IDLE, null)
    if (state.status == FollowStatus.LOST) return FollowTick(state, null)
    if (stickMoving) return FollowTick(FollowState.IDLE, null)
    // Step 844: only a finite fix refreshes the stamp —
    // a garbage position is no sighting, so it cannot
    // keep a vanished target alive (the walk-to-sit
    // tick already guarded this; the follow did not).
    val refreshed = if (targetPosition != null && targetPosition.isFinite()) {
        target.copy(position = targetPosition, updatedAtMs = nowMs)
    } else {
        target
    }
    // Step 844: staleness is judged BEFORE the waiting
    // branch. It used to sit after it, so with no pose
    // or no region position an unseen target waited
    // forever instead of going LOST past the window —
    // and a clock that ran backwards (stamp in the
    // future) never aged at all. A fresh fix above
    // re-stamps to now, so a target the feeds still
    // carry never expires while we wait for a pose.
    val ageMs = nowMs - refreshed.updatedAtMs
    if (ageMs < 0L || ageMs > FOLLOW_STALE_MS) {
        return FollowTick(state.copy(target = refreshed, status = FollowStatus.LOST), null)
    }
    if (ourPosition == null || ourYaw == null || !ourPosition.isFinite() || !ourYaw.isFinite() ||
        !refreshed.position.isFinite()
    ) {
        return FollowTick(state.copy(target = refreshed), null, waiting = true)
    }
    val dx = refreshed.position.x - ourPosition.x
    val dy = refreshed.position.y - ourPosition.y
    val distance = sqrt(dx * dx + dy * dy)
    if (!distance.isFinite()) {
        return FollowTick(state.copy(target = refreshed), null, waiting = true)
    }
    if (distance <= FOLLOW_ARRIVE_M) {
        return FollowTick(state.copy(target = refreshed, status = FollowStatus.ARRIVED), null)
    }
    val running = distance > FOLLOW_RUN_M
    return FollowTick(
        state.copy(target = refreshed, status = FollowStatus.FOLLOWING),
        followControlFor(ourPosition, ourYaw, refreshed.position, running),
        running = running,
    )
}

/**
 * The flat status line's follow part: "" while idle, " —
 * Following <name>" while walking (plus " (waiting)" while
 * the tick waits for a steerable fix, " (running)" while it
 * runs past [FOLLOW_RUN_M] — waiting wins over running,
 * since a waiting tick carries no control at all), " —
 * Arrived at <name>" on arrival, " — Follow lost: <name>"
 * when the target goes unseen. The name is the thread's peer
 * name — never a UUID.
 */
fun followLine(state: FollowState, waiting: Boolean = false, running: Boolean = false): String {
    val target = state.target ?: return ""
    return when (state.status) {
        FollowStatus.IDLE -> ""
        FollowStatus.FOLLOWING ->
            " — Following ${target.displayName}" +
                if (waiting) " (waiting)" else if (running) " (running)" else ""

        FollowStatus.ARRIVED -> " — Arrived at ${target.displayName}"
        FollowStatus.LOST -> " — Follow lost: ${target.displayName}"
    }
}

/**
 * The thread view's FOLLOW button label for [peerId]: "STOP"
 * while following — or arrived at — this very peer, "FOLLOW"
 * otherwise (idle, lost, or following someone else — a tap
 * there re-targets, the lure arm's shape).
 */
fun followButtonLabel(state: FollowState, peerId: UUID): String =
    if ((state.status == FollowStatus.FOLLOWING || state.status == FollowStatus.ARRIVED) &&
        state.target?.agentId == peerId
    ) {
        "STOP"
    } else {
        "FOLLOW"
    }

/** Whether the thread view's FOLLOW button draws lit: following — or arrived at — this very peer. */
fun followButtonLit(state: FollowState, peerId: UUID): Boolean =
    (state.status == FollowStatus.FOLLOWING || state.status == FollowStatus.ARRIVED) &&
        state.target?.agentId == peerId
