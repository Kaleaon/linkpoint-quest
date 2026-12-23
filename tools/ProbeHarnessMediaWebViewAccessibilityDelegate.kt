package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 786 (M6 step 732)
 * lives in its own file, like sections
 * 332-785. UNVERIFIED-ON-DEVICE.
 *
 * Survey: accessibility delegate. It was
 * unset anywhere in the media source, so
 * nothing refused a delegate that would
 * intercept the container's accessibility
 * events and node info the wearer never
 * chose; the touch delegate pin (731)
 * and the important-for-accessibility
 * pin did not cover it.
 * lockDownAccessibilityDelegate pins it
 * to null (the default) on the standing
 * WebView and the new-window transport.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ACCESSIBILITY-DELEGATE.md.
 */
internal fun mediaWebViewAccessibilityDelegateChecks(seed: File) {
    // --- 786. M6, media WebView
    // accessibility-delegate lockdown,
    // step 732
    // (docs/M6-MEDIA-WEBVIEW-ACCESSIBILITY-DELEGATE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview accessibility delegate pinned") {
        count("webView.accessibilityDelegate = null") == 1 &&
            count("accessibilityDelegate") == 1
    }
    check("media webview accessibility delegate helper once") {
        count("private fun lockDownAccessibilityDelegate(") == 1 &&
            count("lockDownAccessibilityDelegate") == 3
    }
    check("media webview accessibility delegate both webviews") {
        count("lockDownAccessibilityDelegate(webView)") == 1 &&
            count("lockDownAccessibilityDelegate(transport)") == 1
    }
    check("media webview accessibility delegate before script") {
        val lock = src.indexOf(
            "lockDownAccessibilityDelegate(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview accessibility delegate transport pinned") {
        count(
            "lockDownAccessibilityDelegate(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview accessibility delegate after touch delegate") {
        count(
            "lockDownTouchDelegate(webView)\n" +
                "        // M6 step 732:",
        ) == 1 &&
            count(
                "lockDownTouchDelegate(transport)\n" +
                    "                // M6 step 732:",
            ) == 1
    }
    check("media webview accessibility delegate prior pins stand") {
        count("lockDownTouchDelegate(webView)") == 1 &&
            count("lockDownOnCreateContextMenuListener(webView)") == 1 &&
            count("lockDownImportantForAccessibility(webView)") == 1 &&
            count("lockDownLongPress(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview accessibility delegate script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
