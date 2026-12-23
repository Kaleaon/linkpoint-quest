package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 787 (M6 step 733)
 * lives in its own file, like sections
 * 332-786. UNVERIFIED-ON-DEVICE.
 *
 * Survey: system UI visibility change
 * listener. It was unset anywhere in
 * the media source, so nothing refused
 * a listener that would report the
 * container's system UI visibility
 * changes to code the wearer never
 * chose; the accessibility delegate
 * pin (732) and the focus change
 * listener pin (729) did not cover it.
 * lockDownOnSystemUiVisibilityChangeListener
 * pins it to null (the default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-ON-SYSTEM-UI-VISIBILITY-CHANGE-LISTENER.md.
 */
internal fun mediaWebViewOnSystemUiVisibilityChangeListenerChecks(seed: File) {
    // --- 787. M6, media WebView system
    // UI visibility change listener
    // lockdown, step 733
    // (docs/M6-MEDIA-WEBVIEW-ON-SYSTEM-UI-VISIBILITY-CHANGE-LISTENER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview system ui visibility listener pinned") {
        count("webView.setOnSystemUiVisibilityChangeListener(null)") == 1 &&
            count("setOnSystemUiVisibilityChangeListener") == 1
    }
    check("media webview system ui visibility listener helper once") {
        count("private fun lockDownOnSystemUiVisibilityChangeListener(") == 1 &&
            count("lockDownOnSystemUiVisibilityChangeListener") == 3
    }
    check("media webview system ui visibility listener both webviews") {
        count("lockDownOnSystemUiVisibilityChangeListener(webView)") == 1 &&
            count("lockDownOnSystemUiVisibilityChangeListener(transport)") == 1
    }
    check("media webview system ui visibility listener before script") {
        val lock = src.indexOf(
            "lockDownOnSystemUiVisibilityChangeListener(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview system ui visibility listener transport pinned") {
        count(
            "lockDownOnSystemUiVisibilityChangeListener(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview system ui visibility listener after accessibility delegate") {
        count(
            "lockDownAccessibilityDelegate(webView)\n" +
                "        // M6 step 733:",
        ) == 1 &&
            count(
                "lockDownAccessibilityDelegate(transport)\n" +
                    "                // M6 step 733:",
            ) == 1
    }
    check("media webview system ui visibility listener prior pins stand") {
        count("lockDownAccessibilityDelegate(webView)") == 1 &&
            count("lockDownTouchDelegate(webView)") == 1 &&
            count("lockDownOnFocusChangeListener(webView)") == 1 &&
            count("lockDownLongPress(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview system ui visibility listener script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
