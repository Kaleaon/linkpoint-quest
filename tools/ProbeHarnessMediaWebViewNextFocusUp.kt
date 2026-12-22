package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 710 (M6 step 656)
 * lives in its own file, like sections
 * 332-709. UNVERIFIED-ON-DEVICE.
 *
 * Survey: next-focus-up. It was
 * unset anywhere in the media source, so
 * a theme or platform style setting
 * android:nextFocusUp could send
 * D-pad-up focus leaving the media
 * container to an arbitrary view instead
 * of the platform's own traversal.
 * lockDownNextFocusUp pins
 * nextFocusUpId to View.NO_ID on
 * the standing WebView and the
 * new-window transport; focus order
 * stays as authored.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-NEXT-FOCUS-UP.md.
 */
internal fun mediaWebViewNextFocusUpChecks(seed: File) {
    // --- 710. M6, media WebView
    // next-focus-up lockdown, step 656
    // (docs/M6-MEDIA-WEBVIEW-NEXT-FOCUS-UP.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview next focus up pinned") {
        count("webView.nextFocusUpId =") == 1 &&
            count("View.NO_ID") == 10
    }
    check("media webview next focus up helper once") {
        count("private fun lockDownNextFocusUp(") == 1 &&
            count("lockDownNextFocusUp") == 3
    }
    check("media webview next focus up both webviews") {
        count("lockDownNextFocusUp(webView)") == 1 &&
            count("lockDownNextFocusUp(transport)") == 1
    }
    check("media webview next focus up before script") {
        val lock = src.indexOf(
            "lockDownNextFocusUp(webView)\n" +
                "        // M6 step 657:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview next focus up transport pinned") {
        count(
            "lockDownNextFocusUp(transport)\n" +
                "                // M6 step 657:",
        ) == 1
    }
    check("media webview next focus up after next focus right") {
        count(
            "lockDownNextFocusRight(webView)\n" +
                "        // M6 step 656:",
        ) == 1 &&
            count(
                "lockDownNextFocusRight(transport)\n" +
                    "                // M6 step 656:",
            ) == 1
    }
    check("media webview next focus up prior pins stand") {
        count("lockDownNextFocusRight(webView)") == 1 &&
            count("lockDownNextFocusRight(transport)") == 1 &&
            count("lockDownNextFocusLeft(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview next focus up script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
