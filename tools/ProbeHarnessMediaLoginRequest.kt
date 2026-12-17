package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaLoginRequest
import app.linkpoint.quest.session.mediaLoginRequest
import app.linkpoint.quest.session.mediaLoginRequestStatusLine
import java.io.File

/**
 * ProbeHarness section 491 (M6 step 437)
 * lives in its own file, like sections
 * 332-490. UNVERIFIED-ON-DEVICE.
 *
 * An automatic login request is always
 * refused and reported: no auto-login
 * is attempted, no credential is
 * supplied, the decoder is not stopped,
 * and the realm / account / args never
 * ride the status line. No check claims
 * a WebView ran.
 * Docs: docs/M6-MEDIA-LOGIN-REQUEST.md.
 */
internal fun mediaLoginRequestChecks(seed: File) {
    // --- 491. M6, media login request,
    // step 437 (docs/M6-MEDIA-
    // LOGIN-REQUEST.md).
    check("login request always refused") {
        mediaLoginRequest(true, false) ==
            MediaLoginRequest.REFUSED &&
            mediaLoginRequest(false, false) ==
                MediaLoginRequest.REFUSED
    }
    check("paused and kind change nothing") {
        mediaLoginRequest(true, true) ==
            MediaLoginRequest.REFUSED &&
            mediaLoginRequest(false, true) ==
                MediaLoginRequest.REFUSED
    }
    check("object login lines name face") {
        mediaLoginRequestStatusLine(
            2, true, MediaLoginRequest.REFUSED,
        ) == "FACE 2 LOGIN REFUSED" &&
            mediaLoginRequestStatusLine(
                0, true, MediaLoginRequest.REFUSED,
            ) == "FACE 0 LOGIN REFUSED"
    }
    check("parcel login line names parcel") {
        mediaLoginRequestStatusLine(
            0, false, MediaLoginRequest.REFUSED,
        ) == "PARCEL LOGIN REFUSED"
    }
    check("no realm account or url rides line") {
        val line = mediaLoginRequestStatusLine(
            2, true, MediaLoginRequest.REFUSED,
        )
        !line.contains("://") &&
            !line.contains("@") &&
            line == "FACE 2 LOGIN REFUSED"
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing refuses reports current only") {
        val body = platform.substringAfterLast(
            "override fun onReceivedLoginRequest(",
        ).substringBefore(
            "// M6 step 429:",
        )
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            body.contains("realm: String?") &&
            body.contains("account: String?") &&
            body.contains("args: String?") &&
            inner.contains("current(decoder)") &&
            inner.contains("mediaLoginRequest(") &&
            inner.contains("onLoginRequest(") &&
            !inner.contains("realm") &&
            !inner.contains("account") &&
            !inner.contains("args") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("transport login closes as refusal") {
        val body = platform.substringAfter(
            "transport.webViewClient =",
        ).substringAfter(
            "override fun onReceivedLoginRequest(",
        ).substringBefore("handler.postDelayed(")
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            inner.contains("capture(null)") &&
            !inner.contains("realm") &&
            !inner.contains("account") &&
            !inner.contains("args")
    }
    check("exactly two login overrides") {
        platform.split(
            "override fun onReceivedLoginRequest(",
        ).size - 1 == 2
    }
    check("no account store or credential path") {
        !platform.contains("AccountManager") &&
            !platform.contains("getPassword") &&
            !platform.contains(
                "setHttpAuthUsernamePassword",
            )
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaLoginRequest(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onLoginRequest = {") &&
            body.contains(
                "mediaLoginRequestStatusLine(",
            ) &&
            body.contains("mediaControlsStatus = line") &&
            body.contains(
                "mediaControlsStatusError = true",
            ) &&
            body.contains("touchStatus = line") &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia") &&
            !body.contains("viewerSession")
    }
    check("decoder not stopped by refusal") {
        val body = platform.substringAfterLast(
            "override fun onReceivedLoginRequest(",
        ).substringBefore(
            "// M6 step 429:",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
}
