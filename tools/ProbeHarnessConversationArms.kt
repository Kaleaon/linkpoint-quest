package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.VrConversationDrafts
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 934 (M6 step 880)
 * lives in its own file, like sections
 * 332-933. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 879's candidate — the same
 * transient family in remaining conversation
 * switches (IM/group session detail-gone
 * fallbacks and composer arms/drafts across
 * row switch in place), for state judging
 * neither identity nor generation. Already
 * stood, now pinned: row switch opens keyed
 * drafts and resets page/filter/status,
 * BACKs/panel close/fresh login mirror their
 * clear sets, the leave arm judges its
 * group, mute-from-session closes whole,
 * muting a resident keeps their thread,
 * export/teleport landings judge identity.
 * The real set: a group session gone under
 * the open view (leave reply, force-close,
 * start refusal) left its id/pending/filter/
 * page standing so list taps dispatched to
 * the session layout, a seeded mute left
 * TAP LEAVE AGAIN over the list, the IM
 * fallback was the same shape; a temp id
 * answered with the real one stranded the
 * open id and its draft; composer drafts
 * outlived their conversation and keyboard
 * edits / typing re-sends kept serving a
 * gone session; log-filter DONE applied to
 * a gone conversation; start/event/force-
 * close/leave and chat-invite landings wrote
 * status over a switch; fresh IMS/GROUPS
 * open did not mirror the BACK set.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-CONVERSATION-ARMS.md.
 */
internal fun conversationArmsChecks(seed: File) {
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

    // --- 934. M6, conversation arms, step 880
    // (docs/M6-CONVERSATION-ARMS.md).
    check("conversation arms: doc referenced") {
        activity.contains("M6-CONVERSATION-ARMS")
    }
    check("conversation arms: group gone render clears set") {
        block("Step 880 — a session gone under the", 900).let {
            it.contains("groupSessionId = null") &&
                it.contains("groupLeave.clearPending()") &&
                it.contains("clearGroupLogFilter()") &&
                it.contains("groupStatus = \"\"")
        }
    }
    check("conversation arms: im gone render clears set") {
        block("Step 880 — the group rule for a", 700).let {
            it.contains("imPeer = null") &&
                it.contains("clearImLogFilter()") &&
                it.contains("imStatus = \"\"")
        }
    }
    check("conversation arms: filter DONEs judge gone") {
        block("Step 880: a thread gone under", 700).let {
            it.contains("imPeer != null && doneThread == null") &&
                it.contains("clearImLogFilter()")
        } && block("Step 880: a session gone under", 800).let {
            it.contains("groupSessionId != null && doneSession == null") &&
                it.contains("clearGroupLogFilter()")
        }
    }
    check("conversation arms: draft cleared and rekeyed") {
        val a = UUID.randomUUID()
        val b = UUID.randomUUID()
        val c = UUID.randomUUID()
        val drafts = VrConversationDrafts.EMPTY
            .opened(a).edited("for a", 5)
            .opened(b).edited("for b", 5)
        val cleared = drafts.cleared(b).cleared(a)
        val rekeyed = drafts.rekeyed(a, c)
        cleared.standing.isBlank &&
            cleared.opened(a).standing.isBlank &&
            rekeyed.opened(c).standing.text == "for a" &&
            rekeyed.opened(a).standing.isBlank &&
            count("dropGroupDrafts(") >= 5
    }
    check("conversation arms: gone paths close open session") {
        count("closeGroupSessionIfGone()") >= 5 &&
            block("Step 880: its draft", 500)
                .contains("groupDrafts.cleared(close.sessionId)") &&
            block("Step 880:\n                                            // drafts drop", 500)
                .contains("dropGroupDrafts(leftId)")
    }
    check("conversation arms: temp rekey follows open+draft") {
        block("Step 880: a temp id", 2200).let {
            it.contains("groupSessionId = reply.sessionId") &&
                it.contains("groupDrafts.rekeyed(") &&
                it.contains("groupDrafts.cleared(reply.sessionId)")
        }
    }
    check("conversation arms: landings judge view") {
        count("membershipGroupId == null ||") >= 4 &&
            block("Step 880: the group-list line lands", 500)
                .contains("if (groupSessionId == null)") &&
            block("Step 880:\n                                            // judged", 1600)
                .contains("membershipGroupId == leftId")
    }
    check("conversation arms: typing and edits judge gone") {
        block("Step 880: a conversation gone under the", 800).let {
            it.contains("groupLog.session(target.sessionId) != null") &&
                it.contains("typingSend = VrTypingSend.EMPTY")
        } && count("Step 880: a thread gone under") >= 1 &&
            activity.contains("Step 880: the IM rule for a")
    }
    check("conversation arms: fresh open mirrors BACK, pins") {
        block("Step 880: the fresh list mirrors", 600).let {
            it.contains("clearImLogFilter()") &&
                it.contains("imPage = 0")
        } && activity.contains("imDrafts = imDrafts.opened(thread.peerId)") &&
            activity.contains("groupDrafts =\n                        groupDrafts.opened(session.sessionId)") &&
            activity.contains("groupLeave.tap(open.groupId)")
    }
    chatArmsChecks(seed)
}
