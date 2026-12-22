package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 701 (M6 step 647)
 * lives in its own file, like sections
 * 332-700. UNVERIFIED-ON-DEVICE.
 *
 * Survey: accessibility heading.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:accessibilityHeading
 * could make the container itself a
 * heading in accessibility navigation
 * ahead of the page's own headings.
 * lockDownAccessibilityHeading pins
 * isAccessibilityHeading to false on
 * the standing WebView and the
 * new-window transport; the page's
 * own headings stay navigable as
 * before.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ACCESSIBILITY-HEADING.md.
 */
internal fun mediaWebViewAccessibilityHeadingChecks(seed: File) {
    // --- 701. M6, media WebView
    // accessibility heading lockdown,
    // step 647
    // (docs/M6-MEDIA-WEBVIEW-ACCESSIBILITY-HEADING.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview accessibility heading pinned") {
        count("webView.isAccessibilityHeading = false") == 1
    }
    check("media webview accessibility heading helper once") {
        count("private fun lockDownAccessibilityHeading(") == 1 &&
            count("lockDownAccessibilityHeading") == 3
    }
    check("media webview accessibility heading both webviews") {
        count("lockDownAccessibilityHeading(webView)") == 1 &&
            count("lockDownAccessibilityHeading(transport)") == 1
    }
    check("media webview accessibility heading before script") {
        val lock = src.indexOf(
            "lockDownAccessibilityHeading(webView)\n" +
                "        // M6 step 648:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview accessibility heading transport pinned") {
        count(
            "lockDownAccessibilityHeading(transport)\n" +
                "                // M6 step 648:",
        ) == 1
    }
    check("media webview accessibility heading after screen reader focusable") {
        count(
            "lockDownScreenReaderFocusable(webView)\n" +
                "        // M6 step 647:",
        ) == 1 &&
            count(
                "lockDownScreenReaderFocusable(transport)\n" +
                    "                // M6 step 647:",
            ) == 1
    }
    check("media webview accessibility heading prior pins stand") {
        count("lockDownScreenReaderFocusable(webView)") == 1 &&
            count("lockDownScreenReaderFocusable(transport)") == 1 &&
            count("lockDownImportantForAccessibility(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview accessibility heading script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
