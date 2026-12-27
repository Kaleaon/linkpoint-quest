package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 933 (M6 step 879)
 * lives in its own file, like sections
 * 332-932. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 878's candidate — the same
 * transient family in remaining log-detail
 * switches beyond these (offer / group-
 * invite / chat-invite detail-gone
 * fallbacks and arms across row switch in
 * place), for state judging neither
 * identity nor generation. Already stood,
 * now pinned: offer / group-invite fresh
 * open, row open and BACKs mirror their
 * clear sets, answers judge entry identity
 * and answered state, the list filter
 * standing across a detail visit is
 * intentional, the offer status standing
 * across panel close is step 115's rule;
 * chat-invite row switch disarms, ACCEPT
 * re-arms rather than confirming another,
 * the arm standing across BACK (ACCEPT?
 * on the group list, reopen selects it)
 * is intentional, dismiss / quick-dismiss
 * / panel close / fresh login clear arm
 * and selection by identity, export
 * landings judge generation. The real
 * set: offer and group-invite detail-gone
 * render fallbacks cleared only the
 * detail/message filter, leaving the
 * detail id + status standing so list
 * taps dispatched to the detail layout
 * (offer reachable when a mute drops the
 * sender's offers under the open detail);
 * the detail-filter keyboard DONE applied
 * its query and status to a gone entry;
 * the chat-invite arm stood across a page
 * change, so ACCEPT confirmed an unseen
 * invitation; dismiss and accept landing
 * moved the selection to the latest
 * without the page following, and the
 * accept landing (and the group-invite
 * offline landing) wrote selection/status
 * over a row/detail switch made during
 * the POST; a chat arm naming a gone
 * entry stood in render.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-LOG-DETAIL-ARMS.md.
 */
internal fun logDetailArmsChecks(seed: File) {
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

    // --- 933. M6, log-detail arms, step 879
    // (docs/M6-LOG-DETAIL-ARMS.md).
    check("log-detail arms: doc referenced") {
        activity.contains("M6-LOG-DETAIL-ARMS")
    }
    check("log-detail arms: offer gone clears id+status") {
        block("Step 879 — id and status go\n                // with the query, the friend", 600).let {
            it.contains("offerSessionId = null") &&
                it.contains("clearOfferDetailFilter()") &&
                it.contains("offerStatus = \"\"")
        }
    }
    check("log-detail arms: group-invite gone clears id+status") {
        block("Step 879 — id and status\n                    // go with the query, the", 600).let {
            it.contains("groupInviteSessionId = null") &&
                it.contains("clearGroupInviteMessageFilter()") &&
                it.contains("groupInviteStatus = \"\"")
        }
    }
    check("log-detail arms: offer DONE judges gone entry") {
        block("Step 879 — an offer that left", 700).let {
            it.contains("offerSessionId != null && openOffer == null") &&
                it.contains("offerSessionId = null") &&
                it.contains("clearOfferDetailFilter()")
        }
    }
    check("log-detail arms: group DONE judges gone entry") {
        block("Step 879 — an invitation that", 700).let {
            it.contains("groupInviteSessionId != null && openInvite == null") &&
                it.contains("groupInviteSessionId = null") &&
                it.contains("clearGroupInviteMessageFilter()")
        }
    }
    check("log-detail arms: chat page change disarms") {
        block("Step 879 — a page change", 1600).let {
            it.contains("chatSessionInvitePageUp") &&
                it.contains("chatSessionInvitePageDown") &&
                count("chatInviteArmedSessionId = null") >= 8 &&
                it.contains("chatInviteListStatus = \"\"")
        }
    }
    check("log-detail arms: chat dead arm dies in render") {
        block("Step 879 — an arm naming an", 600).let {
            it.contains("chatInviteLog.entry(chatInviteArmedSessionId!!) == null") &&
                it.contains("chatInviteArmedSessionId = null")
        }
    }
    check("log-detail arms: dismiss page follows selection") {
        block("Step 879 — the page follows the", 800).let {
            it.contains("index / CHAT_SESSION_INVITE_PANEL_VISIBLE") &&
                it.contains("chatInviteListStatus = \"CHAT INVITE DISMISSED\"")
        }
    }
    check("log-detail arms: chat landing judges selection") {
        block("Step 879 — the landing judges", 1800).let {
            it.contains("chatInviteSelectedSessionId == selected.sessionId") &&
                it.contains("if (stillSelected)") &&
                it.contains("index / CHAT_SESSION_INVITE_PANEL_VISIBLE")
        }
    }
    check("log-detail arms: group landing judges view, pins stand") {
        block("Step 879 — the landing status", 1200).let {
            it.contains("val statusStands = groupInviteOpen") &&
                it.contains("groupInviteSessionId == sessionId")
        } && block("Selecting a different invitation", 400)
            .contains("chatInviteArmedSessionId = null") &&
            activity.contains("chatInviteArmedSessionId != selected.sessionId")
    }
    conversationArmsChecks(seed)
}
