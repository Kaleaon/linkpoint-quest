package app.linkpoint.quest.tools

import app.linkpoint.core.model.TaskInventoryItem
import app.linkpoint.quest.xr.RECORD_REQUEST_TIMEOUT_MS
import app.linkpoint.quest.xr.RECORD_STATUS_LOADING
import app.linkpoint.quest.xr.RECORD_STATUS_NO_ANSWER
import app.linkpoint.quest.xr.VrTaskContents
import app.linkpoint.quest.xr.landmarkStatusAfterTimeout
import app.linkpoint.quest.xr.taskContentsStatusAfterTimeout
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 901 (M6 step 847)
 * lives in its own file, like sections
 * 332-900. UNVERIFIED-ON-DEVICE.
 *
 * Survey: the task-contents fetch
 * (taskFetchObjectId / VrTaskContents
 * .markLoading) and the Landmarks folder
 * fetch (landmarkLoading) carried no
 * timeout clock at all. An unanswered
 * RequestTaskInventory — or a download
 * stalled mid-xfer — stood loading for
 * the login: REFRESH is a no-op while a
 * fetch is in flight and reopening the
 * same object just shows the wedge, so
 * only opening another object escaped
 * it. The landmark fetch's HTTP post
 * gives up at 60 s, but until it does
 * the picker reads LOADING... and
 * reopening is refused by the standing
 * flag. Step 847 gives both asks the
 * record clock (step 845's
 * recordRequestExpired): past the window
 * the contents ask marks failed (cached
 * list kept) and the connect's fetch is
 * abandoned so the same object's retry
 * is not refused; the landmark ask ends
 * and its late HTTP reply drops by
 * generation. A confirmation over either
 * re-ask is never wiped. Shell-owned, no
 * SEAM. Docs:
 * docs/M6-TASK-LANDMARK-TIMEOUT.md.
 */
internal fun taskLandmarkTimeoutChecks(seed: File) {
    val t0 = 1_000_000L
    val late = t0 + RECORD_REQUEST_TIMEOUT_MS
    val id = UUID(0, 7)
    val other = UUID(0, 8)
    val item = TaskInventoryItem(
        UUID(0, 1), UUID(0, 0), UUID(0, 99), "Home", "", 3, 3,
    )

    // --- 901. M6, task/landmark timeout, step 847
    // (docs/M6-TASK-LANDMARK-TIMEOUT.md).
    check("task timeout: first ask expires failed") {
        val asked = VrTaskContents.EMPTY.markLoading(id)
        val expired = asked.expireAskIfTimedOut(id, t0, late)
        expired.hasFailed(id) && !expired.isLoading(id) &&
            expired.itemsFor(id) == null
    }
    check("task timeout: inside the window stands") {
        val asked = VrTaskContents.EMPTY.markLoading(id)
        asked.expireAskIfTimedOut(id, t0, late - 1) == asked
    }
    check("task timeout: cached list kept, late list lands") {
        val standing = VrTaskContents.EMPTY
            .withItems(id, listOf(item)).markLoading(id)
        val expired = standing.expireAskIfTimedOut(id, t0, late)
        expired.hasFailed(id) && !expired.isLoading(id) &&
            expired.itemsFor(id) == listOf(item) &&
            expired.withItems(id, listOf(item)).let {
                !it.hasFailed(id) && it.itemsFor(id) == listOf(item)
            }
    }
    check("task timeout: no clock, other object, answered stand") {
        val asked = VrTaskContents.EMPTY.markLoading(id)
        val answered = asked.withItems(id, listOf(item))
        asked.expireAskIfTimedOut(id, 0L, late * 4) == asked &&
            asked.expireAskIfTimedOut(other, t0, late) == asked &&
            asked.expireAskIfTimedOut(null, t0, late) == asked &&
            answered.expireAskIfTimedOut(id, t0, late) == answered
    }
    check("task timeout: backwards clock expires") {
        val asked = VrTaskContents.EMPTY.markLoading(id)
        asked.expireAskIfTimedOut(id, t0, t0 - 1).hasFailed(id)
    }
    check("task timeout: blank narration names the miss") {
        taskContentsStatusAfterTimeout("", false, t0, late) ==
            (RECORD_STATUS_NO_ANSWER to true) &&
            taskContentsStatusAfterTimeout(
                RECORD_STATUS_LOADING, false, t0, late,
            ) == (RECORD_STATUS_NO_ANSWER to true)
    }
    check("task timeout: confirmation and inside window stand") {
        taskContentsStatusAfterTimeout(
            "TAP AN ITEM TO COPY", false, t0, late,
        ) == ("TAP AN ITEM TO COPY" to false) &&
            taskContentsStatusAfterTimeout("", false, t0, late - 1) ==
            ("" to false) &&
            taskContentsStatusAfterTimeout("", false, 0L, late * 4) ==
            ("" to false)
    }
    check("landmark timeout: blank narration names the miss") {
        landmarkStatusAfterTimeout("", false, t0, late) ==
            (RECORD_STATUS_NO_ANSWER to true) &&
            landmarkStatusAfterTimeout("", false, t0, t0 - 1) ==
            (RECORD_STATUS_NO_ANSWER to true)
    }
    check("landmark timeout: confirmation and inside window stand") {
        landmarkStatusAfterTimeout(
            "TELEPORTING...", false, t0, late,
        ) == ("TELEPORTING..." to false) &&
            landmarkStatusAfterTimeout("", false, t0, late - 1) ==
            ("" to false) &&
            landmarkStatusAfterTimeout("", false, 0L, late * 4) ==
            ("" to false)
    }
    check("task/landmark timeout: activity carries the clocks") {
        val activity = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/" +
                "QuestVrActivity.kt",
        ).readText()
        val connect = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/" +
                "session/RegionConnect.kt",
        ).readText()
        listOf(
            "taskFetchRequestedAtMs = System.currentTimeMillis()",
            "landmarkRequestedAtMs = System.currentTimeMillis()",
            "recordRequestExpired(taskFetchRequestedAtMs, nowMs)",
            "recordRequestExpired(landmarkRequestedAtMs, nowMs)",
            "taskContents.expireAskIfTimedOut(",
            "regionConnect?.abandonTaskInventory()",
            "landmarkFetchGeneration++",
        ).all { activity.contains(it) } &&
            connect.contains("fun abandonTaskInventory()")
    }
}
