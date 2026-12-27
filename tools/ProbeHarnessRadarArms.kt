package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 936 (M6 step 882)
 * lives in its own file, like sections
 * 332-935. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 881's candidate — the same
 * transient family in remaining root-view
 * switches (radar status/filter arms across
 * chat/radar switches and landings writing
 * radar status over a switch), for state
 * judging neither identity nor generation.
 * Already stood, now pinned: status/page/
 * filter clear on every close, fresh open
 * and login; filter stands across RANGE and
 * sub-views; arms judge resident identity;
 * no async landing writes radar status, the
 * coarse feed judges login generation. The
 * real set: the Y switch left objects/area
 * standing over chat, the two arms co-stood
 * and RANGE/FILTER overwrote their naming
 * status, the row close left the status, and
 * a region change left the coarse feed, arms,
 * filter and sub-views naming the old region.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-RADAR-ARMS.md.
 */
internal fun radarArmsChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    fun count(needle: String) =
        activity.split(needle).size - 1
    fun block(marker: String, span: Int): String {
        val at = activity.indexOf(marker)
        return if (at < 0) "" else
            activity.substring(at, minOf(at + span, activity.length))
    }

    // --- 936. M6, radar arms, step 882
    // (docs/M6-RADAR-ARMS.md).
    check("radar arms: doc referenced") {
        activity.contains("M6-RADAR-ARMS")
    }
    check("radar arms: Y switch closes objects and area") {
        block("Step 882 — the objects list and its", 1200).let {
            it.contains("objectsOpen = false") &&
                it.contains("objectsPage = 0") &&
                it.contains("objectsFilterQuery = \"\"") &&
                it.contains("clearAreaSearch()") &&
                it.contains("chatOpen = true")
        }
    }
    check("radar arms: range and filter disarm") {
        block("Step 882 — the flip clears the", 500)
            .contains("disarmRadarArms()") &&
            block("Step 882 — FILTER overwrites the", 500)
                .contains("disarmRadarArms()")
    }
    check("radar arms: latching either disarms the other") {
        block("Step 882 — latching disarms the\n            // request arm", 500)
            .contains("disarmRadarArms()") &&
            block("Step 882 — latching disarms the\n            // offer arm", 500)
                .contains("disarmRadarArms()") &&
            count("disarmRadarArms()") >= 6
    }
    check("radar arms: disarm spares a profile lure") {
        block("private fun disarmRadarArms()", 700).let {
            it.contains("if (lureFromRadar)") &&
                it.contains("requestArmed = false") &&
                it.contains("requestDraft = \"\"")
        }
    }
    check("radar arms: row close clears the status") {
        block("Step 882 — the status goes with", 500).let {
            it.contains("radarStatus = \"\"") &&
                it.contains("radarStatusError = false") &&
                it.contains("radarPage = 0")
        }
    }
    check("radar arms: region change clears the old list") {
        block("Step 882 — the radar's old-region state", 2600).let {
            it.contains("lastCoarseNearby = CoarseNearby.EMPTY") &&
                it.contains("radarStatus = \"\"") &&
                it.contains("clearRadarFilter()") &&
                it.contains("disarmRadarArms()") &&
                it.contains("objectsOpen = false") &&
                it.contains("clearAreaSearch()") &&
                it.contains("LoginFormField.RADAR_FILTER") &&
                it.contains("LoginFormField.REQUEST_MESSAGE")
        }
    }
    check("radar arms: closes and fresh open clear sets") {
        count("radarStatus = \"\"") >= 6 &&
            count("clearRadarFilter()") >= 7 &&
            block("private fun closeRadarPanel()", 2800).let {
                it.contains("objectsOpen = false") &&
                    it.contains("clearAreaSearch()") &&
                    it.contains("requestArmed = false")
            }
    }
    check("radar arms: arms judge identity, DONE judges gone") {
        activity.contains("radarOfferAction(lureArmed, lureFromRadar, lureTarget, row.agentId)") &&
            activity.contains("radarRequestAction(requestArmed, requestTarget, row.agentId)") &&
            count("\"NO RESIDENT\"") >= 2
    }
    check("radar arms: filter and range stands, coarse judged") {
        activity.contains("STANDS across a RANGE flip") &&
            count("radarRange = RadarRangeMode.NEARBY") == 2 &&
            block("onCoarseLocations = coarseFeed@", 900)
                .contains("connectCallbackLandingStands(")
    }
    teleportArmsChecks(seed)
}
