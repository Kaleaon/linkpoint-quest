package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 929 (M6 step 875)
 * lives in its own file, like sections
 * 332-928. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 874's candidate — remaining
 * status flags blanked without their flag
 * and profile arms across peer switch.
 * Already stood, now pinned: profile BACK
 * disarmed everything, openProfile reset
 * pay/notes/tabs/picks/filter, most status
 * blankings cleared their flag. The real
 * set: lure arm stored its target but the
 * profile send never compared it and the
 * friend-request arm stored none, so a
 * message armed for one resident sent to
 * the partner opened in place; request /
 * own-edit arms and picture pickers stood
 * across openProfile; 93 status blankings
 * across 24 lines left their error flag
 * standing. Shell-owned, no SEAM.
 * Docs: docs/M6-PROFILE-ARMS.md.
 */
internal fun profileArmsChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    val openProfile = activity
        .substringAfter("private fun openProfile(peerId: UUID) {")
        .substringBefore("private fun refreshProfile()")

    // --- 929. M6, profile arms, step 875
    // (docs/M6-PROFILE-ARMS.md).
    check("profile arms: doc referenced") {
        activity.contains("M6-PROFILE-ARMS")
    }
    check("profile arms: open disarms lure") {
        listOf(
            "lureArmed = false",
            "lureTarget = null",
            "lureDraft = \"\"",
            "lureFromRadar = false",
        ).all { openProfile.contains(it) }
    }
    check("profile arms: open disarms friend request") {
        listOf(
            "friendRequestArmed = false",
            "friendRequestDraft = \"\"",
            "friendRequestCursor = 0",
        ).all { openProfile.contains(it) }
    }
    check("profile arms: open disarms request") {
        listOf(
            "requestArmed = false",
            "requestTarget = null",
            "requestDraft = \"\"",
        ).all { openProfile.contains(it) }
    }
    check("profile arms: open disarms own edits") {
        listOf(
            "ownAboutArmed = false",
            "ownUrlArmed = false",
            "ownFirstLifeArmed = false",
            "ownAboutDraft = \"\"",
            "ownUrlDraft = \"\"",
            "ownFirstLifeDraft = \"\"",
        ).all { openProfile.contains(it) }
    }
    check("profile arms: open closes picture pickers") {
        listOf(
            "firstLifePictureOpen = false",
            "profilePictureOpen = false",
            "firstLifePictureLoadingFolder = null",
            "profilePictureLoadingFolder = null",
        ).all { openProfile.contains(it) }
    }
    check("profile arms: pay and notes still reset") {
        listOf(
            "payArmed = false",
            "notesArmed = false",
            "profileShowNotes = false",
        ).all { openProfile.contains(it) }
    }
    check("profile arms: no blank status keeps its flag") {
        val flags = Regex("""\b(\w+Status)Error\b""")
            .findAll(activity).map { it.groupValues[1] }
            .toSet()
        flags.size >= 50 && flags.all { name ->
            val blank = Regex(
                "(?m)^([ ]*)$name = \"\"\\n" +
                    "(?![ ]*$name" + "Error = false)",
            )
            !blank.containsMatchIn(activity)
        }
    }
    check("profile arms: worst lines named") {
        listOf(
            "rolesStatus", "membersStatus",
            "noticesStatus", "membershipStatus",
            "captureStatus", "titlesStatus",
        ).all { name ->
            activity.contains("$name = \"\"\n") &&
                activity.split("$name" + "Error = false")
                    .size >= 3
        }
    }
    check("profile arms: latch paths still stand") {
        activity.contains("lureArmed = true") &&
            activity.contains("friendRequestArmed = true") &&
            activity.contains("requestArmed = true") &&
            activity.contains(
                "private fun offerTeleportFromProfile()",
            ) && activity.contains(
                "private fun offerFriendshipFromProfile()",
            )
    }
}
