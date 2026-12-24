package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 823 (M6 step 769)
 * lives in its own file, like sections
 * 332-822. UNVERIFIED-ON-DEVICE.
 *
 * Survey: allow-universal-access-from-
 * file-URLs. It was unset anywhere in
 * the media source, so nothing refused
 * a preset universal file-URL access
 * behaviour the wearer never chose; the
 * offscreen-pre-raster pin (768) and
 * the file-access pins did not cover it.
 * lockDownAllowUniversalAccessFromFileURLs
 * pins it off (the platform default) on
 * the standing WebView and the
 * new-window transport. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ALLOW-UNIVERSAL-ACCESS-FROM-FILE-URLS.md.
 */
internal fun mediaWebViewAllowUniversalAccessFromFileURLsChecks(
    seed: File,
) {
    // --- 823. M6, media WebView
    // allow-universal-access-from-file-URLs
    // lockdown, step 769
    // (docs/M6-MEDIA-WEBVIEW-ALLOW-UNIVERSAL-ACCESS-FROM-FILE-URLS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview universal file access pinned") {
        count(
            ".setAllowUniversalAccessFromFileURLs(false)",
        ) == 1
    }
    check("media webview universal file access helper once") {
        count(
            "private fun " +
                "lockDownAllowUniversalAccessFromFileURLs(",
        ) == 1 &&
            count(
                "lockDownAllowUniversalAccessFromFileURLs(",
            ) == 3
    }
    check("media webview universal file access both webviews") {
        count(
            "lockDownAllowUniversalAccessFromFileURLs(webView)",
        ) == 1 &&
            count(
                "lockDownAllowUniversalAccessFromFileURLs" +
                    "(transport)",
            ) == 1
    }
    check("media webview universal file access before script") {
        val lock = src.indexOf(
            "lockDownAllowUniversalAccessFromFileURLs" +
                "(webView)\n" +
                "        // M6 step 770:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview universal file access transport pinned") {
        count(
            "lockDownAllowUniversalAccessFromFileURLs" +
                "(transport)\n" +
                "                // M6 step 770:",
        ) == 1
    }
    check("media webview universal file access after offscreen") {
        count(
            "lockDownOffscreenPreRaster(webView)\n" +
                "        // M6 step 769:",
        ) == 1 &&
            count(
                "lockDownOffscreenPreRaster(transport)\n" +
                    "                // M6 step 769:",
            ) == 1
    }
    check("media webview universal file access prior pins stand") {
        count("lockDownOffscreenPreRaster(webView)") == 1 &&
            count("lockDownBlockNetworkImage(webView)") == 1 &&
            count(
                "lockDownLoadsImagesAutomatically(webView)",
            ) == 1 &&
            count("lockDownNeedInitialFocus(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview universal file access script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
