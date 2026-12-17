package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaIcon
import app.linkpoint.quest.session.mediaIcon
import app.linkpoint.quest.session.mediaIconStatusLine
import java.io.File

/**
 * ProbeHarness section 494 (M6 step 440)
 * lives in its own file, like sections
 * 332-493. UNVERIFIED-ON-DEVICE.
 *
 * A media page's first usable icon is
 * reported by dimensions only on the
 * wearer's status line; the bitmap is
 * never retained, shown or logged,
 * repeats and degenerate icons stay
 * silent, the decoder is not stopped,
 * and the transport's icon neither
 * reports nor closes its capture. No
 * check claims a WebView ran. Docs:
 * docs/M6-MEDIA-ICON.md.
 */
internal fun mediaIconChecks(seed: File) {
    // --- 494. M6, media page icon,
    // step 440 (docs/M6-MEDIA-ICON.md).
    check("first icon reported both kinds") {
        mediaIcon(32, 32, false, true, false) ==
            MediaIcon.REPORTED &&
            mediaIcon(16, 16, false, false, false) ==
                MediaIcon.REPORTED &&
            mediaIcon(180, 180, false, true, false) ==
                MediaIcon.REPORTED
    }
    check("repeat icon stays silent") {
        mediaIcon(32, 32, true, true, false) ==
            MediaIcon.IGNORED &&
            mediaIcon(64, 64, true, false, false) ==
                MediaIcon.IGNORED
    }
    check("degenerate icon ignored") {
        mediaIcon(0, 32, false, true, false) ==
            MediaIcon.IGNORED &&
            mediaIcon(32, 0, false, true, false) ==
                MediaIcon.IGNORED &&
            mediaIcon(0, 0, false, false, false) ==
                MediaIcon.IGNORED &&
            mediaIcon(-1, 32, false, true, false) ==
                MediaIcon.IGNORED
    }
    check("paused and kind change nothing") {
        mediaIcon(32, 32, false, true, true) ==
            MediaIcon.REPORTED &&
            mediaIcon(32, 32, false, false, true) ==
                MediaIcon.REPORTED &&
            mediaIcon(32, 32, true, true, true) ==
                MediaIcon.IGNORED &&
            mediaIcon(0, 0, false, false, true) ==
                MediaIcon.IGNORED
    }
    check("object icon line names face") {
        mediaIconStatusLine(
            2, true, 32, 32, MediaIcon.REPORTED,
        ) == "FACE 2 ICON 32x32" &&
            mediaIconStatusLine(
                0, true, 180, 180,
                MediaIcon.REPORTED,
            ) == "FACE 0 ICON 180x180"
    }
    check("parcel icon line names parcel") {
        mediaIconStatusLine(
            0, false, 16, 16, MediaIcon.REPORTED,
        ) == "PARCEL ICON 16x16"
    }
    check("ignored and degenerate have no line") {
        mediaIconStatusLine(
            2, true, 32, 32, MediaIcon.IGNORED,
        ) == "" &&
            mediaIconStatusLine(
                2, true, 0, 32, MediaIcon.REPORTED,
            ) == "" &&
            mediaIconStatusLine(
                0, false, 32, -1,
                MediaIcon.REPORTED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports current first only") {
        val body = platform.substringAfterLast(
            "override fun onReceivedIcon(",
        ).substringBefore(
            "// M6 step 420:",
        )
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            body.contains("icon: Bitmap?") &&
            inner.contains("current(decoder)") &&
            inner.contains("mediaIcon(") &&
            inner.contains("MediaIcon.REPORTED") &&
            inner.contains("iconReported") &&
            inner.contains("onIcon(") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("bitmap dimensions only read") {
        val body = platform.substringAfterLast(
            "override fun onReceivedIcon(",
        ).substringBefore(
            "// M6 step 420:",
        )
        body.contains("icon?.width") &&
            body.contains("icon?.height") &&
            !body.contains("compress") &&
            !body.contains("getPixel") &&
            !body.contains("copy(")
    }
    check("transport icon ignored capture stands") {
        val body = platform.substringAfter(
            "transport.webChromeClient =",
        ).substringAfter(
            "override fun onReceivedIcon(",
        ).substringBefore("transport.webViewClient =")
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            !inner.contains("capture(") &&
            !inner.contains("onIcon(") &&
            !inner.contains("mediaIcon")
    }
    check("exactly two icon overrides") {
        platform.split(
            "override fun onReceivedIcon(",
        ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaIcon(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onIcon = {") &&
            body.contains("mediaIconStatusLine(") &&
            body.contains("mediaControlsStatus = line") &&
            body.contains(
                "mediaControlsStatusError = false",
            ) &&
            body.contains("touchStatus = line") &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia") &&
            !body.contains("viewerSession")
    }
    check("decoder not stopped by an icon") {
        val body = platform.substringAfterLast(
            "override fun onReceivedIcon(",
        ).substringBefore(
            "// M6 step 420:",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
}
