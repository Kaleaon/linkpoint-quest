package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 709 (M6 step 655)
 * lives in its own file, like sections
 * 332-708. UNVERIFIED-ON-DEVICE.
 *
 * Survey: next-focus-right. It was
 * unset anywhere in the media source, so
 * a theme or platform style setting
 * android:nextFocusRight could send
 * D-pad-right focus leaving the media
 * container to an arbitrary view instead
 * of the platform's own traversal.
 * lockDownNextFocusRight pins
 * nextFocusRightId to View.NO_ID on
 * the standing WebView and the
 * new-window transport; focus order
 * stays as authored.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-NEXT-FOCUS-RIGHT.md.
 */
internal fun mediaWebViewNextFocusRightChecks(seed: File) {
    // --- 709. M6, media WebView
    // next-focus-right lockdown, step 655
    // (docs/M6-MEDIA-WEBVIEW-NEXT-FOCUS-RIGHT.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview next focus right pinned") {
        count("webView.nextFocusRightId =") == 1 &&
            count("View.NO_ID") == 10
    }
    check("media webview next focus right helper once") {
        count("private fun lockDownNextFocusRight(") == 1 &&
            count("lockDownNextFocusRight") == 3
    }
    check("media webview next focus right both webviews") {
        count("lockDownNextFocusRight(webView)") == 1 &&
            count("lockDownNextFocusRight(transport)") == 1
    }
    check("media webview next focus right before script") {
        val lock = src.indexOf(
            "lockDownNextFocusRight(webView)\n" +
                "        // M6 step 656:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview next focus right transport pinned") {
        count(
            "lockDownNextFocusRight(transport)\n" +
                "                // M6 step 656:",
        ) == 1
    }
    check("media webview next focus right after next focus left") {
        count(
            "lockDownNextFocusLeft(webView)\n" +
                "        // M6 step 655:",
        ) == 1 &&
            count(
                "lockDownNextFocusLeft(transport)\n" +
                    "                // M6 step 655:",
            ) == 1
    }
    check("media webview next focus right prior pins stand") {
        count("lockDownNextFocusLeft(webView)") == 1 &&
            count("lockDownNextFocusLeft(transport)") == 1 &&
            count("lockDownLabelFor(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview next focus right script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
