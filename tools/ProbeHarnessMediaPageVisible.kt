package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaPageCommitVisible
import app.linkpoint.quest.session.mediaPageCommitVisible
import app.linkpoint.quest.session.mediaPageCommitVisibleStatusLine
import java.io.File

/**
 * ProbeHarness section 497 (M6 step 443)
 * lives in its own file, like sections
 * 332-496. UNVERIFIED-ON-DEVICE.
 *
 * A media page's first visible commit
 * is reported on the wearer's status
 * line; repeats stay silent (the line
 * carries no per-navigation content and
 * the page address is never read), the
 * decoder is not stopped, and the
 * transport's commit neither reports
 * nor closes its capture. No check
 * claims a WebView ran. Docs:
 * docs/M6-MEDIA-PAGE-VISIBLE.md.
 */
internal fun mediaPageVisibleChecks(seed: File) {
    // --- 497. M6, media page visible,
    // step 443 (docs/M6-MEDIA-PAGE-VISIBLE.md).
    check("first visible commit reported both kinds") {
        mediaPageCommitVisible(false, true, false) ==
            MediaPageCommitVisible.REPORTED &&
            mediaPageCommitVisible(false, false, false) ==
                MediaPageCommitVisible.REPORTED
    }
    check("repeat visible commit stays silent") {
        mediaPageCommitVisible(true, true, false) ==
            MediaPageCommitVisible.IGNORED &&
            mediaPageCommitVisible(true, false, false) ==
                MediaPageCommitVisible.IGNORED
    }
    check("paused and kind change nothing") {
        mediaPageCommitVisible(false, true, true) ==
            MediaPageCommitVisible.REPORTED &&
            mediaPageCommitVisible(false, false, true) ==
                MediaPageCommitVisible.REPORTED &&
            mediaPageCommitVisible(true, true, true) ==
                MediaPageCommitVisible.IGNORED &&
            mediaPageCommitVisible(true, false, true) ==
                MediaPageCommitVisible.IGNORED
    }
    check("object visible line names face") {
        mediaPageCommitVisibleStatusLine(
            2, true, MediaPageCommitVisible.REPORTED,
        ) == "FACE 2 PAGE VISIBLE" &&
            mediaPageCommitVisibleStatusLine(
                0, true, MediaPageCommitVisible.REPORTED,
            ) == "FACE 0 PAGE VISIBLE"
    }
    check("parcel visible line names parcel") {
        mediaPageCommitVisibleStatusLine(
            0, false, MediaPageCommitVisible.REPORTED,
        ) == "PARCEL PAGE VISIBLE"
    }
    check("ignored visible commit has no line") {
        mediaPageCommitVisibleStatusLine(
            2, true, MediaPageCommitVisible.IGNORED,
        ) == "" &&
            mediaPageCommitVisibleStatusLine(
                0, false, MediaPageCommitVisible.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports current first only") {
        val body = platform.substringAfterLast(
            "override fun onPageCommitVisible(",
        ).substringBefore(
            "// Offscreen",
        )
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            body.contains("view: WebView?") &&
            body.contains("url: String?") &&
            inner.contains("current(decoder)") &&
            inner.contains("mediaPageCommitVisible(") &&
            inner.contains(
                "MediaPageCommitVisible.REPORTED",
            ) &&
            inner.contains("pageVisibleReported") &&
            inner.contains("onPageVisible(") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("page address never read standing") {
        val body = platform.substringAfterLast(
            "override fun onPageCommitVisible(",
        ).substringBefore(
            "// Offscreen",
        )
        val inner = body.substringAfter(") {")
        !inner.contains("url")
    }
    check("transport visible ignored capture stands") {
        val body = platform.substringAfter(
            "transport.webViewClient =",
        ).substringAfter(
            "override fun onPageCommitVisible(",
        ).substringBefore("handler.postDelayed")
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            !inner.contains("capture(") &&
            !inner.contains("onPageVisible(") &&
            !inner.contains("mediaPageCommitVisible") &&
            !inner.contains("url")
    }
    check("exactly two visible overrides") {
        platform.split(
            "override fun onPageCommitVisible(",
        ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaPageVisible(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onPageVisible = {") &&
            body.contains(
                "mediaPageCommitVisibleStatusLine(",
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
    check("decoder not stopped by becoming visible") {
        val body = platform.substringAfterLast(
            "override fun onPageCommitVisible(",
        ).substringBefore(
            "// Offscreen",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
}
