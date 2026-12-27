package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 937 (M6 step 883)
 * lives in its own file, like sections
 * 332-936. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 882's candidate — the same
 * transient family in remaining root-view
 * switches (teleport status/form arms across
 * chat/radar switches and landings writing
 * teleport status over a switch), for state
 * judging neither identity nor generation.
 * Already stood, now pinned: form/status
 * stand across close, clear on fresh open /
 * login / Exit VR; sub-view opens and BACKs
 * clear their sets; lookup, landmark fetch,
 * history export and search replies judge
 * generation / connect / pending. The real
 * set: the panel close left the history
 * picker standing over chat/radar, the three
 * search arms co-stood and sends overwrote
 * their naming status, landmark FILTER
 * overwrote the create arm's line, and a
 * region change left the create arm naming
 * the old region. Shell-owned, no SEAM.
 * Docs: docs/M6-TELEPORT-ARMS.md.
 */
internal fun teleportArmsChecks(seed: File) {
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

    // --- 937. M6, teleport arms, step 883
    // (docs/M6-TELEPORT-ARMS.md).
    check("teleport arms: doc referenced") {
        activity.contains("M6-TELEPORT-ARMS")
    }
    check("teleport arms: panel close closes history") {
        block("Step 883 — the history picker goes with", 900).let {
            it.contains("historyOpen = false") &&
                it.contains("historyPage = 0") &&
                it.contains("historyStatus = \"\"") &&
                it.contains("historyExportGeneration++")
        }
    }
    check("teleport arms: latching disarms the others") {
        count("Step 883 — latching disarms the") == 3 &&
            count("disarmTeleportSearchArms()") >= 6
    }
    check("teleport arms: helper clears all three arms") {
        block("private fun disarmTeleportSearchArms()", 500).let {
            it.contains("placeSearchArmed = false") &&
                it.contains("eventSearchArmed = false") &&
                it.contains("classifiedSearchArmed = false") &&
                it.contains("classifiedSearchDraft = \"\"")
        }
    }
    check("teleport arms: both sends disarm") {
        block("private fun sendTeleport() {", 700)
            .contains("disarmTeleportSearchArms()") &&
            block("private fun sendTeleportHome() {", 400)
                .contains("disarmTeleportSearchArms()")
    }
    check("teleport arms: landmark FILTER disarms create") {
        block("Step 883 — FILTER overwrites the", 600).let {
            it.contains("landmarkCreate = landmarkCreate.disarm()") &&
                it.contains("landmarkDraft = \"\"")
        }
    }
    check("teleport arms: region change disarms create") {
        block("Step 883 — the landmark create arm named", 1200).let {
            it.contains("landmarkCreate = landmarkCreate.disarm()") &&
                it.contains("landmarkDraft = \"\"") &&
                it.contains("LoginFormField.LANDMARK)")
        }
    }
    check("teleport arms: form/status stands, open/login clear") {
        activity.contains("the form + the status\n                    // stand across close") &&
            count("teleportForm = TeleportForm()") == 2 &&
            count("teleportStatus = \"\"") >= 3
    }
    check("teleport arms: landings judge generation/connect") {
        block("a newer send or a fresh", 500)
            .contains("activityFetchLandingStands(") &&
            activity.contains("if (landmarkOpen) setTeleportStatus(\"COULD NOT LOAD\"") &&
            block("judged before any", 600)
                .contains("logExportLandingStands(")
    }
    check("teleport arms: sub-view opens and BACKs clear sets") {
        count("clearEventSearch()") >= 3 &&
            count("clearPlaceSearch()") >= 3 &&
            count("clearClassifiedSearch()") >= 3 &&
            block("LandmarkHit.Back -> {", 600)
                .contains("landmarkCreate.disarm()") &&
            block("TeleportHistoryHit.Back -> {", 500)
                .contains("historyOpen = false")
    }
    inventoryArmsChecks(seed)
}
