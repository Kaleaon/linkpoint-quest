package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.NoticeAttachment
import app.linkpoint.quest.xr.VrNoticeDrafts
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 928 (M6 step 874)
 * lives in its own file, like sections
 * 332-927. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 873's candidate — the same
 * transient family in the remaining
 * ownerless composers/status flags across
 * sub-view switches. Already stood, now
 * pinned: pay/group-pay drafts start empty
 * on the latch and clear on close/Exit
 * VR/login, the notice draft stands across
 * close/Exit VR, most status blankings
 * cleared their flag. The real set:
 * openProfile never disarmed the pay arm
 * (the PARTNER row opens in place, so an
 * armed gift stood over the partner); a
 * group leaving under its detail kept the
 * group-pay arm for the next group opened;
 * the notice composer held one ownerless
 * subject/body/attachment for whichever
 * group opened next; 18 chat/IM/group/
 * friend-list status blankings left their
 * error flag standing. Shell-owned, no
 * SEAM. Docs: docs/M6-TARGET-DRAFTS.md.
 */
internal fun targetDraftsChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    val openProfile = activity
        .substringAfter("private fun openProfile(peerId: UUID) {")
        .substringBefore("private fun refreshProfile()")
    val openNotices = activity
        .substringAfter(
            "private fun openGroupNotices(entry: MembershipEntry) {",
        )
        .substringBefore("private fun requestGroupNoticesFor")
    val a = UUID.randomUUID()
    val b = UUID.randomUUID()
    val item = NoticeAttachment(UUID.randomUUID(), "thing")

    // --- 928. M6, target drafts, step 874
    // (docs/M6-TARGET-DRAFTS.md).
    check("target drafts: doc referenced") {
        activity.contains("M6-TARGET-DRAFTS")
    }
    check("target drafts: notice never crosses groups") {
        val typed = VrNoticeDrafts.EMPTY.opened(a)
            .editedSubject("for a only", 3)
            .editedBody("body for a", 4)
            .withAttachment(item)
        val inB = typed.opened(b)
        inB.standingOwner == b &&
            inB.standing.isBlank &&
            inB.opened(a).standing.subject.text ==
                "for a only" &&
            inB.opened(a).standing.subject.cursor == 3 &&
            inB.opened(a).standing.body.text ==
                "body for a" &&
            inB.opened(a).standing.attachment == item
    }
    check("target drafts: stash discipline") {
        val typed = VrNoticeDrafts.EMPTY.opened(a)
            .editedSubject("still mine", 2)
        typed.opened(a) === typed &&
            VrNoticeDrafts.EMPTY.opened(a).opened(b)
                .stashed.isEmpty() &&
            typed.sent().standing.isBlank &&
            typed.sent().opened(b).opened(a)
                .standing.isBlank &&
            typed.opened(b).cleared(a).opened(a)
                .standing.isBlank &&
            typed.cleared(a).standing.isBlank &&
            typed.opened(b).cleared(b).opened(a)
                .standing.subject.text == "still mine"
    }
    check("target drafts: text redacted in toString") {
        val typed = VrNoticeDrafts.EMPTY.opened(a)
            .editedSubject("secret subject", 1)
            .editedBody("secret body", 1)
            .opened(b)
        !typed.toString().contains("secret") &&
            !typed.standing.toString().contains("secret")
    }
    check("target drafts: notices open keys the draft") {
        openNotices.contains(
            "noticeDrafts = noticeDrafts.opened(entry.id)",
        ) && openNotices.contains(
            "clearNoticePreviewFilter()",
        ) && activity.contains(
            "noticeDrafts = VrNoticeDrafts.EMPTY",
        ) && activity.contains(
            "noticeDrafts = noticeDrafts.cleared(leftId)",
        ) && !activity.contains(
            "private var noticeSubjectDraft: String = \"\"",
        )
    }
    check("target drafts: profile open disarms pay") {
        listOf(
            "payArmed = false",
            "payDraft = \"\"",
            "payMemoDraft = \"\"",
        ).all { openProfile.contains(it) }
    }
    check("target drafts: group switch disarms group pay") {
        activity.split("groupPayArmed = false").size >= 8 &&
            activity.contains(
                "groupPayArmed = false\n" +
                    "                    groupPayDraft = \"\"",
            ) && activity.contains(
                "membershipGroupId = row.id",
            )
    }
    check("target drafts: no blank status keeps its flag") {
        listOf(
            "chatStatus", "imStatus",
            "groupStatus", "friendListStatus",
        ).all { name ->
            val blank = Regex(
                "(?m)^([ ]*)$name = \"\"\\n" +
                    "(?![ ]*$name" + "Error = false)",
            )
            !blank.containsMatchIn(activity)
        }
    }
    check("target drafts: deliberate stands pinned") {
        // Notice drafts stand across panel close and
        // Exit VR (step 61): neither close names them.
        val panelClose = activity
            .substringAfter("private fun closeChatPanel() {")
            .substringBefore("private fun onChatToggle()")
        !panelClose.contains("noticeDrafts") &&
            !panelClose.contains("noticeSubjectDraft")
    }
    check("target drafts: latch and send clears pinned") {
        activity.contains("payArmed = true") &&
            activity.contains("groupPayArmed = true") &&
            activity.contains(
                "noticeComposeOpen = false\n" +
                    "        noticeSubjectDraft = \"\"",
            )
    }
}
