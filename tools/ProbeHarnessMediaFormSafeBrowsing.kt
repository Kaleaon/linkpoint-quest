package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaFormResubmission
import app.linkpoint.quest.session.MediaSafeBrowsing
import app.linkpoint.quest.session.MediaSafeBrowsingKind
import app.linkpoint.quest.session.mediaFormResubmission
import app.linkpoint.quest.session.mediaFormResubmissionStatusLine
import app.linkpoint.quest.session.mediaSafeBrowsing
import app.linkpoint.quest.session.mediaSafeBrowsingKind
import app.linkpoint.quest.session.mediaSafeBrowsingStatusLine
import java.io.File

/**
 * ProbeHarness section 486 (M6 step 432)
 * lives in its own file, like sections
 * 332-485. UNVERIFIED-ON-DEVICE.
 *
 * A form resubmission is refused
 * (dontResend, never replayed) and a
 * Safe Browsing hit is refused
 * (backToSafety, never proceed or the
 * interstitial); both reported, the URL
 * and form data never riding the line.
 * No check claims a WebView ran. Docs:
 * docs/M6-MEDIA-FORM-SAFEBROWSING.md.
 */
internal fun mediaFormSafeBrowsingChecks(seed: File) {
    // --- 486. M6, media form resubmit +
    // Safe Browsing, step 432 (docs/M6-
    // MEDIA-FORM-SAFEBROWSING.md).
    check("form resubmit refused for every input") {
        mediaFormResubmission(true, false) ==
            MediaFormResubmission.REFUSED &&
            mediaFormResubmission(true, true) ==
                MediaFormResubmission.REFUSED &&
            mediaFormResubmission(false, false) ==
                MediaFormResubmission.REFUSED &&
            mediaFormResubmission(false, true) ==
                MediaFormResubmission.REFUSED
    }
    check("object form resubmit lines name face") {
        mediaFormResubmissionStatusLine(
            2, true, MediaFormResubmission.REFUSED,
        ) == "FACE 2 FORM RESUBMIT REFUSED" &&
            mediaFormResubmissionStatusLine(
                0, true, MediaFormResubmission.REFUSED,
            ) == "FACE 0 FORM RESUBMIT REFUSED"
    }
    check("parcel form resubmit line names parcel") {
        mediaFormResubmissionStatusLine(
            0, false, MediaFormResubmission.REFUSED,
        ) == "PARCEL FORM RESUBMIT REFUSED"
    }
    check("safe browsing kinds map platform codes") {
        mediaSafeBrowsingKind(0) ==
            MediaSafeBrowsingKind.UNKNOWN &&
            mediaSafeBrowsingKind(1) ==
                MediaSafeBrowsingKind.MALWARE &&
            mediaSafeBrowsingKind(2) ==
                MediaSafeBrowsingKind.PHISHING &&
            mediaSafeBrowsingKind(3) ==
                MediaSafeBrowsingKind.UNWANTED_SOFTWARE &&
            mediaSafeBrowsingKind(4) ==
                MediaSafeBrowsingKind.BILLING &&
            mediaSafeBrowsingKind(99) ==
                MediaSafeBrowsingKind.UNKNOWN &&
            mediaSafeBrowsingKind(-1) ==
                MediaSafeBrowsingKind.UNKNOWN
    }
    check("safe browsing refused for every input") {
        MediaSafeBrowsingKind.entries.all { kind ->
            mediaSafeBrowsing(true, false, kind) ==
                MediaSafeBrowsing.REFUSED &&
                mediaSafeBrowsing(false, true, kind) ==
                    MediaSafeBrowsing.REFUSED
        }
    }
    check("object safe browsing lines name face kind") {
        mediaSafeBrowsingStatusLine(
            3, true, MediaSafeBrowsingKind.PHISHING,
            MediaSafeBrowsing.REFUSED,
        ) == "FACE 3 SAFE BROWSING PHISHING REFUSED" &&
            mediaSafeBrowsingStatusLine(
                1, true,
                MediaSafeBrowsingKind.UNWANTED_SOFTWARE,
                MediaSafeBrowsing.REFUSED,
            ) == "FACE 1 SAFE BROWSING " +
                "UNWANTED SOFTWARE REFUSED"
    }
    check("parcel safe browsing line names parcel") {
        mediaSafeBrowsingStatusLine(
            0, false, MediaSafeBrowsingKind.MALWARE,
            MediaSafeBrowsing.REFUSED,
        ) == "PARCEL SAFE BROWSING MALWARE REFUSED"
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing client refuses resubmit and hit") {
        val body = platform.substringAfter(
            "webView.webViewClient = object : WebViewClient() {",
        ).substringAfter(
            "override fun onFormResubmission(",
        ).substringBefore(
            "override fun onRenderProcessGone(",
        )
        body.isNotEmpty() &&
            body.contains("dontResend?.sendToTarget()") &&
            body.contains("onFormResubmission(") &&
            body.contains("override fun onSafeBrowsingHit(") &&
            body.contains("callback?.backToSafety(true)") &&
            body.contains("onSafeBrowsing(") &&
            body.contains("mediaSafeBrowsingKind(threatType)") &&
            !platform.contains("resend?.sendToTarget()") &&
            !platform.contains(".proceed(") &&
            !platform.contains("showInterstitial")
    }
    check("stale refusals land before report gates") {
        val body = platform.substringAfter(
            "webView.webViewClient = object : WebViewClient() {",
        ).substringAfter(
            "override fun onFormResubmission(",
        ).substringBefore(
            "override fun onRenderProcessGone(",
        )
        body.indexOf("dontResend?.sendToTarget()") in
            0 until body.indexOf("if (!current(decoder))") &&
            body.indexOf("callback?.backToSafety(true)") in
                body.indexOf("override fun onSafeBrowsingHit(") until
                body.lastIndexOf("if (!current(decoder))")
    }
    check("transport refusals close as refusal") {
        val body = platform.substringAfter(
            "transport.webViewClient =",
        ).substringBefore("handler.postDelayed(")
        body.contains("override fun onFormResubmission(") &&
            body.contains("override fun onSafeBrowsingHit(") &&
            body.substringAfter(
                "override fun onFormResubmission(",
            ).contains("dontResend?.sendToTarget()") &&
            body.substringAfter(
                "override fun onSafeBrowsingHit(",
            ).contains("callback?.backToSafety(true)") &&
            body.substringAfter(
                "override fun onSafeBrowsingHit(",
            ).contains("capture(null)")
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports both panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaFormResubmission(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onFormResubmission = {") &&
            activity.contains("onSafeBrowsing = {") &&
            body.contains("mediaFormResubmissionStatusLine(") &&
            body.contains("mediaSafeBrowsingStatusLine(") &&
            body.contains("mediaControlsStatus = line") &&
            body.contains("touchStatus = line")
    }
    check("activity handlers never navigate sim") {
        val body = activity.substringAfter(
            "private fun onMediaFormResubmission(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        body.isNotEmpty() &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia") &&
            !body.contains("viewerSession")
    }
}
