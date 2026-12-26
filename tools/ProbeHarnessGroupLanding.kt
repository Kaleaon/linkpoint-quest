package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 913 (M6 step 859)
 * lives in its own file, like sections
 * 332-912. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 858's candidate verified —
 * the connect's group callbacks (chat-session
 * invite / start reply / event reply /
 * force-close, group invite, leave / joined /
 * member-ejected / invite responses) judged
 * nothing. A fresh login restores its own
 * group and group-invite logs, empties the
 * chat-invite log, and clears the leave /
 * eject in flight, but only launches the old
 * connect's logout, which waits up to 5 s
 * for the LogoutReply with the old circuit
 * still collecting. Inside that window the
 * old login's group traffic appended invites
 * to the new logs and persisted them under
 * the new agent, rewrote and persisted its
 * group log, cleared its typing, asked for
 * an invited group's profile, and — worst —
 * an event reply could rejoin a group chat
 * through the NEW connect. The leave /
 * joined / ejected replies were matched
 * against an in-flight id only, so a reply
 * could also consume a same-group action
 * the new login had just started, and an
 * invite response was stashed for the new
 * login's tick to apply.
 * Fix: the same connectCallbackLandingStands
 * judge as steps 856-858, at callback entry
 * before any side effect; a stale callback
 * drops whole. The callbacks' only UI post
 * is a renderStatus re-read, so no landing
 * re-judge is owed. Shell-owned, no SEAM.
 * Docs: docs/M6-GROUP-LANDING.md.
 */
internal fun groupLandingChecks(seed: File) {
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
    val chatInvite = segment(
        "onChatSessionInvite = chatInviteFeed@",
        "onChatSessionStartReply = chatStartFeed@",
    )
    val chatStart = segment(
        "onChatSessionStartReply = chatStartFeed@",
        "onChatSessionEventReply = chatEventFeed@",
    )
    val chatEvent = segment(
        "onChatSessionEventReply = chatEventFeed@",
        "onForceCloseChatSession = forceCloseFeed@",
    )
    val forceClose = segment(
        "onForceCloseChatSession = forceCloseFeed@",
        "onCoarseLocations = coarseFeed@",
    )
    val groupInvite = segment(
        "onGroupInvite = groupInviteFeed@",
        "onOnlineStatus = onlineFeed@",
    )
    val leave = segment(
        "onLeaveGroupReply = leaveGroupFeed@",
        "onGroupJoined = groupJoinedFeed@",
    )
    val joined = segment(
        "onGroupJoined = groupJoinedFeed@",
        "onGroupMemberEjected = memberEjectedFeed@",
    )
    val ejected = segment(
        "onGroupMemberEjected = memberEjectedFeed@",
        "onInviteGroupResponse = inviteResponseFeed@",
    )
    val inviteResponse = segment(
        "onInviteGroupResponse = inviteResponseFeed@",
        "onScriptDialog =",
    )
    val feeds = listOf(
        chatInvite, chatStart, chatEvent, forceClose,
        groupInvite, leave, joined, ejected,
        inviteResponse,
    )
    fun judgeBefore(seg: String, effect: String): Boolean {
        val judge = seg.indexOf(
            "connectCallbackLandingStands(",
        )
        val at = seg.indexOf(effect)
        return judge >= 0 && at > judge
    }

    // --- 913. M6, group landing, step 859
    // (docs/M6-GROUP-LANDING.md).
    check("group landing: all nine callbacks present") {
        feeds.all { it.isNotEmpty() }
    }
    check("group landing: all nine judged at entry") {
        feeds.all { seg ->
            seg.contains(
                "connectCallbackLandingStands(",
            ) && seg.contains("loginGeneration,") &&
                seg.contains("loginInventoryGeneration,") &&
                seg.contains("result.agentId,")
        }
    }
    check("group landing: entry judge before effect") {
        listOf(
            chatInvite to "chatInviteLog = chatInviteLog.appended",
            chatStart to
                "groupLog = groupLog.appliedChatSessionStartReply",
            chatEvent to "val rejoinGroup =",
            forceClose to
                "groupLog = groupLog.forceClosedChatSession",
            groupInvite to
                "groupInviteLog = groupInviteLog.appendIncoming",
            leave to "val leftId = leavingGroupId",
            joined to "val joiningId = joiningGroupId",
            ejected to "val ejecting = ejectingMember",
            inviteResponse to "groupInviteResponse = reply",
        ).all { (seg, effect) -> judgeBefore(seg, effect) }
    }
    check("group landing: judge before persist") {
        judgeBefore(chatStart, "saveGroupLogExternal(") &&
            judgeBefore(forceClose, "saveGroupLogExternal(") &&
            judgeBefore(groupInvite, "saveGroupInviteLogExternal(") &&
            judgeBefore(leave, "saveGroupLogExternal(")
    }
    check("group landing: stale entry drops whole") {
        chatInvite.contains("return@chatInviteFeed") &&
            chatStart.contains("return@chatStartFeed") &&
            chatEvent.contains("return@chatEventFeed") &&
            forceClose.contains("return@forceCloseFeed") &&
            groupInvite.contains("return@groupInviteFeed") &&
            leave.contains("return@leaveGroupFeed") &&
            joined.contains("return@groupJoinedFeed") &&
            ejected.contains("return@memberEjectedFeed") &&
            inviteResponse.contains("return@inviteResponseFeed")
    }
    check("group landing: judge before rejoin send") {
        judgeBefore(chatEvent, "regionConnect?.openGroupChat(") &&
            judgeBefore(chatEvent, "groupLog = groupLog.rejoiningChatSession")
    }
    check("group landing: judge before typing + profile ask") {
        judgeBefore(forceClose, "typing = typing.clearFor") &&
            judgeBefore(groupInvite, "requestGroupProfileFor(")
    }
    check("group landing: judge before membership writes") {
        judgeBefore(leave, "groupMembership = groupMembership.withoutGroup") &&
            judgeBefore(ejected, "groupMembers = groupMembers.withoutMember")
    }
    check("group landing: judge before status post") {
        feeds.filter { it !== inviteResponse }.all { seg ->
            judgeBefore(seg, "runOnUiThread {") &&
                seg.contains(
                    "runOnUiThread { renderStatus() }",
                )
        }
    }
    check("group landing: one judge, predicate stands") {
        feeds.all { seg ->
            seg.split("connectCallbackLandingStands(")
                .size == 2
        } && activity.contains(
            "import app.linkpoint.quest.xr." +
                "connectCallbackLandingStands",
        ) && File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/" +
                "xr/VrLoginPrefill.kt",
        ).readText().let { prefill ->
            prefill.contains(
                "fun connectCallbackLandingStands(",
            ) && prefill.contains("M6-GROUP-LANDING")
        }
    }
}
