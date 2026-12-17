package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaResourceLoad
import app.linkpoint.quest.session.mediaResourceLoad
import app.linkpoint.quest.session.mediaResourceLoadStatusLine
import java.io.File

/**
 * ProbeHarness section 499 (M6 step 445)
 * lives in its own file, like sections
 * 332-498. UNVERIFIED-ON-DEVICE.
 *
 * A media page's resource-load
 * announcement is reported on the
 * wearer's status line the first time
 * a decoder makes a non-blank one;
 * repeats and blank announcements stay
 * silent, the decoder is not stopped,
 * and the transport's announcement
 * neither reports nor closes its
 * capture. No check claims a WebView
 * ran. Docs:
 * docs/M6-MEDIA-RESOURCE-LOAD.md.
 */
internal fun mediaResourceLoadChecks(seed: File) {
    // --- 499. M6, media resource load,
    // step 445
    // (docs/M6-MEDIA-RESOURCE-LOAD.md).
    check("first announcement reported both kinds") {
        mediaResourceLoad(true, false, true, false) ==
            MediaResourceLoad.REPORTED &&
            mediaResourceLoad(true, false, false, false) ==
                MediaResourceLoad.REPORTED
    }
    check("repeat announcement stays silent") {
        mediaResourceLoad(true, true, true, false) ==
            MediaResourceLoad.IGNORED &&
            mediaResourceLoad(true, true, false, false) ==
                MediaResourceLoad.IGNORED
    }
    check("blank announcement stays silent") {
        mediaResourceLoad(false, false, true, false) ==
            MediaResourceLoad.IGNORED &&
            mediaResourceLoad(false, false, false, false) ==
                MediaResourceLoad.IGNORED
    }
    check("blank does not spend the first report") {
        // The model is stateless: a blank
        // announcement is IGNORED and the
        // caller records nothing, so the
        // first non-blank one still
        // reports against the same flag.
        mediaResourceLoad(false, false, true, false) ==
            MediaResourceLoad.IGNORED &&
            mediaResourceLoad(true, false, true, false) ==
                MediaResourceLoad.REPORTED
    }
    check("paused and kind change nothing") {
        mediaResourceLoad(true, false, true, true) ==
            MediaResourceLoad.REPORTED &&
            mediaResourceLoad(true, false, false, true) ==
                MediaResourceLoad.REPORTED &&
            mediaResourceLoad(true, true, true, true) ==
                MediaResourceLoad.IGNORED &&
            mediaResourceLoad(false, false, false, true) ==
                MediaResourceLoad.IGNORED
    }
    check("object resource line names face") {
        mediaResourceLoadStatusLine(
            2, true, MediaResourceLoad.REPORTED,
        ) == "FACE 2 LOADING RESOURCE" &&
            mediaResourceLoadStatusLine(
                0, true, MediaResourceLoad.REPORTED,
            ) == "FACE 0 LOADING RESOURCE"
    }
    check("parcel resource line names parcel") {
        mediaResourceLoadStatusLine(
            0, false, MediaResourceLoad.REPORTED,
        ) == "PARCEL LOADING RESOURCE"
    }
    check("ignored announcement has no line") {
        mediaResourceLoadStatusLine(
            2, true, MediaResourceLoad.IGNORED,
        ) == "" &&
            mediaResourceLoadStatusLine(
                0, false, MediaResourceLoad.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports current first only") {
        val body = platform.substringAfterLast(
            "override fun onLoadResource(",
        ).substringBefore(
            "// Offscreen",
        )
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            body.contains("view: WebView?") &&
            body.contains("resource: String?") &&
            inner.contains("current(decoder)") &&
            inner.contains("mediaResourceLoad(") &&
            inner.contains(
                "MediaResourceLoad.REPORTED",
            ) &&
            inner.contains("resourceLoadReported") &&
            inner.contains("onResourceLoad(") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("only non-blankness read standing") {
        val body = platform.substringAfterLast(
            "override fun onLoadResource(",
        ).substringBefore(
            "// Offscreen",
        )
        val inner = body.substringAfter(") {")
        inner.contains("resource?.isNotBlank()") &&
            !inner.contains("resource.") &&
            !inner.contains("resource!!") &&
            !inner.contains("loadUrl") &&
            !inner.contains("Log")
    }
    check("transport announcement ignored capture stands") {
        val body = platform.substringAfter(
            "transport.webViewClient =",
        ).substringAfter(
            "override fun onLoadResource(",
        ).substringBefore("handler.postDelayed")
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            !inner.contains("resource") &&
            !inner.contains("capture(") &&
            !inner.contains("onResourceLoad(") &&
            !inner.contains("mediaResourceLoad")
    }
    check("exactly two resource overrides") {
        platform.split(
            "override fun onLoadResource(",
        ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaResourceLoad(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onResourceLoad = {") &&
            body.contains(
                "mediaResourceLoadStatusLine(",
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
    check("decoder not stopped by resource load") {
        val body = platform.substringAfterLast(
            "override fun onLoadResource(",
        ).substringBefore(
            "// Offscreen",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
}
