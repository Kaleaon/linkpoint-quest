package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 916 (M6 step 862)
 * lives in its own file, like sections
 * 332-915. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 861's candidate verified,
 * one wider (group members) — eleven
 * callbacks, none judging its login.
 * Wearables / avatar animation judged
 * only the agent/avatar id, which a
 * same-account re-login passes. Sit
 * response, object properties family +
 * full, group profile / members / roles /
 * titles judged nothing and landed in
 * caches/state a fresh login emptied
 * (family/members/full also asking for
 * names through the NEW connect, family
 * clearing a same-object clock/status).
 * Group notices list / notice judged
 * only the new login's group mute. All
 * inside the old connect's up-to-5 s
 * logout window, old circuit still
 * collecting.
 * Fix: the same connectCallbackLandingStands
 * judge as steps 856-861, at callback entry
 * before any side effect; a stale callback
 * drops whole. Shell-owned, no SEAM.
 * Docs: docs/M6-RECORD-LANDING.md.
 */
internal fun recordLandingChecks(seed: File) {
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
    val wearables = segment(
        "onWearables = wearablesFeed@",
        "onAvatarAnimation = avatarAnimationFeed@",
    )
    val animation = segment(
        "onAvatarAnimation = avatarAnimationFeed@",
        "onSitResponse = sitResponseFeed@",
    )
    val sit = segment(
        "onSitResponse = sitResponseFeed@",
        "onProfile = profileFeed@",
    )
    val family = segment(
        "onObjectPropertiesFamily = " +
            "objectPropertiesFamilyFeed@",
        "onObjectProperties = objectPropertiesFeed@",
    )
    val full = segment(
        "onObjectProperties = objectPropertiesFeed@",
        "onPayPrice = payPriceFeed@",
    )
    val groupProfile = segment(
        "onGroupProfile = groupProfileFeed@",
        "onGroupNoticesList = groupNoticesListFeed@",
    )
    val noticesList = segment(
        "onGroupNoticesList = groupNoticesListFeed@",
        "onGroupMembers = groupMembersFeed@",
    )
    val members = segment(
        "onGroupMembers = groupMembersFeed@",
        "onGroupRoles = groupRolesFeed@",
    )
    val roles = segment(
        "onGroupRoles = groupRolesFeed@",
        "onGroupTitles = groupTitlesFeed@",
    )
    val titles = segment(
        "onGroupTitles = groupTitlesFeed@",
        "onGroupNotice = groupNoticeFeed@",
    )
    val notice = segment(
        "onGroupNotice = groupNoticeFeed@",
        "onMoneyBalance = moneyFeed@",
    )
    val feeds = listOf(
        wearables, animation, sit, family, full,
        groupProfile, noticesList, members, roles,
        titles, notice,
    )
    fun judgeBefore(seg: String, effect: String): Boolean {
        val judge = seg.indexOf(
            "connectCallbackLandingStands(",
        )
        val at = seg.indexOf(effect)
        return judge >= 0 && at > judge
    }

    // --- 916. M6, record landing, step 862
    // (docs/M6-RECORD-LANDING.md).
    check("record landing: all eleven callbacks present") {
        feeds.all { it.isNotEmpty() }
    }
    check("record landing: all eleven judged at entry") {
        feeds.all { seg ->
            seg.contains(
                "connectCallbackLandingStands(",
            ) && seg.contains("loginGeneration,") &&
                seg.contains("loginInventoryGeneration,") &&
                seg.contains("result.agentId,")
        }
    }
    check("record landing: entry judge before effect") {
        listOf(
            wearables to "wearables = wearables.apply",
            animation to "sitState = sitState.withEcho",
            sit to "sitState = sitState.withSitConfirmed",
            family to
                "objectInspect = objectInspect.withEntry",
            full to "objectInspect.withFullProperties",
            groupProfile to
                "groupProfiles = groupProfiles.withProfile",
            noticesList to
                "groupNotices = groupNotices.withList",
            members to
                "groupMembers = groupMembers.withMembers",
            roles to "groupRoles = groupRoles.withRoles",
            titles to "groupTitles = groupTitles.withTitles",
            notice to "groupNotices = groupNotices.withNotice",
        ).all { (seg, effect) -> judgeBefore(seg, effect) }
    }
    check("record landing: judge before agent + mute") {
        judgeBefore(wearables, "update.agentId ==") &&
            judgeBefore(animation, "animation.avatarId ==") &&
            judgeBefore(
                noticesList,
                "mutedObjects.isGroupMuted",
            ) &&
            judgeBefore(notice, "mutedObjects.isGroupMuted") &&
            judgeBefore(
                notice,
                "Messages.parseGroupNoticePayload",
            )
    }
    check("record landing: stale entry drops whole") {
        wearables.contains("return@wearablesFeed") &&
            animation.contains("return@avatarAnimationFeed") &&
            sit.contains("return@sitResponseFeed") &&
            family.contains(
                "return@objectPropertiesFamilyFeed",
            ) &&
            full.contains("return@objectPropertiesFeed") &&
            groupProfile.contains("return@groupProfileFeed") &&
            noticesList.contains(
                "return@groupNoticesListFeed",
            ) &&
            members.contains("return@groupMembersFeed") &&
            roles.contains("return@groupRolesFeed") &&
            titles.contains("return@groupTitlesFeed") &&
            notice.contains("return@groupNoticeFeed")
    }
    check("record landing: judge before name asks") {
        judgeBefore(family, "launchResolveDisplayNames(") &&
            judgeBefore(family, "requestGroupProfileFor(") &&
            judgeBefore(
                family,
                "regionConnect?.displayNames",
            ) &&
            judgeBefore(full, "launchResolveDisplayNames(") &&
            judgeBefore(members, "launchResolveDisplayNames(")
    }
    check("record landing: judge before sit outcome") {
        judgeBefore(sit, "SitResponseOutcome.CONFIRM") &&
            judgeBefore(sit, "SitResponseOutcome.REFUSED") &&
            judgeBefore(sit, "sitStatus = SIT_REFUSED_STATUS") &&
            judgeBefore(sit, "sitStatusError = true") &&
            judgeBefore(
                animation,
                "playingAnimationIds = " +
                    "animation.animations.toSet()",
            )
    }
    check("record landing: judge before clock + UI post") {
        judgeBefore(family, "recordStatusAfterLanding(") &&
            judgeBefore(family, "inspectRequestedAtMs = 0") &&
            feeds.all { seg ->
                judgeBefore(seg, "runOnUiThread")
            }
    }
    check("record landing: money balance judged") {
        // Step 863 closed this candidate: it
        // now carries the entry judge ahead of
        // the balance write.
        segment(
            "onMoneyBalance = moneyFeed@",
            "onTeleportStart = teleportStartFeed@",
        ).let { seg ->
            seg.isNotEmpty() &&
                seg.contains("balance = balance.withReply") &&
                seg.contains("connectCallbackLandingStands(")
        }
    }
    check("record landing: one judge, predicate stands") {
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
            ) && prefill.contains("M6-RECORD-LANDING")
        }
    }
}
