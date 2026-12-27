package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 945 (M6 step 891)
 * lives in its own file, like sections
 * 332-944. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 890's candidate — offer /
 * friend-request export landings writing
 * SAVED over a detail switch (the step-855
 * guard judges generation + owner, never
 * the open detail, unlike the group
 * export's session judge), and the
 * chat-invite list ACCEPT arm across its
 * status writers. Both real; the
 * group-invite export is the same
 * whole-log-with-a-detail shape and joins
 * the set. Already stood, now pinned: IM
 * judges its peer, group its session, chat
 * / history have no detail; chat-invite
 * BACK keeps the arm and reopen re-names
 * it, paging and a row switch disarm, the
 * accept landing judges the selection.
 * The real set: three landings wrote
 * SAVED / EXPORT FAILED over a detail (or
 * the chat view after BACK); re-tapping
 * the armed invite row overwrote its arm
 * line with the select line; NOT
 * CONNECTED, NO CHAT INVITATION and
 * DISMISS overwrote the line while an arm
 * stood. Shell-owned, no SEAM.
 * Docs: docs/M6-EXPORT-DETAIL-INVITE-ARM.md.
 */
internal fun exportDetailInviteArmChecks(seed: File) {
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

    // --- 945. M6, export detail + invite arm, step 891
    // (docs/M6-EXPORT-DETAIL-INVITE-ARM.md).
    check("export detail invite arm: doc referenced") {
        activity.contains("M6-EXPORT-DETAIL-INVITE-ARM")
    }
    check("export detail invite arm: offer landing judges list") {
        block("private fun exportOfferLog() {", 2400).let {
            it.contains("offerExportGeneration") &&
                it.contains("offerOpen && offerSessionId == null") &&
                it.contains("\"SAVED \$fileName\"")
        }
    }
    check("export detail invite arm: friend landing judges list") {
        block("private fun exportFriendLog() {", 2400).let {
            it.contains("friendExportGeneration") &&
                it.contains("friendOpen && friendSessionId == null") &&
                it.contains("\"SAVED \$fileName\"")
        }
    }
    check("export detail invite arm: group-invite landing judges list") {
        block("private fun exportGroupInviteLog() {", 2400).let {
            it.contains("groupInviteExportGeneration") &&
                it.contains(
                    "groupInviteOpen && groupInviteSessionId == null",
                ) &&
                it.contains("\"SAVED \$fileName\"")
        }
    }
    check("export detail invite arm: other export judges stand") {
        block("private fun exportImLog() {", 2400)
            .contains("imPeer == peer") &&
            block("private fun exportGroupLog() {", 2600)
                .contains("groupSessionId == sessionId") &&
            block("private fun exportChatLog() {", 2200)
                .contains("chatExportGeneration") &&
            block("private fun exportTeleportHistory() {", 2200)
                .contains("historyExportGeneration") &&
            count("logExportLandingStands(") == 7
    }
    check("export detail invite arm: armed row re-tap re-names") {
        block("is ChatSessionInvitePanelHit.InviteRow -> {", 2200).let {
            it.contains("chatInviteArmedSessionId == invite.sessionId") &&
                it.contains("invite.armLine()") &&
                it.contains("invite.selectLine()")
        }
    }
    check("export detail invite arm: refused accept drops arm") {
        block("private fun acceptSelectedChatSessionInvite() {", 2600).let {
            val refused = it.indexOf("\"NOT CONNECTED\"")
            refused > 0 &&
                it.substring(0, refused)
                    .contains("chatInviteArmedSessionId = null") &&
                it.contains("selected.armLine()")
        }
    }
    check("export detail invite arm: no-invite and dismiss drop arm") {
        block("private fun openChatSessionInviteList() {", 1400).let {
            it.contains("chatInviteArmedSessionId = null") &&
                it.contains("\"NO CHAT INVITATION\"") &&
                it.contains("selected.armLine()")
        } && block(
            "private fun dismissSelectedChatSessionInvite() {",
            1800,
        ).let {
            it.contains("chatInviteArmedSessionId = null") &&
                it.contains("\"CHAT INVITE DISMISSED\"") &&
                !it.contains(
                    "if (chatInviteArmedSessionId == selected.sessionId)",
                )
        }
    }
    check("export detail invite arm: BACK keeps, paging disarms") {
        block("ChatSessionInvitePanelHit.Back -> {", 500).let {
            it.contains("chatInviteListOpen = false") &&
                !it.contains("chatInviteArmedSessionId = null")
        } && block("ChatSessionInvitePanelHit.Prev -> {", 1400)
            .contains("chatInviteArmedSessionId = null") &&
            block("ChatSessionInvitePanelHit.Next -> {", 900)
                .contains("chatInviteArmedSessionId = null") &&
            count("chatInviteArmedSessionId = null") >= 12
    }
    check("export detail invite arm: landing judges selection") {
        block("private fun acceptSelectedChatSessionInvite() {", 5200).let {
            it.contains("val stillSelected =") &&
                it.contains("CHAT_SESSION_INVITE_SENT_LINE") &&
                it.contains("\"NOT SENT\"")
        } && activity.contains(
            "if (chatInviteArmedSessionId == latest.sessionId)",
        )
    }
    subViewStatusArmsChecks(seed)
}
