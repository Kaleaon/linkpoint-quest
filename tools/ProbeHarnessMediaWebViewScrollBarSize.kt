package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 727 (M6 step 673)
 * lives in its own file, like sections
 * 332-726. UNVERIFIED-ON-DEVICE.
 *
 * Survey: scroll bar size. It was
 * unset anywhere in the media source,
 * so a theme or platform style setting
 * android:scrollbarSize could size a
 * bar over the media page edge the
 * wearer never chose, even though
 * ScrollChrome (599) disabled the bars
 * themselves. lockDownScrollBarSize
 * pins zero on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-SCROLL-BAR-SIZE.md.
 */
internal fun mediaWebViewScrollBarSizeChecks(seed: File) {
    // --- 727. M6, media WebView scroll
    // bar size lockdown, step 673
    // (docs/M6-MEDIA-WEBVIEW-SCROLL-BAR-SIZE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview scroll bar size pinned") {
        count("webView.setScrollBarSize(0)") == 1
    }
    check("media webview scroll bar size helper once") {
        count("private fun lockDownScrollBarSize(") == 1 &&
            count("lockDownScrollBarSize") == 3
    }
    check("media webview scroll bar size both webviews") {
        count("lockDownScrollBarSize(webView)") == 1 &&
            count("lockDownScrollBarSize(transport)") == 1
    }
    check("media webview scroll bar size before script") {
        val lock = src.indexOf(
            "lockDownScrollBarSize(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview scroll bar size transport pinned") {
        count(
            "lockDownScrollBarSize(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview scroll bar size after fading edge length") {
        count(
            "lockDownFadingEdgeLength(webView)\n" +
                "        // M6 step 673:",
        ) == 1 &&
            count(
                "lockDownFadingEdgeLength(transport)\n" +
                    "                // M6 step 673:",
            ) == 1
    }
    check("media webview scroll bar size prior pins stand") {
        count("lockDownFadingEdgeLength(webView)") == 1 &&
            count("lockDownFadingEdgeLength(transport)") == 1 &&
            count("lockDownScrollChrome(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview scroll bar size script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
