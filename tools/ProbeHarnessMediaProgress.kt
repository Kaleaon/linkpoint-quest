package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaProgress
import app.linkpoint.quest.session.mediaProgress
import app.linkpoint.quest.session.mediaProgressBucket
import app.linkpoint.quest.session.mediaProgressStatusLine
import java.io.File

/**
 * ProbeHarness section 493 (M6 step 439)
 * lives in its own file, like sections
 * 332-492. UNVERIFIED-ON-DEVICE.
 *
 * A media page's loading progress is
 * reported bucketed (0/25/50/75/100) on
 * the wearer's status line; repeats
 * inside a bucket and invalid values
 * stay silent, a drop back to a lower
 * bucket reports again, the decoder is
 * not stopped, and the transport's
 * progress neither reports nor closes
 * its capture. No check claims a
 * WebView ran. Docs:
 * docs/M6-MEDIA-PROGRESS.md.
 */
internal fun mediaProgressChecks(seed: File) {
    // --- 493. M6, media loading
    // progress, step 439
    // (docs/M6-MEDIA-PROGRESS.md).
    check("first bucket reported both kinds") {
        mediaProgress(0, null, true, false) ==
            MediaProgress.REPORTED &&
            mediaProgress(0, null, false, false) ==
                MediaProgress.REPORTED &&
            mediaProgress(42, null, true, false) ==
                MediaProgress.REPORTED
    }
    check("bucket thresholds floor progress") {
        mediaProgressBucket(0) == 0 &&
            mediaProgressBucket(24) == 0 &&
            mediaProgressBucket(25) == 25 &&
            mediaProgressBucket(49) == 25 &&
            mediaProgressBucket(50) == 50 &&
            mediaProgressBucket(74) == 50 &&
            mediaProgressBucket(75) == 75 &&
            mediaProgressBucket(99) == 75 &&
            mediaProgressBucket(100) == 100
    }
    check("invalid progress has no bucket") {
        mediaProgressBucket(-1) == null &&
            mediaProgressBucket(101) == null &&
            mediaProgress(-1, null, true, false) ==
                MediaProgress.IGNORED &&
            mediaProgress(101, 75, false, false) ==
                MediaProgress.IGNORED
    }
    check("repeats within bucket stay silent") {
        mediaProgress(25, 25, true, false) ==
            MediaProgress.IGNORED &&
            mediaProgress(30, 25, true, false) ==
                MediaProgress.IGNORED &&
            mediaProgress(99, 75, false, false) ==
                MediaProgress.IGNORED &&
            mediaProgress(100, 100, true, false) ==
                MediaProgress.IGNORED
    }
    check("crossing and drop back report") {
        mediaProgress(25, 0, true, false) ==
            MediaProgress.REPORTED &&
            mediaProgress(100, 75, true, false) ==
                MediaProgress.REPORTED &&
            mediaProgress(0, 100, true, false) ==
                MediaProgress.REPORTED &&
            mediaProgress(50, 75, false, false) ==
                MediaProgress.REPORTED
    }
    check("paused and kind change nothing") {
        mediaProgress(50, 25, true, true) ==
            MediaProgress.REPORTED &&
            mediaProgress(50, 25, false, true) ==
                MediaProgress.REPORTED &&
            mediaProgress(50, 50, true, true) ==
                MediaProgress.IGNORED &&
            mediaProgress(-5, null, false, true) ==
                MediaProgress.IGNORED
    }
    check("object progress lines name face") {
        mediaProgressStatusLine(
            2, true, 0, MediaProgress.REPORTED,
        ) == "FACE 2 LOADING 0%" &&
            mediaProgressStatusLine(
                0, true, 100,
                MediaProgress.REPORTED,
            ) == "FACE 0 LOADING 100%"
    }
    check("parcel progress line names parcel") {
        mediaProgressStatusLine(
            0, false, 75, MediaProgress.REPORTED,
        ) == "PARCEL LOADING 75%"
    }
    check("ignored and invalid have no line") {
        mediaProgressStatusLine(
            2, true, 50, MediaProgress.IGNORED,
        ) == "" &&
            mediaProgressStatusLine(
                2, true, -1, MediaProgress.REPORTED,
            ) == "" &&
            mediaProgressStatusLine(
                0, false, 101,
                MediaProgress.REPORTED,
            ) == ""
    }
    check("line names bucket floor only") {
        mediaProgressStatusLine(
            1, true, 30, MediaProgress.REPORTED,
        ) == "FACE 1 LOADING 25%" &&
            mediaProgressStatusLine(
                1, true, 99, MediaProgress.REPORTED,
            ) == "FACE 1 LOADING 75%"
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports current reported only") {
        val body = platform.substringAfterLast(
            "override fun onProgressChanged(",
        ).substringBefore(
            "// M6 step 420:",
        )
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            body.contains("newProgress: Int") &&
            inner.contains("current(decoder)") &&
            inner.contains("mediaProgress(") &&
            inner.contains("MediaProgress.REPORTED") &&
            inner.contains("lastProgressBucket") &&
            inner.contains("onProgress(") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("transport progress ignored capture stands") {
        val body = platform.substringAfter(
            "transport.webChromeClient =",
        ).substringAfter(
            "override fun onProgressChanged(",
        ).substringBefore("transport.webViewClient =")
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            !inner.contains("capture(") &&
            !inner.contains("onProgress(") &&
            !inner.contains("mediaProgress")
    }
    check("exactly two progress overrides") {
        platform.split(
            "override fun onProgressChanged(",
        ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaProgress(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onProgress = {") &&
            body.contains("mediaProgressStatusLine(") &&
            body.contains("mediaControlsStatus = line") &&
            body.contains(
                "mediaControlsStatusError = false",
            ) &&
            body.contains("touchStatus = line") &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia") &&
            !body.contains("viewerSession")
    }
    check("decoder not stopped by progress") {
        val body = platform.substringAfterLast(
            "override fun onProgressChanged(",
        ).substringBefore(
            "// M6 step 420:",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
}
