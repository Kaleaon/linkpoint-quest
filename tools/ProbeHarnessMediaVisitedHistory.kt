package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaVisitedHistory
import app.linkpoint.quest.session.mediaVisitedHistory
import app.linkpoint.quest.session.mediaVisitedHistoryStatusLine
import java.io.File

/**
 * ProbeHarness section 506 (M6 step 452)
 * lives in its own file, like sections
 * 332-505. UNVERIFIED-ON-DEVICE.
 *
 * A media page's request for the visited
 * history is reported on the wearer's
 * status line the first time a decoder
 * asks with a callback standing; repeats
 * and an absent callback stay silent, no
 * history is supplied (the callback is
 * never invoked, the platform default),
 * the decoder is not stopped, and the
 * transport's ask neither reports nor
 * closes its capture. No check claims a
 * WebView ran. Docs: docs/M6-MEDIA-
 * VISITED-HISTORY.md.
 */
internal fun mediaVisitedHistoryChecks(seed: File) {
    // --- 506. M6, media visited history,
    // step 452 (docs/M6-MEDIA-VISITED-
    // HISTORY.md).
    check("first history ask reported both kinds") {
        mediaVisitedHistory(true, false, true, false) ==
            MediaVisitedHistory.REPORTED &&
            mediaVisitedHistory(true, false, false, false) ==
                MediaVisitedHistory.REPORTED
    }
    check("repeat history ask stays silent") {
        mediaVisitedHistory(true, true, true, false) ==
            MediaVisitedHistory.IGNORED &&
            mediaVisitedHistory(true, true, false, false) ==
                MediaVisitedHistory.IGNORED
    }
    check("absent callback ignored not spent") {
        mediaVisitedHistory(false, false, true, false) ==
            MediaVisitedHistory.IGNORED &&
            mediaVisitedHistory(false, false, false, true) ==
                MediaVisitedHistory.IGNORED &&
            mediaVisitedHistory(true, false, true, false) ==
                MediaVisitedHistory.REPORTED
    }
    check("paused and kind change nothing") {
        mediaVisitedHistory(true, false, true, true) ==
            MediaVisitedHistory.REPORTED &&
            mediaVisitedHistory(true, false, false, true) ==
                MediaVisitedHistory.REPORTED &&
            mediaVisitedHistory(true, true, true, true) ==
                MediaVisitedHistory.IGNORED &&
            mediaVisitedHistory(true, true, false, true) ==
                MediaVisitedHistory.IGNORED
    }
    check("history lines name face and parcel") {
        mediaVisitedHistoryStatusLine(
            2, true, MediaVisitedHistory.REPORTED,
        ) == "FACE 2 HISTORY ASKED" &&
            mediaVisitedHistoryStatusLine(
                0, true, MediaVisitedHistory.REPORTED,
            ) == "FACE 0 HISTORY ASKED" &&
            mediaVisitedHistoryStatusLine(
                0, false, MediaVisitedHistory.REPORTED,
            ) == "PARCEL HISTORY ASKED"
    }
    check("ignored history has no line") {
        mediaVisitedHistoryStatusLine(
            2, true, MediaVisitedHistory.IGNORED,
        ) == "" &&
            mediaVisitedHistoryStatusLine(
                0, false, MediaVisitedHistory.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports current first only") {
        val body = platform.substringAfterLast(
            "override fun getVisitedHistory(",
        ).substringBefore(
            "// M6 step 420:",
        )
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            inner.contains("current(decoder)") &&
            inner.contains("mediaVisitedHistory(") &&
            inner.contains("callback != null") &&
            inner.contains(
                "MediaVisitedHistory.REPORTED",
            ) &&
            inner.contains("visitedHistoryReported") &&
            inner.contains("onVisitedHistory(") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("standing supplies no history") {
        val body = platform.substringAfterLast(
            "override fun getVisitedHistory(",
        ).substringBefore(
            "// M6 step 420:",
        )
        val inner = body.substringAfter(") {")
        !inner.contains("onReceiveValue") &&
            !inner.contains("arrayOf") &&
            !inner.contains("Log")
    }
    check("transport history none capture stands") {
        val body = platform.substringAfter(
            "transport.webChromeClient =",
        ).substringAfter(
            "override fun getVisitedHistory(",
        ).substringBefore("transport.webViewClient =")
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            !inner.contains("onReceiveValue") &&
            !inner.contains("capture(") &&
            !inner.contains("onVisitedHistory(") &&
            !inner.contains("mediaVisitedHistory")
    }
    check("exactly two history overrides") {
        platform.split(
            "override fun getVisitedHistory(",
        ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaVisitedHistory(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onVisitedHistory = {") &&
            body.contains(
                "mediaVisitedHistoryStatusLine(",
            ) &&
            body.contains("mediaControlsStatus = line") &&
            body.contains(
                "mediaControlsStatusError = false",
            ) &&
            body.contains("touchStatus = line") &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia") &&
            !body.contains("viewerSession")
    }
    check("decoder not stopped by a history ask") {
        val body = platform.substringAfterLast(
            "override fun getVisitedHistory(",
        ).substringBefore(
            "// M6 step 420:",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
}
