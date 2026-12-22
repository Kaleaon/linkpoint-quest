package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 706 (M6 step 652)
 * lives in its own file, like sections
 * 332-705. UNVERIFIED-ON-DEVICE.
 *
 * Survey: label-for. It was unset
 * anywhere in the media source, so a
 * theme or platform style setting
 * android:labelFor could make the media
 * container the accessibility label of
 * another view, lending the object-owner
 * page's presence to a control it does
 * not name. lockDownLabelFor pins
 * labelFor to View.NO_ID on the standing
 * WebView and the new-window transport;
 * the page labels only itself, as
 * authored.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-LABEL-FOR.md.
 */
internal fun mediaWebViewLabelForChecks(seed: File) {
    // --- 706. M6, media WebView
    // label-for lockdown, step 652
    // (docs/M6-MEDIA-WEBVIEW-LABEL-FOR.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview label for pinned") {
        count("webView.labelFor =") == 1 &&
            count("View.NO_ID") == 10
    }
    check("media webview label for helper once") {
        count("private fun lockDownLabelFor(") == 1 &&
            count("lockDownLabelFor") == 3
    }
    check("media webview label for both webviews") {
        count("lockDownLabelFor(webView)") == 1 &&
            count("lockDownLabelFor(transport)") == 1
    }
    check("media webview label for before script") {
        val lock = src.indexOf(
            "lockDownLabelFor(webView)\n" +
                "        // M6 step 653:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview label for transport pinned") {
        count(
            "lockDownLabelFor(transport)\n" +
                "                // M6 step 653:",
        ) == 1
    }
    check("media webview label for after traversal after") {
        count(
            "lockDownAccessibilityTraversalAfter(webView)\n" +
                "        // M6 step 652:",
        ) == 1 &&
            count(
                "lockDownAccessibilityTraversalAfter(transport)\n" +
                    "                // M6 step 652:",
            ) == 1
    }
    check("media webview label for prior pins stand") {
        count("lockDownAccessibilityTraversalAfter(webView)") == 1 &&
            count("lockDownAccessibilityTraversalAfter(transport)") == 1 &&
            count("lockDownAccessibilityTraversalBefore(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview label for script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
