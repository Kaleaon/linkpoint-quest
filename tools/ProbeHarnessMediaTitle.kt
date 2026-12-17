package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MEDIA_TITLE_MAX_CHARS
import app.linkpoint.quest.session.MediaTitle
import app.linkpoint.quest.session.mediaTitle
import app.linkpoint.quest.session.mediaTitleStatusLine
import app.linkpoint.quest.session.mediaTitleText
import java.io.File

/**
 * ProbeHarness section 492 (M6 step 438)
 * lives in its own file, like sections
 * 332-491. UNVERIFIED-ON-DEVICE.
 *
 * A media page's non-blank title is
 * reported sanitised on the wearer's
 * own status line; a blank or absent
 * title is ignored, the decoder is not
 * stopped, and the transport's title
 * neither reports nor closes its
 * capture. No check claims a WebView
 * ran. Docs: docs/M6-MEDIA-TITLE.md.
 */
internal fun mediaTitleChecks(seed: File) {
    // --- 492. M6, media page title,
    // step 438 (docs/M6-MEDIA-TITLE.md).
    check("non-blank title reported both kinds") {
        mediaTitle("Example Page", true, false) ==
            MediaTitle.REPORTED &&
            mediaTitle("Example Page", false, false) ==
                MediaTitle.REPORTED
    }
    check("paused and kind change nothing") {
        mediaTitle("Example", true, true) ==
            MediaTitle.REPORTED &&
            mediaTitle("Example", false, true) ==
                MediaTitle.REPORTED &&
            mediaTitle("", true, true) ==
                MediaTitle.IGNORED &&
            mediaTitle(null, false, true) ==
                MediaTitle.IGNORED
    }
    check("blank absent control titles ignored") {
        mediaTitle(null, true, false) ==
            MediaTitle.IGNORED &&
            mediaTitle("", false, false) ==
                MediaTitle.IGNORED &&
            mediaTitle("  \t\n ", true, false) ==
                MediaTitle.IGNORED &&
            mediaTitle("\u0001\u0002", false, false) ==
                MediaTitle.IGNORED
    }
    check("title sanitised whitespace collapsed") {
        mediaTitleText(
            "  Hello\n\t wide\u0001  world  ",
        ) == "Hello wide world" &&
            mediaTitleText(null) == "" &&
            mediaTitleText("   ") == ""
    }
    check("long title capped with ellipsis") {
        val capped = mediaTitleText("a".repeat(60))
        val exact = "b".repeat(MEDIA_TITLE_MAX_CHARS)
        capped.length == MEDIA_TITLE_MAX_CHARS &&
            capped.endsWith("…") &&
            mediaTitleText(exact) == exact &&
            mediaTitleText(
                "word ".repeat(20),
            ).let {
                it.length <= MEDIA_TITLE_MAX_CHARS &&
                    it.endsWith("…")
            }
    }
    check("cap never splits a surrogate pair") {
        val text = mediaTitleText(
            "a".repeat(46) + "😀" + "bbbb",
        )
        text.length <= MEDIA_TITLE_MAX_CHARS &&
            text.endsWith("…") &&
            text.none { it.isHighSurrogate() } &&
            text.none { it.isLowSurrogate() }
    }
    check("object title lines name face") {
        mediaTitleStatusLine(
            2, true, "Example Page",
            MediaTitle.REPORTED,
        ) == "FACE 2 TITLE Example Page" &&
            mediaTitleStatusLine(
                0, true, "Example",
                MediaTitle.REPORTED,
            ) == "FACE 0 TITLE Example"
    }
    check("parcel title line names parcel") {
        mediaTitleStatusLine(
            0, false, "Example Page",
            MediaTitle.REPORTED,
        ) == "PARCEL TITLE Example Page"
    }
    check("ignored and blank titles have no line") {
        mediaTitleStatusLine(
            2, true, "Example", MediaTitle.IGNORED,
        ) == "" &&
            mediaTitleStatusLine(
                2, true, "   ", MediaTitle.REPORTED,
            ) == "" &&
            mediaTitleStatusLine(
                0, false, null, MediaTitle.REPORTED,
            ) == ""
    }
    check("raw control never rides the line") {
        val line = mediaTitleStatusLine(
            1, true, "Hi\nthere\u0007 you",
            MediaTitle.REPORTED,
        )
        line == "FACE 1 TITLE Hi there you" &&
            line.none { it.isISOControl() }
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports current reported only") {
        val body = platform.substringAfterLast(
            "override fun onReceivedTitle(",
        ).substringBefore(
            "// M6 step 420:",
        )
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            body.contains("title: String?") &&
            inner.contains("current(decoder)") &&
            inner.contains("mediaTitle(") &&
            inner.contains("MediaTitle.REPORTED") &&
            inner.contains("mediaTitleText(title)") &&
            inner.contains("onTitle(") &&
            !inner.contains("fail(") &&
            !inner.contains("stopLoading") &&
            !inner.contains("capture(null)")
    }
    check("transport title ignored capture stands") {
        val body = platform.substringAfter(
            "transport.webChromeClient =",
        ).substringAfter(
            "override fun onReceivedTitle(",
        ).substringBefore("transport.webViewClient =")
        val inner = body.substringAfter(") {")
        body.isNotEmpty() &&
            !inner.contains("capture(") &&
            !inner.contains("onTitle(") &&
            !inner.contains("mediaTitle")
    }
    check("exactly two title overrides") {
        platform.split(
            "override fun onReceivedTitle(",
        ).size - 1 == 2
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaTitle(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onTitle = {") &&
            body.contains("mediaTitleStatusLine(") &&
            body.contains("mediaControlsStatus = line") &&
            body.contains(
                "mediaControlsStatusError = false",
            ) &&
            body.contains("touchStatus = line") &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia") &&
            !body.contains("viewerSession")
    }
    check("decoder not stopped by a title") {
        val body = platform.substringAfterLast(
            "override fun onReceivedTitle(",
        ).substringBefore(
            "// M6 step 420:",
        )
        !body.contains("destroy") &&
            !body.contains("loadUrl") &&
            !body.contains("reload")
    }
}
