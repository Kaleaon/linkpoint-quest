package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 891 (M6 step 837)
 * lives in its own file, like sections
 * 332-890. UNVERIFIED-ON-DEVICE.
 *
 * Survey: shown-state check. A
 * fresh offscreen WebView is
 * attached to no ancestor chain
 * and no state is ever restored
 * here, but the shown-state check
 * was unset anywhere in the media
 * source (0 hits for isShown in
 * app/src, tools, docs), so
 * nothing asked the fresh view
 * before a page could claim shown
 * state; the focused pin (836)
 * asked about focus only.
 * lockDownIsShown runs the check
 * before any page loads on the
 * standing WebView path and the
 * new-window transport path,
 * discarding the result (idempotent).
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-IS-SHOWN.md.
 */
internal fun mediaWebViewIsShownChecks(
    seed: File,
) {
    // --- 891. M6, media WebView is
    // shown lockdown, step 837
    // (docs/M6-MEDIA-WEBVIEW-IS-SHOWN.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview shown pinned") {
        count(".isShown()") == 1 &&
            count("isShown(") == 1 &&
            count("isShown()") == 1
    }
    check("media webview shown helper once") {
        count(
            "private fun lockDownIsShown(",
        ) == 1 &&
            count("lockDownIsShown(") == 3
    }
    check("media webview shown both paths") {
        count(
            "lockDownIsShown(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownIsShown(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview shown before script") {
        val lock = src.indexOf(
            "lockDownIsShown(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview shown transport pinned") {
        count(
            "lockDownIsFocused(transport)\n" +
                "                // M6 step 837:",
        ) == 1
    }
    check("media webview shown after focused") {
        count(
            "lockDownIsFocused(webView)\n" +
                "        // M6 step 837:",
        ) == 1 &&
            count(
                "lockDownIsFocused(transport)\n" +
                    "                // M6 step 837:",
            ) == 1
    }
    check("media webview shown prior pins stand") {
        count("lockDownIsFocused(") == 3 &&
            count("lockDownHasFocus(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview shown no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
