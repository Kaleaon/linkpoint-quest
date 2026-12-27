package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 943 (M6 step 889)
 * lives in its own file, like sections
 * 332-942. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 888's candidate — the same
 * transient family in remaining root-view
 * switches (group session/list status and
 * arms across panel switches and landings
 * writing group status over a switch), for
 * state judging neither identity nor
 * generation. The group view has one
 * confirm, LEAVE on the open session, named
 * only by the one group status line; the
 * list carries none. Already stood, now
 * pinned: every switch clears the pending
 * mark (session/list BACK, list open,
 * session-gone fallback, landed mute,
 * seeded-mute close, panel close, fresh
 * login), paging / composer keyboard /
 * profile excursion write no group status,
 * and the landings judge the open session.
 * The real set: FILTER and its DONE, SEND,
 * MUTE's refusal, SAVE and its landing, a
 * refused leave send (also in the
 * membership detail's copy of the line) and
 * the three session landings overwrote the
 * naming line while the mark stood, so the
 * next LEAVE tap left unseen. Shell-owned,
 * no SEAM. Docs: docs/M6-GROUP-STATUS-ARMS.md.
 */
internal fun groupStatusArmsChecks(seed: File) {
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

    // --- 943. M6, group status arms, step 889
    // (docs/M6-GROUP-STATUS-ARMS.md).
    check("group status arms: doc referenced") {
        activity.contains("M6-GROUP-STATUS-ARMS")
    }
    check("group status arms: helper drops pending only") {
        block("private fun disarmGroupLeaveConfirm()", 200).let {
            it.contains("groupLeave = groupLeave.clearPending()") &&
                !it.contains("GroupLeave.EMPTY")
        } && count("disarmGroupLeaveConfirm()") >= 11
    }
    check("group status arms: FILTER and its DONE disarm") {
        block("ChatScrollbackItem.FILTER -> {", 600)
            .contains("disarmGroupLeaveConfirm()") &&
            block(
                "keyboardField == LoginFormField.GROUP_LOG_FILTER) {",
                1600,
            ).contains("disarmGroupLeaveConfirm()")
    }
    check("group status arms: SEND, MUTE refusal and SAVE disarm") {
        block("private fun sendGroupDraft() {", 700)
            .contains("disarmGroupLeaveConfirm()") &&
            block("private fun muteGroupFromSession() {", 800)
                .contains("disarmGroupLeaveConfirm()") &&
            block("private fun exportGroupLog() {", 700)
                .contains("disarmGroupLeaveConfirm()")
    }
    check("group status arms: export landing and refused leave disarm") {
        activity.contains(
            "disarmGroupLeaveConfirm()\n                if (ok) {",
        ) && block(
            "private fun leaveGroup(groupId: UUID, groupName: String) {",
            400,
        ).contains("disarmGroupLeaveConfirm()")
    }
    check("group status arms: three session landings disarm") {
        count("// Step 889 — landing overwrites the naming line.") == 3 &&
            activity.contains("groupSessionId == reply.sessionId") &&
            activity.contains("groupSessionId == close.sessionId")
    }
    check("group status arms: switch clears stand") {
        block("GroupPanelHit.Back -> {", 1000)
            .contains("groupLeave = GroupLeave.EMPTY") &&
            block("private fun closeGroupSessionIfGone() {", 300)
                .contains("groupLeave = groupLeave.clearPending()") &&
            count("groupLeave = GroupLeave.EMPTY") >= 4
    }
    check("group status arms: paging, composer and excursion pins stand") {
        block("ChatScrollbackItem.PREV ->", 200)
            .let { !it.contains("groupStatus =") } &&
            block("tappedLine.profileId?.let { openProfile(it) }", 200)
                .let { !it.contains("disarmGroupLeaveConfirm") } &&
            block(
                "if (keyboardField == LoginFormField.GROUP) {",
                900,
            ).let { !it.contains("groupStatus =") }
    }
    check("group status arms: list writers carry no confirm to strand") {
        block("GroupPanelLayout.filterButton.contains", 900)
            .let { !it.contains("disarmGroupLeaveConfirm") } &&
            block(
                "keyboardField == LoginFormField.GROUP_LIST_FILTER) {",
                900,
            ).let { !it.contains("disarmGroupLeaveConfirm") }
    }
    check("group status arms: naming line and re-name shape stand") {
        count("TAP LEAVE AGAIN TO LEAVE") >= 2 &&
            activity.contains("leaveArmed = groupLeave.armed") &&
            block("private fun disarmMembershipArms(keep: String? = null)", 900)
                .contains("groupLeave = groupLeave.clearPending()")
    }
    friendListStatusArmsChecks(seed)
}
