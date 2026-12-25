package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 872 (M6 step 818)
 * lives in its own file, like sections
 * 332-871. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset system UI flags. A
 * fresh WebView's system UI visibility
 * is zero and no state is ever
 * restored here, but
 * dispatchSystemUiVisibilityChanged was
 * unset anywhere in the media source
 * (0 hits in app/src, tools, docs), so
 * nothing refused preset system UI
 * flags the wearer never chose; the
 * dispatch window visibility pin (817)
 * only covers window visibility, not
 * system UI visibility.
 * lockDownDispatchSystemUiVisibility
 * dispatches zero before any page
 * loads on the standing WebView path
 * and the new-window transport path
 * (idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-DISPATCH-SYSTEM-UI-VISIBILITY.md.
 */
internal fun mediaWebViewDispatchSystemUiVisibilityChecks(
    seed: File,
) {
    // --- 872. M6, media WebView
    // dispatch system UI visibility
    // lockdown, step 818
    // (docs/M6-MEDIA-WEBVIEW-DISPATCH-SYSTEM-UI-VISIBILITY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview dispatch system ui visibility pinned") {
        count(".dispatchSystemUiVisibilityChanged(") == 1 &&
            count("dispatchSystemUiVisibilityChanged(") == 1
    }
    check("media webview dispatch system ui visibility helper once") {
        count(
            "private fun lockDownDispatchSystemUiVisibility(",
        ) == 1 &&
            count("lockDownDispatchSystemUiVisibility(") == 3
    }
    check("media webview dispatch system ui visibility both paths") {
        count(
            "lockDownDispatchSystemUiVisibility(webView)\n" +
                "        // M6 step 819:",
        ) == 1 &&
            count(
                "lockDownDispatchSystemUiVisibility(transport)\n" +
                    "                // M6 step 819:",
            ) == 1
    }
    check("media webview dispatch system ui visibility before script") {
        val lock = src.indexOf(
            "lockDownDispatchSystemUiVisibility(webView)\n" +
                "        // M6 step 819:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview dispatch system ui visibility transport pinned") {
        count(
            "lockDownDispatchWindowVisibility(transport)\n" +
                "                // M6 step 818:",
        ) == 1
    }
    check("media webview dispatch system ui visibility after window visibility") {
        count(
            "lockDownDispatchWindowVisibility(webView)\n" +
                "        // M6 step 818:",
        ) == 1 &&
            count(
                "lockDownDispatchWindowVisibility(transport)\n" +
                    "                // M6 step 818:",
            ) == 1
    }
    check("media webview dispatch system ui visibility prior pins stand") {
        count("lockDownDispatchWindowVisibility(") == 3 &&
            count("lockDownDispatchDisplayHint(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview dispatch system ui visibility no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
