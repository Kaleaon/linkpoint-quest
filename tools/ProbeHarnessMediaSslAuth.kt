package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaHttpAuth
import app.linkpoint.quest.session.MediaSslError
import app.linkpoint.quest.session.MediaSslErrorKind
import app.linkpoint.quest.session.mediaHttpAuth
import app.linkpoint.quest.session.mediaHttpAuthStatusLine
import app.linkpoint.quest.session.mediaSslError
import app.linkpoint.quest.session.mediaSslErrorKind
import app.linkpoint.quest.session.mediaSslErrorStatusLine
import java.io.File

/**
 * ProbeHarness section 484 (M6 step 430)
 * lives in its own file, like sections
 * 332-483. UNVERIFIED-ON-DEVICE.
 *
 * A media page's bad TLS certificate and
 * its HTTP auth challenge are cancelled
 * and reported, never proceeded past and
 * never answered with a credential; the
 * URL, host and realm never ride the
 * status line. No check claims a WebView
 * ran. Docs: docs/M6-MEDIA-SSL-AUTH.md.
 */
internal fun mediaSslAuthChecks(seed: File) {
    // --- 484. M6, media SSL / HTTP auth,
    // step 430 (docs/M6-MEDIA-SSL-AUTH.md).
    check("ssl primary errors classify by kind") {
        mediaSslErrorKind(0) ==
            MediaSslErrorKind.NOT_YET_VALID &&
            mediaSslErrorKind(1) ==
                MediaSslErrorKind.EXPIRED &&
            mediaSslErrorKind(2) ==
                MediaSslErrorKind.HOST_MISMATCH &&
            mediaSslErrorKind(3) ==
                MediaSslErrorKind.UNTRUSTED &&
            mediaSslErrorKind(4) ==
                MediaSslErrorKind.INVALID &&
            mediaSslErrorKind(5) ==
                MediaSslErrorKind.INVALID &&
            mediaSslErrorKind(-1) ==
                MediaSslErrorKind.INVALID &&
            mediaSslErrorKind(99) ==
                MediaSslErrorKind.INVALID
    }
    check("ssl error refused for every input") {
        MediaSslErrorKind.entries.all { kind ->
            mediaSslError(kind, true, false) ==
                MediaSslError.REFUSED &&
                mediaSslError(kind, true, true) ==
                    MediaSslError.REFUSED &&
                mediaSslError(kind, false, false) ==
                    MediaSslError.REFUSED &&
                mediaSslError(kind, false, true) ==
                    MediaSslError.REFUSED
        }
    }
    check("http auth refused for every input") {
        mediaHttpAuth(true, false) ==
            MediaHttpAuth.REFUSED &&
            mediaHttpAuth(true, true) ==
                MediaHttpAuth.REFUSED &&
            mediaHttpAuth(false, false) ==
                MediaHttpAuth.REFUSED &&
            mediaHttpAuth(false, true) ==
                MediaHttpAuth.REFUSED
    }
    check("object ssl lines name face and kind") {
        mediaSslErrorStatusLine(
            2, true, MediaSslErrorKind.EXPIRED,
            MediaSslError.REFUSED,
        ) == "FACE 2 SSL EXPIRED REFUSED" &&
            mediaSslErrorStatusLine(
                0, true,
                MediaSslErrorKind.HOST_MISMATCH,
                MediaSslError.REFUSED,
            ) == "FACE 0 SSL HOST MISMATCH REFUSED" &&
            mediaSslErrorStatusLine(
                1, true, MediaSslErrorKind.UNTRUSTED,
                MediaSslError.REFUSED,
            ) == "FACE 1 SSL UNTRUSTED REFUSED"
    }
    check("parcel ssl lines name parcel media") {
        mediaSslErrorStatusLine(
            0, false,
            MediaSslErrorKind.NOT_YET_VALID,
            MediaSslError.REFUSED,
        ) == "PARCEL SSL NOT YET VALID REFUSED" &&
            mediaSslErrorStatusLine(
                0, false, MediaSslErrorKind.INVALID,
                MediaSslError.REFUSED,
            ) == "PARCEL SSL INVALID REFUSED"
    }
    check("http auth lines name face or parcel") {
        mediaHttpAuthStatusLine(
            3, true, MediaHttpAuth.REFUSED,
        ) == "FACE 3 HTTP AUTH REFUSED" &&
            mediaHttpAuthStatusLine(
                0, false, MediaHttpAuth.REFUSED,
            ) == "PARCEL HTTP AUTH REFUSED"
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing client cancels ssl, never proceeds") {
        val body = platform.substringAfter(
            "webView.webViewClient = object : WebViewClient() {",
        ).substringAfter(
            "override fun onReceivedSslError(",
        ).substringBefore(
            "override fun onReceivedHttpAuthRequest(",
        )
        body.isNotEmpty() &&
            body.contains("handler?.cancel()") &&
            body.contains("onSslError(") &&
            body.contains("mediaSslErrorKind(") &&
            !body.contains("handler?.proceed()") &&
            !platform.contains(".proceed()")
    }
    check("standing client cancels auth, no credential") {
        val body = platform.substringAfter(
            "webView.webViewClient = object : WebViewClient() {",
        ).substringAfter(
            "override fun onReceivedHttpAuthRequest(",
        ).substringBefore(
            "override fun onRenderProcessGone(",
        )
        body.isNotEmpty() &&
            body.contains("handler?.cancel()") &&
            body.contains("onHttpAuth(") &&
            !body.contains("handler?.proceed(")
    }
    check("transport ssl and auth close as refusal") {
        val body = platform.substringAfter(
            "transport.webViewClient =",
        ).substringBefore("handler.postDelayed(")
        body.contains("override fun onReceivedSslError(") &&
            body.contains(
                "override fun onReceivedHttpAuthRequest(",
            ) &&
            body.split("handler?.cancel()").size >= 3 &&
            body.split("capture(null)").size >= 4
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports both, never navigates sim") {
        val ssl = activity.substringAfter(
            "private fun onMediaSslError(",
        ).substringBefore("private fun onMediaHttpAuth(")
        val auth = activity.substringAfter(
            "private fun onMediaHttpAuth(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onSslError = {") &&
            activity.contains("onHttpAuth = {") &&
            ssl.contains("mediaSslErrorStatusLine(") &&
            ssl.contains("mediaControlsStatus = line") &&
            ssl.contains("touchStatus = line") &&
            auth.contains("mediaHttpAuthStatusLine(") &&
            auth.contains("mediaControlsStatus = line") &&
            auth.contains("touchStatus = line") &&
            !ssl.contains("navigateMedia") &&
            !ssl.contains("controlMedia") &&
            !auth.contains("navigateMedia") &&
            !auth.contains("controlMedia")
    }
}
