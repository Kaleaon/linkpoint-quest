package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 845 (M6 step 791)
 * lives in its own file, like sections
 * 332-844. UNVERIFIED-ON-DEVICE.
 *
 * Survey: back/forward history.
 * A fresh WebView starts empty and
 * no state is ever restored here,
 * but clearHistory was unset
 * anywhere in the media source
 * (0 hits), so nothing refused
 * preset history the wearer never
 * chose; the stored cache pin
 * (790) did not cover it.
 * lockDownHistory clears it before
 * any page loads on the standing
 * WebView path and the new-window
 * transport path (idempotent);
 * history built by later navigation
 * stands. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-HISTORY.md.
 */
internal fun mediaWebViewHistoryChecks(
    seed: File,
) {
    // --- 845. M6, media WebView history
    // lockdown, step 791
    // (docs/M6-MEDIA-WEBVIEW-HISTORY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview history pinned") {
        count("clearHistory()") == 1 &&
            count("clearHistory(") == 1
    }
    check("media webview history helper once") {
        count(
            "private fun lockDownHistory(",
        ) == 1 &&
            count("lockDownHistory(") == 3
    }
    check("media webview history both paths") {
        count(
            "lockDownHistory(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownHistory(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview history before script") {
        val lock = src.indexOf(
            "lockDownHistory(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview history transport pinned") {
        count(
            "lockDownStoredCache(transport)\n" +
                "                // M6 step 791:",
        ) == 1
    }
    check("media webview history after stored cache") {
        count(
            "lockDownStoredCache(webView)\n" +
                "        // M6 step 791:",
        ) == 1 &&
            count(
                "lockDownStoredCache(transport)\n" +
                    "                // M6 step 791:",
            ) == 1
    }
    check("media webview history prior pins stand") {
        count("lockDownStoredCache(") == 3 &&
            count("lockDownSslPreferences(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview history navigation stands") {
        count("decoder.webView.goBack()") == 1 &&
            count("decoder.webView.goForward()") == 1 &&
            count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
