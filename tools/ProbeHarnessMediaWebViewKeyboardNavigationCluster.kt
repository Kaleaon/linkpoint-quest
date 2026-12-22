package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 712 (M6 step 658)
 * lives in its own file, like sections
 * 332-711. UNVERIFIED-ON-DEVICE.
 *
 * Survey: keyboard-navigation cluster.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting
 * android:keyboardNavigationCluster
 * could make the media container a
 * keyboard navigation cluster and
 * change cluster traversal around the
 * page. lockDownKeyboardNavigationCluster
 * pins isKeyboardNavigationCluster to
 * false on the standing WebView and
 * the new-window transport; focus
 * order stays as authored.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-KEYBOARD-NAVIGATION-CLUSTER.md.
 */
internal fun mediaWebViewKeyboardNavigationClusterChecks(seed: File) {
    // --- 712. M6, media WebView
    // keyboard-navigation-cluster
    // lockdown, step 658
    // (docs/M6-MEDIA-WEBVIEW-KEYBOARD-NAVIGATION-CLUSTER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview keyboard navigation cluster pinned") {
        count("webView.isKeyboardNavigationCluster = false") == 1
    }
    check("media webview keyboard navigation cluster helper once") {
        count("private fun lockDownKeyboardNavigationCluster(") == 1 &&
            count("lockDownKeyboardNavigationCluster") == 3
    }
    check("media webview keyboard navigation cluster both webviews") {
        count("lockDownKeyboardNavigationCluster(webView)") == 1 &&
            count("lockDownKeyboardNavigationCluster(transport)") == 1
    }
    check("media webview keyboard navigation cluster before script") {
        val lock = src.indexOf(
            "lockDownKeyboardNavigationCluster(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview keyboard navigation cluster transport pinned") {
        count(
            "lockDownKeyboardNavigationCluster(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview keyboard navigation cluster after next focus down") {
        count(
            "lockDownNextFocusDown(webView)\n" +
                "        // M6 step 658:",
        ) == 1 &&
            count(
                "lockDownNextFocusDown(transport)\n" +
                    "                // M6 step 658:",
            ) == 1
    }
    check("media webview keyboard navigation cluster prior pins stand") {
        count("lockDownNextFocusDown(webView)") == 1 &&
            count("lockDownNextFocusDown(transport)") == 1 &&
            count("lockDownNextFocusUp(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview keyboard navigation cluster script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
