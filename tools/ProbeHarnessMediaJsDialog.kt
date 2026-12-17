package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaJsDialog
import app.linkpoint.quest.session.MediaJsDialogKind
import app.linkpoint.quest.session.mediaJsDialog
import app.linkpoint.quest.session.mediaJsDialogStatusLine
import java.io.File

/**
 * ProbeHarness section 479 (M6 step 425)
 * lives in its own file, like sections
 * 332-478. UNVERIFIED-ON-DEVICE.
 *
 * A media page's JavaScript dialog is
 * refused and reported, never the
 * platform dialog on the offscreen
 * WebView wedging the script: alert is
 * acknowledged, confirm answers no,
 * prompt answers nothing, and neither
 * the page URL nor the dialog text
 * rides the status line. No check
 * claims a WebView ran.
 * Docs: docs/M6-MEDIA-JS-DIALOG.md.
 */
internal fun mediaJsDialogChecks(seed: File) {
    // --- 479. M6, media JS dialog,
    // step 425 (docs/M6-MEDIA-JS-
    // DIALOG.md).
    check("every dialog kind is refused, object playing") {
        MediaJsDialogKind.entries.all { kind ->
            mediaJsDialog(
                kind, objectMedia = true, paused = false,
            ) == MediaJsDialog.REFUSED
        }
    }
    check("every dialog kind is refused, parcel paused") {
        MediaJsDialogKind.entries.all { kind ->
            mediaJsDialog(
                kind, objectMedia = false, paused = true,
            ) == MediaJsDialog.REFUSED
        }
    }
    check("object refusal lines name face and kind, no text") {
        mediaJsDialogStatusLine(
            2, objectMedia = true,
            MediaJsDialogKind.ALERT, MediaJsDialog.REFUSED,
        ) == "FACE 2 ALERT REFUSED" &&
            mediaJsDialogStatusLine(
                0, objectMedia = true,
                MediaJsDialogKind.CONFIRM,
                MediaJsDialog.REFUSED,
            ) == "FACE 0 CONFIRM REFUSED" &&
            mediaJsDialogStatusLine(
                5, objectMedia = true,
                MediaJsDialogKind.PROMPT,
                MediaJsDialog.REFUSED,
            ) == "FACE 5 PROMPT REFUSED"
    }
    check("parcel refusal line names parcel media") {
        mediaJsDialogStatusLine(
            0, objectMedia = false,
            MediaJsDialogKind.ALERT, MediaJsDialog.REFUSED,
        ) == "PARCEL ALERT REFUSED"
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("platform resolves each dialog, reports, returns true") {
        val body = platform.substringAfter(
            "override fun onJsAlert(",
        ).substringBefore("webView.setDownloadListener")
        body.isNotEmpty() &&
            body.contains("result?.confirm()") &&
            body.contains("override fun onJsConfirm(") &&
            body.contains("override fun onJsPrompt(") &&
            body.contains("result?.cancel()") &&
            body.contains("MediaJsDialogKind.ALERT") &&
            body.contains("MediaJsDialogKind.CONFIRM") &&
            body.contains("MediaJsDialogKind.PROMPT") &&
            !body.contains("message!!") &&
            !body.contains("onPageNavigation(")
    }
    check("report is current-only, through the pure model") {
        val body = platform.substringAfter(
            "private fun reportJsDialog(",
        ).substringBefore("Route one captured new-window")
        body.isNotEmpty() &&
            body.contains("if (!current(decoder)) return") &&
            body.contains("onJsDialog(") &&
            body.contains("mediaJsDialog(") &&
            body.contains("paused = decoder.paused")
    }
    check("dialogs ride the standing chrome client") {
        val chrome = platform.substringAfter(
            "webView.webChromeClient = object : WebChromeClient() {",
        ).substringBefore("webView.setDownloadListener")
        chrome.contains("override fun onCreateWindow(") &&
            chrome.contains("override fun onCloseWindow(") &&
            chrome.contains("override fun onJsAlert(")
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports refusal, never navigates the sim") {
        val body = activity.substringAfter(
            "private fun onMediaJsDialog(",
        ).substringBefore("private fun onMediaHistoryRefused(")
        activity.contains("onJsDialog = {") &&
            body.isNotEmpty() &&
            body.contains("mediaJsDialogStatusLine(") &&
            body.contains("mediaControlsStatus = line") &&
            body.contains("touchStatus = line") &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia")
    }
}
