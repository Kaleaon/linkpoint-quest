package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaWindowClose
import app.linkpoint.quest.session.mediaWindowClose
import app.linkpoint.quest.session.mediaWindowCloseStatusLine
import java.io.File

/**
 * ProbeHarness section 478 (M6 step 424)
 * lives in its own file, like sections
 * 332-477. UNVERIFIED-ON-DEVICE.
 *
 * A media page's `window.close()` is
 * refused and reported, never silent:
 * the standing face is the wearer's
 * media surface, not the page's to
 * close, so object and parcel pages
 * alike stay standing and the sim is
 * never told. No check claims a
 * WebView ran.
 * Docs: docs/M6-MEDIA-WINDOW-CLOSE.md.
 */
internal fun mediaWindowCloseChecks(seed: File) {
    // --- 478. M6, media window close,
    // step 424 (docs/M6-MEDIA-WINDOW-
    // CLOSE.md).
    check("object page close is refused, playing or paused") {
        mediaWindowClose(
            objectMedia = true, paused = false,
        ) == MediaWindowClose.REFUSED &&
            mediaWindowClose(
                objectMedia = true, paused = true,
            ) == MediaWindowClose.REFUSED
    }
    check("parcel page close is refused, playing or paused") {
        mediaWindowClose(
            objectMedia = false, paused = false,
        ) == MediaWindowClose.REFUSED &&
            mediaWindowClose(
                objectMedia = false, paused = true,
            ) == MediaWindowClose.REFUSED
    }
    check("object refusal line names the face, no URL") {
        mediaWindowCloseStatusLine(
            2, objectMedia = true,
            MediaWindowClose.REFUSED,
        ) == "FACE 2 CLOSE REFUSED"
    }
    check("parcel refusal line names parcel media") {
        mediaWindowCloseStatusLine(
            0, objectMedia = false,
            MediaWindowClose.REFUSED,
        ) == "PARCEL CLOSE REFUSED"
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("platform close handler reports, moves nothing") {
        val body = platform.substringAfter(
            "override fun onCloseWindow(",
        ).substringBefore("webView.setDownloadListener")
        body.isNotEmpty() &&
            body.contains("if (!current(decoder)) return") &&
            body.contains("onWindowClose(") &&
            body.contains("mediaWindowClose(") &&
            body.contains("paused = decoder.paused") &&
            !body.contains("destroy()") &&
            !body.contains("stopLoading()") &&
            !body.contains("loadUrl(") &&
            !body.contains("onPageNavigation(")
    }
    check("close rides the standing chrome client") {
        val chrome = platform.substringAfter(
            "webView.webChromeClient = object : WebChromeClient() {",
        ).substringBefore("webView.setDownloadListener")
        chrome.contains("override fun onCreateWindow(") &&
            chrome.contains("override fun onCloseWindow(")
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports refusal, never navigates the sim") {
        val body = activity.substringAfter(
            "private fun onMediaWindowClose(",
        ).substringBefore("private fun onMediaHistoryRefused(")
        activity.contains("onWindowClose = {") &&
            body.isNotEmpty() &&
            body.contains("mediaWindowCloseStatusLine(") &&
            body.contains("mediaControlsStatus = line") &&
            body.contains("touchStatus = line") &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia")
    }
}
