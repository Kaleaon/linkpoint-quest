package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaKeyOverride
import app.linkpoint.quest.session.mediaKeyOverride
import app.linkpoint.quest.session.mediaKeyOverrideStatusLine
import java.io.File

/**
 * ProbeHarness section 502 (M6 step 448)
 * lives in its own file, like sections
 * 332-501. UNVERIFIED-ON-DEVICE.
 *
 * A media page's offered key is reported
 * on the wearer's status line the first
 * time a decoder makes a present one;
 * repeats and absent events stay silent,
 * the answer stays the default false so
 * the page still gets the key, the
 * decoder is not stopped, and the
 * transport's offered key neither
 * reports nor closes its capture. No
 * check claims a WebView ran. Docs:
 * docs/M6-MEDIA-KEY-OVERRIDE.md.
 */
internal fun mediaKeyOverrideChecks(seed: File) {
    // --- 502. M6, media key override,
    // step 448 (docs/M6-MEDIA-KEY-
    // OVERRIDE.md).
    check("first offered key reported both kinds") {
        mediaKeyOverride(true, false, true, false) ==
            MediaKeyOverride.REPORTED &&
            mediaKeyOverride(true, false, false, false) ==
                MediaKeyOverride.REPORTED
    }
    check("repeat offered key stays silent") {
        mediaKeyOverride(true, true, true, false) ==
            MediaKeyOverride.IGNORED &&
            mediaKeyOverride(true, true, false, false) ==
                MediaKeyOverride.IGNORED
    }
    check("absent event stays silent") {
        mediaKeyOverride(false, false, true, false) ==
            MediaKeyOverride.IGNORED &&
            mediaKeyOverride(false, false, false, false) ==
                MediaKeyOverride.IGNORED
    }
    check("absent does not spend the first report") {
        // The model is stateless: an absent
        // event is IGNORED and the caller
        // records nothing, so the first
        // present one still reports against
        // the same flag.
        mediaKeyOverride(false, false, true, false) ==
            MediaKeyOverride.IGNORED &&
            mediaKeyOverride(true, false, true, false) ==
                MediaKeyOverride.REPORTED
    }
    check("paused and kind change nothing") {
        mediaKeyOverride(true, false, true, true) ==
            MediaKeyOverride.REPORTED &&
            mediaKeyOverride(true, false, false, true) ==
                MediaKeyOverride.REPORTED &&
            mediaKeyOverride(true, true, true, true) ==
                MediaKeyOverride.IGNORED &&
            mediaKeyOverride(false, false, false, true) ==
                MediaKeyOverride.IGNORED
    }
    check("object offered line names face") {
        mediaKeyOverrideStatusLine(
            2, true, MediaKeyOverride.REPORTED,
        ) == "FACE 2 KEY TO PAGE" &&
            mediaKeyOverrideStatusLine(
                0, true, MediaKeyOverride.REPORTED,
            ) == "FACE 0 KEY TO PAGE"
    }
    check("parcel offered line names parcel") {
        mediaKeyOverrideStatusLine(
            0, false, MediaKeyOverride.REPORTED,
        ) == "PARCEL KEY TO PAGE"
    }
    check("ignored offered key has no line") {
        mediaKeyOverrideStatusLine(
            2, true, MediaKeyOverride.IGNORED,
        ) == "" &&
            mediaKeyOverrideStatusLine(
                0, false, MediaKeyOverride.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports current first only") {
        val body = platform.substringAfterLast(
            "override fun shouldOverrideKeyEvent(",
        ).substringBefore(
            "// M6 step 429:",
        )
        val inner = body.substringAfter("): Boolean {")
        body.isNotEmpty() &&
            body.contains("view: WebView?") &&
            body.contains("offered: KeyEvent?") &&
            inner.contains("current(decoder)") &&
            inner.contains("mediaKeyOverride(") &&
            inner.contains(
                "MediaKeyOverride.REPORTED",
            ) &&
            inner.contains("keyOverrideReported") &&
            inner.contains("onKeyOverride(") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("only presence read standing") {
        val body = platform.substringAfterLast(
            "override fun shouldOverrideKeyEvent(",
        ).substringBefore(
            "// M6 step 429:",
        )
        val inner = body.substringAfter("): Boolean {")
        inner.contains("offered != null") &&
            !inner.contains("offered.") &&
            !inner.contains("offered!!") &&
            !inner.contains("keyCode") &&
            !inner.contains("Log")
    }
    check("standing answer stays default false") {
        val body = platform.substringAfterLast(
            "override fun shouldOverrideKeyEvent(",
        ).substringBefore(
            "// M6 step 429:",
        )
        body.contains("return false") &&
            !body.contains("return true")
    }
    check("transport offered ignored capture stands") {
        val body = platform.substringAfter(
            "transport.webViewClient =",
        ).substringAfter(
            "override fun shouldOverrideKeyEvent(",
        ).substringBefore("handler.postDelayed")
        val inner = body.substringAfter("): Boolean {")
        body.isNotEmpty() &&
            inner.contains("return false") &&
            !inner.contains("return true") &&
            !inner.contains("offered") &&
            !inner.contains("capture(") &&
            !inner.contains("onKeyOverride(") &&
            !inner.contains("mediaKeyOverride")
    }
    check("exactly two offered overrides") {
        platform.split(
            "override fun shouldOverrideKeyEvent(",
        ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaKeyOverride(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onKeyOverride = {") &&
            body.contains(
                "mediaKeyOverrideStatusLine(",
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
    check("decoder not stopped by an offered key") {
        val body = platform.substringAfterLast(
            "override fun shouldOverrideKeyEvent(",
        ).substringBefore(
            "// M6 step 429:",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
}
