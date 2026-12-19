package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.AttachmentTap
import app.linkpoint.quest.xr.GroupInviteEntry
import app.linkpoint.quest.xr.GroupInvitePanelMode
import app.linkpoint.quest.xr.GroupInvitePanelState
import app.linkpoint.quest.xr.GroupInviteSend
import app.linkpoint.quest.xr.GroupLine
import app.linkpoint.quest.xr.GroupMemberRow
import app.linkpoint.quest.xr.GroupMembersPanelMode
import app.linkpoint.quest.xr.GroupMembersPanelState
import app.linkpoint.quest.xr.GroupNoticeEntry
import app.linkpoint.quest.xr.GroupNoticeSendPanelState
import app.linkpoint.quest.xr.GroupNoticesPanelMode
import app.linkpoint.quest.xr.GroupNoticesPanelState
import app.linkpoint.quest.xr.GroupPanelMode
import app.linkpoint.quest.xr.GroupPanelState
import app.linkpoint.quest.xr.GroupRoleRow
import app.linkpoint.quest.xr.GroupRolesPanelMode
import app.linkpoint.quest.xr.GroupRolesPanelState
import app.linkpoint.quest.xr.GroupSearchRow
import app.linkpoint.quest.xr.GroupSession
import app.linkpoint.quest.xr.GroupTitlePanelState
import app.linkpoint.quest.xr.InventoryDeleteTap
import app.linkpoint.quest.xr.InventoryLinkTap
import app.linkpoint.quest.xr.InventoryMoveTap
import app.linkpoint.quest.xr.InventoryOfferEntry
import app.linkpoint.quest.xr.InventoryRenameTap
import app.linkpoint.quest.xr.NoticeAttachment
import app.linkpoint.quest.xr.NoticeAttachmentSend
import app.linkpoint.quest.xr.OfferSend
import app.linkpoint.quest.xr.VrGroupInviteLog
import app.linkpoint.quest.xr.VrGroupLog
import app.linkpoint.quest.xr.VrOfferLog
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 575 (M6 step 521)
 * lives in its own file, like sections
 * 332-574. UNVERIFIED-ON-DEVICE.
 *
 * The group / inventory panel survey
 * named next found the earlier words
 * still printing names: the invite /
 * notice / offer entries their sender,
 * the member / role / search rows their
 * names and titles, the panel states
 * their group name (the group panel its
 * sessions, lines and status whole, the
 * invite panel its group-name map), and
 * the group line its sender. Beside
 * them the invite / offer / group logs,
 * the group session, the notice
 * attachment and its tap, the three
 * answer sends and the four inventory
 * Refused words carried no override at
 * all. All now stand redacted; the
 * fields still carry the real values.
 * No check claims a group or inventory
 * action ran on a headset. Docs:
 * docs/M6-GROUP-INVENTORY-PANEL-SECRET-TOSTRING.md.
 */
internal fun groupInventoryPanelSecretToStringChecks(
    seed: File,
) {
    // --- 575. M6, group / inventory panel
    // secret toString, step 521 (docs/
    // M6-GROUP-INVENTORY-PANEL-SECRET-TOSTRING.md).
    val secret = "Secret521"
    val gid = UUID(0L, 521L)
    val invite = GroupInviteEntry(
        gid, gid, "$secret Inviter", "$secret text",
        0, null, gid, false,
    )
    val inviteLog = VrGroupInviteLog(
        mapOf(gid to invite), gid,
    )
    val inviteSend = GroupInviteSend(invite, true)
    val invitePanel = GroupInvitePanelState(
        GroupInvitePanelMode.LIST,
        groupNames = mapOf(gid to "$secret Group"),
    )
    check("invite words hide sender text and group names") {
        val words = listOf(
            invite, inviteLog, inviteSend, invitePanel,
        ).toString()
        !words.contains(secret) &&
            invite.toString()
                .contains("fromName=<redacted>") &&
            inviteLog.toString()
                .contains("entries=<redacted:1>") &&
            inviteLog.toString()
                .contains("totalUnanswered=1") &&
            inviteSend.toString().contains("accept=true") &&
            invitePanel.toString()
                .contains("groupNames=<redacted:1>") &&
            invite.fromName == "$secret Inviter" &&
            inviteLog.entries.size == 1 &&
            invitePanel.groupNames[gid] == "$secret Group"
    }
    val notice = GroupNoticeEntry(
        gid, gid, 521L, "$secret Sender",
        "$secret subject", "$secret body",
        true, 1, "$secret gift",
    )
    val noticePanel = GroupNoticesPanelState(
        GroupNoticesPanelMode.LIST,
        groupName = "$secret Group",
    )
    val sendPanel = GroupNoticeSendPanelState(
        groupName = "$secret Group",
        attachmentName = "$secret gift",
    )
    val attachment = NoticeAttachment(gid, "$secret gift")
    val attachTap = AttachmentTap.Item(gid, "$secret gift")
    val attachSend = NoticeAttachmentSend(notice, true, gid)
    check("notice words hide sender group and attachment") {
        val words = listOf(
            notice, noticePanel, sendPanel,
            attachment, attachTap, attachSend,
        ).toString()
        !words.contains(secret) &&
            notice.toString()
                .contains("attachmentName=<redacted>") &&
            attachment.toString() ==
            "NoticeAttachment(itemId=$gid, " +
            "itemName=<redacted>)" &&
            attachTap.toString() ==
            "Item(itemId=$gid, itemName=<redacted>)" &&
            attachSend.toString().contains("accept=true") &&
            notice.fromName == "$secret Sender" &&
            attachment.itemName == "$secret gift"
    }
    val member = GroupMemberRow(gid, "$secret Member", true)
    val membersPanel = GroupMembersPanelState(
        GroupMembersPanelMode.LIST,
        groupName = "$secret Group",
        rolesForName = "$secret Member",
    )
    val role = GroupRoleRow(
        gid, "$secret Role", "$secret Title",
    )
    val rolesPanel = GroupRolesPanelState(
        GroupRolesPanelMode.LIST,
        groupName = "$secret Group",
    )
    val titlePanel = GroupTitlePanelState("$secret Group")
    val searchRow = GroupSearchRow(gid, "$secret Group", 3)
    check("member role title search words hide names") {
        val words = listOf(
            member, membersPanel, role, rolesPanel,
            titlePanel, searchRow,
        ).toString()
        !words.contains(secret) &&
            member.toString()
                .contains("displayName=<redacted>") &&
            membersPanel.toString()
                .contains("rolesForName=<redacted>") &&
            role.toString().contains("name=<redacted>") &&
            role.toString().contains("title=<redacted>") &&
            searchRow.toString()
                .contains("memberCount=3") &&
            member.displayName == "$secret Member" &&
            role.name == "$secret Role" &&
            searchRow.displayName == "$secret Group"
    }
    val line = GroupLine("$secret Speaker", "$secret line", false)
    val session = GroupSession(
        gid, gid, "$secret Group", listOf(line), 1,
    )
    val groupLog = VrGroupLog(mapOf(gid to session), gid)
    val groupPanel = GroupPanelState(
        GroupPanelMode.SESSION,
        sessions = listOf(session),
        groupName = "$secret Group",
        lines = listOf(line),
        status = "$secret status",
    )
    check("group chat words hide speaker group lines status") {
        val words = listOf(
            line, session, groupLog, groupPanel,
        ).toString()
        !words.contains(secret) &&
            line.toString()
                .contains("senderName=<redacted>") &&
            session.toString()
                .contains("lines=<redacted:1>") &&
            session.toString().contains("unread=1") &&
            groupLog.toString()
                .contains("sessions=<redacted:1>") &&
            groupLog.toString().contains("totalUnread=1") &&
            groupPanel.toString()
                .contains("sessions=<redacted:1>") &&
            groupPanel.toString()
                .contains("status=<redacted>") &&
            line.senderName == "$secret Speaker" &&
            session.groupName == "$secret Group" &&
            groupPanel.status == "$secret status"
    }
    val offer = InventoryOfferEntry(
        gid, gid, "$secret Giver", "$secret item",
        1, gid, false, ByteArray(2),
    )
    val offerLog = VrOfferLog(mapOf(gid to offer), gid)
    val offerSend = OfferSend(offer, false)
    check("offer words hide giver and item") {
        val words = listOf(offer, offerLog, offerSend)
            .toString()
        !words.contains(secret) &&
            offer.toString()
                .contains("fromName=<redacted>") &&
            offerLog.toString()
                .contains("entries=<redacted:1>") &&
            offerLog.toString()
                .contains("totalUnanswered=1") &&
            offerSend.toString().contains("accept=false") &&
            offer.fromName == "$secret Giver" &&
            offerLog.entries.size == 1
    }
    val deleteRefused =
        InventoryDeleteTap.Refused("$secret reason")
    val refused = listOf(
        deleteRefused,
        InventoryLinkTap.Refused("$secret reason"),
        InventoryMoveTap.Refused("$secret reason"),
        InventoryRenameTap.Refused("$secret reason"),
    )
    check("inventory refused words hide the reason") {
        !refused.toString().contains(secret) &&
            refused.all {
                it.toString() == "Refused(reason=<redacted>)"
            } &&
            deleteRefused.reason == "$secret reason"
    }
    check("a list of the words hides every value") {
        val word = listOf(
            invite, inviteLog, inviteSend, invitePanel,
            notice, noticePanel, sendPanel, attachment,
            attachTap, attachSend, member, membersPanel,
            role, rolesPanel, titlePanel, searchRow,
            line, session, groupLog, groupPanel,
            offer, offerLog, offerSend,
        ).toString() + refused.toString()
        !word.contains(secret)
    }
    check("all twenty-seven words are overridden") {
        val xr = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        fun overrides(path: String): Int =
            File(seed, path).readText()
                .split("override fun toString").size - 1
        // Fourteen new overrides this step
        // (invite log / send, notice
        // attachment + tap, search row,
        // session, group log, offer log /
        // send, notice-attachment send, the
        // four Refused words); thirteen
        // earlier words tightened in place.
        overrides(xr + "VrGroupInvite.kt") == 3 &&
            overrides(xr + "VrGroupSession.kt") == 4 &&
            overrides(xr + "VrInventoryOffer.kt") == 3 &&
            overrides(
                xr + "VrGroupNoticeAttachment.kt",
            ) == 2 &&
            overrides(xr + "VrGroupSearchPanel.kt") == 2 &&
            overrides(xr + "VrNoticeAttachment.kt") == 1 &&
            overrides(xr + "VrInventoryDelete.kt") == 1 &&
            overrides(xr + "VrInventoryLink.kt") == 1 &&
            overrides(xr + "VrInventoryMove.kt") == 2 &&
            overrides(xr + "VrInventoryRename.kt") == 1
    }
}
