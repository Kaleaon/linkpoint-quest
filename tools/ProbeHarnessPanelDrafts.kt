package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.VrConversationDrafts
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 927 (M6 step 873)
 * lives in its own file, like sections
 * 332-926. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 872's candidate — the same
 * transient family across panel close and
 * the radar switch. Already stood, now
 * pinned: lure/request arms disarm on
 * every radar close and chat switch, the
 * objects filter/page and area search
 * clear with their views, the radar
 * filter stands across a RANGE flip, the
 * objects status stands across a panel
 * close (step 115), chat/IM/group drafts
 * stand across a panel close. The real
 * set: the IM and group composers each
 * held ONE ownerless draft, so text typed
 * for one correspondent stood in the next
 * thread's composer and SEND delivered it
 * there; closeChatPanel never closed the
 * radar's sound sub-view (Exit VR cleared
 * it again by hand, the radar reopening
 * after it did not); radar/sound status
 * error flags stood after their lines
 * blanked. Shell-owned, no SEAM.
 * Docs: docs/M6-PANEL-DRAFTS.md.
 */
internal fun panelDraftsChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    val panelClose = activity
        .substringAfter("private fun closeChatPanel() {")
        .substringBefore("private fun onChatToggle()")
    val radarClose = activity
        .substringAfter("private fun closeRadarPanel() {")
        .substringBefore("private fun onMediaFieldFocus")
    val a = UUID.randomUUID()
    val b = UUID.randomUUID()

    // --- 927. M6, panel drafts, step 873
    // (docs/M6-PANEL-DRAFTS.md).
    check("panel drafts: doc referenced") {
        activity.contains("M6-PANEL-DRAFTS")
    }
    check("panel drafts: draft never crosses threads") {
        val typed = VrConversationDrafts.EMPTY
            .opened(a).edited("for a only", 3)
        val inB = typed.opened(b)
        inB.standingOwner == b &&
            inB.standing.isBlank &&
            inB.opened(a).standing.text == "for a only" &&
            inB.opened(a).standing.cursor == 3
    }
    check("panel drafts: reopen and blank leave no stash") {
        val typed = VrConversationDrafts.EMPTY
            .opened(a).edited("still mine", 2)
        typed.opened(a) === typed &&
            VrConversationDrafts.EMPTY.opened(a)
                .opened(b).stashed.isEmpty() &&
            typed.sent().standing.isBlank &&
            typed.sent().opened(b).opened(a)
                .standing.isBlank
    }
    check("panel drafts: text redacted in toString") {
        val typed = VrConversationDrafts.EMPTY
            .opened(a).edited("secret words", 1)
            .opened(b)
        !typed.toString().contains("secret") &&
            !typed.standing.toString()
                .contains("secret")
    }
    check("panel drafts: every IM open keys the draft") {
        listOf(
            "imDrafts = imDrafts.opened(row.id)",
            "imDrafts = imDrafts.opened(thread.peerId)",
            "imDrafts = imDrafts.opened(row.agentId)",
            "groupDrafts.opened(session.sessionId)",
        ).all { activity.contains(it) } &&
            !activity.contains("private var imDraft:") &&
            !activity.contains("private var groupDraft:")
    }
    check("panel drafts: send and teardown use the model") {
        activity.contains(
            "imDrafts.standing.text",
        ) && activity.contains(
            "groupDrafts.standing.text",
        ) && activity.contains("imDrafts = imDrafts.sent()") &&
            activity.contains(
                "groupDrafts = groupDrafts.sent()",
            ) && activity.split(
                "imDrafts = VrConversationDrafts.EMPTY",
            ).size == 3 && activity.split(
                "groupDrafts = VrConversationDrafts.EMPTY",
            ).size == 3
    }
    check("panel drafts: drafts stand across panel close") {
        !panelClose.contains("imDrafts") &&
            !panelClose.contains("groupDrafts") &&
            !panelClose.contains("chatDraft")
    }
    check("panel drafts: panel close closes sound whole") {
        panelClose.contains(
            "soundOpen = false\n" +
                "        soundStatus = \"\"\n" +
                "        soundStatusError = false",
        ) && panelClose.contains(
            "radarStatus = \"\"\n" +
                "        radarStatusError = false",
        )
    }
    check("panel drafts: radar close and flip clear errors") {
        radarClose.contains("radarStatusError = false") &&
            radarClose.contains("soundStatusError = false") &&
            activity.contains(
                "RadarPanelHit.Range -> {",
            ) && activity.substringAfter(
                "RadarPanelHit.Range -> {",
            ).substringBefore("RadarPanelHit.Filter")
                .contains("radarStatusError = false")
    }
    check("panel drafts: arms and stands pinned") {
        listOf(
            "lureArmed = false",
            "requestArmed = false",
            "clearAreaSearch()",
            "objectsFilterQuery = \"\"",
        ).all { radarClose.contains(it) } &&
            !panelClose.contains("objectsStatus =") &&
            !activity.substringAfter(
                "RadarPanelHit.Range -> {",
            ).substringBefore("RadarPanelHit.Filter")
                .contains("clearRadarFilter()")
    }
}
