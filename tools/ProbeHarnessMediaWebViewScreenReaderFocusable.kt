package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 700 (M6 step 646)
 * lives in its own file, like sections
 * 332-699. UNVERIFIED-ON-DEVICE.
 *
 * Survey: screen-reader focusability.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:screenReaderFocusable
 * could make the container itself a
 * screen-reader focus stop ahead of the
 * page's own content.
 * lockDownScreenReaderFocusable pins
 * isScreenReaderFocusable to false on
 * the standing WebView and the
 * new-window transport; the page's
 * descendants stay readable and
 * focusable as before.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-SCREEN-READER-FOCUSABLE.md.
 */
internal fun mediaWebViewScreenReaderFocusableChecks(seed: File) {
    // --- 700. M6, media WebView
    // screen-reader focusability lockdown,
    // step 646
    // (docs/M6-MEDIA-WEBVIEW-SCREEN-READER-FOCUSABLE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview screen reader focusable pinned") {
        count("webView.isScreenReaderFocusable = false") == 1
    }
    check("media webview screen reader focusable helper once") {
        count("private fun lockDownScreenReaderFocusable(") == 1 &&
            count("lockDownScreenReaderFocusable") == 3
    }
    check("media webview screen reader focusable both webviews") {
        count("lockDownScreenReaderFocusable(webView)") == 1 &&
            count("lockDownScreenReaderFocusable(transport)") == 1
    }
    check("media webview screen reader focusable before script") {
        val lock = src.indexOf(
            "lockDownScreenReaderFocusable(webView)\n" +
                "        // M6 step 647:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview screen reader focusable transport pinned") {
        count(
            "lockDownScreenReaderFocusable(transport)\n" +
                "                // M6 step 647:",
        ) == 1
    }
    check("media webview screen reader focusable after accessibility importance") {
        count(
            "lockDownImportantForAccessibility(webView)\n" +
                "        // M6 step 646:",
        ) == 1 &&
            count(
                "lockDownImportantForAccessibility(transport)\n" +
                    "                // M6 step 646:",
            ) == 1
    }
    check("media webview screen reader focusable prior pins stand") {
        count("lockDownImportantForAccessibility(webView)") == 1 &&
            count("lockDownImportantForAccessibility(transport)") == 1 &&
            count("lockDownContentDescription(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview screen reader focusable script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
