package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 676 (M6 step 622)
 * lives in its own file, like sections
 * 332-675. UNVERIFIED-ON-DEVICE.
 *
 * Survey: view padding, the geometry
 * path step 621 left. Window insets are
 * refused, but view padding is a
 * separate path: any padding the theme
 * or platform style carries would inset
 * the page inside its prim face and
 * shift laser clicks off the pixels
 * they aim at, since the face texture
 * is the page at 1:1 (step 597).
 * lockDownPadding now pins padding to
 * zero on every side on the standing
 * WebView and the new-window transport;
 * taps, drag-scroll and typing work as
 * before. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-PADDING.md.
 */
internal fun mediaWebViewPaddingChecks(seed: File) {
    // --- 676. M6, media WebView padding
    // lockdown, step 622
    // (docs/M6-MEDIA-WEBVIEW-PADDING.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview padding zeroed") {
        count("webView.setPadding(0, 0, 0, 0)") == 1
    }
    check("media webview padding set once") {
        count("setPadding(") == 1 &&
            count("setPaddingRelative(") == 1
    }
    check("media webview padding helper once") {
        count("private fun lockDownPadding(") == 1
    }
    check("media webview padding both webviews") {
        count("lockDownPadding(webView)") == 1 &&
            count("lockDownPadding(transport)") == 1
    }
    check("media webview padding before script") {
        val lock = src.indexOf(
            "lockDownPadding(webView)\n" +
                "        // M6 step 623:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview padding transport pinned") {
        count(
            "lockDownPadding(transport)\n" +
                "                // M6 step 623:",
        ) == 1
    }
    check("media webview padding prior pins stand") {
        count("lockDownWindowInsets(webView)") == 1 &&
            count("lockDownWindowInsets(transport)") == 1 &&
            count("lockDownCapturedPointer(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview padding script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
