package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 699 (M6 step 645)
 * lives in its own file, like sections
 * 332-698. UNVERIFIED-ON-DEVICE.
 *
 * Survey: accessibility importance. It
 * was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:importantForAccessibility
 * to noHideDescendants could hide the
 * whole page from accessibility
 * services, or yes could force the
 * container itself into the tree.
 * lockDownImportantForAccessibility pins
 * importantForAccessibility to
 * View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
 * on the standing WebView and the
 * new-window transport; the page's
 * descendants stay readable as before.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-IMPORTANT-FOR-ACCESSIBILITY.md.
 */
internal fun mediaWebViewImportantForAccessibilityChecks(seed: File) {
    // --- 699. M6, media WebView
    // accessibility importance lockdown,
    // step 645
    // (docs/M6-MEDIA-WEBVIEW-IMPORTANT-FOR-ACCESSIBILITY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview accessibility importance pinned") {
        count("webView.importantForAccessibility =") == 1 &&
            count("View.IMPORTANT_FOR_ACCESSIBILITY_AUTO") == 1
    }
    check("media webview accessibility importance helper once") {
        count("private fun lockDownImportantForAccessibility(") == 1 &&
            count("lockDownImportantForAccessibility") == 3
    }
    check("media webview accessibility importance both webviews") {
        count("lockDownImportantForAccessibility(webView)") == 1 &&
            count("lockDownImportantForAccessibility(transport)") == 1
    }
    check("media webview accessibility importance before script") {
        val lock = src.indexOf(
            "lockDownImportantForAccessibility(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview accessibility importance transport pinned") {
        count(
            "lockDownImportantForAccessibility(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview accessibility importance after content description") {
        count(
            "lockDownContentDescription(webView)\n" +
                "        // M6 step 645:",
        ) == 1 &&
            count(
                "lockDownContentDescription(transport)\n" +
                    "                // M6 step 645:",
            ) == 1
    }
    check("media webview accessibility importance prior pins stand") {
        count("lockDownContentDescription(webView)") == 1 &&
            count("lockDownContentDescription(transport)") == 1 &&
            count("lockDownTooltipText(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview accessibility importance script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
