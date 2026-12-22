package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 705 (M6 step 651)
 * lives in its own file, like sections
 * 332-704. UNVERIFIED-ON-DEVICE.
 *
 * Survey: accessibility traversal after.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:accessibilityTraversalAfter
 * could reorder accessibility traversal
 * around the media container behind
 * the page's own order.
 * lockDownAccessibilityTraversalAfter
 * pins accessibilityTraversalAfter to
 * View.NO_ID on the standing WebView
 * and the new-window transport; the
 * page's own traversal order stays as
 * authored.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ACCESSIBILITY-TRAVERSAL-AFTER.md.
 */
internal fun mediaWebViewAccessibilityTraversalAfterChecks(seed: File) {
    // --- 705. M6, media WebView
    // accessibility traversal after
    // lockdown, step 651
    // (docs/M6-MEDIA-WEBVIEW-ACCESSIBILITY-TRAVERSAL-AFTER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview accessibility traversal after pinned") {
        count("webView.accessibilityTraversalAfter =") == 1 &&
            count("View.NO_ID") == 10
    }
    check("media webview accessibility traversal after helper once") {
        count("private fun lockDownAccessibilityTraversalAfter(") == 1 &&
            count("lockDownAccessibilityTraversalAfter") == 3
    }
    check("media webview accessibility traversal after both webviews") {
        count("lockDownAccessibilityTraversalAfter(webView)") == 1 &&
            count("lockDownAccessibilityTraversalAfter(transport)") == 1
    }
    check("media webview accessibility traversal after before script") {
        val lock = src.indexOf(
            "lockDownAccessibilityTraversalAfter(webView)\n" +
                "        // M6 step 652:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview accessibility traversal after transport pinned") {
        count(
            "lockDownAccessibilityTraversalAfter(transport)\n" +
                "                // M6 step 652:",
        ) == 1
    }
    check("media webview accessibility traversal after after traversal before") {
        count(
            "lockDownAccessibilityTraversalBefore(webView)\n" +
                "        // M6 step 651:",
        ) == 1 &&
            count(
                "lockDownAccessibilityTraversalBefore(transport)\n" +
                    "                // M6 step 651:",
            ) == 1
    }
    check("media webview accessibility traversal after prior pins stand") {
        count("lockDownAccessibilityTraversalBefore(webView)") == 1 &&
            count("lockDownAccessibilityTraversalBefore(transport)") == 1 &&
            count("lockDownAccessibilityLiveRegion(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview accessibility traversal after script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
