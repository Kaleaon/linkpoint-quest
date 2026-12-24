package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 827 (M6 step 773)
 * lives in its own file, like sections
 * 332-826. UNVERIFIED-ON-DEVICE.
 *
 * Survey: default text encoding. It was unset
 * anywhere in the media source, so
 * nothing refused a preset text
 * encoding the wearer never chose;
 * the smooth transition pin (772)
 * and the user-agent pin did not cover
 * it. lockDownDefaultTextEncodingName
 * pins it to null (the platform
 * default) on
 * the standing WebView and the
 * new-window transport. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-DEFAULT-TEXT-ENCODING-NAME.md.
 */
internal fun mediaWebViewDefaultTextEncodingNameChecks(
    seed: File,
) {
    // --- 827. M6, media WebView
    // default text encoding lockdown,
    // step 773 (docs/M6-MEDIA-WEBVIEW-
    // DEFAULT-TEXT-ENCODING-NAME.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview default text encoding pinned") {
        count(".setDefaultTextEncodingName(null)") == 1
    }
    check("media webview default text encoding helper once") {
        count(
            "private fun lockDownDefaultTextEncodingName(",
        ) == 1 &&
            count("lockDownDefaultTextEncodingName(") == 3
    }
    check("media webview default text encoding both webviews") {
        count("lockDownDefaultTextEncodingName(webView)") == 1 &&
            count(
                "lockDownDefaultTextEncodingName(transport)",
            ) == 1
    }
    check("media webview default text encoding before script") {
        val lock = src.indexOf(
            "lockDownDefaultTextEncodingName(webView)\n" +
                "        // M6 step 774:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview default text encoding transport pinned") {
        count(
            "lockDownDefaultTextEncodingName(transport)\n" +
                "                // M6 step 774:",
        ) == 1
    }
    check("media webview default text encoding after smooth transition") {
        count(
            "lockDownEnableSmoothTransition" +
                "(webView)\n" +
                "        // M6 step 773:",
        ) == 1 &&
            count(
                "lockDownEnableSmoothTransition" +
                    "(transport)\n" +
                    "                // M6 step 773:",
            ) == 1
    }
    check("media webview default text encoding prior pins stand") {
        count(
            "lockDownEnableSmoothTransition(webView)",
        ) == 1 &&
            count("lockDownUserAgentString" +
                "(webView)") == 1 &&
            count("lockDownAllowUniversalAccessFromFileURLs(webView)") == 1 &&
            count(
                "lockDownOffscreenPreRaster(webView)",
            ) == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview default text encoding script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
