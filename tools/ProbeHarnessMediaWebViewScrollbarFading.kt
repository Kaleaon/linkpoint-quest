package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 728 (M6 step 674)
 * lives in its own file, like sections
 * 332-727. UNVERIFIED-ON-DEVICE.
 *
 * Survey: scrollbar fading. It was
 * unset anywhere in the media source,
 * so a theme or platform style setting
 * android:fadeScrollbars could make a
 * bar fade in and out over the media
 * page edge the wearer never chose,
 * even though ScrollChrome (599)
 * disabled the bars themselves.
 * lockDownScrollbarFading pins fading
 * off on the standing WebView and the
 * new-window transport.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-SCROLLBAR-FADING.md.
 */
internal fun mediaWebViewScrollbarFadingChecks(seed: File) {
    // --- 728. M6, media WebView scrollbar
    // fading lockdown, step 674
    // (docs/M6-MEDIA-WEBVIEW-SCROLLBAR-FADING.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview scrollbar fading pinned") {
        count("webView.setScrollbarFadingEnabled(false)") == 1
    }
    check("media webview scrollbar fading helper once") {
        count("private fun lockDownScrollbarFading(") == 1 &&
            count("lockDownScrollbarFading") == 3
    }
    check("media webview scrollbar fading both webviews") {
        count("lockDownScrollbarFading(webView)") == 1 &&
            count("lockDownScrollbarFading(transport)") == 1
    }
    check("media webview scrollbar fading before script") {
        val lock = src.indexOf(
            "lockDownScrollbarFading(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview scrollbar fading transport pinned") {
        count(
            "lockDownScrollbarFading(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview scrollbar fading after scroll bar size") {
        count(
            "lockDownScrollBarSize(webView)\n" +
                "        // M6 step 674:",
        ) == 1 &&
            count(
                "lockDownScrollBarSize(transport)\n" +
                    "                // M6 step 674:",
            ) == 1
    }
    check("media webview scrollbar fading prior pins stand") {
        count("lockDownScrollBarSize(webView)") == 1 &&
            count("lockDownScrollBarSize(transport)") == 1 &&
            count("lockDownScrollChrome(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview scrollbar fading script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
