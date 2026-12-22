package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 707 (M6 step 653)
 * lives in its own file, like sections
 * 332-706. UNVERIFIED-ON-DEVICE.
 *
 * Survey: next-focus-forward. It was
 * unset anywhere in the media source, so
 * a theme or platform style setting
 * android:nextFocusForward could send
 * keyboard/D-pad focus leaving the media
 * container to an arbitrary view instead
 * of the platform's own traversal.
 * lockDownNextFocusForward pins
 * nextFocusForwardId to View.NO_ID on
 * the standing WebView and the
 * new-window transport; focus order
 * stays as authored.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-NEXT-FOCUS-FORWARD.md.
 */
internal fun mediaWebViewNextFocusForwardChecks(seed: File) {
    // --- 707. M6, media WebView
    // next-focus-forward lockdown, step 653
    // (docs/M6-MEDIA-WEBVIEW-NEXT-FOCUS-FORWARD.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview next focus forward pinned") {
        count("webView.nextFocusForwardId =") == 1 &&
            count("View.NO_ID") == 10
    }
    check("media webview next focus forward helper once") {
        count("private fun lockDownNextFocusForward(") == 1 &&
            count("lockDownNextFocusForward") == 3
    }
    check("media webview next focus forward both webviews") {
        count("lockDownNextFocusForward(webView)") == 1 &&
            count("lockDownNextFocusForward(transport)") == 1
    }
    check("media webview next focus forward before script") {
        val lock = src.indexOf(
            "lockDownNextFocusForward(webView)\n" +
                "        // M6 step 654:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview next focus forward transport pinned") {
        count(
            "lockDownNextFocusForward(transport)\n" +
                "                // M6 step 654:",
        ) == 1
    }
    check("media webview next focus forward after label for") {
        count(
            "lockDownLabelFor(webView)\n" +
                "        // M6 step 653:",
        ) == 1 &&
            count(
                "lockDownLabelFor(transport)\n" +
                    "                // M6 step 653:",
            ) == 1
    }
    check("media webview next focus forward prior pins stand") {
        count("lockDownLabelFor(webView)") == 1 &&
            count("lockDownLabelFor(transport)") == 1 &&
            count("lockDownAccessibilityTraversalAfter(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview next focus forward script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
