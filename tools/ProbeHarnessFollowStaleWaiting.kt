package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.FOLLOW_STALE_MS
import app.linkpoint.quest.xr.FollowStatus
import app.linkpoint.quest.xr.WalkToSitOutcome
import app.linkpoint.quest.xr.followTick
import app.linkpoint.quest.xr.startFollow
import app.linkpoint.quest.xr.startWalkToSit
import app.linkpoint.quest.xr.walkToSitTick
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 898 (M6 step 844)
 * lives in its own file, like sections
 * 332-897. UNVERIFIED-ON-DEVICE.
 *
 * Survey: both autopilot ticks judged
 * staleness only AFTER the waiting branch,
 * so with no pose or no region position an
 * unseen target waited forever instead of
 * going LOST past FOLLOW_STALE_MS; a clock
 * that ran backwards never aged the stamp
 * either. The follow tick also refreshed
 * its stamp on a non-finite target
 * position, so a garbage feed kept a
 * vanished resident alive indefinitely
 * (walk-to-sit already guarded that).
 * Step 844 judges staleness first in both
 * ticks and only lets a finite fix
 * refresh the follow stamp. A target the
 * feeds still carry re-stamps every tick,
 * so waiting for a pose never expires a
 * present target. Shell-owned, no SEAM.
 * Docs: docs/M6-FOLLOW-STALE-WAITING.md.
 */
internal fun followStaleWaitingChecks(seed: File) {
    val here = Vec3(128f, 128f, 30f)
    val there = Vec3(138f, 128f, 30f)
    val t0 = 1_000_000L

    // --- 898. M6, follow stale while waiting, step 844
    // (docs/M6-FOLLOW-STALE-WAITING.md).
    check("follow stale: unseen target goes lost while waiting for a pose") {
        val state = startFollow(UUID(0L, 844L), "Resident", there, t0)
        val tick = followTick(
            state, null, null, null, false, t0 + FOLLOW_STALE_MS + 1,
        )
        tick.state.status == FollowStatus.LOST && !tick.waiting &&
            tick.control == null
    }
    check("follow stale: at the window edge waiting still stands") {
        val state = startFollow(UUID(0L, 844L), "Resident", there, t0)
        val tick = followTick(
            state, null, null, null, false, t0 + FOLLOW_STALE_MS,
        )
        tick.state.status == FollowStatus.FOLLOWING && tick.waiting
    }
    check("follow stale: a present target never expires while waiting") {
        // The feed still carries them: the fix re-stamps
        // every tick, so a long pose outage waits, not lost.
        val state = startFollow(UUID(0L, 844L), "Resident", there, t0)
        val tick = followTick(
            state, null, null, there, false, t0 + FOLLOW_STALE_MS * 6,
        )
        tick.state.status == FollowStatus.FOLLOWING && tick.waiting &&
            tick.state.target?.updatedAtMs == t0 + FOLLOW_STALE_MS * 6
    }
    check("follow stale: a non-finite fix is no sighting") {
        val state = startFollow(UUID(0L, 844L), "Resident", there, t0)
        val tick = followTick(
            state, here, 0f, Vec3(Float.NaN, 128f, 30f), false,
            t0 + FOLLOW_STALE_MS + 1,
        )
        tick.state.status == FollowStatus.LOST &&
            tick.state.target?.position == there &&
            tick.state.target?.updatedAtMs == t0
    }
    check("follow stale: a backwards clock expires an unseen target") {
        val state = startFollow(UUID(0L, 844L), "Resident", there, t0)
        val tick = followTick(state, here, 0f, null, false, t0 - 1)
        tick.state.status == FollowStatus.LOST && tick.control == null
    }
    check("walk stale: vanished seat goes lost while waiting for a pose") {
        val state = startWalkToSit(UUID(0L, 845L), 42L, there, t0)
        val tick = walkToSitTick(
            state, null, null, null, false, t0 + FOLLOW_STALE_MS + 1,
        )
        tick.outcome == WalkToSitOutcome.LOST && tick.state == null &&
            tick.control == null
    }
    check("walk stale: a present seat never expires while waiting") {
        val state = startWalkToSit(UUID(0L, 845L), 42L, there, t0)
        val tick = walkToSitTick(
            state, null, null, there, false, t0 + FOLLOW_STALE_MS * 6,
        )
        tick.outcome == WalkToSitOutcome.WAITING && tick.state != null &&
            tick.state?.updatedAtMs == t0 + FOLLOW_STALE_MS * 6
    }
    check("walk stale: a backwards clock expires an unseen seat") {
        val state = startWalkToSit(UUID(0L, 845L), 42L, there, t0)
        val tick = walkToSitTick(state, here, 0f, null, false, t0 - 1)
        tick.outcome == WalkToSitOutcome.LOST && tick.state == null
    }
    check("follow stale: both ticks judge staleness before waiting") {
        val follow = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/VrFollow.kt",
        ).readText()
        val walk = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/VrWalkToSit.kt",
        ).readText()
        follow.indexOf("ageMs > FOLLOW_STALE_MS") in 0 until
            follow.indexOf("waiting = true") &&
            walk.indexOf("ageMs > FOLLOW_STALE_MS") in 0 until
            walk.indexOf("WalkToSitOutcome.WAITING") &&
            follow.contains("targetPosition.isFinite()")
    }
}
