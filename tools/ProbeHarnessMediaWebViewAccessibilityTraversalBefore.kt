package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 704 (M6 step 650)
 * lives in its own file, like sections
 * 332-703. UNVERIFIED-ON-DEVICE.
 *
 * Survey: accessibility traversal before.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:accessibilityTraversalBefore
 * could reorder accessibility traversal
 * around the media container ahead of
 * the page's own order.
 * lockDownAccessibilityTraversalBefore
 * pins accessibilityTraversalBefore to
 * View.NO_ID on the standing WebView
 * and the new-window transport; the
 * page's own traversal order stays as
 * authored.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ACCESSIBILITY-TRAVERSAL-BEFORE.md.
 */
internal fun mediaWebViewAccessibilityTraversalBeforeChecks(seed: File) {
    // --- 704. M6, media WebView
    // accessibility traversal before
    // lockdown, step 650
    // (docs/M6-MEDIA-WEBVIEW-ACCESSIBILITY-TRAVERSAL-BEFORE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview accessibility traversal before pinned") {
        count("webView.accessibilityTraversalBefore =") == 1 &&
            count("View.NO_ID") == 10
    }
    check("media webview accessibility traversal before helper once") {
        count("private fun lockDownAccessibilityTraversalBefore(") == 1 &&
            count("lockDownAccessibilityTraversalBefore") == 3
    }
    check("media webview accessibility traversal before both webviews") {
        count("lockDownAccessibilityTraversalBefore(webView)") == 1 &&
            count("lockDownAccessibilityTraversalBefore(transport)") == 1
    }
    check("media webview accessibility traversal before before script") {
        val lock = src.indexOf(
            "lockDownAccessibilityTraversalBefore(webView)\n" +
                "        // M6 step 651:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview accessibility traversal before transport pinned") {
        count(
            "lockDownAccessibilityTraversalBefore(transport)\n" +
                "                // M6 step 651:",
        ) == 1
    }
    check("media webview accessibility traversal before after live region") {
        count(
            "lockDownAccessibilityLiveRegion(webView)\n" +
                "        // M6 step 650:",
        ) == 1 &&
            count(
                "lockDownAccessibilityLiveRegion(transport)\n" +
                    "                // M6 step 650:",
            ) == 1
    }
    check("media webview accessibility traversal before prior pins stand") {
        count("lockDownAccessibilityLiveRegion(webView)") == 1 &&
            count("lockDownAccessibilityLiveRegion(transport)") == 1 &&
            count("lockDownAccessibilityPaneTitle(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview accessibility traversal before script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
