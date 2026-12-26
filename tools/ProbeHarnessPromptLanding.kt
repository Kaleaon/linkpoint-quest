package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 915 (M6 step 861)
 * lives in its own file, like sections
 * 332-914. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 860's candidate verified
 * whole — none of the eight judged its
 * login. Script dialog / question judged
 * nothing and enqueued into queues a
 * fresh login emptied, mute-checked
 * against the new login's mutes, opening
 * its panel. Profile / notes / picks /
 * classifieds judged nothing and joined
 * caches a fresh login emptied (the
 * profile reply also cleared a same-peer
 * ask's clock/status and asked for the
 * partner name through the NEW connect;
 * notes/picks/classifieds cleared their
 * same-peer clocks/status). Pick info
 * matched only a pick id, so it could
 * consume a same-pick ask the new login
 * had just started. Pay price judged
 * nothing and joined the emptied inspect
 * cache. All inside the old connect's
 * up-to-5 s logout window, old circuit
 * still collecting.
 * Fix: the same connectCallbackLandingStands
 * judge as steps 856-860, at callback entry
 * before any side effect; a stale callback
 * drops whole. Shell-owned, no SEAM.
 * Docs: docs/M6-PROMPT-LANDING.md.
 */
internal fun promptLandingChecks(seed: File) {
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
    val dialog = segment(
        "onScriptDialog = scriptDialogFeed@",
        "onScriptQuestion = scriptQuestionFeed@",
    )
    val question = segment(
        "onScriptQuestion = scriptQuestionFeed@",
        "onWearables = wearablesFeed@",
    )
    val profile = segment(
        "onProfile = profileFeed@",
        "onAvatarNotes = avatarNotesFeed@",
    )
    val notes = segment(
        "onAvatarNotes = avatarNotesFeed@",
        "onAvatarPicks = avatarPicksFeed@",
    )
    val picks = segment(
        "onAvatarPicks = avatarPicksFeed@",
        "onAvatarClassifieds = avatarClassifiedsFeed@",
    )
    val classifieds = segment(
        "onAvatarClassifieds = avatarClassifiedsFeed@",
        "onPickInfo = pickInfoFeed@",
    )
    val pickInfo = segment(
        "onPickInfo = pickInfoFeed@",
        "onObjectPropertiesFamily = objectPropertiesFamilyFeed@",
    )
    val payPrice = segment(
        "onPayPrice = payPriceFeed@",
        "onEstateCovenant = covenantFeed@",
    )
    val feeds = listOf(
        dialog, question, profile, notes,
        picks, classifieds, pickInfo, payPrice,
    )
    fun judgeBefore(seg: String, effect: String): Boolean {
        val judge = seg.indexOf(
            "connectCallbackLandingStands(",
        )
        val at = seg.indexOf(effect)
        return judge >= 0 && at > judge
    }

    // --- 915. M6, prompt landing, step 861
    // (docs/M6-PROMPT-LANDING.md).
    check("prompt landing: all eight callbacks present") {
        feeds.all { it.isNotEmpty() }
    }
    check("prompt landing: all eight judged at entry") {
        feeds.all { seg ->
            seg.contains(
                "connectCallbackLandingStands(",
            ) && seg.contains("loginGeneration,") &&
                seg.contains("loginInventoryGeneration,") &&
                seg.contains("result.agentId,")
        }
    }
    check("prompt landing: entry judge before effect") {
        listOf(
            dialog to "scriptDialogs = scriptDialogs.add",
            question to
                "scriptQuestions = scriptQuestions.add",
            profile to "profiles = profiles.withEntry",
            notes to "avatarNotes = avatarNotes.withNotes",
            picks to "profileLists = profileLists.withPicks",
            classifieds to
                "profileLists = profileLists.withClassifieds",
            pickInfo to "pickDetail = reply.detail",
            payPrice to
                "objectInspect = objectInspect.withPayPrice",
        ).all { (seg, effect) -> judgeBefore(seg, effect) }
    }
    check("prompt landing: judge before mute + panel") {
        judgeBefore(dialog, "mutedObjects.isMuted") &&
            judgeBefore(question, "mutedObjects.isMuted") &&
            judgeBefore(dialog, "dialogOpen = true") &&
            judgeBefore(question, "questionOpen = true") &&
            judgeBefore(dialog, "panelController?.show()") &&
            judgeBefore(question, "panelController?.show()")
    }
    check("prompt landing: stale entry drops whole") {
        dialog.contains("return@scriptDialogFeed") &&
            question.contains("return@scriptQuestionFeed") &&
            profile.contains("return@profileFeed") &&
            notes.contains("return@avatarNotesFeed") &&
            picks.contains("return@avatarPicksFeed") &&
            classifieds.contains(
                "return@avatarClassifiedsFeed",
            ) &&
            pickInfo.contains("return@pickInfoFeed") &&
            payPrice.contains("return@payPriceFeed")
    }
    check("prompt landing: judge before name ask") {
        judgeBefore(profile, "launchResolveDisplayNames(") &&
            judgeBefore(
                profile,
                "regionConnect?.displayNames",
            )
    }
    check("prompt landing: judge before clock + status") {
        judgeBefore(profile, "profileRequestedAtMs = 0") &&
            judgeBefore(notes, "notesRequestedAtMs = 0") &&
            judgeBefore(picks, "picksRequestedAtMs = 0") &&
            judgeBefore(
                classifieds,
                "classifiedsRequestedAtMs = 0",
            ) &&
            judgeBefore(
                pickInfo,
                "pickDetailRequestedAtMs = 0",
            ) &&
            listOf(profile, notes, picks, classifieds, pickInfo)
                .all { seg ->
                    judgeBefore(
                        seg,
                        "recordStatusAfterLanding(",
                    )
                }
    }
    check("prompt landing: judge before match + UI post") {
        judgeBefore(pickInfo, "pickDetailAnswers(") &&
            feeds.all { seg ->
                judgeBefore(seg, "runOnUiThread")
            }
    }
    check("prompt landing: wearables/animation judged") {
        // Step 862 closed this candidate: both
        // now carry the entry judge ahead of
        // their agent-id check.
        segment(
            "onWearables = wearablesFeed@",
            "onAvatarAnimation = avatarAnimationFeed@",
        ).let { seg ->
            seg.isNotEmpty() &&
                seg.contains("update.agentId ==") &&
                seg.contains("connectCallbackLandingStands(")
        } && segment(
            "onAvatarAnimation = avatarAnimationFeed@",
            "onSitResponse = sitResponseFeed@",
        ).let { seg ->
            seg.isNotEmpty() &&
                seg.contains("animation.avatarId ==") &&
                seg.contains("connectCallbackLandingStands(")
        }
    }
    check("prompt landing: one judge, predicate stands") {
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
            ) && prefill.contains("M6-PROMPT-LANDING")
        }
    }
}
