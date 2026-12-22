package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 702 (M6 step 648)
 * lives in its own file, like sections
 * 332-701. UNVERIFIED-ON-DEVICE.
 *
 * Survey: accessibility pane title.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:accessibilityPaneTitle
 * could make an accessibility service
 * announce a stock pane title for the
 * container itself ahead of the page's
 * own title. lockDownAccessibilityPaneTitle
 * pins accessibilityPaneTitle to null
 * on the standing WebView and the
 * new-window transport; the page's
 * own title stays readable as before.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ACCESSIBILITY-PANE-TITLE.md.
 */
internal fun mediaWebViewAccessibilityPaneTitleChecks(seed: File) {
    // --- 702. M6, media WebView
    // accessibility pane title lockdown,
    // step 648
    // (docs/M6-MEDIA-WEBVIEW-ACCESSIBILITY-PANE-TITLE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview accessibility pane title pinned") {
        count("webView.accessibilityPaneTitle = null") == 1
    }
    check("media webview accessibility pane title helper once") {
        count("private fun lockDownAccessibilityPaneTitle(") == 1 &&
            count("lockDownAccessibilityPaneTitle") == 3
    }
    check("media webview accessibility pane title both webviews") {
        count("lockDownAccessibilityPaneTitle(webView)") == 1 &&
            count("lockDownAccessibilityPaneTitle(transport)") == 1
    }
    check("media webview accessibility pane title before script") {
        val lock = src.indexOf(
            "lockDownAccessibilityPaneTitle(webView)\n" +
                "        // M6 step 649:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview accessibility pane title transport pinned") {
        count(
            "lockDownAccessibilityPaneTitle(transport)\n" +
                "                // M6 step 649:",
        ) == 1
    }
    check("media webview accessibility pane title after accessibility heading") {
        count(
            "lockDownAccessibilityHeading(webView)\n" +
                "        // M6 step 648:",
        ) == 1 &&
            count(
                "lockDownAccessibilityHeading(transport)\n" +
                    "                // M6 step 648:",
            ) == 1
    }
    check("media webview accessibility pane title prior pins stand") {
        count("lockDownAccessibilityHeading(webView)") == 1 &&
            count("lockDownAccessibilityHeading(transport)") == 1 &&
            count("lockDownScreenReaderFocusable(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview accessibility pane title script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
