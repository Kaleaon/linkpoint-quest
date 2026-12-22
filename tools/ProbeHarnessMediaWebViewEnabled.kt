package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 692 (M6 step 638)
 * lives in its own file, like sections
 * 332-691. UNVERIFIED-ON-DEVICE.
 *
 * Survey: enabled state. A theme or
 * platform style setting enabled=false
 * would leave the WebView ignoring
 * every laser tap, drag-scroll and key
 * event, so media would render but
 * never answer, and nothing later
 * re-enables it. lockDownEnabled pins
 * isEnabled=true on the standing
 * WebView and the new-window
 * transport; taps, drag-scroll and
 * typing work as before. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ENABLED.md.
 */
internal fun mediaWebViewEnabledChecks(seed: File) {
    // --- 692. M6, media WebView
    // enabled-state lockdown, step 638
    // (docs/M6-MEDIA-WEBVIEW-ENABLED.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview enabled pinned") {
        count("webView.isEnabled = true") == 1
    }
    check("media webview enabled helper once") {
        count("private fun lockDownEnabled(") == 1 &&
            count("lockDownEnabled") == 3
    }
    check("media webview enabled both webviews") {
        count("lockDownEnabled(webView)") == 1 &&
            count("lockDownEnabled(transport)") == 1
    }
    check("media webview enabled before script") {
        val lock = src.indexOf(
            "lockDownEnabled(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview enabled transport pinned") {
        count(
            "lockDownEnabled(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview enabled after descendant") {
        count(
            "lockDownDescendantFocusability(webView)\n" +
                "        // M6 step 638:",
        ) == 1 &&
            count(
                "lockDownDescendantFocusability(transport)\n" +
                    "                // M6 step 638:",
            ) == 1
    }
    check("media webview enabled prior pins stand") {
        count("lockDownDescendantFocusability(webView)") == 1 &&
            count("lockDownDescendantFocusability(transport)") == 1 &&
            count("lockDownTouchscreenBlocksFocus(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview enabled script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
