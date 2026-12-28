package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 930 (M6 step 876)
 * lives in its own file, like sections
 * 332-929. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 875's candidate — non-blank
 * status assignments set without their flag,
 * and arms across group/membership detail
 * switch beyond group-pay. Already stood,
 * now pinned: all 837 non-blank *Status
 * assignments in the activity pair their
 * *StatusError flag in the same statement
 * block; leave/eject/role-delete/join arms
 * store their target, label and tap judge
 * it; openGroupRoles/openGroupTitles mirror
 * their BACKs. The real set: the login
 * form's line is a TextView, not a *Status
 * field, and 4 of its 9 assignments set no
 * formStatusError — a failed crossing and
 * a kick rendered non-red on the flag login
 * success left false; group opens did not
 * mirror their BACKs (members eject/picker/
 * invite, notices composer/picker), the
 * leave pending mark stood across detail
 * row-open and the group-gone fallback,
 * the group-pay arm stood over the list
 * after a leave reply, and the eject mark
 * stood when its member left the store
 * under the detail. Shell-owned, no SEAM.
 * Docs: docs/M6-GROUP-ARMS.md.
 */
internal fun groupArmsChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    val openMembers = activity
        .substringAfter("private fun openGroupMembers(entry: MembershipEntry) {")
        .substringBefore("private fun requestGroupMembersFor")
    val openNotices = activity
        .substringAfter("private fun openGroupNotices(entry: MembershipEntry) {")
        .substringBefore("private fun requestGroupNoticesFor")
    val openRoles = activity
        .substringAfter("private fun openGroupRoles(entry: MembershipEntry) {")
        .substringBefore("private fun requestGroupRolesFor")

    // --- 930. M6, group arms, step 876
    // (docs/M6-GROUP-ARMS.md).
    check("group arms: doc referenced") {
        activity.contains("M6-GROUP-ARMS")
    }
    check("group arms: every form line pairs its flag") {
        // Step 923: the known-offline
        // login refusal is the tenth
        // pair, flag set with its line.
        activity.split("loginStatusView.text =").size - 1 == 10 &&
            activity.split("formStatusError =").size - 1 == 10
    }
    check("group arms: crossing and kick flags") {
        activity.contains(
            "formStatusError =\n                                            change is RegionChange.Failed",
        ) && activity.contains("kickStatusText(result.avatarName, reason)") &&
            activity.split("formStatusError = true").size - 1 >= 3
    }
    check("group arms: arrival and connected not errors") {
        activity.contains("teleportArrivedStatusText(result.avatarName, region)") &&
            activity.contains("connected to ") &&
            activity.split("formStatusError = false").size - 1 >= 4
    }
    check("group arms: members open mirrors back") {
        listOf(
            "memberEject = MemberEject.EMPTY",
            "rolesAssignOpen = false",
            "rolesAssignPage = 0",
            "clearGroupInvite()",
        ).all { openMembers.contains(it) }
    }
    check("group arms: notices open mirrors back") {
        listOf(
            "noticeComposeOpen = false",
            "noticeAttachOpen = false",
            "noticeComposeStatusError = false",
            "noticeAttachStatusError = false",
            "noticeDrafts = noticeDrafts.opened(entry.id)",
        ).all { openNotices.contains(it) }
    }
    check("group arms: roles open still mirrors back") {
        listOf(
            "roleDelete = roleDelete.disarm()",
            "roleCreateOpen = false",
            "rolesPowersEditOpen = false",
            "rolePowersDraft = RolePowersDraft.EMPTY",
        ).all { openRoles.contains(it) }
    }
    check("group arms: leave pending dies on detail switch") {
        activity.split("groupLeave = groupLeave.clearPending()")
            .size - 1 >= 7
    }
    check("group arms: pay dies with left detail") {
        val at = activity.indexOf("if (membershipGroupId == leftId) {")
        at >= 0 && activity.substring(at, at + 900)
            .contains("groupPayArmed = false")
    }
    check("group arms: eject pending dies with member") {
        // Step 892: the gone-member sites now route through
        // disarmMembersArms(), which clears the pending mark.
        activity.split("disarmMembersArms()")
            .size - 1 >= 5 &&
            activity.contains("memberEject = memberEject.clearPending()")
    }
    detailArmsChecks(seed)
}
