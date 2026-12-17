package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaFileChooser
import app.linkpoint.quest.session.mediaFileChooser
import app.linkpoint.quest.session.mediaFileChooserStatusLine
import java.io.File

/**
 * ProbeHarness section 481 (M6 step 427)
 * lives in its own file, like sections
 * 332-480. UNVERIFIED-ON-DEVICE.
 *
 * A media page's file-chooser ask is
 * refused and reported, never shown
 * and never silent: the wearer's files
 * are not handed to a media-prim page,
 * and neither a filename nor the page
 * URL rides the status line. No check
 * claims a WebView ran.
 * Docs: docs/M6-MEDIA-FILE-CHOOSER.md.
 */
internal fun mediaFileChooserChecks(seed: File) {
    // --- 481. M6, media file chooser,
    // step 427 (docs/M6-MEDIA-FILE-
    // CHOOSER.md).
    check("file chooser refused, object playing") {
        mediaFileChooser(
            objectMedia = true, paused = false,
        ) == MediaFileChooser.REFUSED &&
            mediaFileChooser(
                objectMedia = true, paused = true,
            ) == MediaFileChooser.REFUSED
    }
    check("file chooser refused, parcel paused") {
        mediaFileChooser(
            objectMedia = false, paused = true,
        ) == MediaFileChooser.REFUSED &&
            mediaFileChooser(
                objectMedia = false, paused = false,
            ) == MediaFileChooser.REFUSED
    }
    check("object refusal line names the face") {
        mediaFileChooserStatusLine(
            2, objectMedia = true,
            MediaFileChooser.REFUSED,
        ) == "FACE 2 FILE CHOOSER REFUSED" &&
            mediaFileChooserStatusLine(
                0, objectMedia = true,
                MediaFileChooser.REFUSED,
            ) == "FACE 0 FILE CHOOSER REFUSED"
    }
    check("parcel refusal line names parcel media") {
        mediaFileChooserStatusLine(
            0, objectMedia = false,
            MediaFileChooser.REFUSED,
        ) == "PARCEL FILE CHOOSER REFUSED"
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("platform refuses the chooser, delivers no file") {
        val body = platform.substringAfter(
            "override fun onShowFileChooser(",
        ).substringBefore("webView.setDownloadListener")
        body.isNotEmpty() &&
            body.contains("reportFileChooser(decoder)") &&
            body.contains("return false") &&
            !body.contains("onReceiveValue") &&
            !body.contains("acceptTypes") &&
            !body.contains("isCaptureEnabled") &&
            !body.contains("onPageNavigation(")
    }
    check("report is current-only, through the pure model") {
        val body = platform.substringAfter(
            "private fun reportFileChooser(",
        ).substringBefore("Route one captured new-window")
        body.isNotEmpty() &&
            body.contains("if (!current(decoder)) return") &&
            body.contains("onFileChooser(") &&
            body.contains("mediaFileChooser(") &&
            body.contains("paused = decoder.paused")
    }
    check("chooser ask rides the standing chrome client") {
        val chrome = platform.substringAfter(
            "webView.webChromeClient = object : WebChromeClient() {",
        ).substringBefore("webView.setDownloadListener")
        chrome.contains(
            "override fun onPermissionRequest(",
        ) &&
            chrome.contains(
                "override fun onShowFileChooser(",
            )
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports refusal, never navigates the sim") {
        val body = activity.substringAfter(
            "private fun onMediaFileChooser(",
        ).substringBefore("private fun onMediaHistoryRefused(")
        activity.contains("onFileChooser = {") &&
            body.isNotEmpty() &&
            body.contains("mediaFileChooserStatusLine(") &&
            body.contains("mediaControlsStatus = line") &&
            body.contains("touchStatus = line") &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia")
    }
}
