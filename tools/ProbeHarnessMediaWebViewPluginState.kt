package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 828 (M6 step 774)
 * lives in its own file, like sections
 * 332-827. UNVERIFIED-ON-DEVICE.
 *
 * Survey: plugin state. It was unset
 * anywhere in the media source, so
 * nothing refused preset plugin
 * enablement the wearer never chose;
 * the default text encoding pin (773)
 * and the script pins did not cover
 * it. lockDownPluginState pins it OFF
 * (the platform default) on
 * the standing WebView and the
 * new-window transport. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-PLUGIN-STATE.md.
 */
internal fun mediaWebViewPluginStateChecks(
    seed: File,
) {
    // --- 828. M6, media WebView
    // plugin state lockdown,
    // step 774 (docs/M6-MEDIA-WEBVIEW-
    // PLUGIN-STATE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview plugin state pinned") {
        count("WebSettings.PluginState.OFF") == 1 &&
            count(".setPluginState(") == 1
    }
    check("media webview plugin state helper once") {
        count(
            "private fun lockDownPluginState(",
        ) == 1 &&
            count("lockDownPluginState(") == 3
    }
    check("media webview plugin state both webviews") {
        count("lockDownPluginState(webView)") == 1 &&
            count(
                "lockDownPluginState(transport)",
            ) == 1
    }
    check("media webview plugin state before script") {
        val lock = src.indexOf(
            "lockDownPluginState(webView)\n" +
                "        // M6 step 775:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview plugin state transport pinned") {
        count(
            "lockDownPluginState(transport)\n" +
                "                // M6 step 775:",
        ) == 1
    }
    check("media webview plugin state after default text encoding") {
        count(
            "lockDownDefaultTextEncodingName" +
                "(webView)\n" +
                "        // M6 step 774:",
        ) == 1 &&
            count(
                "lockDownDefaultTextEncodingName" +
                    "(transport)\n" +
                    "                // M6 step 774:",
            ) == 1
    }
    check("media webview plugin state prior pins stand") {
        count(
            "lockDownDefaultTextEncodingName(webView)",
        ) == 1 &&
            count("lockDownEnableSmoothTransition" +
                "(webView)") == 1 &&
            count("lockDownUserAgentString(webView)") == 1 &&
            count("lockDownAllowUniversalAccessFromFileURLs(webView)") == 1 &&
            count(
                "lockDownOffscreenPreRaster(webView)",
            ) == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview plugin state script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
