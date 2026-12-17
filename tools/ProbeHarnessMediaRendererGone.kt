package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaRendererGone
import app.linkpoint.quest.session.mediaRendererGone
import app.linkpoint.quest.session.mediaRendererGoneStatusLine
import java.io.File

/**
 * ProbeHarness section 483 (M6 step 429)
 * lives in its own file, like sections
 * 332-482. UNVERIFIED-ON-DEVICE.
 *
 * A media page's renderer death is
 * handled, never fatal to the app: the
 * decoder retires through the failure
 * path and the wearer is told crashed
 * vs killed; the page URL never rides
 * the status line. No check claims a
 * WebView ran.
 * Docs: docs/M6-MEDIA-RENDERER-GONE.md.
 */
internal fun mediaRendererGoneChecks(seed: File) {
    // --- 483. M6, media renderer gone,
    // step 429 (docs/M6-MEDIA-
    // RENDERER-GONE.md).
    check("renderer crash classifies crashed") {
        mediaRendererGone(didCrash = true) ==
            MediaRendererGone.CRASHED
    }
    check("renderer system kill classifies killed") {
        mediaRendererGone(didCrash = false) ==
            MediaRendererGone.KILLED
    }
    check("object crash line names the face") {
        mediaRendererGoneStatusLine(
            2, objectMedia = true,
            MediaRendererGone.CRASHED,
        ) == "FACE 2 RENDERER CRASHED" &&
            mediaRendererGoneStatusLine(
                0, objectMedia = true,
                MediaRendererGone.CRASHED,
            ) == "FACE 0 RENDERER CRASHED"
    }
    check("object kill line names the face") {
        mediaRendererGoneStatusLine(
            3, objectMedia = true,
            MediaRendererGone.KILLED,
        ) == "FACE 3 RENDERER KILLED"
    }
    check("parcel lines name parcel media") {
        mediaRendererGoneStatusLine(
            0, objectMedia = false,
            MediaRendererGone.CRASHED,
        ) == "PARCEL RENDERER CRASHED" &&
            mediaRendererGoneStatusLine(
                0, objectMedia = false,
                MediaRendererGone.KILLED,
            ) == "PARCEL RENDERER KILLED"
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing client handles death, retires decoder") {
        val body = platform.substringAfter(
            "webView.webViewClient = object : WebViewClient() {",
        ).substringAfter(
            "override fun onRenderProcessGone(",
        ).substringBefore("Offscreen: measured")
        body.isNotEmpty() &&
            body.contains("onRendererGone(") &&
            body.contains("detail?.didCrash() == true") &&
            body.contains("fail(decoder)") &&
            body.contains("return true") &&
            !body.contains("return false")
    }
    check("stale decoder destroyed, reports nothing") {
        val body = platform.substringAfter(
            "webView.webViewClient = object : WebViewClient() {",
        ).substringAfter(
            "override fun onRenderProcessGone(",
        ).substringBefore("Offscreen: measured")
        body.contains("runCatching { view?.destroy() }") &&
            body.indexOf("onRendererGone(") <
            body.indexOf("runCatching { view?.destroy() }")
    }
    check("transport death handled as a refusal") {
        val body = platform.substringAfter(
            "transport.webViewClient =",
        ).substringBefore("handler.postDelayed(")
        body.contains("override fun onRenderProcessGone(") &&
            body.contains("capture(null)") &&
            body.contains("return true")
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports death, never navigates the sim") {
        val body = activity.substringAfter(
            "private fun onMediaRendererGone(",
        ).substringBefore("private fun onMediaHistoryRefused(")
        activity.contains("onRendererGone = {") &&
            body.isNotEmpty() &&
            body.contains("mediaRendererGoneStatusLine(") &&
            body.contains("mediaControlsStatus = line") &&
            body.contains("touchStatus = line") &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia")
    }
}
