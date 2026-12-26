package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.PRESENCE_MOTION_REPORT_M
import app.linkpoint.quest.xr.Resident
import app.linkpoint.quest.xr.ResidentPresence
import app.linkpoint.quest.xr.presenceMovedEnough
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 897 (M6 step 843)
 * lives in its own file, like sections
 * 332-896. UNVERIFIED-ON-DEVICE.
 *
 * Survey: the scene recomputes presence
 * every frame but its listener fired only
 * when the plate signature (agent to text)
 * changed — join, leave, name resolve,
 * never motion. The activity's copy froze
 * at join-time positions: the NEARBY radar
 * plotted where residents stood when they
 * arrived (its comment claimed the dot
 * moved the frame the feed said so), the
 * follow tick walked to the join-time
 * spot, give recipients and the presence
 * line read the same frozen list. Step
 * 843 adds a motion gate and a separate
 * motion listener that only refreshes the
 * activity's copy. Shell-owned, no SEAM.
 * Docs: docs/M6-PRESENCE-MOTION.md.
 */
private fun motionPresence(
    vararg residents: Pair<Long, Vec3>,
): ResidentPresence = ResidentPresence(
    residents.map { (id, position) ->
        Resident(UUID(0L, id), position, 0f, null, false)
    },
    emptyList(),
)

internal fun presenceMotionChecks(seed: File) {
    // --- 897. M6, presence motion, step 843
    // (docs/M6-PRESENCE-MOTION.md).
    check("presence motion: the report threshold is half a metre") {
        PRESENCE_MOTION_REPORT_M == 0.5f
    }
    check("presence motion: standing jitter under the threshold stays quiet") {
        val before = motionPresence(843L to Vec3(10f, 20f, 0f))
        !presenceMovedEnough(
            before, motionPresence(843L to Vec3(10.49f, 20f, 0f)),
        ) && !presenceMovedEnough(before, before)
    }
    check("presence motion: at and past the threshold reports") {
        val before = motionPresence(843L to Vec3(10f, 20f, 0f))
        presenceMovedEnough(
            before, motionPresence(843L to Vec3(10.5f, 20f, 0f)),
        ) && presenceMovedEnough(
            before, motionPresence(843L to Vec3(10f, 20f, 2f)),
        )
    }
    check("presence motion: small steps accumulate against the last report") {
        // Judged against the last REPORTED presence, not
        // last frame: two 0.3 m steps cross 0.5 m together.
        val reported = motionPresence(843L to Vec3(0f, 0f, 0f))
        !presenceMovedEnough(
            reported, motionPresence(843L to Vec3(0.3f, 0f, 0f)),
        ) && presenceMovedEnough(
            reported, motionPresence(843L to Vec3(0.6f, 0f, 0f)),
        )
    }
    check("presence motion: empty to empty never reports") {
        !presenceMovedEnough(
            ResidentPresence.EMPTY, ResidentPresence.EMPTY,
        )
    }
    check("presence motion: a join or leave counts as moved") {
        // The plate signature covers only the plated
        // subset; the gate hears the whole resident set.
        val one = motionPresence(843L to Vec3(0f, 0f, 0f))
        val two = motionPresence(
            843L to Vec3(0f, 0f, 0f), 844L to Vec3(1f, 0f, 0f),
        )
        presenceMovedEnough(one, two) &&
            presenceMovedEnough(two, one) &&
            presenceMovedEnough(ResidentPresence.EMPTY, one)
    }
    check("presence motion: one mover among many reports") {
        val before = motionPresence(
            1L to Vec3(0f, 0f, 0f),
            2L to Vec3(5f, 5f, 0f),
            3L to Vec3(9f, 9f, 0f),
        )
        val after = motionPresence(
            1L to Vec3(0f, 0f, 0f),
            2L to Vec3(5f, 5.6f, 0f),
            3L to Vec3(9f, 9f, 0f),
        )
        presenceMovedEnough(before, after)
    }
    check("presence motion: non-finite positions neither wedge nor spam") {
        val finite = motionPresence(843L to Vec3(0f, 0f, 0f))
        val nan = motionPresence(843L to Vec3(Float.NaN, 0f, 0f))
        val inf = motionPresence(
            843L to Vec3(Float.POSITIVE_INFINITY, 0f, 0f),
        )
        !presenceMovedEnough(finite, nan) &&
            !presenceMovedEnough(nan, finite) &&
            !presenceMovedEnough(nan, nan) &&
            !presenceMovedEnough(finite, inf)
    }
    check("presence motion: the scene gates motion on its own listener") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/render/SyncedWorldScene.kt",
        ).readText()
        src.contains(
            "private val presenceMotionListener: ((ResidentPresence) -> Unit)? = null,",
        ) && src.contains(
            "presenceMovedEnough(lastNotifiedPresence, presence)",
        ) && src.contains("presenceMotionListener?.invoke(presence)") &&
            src.contains("lastNotifiedPresence = ResidentPresence.EMPTY")
    }
    check("presence motion: the activity only refreshes its copy on motion") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt",
        ).readText()
        src.contains(
            "presenceMotionListener = { presence -> lastPresence = presence }",
        ) && !src.contains("moves\n            // their dot the frame")
    }
}
