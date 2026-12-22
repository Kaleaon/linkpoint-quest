package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 708 (M6 step 654)
 * lives in its own file, like sections
 * 332-707. UNVERIFIED-ON-DEVICE.
 *
 * Survey: next-focus-left. It was
 * unset anywhere in the media source, so
 * a theme or platform style setting
 * android:nextFocusLeft could send
 * D-pad-left focus leaving the media
 * container to an arbitrary view instead
 * of the platform's own traversal.
 * lockDownNextFocusLeft pins
 * nextFocusLeftId to View.NO_ID on
 * the standing WebView and the
 * new-window transport; focus order
 * stays as authored.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-NEXT-FOCUS-LEFT.md.
 */
internal fun mediaWebViewNextFocusLeftChecks(seed: File) {
    // --- 708. M6, media WebView
    // next-focus-left lockdown, step 654
    // (docs/M6-MEDIA-WEBVIEW-NEXT-FOCUS-LEFT.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview next focus left pinned") {
        count("webView.nextFocusLeftId =") == 1 &&
            count("View.NO_ID") == 10
    }
    check("media webview next focus left helper once") {
        count("private fun lockDownNextFocusLeft(") == 1 &&
            count("lockDownNextFocusLeft") == 3
    }
    check("media webview next focus left both webviews") {
        count("lockDownNextFocusLeft(webView)") == 1 &&
            count("lockDownNextFocusLeft(transport)") == 1
    }
    check("media webview next focus left before script") {
        val lock = src.indexOf(
            "lockDownNextFocusLeft(webView)\n" +
                "        // M6 step 655:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview next focus left transport pinned") {
        count(
            "lockDownNextFocusLeft(transport)\n" +
                "                // M6 step 655:",
        ) == 1
    }
    check("media webview next focus left after next focus forward") {
        count(
            "lockDownNextFocusForward(webView)\n" +
                "        // M6 step 654:",
        ) == 1 &&
            count(
                "lockDownNextFocusForward(transport)\n" +
                    "                // M6 step 654:",
            ) == 1
    }
    check("media webview next focus left prior pins stand") {
        count("lockDownNextFocusForward(webView)") == 1 &&
            count("lockDownNextFocusForward(transport)") == 1 &&
            count("lockDownLabelFor(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview next focus left script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
