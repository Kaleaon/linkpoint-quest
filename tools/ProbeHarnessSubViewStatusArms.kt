package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 946 (M6 step 892)
 * lives in its own file, like sections
 * 332-945. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 891's candidate — the
 * notices / membership sub-view status
 * lines across landings judging identity
 * but not a standing sub-view, and any
 * confirm named by a line another
 * surface's landing can write. Notices
 * and titles carry no confirm; members
 * (EJECT pending, INVITE arm + draft)
 * and roles (DELETE pending, RENAME /
 * DESCRIPTION / TITLE drafts) do, each
 * named only by its one shared line.
 * Already stood, now pinned: every
 * switch clears whole, the profile
 * excursion writes no members status,
 * landings judge identity. The real
 * set: neither sub-view's confirms were
 * a radio; FILTER, detail entry, the
 * picker / powers excursions, DONEs,
 * Everyone refusals and gone-member /
 * gone-role fallbacks overwrote the
 * line; refused eject / delete kept
 * their pending mark unnamed; invite /
 * eject landings overwrote the line and
 * the four load refusals judged no
 * standing sub-view. Shell-owned, no
 * SEAM. Docs:
 * docs/M6-SUBVIEW-STATUS-ARMS.md.
 */
internal fun subViewStatusArmsChecks(seed: File) {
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

    // --- 946. M6, sub-view status arms, step 892
    // (docs/M6-SUBVIEW-STATUS-ARMS.md).
    check("sub-view status arms: doc referenced") {
        activity.contains("M6-SUBVIEW-STATUS-ARMS")
    }
    check("sub-view status arms: members helper shape") {
        block("private fun disarmMembersArms(", 700).let {
            it.contains("memberEject.clearPending()") &&
                it.contains("groupInviteArmed = false") &&
                it.contains("groupInviteDraft = \"\"") &&
                !it.contains("groupInviteSearch = null") &&
                !it.contains("groupInviteSent = null")
        } && block("private fun membersArmKeyboardKeep(", 400)
            .contains("GROUP_INVITE_NAME -> \"invite\"")
    }
    check("sub-view status arms: roles helper shape") {
        block("private fun disarmRolesArms(", 1100).let {
            it.contains("roleDelete.clearPending()") &&
                it.contains("roleRenameRoleId = null") &&
                it.contains("roleDescriptionRoleId = null") &&
                it.contains("roleTitleRoleId = null") &&
                !it.contains("roleCreateName") &&
                !it.contains("rolePowersDraft")
        } && block("private fun rolesArmKeyboardKeep(", 500).let {
            it.contains("ROLE_NAME -> \"rename\"") &&
                it.contains("ROLE_DESCRIPTION -> \"description\"") &&
                it.contains("ROLE_TITLE -> \"title\"")
        }
    }
    check("sub-view status arms: members radio entries") {
        count("disarmMembersArms(keep = \"invite\")") == 4 &&
            count("disarmMembersArms(keep = \"eject\")") == 1 &&
            block("private fun searchGroupInviteeByName() {", 500)
                .contains("disarmMembersArms(keep = \"invite\")") &&
            block("private fun ejectMember(", 500)
                .contains("disarmMembersArms(keep = \"eject\")")
    }
    check("sub-view status arms: members line-leaving writers") {
        block("GroupMembersDetailHit.DetailFilter -> {", 400)
            .contains("disarmMembersArms()") &&
            block("private fun openRoleAssign(", 600)
                .contains("disarmMembersArms()") &&
            block("private fun toggleMemberRole(", 400)
                .contains("disarmMembersArms()") &&
            block("private fun openInviteRolePicker(", 600)
                .contains("disarmMembersArms()") &&
            count("disarmMembersArms()") >= 16
    }
    check("sub-view status arms: members landings and load judge") {
        block("private fun onGroupInviteTick() {", 2600).let {
            it.split("disarmMembersArms(keep = membersArmKeyboardKeep())")
                .size - 1 == 3
        } && block("private fun requestGroupMembersFor(", 3600).let {
            it.split("groupMembersOpen && membersGroupId == groupId")
                .size - 1 == 2 &&
                it.contains("regionConnect !== rc")
        } && count(
            "disarmMembersArms(keep = membersArmKeyboardKeep())",
        ) == 6
    }
    check("sub-view status arms: roles radio entries") {
        count("disarmRolesArms(keep = \"delete\")") == 2 &&
            count("disarmRolesArms(keep = \"rename\")") == 2 &&
            count("disarmRolesArms(keep = \"description\")") == 2 &&
            count("disarmRolesArms(keep = \"title\")") == 2 &&
            block("GroupRolesDetailHit.Delete -> {", 2600)
                .contains("disarmRolesArms(keep = \"delete\")")
    }
    check("sub-view status arms: roles excursion, fallback, FILTER") {
        block("GroupRolesDetailHit.Powers -> {", 1600)
            .contains("disarmRolesArms()") &&
            block("GroupRolesDetailHit.Filter -> {", 400)
                .contains("disarmRolesArms()") &&
            count("disarmRolesArms()") >= 19 &&
            block("private fun editGroupRolePowers(", 400)
                .contains("disarmRolesArms()") &&
            block("private fun createGroupRole(", 400)
                .contains("disarmRolesArms()")
    }
    check("sub-view status arms: refused pending drops") {
        block("private fun ejectMember(", 1400).let {
            val refused = it.indexOf("\"NOT CONNECTED\"")
            refused > 0 &&
                it.substring(0, refused)
                    .contains("memberEject.clearPending()")
        } && block("private fun deleteGroupRole(", 1200).let {
            val refused = it.indexOf("\"NOT CONNECTED\"")
            refused > 0 &&
                it.substring(0, refused)
                    .contains("refuseRolesConfirm(refusal)")
        }
    }
    check("sub-view status arms: notices/titles judge, no confirm") {
        block("private fun requestGroupRolesFor(", 1200)
            .contains("groupRolesOpen && rolesGroupId == groupId") &&
            block("private fun requestGroupNoticesFor(", 1100)
                .contains("groupNoticesOpen && noticesGroupId == groupId") &&
            block("private fun requestGroupTitlesFor(", 1200)
                .contains("groupTitlesOpen && titlesGroupId == groupId") &&
            !activity.contains("noticesArmed") &&
            !activity.contains("titlesArmed") &&
            block("private fun openGroupMembers(", 1200).let {
                it.contains("memberEject = MemberEject.EMPTY") &&
                    it.contains("clearGroupInvite()")
            } && block("private fun openGroupRoles(", 1400)
                .contains("roleDelete = roleDelete.disarm()")
    }
    searchStatusArmsChecks(seed)
}
