package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 871 (M6 step 817)
 * lives in its own file, like sections
 * 332-870. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset hidden window state. A
 * fresh WebView's window is visible and
 * no state is ever restored here, but
 * dispatchWindowVisibilityChanged was
 * unset anywhere in the media source
 * (0 hits in app/src, tools, docs), so
 * nothing refused a preset hidden
 * window state the wearer never chose;
 * the dispatch display hint pin (816)
 * only covers the display hint, not
 * window visibility.
 * lockDownDispatchWindowVisibility
 * dispatches View.VISIBLE before any
 * page loads on the standing WebView
 * path and the new-window transport
 * path (idempotent). Shell-owned, no
 * SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-DISPATCH-WINDOW-VISIBILITY.md.
 */
internal fun mediaWebViewDispatchWindowVisibilityChecks(
    seed: File,
) {
    // --- 871. M6, media WebView
    // dispatch window visibility
    // lockdown, step 817
    // (docs/M6-MEDIA-WEBVIEW-DISPATCH-WINDOW-VISIBILITY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview dispatch window visibility pinned") {
        count(".dispatchWindowVisibilityChanged(") == 1 &&
            count("dispatchWindowVisibilityChanged(") == 1
    }
    check("media webview dispatch window visibility helper once") {
        count(
            "private fun lockDownDispatchWindowVisibility(",
        ) == 1 &&
            count("lockDownDispatchWindowVisibility(") == 3
    }
    check("media webview dispatch window visibility both paths") {
        count(
            "lockDownDispatchWindowVisibility(webView)\n" +
                "        // M6 step 818:",
        ) == 1 &&
            count(
                "lockDownDispatchWindowVisibility(transport)\n" +
                    "                // M6 step 818:",
            ) == 1
    }
    check("media webview dispatch window visibility before script") {
        val lock = src.indexOf(
            "lockDownDispatchWindowVisibility(webView)\n" +
                "        // M6 step 818:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview dispatch window visibility transport pinned") {
        count(
            "lockDownDispatchDisplayHint(transport)\n" +
                "                // M6 step 817:",
        ) == 1
    }
    check("media webview dispatch window visibility after display hint") {
        count(
            "lockDownDispatchDisplayHint(webView)\n" +
                "        // M6 step 817:",
        ) == 1 &&
            count(
                "lockDownDispatchDisplayHint(transport)\n" +
                    "                // M6 step 817:",
            ) == 1
    }
    check("media webview dispatch window visibility prior pins stand") {
        count("lockDownDispatchDisplayHint(") == 3 &&
            count("lockDownComputeScroll(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview dispatch window visibility no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
