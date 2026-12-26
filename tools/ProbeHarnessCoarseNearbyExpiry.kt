package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.COARSE_NEARBY_MAX_AGE_MS
import app.linkpoint.quest.xr.CoarseNearby
import app.linkpoint.quest.xr.CoarseNearbyEntry
import app.linkpoint.quest.xr.CoarseYou
import app.linkpoint.quest.xr.coarseNearbyExpired
import app.linkpoint.quest.xr.coarseNearbyLive
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 896 (M6 step 842)
 * lives in its own file, like sections
 * 332-895. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 838-841 expired the capture
 * feed's frozen state; the coarse nearby
 * feed had the same hole one feed over.
 * The list carried no timestamp and stood
 * until the session reset, so a stalled
 * CoarseLocationUpdate froze the REGION
 * radar on residents who had left, and
 * the follow tick kept walking to a
 * coarse position nobody reported (its
 * stale stamp only ages on a null
 * position, which a frozen list never
 * yields). Typing already expires (15 s),
 * script dialogs/questions clear with
 * the session. Step 842 dates the list
 * at receipt and expires it after
 * COARSE_NEARBY_MAX_AGE_MS. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-COARSE-NEARBY-EXPIRY.md.
 */
private fun expiryCoarseNearby(atMs: Long): CoarseNearby =
    CoarseNearby(
        entries = listOf(
            CoarseNearbyEntry(
                UUID(0L, 842L), 10, 20, 0, 5f,
            ),
        ),
        you = CoarseYou(8, 16, 0),
        receivedAtMs = atMs,
    )

internal fun coarseNearbyExpiryChecks(seed: File) {
    // --- 896. M6, coarse nearby expiry, step 842
    // (docs/M6-COARSE-NEARBY-EXPIRY.md).
    check("coarse expiry: the max age is fifteen seconds") {
        COARSE_NEARBY_MAX_AGE_MS == 15_000L
    }
    check("coarse expiry: a slow feed keeps the list, boundary included") {
        !coarseNearbyExpired(
            expiryCoarseNearby(1_000_000L),
            1_000_000L + COARSE_NEARBY_MAX_AGE_MS,
        )
    }
    check("coarse expiry: a dead feed expires the list") {
        coarseNearbyExpired(
            expiryCoarseNearby(1_000_000L),
            1_000_001L + COARSE_NEARBY_MAX_AGE_MS,
        )
    }
    check("coarse expiry: an empty list is never expired") {
        !coarseNearbyExpired(CoarseNearby.EMPTY, 5_000_000L) &&
            coarseNearbyLive(CoarseNearby.EMPTY, 5_000_000L) ==
            CoarseNearby.EMPTY
    }
    check("coarse expiry: a clock that ran backwards expires the list") {
        coarseNearbyExpired(expiryCoarseNearby(1_000_000L), 999_999L)
    }
    check("coarse expiry: an undated list never reads as live") {
        coarseNearbyExpired(expiryCoarseNearby(0L), 1_000L) &&
            coarseNearbyLive(expiryCoarseNearby(0L), 1_000L) ==
            CoarseNearby.EMPTY
    }
    check("coarse expiry: a fresher update refreshes the window") {
        val old = expiryCoarseNearby(1_000_000L)
        val fresh = expiryCoarseNearby(1_010_000L)
        coarseNearbyExpired(old, 1_020_000L) &&
            !coarseNearbyExpired(fresh, 1_020_000L) &&
            coarseNearbyLive(fresh, 1_020_000L) == fresh &&
            coarseNearbyLive(old, 1_020_000L) == CoarseNearby.EMPTY
    }
    check("coarse expiry: the list is dated when the update is decoded") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/VrCoarseNearby.kt",
        ).readText()
        src.contains("val receivedAtMs: Long = 0L") &&
            src.contains("return CoarseNearby(entries, you, nowMs)") &&
            src.contains("nowMs - nearby.receivedAtMs")
    }
    check("coarse expiry: the listener dates it and readers judge it live") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt",
        ).readText()
        src.contains("coarse, viewerSession?.agentUuid,") &&
            src.contains(
                "coarseNearbyLive(lastCoarseNearby, System.currentTimeMillis())",
            ) && !src.contains("coarseRadarPlotFor(lastCoarseNearby)") &&
            !src.contains("lastCoarseNearby.you") &&
            !src.contains("lastCoarseNearby.entries.firstOrNull")
    }
    check("coarse expiry: the follow tick reads the live list, not the frozen one") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt",
        ).readText()
        val helper = src.indexOf("private fun currentCoarseNearby()")
        val follow = src.indexOf(
            "currentCoarseNearby().entries.firstOrNull",
        )
        helper >= 0 && follow > helper
    }
}
