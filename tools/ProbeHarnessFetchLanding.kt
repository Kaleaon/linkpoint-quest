package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.activityFetchLandingStands
import java.io.File

/**
 * ProbeHarness section 907 (M6 step 853)
 * lives in its own file, like sections
 * 332-906. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 852's candidate — activity
 * landings of blocking fetches judging
 * neither connect identity nor generation.
 * Notecard / script text verified real in
 * the reopen shape: the landing judged item
 * id only, so reopening the same card while
 * its ViewerAsset GET was still blocked put
 * two fetches for one id in flight and the
 * older could land last — its failure
 * writing COULD NOT LOAD over the newer
 * fetch's loaded text. Region-handle lookup
 * verified real at all four sites: the form
 * teleport judged nothing (a newer send, or
 * a fresh login replacing the connect during
 * the up-to-15 s MapBlockReply wait, still
 * got the old lookup's teleport, sent
 * through whatever connect stood at
 * landing); the pick / classified / profile-
 * classified teleports judged detail
 * identity on the Found branch only and
 * likewise sent through the current connect,
 * so a re-login mid-lookup teleported the
 * new login to the old login's destination
 * and failure branches wrote its status.
 * Fix: activityFetchLandingStands (captured
 * generation current + connect still the
 * activity's) judged at both reader
 * landings and the form teleport, whose
 * generations bump on every open / send;
 * detail teleports capture the connect,
 * judge identity before any branch writes,
 * and send through the captured connect.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-FETCH-LANDING.md.
 */
internal fun fetchLandingChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    fun segment(from: String, to: String): String {
        val start = activity.indexOf(from)
        val end = activity.indexOf(to, start)
        return if (start >= 0 && end > start) {
            activity.substring(start, end)
        } else {
            ""
        }
    }
    fun detailTeleportStands(seg: String): Boolean {
        val lookup = seg.indexOf("rc?.lookupRegionHandle(")
        val judge = seg.indexOf(
            "if (regionConnect !== rc) return@launch",
        )
        val write = seg.indexOf(
            "setTeleportStatus(\"NOT CONNECTED\"", lookup,
        )
        return lookup >= 0 && judge in (lookup + 1) until write &&
            seg.contains("val sent = rc?.teleportTo(") &&
            !seg.contains("regionConnect?.lookupRegionHandle") &&
            !seg.contains("regionConnect?.teleportTo(")
    }

    // --- 907. M6, fetch landing, step 853
    // (docs/M6-FETCH-LANDING.md).
    check("fetch landing: current generation, same connect stands") {
        activityFetchLandingStands(3, 3, true)
    }
    check("fetch landing: superseded generation drops") {
        !activityFetchLandingStands(3, 4, true)
    }
    check("fetch landing: replaced connect drops") {
        !activityFetchLandingStands(3, 3, false)
    }
    check("fetch landing: superseded and replaced drops") {
        !activityFetchLandingStands(3, 4, false)
    }
    check("fetch landing: notecard open bumps, both landings judge") {
        val seg = segment(
            "private fun openNotecard(",
            "private fun openScript(",
        )
        val bump = seg.indexOf(
            "val generation = ++notecardFetchGeneration",
        )
        val fetch = seg.indexOf("rc.fetchNotecardText(")
        bump >= 0 && bump < fetch &&
            seg.split("activityFetchLandingStands(").size == 3 &&
            seg.contains("regionConnect === rc")
    }
    check("fetch landing: script open bumps, both landings judge") {
        val seg = segment(
            "private fun openScript(",
            "private fun toggleScriptRunning(",
        )
        val bump = seg.indexOf(
            "val generation = ++scriptFetchGeneration",
        )
        val fetch = seg.indexOf("rc.fetchScriptText(")
        bump >= 0 && bump < fetch &&
            seg.split("activityFetchLandingStands(").size == 3 &&
            seg.contains("regionConnect === rc")
    }
    check("fetch landing: form teleport judged before it sends") {
        val seg = segment(
            "private fun sendTeleport()",
            "private fun sendTeleportHome()",
        )
        val bump = seg.indexOf(
            "val generation = ++teleportLookupGeneration",
        )
        val lookup = seg.indexOf("rc?.lookupRegionHandle(")
        val judge = seg.indexOf("activityFetchLandingStands(")
        val send = seg.indexOf("val sent = rc?.teleportTo(")
        bump >= 0 && bump < lookup && judge in (lookup + 1) until send &&
            !seg.contains("regionConnect?.lookupRegionHandle") &&
            !seg.contains("regionConnect?.teleportTo(")
    }
    check("fetch landing: pick teleport judged on connect identity") {
        detailTeleportStands(
            segment(
                "private fun teleportFromPick()",
                "private fun openListRowDetail(",
            ),
        )
    }
    check("fetch landing: classified teleport judged on identity") {
        detailTeleportStands(
            segment(
                "private fun teleportFromClassified()",
                "private fun deleteClassified()",
            ),
        )
    }
    check("fetch landing: profile classified teleport judged") {
        detailTeleportStands(
            segment(
                "private fun teleportFromProfileClassified()",
                "private fun refreshAvatarNotes()",
            ),
        )
    }
}
