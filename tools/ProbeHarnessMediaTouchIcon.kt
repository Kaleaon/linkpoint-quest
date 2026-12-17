package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaTouchIconUrl
import app.linkpoint.quest.session.mediaTouchIconUrl
import app.linkpoint.quest.session.mediaTouchIconUrlStatusLine
import java.io.File

/**
 * ProbeHarness section 495 (M6 step 441)
 * lives in its own file, like sections
 * 332-494. UNVERIFIED-ON-DEVICE.
 *
 * A media page's first touch-icon URL
 * announcement is reported on the
 * wearer's status line; the URL itself
 * is never retained, shown, logged or
 * fetched, repeats and blank URLs stay
 * silent, the decoder is not stopped,
 * and the transport's announcement
 * neither reports nor closes its
 * capture. No check claims a WebView
 * ran. Docs: docs/M6-MEDIA-TOUCH-ICON.md.
 */
internal fun mediaTouchIconChecks(seed: File) {
    // --- 495. M6, media touch icon,
    // step 441 (docs/M6-MEDIA-TOUCH-ICON.md).
    check("first touch icon reported both kinds") {
        mediaTouchIconUrl(true, false, true, false) ==
            MediaTouchIconUrl.REPORTED &&
            mediaTouchIconUrl(true, false, false, false) ==
                MediaTouchIconUrl.REPORTED
    }
    check("repeat touch icon stays silent") {
        mediaTouchIconUrl(true, true, true, false) ==
            MediaTouchIconUrl.IGNORED &&
            mediaTouchIconUrl(true, true, false, false) ==
                MediaTouchIconUrl.IGNORED
    }
    check("blank touch icon ignored") {
        mediaTouchIconUrl(false, false, true, false) ==
            MediaTouchIconUrl.IGNORED &&
            mediaTouchIconUrl(false, false, false, false) ==
                MediaTouchIconUrl.IGNORED &&
            mediaTouchIconUrl(false, true, true, false) ==
                MediaTouchIconUrl.IGNORED
    }
    check("paused and kind change nothing") {
        mediaTouchIconUrl(true, false, true, true) ==
            MediaTouchIconUrl.REPORTED &&
            mediaTouchIconUrl(true, false, false, true) ==
                MediaTouchIconUrl.REPORTED &&
            mediaTouchIconUrl(true, true, true, true) ==
                MediaTouchIconUrl.IGNORED &&
            mediaTouchIconUrl(false, false, false, true) ==
                MediaTouchIconUrl.IGNORED
    }
    check("object touch icon line names face") {
        mediaTouchIconUrlStatusLine(
            2, true, false, MediaTouchIconUrl.REPORTED,
        ) == "FACE 2 TOUCH ICON" &&
            mediaTouchIconUrlStatusLine(
                0, true, true,
                MediaTouchIconUrl.REPORTED,
            ) == "FACE 0 TOUCH ICON PRECOMPOSED"
    }
    check("parcel touch icon line names parcel") {
        mediaTouchIconUrlStatusLine(
            0, false, false, MediaTouchIconUrl.REPORTED,
        ) == "PARCEL TOUCH ICON" &&
            mediaTouchIconUrlStatusLine(
                0, false, true,
                MediaTouchIconUrl.REPORTED,
            ) == "PARCEL TOUCH ICON PRECOMPOSED"
    }
    check("ignored touch icon has no line") {
        mediaTouchIconUrlStatusLine(
            2, true, false, MediaTouchIconUrl.IGNORED,
        ) == "" &&
            mediaTouchIconUrlStatusLine(
                0, false, true, MediaTouchIconUrl.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports current first only") {
        val body = platform.substringAfterLast(
            "override fun onReceivedTouchIconUrl(",
        ).substringBefore(
            "// M6 step 420:",
        )
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            body.contains("url: String?") &&
            body.contains("precomposed: Boolean") &&
            inner.contains("current(decoder)") &&
            inner.contains("mediaTouchIconUrl(") &&
            inner.contains("MediaTouchIconUrl.REPORTED") &&
            inner.contains("touchIconReported") &&
            inner.contains("onTouchIconUrl(") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("url non-blankness only read") {
        val body = platform.substringAfterLast(
            "override fun onReceivedTouchIconUrl(",
        ).substringBefore(
            "// M6 step 420:",
        )
        body.contains("url.isNullOrBlank()") &&
            !body.contains("loadUrl") &&
            !body.contains("URL(") &&
            !body.contains("openConnection")
    }
    check("transport touch icon ignored capture stands") {
        val body = platform.substringAfter(
            "transport.webChromeClient =",
        ).substringAfter(
            "override fun onReceivedTouchIconUrl(",
        ).substringBefore("transport.webViewClient =")
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            !inner.contains("capture(") &&
            !inner.contains("onTouchIconUrl(") &&
            !inner.contains("mediaTouchIconUrl")
    }
    check("exactly two touch icon overrides") {
        platform.split(
            "override fun onReceivedTouchIconUrl(",
        ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaTouchIconUrl(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onTouchIconUrl = {") &&
            body.contains("mediaTouchIconUrlStatusLine(") &&
            body.contains("mediaControlsStatus = line") &&
            body.contains(
                "mediaControlsStatusError = false",
            ) &&
            body.contains("touchStatus = line") &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia") &&
            !body.contains("viewerSession")
    }
    check("decoder not stopped by a touch icon") {
        val body = platform.substringAfterLast(
            "override fun onReceivedTouchIconUrl(",
        ).substringBefore(
            "// M6 step 420:",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
}
