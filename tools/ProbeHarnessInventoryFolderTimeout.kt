package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.RECORD_REQUEST_TIMEOUT_MS
import app.linkpoint.quest.xr.RECORD_STATUS_LOADING
import app.linkpoint.quest.xr.RECORD_STATUS_NO_ANSWER
import app.linkpoint.quest.xr.inventoryFolderStatusAfterTimeout
import java.io.File

/**
 * ProbeHarness section 902 (M6 step 848)
 * lives in its own file, like sections
 * 332-901. UNVERIFIED-ON-DEVICE.
 *
 * Survey: the inventory folder fetch
 * (inventoryLoadingFolder, open + refetch)
 * and the three folder-picker fetches
 * (noticeAttach / firstLifePicture /
 * profilePicture LoadingFolder) shared the
 * landmark fetch's exact shape with no
 * clock of their own: the HTTP post gives
 * up at 60 s, but until it does the rows
 * read LOADING... with no word why, and a
 * reply landing after a fresh login merged
 * the old account's folder into the new
 * one's inventory — inventoryLoadingFolder
 * was not even cleared on a fresh login.
 * Step 848 gives all four asks the record
 * clock (step 845's recordRequestExpired):
 * past the window the ask ends, the status
 * names the miss only over its own
 * blank/loading narration, and the late
 * HTTP reply drops by generation. A
 * confirmation over a refetch is never
 * wiped. Shell-owned, no SEAM. Docs:
 * docs/M6-INVENTORY-FOLDER-TIMEOUT.md.
 */
internal fun inventoryFolderTimeoutChecks(seed: File) {
    val t0 = 1_000_000L
    val late = t0 + RECORD_REQUEST_TIMEOUT_MS
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()

    // --- 902. M6, inventory folder timeout, step 848
    // (docs/M6-INVENTORY-FOLDER-TIMEOUT.md).
    check("folder timeout: blank narration names the miss") {
        inventoryFolderStatusAfterTimeout("", false, t0, late) ==
            (RECORD_STATUS_NO_ANSWER to true)
    }
    check("folder timeout: loading narration names the miss") {
        inventoryFolderStatusAfterTimeout(
            RECORD_STATUS_LOADING, false, t0, late,
        ) == (RECORD_STATUS_NO_ANSWER to true)
    }
    check("folder timeout: backwards clock expires") {
        inventoryFolderStatusAfterTimeout("", false, t0, t0 - 1) ==
            (RECORD_STATUS_NO_ANSWER to true)
    }
    check("folder timeout: confirmation stands") {
        inventoryFolderStatusAfterTimeout(
            "GAVE Home TO Ada", false, t0, late,
        ) == ("GAVE Home TO Ada" to false)
    }
    check("folder timeout: inside the window stands") {
        inventoryFolderStatusAfterTimeout("", false, t0, late - 1) ==
            ("" to false)
    }
    check("folder timeout: no clock stands") {
        inventoryFolderStatusAfterTimeout("", false, 0L, late * 4) ==
            ("" to false)
    }
    check("folder timeout: activity carries the four clocks") {
        listOf(
            "inventoryFetchRequestedAtMs = System.currentTimeMillis()",
            "noticeAttachFetchRequestedAtMs = System.currentTimeMillis()",
            "firstLifePictureFetchRequestedAtMs = System.currentTimeMillis()",
            "profilePictureFetchRequestedAtMs = System.currentTimeMillis()",
        ).all { activity.contains(it) }
    }
    check("folder timeout: tick ages all four asks") {
        listOf(
            "recordRequestExpired(inventoryFetchRequestedAtMs, nowMs)",
            "recordRequestExpired(noticeAttachFetchRequestedAtMs, nowMs)",
            "recordRequestExpired(firstLifePictureFetchRequestedAtMs, nowMs)",
            "recordRequestExpired(profilePictureFetchRequestedAtMs, nowMs)",
        ).all { activity.contains(it) }
    }
    check("folder timeout: generations drop late replies") {
        listOf(
            "inventoryFetchGeneration++",
            "noticeAttachFetchGeneration++",
            "firstLifePictureFetchGeneration++",
            "profilePictureFetchGeneration++",
            "if (generation != inventoryFetchGeneration) return@launch",
            "if (generation != noticeAttachFetchGeneration) return@launch",
        ).all { activity.contains(it) }
    }
    check("folder timeout: fresh login clears the loading flags") {
        activity.contains(
            "inventoryLoadingFolder = null\n" +
                "                        inventoryFetchRequestedAtMs = 0",
        ) && activity.contains("inventoryFolderStatusAfterTimeout(")
    }
}
