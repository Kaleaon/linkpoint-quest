package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 953 (M6 step 899)
 * lives in its own file, like sections
 * 332-952. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 898's candidate — the
 * profile lure / friend-offer and
 * landmark-create refused confirms, and
 * any confirm named by a line another
 * surface's landing can write. Already
 * stood, now pinned: the profile seven
 * are a radio and switches / landings
 * disarm them (step 887), pay's refusal
 * already dropped its arm (step 897),
 * landmark switches and the teleport
 * sink disarm the create (steps 883 /
 * 893), radar send refusals drop their
 * arms (step 898). The real set: every
 * other refused profile confirm (lure,
 * friend, notes, own about / URL /
 * first-life — send and keyboard-DONE
 * alike), the landmark-create send and
 * DONE refusals, and the radar DONE
 * no-target refusals kept their arms
 * lit under the refusal line, so the
 * next tap fired unnamed once the
 * connection, friends list, cached
 * record or folder moved. Friend-add /
 * search / group-invite keep-on-refusal
 * arms (steps 888-892) deliberately
 * left. Shell-owned, no SEAM. Docs:
 * docs/M6-PROFILE-LANDMARK-STATUS-
 * ARMS.md.
 */
internal fun profileLandmarkStatusArmsChecks(seed: File) {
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
    fun count(text: String, needle: String): Int =
        text.split(needle).size - 1

    // --- 953. M6, profile / landmark
    // status arms, step 899
    // (docs/M6-PROFILE-LANDMARK-STATUS-
    // ARMS.md).
    check("profile landmark arms: doc referenced") {
        activity.contains("M6-PROFILE-LANDMARK-STATUS-ARMS")
    }
    check("profile landmark arms: helpers disarm first") {
        block("private fun refuseProfileConfirm(", 400).let {
            val disarm = it.indexOf("disarmProfileArms()")
            val write = it.indexOf("profileStatus = text")
            disarm >= 0 && write > disarm
        } && block("private fun refuseLandmarkCreate(", 400).let {
            val disarm = it.indexOf("landmarkCreate.disarm()")
            val write = it.indexOf("landmarkStatus = text")
            disarm >= 0 && write > disarm &&
                it.contains("landmarkDraft = \"\"")
        }
    }
    check("profile landmark arms: lure friend refusals") {
        count(
            block("private fun offerTeleportFromProfile(", 3000),
            "refuseProfileConfirm(",
        ) == 1 && count(
            block("private fun offerFriendshipFromProfile(", 1850),
            "refuseProfileConfirm(",
        ) == 2
    }
    check("profile landmark arms: notes refusals") {
        count(
            block("private fun editAvatarNotesFromProfile(", 2750),
            "refuseProfileConfirm(",
        ) == 3
    }
    check("profile landmark arms: own trio refusals") {
        count(
            block("private fun editOwnAboutFromProfile(", 3450),
            "refuseProfileConfirm(",
        ) == 3 && count(
            block("private fun editOwnUrlFromProfile(", 3575),
            "refuseProfileConfirm(",
        ) == 3 && count(
            block("private fun editOwnFirstLifeAboutFromProfile(", 3600),
            "refuseProfileConfirm(",
        ) == 3
    }
    check("profile landmark arms: landmark refusals") {
        count(
            block("private fun createLandmark(", 2350),
            "refuseLandmarkCreate(",
        ) == 3 && count(activity, "refuseLandmarkCreate(") == 5
    }
    check("profile landmark arms: done refusals") {
        count(activity, "refuseProfileConfirm(") == 22 &&
            count(activity, "refuseProfileConfirm(\"NO PROFILE OPEN\")") == 2 &&
            activity.contains("refuseLandmarkCreate(refusal)")
    }
    check("profile landmark arms: radar done refusals") {
        count(activity, "refuseRadarOffer(") == 3 &&
            count(activity, "refuseRadarRequest(") == 3 &&
            activity.contains("refuseRadarOffer(\"NO RESIDENT\")") &&
            activity.contains("refuseRadarRequest(\"NO RESIDENT\")")
    }
    check("profile landmark arms: stood pins") {
        block("private fun refuseProfilePay(", 400)
            .contains("payArmed = false") &&
            activity.contains("disarmProfileArms(keep = \"lure\")") &&
            count(activity, "landmarkCreate = landmarkCreate.disarm()") >= 5
    }
    check("profile landmark arms: left by design") {
        block("private fun offerFriendshipToId(", 1900).let {
            it.contains("friendListStatus = \"ALREADY FRIENDS\"") &&
                !it.contains("refuseProfileConfirm")
        } && block("private fun searchGroupInviteeByName(", 2600).let {
            it.contains("refuseGroupInvite(\"TYPE A NAME\")") &&
                !it.contains("refuseProfileConfirm")
        }
    }
    searchInviteStatusArmsChecks(seed)
}
