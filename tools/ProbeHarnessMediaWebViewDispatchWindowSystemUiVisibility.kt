package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 873 (M6 step 819)
 * lives in its own file, like sections
 * 332-872. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset window system UI
 * flags. A fresh WebView's window
 * system UI visibility is zero and
 * no state is ever restored here,
 * but dispatchWindowSystemUiVisiblityChanged
 * was unset anywhere in the media
 * source (0 hits in app/src, tools,
 * docs), so nothing refused preset
 * window system UI flags the wearer
 * never chose; the dispatch system
 * UI visibility pin (818) only
 * covers the view's own flags, not
 * the window's.
 * lockDownDispatchWindowSystemUiVisibility
 * dispatches zero before any page
 * loads on the standing WebView path
 * and the new-window transport path
 * (idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-DISPATCH-WINDOW-SYSTEM-UI-VISIBILITY.md.
 */
internal fun mediaWebViewDispatchWindowSystemUiVisibilityChecks(
    seed: File,
) {
    // --- 873. M6, media WebView
    // dispatch window system UI
    // visibility lockdown, step 819
    // (docs/M6-MEDIA-WEBVIEW-DISPATCH-WINDOW-SYSTEM-UI-VISIBILITY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview dispatch window system ui visibility pinned") {
        count(".dispatchWindowSystemUiVisiblityChanged(") == 1 &&
            count("dispatchWindowSystemUiVisiblityChanged(") == 1
    }
    check("media webview dispatch window system ui visibility helper once") {
        count(
            "private fun lockDownDispatchWindowSystemUiVisibility(",
        ) == 1 &&
            count("lockDownDispatchWindowSystemUiVisibility(") == 3
    }
    check("media webview dispatch window system ui visibility both paths") {
        count(
            "lockDownDispatchWindowSystemUiVisibility(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownDispatchWindowSystemUiVisibility(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview dispatch window system ui visibility before script") {
        val lock = src.indexOf(
            "lockDownDispatchWindowSystemUiVisibility(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview dispatch window system ui visibility transport pinned") {
        count(
            "lockDownDispatchSystemUiVisibility(transport)\n" +
                "                // M6 step 819:",
        ) == 1
    }
    check("media webview dispatch window system ui visibility after system ui") {
        count(
            "lockDownDispatchSystemUiVisibility(webView)\n" +
                "        // M6 step 819:",
        ) == 1 &&
            count(
                "lockDownDispatchSystemUiVisibility(transport)\n" +
                    "                // M6 step 819:",
            ) == 1
    }
    check("media webview dispatch window system ui visibility prior pins stand") {
        count("lockDownDispatchSystemUiVisibility(") == 3 &&
            count("lockDownDispatchWindowVisibility(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview dispatch window system ui visibility no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
