package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 912 (M6 step 858)
 * lives in its own file, like sections
 * 332-911. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 857's candidate verified —
 * the connect's social callbacks (group
 * names / agent group data / group listing,
 * coarse locations, inventory + friendship
 * offers, friendship answer, online status,
 * friendship terminated, friend rights)
 * judged nothing. A fresh login restores
 * its own group / offer / friend logs,
 * replaces the friends list, and clears
 * membership, the coarse list, the notices
 * and the rights editor, but only launches
 * the old connect's logout, which waits up
 * to 5 s for the LogoutReply with the old
 * circuit still collecting. Inside that
 * window the old login's social traffic
 * renamed the new login's sessions,
 * replaced its membership (the agent-id
 * check on agent group data only stops a
 * different account), stood its coarse
 * radar, appended offers to the new logs
 * and persisted them under the new agent,
 * joined / removed friends, merged
 * presence and rights, stood its notices,
 * and asked the NEW connect for names.
 * Fix: the same connectCallbackLandingStands
 * judge as steps 856/857, at callback entry
 * before any side effect; a stale callback
 * drops whole. The callbacks' only UI post
 * is a renderStatus re-read, so no landing
 * re-judge is owed. Shell-owned, no SEAM.
 * Docs: docs/M6-SOCIAL-LANDING.md.
 */
internal fun socialLandingChecks(seed: File) {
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
    val names = segment(
        "onGroupNames = groupNamesFeed@",
        "onAgentGroupData = agentGroupFeed@",
    )
    val agentGroup = segment(
        "onAgentGroupData = agentGroupFeed@",
        "onGroupListing = groupListingFeed@",
    )
    val listing = segment(
        "onGroupListing = groupListingFeed@",
        "onChatSessionInvite = chatInviteFeed@",
    )
    val coarse = segment(
        "onCoarseLocations = coarseFeed@",
        "onInventoryOffer = offerFeed@",
    )
    val offer = segment(
        "onInventoryOffer = offerFeed@",
        "onFriendshipOffer = friendOfferFeed@",
    )
    val friendOffer = segment(
        "onFriendshipOffer = friendOfferFeed@",
        "onFriendshipAnswer = friendAnswerFeed@",
    )
    val answer = segment(
        "onFriendshipAnswer = friendAnswerFeed@",
        "onPeopleSearchResults =",
    )
    val online = segment(
        "onOnlineStatus = onlineFeed@",
        "onFriendshipTerminated = friendTerminatedFeed@",
    )
    val terminated = segment(
        "onFriendshipTerminated = friendTerminatedFeed@",
        "onFriendRightsChanged = friendRightsFeed@",
    )
    val rights = segment(
        "onFriendRightsChanged = friendRightsFeed@",
        "onLeaveGroupReply = leaveGroupFeed@",
    )
    val feeds = listOf(
        names, agentGroup, listing, coarse, offer,
        friendOffer, answer, online, terminated, rights,
    )
    fun judgeBefore(seg: String, effect: String): Boolean {
        val judge = seg.indexOf(
            "connectCallbackLandingStands(",
        )
        val at = seg.indexOf(effect)
        return judge >= 0 && at > judge
    }

    // --- 912. M6, social landing, step 858
    // (docs/M6-SOCIAL-LANDING.md).
    check("social landing: all ten callbacks present") {
        feeds.all { it.isNotEmpty() }
    }
    check("social landing: all ten judged at entry") {
        feeds.all { seg ->
            seg.contains(
                "connectCallbackLandingStands(",
            ) && seg.contains("loginGeneration,") &&
                seg.contains("loginInventoryGeneration,") &&
                seg.contains("result.agentId,")
        }
    }
    check("social landing: entry judge before effect") {
        listOf(
            names to "groupLog = groupLog.applyGroupNames",
            agentGroup to "groupLog = groupLog.applyGroupData",
            listing to
                "groupMembership = groupMembership.withListInProfile",
            coarse to "lastCoarseNearby = coarseNearbyFor",
            offer to "offerLog = offerLog.appendIncoming",
            friendOffer to "friendLog = friendLog.appendIncoming",
            answer to "val answer = friendshipAnswerOf",
            online to "friends = friends.withOnlineStatus",
            terminated to "friends = friends.withoutFriend",
            rights to "friends = friends.withFriendRightsChanged",
        ).all { (seg, effect) -> judgeBefore(seg, effect) }
    }
    check("social landing: judge before persist") {
        judgeBefore(offer, "saveOfferLogExternal(") &&
            judgeBefore(friendOffer, "saveFriendLogExternal(")
    }
    check("social landing: stale entry drops whole") {
        names.contains("return@groupNamesFeed") &&
            agentGroup.contains("return@agentGroupFeed") &&
            listing.contains("return@groupListingFeed") &&
            coarse.contains("return@coarseFeed") &&
            offer.contains("return@offerFeed") &&
            friendOffer.contains("return@friendOfferFeed") &&
            answer.contains("return@friendAnswerFeed") &&
            online.contains("return@onlineFeed") &&
            terminated.contains("return@friendTerminatedFeed") &&
            rights.contains("return@friendRightsFeed")
    }
    check("social landing: judge before membership + tag") {
        judgeBefore(
            agentGroup,
            "groupMembership = VrMembership.fromGroupData",
        ) && judgeBefore(
            agentGroup, "activeGroup = activeGroup.deactivated()",
        )
    }
    check("social landing: judge before new-connect asks") {
        judgeBefore(coarse, "launchResolveDisplayNames(") &&
            judgeBefore(online, "launchResolveDisplayNames(")
    }
    check("social landing: judge before notices") {
        judgeBefore(answer, "friendAnswerNotice =") &&
            judgeBefore(terminated, "friendRemovedNotice =") &&
            judgeBefore(rights, "friendRightsDraft =")
    }
    check("social landing: judge before status post") {
        feeds.all { seg ->
            judgeBefore(seg, "runOnUiThread {") &&
                seg.contains(
                    "runOnUiThread { renderStatus() }",
                )
        }
    }
    check("social landing: one judge, predicate stands") {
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
            ) && prefill.contains("M6-SOCIAL-LANDING")
        }
    }
}
