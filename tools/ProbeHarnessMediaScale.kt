package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaScaleChange
import app.linkpoint.quest.session.mediaScaleChange
import app.linkpoint.quest.session.mediaScaleChangeStatusLine
import app.linkpoint.quest.session.mediaScalePercent
import java.io.File

/**
 * ProbeHarness section 498 (M6 step 444)
 * lives in its own file, like sections
 * 332-497. UNVERIFIED-ON-DEVICE.
 *
 * A media page's scale change is
 * reported on the wearer's status line
 * when its rounded percent moves;
 * repeats, sub-percent jitter and
 * invalid values stay silent, the
 * decoder is not stopped, and the
 * transport's scale neither reports
 * nor closes its capture. No check
 * claims a WebView ran. Docs:
 * docs/M6-MEDIA-SCALE.md.
 */
internal fun mediaScaleChecks(seed: File) {
    // --- 498. M6, media scale, step 444
    // (docs/M6-MEDIA-SCALE.md).
    check("first valid scale reported both kinds") {
        mediaScaleChange(1f, null, true, false) ==
            MediaScaleChange.REPORTED &&
            mediaScaleChange(1f, null, false, false) ==
                MediaScaleChange.REPORTED
    }
    check("scale percent rounds to whole") {
        mediaScalePercent(1f) == 100 &&
            mediaScalePercent(1.5f) == 150 &&
            mediaScalePercent(0.5f) == 50 &&
            mediaScalePercent(1.004f) == 100 &&
            mediaScalePercent(1.006f) == 101
    }
    check("invalid scales have no percent") {
        mediaScalePercent(0f) == null &&
            mediaScalePercent(-1f) == null &&
            mediaScalePercent(Float.NaN) == null &&
            mediaScalePercent(
                Float.POSITIVE_INFINITY,
            ) == null &&
            mediaScalePercent(101f) == null &&
            mediaScalePercent(0.001f) == null
    }
    check("invalid scale stays silent") {
        mediaScaleChange(0f, null, true, false) ==
            MediaScaleChange.IGNORED &&
            mediaScaleChange(
                Float.NaN, 100, true, false,
            ) == MediaScaleChange.IGNORED &&
            mediaScaleChange(-2f, null, false, false) ==
                MediaScaleChange.IGNORED
    }
    check("repeat and jitter stay silent") {
        mediaScaleChange(1f, 100, true, false) ==
            MediaScaleChange.IGNORED &&
            mediaScaleChange(1.001f, 100, true, false) ==
                MediaScaleChange.IGNORED &&
            mediaScaleChange(0.999f, 100, false, false) ==
                MediaScaleChange.IGNORED
    }
    check("percent move either way reported") {
        mediaScaleChange(1.5f, 100, true, false) ==
            MediaScaleChange.REPORTED &&
            mediaScaleChange(0.75f, 150, true, false) ==
                MediaScaleChange.REPORTED &&
            mediaScaleChange(2f, 100, false, false) ==
                MediaScaleChange.REPORTED
    }
    check("paused and kind change nothing") {
        mediaScaleChange(1.5f, 100, true, true) ==
            MediaScaleChange.REPORTED &&
            mediaScaleChange(1.5f, 100, false, true) ==
                MediaScaleChange.REPORTED &&
            mediaScaleChange(1f, 100, true, true) ==
                MediaScaleChange.IGNORED &&
            mediaScaleChange(1f, 100, false, true) ==
                MediaScaleChange.IGNORED
    }
    check("object scale line names face") {
        mediaScaleChangeStatusLine(
            2, true, 1.5f, MediaScaleChange.REPORTED,
        ) == "FACE 2 SCALE 150%" &&
            mediaScaleChangeStatusLine(
                0, true, 1f, MediaScaleChange.REPORTED,
            ) == "FACE 0 SCALE 100%"
    }
    check("parcel scale line names parcel") {
        mediaScaleChangeStatusLine(
            0, false, 0.75f, MediaScaleChange.REPORTED,
        ) == "PARCEL SCALE 75%"
    }
    check("ignored and invalid scale have no line") {
        mediaScaleChangeStatusLine(
            2, true, 1.5f, MediaScaleChange.IGNORED,
        ) == "" &&
            mediaScaleChangeStatusLine(
                0, false, 1f, MediaScaleChange.IGNORED,
            ) == "" &&
            mediaScaleChangeStatusLine(
                2, true, 0f, MediaScaleChange.REPORTED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports current new percent only") {
        val body = platform.substringAfterLast(
            "override fun onScaleChanged(",
        ).substringBefore(
            "// Offscreen",
        )
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            body.contains("view: WebView?") &&
            body.contains("oldScale: Float") &&
            body.contains("newScale: Float") &&
            inner.contains("current(decoder)") &&
            inner.contains("mediaScaleChange(") &&
            inner.contains(
                "MediaScaleChange.REPORTED",
            ) &&
            inner.contains("lastScalePercent") &&
            inner.contains("onScaleChange(") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("old scale never read standing") {
        val body = platform.substringAfterLast(
            "override fun onScaleChanged(",
        ).substringBefore(
            "// Offscreen",
        )
        val inner = body.substringAfter(") {")
        !inner.contains("oldScale")
    }
    check("transport scale ignored capture stands") {
        val body = platform.substringAfter(
            "transport.webViewClient =",
        ).substringAfter(
            "override fun onScaleChanged(",
        ).substringBefore("handler.postDelayed")
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            !inner.contains("capture(") &&
            !inner.contains("onScaleChange(") &&
            !inner.contains("mediaScaleChange")
    }
    check("exactly two scale overrides") {
        platform.split(
            "override fun onScaleChanged(",
        ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaScaleChange(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onScaleChange = {") &&
            body.contains(
                "mediaScaleChangeStatusLine(",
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
    check("decoder not stopped by scale change") {
        val body = platform.substringAfterLast(
            "override fun onScaleChanged(",
        ).substringBefore(
            "// Offscreen",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
}
