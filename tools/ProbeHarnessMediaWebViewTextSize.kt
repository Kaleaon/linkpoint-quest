package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 832 (M6 step 778)
 * lives in its own file, like sections
 * 332-831. UNVERIFIED-ON-DEVICE.
 *
 * Survey: text size. It was unset
 * anywhere in the media source, so
 * nothing refused a preset text size
 * the wearer never chose; the layout
 * algorithm pin (777) and the text
 * zoom pin (775) did not cover it.
 * lockDownTextSize pins it to NORMAL
 * (the documented platform default;
 * setTextSize is deprecated in favour
 * of setTextZoom) on the standing
 * WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-TEXT-SIZE.md.
 */
internal fun mediaWebViewTextSizeChecks(
    seed: File,
) {
    // --- 832. M6, media WebView text
    // size lockdown, step 778
    // (docs/M6-MEDIA-WEBVIEW-TEXT-
    // SIZE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview text size pinned") {
        count("TextSize.NORMAL") == 1 &&
            count(".setTextSize(") == 1
    }
    check("media webview text size helper once") {
        count(
            "private fun lockDownTextSize(",
        ) == 1 &&
            count("lockDownTextSize(") == 3
    }
    check("media webview text size both webviews") {
        count("lockDownTextSize(webView)") == 1 &&
            count(
                "lockDownTextSize(transport)",
            ) == 1
    }
    check("media webview text size before script") {
        val lock = src.indexOf(
            "lockDownTextSize(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview text size transport pinned") {
        count(
            "lockDownTextSize(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview text size after layout algorithm") {
        count(
            "lockDownLayoutAlgorithm(webView)\n" +
                "        // M6 step 778:",
        ) == 1 &&
            count(
                "lockDownLayoutAlgorithm(transport)\n" +
                    "                // M6 step 778:",
            ) == 1
    }
    check("media webview text size prior pins stand") {
        count(
            "lockDownLayoutAlgorithm(webView)",
        ) == 1 &&
            count("lockDownDefaultZoom(webView)") == 1 &&
            count("lockDownTextZoom(webView)") == 1 &&
            count("lockDownPluginState(webView)") == 1 &&
            count("lockDownDefaultTextEncodingName" +
                "(webView)") == 1 &&
            count("lockDownEnableSmoothTransition" +
                "(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview text size script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
