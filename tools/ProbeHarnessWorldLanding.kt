package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 917 (M6 step 863)
 * lives in its own file, like sections
 * 332-916. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 862's candidate verified,
 * one wider (media playback beside parcel
 * properties/media) — eleven callbacks,
 * none judging its login. Money balance,
 * teleport start/progress/failed/local,
 * mute-list seed and sound judged
 * nothing; task inventory (+failed)
 * judged only the object id and script
 * running only the script/object ids,
 * which a same-object/same-script ask in
 * a fresh login passes. All landed in
 * state a fresh login empties/restores,
 * inside the old connect's up-to-5 s
 * logout window, old circuit still
 * collecting; money/teleport-local also
 * persisted under the current agent and
 * money asked for names through the new
 * connect. Parcel properties/media stand
 * untouched: they carry no old data, they
 * only re-plan from the current connect.
 * Fix: the same connectCallbackLandingStands
 * judge as steps 856-862, at callback entry
 * before any side effect; a stale callback
 * drops whole. Shell-owned, no SEAM.
 * Docs: docs/M6-WORLD-LANDING.md.
 */
internal fun worldLandingChecks(seed: File) {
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
    val money = segment(
        "onMoneyBalance = moneyFeed@",
        "onTeleportStart = teleportStartFeed@",
    )
    val tpStart = segment(
        "onTeleportStart = teleportStartFeed@",
        "onTeleportProgress = teleportProgressFeed@",
    )
    val tpProgress = segment(
        "onTeleportProgress = teleportProgressFeed@",
        "onTeleportFailed = teleportFailedFeed@",
    )
    val tpFailed = segment(
        "onTeleportFailed = teleportFailedFeed@",
        "onTeleportLocal = teleportLocalFeed@",
    )
    val tpLocal = segment(
        "onTeleportLocal = teleportLocalFeed@",
        "onTeleportArrived = teleportArrived@",
    )
    val muteSeed = segment(
        "onMuteListSeeded = muteSeedFeed@",
        "onTaskInventory = taskInventoryFeed@",
    )
    val task = segment(
        "onTaskInventory = taskInventoryFeed@",
        "onTaskInventoryFailed = " +
            "taskInventoryFailedFeed@",
    )
    val taskFailed = segment(
        "onTaskInventoryFailed = " +
            "taskInventoryFailedFeed@",
        "onScriptRunning = scriptRunningFeed@",
    )
    val script = segment(
        "onScriptRunning = scriptRunningFeed@",
        "onSoundEvent = soundFeed@",
    )
    val sound = segment(
        "onSoundEvent = soundFeed@",
        "onParcelProperties = {",
    )
    val media = segment(
        "onMediaPlayback = mediaPlaybackFeed@",
        "regionConnect = rc",
    )
    val feeds = listOf(
        money, tpStart, tpProgress, tpFailed,
        tpLocal, muteSeed, task, taskFailed,
        script, sound, media,
    )
    fun judgeBefore(seg: String, effect: String): Boolean {
        val judge = seg.indexOf(
            "connectCallbackLandingStands(",
        )
        val at = seg.indexOf(effect)
        return judge >= 0 && at > judge
    }

    // --- 917. M6, world landing, step 863
    // (docs/M6-WORLD-LANDING.md).
    check("world landing: all eleven callbacks present") {
        feeds.all { it.isNotEmpty() }
    }
    check("world landing: all eleven judged at entry") {
        feeds.all { seg ->
            seg.contains(
                "connectCallbackLandingStands(",
            ) && seg.contains("loginGeneration,") &&
                seg.contains("loginInventoryGeneration,") &&
                seg.contains("result.agentId,")
        }
    }
    check("world landing: entry judge before effect") {
        listOf(
            money to "balance = balance.withReply",
            tpStart to "setTeleportStatus(",
            tpProgress to "setTeleportStatus(",
            tpFailed to "setTeleportStatus(",
            tpLocal to
                "teleportHistory = teleportHistory.withArrival",
            muteSeed to "seedMutedObjects(seed)",
            task to "onTaskContentsArrived(objectId, items)",
            taskFailed to
                "onTaskContentsFailed(objectId, reason)",
            script to "onScriptRunningReply(reply)",
            sound to "worldSoundScene().onEvent(event)",
            media to "applyParcelMusic(playback)",
        ).all { (seg, effect) -> judgeBefore(seg, effect) }
    }
    check("world landing: judge before persist + classify") {
        judgeBefore(money, "transactions.withEntry") &&
            judgeBefore(money, "saveLedgerExternal(") &&
            judgeBefore(money, "classifyBuyNotice(") &&
            judgeBefore(money, "classifyPayNotice(") &&
            judgeBefore(tpLocal, "saveTeleportHistoryExternal(")
    }
    check("world landing: stale entry drops whole") {
        money.contains("return@moneyFeed") &&
            tpStart.contains("return@teleportStartFeed") &&
            tpProgress.contains(
                "return@teleportProgressFeed",
            ) &&
            tpFailed.contains("return@teleportFailedFeed") &&
            tpLocal.contains("return@teleportLocalFeed") &&
            muteSeed.contains("return@muteSeedFeed") &&
            task.contains("return@taskInventoryFeed") &&
            taskFailed.contains(
                "return@taskInventoryFailedFeed",
            ) &&
            script.contains("return@scriptRunningFeed") &&
            sound.contains("return@soundFeed") &&
            media.contains("return@mediaPlaybackFeed")
    }
    check("world landing: judge before pending consume") {
        judgeBefore(tpFailed, "teleportToResidentPeer = null") &&
            judgeBefore(tpLocal, "teleportToResidentPeer = null") &&
            judgeBefore(money, "pendingBuy = null") &&
            judgeBefore(money, "pendingPayment = null") &&
            judgeBefore(money, "balanceRequestedAtMs = 0")
    }
    check("world landing: judge before name asks") {
        judgeBefore(money, "launchResolveDisplayNames(") &&
            judgeBefore(
                money,
                "regionConnect?.requestObjectProperties(",
            ) &&
            judgeBefore(money, "requestGroupProfileFor(") &&
            judgeBefore(money, "askLedgerCounterpartName(")
    }
    check("world landing: judge before UI post") {
        listOf(money, tpStart, tpProgress, tpFailed, tpLocal, media)
            .all { seg -> judgeBefore(seg, "runOnUiThread") }
    }
    check("world landing: parcel feed stands re-read") {
        // Parcel properties/media carry no old
        // data: each only re-plans, and the plan
        // re-reads the current connect, so a
        // stale trigger lands nothing of the old
        // login's. They stand unjudged.
        segment(
            "onParcelProperties = {",
            "onParcelMedia = {",
        ).let { seg ->
            seg.contains("applyParcelMusic()") &&
                !seg.contains("connectCallbackLandingStands(")
        } && segment(
            "onParcelMedia = {",
            "onMediaPlayback = mediaPlaybackFeed@",
        ).let { seg ->
            seg.contains("applyParcelMusic()") &&
                !seg.contains("connectCallbackLandingStands(")
        } && activity.contains("val rc = regionConnect")
    }
    check("world landing: one judge, predicate stands") {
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
            ) && prefill.contains("M6-WORLD-LANDING")
        }
    }
}
