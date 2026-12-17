package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaInterceptRequest
import app.linkpoint.quest.session.mediaInterceptRequest
import app.linkpoint.quest.session.mediaInterceptRequestStatusLine
import java.io.File

/**
 * ProbeHarness section 508 (M6 step 454)
 * lives in its own file, like sections
 * 332-507. UNVERIFIED-ON-DEVICE.
 *
 * A media page's load offered for
 * interception is reported on the
 * wearer's status line the first time a
 * decoder is asked; repeats and an
 * absent request stay silent, the answer
 * stays null (the platform default,
 * deciding nothing new), the decoder is
 * not stopped, and the transport's loads
 * neither report nor close its capture.
 * The platform asks off the main thread,
 * so the first report is claimed under
 * the decoder's lock and posted back.
 * No check claims a WebView ran. Docs:
 * docs/M6-MEDIA-INTERCEPT-REQUEST.md.
 */
internal fun mediaInterceptRequestChecks(seed: File) {
    // --- 508. M6, media intercept request,
    // step 454 (docs/M6-MEDIA-INTERCEPT-
    // REQUEST.md).
    check("first present request reported both kinds") {
        mediaInterceptRequest(true, false, true, false) ==
            MediaInterceptRequest.REPORTED &&
            mediaInterceptRequest(true, false, false, false) ==
                MediaInterceptRequest.REPORTED
    }
    check("absent request ignored spends nothing") {
        mediaInterceptRequest(false, false, true, false) ==
            MediaInterceptRequest.IGNORED &&
            mediaInterceptRequest(false, false, false, false) ==
                MediaInterceptRequest.IGNORED &&
            mediaInterceptRequest(true, false, true, false) ==
                MediaInterceptRequest.REPORTED
    }
    check("repeat request stays silent") {
        mediaInterceptRequest(true, true, true, false) ==
            MediaInterceptRequest.IGNORED &&
            mediaInterceptRequest(true, true, false, false) ==
                MediaInterceptRequest.IGNORED
    }
    check("paused and kind change nothing") {
        mediaInterceptRequest(true, false, true, true) ==
            MediaInterceptRequest.REPORTED &&
            mediaInterceptRequest(true, false, false, true) ==
                MediaInterceptRequest.REPORTED &&
            mediaInterceptRequest(true, true, true, true) ==
                MediaInterceptRequest.IGNORED &&
            mediaInterceptRequest(false, false, false, true) ==
                MediaInterceptRequest.IGNORED
    }
    check("intercept lines name face and parcel") {
        mediaInterceptRequestStatusLine(
            2, true, MediaInterceptRequest.REPORTED,
        ) == "FACE 2 LOAD NOT INTERCEPTED" &&
            mediaInterceptRequestStatusLine(
                0, true, MediaInterceptRequest.REPORTED,
            ) == "FACE 0 LOAD NOT INTERCEPTED" &&
            mediaInterceptRequestStatusLine(
                0, false, MediaInterceptRequest.REPORTED,
            ) == "PARCEL LOAD NOT INTERCEPTED"
    }
    check("ignored request has no line") {
        mediaInterceptRequestStatusLine(
            2, true, MediaInterceptRequest.IGNORED,
        ) == "" &&
            mediaInterceptRequestStatusLine(
                0, false, MediaInterceptRequest.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing claims first posts current only") {
        val body = platform.substringAfterLast(
            "override fun shouldInterceptRequest(",
        ).substringBefore(
            "// Offscreen",
        )
        val inner = body.substringAfter(
            "): WebResourceResponse? {",
        )
        body.isNotEmpty() &&
            inner.contains("synchronized(decoder)") &&
            inner.contains("mediaInterceptRequest(") &&
            inner.contains(
                "MediaInterceptRequest.REPORTED",
            ) &&
            inner.contains("interceptRequestReported") &&
            inner.contains("handler.post") &&
            inner.contains("current(decoder)") &&
            inner.contains("onInterceptRequest(") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("standing answers null presence only") {
        val body = platform.substringAfterLast(
            "override fun shouldInterceptRequest(",
        ).substringBefore(
            "// Offscreen",
        )
        val inner = body.substringAfter(
            "): WebResourceResponse? {",
        )
        body.contains("request: WebResourceRequest?") &&
            inner.contains("request != null") &&
            inner.contains("return null") &&
            !inner.contains("request.") &&
            !inner.contains("request!!") &&
            !inner.contains("Log")
    }
    check("transport load null capture stands") {
        val body = platform.substringAfter(
            "transport.webViewClient =",
        ).substringAfter(
            "override fun shouldInterceptRequest(",
        ).substringBefore("handler.postDelayed(")
        val inner = body.substringAfter(
            "): WebResourceResponse? {",
        )
        body.isNotEmpty() &&
            inner.contains("return null") &&
            !inner.contains("capture(") &&
            !inner.contains("mediaInterceptRequest")
    }
    check("exactly two intercept overrides") {
        platform.split(
            "override fun shouldInterceptRequest(",
        ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaInterceptRequest(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onInterceptRequest = {") &&
            body.contains(
                "mediaInterceptRequestStatusLine(",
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
    check("decoder not stopped by an offered load") {
        val body = platform.substringAfterLast(
            "override fun shouldInterceptRequest(",
        ).substringBefore(
            "// Offscreen",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
    check("offered load carries no request content") {
        val body = platform.substringAfterLast(
            "override fun shouldInterceptRequest(",
        ).substringBefore(
            "// Offscreen",
        )
        !body.contains("requestHeaders") &&
            !body.contains("getMethod") &&
            !body.contains("url")
    }
}
