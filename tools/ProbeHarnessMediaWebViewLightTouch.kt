package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 833 (M6 step 779)
 * lives in its own file, like sections
 * 332-832. UNVERIFIED-ON-DEVICE.
 *
 * Survey: light touch. It was unset
 * anywhere in the media source, so
 * nothing refused a preset light-touch
 * behaviour the wearer never chose;
 * the text size pin (778) and the
 * touch pins did not cover it.
 * lockDownLightTouch pins it to false
 * (the platform default;
 * setLightTouchEnabled is deprecated/
 * obsolete since Jelly Bean and has
 * no effect) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-LIGHT-TOUCH.md.
 */
internal fun mediaWebViewLightTouchChecks(
    seed: File,
) {
    // --- 833. M6, media WebView light
    // touch lockdown, step 779
    // (docs/M6-MEDIA-WEBVIEW-LIGHT-
    // TOUCH.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview light touch pinned") {
        count(".setLightTouchEnabled(") == 1 &&
            count(
                "setLightTouchEnabled(\n" +
                    "            false,",
            ) == 1
    }
    check("media webview light touch helper once") {
        count(
            "private fun lockDownLightTouch(",
        ) == 1 &&
            count("lockDownLightTouch(") == 3
    }
    check("media webview light touch both webviews") {
        count("lockDownLightTouch(webView)") == 1 &&
            count(
                "lockDownLightTouch(transport)",
            ) == 1
    }
    check("media webview light touch before script") {
        val lock = src.indexOf(
            "lockDownLightTouch(webView)\n" +
                "        // M6 step 780:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview light touch transport pinned") {
        count(
            "lockDownLightTouch(transport)\n" +
                "                // M6 step 780:",
        ) == 1
    }
    check("media webview light touch after text size") {
        count(
            "lockDownTextSize(webView)\n" +
                "        // M6 step 779:",
        ) == 1 &&
            count(
                "lockDownTextSize(transport)\n" +
                    "                // M6 step 779:",
            ) == 1
    }
    check("media webview light touch prior pins stand") {
        count("lockDownTextSize(webView)") == 1 &&
            count(
                "lockDownLayoutAlgorithm(webView)",
            ) == 1 &&
            count("lockDownDefaultZoom(webView)") == 1 &&
            count("lockDownTextZoom(webView)") == 1 &&
            count("lockDownPluginState(webView)") == 1 &&
            count("lockDownDefaultTextEncodingName" +
                "(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview light touch script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
