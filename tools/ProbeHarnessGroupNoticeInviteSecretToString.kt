package app.linkpoint.quest.tools

import app.linkpoint.core.model.GroupNoticeSummary
import app.linkpoint.quest.xr.GroupInviteAnswerState
import app.linkpoint.quest.xr.GroupInviteEntry
import app.linkpoint.quest.xr.GroupInvitePanelMode
import app.linkpoint.quest.xr.GroupInvitePanelState
import app.linkpoint.quest.xr.GroupInviteReply
import app.linkpoint.quest.xr.GroupInviteRolePending
import app.linkpoint.quest.xr.GroupInviteSearch
import app.linkpoint.quest.xr.GroupInviteSend
import app.linkpoint.quest.xr.GroupNoticeEntry
import app.linkpoint.quest.xr.GroupNoticeSendPanelState
import app.linkpoint.quest.xr.GroupNoticesPanelMode
import app.linkpoint.quest.xr.GroupNoticesPanelState
import app.linkpoint.quest.xr.NoticeAttachmentSend
import app.linkpoint.quest.xr.VrGroupInviteLog
import app.linkpoint.quest.xr.VrGroupNotices
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 561 (M6 step 507)
 * lives in its own file, like sections
 * 332-560. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-506 redacted the login,
 * capture, keyboard, conversation,
 * stored-log, script-dialog, friendship,
 * teleport and offer types, but the
 * group notice and group invite types
 * still exposed their text: the notice
 * entry printed subject and body, the
 * store printed trunk summaries with
 * their subjects, the invite entry its
 * message, the three panel states a
 * status plus typed filter queries (the
 * composer its unsent draft), and the
 * invite search / reply / role-pending
 * types the typed name. All now stand
 * redacted; the fields still carry the
 * real values to the panels and the
 * wire. No check claims a notice or an
 * invitation was read on a headset.
 * Docs:
 * docs/M6-GROUP-NOTICE-INVITE-SECRET-TOSTRING.md.
 */
internal fun groupNoticeInviteSecretToStringChecks(seed: File) {
    // --- 561. M6, group notice / invite
    // secret toString, step 507
    // (docs/M6-GROUP-NOTICE-INVITE-SECRET-TOSTRING.md).
    val groupId = UUID(0L, 61L)
    val noticeId = UUID(0L, 62L)
    val notice = GroupNoticeEntry(
        groupId = groupId,
        noticeId = noticeId,
        timestampSec = 1765000000L,
        fromName = "Pyn",
        subject = "notice-subject-secret",
        body = "notice-body-secret",
        hasAttachment = true,
        attachmentAssetType = 6,
        attachmentName = "gift",
    )
    check("notice entry word hides subject and body") {
        !notice.toString().contains("secret")
    }
    check("notice entry word stands redacted, ids stay") {
        notice.toString() ==
            "GroupNoticeEntry(groupId=$groupId, " +
            "noticeId=$noticeId, " +
            "timestampSec=1765000000, fromName=<redacted>, " +
            "subject=<redacted>, body=<redacted>, " +
            "hasAttachment=true, " +
            "attachmentAssetType=6, " +
            "attachmentName=<redacted>)"
    }
    check("notice entry fields still carry the values") {
        notice.subject == "notice-subject-secret" &&
            notice.body == "notice-body-secret" &&
            notice.hasBody &&
            notice.rowLine().contains("secret")
    }
    check("the notice store word hides every subject") {
        val store = VrGroupNotices(
            lists = mapOf(
                groupId to listOf(
                    GroupNoticeSummary(
                        groupId, noticeId, 1765000000L,
                        "Pyn", "summary-secret", true, 6,
                    ),
                ),
            ),
            full = mapOf(noticeId to notice),
            latest = notice,
            answeredAttachments = mapOf(noticeId to true),
        )
        val word = store.toString()
        !word.contains("secret") &&
            word.contains("lists=<redacted:1>") &&
            word.contains("full=<redacted:1>") &&
            !NoticeAttachmentSend(notice, true, groupId)
                .toString().contains("secret")
    }
    val noticesState = GroupNoticesPanelState(
        mode = GroupNoticesPanelMode.NOTICE,
        notices = listOf(notice),
        notice = notice,
        groupName = "Furries",
        page = 1,
        pageCount = 2,
        status = "FILTER: notice-filter-secret",
        statusError = true,
        attachmentAnswer = false,
        filterQuery = "notice-filter-secret",
        listedCount = 1,
        totalCount = 3,
        bodyFilterQuery = "notice-body-filter-secret",
        bodyPage = 2,
    )
    check("notices panel word hides status and queries") {
        val word = noticesState.toString()
        !word.contains("secret") &&
            word.contains("notices=<redacted:1>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("bodyFilterQuery=<redacted>") &&
            word.contains("totalCount=3") &&
            word.contains("bodyPage=2")
    }
    check("notices panel fields still carry the values") {
        noticesState.filterQuery ==
            "notice-filter-secret" &&
            noticesState.bodyFilterQuery ==
            "notice-body-filter-secret" &&
            noticesState.notice === notice
    }
    val composer = GroupNoticeSendPanelState(
        subject = "draft-subject-secret",
        subjectCursor = 4,
        body = "draft-body-secret",
        bodyCursor = 5,
        groupName = "Furries",
        attachmentName = "gift",
        status = "NEEDS: draft-secret",
        statusError = true,
        previewFilterQuery = "preview-secret",
        previewPage = 1,
    )
    check("composer word hides draft, status and query") {
        val word = composer.toString()
        !word.contains("secret") &&
            word.contains("subject=<redacted>") &&
            word.contains("body=<redacted>") &&
            word.contains("status=<redacted>") &&
            word.contains("previewFilterQuery=<redacted>") &&
            word.contains("subjectCursor=4") &&
            word.contains("previewPage=1")
    }
    check("composer fields still carry the draft") {
        composer.subject == "draft-subject-secret" &&
            composer.body == "draft-body-secret" &&
            composer.previewFilterQuery ==
            "preview-secret"
    }
    val sessionId = UUID(0L, 63L)
    val roleId = UUID(0L, 64L)
    val invite = GroupInviteEntry(
        sessionId = sessionId,
        groupId = groupId,
        fromName = "Pyn",
        text = "invite-text-secret",
        fee = 300,
        roleId = roleId,
        transactionId = sessionId,
        offline = false,
        answer = GroupInviteAnswerState.PENDING,
        atEpochMs = 4321L,
    )
    check("invite entry word hides the invitation text") {
        !invite.toString().contains("secret")
    }
    check("invite entry word stands redacted, ids stay") {
        invite.toString() ==
            "GroupInviteEntry(sessionId=$sessionId, " +
            "groupId=$groupId, fromName=<redacted>, " +
            "text=<redacted>, fee=300, " +
            "roleId=$roleId, " +
            "transactionId=$sessionId, " +
            "offline=false, answer=PENDING, " +
            "atEpochMs=4321)"
    }
    check("invite entry fields still carry the values") {
        invite.text == "invite-text-secret" &&
            invite.describe() ==
            "Pyn: invite-text-secret" &&
            invite.feeLine() == "L$ 300"
    }
    check("the invite log and send words hide the text") {
        val logWord = VrGroupInviteLog(
            mapOf(sessionId to invite), sessionId,
        ).toString()
        !logWord.contains("secret") &&
            logWord.contains("<redacted:") &&
            !GroupInviteSend(invite, accept = true)
                .toString().contains("secret")
    }
    val inviteState = GroupInvitePanelState(
        mode = GroupInvitePanelMode.INVITE,
        invites = listOf(invite),
        invite = invite,
        groupNames = mapOf(groupId to "Furries"),
        answering = true,
        status = "FILTER: invite-filter-secret",
        statusError = true,
        filterQuery = "invite-filter-secret",
        listedCount = 1,
        totalCount = 2,
        listPage = 1,
        listPageCount = 2,
        messageFilterQuery = "invite-message-secret",
        messagePage = 3,
    )
    check("invite panel word hides status and queries") {
        val word = inviteState.toString()
        !word.contains("secret") &&
            word.contains("invites=<redacted:1>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains(
                "messageFilterQuery=<redacted>",
            ) &&
            word.contains("totalCount=2") &&
            word.contains("messagePage=3")
    }
    check("invite panel fields still carry the values") {
        inviteState.filterQuery ==
            "invite-filter-secret" &&
            inviteState.messageFilterQuery ==
            "invite-message-secret" &&
            inviteState.invite === invite
    }
    check("search, reply and pending hide the typed name") {
        val queryId = UUID(0L, 65L)
        val inviteeId = UUID(0L, 66L)
        val search = GroupInviteSearch(
            queryId, groupId, "typed-secret", 99L,
        )
        val reply = GroupInviteReply(
            groupId, "typed-secret", inviteeId,
        )
        val pending = GroupInviteRolePending(
            groupId, inviteeId, "typed-secret",
        )
        !search.toString().contains("secret") &&
            search.toString()
                .contains("name=<redacted>") &&
            search.name == "typed-secret" &&
            !reply.toString().contains("secret") &&
            reply.matchId == inviteeId &&
            !pending.toString().contains("secret") &&
            pending.inviteeName == "typed-secret"
    }
    check("a list of notice and invite states hides text") {
        !listOf(
            notice, noticesState, composer,
            invite, inviteState,
        ).toString().contains("secret")
    }
    check("all nine words are overridden in source") {
        val xr = "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/"
        fun overrides(file: String): Int =
            File(seed, xr + file).readText()
                .split("override fun toString").size - 1
        overrides("VrGroupNotices.kt") == 2 &&
            overrides("VrGroupNoticesPanel.kt") == 1 &&
            overrides("VrGroupNoticeSendPanel.kt") == 1 &&
            overrides("VrGroupInvite.kt") == 3 &&
            overrides("VrGroupInvitePanel.kt") == 1 &&
            overrides("VrGroupInviteSend.kt") == 2 &&
            overrides("VrGroupInviteRole.kt") == 1
    }
}
