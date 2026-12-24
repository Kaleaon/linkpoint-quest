package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 831 (M6 step 777)
 * lives in its own file, like sections
 * 332-830. UNVERIFIED-ON-DEVICE.
 *
 * Survey: layout algorithm. It was
 * unset anywhere in the media source,
 * so nothing refused a preset layout
 * algorithm the wearer never chose;
 * the default zoom pin (776) and the
 * zoom pins did not cover it.
 * lockDownLayoutAlgorithm pins it to
 * NARROW_COLUMNS (the true documented
 * platform default, deprecated since
 * API 19; not TEXT_AUTOSIZING) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-LAYOUT-ALGORITHM.md.
 */
internal fun mediaWebViewLayoutAlgorithmChecks(
    seed: File,
) {
    // --- 831. M6, media WebView
    // layout algorithm lockdown,
    // step 777 (docs/M6-MEDIA-WEBVIEW-
    // LAYOUT-ALGORITHM.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview layout algorithm pinned") {
        count("LayoutAlgorithm.NARROW_COLUMNS") == 1 &&
            count(".setLayoutAlgorithm(") == 1
    }
    check("media webview layout algorithm helper once") {
        count(
            "private fun lockDownLayoutAlgorithm(",
        ) == 1 &&
            count("lockDownLayoutAlgorithm(") == 3
    }
    check("media webview layout algorithm both webviews") {
        count("lockDownLayoutAlgorithm(webView)") == 1 &&
            count(
                "lockDownLayoutAlgorithm(transport)",
            ) == 1
    }
    check("media webview layout algorithm before script") {
        val lock = src.indexOf(
            "lockDownLayoutAlgorithm(webView)\n" +
                "        // M6 step 778:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview layout algorithm transport pinned") {
        count(
            "lockDownLayoutAlgorithm(transport)\n" +
                "                // M6 step 778:",
        ) == 1
    }
    check("media webview layout algorithm after default zoom") {
        count(
            "lockDownDefaultZoom(webView)\n" +
                "        // M6 step 777:",
        ) == 1 &&
            count(
                "lockDownDefaultZoom(transport)\n" +
                    "                // M6 step 777:",
            ) == 1
    }
    check("media webview layout algorithm prior pins stand") {
        count(
            "lockDownDefaultZoom(webView)",
        ) == 1 &&
            count("lockDownTextZoom(webView)") == 1 &&
            count("lockDownPluginState(webView)") == 1 &&
            count("lockDownDefaultTextEncodingName" +
                "(webView)") == 1 &&
            count("lockDownEnableSmoothTransition" +
                "(webView)") == 1 &&
            count("lockDownUserAgentString(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview layout algorithm script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
