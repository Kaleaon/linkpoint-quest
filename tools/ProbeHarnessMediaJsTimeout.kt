package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaJsTimeout
import app.linkpoint.quest.session.mediaJsTimeout
import app.linkpoint.quest.session.mediaJsTimeoutStatusLine
import java.io.File

/**
 * ProbeHarness section 507 (M6 step 453)
 * lives in its own file, like sections
 * 332-506. UNVERIFIED-ON-DEVICE.
 *
 * A media page's script timeout is
 * reported on the wearer's status line
 * the first time a decoder times out;
 * repeats stay silent, the answer stays
 * false (the platform default, deciding
 * nothing new), the decoder is not
 * stopped, and the transport's timeout
 * neither reports nor closes its
 * capture. No check claims a WebView
 * ran. Docs: docs/M6-MEDIA-JS-TIMEOUT.md.
 */
internal fun mediaJsTimeoutChecks(seed: File) {
    // --- 507. M6, media script timeout,
    // step 453 (docs/M6-MEDIA-JS-
    // TIMEOUT.md).
    check("first script timeout reported both kinds") {
        mediaJsTimeout(false, true, false) ==
            MediaJsTimeout.REPORTED &&
            mediaJsTimeout(false, false, false) ==
                MediaJsTimeout.REPORTED
    }
    check("repeat script timeout stays silent") {
        mediaJsTimeout(true, true, false) ==
            MediaJsTimeout.IGNORED &&
            mediaJsTimeout(true, false, false) ==
                MediaJsTimeout.IGNORED
    }
    check("paused and kind change nothing") {
        mediaJsTimeout(false, true, true) ==
            MediaJsTimeout.REPORTED &&
            mediaJsTimeout(false, false, true) ==
                MediaJsTimeout.REPORTED &&
            mediaJsTimeout(true, true, true) ==
                MediaJsTimeout.IGNORED &&
            mediaJsTimeout(true, false, true) ==
                MediaJsTimeout.IGNORED
    }
    check("timeout lines name face and parcel") {
        mediaJsTimeoutStatusLine(
            2, true, MediaJsTimeout.REPORTED,
        ) == "FACE 2 SCRIPT TIMED OUT" &&
            mediaJsTimeoutStatusLine(
                0, true, MediaJsTimeout.REPORTED,
            ) == "FACE 0 SCRIPT TIMED OUT" &&
            mediaJsTimeoutStatusLine(
                0, false, MediaJsTimeout.REPORTED,
            ) == "PARCEL SCRIPT TIMED OUT"
    }
    check("ignored timeout has no line") {
        mediaJsTimeoutStatusLine(
            2, true, MediaJsTimeout.IGNORED,
        ) == "" &&
            mediaJsTimeoutStatusLine(
                0, false, MediaJsTimeout.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports current first only") {
        val body = platform.substringAfterLast(
            "override fun onJsTimeout(",
        ).substringBefore(
            "// M6 step 420:",
        )
        val inner = body.substringAfter("): Boolean {")
        body.isNotEmpty() &&
            inner.contains("current(decoder)") &&
            inner.contains("mediaJsTimeout(") &&
            inner.contains(
                "MediaJsTimeout.REPORTED",
            ) &&
            inner.contains("jsTimeoutReported") &&
            inner.contains("onJsTimeout(") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("standing answers false the default") {
        val body = platform.substringAfterLast(
            "override fun onJsTimeout(",
        ).substringBefore(
            "// M6 step 420:",
        )
        val inner = body.substringAfter("): Boolean {")
        inner.contains("return false") &&
            !inner.contains("return true") &&
            !inner.contains("Log")
    }
    check("transport timeout false capture stands") {
        val body = platform.substringAfter(
            "transport.webChromeClient =",
        ).substringAfter(
            "override fun onJsTimeout(",
        ).substringBefore("transport.webViewClient =")
        val inner = body.substringAfter("): Boolean {")
        body.isNotEmpty() &&
            inner.contains("return false") &&
            !inner.contains("return true") &&
            !inner.contains("capture(") &&
            !inner.contains("mediaJsTimeout")
    }
    check("exactly two timeout overrides") {
        platform.split(
            "override fun onJsTimeout(",
        ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaJsTimeout(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onJsTimeout = {") &&
            body.contains(
                "mediaJsTimeoutStatusLine(",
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
    check("decoder not stopped by a timeout") {
        val body = platform.substringAfterLast(
            "override fun onJsTimeout(",
        ).substringBefore(
            "// M6 step 420:",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
    check("timeout carries no script content") {
        val body = platform.substringAfterLast(
            "override fun onJsTimeout(",
        ).substringBefore(
            "// M6 step 420:",
        )
        !body.contains("evaluateJavascript") &&
            !body.contains("url") &&
            !body.contains("message")
    }
}
