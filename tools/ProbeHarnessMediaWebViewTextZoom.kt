package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 829 (M6 step 775)
 * lives in its own file, like sections
 * 332-828. UNVERIFIED-ON-DEVICE.
 *
 * Survey: text zoom. It was unset
 * anywhere in the media source, so
 * nothing refused a preset text zoom
 * the wearer never chose; the plugin
 * state pin (774) and the script pins
 * did not cover it. lockDownTextZoom
 * pins it to 100 (the platform
 * default) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-TEXT-ZOOM.md.
 */
internal fun mediaWebViewTextZoomChecks(
    seed: File,
) {
    // --- 829. M6, media WebView
    // text zoom lockdown,
    // step 775 (docs/M6-MEDIA-WEBVIEW-
    // TEXT-ZOOM.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview text zoom pinned") {
        count(".setTextZoom(100)") == 1
    }
    check("media webview text zoom helper once") {
        count(
            "private fun lockDownTextZoom(",
        ) == 1 &&
            count("lockDownTextZoom(") == 3
    }
    check("media webview text zoom both webviews") {
        count("lockDownTextZoom(webView)") == 1 &&
            count(
                "lockDownTextZoom(transport)",
            ) == 1
    }
    check("media webview text zoom before script") {
        val lock = src.indexOf(
            "lockDownTextZoom(webView)\n" +
                "        // M6 step 776:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview text zoom transport pinned") {
        count(
            "lockDownTextZoom(transport)\n" +
                "                // M6 step 776:",
        ) == 1
    }
    check("media webview text zoom after plugin state") {
        count(
            "lockDownPluginState(webView)\n" +
                "        // M6 step 775:",
        ) == 1 &&
            count(
                "lockDownPluginState(transport)\n" +
                    "                // M6 step 775:",
            ) == 1
    }
    check("media webview text zoom prior pins stand") {
        count(
            "lockDownPluginState(webView)",
        ) == 1 &&
            count("lockDownDefaultTextEncodingName" +
                "(webView)") == 1 &&
            count("lockDownEnableSmoothTransition" +
                "(webView)") == 1 &&
            count("lockDownUserAgentString(webView)") == 1 &&
            count("lockDownAllowUniversalAccessFromFileURLs(webView)") == 1 &&
            count(
                "lockDownOffscreenPreRaster(webView)",
            ) == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview text zoom script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
