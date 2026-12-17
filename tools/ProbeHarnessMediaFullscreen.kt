package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaFullscreen
import app.linkpoint.quest.session.mediaFullscreen
import app.linkpoint.quest.session.mediaFullscreenStatusLine
import java.io.File

/**
 * ProbeHarness section 487 (M6 step 433)
 * lives in its own file, like sections
 * 332-486. UNVERIFIED-ON-DEVICE.
 *
 * An HTML5 fullscreen ask is refused
 * (onCustomViewHidden, the custom view
 * never retained or shown — the prim
 * face is the surface) and reported;
 * the URL never rides the status line.
 * No check claims a WebView ran. Docs:
 * docs/M6-MEDIA-FULLSCREEN.md.
 */
internal fun mediaFullscreenChecks(seed: File) {
    // --- 487. M6, media fullscreen,
    // step 433 (docs/M6-MEDIA-
    // FULLSCREEN.md).
    check("fullscreen refused for every input") {
        mediaFullscreen(true, false) ==
            MediaFullscreen.REFUSED &&
            mediaFullscreen(true, true) ==
                MediaFullscreen.REFUSED &&
            mediaFullscreen(false, false) ==
                MediaFullscreen.REFUSED &&
            mediaFullscreen(false, true) ==
                MediaFullscreen.REFUSED
    }
    check("object fullscreen lines name face") {
        mediaFullscreenStatusLine(
            2, true, MediaFullscreen.REFUSED,
        ) == "FACE 2 FULLSCREEN REFUSED" &&
            mediaFullscreenStatusLine(
                0, true, MediaFullscreen.REFUSED,
            ) == "FACE 0 FULLSCREEN REFUSED"
    }
    check("parcel fullscreen line names parcel") {
        mediaFullscreenStatusLine(
            0, false, MediaFullscreen.REFUSED,
        ) == "PARCEL FULLSCREEN REFUSED"
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing client refuses and reports") {
        val body = platform.substringAfter(
            "override fun onJsBeforeUnload(",
        ).substringAfter(
            "override fun onShowCustomView(",
        ).substringBefore(
            "// M6 step 420:",
        )
        body.isNotEmpty() &&
            body.contains("callback?.onCustomViewHidden()") &&
            body.contains("onFullscreen(") &&
            body.contains("mediaFullscreen(") &&
            body.contains("override fun onHideCustomView()") &&
            !platform.contains("addView")
    }
    check("stale refusal lands before report gate") {
        val body = platform.substringAfter(
            "override fun onJsBeforeUnload(",
        ).substringAfter(
            "override fun onShowCustomView(",
        ).substringBefore(
            "// M6 step 420:",
        )
        body.indexOf("callback?.onCustomViewHidden()") in
            0 until body.indexOf("if (!current(decoder))")
    }
    check("orientation overload delegates once") {
        val body = platform.substringAfter(
            "override fun onJsBeforeUnload(",
        ).substringAfter(
            "override fun onShowCustomView(",
        ).substringBefore(
            "// M6 step 420:",
        )
        body.contains("requestedOrientation: Int") &&
            body.contains("onShowCustomView(view, callback)") &&
            body.indexOf("onFullscreen(") ==
                body.lastIndexOf("onFullscreen(")
    }
    check("hide is a no-op after refusal") {
        val body = platform.substringAfter(
            "override fun onJsBeforeUnload(",
        ).substringAfter(
            "override fun onHideCustomView() {",
        ).substringBefore(
            "// M6 step 420:",
        )
        body.isNotEmpty() &&
            !body.contains("onFullscreen(") &&
            !body.contains("onCustomViewHidden")
    }
    check("transport refusal closes as refusal") {
        val body = platform.substringAfter(
            "transport.webChromeClient =",
        ).substringBefore("transport.webViewClient =")
        body.contains("override fun onShowCustomView(") &&
            body.contains("override fun onHideCustomView()") &&
            body.substringAfter(
                "override fun onShowCustomView(",
            ).contains("callback?.onCustomViewHidden()") &&
            body.substringAfter(
                "override fun onShowCustomView(",
            ).contains("capture(null)")
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaFullscreen(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onFullscreen = {") &&
            body.contains("mediaFullscreenStatusLine(") &&
            body.contains("mediaControlsStatus = line") &&
            body.contains("touchStatus = line")
    }
    check("activity handler never navigates sim") {
        val body = activity.substringAfter(
            "private fun onMediaFullscreen(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        body.isNotEmpty() &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia") &&
            !body.contains("viewerSession")
    }
}
