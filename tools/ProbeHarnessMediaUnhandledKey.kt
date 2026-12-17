package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaUnhandledKey
import app.linkpoint.quest.session.mediaUnhandledKey
import app.linkpoint.quest.session.mediaUnhandledKeyStatusLine
import java.io.File

/**
 * ProbeHarness section 500 (M6 step 446)
 * lives in its own file, like sections
 * 332-499. UNVERIFIED-ON-DEVICE.
 *
 * A media page's unhandled key is
 * reported on the wearer's status line
 * the first time a decoder makes a
 * present one; repeats and absent
 * events stay silent, the decoder is
 * not stopped, and the transport's
 * unhandled key neither reports nor
 * closes its capture. No check claims
 * a WebView ran. Docs:
 * docs/M6-MEDIA-UNHANDLED-KEY.md.
 */
internal fun mediaUnhandledKeyChecks(seed: File) {
    // --- 500. M6, media unhandled key,
    // step 446
    // (docs/M6-MEDIA-UNHANDLED-KEY.md).
    check("first unhandled key reported both kinds") {
        mediaUnhandledKey(true, false, true, false) ==
            MediaUnhandledKey.REPORTED &&
            mediaUnhandledKey(true, false, false, false) ==
                MediaUnhandledKey.REPORTED
    }
    check("repeat unhandled key stays silent") {
        mediaUnhandledKey(true, true, true, false) ==
            MediaUnhandledKey.IGNORED &&
            mediaUnhandledKey(true, true, false, false) ==
                MediaUnhandledKey.IGNORED
    }
    check("absent event stays silent") {
        mediaUnhandledKey(false, false, true, false) ==
            MediaUnhandledKey.IGNORED &&
            mediaUnhandledKey(false, false, false, false) ==
                MediaUnhandledKey.IGNORED
    }
    check("absent does not spend the first report") {
        // The model is stateless: an absent
        // event is IGNORED and the caller
        // records nothing, so the first
        // present one still reports against
        // the same flag.
        mediaUnhandledKey(false, false, true, false) ==
            MediaUnhandledKey.IGNORED &&
            mediaUnhandledKey(true, false, true, false) ==
                MediaUnhandledKey.REPORTED
    }
    check("paused and kind change nothing") {
        mediaUnhandledKey(true, false, true, true) ==
            MediaUnhandledKey.REPORTED &&
            mediaUnhandledKey(true, false, false, true) ==
                MediaUnhandledKey.REPORTED &&
            mediaUnhandledKey(true, true, true, true) ==
                MediaUnhandledKey.IGNORED &&
            mediaUnhandledKey(false, false, false, true) ==
                MediaUnhandledKey.IGNORED
    }
    check("object unhandled line names face") {
        mediaUnhandledKeyStatusLine(
            2, true, MediaUnhandledKey.REPORTED,
        ) == "FACE 2 KEY UNHANDLED" &&
            mediaUnhandledKeyStatusLine(
                0, true, MediaUnhandledKey.REPORTED,
            ) == "FACE 0 KEY UNHANDLED"
    }
    check("parcel unhandled line names parcel") {
        mediaUnhandledKeyStatusLine(
            0, false, MediaUnhandledKey.REPORTED,
        ) == "PARCEL KEY UNHANDLED"
    }
    check("ignored unhandled key has no line") {
        mediaUnhandledKeyStatusLine(
            2, true, MediaUnhandledKey.IGNORED,
        ) == "" &&
            mediaUnhandledKeyStatusLine(
                0, false, MediaUnhandledKey.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports current first only") {
        val body = platform.substringAfterLast(
            "override fun onUnhandledKeyEvent(",
        ).substringBefore(
            "// Offscreen",
        )
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            body.contains("view: WebView?") &&
            body.contains("pressed: KeyEvent?") &&
            inner.contains("current(decoder)") &&
            inner.contains("mediaUnhandledKey(") &&
            inner.contains(
                "MediaUnhandledKey.REPORTED",
            ) &&
            inner.contains("unhandledKeyReported") &&
            inner.contains("onUnhandledKey(") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("only presence read standing") {
        val body = platform.substringAfterLast(
            "override fun onUnhandledKeyEvent(",
        ).substringBefore(
            "// Offscreen",
        )
        val inner = body.substringAfter(") {")
        inner.contains("pressed != null") &&
            !inner.contains("pressed.") &&
            !inner.contains("pressed!!") &&
            !inner.contains("keyCode") &&
            !inner.contains("Log")
    }
    check("transport unhandled ignored capture stands") {
        val body = platform.substringAfter(
            "transport.webViewClient =",
        ).substringAfter(
            "override fun onUnhandledKeyEvent(",
        ).substringBefore("handler.postDelayed")
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            !inner.contains("pressed") &&
            !inner.contains("capture(") &&
            !inner.contains("onUnhandledKey(") &&
            !inner.contains("mediaUnhandledKey")
    }
    check("exactly two unhandled overrides") {
        platform.split(
            "override fun onUnhandledKeyEvent(",
        ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaUnhandledKey(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onUnhandledKey = {") &&
            body.contains(
                "mediaUnhandledKeyStatusLine(",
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
    check("decoder not stopped by unhandled key") {
        val body = platform.substringAfterLast(
            "override fun onUnhandledKeyEvent(",
        ).substringBefore(
            "// Offscreen",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
}
