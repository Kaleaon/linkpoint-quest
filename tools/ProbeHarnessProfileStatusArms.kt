package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 941 (M6 step 887)
 * lives in its own file, like sections
 * 332-940. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 886's candidate — the same
 * transient family in remaining root-view
 * switches (profile view status/arms across
 * panel switches and landings writing
 * profile status over a switch), for state
 * judging neither identity nor generation.
 * Step 875 did the peer switch. Already
 * stood, now pinned: BACK / panel close /
 * fresh login / openProfile clear the
 * profile whole, a region change leaves it
 * standing, Prev / Next and the picker /
 * snapshot excursions keep the naming line,
 * a silent cached re-ask writes nothing, the
 * payment notice judges the open peer, the
 * record landings / timeouts rewrite only
 * their own loading narration, and the own
 * trio was already a radio. The real set:
 * the seven confirms (PAY / OFFER / ADD
 * FRIEND / EDIT NOTES + EDIT ABOUT / URL /
 * 1ST LIFE) were not a radio — latching one
 * overwrote the one naming line while the
 * rest stood lit, so their second tap fired
 * unseen; FILTER, the tab blanks and asks,
 * REFRESH, MUTE, the publish toggles, the
 * picture writes, the pick/classified
 * detail excursions, the payment-notice
 * landing, the teleport sink and the
 * keyboard DONEs overwrote the same line
 * the same way. Shell-owned, no SEAM.
 * Docs: docs/M6-PROFILE-STATUS-ARMS.md.
 */
internal fun profileStatusArmsChecks(seed: File) {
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

    // --- 941. M6, profile status arms, step 887
    // (docs/M6-PROFILE-STATUS-ARMS.md).
    check("profile status arms: doc referenced") {
        activity.contains("M6-PROFILE-STATUS-ARMS")
    }
    check("profile status arms: helper drops all seven, keep spares one, radar lure stands") {
        block("private fun disarmProfileArms(keep: String? = null)", 1600).let {
            it.contains("payArmed = false") &&
                it.contains("lureArmed = false") &&
                it.contains("friendRequestArmed = false") &&
                it.contains("notesArmed = false") &&
                it.contains("ownAboutArmed = false") &&
                it.contains("ownUrlArmed = false") &&
                it.contains("ownFirstLifeArmed = false") &&
                it.contains("keep != \"pay\"") &&
                it.contains("keep != \"ownFirstLife\"") &&
                it.contains("!lureFromRadar")
        }
    }
    check("profile status arms: seven entries are a radio") {
        listOf(
            "pay", "lure", "friend", "notes",
            "ownAbout", "ownUrl", "ownFirstLife",
        ).all { count("disarmProfileArms(keep = \"$it\")") >= 2 } &&
            count("disarmProfileArms(") >= 40
    }
    check("profile status arms: FILTER, tab blanks and filter DONE disarm") {
        block("ProfilePanelHit.Filter -> {", 400)
            .contains("disarmProfileArms()") &&
            block("ProfilePanelHit.Notes -> {", 1600)
                .contains("disarmProfileArms()") &&
            block("ProfilePanelHit.PicksAds -> {", 1600)
                .contains("disarmProfileArms()") &&
            block(
                "keyboardField == LoginFormField.PROFILE_ABOUT_FILTER) {\n" +
                    "                        // Step 887",
                400,
            ).contains("disarmProfileArms()")
    }
    check("profile status arms: refresh and ask writers disarm") {
        block("private fun refreshProfile() {", 500)
            .contains("disarmProfileArms()") &&
            block("private fun refreshProfileList() {", 1800)
                .let { it.split("disarmProfileArms()").size - 1 >= 4 } &&
            block("private fun refreshAvatarNotes() {", 900)
                .let { it.split("disarmProfileArms()").size - 1 >= 2 } &&
            block("private fun askPickDetail(", 800)
                .let { it.split("disarmProfileArms()").size - 1 >= 2 } &&
            block("private fun askProfileClassifiedDetail(", 800)
                .let { it.split("disarmProfileArms()").size - 1 >= 2 }
    }
    check("profile status arms: detail excursions disarm") {
        block("private fun closePickDetailToList() {", 400)
            .contains("disarmProfileArms()") &&
            block("private fun closeClassifiedDetailToList() {", 400)
                .contains("disarmProfileArms()") &&
            block("private fun openPickSnapshot() {", 600)
                .contains("disarmProfileArms()") &&
            block("private fun openProfileClassifiedSnapshot() {", 600)
                .contains("disarmProfileArms()") &&
            block("private fun teleportFromPick() {", 600)
                .contains("disarmProfileArms()") &&
            block("private fun teleportFromProfileClassified() {", 700)
                .contains("disarmProfileArms()")
    }
    check("profile status arms: mute, publish and picture writes disarm") {
        block("private fun muteResidentFromProfile() {", 400)
            .contains("disarmProfileArms()") &&
            block("private fun toggleOwnProfilePublishFlag(", 500)
                .contains("disarmProfileArms()") &&
            count(
                "disarmProfileArms() // Step 887\n" +
                    "            profileStatus = \"NO INVENTORY\"",
            ) == 2 &&
            count(
                "disarmProfileArms() // Step 887\n" +
                    "        profileStatus = \"PICTURE SAVED\"",
            ) == 2 &&
            count(
                "disarmProfileArms() // Step 887\n" +
                    "        profileStatus = \"PICTURE CLEARED\"",
            ) == 2
    }
    check("profile status arms: landings disarm, keyboard draft spared") {
        block("private fun showPaymentOnProfile(", 700).let {
            it.contains("profilePeer != peerId") &&
                it.contains("disarmProfileArms(keep = profileArmKeyboardKeep())")
        } && block("private fun setTeleportStatus(", 900)
            .contains("disarmProfileArms(keep = profileArmKeyboardKeep())") &&
            block("private fun profileArmKeyboardKeep()", 900).let {
                it.contains("LoginFormField.PAY_MEMO") &&
                    it.contains("LoginFormField.FRIEND_MESSAGE") &&
                    it.contains("LoginFormField.FIRST_LIFE_ABOUT") &&
                    it.contains("lureFromRadar")
            }
    }
    check("profile status arms: keyboard DONEs disarm, own draft kept") {
        listOf(
            "PAY_AMOUNT" to "pay", "PAY_MEMO" to "pay",
            "FRIEND_MESSAGE" to "friend",
            "PROFILE_ABOUT" to "ownAbout",
            "PROFILE_NOTES" to "notes",
            "PROFILE_URL" to "ownUrl",
            "FIRST_LIFE_ABOUT" to "ownFirstLife",
        ).all { (field, keep) ->
            block(
                "keyboardField == LoginFormField.$field) {\n" +
                    "                        // Step 887",
                400,
            ).contains("disarmProfileArms(keep = \"$keep\")")
        } && count("disarmProfileArms(keep = \"lure\")") >= 2
    }
    check("profile status arms: switch, paging, narration and excursion pins stand") {
        block("private fun openProfile(peerId: UUID) {", 2600).let {
            it.contains("payArmed = false") &&
                it.contains("lureArmed = false") &&
                it.contains("friendRequestArmed = false") &&
                it.contains("ownFirstLifeArmed = false")
        } && block("ProfilePanelHit.Prev -> {", 200)
            .let { !it.contains("profileStatus =") } &&
            activity.contains("recordStatusAfterLanding(") &&
            activity.contains("recordStatusAfterTimeout(") &&
            block("private fun clearRegionTransientState(", 9000)
                .let { !it.contains("profileOpen = false") }
    }
    membershipStatusArmsChecks(seed)
}
