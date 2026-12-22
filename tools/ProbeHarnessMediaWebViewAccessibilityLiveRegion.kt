package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 703 (M6 step 649)
 * lives in its own file, like sections
 * 332-702. UNVERIFIED-ON-DEVICE.
 *
 * Survey: accessibility live region.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:accessibilityLiveRegion
 * to polite or assertive could make an
 * accessibility service announce
 * container changes over the page's own
 * live regions. lockDownAccessibilityLiveRegion
 * pins accessibilityLiveRegion to
 * ACCESSIBILITY_LIVE_REGION_NONE on the
 * standing WebView and the new-window
 * transport; the page's own live regions
 * stay announced as before.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ACCESSIBILITY-LIVE-REGION.md.
 */
internal fun mediaWebViewAccessibilityLiveRegionChecks(seed: File) {
    // --- 703. M6, media WebView
    // accessibility live region lockdown,
    // step 649
    // (docs/M6-MEDIA-WEBVIEW-ACCESSIBILITY-LIVE-REGION.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview accessibility live region pinned") {
        count("webView.accessibilityLiveRegion =") == 1 &&
            count("View.ACCESSIBILITY_LIVE_REGION_NONE") == 1
    }
    check("media webview accessibility live region helper once") {
        count("private fun lockDownAccessibilityLiveRegion(") == 1 &&
            count("lockDownAccessibilityLiveRegion") == 3
    }
    check("media webview accessibility live region both webviews") {
        count("lockDownAccessibilityLiveRegion(webView)") == 1 &&
            count("lockDownAccessibilityLiveRegion(transport)") == 1
    }
    check("media webview accessibility live region before script") {
        val lock = src.indexOf(
            "lockDownAccessibilityLiveRegion(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview accessibility live region transport pinned") {
        count(
            "lockDownAccessibilityLiveRegion(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview accessibility live region after pane title") {
        count(
            "lockDownAccessibilityPaneTitle(webView)\n" +
                "        // M6 step 649:",
        ) == 1 &&
            count(
                "lockDownAccessibilityPaneTitle(transport)\n" +
                    "                // M6 step 649:",
            ) == 1
    }
    check("media webview accessibility live region prior pins stand") {
        count("lockDownAccessibilityPaneTitle(webView)") == 1 &&
            count("lockDownAccessibilityPaneTitle(transport)") == 1 &&
            count("lockDownAccessibilityHeading(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview accessibility live region script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
