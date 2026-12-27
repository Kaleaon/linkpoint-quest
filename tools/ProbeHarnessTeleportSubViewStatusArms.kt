package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 948 (M6 step 894)
 * lives in its own file, like sections
 * 332-947. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 893's candidate — the
 * sit / lure / request / history
 * sub-views' arms across their status
 * writers and landings, and any confirm
 * named by a line another surface's
 * landing can write. Already stood, now
 * pinned: none of the four carries a
 * confirm (sit / answer / row / SAVE
 * act on the tap, answers dim once
 * marked); filter queries are named by
 * the lit FILTER and title counts; the
 * search arms underneath stand across
 * the excursion and re-show on BACK,
 * while lure accept / history row /
 * teleport landings disarm them through
 * setTeleportStatus (step 893); the sit
 * refusal judges the pending target;
 * lure / request detail-gone fallbacks
 * clear id + status + query (step 878).
 * The real set: the history SAVE
 * landing judged generation + session
 * but not the visit — BACK, a row-tap
 * close and a fresh open never bumped
 * historyExportGeneration (panel close
 * alone did, step 883), BACK left the
 * status standing, and a fresh login
 * left the old line standing, so a
 * landing wrote SAVED / FAILED over a
 * reopened picker's fresh line.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-TELEPORT-SUBVIEW-STATUS-ARMS.md.
 */
internal fun teleportSubViewStatusArmsChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    fun block(marker: String, span: Int): String {
        val at = activity.indexOf(marker)
        return if (at < 0) "" else
            activity.substring(at, minOf(at + span, activity.length))
    }

    // --- 948. M6, teleport sub-view status arms,
    // step 894 (docs/M6-TELEPORT-SUBVIEW-STATUS-ARMS.md).
    check("teleport subview status arms: doc referenced") {
        activity.contains("M6-TELEPORT-SUBVIEW-STATUS-ARMS")
    }
    check("teleport subview status arms: export landing judges") {
        block("private fun exportTeleportHistory() {", 1600).let {
            it.contains("logExportLandingStands(") &&
                it.contains("historyExportGeneration,") &&
                it.contains("viewerSession === ownerSession")
        } && block("private fun clearHistoryVisit() {", 400).let {
            it.contains("historyStatus = \"\"") &&
                it.contains("historyExportGeneration++")
        }
    }
    check("teleport subview status arms: history BACK drops landing") {
        block("TeleportHistoryHit.Back -> {", 800)
            .contains("clearHistoryVisit()")
    }
    check("teleport subview status arms: history row drops landing") {
        block("is TeleportHistoryHit.HistoryRow -> {", 2400).let {
            it.contains("clearHistoryVisit()") &&
                it.contains("setTeleportStatus(")
        }
    }
    check("teleport subview status arms: history open drops landing") {
        block("TeleportPanelItem.HISTORY -> {", 1200).let {
            it.contains("historyOpen = true") &&
                it.contains("clearHistoryVisit()")
        }
    }
    check("teleport subview status arms: login clears history line") {
        block("teleportHistory = restoredTeleportHistory(", 900)
            .contains("historyStatus = \"\"")
    }
    check("teleport subview status arms: sit stood") {
        block("private fun toggleSit() {", 500)
            .contains("cancelWalkToSit()") &&
            block("onSitResponse = sitResponseFeed@", 2800).let {
                it.contains("connectCallbackLandingStands(") &&
                    it.contains("SIT_REFUSED_STATUS")
            }
    }
    check("teleport subview status arms: lure request answers stood") {
        block("private fun answerLure(", 700).let {
            it.contains("markAnswered(sessionId, accept)") &&
                it.contains("setTeleportStatus(")
        } && block("private fun answerTeleportRequest(", 700)
            .contains("markAnswered(fromId, offered)")
    }
    check("teleport subview status arms: excursion stood") {
        block("TeleportPanelItem.SIT -> {", 500)
            .contains("sitOpen = true") &&
            block("TeleportPanelItem.LURES -> {", 700)
                .contains("lureOpen = true") &&
            block("TeleportPanelItem.REQUESTS -> {", 700)
                .contains("requestOpen = true") &&
            !block("TeleportPanelItem.SIT -> {", 500)
                .contains("disarmTeleportSearchArms")
    }
    check("teleport subview status arms: lit filter stood") {
        val xr = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        File(seed, xr + "VrTeleportHistoryPanel.kt").readText()
            .contains("filterQuery.isNotBlank()") &&
            File(seed, xr + "VrTeleportLurePanel.kt").readText()
                .contains("lit = state.filterQuery.isNotBlank()") &&
            File(seed, xr + "VrTeleportRequestPanel.kt").readText()
                .contains("lit = state.filterQuery.isNotBlank()")
    }
    covenantParcelStatusArmsChecks(seed)
}
