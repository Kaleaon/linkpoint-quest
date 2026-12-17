package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaFocusRequest
import app.linkpoint.quest.session.mediaFocusRequest
import app.linkpoint.quest.session.mediaFocusRequestStatusLine
import java.io.File

/**
 * ProbeHarness section 496 (M6 step 442)
 * lives in its own file, like sections
 * 332-495. UNVERIFIED-ON-DEVICE.
 *
 * A media page's first focus request
 * is reported on the wearer's status
 * line; focus is never granted (the VR
 * face has no focus surface to hand
 * over), repeats stay silent, the
 * decoder is not stopped, and the
 * transport's request neither reports
 * nor closes its capture. No check
 * claims a WebView ran. Docs:
 * docs/M6-MEDIA-FOCUS-REQUEST.md.
 */
internal fun mediaFocusRequestChecks(seed: File) {
    // --- 496. M6, media focus request,
    // step 442 (docs/M6-MEDIA-FOCUS-REQUEST.md).
    check("first focus request reported both kinds") {
        mediaFocusRequest(false, true, false) ==
            MediaFocusRequest.REPORTED &&
            mediaFocusRequest(false, false, false) ==
                MediaFocusRequest.REPORTED
    }
    check("repeat focus request stays silent") {
        mediaFocusRequest(true, true, false) ==
            MediaFocusRequest.IGNORED &&
            mediaFocusRequest(true, false, false) ==
                MediaFocusRequest.IGNORED
    }
    check("paused and kind change nothing") {
        mediaFocusRequest(false, true, true) ==
            MediaFocusRequest.REPORTED &&
            mediaFocusRequest(false, false, true) ==
                MediaFocusRequest.REPORTED &&
            mediaFocusRequest(true, true, true) ==
                MediaFocusRequest.IGNORED &&
            mediaFocusRequest(true, false, true) ==
                MediaFocusRequest.IGNORED
    }
    check("object focus line names face") {
        mediaFocusRequestStatusLine(
            2, true, MediaFocusRequest.REPORTED,
        ) == "FACE 2 FOCUS REQUESTED" &&
            mediaFocusRequestStatusLine(
                0, true, MediaFocusRequest.REPORTED,
            ) == "FACE 0 FOCUS REQUESTED"
    }
    check("parcel focus line names parcel") {
        mediaFocusRequestStatusLine(
            0, false, MediaFocusRequest.REPORTED,
        ) == "PARCEL FOCUS REQUESTED"
    }
    check("ignored focus request has no line") {
        mediaFocusRequestStatusLine(
            2, true, MediaFocusRequest.IGNORED,
        ) == "" &&
            mediaFocusRequestStatusLine(
                0, false, MediaFocusRequest.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports current first only") {
        val body = platform.substringAfterLast(
            "override fun onRequestFocus(",
        ).substringBefore(
            "// M6 step 420:",
        )
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            body.contains("view: WebView?") &&
            inner.contains("current(decoder)") &&
            inner.contains("mediaFocusRequest(") &&
            inner.contains("MediaFocusRequest.REPORTED") &&
            inner.contains("focusReported") &&
            inner.contains("onFocusRequest(") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("focus never granted") {
        val body = platform.substringAfterLast(
            "override fun onRequestFocus(",
        ).substringBefore(
            "// M6 step 420:",
        )
        !body.contains("requestFocus(")
    }
    check("transport focus ignored capture stands") {
        val body = platform.substringAfter(
            "transport.webChromeClient =",
        ).substringAfter(
            "override fun onRequestFocus(",
        ).substringBefore("transport.webViewClient =")
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            !inner.contains("capture(") &&
            !inner.contains("onFocusRequest(") &&
            !inner.contains("mediaFocusRequest")
    }
    check("exactly two focus overrides") {
        platform.split(
            "override fun onRequestFocus(",
        ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaFocusRequest(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onFocusRequest = {") &&
            body.contains("mediaFocusRequestStatusLine(") &&
            body.contains("mediaControlsStatus = line") &&
            body.contains(
                "mediaControlsStatusError = false",
            ) &&
            body.contains("touchStatus = line") &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia") &&
            !body.contains("viewerSession")
    }
    check("decoder not stopped by a focus request") {
        val body = platform.substringAfterLast(
            "override fun onRequestFocus(",
        ).substringBefore(
            "// M6 step 420:",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
}
