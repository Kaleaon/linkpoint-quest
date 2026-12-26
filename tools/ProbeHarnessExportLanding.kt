package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.logExportLandingStands
import java.io.File

/**
 * ProbeHarness section 909 (M6 step 855)
 * lives in its own file, like sections
 * 332-908. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 854's candidate verified —
 * the seven log exports (chat / IM / group /
 * offer / friend / group-invite / teleport
 * history) write their snapshot on the IO
 * scope and landed SAVED / EXPORT FAILED on
 * the UI thread judged on nothing, so a slow
 * write could overwrite a newer export's
 * answer on the same surface, name the old
 * conversation's file after an IM / group
 * switch, or stand the old login's SAVED
 * after a fresh login cleared the statuses.
 * Fix: logExportLandingStands (per-surface
 * generation still current + captured login
 * session — and conversation, for IM /
 * group — still standing) judged inside the
 * UI-thread landing before any status
 * write; a stale landing drops whole, the
 * file write itself always stands.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-EXPORT-LANDING.md.
 */
internal fun exportLandingChecks(seed: File) {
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
    val exports = listOf(
        "exportChatLog" to "exportImLog",
        "exportImLog" to "exportGroupLog",
        "exportGroupLog" to "exportOfferLog",
        "exportOfferLog" to "exportFriendLog",
        "exportFriendLog" to "exportGroupInviteLog",
        "exportGroupInviteLog" to "exportTeleportHistory",
        "exportTeleportHistory" to "answerDialogButton",
    )

    // --- 909. M6, export landing, step 855
    // (docs/M6-EXPORT-LANDING.md).
    check("export landing: current generation, owner stands") {
        logExportLandingStands(3, 3, true)
    }
    check("export landing: newer export supersedes") {
        !logExportLandingStands(3, 4, true)
    }
    check("export landing: owner gone drops") {
        !logExportLandingStands(3, 3, false)
    }
    check("export landing: superseded and owner gone drops") {
        !logExportLandingStands(3, 4, false)
    }
    check("export landing: all seven judged before SAVED") {
        exports.all { (from, to) ->
            val seg = segment(
                "private fun $from(",
                "private fun $to(",
            )
            val judge = seg.indexOf("logExportLandingStands(")
            val saved = seg.indexOf("= \"SAVED \$fileName\"")
            judge >= 0 && saved > judge &&
                seg.contains("return@runOnUiThread")
        }
    }
    check("export landing: one generation bumped per surface") {
        listOf(
            "chatExportGeneration",
            "imExportGeneration",
            "groupExportGeneration",
            "offerExportGeneration",
            "friendExportGeneration",
            "groupInviteExportGeneration",
            "historyExportGeneration",
        ).all { gen ->
            activity.split("val generation = ++$gen").size == 2 &&
                activity.contains("private var $gen: Int = 0")
        }
    }
    check("export landing: IM and group judge conversation") {
        segment(
            "private fun exportImLog(",
            "private fun exportGroupLog(",
        ).contains("imPeer == peer") &&
            segment(
                "private fun exportGroupLog(",
                "private fun exportOfferLog(",
            ).contains("groupSessionId == sessionId")
    }
    check("export landing: every export captures its session") {
        exports.all { (from, to) ->
            segment(
                "private fun $from(",
                "private fun $to(",
            ).let { seg ->
                seg.contains("val ownerSession = viewerSession") &&
                    seg.contains("viewerSession === ownerSession")
            }
        }
    }
    check("export landing: synchronous answers bump first") {
        exports.all { (from, to) ->
            val seg = segment(
                "private fun $from(",
                "private fun $to(",
            )
            val bump = seg.indexOf("val generation = ++")
            val nothing = seg.indexOf("\"NOTHING TO SAVE\"")
            bump >= 0 && nothing > bump
        }
    }
    check("export landing: file write stands before judge") {
        exports.all { (from, to) ->
            val seg = segment(
                "private fun $from(",
                "private fun $to(",
            )
            val write = seg.indexOf("writeText(text, Charsets.UTF_8)")
            val judge = seg.indexOf("logExportLandingStands(")
            write >= 0 && judge > write
        }
    }
}
