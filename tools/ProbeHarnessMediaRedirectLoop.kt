package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaRedirectLoop
import app.linkpoint.quest.session.mediaRedirectLoop
import app.linkpoint.quest.session.mediaRedirectLoopStatusLine
import java.io.File

/**
 * ProbeHarness section 488 (M6 step 434)
 * lives in its own file, like sections
 * 332-487. UNVERIFIED-ON-DEVICE.
 *
 * A redirect loop is refused (the cancel
 * message sent, the continue message
 * never sent) and reported; the URL
 * never rides the status line. No check
 * claims a WebView ran. Docs:
 * docs/M6-MEDIA-REDIRECT-LOOP.md.
 */
internal fun mediaRedirectLoopChecks(seed: File) {
    // --- 488. M6, media redirect loop,
    // step 434 (docs/M6-MEDIA-
    // REDIRECT-LOOP.md).
    check("redirect loop refused for every input") {
        mediaRedirectLoop(true, false) ==
            MediaRedirectLoop.REFUSED &&
            mediaRedirectLoop(true, true) ==
                MediaRedirectLoop.REFUSED &&
            mediaRedirectLoop(false, false) ==
                MediaRedirectLoop.REFUSED &&
            mediaRedirectLoop(false, true) ==
                MediaRedirectLoop.REFUSED
    }
    check("object redirect lines name face") {
        mediaRedirectLoopStatusLine(
            2, true, MediaRedirectLoop.REFUSED,
        ) == "FACE 2 REDIRECT LOOP REFUSED" &&
            mediaRedirectLoopStatusLine(
                0, true, MediaRedirectLoop.REFUSED,
            ) == "FACE 0 REDIRECT LOOP REFUSED"
    }
    check("parcel redirect line names parcel") {
        mediaRedirectLoopStatusLine(
            0, false, MediaRedirectLoop.REFUSED,
        ) == "PARCEL REDIRECT LOOP REFUSED"
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing client cancels and reports") {
        val body = platform.substringAfterLast(
            "override fun onTooManyRedirects(",
        ).substringBefore(
            "// M6 step 429:",
        )
        body.isNotEmpty() &&
            body.contains("cancelMsg?.sendToTarget()") &&
            body.contains("onRedirectLoop(") &&
            body.contains("mediaRedirectLoop(")
    }
    check("stale cancel lands before report gate") {
        val body = platform.substringAfterLast(
            "override fun onTooManyRedirects(",
        ).substringBefore(
            "// M6 step 429:",
        )
        body.indexOf("cancelMsg?.sendToTarget()") in
            0 until body.indexOf("if (!current(decoder))")
    }
    check("continue message never sent anywhere") {
        !platform.contains("continueMsg?.sendToTarget()") &&
            !platform.contains("continueMsg.sendToTarget()")
    }
    check("transport refusal closes as refusal") {
        val body = platform.substringAfter(
            "transport.webViewClient =",
        ).substringBefore("handler.postDelayed(")
        body.contains("override fun onTooManyRedirects(") &&
            body.substringAfter(
                "override fun onTooManyRedirects(",
            ).contains("cancelMsg?.sendToTarget()") &&
            body.substringAfter(
                "override fun onTooManyRedirects(",
            ).contains("capture(null)")
    }
    check("exactly two redirect overrides stand") {
        platform.split("override fun onTooManyRedirects(")
            .size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaRedirectLoop(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onRedirectLoop = {") &&
            body.contains("mediaRedirectLoopStatusLine(") &&
            body.contains("mediaControlsStatus = line") &&
            body.contains("touchStatus = line")
    }
    check("activity handler never navigates sim") {
        val body = activity.substringAfter(
            "private fun onMediaRedirectLoop(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        body.isNotEmpty() &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia") &&
            !body.contains("viewerSession")
    }
}
