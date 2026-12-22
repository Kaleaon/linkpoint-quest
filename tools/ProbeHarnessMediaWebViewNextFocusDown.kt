package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 711 (M6 step 657)
 * lives in its own file, like sections
 * 332-710. UNVERIFIED-ON-DEVICE.
 *
 * Survey: next-focus-down. It was
 * unset anywhere in the media source, so
 * a theme or platform style setting
 * android:nextFocusDown could send
 * D-pad-down focus leaving the media
 * container to an arbitrary view instead
 * of the platform's own traversal.
 * lockDownNextFocusDown pins
 * nextFocusDownId to View.NO_ID on
 * the standing WebView and the
 * new-window transport; focus order
 * stays as authored.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-NEXT-FOCUS-DOWN.md.
 */
internal fun mediaWebViewNextFocusDownChecks(seed: File) {
    // --- 711. M6, media WebView
    // next-focus-down lockdown, step 657
    // (docs/M6-MEDIA-WEBVIEW-NEXT-FOCUS-DOWN.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview next focus down pinned") {
        count("webView.nextFocusDownId =") == 1 &&
            count("View.NO_ID") == 10
    }
    check("media webview next focus down helper once") {
        count("private fun lockDownNextFocusDown(") == 1 &&
            count("lockDownNextFocusDown") == 3
    }
    check("media webview next focus down both webviews") {
        count("lockDownNextFocusDown(webView)") == 1 &&
            count("lockDownNextFocusDown(transport)") == 1
    }
    check("media webview next focus down before script") {
        val lock = src.indexOf(
            "lockDownNextFocusDown(webView)\n" +
                "        // M6 step 658:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview next focus down transport pinned") {
        count(
            "lockDownNextFocusDown(transport)\n" +
                "                // M6 step 658:",
        ) == 1
    }
    check("media webview next focus down after next focus up") {
        count(
            "lockDownNextFocusUp(webView)\n" +
                "        // M6 step 657:",
        ) == 1 &&
            count(
                "lockDownNextFocusUp(transport)\n" +
                    "                // M6 step 657:",
            ) == 1
    }
    check("media webview next focus down prior pins stand") {
        count("lockDownNextFocusUp(webView)") == 1 &&
            count("lockDownNextFocusUp(transport)") == 1 &&
            count("lockDownNextFocusRight(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview next focus down script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
