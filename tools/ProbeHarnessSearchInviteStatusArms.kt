package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 954 (M6 step 900)
 * lives in its own file, like sections
 * 332-953. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 899's candidate — the
 * remaining keep-on-refusal surfaces
 * (friend-add, people / group search,
 * group invite, steps 888-892) and any
 * confirm named by a line another
 * surface's landing can write. Already
 * stood, now pinned: the arms are
 * radios and switches / landings
 * disarm them, verdict refusals
 * (ALREADY FRIENDS / ALREADY A MEMBER)
 * already cleared, the invite send is
 * picker-named (rolesForName), event /
 * place DONE browses by name, parcel
 * NOT CONNECTED already dropped (step
 * 895). The real set: every other
 * refused confirm in the family —
 * friend-add (validation, NOT
 * CONNECTED, the offer send), people /
 * group search, group-invite search,
 * event / place / classified search,
 * parcel-access validation, and the
 * keyboard-DONE validation refusals —
 * kept arm and draft lit under the
 * refusal line, so the next tap fired
 * unnamed once the connection or the
 * name cache moved. Role-edit and
 * create / powers drafts in their own
 * views deliberately left. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-SEARCH-INVITE-STATUS-ARMS.md.
 */
internal fun searchInviteStatusArmsChecks(seed: File) {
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

    // --- 954. M6, search / invite
    // status arms, step 900
    // (docs/M6-SEARCH-INVITE-STATUS-
    // ARMS.md).
    check("search invite arms: doc referenced") {
        activity.contains("M6-SEARCH-INVITE-STATUS-ARMS")
    }
    check("search invite arms: helpers disarm first") {
        block("private fun refuseFriendAdd(", 300).let {
            val disarm = it.indexOf("clearFriendAdd()")
            val write = it.indexOf("friendListStatus = text")
            disarm >= 0 && write > disarm
        } && block("private fun refuseTeleportSearch(", 300).let {
            val disarm = it.indexOf("disarmTeleportSearchArms()")
            val write = it.indexOf("teleportStatus = text")
            disarm >= 0 && write > disarm
        } && block("private fun refuseGroupInvite(", 300).let {
            val disarm = it.indexOf("disarmMembersArms()")
            val write = it.indexOf("membersStatus = text")
            disarm >= 0 && write > disarm
        }
    }
    check("search invite arms: friend add refusals") {
        count(activity, "refuseFriendAdd(") == 5 &&
            count(activity, "refuseFriendAdd(\"TYPE A NAME\")") == 2 &&
            count(activity, "refuseFriendAdd(\"NOT CONNECTED\")") == 1 &&
            block("private fun offerFriendshipToId(", 1900)
                .contains("refuseFriendAdd(")
    }
    check("search invite arms: people group search refusals") {
        count(activity, "refusePeopleSearch(") == 4 &&
            count(activity, "refuseGroupSearch(") == 4 &&
            count(activity, "refusePeopleSearch(\"NOT CONNECTED\")") == 1 &&
            count(activity, "refuseGroupSearch(\"NOT CONNECTED\")") == 1
    }
    check("search invite arms: group invite refusals") {
        count(activity, "refuseGroupInvite(") == 4 &&
            count(activity, "refuseGroupInvite(\"TYPE A NAME\")") == 2 &&
            count(activity, "refuseGroupInvite(\"NOT CONNECTED\")") == 1
    }
    check("search invite arms: teleport search refusals") {
        count(activity, "refuseTeleportSearch(") == 6 &&
            count(activity, "refuseTeleportSearch(\"NOT CONNECTED\")") == 3 &&
            count(activity, "refuseTeleportSearch(\"TYPE SEARCH TEXT\")") == 2
    }
    check("search invite arms: parcel add refusals") {
        count(activity, "refuseParcelAccessAdd(") == 4 &&
            count(activity, "refuseParcelAccessAdd(\"TYPE A NAME\")") == 2 &&
            count(activity, "refuseParcelAccessAdd(\"NOT CONNECTED\")") == 1
    }
    check("search invite arms: done naming stands") {
        activity.contains("\"SEARCH \${friendAddDraft.trim()}\"") &&
            activity.contains("\"INVITE \${groupInviteDraft.trim()}\"") &&
            activity.contains("\"SEARCH \${groupSearchDraft.trim()}\"") &&
            activity.contains("\"SEARCH \${peopleSearchDraft.trim()}\"") &&
            activity.contains("\"SEARCH \${classifiedSearchDraft.trim()}\"")
    }
    check("search invite arms: stood pins") {
        block("private fun offerFriendshipToId(", 1900).let {
            it.contains("friendListStatus = \"ALREADY FRIENDS\"") &&
                it.contains("clearFriendAdd()")
        } && activity.contains("\"BROWSE ALL EVENTS\"") &&
            activity.contains("\"BROWSE ALL PLACES\"") &&
            activity.contains("disarmFriendListArms(keep = \"add\")") &&
            activity.contains("disarmMembersArms(keep = \"invite\")")
    }
    check("search invite arms: picker named left") {
        activity.contains("rolesForName = pending.inviteeName") &&
            block("private fun inviteToGroupId(", 1600).let {
                it.contains("CANNOT INVITE YOURSELF") &&
                    !it.contains("refuseGroupInvite(")
            }
    }
    // Section 955 lands here next run.
}
