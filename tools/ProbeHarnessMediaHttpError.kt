package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaHttpError
import app.linkpoint.quest.session.mediaHttpError
import app.linkpoint.quest.session.mediaHttpErrorStatusLine
import java.io.File

/**
 * ProbeHarness section 489 (M6 step 435)
 * lives in its own file, like sections
 * 332-488. UNVERIFIED-ON-DEVICE.
 *
 * A main-frame HTTP error status is
 * reported by its numeric code only;
 * the decoder is not stopped and the
 * URL never rides the status line. No
 * check claims a WebView ran. Docs:
 * docs/M6-MEDIA-HTTP-ERROR.md.
 */
internal fun mediaHttpErrorChecks(seed: File) {
    // --- 489. M6, media HTTP error,
    // step 435 (docs/M6-MEDIA-HTTP-
    // ERROR.md).
    check("main frame error codes reported") {
        mediaHttpError(404, true, true, false) ==
            MediaHttpError.REPORTED &&
            mediaHttpError(500, true, true, false) ==
                MediaHttpError.REPORTED &&
            mediaHttpError(400, true, false, false) ==
                MediaHttpError.REPORTED &&
            mediaHttpError(599, true, false, false) ==
                MediaHttpError.REPORTED
    }
    check("subresource error codes ignored") {
        mediaHttpError(404, false, true, false) ==
            MediaHttpError.IGNORED &&
            mediaHttpError(500, false, false, false) ==
                MediaHttpError.IGNORED
    }
    check("non error codes ignored main frame") {
        mediaHttpError(200, true, true, false) ==
            MediaHttpError.IGNORED &&
            mediaHttpError(302, true, true, false) ==
                MediaHttpError.IGNORED &&
            mediaHttpError(399, true, true, false) ==
                MediaHttpError.IGNORED &&
            mediaHttpError(600, true, true, false) ==
                MediaHttpError.IGNORED
    }
    check("paused and kind change nothing") {
        mediaHttpError(404, true, true, true) ==
            MediaHttpError.REPORTED &&
            mediaHttpError(404, true, false, true) ==
                MediaHttpError.REPORTED &&
            mediaHttpError(404, false, true, true) ==
                MediaHttpError.IGNORED &&
            mediaHttpError(200, true, false, true) ==
                MediaHttpError.IGNORED
    }
    check("object http lines name face code") {
        mediaHttpErrorStatusLine(
            2, true, 404, MediaHttpError.REPORTED,
        ) == "FACE 2 HTTP 404" &&
            mediaHttpErrorStatusLine(
                0, true, 500, MediaHttpError.REPORTED,
            ) == "FACE 0 HTTP 500"
    }
    check("parcel http line names parcel code") {
        mediaHttpErrorStatusLine(
            0, false, 503, MediaHttpError.REPORTED,
        ) == "PARCEL HTTP 503"
    }
    check("ignored line empty and no url rides") {
        mediaHttpErrorStatusLine(
            2, true, 404, MediaHttpError.IGNORED,
        ) == "" &&
            mediaHttpErrorStatusLine(
                0, false, 404, MediaHttpError.IGNORED,
            ) == "" &&
            !mediaHttpErrorStatusLine(
                2, true, 404, MediaHttpError.REPORTED,
            ).contains("://")
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports only reported code") {
        val body = platform.substringAfterLast(
            "override fun onReceivedHttpError(",
        ).substringBefore(
            "// M6 step 429:",
        )
        body.isNotEmpty() &&
            body.contains("request?.isForMainFrame") &&
            body.contains("errorResponse?.statusCode") &&
            body.contains("mediaHttpError(") &&
            body.contains("MediaHttpError.REPORTED") &&
            body.contains("onHttpError(") &&
            !body.contains("fail(") &&
            !body.contains("stopLoading")
    }
    check("transport main frame closes refusal") {
        val body = platform.substringAfter(
            "transport.webViewClient =",
        ).substringBefore("handler.postDelayed(")
        body.contains("override fun onReceivedHttpError(") &&
            body.substringAfter(
                "override fun onReceivedHttpError(",
            ).contains("request?.isForMainFrame") &&
            body.substringAfter(
                "override fun onReceivedHttpError(",
            ).contains("capture(null)")
    }
    check("exactly two http error overrides") {
        platform.split("override fun onReceivedHttpError(")
            .size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaHttpError(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onHttpError = {") &&
            body.contains("mediaHttpErrorStatusLine(") &&
            body.contains("mediaControlsStatus = line") &&
            body.contains("mediaControlsStatusError = true") &&
            body.contains("touchStatus = line") &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia") &&
            !body.contains("viewerSession")
    }
}
