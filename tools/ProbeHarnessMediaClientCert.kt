package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaClientCert
import app.linkpoint.quest.session.mediaClientCert
import app.linkpoint.quest.session.mediaClientCertStatusLine
import java.io.File

/**
 * ProbeHarness section 485 (M6 step 431)
 * lives in its own file, like sections
 * 332-484. UNVERIFIED-ON-DEVICE.
 *
 * A media page whose server asks for a
 * client certificate is cancelled and
 * reported, never answered with a
 * certificate; the host and certificate
 * details never ride the status line.
 * No check claims a WebView ran. Docs:
 * docs/M6-MEDIA-CLIENT-CERT.md.
 */
internal fun mediaClientCertChecks(seed: File) {
    // --- 485. M6, media client cert,
    // step 431 (docs/M6-MEDIA-CLIENT-
    // CERT.md).
    check("client cert refused for every input") {
        mediaClientCert(true, false) ==
            MediaClientCert.REFUSED &&
            mediaClientCert(true, true) ==
                MediaClientCert.REFUSED &&
            mediaClientCert(false, false) ==
                MediaClientCert.REFUSED &&
            mediaClientCert(false, true) ==
                MediaClientCert.REFUSED
    }
    check("object client cert lines name face") {
        mediaClientCertStatusLine(
            2, true, MediaClientCert.REFUSED,
        ) == "FACE 2 CLIENT CERT REFUSED" &&
            mediaClientCertStatusLine(
                0, true, MediaClientCert.REFUSED,
            ) == "FACE 0 CLIENT CERT REFUSED"
    }
    check("parcel client cert line names parcel") {
        mediaClientCertStatusLine(
            0, false, MediaClientCert.REFUSED,
        ) == "PARCEL CLIENT CERT REFUSED"
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing client cancels cert, never proceeds") {
        val body = platform.substringAfter(
            "webView.webViewClient = object : WebViewClient() {",
        ).substringAfter(
            "override fun onReceivedClientCertRequest(",
        ).substringBefore(
            "override fun onRenderProcessGone(",
        )
        body.isNotEmpty() &&
            body.contains("request?.cancel()") &&
            body.contains("onClientCert(") &&
            body.contains("mediaClientCert(") &&
            !body.contains("request?.proceed(") &&
            !body.contains("request?.ignore()") &&
            !platform.contains(".proceed(") &&
            !platform.contains(".ignore()")
    }
    check("stale client cert cancelled before report gate") {
        val body = platform.substringAfter(
            "webView.webViewClient = object : WebViewClient() {",
        ).substringAfter(
            "override fun onReceivedClientCertRequest(",
        ).substringBefore(
            "override fun onRenderProcessGone(",
        )
        body.indexOf("request?.cancel()") in
            0 until body.indexOf("if (!current(decoder))")
    }
    check("transport client cert closes as refusal") {
        val body = platform.substringAfter(
            "transport.webViewClient =",
        ).substringBefore("handler.postDelayed(")
        body.contains(
            "override fun onReceivedClientCertRequest(",
        ) &&
            body.substringAfter(
                "override fun onReceivedClientCertRequest(",
            ).contains("request?.cancel()") &&
            body.substringAfter(
                "override fun onReceivedClientCertRequest(",
            ).contains("capture(null)")
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports client cert panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaClientCert(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onClientCert = {") &&
            body.contains("mediaClientCertStatusLine(") &&
            body.contains("mediaControlsStatus = line") &&
            body.contains("touchStatus = line")
    }
    check("activity client cert never navigates sim") {
        val body = activity.substringAfter(
            "private fun onMediaClientCert(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        body.isNotEmpty() &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia") &&
            !body.contains("viewerSession")
    }
}
