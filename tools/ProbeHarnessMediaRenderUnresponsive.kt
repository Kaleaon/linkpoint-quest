package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaRenderUnresponsive
import app.linkpoint.quest.session.mediaRenderUnresponsive
import app.linkpoint.quest.session.mediaRenderUnresponsiveStatusLine
import java.io.File

/**
 * ProbeHarness section 509 (M6 step 455)
 * lives in its own file, like sections
 * 332-508. UNVERIFIED-ON-DEVICE.
 *
 * A media page's renderer going
 * unresponsive is reported on the
 * wearer's status line the first time a
 * decoder is told; repeats stay silent,
 * the renderer is neither ended nor
 * read, the decoder is not stopped, the
 * responsive call reports nothing, and
 * the transport's renderer neither
 * reports nor closes its capture. No
 * check claims a WebView ran. Docs:
 * docs/M6-MEDIA-RENDER-UNRESPONSIVE.md.
 */
internal fun mediaRenderUnresponsiveChecks(seed: File) {
    // --- 509. M6, media render
    // unresponsive, step 455
    // (docs/M6-MEDIA-RENDER-
    // UNRESPONSIVE.md).
    check("first unresponsive reported both kinds") {
        mediaRenderUnresponsive(false, true, false) ==
            MediaRenderUnresponsive.REPORTED &&
            mediaRenderUnresponsive(false, false, false) ==
                MediaRenderUnresponsive.REPORTED
    }
    check("repeat unresponsive stays silent") {
        mediaRenderUnresponsive(true, true, false) ==
            MediaRenderUnresponsive.IGNORED &&
            mediaRenderUnresponsive(true, false, false) ==
                MediaRenderUnresponsive.IGNORED
    }
    check("paused and kind change nothing") {
        mediaRenderUnresponsive(false, true, true) ==
            MediaRenderUnresponsive.REPORTED &&
            mediaRenderUnresponsive(false, false, true) ==
                MediaRenderUnresponsive.REPORTED &&
            mediaRenderUnresponsive(true, true, true) ==
                MediaRenderUnresponsive.IGNORED &&
            mediaRenderUnresponsive(true, false, true) ==
                MediaRenderUnresponsive.IGNORED
    }
    check("unresponsive lines name face and parcel") {
        mediaRenderUnresponsiveStatusLine(
            2, true, MediaRenderUnresponsive.REPORTED,
        ) == "FACE 2 RENDERER UNRESPONSIVE" &&
            mediaRenderUnresponsiveStatusLine(
                0, true, MediaRenderUnresponsive.REPORTED,
            ) == "FACE 0 RENDERER UNRESPONSIVE" &&
            mediaRenderUnresponsiveStatusLine(
                0, false, MediaRenderUnresponsive.REPORTED,
            ) == "PARCEL RENDERER UNRESPONSIVE"
    }
    check("ignored unresponsive has no line") {
        mediaRenderUnresponsiveStatusLine(
            2, true, MediaRenderUnresponsive.IGNORED,
        ) == "" &&
            mediaRenderUnresponsiveStatusLine(
                0, false, MediaRenderUnresponsive.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports first current only") {
        val body = platform.substringAfterLast(
            "onRenderProcessUnresponsive(",
        ).substringBefore(
            "// Offscreen",
        )
        body.isNotEmpty() &&
            body.contains("current(decoder)") &&
            body.contains("mediaRenderUnresponsive(") &&
            body.contains(
                "MediaRenderUnresponsive.REPORTED",
            ) &&
            body.contains("renderUnresponsiveReported") &&
            body.contains("onRenderUnresponsive(") &&
            !body.contains("fail(") &&
            !body.contains("stopLoading") &&
            !body.contains("capture(null)")
    }
    check("standing renderer neither ended nor read") {
        val body = platform.substringAfterLast(
            "webView.setWebViewRenderProcessClient(",
        ).substringBefore(
            "// Offscreen",
        )
        body.contains("renderer: WebViewRenderProcess?") &&
            !body.contains("renderer.") &&
            !body.contains("renderer!!") &&
            !body.contains("terminate") &&
            !body.contains("Log")
    }
    check("responsive call reports nothing") {
        val body = platform.substringAfterLast(
            "onRenderProcessResponsive(",
        ).substringBefore(
            "// Offscreen",
        )
        body.isNotEmpty() &&
            !body.contains("onRenderUnresponsive(") &&
            !body.contains("mediaRenderUnresponsive(")
    }
    check("transport renderer ignored capture stands") {
        val body = platform.substringAfter(
            "transport.setWebViewRenderProcessClient(",
        ).substringBefore("handler.postDelayed(")
        body.isNotEmpty() &&
            body.contains("onRenderProcessUnresponsive(") &&
            body.contains("onRenderProcessResponsive(") &&
            !body.contains("capture(") &&
            !body.contains("mediaRenderUnresponsive") &&
            !body.contains("terminate")
    }
    check("exactly two render clients") {
        platform.split(
            "setWebViewRenderProcessClient(",
        ).size - 1 == 2 &&
            platform.split(
                "onRenderProcessUnresponsive(",
            ).size - 1 == 2 &&
            platform.split(
                "onRenderProcessResponsive(",
            ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaRenderUnresponsive(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onRenderUnresponsive = {") &&
            body.contains(
                "mediaRenderUnresponsiveStatusLine(",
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
    check("decoder not stopped by unresponsive") {
        val body = platform.substringAfterLast(
            "webView.setWebViewRenderProcessClient(",
        ).substringBefore(
            "// Offscreen",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
    check("unresponsive carries no page content") {
        val body = platform.substringAfterLast(
            "webView.setWebViewRenderProcessClient(",
        ).substringBefore(
            "// Offscreen",
        )
        !body.contains("url") &&
            !body.contains("title") &&
            !body.contains("getWebViewRenderProcess")
    }
}
