package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 816 (M6 step 762)
 * lives in its own file, like sections
 * 332-815. UNVERIFIED-ON-DEVICE.
 *
 * Survey: system UI visibility. It was
 * unset anywhere in the media source, so
 * nothing refused preset system-UI flags
 * the wearer never chose; the transition
 * visibility pin (761) and the system-UI
 * listener pin did not cover it.
 * lockDownSystemUiVisibility pins it to
 * zero (the platform default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-SYSTEM-UI-VISIBILITY.md.
 */
internal fun mediaWebViewSystemUiVisibilityChecks(seed: File) {
    // --- 816. M6, media WebView system
    // UI visibility lockdown, step 762
    // (docs/M6-MEDIA-WEBVIEW-SYSTEM-UI-VISIBILITY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview system ui visibility pinned") {
        count("setSystemUiVisibility(0)") == 1
    }
    check("media webview system ui visibility helper once") {
        count("private fun lockDownSystemUiVisibility(") == 1 &&
            count("lockDownSystemUiVisibility(") == 3
    }
    check("media webview system ui visibility both webviews") {
        count("lockDownSystemUiVisibility(webView)") == 1 &&
            count("lockDownSystemUiVisibility(transport)") == 1
    }
    check("media webview system ui visibility before script") {
        val lock = src.indexOf(
            "lockDownSystemUiVisibility(webView)\n" +
                "        // M6 step 763:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview system ui visibility transport pinned") {
        count(
            "lockDownSystemUiVisibility(transport)\n" +
                "                // M6 step 763:",
        ) == 1
    }
    check("media webview system ui visibility after transition visibility") {
        count(
            "lockDownTransitionVisibility(webView)\n" +
                "        // M6 step 762:",
        ) == 1 &&
            count(
                "lockDownTransitionVisibility(transport)\n" +
                    "                // M6 step 762:",
            ) == 1
    }
    check("media webview system ui visibility prior pins stand") {
        count("lockDownTransitionVisibility(webView)") == 1 &&
            count("lockDownVerticalScrollbarOverlay(webView)") == 1 &&
            count("lockDownHorizontalScrollbarOverlay(webView)") == 1 &&
            count("lockDownRendererPriorityPolicy(webView)") == 1 &&
            count("lockDownNetworkAvailable(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview system ui visibility script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
