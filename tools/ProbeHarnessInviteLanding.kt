package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.inviteAnswerLandingStands
import java.io.File

/**
 * ProbeHarness section 908 (M6 step 854)
 * lives in its own file, like sections
 * 332-907. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 853's candidate — other
 * regionScope.launch landings judging
 * neither identity nor generation. The
 * search / profile / group fetches named
 * there are UDP request/replies judged by
 * queryId / pending id on their listeners,
 * not launches; the launches in that range
 * are the log exports (status-only landing,
 * left as the next candidate). The real
 * instance set is the two blocking invite
 * POSTs: chat-session accept and offline
 * group-invite answer judged nothing, so a
 * fresh login mid-POST (connect replaced,
 * in-flight sets and logs cleared) still
 * received the old landing — a group
 * session opened and statuses written in
 * the new login, and the group-invite log
 * marked and persisted under the NEW
 * login's agent id. Fix:
 * inviteAnswerLandingStands (captured
 * connect still the activity's + session
 * still in flight) judged before any
 * landing write; a stale landing drops
 * whole. Shell-owned, no SEAM.
 * Docs: docs/M6-INVITE-LANDING.md.
 */
internal fun inviteLandingChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    fun segment(from: String, to: String): String {
        val start = activity.indexOf(from)
        val end = activity.indexOf(to, start)
        return if (start >= 0 && end > start) {
            activity.substring(start, end)
        } else {
            ""
        }
    }

    // --- 908. M6, invite landing, step 854
    // (docs/M6-INVITE-LANDING.md).
    check("invite landing: same connect, in flight stands") {
        inviteAnswerLandingStands(true, true)
    }
    check("invite landing: replaced connect drops") {
        !inviteAnswerLandingStands(false, true)
    }
    check("invite landing: no longer in flight drops") {
        !inviteAnswerLandingStands(true, false)
    }
    check("invite landing: replaced and cleared drops") {
        !inviteAnswerLandingStands(false, false)
    }
    check("invite landing: chat accept judged before writes") {
        val seg = segment(
            "private fun acceptSelectedChatSessionInvite()",
            "private fun dismissSelectedChatSessionInvite()",
        )
        val post = seg.indexOf("rc.acceptChatSessionInvite(")
        val judge = seg.indexOf("inviteAnswerLandingStands(")
        val clear = seg.indexOf(
            "chatInviteAccepting = chatInviteAccepting -",
        )
        post >= 0 && judge in (post + 1) until clear &&
            seg.contains("regionConnect === rc") &&
            seg.contains(
                "selected.sessionId in chatInviteAccepting",
            )
    }
    check("invite landing: chat session opens only after judge") {
        val seg = segment(
            "private fun acceptSelectedChatSessionInvite()",
            "private fun dismissSelectedChatSessionInvite()",
        )
        val judge = seg.indexOf("inviteAnswerLandingStands(")
        val open = seg.indexOf("groupLog = groupLog.openedGroupChat(")
        val status = seg.indexOf("chatInviteListStatus = \"NOT SENT\"")
        judge >= 0 && judge < open && judge < status
    }
    check("invite landing: group answer judged before writes") {
        val seg = segment(
            "private fun answerGroupInvite(",
            "private fun wearItem(",
        )
        val post = seg.indexOf("rc.answerOfflineGroupInvite(")
        val judge = seg.indexOf("inviteAnswerLandingStands(")
        val clear = seg.indexOf(
            "groupInviteAnswering = groupInviteAnswering -",
        )
        post >= 0 && judge in (post + 1) until clear &&
            seg.contains("regionConnect === rc") &&
            seg.contains("sessionId in groupInviteAnswering")
    }
    check("invite landing: group mark and save after judge") {
        val seg = segment(
            "private fun answerGroupInvite(",
            "private fun wearItem(",
        )
        val judge = seg.indexOf("inviteAnswerLandingStands(")
        val mark = seg.indexOf(
            "groupInviteLog = groupInviteLog.markAnswered(",
        )
        val save = seg.indexOf("saveGroupInviteLogExternal(")
        judge >= 0 && judge < mark && judge < save
    }
    check("invite landing: fresh login clears both in-flight sets") {
        activity.contains("groupInviteAnswering = emptySet()") &&
            activity.contains("chatInviteAccepting = emptySet()")
    }
    check("invite landing: search replies judged by queryId") {
        activity.split("reply.queryId == pending.queryId").size > 5
    }
}
