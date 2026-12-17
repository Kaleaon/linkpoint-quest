package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaPermissionCanceled
import app.linkpoint.quest.session.mediaPermissionCanceled
import app.linkpoint.quest.session.mediaPermissionCanceledStatusLine
import java.io.File

/**
 * ProbeHarness section 501 (M6 step 447)
 * lives in its own file, like sections
 * 332-500. UNVERIFIED-ON-DEVICE.
 *
 * A media page's canceled permission
 * request is reported on the wearer's
 * status line the first time a decoder
 * makes a present one; repeats and
 * absent requests stay silent, the
 * decoder is not stopped, step 426's
 * refusal stands, and the transport's
 * canceled request neither reports nor
 * closes its capture. No check claims
 * a WebView ran. Docs:
 * docs/M6-MEDIA-PERMISSION-CANCELED.md.
 */
internal fun mediaPermissionCanceledChecks(seed: File) {
    // --- 501. M6, media permission
    // canceled, step 447
    // (docs/M6-MEDIA-PERMISSION-
    // CANCELED.md).
    check("first canceled request reported both kinds") {
        mediaPermissionCanceled(true, false, true, false) ==
            MediaPermissionCanceled.REPORTED &&
            mediaPermissionCanceled(true, false, false, false) ==
                MediaPermissionCanceled.REPORTED
    }
    check("repeat canceled request stays silent") {
        mediaPermissionCanceled(true, true, true, false) ==
            MediaPermissionCanceled.IGNORED &&
            mediaPermissionCanceled(true, true, false, false) ==
                MediaPermissionCanceled.IGNORED
    }
    check("absent request stays silent") {
        mediaPermissionCanceled(false, false, true, false) ==
            MediaPermissionCanceled.IGNORED &&
            mediaPermissionCanceled(false, false, false, false) ==
                MediaPermissionCanceled.IGNORED
    }
    check("absent does not spend the first report") {
        // The model is stateless: an absent
        // request is IGNORED and the caller
        // records nothing, so the first
        // present one still reports against
        // the same flag.
        mediaPermissionCanceled(false, false, true, false) ==
            MediaPermissionCanceled.IGNORED &&
            mediaPermissionCanceled(true, false, true, false) ==
                MediaPermissionCanceled.REPORTED
    }
    check("paused and kind change nothing") {
        mediaPermissionCanceled(true, false, true, true) ==
            MediaPermissionCanceled.REPORTED &&
            mediaPermissionCanceled(true, false, false, true) ==
                MediaPermissionCanceled.REPORTED &&
            mediaPermissionCanceled(true, true, true, true) ==
                MediaPermissionCanceled.IGNORED &&
            mediaPermissionCanceled(false, false, false, true) ==
                MediaPermissionCanceled.IGNORED
    }
    check("object canceled line names face") {
        mediaPermissionCanceledStatusLine(
            2, true, MediaPermissionCanceled.REPORTED,
        ) == "FACE 2 PERMISSION CANCELED" &&
            mediaPermissionCanceledStatusLine(
                0, true, MediaPermissionCanceled.REPORTED,
            ) == "FACE 0 PERMISSION CANCELED"
    }
    check("parcel canceled line names parcel") {
        mediaPermissionCanceledStatusLine(
            0, false, MediaPermissionCanceled.REPORTED,
        ) == "PARCEL PERMISSION CANCELED"
    }
    check("ignored canceled request has no line") {
        mediaPermissionCanceledStatusLine(
            2, true, MediaPermissionCanceled.IGNORED,
        ) == "" &&
            mediaPermissionCanceledStatusLine(
                0, false, MediaPermissionCanceled.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports current first only") {
        val body = platform.substringAfterLast(
            "override fun onPermissionRequestCanceled(",
        ).substringBefore(
            "override fun onGeolocationPermissionsShowPrompt(",
        )
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            body.contains("canceled: PermissionRequest?") &&
            inner.contains("current(decoder)") &&
            inner.contains("mediaPermissionCanceled(") &&
            inner.contains(
                "MediaPermissionCanceled.REPORTED",
            ) &&
            inner.contains("permissionCanceledReported") &&
            inner.contains("onPermissionCanceled(") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("only presence read standing") {
        val body = platform.substringAfterLast(
            "override fun onPermissionRequestCanceled(",
        ).substringBefore(
            "override fun onGeolocationPermissionsShowPrompt(",
        )
        val inner = body.substringAfter(") {")
        inner.contains("canceled != null") &&
            !inner.contains("canceled.") &&
            !inner.contains("canceled!!") &&
            !inner.contains("origin") &&
            !inner.contains("resources") &&
            !inner.contains("deny(") &&
            !inner.contains("grant(") &&
            !inner.contains("Log")
    }
    check("transport canceled ignored capture stands") {
        val body = platform.substringAfter(
            "transport.webChromeClient =",
        ).substringAfter(
            "override fun onPermissionRequestCanceled(",
        ).substringBefore("transport.webViewClient =")
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            !inner.contains("canceled") &&
            !inner.contains("capture(") &&
            !inner.contains("onPermissionCanceled(") &&
            !inner.contains("mediaPermissionCanceled")
    }
    check("exactly two canceled overrides") {
        platform.split(
            "override fun onPermissionRequestCanceled(",
        ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaPermissionCanceled(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onPermissionCanceled = {") &&
            body.contains(
                "mediaPermissionCanceledStatusLine(",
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
    check("decoder not stopped by a canceled request") {
        val body = platform.substringAfterLast(
            "override fun onPermissionRequestCanceled(",
        ).substringBefore(
            "override fun onGeolocationPermissionsShowPrompt(",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
}
