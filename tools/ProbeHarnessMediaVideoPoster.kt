package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaVideoPoster
import app.linkpoint.quest.session.mediaVideoPoster
import app.linkpoint.quest.session.mediaVideoPosterStatusLine
import java.io.File

/**
 * ProbeHarness section 504 (M6 step 450)
 * lives in its own file, like sections
 * 332-503. UNVERIFIED-ON-DEVICE.
 *
 * A media page's request for a default
 * video poster is reported on the
 * wearer's status line the first time a
 * decoder asks; repeats stay silent, no
 * poster is supplied (null, the platform
 * default), the decoder is not stopped,
 * and the transport's ask neither
 * reports nor closes its capture. No
 * check claims a WebView ran. Docs:
 * docs/M6-MEDIA-VIDEO-POSTER.md.
 */
internal fun mediaVideoPosterChecks(seed: File) {
    // --- 504. M6, media video poster,
    // step 450 (docs/M6-MEDIA-VIDEO-
    // POSTER.md).
    check("first poster ask reported both kinds") {
        mediaVideoPoster(false, true, false) ==
            MediaVideoPoster.REPORTED &&
            mediaVideoPoster(false, false, false) ==
                MediaVideoPoster.REPORTED
    }
    check("repeat poster ask stays silent") {
        mediaVideoPoster(true, true, false) ==
            MediaVideoPoster.IGNORED &&
            mediaVideoPoster(true, false, false) ==
                MediaVideoPoster.IGNORED
    }
    check("paused and kind change nothing") {
        mediaVideoPoster(false, true, true) ==
            MediaVideoPoster.REPORTED &&
            mediaVideoPoster(false, false, true) ==
                MediaVideoPoster.REPORTED &&
            mediaVideoPoster(true, true, true) ==
                MediaVideoPoster.IGNORED &&
            mediaVideoPoster(true, false, true) ==
                MediaVideoPoster.IGNORED
    }
    check("object poster line names face") {
        mediaVideoPosterStatusLine(
            2, true, MediaVideoPoster.REPORTED,
        ) == "FACE 2 NO POSTER" &&
            mediaVideoPosterStatusLine(
                0, true, MediaVideoPoster.REPORTED,
            ) == "FACE 0 NO POSTER"
    }
    check("parcel poster line names parcel") {
        mediaVideoPosterStatusLine(
            0, false, MediaVideoPoster.REPORTED,
        ) == "PARCEL NO POSTER"
    }
    check("ignored poster has no line") {
        mediaVideoPosterStatusLine(
            2, true, MediaVideoPoster.IGNORED,
        ) == "" &&
            mediaVideoPosterStatusLine(
                0, false, MediaVideoPoster.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports current first only") {
        val body = platform.substringAfterLast(
            "override fun getDefaultVideoPoster(",
        ).substringBefore(
            "// M6 step 420:",
        )
        val inner = body.substringAfter("Bitmap? {")
        body.isNotEmpty() &&
            inner.contains("current(decoder)") &&
            inner.contains("mediaVideoPoster(") &&
            inner.contains(
                "MediaVideoPoster.REPORTED",
            ) &&
            inner.contains("videoPosterReported") &&
            inner.contains("onVideoPoster(") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("standing supplies no poster") {
        val body = platform.substringAfterLast(
            "override fun getDefaultVideoPoster(",
        ).substringBefore(
            "// M6 step 420:",
        )
        val inner = body.substringAfter("Bitmap? {")
        inner.contains("return null") &&
            !inner.contains("Bitmap.create") &&
            !inner.contains("Log")
    }
    check("transport poster none capture stands") {
        val body = platform.substringAfter(
            "transport.webChromeClient =",
        ).substringAfter(
            "override fun getDefaultVideoPoster(",
        ).substringBefore("transport.webViewClient =")
        val inner = body.substringAfter("Bitmap? {")
        body.isNotEmpty() &&
            inner.contains("return null") &&
            !inner.contains("capture(") &&
            !inner.contains("onVideoPoster(") &&
            !inner.contains("mediaVideoPoster")
    }
    check("exactly two poster overrides") {
        platform.split(
            "override fun getDefaultVideoPoster(",
        ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaVideoPoster(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onVideoPoster = {") &&
            body.contains(
                "mediaVideoPosterStatusLine(",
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
    check("decoder not stopped by a poster ask") {
        val body = platform.substringAfterLast(
            "override fun getDefaultVideoPoster(",
        ).substringBefore(
            "// M6 step 420:",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
}
