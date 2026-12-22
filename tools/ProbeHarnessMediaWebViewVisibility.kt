package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 693 (M6 step 639)
 * lives in its own file, like sections
 * 332-692. UNVERIFIED-ON-DEVICE.
 *
 * Survey: visibility. A theme or
 * platform style setting
 * visibility=gone or invisible would
 * leave the prim face blank — the page
 * loads and answers but never paints,
 * and nothing later makes it visible.
 * lockDownVisibility pins
 * visibility=View.VISIBLE on the
 * standing WebView and the new-window
 * transport; taps, drag-scroll and
 * typing work as before. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-VISIBILITY.md.
 */
internal fun mediaWebViewVisibilityChecks(seed: File) {
    // --- 693. M6, media WebView
    // visibility lockdown, step 639
    // (docs/M6-MEDIA-WEBVIEW-VISIBILITY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview visibility pinned") {
        count("webView.visibility = View.VISIBLE") == 1
    }
    check("media webview visibility helper once") {
        count("private fun lockDownVisibility(") == 1 &&
            count("lockDownVisibility") == 3
    }
    check("media webview visibility both webviews") {
        count("lockDownVisibility(webView)") == 1 &&
            count("lockDownVisibility(transport)") == 1
    }
    check("media webview visibility before script") {
        val lock = src.indexOf(
            "lockDownVisibility(webView)\n" +
                "        // M6 step 640:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview visibility transport pinned") {
        count(
            "lockDownVisibility(transport)\n" +
                "                // M6 step 640:",
        ) == 1
    }
    check("media webview visibility after enabled") {
        count(
            "lockDownEnabled(webView)\n" +
                "        // M6 step 639:",
        ) == 1 &&
            count(
                "lockDownEnabled(transport)\n" +
                    "                // M6 step 639:",
            ) == 1
    }
    check("media webview visibility prior pins stand") {
        count("lockDownEnabled(webView)") == 1 &&
            count("lockDownEnabled(transport)") == 1 &&
            count("lockDownDescendantFocusability(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview visibility script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
