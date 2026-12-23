package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 788 (M6 step 734)
 * lives in its own file, like sections
 * 332-787. UNVERIFIED-ON-DEVICE.
 *
 * Survey: find listener. It was unset
 * anywhere in the media source, so
 * nothing refused a listener that would
 * report find-in-page results for the
 * container to code the wearer never
 * chose; the system UI visibility pin
 * (733) and the focus change pin (729)
 * did not cover it. lockDownFindListener
 * pins it to null (the default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-FIND-LISTENER.md.
 */
internal fun mediaWebViewFindListenerChecks(seed: File) {
    // --- 788. M6, media WebView find
    // listener lockdown, step 734
    // (docs/M6-MEDIA-WEBVIEW-FIND-LISTENER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview find listener pinned") {
        count("webView.setFindListener(null)") == 1 &&
            count("setFindListener") == 1
    }
    check("media webview find listener helper once") {
        count("private fun lockDownFindListener(") == 1 &&
            count("lockDownFindListener") == 3
    }
    check("media webview find listener both webviews") {
        count("lockDownFindListener(webView)") == 1 &&
            count("lockDownFindListener(transport)") == 1
    }
    check("media webview find listener before script") {
        val lock = src.indexOf(
            "lockDownFindListener(webView)\n" +
                "        // M6 step 735:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview find listener transport pinned") {
        count(
            "lockDownFindListener(transport)\n" +
                "                // M6 step 735:",
        ) == 1
    }
    check("media webview find listener after system ui visibility") {
        count(
            "lockDownOnSystemUiVisibilityChangeListener(webView)\n" +
                "        // M6 step 734:",
        ) == 1 &&
            count(
                "lockDownOnSystemUiVisibilityChangeListener(transport)\n" +
                    "                // M6 step 734:",
            ) == 1
    }
    check("media webview find listener prior pins stand") {
        count("lockDownOnSystemUiVisibilityChangeListener(webView)") == 1 &&
            count("lockDownAccessibilityDelegate(webView)") == 1 &&
            count("lockDownOnFocusChangeListener(webView)") == 1 &&
            count("lockDownLongPress(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview find listener script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
