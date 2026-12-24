package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 830 (M6 step 776)
 * lives in its own file, like sections
 * 332-829. UNVERIFIED-ON-DEVICE.
 *
 * Survey: default zoom. It was unset
 * anywhere in the media source, so
 * nothing refused a preset default zoom
 * the wearer never chose; the text zoom
 * pin (775) and the zoom pins did not
 * cover it. lockDownDefaultZoom pins it
 * to MEDIUM (the platform default) on
 * the standing WebView and the
 * new-window transport. Shell-owned, no
 * SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-DEFAULT-ZOOM.md.
 */
internal fun mediaWebViewDefaultZoomChecks(
    seed: File,
) {
    // --- 830. M6, media WebView
    // default zoom lockdown,
    // step 776 (docs/M6-MEDIA-WEBVIEW-
    // DEFAULT-ZOOM.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview default zoom pinned") {
        count("WebSettings.ZoomDensity.MEDIUM") == 1 &&
            count(".setDefaultZoom(") == 1
    }
    check("media webview default zoom helper once") {
        count(
            "private fun lockDownDefaultZoom(",
        ) == 1 &&
            count("lockDownDefaultZoom(") == 3
    }
    check("media webview default zoom both webviews") {
        count("lockDownDefaultZoom(webView)") == 1 &&
            count(
                "lockDownDefaultZoom(transport)",
            ) == 1
    }
    check("media webview default zoom before script") {
        val lock = src.indexOf(
            "lockDownDefaultZoom(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview default zoom transport pinned") {
        count(
            "lockDownDefaultZoom(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview default zoom after text zoom") {
        count(
            "lockDownTextZoom(webView)\n" +
                "        // M6 step 776:",
        ) == 1 &&
            count(
                "lockDownTextZoom(transport)\n" +
                    "                // M6 step 776:",
            ) == 1
    }
    check("media webview default zoom prior pins stand") {
        count(
            "lockDownTextZoom(webView)",
        ) == 1 &&
            count("lockDownPluginState(webView)") == 1 &&
            count("lockDownDefaultTextEncodingName" +
                "(webView)") == 1 &&
            count("lockDownEnableSmoothTransition" +
                "(webView)") == 1 &&
            count("lockDownUserAgentString(webView)") == 1 &&
            count("lockDownAllowUniversalAccessFromFileURLs(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview default zoom script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
