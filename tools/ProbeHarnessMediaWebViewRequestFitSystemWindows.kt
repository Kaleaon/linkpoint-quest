package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 874 (M6 step 820)
 * lives in its own file, like sections
 * 332-873. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset pending
 * system-window fit. A fresh WebView
 * has no parent window to fit and
 * fitsSystemWindows is already pinned
 * false, and no state is ever
 * restored here, but
 * requestFitSystemWindows was unset
 * anywhere in the media source (0
 * hits in app/src, tools, docs), so
 * nothing refused a preset pending
 * system-window fit the wearer never
 * chose; the dispatch window system
 * UI visibility pin (819) only covers
 * window flags, not a pending fit.
 * lockDownRequestFitSystemWindows
 * requests it before any page loads
 * on the standing WebView path and
 * the new-window transport path
 * (idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-REQUEST-FIT-SYSTEM-WINDOWS.md.
 */
internal fun mediaWebViewRequestFitSystemWindowsChecks(
    seed: File,
) {
    // --- 874. M6, media WebView
    // request fit system windows
    // lockdown, step 820
    // (docs/M6-MEDIA-WEBVIEW-REQUEST-FIT-SYSTEM-WINDOWS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview request fit system windows pinned") {
        count(".requestFitSystemWindows(") == 1 &&
            count("requestFitSystemWindows(") == 1
    }
    check("media webview request fit system windows helper once") {
        count(
            "private fun lockDownRequestFitSystemWindows(",
        ) == 1 &&
            count("lockDownRequestFitSystemWindows(") == 3
    }
    check("media webview request fit system windows both paths") {
        count(
            "lockDownRequestFitSystemWindows(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownRequestFitSystemWindows(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview request fit system windows before script") {
        val lock = src.indexOf(
            "lockDownRequestFitSystemWindows(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview request fit system windows transport pinned") {
        count(
            "lockDownDispatchWindowSystemUiVisibility(transport)\n" +
                "                // M6 step 820:",
        ) == 1
    }
    check("media webview request fit system windows after window system ui") {
        count(
            "lockDownDispatchWindowSystemUiVisibility(webView)\n" +
                "        // M6 step 820:",
        ) == 1 &&
            count(
                "lockDownDispatchWindowSystemUiVisibility(transport)\n" +
                    "                // M6 step 820:",
            ) == 1
    }
    check("media webview request fit system windows prior pins stand") {
        count("lockDownDispatchWindowSystemUiVisibility(") == 3 &&
            count("lockDownDispatchSystemUiVisibility(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview request fit system windows no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
