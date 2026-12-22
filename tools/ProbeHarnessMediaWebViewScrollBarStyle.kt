package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 723 (M6 step 669)
 * lives in its own file, like sections
 * 332-722. UNVERIFIED-ON-DEVICE.
 *
 * Survey: scroll bar style.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:scrollbars could
 * move the media container's scroll
 * bars outside the page or inset
 * them, changing the page's laid-out
 * width. lockDownScrollBarStyle pins
 * the style to
 * View.SCROLLBARS_INSIDE_OVERLAY on
 * the standing WebView and the
 * new-window transport; bars overlay
 * inside as authored.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-SCROLL-BAR-STYLE.md.
 */
internal fun mediaWebViewScrollBarStyleChecks(seed: File) {
    // --- 723. M6, media WebView scroll
    // bar style lockdown, step 669
    // (docs/M6-MEDIA-WEBVIEW-SCROLL-BAR-STYLE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview scroll bar style pinned") {
        count("webView.scrollBarStyle =") == 1 &&
            count("View.SCROLLBARS_INSIDE_OVERLAY") == 1
    }
    check("media webview scroll bar style helper once") {
        count("private fun lockDownScrollBarStyle(") == 1 &&
            count("lockDownScrollBarStyle") == 3
    }
    check("media webview scroll bar style both webviews") {
        count("lockDownScrollBarStyle(webView)") == 1 &&
            count("lockDownScrollBarStyle(transport)") == 1
    }
    check("media webview scroll bar style before script") {
        val lock = src.indexOf(
            "lockDownScrollBarStyle(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview scroll bar style transport pinned") {
        count(
            "lockDownScrollBarStyle(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview scroll bar style after layer type") {
        count(
            "lockDownLayerType(webView)\n" +
                "        // M6 step 669:",
        ) == 1 &&
            count(
                "lockDownLayerType(transport)\n" +
                    "                // M6 step 669:",
            ) == 1
    }
    check("media webview scroll bar style prior pins stand") {
        count("lockDownLayerType(webView)") == 1 &&
            count("lockDownLayerType(transport)") == 1 &&
            count("lockDownStateDescription(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview scroll bar style script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
