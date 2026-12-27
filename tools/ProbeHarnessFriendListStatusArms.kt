package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 944 (M6 step 890)
 * lives in its own file, like sections
 * 332-943. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 889's candidate — the same
 * transient family in remaining root-view
 * switches (offer/friend detail status and
 * arms across panel switches and landings
 * writing offer status over a switch), for
 * state judging neither identity nor
 * generation. The offer and friend-request
 * details carry no confirm: ACCEPT / DECLINE
 * are one-tap, answered synchronously, the
 * buttons dimming on the mark. The friend
 * arms live on the friends list: REMOVE
 * (pending mark), RIGHTS, ADD and SEARCH
 * (arm + draft), named only by the one
 * friend-list status line; only REMOVE and
 * RIGHTS were a radio. Already stood, now
 * pinned: BACK / row thread open / panel
 * close / fresh login clear the confirms,
 * paging writes no status, the people-search
 * results and rights editor carry their own
 * status, and the terminated-friendship
 * listener drops a pending mark naming the
 * gone friend. The real set: latching any
 * confirm overwrote the naming line while
 * the rest stood lit, FILTER and its DONE,
 * the ADD / SEARCH keyboard DONEs, the
 * friend-add reply and timeout landings, a
 * refused or landed removal, and the rights
 * editor excursion + RIGHTS SENT overwrote
 * it too, so a next tap fired unseen.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-FRIEND-LIST-STATUS-ARMS.md.
 */
internal fun friendListStatusArmsChecks(seed: File) {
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

    // --- 944. M6, friend-list status arms, step 890
    // (docs/M6-FRIEND-LIST-STATUS-ARMS.md).
    check("friend list status arms: doc referenced") {
        activity.contains("M6-FRIEND-LIST-STATUS-ARMS")
    }
    check("friend list status arms: helper drops four, sparing keep") {
        block("private fun disarmFriendListArms(keep: String? = null)", 1600).let {
            it.contains("friendRemove = friendRemove.clearPending()") &&
                it.contains("friendRightsArmed = false") &&
                it.contains("friendAddArmed = false") &&
                it.contains("peopleSearchArmed = false") &&
                !it.contains("clearFriendAdd()") &&
                !it.contains("clearPeopleSearch()") &&
                !it.contains("FriendRemove.EMPTY")
        } && count("disarmFriendListArms") >= 17
    }
    check("friend list status arms: four latches are a radio") {
        block("FriendListPanelHit.Add -> {", 1400)
            .contains("disarmFriendListArms(keep = \"add\")") &&
            block("FriendListPanelHit.Search -> {", 1600)
                .contains("disarmFriendListArms(keep = \"search\")") &&
            block("FriendListPanelHit.Remove -> {", 700)
                .contains("disarmFriendListArms(keep = \"remove\")") &&
            block("FriendListPanelHit.Rights -> {", 700)
                .contains("disarmFriendListArms(keep = \"rights\")")
    }
    check("friend list status arms: FILTER and its DONE disarm") {
        block("FriendListPanelHit.Filter -> {", 2000)
            .contains("disarmFriendListArms()") &&
            block(
                "keyboardField == LoginFormField.FRIEND_LIST_FILTER) {\n" +
                    "                        // Step 890",
                1600,
            ).contains("disarmFriendListArms()")
    }
    check("friend list status arms: ADD and SEARCH DONEs keep own") {
        block("// Step 890 — DONE names ADD only.", 900)
            .contains("disarmFriendListArms(keep = \"add\")") &&
            block("// Step 890 — DONE names SEARCH only.", 900)
                .contains("disarmFriendListArms(keep = \"search\")")
    }
    check("friend list status arms: sends keep own, disarm rest") {
        block("private fun offerFriendshipToId(toId: UUID) {", 900)
            .contains("disarmFriendListArms(keep = \"add\")") &&
            block("private fun searchFriendByName() {", 700)
                .contains("disarmFriendListArms(keep = \"add\")") &&
            block("private fun searchPeopleByName() {", 900)
                .contains("disarmFriendListArms(keep = \"search\")")
    }
    check("friend list status arms: add landings spare keyboard draft") {
        count("disarmFriendListArms(keep = friendListArmKeyboardKeep())") == 2 &&
            block("private fun friendListArmKeyboardKeep(): String? =", 700).let {
                it.contains("LoginFormField.FRIEND_ADD_NAME -> \"add\"") &&
                    it.contains("LoginFormField.PEOPLE_SEARCH_NAME -> \"search\"")
            } &&
            block("private fun onFriendAddTick() {", 2200)
                .contains("FRIEND_ADD_STATUS_NO_ANSWER")
    }
    check("friend list status arms: removal and rights writes disarm") {
        block(
            "private fun removeFriend(friendId: UUID, friendName: String) {",
            1100,
        ).contains("disarmFriendListArms()") &&
            block("private fun openFriendRights(friendId: UUID) {", 1200)
                .contains("disarmFriendListArms()") &&
            block("private fun applyFriendRights() {", 1800).let {
                it.contains("disarmFriendListArms()") &&
                    it.contains("\"RIGHTS SENT\"")
            }
    }
    check("friend list status arms: switch and paging pins stand") {
        block("FriendListPanelHit.Back -> {", 1800).let {
            it.contains("friendRemove = friendRemove.clearPending()") &&
                it.contains("friendRightsArmed = false") &&
                it.contains("clearFriendAdd()") &&
                it.contains("clearPeopleSearch()")
        } && block("FriendListPanelHit.Prev -> {", 400)
            .let { !it.contains("friendListStatus =") } &&
            count("friendRemove = FriendRemove.EMPTY") >= 4 &&
            activity.contains("friendRemove.pendingId == terminated.otherId")
    }
    check("friend list status arms: offer and request details one-tap") {
        block("private fun answerOffer(sessionId: UUID, accept: Boolean) {", 1200).let {
            it.contains("\"ACCEPTED\"") &&
                !it.contains("disarmFriendListArms")
        } && block(
            "private fun answerFriend(sessionId: UUID, accept: Boolean) {",
            1200,
        ).let {
            it.contains("\"ACCEPTED\"") &&
                !it.contains("disarmFriendListArms")
        } && count("TAP AGAIN TO REMOVE") >= 1 &&
            activity.contains("removeArmed = friendRemove.armed")
    }
    exportDetailInviteArmChecks(seed)
}
