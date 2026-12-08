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
 * Walk only: the control carries AT_POS and nothing else — no
 * FAST_AT, no strafe — the official viewer's autopilot walks,
 * and running after a resident is a later tuning chunk, not
 * this one. Distances are horizontal, like the radar's: a
 * resident on a sky platform above reads by their ground
 * distance, and the follow stops at the same 2 m the flat
 * viewer's autopilot stops at, not under them.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Stop within this many horizontal metres of the target — the flat viewer's autopilot stop. */
const val FOLLOW_ARRIVE_M: Float = 2f

/** A target unseen for this long is lost — the follow ends instead of walking at a stale fix. */
const val FOLLOW_STALE_MS: Long = 10_000L

/** The follow's control flags: AT_POS only — walk, never run (see the file doc). */
val FOLLOW_CONTROL_FLAGS: Long = AgentControl.AT_POS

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
)

/** One follow: its target (null while idle) + its status. An immutable value — one swap carries it. */
data class FollowState(
    val target: FollowTarget? = null,
    val status: FollowStatus = FollowStatus.IDLE,
) {
    companion object {
        val IDLE = FollowState()
    }
}

/** One tick's steering: the control flags + the yaw offset the posed update carries. */
data class FollowControl(
    val controlFlags: Long,
    val yawOffsetRadians: Float,
)

/** One tick's outcome: the next state, the steering for this frame (null while not walking), and whether the tick is waiting for a steerable fix (no solved pose or no region position yet). */
data class FollowTick(
    val state: FollowState,
    val control: FollowControl?,
    val waiting: Boolean = false,
)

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
 * onto it, and AT_POS walks forward along that facing. [ourYaw]
 * is the body yaw the update would carry without follow (torso
 * yaw + snap-turn + calibration) — the offset is the bearing
 * minus that yaw, wrapped to (-π, π], so the body faces the
 * target exactly. Horizontal only: the target's height never
 * steers us.
 */
fun followControlFor(ourPosition: Vec3, ourYaw: Float, targetPosition: Vec3): FollowControl {
    val bearing = atan2(
        (targetPosition.y - ourPosition.y).toDouble(),
        (targetPosition.x - ourPosition.x).toDouble(),
    ).toFloat()
    return FollowControl(FOLLOW_CONTROL_FLAGS, wrapAngle(bearing - ourYaw))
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
 *   end. Never throws: a non-finite position waits, never a
 *   steering at a garbage bearing.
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
    val refreshed = if (targetPosition != null) {
        target.copy(position = targetPosition, updatedAtMs = nowMs)
    } else {
        target
    }
    if (ourPosition == null || ourYaw == null || !ourPosition.isFinite() || !ourYaw.isFinite() ||
        !refreshed.position.isFinite()
    ) {
        return FollowTick(state.copy(target = refreshed), null, waiting = true)
    }
    if (nowMs - refreshed.updatedAtMs > FOLLOW_STALE_MS) {
        return FollowTick(state.copy(target = refreshed, status = FollowStatus.LOST), null)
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
    return FollowTick(
        state.copy(target = refreshed, status = FollowStatus.FOLLOWING),
        followControlFor(ourPosition, ourYaw, refreshed.position),
    )
}

/**
 * The flat status line's follow part: "" while idle, " —
 * Following <name>" while walking (plus " (waiting)" while
 * the tick waits for a steerable fix), " — Arrived at <name>"
 * on arrival, " — Follow lost: <name>" when the target goes
 * unseen. The name is the thread's peer name — never a UUID.
 */
fun followLine(state: FollowState, waiting: Boolean = false): String {
    val target = state.target ?: return ""
    return when (state.status) {
        FollowStatus.IDLE -> ""
        FollowStatus.FOLLOWING ->
            " — Following ${target.displayName}" + if (waiting) " (waiting)" else ""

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
