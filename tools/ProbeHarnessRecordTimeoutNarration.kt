package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.BALANCE_REFRESH_TIMEOUT_MS
import app.linkpoint.quest.xr.BALANCE_STATUS_ASKING
import app.linkpoint.quest.xr.BALANCE_STATUS_NO_ANSWER
import app.linkpoint.quest.xr.RECORD_REQUEST_TIMEOUT_MS
import app.linkpoint.quest.xr.RECORD_STATUS_LOADING
import app.linkpoint.quest.xr.RECORD_STATUS_NO_ANSWER
import app.linkpoint.quest.xr.balanceRefreshExpired
import app.linkpoint.quest.xr.balanceRefreshStatusAfterTimeout
import app.linkpoint.quest.xr.recordRequestExpired
import app.linkpoint.quest.xr.recordStatusAfterTimeout
import java.io.File

/**
 * ProbeHarness section 899 (M6 step 845)
 * lives in its own file, like sections
 * 332-898. UNVERIFIED-ON-DEVICE.
 *
 * Survey: the record-request tick gated
 * each ask's expiry on the shared status
 * line changing, and the status helper
 * only changes a loading narration. A
 * refresh of a standing record (notes,
 * lists, pick/classified detail) narrates
 * nothing, so its clock never expired:
 * loading/fetch stood forever and the
 * REFRESH guards (isLoading / fetch ==
 * null) wedged shut. Several asks sharing
 * one line starved the same way — the
 * first timeout rewrote LOADING to NO
 * ANSWER and the rest never fired — and
 * any confirmation overwriting the line
 * froze every ask. The balance refresh
 * mirrored it on the chat line. Step 845
 * judges expiry on the clock alone
 * (recordRequestExpired /
 * balanceRefreshExpired, backwards clock
 * included); the status pair still only
 * rewrites a narration. Shell-owned, no
 * SEAM. Docs:
 * docs/M6-RECORD-TIMEOUT-NARRATION.md.
 */
internal fun recordTimeoutNarrationChecks(seed: File) {
    val t0 = 1_000_000L
    val late = t0 + RECORD_REQUEST_TIMEOUT_MS

    // --- 899. M6, record timeout narration, step 845
    // (docs/M6-RECORD-TIMEOUT-NARRATION.md).
    check("record expiry: a silent refresh expires on its clock") {
        // Standing record, blank line: no narration to
        // rewrite, but the ask itself is out of time.
        recordRequestExpired(t0, late) &&
            recordStatusAfterTimeout("", false, t0, late) == ("" to false)
    }
    check("record expiry: inside the window nothing expires") {
        !recordRequestExpired(t0, late - 1) &&
            recordStatusAfterTimeout(
                RECORD_STATUS_LOADING, false, t0, late - 1,
            ) == (RECORD_STATUS_LOADING to false)
    }
    check("record expiry: no request outstanding never expires") {
        !recordRequestExpired(0L, late * 4) &&
            !balanceRefreshExpired(0L, late * 4)
    }
    check("record expiry: a backwards clock expires the ask") {
        recordRequestExpired(t0, t0 - 1) &&
            balanceRefreshExpired(t0, t0 - 1)
    }
    check("record expiry: narration still reads no answer") {
        recordStatusAfterTimeout(
            RECORD_STATUS_LOADING, false, t0, late,
        ) == (RECORD_STATUS_NO_ANSWER to true)
    }
    check("record expiry: a confirmation is never wiped") {
        recordRequestExpired(t0, late) &&
            recordStatusAfterTimeout(
                "ABOUT SAVED", false, t0, late,
            ) == ("ABOUT SAVED" to false)
    }
    check("record expiry: sibling asks expire past no answer") {
        // The first ask rewrote the shared line; the
        // second ask's clock still expires on its own.
        val (text, error) = recordStatusAfterTimeout(
            RECORD_STATUS_LOADING, false, t0, late,
        )
        text == RECORD_STATUS_NO_ANSWER && error &&
            recordRequestExpired(t0, late) &&
            recordStatusAfterTimeout(
                text, error, t0, late,
            ) == (RECORD_STATUS_NO_ANSWER to true)
    }
    check("balance expiry: overwritten narration still expires") {
        balanceRefreshExpired(t0, t0 + BALANCE_REFRESH_TIMEOUT_MS) &&
            balanceRefreshStatusAfterTimeout(
                "SENT", false, t0, t0 + BALANCE_REFRESH_TIMEOUT_MS,
            ) == ("SENT" to false)
    }
    check("balance expiry: asking narration reads no answer") {
        balanceRefreshStatusAfterTimeout(
            BALANCE_STATUS_ASKING, false, t0,
            t0 + BALANCE_REFRESH_TIMEOUT_MS,
        ) == (BALANCE_STATUS_NO_ANSWER to true) &&
            !balanceRefreshExpired(
                t0, t0 + BALANCE_REFRESH_TIMEOUT_MS - 1,
            )
    }
    check("record expiry: activity gates on clocks, not status") {
        val activity = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/" +
                "QuestVrActivity.kt",
        ).readText()
        listOf(
            "recordRequestExpired(profileRequestedAtMs, nowMs)",
            "recordRequestExpired(notesRequestedAtMs, nowMs)",
            "recordRequestExpired(picksRequestedAtMs, nowMs)",
            "recordRequestExpired(classifiedsRequestedAtMs, nowMs)",
            "recordRequestExpired(pickDetailRequestedAtMs, nowMs)",
            "recordRequestExpired(inspectRequestedAtMs, nowMs)",
            "balanceRefreshExpired(balanceRequestedAtMs, nowMs)",
        ).all { activity.contains(it) } &&
            !activity.contains("notesText != profileStatus") &&
            !activity.contains("pickText != profileStatus")
    }
}
