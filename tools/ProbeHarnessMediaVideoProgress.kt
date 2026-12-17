package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaVideoProgress
import app.linkpoint.quest.session.mediaVideoProgress
import app.linkpoint.quest.session.mediaVideoProgressStatusLine
import java.io.File

/**
 * ProbeHarness section 505 (M6 step 451)
 * lives in its own file, like sections
 * 332-504. UNVERIFIED-ON-DEVICE.
 *
 * A media page's request for a video
 * loading progress view is reported on
 * the wearer's status line the first
 * time a decoder asks; repeats stay
 * silent, no view is supplied (null,
 * the platform default), the decoder
 * is not stopped, and the transport's
 * ask neither reports nor closes its
 * capture. No check claims a WebView
 * ran. Docs: docs/M6-MEDIA-VIDEO-
 * PROGRESS.md.
 */
internal fun mediaVideoProgressChecks(seed: File) {
    // --- 505. M6, media video progress,
    // step 451 (docs/M6-MEDIA-VIDEO-
    // PROGRESS.md).
    check("first progress ask reported both kinds") {
        mediaVideoProgress(false, true, false) ==
            MediaVideoProgress.REPORTED &&
            mediaVideoProgress(false, false, false) ==
                MediaVideoProgress.REPORTED
    }
    check("repeat progress ask stays silent") {
        mediaVideoProgress(true, true, false) ==
            MediaVideoProgress.IGNORED &&
            mediaVideoProgress(true, false, false) ==
                MediaVideoProgress.IGNORED
    }
    check("paused and kind change nothing") {
        mediaVideoProgress(false, true, true) ==
            MediaVideoProgress.REPORTED &&
            mediaVideoProgress(false, false, true) ==
                MediaVideoProgress.REPORTED &&
            mediaVideoProgress(true, true, true) ==
                MediaVideoProgress.IGNORED &&
            mediaVideoProgress(true, false, true) ==
                MediaVideoProgress.IGNORED
    }
    check("object progress line names face") {
        mediaVideoProgressStatusLine(
            2, true, MediaVideoProgress.REPORTED,
        ) == "FACE 2 NO PROGRESS VIEW" &&
            mediaVideoProgressStatusLine(
                0, true, MediaVideoProgress.REPORTED,
            ) == "FACE 0 NO PROGRESS VIEW"
    }
    check("parcel progress line names parcel") {
        mediaVideoProgressStatusLine(
            0, false, MediaVideoProgress.REPORTED,
        ) == "PARCEL NO PROGRESS VIEW"
    }
    check("ignored progress has no line") {
        mediaVideoProgressStatusLine(
            2, true, MediaVideoProgress.IGNORED,
        ) == "" &&
            mediaVideoProgressStatusLine(
                0, false, MediaVideoProgress.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports current first only") {
        val body = platform.substringAfterLast(
            "override fun getVideoLoadingProgressView(",
        ).substringBefore(
            "// M6 step 420:",
        )
        val inner = body.substringAfter("View? {")
        body.isNotEmpty() &&
            inner.contains("current(decoder)") &&
            inner.contains("mediaVideoProgress(") &&
            inner.contains(
                "MediaVideoProgress.REPORTED",
            ) &&
            inner.contains("videoProgressReported") &&
            inner.contains("onVideoProgress(") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("standing supplies no progress view") {
        val body = platform.substringAfterLast(
            "override fun getVideoLoadingProgressView(",
        ).substringBefore(
            "// M6 step 420:",
        )
        val inner = body.substringAfter("View? {")
        inner.contains("return null") &&
            !inner.contains("ProgressBar") &&
            !inner.contains("Log")
    }
    check("transport progress none capture stands") {
        val body = platform.substringAfter(
            "transport.webChromeClient =",
        ).substringAfter(
            "override fun getVideoLoadingProgressView(",
        ).substringBefore("transport.webViewClient =")
        val inner = body.substringAfter("View? {")
        body.isNotEmpty() &&
            inner.contains("return null") &&
            !inner.contains("capture(") &&
            !inner.contains("onVideoProgress(") &&
            !inner.contains("mediaVideoProgress")
    }
    check("exactly two progress overrides") {
        platform.split(
            "override fun getVideoLoadingProgressView(",
        ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaVideoProgress(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onVideoProgress = {") &&
            body.contains(
                "mediaVideoProgressStatusLine(",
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
    check("decoder not stopped by a progress ask") {
        val body = platform.substringAfterLast(
            "override fun getVideoLoadingProgressView(",
        ).substringBefore(
            "// M6 step 420:",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
}
