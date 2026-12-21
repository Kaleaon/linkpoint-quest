package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 664 (M6 step 610)
 * lives in its own file, like sections
 * 332-663. UNVERIFIED-ON-DEVICE.
 *
 * Survey: fading edges, the remainder
 * step 599 left. That step pinned the
 * scrollbars and overscroll glow off,
 * but the vertical/horizontal fading
 * edges and scrollbar fading rode
 * their defaults: a drag-scroll can
 * paint the platform's faded edge into
 * the face texture, flat chrome over
 * the page. lockDownFadingEdges now
 * pins all three off on the standing
 * WebView and the new-window
 * transport; scrolling itself is
 * unchanged. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-FADING-EDGES.md.
 */
internal fun mediaWebViewFadingEdgesChecks(seed: File) {
    // --- 664. M6, media WebView
    // fading-edge lockdown, step 610
    // (docs/M6-MEDIA-WEBVIEW-FADING-EDGES.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview vertical fading refused") {
        count(
            "webView.isVerticalFadingEdgeEnabled = false",
        ) == 1
    }
    check("media webview horizontal fading refused") {
        count(
            "webView.isHorizontalFadingEdgeEnabled = false",
        ) == 1
    }
    check("media webview scrollbar fading refused") {
        count(
            "webView.isScrollbarFadingEnabled = false",
        ) == 1
    }
    check("media webview fading never allowed") {
        count("FadingEdgeEnabled = true") == 0 &&
            count("isScrollbarFadingEnabled = true") == 0
    }
    check("media webview fading helper once") {
        count(
            "private fun lockDownFadingEdges(",
        ) == 1
    }
    check("media webview fading both webviews") {
        count("lockDownFadingEdges(webView)") == 1 &&
            count("lockDownFadingEdges(transport)") == 1
    }
    check("media webview fading before script") {
        val lock = src.indexOf(
            "lockDownFadingEdges(webView)\n" +
                "        // M6 step 611:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview fading prior pins stand") {
        count("lockDownScrollChrome(webView)") == 1 &&
            count("lockDownScrollChrome(transport)") == 1 &&
            count("lockDownWebContentsDebugging()") == 3 &&
            count("settings.javaScriptEnabled = true") == 1 &&
            count("WebView(context)") == 2
    }
}
