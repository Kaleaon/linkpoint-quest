package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 665 (M6 step 611)
 * lives in its own file, like sections
 * 332-664. UNVERIFIED-ON-DEVICE.
 *
 * Survey: default focus highlight, the
 * remainder steps 598-610 left. The VR
 * keyboard requestFocus()s the standing
 * WebView so typed keys land in the
 * page field, but the platform's
 * default focus highlight rode its
 * default: focus can paint a flat
 * highlight rectangle over the whole
 * face texture. lockDownFocusHighlight
 * now pins it off on the standing
 * WebView and the new-window
 * transport; focus, taps and typing
 * are unchanged, and the page's own
 * :focus styling still draws.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-FOCUS-HIGHLIGHT.md.
 */
internal fun mediaWebViewFocusHighlightChecks(seed: File) {
    // --- 665. M6, media WebView focus
    // highlight lockdown, step 611
    // (docs/M6-MEDIA-WEBVIEW-FOCUS-HIGHLIGHT.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview focus highlight refused") {
        count(
            "webView.setDefaultFocusHighlightEnabled(false)",
        ) == 1
    }
    check("media webview focus highlight never allowed") {
        count("setDefaultFocusHighlightEnabled(true)") == 0
    }
    check("media webview focus highlight helper once") {
        count(
            "private fun lockDownFocusHighlight(",
        ) == 1
    }
    check("media webview focus highlight both webviews") {
        count("lockDownFocusHighlight(webView)") == 1 &&
            count("lockDownFocusHighlight(transport)") == 1
    }
    check("media webview focus highlight before script") {
        val lock = src.indexOf(
            "lockDownFocusHighlight(webView)\n" +
                "        // M6 step 612:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview focus highlight transport pinned") {
        count(
            "lockDownFocusHighlight(transport)\n" +
                "                // M6 step 612:",
        ) == 1
    }
    check("media webview focus highlight focus stands") {
        count("decoder.webView.requestFocus()") == 1 &&
            count("decoder.webView.isFocusable = true") == 1
    }
    check("media webview focus highlight prior pins stand") {
        count("lockDownFadingEdges(webView)") == 1 &&
            count("lockDownFadingEdges(transport)") == 1 &&
            count("settings.javaScriptEnabled = true") == 1 &&
            count("WebView(context)") == 2
    }
}
