package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 889 (M6 step 835)
 * lives in its own file, like sections
 * 332-888. UNVERIFIED-ON-DEVICE.
 *
 * Survey: focus-state check. A
 * fresh offscreen WebView holds no
 * focus and no state is ever
 * restored here, but the focus-
 * state check was unset anywhere in
 * the media source (0 hits), so
 * nothing asked the fresh view before
 * a page could claim focus state;
 * the opaque pin (834) covers
 * opaque only. lockDownHasFocus
 * runs the check before any page
 * loads on the standing WebView path
 * and the new-window transport path,
 * discarding the result (idempotent).
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-HAS-FOCUS.md.
 */
internal fun mediaWebViewHasFocusChecks(
    seed: File,
) {
    // --- 889. M6, media WebView is
    // focus lockdown, step 835
    // (docs/M6-MEDIA-WEBVIEW-HAS-FOCUS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview focus pinned") {
        count(".hasFocus()") == 1 &&
            count("hasFocus(") == 1 &&
            count("hasFocus()") == 1
    }
    check("media webview focus helper once") {
        count(
            "private fun lockDownHasFocus(",
        ) == 1 &&
            count("lockDownHasFocus(") == 3
    }
    check("media webview focus both paths") {
        count(
            "lockDownHasFocus(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownHasFocus(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview focus before script") {
        val lock = src.indexOf(
            "lockDownHasFocus(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview focus transport pinned") {
        count(
            "lockDownIsOpaque(transport)\n" +
                "                // M6 step 835:",
        ) == 1
    }
    check("media webview focus after opaque") {
        count(
            "lockDownIsOpaque(webView)\n" +
                "        // M6 step 835:",
        ) == 1 &&
            count(
                "lockDownIsOpaque(transport)\n" +
                    "                // M6 step 835:",
            ) == 1
    }
    check("media webview focus prior pins stand") {
        count("lockDownIsOpaque(") == 3 &&
            count("lockDownIsDirty(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview focus no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
