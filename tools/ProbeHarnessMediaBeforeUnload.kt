package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaBeforeUnload
import app.linkpoint.quest.session.mediaBeforeUnload
import app.linkpoint.quest.session.mediaBeforeUnloadStatusLine
import java.io.File

/**
 * ProbeHarness section 482 (M6 step 428)
 * lives in its own file, like sections
 * 332-481. UNVERIFIED-ON-DEVICE.
 *
 * A media page's beforeunload guard is
 * refused and reported, never shown and
 * never holding the wearer: the unload
 * proceeds, and neither the page URL nor
 * the handler's message rides the status
 * line. No check claims a WebView ran.
 * Docs: docs/M6-MEDIA-BEFOREUNLOAD.md.
 */
internal fun mediaBeforeUnloadChecks(seed: File) {
    // --- 482. M6, media beforeunload,
    // step 428 (docs/M6-MEDIA-
    // BEFOREUNLOAD.md).
    check("beforeunload refused, object playing") {
        mediaBeforeUnload(
            objectMedia = true, paused = false,
        ) == MediaBeforeUnload.REFUSED &&
            mediaBeforeUnload(
                objectMedia = true, paused = true,
            ) == MediaBeforeUnload.REFUSED
    }
    check("beforeunload refused, parcel paused") {
        mediaBeforeUnload(
            objectMedia = false, paused = true,
        ) == MediaBeforeUnload.REFUSED &&
            mediaBeforeUnload(
                objectMedia = false, paused = false,
            ) == MediaBeforeUnload.REFUSED
    }
    check("object refusal line names the face") {
        mediaBeforeUnloadStatusLine(
            2, objectMedia = true,
            MediaBeforeUnload.REFUSED,
        ) == "FACE 2 BEFOREUNLOAD REFUSED" &&
            mediaBeforeUnloadStatusLine(
                0, objectMedia = true,
                MediaBeforeUnload.REFUSED,
            ) == "FACE 0 BEFOREUNLOAD REFUSED"
    }
    check("parcel refusal line names parcel media") {
        mediaBeforeUnloadStatusLine(
            0, objectMedia = false,
            MediaBeforeUnload.REFUSED,
        ) == "PARCEL BEFOREUNLOAD REFUSED"
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("platform confirms unload, returns handled") {
        val body = platform.substringAfter(
            "override fun onJsBeforeUnload(",
        ).substringBefore("webView.setDownloadListener")
        body.isNotEmpty() &&
            body.contains("result?.confirm()") &&
            body.contains("reportBeforeUnload(decoder)") &&
            body.contains("return true") &&
            !body.contains("result?.cancel()") &&
            !body.contains("onPageNavigation(")
    }
    check("report is current-only, through the pure model") {
        val body = platform.substringAfter(
            "private fun reportBeforeUnload(",
        ).substringBefore("Route one captured new-window")
        body.isNotEmpty() &&
            body.contains("if (!current(decoder)) return") &&
            body.contains("onBeforeUnload(") &&
            body.contains("mediaBeforeUnload(") &&
            body.contains("paused = decoder.paused")
    }
    check("beforeunload rides the standing chrome client") {
        val chrome = platform.substringAfter(
            "webView.webChromeClient = object : WebChromeClient() {",
        ).substringBefore("webView.setDownloadListener")
        chrome.contains(
            "override fun onShowFileChooser(",
        ) &&
            chrome.contains(
                "override fun onJsBeforeUnload(",
            )
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports refusal, never navigates the sim") {
        val body = activity.substringAfter(
            "private fun onMediaBeforeUnload(",
        ).substringBefore("private fun onMediaHistoryRefused(")
        activity.contains("onBeforeUnload = {") &&
            body.isNotEmpty() &&
            body.contains("mediaBeforeUnloadStatusLine(") &&
            body.contains("mediaControlsStatus = line") &&
            body.contains("touchStatus = line") &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia")
    }
}
