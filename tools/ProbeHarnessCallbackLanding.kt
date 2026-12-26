package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.connectCallbackLandingStands
import java.io.File

/**
 * ProbeHarness section 910 (M6 step 856)
 * lives in its own file, like sections
 * 332-909. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 855's candidate verified in
 * part — most remaining runOnUiThread sites
 * are renderStatus re-reads of current state
 * or already judge identity (inspect
 * notices, profile / pick / classified
 * landings, balance). The unjudged set was
 * the region connect's status callbacks:
 * onRegionChanged / onKicked /
 * onTeleportArrived / onTeleportRetry wrote
 * the login status line (and, before
 * posting, cancelled the follow, stopped
 * the sounds, recorded teleport history)
 * naming no login. A fresh login replaces
 * the connect but only launches the old
 * one's logout, which waits up to 5 s for
 * the LogoutReply with the old circuit
 * still collecting, so the old login's
 * kick / crossing / teleport arrival could
 * land in that window over the new login.
 * Fix: connectCallbackLandingStands
 * (captured login generation still current
 * + session still the captured agent),
 * judged at callback entry before any side
 * effect and again inside the UI-thread
 * landing; a stale callback drops whole.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-CALLBACK-LANDING.md.
 */
internal fun callbackLandingChecks(seed: File) {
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
    val regionChanged = segment(
        "onRegionChanged = regionChanged@",
        "onKicked = kicked@",
    )
    val kicked = segment(
        "onKicked = kicked@",
        "onChat =",
    )
    val arrived = segment(
        "onTeleportArrived = teleportArrived@",
        "onTeleportRetry = teleportRetry@",
    )
    val retry = segment(
        "onTeleportRetry = teleportRetry@",
        "muteCacheStore =",
    )
    val callbacks = listOf(
        regionChanged, kicked, arrived, retry,
    )

    // --- 910. M6, callback landing, step 856
    // (docs/M6-CALLBACK-LANDING.md).
    check("callback landing: current generation, agent stands") {
        connectCallbackLandingStands(3, 3, true)
    }
    check("callback landing: fresh login supersedes") {
        !connectCallbackLandingStands(3, 4, true)
    }
    check("callback landing: other agent drops") {
        !connectCallbackLandingStands(3, 3, false)
    }
    check("callback landing: superseded and other agent drops") {
        !connectCallbackLandingStands(3, 4, false)
    }
    check("callback landing: all four judged at entry") {
        callbacks.all { seg ->
            val judge = seg.indexOf(
                "connectCallbackLandingStands(",
            )
            judge >= 0 &&
                seg.contains("loginGeneration,") &&
                seg.contains("loginInventoryGeneration,") &&
                seg.contains("result.agentId,")
        }
    }
    check("callback landing: entry judge before side effects") {
        listOf(
            regionChanged to "followState = FollowState.IDLE",
            kicked to "followState = FollowState.IDLE",
            arrived to "teleportHistory =",
            retry to "setTeleportStatus(",
        ).all { (seg, effect) ->
            val judge = seg.indexOf(
                "connectCallbackLandingStands(",
            )
            val at = seg.indexOf(effect)
            judge >= 0 && at > judge
        }
    }
    check("callback landing: stale entry drops whole") {
        regionChanged.contains("return@regionChanged") &&
            kicked.contains("return@kicked") &&
            arrived.contains("return@teleportArrived") &&
            retry.contains("return@teleportRetry")
    }
    check("callback landing: three landings re-judged") {
        listOf(regionChanged, kicked, arrived).all { seg ->
            seg.split("connectCallbackLandingStands(")
                .size == 3 &&
                seg.contains("return@runOnUiThread")
        }
    }
    check("callback landing: re-judge before status write") {
        listOf(regionChanged, kicked, arrived).all { seg ->
            val landing = seg.indexOf("runOnUiThread {")
            val judge = seg.indexOf(
                "connectCallbackLandingStands(",
                landing,
            )
            val write = seg.indexOf(
                "loginStatusView.text =",
                landing,
            )
            landing >= 0 && judge > landing &&
                write > judge
        }
    }
    check("callback landing: predicate defined and imported") {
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
