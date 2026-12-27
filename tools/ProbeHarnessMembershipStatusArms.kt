package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 942 (M6 step 888)
 * lives in its own file, like sections
 * 332-941. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 887's candidate — the same
 * transient family in remaining root-view
 * switches (membership/group detail status
 * and arms across panel switches and
 * landings writing membership status over
 * a switch), for state judging neither
 * identity nor generation. Steps 874/876
 * did the detail switch. Already stood,
 * now pinned: detail BACK / list BACK /
 * row open / group-gone fallback / panel
 * close / Exit VR / fresh login leave no
 * confirm able to fire unnamed (the pay
 * draft stands across a panel close by
 * the step-108 rule, cleared at the row
 * open before any detail can send it),
 * list Prev / Next and the NOTICES /
 * MEMBERS / ROLES / TITLE excursions keep
 * the naming line, and the landings judge
 * the open group. The real set: the three
 * confirms (detail LEAVE / PAY, list
 * SEARCH) were not a radio — latching one
 * overwrote the one naming line while the
 * rest stood lit, so their second tap
 * fired unseen; FILTER, ACTIVATE, TOGGLE
 * NOTICES, OPEN / LEAVE CHAT, the six
 * landings and the keyboard DONEs
 * overwrote the same line the same way.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEMBERSHIP-STATUS-ARMS.md.
 */
internal fun membershipStatusArmsChecks(seed: File) {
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

    // --- 942. M6, membership status arms, step 888
    // (docs/M6-MEMBERSHIP-STATUS-ARMS.md).
    check("membership status arms: doc referenced") {
        activity.contains("M6-MEMBERSHIP-STATUS-ARMS")
    }
    check("membership status arms: helper drops all three, keep spares one") {
        block("private fun disarmMembershipArms(keep: String? = null)", 900).let {
            it.contains("groupLeave = groupLeave.clearPending()") &&
                it.contains("groupPayArmed = false") &&
                it.contains("groupPayMemoDraft = \"\"") &&
                it.contains("groupSearchArmed = false") &&
                it.contains("groupSearchDraft = \"\"") &&
                it.contains("keep != \"leave\"") &&
                it.contains("keep != \"pay\"") &&
                it.contains("keep != \"search\"")
        }
    }
    check("membership status arms: three entries are a radio") {
        block("MembershipDetailHit.Leave -> {", 700)
            .contains("disarmMembershipArms(keep = \"leave\")") &&
            block("private fun payFromGroup() {", 700)
                .contains("disarmMembershipArms(keep = \"pay\")") &&
            block("MembershipPanelHit.Search -> {", 1600)
                .contains("disarmMembershipArms(keep = \"search\")") &&
            block("private fun searchGroupsByName() {", 300)
                .contains("disarmMembershipArms(keep = \"search\")") &&
            count("disarmMembershipArms(") >= 20
    }
    check("membership status arms: FILTER and its DONE disarm") {
        block("MembershipPanelHit.Filter -> {", 700)
            .contains("disarmMembershipArms()") &&
            block(
                "keyboardField == LoginFormField.MEMBERSHIP_FILTER) {\n" +
                    "                        // Step 888",
                300,
            ).contains("disarmMembershipArms()")
    }
    check("membership status arms: activate, toggle and chat writes disarm") {
        block("private fun activateGroupFromMembership(", 300)
            .contains("disarmMembershipArms()") &&
            block("private fun toggleGroupNotices(", 300)
                .contains("disarmMembershipArms()") &&
            block("MembershipDetailHit.OpenChat -> {", 900)
                .contains("disarmMembershipArms()") &&
            block("MembershipDetailHit.LeaveChat -> {", 1400)
                .contains("disarmMembershipArms()")
    }
    check("membership status arms: landings disarm, keyboard draft spared") {
        block("private fun showPaymentOnMembership(", 800).let {
            it.contains("membershipGroupId != groupId") &&
                it.contains(
                    "disarmMembershipArms(keep = membershipArmKeyboardKeep())",
                )
        } && count(
            "disarmMembershipArms(keep = membershipArmKeyboardKeep())",
        ) == 6 && block("private fun membershipArmKeyboardKeep()", 500).let {
            it.contains("LoginFormField.GROUP_PAY_AMOUNT") &&
                it.contains("LoginFormField.GROUP_PAY_MEMO") &&
                it.contains("LoginFormField.GROUP_SEARCH_NAME")
        }
    }
    check("membership status arms: keyboard DONEs disarm, own draft kept") {
        listOf(
            "GROUP_PAY_AMOUNT" to "pay", "GROUP_PAY_MEMO" to "pay",
            "GROUP_SEARCH_NAME" to "search",
        ).all { (field, keep) ->
            block(
                "keyboardField == LoginFormField.$field) {\n" +
                    "                        // Step 888",
                300,
            ).contains("disarmMembershipArms(keep = \"$keep\")")
        }
    }
    check("membership status arms: switch clears stand") {
        block("MembershipDetailHit.Back -> {", 1200).let {
            it.contains("groupLeave = groupLeave.clearPending()") &&
                it.contains("groupPayArmed = false")
        } && block("MembershipPanelHit.Back -> {", 1600).let {
            it.contains("groupLeave = groupLeave.clearPending()") &&
                it.contains("groupPayArmed = false") &&
                it.contains("clearGroupSearch()")
        } && block("is MembershipPanelHit.Row -> {", 2200).let {
            it.contains("groupPayArmed = false") &&
                it.contains("groupLeave = groupLeave.clearPending()")
        }
    }
    check("membership status arms: paging and excursion pins stand") {
        block("MembershipPanelHit.Prev -> {", 200)
            .let { !it.contains("membershipStatus =") } &&
            block("MembershipDetailHit.Notices -> {", 700)
                .let { !it.contains("disarmMembershipArms") } &&
            block("MembershipDetailHit.Members -> {", 700)
                .let { !it.contains("disarmMembershipArms") } &&
            block("MembershipDetailHit.Roles -> {", 700)
                .let { !it.contains("disarmMembershipArms") } &&
            block("MembershipDetailHit.Title -> {", 700)
                .let { !it.contains("disarmMembershipArms") }
    }
    check("membership status arms: landing identity pins stand") {
        activity.contains("membershipGroupId == standingGroupId") &&
            activity.contains("membershipGroupId == rejoinGroup") &&
            activity.contains("membershipGroupId == standing?.groupId") &&
            count("membershipGroupId == leftId") >= 2
    }
    groupStatusArmsChecks(seed)
}
