package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaQuotaExceeded
import app.linkpoint.quest.session.mediaQuotaExceeded
import app.linkpoint.quest.session.mediaQuotaExceededStatusLine
import java.io.File

/**
 * ProbeHarness section 503 (M6 step 449)
 * lives in its own file, like sections
 * 332-502. UNVERIFIED-ON-DEVICE.
 *
 * A media page's exceeded storage quota
 * is reported on the wearer's status
 * line the first time a decoder makes a
 * present one; repeats and absent
 * updaters stay silent, nothing is
 * granted, the decoder is not stopped,
 * and the transport's exceeded quota
 * neither reports nor closes its
 * capture. No check claims a WebView
 * ran. Docs:
 * docs/M6-MEDIA-QUOTA-EXCEEDED.md.
 */
internal fun mediaQuotaExceededChecks(seed: File) {
    // --- 503. M6, media quota exceeded,
    // step 449 (docs/M6-MEDIA-QUOTA-
    // EXCEEDED.md).
    check("first exceeded quota reported both kinds") {
        mediaQuotaExceeded(true, false, true, false) ==
            MediaQuotaExceeded.REPORTED &&
            mediaQuotaExceeded(true, false, false, false) ==
                MediaQuotaExceeded.REPORTED
    }
    check("repeat exceeded quota stays silent") {
        mediaQuotaExceeded(true, true, true, false) ==
            MediaQuotaExceeded.IGNORED &&
            mediaQuotaExceeded(true, true, false, false) ==
                MediaQuotaExceeded.IGNORED
    }
    check("absent updater stays silent") {
        mediaQuotaExceeded(false, false, true, false) ==
            MediaQuotaExceeded.IGNORED &&
            mediaQuotaExceeded(false, false, false, false) ==
                MediaQuotaExceeded.IGNORED
    }
    check("absent does not spend the first report") {
        // The model is stateless: an absent
        // updater is IGNORED and the caller
        // records nothing, so the first
        // present one still reports against
        // the same flag.
        mediaQuotaExceeded(false, false, true, false) ==
            MediaQuotaExceeded.IGNORED &&
            mediaQuotaExceeded(true, false, true, false) ==
                MediaQuotaExceeded.REPORTED
    }
    check("paused and kind change nothing") {
        mediaQuotaExceeded(true, false, true, true) ==
            MediaQuotaExceeded.REPORTED &&
            mediaQuotaExceeded(true, false, false, true) ==
                MediaQuotaExceeded.REPORTED &&
            mediaQuotaExceeded(true, true, true, true) ==
                MediaQuotaExceeded.IGNORED &&
            mediaQuotaExceeded(false, false, false, true) ==
                MediaQuotaExceeded.IGNORED
    }
    check("object quota line names face") {
        mediaQuotaExceededStatusLine(
            2, true, MediaQuotaExceeded.REPORTED,
        ) == "FACE 2 QUOTA EXCEEDED" &&
            mediaQuotaExceededStatusLine(
                0, true, MediaQuotaExceeded.REPORTED,
            ) == "FACE 0 QUOTA EXCEEDED"
    }
    check("parcel quota line names parcel") {
        mediaQuotaExceededStatusLine(
            0, false, MediaQuotaExceeded.REPORTED,
        ) == "PARCEL QUOTA EXCEEDED"
    }
    check("ignored quota has no line") {
        mediaQuotaExceededStatusLine(
            2, true, MediaQuotaExceeded.IGNORED,
        ) == "" &&
            mediaQuotaExceededStatusLine(
                0, false, MediaQuotaExceeded.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports current first only") {
        val body = platform.substringAfterLast(
            "override fun onExceededDatabaseQuota(",
        ).substringBefore(
            "// M6 step 420:",
        )
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            body.contains(
                "updater: WebStorage.QuotaUpdater?",
            ) &&
            inner.contains("current(decoder)") &&
            inner.contains("mediaQuotaExceeded(") &&
            inner.contains(
                "MediaQuotaExceeded.REPORTED",
            ) &&
            inner.contains("quotaExceededReported") &&
            inner.contains("onQuotaExceeded(") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("only presence read standing") {
        // Span ends at step 450: step 452's
        // getVisitedHistory override stands
        // after this one, and "visited"
        // itself contains the forbidden
        // substring below.
        val body = platform.substringAfterLast(
            "override fun onExceededDatabaseQuota(",
        ).substringBefore(
            "// M6 step 450:",
        )
        val inner = body.substringAfter(") {")
        inner.contains("updater != null") &&
            !inner.contains("updater.") &&
            !inner.contains("updater!!") &&
            !inner.contains("updateQuota") &&
            !inner.contains("site") &&
            !inner.contains("database") &&
            !inner.contains("Log")
    }
    check("transport quota ignored capture stands") {
        val body = platform.substringAfter(
            "transport.webChromeClient =",
        ).substringAfter(
            "override fun onExceededDatabaseQuota(",
        ).substringBefore("transport.webViewClient =")
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            !inner.contains("updater") &&
            !inner.contains("capture(") &&
            !inner.contains("onQuotaExceeded(") &&
            !inner.contains("mediaQuotaExceeded")
    }
    check("exactly two quota overrides") {
        platform.split(
            "override fun onExceededDatabaseQuota(",
        ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaQuotaExceeded(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onQuotaExceeded = {") &&
            body.contains(
                "mediaQuotaExceededStatusLine(",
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
    check("decoder not stopped by an exceeded quota") {
        val body = platform.substringAfterLast(
            "override fun onExceededDatabaseQuota(",
        ).substringBefore(
            "// M6 step 420:",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
}
