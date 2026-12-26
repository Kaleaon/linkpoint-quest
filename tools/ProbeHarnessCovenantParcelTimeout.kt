package app.linkpoint.quest.tools

import app.linkpoint.core.model.EstateCovenantInfo
import app.linkpoint.quest.xr.ParcelAccessListEntry
import app.linkpoint.quest.xr.PARCEL_ACCESS_ALLOWED
import app.linkpoint.quest.xr.PARCEL_ACCESS_BANNED
import app.linkpoint.quest.xr.RECORD_REQUEST_TIMEOUT_MS
import app.linkpoint.quest.xr.RECORD_STATUS_LOADING
import app.linkpoint.quest.xr.RECORD_STATUS_NO_ANSWER
import app.linkpoint.quest.xr.VrEstateCovenant
import app.linkpoint.quest.xr.VrParcelAccess
import app.linkpoint.quest.xr.recordStatusAfterTimeout
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 900 (M6 step 846)
 * lives in its own file, like sections
 * 332-899. UNVERIFIED-ON-DEVICE.
 *
 * Survey: the covenant (step 354) and
 * parcel-access (step 355) asks carried
 * no timeout clock at all — markLoading
 * with nothing to age it out. An
 * unanswered covenant stood loading
 * forever, its REFRESH guard wedged;
 * one unanswered access list stood
 * pending forever, wedging REFRESH,
 * row taps and ADD, which all guard on
 * loading. Step 846 gives both asks
 * the record clock (step 845's
 * recordRequestExpired): past the
 * window the ask marks failed, a
 * standing record/list kept, a
 * REMOVE/ADD SENT confirmation over
 * the re-ask never wiped. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-COVENANT-PARCEL-TIMEOUT.md.
 */
internal fun covenantParcelTimeoutChecks(seed: File) {
    val t0 = 1_000_000L
    val late = t0 + RECORD_REQUEST_TIMEOUT_MS
    val info = EstateCovenantInfo(
        covenantId = UUID(0, 7),
        timestamp = 1_700_000_000L,
        estateName = "Estate",
        estateOwnerId = UUID(0, 9),
    )
    val entry = ParcelAccessListEntry(UUID(0, 11))

    // --- 900. M6, covenant/parcel timeout, step 846
    // (docs/M6-COVENANT-PARCEL-TIMEOUT.md).
    check("covenant timeout: first ask expires failed") {
        val asked = VrEstateCovenant.EMPTY.markLoading("Region")
        val expired = asked.expireAskIfTimedOut(t0, late)
        expired.failed && !expired.loading && expired.info == null
    }
    check("covenant timeout: inside the window stands") {
        val asked = VrEstateCovenant.EMPTY.markLoading("Region")
        asked.expireAskIfTimedOut(t0, late - 1) == asked
    }
    check("covenant timeout: standing record kept") {
        val standing = VrEstateCovenant.EMPTY
            .markLoading("Region").withInfo(info)
            .markLoading("Region")
        val expired = standing.expireAskIfTimedOut(t0, late)
        expired.failed && !expired.loading && expired.info == info
    }
    check("covenant timeout: no clock or answered never expires") {
        val asked = VrEstateCovenant.EMPTY.markLoading("Region")
        val answered = asked.withInfo(info)
        asked.expireAskIfTimedOut(0L, late * 4) == asked &&
            answered.expireAskIfTimedOut(t0, late) == answered
    }
    check("covenant timeout: backwards clock expires") {
        val asked = VrEstateCovenant.EMPTY.markLoading("Region")
        asked.expireAskIfTimedOut(t0, t0 - 1).failed
    }
    check("parcel timeout: both lists pending expire") {
        val asked = VrParcelAccess.EMPTY
            .markLoading("Region", 42, "Parcel")
        val expired = asked.expireAskIfTimedOut(t0, late)
        expired.failed && !expired.loading &&
            expired.pending.isEmpty() &&
            expired.allowed == null && expired.banned == null
    }
    check("parcel timeout: landed list stands, pending clears") {
        val half = VrParcelAccess.EMPTY
            .markLoading("Region", 42, "Parcel")
            .withReply(42, PARCEL_ACCESS_ALLOWED, listOf(entry))
        val expired = half.expireAskIfTimedOut(t0, late)
        half.loading && expired.failed && !expired.loading &&
            expired.allowed == listOf(entry) &&
            expired.banned == null &&
            // A late reply for the other list still lands.
            expired.withReply(42, PARCEL_ACCESS_BANNED, emptyList())
                .let { !it.failed && it.banned == emptyList<ParcelAccessListEntry>() }
    }
    check("parcel timeout: inside window and no clock stand") {
        val asked = VrParcelAccess.EMPTY
            .markLoading("Region", 42, "Parcel")
        asked.expireAskIfTimedOut(t0, late - 1) == asked &&
            asked.expireAskIfTimedOut(0L, late * 4) == asked &&
            asked.expireAskIfTimedOut(t0, t0 - 1).failed
    }
    check("covenant/parcel timeout: narration and confirmation") {
        recordStatusAfterTimeout(
            RECORD_STATUS_LOADING, false, t0, late,
        ) == (RECORD_STATUS_NO_ANSWER to true) &&
            recordStatusAfterTimeout(
                "REMOVE SENT: Resident FROM BANNED", false, t0, late,
            ) == ("REMOVE SENT: Resident FROM BANNED" to false)
    }
    check("covenant/parcel timeout: activity carries the clocks") {
        val activity = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/" +
                "QuestVrActivity.kt",
        ).readText()
        listOf(
            "covenantRequestedAtMs = System.currentTimeMillis()",
            "parcelAccessRequestedAtMs = System.currentTimeMillis()",
            "recordRequestExpired(covenantRequestedAtMs, nowMs)",
            "recordRequestExpired(parcelAccessRequestedAtMs, nowMs)",
            "estateCovenant.expireAskIfTimedOut(",
            "parcelAccess.expireAskIfTimedOut(",
        ).all { activity.contains(it) }
    }
}
