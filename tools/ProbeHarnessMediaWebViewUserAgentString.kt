package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 824 (M6 step 770)
 * lives in its own file, like sections
 * 332-823. UNVERIFIED-ON-DEVICE.
 *
 * Survey: user-agent string. It was unset
 * anywhere in the media source, so
 * nothing refused a preset user-agent
 * identity the wearer never chose; the
 * allow-universal-access-from-file-URLs
 * pin (769) and the network pins did not
 * cover it. lockDownUserAgentString pins
 * it to null (the platform default) on
 * the standing WebView and the
 * new-window transport. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-USER-AGENT-STRING.md.
 */
internal fun mediaWebViewUserAgentStringChecks(
    seed: File,
) {
    // --- 824. M6, media WebView
    // user-agent string lockdown, step 770
    // (docs/M6-MEDIA-WEBVIEW-USER-AGENT-STRING.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview user agent string pinned") {
        count(".setUserAgentString(null)") == 1
    }
    check("media webview user agent string helper once") {
        count(
            "private fun lockDownUserAgentString(",
        ) == 1 &&
            count("lockDownUserAgentString(") == 3
    }
    check("media webview user agent string both webviews") {
        count("lockDownUserAgentString(webView)") == 1 &&
            count(
                "lockDownUserAgentString(transport)",
            ) == 1
    }
    check("media webview user agent string before script") {
        val lock = src.indexOf(
            "lockDownUserAgentString(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview user agent string transport pinned") {
        count(
            "lockDownUserAgentString(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview user agent string after universal") {
        count(
            "lockDownAllowUniversalAccessFromFileURLs" +
                "(webView)\n" +
                "        // M6 step 770:",
        ) == 1 &&
            count(
                "lockDownAllowUniversalAccessFromFileURLs" +
                    "(transport)\n" +
                    "                // M6 step 770:",
            ) == 1
    }
    check("media webview user agent string prior pins stand") {
        count(
            "lockDownAllowUniversalAccessFromFileURLs" +
                "(webView)",
        ) == 1 &&
            count("lockDownOffscreenPreRaster(webView)") == 1 &&
            count("lockDownBlockNetworkImage(webView)") == 1 &&
            count(
                "lockDownLoadsImagesAutomatically(webView)",
            ) == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview user agent string script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
