package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 911 (M6 step 857)
 * lives in its own file, like sections
 * 332-910. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 856's candidate verified —
 * the connect's message feeds (onChat /
 * onInstantMessage / onGroupMessage /
 * onTyping) judged nothing either. A fresh
 * login restores its own per-account chat /
 * IM / group logs and clears typing, but
 * only launches the old connect's logout,
 * which waits up to 5 s for the LogoutReply
 * with the old circuit still collecting.
 * Inside that window the old login's chat,
 * IM, or group line appended to the new
 * login's restored log and persisted under
 * the new agent (save*External keyed by the
 * current session), its group line asked
 * the NEW connect for group names, its IM
 * cleared the new login's typing, and its
 * typing notice stood in the new
 * conversation. Fix: the same
 * connectCallbackLandingStands judge as
 * step 856, at feed entry before any side
 * effect; a stale feed drops whole. The
 * feeds' only UI post is a renderStatus
 * re-read, so no landing re-judge is owed.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-FEED-LANDING.md.
 */
internal fun feedLandingChecks(seed: File) {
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
    val chat = segment(
        "onChat = chatFeed@",
        "onInstantMessage = imFeed@",
    )
    val im = segment(
        "onInstantMessage = imFeed@",
        "onGroupMessage = groupFeed@",
    )
    val group = segment(
        "onGroupMessage = groupFeed@",
        "onTyping = typingFeed@",
    )
    val typing = segment(
        "onTyping = typingFeed@",
        "onGroupNames =",
    )
    val feeds = listOf(chat, im, group, typing)

    // --- 911. M6, feed landing, step 857
    // (docs/M6-FEED-LANDING.md).
    check("feed landing: all four feeds present") {
        feeds.all { it.isNotEmpty() }
    }
    check("feed landing: all four judged at entry") {
        feeds.all { seg ->
            val judge = seg.indexOf(
                "connectCallbackLandingStands(",
            )
            judge >= 0 &&
                seg.contains("loginGeneration,") &&
                seg.contains("loginInventoryGeneration,") &&
                seg.contains("result.agentId,")
        }
    }
    check("feed landing: entry judge before append") {
        listOf(
            chat to "chatLog = chatLog.appendIncoming",
            im to "imLog = imLog.appendIncoming",
            group to "groupLog = groupLog.appendIncoming",
            typing to "typing = typing.note",
        ).all { (seg, effect) ->
            val judge = seg.indexOf(
                "connectCallbackLandingStands(",
            )
            val at = seg.indexOf(effect)
            judge >= 0 && at > judge
        }
    }
    check("feed landing: entry judge before persist") {
        listOf(
            chat to "saveChatLogExternal(",
            im to "saveImLogExternal(",
            group to "saveGroupLogExternal(",
        ).all { (seg, effect) ->
            val judge = seg.indexOf(
                "connectCallbackLandingStands(",
            )
            val at = seg.indexOf(effect)
            judge >= 0 && at > judge
        }
    }
    check("feed landing: stale entry drops whole") {
        chat.contains("return@chatFeed") &&
            im.contains("return@imFeed") &&
            group.contains("return@groupFeed") &&
            typing.contains("return@typingFeed")
    }
    check("feed landing: group judge before name ask") {
        val judge = group.indexOf(
            "connectCallbackLandingStands(",
        )
        val ask = group.indexOf("requestGroupNames(")
        judge >= 0 && ask > judge
    }
    check("feed landing: im judge before typing clear") {
        val judge = im.indexOf(
            "connectCallbackLandingStands(",
        )
        val clear = im.indexOf("typing.clearFor(")
        judge >= 0 && clear > judge
    }
    check("feed landing: judge before status post") {
        listOf(chat, im, group).all { seg ->
            val judge = seg.indexOf(
                "connectCallbackLandingStands(",
            )
            val post = seg.indexOf("runOnUiThread {")
            judge >= 0 && post > judge &&
                seg.contains(
                    "runOnUiThread { renderStatus() }",
                )
        }
    }
    check("feed landing: one entry judge per feed") {
        feeds.all { seg ->
            seg.split("connectCallbackLandingStands(")
                .size == 2
        }
    }
    check("feed landing: predicate defined and imported") {
        activity.contains(
            "import app.linkpoint.quest.xr." +
                "connectCallbackLandingStands",
        ) && File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/" +
                "xr/VrLoginPrefill.kt",
        ).readText().contains(
            "fun connectCallbackLandingStands(",
        )
    }
}
