package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 713 (M6 step 659)
 * lives in its own file, like sections
 * 332-712. UNVERIFIED-ON-DEVICE.
 *
 * Survey: focused-by-default.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting
 * android:focusedByDefault could
 * make the media container the
 * default focus target and steal
 * initial focus from the page /
 * viewer. lockDownFocusedByDefault
 * pins isFocusedByDefault to false
 * on the standing WebView and the
 * new-window transport; focus stays
 * as authored / requested.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-FOCUSED-BY-DEFAULT.md.
 */
internal fun mediaWebViewFocusedByDefaultChecks(seed: File) {
    // --- 713. M6, media WebView
    // focused-by-default lockdown,
    // step 659
    // (docs/M6-MEDIA-WEBVIEW-FOCUSED-BY-DEFAULT.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview focused by default pinned") {
        count("webView.isFocusedByDefault = false") == 1
    }
    check("media webview focused by default helper once") {
        count("private fun lockDownFocusedByDefault(") == 1 &&
            count("lockDownFocusedByDefault") == 3
    }
    check("media webview focused by default both webviews") {
        count("lockDownFocusedByDefault(webView)") == 1 &&
            count("lockDownFocusedByDefault(transport)") == 1
    }
    check("media webview focused by default before script") {
        val lock = src.indexOf(
            "lockDownFocusedByDefault(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview focused by default transport pinned") {
        count(
            "lockDownFocusedByDefault(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview focused by default after keyboard navigation cluster") {
        count(
            "lockDownKeyboardNavigationCluster(webView)\n" +
                "        // M6 step 659:",
        ) == 1 &&
            count(
                "lockDownKeyboardNavigationCluster(transport)\n" +
                    "                // M6 step 659:",
            ) == 1
    }
    check("media webview focused by default prior pins stand") {
        count("lockDownKeyboardNavigationCluster(webView)") == 1 &&
            count("lockDownKeyboardNavigationCluster(transport)") == 1 &&
            count("lockDownNextFocusDown(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview focused by default script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
