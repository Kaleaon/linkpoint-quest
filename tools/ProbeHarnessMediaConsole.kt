package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaConsole
import app.linkpoint.quest.session.mediaConsole
import app.linkpoint.quest.session.mediaConsoleStatusLine
import java.io.File

/**
 * ProbeHarness section 490 (M6 step 436)
 * lives in its own file, like sections
 * 332-489. UNVERIFIED-ON-DEVICE.
 *
 * A console ERROR is reported by level
 * only; chatter below ERROR is ignored,
 * the decoder is not stopped, and the
 * message text never rides the status
 * line. No check claims a WebView ran.
 * Docs: docs/M6-MEDIA-CONSOLE.md.
 */
internal fun mediaConsoleChecks(seed: File) {
    // --- 490. M6, media console error,
    // step 436 (docs/M6-MEDIA-
    // CONSOLE.md).
    check("error level reported any casing") {
        mediaConsole("ERROR", true, false) ==
            MediaConsole.REPORTED &&
            mediaConsole("error", false, false) ==
                MediaConsole.REPORTED &&
            mediaConsole("Error", true, false) ==
                MediaConsole.REPORTED
    }
    check("console chatter levels ignored") {
        mediaConsole("TIP", true, false) ==
            MediaConsole.IGNORED &&
            mediaConsole("LOG", true, false) ==
                MediaConsole.IGNORED &&
            mediaConsole("WARNING", false, false) ==
                MediaConsole.IGNORED &&
            mediaConsole("DEBUG", false, false) ==
                MediaConsole.IGNORED
    }
    check("absent and unknown levels ignored") {
        mediaConsole(null, true, false) ==
            MediaConsole.IGNORED &&
            mediaConsole("", true, false) ==
                MediaConsole.IGNORED &&
            mediaConsole("FATAL", false, false) ==
                MediaConsole.IGNORED &&
            mediaConsole("ERRORS", true, false) ==
                MediaConsole.IGNORED
    }
    check("paused and kind change nothing") {
        mediaConsole("ERROR", true, true) ==
            MediaConsole.REPORTED &&
            mediaConsole("ERROR", false, true) ==
                MediaConsole.REPORTED &&
            mediaConsole("LOG", true, true) ==
                MediaConsole.IGNORED &&
            mediaConsole(null, false, true) ==
                MediaConsole.IGNORED
    }
    check("object console lines name face") {
        mediaConsoleStatusLine(
            2, true, MediaConsole.REPORTED,
        ) == "FACE 2 CONSOLE ERROR" &&
            mediaConsoleStatusLine(
                0, true, MediaConsole.REPORTED,
            ) == "FACE 0 CONSOLE ERROR"
    }
    check("parcel console line names parcel") {
        mediaConsoleStatusLine(
            0, false, MediaConsole.REPORTED,
        ) == "PARCEL CONSOLE ERROR"
    }
    check("ignored line empty and no content rides") {
        mediaConsoleStatusLine(
            2, true, MediaConsole.IGNORED,
        ) == "" &&
            mediaConsoleStatusLine(
                0, false, MediaConsole.IGNORED,
            ) == "" &&
            !mediaConsoleStatusLine(
                2, true, MediaConsole.REPORTED,
            ).contains("://")
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports only error handled") {
        val body = platform.substringAfterLast(
            "override fun onConsoleMessage(",
        ).substringBefore(
            "// M6 step 420:",
        )
        body.isNotEmpty() &&
            body.contains("current(decoder)") &&
            body.contains("messageLevel()") &&
            body.contains("mediaConsole(") &&
            body.contains("MediaConsole.REPORTED") &&
            body.contains("onConsoleError(") &&
            body.contains("return true") &&
            !body.contains(".message()") &&
            !body.contains("sourceId") &&
            !body.contains("lineNumber") &&
            !body.contains("fail(") &&
            !body.contains("stopLoading")
    }
    check("transport error closes handled") {
        val body = platform.substringAfter(
            "transport.webChromeClient =",
        ).substringBefore("transport.webViewClient =")
            .substringAfter(
                "override fun onConsoleMessage(",
            )
        body.isNotEmpty() &&
            body.contains("messageLevel()") &&
            body.contains("mediaConsole(") &&
            body.contains("MediaConsole.REPORTED") &&
            body.contains("capture(null)") &&
            body.contains("return true") &&
            !body.contains(".message()") &&
            !body.contains("sourceId") &&
            !body.contains("lineNumber")
    }
    check("exactly two console overrides") {
        platform.split("override fun onConsoleMessage(")
            .size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaConsoleError(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onConsoleError = {") &&
            body.contains("mediaConsoleStatusLine(") &&
            body.contains("mediaControlsStatus = line") &&
            body.contains("mediaControlsStatusError = true") &&
            body.contains("touchStatus = line") &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia") &&
            !body.contains("viewerSession")
    }
}
